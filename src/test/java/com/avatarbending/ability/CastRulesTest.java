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

    private static BenderState fireBender(MasteryTier tier, String... learnedRoots) {
        BenderState s = new BenderState();
        s.forceElement(Element.FIRE);
        s.setTier(tier);
        s.restoreLearned(Set.of(learnedRoots));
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
}
