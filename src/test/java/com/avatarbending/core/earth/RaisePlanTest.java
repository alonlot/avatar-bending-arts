package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RaisePlanTest {

    @Test
    void heightIsClampedToOneLessThanTheSegmentSoTheColumnNeverFloats() {
        RaisePlan.Plan p = RaisePlan.plan(3, 10, 5);
        assertEquals(2, p.height());
    }

    @Test
    void heightIsClampedByTheFreeCells() {
        RaisePlan.Plan p = RaisePlan.plan(10, 1, 5);
        assertEquals(1, p.height());
    }

    @Test
    void aLoneSurfaceBlockCannotBeRaised() {
        assertTrue(RaisePlan.plan(1, 10, 3).moves().isEmpty());
        assertTrue(RaisePlan.plan(0, 10, 3).moves().isEmpty());
        assertTrue(RaisePlan.plan(5, 0, 3).moves().isEmpty());
        assertTrue(RaisePlan.plan(5, 5, 0).moves().isEmpty());
    }

    @Test
    void segmentOfFourRaisedByTwoMovesFrontFirstAndVacatesTheDeepestTwo() {
        RaisePlan.Plan p = RaisePlan.plan(4, 10, 2);
        assertEquals(List.of(new RaisePlan.Move(0, 2), new RaisePlan.Move(-1, 1),
                new RaisePlan.Move(-2, 0), new RaisePlan.Move(-3, -1)), p.moves());
        assertEquals(List.of(-3, -2), p.vacated());
    }

    @Test
    void materialIsConservedVacatedCountEqualsHeight() {
        for (int seg = 2; seg <= 12; seg++) {
            for (int h = 1; h <= 6; h++) {
                RaisePlan.Plan p = RaisePlan.plan(seg, 20, h);
                assertEquals(p.height(), p.vacated().size(), "seg=" + seg + " h=" + h);
            }
        }
    }

    @Test
    void noMoveOverwritesABlockThatHasNotMovedYet() {
        for (int seg = 2; seg <= 12; seg++) {
            for (int h = 1; h <= 6; h++) {
                RaisePlan.Plan p = RaisePlan.plan(seg, 20, h);
                int len = p.moves().size();
                Set<Integer> unmoved = new HashSet<>();
                for (int o = -(len - 1); o <= 0; o++) unmoved.add(o);
                for (RaisePlan.Move m : p.moves()) {
                    assertFalse(unmoved.contains(m.to()) && m.to() != m.from(),
                            "move " + m + " would overwrite an unmoved block (seg=" + seg + ", h=" + h + ")");
                    unmoved.remove(m.from());
                }
            }
        }
    }

    @Test
    void theRaisedColumnIsContinuousFromTheSurfaceUp() {
        RaisePlan.Plan p = RaisePlan.plan(8, 20, 3);
        Set<Integer> occupied = new HashSet<>();
        for (RaisePlan.Move m : p.moves()) occupied.add(m.to());
        for (int o = 0; o <= p.height(); o++) {
            assertTrue(occupied.contains(o), "offset " + o + " must be solid after the raise");
        }
    }
}
