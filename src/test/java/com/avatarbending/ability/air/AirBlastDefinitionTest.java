package com.avatarbending.ability.air;

import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.entity.air.AirProjectileConstruct;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Plan 4B Task 9: Air Blast (spec ability 1) - the family, and the shape of its three currents. */
class AirBlastDefinitionTest {
    private static final Vec3 NORTH = new Vec3(0, 0, -1);

    @Test
    void airBlastIsAFamilyOfThree() {
        AirFamilyAssert.assertFamily(AirBlast.ID, AirBlast.KICK, AirBlast.PUSH);
    }

    @Test
    void theHeavyPulseNeedsARealHold() {
        assertTrue(AirBlast.HEAVY_AT > 0f && AirBlast.HEAVY_AT < 1f);
        assertEquals(AirProjectileConstruct.Shape.PACKET, AirBlast.packet(NORTH, 0f, 1f, 1f).shape(), "a tap");
        assertEquals(AirProjectileConstruct.Shape.PACKET,
                AirBlast.packet(NORTH, Math.nextDown(AirBlast.HEAVY_AT), 1f, 1f).shape(), "just short of the hold");
        assertEquals(AirProjectileConstruct.Shape.BALL, AirBlast.packet(NORTH, AirBlast.HEAVY_AT, 1f, 1f).shape(),
                "the thundering gust");
    }

    @Test
    void theThunderingGustIsHeavierSlowerAndWiderThanATap() {
        AirProjectileConstruct.Params tap = AirBlast.packet(NORTH, 0f, 1f, 1f);
        AirProjectileConstruct.Params gust = AirBlast.packet(NORTH, 1f, 1f, 1f);
        assertTrue(gust.damage() > tap.damage(), "harder");
        assertTrue(gust.knockback() > tap.knockback() && gust.lift() > tap.lift(), "throws further");
        assertTrue(gust.speed() < tap.speed(), "slower: the tap is the rapid packet");
        assertTrue(gust.halfWidth() > tap.halfWidth() && gust.hitRadius() > tap.hitRadius(), "a wider body of air");
        assertTrue(tap.range() > gust.range(), "the compressed packet carries further");
        assertEquals(1f, gust.power(), 1e-6f);
    }

    @Test
    void everyBlastGustsAndExtinguishesWithinTheCastCap() {
        for (AirProjectileConstruct.Params p : new AirProjectileConstruct.Params[] {
                AirBlast.packet(NORTH, 0f, 1f, 1f), AirBlast.packet(NORTH, 1f, 1f, 1f), AirBlast.kick(NORTH, 0.5f, 1f, 1f)}) {
            assertTrue(p.gusts(), "R-WORLD: puts out fire and candles where it strikes");
            assertEquals(AirBlast.EDIT_BUDGET, p.editBudget());
            assertEquals(AirLinks.Hit.GUST, p.hit(), "a packet is a gust; only the push is SUSTAINED");
            assertTrue(!p.cuts() && !p.shears() && !p.pierce(), "a blast neither cuts nor pierces");
        }
    }

    @Test
    void theKickSitsBetweenATapAndTheGust() {
        AirProjectileConstruct.Params tap = AirBlast.packet(NORTH, 0f, 1f, 1f);
        AirProjectileConstruct.Params kick = AirBlast.kick(NORTH, 0f, 1f, 1f);
        AirProjectileConstruct.Params gust = AirBlast.packet(NORTH, 1f, 1f, 1f);
        assertTrue(kick.knockback() > tap.knockback() && kick.knockback() < gust.knockback());
        assertTrue(AirBlast.kick(NORTH, 1f, 1f, 1f).knockback() > kick.knockback(), "a held kick drives harder");
    }

    @Test
    void theStaffFocusScalesRangeAndDamage() {
        AirProjectileConstruct.Params bare = AirBlast.packet(NORTH, 1f, 1f, 1f);
        AirProjectileConstruct.Params staff = AirBlast.packet(NORTH, 1f, 1.5f, 1.25f);
        assertEquals(bare.range() * 1.5, staff.range(), 1e-6);
        assertEquals(bare.damage() * 1.25f, staff.damage(), 1e-5f);
    }

    @Test
    void theSustainedPushNeverAcceleratesATargetPastItsHoldSpeed() {
        assertEquals(0.0, AirBlast.holdImpulse(AirBlast.HOLD_SPEED, 1f), 1e-9, "already moving away at the hold speed");
        assertEquals(0.0, AirBlast.holdImpulse(2.0, 1f), 1e-9, "faster than that: left alone");
        double still = AirBlast.holdImpulse(0.0, 1f);
        double charging = AirBlast.holdImpulse(-0.4, 1f);
        assertTrue(still > 0 && charging > still, "a target walking INTO the push is held back hardest");
        assertTrue(charging <= AirBlast.MAX_HOLD_STEP + 1e-9, "one tick never adds more than the step cap");
        assertTrue(AirBlast.holdImpulse(0.0, 0.5f) < still, "a light push holds less");
    }

    @Test
    void theSustainedPushReachesABodyNineBlocksOut() {
        // The cone is measured from the eye (1.62 up) to the body's centre (about 1 up): a target
        // standing 9 blocks ahead is ~9.03 blocks away. At 7 the push stopped short of a target at 7.
        double eyeToCentre = Math.sqrt(9.0 * 9.0 + 0.62 * 0.62);
        assertTrue(AirBlast.PUSH_RANGE >= eyeToCentre, "push range " + AirBlast.PUSH_RANGE);
    }
}
