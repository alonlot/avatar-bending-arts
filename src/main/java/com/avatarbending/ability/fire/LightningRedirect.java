package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.core.fire.LightningRedirectHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * Canon: "lightning redirection" - Iroh's stated path: in through one arm, guided through the
 * stomach, out the other. Fire spec (docs/superpowers/specs/2026-09-17-fire-nation-design.md),
 * ability 13, Master tier: "R: redirection stance". The MODIFIER variant of {@link Lightning}
 * (family root {@code avatarbending:lightning}; chosen by holding the modifier key on release,
 * ruling R-INPUT). It ignores charge.
 *
 * <p>A timed stance ({@link LightningCurve#STANCE_TICKS} ticks): while it lasts, up to
 * {@link LightningCurve#STANCE_ABSORBS} bolts that would strike the caster are turned away - no
 * damage, no ignition - and each sends a new bolt back out along the caster's look
 * ({@code LightningBoltConstruct.reflect}), with a FIXED damage ({@link LightningCurve#REDIRECT_DAMAGE},
 * through {@code FireDamage.scale}) so redirecting can never amplify an attack. Which lightning
 * counts, and how loops are prevented, is documented on {@link LightningRedirectHandler} and the
 * pure {@code LightningRedirectLedger}: any real vanilla bolt and this mod's own cast bolts are
 * redirectable once; a bolt that was itself redirected is not, so two redirecting benders cannot
 * play ping-pong. The stance ends on expiry, once spent, on death, logout and dimension change.
 * Its cooldown ({@link LightningCurve#REDIRECT_COOLDOWN_TICKS}) is more than twice its duration, so
 * it cannot be kept up permanently.
 *
 * <p><b>Animation.</b> The cast emits a ring pulse from the player emitter, so the packet is
 * stamped with THIS id and plays {@code lightning_redirect_release}: pose reference FA-9 (section
 * 5.2 row 13, "FA-9 for R"; a comic panel, labelled S~): forearms crossed in front of the face (crossed
 * with arm YAW, applied after pitch: roll at a near-horizontal pitch splays the arms apart instead).
 * The pose is held to 2.2 s and the clip ends at 2.5 s, the stance's own length
 * ({@link LightningCurve#STANCE_TICKS}). See {@link Lightning}.
 */
public class LightningRedirect implements ServerAbility {

    public static final String ID = "avatarbending:lightning_redirect";

    @Override public String id() { return ID; }
    @Override public String family() { return Lightning.ID; }
    @Override public AbilityVariant variant() { return AbilityVariant.MODIFIER; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.MASTER; }
    @Override public float chiCost() { return LightningCurve.REDIRECT_CHI_COST; }
    @Override public int cooldownTicks() { return LightningCurve.REDIRECT_COOLDOWN_TICKS; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float damage = FireDamage.scale(player, ctx.state().getTier(), LightningCurve.REDIRECT_DAMAGE);
        // The stance's sustained glow is anchored on the player and stopped by the handler on
        // every way the stance ends.
        LightningRedirectHandler.activate(player, LightningCurve.STANCE_TICKS, LightningCurve.STANCE_ABSORBS,
                damage, ctx.vfx().startAnchored(LightningVfx.stance()));

        // The cast-time pulse: a player-emitter play at cast time is the cast start (R29), so it
        // carries this variant's release clip to every viewer.
        Vec3 chest = player.position().add(0.0, player.getBbHeight() * 0.6, 0.0);
        ctx.vfx().play(LightningVfx.stanceCast(chest));

        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.7f, 1.8f);
        level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 0.8f, 1.2f);
    }
}
