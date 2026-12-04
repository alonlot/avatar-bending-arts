package com.avatarbending.primitive;

import com.avatarbending.primitive.BendingBarMath.Rect;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LoadoutLayoutTest {
    private static void assertInside(Rect outer, Rect r) {
        assertTrue(r.x() >= outer.x() && r.y() >= outer.y()
                && r.x() + r.w() <= outer.x() + outer.w() && r.y() + r.h() <= outer.y() + outer.h(), r.toString());
    }

    @Test
    void everythingFitsInsideThePanelAtBothSizes() {
        for (int[] s : new int[][] {{640, 360}, {427, 240}}) {
            Rect p = LoadoutLayout.panel(s[0], s[1]);
            assertInside(new Rect(0, 0, s[0], s[1]), p);
            assertInside(p, LoadoutLayout.searchRect(p));
            assertInside(p, LoadoutLayout.listRect(p));
            assertInside(p, LoadoutLayout.detailsRect(p));
            for (int i = 0; i < 4; i++) assertInside(p, LoadoutLayout.tabRect(p, i));
            for (int i = 0; i < 5; i++) assertInside(p, LoadoutLayout.slotRect(p, i));
            Rect list = LoadoutLayout.listRect(p);
            assertTrue(list.h() >= 100, "list tall enough: " + list.h());
            // four tabs and the search box never overlap
            Rect lastTab = LoadoutLayout.tabRect(p, 3);
            assertTrue(lastTab.x() + lastTab.w() < LoadoutLayout.searchRect(p).x());
            // the list and the details panel do not overlap, and the slots sit below both
            assertTrue(list.x() + list.w() <= LoadoutLayout.detailsRect(p).x());
            assertTrue(list.y() + list.h() <= LoadoutLayout.slotRect(p, 0).y());
        }
    }

    @Test
    void slotAndTabHitTesting() {
        Rect p = LoadoutLayout.panel(640, 360);
        for (int i = 0; i < 5; i++) {
            Rect r = LoadoutLayout.slotRect(p, i);
            assertEquals(i, LoadoutLayout.slotAt(p, r.x() + 1, r.y() + 1));
            assertEquals(i, LoadoutLayout.slotAt(p, r.x() + r.w() - 1, r.y() + r.h() - 1));
            assertEquals(-1, LoadoutLayout.slotAt(p, r.x() + r.w() + 1, r.y() + 1)); // in the gap
        }
        Rect t1 = LoadoutLayout.tabRect(p, 1);
        assertEquals(1, LoadoutLayout.tabAt(p, 2, t1.x() + 2, t1.y() + 2));
        assertEquals(-1, LoadoutLayout.tabAt(p, 1, t1.x() + 2, t1.y() + 2));
    }

    @Test
    void dragThresholdIsMoreThanThreePixels() {
        assertFalse(LoadoutLayout.isDrag(10, 10, 10, 10));
        assertFalse(LoadoutLayout.isDrag(10, 10, 13, 10));
        assertFalse(LoadoutLayout.isDrag(10, 10, 12, 12));
        assertTrue(LoadoutLayout.isDrag(10, 10, 14, 10));
        assertTrue(LoadoutLayout.isDrag(10, 10, 13, 13));
    }

    @Test
    void flowSkipsEmptyGroupsAndPacksColumns() {
        LoadoutLayout.Flow f = LoadoutLayout.flow(250, new int[] {3, 0, 1});
        assertEquals(2, f.headers().size());
        assertEquals(0, f.headers().get(0).group());
        assertEquals(2, f.headers().get(1).group());
        assertEquals(2, f.cols());
        assertEquals(4, f.cells().size());
        LoadoutLayout.Cell a = f.cells().get(0), b = f.cells().get(1), c = f.cells().get(2);
        assertEquals(a.y(), b.y());
        assertTrue(b.x() >= a.x() + a.w());
        assertTrue(c.y() > a.y());
        assertTrue(b.x() + b.w() <= 250 - LoadoutLayout.SCROLLBAR_W);
        // header height then a row per two cards, then the next header
        int expected = LoadoutLayout.HEADER_H + 2 * (LoadoutLayout.CARD_H + LoadoutLayout.CARD_GAP);
        assertEquals(expected, f.headers().get(1).y());
        assertEquals(expected + LoadoutLayout.HEADER_H + LoadoutLayout.CARD_H + LoadoutLayout.CARD_GAP, f.contentHeight());
    }

    @Test
    void cellHitTestingFollowsTheScroll() {
        Rect list = new Rect(10, 20, 250, 100);
        LoadoutLayout.Flow f = LoadoutLayout.flow(list.w(), new int[] {6});
        LoadoutLayout.Cell c0 = f.cells().get(0);
        assertEquals(0, LoadoutLayout.cellAt(f, list, 0, list.x() + c0.x() + 1, list.y() + c0.y() + 1));
        assertEquals(-1, LoadoutLayout.cellAt(f, list, 0, list.x() + 1, list.y() + 1)); // on the header
        LoadoutLayout.Cell c2 = f.cells().get(2);
        // scrolled down by the second row's y: that row's cell is now at the top of the list
        assertEquals(2, LoadoutLayout.cellAt(f, list, c2.y(), list.x() + c2.x() + 1, list.y() + 1));
        assertEquals(-1, LoadoutLayout.cellAt(f, list, 0, list.x() - 1, list.y() + c0.y()));
    }

    @Test
    void scrollIsClamped() {
        assertEquals(0, LoadoutLayout.maxScroll(80, 100));
        assertEquals(50, LoadoutLayout.maxScroll(150, 100));
        assertEquals(0, LoadoutLayout.clampScroll(-5, 150, 100));
        assertEquals(50, LoadoutLayout.clampScroll(500, 150, 100));
    }

    @Test
    void filterIsACaseInsensitiveSubstring() {
        List<String> names = List.of("Fire Fists", "Fireball Barrage", "Water Whip", "Healing");
        assertEquals(List.of(0, 1, 2, 3), LoadoutLayout.filter(names, ""));
        assertEquals(List.of(0, 1, 2, 3), LoadoutLayout.filter(names, "   "));
        assertEquals(List.of(0, 1), LoadoutLayout.filter(names, "FIRE"));
        assertEquals(List.of(1), LoadoutLayout.filter(names, "ball b"));
        assertEquals(List.of(2, 3), LoadoutLayout.filter(names, "h"));
        assertEquals(List.of(), LoadoutLayout.filter(names, "zzz"));
    }
}
