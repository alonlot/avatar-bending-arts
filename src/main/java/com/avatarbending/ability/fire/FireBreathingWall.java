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
 * Canon: "wall of fiery breath" - the spec's <b>R</b> of Fire Breathing: "wall of breath". Fire spec
 * (docs/superpowers/specs/2026-09-17-fire-nation-design.md), ability 11, Master tier. The MODIFIER
 * variant of {@link FireBreathing} (family root {@code avatarbending:fire_breathing}; chosen by
 * holding the modifier key on release, ruling R-INPUT).
 *
 * <p>Wider ({@value FireBreathCurve#WALL_RADIUS} blocks across at its far end), longer
 * ({@value FireBreathCurve#WALL_LENGTH} blocks) and held {@value FireBreathCurve#WALL_LIFE_TICKS}
 * ticks, and FIXED where it was breathed (labelled deviation from the plan: the plan's wall turned
 * with the head). Once its front has arrived it also lights a line of fire on the ground along its
 * length (vetoable, capped, only where the caster can see; see {@code FireBreathConstruct}). It
 * ignores charge (the plan gives it a fixed shape).
 *
 * <p><b>Animation.</b> The cast emits a burst at the mouth from the player emitter, so the packet is
 * stamped with THIS id and plays {@code fire_breathing_wall_release}: the same torso-hunch
 * approximation of FA-17 as the cone (see {@link FireBreathing}), held longer and driven harder.
 */
public class FireBreathingWall implements ServerAbility {

    public static final String ID = "avatarbending:fire_breathing_wall";

    @Override public String id() { return ID; }
    @Override public String family() { return FireBreathing.ID; }
    @Override public AbilityVariant variant() { return AbilityVariant.MODIFIER; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.MASTER; }
    @Override public float chiCost() { return 16f; }
    @Override public int cooldownTicks() { return 50; }

    @Override
    public void execute(AbilityContext ctx) {
        FireBreathing.breathe(ctx, FireBreathMode.WALL, 0f);
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.blockPosition(), SoundEvents.GHAST_SHOOT, SoundSource.PLAYERS, 1.2f, 0.4f);
        level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.8f, 0.6f);
    }
}
