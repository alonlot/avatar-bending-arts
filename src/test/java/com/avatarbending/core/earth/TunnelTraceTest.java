package com.avatarbending.core.earth;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class TunnelTraceTest {
    private static List<double[]> line(int n, double step) {
        List<double[]> h = new ArrayList<>();
        for (int i = 0; i < n; i++) TunnelTrace.record(h, new double[]{i * step, 64, 0});
        return h;
    }

    @Test
    void historyIsCapped() {
        assertEquals(TunnelTrace.HISTORY, line(100, 0.1).size());
    }

    @Test
    void rippleStartsAtTheHeadAndIsSpaced() {
        List<double[]> h = line(30, 0.2);
        List<double[]> r = TunnelTrace.ripple(h, 0.6, 8);
        assertEquals(29 * 0.2, r.get(0)[0], 1e-9);
        for (int i = 1; i < r.size(); i++) {
            assertTrue(Math.abs(r.get(i - 1)[0] - r.get(i)[0]) >= 0.6 - 1e-9);
        }
    }

    @Test
    void rippleIsCappedAndEmptyHistoryGivesNothing() {
        assertEquals(8, TunnelTrace.ripple(line(40, 1.0), 0.6, 8).size());
        assertTrue(TunnelTrace.ripple(new ArrayList<>(), 0.6, 8).isEmpty());
    }

    @Test
    void chunksPopMostAtTheHead() {
        assertTrue(TunnelTrace.chunksAt(0) > TunnelTrace.chunksAt(1));
        assertEquals(0, TunnelTrace.chunksAt(7));
        assertTrue(TunnelTrace.dustAt(0) > TunnelTrace.dustAt(3));
    }
}
