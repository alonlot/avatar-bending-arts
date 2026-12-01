package com.avatarbending.primitive.vfx;

import com.avatarbending.primitive.MeshKind;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LightPickerTest {

    @Test
    void offersInOneCellKeepTheBrightestAndThePickIsCapped() {
        LightPicker p = new LightPicker();
        p.offer(0, 64, 0, 9);
        p.offer(0, 64, 0, 13);
        p.offer(5, 64, 0, 15);
        p.offer(20, 64, 0, 12);
        p.offer(1, 64, 0, 12);
        p.offer(2, 64, 0, 0); // no light, ignored
        assertEquals(4, p.size());
        List<LightPicker.Pick> picks = p.pick(3, 0, 64, 0);
        assertEquals(3, picks.size());
        assertEquals(15, picks.get(0).level(), "brightest first");
        assertEquals(13, picks.get(1).level(), "the merged cell kept its brightest offer");
        assertEquals(1, picks.get(2).x(), "equal levels: the nearer one wins");
    }

    @Test
    void levelsAreClampedAndFlatWavesGiveNoLight() {
        LightPicker p = new LightPicker();
        p.offer(0, 0, 0, 40);
        assertEquals(15, p.pick(1, 0, 0, 0).get(0).level());
        assertEquals(0, LightPicker.levelFor(MeshKind.SHOCKWAVE, 3f, 1f));
        assertEquals(15, LightPicker.levelFor(MeshKind.FLASH, 1f, 1f));
        assertTrue(LightPicker.levelFor(MeshKind.ORB, 0.1f, 1f) < LightPicker.levelFor(MeshKind.ORB, 0.5f, 1f));
        assertTrue(LightPicker.levelFor(MeshKind.CONE, 1f, 0.1f) >= 1);
    }

    @Test
    void packingMatchesTheBlockPosLayout() {
        assertNotEquals(LightPicker.pack(1, 2, 3), LightPicker.pack(3, 2, 1));
        assertEquals(LightPicker.pack(-5, 70, 9), LightPicker.pack(-5, 70, 9));
    }
}
