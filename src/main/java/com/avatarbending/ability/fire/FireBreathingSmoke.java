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
 * {@value FireBreathCurve#SMOKE_LIFE_TICKS} ticks and blinds the HOSTILE creatures in it (that the
 * cloud's centre can see) - a genuine mechanical smokescreen, not a visual-only cloud: monsters, a
 * mob that is after the caster (it also loses its target), and a player the caster is allowed to
 * fight. Labelled deviations from the plan: the plan blinded EVERY living thing within 4 blocks
 * (cows, villagers, allies) and centred the cloud on the caster's moving eye; here it blinds only the
 * hostile and stays where it was breathed, so the caster can step out of it.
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
