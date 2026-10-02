package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.fire.FireMovementConstruct;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * Canon: "recoiling jet" - hurl yourself clear backward. Fire spec, ability 10, the spec's <b>R</b>
 * variant of {@link FlameCharge} (MODIFIER), Adept.
 *
 * <p>A single bounded impulse ({@link FlameChargeMath#recoilVelocity}): {@link FlameChargeMath#RECOIL_SPEED}
 * blocks/tick horizontally AWAY from the look direction (its horizontal part, so aiming up or down
 * does not change which way you are thrown) and {@link FlameChargeMath#RECOIL_LIFT} up, clamped to
 * {@link FlameChargeMath#MAX_SPEED} and flagged for the client ({@code hurtMarked = true}). The fire
 * is shot out forward from the hands ({@link FlameChargeVfx#recoil}). No damage and no world edit
 * (the plan's draft had none); there is nothing to chain, so no timer is needed, but it cancels any
 * running movement effect first. A caster who cannot be moved (riding, gliding, spectating, asleep)
 * gets the cast refunded ({@link MovementCast#refund}).
 *
 * <p>Animation: {@code flame_charge_recoil_release}, pose ref FA-14 (the hands pressed forward and low
 * with fire fanning out: here they are the jets that throw the caster back) with the whole body
 * leaning backward; see {@link FlameCharge} for the reading of FA-14 versus the spec.
 */
public class FlameChargeRecoil implements ServerAbility {

    public static final String ID = "avatarbending:flame_charge_recoil";

    @Override public String id() { return ID; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.ADEPT; }
    @Override public float chiCost() { return 9f; }
    @Override public int cooldownTicks() { return 30; }
    @Override public String family() { return FlameCharge.ID; }
    @Override public AbilityVariant variant() { return AbilityVariant.MODIFIER; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        VfxRamp ramp = MovementCast.rampFor(ctx);
        Vec3 look = player.getLookAngle();
        Vec3 chest = player.position().add(0, 1.0, 0);

        if (!MovementCast.movable(player)) {
            MovementCast.refund(ctx, this);
            ctx.vfx().play(FlameChargeVfx.fizzle(chest, ramp));
            return;
        }

        double[] v = FlameChargeMath.recoilVelocity(look.x, look.y, look.z);
        FireMovementConstruct.cancelMovementOf(player);
        player.setDeltaMovement(v[0], v[1], v[2]);
        player.hurtMarked = true;

        // Cast-time player-emitter play: the cast start that carries the recoil release clip (R29).
        ctx.vfx().play(FlameChargeVfx.recoil(chest, look, ramp));
        level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0f, 1.9f);
        level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.4f, 1.5f);
    }
}
