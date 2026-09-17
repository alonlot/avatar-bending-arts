package com.avatarbending.core;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BenderStateTest {
    private static final String JAB = "avatarbending:fire_fists";
    private static final String LIGHTNING = "avatarbending:lightning";

    @Test
    void startsAsANonBender() {
        BenderState s = new BenderState();
        assertEquals(Element.NONE, s.getElement());
        assertEquals(MasteryTier.NOVICE, s.getTier());
    }

    @Test
    void awakeningSetsTheElementOnce() {
        BenderState s = new BenderState();
        assertTrue(s.awaken(Element.FIRE));
        assertEquals(Element.FIRE, s.getElement());
        assertFalse(s.awaken(Element.WATER), "element must be permanent");
        assertEquals(Element.FIRE, s.getElement());
    }

    @Test
    void awakeningToNoneIsRejected() {
        BenderState s = new BenderState();
        assertFalse(s.awaken(Element.NONE));
    }

    @Test
    void nonBenderCannotLearn() {
        BenderState s = new BenderState();
        assertEquals(BenderState.LearnResult.NOT_A_BENDER,
                s.learn(JAB, Element.FIRE, MasteryTier.NOVICE));
    }

    @Test
    void learningTheRightElementAtTheRightTierSucceeds() {
        BenderState s = new BenderState();
        s.awaken(Element.FIRE);
        assertEquals(BenderState.LearnResult.LEARNED,
                s.learn(JAB, Element.FIRE, MasteryTier.NOVICE));
        assertTrue(s.hasLearned(JAB));
    }

    @Test
    void wrongElementScrollIsRefused() {
        BenderState s = new BenderState();
        s.awaken(Element.FIRE);
        assertEquals(BenderState.LearnResult.WRONG_ELEMENT,
                s.learn("avatarbending:water_whip", Element.WATER, MasteryTier.NOVICE));
        assertFalse(s.hasLearned("avatarbending:water_whip"));
    }

    @Test
    void masterTierScrollIsRefusedToANovice() {
        BenderState s = new BenderState();
        s.awaken(Element.FIRE);
        assertEquals(BenderState.LearnResult.TIER_TOO_LOW,
                s.learn(LIGHTNING, Element.FIRE, MasteryTier.MASTER));
        s.setTier(MasteryTier.MASTER);
        assertEquals(BenderState.LearnResult.LEARNED,
                s.learn(LIGHTNING, Element.FIRE, MasteryTier.MASTER));
    }

    @Test
    void learningTwiceReportsAlreadyKnown() {
        BenderState s = new BenderState();
        s.awaken(Element.FIRE);
        s.learn(JAB, Element.FIRE, MasteryTier.NOVICE);
        assertEquals(BenderState.LearnResult.ALREADY_KNOWN,
                s.learn(JAB, Element.FIRE, MasteryTier.NOVICE));
    }

    @Test
    void onlyLearnedAbilitiesCanBeEquipped() {
        BenderState s = new BenderState();
        s.awaken(Element.FIRE);
        assertFalse(s.equip(JAB));
        s.learn(JAB, Element.FIRE, MasteryTier.NOVICE);
        assertTrue(s.equip(JAB));
        assertEquals(JAB, s.getEquipped());
    }

    @Test
    void learnedSetIsNotExternallyMutable() {
        BenderState s = new BenderState();
        s.awaken(Element.FIRE);
        s.learn(JAB, Element.FIRE, MasteryTier.NOVICE);
        assertThrows(UnsupportedOperationException.class,
                () -> s.getLearned().add("avatarbending:cheat"));
    }

    @Test
    void reLearningAKnownAbilityAfterTierDropStillReportsAlreadyKnown() {
        BenderState s = new BenderState();
        s.awaken(Element.FIRE);
        s.setTier(MasteryTier.MASTER);
        s.learn(LIGHTNING, Element.FIRE, MasteryTier.MASTER);
        s.setTier(MasteryTier.NOVICE);
        assertEquals(BenderState.LearnResult.ALREADY_KNOWN,
                s.learn(LIGHTNING, Element.FIRE, MasteryTier.MASTER));
    }

    @Test
    void learningTheFirstAbilityAutoEquipsItWithoutExplicitEquip() {
        BenderState s = new BenderState();
        s.awaken(Element.FIRE);
        s.learn(JAB, Element.FIRE, MasteryTier.NOVICE);
        assertEquals(JAB, s.getEquipped());
    }

    @Test
    void learningASecondAbilityDoesNotChangeTheEquippedOne() {
        BenderState s = new BenderState();
        s.awaken(Element.FIRE);
        s.setTier(MasteryTier.MASTER);
        s.learn(JAB, Element.FIRE, MasteryTier.NOVICE);
        s.learn(LIGHTNING, Element.FIRE, MasteryTier.MASTER);
        assertEquals(JAB, s.getEquipped());
    }

    @Test
    void forceElementToNoneResetsEverything() {
        BenderState s = new BenderState();
        s.awaken(Element.FIRE);
        s.learn(JAB, Element.FIRE, MasteryTier.NOVICE);
        s.forceElement(Element.NONE);
        assertEquals(Element.NONE, s.getElement());
        assertTrue(s.getLearned().isEmpty());
        assertEquals("", s.getEquipped());
        assertEquals(MasteryTier.NOVICE, s.getTier());
    }

    @Test
    void forceElementCanOverrideAnExistingElement() {
        BenderState s = new BenderState();
        s.awaken(Element.FIRE);
        s.forceElement(Element.WATER);
        assertEquals(Element.WATER, s.getElement());
    }

    @Test
    void freshStateWiresUpChiAndCooldowns() {
        BenderState s = new BenderState();
        assertEquals(BenderState.DEFAULT_MAX_CHI, s.chi().getMax());
        assertEquals(BenderState.DEFAULT_MAX_CHI, s.chi().get());
        assertTrue(s.cooldowns().isReady("anything"));
    }
}
