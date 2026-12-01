package com.avatarbending.ability.air;

import com.avatarbending.ability.Abilities;
import com.avatarbending.primitive.AnimationPhase;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Plan 4B Task 26: the glide and flight poses are bound for the animation layer, and flight is never an ability (R-FLIGHT). */
class AirFlightDefinitionTest {
    @Test
    void theGlideAndFlightPosesAreBoundButAreNotAbilities() {
        Abilities.bootstrap();
        assertTrue(Abilities.ANIMATIONS.clipFor(AirClips.GLIDE_POSE, AnimationPhase.LOOP).isPresent(), "glide pose bound (R4B-POSES)");
        assertTrue(Abilities.ANIMATIONS.clipFor(AirClips.FLIGHT_POSE, AnimationPhase.LOOP).isPresent(), "flight pose bound");
        assertTrue(Abilities.REGISTRY.get(AirClips.FLIGHT_POSE).isEmpty(), "R-FLIGHT: flight is never a scroll ability");
        assertTrue(Abilities.REGISTRY.get(AirClips.GLIDE_POSE).isEmpty(), "the glide is the staff's, not a scroll ability");
    }
}
