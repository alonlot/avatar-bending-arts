package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.ColumnTravel;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.core.earth.RaisePlan;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.AnimationClipSet;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthDamage;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthParticles;
import com.avatarbending.world.earth.EarthPulseKind;
import com.avatarbending.world.earth.EarthPulses;
import com.avatarbending.world.earth.EarthScheduler;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthStates;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Earth spec ability 2, <b>Rock Column</b> - canon <i>rock column</i>. L: a real column of the
 * ground under the target is forced up (and stays), carrying and launching them. With no living
 * target on the aim the column grows out of the aimed block's face - straight up from a floor,
 * horizontally out of a wall, down from a ceiling - and that block is first offered to
 * {@link EarthPulses} (an Omashu chute loading pad takes it as a lift, P-19, earth spec 4). Looking
 * level over open ground (the ray reaches no block), the column rises from the ground under the
 * aim {@link #LEVEL_REACH} blocks out. Hold: a running <b>stream of small ruts and protrusions</b>
 * racing along the ground toward the target (permanent bumps), with world feedback while held
 * ({@link #chargingTick}: the ground trembles and a crack line creeps toward the aim).
 *
 * <p>The column is seen rising: for {@link #RISE_TICKS} before it stands, rock constructs carrying
 * the very blocks that will form it push up out of the ground (anyone on top rides up with them);
 * after the mound's run ({@link ColumnTravel#eruptTicks}; the heel slams on {@link #STRIKE_SECONDS}) the real
 * blocks are raised through {@link EarthEditSession#raise}, the constructs vanish into them and
 * whoever stands on the column is launched. The edit session is opened at the cast, so the cast's
 * world-edit mode, caps and journal operation cover the delayed raise too.
 *
 * <p>Animation (Hung Gar, pose reference EA-6): drop into a low bow stance, the right fist sinks to
 * the floor and drives straight up overhead in a rising uppercut, chest opening, the left fist at
 * the hip ({@code rock_column_release}). The stream is a sustained forward press on a stepping
 * advance, palm down, skimming ({@code rock_column_stream}, the root's charged release clip: the
 * server sends CHARGED_RELEASE for a cast held past {@link EarthRules#HOLD_THRESHOLD}).
 */
public class RockColumn extends EarthAbility {
    public static final String WINDUP_CLIP = "avatarbending:rock_column_windup";
    public static final String CHARGE_LOOP_CLIP = "avatarbending:rock_column_charge_loop";
    public static final String RELEASE_CLIP = "avatarbending:rock_column_release";
    public static final String STREAM_CLIP = "avatarbending:rock_column_stream";

    static final double RANGE = 16.0;
    /** Looking level over open ground: the column rises this far out under the aim. */
    public static final int LEVEL_REACH_BLOCKS = 8;
    static final double LEVEL_REACH = LEVEL_REACH_BLOCKS;
    static final int CAP = 32;
    static final float COLUMN_DAMAGE = 3f;
    static final float RUT_DAMAGE = 2f;
    /** The last ticks before the raise, during which the rock is seen pushing up. */
    public static final int RISE_TICKS = 3;
    /** The heel slams down on this beat of the release clip; the mound leaves the foot then. */
    public static final float STRIKE_SECONDS = ColumnTravel.STAMP_TICKS / 20f;
    /** Ticks between two protrusions of the rut stream. */
    static final int STEP_TICKS = 2;
    /** Ticks the leaning rock stays visible after the real column stands. */
    static final int LEAN_LINGER_TICKS = 6;
    static final double LAUNCH_BASE = 0.45;
    /** Column launch: base plus this much per block of column (times the release). */
    static final double LAUNCH_PER_BLOCK = 0.06;

    public RockColumn() {
        super("rock_column", "rock_column", AbilityVariant.PRIMARY, MasteryTier.NOVICE, 8f, 20);
    }

    /**
     * Registers the family (root before its variant) and its clips; called from
     * {@link EarthAbilities#bootstrap}. The stream's forward press is the root's charged release
     * clip, from the same charge at which the hold runs the stream instead of the column.
     */
    static void register(AbilityRegistry registry,
                         AnimationBinding animations) {
        RockColumn root = new RockColumn();
        RockColumnGroundShift shift = new RockColumnGroundShift();
        registry.register(root);
        registry.register(shift);
        animations.register(root.id(), new AnimationClipSet(WINDUP_CLIP,
                CHARGE_LOOP_CLIP, RELEASE_CLIP, RockColumnGroundShift.SHIFT_CLIP), STRIKE_SECONDS);
        animations.register(shift.id(), new AnimationClipSet(WINDUP_CLIP, null,
                RockColumnGroundShift.SHIFT_CLIP, null), RockColumnGroundShift.STRIKE_SECONDS);
        animations.registerChargedRelease(root.id(), STREAM_CLIP, EarthRules.HOLD_THRESHOLD);
    }

    /** Hold-L rut stream (R-INPUT: hold = PRIMARY cast with charge). */
    @Override
    public boolean usesCharge() {
        return true;
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float release = EarthCastContext.release(player);
        double range = EarthCastContext.range(player, RANGE);
        if (release > 1f) {
            RockColumnVfx.jingRelease(level, player.position(), EarthFists.groundState(player));
            EarthSoundCues.hero(level, player.position(), "earth_release", 1.0f, 1.0f);
        }
        LivingEntity target = Targeting.raycastEntity(player, range, e -> e != player.getVehicle());
        if (EarthRules.held(ctx.charge())) {
            rutStream(player, level, target, ctx.charge(), release, range);
            return;
        }
        int height = EarthRules.columnHeight(release);
        if (target != null) {
            BlockPos ground = EarthTargets.groundUnder(target, 4);
            if (ground == null) {
                fizzle(player, level, target.position());
                return;
            }
            column(player, level, ground, Direction.UP, ColumnTravel.targetHeight(height), release, true);
            return;
        }
        BlockHitResult hit = Targeting.raycastBlock(player, range);
        BlockPos surface;
        Direction face;
        if (hit.getType() == HitResult.Type.BLOCK) {
            surface = hit.getBlockPos().immutable();
            face = hit.getDirection();
        } else {
            surface = groundUnderAim(player, Math.min(range, LEVEL_REACH));
            face = Direction.UP;
            if (surface == null) {
                fizzle(player, level, player.position());
                return;
            }
        }
        // P-19: the struck block is offered the pulse first (a chute loading pad lifts its cart).
        if (EarthPulses.deliver(level, surface, player, EarthPulseKind.RAISE)) {
            RockColumnVfx.pulse(level, surface, level.getBlockState(surface), face);
            EarthSoundCues.play(level, Vec3.atCenterOf(surface), familyPath(), "release", 0.8f, 1.1f);
            return;
        }
        column(player, level, surface, face, height, release, false);
    }

    /** The ground under the level aim: the look ray's point {@code reach} out, dropped to the floor. */
    @Nullable
    static BlockPos groundUnderAim(ServerPlayer player, double reach) {
        Vec3 flat = EarthTargets.horizontalLook(player);
        Vec3 at = player.position().add(flat.scale(reach));
        return EarthTargets.groundBelow(player.level(), BlockPos.containing(at.x, player.getY() + 1.5, at.z), 6);
    }

    // ------------------------------------------------------------------ the column (tap)

    /**
     * Raises a column out of {@code surface} along {@code dir}: the rock is seen pushing out for
     * {@link #RISE_TICKS}, then the real blocks are raised. The heel stamps, a mound of chips runs
     * along the floor to the spot ({@link ColumnTravel}), and the rock pops up when it arrives; the
     * delay grows with the distance. On a target the rising rock leans away from the caster.
     */
    private void column(ServerPlayer player, ServerLevel level, BlockPos surface, Direction dir, int height,
                        float release, boolean onTarget) {
        EarthEditSession session = EarthWorldEdit.begin(level, player, id(), CAP);
        int preview = previewHeight(session, level, player, surface, dir, height);
        BlockState surfaceState = level.getBlockState(surface);
        if (preview <= 0) {
            session.close();
            fizzle(player, level, Vec3.atCenterOf(surface.relative(dir)));
            return;
        }
        Vec3 feet = player.position();
        double dx = surface.getX() + 0.5 - feet.x;
        double dz = surface.getZ() + 0.5 - feet.z;
        double distance = Math.sqrt(dx * dx + dz * dz);
        final int erupt = ColumnTravel.eruptTicks(distance, RISE_TICKS);
        // On a target the rock leans away from the caster (the construct picture only; the real blocks stay upright).
        double[] heading = onTarget && dir == Direction.UP ? ColumnTravel.heading(dx, dz) : null;
        double[] axis = heading == null ? null : ColumnTravel.axis(heading, ColumnTravel.LEAN_DEG);
        float leanYaw = heading == null ? 0f : (float) Math.toDegrees(Math.atan2(heading[0], heading[1]));
        // The blocks that will form the column: offset k (1..h) receives the block now at k - h.
        List<EarthBlockConstruct> rising = new ArrayList<>();
        List<Vec3> ends = new ArrayList<>();
        Vec3 topFace = Vec3.atCenterOf(surface).add(0, 0.5, 0);
        for (int k = 1; k <= preview; k++) {
            BlockPos from = surface.relative(dir, k - preview);
            BlockState state = level.getBlockState(from);
            EarthBlockConstruct rock = EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), player,
                    Vec3.atBottomCenterOf(from), state, id(), erupt + 40);
            rock.phantom();
            if (axis != null) rock.lean(leanYaw, (float) ColumnTravel.LEAN_DEG);
            rising.add(rock);
            if (axis != null) {
                ends.add(topFace.add(axis[0] * (k - 0.5), axis[1] * (k - 0.5) - 0.5, axis[2] * (k - 0.5)));
            }
        }
        Vec3 mouth = Vec3.atCenterOf(surface).add(Vec3.atLowerCornerOf(dir.getNormal()).scale(0.5));
        RockColumnVfx.tremor(level, mouth, surfaceState, dir);
        EarthSoundCues.play(level, mouth, familyPath(), "windup", 1.0f, 0.9f);

        int riseFrom = erupt - RISE_TICKS;
        if (dir == Direction.UP) moundRun(player, level, feet, dx, dz, distance, riseFrom, surfaceState);
        // Held still inside the ground (RISE with no travel of its own) until the uppercut drives
        // them up; the scheduled steps below move them, so they never fall or fly on their own.
        for (EarthBlockConstruct rock : rising) rock.rise(erupt + 30, 0, dir, 0.0);
        Set<UUID> riders = new HashSet<>();
        for (int t = 1; t <= RISE_TICKS; t++) {
            final int tick = t;
            EarthScheduler.schedule(level, riseFrom + t, () -> {
                double h = preview * easeOut(tick / (double) RISE_TICKS);
                double prev = preview * easeOut((tick - 1) / (double) RISE_TICKS);
                Vec3 step = Vec3.atLowerCornerOf(dir.getNormal()).scale(h - prev);
                for (int i = 0; i < rising.size(); i++) {
                    EarthBlockConstruct rock = rising.get(i);
                    if (rock.isRemoved()) continue;
                    if (axis == null) {
                        rock.setPos(rock.position().add(step));
                    } else {
                        // To the leaning stack: the same share of the way from the ground cell to its end.
                        Vec3 from = Vec3.atBottomCenterOf(surface.relative(dir, i + 1 - preview));
                        Vec3 to = ends.get(i);
                        double f = easeOut(tick / (double) RISE_TICKS);
                        rock.setPos(from.add(to.subtract(from).scale(f)));
                    }
                }
                if (tick == 1) {
                    RockColumnVfx.tearOut(level, mouth, surfaceState, dir);
                    EarthSoundCues.play(level, mouth, familyPath(), "release", 1.0f, 0.85f + 0.05f * preview);
                }
                RockColumnVfx.rising(level, mouth, surfaceState, dir, h);
                if (dir == Direction.UP) carryRiders(level, player, surface, h, riders);
            });
        }
        EarthScheduler.schedule(level, erupt, () ->
                erupt(player, level, session, surface, dir, height, release, rising, surfaceState,
                        heading == null ? null : new Vec3(heading[0], 0, heading[1])));
    }

    /**
     * The heel has stamped: a knee-high mound of chips and dust, with a half-block lump of the floor,
     * runs along the floor from the caster's feet to the spot, one step per tick, arriving as the rise starts.
     */
    private void moundRun(ServerPlayer player, ServerLevel level, Vec3 feet, double dx, double dz, double distance,
                          int arriveAt, BlockState fallback) {
        if (distance < 1.5) return;
        int travel = Math.min(ColumnTravel.travelTicks(distance), arriveAt - ColumnTravel.STAMP_TICKS);
        if (travel < 1) return;
        Vec3 dir = new Vec3(dx / distance, 0, dz / distance);
        Vec3 stampAt = feet.add(dir.scale(0.6));
        EarthScheduler.schedule(level, ColumnTravel.STAMP_TICKS, () ->
                EarthParticles.chips(level, stampAt.add(0, 0.1, 0), fallback, 10, 0.2));
        for (int t = 1; t <= travel; t++) {
            final int step = t;
            EarthScheduler.schedule(level, arriveAt - travel + t - 1, () -> {
                double along = 0.6 + (distance - 0.6) * step / travel;
                Vec3 at = feet.add(dir.scale(along));
                BlockPos floor = EarthTargets.groundBelow(level, BlockPos.containing(at.x, feet.y + 0.6, at.z), 3);
                if (floor == null) return;
                BlockState ground = level.getBlockState(floor);
                Vec3 top = new Vec3(at.x, floor.getY() + 1.0, at.z);
                EarthParticles.chips(level, top.add(0, 0.25, 0), ground, 7, 0.28);
                EarthParticles.dust(level, top.add(0, 0.15, 0), ground, 4, 0.35);
                EarthBlockConstruct lump = EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), player,
                        top.add(0, -0.35, 0), ground, id(), 4);
                lump.phantom().drawScale(0.5f);
                lump.rise(4, 0, Direction.UP, 0.0);
            });
        }
    }

    /** Entities standing on the rising rock ride up with it. */
    private static void carryRiders(ServerLevel level, ServerPlayer player, BlockPos surface, double raised,
                                    Set<UUID> riders) {
        double top = surface.getY() + 1.0 + raised;
        AABB over = new AABB(surface.getX() - 0.2, surface.getY() + 0.5, surface.getZ() - 0.2,
                surface.getX() + 1.2, top + 1.0, surface.getZ() + 1.2);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, over, e -> e != player && e.isAlive())) {
            if (e.getY() < top) {
                riders.add(e.getUUID());
                e.teleportTo(e.getX(), top, e.getZ());
                e.setDeltaMovement(e.getDeltaMovement().multiply(1, 0, 1));
                e.hurtMarked = true;
            }
        }
    }

    private void erupt(ServerPlayer player, ServerLevel level, EarthEditSession session, BlockPos surface,
                       Direction dir, int height, float release, List<EarthBlockConstruct> rising,
                       BlockState surfaceState, @Nullable Vec3 heading) {
        int got;
        boolean degraded;
        try (session) {
            got = session.raise(surface, dir, height);
            degraded = got == 0 && session.lastOutcome() == EarthEditSession.Outcome.DEGRADED;
        }
        if (got > 0) {
            try (EarthEditSession pack = EarthWorldEdit.begin(level, player, id(), got * 2 + 1)) {
                settle(level, pack, surface, dir, got);
            }
            // A leaning rock stays a beat over the upright blocks so the lean is seen, then crumbles.
            for (EarthBlockConstruct rock : rising) {
                if (heading == null) {
                    rock.discard();
                } else {
                    EarthScheduler.schedule(level, LEAN_LINGER_TICKS, rock::crumble);
                }
            }
        } else {
            // Degraded (cap, reverting journal, constructs_only): the rock still heaves up and
            // stands a moment before it crumbles - nothing was taken from the floor. Refused
            // (the spot changed since the cast): it crumbles at once.
            for (EarthBlockConstruct rock : rising) {
                if (degraded) {
                    EarthScheduler.schedule(level, 12, rock::crumble);
                } else {
                    rock.crumble();
                }
            }
        }
        int stood = got > 0 ? got : (degraded ? rising.size() : 0);
        Vec3 n = Vec3.atLowerCornerOf(dir.getNormal());
        Vec3 base = Vec3.atCenterOf(surface).add(n.scale(0.5));
        RockColumnVfx.erupted(level, base, surfaceState, dir, stood);
        RockColumnVfx.eruptShake(player, id(), base, stood);
        if (stood <= 0) return;
        // Whoever the column met: on top of a floor column (launched), or in front of a wall one (rammed).
        AABB body = new AABB(surface.relative(dir)).minmax(new AABB(surface.relative(dir, stood)));
        AABB reach = dir == Direction.UP ? body.expandTowards(0, 1.6, 0).inflate(0.3, 0, 0.3) : body.inflate(0.4);
        float damage = EarthRules.scaled(COLUMN_DAMAGE, release);
        boolean struck = false;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, reach, e -> e != player && e.isAlive())) {
            if (dir == Direction.UP) {
                double top = surface.getY() + 1.0 + stood;
                if (e.getY() < top) e.teleportTo(e.getX(), top, e.getZ());
                Vec3 along = heading == null ? Vec3.ZERO : heading.scale(ColumnTravel.LAUNCH_ALONG);
                e.setDeltaMovement(e.getDeltaMovement().multiply(0.3, 0, 0.3)
                        .add(along.x, LAUNCH_BASE + LAUNCH_PER_BLOCK * Math.max(stood, 2) * release, along.z));
            } else {
                e.setDeltaMovement(e.getDeltaMovement().add(n.scale(0.9 * release)).add(0, 0.25, 0));
            }
            e.hurtMarked = true;
            e.hurt(EarthDamage.source(player), damage);
            RockColumnVfx.struck(level, e.position().add(0, e.getBbHeight() / 2.0, 0), surfaceState);
            struck = true;
        }
        if (struck) EarthSoundCues.play(level, base, familyPath(), "impact", 1.0f, 1.0f);
    }

    /**
     * Loose earth (sand, gravel) in a raised column would pour down into the hidden void the raise
     * leaves underground (or off a wall column's underside): every falling block of the column
     * that has nothing under it is packed into its compressed form (gravel to stone), bottom first,
     * so the column stands like any other.
     */
    static void settle(ServerLevel level, EarthEditSession session, BlockPos surface, Direction dir, int got) {
        for (int k = -(got - 1); k <= got; k++) {
            BlockPos p = surface.relative(dir, k);
            BlockState state = level.getBlockState(p);
            if (!(state.getBlock() instanceof FallingBlock) || !FallingBlock.isFree(level.getBlockState(p.below()))) {
                continue;
            }
            BlockState packed = EarthStates.compressed(state);
            if (packed != state) session.convert(p, packed, dir);
        }
    }

    /** What {@link EarthEditSession#raise} would raise right now (the same scan and plan). */
    static int previewHeight(EarthEditSession s, ServerLevel level, ServerPlayer player, BlockPos surface,
                             Direction dir, int height) {
        int maxSeg = Math.min(2 * height, 24);
        int seg = 0;
        while (seg < maxSeg) {
            BlockPos p = surface.relative(dir, -seg);
            if (!s.canBend(p) || !level.mayInteract(player, p)) break;
            seg++;
        }
        int free = 0;
        while (free < height) {
            BlockPos p = surface.relative(dir, free + 1);
            if (!s.isPlaceable(p) || !level.mayInteract(player, p)) break;
            free++;
        }
        return RaisePlan.plan(seg, free, height).height();
    }

    private static double easeOut(double t) {
        double c = Math.max(0.0, Math.min(1.0, t));
        return 1.0 - (1.0 - c) * (1.0 - c) * (1.0 - c);
    }

    // ------------------------------------------------------------------ the rut stream (hold)

    private void rutStream(ServerPlayer player, ServerLevel level, @Nullable LivingEntity target,
                           float charge, float release, double range) {
        Vec3 start = player.position();
        Vec3 dir = EarthTargets.horizontalLook(player);
        int steps = EarthRules.rutSteps(charge, release);
        int targetStep = -1;
        if (target != null) {
            Vec3 to = target.position().subtract(start);
            Vec3 flat = new Vec3(to.x, 0, to.z);
            if (flat.lengthSqr() > 1.0E-4) {
                dir = flat.normalize();
                // The stream races all the way to them (it starts two blocks out).
                steps = Math.max(steps, (int) Math.ceil(flat.length()));
                targetStep = (int) Math.round(flat.length()) - 1;
            }
        }
        steps = Math.min(steps, (int) Math.floor(range));
        final Vec3 heading = dir;
        EarthSoundCues.play(level, start, familyPath(), "release", 1.0f, 1.15f);
        EarthSoundCues.play(level, start, familyPath(), "loop", 0.8f, 1.1f);
        EarthEditSession session = EarthWorldEdit.begin(level, player, id(), 5 * steps);
        Set<UUID> struck = new HashSet<>();
        float damage = EarthRules.scaled(RUT_DAMAGE + 2f * Math.min(1f, charge), release);
        BlockPos[] last = {null};
        for (int i = 1; i <= steps; i++) {
            final int dist = i + 1;
            final boolean sound = i % 2 == 1;
            // Ruts and protrusions: every other cell of the line is a rut (its surface block shoved
            // aside onto the ground beside it, alternating sides); the rest push up as one-block
            // protrusions. The cell under the target and the last cell always push up.
            final boolean rut = i % 2 == 0 && i != steps && i != targetStep;
            final Direction aside = (i / 2) % 2 == 0 ? Direction.fromYRot(yawOf(heading) + 90) : Direction.fromYRot(yawOf(heading) - 90);
            EarthScheduler.schedule(level, STEP_TICKS * i, () -> {
                BlockPos column = BlockPos.containing(start.x + heading.x * dist, start.y + 1.5,
                        start.z + heading.z * dist);
                BlockPos ground = EarthTargets.groundBelow(level, column, 4);
                if (ground == null) return;
                BlockState state = level.getBlockState(ground);
                int got;
                if (rut) {
                    got = 0;
                    BlockPos lump = ground.relative(aside).above();
                    if (session.move(ground, lump, Direction.UP) == EarthEditSession.Outcome.EDITED) {
                        settle(level, session, lump, Direction.UP, 1);
                    }
                } else {
                    got = session.raise(ground, Direction.UP, 1);
                    if (got > 0) settle(level, session, ground, Direction.UP, got);
                }
                Vec3 mouth = Vec3.atBottomCenterOf(ground.above());
                RockColumnVfx.rut(level, mouth, state, last[0] == null ? null : Vec3.atBottomCenterOf(last[0].above()),
                        got > 0);
                last[0] = ground;
                if (sound) EarthSoundCues.play(level, mouth, familyPath(), "impact", 0.55f, 0.9f + 0.03f * dist);
                AABB box = new AABB(ground.above()).inflate(0.35, 0.6, 0.35);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box,
                        e -> e != player && e.isAlive())) {
                    if (!struck.add(e.getUUID())) continue;
                    if (got > 0 && e.getY() < ground.getY() + 1.0 + got) {
                        e.teleportTo(e.getX(), ground.getY() + 1.0 + got, e.getZ());
                    }
                    e.hurt(EarthDamage.source(player), damage);
                    e.setDeltaMovement(e.getDeltaMovement().add(heading.scale(0.25)).add(0, LAUNCH_BASE, 0));
                    e.hurtMarked = true;
                    RockColumnVfx.struck(level, e.position().add(0, e.getBbHeight() / 2.0, 0), state);
                }
            });
        }
        EarthScheduler.schedule(level, STEP_TICKS * steps + 1, session::close);
    }

    private static float yawOf(Vec3 flat) {
        return (float) Math.toDegrees(Math.atan2(-flat.x, flat.z));
    }

    // ------------------------------------------------------------------ charge feedback

    /** Hold feedback: the ground trembles at the feet and a crack line creeps toward the aim. */
    @Override
    public void chargingTick(ServerPlayer player, int ticksHeld) {
        ServerLevel level = player.serverLevel();
        BlockState ground = EarthFists.groundState(player);
        if (ticksHeld == 1) {
            EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.8f, 1.0f);
        } else if (ticksHeld % 16 == 0) {
            EarthSoundCues.play(level, player.position(), familyPath(), "loop", 0.45f, 0.9f);
        }
        Vec3 dir = EarthTargets.horizontalLook(player);
        double reach = Math.min(RANGE, 2.0 + ticksHeld / 3.0);
        LivingEntity target = (ticksHeld % 3 == 0)
                ? Targeting.raycastEntity(player, EarthCastContext.range(player, RANGE), e -> e != player.getVehicle())
                : null;
        if (target != null) {
            Vec3 to = target.position().subtract(player.position());
            Vec3 flat = new Vec3(to.x, 0, to.z);
            if (flat.lengthSqr() > 1.0E-4) {
                dir = flat.normalize();
                reach = Math.min(reach, flat.length());
            }
        }
        RockColumnVfx.charging(level, player.position(), dir, reach, ground, ticksHeld);
    }

    private void fizzle(ServerPlayer player, ServerLevel level, Vec3 at) {
        RockColumnVfx.fizzle(level, at, EarthFists.groundState(player));
        EarthSoundCues.play(level, at, familyPath(), "windup", 0.4f, 0.6f);
    }
}
