package com.avatarbending.world.earth;

import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.earth.EarthChiConditions;
import com.avatarbending.core.earth.EarthGround;
import com.avatarbending.core.earth.JingMeter;
import com.avatarbending.server.CastGates;
import net.minecraft.server.level.ServerPlayer;

/**
 * Earth's cast-time passives (earth spec 3 passives table), registered as the EARTH gate of
 * {@link CastGates} (Phase 2 ruling R-D1: the engine's one per-element seam). In the order the
 * caster sees them:
 * <ol>
 *   <li><b>Metal enclosure</b> - sealed in metal on all six sides, the cast is refused before
 *       anything is spent; metalbenders are exempt, except in platinum/netherite, where no one
 *       bends (3A's {@code EarthChiConditions.negated}, on a ground sample taken at this moment).</li>
 *   <li><b>Surveyors' chains</b> - the Dai Li's chains inhibit earthbending (earth spec 6).</li>
 *   <li><b>Neutral jing, cost</b> - "abilities cost double while the player is fleeing": the
 *       gate's cost multiplier.</li>
 *   <li><b>Neutral jing, release</b> - once the chi is spent (the gate's commit step), a full
 *       Jing meter is consumed into {@link EarthCastContext} for the ability to scale damage,
 *       size and knockback. The ability's {@code execute} closes the context and fires
 *       {@link EarthCastBus} (which interrupts the meter) when it returns.</li>
 * </ol>
 * Denials carry their own lang key, shown on the action bar by the caster's refusal path. The
 * gate also runs for a creative player: these are canon conditions, not costs (R-INT-3).
 */
public final class EarthCastGate implements CastGates.Gate {
    public static final EarthCastGate INSTANCE = new EarthCastGate();
    public static final String NEGATED_KEY = "message.avatarbending.earth.negated";
    public static final String INHIBITED_KEY = "message.avatarbending.earth.inhibited";

    public static final String NO_EARTH_KEY = "message.avatarbending.earth.no_earth";

    private EarthCastGate() {}

    @Override
    public CastGates.Verdict check(ServerPlayer player, BenderState state, ServerAbility ability, float charge) {
        if (!ability.isToggleOff(player)) {
            String refusal = ability.precondition(player);
            if (refusal != null) return CastGates.Verdict.deny(refusal);
        }
        EarthGround ground = EarthGroundSampler.sample(player);
        if (EarthChiConditions.negated(ground)) return CastGates.Verdict.deny(NEGATED_KEY);
        if (SurveyorsChains.inhibited(player)) return CastGates.Verdict.deny(INHIBITED_KEY);
        JingMeter jing = EarthPlayerTracker.jing(player);
        return new CastGates.Verdict(true, jing.costMultiplier(), null,
                () -> EarthCastContext.begin(player, new EarthCastContext.Cast(jing.releaseMultiplier(), ground)));
    }
}
