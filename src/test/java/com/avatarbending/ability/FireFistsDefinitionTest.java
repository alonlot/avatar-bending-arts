package com.avatarbending.ability;

import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FireFistsDefinitionTest {
    @Test
    void fireFistsIsANoviceFireAbility() {
        Abilities.bootstrap();
        Ability a = Abilities.REGISTRY.get("avatarbending:fire_fists").orElseThrow();
        assertEquals(Element.FIRE, a.element());
        assertEquals(MasteryTier.NOVICE, a.requiredTier());
        assertTrue(a.chiCost() > 0f, "an ability must cost chi");
        assertTrue(a.cooldownTicks() >= 0);
    }

    @Test
    void bootstrapIsIdempotent() {
        Abilities.bootstrap();
        int first = Abilities.REGISTRY.all().size();
        Abilities.bootstrap();
        assertEquals(first, Abilities.REGISTRY.all().size(),
                "calling bootstrap twice must not double-register");
    }
}
