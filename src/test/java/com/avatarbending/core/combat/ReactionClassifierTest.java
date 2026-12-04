package com.avatarbending.core.combat;

import com.avatarbending.core.Element;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReactionClassifierTest {

    @Test
    void lightHitsFlinch() {
        assertEquals(HitReaction.FLINCH, ReactionClassifier.classify(0.5f, false, false, Element.FIRE));
        assertEquals(HitReaction.FLINCH, ReactionClassifier.classify(4.99f, false, false, Element.WATER));
    }

    @Test
    void mediumHitsSkid() {
        assertEquals(HitReaction.SKID, ReactionClassifier.classify(5f, false, false, Element.EARTH));
        assertEquals(HitReaction.SKID, ReactionClassifier.classify(7.99f, false, false, Element.FIRE));
    }

    @Test
    void heavyHitsKnockDown() {
        assertEquals(HitReaction.KNOCKDOWN, ReactionClassifier.classify(8f, false, false, Element.EARTH));
        assertEquals(HitReaction.KNOCKDOWN, ReactionClassifier.classify(22f, false, false, Element.FIRE));
    }

    @Test
    void theHeavyFlagBeatsTheDamageBands() {
        assertEquals(HitReaction.KNOCKDOWN, ReactionClassifier.classify(1f, true, false, Element.WATER));
    }

    @Test
    void aGuardTurnsAKnockdownIntoASkidAndNothingElse() {
        assertEquals(HitReaction.SKID, ReactionClassifier.classify(12f, false, true, Element.FIRE));
        assertEquals(HitReaction.SKID, ReactionClassifier.classify(1f, true, true, Element.FIRE));
        assertEquals(HitReaction.FLINCH, ReactionClassifier.classify(2f, false, true, Element.FIRE));
        assertEquals(HitReaction.SKID, ReactionClassifier.classify(6f, false, true, Element.FIRE));
    }

    @Test
    void airBandsSitOneStepLower() {
        assertEquals(HitReaction.FLINCH, ReactionClassifier.classify(2.99f, false, false, Element.AIR));
        assertEquals(HitReaction.SKID, ReactionClassifier.classify(3f, false, false, Element.AIR));
        assertEquals(HitReaction.SKID, ReactionClassifier.classify(5.99f, false, false, Element.AIR));
        assertEquals(HitReaction.KNOCKDOWN, ReactionClassifier.classify(6f, false, false, Element.AIR));
        // the same damage is only a skid for fire
        assertEquals(HitReaction.SKID, ReactionClassifier.classify(6f, false, false, Element.FIRE));
    }

    @Test
    void heavinessMatchesTheKnockdownBand() {
        assertFalse(ReactionClassifier.isHeavy(7.9f, false, Element.FIRE));
        assertTrue(ReactionClassifier.isHeavy(8f, false, Element.FIRE));
        assertTrue(ReactionClassifier.isHeavy(6f, false, Element.AIR));
        assertTrue(ReactionClassifier.isHeavy(0f, true, Element.EARTH));
    }

    @Test
    void kindsAreOrderedByWeight() {
        assertTrue(HitReaction.SKID.heavierThan(HitReaction.FLINCH));
        assertTrue(HitReaction.KNOCKDOWN.heavierThan(HitReaction.SKID));
        assertTrue(HitReaction.TRAP.heavierThan(HitReaction.KNOCKDOWN));
        assertFalse(HitReaction.FLINCH.heavierThan(HitReaction.FLINCH));
        assertEquals(HitReaction.SKID, HitReaction.byOrdinal(1));
        assertEquals(null, HitReaction.byOrdinal(9));
    }
}
