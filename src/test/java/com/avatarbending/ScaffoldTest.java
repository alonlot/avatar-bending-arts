package com.avatarbending;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ScaffoldTest {
    @Test
    void modIdIsStable() {
        assertEquals("avatarbending", AvatarBending.MODID);
    }
}
