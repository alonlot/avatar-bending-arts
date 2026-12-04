package com.avatarbending.ability.water;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.water.SpoutMath;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.entity.water.WaterConstructs;
import com.avatarbending.entity.water.WaterSpoutConstruct;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.WaterEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * #11 Water Spout (Adept). Canon: <i>water spout / water vortex / water tower</i>; <i>water
 * drill</i>; <i>maelstrom</i>; <i>water slide</i>.
 * <ul>
 *   <li>L: rise on a coiling pillar of water, mobile while raised; hold L: greater height, capped
 *       by available water ({@link SpoutMath}: the source blocks within {@value #COUNT_RADIUS}
 *       blocks around the feet and {@value #COUNT_DOWN} below, plus rain). Too little water is
 *       refused before any chi is spent.</li>
 *   <li>R: water drill - the spinning column projected forward bores through the struck block and
 *       deeper along the axis opposite the face it hit ({@value SpoutMath#DRILL_DEPTH} blocks, no
 *       harder than {@link WaterWorldEdit#DRILL_MAX_HARDNESS}). Each break is a budgeted world edit
 *       with a break event; block entities are never touched and nothing drops.</li>
 *   <li>shift: maelstrom on open water (at least {@value SpoutMath#MAELSTROM_MIN_WATER} source
 *       blocks around the aimed point), pulling entities in.</li>
 * </ul>
 * Every effect lands on the animation's strike beat ({@link WaterStrikes}).
 *
 * <p>Animation reference (spec): both palms describe continuous vertical circles on opposite phase
 * while the hips rotate beneath; the spout coils like a snake around the lower body and lifts it
 * clear of the surface. Aang's first spout; Pakku fighting firebenders during the siege; Unalaq's
 * drill at the spirit portal. Clips in {@link WaterAnimations}; the spout has no scroll image.
 */
public final class WaterSpout extends WaterAbility {
    public static final Spec SPOUT = new Spec("water_spout", AbilityVariant.PRIMARY, 14f, 60, WaterPhase.LIQUID);
    public static final Spec DRILL = new Spec("water_spout_drill", AbilityVariant.MODIFIER, 16f, 60, WaterPhase.LIQUID);
    public static final Spec MAELSTROM = new Spec("water_spout_maelstrom", AbilityVariant.SHIFT, 20f, 120, WaterPhase.LIQUID);
    static final String FAMILY = "water_spout";
    public static final int COUNT_RADIUS = 4;
    public static final int COUNT_DOWN = 4;
    public static final int COUNT_UP = 1;
    public static final double DRILL_RANGE = 12.0;
    public static final double MAELSTROM_REACH = 12.0;
    /** The pool is measured over this many blocks either side of the aimed one. */
    static final int SURFACE_SCAN = 5;
    /** A maelstrom needs this many clear blocks above its surface. */
    static final int OPEN_ABOVE = 2;
    public static final String DENY_TOO_LITTLE_WATER = "message.avatarbending.water.spout_too_little";
    public static final String DENY_NO_MAELSTROM_WATER = "message.avatarbending.water.maelstrom_no_water";
    public static final String DENY_DRILL_NO_BLOCK = "message.avatarbending.water.drill_no_block";

    public WaterSpout(Spec spec) { super(spec); }

    /** The family's three registered instances (L, R, shift), root first (ruling T8-1: not {@code family()}). */
    public static List<WaterAbility> variants() {
        return List.of(new WaterSpout(SPOUT), new WaterSpout(DRILL), new WaterSpout(MAELSTROM));
    }

    /** Only L reads the hold (the height); R and shift are presses. */
    @Override
    public boolean usesCharge() { return variant() == AbilityVariant.PRIMARY; }

    /** Whether {@code player} is in the Avatar State (the taller spout and the travelling tornado). */
    public static boolean inAvatarState(ServerPlayer player) {
        return com.avatarbending.core.BenderData.of(player).resolve().map(d -> d.state().avatar().inAvatarState()).orElse(false);
    }

    /** Water available to lift a spout: nearby source blocks plus rain. */
    public static int availableWater(ServerPlayer player) {
        return availableWaterAt(player.serverLevel(), player.blockPosition());
    }

    /** {@link #availableWater} around the pillar's foot {@code feet} (a raised spout recounts at its base). */
    public static int availableWaterAt(ServerLevel level, BlockPos feet) {
        int water = WaterSources.countWater(level, feet, COUNT_RADIUS, COUNT_DOWN, COUNT_UP);
        if (level.isRainingAt(feet.above())) water += SpoutMath.RAIN_BONUS_WATER;
        return water;
    }

    /**
     * The cast gate's variant-specific refusal (spends nothing): a spout with too little water to
     * rise, a drill with no block in reach, a maelstrom with no open water. {@code null} = allowed.
     */
    @Nullable
    public String refusal(ServerPlayer player, float charge) {
        return switch (variant()) {
            case PRIMARY -> SpoutMath.height(availableWater(player), charge, inAvatarState(player)) <= 0
                    ? DENY_TOO_LITTLE_WATER : null;
            case MODIFIER -> Targeting.lookBlock(player, DRILL_RANGE).getType() != HitResult.Type.BLOCK
                    ? DENY_DRILL_NO_BLOCK : null;
            case SHIFT -> maelstromSpot(player) == null ? DENY_NO_MAELSTROM_WATER : null;
        };
    }

    /** Where a maelstrom turns: the middle of the open water at {@code centre}'s level, and that pool's visible radius. */
    public record Spot(Vec3 centre, double radius) {}

    /** The open water a maelstrom would turn on: the source aimed at, else the nearest in sight; needs open water. */
    @Nullable
    public static Spot maelstromSpot(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(MAELSTROM_REACH)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.SOURCE_ONLY, player));
        BlockPos at = null;
        if (hit.getType() == HitResult.Type.BLOCK && level.getBlockState(hit.getBlockPos()).is(Blocks.WATER)) {
            at = hit.getBlockPos();
        } else {
            BlockPos near = WaterSources.nearestDrawable(player, (int) MAELSTROM_REACH);
            if (near != null && level.getBlockState(near).is(Blocks.WATER)) at = near;
        }
        if (at == null || WaterSources.countWater(level, at, 3, 2, 0) < SpoutMath.MAELSTROM_MIN_WATER) return null;
        if (!openAbove(level, at)) return null; // a whirlpool needs air above it, not a lid or deep water
        // The pool at that level: its sources' centroid and size.
        int n = 0;
        double sx = 0, sz = 0;
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-SURFACE_SCAN, 0, -SURFACE_SCAN), at.offset(SURFACE_SCAN, 0, SURFACE_SCAN))) {
            net.minecraft.world.level.block.state.BlockState s = level.getBlockState(p);
            if (s.is(Blocks.WATER) && s.getFluidState().isSource()) {
                n++;
                sx += p.getX() + 0.5;
                sz += p.getZ() + 0.5;
            }
        }
        Vec3 centre = n > 0 ? new Vec3(sx / n, at.getY() + 0.5, sz / n) : Vec3.atCenterOf(at);
        return new Spot(centre, SpoutMath.maelstromRadius(n));
    }

    /** Open water: the {@value #OPEN_ABOVE} blocks above the spot are air-like (no solid, no liquid). */
    static boolean openAbove(ServerLevel level, BlockPos at) {
        for (int i = 1; i <= OPEN_ABOVE; i++) {
            BlockPos p = at.above(i);
            net.minecraft.world.level.block.state.BlockState s = level.getBlockState(p);
            if (!s.getCollisionShape(level, p).isEmpty() || !s.getFluidState().isEmpty()) return false;
        }
        return true;
    }

    @Override
    protected void run(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        WaterSoundCues.playFamily(level, player.position(), FAMILY, "windup", 0.7f);
        if (!WaterSourceDraw.takeHeldDrawn(this, player)) WaterSourceDraw.playFor(this, player);
        WaterStrikes.onStrike(player, id(), () -> {
            switch (variant()) {
                case PRIMARY -> spout(ctx, power);
                case MODIFIER -> drill(ctx, power);
                case SHIFT -> maelstrom(ctx, power);
            }
        });
    }

    private static void spout(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        boolean avatar = ctx.state().avatar().inAvatarState();
        int height = SpoutMath.height(availableWater(player), charge(ctx), avatar);
        if (height <= 0) return; // the water was gone by the strike
        for (WaterSpoutConstruct old : WaterConstructs.ownedBy(player, WaterSpoutConstruct.class)) {
            if (old.kind() == WaterSpoutConstruct.Kind.SPOUT) old.discard();
        }
        WaterSpoutConstruct spout = WaterConstruct.spawnFor(level, WaterEntities.WATER_SPOUT.get(), player,
                ctx.abilityId(), player.position(), 100 + Math.round(100 * charge(ctx)), WaterPhase.LIQUID, power.scale());
        spout.setupSpout(height, player.getY(), SpoutMath.requestedHeight(charge(ctx), avatar), avatar);
        ctx.vfx().play(WaterSpoutVfx.rise(player.position(), height, WaterPhase.LIQUID));
        WaterSoundCues.playFamily(level, player.position(), FAMILY, "release", 1f);
    }

    /**
     * The bore: from {@code start} along {@code inward}, up to {@link SpoutMath#DRILL_DEPTH} blocks,
     * stopping at the first block the drill may not break (too hard, a fluid, a veto, an exhausted budget).
     */
    public static List<BlockPos> bore(ServerLevel level, ServerPlayer player, BlockPos start, Direction inward,
                               BlockEditBudget budget) {
        List<BlockPos> bored = new ArrayList<>();
        for (int d = 0; d < SpoutMath.DRILL_DEPTH; d++) {
            BlockPos pos = start.relative(inward, d);
            if (!WaterWorldEdit.drillBreak(level, player, pos, budget)) break;
            bored.add(pos);
        }
        return bored;
    }

    private static void drill(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        BlockHitResult hit = Targeting.lookBlock(player, DRILL_RANGE);
        if (hit.getType() != HitResult.Type.BLOCK) return;
        Direction inward = hit.getDirection().getOpposite();
        net.minecraft.world.level.block.state.BlockState faceState = level.getBlockState(hit.getBlockPos());
        List<BlockPos> bored = bore(level, player, hit.getBlockPos(), inward, WaterWorldEdit.budget(SpoutMath.DRILL_DEPTH));
        Vec3 hands = player.getEyePosition().add(player.getLookAngle().scale(0.6)).subtract(0, 0.45, 0);
        Vec3 end = bored.isEmpty() ? hit.getLocation()
                : Vec3.atCenterOf(bored.get(bored.size() - 1)).add(Vec3.atLowerCornerOf(inward.getNormal()).scale(0.5));
        WaterSpoutConstruct bit = WaterConstruct.spawnFor(level, WaterEntities.WATER_SPOUT.get(), player, ctx.abilityId(),
                hands, WaterSpoutConstruct.DRILL_TICKS, WaterPhase.LIQUID, power.scale());
        bit.setupDrill(hands, end);
        for (BlockPos pos : bored) ctx.vfx().play(WaterSpoutVfx.bore(Vec3.atCenterOf(pos)));
        if (!bored.isEmpty()) biteFace(ctx, level, hit, faceState, 0);
        WaterSoundCues.playFamily(level, hit.getLocation(), FAMILY, "release", 1.1f);
        if (!bored.isEmpty()) WaterSoundCues.playFamily(level, hit.getLocation(), FAMILY, "impact", 0.9f);
    }

    /** Ticks between the bursts of grit and dust the drill throws out of its face. */
    public static final int BITE_GAP_TICKS = 2;
    /** How many bursts: the bore reads as a drilling for about half a second. */
    public static final int BITES = 8;

    /** One burst of stone chips and dust at the struck face, re-armed until {@link #BITES} have gone. */
    private static void biteFace(AbilityContext ctx, ServerLevel level, BlockHitResult hit,
                                 net.minecraft.world.level.block.state.BlockState faceState, int n) {
        if (n >= BITES) return;
        Vec3 normal = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
        Vec3 at = hit.getLocation();
        ctx.vfx().play(WaterSpoutVfx.contact(at, normal));
        if (!faceState.isAir()) {
            Vec3 o = at.add(normal.scale(0.15));
            level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(
                    net.minecraft.core.particles.ParticleTypes.BLOCK, faceState), o.x, o.y, o.z, 14, 0.3, 0.3, 0.3, 0.12);
        }
        StrikeTimer.schedule(level, BITE_GAP_TICKS, () -> biteFace(ctx, level, hit, faceState, n + 1));
    }

    private static void maelstrom(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        Spot spot = maelstromSpot(player);
        if (spot == null) return;
        for (WaterSpoutConstruct old : WaterConstructs.ownedBy(player, WaterSpoutConstruct.class)) {
            if (old.kind() == WaterSpoutConstruct.Kind.MAELSTROM) old.discard();
        }
        if (ctx.state().avatar().inAvatarState()) {
            tornado(ctx, power);
            return;
        }
        WaterSpoutConstruct maelstrom = WaterConstruct.spawnFor(level, WaterEntities.WATER_SPOUT.get(), player,
                ctx.abilityId(), spot.centre(), 120, WaterPhase.LIQUID, power.scale());
        maelstrom.setupMaelstrom(spot.radius());
        WaterSoundCues.playFamily(level, spot.centre(), FAMILY, "release", 1f);
    }

    /**
     * The Avatar State's maelstrom: the water stands up as a funnel in front of the bender and travels the way they
     * face, {@link SpoutMath#TORNADO_SPEED} blocks per tick for {@link SpoutMath#TORNADO_TICKS} ticks.
     */
    private static void tornado(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        for (WaterSpoutConstruct old : WaterConstructs.ownedBy(player, WaterSpoutConstruct.class)) {
            if (old.kind() == WaterSpoutConstruct.Kind.TORNADO) old.discard();
        }
        Vec3 look = player.getLookAngle();
        Vec3 heading = new Vec3(look.x, 0, look.z);
        if (heading.lengthSqr() < 1e-6) heading = Vec3.directionFromRotation(0, player.getYRot());
        heading = new Vec3(heading.x, 0, heading.z).normalize();
        Vec3 from = player.position().add(heading.scale(TORNADO_START_AHEAD));
        WaterSpoutConstruct funnel = WaterConstruct.spawnFor(level, WaterEntities.WATER_SPOUT.get(), player,
                ctx.abilityId(), from, SpoutMath.TORNADO_TICKS, WaterPhase.LIQUID, power.scale());
        funnel.setupTornado(from, heading);
        WaterSoundCues.playFamily(level, from, FAMILY, "release", 1.2f);
    }

    /** The funnel rises this far in front of the bender. */
    public static final double TORNADO_START_AHEAD = 1.5;
}
