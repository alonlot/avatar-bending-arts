package com.avatarbending.ability;

import com.avatarbending.ability.fire.FireFistsAnimation;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.primitive.FistAnchor;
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

    @Test
    void fireFistsRegistersItsStrikeBeatWithItsClips() {
        Abilities.bootstrap();
        assertEquals(4, Abilities.ANIMATIONS.strikeTicks("avatarbending:fire_fists"),
                "the flame must leave the fist on the release clip's full-extension keyframe "
                        + "(FireFistsAnimation.STRIKE_SECONDS = 0.2 s = 4 ticks), not on packet "
                        + "arrival (plan amendment B / ruling P14)");
    }

    @Test
    void theStrikeBeatIsTheClipsFullExtension() {
        // The constant must name the keyframe it claims to name, or the anchor is computed from a
        // pose the player is not actually in at that instant.
        FireFistsAnimation.Pose strike =
                FireFistsAnimation.releasePoseAt(FireFistsAnimation.STRIKE_SECONDS);
        assertEquals(-90f, strike.rightArmPitch(), 1.0e-4f, "full extension is pitch -90");
        assertEquals(90f, strike.rightArmRoll(), 1.0e-4f, "the corkscrew is complete at the strike");

        // ...and at that pose the fist must actually be out in front, not still at the hip.
        double[] fist = FistAnchor.rightFist(0, 0, 0, 0f, new FistAnchor.ArmPose(
                strike.rightArmPitch(), 0f, strike.rightArmRoll(),
                strike.rightShoulderX(), strike.rightShoulderZ(), strike.bodyHeight()));
        assertTrue(fist[2] > 0.4, "facing +Z, the fist at the strike beat must be well in front "
                + "of the body, was z=" + fist[2]);
    }
}
