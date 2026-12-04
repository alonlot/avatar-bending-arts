package com.avatarbending.core.combat.timing;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class AttackTimingTableTest {

    @Test
    void everyRegisteredAbilityHasExactlyOneEntryAndNothingElse() {
        Abilities.bootstrap();
        Set<String> registered = new HashSet<>();
        for (Ability a : Abilities.REGISTRY.all()) registered.add(a.id());
        assertEquals(registered, AttackTimingTable.all().keySet());
        assertEquals(164, registered.size());
    }

    @Test
    void lightCancelIsFiveTicksAndHeavyAndUltimateFollowTheirPhases() {
        AttackTiming light = AttackTimingTable.get("avatarbending:fire_fists").orElseThrow();
        assertEquals(AttackClass.LIGHT, light.attackClass());
        assertEquals(5, light.cancelAfter());
        AttackTiming heavy = AttackTimingTable.get("avatarbending:earth_wave").orElseThrow();
        assertEquals(AttackClass.HEAVY, heavy.attackClass());
        assertEquals(heavy.windup() + heavy.strike() + heavy.hold(), heavy.cancelAfter());
        AttackTiming ult = AttackTimingTable.get("avatarbending:lightning").orElseThrow();
        assertEquals(AttackClass.ULTIMATE, ult.attackClass());
        assertEquals(ult.windup() + ult.strike() + ult.hold() + ult.recovery(), ult.cancelAfter());
    }

    @Test
    void everyLightEntryCancelsAfterFiveTicks() {
        for (var e : AttackTimingTable.all().entrySet()) {
            if (e.getValue().attackClass() == AttackClass.LIGHT) {
                assertEquals(5, e.getValue().cancelAfter(), e.getKey());
            }
        }
    }

    @Test
    void unknownWindupsUseTheClassDefaultAndAreMarkedEstimated() {
        AttackTiming t = AttackTimingTable.get("avatarbending:fireball_barrage").orElseThrow();
        assertTrue(t.estimated());
        assertEquals(6, t.windup());
        assertFalse(AttackTimingTable.get("avatarbending:fire_fists").orElseThrow().estimated());
    }

    @Test
    void onlyOffensiveAbilitiesAreGated() {
        assertTrue(AttackTimingTable.gatedFor("avatarbending:fire_fists").isPresent());
        assertTrue(AttackTimingTable.gatedFor("avatarbending:water_whip").isPresent());
        assertTrue(AttackTimingTable.gatedFor("avatarbending:air_shield").isEmpty());
        assertTrue(AttackTimingTable.gatedFor("avatarbending:healing").isEmpty());
        assertTrue(AttackTimingTable.gatedFor("avatarbending:not_an_ability").isEmpty());
    }

    @Test
    void validatorProducesAReportWithoutFailing() {
        List<TimingValidator.Deviation> report = TimingValidator.report(AttackTimingTable.all());
        assertFalse(report.isEmpty(), "current values are known to deviate from the spec ranges");
        // Light cancel is always 5 t, so a light entry never deviates on cancelAfter.
        assertTrue(report.stream().noneMatch(d -> d.field().equals("cancelAfter")));
    }

    @Test
    void validatorFlagsValuesOutsideTheClassRanges() {
        AttackTiming bad = new AttackTiming(2, 2, 4, 8, 5, AttackClass.LIGHT, true, false);
        List<TimingValidator.Deviation> d = TimingValidator.validate("x", bad);
        assertEquals(1, d.size());
        assertEquals("windup", d.get(0).field());

        AttackTiming badCancel = new AttackTiming(6, 2, 4, 8, 7, AttackClass.LIGHT, true, false);
        assertEquals("cancelAfter", TimingValidator.validate("x", badCancel).get(0).field());

        AttackTiming ok = AttackTiming.of(AttackClass.HEAVY, 12, 40, true);
        assertTrue(TimingValidator.validate("x", ok).isEmpty());
        AttackTiming okLight = AttackTiming.of(AttackClass.LIGHT, 6, 10, true);
        assertTrue(TimingValidator.validate("x", okLight).isEmpty());
        AttackTiming okUlt = AttackTiming.of(AttackClass.ULTIMATE, 30, 20, true);
        assertTrue(TimingValidator.validate("x", okUlt).isEmpty());
    }

    @Test
    void earthStrikeBeatsFollowTheShowShape() {
        // fight-feel SPEC 2.3: knee raise + stomp (the tell, >= 6), rock out in 1-2 t (5 at most), hover, launch
        for (String id : new String[] {"earth_fists", "earth_wall_rock_shield", "rock_column"}) {
            AttackTiming t = AttackTimingTable.get("avatarbending:" + id).orElseThrow();
            assertEquals(AttackClass.LIGHT, t.attackClass(), id);
            assertTrue(t.windup() >= 6 && t.windup() <= 10, id + " windup tell " + t.windup());
            assertTrue(t.strike() >= 2 && t.strike() <= 2, id + " rock out " + t.strike() + " (the rock shield was 3 before the debris pass)");
            assertTrue(t.hold() >= 4 && t.hold() <= 6, id + " hover " + t.hold());
            assertEquals(5, t.cancelAfter(), id);
            assertFalse(t.estimated(), id);
        }
        AttackTiming bomb = AttackTimingTable.get("avatarbending:earthquake_stomp_earth_bomb").orElseThrow();
        assertEquals(AttackClass.HEAVY, bomb.attackClass());
        assertEquals(10, bomb.windup(), "stomp tell");
        assertTrue(bomb.strike() <= 2, "rock out in 1-2 ticks (SPEC 2.3), was 4 before the debris pass");
        assertTrue(bomb.hold() >= 10 && bomb.hold() <= 22, "heavy hover 10-22 t, was " + bomb.hold());
        assertEquals(bomb.windup() + bomb.strike() + bomb.hold(), bomb.cancelAfter());
        assertTrue(TimingValidator.validate("earth_bomb", bomb).stream().noneMatch(d -> d.field().equals("windup")
                || d.field().equals("hold") || d.field().equals("strike") || d.field().equals("cancelAfter")));
        AttackTiming surge = AttackTimingTable.get("avatarbending:earth_wave_outward_surge").orElseThrow();
        assertEquals(14, surge.windup(), "the surge leaves on the clip's push beat (was recorded as 8)");
    }
}
