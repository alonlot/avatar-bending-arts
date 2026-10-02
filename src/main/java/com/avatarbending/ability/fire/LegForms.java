package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.core.fire.FirePassives;
import com.avatarbending.network.ServerVfxEmitter;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.AnimationClipSet;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Canon: "somersault kick / fire dropkick / spiral flare kick / fire bomb" - a backflip with a
 * rising arc, an airborne downward double-leg, a jumping tornado kick (Azula on the drill; Korra vs.
 * Zaheer). Fire spec (docs/superpowers/specs/2026-09-17-fire-nation-design.md), ability 9, Adept
 * tier. The spec lists four inputs for ONE ability; as in the plan, this family has three ids:
 * <ul>
 *   <li><b>this class - the primary (the spec's L, and "jump+L")</b>: the SAME button read two ways
 *       by the caster's own stance. Standing on the ground it is the <b>somersault kick</b>
 *       ({@link #somersaultKick}); already airborne it is the <b>spiral flare kick</b>
 *       ({@link #spiralFlareKick}). The server decides from {@code player.onGround()}, so the client
 *       sends nothing new (and a client lying about it can only choose between the two);</li>
 *   <li>{@link LegFormsDropkick} (R, MODIFIER): the fire dropkick;</li>
 *   <li>{@link LegFormsFireBomb} (shift, SHIFT): the fire bomb.</li>
 * </ul>
 * All three are Adept and the family root is this primary (learning teaches the family). Pure
 * numbers are in {@link LegFormsMath}; helpers in {@link LegFormsSupport}; the look in
 * {@link LegFormsVfx}.
 *
 * <p><b>Rules followed.</b> Damage is {@code FireDamage.source(level, player, player)} scaled ONCE
 * per hit by {@code FireDamage.scale}; a creature is ignited and moved only if {@code hurt()}
 * returned true (milestone review M1: a refused hit - PvP off, a claim mod, a fire-immune mob -
 * gets neither burning nor knockback). Targeting is {@code Targeting.raycastEntity} (nothing behind
 * cover) and, for the sweep, {@code Targeting.sphere} plus a block clip from the body. Visuals go
 * through the VfxSpec seam; sound is vanilla only.
 *
 * <p><b>Deviations from the plan's draft (labelled):</b>
 * <ul>
 *   <li>the plan dealt {@code playerAttack} damage and never ignited; this uses fire-bending damage
 *       and burns what it kicks;</li>
 *   <li>the plan launched a target by ADDING 1.2 to its velocity (stacking, and undone by nothing);
 *       this sets its vertical speed to {@value LegFormsMath#SOMERSAULT_LAUNCH} (never lower than it
 *       had, never stacked) scaled by knockback resistance;</li>
 *   <li>the plan's spiral sweep hit through walls and used an unscaled push of nothing; this needs
 *       a clear line from the body and pushes outward, resistance-scaled, only on a landed hit;</li>
 *   <li>the somersault hops the CASTER up and back ({@code HOP_UP} / {@code HOP_BACK}): canon's
 *       "backflip with rising arc" and the only way the clip's flip is not a spin on the spot. It is
 *       a bounded, one-shot velocity (same height as a normal jump) set server-side with
 *       {@code hurtMarked}, so it cannot be chained into flight (cooldown + chi).</li>
 * </ul>
 *
 * <h2>Animation</h2>
 * Pose reference (docs/superpowers/specs/2026-10-02-animation-pose-reference.md, section 5.2 row
 * 9, rated "partial": no reference shows the backflip itself). WINDUP uses FA-3 (one-leg stance,
 * kicking leg raised, lead arm punched forward at shoulder height, rear fist near the shoulder,
 * torso leaning back about 10 degrees) and FA-13 (airborne, one leg stretched forward, lead fist
 * forward). RELEASE uses FA-12 (high roundhouse, leg up at about 100 degrees, fists at chest and hip,
 * torso leaning back) and FA-13. The rig is rigid (no knees), so "leg up ~100 degrees" is a straight
 * leg at pitch -95. Four release clips, because the same id cannot pose two different kicks:
 * <ul>
 *   <li>{@code leg_forms_release} - the somersault: the whole body turns one backward revolution
 *       about the hips with the kicking leg driven up (FA-12) and the other tucked;</li>
 *   <li>{@code leg_forms_spiral_release} - the airborne tornado kick: one full turn about the
 *       vertical axis, the leg swung out level (FA-12 roundhouse, FA-13 airborne). Its animation
 *       id is {@link #SPIRAL_ANIMATION_ID}, a pseudo id that is NOT an ability: the spiral is the
 *       root's own cast, so its cast-time effect is stamped with this id (see
 *       {@link #spiralFlareKick}) to select the spiral clip instead of the somersault's;</li>
 *   <li>{@code leg_forms_dropkick_release} - see {@link LegFormsDropkick};</li>
 *   <li>{@code leg_forms_fire_bomb_release} - see {@link LegFormsFireBomb}.</li>
 * </ul>
 */
public class LegForms implements ServerAbility {

    public static final String ID = "avatarbending:leg_forms";
    /** Animation-only id of the airborne tornado kick (not an ability, never registered as one). */
    public static final String SPIRAL_ANIMATION_ID = "avatarbending:leg_forms_spiral";

    static final String WINDUP_CLIP = "avatarbending:leg_forms_windup";
    static final String SOMERSAULT_RELEASE_CLIP = "avatarbending:leg_forms_release";
    static final String SPIRAL_RELEASE_CLIP = "avatarbending:leg_forms_spiral_release";
    static final String DROPKICK_RELEASE_CLIP = "avatarbending:leg_forms_dropkick_release";
    static final String FIRE_BOMB_RELEASE_CLIP = "avatarbending:leg_forms_fire_bomb_release";

    /** Seconds into {@code leg_forms_release} at which the kicking leg is fully up (4 ticks). */
    public static final float STRIKE_SECONDS = 0.2f;
    /** Same for {@code leg_forms_spiral_release}: the leg is out level (4 ticks). */
    public static final float SPIRAL_STRIKE_SECONDS = 0.2f;

    @Override public String id() { return ID; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.ADEPT; }
    @Override public float chiCost() { return 9f; }
    @Override public int cooldownTicks() { return 25; }

    /**
     * Registers the family (root + dropkick + fire bomb) and its animation clips: the ONE call
     * {@code FireAbilities.bootstrap} makes (ruling R-MS). The held ability is the family root, so
     * the windup (the hold pose) is shared by all four; each release is looked up by the id stamped
     * on the cast-time effect: the root's own for the somersault, {@link #SPIRAL_ANIMATION_ID} for
     * the airborne kick, and the variants' own ids.
     */
    public static void register(AbilityRegistry registry, AnimationBinding animations) {
        registry.register(new LegForms());
        registry.register(new LegFormsDropkick());
        registry.register(new LegFormsFireBomb());

        animations.register(ID, new AnimationClipSet(WINDUP_CLIP, null, SOMERSAULT_RELEASE_CLIP,
                DROPKICK_RELEASE_CLIP), STRIKE_SECONDS);
        animations.register(SPIRAL_ANIMATION_ID, new AnimationClipSet(WINDUP_CLIP, null, SPIRAL_RELEASE_CLIP, null),
                SPIRAL_STRIKE_SECONDS);
        animations.register(LegFormsDropkick.ID, new AnimationClipSet(WINDUP_CLIP, null, DROPKICK_RELEASE_CLIP, null),
                LegFormsDropkick.STRIKE_SECONDS);
        animations.register(LegFormsFireBomb.ID, new AnimationClipSet(WINDUP_CLIP, null, FIRE_BOMB_RELEASE_CLIP, null),
                LegFormsFireBomb.STRIKE_SECONDS);
    }

    @Override
    public void execute(AbilityContext ctx) {
        if (ctx.player().onGround()) {
            somersaultKick(ctx);
        } else {
            spiralFlareKick(ctx);
        }
    }

    /** Master tier kicks in blue fire (R-C): the same FirePassives rule that adds its damage bonus. */
    static VfxRamp rampFor(AbilityContext ctx) {
        return FirePassives.blueFireUnlocked(ctx.state().getTier()) ? VfxRamp.BLUE_FIRE : VfxRamp.FIRE;
    }

    // ------------------------------------------------------------------------------------------
    // grounded: the somersault kick
    // ------------------------------------------------------------------------------------------

    private void somersaultKick(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();

        // The caster's own mount (and a boat's other passengers) is never the target (Flame Knives' rule).
        LivingEntity target = Targeting.raycastEntity(player, LegFormsMath.SOMERSAULT_REACH,
                e -> !LegFormsSupport.sharesVehicleWith(player, e));
        if (target != null) {
            float damage = FireDamage.scale(player, ctx.state().getTier(), LegFormsMath.SOMERSAULT_DAMAGE);
            if (target.hurt(FireDamage.source(level, player, player), damage)) {
                target.setSecondsOnFire(LegFormsMath.SOMERSAULT_IGNITE_SECONDS);
                Vec3 v = target.getDeltaMovement();
                // "Launches enemy skyward": the vertical speed is SET (see LegFormsMath.launchY).
                target.setDeltaMovement(v.x, LegFormsMath.launchY(v.y, LegFormsMath.SOMERSAULT_LAUNCH,
                        LegFormsSupport.resistanceOf(target)), v.z);
                target.hurtMarked = true; // a player target only receives velocity if it is flagged
            }
        }

        // The caster's own backflip hop, after the kick has been aimed (it moves them back).
        double[] hop = LegFormsMath.somersaultHop(player.getYRot());
        player.setDeltaMovement(hop[0], hop[1], hop[2]);
        player.hurtMarked = true;

        Vec3 facing = horizontalFacing(player);
        // A player-emitter play at cast time is the cast start (R29): it carries the release clip.
        ctx.vfx().play(LegFormsVfx.somersault(player.position(), facing, rampFor(ctx)));

        level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.8f, 1.3f);
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.6f, 1.2f);
    }

    // ------------------------------------------------------------------------------------------
    // airborne: the spiral flare kick
    // ------------------------------------------------------------------------------------------

    private void spiralFlareKick(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        Vec3 centre = player.position().add(0, 0.9, 0);

        float damage = FireDamage.scale(player, ctx.state().getTier(), LegFormsMath.SPIRAL_DAMAGE);
        DamageSource source = FireDamage.source(level, player, player);
        for (LivingEntity target : Targeting.sphere(level, centre, LegFormsMath.SPIRAL_RADIUS, player)) {
            if (LegFormsSupport.sharesVehicleWith(player, target)) continue;
            if (!LegFormsSupport.canReach(level, player, centre, target)) continue;
            if (!target.hurt(source, damage)) continue; // refused: no burning, no knockback either
            target.setSecondsOnFire(LegFormsMath.SPIRAL_IGNITE_SECONDS);
            LegFormsSupport.shove(target, LegFormsMath.outwardPush(target.getX() - centre.x, target.getZ() - centre.z,
                    LegFormsMath.SPIRAL_KNOCKBACK, LegFormsMath.SPIRAL_LIFT, LegFormsSupport.resistanceOf(target)));
        }

        // Stamped with the spiral's animation id, not the root's: the client picks the release clip
        // from the id on the cast-time effect, and the root's clip is the somersault.
        new ServerVfxEmitter(player, new ResourceLocation(SPIRAL_ANIMATION_ID))
                .play(LegFormsVfx.spiral(centre, rampFor(ctx)));

        level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0f, 1.6f);
        level.playSound(null, player.blockPosition(), SoundEvents.FIRE_AMBIENT, SoundSource.PLAYERS, 0.7f, 1.2f);
    }

    /** The caster's horizontal facing as a unit vector (Minecraft yaw 0 = +Z). */
    static Vec3 horizontalFacing(ServerPlayer player) {
        double yaw = Math.toRadians(player.getYRot());
        return new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
    }
}
