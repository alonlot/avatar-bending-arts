package com.avatarbending.client.earth;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class RockShoeGeometryTest {
    @Test
    void formProgressRampsAndClamps() {
        assertEquals(0f, RockShoeGeometry.formProgress(-1, 0f));
        assertEquals(0f, RockShoeGeometry.formProgress(0, 0f));
        assertEquals(0.5f, RockShoeGeometry.formProgress(2, 0f), 1e-6);
        assertEquals(1f, RockShoeGeometry.formProgress(50, 0.5f));
    }

    @Test
    void noBootAtZeroProgress() {
        assertTrue(RockShoeGeometry.boot(0f).isEmpty());
    }

    @Test
    void fullBootCoversTheFootAndIsChunky() {
        List<ArmBox> boot = RockShoeGeometry.boot(1f);
        assertEquals(4, boot.size());
        float minY = Float.MAX_VALUE, maxY = -Float.MAX_VALUE, minZ = Float.MAX_VALUE;
        for (ArmBox b : boot) {
            minY = Math.min(minY, b.y());
            maxY = Math.max(maxY, b.y() + b.sy());
            minZ = Math.min(minZ, b.z());
            assertTrue(b.sx() >= 5f, "wider than the 4 px leg");
        }
        assertTrue(maxY >= 12f, "the sole sits under the foot");
        assertTrue(minY < 8f, "the cuff rises above the ankle");
        assertTrue(minZ < -4f, "the toe cap reaches past the foot");
    }

    @Test
    void bootGrowsWithProgress() {
        float half = RockShoeGeometry.boot(0.5f).get(0).sx();
        float full = RockShoeGeometry.boot(1f).get(0).sx();
        assertTrue(half < full);
    }
}
