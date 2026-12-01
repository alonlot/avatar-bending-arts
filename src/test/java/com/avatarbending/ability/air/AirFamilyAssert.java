package com.avatarbending.ability.air;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.Element;
import com.avatarbending.primitive.AnimationPhase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The shared definition check of every air family (Plan 4B Tasks 9-26): the family is registered
 * through the REAL shared {@link Abilities#bootstrap} (so the one line in {@link AirAbilities#bootstrap}
 * is exercised), every slot is the {@link AirTechnique} of its {@link AirTuning} row, the modifier and
 * shift inputs resolve to the given variants (or back to the root when a slot is empty), and every id
 * plays its own release clip with the clip's strike keyframe (R4B-ANIM, R-AIR-STRIKE).
 */
final class AirFamilyAssert {
    private AirFamilyAssert() {}

    /**
     * @param modifier the MODIFIER variant id, or null when the family has none
     * @param shift    the SHIFT variant id, or null when the family has none
     */
    static void assertFamily(String root, String modifier, String shift) {
        Abilities.bootstrap();
        Ability r = Abilities.REGISTRY.get(root).orElseThrow(
                () -> new AssertionError(root + " is not registered through Abilities.bootstrap"));
        assertEquals(root, r.family(), root + " is a family root");
        assertEquals(modifier != null ? modifier : root, Abilities.REGISTRY.resolve(root, AbilityVariant.MODIFIER),
                "the modifier slot of " + root);
        assertEquals(shift != null ? shift : root, Abilities.REGISTRY.resolve(root, AbilityVariant.SHIFT),
                "the shift slot of " + root);
        for (String id : new String[] {root, modifier, shift}) {
            if (id == null) continue;
            Ability a = Abilities.REGISTRY.get(id).orElseThrow(() -> new AssertionError(id + " is not registered"));
            assertTrue(a instanceof AirTechnique, id + " must be an AirTechnique");
            AirTuning.Entry row = AirTuning.of(id);
            assertEquals(Element.AIR, a.element(), id);
            assertEquals(row.tier(), a.requiredTier(), id + " tier");
            assertEquals(row.chi(), a.chiCost(), 1e-6f, id + " chi");
            assertEquals(row.cooldown(), a.cooldownTicks(), id + " cooldown");
            assertEquals(row.variant(), a.variant(), id + " variant");
            assertEquals(root, a.family(), id + " belongs to " + root);
            assertEquals(row.charged(), a.usesCharge(), id + " charged");
            assertEquals(AirClips.of(id).release(),
                    Abilities.ANIMATIONS.clipFor(id, AnimationPhase.RELEASE).orElseThrow(),
                    id + " plays its own release clip (R4B-ANIM)");
            int strike = ((AirTechnique) a).strikeTicks();
            assertTrue(strike > 0, id + " lands on a non-zero strike keyframe (R-AIR-STRIKE)");
            assertEquals(strike, Abilities.ANIMATIONS.strikeTicks(id), id + ": client and server agree on the strike tick");
        }
    }
}
