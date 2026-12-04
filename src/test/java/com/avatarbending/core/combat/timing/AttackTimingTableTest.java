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
}
