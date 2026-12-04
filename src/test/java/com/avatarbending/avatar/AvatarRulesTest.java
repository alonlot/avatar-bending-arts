package com.avatarbending.avatar;

import com.avatarbending.ability.Ability;
import com.avatarbending.ability.CastRules;
import com.avatarbending.core.AvatarData;
import com.avatarbending.core.BenderCodec;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AvatarRulesTest {
    private static BenderState master(Element e) {
        BenderState s = new BenderState();
        s.awaken(e);
        s.setTier(MasteryTier.MASTER);
        return s;
    }

    private static Ability ability(String id, Element e, MasteryTier t) {
        return new Ability() {
            public String id() { return id; }
            public Element element() { return e; }
            public MasteryTier requiredTier() { return t; }
            public float chiCost() { return 1; }
            public int cooldownTicks() { return 1; }
        };
    }

    @Test
    void cycleOrderIsFireAirWaterEarth() {
        assertEquals(Element.AIR, AvatarData.nextInCycle(Element.FIRE));
        assertEquals(Element.WATER, AvatarData.nextInCycle(Element.AIR));
        assertEquals(Element.EARTH, AvatarData.nextInCycle(Element.WATER));
        assertEquals(Element.FIRE, AvatarData.nextInCycle(Element.EARTH));
    }

    @Test
    void recognitionNeedsAMasterAndNoOtherAvatar() {
        BenderState s = master(Element.WATER);
        assertEquals(AvatarRules.Recognition.ANOTHER_AVATAR_LIVES, AvatarRules.recognise(s, true));
        assertEquals(AvatarRules.Recognition.OK, AvatarRules.recognise(s, false));
        s.setTier(MasteryTier.ADEPT);
        assertEquals(AvatarRules.Recognition.NOT_MASTER, AvatarRules.recognise(s, false));
        assertEquals(AvatarRules.Recognition.NOT_A_BENDER, AvatarRules.recognise(new BenderState(), false));
    }

    @Test
    void elementsOpenOnlyInCycleOrderAfterMasteringThePreviousOne() {
        BenderState s = master(Element.WATER);
        assertEquals(AvatarRules.Opening.NOT_AVATAR, AvatarRules.canOpen(s, Element.EARTH));
        s.avatar().setAvatar(true);
        assertEquals(AvatarRules.Opening.NOT_NEXT_IN_CYCLE, AvatarRules.canOpen(s, Element.FIRE));
        assertEquals(AvatarRules.Opening.OK, AvatarRules.canOpen(s, Element.EARTH));
        s.avatar().openElement(Element.EARTH);
        assertEquals(AvatarRules.Opening.PREVIOUS_NOT_MASTERED, AvatarRules.canOpen(s, Element.FIRE));
        s.avatar().setExtraTier(Element.EARTH, MasteryTier.MASTER);
        assertEquals(AvatarRules.Opening.OK, AvatarRules.canOpen(s, Element.FIRE));
        s.avatar().openElement(Element.FIRE);
        s.avatar().setExtraTier(Element.FIRE, MasteryTier.MASTER);
        s.avatar().openElement(Element.AIR);
        assertEquals(AvatarRules.Opening.ALL_OPEN, AvatarRules.canOpen(s, Element.AIR));
    }

    @Test
    void castRulesLetTheAvatarBendOpenedElementsAtTheirOwnTier() {
        BenderState s = master(Element.WATER);
        Ability earthNovice = ability("avatarbending:earth_fists", Element.EARTH, MasteryTier.NOVICE);
        Ability earthAdept = ability("avatarbending:mire", Element.EARTH, MasteryTier.ADEPT);
        s.restoreLearned(java.util.Set.of(earthNovice.id(), earthAdept.id()));
        s.restoreEquipped(earthNovice.id());
        assertEquals(CastRules.Refusal.WRONG_ELEMENT, CastRules.check(s, earthNovice));
        s.avatar().setAvatar(true);
        s.avatar().openElement(Element.EARTH);
        assertEquals(CastRules.Refusal.NONE, CastRules.check(s, earthNovice));
        s.restoreEquipped(earthAdept.id());
        assertEquals(CastRules.Refusal.TIER_TOO_LOW, CastRules.check(s, earthAdept), "birth MASTER tier must not leak into EARTH");
        assertEquals(BenderState.LearnResult.TIER_TOO_LOW, s.learn("avatarbending:x", Element.EARTH, MasteryTier.ADEPT));
        s.avatar().setExtraTier(Element.EARTH, MasteryTier.ADEPT);
        assertEquals(CastRules.Refusal.NONE, CastRules.check(s, earthAdept));
    }

    @Test
    void promotionNeedsEveryRootOfTheCurrentTier() {
        BenderState s = master(Element.FIRE);
        s.avatar().setAvatar(true);
        s.avatar().openElement(Element.AIR);
        List<String> roots = List.of("a", "b");
        s.restoreLearned(java.util.Set.of("a"));
        assertNull(AvatarRules.promotion(s, Element.AIR, roots));
        s.restoreLearned(java.util.Set.of("a", "b"));
        assertEquals(MasteryTier.ADEPT, AvatarRules.promotion(s, Element.AIR, roots));
        assertNull(AvatarRules.promotion(s, Element.AIR, List.of()), "no promotion while the element has no abilities");
        assertNull(AvatarRules.promotion(s, Element.FIRE, roots), "the birth element uses the native trials");
    }

    @Test
    void avatarStateGates() {
        BenderState s = master(Element.FIRE);
        s.avatar().setAvatar(true);
        assertEquals(AvatarRules.StateTrigger.NOT_UNLOCKED, AvatarRules.canEnterState(s, 0, false));
        s.avatar().openElement(Element.AIR);
        assertEquals(AvatarRules.StateTrigger.OK, AvatarRules.canEnterState(s, 0, false));
        assertEquals(AvatarRules.StateTrigger.NOT_CONTROLLED, AvatarRules.canEnterState(s, 0, true));
        s.avatar().setStateReadyAt(100);
        assertEquals(AvatarRules.StateTrigger.ON_COOLDOWN, AvatarRules.canEnterState(s, 50, false));
    }

    @Test
    void energybendingLimits() {
        BenderState s = master(Element.FIRE);
        assertEquals(AvatarRules.Energy.NOT_AVATAR, AvatarRules.canEnergybend(s, 0, false, true, true, Element.WATER, Element.NONE));
        s.avatar().setAvatar(true);
        assertEquals(AvatarRules.Energy.NOT_BLESSED, AvatarRules.canEnergybend(s, 0, false, true, true, Element.WATER, Element.NONE));
        s.avatar().setLionTurtleBlessed(true);
        assertEquals(AvatarRules.Energy.NOT_ALL_MASTERED, AvatarRules.canEnergybend(s, 0, false, true, true, Element.WATER, Element.NONE));
        for (Element e : new Element[]{Element.AIR, Element.WATER, Element.EARTH}) {
            s.avatar().openElement(e);
            s.avatar().setExtraTier(e, MasteryTier.MASTER);
        }
        assertEquals(AvatarRules.Energy.OK, AvatarRules.canEnergybend(s, 0, false, true, true, Element.WATER, Element.NONE));
        assertEquals(AvatarRules.Energy.TARGET_NOT_SUBDUED, AvatarRules.canEnergybend(s, 0, false, false, true, Element.WATER, Element.NONE));
        assertEquals(AvatarRules.Energy.TARGET_IS_AVATAR, AvatarRules.canEnergybend(s, 0, true, true, true, Element.WATER, Element.NONE));
        assertEquals(AvatarRules.Energy.NOTHING_TO_RESTORE, AvatarRules.canEnergybend(s, 0, false, true, false, Element.WATER, Element.NONE));
        assertEquals(AvatarRules.Energy.OK, AvatarRules.canEnergybend(s, 0, false, true, false, Element.NONE, Element.WATER));
        s.avatar().setStateTicks(10);
        assertEquals(AvatarRules.Energy.IN_AVATAR_STATE, AvatarRules.canEnergybend(s, 0, false, true, true, Element.WATER, Element.NONE));
        s.avatar().setStateTicks(0);
        s.avatar().setEnergyReadyAt(1000);
        assertEquals(AvatarRules.Energy.ON_COOLDOWN, AvatarRules.canEnergybend(s, 999, false, true, true, Element.WATER, Element.NONE));
    }

    @Test
    void codecRoundTripsTheAvatarAndOldSavesLoadAsNotTheAvatar() {
        BenderState s = master(Element.EARTH);
        s.avatar().setAvatar(true);
        s.avatar().openElement(Element.FIRE);
        s.avatar().setExtraTier(Element.FIRE, MasteryTier.ADEPT);
        s.avatar().setStateReadyAt(123456789L);
        s.avatar().setLionTurtleBlessed(true);
        BenderState back = BenderCodec.read(BenderCodec.write(s));
        assertTrue(back.avatar().isAvatar());
        assertEquals(MasteryTier.ADEPT, back.tierFor(Element.FIRE));
        assertEquals(123456789L, back.avatar().stateReadyAt());
        assertTrue(back.avatar().lionTurtleBlessed());
        Map<String, Object> old = new HashMap<>(BenderCodec.write(master(Element.AIR)));
        assertFalse(old.containsKey(BenderCodec.AVATAR), "a non-Avatar writes no avatar key");
        assertFalse(BenderCodec.read(old).avatar().isAvatar());
    }

    @Test
    void hoverRuleHoldsAnIdleAirAvatarAboutOneBlockUp() {
        assertTrue(AvatarRules.shouldHover(true, true, 0.0, 0.0));
        assertTrue(AvatarRules.shouldHover(true, true, 0.0, 1.2));
        assertFalse(AvatarRules.shouldHover(true, true, 0.0, 1.3), "no hover above 1.2 blocks");
        assertFalse(AvatarRules.shouldHover(true, true, 0.2, 0.0), "moving: no hover");
        assertFalse(AvatarRules.shouldHover(true, false, 0.0, 0.0), "non-air Avatar: no hover");
        assertFalse(AvatarRules.shouldHover(false, true, 0.0, 0.0), "outside the state: no hover");
        assertTrue(AvatarRules.hoverVelocityY(0.0, 1.0) > 0, "below the target: climb");
        assertTrue(AvatarRules.hoverVelocityY(0.0, 1.0) <= 0.12, "climb is gentle");
        assertTrue(AvatarRules.hoverVelocityY(1.1, 1.0) < 0, "above the target: ease down");
        assertEquals(0.0, AvatarRules.hoverVelocityY(1.0, 1.0), 1e-9);
        for (long t = 0; t < 200; t++) {
            double h = AvatarRules.hoverTarget(t);
            assertTrue(h > 0.9 && h < 1.1 && h <= AvatarRules.HOVER_MAX);
        }
    }

    @Test
    void flightIsGrantedOnlyToAnAirAvatarInTheState() {
        assertTrue(AvatarRules.shouldFly(true, true));
        assertFalse(AvatarRules.shouldFly(true, false), "no air: no flight");
        assertFalse(AvatarRules.shouldFly(false, true), "outside the state: no flight");
        assertEquals(0.06f, AvatarRules.FLY_SPEED, 1e-6f);
    }

    @Test
    void theTrailRibbonIsLongOnlyAboveThreeTenthsBlockPerTick() {
        assertEquals(AvatarRules.TRAIL_SHORT_TICKS, AvatarRules.trailTicks(0.0));
        assertEquals(AvatarRules.TRAIL_SHORT_TICKS, AvatarRules.trailTicks(0.3), "exactly 0.3 is still short");
        assertEquals(AvatarRules.TRAIL_SHORT_TICKS, AvatarRules.trailTicks(Double.NaN));
        assertEquals(AvatarRules.TRAIL_SHORT_TICKS, AvatarRules.trailTicks(0.9), "10 blocks at 0.9/tick is 12 ticks: never below the short length");
        int slowFast = AvatarRules.trailTicks(0.32);
        assertTrue(slowFast >= 30 && slowFast <= AvatarRules.TRAIL_MAX_TICKS, "just over 0.3: about 31 ticks, got " + slowFast);
        int mid = AvatarRules.trailTicks(0.5);
        assertEquals(20, mid, "10 blocks of history at 0.5 blocks/tick");
        for (double v = 0.31; v < 3; v += 0.07) {
            int t = AvatarRules.trailTicks(v);
            assertTrue(t >= AvatarRules.TRAIL_SHORT_TICKS && t <= AvatarRules.TRAIL_MAX_TICKS);
            if (v < 0.7) assertTrue(t * v >= AvatarRules.TRAIL_HISTORY_BLOCKS - 1e-9, "history covers 10 blocks at " + v);
        }
    }

    @Test
    void aHardStopOfAFastFlierIsAnImpactButBrakingAndSlowBumpsAreNot() {
        assertTrue(AvatarRules.isImpact(0.7, 0.05));
        assertTrue(AvatarRules.isImpact(0.5, 0.0));
        assertFalse(AvatarRules.isImpact(0.3, 0.0), "too slow to matter");
        assertFalse(AvatarRules.isImpact(0.7, 0.6), "still moving");
        assertFalse(AvatarRules.isImpact(0.7, 0.3), "slowing but not stopped");
        assertFalse(AvatarRules.isImpact(Double.NaN, 0.0));
    }
}
