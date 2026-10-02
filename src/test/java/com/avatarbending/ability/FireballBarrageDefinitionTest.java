package com.avatarbending.ability;

import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.primitive.AnimationClipSet;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Fireball Barrage (Plan 1D task 7): the family root and its scatter variant are registered correctly. */
class FireballBarrageDefinitionTest {

    private static final String ROOT = "avatarbending:fireball_barrage";
    private static final String SCATTER = "avatarbending:fireball_barrage_scatter";

    @Test
    void bothMembersAreRegisteredAtNoviceTier() {
        Abilities.bootstrap();
        for (String id : new String[] {ROOT, SCATTER}) {
            Ability a = Abilities.REGISTRY.get(id).orElseThrow();
            assertEquals(Element.FIRE, a.element());
            assertEquals(MasteryTier.NOVICE, a.requiredTier());
            assertTrue(a.chiCost() > 0f, "an ability must cost chi");
            assertTrue(a.cooldownTicks() > 0);
        }
    }

    @Test
    void theScatterIsTheModifierVariantOfTheBarrageFamily() {
        Abilities.bootstrap();
        Ability root = Abilities.REGISTRY.get(ROOT).orElseThrow();
        Ability scatter = Abilities.REGISTRY.get(SCATTER).orElseThrow();
        assertEquals(AbilityVariant.PRIMARY, root.variant());
        assertEquals(ROOT, root.family());
        assertEquals(AbilityVariant.MODIFIER, scatter.variant(), "the spec's R is the modifier variant");
        assertEquals(ROOT, scatter.family());
    }

    @Test
    void theModifierKeyResolvesTheFamilyToTheScatterAndShiftFallsBack() {
        Abilities.bootstrap();
        assertEquals(SCATTER, Abilities.REGISTRY.resolve(ROOT, AbilityVariant.MODIFIER));
        assertEquals(ROOT, Abilities.REGISTRY.resolve(ROOT, AbilityVariant.PRIMARY));
        assertEquals(ROOT, Abilities.REGISTRY.resolve(ROOT, AbilityVariant.SHIFT),
                "Fireball Barrage has no shift variant: falls back to the primary");
    }

    @Test
    void onlyTheRootIsOnTheWheel() {
        Abilities.bootstrap();
        assertTrue(Abilities.REGISTRY.isFamilyRoot(ROOT));
        assertFalse(Abilities.REGISTRY.isFamilyRoot(SCATTER));
    }

    @Test
    void theScatterCostsMoreAndRestsLongerThanThePrimary() {
        Abilities.bootstrap();
        Ability root = Abilities.REGISTRY.get(ROOT).orElseThrow();
        Ability scatter = Abilities.REGISTRY.get(SCATTER).orElseThrow();
        assertEquals(9f, root.chiCost(), 1e-6);
        assertEquals(25, root.cooldownTicks());
        assertEquals(11f, scatter.chiCost(), 1e-6);
        assertEquals(35, scatter.cooldownTicks());
    }

    @Test
    void eachMemberHasItsOwnReleaseClipAndSharesTheChamberWindup() {
        Abilities.bootstrap();
        AnimationClipSet root = Abilities.ANIMATIONS.get(ROOT).orElseThrow();
        AnimationClipSet scatter = Abilities.ANIMATIONS.get(SCATTER).orElseThrow();
        assertEquals("avatarbending:fireball_barrage_windup", root.windup());
        assertEquals(root.windup(), scatter.windup());
        assertEquals("avatarbending:fireball_barrage_release", root.release());
        assertEquals("avatarbending:fireball_barrage_scatter_release", scatter.release(),
                "a variant that emits a cast-time spec needs its own release clip");
        assertNull(root.loop(), "the barrage does not charge");
        assertEquals(scatter.release(), root.modifier());
        assertEquals(0, Abilities.ANIMATIONS.strikeTicks(ROOT),
                "the first dart leaves in the cast tick: no strike delay");
    }
}
