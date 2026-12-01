package com.avatarbending.ability.air;

import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.entity.air.AirProjectileConstruct;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Plan 4B Task 10: Air Ball (spec ability 2) - the family, the ball and the levitation sphere. */
class AirBallDefinitionTest {
    private static final Vec3 NORTH = new Vec3(0, 0, -1);

    @Test
    void airBallIsABallAndALevitation() {
        AirFamilyAssert.assertFamily(AirBall.ID, AirBall.LEVITATE, null);
    }

    @Test
    void onlySmallThingsRideTheBall() {
        // R4B-LEVITATE-SMALL: at most a 1x1-block box.
        assertTrue(AirBall.isSmall(0.6f, 0.7f), "a chicken-sized creature");
        assertTrue(AirBall.isSmall(0.25f, 0.25f), "an item");
        assertTrue(AirBall.isSmall(1.0f, 1.0f), "exactly one block still fits");
        assertFalse(AirBall.isSmall(1.4f, 0.9f), "too wide");
        assertFalse(AirBall.isSmall(0.6f, 1.95f), "a person is too tall");
    }

    @Test
    void theBallIsASpiralSphereThatKnocksBackAndThrowsOffBalance() {
        for (float charge : new float[] {0f, 0.5f, 1f}) {
            AirProjectileConstruct.Params b = AirBall.ball(NORTH, charge, 1f, 1f);
            assertEquals(AirProjectileConstruct.Shape.BALL, b.shape());
            assertEquals(AirLinks.Hit.SPIRAL, b.hit(), "a spiral technique (R4B-SPIRAL)");
            assertTrue(b.knockback() > 0f && b.damage() > 0f, "a cannonball of air");
            assertTrue(b.offBalanceTicks() > 0, "off-balance (spec 2)");
            assertTrue(b.gusts(), "it puts out flames where it strikes");
            assertTrue(!b.cuts() && !b.shears() && !b.pierce(), "a ball neither cuts nor pierces");
        }
    }

    @Test
    void aHeldBallIsLargerSlowerAndHeavier() {
        AirProjectileConstruct.Params tap = AirBall.ball(NORTH, 0f, 1f, 1f);
        AirProjectileConstruct.Params held = AirBall.ball(NORTH, 1f, 1f, 1f);
        assertTrue(held.halfWidth() > tap.halfWidth() && held.hitRadius() > tap.hitRadius(), "larger");
        assertTrue(held.speed() < tap.speed(), "slower");
        assertTrue(held.damage() > tap.damage() && held.knockback() > tap.knockback(), "heavier");
        assertTrue(held.offBalanceTicks() > tap.offBalanceTicks(), "a heavier ball staggers longer");
    }

    @Test
    void theLevitationSphereIsHarmless() {
        for (float charge : new float[] {0f, 1f}) {
            AirProjectileConstruct.Params lev = AirBall.levitation(NORTH, charge, 1f);
            assertEquals(0f, lev.damage(), "the fruit pie launch is harmless (spec 8)");
            assertEquals(0, lev.offBalanceTicks(), "a carry, not a strike");
            assertEquals(AirProjectileConstruct.Shape.BALL, lev.shape());
            assertTrue(lev.speed() < AirBall.ball(NORTH, 1f, 1f, 1f).speed(), "it floats, slower than any thrown ball");
        }
        assertTrue(AirBall.levitation(NORTH, 1f, 1f).range() > AirBall.levitation(NORTH, 0f, 1f).range(),
                "a held levitation carries further");
    }

    @Test
    void aSphereWithALoadFliesAShortWayThenHoldsItTwoToThreeSeconds() {
        AirProjectileConstruct.Params lev = AirBall.levitation(NORTH, 0f, 1f);
        AirProjectileConstruct.Params load = AirBall.carrying(NORTH, 0f, 1f);
        assertEquals(0f, load.damage(), "still harmless");
        assertEquals(lev.speed(), load.speed(), 1e-9, "the same slow sphere");
        assertEquals(AirProjectileConstruct.Shape.BALL, load.shape());
        assertTrue(load.halfWidth() > lev.halfWidth(), "big enough to hold the load inside");
        assertTrue(AirBall.CARRY_RUN > 2.0 && AirBall.CARRY_RUN < load.range(), "it flies a little, well inside its range");
        double hoverSeconds = AirBall.HOVER_TICKS / 20.0;
        assertTrue(hoverSeconds >= 2.0 && hoverSeconds <= 3.0, "the hover lasts 2-3 s, was " + hoverSeconds);
        assertTrue(AirBall.HOVER_LIFT >= 0.5 && AirBall.HOVER_LIFT <= 1.5, "the load is lifted about a block");
        assertTrue(AirBall.HOVER_RISE_TICKS < AirBall.HOVER_TICKS, "the lift happens within the hover");
    }

    @Test
    void theStaffFocusScalesRangeAndDamage() {
        AirProjectileConstruct.Params bare = AirBall.ball(NORTH, 1f, 1f, 1f);
        AirProjectileConstruct.Params staff = AirBall.ball(NORTH, 1f, 1.5f, 1.25f);
        assertEquals(bare.range() * 1.5, staff.range(), 1e-6);
        assertEquals(bare.damage() * 1.25f, staff.damage(), 1e-5f);
        assertEquals(AirBall.levitation(NORTH, 0f, 1f).range() * 1.5, AirBall.levitation(NORTH, 0f, 1.5f).range(), 1e-6);
    }

    @Test
    void theBallHumsInFlightButABlastPacketDoesNot() {
        assertEquals("air_ball_flight_loop", AirLinks.flightLoopCue(AirBall.ID).orElseThrow());
        assertEquals("air_ball_flight_loop", AirLinks.flightLoopCue(AirBall.LEVITATE).orElseThrow());
        assertTrue(AirLinks.flightLoopCue(AirBlast.ID).isEmpty(), "a blast packet is a single whoosh, no loop");
    }
}
