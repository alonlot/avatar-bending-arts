package com.avatarbending.core.air;

import org.junit.jupiter.api.Test;

import static com.avatarbending.core.air.AttachmentModel.*;
import static org.junit.jupiter.api.Assertions.*;

class AttachmentModelTest {

    @Test
    void carryingValuablesRaisesAttachmentOverTime() {
        AirState s = new AirState();
        for (int i = 0; i < 60; i++) tickSecond(s, 64, 0, false, 0f);
        assertTrue(s.getAttachment() > 50f, "a full stack of diamonds for a minute must weigh heavily");
    }

    @Test
    void storedValuablesWeighHalfAsMuchAsCarried() {
        assertEquals(hoardGainPerSecond(10, 0) / 2f, hoardGainPerSecond(0, 10), 1e-6f);
    }

    @Test
    void hoardGainIsCapped() {
        assertEquals(HOARD_GAIN_CAP_PER_SECOND, hoardGainPerSecond(100_000, 100_000), 1e-6f);
        assertEquals(0f, hoardGainPerSecond(-5, -5), 1e-6f);
    }

    @Test
    void timeAloneLetsAttachmentDecay() {
        AirState s = new AirState();
        s.setAttachment(10f);
        tickSecond(s, 0, 0, false, 0f);
        assertEquals(10f - DECAY_PER_SECOND, s.getAttachment(), 1e-5f);
    }

    @Test
    void meditationClearsFarFasterThanTime() {
        AirState idle = new AirState();
        AirState meditating = new AirState();
        idle.setAttachment(50f);
        meditating.setAttachment(50f);
        for (int i = 0; i < 20; i++) {
            tickSecond(idle, 0, 0, false, 0f);
            tickSecond(meditating, 0, 0, true, 0f);
        }
        assertTrue(meditating.getAttachment() < idle.getAttachment() - 5f);
    }

    @Test
    void resistanceScalesHoardGainAndIsCappedBelowOne() {
        AirState plain = new AirState();
        AirState robed = new AirState();
        tickSecond(plain, 64, 0, false, 0f);
        tickSecond(robed, 64, 0, false, 0.5f);
        assertTrue(robed.getAttachment() < plain.getAttachment());
        assertEquals(MAX_RESISTANCE, clampResistance(5f), 1e-6f);
        assertEquals(0f, clampResistance(Float.NaN), 1e-6f);
    }

    @Test
    void killingRaisesAttachmentSharplyAndResetsTheKillWindow() {
        AirState s = new AirState();
        onKill(s, KillKind.PERSON);
        assertEquals(PERSON_KILL_COST, s.getAttachment(), 1e-5f);
        assertEquals(0, s.getSecondsSinceLastKill());
        assertTrue(killCost(KillKind.PERSON) > killCost(KillKind.ANIMAL));
        assertTrue(killCost(KillKind.ANIMAL) > killCost(KillKind.MONSTER));
        assertTrue(killCost(KillKind.MONSTER) > 0f, "pacifism costs even against monsters (line 450)");
    }

    @Test
    void killWindowCountsUpEachSecond() {
        AirState s = new AirState();
        onKill(s, KillKind.MONSTER);
        tickSecond(s, 0, 0, false, 0f);
        tickSecond(s, 0, 0, false, 0f);
        assertEquals(2, s.getSecondsSinceLastKill());
    }

    @Test
    void sustainedKillingBarsFromTheTemplesAndRestorationHasHysteresis() {
        AirState s = new AirState();
        onKill(s, KillKind.PERSON);
        onKill(s, KillKind.PERSON);
        assertFalse(s.isTempleBarred(), "two kills (50) are under the bar (60)");
        onKill(s, KillKind.PERSON);
        assertTrue(s.isTempleBarred(), "three person kills (75) cross the bar");

        s.setKillScore(TEMPLE_RESTORE_THRESHOLD + 1f);
        assertFalse(updateTempleBar(s));
        assertTrue(s.isTempleBarred(), "between the thresholds the bar holds");

        onGave(s, 10); // 10 units * 0.5 kill-score relief
        assertFalse(s.isTempleBarred(), "giving goods away restores temple access (line 453)");
    }

    @Test
    void meditatingLiftsTheTempleBarOnceTheKillScoreFallsToTheRestoreThreshold() {
        AirState s = new AirState();
        s.setKillScore(21f);
        s.setTempleBarred(true);
        // Time and meditation alone (no giving) must lift the bar: tickSecond owns that call.
        float perSecond = KILL_SCORE_DECAY_PER_SECOND + KILL_SCORE_MEDITATION_RELIEF_PER_SECOND;
        int guard = (int) Math.ceil((21f - TEMPLE_RESTORE_THRESHOLD) / perSecond) + 5;
        int seconds = 0;
        while (s.getKillScore() > TEMPLE_RESTORE_THRESHOLD && seconds < guard) {
            assertTrue(s.isTempleBarred(), "still barred while above the restore threshold");
            tickSecond(s, 0, 0, true, 0f);
            seconds++;
        }
        assertTrue(s.getKillScore() <= TEMPLE_RESTORE_THRESHOLD, "the score must actually reach the threshold");
        assertFalse(s.isTempleBarred(), "tickSecond must re-evaluate the bar once the score is low enough");
    }

    @Test
    void meditationAndTimeAlsoLowerTheKillScore() {
        AirState s = new AirState();
        s.setKillScore(30f);
        tickSecond(s, 0, 0, true, 0f);
        assertEquals(30f - KILL_SCORE_DECAY_PER_SECOND - KILL_SCORE_MEDITATION_RELIEF_PER_SECOND,
                s.getKillScore(), 1e-5f);
    }

    @Test
    void meatExemptionsFollowTheWesternTempleRule() {
        assertTrue(meatIsExempt(false, STARVING_FOOD_LEVEL, false), "starving (<=6) is exempt");
        assertFalse(meatIsExempt(false, STARVING_FOOD_LEVEL + 1, false));
        assertTrue(meatIsExempt(false, 20, true), "food shared by another nation is exempt");
        assertFalse(meatIsExempt(true, 0, true), "the strict vow removes both exemptions");
    }

    @Test
    void eatingMeatCostsOnlyWhenNotExempt() {
        AirState s = new AirState();
        assertTrue(onAteMeat(s, 20, false, 0f));
        assertEquals(MEAT_COST, s.getAttachment(), 1e-5f);
        assertFalse(onAteMeat(s, 2, false, 0f));
        assertEquals(MEAT_COST, s.getAttachment(), 1e-5f);
        s.setStrictVow(true);
        assertTrue(onAteMeat(s, 2, true, 0f));
        assertEquals(2f * MEAT_COST, s.getAttachment(), 1e-5f);
    }

    @Test
    void resistanceScalesTheMeatCost() {
        AirState s = new AirState();
        assertTrue(onAteMeat(s, 20, false, 0.5f));
        assertEquals(MEAT_COST * 0.5f, s.getAttachment(), 1e-5f);
        AirState capped = new AirState();
        assertTrue(onAteMeat(capped, 20, false, 5f));
        assertEquals(MEAT_COST * (1f - MAX_RESISTANCE), capped.getAttachment(), 1e-5f,
                "resistance is capped, so meat always costs something");
    }

    @Test
    void givingValuablesAwayRelievesAttachment() {
        AirState s = new AirState();
        s.setAttachment(50f);
        onGave(s, 5);
        assertEquals(50f - 5 * GIVE_RELIEF_PER_UNIT, s.getAttachment(), 1e-5f);
        onGave(s, 0);
        onGave(s, -3);
        assertEquals(50f - 5 * GIVE_RELIEF_PER_UNIT, s.getAttachment(), 1e-5f, "non-gifts change nothing");
    }
}
