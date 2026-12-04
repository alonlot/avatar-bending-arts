package com.avatarbending.core.combat;

import com.avatarbending.core.Element;
import com.avatarbending.core.combat.ReactionMotion.Push;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReactionMotionTest {

    private static double blocks(Push p) { return p.horizontal() * ReactionMotion.GROUND_TRAVEL_PER_SPEED; }

    @Test
    void flinchPushesAtLeastThreeQuartersOfABlockFromStandstill() {
        Push p = ReactionMotion.resolve(HitReaction.FLINCH, Element.FIRE, 0, 0, 0, 1, 0);
        assertEquals(ReactionMotion.FLINCH_MIN_BLOCKS, blocks(p), 1e-9);
        assertTrue(p.x() > 0 && p.z() == 0, "away from the hit");
        assertTrue(blocks(p) >= 0.5 && blocks(p) <= 1.0);
    }

    @Test
    void skidSlidesTwoBlocksFromStandstill() {
        Push p = ReactionMotion.resolve(HitReaction.SKID, Element.WATER, 0, 0, 0, 0, -3);
        assertEquals(ReactionMotion.SKID_MIN_BLOCKS, blocks(p), 1e-9);
        assertTrue(p.z() < 0);
        assertTrue(blocks(p) >= 1.0 && blocks(p) <= 3.0);
    }

    @Test
    void anAbilityKnockbackAlreadyPastTheMinimumIsLeftAlone() {
        Push p = ReactionMotion.resolve(HitReaction.FLINCH, Element.AIR, 0.5, 0.2, 0.1, -1, 0);
        assertEquals(0.5, p.x());
        assertEquals(0.2, p.y());
        assertEquals(0.1, p.z());
        Push s = ReactionMotion.resolve(HitReaction.SKID, Element.AIR, 0.95, 0.1, 0, -1, 0);
        assertEquals(0.95, s.x());
    }

    @Test
    void flinchTopUpJustBelowAndAtTheMinimum() {
        double v = ReactionMotion.FLINCH_MIN_BLOCKS / ReactionMotion.GROUND_TRAVEL_PER_SPEED;
        Push at = ReactionMotion.resolve(HitReaction.FLINCH, Element.FIRE, v, 0, 0, 1, 0);
        assertEquals(v, at.x(), 1e-12);
        Push below = ReactionMotion.resolve(HitReaction.FLINCH, Element.FIRE, v - 0.01, 0, 0, 1, 0);
        assertEquals(v, below.x(), 1e-9, "topped up to the minimum, not above");
    }

    @Test
    void aTopUpKeepsTheVerticalSpeed() {
        Push p = ReactionMotion.resolve(HitReaction.SKID, Element.EARTH, 0.05, 0.3, 0, 1, 0);
        assertEquals(0.3, p.y());
    }

    @Test
    void knockdownReplacesTheVelocityWithTheLaunch() {
        Push p = ReactionMotion.resolve(HitReaction.KNOCKDOWN, Element.FIRE, 0.1, -0.5, 0.1, 0, 2);
        assertEquals(0, p.x(), 1e-9);
        assertEquals(ReactionMotion.LAUNCH_SPEED, p.z(), 1e-9);
        assertEquals(ReactionMotion.LAUNCH_UP, p.y());
        assertTrue(p.horizontal() >= 0.6 && p.horizontal() <= 0.9);
    }

    @Test
    void knockdownKeepsAStrongerThrowUpToTheCap() {
        Push strong = ReactionMotion.resolve(HitReaction.KNOCKDOWN, Element.EARTH, 1.0, 0, 0, 1, 0);
        assertEquals(1.0, strong.x(), 1e-9);
        Push huge = ReactionMotion.resolve(HitReaction.KNOCKDOWN, Element.EARTH, 3.0, 0, 0, 1, 0);
        assertEquals(ReactionMotion.MAX_LAUNCH_SPEED, huge.x(), 1e-9);
    }

    @Test
    void airKnockdownThrowsFarther() {
        Push air = ReactionMotion.resolve(HitReaction.KNOCKDOWN, Element.AIR, 0, 0, 0, 1, 0);
        Push fire = ReactionMotion.resolve(HitReaction.KNOCKDOWN, Element.FIRE, 0, 0, 0, 1, 0);
        assertTrue(air.x() > fire.x());
        assertTrue(air.y() > fire.y());
        assertEquals(ReactionMotion.AIR_LAUNCH_SPEED, air.x(), 1e-9);
    }

    @Test
    void theDirectionFallsBackToTheCurrentVelocityThenPlusZ() {
        Push fromVelocity = ReactionMotion.resolve(HitReaction.KNOCKDOWN, Element.FIRE, -0.2, 0, 0, 0, 0);
        assertTrue(fromVelocity.x() < 0);
        Push none = ReactionMotion.resolve(HitReaction.KNOCKDOWN, Element.FIRE, 0, 0, 0, 0, 0);
        assertTrue(none.z() > 0 && none.x() == 0);
    }

    @Test
    void aTrapDoesNotMove() {
        Push p = ReactionMotion.resolve(HitReaction.TRAP, Element.WATER, 0.3, 0.1, -0.2, 1, 0);
        assertEquals(0.3, p.x());
        assertEquals(0.1, p.y());
        assertEquals(-0.2, p.z());
    }
}
