package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.primitive.Targeting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Canon: "fire dropkick" - an airborne downward double-leg kick. Fire spec, ability 9, the spec's
 * <b>R</b> of Leg Forms: a MODIFIER variant of the family root {@code avatarbending:leg_forms}
 * (chosen by holding the modifier key on release, ruling R-INPUT), still Adept, not a separate
 * unlock.
 *
 * <p><b>The lunge.</b> The caster is thrown along their look HEADING and always DOWNWARD:
 * {@link LegFormsMath#lungeVelocity} clamps the pitch to
 * {@value LegFormsMath#MIN_DIVE_DEGREES}..{@value LegFormsMath#MAX_DIVE_DEGREES} degrees below the
 * horizontal and the speed to {@value LegFormsMath#MAX_LUNGE_SPEED} blocks per tick, so no aim can
 * steer it upward (no flight exploit) and it cannot stack (the velocity is SET, not added). It is
 * server-side {@code setDeltaMovement} plus {@code hurtMarked}, which is how vanilla knockback
 * reaches a player's client. Used on the ground it is a short forward lunge into the floor's
 * friction (labelled ruling: no airborne gate, a refused cast would still have spent chi).
 *
 * <p><b>The hit.</b> The nearest creature in a {@value LegFormsMath#DROPKICK_HALF_ANGLE} degree
 * cone {@value LegFormsMath#DROPKICK_REACH} blocks long ({@code Targeting.cone}: line of sight,
 * nothing behind cover) takes {@code FireDamage.scale}d fire damage once; only if {@code hurt()}
 * accepted it is it ignited and pushed along the lunge heading (resistance-scaled). A cone rather
 * than the plan's look ray because the lunge points DOWN while the look ray need not: the kick must
 * connect with what is in front of the feet, and a raycast along the dive would be stopped by the
 * floor a block ahead.
 *
 * <p><b>Animation.</b> Pose reference FA-13 (airborne figure, body near horizontal, leg stretched
 * forward, lead fist forward; pose doc section 5.2 row 9, release): the body leans well back about
 * the hips so both legs thrust forward and down (the dive), the arms thrown out for balance. The
 * cast emits a cast-time effect stamped with THIS id, so it plays
 * {@code leg_forms_dropkick_release}. See {@link LegForms}.
 */
public class LegFormsDropkick implements ServerAbility {

    public static final String ID = "avatarbending:leg_forms_dropkick";

    /** Seconds into {@code leg_forms_dropkick_release} at which both legs are fully thrust (3 ticks). */
    public static final float STRIKE_SECONDS = 0.15f;

    @Override public String id() { return ID; }
    @Override public String family() { return LegForms.ID; }
    @Override public AbilityVariant variant() { return AbilityVariant.MODIFIER; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.ADEPT; }
    @Override public float chiCost() { return 8f; }
    @Override public int cooldownTicks() { return 20; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();

        double[] dir = LegFormsMath.lungeDirection(player.getYRot(), player.getXRot());

        // Hit what is in front of the feet before the lunge moves the caster.
        List<LivingEntity> inFront = Targeting.cone(player, LegFormsMath.DROPKICK_REACH,
                LegFormsMath.DROPKICK_HALF_ANGLE);
        for (LivingEntity target : inFront) {
            if (LegFormsSupport.sharesVehicleWith(player, target)) continue;
            float damage = FireDamage.scale(player, ctx.state().getTier(), LegFormsMath.DROPKICK_DAMAGE);
            if (target.hurt(FireDamage.source(level, player, player), damage)) {
                target.setSecondsOnFire(LegFormsMath.DROPKICK_IGNITE_SECONDS);
                LegFormsSupport.shove(target, LegFormsMath.outwardPush(dir[0], dir[2],
                        LegFormsMath.DROPKICK_PUSH, LegFormsMath.DROPKICK_LIFT, LegFormsSupport.resistanceOf(target)));
            }
            break; // one kick, one creature: the nearest one the feet can reach
        }

        double[] v = LegFormsMath.lungeVelocity(player.getYRot(), player.getXRot(), LegFormsMath.LUNGE_SPEED);
        player.setDeltaMovement(v[0], v[1], v[2]);
        player.hurtMarked = true;

        // A player-emitter play at cast time is the cast start (R29): it carries this variant's clip.
        ctx.vfx().play(LegFormsVfx.dropkick(player.position(), new Vec3(dir[0], dir[1], dir[2]),
                LegForms.rampFor(ctx)));

        level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.8f, 0.8f);
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 0.6f, 0.9f);
    }
}
