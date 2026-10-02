package com.avatarbending.ability;

import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.primitive.AnimationPhase;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Flame Knives (Fire spec ability 4) as registered: one family, three Novice fire abilities. */
class FlameKnivesDefinitionTest {
    private static final String ROOT = "avatarbending:flame_knives";
    private static final String BLOWTORCH = "avatarbending:flame_knives_blowtorch";
    private static final String HEAT_TOUCH = "avatarbending:flame_knives_heat_touch";

    @Test
    void allThreeAbilitiesAreRegisteredNoviceFireWithCostsAndCooldowns() {
        Abilities.bootstrap();
        for (String id : List.of(ROOT, BLOWTORCH, HEAT_TOUCH)) {
            Ability a = Abilities.REGISTRY.get(id).orElseThrow(() -> new AssertionError("missing " + id));
            assertInstanceOf(ServerAbility.class, a, id + " must be executable on the server");
            assertEquals(Element.FIRE, a.element(), id);
            assertEquals(MasteryTier.NOVICE, a.requiredTier(), id);
            assertTrue(a.chiCost() > 0f, id + " must cost chi");
            assertTrue(a.cooldownTicks() > 0, id + " must have a cooldown");
        }
    }

    @Test
    void blowtorchIsTheModifierVariantAndHeatTouchTheShiftVariantOfTheRoot() {
        Abilities.bootstrap();
        Ability root = Abilities.REGISTRY.get(ROOT).orElseThrow();
        Ability blowtorch = Abilities.REGISTRY.get(BLOWTORCH).orElseThrow();
        Ability touch = Abilities.REGISTRY.get(HEAT_TOUCH).orElseThrow();

        assertEquals(AbilityVariant.PRIMARY, root.variant());
        assertEquals(ROOT, root.family());
        assertEquals(AbilityVariant.MODIFIER, blowtorch.variant());
        assertEquals(ROOT, blowtorch.family());
        assertEquals(AbilityVariant.SHIFT, touch.variant());
        assertEquals(ROOT, touch.family());

        assertEquals(BLOWTORCH, Abilities.REGISTRY.resolve(ROOT, AbilityVariant.MODIFIER));
        assertEquals(HEAT_TOUCH, Abilities.REGISTRY.resolve(ROOT, AbilityVariant.SHIFT));
        assertEquals(ROOT, Abilities.REGISTRY.resolve(ROOT, AbilityVariant.PRIMARY));
    }

    @Test
    void onlyTheRootIsOfferedToTheWheel() {
        Abilities.bootstrap();
        List<String> roots = Abilities.REGISTRY.familyRoots(Element.FIRE).stream().map(Ability::id).toList();
        assertTrue(roots.contains(ROOT));
        assertFalse(roots.contains(BLOWTORCH), "a variant must never be a wheel entry");
        assertFalse(roots.contains(HEAT_TOUCH), "a variant must never be a wheel entry");
    }

    @Test
    void everyAbilityHasItsOwnReleaseClipAndSharesTheGuardWindup() {
        Abilities.bootstrap();
        assertEquals("avatarbending:flame_knives_release",
                Abilities.ANIMATIONS.clipFor(ROOT, AnimationPhase.RELEASE).orElseThrow());
        assertEquals("avatarbending:flame_knives_blowtorch_release",
                Abilities.ANIMATIONS.clipFor(BLOWTORCH, AnimationPhase.RELEASE).orElseThrow());
        assertEquals("avatarbending:flame_knives_heat_touch_release",
                Abilities.ANIMATIONS.clipFor(HEAT_TOUCH, AnimationPhase.RELEASE).orElseThrow());
        for (String id : List.of(ROOT, BLOWTORCH, HEAT_TOUCH)) {
            assertEquals("avatarbending:flame_knives_windup",
                    Abilities.ANIMATIONS.clipFor(id, AnimationPhase.WINDUP).orElseThrow(), id);
            assertTrue(Abilities.ANIMATIONS.clipFor(id, AnimationPhase.LOOP).isEmpty(),
                    id + " does not charge, so it has no charge-hold loop");
        }
    }

    @Test
    void onlyTheSlashWaitsForItsStrikeBeat() {
        Abilities.bootstrap();
        assertEquals(2, Abilities.ANIMATIONS.strikeTicks(ROOT),
                "the slash lands at 0.1 s into the release clip = 2 ticks");
        assertEquals(0, Abilities.ANIMATIONS.strikeTicks(BLOWTORCH), "a beam is drawn at once");
        assertEquals(0, Abilities.ANIMATIONS.strikeTicks(HEAT_TOUCH), "a touch is drawn at once");
    }
}
