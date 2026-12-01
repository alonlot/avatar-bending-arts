package com.avatarbending.core.air.temple;

import java.util.Arrays;

/**
 * Spec 5/7: impermanent sand painting. A 16x16 grid of dye ids (stored +1, 0 = bare stone),
 * painted with a 2x2 brush, fading a day after each grain was laid, and blown away whole by air.
 * Pure.
 */
public final class SandPaintingGrid {
    public static final int SIZE = 16;
    public static final long FADE_TICKS = 24000L;

    private final byte[] colors = new byte[SIZE * SIZE];
    private final long[] paintedAt = new long[SIZE * SIZE];

    public boolean paint(int u, int v, int dyeId, long now) {
        if (u < 0 || v < 0 || u >= SIZE || v >= SIZE || dyeId < 0 || dyeId > 15) return false;
        boolean changed = false;
        for (int du = 0; du < 2; du++) {
            for (int dv = 0; dv < 2; dv++) {
                int cu = Math.min(SIZE - 1, u + du), cv = Math.min(SIZE - 1, v + dv);
                int i = cv * SIZE + cu;
                byte c = (byte) (dyeId + 1);
                if (colors[i] != c) changed = true;
                colors[i] = c;
                paintedAt[i] = now;
            }
        }
        return changed;
    }

    public int colorAt(int u, int v) {
        if (u < 0 || v < 0 || u >= SIZE || v >= SIZE) return -1;
        return colors[v * SIZE + u] - 1;
    }

    public boolean fade(long now) {
        boolean changed = false;
        for (int i = 0; i < colors.length; i++) {
            if (colors[i] != 0 && now - paintedAt[i] > FADE_TICKS) {
                colors[i] = 0;
                changed = true;
            }
        }
        return changed;
    }

    public boolean blowAway() {
        boolean any = paintedCells() > 0;
        Arrays.fill(colors, (byte) 0);
        return any;
    }

    public int paintedCells() {
        int n = 0;
        for (byte c : colors) if (c != 0) n++;
        return n;
    }

    public byte[] colors() { return colors.clone(); }
    public long[] paintedAt() { return paintedAt.clone(); }

    public void load(byte[] newColors, long[] newPaintedAt) {
        Arrays.fill(colors, (byte) 0);
        Arrays.fill(paintedAt, 0L);
        if (newColors == null || newPaintedAt == null) return;
        int n = Math.min(colors.length, Math.min(newColors.length, newPaintedAt.length));
        for (int i = 0; i < n; i++) {
            int c = newColors[i];
            colors[i] = (byte) ((c >= 0 && c <= 16) ? c : 0); // bounded: corrupt saves become bare stone
            paintedAt[i] = newPaintedAt[i];
        }
    }
}
