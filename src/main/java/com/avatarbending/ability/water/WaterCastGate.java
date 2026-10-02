package com.avatarbending.ability.water;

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
 * spends nothing; an allowed cast gets the lunar / push-pull cost multiplier and, when a water
 * skin is the only source, consumes one charge after chi is spent.
 */
public final class WaterCastGate implements CastGates.Gate {
    public static final int SOURCE_SCAN_RADIUS = 8;

    @Override
    public CastGates.Verdict check(ServerPlayer player, BenderState state, ServerAbility ability, float charge) {
        if (!(ability instanceof WaterAbility water)) return CastGates.Verdict.ALLOW;
        ServerLevel level = player.serverLevel();
        long dayTime = WaterChiSampler.lunarDayTime(level);
        WaterChiConditions.Inputs chi = WaterChiSampler.inputsFor(player);
        WaterSourceRules.SourceReport sources = WaterSourceScanner.scan(player, SOURCE_SCAN_RADIUS);
        WaterCastRules.Decision d = WaterCastRules.decide(new WaterCastRules.Inputs(
                water.name(), water.familyName(), WaterCast.eclipseNow(level),
                chi.eclipseStripped(), ArmBinding.isBound(player), sources, chi.coldBiome(),
                chi.raining() || chi.snowing(), WaterSources.holdingBendableLiquid(player),
                WaterConfig.bloodbendingEnabled(), LunarCalendar.isFullMoonNight(dayTime),
                WaterChiConditions.costMultiplier(chi), WaterCast.pushPullOpen(player)));
        if (!d.allowed()) {
            if (player.connection != null) player.displayClientMessage(Component.translatable(d.denyKey()), true);
            return CastGates.Verdict.deny(d.denyKey());
        }
        Runnable commit = d.consumeSkinCharge() ? () -> WaterSources.consumeSkinCharge(player) : () -> {};
        return new CastGates.Verdict(true, d.costMultiplier(), null, commit);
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
