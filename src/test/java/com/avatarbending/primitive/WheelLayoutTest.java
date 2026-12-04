package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WheelLayoutTest {
    private static final int[] SIZES = {1, 2, 5, 10, 11, 17, 24};

    @Test
    void everySliceCentreHitsItsOwnIndex() {
        for (int n : SIZES) {
            for (double scale : new double[] {1.0, 0.6}) {
                WheelLayout l = new WheelLayout(n, scale);
                for (int i = 0; i < n; i++) {
                    double[] c = l.centre(i);
                    assertEquals(i, l.hit(c[0], c[1]), "n=" + n + " scale=" + scale + " i=" + i);
                }
            }
        }
    }

    @Test
    void deadZoneAndEmptyReturnMinusOne() {
        for (int n : SIZES) {
            WheelLayout l = new WheelLayout(n, 1);
            assertEquals(-1, l.hit(0, 0));
            assertEquals(-1, l.hit(l.deadZone() - 1, 0));
        }
        assertEquals(-1, new WheelLayout(0, 1).hit(100, 0));
    }

    @Test
    void ringSplit() {
        assertEquals(10, new WheelLayout(10, 1).innerCount());
        assertEquals(0, new WheelLayout(10, 1).outerCount());
        assertEquals(6, new WheelLayout(11, 1).innerCount());
        assertEquals(5, new WheelLayout(11, 1).outerCount());
        assertEquals(9, new WheelLayout(17, 1).innerCount());
        assertEquals(8, new WheelLayout(17, 1).outerCount());
    }

    @Test
    void iconsDoNotOverlap() {
        for (int n : SIZES) {
            WheelLayout l = new WheelLayout(n, 1);
            double min = 2 * l.iconRadius() + 2;
            for (int i = 0; i < n; i++) {
                for (int j = i + 1; j < n; j++) {
                    double[] a = l.centre(i);
                    double[] b = l.centre(j);
                    double d = Math.hypot(a[0] - b[0], a[1] - b[1]);
                    assertTrue(d >= min - 1e-9, "n=" + n + " " + i + "," + j + " d=" + d);
                }
            }
        }
    }

    @Test
    void iconsStayOutsideDeadZone() {
        for (int n : SIZES) {
            WheelLayout l = new WheelLayout(n, 1);
            for (int i = 0; i < n; i++) {
                double[] c = l.centre(i);
                assertTrue(Math.hypot(c[0], c[1]) - l.iconRadius() >= l.deadZone() - 1e-9, "n=" + n);
            }
        }
    }

    @Test
    void fitShrinksForSmallScreens() {
        assertEquals(1.0, WheelLayout.fit(5, 1000), 1e-9);
        assertTrue(WheelLayout.fit(17, 120) < 1.0);
    }

    @Test
    void fittedWheelStaysInsideTheScreen() {
        int[][] guis = {{640, 360}, {427, 240}};
        for (int[] g : guis) {
            for (int n : SIZES) {
                WheelLayout l = WheelLayout.fitted(n, g[1] / 2.0 - 42);
                for (int i = 0; i < n; i++) {
                    double[] c = l.centre(i);
                    double r = l.iconRadius() * 1.25; // hover-enlarged
                    assertTrue(g[0] / 2.0 + c[0] - r >= 0 && g[0] / 2.0 + c[0] + r <= g[0], "x n=" + n + " " + g[0]);
                    assertTrue(g[1] / 2.0 + c[1] - r >= 0 && g[1] / 2.0 + c[1] + r <= g[1], "y n=" + n + " " + g[0]);
                    assertTrue(g[1] / 2.0 + c[1] + r <= g[1] - 20, "margin n=" + n + " " + g[0]);
                }
            }
        }
    }

    @Test
    void iconsAreEvenlySpacedWithinEachRing() {
        for (int n : new int[] {11, 13, 16, 17}) {
            WheelLayout l = new WheelLayout(n, 1);
            assertEvenRing(l, 0, l.innerCount(), 0.0);
            assertEvenRing(l, l.innerCount(), l.outerCount(), 0.5);
        }
    }

    @Test
    void oneRingWhenItFits() {
        for (int n : new int[] {13, 16, 17}) {
            WheelLayout l = WheelLayout.fitted(n, 360 / 2.0 - 42);
            assertEquals(0, l.outerCount(), "n=" + n);
            assertEquals(n, l.innerCount());
            assertNoHoverOverlap(l, n);
            assertEvenRing(l, 0, n, 0.0);
            for (int i = 0; i < n; i++) {
                double[] c = l.centre(i);
                assertTrue(Math.hypot(c[0], c[1]) - l.iconRadius() >= l.deadZone() - 1e-9, "dead n=" + n);
            }
        }
    }

    @Test
    void twoBalancedRingsWhenSmall() {
        WheelLayout l = WheelLayout.fitted(17, 240 / 2.0 - 42);
        assertEquals(9, l.innerCount());
        assertEquals(8, l.outerCount());
        assertNoHoverOverlap(l, 17);
        for (int i = 0; i < 17; i++) assertEquals(i, l.hit(l.centre(i)[0], l.centre(i)[1]));
    }

    private static void assertNoHoverOverlap(WheelLayout l, int n) {
        double min = 2 * l.iconRadius() * 1.25;
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                double[] a = l.centre(i);
                double[] b = l.centre(j);
                assertTrue(Math.hypot(a[0] - b[0], a[1] - b[1]) >= min, "n=" + n + " " + i + "," + j);
            }
        }
    }

    private static void assertEvenRing(WheelLayout l, int base, int count, double firstStepFraction) {
        if (count < 2) return;
        double step = 2 * Math.PI / (firstStepFraction > 0 ? l.innerCount() : count);
        double[] angles = new double[count];
        for (int j = 0; j < count; j++) {
            double[] c = l.centre(base + j);
            angles[j] = Math.atan2(c[1], c[0]) + Math.PI / 2; // 0 at 12 o'clock, clockwise
            double want = (j + firstStepFraction) * step;
            double d = Math.abs(((angles[j] - want) % (2 * Math.PI) + 3 * Math.PI) % (2 * Math.PI) - Math.PI);
            assertEquals(0.0, d, 1e-6, "icon " + (base + j) + " sits at its even angle");
            assertEquals(base + j, l.hit(c[0], c[1]), "hit agrees with centre");
        }
        for (int j = 0; j < (firstStepFraction > 0 ? count - 1 : count); j++) {
            double gap = ((angles[(j + 1) % count] - angles[j]) % (2 * Math.PI) + 2 * Math.PI) % (2 * Math.PI);
            assertEquals(step, gap, 1e-6, "gap after icon " + (base + j));
        }
    }
}
