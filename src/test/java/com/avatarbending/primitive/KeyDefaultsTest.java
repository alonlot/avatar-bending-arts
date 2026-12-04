package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;

class KeyDefaultsTest {
    private static Set<Integer> taken() {
        Set<Integer> s = new HashSet<>();
        // W A S D SPACE LSHIFT LCTRL E Q F T SLASH L P C X Z TAB ESC
        for (int k : new int[]{87, 65, 83, 68, 32, 340, 341, 69, 81, 70, 84, 47, 76, 80, 67, 88, 90, 258, 256}) s.add(k);
        for (int k = 290; k <= 300; k++) s.add(k);   // F1-F11
        for (int k = 49; k <= 57; k++) s.add(k);     // 1-9
        // this mod's own: V (bend), R (wheel), LEFT_ALT (modifier), X
        for (int k : new int[]{86, 82, 342, 88}) s.add(k);
        return s;
    }

    @Test
    void newDefaultsCollideWithNothing() {
        assertFalse(taken().contains(BendingKeyDefaults.STANCE));
        assertFalse(taken().contains(BendingKeyDefaults.LOADOUT));
        assertFalse(BendingKeyDefaults.STANCE == BendingKeyDefaults.LOADOUT);
    }
}
