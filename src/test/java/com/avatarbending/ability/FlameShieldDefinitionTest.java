package com.avatarbending.ability;

import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FlameShieldDefinitionTest {

    private static final String ROOT = "avatarbending:flame_shield";
    private static final String WALL = "avatarbending:flame_shield_wall";
    private static final String SPHERE = "avatarbending:flame_shield_sphere";

    @Test
    void deflectAndWallAreAdeptButSphereIsMaster() {
        Abilities.bootstrap();
        assertEquals(MasteryTier.ADEPT, Abilities.REGISTRY.get(ROOT).orElseThrow().requiredTier());
        assertEquals(MasteryTier.ADEPT, Abilities.REGISTRY.get(WALL).orElseThrow().requiredTier());
        assertEquals(MasteryTier.MASTER, Abilities.REGISTRY.get(SPHERE).orElseThrow().requiredTier(),
                "the spec marks the shift sphere (master) explicitly");
    }

    @Test
    void allThreeAreFireAndCostChiAndHaveACooldown() {
        Abilities.bootstrap();
        for (String id : new String[] {ROOT, WALL, SPHERE}) {
            Ability a = Abilities.REGISTRY.get(id).orElseThrow();
            assertEquals(Element.FIRE, a.element());
            assertTrue(a.chiCost() > 0f, "an ability must cost chi");
            assertTrue(a.cooldownTicks() > 0);
        }
    }

    @Test
    void theWallIsTheModifierAndTheSphereTheShiftVariantOfTheShieldFamily() {
        Abilities.bootstrap();
        Ability root = Abilities.REGISTRY.get(ROOT).orElseThrow();
        Ability wall = Abilities.REGISTRY.get(WALL).orElseThrow();
        Ability sphere = Abilities.REGISTRY.get(SPHERE).orElseThrow();
        assertEquals(AbilityVariant.PRIMARY, root.variant());
        assertEquals(ROOT, root.family());
        assertEquals(AbilityVariant.MODIFIER, wall.variant(), "the spec's R is the modifier variant");
        assertEquals(ROOT, wall.family());
        assertEquals(AbilityVariant.SHIFT, sphere.variant(), "the spec's shift is the shift variant");
        assertEquals(ROOT, sphere.family());
    }

    @Test
    void theInputsResolveTheFamilyToTheRightVariant() {
        Abilities.bootstrap();
        assertEquals(ROOT, Abilities.REGISTRY.resolve(ROOT, AbilityVariant.PRIMARY));
        assertEquals(WALL, Abilities.REGISTRY.resolve(ROOT, AbilityVariant.MODIFIER));
        assertEquals(SPHERE, Abilities.REGISTRY.resolve(ROOT, AbilityVariant.SHIFT));
    }

    @Test
    void onlyTheRootIsOnTheWheel() {
        Abilities.bootstrap();
        assertTrue(Abilities.REGISTRY.isFamilyRoot(ROOT));
        assertFalse(Abilities.REGISTRY.isFamilyRoot(WALL));
        assertFalse(Abilities.REGISTRY.isFamilyRoot(SPHERE));
    }

    @Test
    void theServerChecksTheTierPerVariantSoAnAdeptCannotCastTheSphere() {
        Abilities.bootstrap();
        BenderState state = new BenderState();
        state.forceElement(Element.FIRE);
        state.setTier(MasteryTier.MASTER);
        assertEquals(BenderState.LearnResult.LEARNED, state.learn(ROOT, Element.FIRE, MasteryTier.NOVICE));
        state.equip(ROOT);
        state.setTier(MasteryTier.ADEPT);
        assertEquals(CastRules.Refusal.NONE, CastRules.check(state, Abilities.REGISTRY.get(ROOT).orElseThrow()));
        assertEquals(CastRules.Refusal.NONE, CastRules.check(state, Abilities.REGISTRY.get(WALL).orElseThrow()));
        assertEquals(CastRules.Refusal.TIER_TOO_LOW, CastRules.check(state, Abilities.REGISTRY.get(SPHERE).orElseThrow()),
                "one scroll teaches the whole family but the sphere still needs Master");
        state.setTier(MasteryTier.MASTER);
        assertEquals(CastRules.Refusal.NONE, CastRules.check(state, Abilities.REGISTRY.get(SPHERE).orElseThrow()));
    }

    @Test
    void theShieldBindsItsWholeClipSetUnderEveryIdThatCanStartACast() {
        Abilities.bootstrap();
        var root = Abilities.ANIMATIONS.get(ROOT).orElseThrow();
        assertEquals("avatarbending:flame_shield_windup", root.windup());
        assertEquals("avatarbending:flame_shield_charge_loop", root.loop(), "the shield charges: it has a hold clip");
        assertEquals("avatarbending:flame_shield_release", root.release());
        assertEquals("avatarbending:flame_shield_wall_release", root.modifier());
        var wall = Abilities.ANIMATIONS.get(WALL).orElseThrow();
        assertEquals("avatarbending:flame_shield_wall_release", wall.release(),
                "a wall cast's packet carries the VARIANT id (it emits a cast-time effect), so it needs its own binding");
        var sphere = Abilities.ANIMATIONS.get(SPHERE).orElseThrow();
        assertEquals("avatarbending:flame_shield_sphere_release", sphere.release());
        for (String id : new String[] {ROOT, SPHERE}) {
            assertEquals(0, Abilities.ANIMATIONS.strikeTicks(id), "a server-side entity is visible at once: no strike delay");
        }
        assertEquals(com.avatarbending.ability.fire.FlameShieldWall.STRIKE_TICKS, Abilities.ANIMATIONS.strikeTicks(WALL),
                "the wall rises on the strike beat of its placing sweep (0.3 s)");
    }
}
