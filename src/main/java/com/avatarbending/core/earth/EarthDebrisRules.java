package com.avatarbending.core.earth;

import java.util.HashMap;
import java.util.Map;

/**
 * Earth debris and dust rules of the clean-VFX spec (fight feel 1.7 and 2.3): a head-size rock breaks into 6-10 bold
 * chunks, a boulder or bigger rock into 3-4 slabs, and the dust is a few big flat two-tone puffs (3-8, a puff is a
 * light body with a darker rim) that live 10-55 ticks. Pure; {@code EarthLook} and {@code EarthParticles} send
 * what these numbers say.
 */
public final class EarthDebrisRules {
    public static final int CHUNKS_MIN = 6;
    public static final int CHUNKS_MAX = 10;
    public static final int SLABS_MIN = 3;
    public static final int SLABS_MAX = 4;
    public static final int PUFFS_MIN = 3;
    public static final int PUFFS_MAX = 8;
    public static final int PUFF_LIFE_MIN = 10;
    public static final int PUFF_LIFE_MAX = 55;
    /** Puffs of a hit on a creature are small and short so the struck body stays visible through its reaction. */
    public static final float CREATURE_PUFF_SCALE = 1.4f;
    public static final int CREATURE_PUFF_LIFE = 20;
    /** Mass (blocks-worth) from which a rock counts as a boulder and breaks into slabs. */
    public static final float SLAB_MASS = 0.9f;
    /** Chunks are gone by this many ticks (the sprite adds up to a third on top of its base life). */
    public static final int CHUNK_LIFE = 14;
    public static final int SLAB_LIFE = 16;
    /** Largest base life of a puff: the sprite adds up to a third, which keeps it inside {@link #PUFF_LIFE_MAX}. */
    public static final int PUFF_BASE_LIFE_MAX = 41;
    /** One burst (the cells of {@link #CELL} blocks, the window of {@link #WINDOW} ticks) sends at most this much. */
    public static final int BURST_CHUNKS = CHUNKS_MAX;
    public static final int BURST_PUFFS = PUFFS_MAX;
    public static final int WINDOW = 4;
    public static final int CELL = 4;

    private EarthDebrisRules() {}

    /** True when a rock of {@code mass} breaks into slabs rather than chunks. */
    public static boolean slabs(float mass) {
        return finite(mass) >= SLAB_MASS;
    }

    /** Pieces a rock of {@code mass} breaks into: 6-10 chunks under {@link #SLAB_MASS}, else 3 slabs (4 from a double block up). */
    public static int pieces(float mass) {
        float m = Math.max(0f, finite(mass));
        if (m >= SLAB_MASS) return m >= 2f ? SLABS_MAX : SLABS_MIN;
        return CHUNKS_MIN + Math.round((CHUNKS_MAX - CHUNKS_MIN) * (m / SLAB_MASS));
    }

    /** Sprite scale of one piece (EarthLook draws it 1.5x): slabs are big plates, chunks about a fist. */
    public static float pieceScale(float mass) {
        return slabs(mass) ? 5.5f : 2.4f + 0.8f * Math.min(1f, Math.max(0f, finite(mass)) / SLAB_MASS);
    }

    /** Ticks a piece lives. */
    public static int pieceLife(float mass) {
        return slabs(mass) ? SLAB_LIFE : CHUNK_LIFE;
    }

    /** Puffs (light body + rim pairs) of a break of {@code mass}: 3 for a small rock up to 8 for a big one. */
    public static int puffs(float mass) {
        return clamp(PUFFS_MIN + Math.round(2.5f * Math.max(0f, finite(mass))), PUFFS_MIN, PUFFS_MAX);
    }

    /** Sprite scale of a break's puffs: big and flat. */
    public static float puffScale(float mass) {
        return 2.2f + 1.0f * Math.min(2f, Math.max(0f, finite(mass)));
    }

    /** Base life of a break's puffs, ticks: 16 for a small rock, 32 for a big one (21-43 with the sprite's extra third). */
    public static int puffLife(float mass) {
        return capLife(16 + Math.round(8f * Math.min(2f, Math.max(0f, finite(mass)))));
    }

    /** {@code wanted} clamped so the puff (with the sprite's extra third) lives 10-55 ticks. */
    public static int capLife(int wanted) {
        return clamp(wanted, PUFF_LIFE_MIN, PUFF_BASE_LIFE_MAX);
    }

    /** Puffs for a call that used to send {@code legacyCount} small dust particles: one pair per 5, 1 to 4. */
    public static int puffsFromLegacy(int legacyCount) {
        return clamp(Math.round(Math.max(0, legacyCount) / 5f), 1, 4);
    }

    /** Chunks for a call that used to send {@code legacyCount} crumbs: one per 4, 1 to 6. */
    public static int chunksFromLegacy(int legacyCount) {
        return clamp(Math.round(Math.max(0, legacyCount) / 4f), 1, 6);
    }

    /** Chunks of a tear-out of {@code power} 0..1 (rock leaving the ground): 6 to 8. */
    public static int tearOutChunks(float power) {
        return CHUNKS_MIN + Math.round(2f * Math.min(1f, Math.max(0f, finite(power))));
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static float finite(float v) {
        return Float.isFinite(v) ? v : 0f;
    }

    /** What a burst may still send. */
    public enum Kind { CHUNK, PUFF }

    /**
     * Keeps every burst inside the rules however many calls make it up: all chunk and puff calls near one
     * cell ({@link #CELL} blocks) within {@link #WINDOW} ticks of the first share {@link #BURST_CHUNKS} chunks and
     * {@link #BURST_PUFFS} puffs. Not thread safe: the server thread only.
     */
    public static final class Budget {
        private static final class Entry {
            long start = Long.MIN_VALUE / 2;
            int chunks;
            int puffs;
        }

        private final Map<Long, Entry> entries = new HashMap<>();

        /** How many of {@code want} pieces of {@code kind} may be sent at ({@code x}, {@code y}, {@code z}) at game tick {@code tick}. */
        public int take(int dim, double x, double y, double z, long tick, Kind kind, int want) {
            if (want <= 0) return 0;
            if (entries.size() > 512) entries.values().removeIf(e -> tick - e.start >= WINDOW);
            long key = cell(dim, x, y, z);
            Entry e = entries.computeIfAbsent(key, k -> new Entry());
            if (tick - e.start >= WINDOW || tick < e.start) {
                e.start = tick;
                e.chunks = 0;
                e.puffs = 0;
            }
            int cap = kind == Kind.CHUNK ? BURST_CHUNKS : BURST_PUFFS;
            int used = kind == Kind.CHUNK ? e.chunks : e.puffs;
            int give = Math.max(0, Math.min(want, cap - used));
            if (kind == Kind.CHUNK) e.chunks += give; else e.puffs += give;
            return give;
        }

        private static long cell(int dim, double x, double y, double z) {
            long cx = (long) Math.floor(x / CELL), cy = (long) Math.floor(y / CELL), cz = (long) Math.floor(z / CELL);
            return (((cx * 31 + cy) * 31 + cz) * 31) + dim;
        }
    }
}
