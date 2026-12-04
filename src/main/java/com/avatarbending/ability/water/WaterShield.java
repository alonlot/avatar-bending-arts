package com.avatarbending.ability.water;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.water.BigWaterRules;
import com.avatarbending.core.water.CrashWaveRules;
import com.avatarbending.core.water.ShieldMath;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.entity.water.WaterConstructs;
import com.avatarbending.entity.water.WaterWardConstruct;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.registry.WaterEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * #4 Water Shield (Novice). Canon: <i>water wall / water shield</i>; <i>water sphere shield</i>;
 * <i>ice wall</i>.
 * <ul>
 *   <li>L hold: a compressed disc of water tracks the crosshair and deflects projectiles
 *       ({@link WaterWardConstruct}). Compression is the hold, and the canon caveat is a mechanic:
 *       an uncompressed (tapped) shield blocks little - it only slows what comes through
 *       ({@link ShieldMath}). The hold also sustains it (2 to 6 seconds). Every block or
 *       deflection opens the push-and-pull window (spec 2.1): the next offensive water cast costs
 *       less and hits harder.</li>
 *   <li>R: freeze it into a <b>standing ice wall</b> placed in the world - real ice blocks, 3 wide
 *       and 3 high (5 wide when the moon swells the bender's water), set where the disc stood or
 *       three blocks ahead, across the line of sight. Each block is a budgeted world edit with a
 *       place event, never inside a creature, and melts on the D2 timer (fast in the desert).
 *       The freeze is audible on every press (spec 7).</li>
 *   <li>shift: the water sphere shield enclosing the bender, turning attacks from every side. A second tap while it
 *       stands lets it go (round-2 item 09): the bands drop and a ring wave runs out to 8 blocks, shoving everyone it
 *       passes outward once ({@link CrashWaveRules}); allies and the caster are spared.</li>
 * </ul>
 * Water is not used up: the shield is pulled from the source in reach (the gate requires one).
 *
 * <p>Animation (spec): <b>Grasp Sparrow's Tail, Ward-off Left (P'eng, Tso)</b> - left forearm rises
 * across the body palm-inward, right palm settles low at the hip, 70% of the weight on the rear
 * leg; the parry is a circle, never a flat block. Katara against Zuko. Keyed from the scroll WS-2
 * fig 5 -> figs 6-7 (R-T1-9): the rear-weighted fig 5 is only the setup, the finished Ward-off is
 * front-weighted (pose doc discrepancy). Clips in {@link WaterAnimations}.
 */
public final class WaterShield extends WaterAbility {
    public static final Spec DISC = new Spec("water_shield", AbilityVariant.PRIMARY, 6f, 20, WaterPhase.LIQUID);
    public static final Spec ICE_WALL = new Spec("water_shield_ice_wall", AbilityVariant.MODIFIER, 12f, 60, WaterPhase.ICE);
    public static final Spec SPHERE = new Spec("water_shield_sphere", AbilityVariant.SHIFT, 12f, 80, WaterPhase.LIQUID);
    static final String FAMILY = "water_shield";
    /** The wall rises this many blocks ahead when no disc is standing. */
    public static final int WALL_DISTANCE = 3;
    public static final int WALL_HEIGHT = 3;
    /** A frozen disc sets this far beyond where it floated (along the facing). */
    public static final double DISC_TO_WALL = 1.2;
    /** A full moon (construct scale at or above this) widens the wall to five. */
    public static final float WIDE_WALL_SCALE = 1.5f;

    public WaterShield(Spec spec) { super(spec); }

    /** The family's three registered instances (L, R, shift), root first (ruling T8-1: not {@code family()}). */
    public static List<WaterAbility> variants() {
        return List.of(new WaterShield(DISC), new WaterShield(ICE_WALL), new WaterShield(SPHERE));
    }

    /** Only the disc reads the hold (its compression); R and shift are presses. */
    @Override
    public boolean usesCharge() { return variant() == AbilityVariant.PRIMARY; }

    @Override
    protected void run(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        boolean release = variant() == AbilityVariant.SHIFT && releasable(player);
        WaterSoundCues.playFamily(level, player.position(), FAMILY, "windup", 0.7f);
        // Spec 7: the freeze is audible on every R press.
        if (variant() == AbilityVariant.MODIFIER) WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.ICE_FREEZE, 1f);
        // Where the shield's water comes from: the disc (and the curtain next to a lake) and the sphere draw it during
        // the windup, to the hands, arriving on the strike beat. A second cast that topples a curtain draws nothing.
        if ((variant() == AbilityVariant.SHIFT && !release) || (variant() == AbilityVariant.PRIMARY && !toppling(player))) {
            if (!(variant() == AbilityVariant.PRIMARY && WaterSourceDraw.takeHeldDrawn(this, player))) WaterSourceDraw.playFor(this, player);
        }
        // The ward rises (or the wall sets) on the Ward-off's strike beat, not before the arm moves.
        WaterStrikes.onStrike(player, id(), () -> {
            switch (variant()) {
                case PRIMARY -> disc(ctx, power);
                case MODIFIER -> iceWall(ctx, power);
                case SHIFT -> { if (release) releaseSphere(ctx, power); else sphere(ctx, power); }
            }
        }, refundOnDrop(ctx));
    }

    /**
     * Round-2 item 09: a standing sphere is released by a second tap, which costs nothing and ignores the cooldown (the
     * caster treats it like a toggle-off). A sphere that has only just formed is not released by the press that made it.
     */
    @Override
    public boolean isToggleOff(ServerPlayer player) {
        return variant() == AbilityVariant.SHIFT && releasable(player);
    }

    static boolean releasable(ServerPlayer player) {
        for (WaterWardConstruct w : WaterConstructs.ownedBy(player, WaterWardConstruct.class)) {
            if (w.kind() == WaterWardConstruct.Kind.SPHERE && w.tickCount >= RELEASE_MIN_AGE) return true;
        }
        return false;
    }

    /** The sphere must have stood this many ticks before a second tap releases it. */
    public static final int RELEASE_MIN_AGE = 10;

    static boolean toppling(ServerPlayer player) {
        for (WaterWardConstruct w : WaterConstructs.ownedBy(player, WaterWardConstruct.class)) {
            if (w.isStanding()) return true;
        }
        return false;
    }

    private static void disc(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        // Round-2 item 13: a second cast topples a standing curtain at once; next to a large source the wall is a curtain.
        for (WaterWardConstruct w : WaterConstructs.ownedBy(player, WaterWardConstruct.class)) {
            if (w.isStanding() && w.topple()) return;
        }
        if (WaterSources.isLargeSource(level, player.blockPosition())) {
            curtain(ctx, power);
            return;
        }
        dismiss(player, WaterWardConstruct.Kind.DISC);
        float compression = charge(ctx);
        Vec3 at = player.getEyePosition().add(player.getLookAngle().scale(ShieldMath.DISC_DISTANCE))
                .subtract(0, ShieldMath.DISC_DROP, 0);
        WaterWardConstruct disc = WaterConstruct.spawnFor(level, WaterEntities.WATER_WARD.get(), player,
                ctx.abilityId(), at, ShieldMath.discLifeTicks(compression), WaterPhase.LIQUID, power.scale());
        disc.setup(WaterWardConstruct.Kind.DISC, compression, 1);
        WaterSoundCues.playFamily(level, at, FAMILY, "release", 0.6f + 0.3f * compression);
        ctx.vfx().play(WaterWardVfx.forming(at, disc.radius(), WaterPhase.LIQUID));
    }

    /**
     * Round-2 item 13: next to 20+ water blocks the water shield raises a standing wall of water
     * {@link BigWaterRules#CURTAIN_HEIGHT} tall and {@link BigWaterRules#CURTAIN_WIDTH} wide
     * {@link BigWaterRules#CURTAIN_DISTANCE} blocks ahead. It topples forward on a second cast within
     * {@link BigWaterRules#TOPPLE_WINDOW_TICKS} ticks, or by itself after {@link BigWaterRules#STAND_TICKS}, crashing on
     * everything in a 5 x 6 area and running on as a foam flood ({@link WaterWardConstruct.Kind#CURTAIN}).
     */
    private static void curtain(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        dismiss(player, WaterWardConstruct.Kind.DISC);
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        Vec3 dir = flat.lengthSqr() < 1e-9 ? Vec3.directionFromRotation(0, player.getYRot()) : flat.normalize();
        Vec3 at = player.position().add(dir.scale(BigWaterRules.CURTAIN_DISTANCE));
        double floor = com.avatarbending.entity.water.WaterProjectileConstruct.floorAt(level, at.x, player.getY() + 0.3, at.z);
        double y = Double.isFinite(floor) && Math.abs(floor - player.getY()) <= 2.5 ? floor : player.getY();
        Vec3 base = new Vec3(at.x, y, at.z);
        WaterWardConstruct wall = WaterConstruct.spawnFor(level, WaterEntities.WATER_WARD.get(), player, ctx.abilityId(),
                base, BigWaterRules.RISE_TICKS + BigWaterRules.STAND_TICKS + BigWaterRules.TOPPLE_TICKS
                        + BigWaterRules.SPREAD_TICKS + 30, WaterPhase.LIQUID, power.scale());
        wall.setup(WaterWardConstruct.Kind.CURTAIN, 1f, 1);
        wall.face(dir);
        WaterSoundCues.playFamily(level, base, FAMILY, "release", 1f);
        ctx.vfx().play(WaterWardVfx.forming(base.add(0, 1.5, 0), 2.5, WaterPhase.LIQUID));
    }

    /**
     * Round-2 item 09: the second tap lets the sphere go. Its bands drop and a ring wave runs out along the ground
     * ({@link WaterWardConstruct.Kind#CRASH}); returns false when no sphere stands.
     */
    private static boolean releaseSphere(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        WaterWardConstruct standing = null;
        for (WaterWardConstruct w : WaterConstructs.ownedBy(player, WaterWardConstruct.class)) {
            if (w.kind() == WaterWardConstruct.Kind.SPHERE && w.tickCount >= RELEASE_MIN_AGE) standing = w;
        }
        if (standing == null) return false;
        Vec3 centre = standing.position();
        standing.discard();
        WaterWardConstruct wave = WaterConstruct.spawnFor(level, WaterEntities.WATER_WARD.get(), player, ctx.abilityId(),
                player.position(), CrashWaveRules.DURATION_TICKS + 12, WaterPhase.LIQUID, power.scale());
        wave.setup(WaterWardConstruct.Kind.CRASH, 1f, 1);
        wave.startCrash();
        ctx.vfx().play(WaterWardVfx.bandsDrop(centre, ShieldMath.SPHERE_RADIUS));
        return true;
    }

    private static void sphere(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        dismiss(player, WaterWardConstruct.Kind.SPHERE);
        Vec3 at = player.position().add(0, 1, 0);
        WaterWardConstruct sphere = WaterConstruct.spawnFor(level, WaterEntities.WATER_WARD.get(), player,
                ctx.abilityId(), at, ShieldMath.SPHERE_LIFE, WaterPhase.LIQUID, power.scale());
        sphere.setup(WaterWardConstruct.Kind.SPHERE, 1f, 1);
        WaterSoundCues.playFamily(level, at, FAMILY, "release", 0.9f);
        ctx.vfx().play(WaterWardVfx.forming(at, ShieldMath.SPHERE_RADIUS, WaterPhase.LIQUID));
    }

    /** One shape of each kind at a time: a new disc replaces the old disc. */
    private static void dismiss(ServerPlayer player, WaterWardConstruct.Kind kind) {
        for (WaterWardConstruct old : WaterConstructs.ownedBy(player, WaterWardConstruct.class)) {
            if (old.kind() == kind) old.discard();
        }
    }

    private static void iceWall(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.ICE_FREEZE, 0.7f); // the set
        Direction facing = Direction.fromYRot(player.getYRot());
        BlockPos base = null;
        // "Freeze IT": a standing disc drops and sets into the wall where it stands, one step out
        // (the disc floats 1.8 blocks from the eye; the wall must not press against the bender).
        Vec3 out = Vec3.atLowerCornerOf(facing.getNormal());
        for (WaterWardConstruct disc : WaterConstructs.ownedBy(player, WaterWardConstruct.class)) {
            if (disc.kind() != WaterWardConstruct.Kind.DISC) continue;
            if (base == null) {
                Vec3 at = disc.position().add(out.scale(DISC_TO_WALL));
                base = BlockPos.containing(at.x, player.getY(), at.z);
            }
            disc.discard();
        }
        if (base == null || base.distManhattan(player.blockPosition()) < 2) {
            base = player.blockPosition().relative(facing, WALL_DISTANCE);
        }
        base = ground(level, base);
        int half = power.scale() >= WIDE_WALL_SCALE ? 2 : 1;
        BlockEditBudget budget = WaterWorldEdit.budget((2 * half + 1) * WALL_HEIGHT);
        List<BlockPos> placed = new ArrayList<>();
        Direction along = facing.getClockWise();
        for (int w = -half; w <= half; w++) {
            for (int h = 0; h < WALL_HEIGHT; h++) {
                BlockPos pos = base.relative(along, w).above(h);
                if (occupied(level, pos)) continue; // never entomb a creature
                if (WaterWorldEdit.placeIce(level, player, pos, facing.getOpposite(), budget, power.freeze(), false,
                        WaterWorldEdit.NO_CAP)) {
                    placed.add(pos);
                }
            }
        }
        if (!placed.isEmpty()) {
            ctx.vfx().play(WaterWardVfx.iceWall(placed, Vec3.atLowerCornerOf(facing.getOpposite().getNormal())));
            WaterSoundCues.playFamily(level, Vec3.atCenterOf(base), FAMILY, "release", 1f);
        }
    }

    /**
     * The wall stands on the ground: from {@code pos} it steps down (up to 2) through air onto the
     * first solid floor, or up (up to 2) out of a bank it was aimed into.
     */
    static BlockPos ground(ServerLevel level, BlockPos pos) {
        BlockPos p = pos;
        for (int i = 0; i < 2 && open(level.getBlockState(p)) && open(level.getBlockState(p.below())); i++) p = p.below();
        for (int i = 0; i < 2 && !open(level.getBlockState(p)); i++) p = p.above();
        return p;
    }

    private static boolean open(BlockState s) {
        return s.isAir() || s.canBeReplaced();
    }

    private static boolean occupied(ServerLevel level, BlockPos pos) {
        return !level.getEntitiesOfClass(LivingEntity.class, new AABB(pos), LivingEntity::isAlive).isEmpty();
    }
}
