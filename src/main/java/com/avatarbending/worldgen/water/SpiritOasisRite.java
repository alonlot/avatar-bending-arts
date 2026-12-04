package com.avatarbending.worldgen.water;

import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.LunarCalendar;
import com.avatarbending.core.water.LunarEclipseSchedule;
import com.avatarbending.core.water.LunarEvents;
import com.avatarbending.core.water.SpiritOasisRules;
import com.avatarbending.core.water.WaterProfile;
import com.avatarbending.core.water.WaterProfiles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The Spirit Oasis rite (water spec 2.2 part two, section 6). Architecture contract seam:
 * {@link #isRiteArmed} and {@link #completeCounter}, installed into Plan D's
 * {@code WaterPlanHooks.setRite} by {@code entity/water/WaterWorldEntityEvents} (AM-15).
 *
 * <ul>
 *   <li>An offering beneath the moon gate on a full-moon night grants the temporary lunar
 *       blessing to anyone (a repeatable ritual). For an eligible student (water, healing
 *       learned, not a bloodbender -- ruling P-6) it also TEACHES Phase Change at once and arms
 *       the rite until dawn (AM-14 / ruling WW-3: a real client can only cast a learned family,
 *       so Plan D's counter could never be the step that teaches it).</li>
 *   <li>Plan D's {@code phase_change_counter}, cast while the rite is armed, calls
 *       {@link #completeCounter}: the master's chat line, the full-moon cue and a refreshed
 *       blessing. It completes the rite once; it does nothing unless the rite is armed.</li>
 *   <li>Harming Tui or La triggers a local lunar eclipse on the offender: waterbending is
 *       stripped until the next full moon (canon: what happened when Zhao killed Tui), and the Ocean
 *       Spirit's tendril rises from the nearest water within 16 blocks to wrap and drag them in.</li>
 * </ul>
 * Armed rites are kept in memory until dawn (ruling C-6).
 */
public final class SpiritOasisRite {

    public static final String PHASE_CHANGE_ID = "avatarbending:phase_change";
    public static final String HEALING_ID = HealingHutTrial.HEALING_ID;

    private record Armed(ResourceKey<Level> dimension, long expiresAt) {}

    private static final Map<UUID, Armed> ARMED = new HashMap<>();

    private SpiritOasisRite() {}

    /** Returns true when the offering was accepted (and one item consumed). */
    public static boolean onOffering(ServerLevel level, BlockPos threshold, ServerPlayer player, ItemStack offering) {
        if (offering.isEmpty()) {
            WaterTrials.say(player, "offering_empty_hand");
            return false;
        }
        if (!SpiritOasisRules.acceptsOffering(level.getDayTime())) {
            WaterTrials.say(player, "offering_not_full_moon");
            return false;
        }
        offering.shrink(1);
        WaterProfile profile = WaterProfiles.get(player);
        profile.setOasisBlessingUntil(SpiritOasisRules.blessingUntil(level.getGameTime()));
        WaterProfiles.save(player, profile);
        level.sendParticles(ParticleTypes.GLOW, threshold.getX() + 0.5, threshold.getY() + 1.0,
                threshold.getZ() + 0.5, 20, 0.4, 0.6, 0.4, 0.02);
        WaterTrials.play(level, threshold, SoundEvents.AMETHYST_BLOCK_CHIME, 0.8f);
        SpiritOasisRules.RiteVerdict verdict = verdict(player, profile);
        WaterWorldVfx.offering(level, player, threshold, verdict);
        WaterTrials.say(player, "offering_blessed");

        switch (verdict) {
            case ARMED -> {
                if (teachAndArm(level, player)) {
                    WaterWorldVfx.riteArmed(level, player, threshold);
                    WaterTrials.say(player, "rite_armed");
                } else WaterTrials.say(player, "rite_needs_healing");
            }
            case BLOODBENDER -> WaterTrials.say(player, "rite_refuses_bloodbender");
            case NEEDS_HEALING -> WaterTrials.say(player, "rite_needs_healing");
            default -> { }
        }
        return true;
    }

    /**
     * The rite's arming without an offering item, for an eligible player on a full-moon night;
     * returns whether the rite is now armed. Same rules and same effect as an armed offering
     * (Phase Change is taught); Plan D's rite GameTests call this (its plan names
     * {@code arm(ServerLevel, ServerPlayer)}).
     */
    public static boolean arm(ServerLevel level, ServerPlayer player) {
        if (!SpiritOasisRules.acceptsOffering(level.getDayTime())) return false;
        if (verdict(player, WaterProfiles.get(player)) != SpiritOasisRules.RiteVerdict.ARMED) return false;
        return teachAndArm(level, player);
    }

    private static SpiritOasisRules.RiteVerdict verdict(ServerPlayer player, WaterProfile profile) {
        BenderState state = WaterTrials.state(player);
        boolean water = state != null && state.getElement() == Element.WATER;
        return SpiritOasisRules.riteVerdict(water, profile.isBloodbender(),
                water && state.hasLearned(HEALING_ID), water && state.hasLearned(PHASE_CHANGE_ID));
    }

    /** AM-14: teaches Phase Change (MASTER) and arms the rite until dawn; false if not taught. */
    private static boolean teachAndArm(ServerLevel level, ServerPlayer player) {
        BenderState state = WaterTrials.state(player);
        if (state == null) return false;
        BenderState.LearnResult learned = state.learn(PHASE_CHANGE_ID, Element.WATER, MasteryTier.MASTER);
        if (learned != BenderState.LearnResult.LEARNED && learned != BenderState.LearnResult.ALREADY_KNOWN) {
            return false;
        }
        BenderCapability.sync(player);
        ARMED.put(player.getUUID(), new Armed(level.dimension(),
                level.getGameTime() + SpiritOasisRules.ticksUntilDawn(level.getDayTime())));
        return true;
    }

    /** True while the player's rite is armed: same dimension, before dawn, still a full-moon night. */
    public static boolean isRiteArmed(ServerLevel level, ServerPlayer player) {
        Armed armed = ARMED.get(player.getUUID());
        if (armed == null) return false;
        if (!armed.dimension().equals(level.dimension())) return false;
        if (level.getGameTime() >= armed.expiresAt() || !LunarCalendar.isFullMoonNight(level.getDayTime())) {
            ARMED.remove(player.getUUID());
            return false;
        }
        return true;
    }

    /**
     * Plan D's phase_change_counter calls this when it seizes the rite stream. Only while the rite
     * is armed: completes it (the master's line, the full-moon cue, a refreshed lunar blessing) and
     * spends it. Idempotent for teaching: Phase Change is already known from the armed offering,
     * and is taught here only if it somehow is not.
     */
    public static void completeCounter(ServerLevel level, ServerPlayer player) {
        if (!isRiteArmed(level, player)) return;
        ARMED.remove(player.getUUID());
        BenderState state = WaterTrials.state(player);
        if (state != null && !state.hasLearned(PHASE_CHANGE_ID)
                && state.learn(PHASE_CHANGE_ID, Element.WATER, MasteryTier.MASTER) == BenderState.LearnResult.LEARNED) {
            BenderCapability.sync(player);
        }
        WaterProfile profile = WaterProfiles.get(player);
        profile.setOasisBlessingUntil(SpiritOasisRules.blessingUntil(level.getGameTime()));
        WaterProfiles.save(player, profile);
        level.sendParticles(ParticleTypes.GLOW, player.getX(), player.getY() + 1.0, player.getZ(),
                30, 0.6, 0.8, 0.6, 0.02);
        WaterTrials.play(level, player.blockPosition(), LunarEvents.fullMoonSound(), 1.0f);
        WaterWorldVfx.riteCompleted(level, player);
        WaterTrials.say(player, "rite_complete");
    }

    /** Tui or La was harmed by {@code player}: a local lunar eclipse until the next full moon. */
    public static void onKoiHarmed(ServerLevel level, ServerPlayer player) {
        WaterProfile profile = WaterProfiles.get(player);
        profile.setEclipseStrippedUntilDay(LunarEclipseSchedule.nextFullMoonDay(level.getDayTime()));
        WaterProfiles.save(player, profile);
        ARMED.remove(player.getUUID());
        player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 200, 0));
        WaterWorldVfx.eclipse(level, player);
        // The Ocean Spirit answers: a tendril from the nearest water (within 16 blocks) wraps the offender and drags them in.
        com.avatarbending.entity.water.SpiritTendrilConstruct.raise(level, player);
        WaterTrials.play(level, player.blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, 0.6f);
        WaterTrials.say(player, "koi_harmed");
    }
}
