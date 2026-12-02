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
    void theDomeIsAClosedRoundedShellThatNeverFillsItsInside() {
        List<IcePrisonRules.Offset> dome = IcePrisonRules.dome();
        assertEquals(53, dome.size(), "16 x 3 ring minus 4 rounded corners, plus a 3x3 roof");
        assertEquals(dome.size(), new HashSet<>(dome).size(), "no duplicates");
        for (IcePrisonRules.Offset o : dome) {
            int ring = Math.max(Math.abs(o.dx()), Math.abs(o.dz()));
            assertTrue(o.dy() == 3 ? ring <= 1 : ring == IcePrisonRules.DOME_RADIUS, "shell only: " + o);
        }
        assertFalse(dome.contains(INSIDE_FEET));
        assertFalse(dome.contains(new IcePrisonRules.Offset(2, 2, 2)), "rounded top corners");
        assertTrue(dome.contains(new IcePrisonRules.Offset(0, 3, 0)), "sealed overhead");
    }

    @Test
    void encasementCoversEverySideOfTheBodyOverTheHeadAndUnderTheFeet() {
        List<IcePrisonRules.Offset> two = IcePrisonRules.encase(2);
        assertEquals(10, two.size());
        Set<IcePrisonRules.Offset> set = new HashSet<>(two);
        assertFalse(set.contains(INSIDE_FEET) || set.contains(INSIDE_HEAD), "the prisoner's own cells stay free");
        assertTrue(set.contains(new IcePrisonRules.Offset(0, 2, 0)), "over the head");
        assertTrue(set.contains(new IcePrisonRules.Offset(0, -1, 0)), "under the feet");
        for (int dy = 0; dy < 2; dy++) {
            assertTrue(set.contains(new IcePrisonRules.Offset(1, dy, 0)) && set.contains(new IcePrisonRules.Offset(-1, dy, 0))
                    && set.contains(new IcePrisonRules.Offset(0, dy, 1)) && set.contains(new IcePrisonRules.Offset(0, dy, -1)));
        }
        assertEquals(6, IcePrisonRules.encase(0).size(), "a one-block creature at least");
        assertEquals(14, IcePrisonRules.encase(9).size(), "at most three blocks tall");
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
        assertEquals(IcePrisonRules.DOME_WATER_TICKS + 6,
                IcePrisonRules.layerDelay(IcePrisonRules.DOME_WATER_TICKS, 3, IcePrisonRules.DOME_LAYER_TICKS));
        assertTrue(IcePrisonRules.layerDelay(IcePrisonRules.DOME_WATER_TICKS, 3, IcePrisonRules.DOME_LAYER_TICKS) <= 20,
                "the whole dome fits one animation beat window");
    }
}
