package com.avatarbending.core.water;

import com.avatarbending.core.water.WaterSourceRules.SourceKind;
import com.avatarbending.core.water.WaterSourceRules.SourceReport;

import java.util.EnumSet;
import java.util.Set;

/**
 * Every water-specific cast gate in one pure decision (water spec 2.1 and 2.3), evaluated by
 * {@code WaterCastGate} inside {@code AbilityCaster.tryCast} after the generic learned / cooldown /
 * element / tier checks and before chi is spent. Order is part of the contract:
 * <ol>
 *   <li><b>Lunar eclipse</b> (D8) or a koi-stripped bender (spec section 6): the moon's absence is
 *       a complete loss of waterbending — every variant of every family is refused.</li>
 *   <li><b>Arm dependence</b>: arm-bound benders keep only the lower-body and breath techniques
 *       ({@link WaterPassives#allowedWhileArmsBound}).</li>
 *   <li><b>Bloodbending</b> (2.3, P-7): the server flag, then full moon only.</li>
 *   <li>Variant needs: suspending rain needs rain; the snowball needs snow, ice or a cold biome.</li>
 *   <li><b>Water source proximity</b> ({@link WaterSourceRules#canDraw}); plantbending may draw on
 *       plants, bending liquids draws on the held potion/stew; phase change and bloodbending bend
 *       what is already there. When a water skin is the only source one charge is consumed.</li>
 *   <li><b>Cost</b>: the lunar multiplier (about 0.5 at a full-moon night) times the push-and-pull
 *       discount for an offensive cast while the window is open.</li>
 * </ol>
 */
public final class WaterCastRules {
    public static final String DENY_ECLIPSE = "message.avatarbending.water.eclipse";
    public static final String DENY_ARMS_BOUND = "message.avatarbending.water.arms_bound";
    public static final String DENY_NO_SOURCE = "message.avatarbending.water.no_source";
    public static final String DENY_BLOODBENDING_DISABLED = "message.avatarbending.water.bloodbending_disabled";
    public static final String DENY_NOT_FULL_MOON = "message.avatarbending.water.not_full_moon";
    public static final String DENY_NEEDS_RAIN = "message.avatarbending.water.needs_rain";
    public static final String DENY_NEEDS_SNOW = "message.avatarbending.water.needs_snow";
    public static final String DENY_NO_LIQUID = "message.avatarbending.water.no_liquid";

    public static final float MIN_COST_MULTIPLIER = 0.1f;
    public static final float MAX_COST_MULTIPLIER = 4f;

    private static final Set<String> SOURCE_FREE_FAMILIES = Set.of("phase_change", "bloodbending");
    private static final Set<String> CONDENSATION_FAMILIES = Set.of("ice_claws", "ice_breath");
    private static final Set<SourceKind> WORLD_SOURCES = EnumSet.of(SourceKind.WATER_SOURCE,
            SourceKind.FLOWING_WATER, SourceKind.ICE, SourceKind.SNOW, SourceKind.CAULDRON,
            SourceKind.RAIN);

    /**
     * @param abilityName         id path of the variant being cast, e.g. {@code water_whip_kick}
     * @param familyName          id path of its family root, e.g. {@code water_whip}
     * @param lunarCostMultiplier {@code WaterChiConditions.costMultiplier} for the caster now
     * @param pushPullOpen        the caster's push-and-pull window is open (spec 2.1)
     * @param ringsPlatform       the caster's rings are up and this cast spends one as its water
     *                            (Water Bullet, or a tap of Water Rings): no source needed (#12)
     */
    public record Inputs(String abilityName, String familyName, boolean eclipse,
                         boolean eclipseStripped, boolean armsBound, SourceReport sources,
                         boolean coldBiome, boolean raining, boolean holdingBendableLiquid,
                         boolean bloodbendingEnabled, boolean fullMoonNight,
                         float lunarCostMultiplier, boolean pushPullOpen,
                         boolean ringsPlatform) {}

    public record Decision(boolean allowed, String denyKey, float costMultiplier,
                           boolean consumeSkinCharge) {
        static Decision deny(String key) { return new Decision(false, key, 1f, false); }
    }

    private WaterCastRules() {}

    public static Decision decide(Inputs in) {
        String name = in.abilityName();
        String family = in.familyName();
        Set<SourceKind> kinds = in.sources().kinds();

        if (in.eclipse() || in.eclipseStripped()) return Decision.deny(DENY_ECLIPSE);
        if (in.armsBound() && !WaterPassives.allowedWhileArmsBound(name)) {
            return Decision.deny(DENY_ARMS_BOUND);
        }
        if (WaterAbilityIds.BLOODBENDING.equals(family)) {
            if (!in.bloodbendingEnabled()) return Decision.deny(DENY_BLOODBENDING_DISABLED);
            if (!in.fullMoonNight()) return Decision.deny(DENY_NOT_FULL_MOON);
        }
        if (WaterAbilityIds.WATER_RINGS_SUSPEND_RAIN.equals(name) && !in.raining()) {
            return Decision.deny(DENY_NEEDS_RAIN);
        }
        if (WaterAbilityIds.WATER_BULLET_SNOWBALL.equals(name) && !in.coldBiome()
                && !kinds.contains(SourceKind.SNOW) && !kinds.contains(SourceKind.ICE)) {
            return Decision.deny(DENY_NEEDS_SNOW);
        }

        boolean consumeSkin = false;
        if (WaterAbilityIds.PLANTBENDING_LIQUIDS.equals(name)) {
            if (!in.holdingBendableLiquid()) return Decision.deny(DENY_NO_LIQUID);
        } else if (!SOURCE_FREE_FAMILIES.contains(family) && !in.ringsPlatform()) {
            boolean fromPlants = "plantbending".equals(family) && kinds.contains(SourceKind.PLANT);
            if (!fromPlants && !WaterSourceRules.canDraw(family, in.sources())) {
                return Decision.deny(DENY_NO_SOURCE);
            }
            consumeSkin = !fromPlants && !CONDENSATION_FAMILIES.contains(family)
                    && skinIsTheOnlySource(kinds);
        }

        float cost = in.lunarCostMultiplier();
        if (in.pushPullOpen() && WaterAbilityIds.isOffensive(name)) {
            cost *= WaterPassives.pushPullCostMultiplier(true);
        }
        cost = Math.max(MIN_COST_MULTIPLIER, Math.min(MAX_COST_MULTIPLIER, cost));
        return new Decision(true, "", cost, consumeSkin);
    }

    static boolean skinIsTheOnlySource(Set<SourceKind> kinds) {
        if (!kinds.contains(SourceKind.WATER_SKIN)) return false;
        for (SourceKind k : kinds) if (WORLD_SOURCES.contains(k)) return false;
        return true;
    }
}
