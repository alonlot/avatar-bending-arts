package com.avatarbending.core.water;

import com.avatarbending.core.water.WaterSourceRules.SourceKind;
import com.avatarbending.core.water.WaterSourceRules.SourceReport;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class WaterCastRulesTest {
    private static final Set<SourceKind> POOL = EnumSet.of(SourceKind.WATER_SOURCE);
    private static final Set<SourceKind> NOTHING = EnumSet.noneOf(SourceKind.class);

    private static WaterCastRules.Inputs in(String name, boolean eclipse, boolean stripped,
                                            boolean armsBound, Set<SourceKind> kinds, boolean cold,
                                            boolean raining, boolean liquid, boolean bloodOn,
                                            boolean fullMoon, float lunarCost, boolean pushPull) {
        return new WaterCastRules.Inputs(name, WaterAbilityIds.familyOf(name).root(), eclipse,
                stripped, armsBound, new SourceReport(kinds, kinds.isEmpty() ? -1 : 2.0), cold,
                raining, liquid, bloodOn, fullMoon, lunarCost, pushPull, false);
    }

    /** Everything favourable: a pool nearby, day, clear sky, config on. */
    private static WaterCastRules.Inputs ok(String name) {
        return in(name, false, false, false, POOL, false, false, false, true, false, 1f, false);
    }

    @Test
    void streamWithAPoolIsAllowedAtFullCost() {
        WaterCastRules.Decision d = WaterCastRules.decide(ok("stream_the_water"));
        assertTrue(d.allowed());
        assertEquals(1f, d.costMultiplier(), 1e-6);
        assertFalse(d.consumeSkinCharge());
    }

    @Test
    void lunarEclipseRefusesEveryVariantOfEveryFamily() {
        for (String name : WaterAbilityIds.allNames()) {
            WaterCastRules.Decision d = WaterCastRules.decide(
                    in(name, true, false, false, POOL, false, true, true, true, true, 1f, false));
            assertFalse(d.allowed(), name);
            assertEquals(WaterCastRules.DENY_ECLIPSE, d.denyKey(), name);
        }
    }

    @Test
    void koiStrippedBenderIsRefusedLikeAnEclipse() {
        WaterCastRules.Decision d = WaterCastRules.decide(
                in("water_whip", false, true, false, POOL, false, false, false, true, false, 1f, false));
        assertFalse(d.allowed());
        assertEquals(WaterCastRules.DENY_ECLIPSE, d.denyKey());
    }

    @Test
    void armsBoundRefusesArmBendingButNotKickSledOrBreath() {
        assertEquals(WaterCastRules.DENY_ARMS_BOUND, WaterCastRules.decide(
                in("water_whip", false, false, true, POOL, false, false, false, true, false, 1f, false)).denyKey());
        for (String name : new String[]{"water_whip_kick", "ice_sled", "ice_sled_ramp",
                "ice_sled_mist_step", "ice_breath", "ice_breath_steam", "ice_breath_condense"}) {
            assertTrue(WaterCastRules.decide(
                    in(name, false, false, true, POOL, false, false, false, true, false, 1f, false)).allowed(), name);
        }
    }

    @Test
    void bloodbendingNeedsTheConfigFlagAndAFullMoon() {
        assertEquals(WaterCastRules.DENY_BLOODBENDING_DISABLED, WaterCastRules.decide(
                in("bloodbending", false, false, false, NOTHING, false, false, false, false, true, 1f, false)).denyKey());
        assertEquals(WaterCastRules.DENY_NOT_FULL_MOON, WaterCastRules.decide(
                in("bloodbending_marionette", false, false, false, NOTHING, false, false, false, true, false, 1f, false)).denyKey());
        assertTrue(WaterCastRules.decide(
                in("bloodbending", false, false, false, NOTHING, false, false, false, true, true, 1f, false)).allowed(),
                "bloodbending needs no water source: it bends the target's blood");
    }

    @Test
    void suspendingRainNeedsRain() {
        assertEquals(WaterCastRules.DENY_NEEDS_RAIN, WaterCastRules.decide(ok("water_rings_suspend_rain")).denyKey());
        assertTrue(WaterCastRules.decide(in("water_rings_suspend_rain", false, false, false,
                EnumSet.of(SourceKind.RAIN), false, true, false, true, false, 1f, false)).allowed());
    }

    @Test
    void snowballNeedsSnowIceOrACold() {
        assertEquals(WaterCastRules.DENY_NEEDS_SNOW, WaterCastRules.decide(ok("water_bullet_snowball")).denyKey());
        assertTrue(WaterCastRules.decide(in("water_bullet_snowball", false, false, false,
                EnumSet.of(SourceKind.SNOW), false, false, false, true, false, 1f, false)).allowed());
        assertTrue(WaterCastRules.decide(in("water_bullet_snowball", false, false, false,
                POOL, true, false, false, true, false, 1f, false)).allowed());
    }

    @Test
    void noSourceRefusesStreamButCondensationFeedsClawsAndBreath() {
        Set<SourceKind> air = EnumSet.of(SourceKind.CONDENSATION);
        assertEquals(WaterCastRules.DENY_NO_SOURCE, WaterCastRules.decide(in("stream_the_water",
                false, false, false, air, false, false, false, true, false, 1f, false)).denyKey());
        assertTrue(WaterCastRules.decide(in("ice_claws", false, false, false, air, false, false,
                false, true, false, 1f, false)).allowed());
        assertTrue(WaterCastRules.decide(in("ice_breath_condense", false, false, false, air, false,
                false, false, true, false, 1f, false)).allowed());
    }

    @Test
    void phaseChangeNeedsNoSource() {
        assertTrue(WaterCastRules.decide(in("phase_change_counter", false, false, false, NOTHING,
                false, false, false, true, false, 1f, false)).allowed());
    }

    @Test
    void bendingLiquidsNeedsAHeldLiquidInsteadOfASource() {
        assertEquals(WaterCastRules.DENY_NO_LIQUID, WaterCastRules.decide(ok("plantbending_liquids")).denyKey());
        assertTrue(WaterCastRules.decide(in("plantbending_liquids", false, false, false, NOTHING,
                false, false, true, true, false, 1f, false)).allowed());
    }

    @Test
    void plantbendingDrawsFromPlants() {
        assertTrue(WaterCastRules.decide(in("plantbending_drain", false, false, false,
                EnumSet.of(SourceKind.PLANT), false, false, false, true, false, 1f, false)).allowed());
    }

    @Test
    void aWaterSkinAloneCostsOneCharge() {
        WaterCastRules.Decision d = WaterCastRules.decide(in("water_bullet", false, false, false,
                EnumSet.of(SourceKind.WATER_SKIN), false, false, false, true, false, 1f, false));
        assertTrue(d.allowed());
        assertTrue(d.consumeSkinCharge());
        assertFalse(WaterCastRules.decide(in("water_bullet", false, false, false,
                EnumSet.of(SourceKind.WATER_SKIN, SourceKind.WATER_SOURCE), false, false, false,
                true, false, 1f, false)).consumeSkinCharge(), "a real source is used first");
    }

    @Test
    void pushPullDiscountsOnlyOffensiveCastsAndStacksWithTheMoon() {
        float lunar = 0.5f;
        WaterCastRules.Decision attack = WaterCastRules.decide(in("water_bullet", false, false,
                false, POOL, false, false, false, true, true, lunar, true));
        WaterCastRules.Decision guard = WaterCastRules.decide(in("water_shield", false, false,
                false, POOL, false, false, false, true, true, lunar, true));
        assertEquals(lunar * WaterPassives.pushPullCostMultiplier(true), attack.costMultiplier(), 1e-6);
        assertEquals(lunar, guard.costMultiplier(), 1e-6);
    }

    @Test
    void ringsAsAFiringPlatformNeedNoSource() {
        WaterCastRules.Inputs noWater = in("water_bullet", false, false, false, NOTHING, false, false, false,
                true, false, 1f, false);
        assertEquals(WaterCastRules.DENY_NO_SOURCE, WaterCastRules.decide(noWater).denyKey(), "setup: no water, no rings");
        WaterCastRules.Inputs withRings = new WaterCastRules.Inputs(noWater.abilityName(), noWater.familyName(), false,
                false, false, noWater.sources(), false, false, false, true, false, 1f, false, true);
        WaterCastRules.Decision d = WaterCastRules.decide(withRings);
        assertTrue(d.allowed(), "a ring is the water: " + d.denyKey());
        assertFalse(d.consumeSkinCharge(), "and no skin charge is taken");
    }
}
