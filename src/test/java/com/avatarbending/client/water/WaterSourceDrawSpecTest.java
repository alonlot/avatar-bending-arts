package com.avatarbending.client.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.water.WaterChargeVfx;
import com.avatarbending.core.water.WaterSourceRules.SourceKind;
import com.avatarbending.core.water.WaterSplashRules;
import com.avatarbending.vfx.VfxSprite;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The clean rule on the source draw and the wind-up (fight-feel spec 1.7): a few big short blobs, no spray, no mist, nothing on the floor. */
class WaterSourceDrawSpecTest {
    @Test
    void everySourceKindThrowsOnlyAFewBigShortBlobsAndStillShowsADraw() {
        Vec3 s = new Vec3(4, 1, 2), mouth = new Vec3(0.3, 0.6, 0), hand = new Vec3(0, 1.2, 0), body = new Vec3(0, 0, 0);
        List<Vec3> plants = List.of(new Vec3(3, 1, 0), new Vec3(2, 1, 3), new Vec3(-2, 1, 2), new Vec3(1, 1, -3));
        for (SourceKind k : SourceKind.values()) {
            int total = 0;
            for (int a = 0; a <= 10; a++) {
                VfxSpec spec = WaterSourceDrawClient.drawSpec(k, a, 10, s, mouth, hand, body, plants, 7L);
                int tick = 0;
                for (VfxSpec.Emitter e : spec.emitters()) {
                    assertNotEquals(VfxSprite.SPRAY.id(), e.sprite(), k + " spray");
                    assertNotEquals(VfxSprite.MIST.id(), e.sprite(), k + " mist");
                    assertTrue(WaterSplashRules.maxLife(e.lifetimeTicks()) <= WaterSplashRules.MAX_LIFE_TICKS, k + " life " + e.lifetimeTicks());
                    tick += e.baseCount();
                }
                assertTrue(tick <= WaterSourceDrawClient.MAX_BLOBS_PER_TICK, k + " tick " + a + " throws " + tick);
                assertTrue(spec.decals().isEmpty(), "nothing on the floor");
                total += tick;
            }
            assertTrue(total <= 24, k + " a handful over the draw, not a cloud: " + total);
            assertTrue(total >= 4, k + " still shows the water leaving the source: " + total);
        }
    }

    @Test
    void theChargeHoldsShedOnlyBlobsAndNoSpray() {
        Vec3 eye = new Vec3(0, 65, 0), look = new Vec3(0, 0, 1), right = new Vec3(1, 0, 0);
        for (int held = 0; held < 24; held++) {
            for (VfxSpec spec : new VfxSpec[]{WaterChargeVfx.hold(eye, look, 0.8f, held), WaterChargeVfx.twinLoops(eye, look, right, 0.8f, held),
                    WaterChargeVfx.twinWhips(eye, 0.8f, held)}) {
                int blobs = 0;
                for (VfxSpec.Emitter e : spec.emitters()) {
                    if (e.sprite() == VfxSprite.SPARK.id()) continue;
                    assertEquals(VfxSprite.BLOB.id(), e.sprite(), "no spray cloud");
                    assertTrue(WaterSplashRules.maxLife(e.lifetimeTicks()) <= WaterSplashRules.MAX_LIFE_TICKS);
                    blobs += e.baseCount();
                }
                assertTrue(blobs <= 4, "a handful per tick: " + blobs);
            }
        }
    }
}
