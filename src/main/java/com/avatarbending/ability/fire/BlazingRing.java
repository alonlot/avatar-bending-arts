package com.avatarbending.ability.fire;

import com.avatarbending.network.ServerVfxEmitter;
import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.core.fire.FirePassives;
import com.avatarbending.entity.fire.BlazingRingFlamesConstruct;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.AnimationClipSet;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.server.DelayedCasts;
import com.avatarbending.sound.FireCues;
import com.avatarbending.sound.FireShouts;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
 * same no-hitting-through-cover rule as Fire Blade and {@code Targeting.cone}). The ring places NO
 * vanilla fire blocks: each ground spot gets a ring-owned {@link BlazingRingFlamesConstruct} that
 * burns for {@link BlazingRingMath#GROUND_FLAME_LIFE_TICKS} ticks and hurts and ignites what stands
 * in it (capped at the ring's point count). Visuals go through the VfxSpec seam ({@link BlazingRingVfx#sweep}); this
 * class imports nothing from the client packages. Sound is layered vanilla (fire spec section 7:
 * {@code entity.blaze.shoot} at 0.7 pitch over {@code block.fire.ambient}).
 *
 * <p><b>Deviations from the plan's draft (labelled):</b>
 * <ul>
 *   <li>the plan swept a 3.5 block SPHERE, which hits a mob flying overhead; this sweeps a low
 *       band (a kick is low);</li>
 *   <li>the plan damaged with {@code playerAttack} and ignited {@code pos.below()} (never air, so no
 *       fire ever appeared); this uses fire-bending damage and stands a ground flame on the air
 *       block resting on the ground;</li>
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
    /** The camp ring's release (the full hold): a calm breathing stance for as long as the ring stands. */
    static final String CAMP_RELEASE_CLIP = "avatarbending:blazing_ring_camp_release";

    /**
     * Seconds into {@code blazing_ring_release} at which the kicking leg is fully extended and the
     * spin well under way: the beat the sweep "lands". The release opens with a 0.3 s chamber (crouch,
     * the leg tucked, the torso wound, the head leading), then snaps out in 3 ticks; the SERVER
     * resolves the sweep (damage, knockback, ground flames) on this beat via {@code DelayedCasts}, and
     * the client holds the cast flare until it. Whole ticks (9). Must match the clip's SWEEP keyframe.
     */
    public static final float STRIKE_SECONDS = FireTimings.BLAZING_RING_STRIKE_SECONDS;
    /** {@link #STRIKE_SECONDS} in server ticks (as {@code AnimationBinding.strikeTicks} rounds it). */
    public static final int STRIKE_TICKS = Math.round(STRIKE_SECONDS * AnimationBinding.TICKS_PER_SECOND);
    /** Same for {@code blazing_ring_sun_warrior_release}: the arm sweep lands overhead after a 0.3 s windup (6 ticks); the
     *  circle is spawned on this beat ({@code DelayedCasts}) and the client holds its flare until it. */
    public static final float SUN_STRIKE_SECONDS = FireTimings.BLAZING_RING_SUN_STRIKE_SECONDS;
    /** {@link #SUN_STRIKE_SECONDS} in server ticks. */
    public static final int SUN_STRIKE_TICKS = Math.round(SUN_STRIKE_SECONDS * AnimationBinding.TICKS_PER_SECOND);

    @Override public String id() { return ID; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.NOVICE; }
    @Override public float chiCost() { return 10f; }
    @Override public int cooldownTicks() { return FireTimings.cooldown(id()); }
    /** A full hold raises the camp ring (radius grows with the hold), so chi is billed for the charge too. */
    @Override public boolean usesCharge() { return true; }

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
        // A full hold plays the calm camp-ring clip instead of the spin kick (the server picks it from its charge).
        animations.registerChargedRelease(root.id(), CAMP_RELEASE_CLIP, BlazingRingCampMath.THRESHOLD);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        if (BlazingRingCampMath.isCampHold(ctx.charge())) {
            campRing(ctx, player, level);
            return;
        }
        // The cast tick settles chi and cooldown (AbilityCaster); the sweep itself waits for the
        // release clip's strike beat, after the chamber. The kicker's position is read THEN.
        // Everything the cast decides (stance/sun/tier scaling, blue fire) is fixed NOW.
        float damage = FireDamage.scale(player, ctx.state(), BlazingRingMath.SWEEP_DAMAGE);
        float flameDamage = FireDamage.scale(player, ctx.state(), BlazingRingMath.GROUND_FLAME_DAMAGE);
        // Blue fire is an opt-in for Masters (Azula's trait): the same FirePassives rule that adds its damage bonus.
        VfxRamp ramp = FirePassives.rampFor(ctx.state());
        DelayedCasts.schedule(player.server, STRIKE_TICKS, player, () -> {
            if (player.isRemoved() || !player.isAlive() || player.serverLevel() != level) return;
            sweep(level, player, damage, flameDamage, ramp);
        });

        // A player-emitter play at cast time is the cast start (R29): it carries the release clip
        // (the client holds the flare itself until the strike beat).
        ctx.vfx().play(BlazingRingVfx.sweep(player.position(), ramp));
    }

    /**
     * The full hold: a stationary breathing ring of fire round the caster's feet, radius 3.5 to 8 with the hold
     * ({@link BlazingRingCampMath}), standing {@value BlazingRingCampMath#LIFE_TICKS} ticks. It appears on the
     * release clip's strike beat, once the caster has risen from the coil into the calm stance.
     */
    private static void campRing(AbilityContext ctx, ServerPlayer player, ServerLevel level) {
        float damage = FireDamage.scale(player, ctx.state(), BlazingRingCampMath.DAMAGE);
        VfxRamp ramp = FirePassives.rampFor(ctx.state());
        double radius = BlazingRingCampMath.radiusFor(ctx.charge());
        DelayedCasts.schedule(player.server, STRIKE_TICKS, player, () -> {
            if (player.isRemoved() || !player.isAlive() || player.serverLevel() != level) return;
            com.avatarbending.entity.fire.CampRingConstruct.spawnRing(player, ctx.abilityId(), player.position(), damage,
                    radius, ramp, BlazingRingCampMath.LIFE_TICKS);
            FireCues.play(level, player, "blazing_ring.charged_cast");
        });
        // No cast-time play on purpose: a cast that emits one would start the ROOT's release clip (the spin kick). With
        // none, the server broadcasts the charged release phase, which plays the camp clip; the ring draws itself.
    }

    /** The kick's effect, on the strike beat: the hurt sweep, the ground flames, the cue and the kiai. */
    private static void sweep(ServerLevel level, ServerPlayer player, float damage, float flameDamage, VfxRamp ramp) {
        Vec3 centre = player.position();
        Vec3 waist = centre.add(0, 0.9, 0);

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

        igniteRing(level, player, centre, waist, flameDamage, ramp);

        // The visible band rolls outward over the next ticks (the cast-time play drew its first radius).
        var emitter = new ServerVfxEmitter(player, new ResourceLocation(ID));
        for (int step = 1; step <= BlazingRingVfx.ROLL_STEPS; step++) {
            int s = step;
            DelayedCasts.schedule(player.server, s * BlazingRingVfx.ROLL_STEP_TICKS, player, () -> {
                if (player.isRemoved() || player.serverLevel() != level) return;
                emitter.playFollowUp(BlazingRingVfx.rollStep(centre, ramp, s));
            });
        }

        // Layered vanilla (fire spec section 7): a blaze shot at 0.7 pitch over a fire flare.
        FireCues.play(level, player, "blazing_ring.cast");
        FireShouts.play(level, player, ID); // the kiai on the signature move
    }

    /**
     * Leaves a ring of lingering ground flames at the edge of the sweep (ring-owned constructs; no
     * vanilla fire block is placed). A spot the caster's waist has no cover-free line to (a wall or
     * pillar between them) is skipped, the same rule the kick's hurt test applies ({@link #canReach}):
     * flames must not appear on the far side of a wall the kick cannot hit through.
     */
    private static void igniteRing(ServerLevel level, ServerPlayer player, Vec3 centre, Vec3 waist,
                                   float flameDamage, VfxRamp ramp) {
        int placed = 0;
        for (double[] p : BlazingRingMath.circlePoints(centre.x, centre.z, BlazingRingMath.SWEEP_RADIUS,
                BlazingRingMath.FIRE_POINTS)) {
            if (placed >= BlazingRingMath.GROUND_FLAME_CAP) break;
            BlockPos spot = groundSpot(level, BlockPos.containing(p[0], centre.y, p[1]));
            if (spot == null) continue;
            if (!clear(level, player, waist, Vec3.atCenterOf(spot))) continue; // behind cover
            BlazingRingFlamesConstruct.spawnFlame(player, new ResourceLocation(ID),
                    new Vec3(p[0], spot.getY(), p[1]), flameDamage, ramp, BlazingRingMath.GROUND_FLAME_LIFE_TICKS);
            placed++;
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
