package com.avatarbending.ability;

import com.avatarbending.ability.fire.LegForms;
import com.avatarbending.ability.fire.LegFormsDropkick;
import com.avatarbending.ability.fire.LegFormsFireBomb;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.primitive.AnimationPhase;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Leg Forms (Fire spec ability 9) as registered: one family, three Adept fire abilities. */
class LegFormsDefinitionTest {
    private static final String ROOT = "avatarbending:leg_forms";
    private static final String DROPKICK = "avatarbending:leg_forms_dropkick";
    private static final String FIRE_BOMB = "avatarbending:leg_forms_fire_bomb";

    @Test
    void idsAreTheCanonOnes() {
        assertEquals(ROOT, LegForms.ID);
        assertEquals(DROPKICK, LegFormsDropkick.ID);
        assertEquals(FIRE_BOMB, LegFormsFireBomb.ID);
    }

    @Test
    void allThreeVariantsAreRegisteredAtAdeptTier() {
        Abilities.bootstrap();
        for (String id : List.of(ROOT, DROPKICK, FIRE_BOMB)) {
            Ability a = Abilities.REGISTRY.get(id).orElseThrow(() -> new AssertionError("missing " + id));
            assertInstanceOf(ServerAbility.class, a, id + " must be executable on the server");
            assertEquals(Element.FIRE, a.element(), id);
            assertEquals(MasteryTier.ADEPT, a.requiredTier(), id);
            assertTrue(a.chiCost() > 0f, id + " must cost chi");
            assertTrue(a.cooldownTicks() > 0, id + " must have a cooldown");
        }
    }

    @Test
    void dropkickIsTheModifierVariantAndFireBombTheShiftVariantOfTheRoot() {
        Abilities.bootstrap();
        Ability root = Abilities.REGISTRY.get(ROOT).orElseThrow();
        Ability dropkick = Abilities.REGISTRY.get(DROPKICK).orElseThrow();
        Ability bomb = Abilities.REGISTRY.get(FIRE_BOMB).orElseThrow();

        assertEquals(AbilityVariant.PRIMARY, root.variant());
        assertEquals(ROOT, root.family());
        assertEquals(AbilityVariant.MODIFIER, dropkick.variant(), "the spec's R is the modifier variant");
        assertEquals(ROOT, dropkick.family());
        assertEquals(AbilityVariant.SHIFT, bomb.variant(), "the spec's shift is the shift variant");
        assertEquals(ROOT, bomb.family());

        assertEquals(DROPKICK, Abilities.REGISTRY.resolve(ROOT, AbilityVariant.MODIFIER));
        assertEquals(FIRE_BOMB, Abilities.REGISTRY.resolve(ROOT, AbilityVariant.SHIFT));
        assertEquals(ROOT, Abilities.REGISTRY.resolve(ROOT, AbilityVariant.PRIMARY));
    }

    @Test
    void onlyTheRootIsOfferedToTheWheel() {
        Abilities.bootstrap();
        List<String> roots = Abilities.REGISTRY.familyRoots(Element.FIRE).stream().map(Ability::id).toList();
        assertTrue(roots.contains(ROOT));
        assertFalse(roots.contains(DROPKICK), "a variant must never be a wheel entry");
        assertFalse(roots.contains(FIRE_BOMB), "a variant must never be a wheel entry");
    }

    @Test
    void theFourCanonKicksAreCoveredByThreeIdsAndNoFourthAbilityWasInvented() {
        Abilities.bootstrap();
        long legForms = Abilities.REGISTRY.all().stream()
                .filter(a -> a.id().startsWith("avatarbending:leg_forms")).count();
        assertEquals(3, legForms, "somersault + spiral share the root (stance decides); dropkick; fire bomb");
        assertTrue(Abilities.REGISTRY.get(LegForms.SPIRAL_ANIMATION_ID).isEmpty(),
                "the spiral flare kick is an ANIMATION id only, never an ability");
        assertTrue(Abilities.REGISTRY.get(LegForms.WAVE_ANIMATION_ID).isEmpty(),
                "the kick wave is an ANIMATION id only, never an ability");
    }

    @Test
    void costsAndCooldownsFollowThePlan() {
        Abilities.bootstrap();
        assertEquals(9f, Abilities.REGISTRY.get(ROOT).orElseThrow().chiCost());
        assertEquals(14, Abilities.REGISTRY.get(ROOT).orElseThrow().cooldownTicks(), "a kick every 13-15 t (was 25)");
        assertEquals(8f, Abilities.REGISTRY.get(DROPKICK).orElseThrow().chiCost());
        assertEquals(20, Abilities.REGISTRY.get(DROPKICK).orElseThrow().cooldownTicks());
        assertEquals(13f, Abilities.REGISTRY.get(FIRE_BOMB).orElseThrow().chiCost());
        assertEquals(45, Abilities.REGISTRY.get(FIRE_BOMB).orElseThrow().cooldownTicks());
    }

    @Test
    void everyCastPathHasItsOwnReleaseClipAndSharesTheWindup() {
        Abilities.bootstrap();
        assertEquals("avatarbending:leg_forms_release",
                Abilities.ANIMATIONS.clipFor(ROOT, AnimationPhase.RELEASE).orElseThrow());
        assertEquals("avatarbending:leg_forms_spiral_release",
                Abilities.ANIMATIONS.clipFor(LegForms.SPIRAL_ANIMATION_ID, AnimationPhase.RELEASE).orElseThrow());
        assertEquals("avatarbending:leg_forms_wave_release",
                Abilities.ANIMATIONS.clipFor(LegForms.WAVE_ANIMATION_ID, AnimationPhase.RELEASE).orElseThrow());
        assertEquals("avatarbending:leg_forms_dropkick_release",
                Abilities.ANIMATIONS.clipFor(DROPKICK, AnimationPhase.RELEASE).orElseThrow());
        assertEquals("avatarbending:leg_forms_fire_bomb_release",
                Abilities.ANIMATIONS.clipFor(FIRE_BOMB, AnimationPhase.RELEASE).orElseThrow());
        for (String id : List.of(ROOT, LegForms.SPIRAL_ANIMATION_ID, LegForms.WAVE_ANIMATION_ID, DROPKICK, FIRE_BOMB)) {
            assertEquals("avatarbending:leg_forms_windup",
                    Abilities.ANIMATIONS.clipFor(id, AnimationPhase.WINDUP).orElseThrow(), id);
            assertTrue(Abilities.ANIMATIONS.clipFor(id, AnimationPhase.LOOP).isEmpty(),
                    id + " does not charge, so it has no charge-hold loop");
        }
    }
}
