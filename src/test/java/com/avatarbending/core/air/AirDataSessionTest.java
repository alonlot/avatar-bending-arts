package com.avatarbending.core.air;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Task 7: the session-only counters on AirData (never persisted, safe defaults). */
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
}
