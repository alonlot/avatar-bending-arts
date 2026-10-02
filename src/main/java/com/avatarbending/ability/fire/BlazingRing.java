package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.core.fire.FirePassives;
import com.avatarbending.entity.fire.FireProjectileConstruct;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.AnimationClipSet;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.FireWorldEdit;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Canon: "blazing rings and arcs / ring of flames" - a full 360 degree low sweeping kick, the body
 * dropping onto the supporting leg (Zuko knocking Azula down; the comet Agni Kai). Fire spec
 * (docs/superpowers/specs/2026-09-17-fire-nation-design.md), ability 5, Novice tier.
 *
 * <p>This is the family root, the spec's <b>L</b>: "spin-kick expanding ring, knockback". It is an
 * INSTANT area effect centred on the caster's feet ({@link BlazingRingMath#inSweep}: within
 * {@value BlazingRingMath#SWEEP_RADIUS} blocks, in a low band from a block under the feet to a block
 * and a half over them). Every creature in it takes {@link BlazingRingMath#SWEEP_DAMAGE} fire damage
 * and, if the hit landed, is thrown outward; a ring of fire is left on the ground at the edge of
 * the sweep. The variant is the spec's <b>R</b>, {@link BlazingRingSunWarrior}: the Sun Warriors'
 * suspended burning circle (a modifier of the same technique, not a separate unlock).
 *
 * <p><b>Rules followed.</b> Damage is {@code FireDamage.source(...)} (type
 * {@code avatarbending:fire_bending}, in {@code minecraft:is_fire}; direct and causing entity are the
 * caster) scaled ONCE by {@code FireDamage.scale}; a refused hit ({@code hurt} false: PvP off, a claim
 * mod, Fire Resistance, a fire-immune mob) gets no knockback either (milestone review M1). Cover
 * matters: a block between the caster's waist and the target stops the sweep for that target (the
 * same no-hitting-through-cover rule as Fire Blade and {@code Targeting.cone}). Ground fire goes
 * through {@code FireWorldEdit.ignite} (vetoable through Forge's place event with the caster as
 * actor, never a block entity, no drops) with the REAL support face and a block budget equal to the
 * ring's point count. Visuals go through the VfxSpec seam ({@link BlazingRingVfx#sweep}); this
 * class imports nothing from the client packages. Sound is layered vanilla (fire spec section 7:
 * {@code entity.blaze.shoot} at 0.7 pitch over {@code block.fire.ambient}).
 *
 * <p><b>Deviations from the plan's draft (labelled):</b>
 * <ul>
 *   <li>the plan swept a 3.5 block SPHERE, which hits a mob flying overhead; this sweeps a low
 *       band (a kick is low);</li>
 *   <li>the plan damaged with {@code playerAttack} and ignited {@code pos.below()} (never air, so no
 *       fire ever appeared); this uses fire-bending damage and ignites the air block on the ground,
 *       through the real support face;</li>
 *   <li>knockback is gated on the hit landing, scaled by the target's knockback resistance, and
 *       cannot divide by zero for a target exactly over the caster;</li>
 *   <li>the plan's ring cap (6 of 16 points) would have burned only one arc of the ring; the cap
 *       equals the point count (12).</li>
 * </ul>
 *
 * <p><b>Animation.</b> Clips {@code blazing_ring_windup} / {@code blazing_ring_release} /
 * {@code blazing_ring_sun_warrior_release}. Pose reference (docs/superpowers/specs/
 * 2026-10-02-animation-pose-reference.md, section 5.2 row 5, rated good): windup FA-11
 * ("Spinning flame kick": figure low, spinning on one hand and foot) and release FA-11, a low
 * 360 degree spin with the kicking leg out and the arms flung wide; the R variant's release uses
 * FA-10 (Sun Warriors' fire circle), see {@link BlazingRingSunWarrior}. The rig is rigid (no knees,
 * no body pitch), so "low and horizontal" is approximated by a crouch (the body dropped, the
 * supporting leg splayed) and the spin by turning the whole body bone a full turn.
 */
public class BlazingRing implements ServerAbility {

    public static final String ID = "avatarbending:blazing_ring";

    static final String WINDUP_CLIP = "avatarbending:blazing_ring_windup";
    static final String RELEASE_CLIP = "avatarbending:blazing_ring_release";
    static final String SUN_RELEASE_CLIP = "avatarbending:blazing_ring_sun_warrior_release";

    /**
     * Seconds into {@code blazing_ring_release} at which the kicking leg is fully extended and the
     * spin well under way: the beat the sweep "lands". Only the CLIENT's effect is held back to
     * this beat; the damage is resolved by the server at the instant of the cast (never delayed).
     * Whole ticks (3).
     */
    public static final float STRIKE_SECONDS = 0.15f;
    /** Same for {@code blazing_ring_sun_warrior_release}: the raised arm arrives (4 ticks). */
    public static final float SUN_STRIKE_SECONDS = 0.2f;

    @Override public String id() { return ID; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.NOVICE; }
    @Override public float chiCost() { return 10f; }
    @Override public int cooldownTicks() { return 30; }

    /**
     * Registers the family (root + Sun Warrior variant) and the animation clips: the ONE call
     * {@code FireAbilities.bootstrap} makes (ruling R-MS).
     *
     * <p>Clip layout (same as Fire Blade): the held ability is the family root, so the windup (the
     * hold pose) is stamped under the root. The release clip depends on which id the cast packet
     * carries: the root's own for the spin kick, and the variant's for the circle (its cast-time
     * flourish is a player-emitter spec stamped with the variant id), so each has its own binding.
     * The root's {@code modifier} slot also names the circle clip.
     */
    public static void register(AbilityRegistry registry, AnimationBinding animations) {
        BlazingRing root = new BlazingRing();
        BlazingRingSunWarrior sun = new BlazingRingSunWarrior();
        registry.register(root);
        registry.register(sun);
        animations.register(root.id(),
                new AnimationClipSet(WINDUP_CLIP, null, RELEASE_CLIP, SUN_RELEASE_CLIP), STRIKE_SECONDS);
        animations.register(sun.id(),
                new AnimationClipSet(WINDUP_CLIP, null, SUN_RELEASE_CLIP, null), SUN_STRIKE_SECONDS);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        Vec3 centre = player.position();
        Vec3 waist = centre.add(0, 0.9, 0);

        // Same stance/sun/tier scaling for every creature this one kick sweeps: computed once.
        float damage = FireDamage.scale(player, ctx.state().getTier(), BlazingRingMath.SWEEP_DAMAGE);
        DamageSource source = FireDamage.source(player);

        double r = BlazingRingMath.SWEEP_RADIUS;
        AABB area = new AABB(centre.x - r, centre.y - BlazingRingMath.SWEEP_BELOW, centre.z - r,
                centre.x + r, centre.y + BlazingRingMath.SWEEP_ABOVE, centre.z + r);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                e -> e.isAlive() && !e.isSpectator() && e != player && !sharesVehicleWith(player, e))) {
            AABB box = target.getBoundingBox();
            if (!BlazingRingMath.inSweep(centre.x, centre.y, centre.z, r,
                    BlazingRingMath.SWEEP_BELOW, BlazingRingMath.SWEEP_ABOVE,
                    box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ)) {
                continue;
            }
            if (!canReach(level, player, waist, target)) continue;
            if (!target.hurt(source, damage)) continue; // refused: no knockback either
            double resistance = target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
            double[] push = BlazingRingMath.knockback(target.getX() - centre.x, target.getZ() - centre.z,
                    BlazingRingMath.SWEEP_KNOCKBACK, BlazingRingMath.SWEEP_LIFT, resistance);
            target.setDeltaMovement(target.getDeltaMovement().add(push[0], push[1], push[2]));
            target.hurtMarked = true; // a player target only receives velocity if it is flagged
        }

        igniteRing(level, player, centre, waist);

        // Master tier kicks in blue fire (R-C): the same FirePassives rule that adds its damage bonus.
        VfxRamp ramp = FirePassives.blueFireUnlocked(ctx.state().getTier()) ? VfxRamp.BLUE_FIRE : VfxRamp.FIRE;
        // A player-emitter play at cast time is the cast start (R29): it carries the release clip.
        ctx.vfx().play(BlazingRingVfx.sweep(centre, ramp));

        // Layered vanilla (fire spec section 7): a blaze shot at 0.7 pitch over a fire flare.
        level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.7f, 0.7f);
        level.playSound(null, player.blockPosition(), SoundEvents.FIRE_AMBIENT, SoundSource.PLAYERS, 0.8f, 0.8f);
    }

    /**
     * Leaves a ring of fire on the ground at the edge of the sweep. A spot the caster's waist has no
     * cover-free line to (a wall or pillar between them) is skipped, the same rule the kick's hurt
     * test applies ({@link #canReach}): fire must not appear on the far side of a wall the kick
     * cannot hit through.
     */
    private static void igniteRing(ServerLevel level, ServerPlayer player, Vec3 centre, Vec3 waist) {
        BlockEditBudget budget = new BlockEditBudget(BlazingRingMath.FIRE_BLOCK_BUDGET);
        for (double[] p : BlazingRingMath.circlePoints(centre.x, centre.z, BlazingRingMath.SWEEP_RADIUS,
                BlazingRingMath.FIRE_POINTS)) {
            BlockPos spot = groundSpot(level, BlockPos.containing(p[0], centre.y, p[1]));
            if (spot == null) continue;
            if (!clear(level, player, waist, Vec3.atCenterOf(spot))) continue; // behind cover
            // The face the fire rests against: the floor under it (UP) - the real support face,
            // which is what Forge's place event derives placedAgainst from.
            Direction face = FireProjectileConstruct.supportFace(level, spot, Direction.UP);
            FireWorldEdit.ignite(level, player, spot, face, budget);
        }
    }

    /**
     * The air block resting on the ground near {@code at}: {@code at} itself, the block above it
     * (the ring point is inside a slab or a step), or the block below it (a one block dip), taking
     * the first that is air with something under it. Null when there is no such block.
     */
    private static BlockPos groundSpot(ServerLevel level, BlockPos at) {
        for (BlockPos pos : new BlockPos[] {at, at.above(), at.below()}) {
            if (level.getBlockState(pos).isAir() && !level.getBlockState(pos.below()).isAir()) return pos;
        }
        return null;
    }

    /** A rider's own mount (or a boat's other passengers) is never kicked by its own rider. */
    private static boolean sharesVehicleWith(ServerPlayer player, Entity other) {
        return other == player.getRootVehicle() || player.isPassengerOfSameVehicle(other);
    }

    /**
     * Whether the caster's waist can reach the target: a collider block clip from the waist to the
     * centre of its box, or to its own eyes, must not hit anything first.
     */
    private static boolean canReach(ServerLevel level, ServerPlayer player, Vec3 from, LivingEntity target) {
        return clear(level, player, from, target.getBoundingBox().getCenter())
                || clear(level, player, from, target.getEyePosition());
    }

    private static boolean clear(ServerLevel level, ServerPlayer player, Vec3 from, Vec3 to) {
        BlockHitResult hit = level.clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.MISS;
    }
}
