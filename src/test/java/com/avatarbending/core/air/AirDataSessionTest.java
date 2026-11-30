package com.avatarbending.core.air;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tasks 7-8: the session-only counters on AirData (never persisted, safe defaults). */
class AirDataSessionTest {

    @Test
    void lastAttackDefaultsToLongAgoWithoutOverflowing() {
        AirData data = new AirData();
        long now = 10L; // a fresh world: a 0 default would read as "just attacked"
        long elapsed = now - data.lastAttackGameTime();
        assertTrue(elapsed > MeditationTracker.ATTACK_GRACE_TICKS, "never attacked means not recently");
        assertTrue(elapsed > 0, "subtraction must not overflow");
    }

    @Test
    void storedUnitsCacheNeverGoesNegative() {
        AirData data = new AirData();
        data.setCachedStoredUnits(-5);
        assertEquals(0, data.cachedStoredUnits());
        data.setCachedStoredUnits(42);
        assertEquals(42, data.cachedStoredUnits());
    }

    @Test
    void sessionFieldsAreNotSerialized() {
        AirData data = new AirData();
        data.setCachedStoredUnits(99);
        data.setLastAttackGameTime(1234L);
        CompoundTag tag = data.serializeNBT();
        AirData reloaded = new AirData();
        reloaded.deserializeNBT(tag);
        assertEquals(0, reloaded.cachedStoredUnits());
        assertFalse(reloaded.meditation().isMeditating());
        assertTrue(reloaded.lastAttackGameTime() < 0, "attack stamp is per session");
    }

    @Test
    void aFreshSessionIsNotInAFightAndIsAReed() {
        AirData data = new AirData();
        long now = 10L;
        assertEquals(0, AgilityModel.fightSeconds(data.combatStartGameTime(), data.lastCombatGameTime(), now),
                "a fresh world is not mid-fight");
        assertTrue(ReedInTheWind.isPassive(data.lastAttackGameTime(), now), "never attacked means passive");
        assertEquals(0, data.reedStreak());
    }

    @Test
    void markCombatStartsThenContinuesAFight() {
        AirData data = new AirData();
        data.markCombat(1000L);
        assertEquals(1000L, data.combatStartGameTime(), "the first blow starts the fight");
        data.markCombat(1100L);
        assertEquals(1000L, data.combatStartGameTime(), "a blow 5 s later continues it");
        assertEquals(1100L, data.lastCombatGameTime());
        assertEquals(5, AgilityModel.fightSeconds(data.combatStartGameTime(), data.lastCombatGameTime(), 1100L));
        data.markCombat(1100L + AgilityModel.COMBAT_TIMEOUT_TICKS + 1);
        assertEquals(1100L + AgilityModel.COMBAT_TIMEOUT_TICKS + 1, data.combatStartGameTime(),
                "after ten quiet seconds a new fight starts fresh");
    }

    @Test
    void reedStreakNeverGoesNegativeAndIsNotSerialized() {
        AirData data = new AirData();
        data.setReedStreak(-3);
        assertEquals(0, data.reedStreak());
        data.setReedStreak(4);
        data.markCombat(500L);
        AirData reloaded = new AirData();
        reloaded.deserializeNBT(data.serializeNBT());
        assertEquals(0, reloaded.reedStreak());
        assertTrue(reloaded.combatStartGameTime() < 0, "combat is per session");
    }

    @Test
    void theHypersensitivityCueIsReadyInAFreshSessionAndNotSerialized() {
        AirData data = new AirData();
        long now = 10L;
        assertTrue(now - data.lastCueGameTime() >= Hypersensitivity.CUE_COOLDOWN_TICKS,
                "a fresh world can cue at once");
        assertTrue(now - data.lastCueGameTime() > 0, "subtraction must not overflow");
        data.setLastCueGameTime(5000L);
        assertEquals(5000L, data.lastCueGameTime());
        AirData reloaded = new AirData();
        reloaded.deserializeNBT(data.serializeNBT());
        assertTrue(reloaded.lastCueGameTime() < 0, "the cue stamp is per session");
    }

    @Test
    void theGliderSessionStartsClearIsNotSerializedAndResets() {
        AirData data = new AirData();
        long now = 10L;
        assertEquals(0, data.hoverTicks());
        assertTrue(now - data.glideStartGameTime() > GliderPhysics.LAUNCH_GRACE_TICKS, "no launch grace in a fresh session");
        assertTrue(now - data.lastGlideGameTime() > 0, "no landing cover in a fresh session, no overflow");
        data.setHoverTicks(-3);
        assertEquals(0, data.hoverTicks(), "never negative");

        data.setHoverTicks(30);
        data.setGlideStartGameTime(500L);
        data.setLastGlideGameTime(600L);
        data.state().setGliding(true);
        AirData reloaded = new AirData();
        reloaded.deserializeNBT(data.serializeNBT());
        assertEquals(0, reloaded.hoverTicks(), "the hover budget is per session");
        assertTrue(reloaded.lastGlideGameTime() < 0, "the landing cover is per session");

        data.resetGliderSession();
        assertEquals(0, data.hoverTicks());
        assertTrue(data.glideStartGameTime() < 0 && data.lastGlideGameTime() < 0);
        assertTrue(data.state().isGliding(), "the reset leaves the persisted flag to the caller (GliderController)");
    }
}
