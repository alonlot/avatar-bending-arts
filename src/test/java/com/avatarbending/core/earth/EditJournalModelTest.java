package com.avatarbending.core.earth;

import com.avatarbending.core.earth.EditJournalModel.Entry;
import com.avatarbending.core.earth.EditJournalModel.Op;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static com.avatarbending.core.earth.EditJournalModel.NEVER;
import static org.junit.jupiter.api.Assertions.*;

class EditJournalModelTest {
    private static final UUID ALICE = new UUID(0L, 1L);
    private static final UUID BOB = new UUID(0L, 2L);
    private static final long CHUNK_A = 10L;
    private static final long CHUNK_B = 20L;
    private static final int BIG = 1000;

    private static EditJournalModel<String> model() {
        return new EditJournalModel<>();
    }

    private static long op(EditJournalModel<String> m, UUID owner, long expiry, int cap, String... payloads) {
        long id = m.begin(owner, "avatarbending:earth_wall", expiry);
        for (int i = 0; i < payloads.length; i++) m.record(id, i, CHUNK_A, payloads[i], cap);
        m.end(id);
        return id;
    }

    @Test
    void recordAndEndKeepTheOperation() {
        EditJournalModel<String> m = model();
        op(m, ALICE, NEVER, BIG, "a", "b");
        assertEquals(1, m.opCount());
        assertEquals(2, m.entries(ALICE));
        assertEquals(0, m.liveEntries(ALICE));
    }

    @Test
    void endingAnEmptyOperationDiscardsIt() {
        EditJournalModel<String> m = model();
        m.end(m.begin(ALICE, "avatarbending:earth_wall", NEVER));
        assertEquals(0, m.opCount());
    }

    @Test
    void recordIntoAFinishedOrUnknownOperationIsRejected() {
        EditJournalModel<String> m = model();
        long id = op(m, ALICE, NEVER, BIG, "a");
        assertFalse(m.record(id, 5, CHUNK_A, "late", BIG));
        assertFalse(m.record(999L, 5, CHUNK_A, "ghost", BIG));
        assertEquals(1, m.entries(ALICE));
    }

    @Test
    void permanentJournalForgetsOldestOperationsPastTheCap() {
        EditJournalModel<String> m = model();
        long first = op(m, ALICE, NEVER, 3, "a", "b");
        long second = op(m, ALICE, NEVER, 3, "c", "d");
        assertEquals(2, m.entries(ALICE));
        assertEquals(1, m.opCount());
        assertEquals(second, m.ops().get(0).id());
        assertNotEquals(first, m.ops().get(0).id());
    }

    @Test
    void evictionNeverTouchesTheOperationInProgress() {
        EditJournalModel<String> m = model();
        op(m, ALICE, NEVER, 2, "a", "b", "c", "d", "e");
        assertEquals(5, m.entries(ALICE));
    }

    @Test
    void evictionNeverTouchesRevertingOperations() {
        EditJournalModel<String> m = model();
        op(m, ALICE, 100L, 1, "a", "b");
        op(m, ALICE, NEVER, 1, "c");
        assertEquals(3, m.entries(ALICE));
        assertEquals(2, m.liveEntries(ALICE));
    }

    @Test
    void evictionIsPerPlayer() {
        EditJournalModel<String> m = model();
        op(m, ALICE, NEVER, 2, "a", "b");
        op(m, BOB, NEVER, 2, "c", "d");
        op(m, BOB, NEVER, 2, "e");
        assertEquals(2, m.entries(ALICE));
        assertEquals(1, m.entries(BOB));
    }

    @Test
    void takeNewestReturnsOnlyThatOwnersNewestOperationsNewestFirst() {
        EditJournalModel<String> m = model();
        long a1 = op(m, ALICE, NEVER, BIG, "a1");
        op(m, BOB, NEVER, BIG, "b1");
        long a2 = op(m, ALICE, NEVER, BIG, "a2");
        long a3 = op(m, ALICE, NEVER, BIG, "a3");
        List<Op<String>> taken = m.takeNewest(ALICE, 2);
        assertEquals(List.of(a3, a2), taken.stream().map(Op::id).toList());
        assertEquals(1, m.entries(ALICE));
        assertEquals(a1, m.ops().get(0).id());
        assertEquals(1, m.entries(BOB));
    }

    @Test
    void restoreOrderIsNewestEntryFirst() {
        EditJournalModel<String> m = model();
        op(m, ALICE, NEVER, BIG, "first", "second", "third");
        List<String> order = m.ops().get(0).restoreOrder().stream().map(Entry::payload).toList();
        assertEquals(List.of("third", "second", "first"), order);
    }

    @Test
    void takeExpiredReturnsOnlyFinishedRevertingOperationsThatAreDue() {
        EditJournalModel<String> m = model();
        op(m, ALICE, NEVER, BIG, "permanent");
        long due = op(m, ALICE, 50L, BIG, "due");
        op(m, ALICE, 200L, BIG, "later");
        long inFlight = m.begin(ALICE, "avatarbending:earth_wave", 50L);
        m.record(inFlight, 9, CHUNK_A, "in-flight", BIG);
        List<Op<String>> expired = m.takeExpired(100L);
        assertEquals(List.of(due), expired.stream().map(Op::id).toList());
        assertEquals(3, m.opCount());
    }

    @Test
    void takeRevertingInChunkRemovesOnlyThatChunksRevertingEntriesNewestFirst() {
        EditJournalModel<String> m = model();
        long rev = m.begin(ALICE, "avatarbending:earth_wall", 500L);
        m.record(rev, 1, CHUNK_A, "a1", BIG);
        m.record(rev, 2, CHUNK_B, "b1", BIG);
        m.record(rev, 3, CHUNK_A, "a2", BIG);
        m.end(rev);
        long perm = m.begin(ALICE, "avatarbending:rock_column", NEVER);
        m.record(perm, 4, CHUNK_A, "p1", BIG);
        m.end(perm);

        assertEquals(Set.of(CHUNK_A, CHUNK_B), m.revertingChunks());
        List<Entry<String>> taken = m.takeRevertingInChunk(CHUNK_A, p -> 0);
        assertEquals(List.of("a2", "a1"), taken.stream().map(Entry::payload).toList());
        assertEquals(1, m.liveEntries(ALICE));
        assertEquals(2, m.entries(ALICE));
        assertEquals(Set.of(CHUNK_B), m.revertingChunks());
    }

    @Test
    void recoveryTakesIncompleteAndRevertingButLeavesFinishedPermanentEdits() {
        EditJournalModel<String> m = model();
        long done = op(m, ALICE, NEVER, BIG, "done");
        long borrowed = op(m, ALICE, 9999L, BIG, "borrowed");
        long half = m.begin(ALICE, "avatarbending:earth_wave", NEVER);
        m.record(half, 7, CHUNK_A, "half", BIG);
        List<Long> recovered = m.takeForRecovery().stream().map(Op::id).toList();
        assertEquals(List.of(half, borrowed), recovered);
        assertEquals(List.of(done), m.ops().stream().map(Op::id).toList());
    }

    @Test
    void restoredOperationsKeepIdsMonotonicAndCounts() {
        EditJournalModel<String> m = model();
        m.restore(7L, ALICE, "avatarbending:earth_wall", NEVER, true, List.of(new Entry<>(1L, CHUNK_A, "a")));
        m.restoreNextId(5L);
        long next = m.begin(BOB, "avatarbending:earth_wall", NEVER);
        assertTrue(next > 7L, "ids must never be reused after a load, got " + next);
        assertEquals(1, m.entries(ALICE));
    }

    /** Test positions encode Y as pos / 100, so "205" is height 2. */
    private static final java.util.function.LongToIntFunction Y = p -> (int) (p / 100);

    private static long opAt(EditJournalModel<String> m, long expiry, long chunk, long[] positions, String... payloads) {
        long id = m.begin(ALICE, "avatarbending:earth_wall", expiry);
        for (int i = 0; i < positions.length; i++) m.record(id, positions[i], chunk, payloads[i], BIG);
        m.end(id);
        return id;
    }

    @Test
    void supportsFirstSortsLowYFirstButKeepsNewestFirstAtOnePosition() {
        // inserted oldest -> newest: A (y2), B (y1), C (y2 again); newest first = C, B, A
        EditJournalModel<String> m = model();
        opAt(m, NEVER, CHUNK_A, new long[] {205, 105, 205}, "A", "B", "C");
        List<String> order = m.ops().get(0).restoreOrder(Y).stream().map(Entry::payload).toList();
        assertEquals(List.of("B", "C", "A"), order);
    }

    @Test
    void supportsFirstIsStableAcrossEqualHeights() {
        EditJournalModel<String> m = model();
        opAt(m, NEVER, CHUNK_A, new long[] {301, 302, 303}, "x", "y", "z");
        List<String> order = m.ops().get(0).restoreOrder(Y).stream().map(Entry::payload).toList();
        assertEquals(List.of("z", "y", "x"), order);
    }

    @Test
    void chunkTakeIsSortedSupportsFirstAcrossOperations() {
        EditJournalModel<String> m = model();
        opAt(m, 500L, CHUNK_A, new long[] {400, 100}, "sand-old", "dirt-old");
        opAt(m, 500L, CHUNK_A, new long[] {300, 200}, "sand-new", "dirt-new");
        List<String> order = m.takeRevertingInChunk(CHUNK_A, Y).stream().map(Entry::payload).toList();
        assertEquals(List.of("dirt-old", "dirt-new", "sand-new", "sand-old"), order);
    }

    @Test
    void takeNewestSkipsOperationsThatAreStillBeingRecorded() {
        EditJournalModel<String> m = model();
        long done = op(m, ALICE, NEVER, BIG, "done");
        long inFlight = m.begin(ALICE, "avatarbending:earth_wave", NEVER);
        m.record(inFlight, 9, CHUNK_A, "half", BIG);
        List<Op<String>> taken = m.takeNewest(ALICE, 5);
        assertEquals(List.of(done), taken.stream().map(Op::id).toList());
        assertEquals(1, m.opCount());
    }

    @Test
    void entriesRememberWhichAbilityMadeThem() {
        EditJournalModel<String> m = model();
        op(m, ALICE, NEVER, BIG, "a");
        assertEquals("avatarbending:earth_wall", m.ops().get(0).entries().get(0).abilityId());
    }
}
