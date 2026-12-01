package com.avatarbending.client.earth;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ArmorRockLookTest {
    @Test
    void dirtyGroundGivesBrownRock() {
        for (String s : new String[]{"dirt", "grass_block", "coarse_dirt", "podzol", "dirt_path", "rooted_dirt", "mycelium"}) {
            assertEquals("packed_mud", ArmorRockLook.rockPath(s), s);
        }
        assertEquals("mud_bricks", ArmorRockLook.rockPath("mud"));
    }

    @Test
    void sandAndStoneKeepTheirOwnLook() {
        assertEquals("sandstone", ArmorRockLook.rockPath("sand"));
        assertEquals("red_sandstone", ArmorRockLook.rockPath("red_sand"));
        assertEquals("stone", ArmorRockLook.rockPath("stone"));
        assertEquals("stone", ArmorRockLook.rockPath("iron_ore"));
        assertEquals("cobbled_deepslate", ArmorRockLook.rockPath("deepslate"));
        assertEquals("andesite", ArmorRockLook.rockPath("gravel"));
    }

    @Test
    void neverAGrassyOrSoftBlock() {
        for (String s : new String[]{"dirt", "grass_block", "moss_block", "snow_block", "oak_planks", "mud"}) {
            String out = ArmorRockLook.rockPath(s);
            assertEquals(false, out.contains("grass") || out.contains("dirt") || out.equals("moss_block"), s);
        }
    }
}
