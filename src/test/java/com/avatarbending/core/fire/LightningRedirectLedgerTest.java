package com.avatarbending.core.fire;

import com.avatarbending.core.fire.LightningRedirectLedger.Verdict;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The pure rules of Lightning's redirection stance (Fire spec ability 13): which strikes are turned
 * away, for how long, how many, and the bounds that prevent loops. Time is plain game ticks.
 */
class LightningRedirectLedgerTest {

    private static final UUID BENDER = UUID.fromString("00000000-0000-0000-0000-0000000000a1");
    private static final UUID BOLT_1 = UUID.fromString("00000000-0000-0000-0000-0000000000b1");
    private static final UUID BOLT_2 = UUID.fromString("00000000-0000-0000-0000-0000000000b2");
    private static final UUID BOLT_3 = UUID.fromString("00000000-0000-0000-0000-0000000000b3");

    private static LightningRedirectLedger stance(int duration, int absorbs) {
        LightningRedirectLedger ledger = new LightningRedirectLedger();
        ledger.activate(BENDER, 100L, duration, absorbs, 12f);
        return ledger;
    }

    @Test
    void withNoStanceNothingIsTurnedAway() {
        assertEquals(Verdict.NOT_ACTIVE, new LightningRedirectLedger().absorb(BENDER, BOLT_1, 0, 100L).verdict());
    }

    @Test
    void anOriginalBoltIsAbsorbedWithTheStancesDamage() {
        var out = stance(50, 2).absorb(BENDER, BOLT_1, 0, 110L);
        assertEquals(Verdict.ABSORBED_NEW, out.verdict());
        assertEquals(12f, out.damage(), 0f);
    }

    @Test
    void theStanceLastsExactlyItsDurationInTicks() {
        LightningRedirectLedger ledger = stance(50, 2); // active for ticks 100..149
        assertTrue(ledger.isActive(BENDER, 100L));
        assertTrue(ledger.isActive(BENDER, 149L));
        assertFalse(ledger.isActive(BENDER, 150L));
        assertEquals(Verdict.ABSORBED_NEW, ledger.absorb(BENDER, BOLT_1, 0, 149L).verdict());
        LightningRedirectLedger late = stance(50, 2);
        assertEquals(Verdict.NOT_ACTIVE, late.absorb(BENDER, BOLT_1, 0, 150L).verdict(), "tick 150 is outside the stance");
    }

    @Test
    void aRedirectedBoltIsNeverRedirectedAgainSoPingPongIsBoundedToOneReflection() {
        LightningRedirectLedger ledger = stance(50, 2);
        assertEquals(Verdict.NOT_REDIRECTABLE, ledger.absorb(BENDER, BOLT_1, 1, 110L).verdict());
        assertEquals(Verdict.NOT_REDIRECTABLE, ledger.absorb(BENDER, BOLT_1, 2, 110L).verdict());
        assertEquals(2, ledger.absorbsLeft(BENDER), "an unredirectable bolt must not consume an absorb");
        assertTrue(LightningRedirectLedger.redirectable(0));
        assertFalse(LightningRedirectLedger.redirectable(1));
        assertFalse(LightningRedirectLedger.redirectable(-1));
        assertEquals(1, LightningRedirectLedger.nextGeneration(0));
        assertFalse(LightningRedirectLedger.redirectable(LightningRedirectLedger.nextGeneration(0)),
                "the bolt a stance sends back is itself unredirectable");
    }

    @Test
    void theSameBoltStrikingOnConsecutiveTicksIsCancelledButReflectedOnlyOnce() {
        LightningRedirectLedger ledger = stance(50, 2);
        assertEquals(Verdict.ABSORBED_NEW, ledger.absorb(BENDER, BOLT_1, 0, 110L).verdict());
        assertEquals(Verdict.ABSORBED_REPEAT, ledger.absorb(BENDER, BOLT_1, 0, 111L).verdict());
        assertEquals(Verdict.ABSORBED_REPEAT, ledger.absorb(BENDER, BOLT_1, 0, 112L).verdict());
        assertEquals(1, ledger.absorbsLeft(BENDER), "repeats must not use up absorbs");
    }

    @Test
    void aStanceAbsorbsOnlyItsNumberOfDistinctBoltsThenTheNextOneLands() {
        LightningRedirectLedger ledger = stance(50, 2);
        assertEquals(Verdict.ABSORBED_NEW, ledger.absorb(BENDER, BOLT_1, 0, 110L).verdict());
        assertEquals(Verdict.ABSORBED_NEW, ledger.absorb(BENDER, BOLT_2, 0, 111L).verdict());
        assertEquals(Verdict.NOT_ACTIVE, ledger.absorb(BENDER, BOLT_3, 0, 112L).verdict(),
                "the third bolt of a two-absorb stance must land");
        assertEquals(0, ledger.absorbsLeft(BENDER));
    }

    @Test
    void aSpentStanceIsNoLongerActiveAndEndsAfterAShortGraceThatStillSwallowsRepeats() {
        LightningRedirectLedger ledger = stance(50, 1);
        assertEquals(Verdict.ABSORBED_NEW, ledger.absorb(BENDER, BOLT_1, 0, 110L).verdict());
        assertFalse(ledger.isActive(BENDER, 110L), "spent: it cannot absorb another bolt");
        assertTrue(ledger.has(BENDER));
        assertFalse(ledger.isOver(BENDER, 110L + LightningRedirectLedger.REPEAT_GRACE_TICKS - 1));
        assertEquals(Verdict.ABSORBED_REPEAT, ledger.absorb(BENDER, BOLT_1, 0, 112L).verdict(),
                "the same bolt's later strikes are still swallowed during the grace");
        assertTrue(ledger.isOver(BENDER, 110L + LightningRedirectLedger.REPEAT_GRACE_TICKS),
                "the grace is short: the stance is over soon after its last absorb");
    }

    @Test
    void aBoltAfterTheStanceEndedLandsAndTheStaleStanceIsForgotten() {
        LightningRedirectLedger ledger = stance(50, 2);
        assertEquals(Verdict.NOT_ACTIVE, ledger.absorb(BENDER, BOLT_1, 0, 200L).verdict());
        assertFalse(ledger.has(BENDER), "an expired stance is dropped when it is next consulted");
    }

    // ---- the same vanilla bolt's later flashes after the stance is over (m3) ---------------------------
    // A vanilla LightningBolt strikes an entity on several flashes spread over up to ~30 ticks, so a
    // flash can land after the stance's window ended (time) or its grace after the last absorb ran out.
    // The stance's seen bolts (at most MAX_ABSORBS) stay answerable for SEEN_LINGER_TICKS afterwards.

    @Test
    void aFlashOfAnAbsorbedBoltAfterTheStanceTimedOutIsStillSwallowedAndNeverReflectedAgain() {
        LightningRedirectLedger ledger = stance(50, 2); // active 100..149
        assertEquals(Verdict.ABSORBED_NEW, ledger.absorb(BENDER, BOLT_1, 0, 110L).verdict());
        assertEquals(Verdict.ABSORBED_REPEAT, ledger.absorb(BENDER, BOLT_1, 0, 150L).verdict(),
                "the stance's window is over at 150 but the bolt it absorbed is still flashing");
        assertEquals(Verdict.ABSORBED_REPEAT, ledger.absorb(BENDER, BOLT_1, 0, 165L).verdict());
        assertFalse(ledger.isActive(BENDER, 150L), "the lingering memory is not an active stance");
        assertEquals(0, ledger.absorbsLeft(BENDER), "and a swallowed flash opens no absorb");
    }

    @Test
    void theSameHoldsWhenTheHandlerRetiredTheExpiredStanceFirst() {
        // LightningRedirectHandler.onPlayerTick retires the stance the tick it is over, before the flash lands.
        LightningRedirectLedger ledger = stance(50, 2);
        ledger.absorb(BENDER, BOLT_1, 0, 110L);
        assertTrue(ledger.isOver(BENDER, 150L));
        ledger.expire(BENDER);
        assertFalse(ledger.has(BENDER), "retired: no stance on record");
        assertFalse(ledger.isOver(BENDER, 151L), "and nothing left for the handler to retire again");
        assertEquals(Verdict.ABSORBED_REPEAT, ledger.absorb(BENDER, BOLT_1, 0, 152L).verdict());
    }

    @Test
    void aBoltTheStanceNeverSawStillLandsOnceItIsOver() {
        LightningRedirectLedger ledger = stance(50, 2);
        ledger.absorb(BENDER, BOLT_1, 0, 110L);
        assertEquals(Verdict.NOT_ACTIVE, ledger.absorb(BENDER, BOLT_2, 0, 152L).verdict(),
                "only the bolts the stance absorbed are remembered: a different bolt lands");
        ledger.expire(BENDER);
        assertEquals(Verdict.NOT_ACTIVE, ledger.absorb(BENDER, BOLT_2, 0, 153L).verdict());
    }

    @Test
    void theMemoryOfAbsorbedBoltsLastsExactlySeenLingerTicksAfterTheStanceEnds() {
        int linger = LightningRedirectLedger.SEEN_LINGER_TICKS;
        assertEquals(30, linger, "a vanilla bolt's flashes spread over up to ~30 ticks");
        LightningRedirectLedger ledger = stance(50, 2); // over at 150
        ledger.absorb(BENDER, BOLT_1, 0, 110L);
        assertEquals(Verdict.ABSORBED_REPEAT, ledger.absorb(BENDER, BOLT_1, 0, 150L + linger - 1).verdict());
        assertEquals(Verdict.NOT_ACTIVE, ledger.absorb(BENDER, BOLT_1, 0, 150L + linger).verdict(),
                "after the lingering window the bolt is a stranger again");
        assertFalse(ledger.has(BENDER));
        assertEquals(Verdict.NOT_ACTIVE, ledger.absorb(BENDER, BOLT_1, 0, 150L + linger + 1).verdict(),
                "and the memory is dropped, not revived");
    }

    @Test
    void aSpentStancesBoltStaysRememberedAfterItsShortGraceToo() {
        LightningRedirectLedger ledger = stance(50, 1);
        ledger.absorb(BENDER, BOLT_1, 0, 110L); // spent: over at 110 + REPEAT_GRACE_TICKS
        long over = 110L + LightningRedirectLedger.REPEAT_GRACE_TICKS;
        assertTrue(ledger.isOver(BENDER, over));
        ledger.expire(BENDER);
        assertEquals(Verdict.ABSORBED_REPEAT, ledger.absorb(BENDER, BOLT_1, 0, over + 20).verdict(),
                "a later flash 25 ticks after the absorb is still swallowed");
        assertEquals(Verdict.NOT_ACTIVE, ledger.absorb(BENDER, BOLT_2, 0, over + 20).verdict());
    }

    @Test
    void theLingeringMemoryIsBoundedByTheStancesAbsorbs() {
        UUID[] bolts = new UUID[LightningRedirectLedger.MAX_ABSORBS + 1];
        LightningRedirectLedger ledger = new LightningRedirectLedger();
        ledger.activate(BENDER, 100L, 50, LightningRedirectLedger.MAX_ABSORBS, 12f);
        for (int i = 0; i < bolts.length; i++) {
            bolts[i] = UUID.fromString("00000000-0000-0000-0000-00000000f0" + i + "0");
            assertEquals(i < LightningRedirectLedger.MAX_ABSORBS ? Verdict.ABSORBED_NEW : Verdict.NOT_ACTIVE,
                    ledger.absorb(BENDER, bolts[i], 0, 110L + i).verdict());
        }
        ledger.expire(BENDER);
        for (int i = 0; i < LightningRedirectLedger.MAX_ABSORBS; i++) {
            assertEquals(Verdict.ABSORBED_REPEAT, ledger.absorb(BENDER, bolts[i], 0, 130L).verdict(), "absorbed bolt " + i);
        }
        assertEquals(Verdict.NOT_ACTIVE, ledger.absorb(BENDER, bolts[LightningRedirectLedger.MAX_ABSORBS], 0, 130L).verdict(),
                "the bolt that found the stance spent was never absorbed, so it is never remembered");
    }

    @Test
    void aNewStanceForgetsTheOldOnesBoltsAndEndingItAtDeathForgetsThemToo() {
        LightningRedirectLedger ledger = stance(50, 2);
        ledger.absorb(BENDER, BOLT_1, 0, 110L);
        ledger.expire(BENDER);
        ledger.activate(BENDER, 160L, 50, 2, 12f);
        assertEquals(Verdict.ABSORBED_NEW, ledger.absorb(BENDER, BOLT_1, 0, 161L).verdict(),
                "a fresh stance starts with a clean memory");

        LightningRedirectLedger dead = stance(50, 2);
        dead.absorb(BENDER, BOLT_1, 0, 110L);
        dead.expire(BENDER);
        assertTrue(dead.end(BENDER), "end() also clears the lingering memory");
        assertEquals(Verdict.NOT_ACTIVE, dead.absorb(BENDER, BOLT_1, 0, 152L).verdict());
        ledger.clear();
        assertEquals(Verdict.NOT_ACTIVE, ledger.absorb(BENDER, BOLT_1, 0, 162L).verdict(), "clear() forgets every memory");
    }

    @Test
    void aStanceThatAbsorbedNothingLeavesNoMemoryBehind() {
        LightningRedirectLedger ledger = stance(50, 2);
        ledger.expire(BENDER);
        assertFalse(ledger.has(BENDER));
        assertFalse(ledger.end(BENDER), "nothing was left on record at all");
    }

    @Test
    void anotherPlayerIsNotProtected() {
        LightningRedirectLedger ledger = stance(50, 2);
        UUID other = UUID.fromString("00000000-0000-0000-0000-0000000000c1");
        assertEquals(Verdict.NOT_ACTIVE, ledger.absorb(other, BOLT_1, 0, 110L).verdict());
    }

    @Test
    void endingTheStanceAtDeathLogoutOrDimensionChangeStopsProtectionAtOnce() {
        LightningRedirectLedger ledger = stance(50, 2);
        assertTrue(ledger.end(BENDER));
        assertFalse(ledger.end(BENDER), "ending twice is harmless");
        assertEquals(Verdict.NOT_ACTIVE, ledger.absorb(BENDER, BOLT_1, 0, 110L).verdict());
        assertFalse(ledger.has(BENDER));
    }

    @Test
    void castingAgainReplacesTheStanceInsteadOfStackingIt() {
        LightningRedirectLedger ledger = stance(50, 2);
        ledger.absorb(BENDER, BOLT_1, 0, 110L);
        ledger.activate(BENDER, 120L, 50, 2, 8f);
        assertEquals(2, ledger.absorbsLeft(BENDER), "a fresh stance has a fresh absorb count");
        var out = ledger.absorb(BENDER, BOLT_1, 0, 121L);
        assertEquals(Verdict.ABSORBED_NEW, out.verdict(), "the replaced stance forgot the old bolt ids");
        assertEquals(8f, out.damage(), 0f, "and uses the new damage");
        assertTrue(ledger.isActive(BENDER, 169L));
        assertFalse(ledger.isActive(BENDER, 170L), "the new duration counts from the new cast");
    }

    @Test
    void clearForgetsEveryStance() {
        LightningRedirectLedger ledger = stance(50, 2);
        ledger.clear();
        assertFalse(ledger.has(BENDER));
    }

    @Test
    void badArgumentsAreRejected() {
        LightningRedirectLedger ledger = new LightningRedirectLedger();
        assertThrows(IllegalArgumentException.class, () -> ledger.activate(BENDER, 0L, 0, 1, 1f));
        assertThrows(IllegalArgumentException.class,
                () -> ledger.activate(BENDER, 0L, LightningRedirectLedger.MAX_DURATION_TICKS + 1, 1, 1f));
        assertThrows(IllegalArgumentException.class, () -> ledger.activate(BENDER, 0L, 10, 0, 1f));
        assertThrows(IllegalArgumentException.class,
                () -> ledger.activate(BENDER, 0L, 10, LightningRedirectLedger.MAX_ABSORBS + 1, 1f));
        assertThrows(IllegalArgumentException.class, () -> ledger.activate(BENDER, 0L, 10, 1, Float.NaN));
        assertThrows(IllegalArgumentException.class, () -> ledger.activate(BENDER, 0L, 10, 1, -1f));
        assertThrows(IllegalArgumentException.class, () -> ledger.activate(BENDER, 0L, 10, 1, Float.POSITIVE_INFINITY));
    }
}
