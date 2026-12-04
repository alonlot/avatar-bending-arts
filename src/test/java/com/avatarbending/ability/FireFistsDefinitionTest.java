package com.avatarbending.ability;

import com.avatarbending.ability.fire.FireFistsAnimation;
import com.avatarbending.ability.fire.FireFistsCurve;
import com.avatarbending.ability.fire.FireFists;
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
        assertEquals(3, Abilities.ANIMATIONS.strikeTicks("avatarbending:fire_fists"),
                "the release clip's full-extension keyframe is 3 ticks in (FireFistsAnimation.STRIKE_SECONDS = 0.15 s)");
    }

    @Test
    void theFireballSpawnsOnTheTickTheFistLands() {
        // In-game review: with the fireball spawned at the cast and the fist landing 4 ticks later,
        // the fireball visibly led the punch. The release clip starts on the phase packet sent in the
        // cast tick, so the spawn waits exactly the strike beat and the two arrive together.
        assertEquals(Math.round(FireFistsAnimation.STRIKE_SECONDS * 20f), FireFists.LAUNCH_DELAY_TICKS,
                "the server's spawn delay IS the clip's strike time");
        assertEquals(3, FireFists.LAUNCH_DELAY_TICKS, "a 2-tick cock-back, then the 1-tick snap: light class strike 2-3 t");
        assertTrue(FireFists.LAUNCH_DELAY_TICKS <= 3, "fire appears on the strike tick, no dead ticks after the pose");
        assertTrue(FireFists.LAUNCH_DELAY_TICKS <= com.avatarbending.server.DelayedCasts.MAX_DELAY_TICKS,
                "the delay queue must not clamp it");
    }

    @Test
    void theStrikeBeatIsTheClipsFullExtension() {
        // The constant must name the keyframe it claims to name, or the anchor is computed from a
        // pose the player is not actually in at that instant.
        FireFistsAnimation.Pose strike =
                FireFistsAnimation.releasePoseAt(FireFistsAnimation.STRIKE_SECONDS);
        assertEquals(-90f, strike.rightArmPitch(), 1.0e-4f, "full extension is pitch -90");
        assertEquals(90f, strike.rightArmRoll(), 1.0e-4f, "the corkscrew is complete at the strike");
        assertFistInFront(strike, "tap");

        // ...and the charged blast's palms land on their own, later beat: the double palm opens with a
        // short cock-back, so the charged spawn delay is CHARGED_STRIKE_SECONDS, not the tap's.
        assertEquals(Math.round(FireFistsAnimation.CHARGED_STRIKE_SECONDS * 20f), FireFists.CHARGED_LAUNCH_DELAY_TICKS);
        assertEquals(4, FireFists.CHARGED_LAUNCH_DELAY_TICKS, "2 t cock-back, then the 2-tick thrust: the blast is out within 4 t (was 8)");
        assertTrue(FireFists.CHARGED_LAUNCH_DELAY_TICKS <= 4, "heavy class strike 2-4 t");
        assertEquals(FireFists.CHARGED_LAUNCH_DELAY_TICKS, FireFists.launchDelayTicks(1f));
        assertEquals(FireFists.CHARGED_LAUNCH_DELAY_TICKS, FireFists.launchDelayTicks(FireFistsCurve.FULL_CHARGE));
        assertEquals(FireFists.LAUNCH_DELAY_TICKS, FireFists.launchDelayTicks(0f), "the tap keeps its own 3-tick beat");
        assertEquals(FireFists.LAUNCH_DELAY_TICKS, FireFists.launchDelayTicks(FireFistsCurve.FULL_CHARGE - 0.01f));
        FireFistsAnimation.Pose palms =
                FireFistsAnimation.chargedReleasePoseAt(FireFistsAnimation.CHARGED_STRIKE_SECONDS);
        assertTrue(palms.rightArmPitch() <= -88f, "charged: the palms are out on the strike beat");
        assertFistInFront(palms, "charged");
    }

    private static void assertFistInFront(FireFistsAnimation.Pose p, String what) {
        double[] fist = FistAnchor.rightFist(0, 0, 0, 0f, new FistAnchor.ArmPose(
                p.rightArmPitch(), 0f, p.rightArmRoll(),
                p.rightShoulderX(), p.rightShoulderZ(), p.bodyHeight()));
        assertTrue(fist[2] > 0.4, what + ": facing +Z, the fist at the strike beat must be well in front "
                + "of the body, was z=" + fist[2]);
    }

    @Test
    void aFullChargePlaysTheDoublePalmThrustAndAnythingLessTheCorkscrewPunch() {
        Abilities.bootstrap();
        String id = "avatarbending:fire_fists";
        // The server picks the phase from ITS charge (CUseAbilityPacket.release) and broadcasts it to
        // the caster and every bystander; the threshold is the charged blast sound's.
        assertEquals(com.avatarbending.primitive.AnimationPhase.RELEASE, Abilities.ANIMATIONS.releasePhase(id, 0f), "a tap");
        assertEquals(com.avatarbending.primitive.AnimationPhase.RELEASE, Abilities.ANIMATIONS.releasePhase(id, 0.5f), "half");
        assertEquals(com.avatarbending.primitive.AnimationPhase.RELEASE,
                Abilities.ANIMATIONS.releasePhase(id, Math.nextDown(FireFistsCurve.FULL_CHARGE)), "just short");
        assertEquals(com.avatarbending.primitive.AnimationPhase.CHARGED_RELEASE,
                Abilities.ANIMATIONS.releasePhase(id, FireFistsCurve.FULL_CHARGE), "the threshold");
        assertEquals(com.avatarbending.primitive.AnimationPhase.CHARGED_RELEASE, Abilities.ANIMATIONS.releasePhase(id, 1f), "full");
        assertEquals(com.avatarbending.primitive.AnimationPhase.RELEASE, Abilities.ANIMATIONS.releasePhase(id, Float.NaN), "NaN");
        for (float c : new float[] {0f, 0.3f, 0.89f, 0.9f, 1f}) {
            assertEquals(FireFistsCurve.isFullyCharged(c),
                    Abilities.ANIMATIONS.releasePhase(id, c) == com.avatarbending.primitive.AnimationPhase.CHARGED_RELEASE,
                    "the clip and the charged blast sound agree at charge " + c);
        }
        assertEquals("avatarbending:fire_fists_charged_release",
                Abilities.ANIMATIONS.clipFor(id, com.avatarbending.primitive.AnimationPhase.CHARGED_RELEASE).orElseThrow());
        assertEquals("avatarbending:fire_fists_release",
                Abilities.ANIMATIONS.clipFor(id, com.avatarbending.primitive.AnimationPhase.RELEASE).orElseThrow());
    }

    /** Task 12: the charged double-palm blast sound plays only for a (nearly) full hold; a tap, half a hold and junk do not. */
    @Test
    void onlyANearlyFullHoldCountsAsTheChargedRelease() {
        assertFalse(FireFistsCurve.isFullyCharged(0f), "a tap");
        assertFalse(FireFistsCurve.isFullyCharged(0.5f), "half a hold");
        assertFalse(FireFistsCurve.isFullyCharged(0.89f), "just short");
        assertTrue(FireFistsCurve.isFullyCharged(FireFistsCurve.FULL_CHARGE), "the threshold itself");
        assertTrue(FireFistsCurve.isFullyCharged(1f), "a full hold");
        assertTrue(FireFistsCurve.isFullyCharged(7f), "over-range charge clamps to full");
        assertFalse(FireFistsCurve.isFullyCharged(Float.NaN), "NaN counts as no charge");
        assertFalse(FireFistsCurve.isFullyCharged(-1f), "negative counts as no charge");
    }
}
