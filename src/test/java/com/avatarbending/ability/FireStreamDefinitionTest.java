package com.avatarbending.ability;

import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Fire Stream and its tracking variant as registered abilities (Plan 1D task 6, family model F5). */
class FireStreamDefinitionTest {

    private static final String ROOT = "avatarbending:fire_stream";
    private static final String TRACK = "avatarbending:fire_stream_track";

    @Test
    void bothAreRegisteredAsNoviceFireAbilitiesThatCostChi() {
        Abilities.bootstrap();
        for (String id : new String[] {ROOT, TRACK}) {
            Ability a = Abilities.REGISTRY.get(id).orElseThrow();
            assertEquals(Element.FIRE, a.element());
            assertEquals(MasteryTier.NOVICE, a.requiredTier());
            assertTrue(a.chiCost() > 0f);
            assertTrue(a.cooldownTicks() > 0);
            assertInstanceOf(ServerAbility.class, a, "must be executable on the server");
        }
    }

    @Test
    void theTrackingStreamIsTheModifierVariantOfFireStream() {
        Abilities.bootstrap();
        Ability root = Abilities.REGISTRY.get(ROOT).orElseThrow();
        Ability track = Abilities.REGISTRY.get(TRACK).orElseThrow();
        assertEquals(AbilityVariant.PRIMARY, root.variant());
        assertEquals(ROOT, root.family());
        assertEquals(AbilityVariant.MODIFIER, track.variant());
        assertEquals(ROOT, track.family(), "learning the root must teach the variant");
        assertEquals(TRACK, Abilities.REGISTRY.resolve(ROOT, AbilityVariant.MODIFIER));
        assertEquals(ROOT, Abilities.REGISTRY.resolve(TRACK, AbilityVariant.PRIMARY));
        assertEquals("avatarbending:fire_stream_pillar", Abilities.REGISTRY.resolve(ROOT, AbilityVariant.SHIFT),
                "the shift variant is the fire pillar");
    }

    @Test
    void onlyTheRootIsOfferedOnTheWheelAndLearningEitherTeachesTheFamily() {
        Abilities.bootstrap();
        BenderState state = new BenderState();
        state.forceElement(Element.FIRE);
        var learned = Abilities.REGISTRY.learn(state, TRACK).orElseThrow();
        assertEquals(ROOT, learned.root().id(), "the variant id resolves to the family root");
        assertTrue(state.hasLearned(ROOT));
        assertTrue(Abilities.REGISTRY.available(state).stream().anyMatch(a -> a.id().equals(ROOT)));
        assertTrue(Abilities.REGISTRY.available(state).stream().noneMatch(a -> a.id().equals(TRACK)),
                "a variant is never equippable on its own");
    }

    @Test
    void theHeldChargeIsMeasuredAgainstTheFamilyRootForTheVariant() {
        Abilities.bootstrap();
        assertEquals(ROOT, Abilities.REGISTRY.chargeId(TRACK));
    }

    @Test
    void theRootRegistersItsThreeClipsWithAStrikeBeatAndTheVariantNeedsNone() {
        Abilities.bootstrap();
        var clips = Abilities.ANIMATIONS.get(ROOT).orElseThrow();
        assertEquals("avatarbending:fire_stream_windup", clips.windup());
        assertEquals("avatarbending:fire_stream_charge_loop", clips.loop());
        assertEquals("avatarbending:fire_stream_release", clips.release());
        assertNull(clips.modifier());
        assertEquals(com.avatarbending.ability.fire.FireStream.STRIKE_TICKS, Abilities.ANIMATIONS.strikeTicks(ROOT),
                "the jet is resolved on the release clip's strike beat (after the cock-back), as Fire Whip");
        assertTrue(Abilities.ANIMATIONS.strikeTicks(ROOT) >= 2 && Abilities.ANIMATIONS.strikeTicks(ROOT) <= 4,
                "the jet is out within 2-4 ticks of the release (was 8): the gather glow carries through the cock-back");
        assertTrue(Abilities.ANIMATIONS.get(TRACK).isEmpty(),
                "the variant emits no player spec, so the root's release clip plays via the fallback phase");
    }

    @Test
    void theTrackingVariantIsTheDearerAndSlowerOfTheTwo() {
        Abilities.bootstrap();
        Ability root = Abilities.REGISTRY.get(ROOT).orElseThrow();
        Ability track = Abilities.REGISTRY.get(TRACK).orElseThrow();
        assertTrue(track.chiCost() > root.chiCost());
        assertTrue(track.cooldownTicks() > root.cooldownTicks());
    }
}
