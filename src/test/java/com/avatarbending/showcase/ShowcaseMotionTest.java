package com.avatarbending.showcase;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The recorder's scripted movement for air mobility takes (dev tooling). */
class ShowcaseMotionTest {
    @Test
    void aWindRunTakeRunsOnACircleAfterTheRelease() {
        assertFalse(ShowcaseMotion.at("avatarbending:wind_run", "tap", -1).any(), "nothing before the release");
        ShowcaseMotion.Input in = ShowcaseMotion.at("avatarbending:wind_run", "tap", 10);
        assertTrue(in.forward() && in.sprint(), "running");
        assertTrue(in.yawDelta() > 0, "turning right: the camera side, clear of the dummies");
        assertFalse(ShowcaseMotion.at("avatarbending:wind_run", "tap", 200).any(), "lets go at the end");
    }

    @Test
    void theHeldWindRunAimsAndRecastsForTheCannonball() {
        boolean pressed = false, aimed = false;
        for (long t = 0; t < 80; t++) {
            ShowcaseMotion.Input in = ShowcaseMotion.at("avatarbending:wind_run", "full", t);
            pressed |= in.bend();
            aimed |= in.aim();
            if (in.bend()) assertTrue(in.aim(), "the recast is aimed at a dummy");
        }
        assertTrue(pressed && aimed);
        assertFalse(ShowcaseMotion.at("avatarbending:wind_run", "tap", 28).bend(), "a tap run never recasts");
    }

    @Test
    void theHeldScooterStandsStillToLevitate() {
        for (long t = 0; t < 200; t++) assertFalse(ShowcaseMotion.at("avatarbending:air_scooter", "full", t).forward());
        assertTrue(ShowcaseMotion.at("avatarbending:air_scooter", "tap", 10).forward());
    }

    @Test
    void unscriptedTakesAreLeftAlone() {
        assertFalse(ShowcaseMotion.scripted("avatarbending:fire_fists"));
        assertFalse(ShowcaseMotion.at("avatarbending:fire_fists", "tap", 10).any());
        assertEquals(0, ShowcaseMotion.minFollow("avatarbending:fire_fists", "tap"));
        assertTrue(ShowcaseMotion.minFollow("avatarbending:air_spout", "tap") > 40, "a hover is recorded long enough");
    }

    @Test
    void theFlightTakeDoubleTapsJumpThenFliesAndComesDown() {
        boolean jumpEdge = false, flewForward = false, sank = false;
        int presses = 0;
        boolean was = false;
        for (long t = 0; t < 120; t++) {
            ShowcaseMotion.Input in = ShowcaseMotion.at(ShowcaseMotion.FLIGHT_TAKE, "tap", t);
            if (in.jump() && !was) presses++;
            was = in.jump();
            flewForward |= in.forward();
            sank |= in.sneak();
        }
        assertTrue(presses >= 2, "a double tap of jump (vanilla take-off), presses " + presses);
        assertTrue(flewForward && sank, "flies on, then comes down");
        assertTrue(ShowcaseMotion.minFollow(ShowcaseMotion.FLIGHT_TAKE, "tap") >= 100);
    }

    @Test
    void theRosterBuildsOneFlightTake() {
        com.avatarbending.ability.Abilities.bootstrap();
        var takes = ShowcaseRoster.build(com.avatarbending.ability.Abilities.REGISTRY, "air_flight");
        assertEquals(1, takes.size());
        assertEquals(ShowcaseMotion.PROFILE_FLIGHT, takes.get(0).profile());
        assertEquals("air_flight", takes.get(0).familyDir());
    }

    @Test
    void theScooterPassengerRunIsStraightAndShortOfTheStageWall() {
        int ticks = 0;
        for (long t = 0; t < 200; t++) {
            ShowcaseMotion.Input in = ShowcaseMotion.at("avatarbending:air_scooter_passenger", "full", t);
            assertEquals(0f, in.yawDelta(), "straight: a pure side camera keeps both figures apart");
            if (in.forward()) ticks++;
        }
        assertTrue(ticks > 8 && ticks <= 16, "about 7 blocks of open floor, not into the far wall: " + ticks);
    }

    @Test
    void theLeapTakeRunsStraightJumpsOnceMidRunAndThenStops() {
        int jumpPresses = 0, forwardTicks = 0;
        boolean was = false;
        for (long t = 0; t < 120; t++) {
            ShowcaseMotion.Input in = ShowcaseMotion.at(ShowcaseMotion.LEAP_TAKE, "tap", t);
            if (in.jump() && !was) jumpPresses++;
            was = in.jump();
            if (in.forward()) {
                forwardTicks++;
                assertTrue(in.sprint(), "a run-up, not a walk");
                assertEquals(0f, in.yawDelta(), "straight: the leap is judged along one line");
            }
        }
        assertEquals(1, jumpPresses, "one jump");
        assertTrue(ShowcaseMotion.at(ShowcaseMotion.LEAP_TAKE, "tap", ShowcaseMotion.LEAP_JUMP_TICK).jump(), "jumps mid-run");
        assertTrue(forwardTicks > ShowcaseMotion.LEAP_JUMP_TICK + 20, "keeps running through the flight");
        assertFalse(ShowcaseMotion.at(ShowcaseMotion.LEAP_TAKE, "tap", 120).any());
        assertTrue(ShowcaseMotion.minFollow(ShowcaseMotion.LEAP_TAKE, "tap") >= 60);
    }

    @Test
    void theRosterBuildsOneLeapTakeOfItsOwnFolderThatCastsWindRun() {
        com.avatarbending.ability.Abilities.bootstrap();
        var takes = ShowcaseRoster.build(com.avatarbending.ability.Abilities.REGISTRY, "wind_run_leap");
        assertEquals(1, takes.size());
        assertEquals("avatarbending:wind_run", takes.get(0).family());
        assertEquals(ShowcaseMotion.LEAP_TAKE, takes.get(0).abilityId());
        assertEquals("wind_run_leap", takes.get(0).familyDir(), "its own folder, apart from the wind_run takes");
        var plain = ShowcaseRoster.build(com.avatarbending.ability.Abilities.REGISTRY, "wind_run");
        assertTrue(plain.stream().noneMatch(t -> ShowcaseMotion.LEAP_TAKE.equals(t.abilityId())), "the plain target does not add it");
    }

    @Test
    void everyScooterTakeEndsTheRideWithAFreshSneakInsideTheTake() {
        for (String id : new String[] {"avatarbending:air_scooter", "avatarbending:air_scooter_passenger", "avatarbending:air_scooter_wheel"}) {
            for (String kind : new String[] {"tap", "full"}) {
                long sneakAt = -1;
                for (long t = 0; t < 200 && sneakAt < 0; t++) if (ShowcaseMotion.at(id, kind, t).sneak()) sneakAt = t;
                assertTrue(sneakAt > 0, id + " " + kind + " dismounts");
                assertTrue(ShowcaseMotion.minFollow(id, kind) >= sneakAt + 20, id + " " + kind + " keeps recording past the burst");
            }
        }
    }
}
