package com.avatarbending.ability.air;

import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.bending.HoverMath;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Plan 4B Task 20: Air Spout (spec ability 12) - the family, the column's height and the board's steering. */
class AirSpoutDefinitionTest {
    @Test
    void airSpoutIsAFamilyOfThree() {
        AirFamilyAssert.assertFamily(AirSpout.ID, AirSpout.LEVITATION, AirSpout.CLOUD);
    }

    @Test
    void theBracketTechniqueIsAdeptAndNeverAnAttack() {
        for (String id : new String[] {AirSpout.ID, AirSpout.LEVITATION, AirSpout.CLOUD}) {
            assertEquals(MasteryTier.ADEPT, AirTuning.of(id).tier(), id);
            assertFalse(AirTuning.offensive(id), id);
        }
    }

    @Test
    void theColumnRisesSixToTenBlocks() {
        assertEquals(6f, AirSpout.spoutHeight(0f), 1e-6f, "tapped: six blocks");
        assertEquals(10f, AirSpout.spoutHeight(1f), 1e-6f, "held: ten (spec 6-10)");
        assertEquals(6f, AirSpout.spoutHeight(Float.NaN), 1e-6f);
        assertTrue(AirSpout.spoutTicks(1f) > AirSpout.spoutTicks(0f), "held longer");
    }

    @Test
    void theHoverClimbsHoldsAndSinksBackGently() {
        assertTrue(HoverMath.verticalSpeed(0, 6) > 0.2, "rising on the column");
        assertEquals(HoverMath.MAX_RISE, HoverMath.verticalSpeed(-100, 6), 1e-9, "a capped climb");
        assertEquals(0.0, HoverMath.verticalSpeed(6.01, 6), 1e-9, "hovering");
        assertTrue(HoverMath.verticalSpeed(8, 6) < 0 && HoverMath.verticalSpeed(80, 6) >= -HoverMath.MAX_SINK, "a gentle sink");
    }

    @Test
    void theBoardSurfsAlongTheLookWithACappedClimb() {
        Vec3 level = AirSpout.boardVelocity(new Vec3(0, 0, 1));
        assertEquals(AirSpout.BOARD_SPEED, level.z, 1e-9);
        assertEquals(0.0, level.y, 1e-9);
        Vec3 up = AirSpout.boardVelocity(new Vec3(0, 1, 0));
        assertEquals(AirSpout.BOARD_MAX_CLIMB, up.y, 1e-9, "never a rocket");
        assertTrue(AirSpout.boardVelocity(new Vec3(0, -0.5, 0.86)).y < 0, "a dive");
    }

    @Test
    void theBoardKeepsItsHeightOverTheGround() {
        Vec3 low = AirSpout.boardVelocity(new Vec3(0, -0.05, 1), 0.0);
        assertTrue(low.y > 0, "on the ground the board lifts off, vy " + low.y);
        Vec3 high = AirSpout.boardVelocity(new Vec3(0, -0.05, 1), 5.0);
        assertTrue(high.y < 0, "well above it, a lowered gaze dives");
        assertEquals(AirSpout.BOARD_SPEED, low.z, 0.01);
    }
}
