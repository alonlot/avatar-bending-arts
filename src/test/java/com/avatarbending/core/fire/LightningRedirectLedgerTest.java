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
