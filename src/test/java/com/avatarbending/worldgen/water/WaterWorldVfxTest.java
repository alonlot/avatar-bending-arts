package com.avatarbending.worldgen.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.water.SpiritOasisRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WaterWorldVfxTest {

    private static final BlockPos T = new BlockPos(10, 64, 10);
    private static final Vec3 V = new Vec3(10.5, 64, 10.5);

    @Test
    void everySpecBuildsWithinVfxSpecLimits() {
        assertNotNull(WaterWorldVfx.targetLitSpec(T, T.offset(3, 0, 0), 8));
        assertNotNull(WaterWorldVfx.targetLitSpec(T, T, 4));
        assertNotNull(WaterWorldVfx.targetStruckSpec(T, T.offset(0, 0, 3)));
        assertNotNull(WaterWorldVfx.awakeningSpec(V));
        assertNotNull(WaterWorldVfx.chiTraceSpec(V, V.add(2, 0.5, 1)));
        assertNotNull(WaterWorldVfx.chiSuccessSpec(V));
        assertNotNull(WaterWorldVfx.chiFailSpec(V));
        for (WaterWorldVfx.OfferingEffect e : WaterWorldVfx.OfferingEffect.values()) {
            assertNotNull(WaterWorldVfx.offeringSpec(T, V, 3.0, e));
            assertNotNull(WaterWorldVfx.offeringSpec(T, null, 3.0, e));
        }
        assertNotNull(WaterWorldVfx.offeringSpec(T, V, 2.5));
        assertNotNull(WaterWorldVfx.riteArmedSpec(V));
        assertNotNull(WaterWorldVfx.riteCompleteSpec(V));
        assertNotNull(WaterWorldVfx.eclipseSpec(V));
        for (Direction d : Direction.Plane.HORIZONTAL) assertNotNull(WaterWorldVfx.lockBentSpec(V, d));
    }

    @Test
    void offeringEffectFollowsTheVerdict() {
        for (SpiritOasisRules.RiteVerdict v : SpiritOasisRules.RiteVerdict.values()) {
            assertEquals(v == SpiritOasisRules.RiteVerdict.ARMED ? WaterWorldVfx.OfferingEffect.FULL
                    : WaterWorldVfx.OfferingEffect.SMALL, WaterWorldVfx.offeringEffectFor(v), v.name());
        }
    }

    @Test
    void theSmallOfferingIsClearlySmallerThanTheFullOne() {
        VfxSpec full = WaterWorldVfx.offeringSpec(T, V, 3.0, WaterWorldVfx.OfferingEffect.FULL);
        VfxSpec small = WaterWorldVfx.offeringSpec(T, V, 3.0, WaterWorldVfx.OfferingEffect.SMALL);
        assertTrue(small.meshes().size() < full.meshes().size());
        assertTrue(small.emitters().size() < full.emitters().size());
    }
}
