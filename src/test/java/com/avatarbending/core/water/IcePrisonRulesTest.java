package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IcePrisonRulesTest {
    private static final IcePrisonRules.Offset INSIDE_FEET = new IcePrisonRules.Offset(0, 0, 0);
    private static final IcePrisonRules.Offset INSIDE_HEAD = new IcePrisonRules.Offset(0, 1, 0);

    @Test
    void theDomeIsARoundShellThatNeverFillsItsInsideAndSealsIt() {
        List<IcePrisonRules.Offset> dome = IcePrisonRules.dome();
        assertEquals(dome.size(), new HashSet<>(dome).size(), "no duplicates");
        for (IcePrisonRules.Offset o : dome) {
            assertTrue(Math.abs(o.dx()) <= IcePrisonRules.DOME_RADIUS && Math.abs(o.dz()) <= IcePrisonRules.DOME_RADIUS
                    && o.dy() >= 0 && o.dy() <= 3, "inside the dome's footprint: " + o);
        }
        for (int dy = 0; dy <= 2; dy++) assertFalse(dome.contains(new IcePrisonRules.Offset(0, dy, 0)), "room for the target");
        assertFalse(dome.contains(new IcePrisonRules.Offset(2, 0, 2)), "round, not square: no corner block");
        assertTrue(dome.contains(new IcePrisonRules.Offset(0, 3, 0)), "sealed overhead");
        assertEquals(4, IcePrisonRules.layers(dome).size(), "four layers, walls to roof");
        // Flood fill from inside through the six faces: it must never get out (the floor is the ground).
        Set<IcePrisonRules.Offset> wall = new HashSet<>(dome), seen = new HashSet<>();
        java.util.ArrayDeque<IcePrisonRules.Offset> open = new java.util.ArrayDeque<>();
        open.add(INSIDE_FEET);
        seen.add(INSIDE_FEET);
        int[][] dirs = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, 0, 1}, {0, 0, -1}, {0, -1, 0}};
        while (!open.isEmpty()) {
            IcePrisonRules.Offset c = open.poll();
            for (int[] d : dirs) {
                IcePrisonRules.Offset n = new IcePrisonRules.Offset(c.dx() + d[0], c.dy() + d[1], c.dz() + d[2]);
                if (n.dy() < 0 || wall.contains(n) || !seen.add(n)) continue;
                assertTrue(Math.abs(n.dx()) <= 3 && Math.abs(n.dz()) <= 3 && n.dy() <= 6, "the dome leaks at " + n);
                open.add(n);
            }
        }
    }

    @Test
    void encasementKeepsOnlyAFloorOfRealIceTheBodyIsHeldByTheShell() {
        for (int height : new int[] {0, 1, 2, 9}) {
            List<IcePrisonRules.Offset> blocks = IcePrisonRules.encase(height);
            assertEquals(List.of(new IcePrisonRules.Offset(0, -1, 0)), blocks, "only the block under the feet");
        }
        assertTrue(IcePrisonRules.ENCASE_BLOCK_START_TICKS >= IcePrisonRules.ENCASE_RISE_TICKS,
                "the floor lands as the shell tops the head");
        assertTrue(IcePrisonRules.readsAsFastFreeze(IcePrisonRules.ENCASE_RISE_TICKS), "fight-feel 2.2: the climb reads in 2-4 ticks");
    }

    @Test
    void theIceLineTwistsBetweenTwoAndThreeHigh() {
        assertEquals(2, IcePrisonRules.lineHeight(0));
        assertEquals(3, IcePrisonRules.lineHeight(1));
        assertEquals(2, IcePrisonRules.lineHeight(2));
        assertEquals(4, IcePrisonRules.shackles().size());
        assertFalse(IcePrisonRules.shackles().contains(INSIDE_FEET));
    }

    @Test
    void theFreezeClimbsBottomUpInLayersThatKeepEveryCell() {
        for (List<IcePrisonRules.Offset> shape : List.of(IcePrisonRules.dome(), IcePrisonRules.encase(2))) {
            List<List<IcePrisonRules.Offset>> layers = IcePrisonRules.layers(shape);
            int total = 0, lastDy = Integer.MIN_VALUE;
            for (List<IcePrisonRules.Offset> layer : layers) {
                assertFalse(layer.isEmpty());
                int dy = layer.get(0).dy();
                assertTrue(dy > lastDy, "layers rise");
                for (IcePrisonRules.Offset o : layer) assertEquals(dy, o.dy());
                lastDy = dy;
                total += layer.size();
            }
            assertEquals(shape.size(), total, "no cell lost or doubled");
        }
        assertEquals(4, IcePrisonRules.layers(IcePrisonRules.dome()).size(), "the dome closes in four layers (walls to roof)");
        assertEquals(0, IcePrisonRules.layerDelay(0, 0, 2));
        assertEquals(IcePrisonRules.DOME_WATER_TICKS + 3 * IcePrisonRules.DOME_LAYER_TICKS,
                IcePrisonRules.layerDelay(IcePrisonRules.DOME_WATER_TICKS, 3, IcePrisonRules.DOME_LAYER_TICKS));
        // Fight-feel 2.2 replaces the old 24-tick close: every trap freezes in 2-4 ticks from contact.
        assertTrue(IcePrisonRules.readsAsFastFreeze(IcePrisonRules.domeClosedTicks()), "the dome closes in 2-4 ticks");
    }

    @Test
    void everyTrapFreezesWithinTwoToFourTicksOfContactAndTheHoldLandsAtOnce() {
        assertEquals(2, IcePrisonRules.FREEZE_MIN_TICKS);
        assertEquals(4, IcePrisonRules.FREEZE_MAX_TICKS);
        assertTrue(IcePrisonRules.HOLD_APPLY_TICKS <= IcePrisonRules.FREEZE_MAX_TICKS);
        assertTrue(IcePrisonRules.readsAsFastFreeze(IcePrisonRules.domeClosedTicks()), "dome");
        assertTrue(IcePrisonRules.readsAsFastFreeze(IcePrisonRules.encaseSolidTicks()), "encasement shell and floor");
        assertTrue(IcePrisonRules.readsAsFastFreeze(IcePrisonRules.ringSolidTicks()), "creeping-ice lock ring");
        assertTrue(IcePrisonRules.DOME_RISE_TICKS + IcePrisonRules.DOME_WATER_TICKS <= IcePrisonRules.FREEZE_MAX_TICKS,
                "the dome shell is solid by tick 4");
        assertTrue(IcePrisonRules.LINE_TICKS_PER_COLUMN <= IcePrisonRules.FREEZE_MAX_TICKS);
        assertFalse(IcePrisonRules.readsAsFastFreeze(1));
        assertFalse(IcePrisonRules.readsAsFastFreeze(5));
        double last = IcePrisonRules.ringStagger(9, 10);
        assertTrue(last <= IcePrisonRules.RING_STAGGER_TICKS + 1e-9 && IcePrisonRules.ringStagger(0, 10) == 0);
        assertEquals(0.0, IcePrisonRules.ringStagger(3, 1));
    }

    @Test
    void aJointFreezeNeedsTheCasterInWaterAndTheTargetWithinTwoBlocks() {
        assertTrue(IcePrisonRules.isJoint(true, 1.0));
        assertTrue(IcePrisonRules.isJoint(true, IcePrisonRules.JOINT_REACH), "two blocks is still in reach");
        assertFalse(IcePrisonRules.isJoint(true, 2.01), "too far");
        assertFalse(IcePrisonRules.isJoint(false, 1.0), "out of water");
        assertEquals(30, IcePrisonRules.JOINT_CASTER_FREE_TICKS, "the caster breaks out after 1.5 s");
        assertTrue(IcePrisonRules.JOINT_CASTER_FREE_TICKS < IcePrisonRules.ENCASE_BIND_TICKS, "while the target stays bound");
    }
}
