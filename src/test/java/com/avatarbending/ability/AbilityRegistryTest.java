package com.avatarbending.ability;

import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class AbilityRegistryTest {

    private record TestAbility(String id, Element element, MasteryTier requiredTier,
                               float chiCost, int cooldownTicks) implements Ability {}

    private static final Ability JAB =
            new TestAbility("avatarbending:fire_fists", Element.FIRE, MasteryTier.NOVICE, 5f, 10);
    private static final Ability LIGHTNING =
            new TestAbility("avatarbending:lightning", Element.FIRE, MasteryTier.MASTER, 40f, 200);
    private static final Ability WHIP =
            new TestAbility("avatarbending:water_whip", Element.WATER, MasteryTier.NOVICE, 6f, 12);

    private AbilityRegistry registry;

    @BeforeEach
    void setUp() {
        registry = new AbilityRegistry();
        registry.register(JAB);
        registry.register(LIGHTNING);
        registry.register(WHIP);
    }

    @Test
    void lookupByIdReturnsTheAbility() {
        assertEquals(JAB, registry.get("avatarbending:fire_fists").orElseThrow());
    }

    @Test
    void unknownIdIsEmptyRatherThanNull() {
        assertTrue(registry.get("avatarbending:nope").isEmpty());
    }

    @Test
    void registeringADuplicateIdThrows() {
        assertThrows(IllegalArgumentException.class, () -> registry.register(JAB));
    }

    @Test
    void forElementFiltersByElement() {
        List<Ability> fire = registry.forElement(Element.FIRE);
        assertEquals(2, fire.size());
        assertTrue(fire.contains(JAB));
        assertTrue(fire.contains(LIGHTNING));
    }

    @Test
    void availableReturnsOnlyLearnedAbilities() {
        BenderState state = new BenderState();
        state.awaken(Element.FIRE);
        state.learn(JAB.id(), Element.FIRE, MasteryTier.NOVICE);
        List<Ability> available = registry.available(state);
        assertEquals(List.of(JAB), available);
    }

    @Test
    void availableIsEmptyForANonBender() {
        assertTrue(registry.available(new BenderState()).isEmpty());
    }
}
