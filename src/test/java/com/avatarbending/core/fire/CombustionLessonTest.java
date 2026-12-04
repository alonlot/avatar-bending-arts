package com.avatarbending.core.fire;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CombustionLessonTest {

    // Red if: anyone but a fire master who does not yet know combustion is taught.
    @Test
    void onlyAFireMasterIsTaught() {
        assertEquals(CombustionLesson.Verdict.TEACH, CombustionLesson.verdict(true, false));
        assertEquals(CombustionLesson.Verdict.NOT_MASTER, CombustionLesson.verdict(false, false));
        assertEquals(CombustionLesson.Verdict.ALREADY_KNOWN, CombustionLesson.verdict(true, true));
        assertEquals(CombustionLesson.Verdict.ALREADY_KNOWN, CombustionLesson.verdict(false, true));
        assertTrue(CombustionLesson.offered(true, false));
        assertFalse(CombustionLesson.offered(false, false));
    }

    // Red if: a refusal has no message or a taught lesson has one.
    @Test
    void refusalKeys() {
        assertNull(CombustionLesson.refusalKey(CombustionLesson.Verdict.TEACH));
        assertEquals(CombustionLesson.NOT_MASTER_KEY, CombustionLesson.refusalKey(CombustionLesson.Verdict.NOT_MASTER));
        assertEquals(CombustionLesson.NOTHING_TO_TEACH_KEY, CombustionLesson.refusalKey(CombustionLesson.Verdict.ALREADY_KNOWN));
    }
}
