package com.avatarbending.ability;

import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** The pure half of {@code AbilityCaster}: family learning, per-variant tier and cooldown. */
class CastRulesTest {

    private record Prim(String id, Element element, MasteryTier requiredTier,
                        float chiCost, int cooldownTicks) implements Ability {}

    private record Var(String id, String family, AbilityVariant variant, Element element,
                       MasteryTier requiredTier, float chiCost, int cooldownTicks)
            implements Ability {}

    private static final String ROOT_ID = "avatarbending:flame_shield";
    private static final Ability ROOT = new Prim(ROOT_ID, Element.FIRE, MasteryTier.ADEPT, 20f, 100);
    private static final Ability SPHERE = new Var("avatarbending:flame_sphere", ROOT_ID,
            AbilityVariant.MODIFIER, Element.FIRE, MasteryTier.MASTER, 40f, 200);

    /** The FIRST learned root is the equipped one (m7), as {@code BenderState.learn} does. */
    private static BenderState fireBender(MasteryTier tier, String... learnedRoots) {
        BenderState s = new BenderState();
        s.forceElement(Element.FIRE);
        s.setTier(tier);
        s.restoreLearned(Set.of(learnedRoots));
        if (learnedRoots.length > 0) s.restoreEquipped(learnedRoots[0]);
        return s;
    }

    @Test
    void aLearnedFamilyAtTheRightTierIsAccepted() {
        assertEquals(CastRules.Refusal.NONE,
                CastRules.check(fireBender(MasteryTier.ADEPT, ROOT_ID), ROOT));
    }

    @Test
    void aVariantIsRefusedWhenItsFamilyIsNotLearned() {
        BenderState s = fireBender(MasteryTier.MASTER);
        assertEquals(CastRules.Refusal.NOT_LEARNED, CastRules.check(s, SPHERE));
    }

    @Test
    void aVariantIsAcceptedOnceTheFamilyRootIsLearned() {
        BenderState s = fireBender(MasteryTier.MASTER, ROOT_ID);
        assertEquals(CastRules.Refusal.NONE, CastRules.check(s, SPHERE));
    }

    @Test
    void aVariantAboveThePlayersTierIsRefusedEvenThoughTheFamilyIsLearned() {
        BenderState s = fireBender(MasteryTier.ADEPT, ROOT_ID);
        assertEquals(CastRules.Refusal.NONE, CastRules.check(s, ROOT), "the root itself is fine");
        assertEquals(CastRules.Refusal.TIER_TOO_LOW, CastRules.check(s, SPHERE));
    }

    @Test
    void cooldownIsTrackedPerVariantId() {
        BenderState s = fireBender(MasteryTier.MASTER, ROOT_ID);
        s.cooldowns().set(ROOT_ID, 100);
        assertEquals(CastRules.Refusal.ON_COOLDOWN, CastRules.check(s, ROOT));
        assertEquals(CastRules.Refusal.NONE, CastRules.check(s, SPHERE),
                "the variant has its own cooldown id");
        s.cooldowns().set(SPHERE.id(), 200);
        assertEquals(CastRules.Refusal.ON_COOLDOWN, CastRules.check(s, SPHERE));
    }

    @Test
    void aNonBenderAndAWrongElementAreRefused() {
        BenderState none = new BenderState();
        assertEquals(CastRules.Refusal.NOT_A_BENDER, CastRules.check(none, ROOT));
        BenderState water = new BenderState();
        water.forceElement(Element.WATER);
        water.setTier(MasteryTier.MASTER);
        water.restoreLearned(Set.of(ROOT_ID));
        water.restoreEquipped(ROOT_ID);
        assertEquals(CastRules.Refusal.WRONG_ELEMENT, CastRules.check(water, ROOT));
    }

    @Test
    void chargeIsClampedAndNonFiniteBecomesZero() {
        assertEquals(0f, CastRules.clampCharge(Float.NaN));
        assertEquals(0f, CastRules.clampCharge(Float.POSITIVE_INFINITY));
        assertEquals(0f, CastRules.clampCharge(-3f));
        assertEquals(1f, CastRules.clampCharge(7f));
        assertEquals(0.4f, CastRules.clampCharge(0.4f));
    }

    @Test
    void chiCostScalesWithChargeAndUsesTheVariantsOwnCost() {
        assertEquals(20f, CastRules.chiCost(ROOT, 0f));
        assertEquals(80f, CastRules.chiCost(SPHERE, 1f));
    }

    // ---- m7: only the EQUIPPED family may be cast ----

    private static final String OTHER_ID = "avatarbending:fire_whip";
    private static final Ability OTHER = new Prim(OTHER_ID, Element.FIRE, MasteryTier.NOVICE, 5f, 10);

    @Test
    void aLearnedButUnequippedFamilyIsRefused() {
        BenderState s = fireBender(MasteryTier.MASTER, ROOT_ID, OTHER_ID); // ROOT_ID equipped
        assertEquals(CastRules.Refusal.NONE, CastRules.check(s, ROOT));
        assertEquals(CastRules.Refusal.NOT_EQUIPPED, CastRules.check(s, OTHER),
                "learned, but a modified client must not cast it without equipping it on the wheel");
        assertTrue(s.equip(OTHER_ID));
        assertEquals(CastRules.Refusal.NONE, CastRules.check(s, OTHER));
        assertEquals(CastRules.Refusal.NOT_EQUIPPED, CastRules.check(s, ROOT), "now the other one is not equipped");
    }

    @Test
    void nothingEquippedMeansNothingCasts() {
        BenderState s = fireBender(MasteryTier.MASTER, ROOT_ID);
        s.restoreEquipped("");
        assertEquals(CastRules.Refusal.NOT_EQUIPPED, CastRules.check(s, ROOT));
    }

    @Test
    void aVariantResolvesAgainstTheEquippedFamilyNotItsOwnId() {
        BenderState s = fireBender(MasteryTier.MASTER, ROOT_ID);
        assertEquals(CastRules.Refusal.NONE, CastRules.check(s, SPHERE),
                "the variant's family root is the equipped one");
        s.restoreLearned(Set.of(ROOT_ID, OTHER_ID));
        s.restoreEquipped(OTHER_ID);
        assertEquals(CastRules.Refusal.NOT_EQUIPPED, CastRules.check(s, SPHERE),
                "a variant of a family that is not equipped is refused");
    }

    // ---- usesCharge: chi and context charge only for abilities that actually scale with it ----

    private record Charger(String id, Element element, MasteryTier requiredTier,
                           float chiCost, int cooldownTicks) implements Ability {
        @Override public boolean usesCharge() { return true; }
    }

    private static final Ability CHARGER = new Charger("avatarbending:charger", Element.FIRE, MasteryTier.NOVICE, 10f, 5);

    @Test
    void anAbilityDoesNotUseChargeUnlessItSaysSo() {
        assertFalse(ROOT.usesCharge(), "the default is: charge is ignored");
        assertFalse(SPHERE.usesCharge());
        assertTrue(CHARGER.usesCharge());
    }

    @Test
    void anAbilityThatIgnoresChargeRunsAtZeroChargeWhateverWasHeld() {
        for (float raw : new float[] {0f, 0.5f, 1f, 7f, Float.NaN}) {
            assertEquals(0f, CastRules.effectiveCharge(ROOT, raw), "raw " + raw);
        }
        assertEquals(20f, CastRules.chiCost(ROOT, CastRules.effectiveCharge(ROOT, 1f)),
                "a fully held charge must not be billed to an ability that ignores it");
    }

    @Test
    void anAbilityThatUsesChargeKeepsTheClampedChargeAndPaysForIt() {
        assertEquals(0.4f, CastRules.effectiveCharge(CHARGER, 0.4f));
        assertEquals(1f, CastRules.effectiveCharge(CHARGER, 7f));
        assertEquals(0f, CastRules.effectiveCharge(CHARGER, Float.NaN));
        assertEquals(20f, CastRules.chiCost(CHARGER, CastRules.effectiveCharge(CHARGER, 1f)), "10 x (1 + 1)");
        assertEquals(10f, CastRules.chiCost(CHARGER, CastRules.effectiveCharge(CHARGER, 0f)));
    }

    // ---- solar eclipse: Fire casts are refused, other elements and other refusals are untouched ----

    @Test
    void aSolarEclipseRefusesAFireCastButNotOtherwise() {
        BenderState s = fireBender(MasteryTier.ADEPT, ROOT_ID);
        assertEquals(CastRules.Refusal.ECLIPSE, CastRules.check(s, ROOT, true));
        assertEquals(CastRules.Refusal.NONE, CastRules.check(s, ROOT, false));
        assertEquals(CastRules.Refusal.NONE, CastRules.check(s, ROOT), "the two-argument form is 'no eclipse'");
    }

    @Test
    void theEclipseRuleIsElementGated() {
        BenderState water = new BenderState();
        water.forceElement(Element.WATER);
        water.setTier(MasteryTier.ADEPT);
        Ability waterRoot = new Prim("avatarbending:tide", Element.WATER, MasteryTier.NOVICE, 10f, 20);
        water.restoreLearned(Set.of(waterRoot.id()));
        water.restoreEquipped(waterRoot.id());
        assertEquals(CastRules.Refusal.NONE, CastRules.check(water, waterRoot, true),
                "an eclipse does not touch a waterbender's casts");
    }

    @Test
    void anEclipseDoesNotMaskTheEarlierRefusals() {
        BenderState s = fireBender(MasteryTier.ADEPT, ROOT_ID);
        s.cooldowns().set(ROOT_ID, 100);
        assertEquals(CastRules.Refusal.ON_COOLDOWN, CastRules.check(s, ROOT, true));
        assertEquals(CastRules.Refusal.TIER_TOO_LOW, CastRules.check(fireBender(MasteryTier.ADEPT, ROOT_ID), SPHERE, true));
    }

    // ---- R-T1-3: the waiveFamily overload skips ONLY NOT_LEARNED and NOT_EQUIPPED ----

    @Test
    void waivingTheFamilyAdmitsAnUnlearnedUnequippedCast() {
        BenderState s = fireBender(MasteryTier.MASTER); // nothing learned, nothing equipped
        assertEquals(CastRules.Refusal.NOT_LEARNED, CastRules.checkWaivingFamily(s, ROOT, false));
        assertEquals(CastRules.Refusal.NONE, CastRules.checkWaivingFamily(s, ROOT, true));
        BenderState learnedOther = fireBender(MasteryTier.MASTER, ROOT_ID, OTHER_ID);
        assertEquals(CastRules.Refusal.NOT_EQUIPPED, CastRules.checkWaivingFamily(learnedOther, OTHER, false));
        assertEquals(CastRules.Refusal.NONE, CastRules.checkWaivingFamily(learnedOther, OTHER, true));
    }

    @Test
    void theTwoArgumentCheckDoesNotWaiveAnything() {
        BenderState s = fireBender(MasteryTier.MASTER);
        assertEquals(CastRules.Refusal.NOT_LEARNED, CastRules.check(s, ROOT));
    }

    @Test
    void aWaivedCastIsStillRefusedOnCooldownElementAndTier() {
        BenderState cooling = fireBender(MasteryTier.MASTER);
        cooling.cooldowns().set(ROOT_ID, 100);
        assertEquals(CastRules.Refusal.ON_COOLDOWN, CastRules.checkWaivingFamily(cooling, ROOT, true));

        BenderState water = new BenderState();
        water.forceElement(Element.WATER);
        water.setTier(MasteryTier.MASTER);
        assertEquals(CastRules.Refusal.WRONG_ELEMENT, CastRules.checkWaivingFamily(water, ROOT, true));

        BenderState novice = fireBender(MasteryTier.NOVICE);
        assertEquals(CastRules.Refusal.TIER_TOO_LOW, CastRules.checkWaivingFamily(novice, ROOT, true),
                "ROOT needs ADEPT");
        assertEquals(CastRules.Refusal.NOT_A_BENDER, CastRules.checkWaivingFamily(new BenderState(), ROOT, true));
    }
}
