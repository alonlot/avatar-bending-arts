package com.avatarbending.ability.air;

import com.avatarbending.ability.Abilities;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.primitive.AnimationPhase;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Plan 4B Task 15: Air Bomb (spec ability 7) - the family and the numbers of its blast. */
class AirBombDefinitionTest {

    @Test
    void airBombIsAFamilyOfThree() {
        AirFamilyAssert.assertFamily(AirBomb.ID, AirBomb.SHOCKWAVE, AirBomb.EXPLOSION);
    }

    @Test
    void theExplosionOfAirIsAMasterTechnique() {
        assertEquals(MasteryTier.MASTER, AirTuning.of(AirBomb.EXPLOSION).tier());
        assertEquals(MasteryTier.ADEPT, AirTuning.of(AirBomb.ID).tier());
    }

    @Test
    void aHigherFallAndATighterHoldMakeAWiderBlastUpToTheCap() {
        assertTrue(AirBomb.radiusFor(2f, 0f, 0f) < AirBomb.radiusFor(6f, 0f, 0f), "a higher fall");
        assertTrue(AirBomb.radiusFor(2f, 0f, 0f) < AirBomb.radiusFor(2f, 1f, 0f), "a tighter hold");
        assertTrue(AirBomb.radiusFor(2f, 0f, 0f) < AirBomb.radiusFor(2f, 0f, AirBomb.SHOCK_BONUS), "the shockwave's bonus");
        assertTrue(AirBomb.radiusFor(6f, 1f, 2f) <= AirBomb.MAX_RADIUS);
        assertEquals(AirBomb.MAX_RADIUS, AirBomb.radiusFor(500f, 1f, 2f), 1e-6f, "capped");
        assertEquals(AirBomb.BASE_RADIUS, AirBomb.radiusFor(Float.NaN, Float.NaN, Float.NaN), 1e-6f, "garbage in: the base");
        assertTrue(AirBomb.radiusFor(AirBomb.MIN_FALL, 0f, 0f) > AirBomb.BASE_RADIUS, "the smallest real landing");
    }

    @Test
    void movingWhileTheExplosionGathersWeakensIt() {
        assertTrue(AirBomb.explosionRadius(1f, false) < AirBomb.explosionRadius(1f, true));
        assertTrue(AirBomb.explosionRadius(0f, true) < AirBomb.explosionRadius(1f, true), "the hold gathers more");
        assertTrue(AirBomb.explosionRadius(1f, true) <= AirBomb.MAX_RADIUS);
    }

    @Test
    void theBlastThrowsHardestAtItsHeartButStillMovesTheRim() {
        float r = 6f;
        double heart = AirBomb.throwStrength(0.5, r, 1f);
        double rim = AirBomb.throwStrength(r, r, 1f);
        assertTrue(heart > rim, "falloff with distance");
        assertTrue(rim > 0.2, "the rim is still blown away");
        assertTrue(AirBomb.throwStrength(1, r, 0f) < AirBomb.throwStrength(1, r, 1f), "power throws harder");
    }

    @Test
    void armingHoldsTheCompressingPoseAndTheLandingPlaysTheFling() {
        Abilities.bootstrap();
        assertEquals(AirClips.of(AirBomb.ID).loop(),
                Abilities.ANIMATIONS.clipFor(AirBomb.ARMED_ANIM, AnimationPhase.RELEASE).orElseThrow(),
                "the arming moment shows the compressing pose, not the landing fling");
        assertEquals(0, Abilities.ANIMATIONS.strikeTicks(AirBomb.ARMED_ANIM), "the arming look is not delayed");
        assertTrue(Abilities.REGISTRY.get(AirBomb.ARMED_ANIM).isEmpty(), "an animation id only, never an ability");
    }
}
