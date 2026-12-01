package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PebbleFontTest {

    @Test
    void sanitizeUpperCasesTrimsAndReplacesUnsupported() {
        assertEquals("TOPH BEIFONG", PebbleFont.sanitize("toph beifong!!", 12));
        assertEquals("A?B", PebbleFont.sanitize("a@b", 12));
        assertEquals("", PebbleFont.sanitize(null, 12));
        assertEquals(12, PebbleFont.sanitize("abcdefghijklmnopqrstuvwxyz", 12).length());
    }

    @Test
    void everySupportedCharacterHasPebblesAndStaysInItsCell() {
        for (char c : "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789!?.-".toCharArray()) {
            int lit = 0;
            for (int row = 0; row < PebbleFont.HEIGHT; row++) {
                for (int col = 0; col < PebbleFont.WIDTH; col++) {
                    if (PebbleFont.lit(c, col, row)) lit++;
                }
            }
            assertTrue(lit > 0, "glyph " + c + " has no pebbles");
            assertFalse(PebbleFont.lit(c, PebbleFont.WIDTH, 0), "outside the cell");
        }
        assertEquals(PebbleFont.sanitize("@", 1), "?", "unknown characters become '?'");
    }

    @Test
    void hiLaysOutTwentyPebblesSevenWide() {
        List<PebbleFont.Cell> cells = PebbleFont.layout("HI");
        assertEquals(20, cells.size());
        assertEquals(7, PebbleFont.widthOf("HI"));
        for (PebbleFont.Cell c : cells) {
            assertTrue(c.col() >= 0 && c.col() < 7 && c.row() >= 0 && c.row() < 5, c.toString());
        }
    }

    @Test
    void theLetterHHasItsCrossbarInTheMiddleRow() {
        assertTrue(PebbleFont.lit('H', 1, 2));
        assertFalse(PebbleFont.lit('H', 1, 0));
    }

    @Test
    void spacesAddWidthButNoPebbles() {
        assertEquals(0, PebbleFont.layout(" ").size());
        assertEquals(11, PebbleFont.widthOf("A A"));
    }

    @Test
    void groundOffsetsReadLeftToRightAndUprightForTheWriter() {
        PebbleFont.Offset topLeft = PebbleFont.offsetOf(new PebbleFont.Cell(0, 0), 2);
        PebbleFont.Offset topRight = PebbleFont.offsetOf(new PebbleFont.Cell(6, 0), 2);
        PebbleFont.Offset bottomLeft = PebbleFont.offsetOf(new PebbleFont.Cell(0, 4), 2);
        assertTrue(topRight.right() > topLeft.right(), "later columns lie further along the writer's right hand");
        assertEquals(-topRight.right(), topLeft.right(), 1e-9, "centred on the anchor");
        assertTrue(bottomLeft.forward() < topLeft.forward(), "the bottom row is nearer the writer than the top row");
        assertEquals(0.0, topLeft.forward(), 1e-9);
        assertEquals(topLeft.right(), bottomLeft.right(), 1e-9, "a column stays in line");
    }

    @Test
    void aLetterIsAboutOneBlockWideAndOnePointSixTall() {
        double w = PebbleFont.offsetOf(new PebbleFont.Cell(2, 0), 1).right() - PebbleFont.offsetOf(new PebbleFont.Cell(0, 0), 1).right();
        assertEquals(0.64, w, 1e-9, "cell centres of one letter span two pitches, a piece adds one more: ~1 block");
        assertEquals(1.28, PebbleFont.depth(), 1e-9, "five rows are about one and a half blocks deep");
        assertTrue(PebbleFont.PITCH * PebbleFont.WIDTH > 0.9 && PebbleFont.PITCH * PebbleFont.HEIGHT > 1.5);
    }

    @Test
    void widthOfCountsMatchTheStringOverload() {
        assertEquals(PebbleFont.widthOf("HI"), PebbleFont.widthOf(2));
        assertEquals(0, PebbleFont.widthOf(0));
    }
}
