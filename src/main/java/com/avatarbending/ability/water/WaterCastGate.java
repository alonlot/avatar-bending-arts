package com.avatarbending.ability.water;

import com.avatarbending.ability.CastRules;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.config.WaterConfig;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.water.LunarCalendar;
import com.avatarbending.core.water.WaterAbilityIds;
import com.avatarbending.core.water.WaterCastRules;
import com.avatarbending.core.water.WaterChiConditions;
import com.avatarbending.core.water.WaterChiSampler;
import com.avatarbending.core.water.WaterSourceRules;
import com.avatarbending.core.water.WaterSourceScanner;
import com.avatarbending.server.CastGates;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Water's {@link CastGates.Gate}: gathers the world state and asks the pure
 * {@link WaterCastRules#decide} (spec 2.1, 2.3). A refusal shows its reason on the action bar and
 * spends nothing; an allowed cast gets the lunar / push-pull cost multiplier and, when a charged
 * water skin is the only source, takes one charge before the chi is spent (fix batch I1).
 */
public final class WaterCastGate implements CastGates.Gate {
    public static final int SOURCE_SCAN_RADIUS = 8;

    @Override
    public CastGates.Verdict check(ServerPlayer player, BenderState state, ServerAbility ability, float charge) {
        if (!(ability instanceof WaterAbility water)) return CastGates.Verdict.ALLOW;
        if (ability.isToggleOff(player)) return CastGates.Verdict.ALLOW; // letting a standing sphere go needs no water
        ServerLevel level = player.serverLevel();
        long dayTime = WaterChiSampler.lunarDayTime(level);
        // One scan per cast: the chi inputs reuse this report instead of the sampler's own cached scan.
        WaterSourceRules.SourceReport sources = WaterSourceScanner.scan(player, SOURCE_SCAN_RADIUS);
        WaterChiConditions.Inputs chi = WaterChiSampler.inputsFor(player, sources);
        WaterCastRules.Decision d = WaterCastRules.decide(new WaterCastRules.Inputs(
                water.name(), water.familyName(), WaterCast.eclipseNow(level),
                chi.eclipseStripped(), ArmBinding.isBound(player), sources, chi.coldBiome(),
                chi.raining() || chi.snowing(), WaterSources.holdingBendableLiquid(player),
                WaterConfig.bloodbendingEnabled(), LunarCalendar.isFullMoonNight(dayTime),
                WaterChiConditions.costMultiplier(chi), WaterCast.pushPullOpen(player), WaterRings.isFiringPlatform(player, water.name(), charge)));
        if (!d.allowed()) return deny(player, d.denyKey());
        if (water instanceof WaterSpout spout) {
            String refusal = spout.refusal(player, charge); // too little water, no block to bore, no open water
            if (refusal != null) return deny(player, refusal);
        }
        if (d.consumeSkinCharge() && willSpend(player, state, ability, charge, d.costMultiplier())) {
            if (!WaterSources.consumeSkinCharge(player)) {
                // The scan saw a charged skin but the charge cannot be taken: refuse before any chi is spent.
                return deny(player, WaterCastRules.DENY_NO_SOURCE);
            }
            WaterSourceDraw.noteSkinUsed(player); // the cast's water comes out of the pouch
        }
        return new CastGates.Verdict(true, d.costMultiplier(), null, null);
    }

    private static CastGates.Verdict deny(ServerPlayer player, String key) {
        if (player.connection != null) player.displayClientMessage(Component.translatable(key), true);
        return CastGates.Verdict.deny(key);
    }

    /**
     * Fix batch I1: the skin charge is taken here, before the spend, and only when the spend that
     * follows in {@code AbilityCaster} will succeed (creative spends nothing; otherwise the pool
     * must cover the same {@code chiCost * multiplier}). Nothing runs between this gate and that
     * spend on the server thread, so a cast either takes both the charge and the chi or neither.
     */
    private static boolean willSpend(ServerPlayer player, BenderState state, ServerAbility ability, float charge,
                                     float costMultiplier) {
        if (player.getAbilities().instabuild) return true;
        return state.chi().canSpend(CastRules.chiCost(ability, charge) * costMultiplier);
    }

    /**
     * R-D2: the rite's counter is castable before Phase Change is learned - it is how it is
     * learned. A server / GameTest seam only (D-R2): a real client can only send the equipped
     * family, so real play learns Phase Change at the rite instead.
     */
    @Override
    public boolean permitsUnlearned(ServerPlayer player, BenderState state, ServerAbility ability) {
        return ability instanceof WaterAbility w
                && WaterAbilityIds.PHASE_CHANGE_COUNTER.equals(w.name())
                && WaterPlanHooks.rite().isRiteArmed(player.serverLevel(), player);
    }
}
