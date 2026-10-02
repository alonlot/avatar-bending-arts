package com.avatarbending.ability;

import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** User rule: in creative mode bending has no cooldown; every other cast rule still applies. */
class CreativeFreeCastingTest {

    private record Prim(String id, Element element, MasteryTier requiredTier,
                        float chiCost, int cooldownTicks) implements Ability {}

    private static final Prim FISTS = new Prim("avatarbending:test_fists", Element.FIRE, MasteryTier.NOVICE, 6f, 8);

    private static BenderState onCooldown() {
        BenderState state = new BenderState();
        state.forceElement(Element.FIRE);
        state.setTier(MasteryTier.NOVICE);
        state.learn(FISTS.id(), Element.FIRE, MasteryTier.NOVICE);
        state.equip(FISTS.id());
        state.cooldowns().set(FISTS.id(), 8);
        return state;
    }

    @Test
    void survivalIsRefusedOnCooldown() {
        assertEquals(CastRules.Refusal.ON_COOLDOWN, CastRules.check(onCooldown(), FISTS, false, false));
    }

    @Test
    void freeCastingIgnoresTheCooldown() {
        assertEquals(CastRules.Refusal.NONE, CastRules.check(onCooldown(), FISTS, false, true));
    }

    @Test
    void freeCastingStillHonoursTheEclipse() {
        assertEquals(CastRules.Refusal.ECLIPSE, CastRules.check(onCooldown(), FISTS, true, true));
    }
}
