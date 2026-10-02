package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.entity.fire.FireMovementConstruct;
import com.avatarbending.entity.fire.FlameChargeConstruct;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.AnimationClipSet;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * Canon: "flame charge / fire dash" - a deep launch crouch, then a rocket forward in a streak of
 * fire. Fire spec (docs/superpowers/specs/2026-09-17-fire-nation-design.md), ability 10, Adept tier:
 * "L: rocket at the target with trail and impact - R: hurl yourself clear backward"; the pose line is
 * "Deep launch crouch, arms flung back, body arrow-straight." This is the family root, the spec's
 * <b>L</b>; the spec's <b>R</b> is {@link FlameChargeRecoil} ("recoiling jet", the MODIFIER variant;
 * learning this root teaches both, ruling R-F). Both are Adept.
 *
 * <p><b>What one cast does.</b> It gives the caster a bounded dash impulse along their aim
 * ({@link FlameChargeMath#dashVelocity}: {@link FlameChargeMath#DASH_SPEED} blocks/tick, the vertical
 * part clamped to a hop, the whole capped at {@link FlameChargeMath#MAX_SPEED}), flags it for the
 * client ({@code hurtMarked = true}, the way vanilla knockback reaches a player instead of being
 * overwritten by the client's own prediction) and starts a {@link FlameChargeConstruct}, an invisible
 * timer that keeps them rocketing for {@link FlameChargeMath#DASH_TICKS} ticks (about 8 blocks) while it
 * lights a trail, hurts what they run into once with fire damage
 * ({@code FireDamage.source(level, construct, player)}, scaled once by {@code FireDamage.scale}; a
 * creature is ignited ONLY if {@code hurt()} accepted the hit, milestone review M1) and ends the
 * dash in an impact burst at a wall, a creature or the end of the run. See the construct's javadoc
 * for the hit, trail and wall rules. Chi, cooldown and tier are enforced by {@code AbilityCaster}
 * before this runs.
 *
 * <p><b>Safety.</b> Every velocity goes through {@link MovementRules} (finite, clamped); a caster who
 * is riding, gliding on an elytra, a spectator, asleep or dead is never launched (the cast does
 * nothing and gives its chi and cooldown back, {@link MovementCast#refund}); casting cancels any other
 * movement effect the caster has running, so two controllers never fight over their velocity; the
 * dash ends at once if the caster dies, disconnects or changes dimension. It cannot be chained for
 * flight: a dash is a horizontal rush for 8 ticks and the cooldown is 2 s.
 *
 * <p><b>Deviations from the plan's draft (all labelled):</b> (1) the plan applied one impulse and
 * damaged whatever stood within 1.5 blocks of the point 8 blocks along the aim, whether or not the
 * caster ever got there, with {@code playerAttack} and an unconditional ignite; here the caster
 * actually runs into things and the damage is fire damage, once per creature, ignition only on a landed
 * hit. (2) The trail is real fire through {@code FireWorldEdit.ignite} (cap
 * {@link FlameChargeMath#TRAIL_BLOCK_CAP}) and a wall impact seeds its fire with the real hit face. (3) A
 * cast that cannot move the caster is refunded.
 *
 * <p>Visuals go through the VfxSpec seam only ({@link FlameChargeVfx}); this class imports nothing from
 * the client packages. Master tier throws blue fire ({@code FirePassives.blueFireUnlocked}). Sound is
 * vanilla (a blaze shot and a firecharge pop, layered in code).
 *
 * <h2>Animation</h2>
 * Clips are registered in {@link #register}; pose reference
 * {@code docs/superpowers/specs/2026-10-02-animation-pose-reference.md} section 5.2 row 10 gives
 * <b>FA-14</b> (a "weak" source: the title-card still of Zuko, deep crouch, both hands pressed forward
 * and low, fire fanning both sides along the ground). Where the still and the Fire spec disagree the
 * SPEC WINS: the spec says "arms flung back" and the still has the arms forward; only the CROUCH
 * matches, so {@code flame_charge_windup} takes the still's deep crouch with the spec's arms thrown
 * back, and {@code flame_charge_release} the spec's "body arrow-straight" (the whole body pitched
 * forward, arms and legs trailing straight back behind it). The still's forward-and-low hands are used
 * where they DO fit: as the recoil variant's pose, where the jets are fired forward from the hands
 * ({@code flame_charge_recoil_release}). Northern Shaolin (master spec 7.1): whole-body rotation, low
 * stances, explosive linear motion. The {@code body} bone's pitch is how the whole player leans (see
 * {@code FireFistsAnimation}'s javadoc: {@code PlayerRendererMixin} pitches the whole model about 0.7
 * blocks up); JSON X is negated by the loader for that one bone, so positive = forward lean. That sign is
 * derived from the loader and vanilla's swimming transform, not seen in game.
 */
public class FlameCharge implements ServerAbility {

    public static final String ID = "avatarbending:flame_charge";

    /** Animation clip ids (assets/avatarbending/player_animation/). */
    public static final String WINDUP_CLIP = "avatarbending:flame_charge_windup";
    public static final String RELEASE_CLIP = "avatarbending:flame_charge_release";
    public static final String RECOIL_RELEASE_CLIP = "avatarbending:flame_charge_recoil_release";

    @Override public String id() { return ID; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.ADEPT; }
    @Override public float chiCost() { return 11f; }
    @Override public int cooldownTicks() { return 40; }

    /**
     * Registers the family root, its recoil variant and the animation clips (ruling R-MS: the one call
     * {@code FireAbilities.bootstrap} makes).
     *
     * <p>Clip layout: the held ability is the family root, so the windup (the crouch) is stamped under
     * the root and shared by both casts; the release clip depends on which id the cast packet carries.
     * Both members emit a cast-time player-emitter spec stamped with THEIR OWN id, so each has its own
     * binding (the root's {@code modifier} slot also names the recoil clip, documenting every pose the
     * family has). No loop clip: Flame Charge does not charge. {@code strikeSeconds} 0: the dash
     * impulse is applied on the server in the cast tick and its flare shows at once; the server never
     * waits for an animation beat.
     */
    public static void register(AbilityRegistry registry, AnimationBinding animations) {
        FlameCharge root = new FlameCharge();
        FlameChargeRecoil recoil = new FlameChargeRecoil();
        registry.register(root);
        registry.register(recoil);
        animations.register(root.id(),
                new AnimationClipSet(WINDUP_CLIP, null, RELEASE_CLIP, RECOIL_RELEASE_CLIP), 0f);
        animations.register(recoil.id(),
                new AnimationClipSet(WINDUP_CLIP, null, RECOIL_RELEASE_CLIP, null), 0f);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        VfxRamp ramp = MovementCast.rampFor(ctx);
        Vec3 look = player.getLookAngle();
        double[] v = FlameChargeMath.dashVelocity(look.x, look.y, look.z);

        // Nothing to move (riding, gliding, spectating...) or nowhere to go (looking straight up or
        // down: no horizontal dash): undo the charge and show a puff, still a cast-time play so the
        // client's windup pose is resolved.
        if (!MovementCast.movable(player) || Math.hypot(v[0], v[2]) < 1e-3) {
            MovementCast.refund(ctx, this);
            ctx.vfx().play(FlameChargeVfx.fizzle(player.position().add(0, 1.0, 0), ramp));
            return;
        }

        // One movement effect at a time: a new dash ends a running jet or dash.
        FireMovementConstruct.cancelMovementOf(player);
        player.setDeltaMovement(v[0], v[1], v[2]);
        player.hurtMarked = true;

        float damage = FireDamage.scale(player, ctx.state().getTier(), FlameChargeMath.IMPACT_DAMAGE);
        FlameChargeConstruct.begin(player, ctx.abilityId(), v, damage, ramp);

        // A player-emitter play at cast time is the cast start (R29): it carries the release clip.
        ctx.vfx().play(FlameChargeVfx.launch(player.position(), new Vec3(v[0], 0, v[2]), ramp));
        level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0f, 0.7f);
        level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.6f, 0.9f);
    }
}
