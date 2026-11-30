package com.avatarbending.core.water;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** D2: scheduled melts survive a save/load (restart). */
class IceMeltDataTest {
    @Test
    void saveThenLoadKeepsEveryEntry() {
        IceMeltData data = new IceMeltData();
        data.queue().schedule(123456789L, 4000L, true);
        data.queue().schedule(-42L, 9000L, false);

        IceMeltData loaded = IceMeltData.load(data.save(new CompoundTag()));

        assertEquals(2, loaded.queue().size());
        assertTrue(loaded.queue().isScheduled(123456789L));
        MeltQueue.Entry water = loaded.queue().pollDue(4000L, 10).get(0);
        assertEquals(123456789L, water.pos());
        assertEquals(4000L, water.dueTick());
        assertTrue(water.revertToWater());
        assertFalse(loaded.queue().pollDue(9000L, 10).get(0).revertToWater());
    }

    /** Fix batch minor: the placed ice kind survives a restart, so only that exact block melts. */
    @Test
    void thePlacedIceKindIsSaved() {
        IceMeltData data = new IceMeltData();
        data.queue().schedule(7L, 100L, false, true);
        data.queue().schedule(8L, 100L, true);
        IceMeltData loaded = IceMeltData.load(data.save(new CompoundTag()));
        for (MeltQueue.Entry e : loaded.queue().pollDue(100L, 10)) {
            assertEquals(e.pos() == 7L, e.packed(), "entry " + e.pos());
        }
    }

    @Test
    void clearForgetsEverything() {
        IceMeltData data = new IceMeltData();
        data.queue().schedule(7L, 100L, false);
        data.clear();
        assertEquals(0, data.queue().size());
        assertTrue(data.queue().pollDue(1000L, 10).isEmpty());
    }
}
