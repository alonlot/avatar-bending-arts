package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.ColumnTravel;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.core.earth.StompPlate;
import com.avatarbending.network.AnimationSync;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.AnimationClipSet;
import com.avatarbending.primitive.AnimationPhase;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.EarthItems;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthDamage;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthPulseKind;
import com.avatarbending.world.earth.EarthPulses;
import com.avatarbending.world.earth.EarthScheduler;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Earth spec ability 5, <b>Earthquake Stomp</b> - canon <i>earthquakes / fissures</i>
 * (<i>tectonic rift</i>). L: the heel comes down and every grounded creature nearby is thrown off
 * balance (a small earth blow, jolted up, slowed): a ground wave of hopping rock and dust rings
 * rolls out from the heel, the camera jolts and the sub-bass thud ({@code earth.hero.earthquake_thud})
 * lands. Airborne creatures are untouched (a quake moves the ground, not the air). Hold: a
 * <b>narrow, precise fissure</b> runs toward the target - one block wide, two deep, real blocks
 * opened one cell per tick ({@link EarthScheduler}), cracks of grit racing ahead; it stays open.
 * With a war hammer in either hand the heel becomes a two-handed overhead hammer strike into the
 * dirt in front of the bender and the quake gains reach (Gow): +3 blocks of radius and three more
 * cells of fissure.
 *
 * <p>Every effect waits for the strike beat of the release clip ({@link #STRIKE_SECONDS}: the heel
 * slams down, {@link #HAMMER_STRIKE_SECONDS} for the hammer). Hold feedback ({@link #chargingTick}):
 * the ground trembles around the planted foot and cracks creep out of the heel.
 *
 * <p>Animation (Hung Gar, spec EA-5/EA-8): rise onto one leg with the knee high, slam the heel down
 * into a wide, deep horse stance, both fists dropping to the hips at the same instant; the fissure
 * is the same stomp followed by a long forward point, body low; with a hammer, a two-handed
 * overhead swing into the ground.
 */
public class EarthquakeStomp extends EarthAbility {
    public static final String WINDUP_CLIP = "avatarbending:earthquake_stomp_windup";
    public static final String CHARGE_LOOP_CLIP = "avatarbending:earthquake_stomp_charge_loop";
    public static final String RELEASE_CLIP = "avatarbending:earthquake_stomp_release";
    /** The root's charged release: the stomp, then the long forward point (hold). */
    public static final String FISSURE_CLIP = "avatarbending:earthquake_stomp_fissure";
    /** With a war hammer: the two-handed overhead strike into the dirt (tap and hold). */
    public static final String HAMMER_CLIP = "avatarbending:earthquake_stomp_hammer";
    /**
     * The hammer clip's own binding id (not an ability): the server broadcasts this id's RELEASE
     * phase when a war hammer is in hand, so the hammer swing replaces the heel stomp on every client.
     */
    public static final String HAMMER_BINDING = "avatarbending:earthquake_stomp_war_hammer";

    /** Seconds into the release clip where the heel lands. */
    public static final float STRIKE_SECONDS = 0.5f;
    public static final int STRIKE_TICKS = Math.round(STRIKE_SECONDS * 20f);
    /** Seconds into the hammer clip where the head lands. */
    public static final float HAMMER_STRIKE_SECONDS = 0.6f;
    public static final int HAMMER_STRIKE_TICKS = Math.round(HAMMER_STRIKE_SECONDS * 20f);

    static final float DAMAGE = 2f;
    static final float HAMMER_BONUS = 2f;
    static final float FISSURE_DAMAGE = 4f;
    /** Where the hammer head lands, in front of the bender (blocks). */
    static final double HAMMER_FORWARD = 1.8;
    static final double FISSURE_RANGE = 20.0;
    static final int FISSURE_SLOW_TICKS = 70;
    static final int QUAKE_SLOW_TICKS = 60;
    static final double QUAKE_JOLT = 0.5;
    /** The fissure opens one cell per tick, starting on the beat. */
    static final int CELL_TICKS = 1;

    public EarthquakeStomp() {
        super("earthquake_stomp", "earthquake_stomp", AbilityVariant.PRIMARY, MasteryTier.NOVICE, 10f, 40);
    }

    /**
     * Registers the family (root before its variant) and its clips; called from
     * {@link EarthAbilities#bootstrap}.
     */
    static void register(AbilityRegistry registry, AnimationBinding animations) {
        EarthquakeStomp root = new EarthquakeStomp();
        EarthquakeStompEarthBomb bomb = new EarthquakeStompEarthBomb();
        registry.register(root);
        registry.register(bomb);
        animations.register(root.id(), new AnimationClipSet(WINDUP_CLIP, CHARGE_LOOP_CLIP, RELEASE_CLIP,
                EarthquakeStompEarthBomb.CLIP), STRIKE_SECONDS);
        animations.registerChargedRelease(root.id(), FISSURE_CLIP, EarthRules.HOLD_THRESHOLD);
        animations.register(bomb.id(), new AnimationClipSet(WINDUP_CLIP, null, EarthquakeStompEarthBomb.CLIP, null),
                EarthquakeStompEarthBomb.LAUNCH_SECONDS);
        animations.register(HAMMER_BINDING, new AnimationClipSet(WINDUP_CLIP, null, HAMMER_CLIP, null),
                HAMMER_STRIKE_SECONDS);
    }

    public static boolean holdsWarHammer(ServerPlayer player) {
        return player.getMainHandItem().is(EarthItems.WAR_HAMMER.get())
                || player.getOffhandItem().is(EarthItems.WAR_HAMMER.get());
    }

    /** Hold-L fissure (R-INPUT: hold = PRIMARY cast with charge). */
    @Override
    public boolean usesCharge() {
        return true;
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float release = EarthCastContext.release(player);
        boolean hammer = holdsWarHammer(player);
        if (release > 1f) {
            EarthquakeStompVfx.jingRelease(level, player.position(), EarthFists.groundState(player));
            EarthSoundCues.hero(level, player.position(), "earth_release", 1.0f, 1.0f);
        }
        if (hammer) {
            // The release clip the engine would send is the heel stomp (or, for a hold, the heel-and-point
            // FISSURE_CLIP via CHARGED_RELEASE): the hammer swing is its own binding, started here, and
            // noting an emission makes CUseAbilityPacket broadcast nothing more, tap AND hold alike.
            AnimationSync.broadcastPhase(player, HAMMER_BINDING, AnimationPhase.RELEASE);
            AnimationSync.noteVfxEmitted(player);
        }
        EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.8f, hammer ? 0.7f : 0.85f);
        if (EarthRules.held(ctx.charge())) {
            fissure(player, level, ctx.charge(), release, hammer);
        } else {
            quake(player, level, release, hammer);
        }
    }

    // ------------------------------------------------------------------ the stomp (tap)

    private void quake(ServerPlayer player, ServerLevel level, float release, boolean hammer) {
        double radius = EarthCastContext.range(player, EarthRules.stompRadius(hammer, release));
        float damage = EarthRules.scaled(DAMAGE + (hammer ? HAMMER_BONUS : 0f), release);
        Vec3 forward = EarthTargets.horizontalLook(player);
        EarthScheduler.schedule(level, beat(hammer), () -> {
            if (player.isRemoved()) return;
            Vec3 centre = hammer ? player.position().add(forward.scale(HAMMER_FORWARD)) : player.position();
            BlockPos under = EarthTargets.groundBelow(level, BlockPos.containing(centre.x, centre.y + 0.5, centre.z), 3);
            BlockState ground = under == null ? EarthFists.groundState(player) : level.getBlockState(under);
            if (under != null) EarthPulses.deliver(level, under, player, EarthPulseKind.STRIKE);
            offerAimedBlock(level, player, radius);
            EarthquakeStompVfx.heel(level, centre, ground, hammer);
            if (hammer) EarthquakeStompVfx.hammerStrike(level, centre, ground);
            EarthquakeStompVfx.ripple(level, player, id(), centre, Math.min(radius, RIPPLE_RADIUS), ground, RIPPLE_HOPS);
            EarthquakeStompVfx.quake(player, id(), centre, radius, release, hammer);
            EarthSoundCues.hero(level, centre, "earthquake_thud", hammer ? 1.5f : 1.3f, hammer ? 0.8f : 1.0f);
            EarthSoundCues.play(level, centre, familyPath(), "release", 1.0f, hammer ? 0.6f : 0.75f);
            EarthSoundCues.play(level, centre, familyPath(), "impact", 0.9f, 0.8f);
            int sent = 0;
            for (LivingEntity t : Targeting.sphere(level, centre, radius, player)) {
                if (!t.onGround()) continue;
                if (sent++ >= MAX_LINES) break;
                send(level, player, centre, t, damage, ground);
            }
        });
    }

    /** Most dust lines one stomp sends (the nearest targets first). */
    static final int MAX_LINES = 8;
    /** The hopping ring stays close to the heel; the line to each target is the travelling part. */
    static final double RIPPLE_RADIUS = 2.4;
    /** A few chunks only: the plate under the target is the main read. */
    static final int RIPPLE_HOPS = 14;

    /**
     * A dust and crack line runs along the floor from the heel to the target at two ticks a block
     * ({@link StompPlate}); when it arrives the floor plate under the target tips up into a ramp
     * and the target is thrown off balance, sideways and up.
     */
    private void send(ServerLevel level, ServerPlayer player, Vec3 centre, LivingEntity target, float damage,
                      BlockState fallback) {
        Vec3 to = target.position().subtract(centre);
        double dist = Math.sqrt(to.x * to.x + to.z * to.z);
        double[] h = ColumnTravel.heading(to.x, to.z);
        Vec3 heading = h == null ? EarthTargets.horizontalLook(player) : new Vec3(h[0], 0, h[1]);
        int travel = StompPlate.travelTicks(dist);
        for (int i = 1; i <= travel; i++) {
            final int step = i;
            EarthScheduler.schedule(level, i, () -> {
                if (player.isRemoved()) return;
                Vec3 at = centre.add(heading.scale(dist * step / travel));
                BlockPos floor = EarthTargets.groundBelow(level, BlockPos.containing(at.x, centre.y + 0.6, at.z), 3);
                if (floor == null) return;
                EarthquakeStompVfx.lineStep(level, player, id(), new Vec3(at.x, floor.getY() + 1.0, at.z),
                        level.getBlockState(floor), step % 2 == 0);
            });
        }
        EarthScheduler.schedule(level, travel, () -> {
            if (player.isRemoved() || !target.isAlive()) return;
            Vec3 p = target.position();
            BlockPos under = EarthTargets.groundBelow(level, BlockPos.containing(p.x, p.y + 0.5, p.z), 3);
            BlockState state = under == null ? fallback : level.getBlockState(under);
            if (under != null && EarthTargets.bendableAt(level, under)) {
                EarthquakeStompVfx.plate(level, player, id(), new Vec3(p.x, under.getY() + 1.0, p.z), heading, state);
            }
            target.hurt(EarthDamage.source(player), damage);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, QUAKE_SLOW_TICKS, 2));
            double[] skid = StompPlate.skid(heading.x, heading.z, (target.getId() & 1) == 0 ? 1 : -1);
            Vec3 v = target.getDeltaMovement();
            // jolted up to a fixed hop and skidded off the ramp sideways (the blow's own knockback lifted them a little)
            target.setDeltaMovement(v.x + skid[0], Math.max(v.y, QUAKE_JOLT), v.z + skid[1]);
            target.hurtMarked = true;
            EarthquakeStompVfx.thrown(level, target.position(), state);
        });
    }

    /** The block the bender aims at inside the quake's reach is offered the strike (a gate, a pad). */
    private static void offerAimedBlock(ServerLevel level, ServerPlayer player, double radius) {
        BlockHitResult hit = Targeting.raycastBlock(player, Math.min(radius, 8.0));
        if (hit.getType() == HitResult.Type.BLOCK) {
            EarthPulses.deliver(level, hit.getBlockPos(), player, EarthPulseKind.STRIKE);
        }
    }

    static int beat(boolean hammer) {
        return hammer ? HAMMER_STRIKE_TICKS : STRIKE_TICKS;
    }

    // ------------------------------------------------------------------ the fissure (hold)

    private void fissure(ServerPlayer player, ServerLevel level, float charge, float release, boolean hammer) {
        double range = EarthCastContext.range(player, FISSURE_RANGE);
        int length = EarthRules.fissureLength(charge, release, hammer);
        Vec3 start = player.position();
        Vec3 heading = EarthTargets.horizontalLook(player);
        LivingEntity target = Targeting.raycastEntity(player, range, e -> e != player.getVehicle());
        if (target != null) {
            Vec3 to = target.position().subtract(start);
            Vec3 flat = new Vec3(to.x, 0, to.z);
            if (flat.lengthSqr() > 1.0E-4) {
                heading = flat.normalize();
                // The seam runs all the way to them (it starts two blocks out).
                length = Math.max(length, (int) Math.ceil(flat.length()));
            }
        }
        length = Math.min(length, (int) Math.floor(range));
        final Vec3 dir = heading;
        final int steps = length;
        final int beat = beat(hammer);
        final double floorY = Math.floor(start.y) - 1.0;
        float damage = EarthRules.scaled(FISSURE_DAMAGE + (hammer ? HAMMER_BONUS : 0f), release);
        EarthEditSession session = EarthWorldEdit.begin(level, player, id(), 2 * steps + 8);
        Set<UUID> struck = new HashSet<>();
        BlockState feetState = EarthFists.groundState(player);
        Vec3 forward = dir;
        EarthScheduler.schedule(level, beat, () -> {
            if (!casterLive(player)) return;
            Vec3 heel = hammer ? start.add(forward.scale(HAMMER_FORWARD)) : start;
            BlockPos under = EarthTargets.groundBelow(level, BlockPos.containing(start.x, start.y + 0.5, start.z), 3);
            if (under != null) EarthPulses.deliver(level, under, player, EarthPulseKind.STRIKE);
            EarthquakeStompVfx.fissureStart(level, heel, forward, feetState, steps);
            if (hammer) EarthquakeStompVfx.hammerStrike(level, heel, feetState);
            EarthquakeStompVfx.quake(player, id(), start, 4.0, release, hammer);
            EarthSoundCues.hero(level, start, "earthquake_thud", hammer ? 1.4f : 1.2f, hammer ? 0.75f : 0.9f);
            EarthSoundCues.play(level, start, familyPath(), "release", 1.1f, 0.7f);
            EarthSoundCues.play(level, start, familyPath(), "loop", 0.8f, 0.8f);
        });
        BlockPos[] lastCell = {null};
        int[] openedCells = {0};
        for (int i = 1; i <= steps; i++) {
            final int index = i;
            final int dist = i + 1;
            EarthScheduler.schedule(level, beat + CELL_TICKS * i, () -> {
                if (!casterLive(player)) return; // the seam stops with its bender (the session still closes below)
                Vec3 at = start.add(forward.scale(dist));
                BlockPos ground = EarthTargets.groundBelow(level,
                        BlockPos.containing(at.x, start.y + 1.5, at.z), 3);
                if (ground == null || ground.getY() < floorY - 1.0) return;
                BlockState state = level.getBlockState(ground);
                boolean opened = false;
                if (session.remove(ground, Direction.UP) == EarthEditSession.Outcome.EDITED) {
                    opened = true;
                    openedCells[0]++;
                    session.remove(ground.below(), Direction.UP);
                }
                lastCell[0] = ground;
                Vec3 top = new Vec3(ground.getX() + 0.5, ground.getY() + 1.0, ground.getZ() + 0.5);
                EarthquakeStompVfx.fissureStep(level, player, id(), top, forward, state, opened, index);
                if (index % 2 == 1) {
                    EarthSoundCues.play(level, top, familyPath(), "impact", 0.55f, 0.75f + 0.02f * index);
                }
                AABB box = new AABB(ground.above()).inflate(0.4, 1.0, 0.4);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box,
                        e -> e != player && e.isAlive() && !e.isSpectator())) {
                    if (!struck.add(e.getUUID())) continue;
                    e.hurt(EarthDamage.source(player), damage);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, FISSURE_SLOW_TICKS, 3));
                    e.setDeltaMovement(e.getDeltaMovement().add(forward.scale(0.15)).add(0, 0.3, 0));
                    e.hurtMarked = true;
                    EarthquakeStompVfx.thrown(level, e.position(), state);
                }
            });
        }
        EarthScheduler.schedule(level, beat + CELL_TICKS * steps + 1, () -> {
            session.close();
            if (openedCells[0] == 0 && player.isAlive() && !player.isRemoved()) {
                // Nothing bendable to open (bedrock, air, a refused edit): the same visible fizzle as the
                // siblings; chi and cooldown stay spent (an earth cast never refunds).
                fizzle(player, level);
            }
            BlockPos end = lastCell[0];
            if (end != null && openedCells[0] > 0) {
                EarthquakeStompVfx.fissureEnd(level, player, id(),
                        new Vec3(end.getX() + 0.5, end.getY() + 1.0, end.getZ() + 0.5), level.getBlockState(end.below()));
            }
        });
    }

    private static boolean casterLive(ServerPlayer player) {
        return !player.isRemoved() && player.isAlive();
    }

    private void fizzle(ServerPlayer player, ServerLevel level) {
        EarthquakeStompVfx.fizzle(level, player.position(), EarthFists.groundState(player));
        EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.4f, 0.6f);
    }

    // ------------------------------------------------------------------ charge feedback

    /** Hold feedback: the ground trembles around the planted foot and cracks creep out of the heel. */
    @Override
    public void chargingTick(ServerPlayer player, int ticksHeld) {
        ServerLevel level = player.serverLevel();
        BlockState ground = EarthFists.groundState(player);
        if (ticksHeld == 1) {
            EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.8f, 0.9f);
        } else if (ticksHeld % 16 == 0) {
            EarthSoundCues.play(level, player.position(), familyPath(), "loop", 0.5f, 0.8f);
        }
        Vec3 dir = EarthTargets.horizontalLook(player);
        double reach = Math.min(EarthRules.fissureLength(1f, 1f), 2.0 + ticksHeld / 2.0);
        if (ticksHeld % 3 == 0) {
            LivingEntity target = Targeting.raycastEntity(player, EarthCastContext.range(player, FISSURE_RANGE),
                    e -> e != player.getVehicle());
            if (target != null) {
                Vec3 to = target.position().subtract(player.position());
                Vec3 flat = new Vec3(to.x, 0, to.z);
                if (flat.lengthSqr() > 1.0E-4) {
                    dir = flat.normalize();
                    reach = Math.min(reach, flat.length());
                }
            }
        }
        EarthquakeStompVfx.charging(level, player, id(), player.position(), dir, reach, ground, ticksHeld);
    }
}
