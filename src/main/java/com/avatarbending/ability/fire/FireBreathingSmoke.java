package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * Canon: "smokescreen" - the spec's <b>shift</b> of Fire Breathing: "obscuring smoke". Fire spec
 * (docs/superpowers/specs/2026-09-17-fire-nation-design.md), ability 11, Master tier. The SHIFT
 * variant of {@link FireBreathing} (family root {@code avatarbending:fire_breathing}; chosen by
 * holding sneak on release, ruling R-INPUT).
 *
 * <p>No damage and no fire. A cloud {@value FireBreathCurve#SMOKE_RADIUS} blocks wide hangs
 * {@value FireBreathCurve#SMOKE_FORWARD} blocks ahead of the caster for
 * {@value FireBreathCurve#SMOKE_LIFE_TICKS} ticks (the visual: the spec says only "obscuring smoke").
 * The mechanics are deliberately small and REAL (labelled additions to the spec), judged from the
 * cloud's centre so smoke does not pass walls:
 * <ul>
 *   <li><b>Mobs.</b> Vanilla mobs ignore the Blindness effect (only players read it), so none is
 *       applied. Instead, every {@value FireBreathCurve#SMOKE_SCAN_TICKS} ticks while the cloud lives, a
 *       mob inside it that is currently after the caster loses that target ({@code setTarget(null)}); a
 *       neutral mob angry at the caster stops being angry, and a mob last hurt by the caster forgets it,
 *       so it cannot simply re-acquire the caster at once. It may pick the caster up again after the
 *       cloud is gone or if it leaves it.</li>
 *   <li><b>Players.</b> A player the caster may harm is blinded for {@value FireBreathCurve#SMOKE_BLIND_TICKS}
 *       ticks, ONCE per cast (no renewal), only if all of: the caster {@code canHarmPlayer} them (PvP flag
 *       and team rules), they are not in creative mode or otherwise invulnerable, not a spectator, and no
 *       claim / PvP mod vetoes an attack by the caster on them (a {@code LivingAttackEvent} probe of a
 *       zero-damage fire hit, via {@code ForgeHooks.onPlayerAttack}; players are never posted by
 *       {@code onLivingAttack}). A cow, a villager or a friendly player is never touched.</li>
 * </ul>
 * Labelled deviations from the plan: the plan blinded EVERY living thing within 4 blocks (cows,
 * villagers, allies) and centred the cloud on the caster's moving eye; here the cloud stays where it was
 * breathed so the caster can step out of it.
 *
 * <p><b>Animation.</b> The cast emits a puff of smoke at the mouth from the player emitter, so the
 * packet is stamped with THIS id and plays {@code fire_breathing_smoke_release}: a shorter, softer
 * exhale than the cone (see {@link FireBreathing} for the FA-17 approximation).
 */
public class FireBreathingSmoke implements ServerAbility {

    public static final String ID = "avatarbending:fire_breathing_smoke";

    @Override public String id() { return ID; }
    @Override public String family() { return FireBreathing.ID; }
    @Override public AbilityVariant variant() { return AbilityVariant.SHIFT; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.MASTER; }
    @Override public float chiCost() { return 10f; }
    @Override public int cooldownTicks() { return 70; }

    @Override
    public void execute(AbilityContext ctx) {
        FireBreathing.breathe(ctx, FireBreathMode.SMOKE, 0f);
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.0f, 0.5f);
        level.playSound(null, player.blockPosition(), SoundEvents.CAMPFIRE_CRACKLE, SoundSource.PLAYERS, 0.6f, 0.7f);
    }
}
