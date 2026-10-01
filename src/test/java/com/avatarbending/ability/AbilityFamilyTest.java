package com.avatarbending.ability;

import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Plan 1D amendment 4 / ruling R-INPUT: ability families, variant resolution and learning. */
class AbilityFamilyTest {

    private record Prim(String id, Element element, MasteryTier requiredTier,
                        float chiCost, int cooldownTicks) implements Ability {}

    private record Var(String id, String family, AbilityVariant variant, Element element,
                       MasteryTier requiredTier, float chiCost, int cooldownTicks)
            implements Ability {}

    private static final String SHIELD_ID = "avatarbending:flame_shield";
    private static final Ability SHIELD = new Prim(SHIELD_ID, Element.FIRE, MasteryTier.ADEPT, 20f, 100);
    private static final Ability SPHERE = new Var("avatarbending:flame_sphere", SHIELD_ID,
            AbilityVariant.MODIFIER, Element.FIRE, MasteryTier.MASTER, 40f, 200);
    private static final Ability WALL = new Var("avatarbending:flame_wall", SHIELD_ID,
            AbilityVariant.SHIFT, Element.FIRE, MasteryTier.ADEPT, 25f, 120);
    private static final Ability FISTS = new Prim("avatarbending:fire_fists", Element.FIRE,
            MasteryTier.NOVICE, 5f, 10);
    private static final Ability WHIP = new Prim("avatarbending:water_whip", Element.WATER,
            MasteryTier.NOVICE, 6f, 12);

    private AbilityRegistry registry;

    @BeforeEach
    void setUp() {
        registry = new AbilityRegistry();
        registry.register(FISTS);
        registry.register(SHIELD);
        registry.register(SPHERE);
        registry.register(WALL);
        registry.register(WHIP);
    }

    // ---- defaults ----

    @Test
    void aPrimaryIsItsOwnFamilyAndPrimaryVariantByDefault() {
        assertEquals(FISTS.id(), FISTS.family());
        assertEquals(AbilityVariant.PRIMARY, FISTS.variant());
    }

    // ---- resolve ----

    @Test
    void resolvePicksTheRequestedVariantWhenItExists() {
        assertEquals(SPHERE.id(), registry.resolve(SHIELD_ID, AbilityVariant.MODIFIER));
        assertEquals(WALL.id(), registry.resolve(SHIELD_ID, AbilityVariant.SHIFT));
        assertEquals(SHIELD_ID, registry.resolve(SHIELD_ID, AbilityVariant.PRIMARY));
    }

    @Test
    void resolveFallsBackToTheRootWhenTheFamilyHasNoSuchVariant() {
        assertEquals(FISTS.id(), registry.resolve(FISTS.id(), AbilityVariant.MODIFIER));
        assertEquals(FISTS.id(), registry.resolve(FISTS.id(), AbilityVariant.SHIFT));
    }

    @Test
    void resolveNormalisesAnyFamilyMemberToItsRootFirst() {
        assertEquals(WALL.id(), registry.resolve(SPHERE.id(), AbilityVariant.SHIFT));
        assertEquals(SHIELD_ID, registry.resolve(WALL.id(), AbilityVariant.PRIMARY));
    }

    @Test
    void resolveReturnsUnknownAndEmptyIdsUnchanged() {
        assertEquals("avatarbending:nope", registry.resolve("avatarbending:nope", AbilityVariant.MODIFIER));
        assertEquals("", registry.resolve("", AbilityVariant.SHIFT));
    }

    // ---- registration validation ----

    @Test
    void aVariantWhoseFamilyIsNotRegisteredIsRejected() {
        AbilityRegistry r = new AbilityRegistry();
        assertThrows(IllegalArgumentException.class, () -> r.register(SPHERE));
    }

    @Test
    void aVariantMustMatchItsFamilysElement() {
        Ability waterVariant = new Var("avatarbending:odd", SHIELD_ID, AbilityVariant.MODIFIER,
                Element.WATER, MasteryTier.NOVICE, 1f, 1);
        assertThrows(IllegalArgumentException.class, () -> registry.register(waterVariant));
    }

    @Test
    void twoAbilitiesCannotClaimTheSameFamilyVariantSlot() {
        Ability second = new Var("avatarbending:flame_sphere_2", SHIELD_ID,
                AbilityVariant.MODIFIER, Element.FIRE, MasteryTier.MASTER, 1f, 1);
        assertThrows(IllegalStateException.class, () -> registry.register(second));
        assertTrue(registry.get(second.id()).isEmpty(), "a rejected variant must not be registered");
    }

    @Test
    void aVariantCannotHangOffAnotherVariant() {
        Ability nested = new Var("avatarbending:nested", SPHERE.id(), AbilityVariant.SHIFT,
                Element.FIRE, MasteryTier.MASTER, 1f, 1);
        assertThrows(IllegalArgumentException.class, () -> registry.register(nested));
    }

    @Test
    void aVariantCannotBeItsOwnFamily() {
        Ability self = new Var("avatarbending:self", "avatarbending:self", AbilityVariant.SHIFT,
                Element.FIRE, MasteryTier.MASTER, 1f, 1);
        assertThrows(IllegalArgumentException.class, () -> registry.register(self));
    }

    @Test
    void aPrimaryMustBeItsOwnFamily() {
        Ability liar = new Var("avatarbending:liar", SHIELD_ID, AbilityVariant.PRIMARY,
                Element.FIRE, MasteryTier.NOVICE, 1f, 1);
        assertThrows(IllegalArgumentException.class, () -> registry.register(liar));
    }

    // ---- roots ----

    @Test
    void familyRootsListsOnlyPrimariesOfThatElementInRegistrationOrder() {
        assertEquals(List.of(FISTS, SHIELD), registry.familyRoots(Element.FIRE));
        assertEquals(List.of(WHIP), registry.familyRoots(Element.WATER));
    }

    @Test
    void isFamilyRootIsTrueOnlyForPrimaries() {
        assertTrue(registry.isFamilyRoot(SHIELD_ID));
        assertFalse(registry.isFamilyRoot(SPHERE.id()));
        assertFalse(registry.isFamilyRoot("avatarbending:nope"));
        assertFalse(registry.isFamilyRoot(""));
    }

    @Test
    void familyRootOfAVariantIsItsPrimary() {
        assertEquals(SHIELD, registry.familyRoot(WALL.id()).orElseThrow());
        assertEquals(SHIELD, registry.familyRoot(SHIELD_ID).orElseThrow());
        assertTrue(registry.familyRoot("avatarbending:nope").isEmpty());
    }

    // ---- learning teaches the family (and only roots are ever learned) ----

    @Test
    void learningAVariantIdTeachesTheFamilyRootWithTheRootsTier() {
        BenderState state = new BenderState();
        state.awaken(Element.FIRE);
        state.setTier(MasteryTier.ADEPT); // the root needs Adept; the variant would need Master

        var learned = registry.learn(state, SPHERE.id()).orElseThrow();

        assertEquals(BenderState.LearnResult.LEARNED, learned.result());
        assertEquals(SHIELD, learned.root());
        assertTrue(state.hasLearned(SHIELD_ID), "the family root must be learned");
        assertFalse(state.hasLearned(SPHERE.id()), "the variant id itself must never be learned");
        assertEquals(Set.of(SHIELD_ID), state.getLearned());
    }

    @Test
    void learningAVariantRespectsTheRootsTierGate() {
        BenderState state = new BenderState();
        state.awaken(Element.FIRE); // Novice: below the Adept root
        var learned = registry.learn(state, WALL.id()).orElseThrow();
        assertEquals(BenderState.LearnResult.TIER_TOO_LOW, learned.result());
        assertTrue(state.getLearned().isEmpty());
    }

    @Test
    void learningTheSameFamilyTwiceIsAlreadyKnownThroughAnyMember() {
        BenderState state = new BenderState();
        state.awaken(Element.FIRE);
        state.setTier(MasteryTier.MASTER);
        registry.learn(state, SHIELD_ID);
        assertEquals(BenderState.LearnResult.ALREADY_KNOWN,
                registry.learn(state, SPHERE.id()).orElseThrow().result());
    }

    @Test
    void learningAnUnknownIdIsEmpty() {
        assertTrue(registry.learn(new BenderState(), "avatarbending:nope").isEmpty());
    }

    @Test
    void availableOffersRootsOnlyEvenIfAVariantIdLeakedIntoTheLearnedSet() {
        BenderState state = new BenderState();
        state.awaken(Element.FIRE);
        state.setTier(MasteryTier.MASTER);
        state.restoreLearned(Set.of(SHIELD_ID, SPHERE.id()));
        assertEquals(List.of(SHIELD), registry.available(state),
                "the wheel must never offer a variant");
    }
}
