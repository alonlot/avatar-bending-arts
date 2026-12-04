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
        assertEquals(5, new WheelLayout(11, 1).innerCount());
        assertEquals(6, new WheelLayout(11, 1).outerCount());
        assertEquals(8, new WheelLayout(17, 1).innerCount());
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
                WheelLayout l = new WheelLayout(n, WheelLayout.fit(n, g[1] / 2.0 - 42));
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
}
