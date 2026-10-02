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
}
