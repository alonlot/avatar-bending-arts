package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.FireWorldEdit;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Canon: "fire fists / fire jabs" — jabs and punches produce miniature fireballs and missiles
 * of flame, and can be charged for a larger, slower burst.
 * Spec: docs/superpowers/specs/2026-09-17-fire-nation-design.md, ability 1.
 *
 * <p>Visuals now go through the Plan 1B VfxSpec seam ({@link AbilityContext#vfx()}): this class
 * only ever describes the effect it wants, as data ({@link #describeCast}: a generic
 * {@link VfxSpec} of a LINE ember emitter, an impact SPHERE burst, an arced ribbon and a heat
 * source - Plan 1D task F3) and never touches
 * {@code VfxConfig}, {@code AvatarPostChain}, {@code FlameParticleOptions} or any renderer -
 * those are all client-only concerns, decided per-viewer by
 * {@code com.avatarbending.client.vfx.ClientVfxHandler} on the other end of the packet
 * {@code ServerVfxEmitter} sends. This class must stay free of any {@code client}-package
 * import; a dedicated server loads this class to run the ability, and Plan 1B's Amendment 1
 * review caught an earlier draft that called those client-only classes directly here, which is
 * a guaranteed {@code NoClassDefFoundError} the first time any player casts on a dedicated
 * server.
 *
 * <p>Damage is fire damage via {@link FireDamage#source(ServerPlayer)} (Plan 1D Amendment 1),
 * not {@code playerAttack}: the hit and the ignition now agree that this is fire, so Fire
 * Resistance negates both and fire-immune mobs (blazes, magma cubes, wither skeletons) ignore
 * both. This is the reference pattern every later fire ability follows.
 */
public class FireFists implements ServerAbility {
    private static final double RANGE = 18.0;
    private static final float BASE_DAMAGE = 3.0f;
    private static final float CHARGED_DAMAGE = 9.0f;
    private static final int BASE_IGNITE_SECONDS = 3;
    private static final int BASE_TRAIL_PARTICLES = 6;
    private static final int IMPACT_BASE_PARTICLES = 8;
    private static final int EMBER_LIFE_TICKS = 20;
    private static final int RIBBON_LIFE_TICKS = 8;
    private static final float RIBBON_WIDTH = 0.35f;
    private static final int RIBBON_POINTS = 5;
    /** Block cap for one cast (master spec 5.4): the charged 3x3x3 ignite volume, 27 positions. */
    private static final int IGNITE_BUDGET = 27;

    @Override public String id() { return "avatarbending:fire_fists"; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.NOVICE; }
    @Override public float chiCost() { return 6f; }
    @Override public int cooldownTicks() { return 8; }

    /**
     * The trail's BASE particle count for this charge - decided server-side, before quality
     * (Plan 1B amendment B). Quality is a per-viewer client setting: each client scales this with
     * {@code VfxQuality.scaleParticles}. Static and pure so it is unit-testable.
     */
    public static int particleCountFor(float charge) {
        float c = Math.max(0f, Math.min(1f, charge));
        return BASE_TRAIL_PARTICLES + Math.round(c * BASE_TRAIL_PARTICLES);
    }

    /**
     * Fire Fists' look as data (Plan 1D task F3). Pure apart from {@link Vec3}, so unit-testable.
     * Re-expresses the Plan 1B {@code FlameTrail} look through the generic description:
     * <ul>
     *   <li>a LINE of flame embers from the eye to the impact point (base count
     *       {@link #particleCountFor}, +-0.015 jitter, drifting along the punch at 0.02 b/t);</li>
     *   <li>only when a living target was hit, a SPHERE burst (radius 0.1, 8 base) at the impact;</li>
     *   <li>a ribbon along its own gently arced points (amendment D - no longer three collinear
     *       points), lifting up to 0.3 blocks at mid-flight;</li>
     *   <li>a heat source at the impact point.</li>
     * </ul>
     * A zero-length punch (eye inside the impact point) skips the line and ribbon.
     */
    public static VfxSpec describeCast(Vec3 eye, Vec3 impactPoint, float charge, boolean hitTarget) {
        float c = Math.max(0f, Math.min(1f, charge));
        VfxSpec.Builder spec = VfxSpec.builder();
        double distance = impactPoint.distanceTo(eye);
        if (distance > 1.0e-4) {
            spec.emitter(VfxSpec.Emitter.line(eye, impactPoint)
                    .count(particleCountFor(c))
                    .radius(0.015f)
                    .speed(0.02f)
                    .scale(0.7f + c * 0.5f)
                    .lifetime(EMBER_LIFE_TICKS)
                    .ramp(VfxRamp.FIRE));
            spec.ribbon(new VfxSpec.Ribbon(
                    VfxSpec.Ribbon.arc(eye, impactPoint, Math.min(0.3, distance * 0.03), RIBBON_POINTS),
                    RIBBON_WIDTH, RIBBON_LIFE_TICKS, VfxRamp.FIRE, 0.8f + c * 0.2f));
        }
        if (hitTarget) {
            spec.emitter(VfxSpec.Emitter.sphere(impactPoint, 0.1f)
                    .count(IMPACT_BASE_PARTICLES)
                    .speed(0.02f)
                    .scale(1.2f + c * 0.6f)
                    .lifetime(EMBER_LIFE_TICKS)
                    .ramp(VfxRamp.FIRE));
        }
        // A fire jab is hot at its tip whether or not a living target was hit.
        spec.heat(impactPoint, 0.3f + c * 0.4f);
        return spec.build();
    }

    @Override
    public void execute(AbilityContext ctx) {
        var player = ctx.player();
        ServerLevel level = player.serverLevel();
        float charge = Math.max(0f, Math.min(1f, ctx.charge()));

        Vec3 eye = player.getEyePosition();
        BlockHitResult hit = Targeting.lookBlock(player, RANGE);
        Vec3 end = hit.getLocation();

        level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE,
                SoundSource.PLAYERS, 0.8f, 1.2f - charge * 0.4f);

        // Fire affects the world: the impact point ignites, per master spec 5.4. Unchanged from
        // Plan 1A - this task only touches rendering.
        igniteAt(level, player, hit, charge);

        LivingEntity target = Targeting.raycastEntity(player, RANGE);
        boolean hitTarget = target != null;
        Vec3 impactPoint = end;
        if (target != null) {
            float damage = BASE_DAMAGE + (CHARGED_DAMAGE - BASE_DAMAGE) * charge;
            // Real fire damage (avatarbending:fire_bending, in minecraft:is_fire): Fire
            // Resistance and fire-immune mobs ignore it, agreeing with setSecondsOnFire below.
            target.hurt(FireDamage.source(player), damage);
            target.setSecondsOnFire(BASE_IGNITE_SECONDS + (int) (charge * 4));
            impactPoint = new Vec3(target.getX(),
                    target.getY() + target.getBbHeight() * 0.5, target.getZ());
        }

        // I-5 fix: the trail must terminate at the nearer of the block hit and the entity hit,
        // not always at the block hit (which is the block hit or max range - 18 blocks - even
        // when a much closer mob was punched). Targeting.raycastEntity already bounds its search
        // to no further than the block hit, so impactPoint (the entity's centre when hitTarget,
        // otherwise the block hit itself) is always the nearer of the two - passing it as both
        // the trail endpoint and the impact-burst point makes the ember trail/ribbon stop exactly
        // where the burst is drawn, instead of shooting through the mob and out the far side.
        // Gameplay (damage/ignite/hit detection above) is untouched - only these VfxSpec values
        // change.
        ctx.vfx().play(describeCast(eye, impactPoint, charge, hitTarget));
    }

    /**
     * Sets the impact point alight. When charged past half, this scans a full 3x3x3 cube of
     * block positions centered on the impact point (radius 1 in every axis, not a flat 3x3
     * plane) - {@link BaseFireBlock#canBePlacedAt} then filters that cube down to only the
     * positions that actually have solid support, so in practice far fewer than 27 blocks
     * ever ignite. Goes through Forge's place event with the bending player as actor, so
     * claim mods and spawn protection veto it exactly as they veto flint and steel
     * (master spec 5.4).
     *
     * <p>The seed position is derived from the hit face, not the raw hit point: a
     * {@link BlockHitResult}'s location sits exactly on the surface of the block it hit, so
     * flooring it with {@link BlockPos#containing} lands back inside that same solid block
     * whenever the ray travelled in a positive axis direction (looking at a wall on +Z, a
     * ceiling on +Y, and so on - see the C-1 review finding). Stepping off the hit block in
     * the direction of the hit face always lands in the air pocket the ray actually grazed.
     */
    private static void igniteAt(ServerLevel level, ServerPlayer player, BlockHitResult hitResult,
                                  float charge) {
        BlockPos seed = hitResult.getType() == HitResult.Type.MISS
                ? BlockPos.containing(hitResult.getLocation())
                : hitResult.getBlockPos().relative(hitResult.getDirection());
        Direction placeFace = hitResult.getType() == HitResult.Type.MISS
                ? Direction.UP
                : hitResult.getDirection();
        int radius = charge > 0.5f ? 1 : 0; // radius 1 => full 3x3x3 volume, support-filtered below
        BlockEditBudget budget = new BlockEditBudget(IGNITE_BUDGET);

        for (BlockPos pos : BlockPos.betweenClosed(seed.offset(-radius, -radius, -radius),
                                                   seed.offset(radius, radius, radius))) {
            // The shared vetoable routine (Plan 1D task F2): air + support check, block-entity
            // and unbendable guard, budget, capture -> set -> place event -> restore on veto.
            // Each position reports the face it actually sits against (M3): the hit face only
            // describes the seed; a scan position one block off the wall rests on the floor.
            BlockPos target = pos.immutable();
            FireWorldEdit.ignite(level, player, target, supportFace(level, target, placeFace), budget);
        }
    }

    /**
     * The face a fire at {@code pos} is placed against, for the place event's
     * {@code placedAgainst} ({@code pos.relative(face.getOpposite())}): the hit face when the
     * block behind it is real support (always true for the seed itself), otherwise UP when the
     * block below supports it (fire on the ground), otherwise the first direction whose
     * opposite neighbour does. Fire just placed earlier in this same scan is not support.
     * Falls back to the hit face (the position then has no support and {@code canBePlacedAt}
     * rejects it anyway).
     */
    private static Direction supportFace(ServerLevel level, BlockPos pos, Direction hitFace) {
        if (isSupport(level, pos.relative(hitFace.getOpposite()))) return hitFace;
        if (isSupport(level, pos.below())) return Direction.UP;
        for (Direction d : Direction.values()) {
            if (isSupport(level, pos.relative(d.getOpposite()))) return d;
        }
        return hitFace;
    }

    private static boolean isSupport(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !state.isAir() && !(state.getBlock() instanceof BaseFireBlock);
    }
}
