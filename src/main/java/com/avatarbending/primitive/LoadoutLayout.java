package com.avatarbending.primitive;

import com.avatarbending.primitive.BendingBarMath.Rect;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Pure layout, hit-testing and filtering of the loadout screen (gui pixels, no Minecraft types).
 * Everything is derived from the screen size so the screen fits 427x240 and larger.
 */
public final class LoadoutLayout {
    public static final int MARGIN = 8;
    public static final int MAX_W = 480;
    public static final int MAX_H = 300;
    public static final int TAB_H = 14;
    public static final int TAB_W = 56;
    public static final int TAB_GAP = 2;
    public static final int SEARCH_W = 100;
    public static final int SLOT = 24;
    public static final int SLOT_GAP = 4;
    public static final int SLOTS = 5;
    public static final int CARD_H = 28;
    public static final int CARD_GAP = 4;
    public static final int CARD_MIN_W = 108;
    public static final int HEADER_H = 14;
    public static final int SCROLLBAR_W = 5;
    public static final int DRAG_THRESHOLD = 3;
    private static final int TOP = 16;          // title row height inside the panel
    private static final int SLOT_ROW = SLOT + 10;

    private LoadoutLayout() {}

    public record Header(int group, int y) {}
    public record Cell(int group, int index, int x, int y, int w, int h) {}
    /** Content flow of the card list at scroll 0, relative to the list's top-left. */
    public record Flow(List<Header> headers, List<Cell> cells, int contentHeight, int cols, int cardW) {}

    public static Rect panel(int screenW, int screenH) {
        int w = Math.min(MAX_W, screenW - MARGIN * 2);
        int h = Math.min(MAX_H, screenH - MARGIN * 2);
        return new Rect((screenW - w) / 2, (screenH - h) / 2, w, h);
    }

    public static Rect tabRect(Rect panel, int i) {
        return new Rect(panel.x() + 4 + i * (TAB_W + TAB_GAP), panel.y() + TOP, TAB_W, TAB_H);
    }

    public static Rect searchRect(Rect panel) {
        return new Rect(panel.x() + panel.w() - 4 - SEARCH_W, panel.y() + TOP, SEARCH_W, TAB_H);
    }

    private static int bodyTop(Rect panel) { return panel.y() + TOP + TAB_H + 4; }

    private static int bodyHeight(Rect panel) {
        return panel.y() + panel.h() - SLOT_ROW - 4 - bodyTop(panel);
    }

    public static int detailsWidth(Rect panel) { return Math.max(110, Math.min(150, panel.w() * 36 / 100)); }

    public static Rect detailsRect(Rect panel) {
        int dw = detailsWidth(panel);
        return new Rect(panel.x() + panel.w() - 4 - dw, bodyTop(panel), dw, bodyHeight(panel));
    }

    public static Rect listRect(Rect panel) {
        int dw = detailsWidth(panel);
        return new Rect(panel.x() + 4, bodyTop(panel), panel.w() - 8 - dw - 4, bodyHeight(panel));
    }

    public static Rect slotRect(Rect panel, int i) {
        return new Rect(panel.x() + 8 + i * (SLOT + SLOT_GAP), panel.y() + panel.h() - SLOT_ROW + 2, SLOT, SLOT);
    }

    /** The slot under the point, or -1. */
    public static int slotAt(Rect panel, double mx, double my) {
        for (int i = 0; i < SLOTS; i++) if (contains(slotRect(panel, i), mx, my)) return i;
        return -1;
    }

    /** The tab under the point among {@code tabs}, or -1. */
    public static int tabAt(Rect panel, int tabs, double mx, double my) {
        for (int i = 0; i < tabs; i++) if (contains(tabRect(panel, i), mx, my)) return i;
        return -1;
    }

    public static boolean contains(Rect r, double x, double y) {
        return x >= r.x() && x < r.x() + r.w() && y >= r.y() && y < r.y() + r.h();
    }

    /** True once the pointer moved more than the drag threshold (euclidean) from where it went down. */
    public static boolean isDrag(double downX, double downY, double x, double y) {
        double dx = x - downX, dy = y - downY;
        return dx * dx + dy * dy > (double) DRAG_THRESHOLD * DRAG_THRESHOLD;
    }

    /**
     * Flows groups of cards (a header, then the cards in columns). Empty groups are skipped.
     * {@code groupCounts[g]} is the number of cards of group g (in display order).
     */
    public static Flow flow(int listW, int[] groupCounts) {
        int avail = Math.max(1, listW - SCROLLBAR_W - 1);
        int cols = Math.max(1, (avail + CARD_GAP) / (CARD_MIN_W + CARD_GAP));
        int cardW = (avail - (cols - 1) * CARD_GAP) / cols;
        List<Header> headers = new ArrayList<>();
        List<Cell> cells = new ArrayList<>();
        int y = 0;
        for (int g = 0; g < groupCounts.length; g++) {
            int n = groupCounts[g];
            if (n <= 0) continue;
            headers.add(new Header(g, y));
            y += HEADER_H;
            for (int i = 0; i < n; i++) {
                int col = i % cols, row = i / cols;
                cells.add(new Cell(g, i, col * (cardW + CARD_GAP), y + row * (CARD_H + CARD_GAP), cardW, CARD_H));
            }
            int rows = (n + cols - 1) / cols;
            y += rows * (CARD_H + CARD_GAP);
        }
        return new Flow(headers, cells, y, cols, cardW);
    }

    public static int maxScroll(int contentHeight, int viewHeight) { return Math.max(0, contentHeight - viewHeight); }

    public static int clampScroll(int scroll, int contentHeight, int viewHeight) {
        return Math.max(0, Math.min(scroll, maxScroll(contentHeight, viewHeight)));
    }

    /** Index into {@code flow.cells()} of the card under the point (screen coords), or -1. */
    public static int cellAt(Flow flow, Rect list, int scroll, double mx, double my) {
        if (!contains(list, mx, my)) return -1;
        double rx = mx - list.x(), ry = my - list.y() + scroll;
        for (int i = 0; i < flow.cells().size(); i++) {
            Cell c = flow.cells().get(i);
            if (rx >= c.x() && rx < c.x() + c.w() && ry >= c.y() && ry < c.y() + c.h()) return i;
        }
        return -1;
    }

    /** Indices of the names containing {@code query} (case-insensitive substring); a blank query keeps all. */
    public static List<Integer> filter(List<String> names, String query) {
        List<Integer> out = new ArrayList<>();
        String q = query == null ? "" : query.strip().toLowerCase(Locale.ROOT);
        for (int i = 0; i < names.size(); i++) {
            if (q.isEmpty() || names.get(i).toLowerCase(Locale.ROOT).contains(q)) out.add(i);
        }
        return out;
    }
}
