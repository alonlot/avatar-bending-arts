package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.ChargeClock;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.world.earth.EarthCastContext;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Earth spec ability 3, <b>Earth Wall</b> - canon <i>earth wall</i>. L: a real wall rises out of
 * the ground between the bender and the aim, across the line of sight (3 wide x 3 tall, three
 * blocks ahead; closer when the aim is closer). Hold: taller and wider ({@link EarthRules#wallWidth}
 * / {@link EarthRules#wallHeight}: 5 x 4 at a full hold, up to 7 x 5 at full Jing), and while the
 * key is held the ground along the wall line trembles and starts to grind up ({@link EarthAbility#chargingTick}).
 * The wall is raised with {@link EarthEditSession#raise}: real blocks pushed up out of the ground,
 * conserving material, and it stays. Where the bendable ground is too shallow to push the full
 * height up, the rest is drawn out of a trench on the bender's side of the wall (still conserving).
 * Aimed at an earthbent gate or palace door, the wall's pulse opens it instead (earth spec 4,
 * P-19: gates "opened by earthbending, or not at all").
 *
 * <p>Animation (Hung Gar, pose reference EA-3): from a sunk horse stance with the forearms crossed
 * low in front of the hips, both forearms rise to chest height, palms out, in a hard double bridge -
 * the "iron bridge" block. The wall comes up on that beat ({@link #STRIKE_TICKS} after the cast).
 */
public class EarthWall extends EarthAbility {
    public static final String WINDUP_CLIP = "avatarbending:earth_wall_windup";
    public static final String CHARGE_LOOP_CLIP = "avatarbending:earth_wall_charge_loop";
    public static final String RELEASE_CLIP = "avatarbending:earth_wall_release";
    /** Ticks into the release clip where the double bridge reaches chest height: the wall rises. */
    public static final int STRIKE_TICKS = 8;
    public static final float STRIKE_SECONDS = STRIKE_TICKS / 20f;

    static final double RANGE = 12.0;
    static final int CAP = 160;
    /** Blocks ahead of the feet the wall stands (closer when the aim is closer, never under 2). */
    static final int DISTANCE = 3;
    static final int MIN_DISTANCE = 2;
    /** How far below the knee the wall line looks for ground (steps and dips). */
    static final int GROUND_DEPTH = 5;
    /** Ticks into a hold at which the ground starts grinding up along the line. */
    static final int GRIND_FROM = 10;
    static final int LOOP_SOUND_EVERY = 16;
    /** Follow-up dust curtains (every 2 ticks) after the wall stands. */
    static final int CURTAIN_LINGER = 3;
    /** Ticks between one pair of columns rising and the next pair out from the centre (centre first). */
    public static final int STAGGER_TICKS = 1;

    public EarthWall() {
        super("earth_wall", "earth_wall", AbilityVariant.PRIMARY, MasteryTier.NOVICE, 10f, 40);
    }

    /** Hold L: taller and wider (R-INPUT: hold = PRIMARY cast with charge). */
    @Override
    public boolean usesCharge() {
        return true;
    }

    /** Where the wall stands: its ground columns (centre first, then outward) and its orientation. */
    public record Line(List<BlockPos> columns, Direction along, Direction toCaster) {}

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float release = EarthCastContext.release(player);
        double range = EarthCastContext.range(player, RANGE);
        BlockHitResult hit = Targeting.raycastBlock(player, range);
        if (hit.getType() == HitResult.Type.BLOCK
                && EarthPulses.deliver(level, hit.getBlockPos(), player, EarthPulseKind.WALL)) {
            EarthWallVfx.gate(level, hit.getBlockPos(), level.getBlockState(hit.getBlockPos()));
            EarthSoundCues.play(level, Vec3.atCenterOf(hit.getBlockPos()), familyPath(), "impact", 1.0f, 0.8f);
            return;
        }
        int width = EarthRules.wallWidth(ctx.charge(), release);
        int height = EarthRules.wallHeight(ctx.charge(), release);
        Line line = line(player, level, width, aimDistance(player, range));
        if (line.columns().isEmpty()) {
            EarthWallVfx.fizzle(level, player.position(), groundState(player));
            EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.4f, 0.6f);
            return;
        }
        if (release > 1f) EarthSoundCues.hero(level, player.position(), "earth_release", 1.0f, 1.0f);
        EarthSoundCues.play(level, Vec3.atCenterOf(line.columns().get(0)), familyPath(), "windup", 0.9f,
                EarthRules.held(ctx.charge()) ? 0.8f : 1.0f);
        String id = id();
        EarthScheduler.schedule(level, STRIKE_TICKS, () -> raise(player, level, id, line, height));
    }

    /** On the bridge beat: the wall comes up centre first, each pair of columns {@link #STAGGER_TICKS} later. */
    void raise(ServerPlayer player, ServerLevel level, String abilityId, Line line, int height) {
        if (player.isRemoved() || player.level() != level) return;
        BlockPos centre = line.columns().get(0);
        java.util.TreeMap<Integer, List<BlockPos>> rings = new java.util.TreeMap<>();
        for (BlockPos col : line.columns()) {
            int off = Math.abs((col.getX() - centre.getX()) * line.along().getStepX()
                    + (col.getZ() - centre.getZ()) * line.along().getStepZ());
            rings.computeIfAbsent(off, k -> new ArrayList<>()).add(col);
        }
        int total = line.columns().size();
        for (var ring : rings.entrySet()) {
            Line part = new Line(List.copyOf(ring.getValue()), line.along(), line.toCaster());
            boolean first = ring.getKey() == 0;
            if (first) {
                raiseRing(player, level, abilityId, part, height, centre, total, true);
            } else {
                EarthScheduler.schedule(level, STAGGER_TICKS * ring.getKey(),
                        () -> raiseRing(player, level, abilityId, part, height, centre, total, false));
            }
        }
    }

    /** One ring of the wall (the centre column, or the pair at one distance from it) rises in one journal operation. */
    private void raiseRing(ServerPlayer player, ServerLevel level, String abilityId, Line line, int height,
                           BlockPos centreCol, int total, boolean first) {
        if (player.isRemoved() || player.level() != level) return;
        List<BlockPos> tops = new ArrayList<>();
        List<Integer> heights = new ArrayList<>();
        List<BlockState> states = new ArrayList<>();
        try (EarthEditSession s = EarthWorldEdit.begin(level, player, abilityId, CAP)) {
            for (BlockPos col : line.columns()) {
                if (!s.canBend(col)) continue;
                BlockState state = level.getBlockState(col);
                int got = s.raise(col, Direction.UP, height);
                if (got < height && s.writesAllowed()) {
                    got += topUp(level, s, col, got, height - got, line.toCaster());
                }
                if (got <= 0) continue;
                tops.add(col.above(got));
                heights.add(got);
                states.add(level.getBlockState(col.above(got)).isAir() ? state : level.getBlockState(col.above(got)));
            }
        }
        if (tops.isEmpty()) {
            if (first) {
                EarthWallVfx.fizzle(level, player.position(), groundState(player));
                EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.4f, 0.6f);
            }
            return;
        }
        for (int i = 0; i < tops.size(); i++) {
            BlockPos foot = tops.get(i).below(heights.get(i));
            EarthWallVfx.split(level, foot, line.toCaster(), states.get(i));
            EarthWallVfx.curtain(level, foot, heights.get(i), line.toCaster(), states.get(i), 1f);
            EarthWallVfx.debris(level, tops.get(i), states.get(i));
            liftStandingOn(level, foot, heights.get(i), line.toCaster());
        }
        // The dust hangs on the faces for a moment and debris keeps sloughing off the top.
        for (int k = 1; k <= CURTAIN_LINGER; k++) {
            float strength = 1f - k / (float) (CURTAIN_LINGER + 1);
            EarthScheduler.schedule(level, 2 * k, () -> {
                for (int i = 0; i < tops.size(); i++) {
                    BlockPos foot = tops.get(i).below(heights.get(i));
                    EarthWallVfx.curtain(level, foot, heights.get(i), line.toCaster(), states.get(i), strength);
                    if ((i & 1) == 0) EarthWallVfx.debris(level, tops.get(i), states.get(i));
                }
            });
        }
        if (!first) return;
        EarthWallVfx.footRing(level, Vec3.atCenterOf(centreCol).add(0, 0.55, 0), states.get(0), total);
        EarthWallVfx.baseBurst(level, centreCol, line.along(), line.toCaster(), total, states.get(0));
        EarthSoundCues.play(level, Vec3.atCenterOf(centreCol.above()), familyPath(), "release", 1.0f,
                total > 3 ? 0.8f : 0.95f);
        if (heights.get(0) >= 4) {
            EarthSoundCues.hero(level, Vec3.atCenterOf(centreCol.above()), "earthquake_thud", 0.8f, 1.1f);
        }
    }

    /**
     * Shallow ground: the rest of the column's height is drawn out of the trench on the bender's
     * side (the block in front of the column, then the one under it, and so on) and stacked on
     * the column. Returns the blocks added.
     */
    private static int topUp(ServerLevel level, EarthEditSession s, BlockPos col, int raised, int wanted,
                             Direction toCaster) {
        int added = 0;
        BlockPos trench = col.relative(toCaster);
        for (int depth = 0; depth < GROUND_DEPTH && added < wanted && s.writesAllowed(); depth++) {
            BlockPos src = trench.below(depth);
            if (!s.canBend(src)) break;
            BlockPos dest = col.above(raised + added + 1);
            if (!s.isPlaceable(dest)) break;
            EarthEditSession.Take take = s.take(src, Direction.UP);
            if (take.outcome() != EarthEditSession.Outcome.EDITED) break;
            if (s.place(dest, take.state(), Direction.UP) != EarthEditSession.Outcome.EDITED) {
                s.place(src, take.state(), Direction.UP); // put the earth back where it came from
                break;
            }
            EarthWallVfx.trench(level, src, take.state());
            added++;
        }
        return added;
    }

    /** A wall rising under someone carries them up onto its top (it never buries them). */
    private static void liftStandingOn(ServerLevel level, BlockPos foot, int height, Direction toCaster) {
        AABB cells = new AABB(foot.above()).expandTowards(0, height - 1, 0);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, cells, LivingEntity::isAlive)) {
            if (e instanceof Player p && p.isSpectator()) continue;
            e.teleportTo(e.getX(), foot.getY() + height + 1.0, e.getZ());
            e.setDeltaMovement(e.getDeltaMovement().add(-toCaster.getStepX() * 0.2, 0.25, -toCaster.getStepZ() * 0.2));
            e.hurtMarked = true;
        }
    }

    /** The wall line for {@code width} columns {@code distance} blocks ahead; empty when there is no ground. */
    public static Line line(ServerPlayer player, Level level, int width, int distance) {
        Direction facing = player.getDirection();
        Direction along = facing.getClockWise();
        Vec3 ahead = player.position().add(EarthTargets.horizontalLook(player).scale(distance));
        BlockPos knee = BlockPos.containing(ahead.x, player.getY() + 1.0, ahead.z);
        List<BlockPos> columns = new ArrayList<>();
        int half = width / 2;
        for (int k = 0; k <= half; k++) {
            for (int side : k == 0 ? new int[]{0} : new int[]{-k, k}) {
                BlockPos g = EarthTargets.groundBelow(level, knee.relative(along, side), GROUND_DEPTH);
                if (g != null) columns.add(g);
            }
        }
        return new Line(List.copyOf(columns), along, facing.getOpposite());
    }

    /** Three blocks ahead, or one short of a nearer aimed block or creature, never under two. */
    static int aimDistance(ServerPlayer player, double range) {
        double nearest = DISTANCE + 1;
        BlockHitResult hit = Targeting.raycastBlock(player, range);
        if (hit.getType() == HitResult.Type.BLOCK) nearest = Math.min(nearest, flat(player, hit.getLocation()));
        LivingEntity target = Targeting.raycastEntity(player, DISTANCE + 1);
        if (target != null) nearest = Math.min(nearest, flat(player, target.position()));
        return (int) Math.max(MIN_DISTANCE, Math.min(DISTANCE, Math.floor(nearest) - 1));
    }

    private static double flat(ServerPlayer player, Vec3 at) {
        double dx = at.x - player.getX();
        double dz = at.z - player.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    /**
     * Hold feedback (lane lesson "nothing is visible during the charge"): the ground along the line
     * the wall will stand on trembles, the tremor widens as the hold grows, and late in the hold
     * chips start grinding up out of the seam. Sneaking means the shelter is coming: no wall line.
     */
    @Override
    public void chargingTick(ServerPlayer player, int ticksHeld) {
        if (player.isShiftKeyDown()) return;
        ServerLevel level = player.serverLevel();
        float charge = Math.min(1f, ticksHeld / (float) ChargeClock.MAX_CHARGE_TICKS);
        Line line = line(player, level, EarthRules.wallWidth(charge, 1f), DISTANCE);
        if (line.columns().isEmpty()) return;
        double grind = Math.max(0.0, Math.min(1.0, (ticksHeld - GRIND_FROM) / (double) (ChargeClock.MAX_CHARGE_TICKS - GRIND_FROM)));
        BlockState state = level.getBlockState(line.columns().get(0));
        EarthWallVfx.tremor(level, line.columns(), state, ticksHeld, grind);
        if (ticksHeld == GRIND_FROM || (ticksHeld > GRIND_FROM && ticksHeld % LOOP_SOUND_EVERY == 0)) {
            EarthSoundCues.play(level, Vec3.atCenterOf(line.columns().get(0)), familyPath(), "loop",
                    0.5f + 0.4f * charge, 0.8f + 0.2f * charge);
        }
    }

    static BlockState groundState(ServerPlayer player) {
        BlockPos g = EarthTargets.groundUnder(player, 2);
        BlockState s = g == null ? null : player.level().getBlockState(g);
        return s == null || s.isAir() ? Blocks.DIRT.defaultBlockState() : s;
    }
}
