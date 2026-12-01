package com.avatarbending.ability.air;

import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.bending.ProjectionMath;
import com.avatarbending.primitive.TargetingMath.Vec;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Plan 4B Task 24: Spiritual Projection (spec ability 16) - the family, its length and the spirit's leash. */
class SpiritualProjectionDefinitionTest {
    @Test
    void spiritualProjectionHasASeekVariantAndNoShift() {
        AirFamilyAssert.assertFamily(SpiritualProjection.ID, SpiritualProjection.SEEK, null);
    }

    @Test
    void itIsAdeptAndNeverAnAttack() {
        assertEquals(MasteryTier.ADEPT, AirTuning.of(SpiritualProjection.ID).tier());
        assertFalse(AirTuning.offensive(SpiritualProjection.ID));
        assertFalse(AirTuning.offensive(SpiritualProjection.SEEK));
    }

    @Test
    void aHoldStaysOutLonger() {
        assertEquals(200, SpiritualProjection.ticks(0f), "10 s");
        assertEquals(600, SpiritualProjection.ticks(1f), "30 s");
        assertEquals(200, SpiritualProjection.ticks(Float.NaN));
    }

    @Test
    void theSpiritNeverStraysPastItsLeash() {
        Vec body = new Vec(0, 0, 0);
        assertEquals(new Vec(0, 0, 10), ProjectionMath.leash(body, new Vec(0, 0, 10), 48), "inside the leash: free");
        Vec far = ProjectionMath.leash(body, new Vec(0, 0, 100), 48);
        assertEquals(48, far.length(), 1e-9, "held at the leash");
        assertTrue(far.z() > 0, "in the same direction");
        assertEquals(body, ProjectionMath.leash(body, new Vec(Double.NaN, 0, 0), 48), "a bad position snaps home");
    }

    @Test
    void theSpiritDriftsLevelUnlessTheGazeIsSteep() {
        Vec slightlyDown = ProjectionMath.drift(new Vec(0, -0.05, 0.9987));
        assertEquals(0.0, slightlyDown.y(), 1e-12, "a lowered gaze does not sink it into the floor");
        assertEquals(1.0, slightlyDown.length(), 1e-9);
        Vec down = ProjectionMath.drift(new Vec(0, -0.8, 0.6));
        assertTrue(down.y() < -0.7, "looking down at a floor sends it down through it");
        assertEquals(Vec.ZERO, ProjectionMath.drift(new Vec(Double.NaN, 0, 0)));
    }
}
