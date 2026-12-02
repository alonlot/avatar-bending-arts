package com.avatarbending.core.water;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The shapes and numbers of #8 Ice Prison (Katara's dome on Zuko at the Spirit Oasis; Katara pinning
 * Azula in the Comet-Enhanced Agni Kai; Unalaq's ice line). Offsets are relative to the target's
 * feet block ({@code dx, dy, dz}). Pure: no Minecraft types, JUnit-tested.
 */
public final class IcePrisonRules {
    private IcePrisonRules() {}

    public record Offset(int dx, int dy, int dz) {}

    /** Creeping ice races along the ground this many blocks per tick... */
    public static final double CREEP_SPEED = 0.8;
    /** ...at most this far. */
    public static final double CREEP_RANGE = 16;
    /** Locked feet: this long, and the ice shackles melt soon after. */
    public static final int LOCK_TICKS = 60;
    public static final int SHACKLE_ICE_TICKS = 100;
    /** Full encasement binds the arms this long (spec 2.1: a bound bender loses arm bending). */
    public static final int ENCASE_BIND_TICKS = 160;
    public static final int DOME_RADIUS = 2;
    public static final int LINE_LENGTH = 8;
    public static final float LINE_DAMAGE = 4f;
    public static final double LINE_THROW = 0.7;
    /** How far the bender can seal a dome or a prison around a target. */
    public static final double TARGET_RANGE = 16;

    /**
     * The ice dome: a ring {@link #DOME_RADIUS} out, three blocks high, its top corners cut so it
     * reads round, roofed by a 3x3 cap at height 3. Never the target's own cells.
     */
    public static List<Offset> dome() {
        List<Offset> out = new ArrayList<>();
        int r = DOME_RADIUS;
        for (int dy = 0; dy <= 2; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    if (dy == 2 && Math.abs(dx) == r && Math.abs(dz) == r) continue; // rounded shoulders
                    out.add(new Offset(dx, dy, dz));
                }
            }
        }
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) out.add(new Offset(dx, 3, dz));
        return Collections.unmodifiableList(out);
    }

    /**
     * Full encasement of a creature {@code height} blocks tall: the four sides of every body block,
     * the block over its head, and the block under its feet (a floor of ice it cannot dig out of).
     */
    public static List<Offset> encase(int height) {
        int h = Math.max(1, Math.min(3, height));
        List<Offset> out = new ArrayList<>();
        for (int dy = 0; dy < h; dy++) {
            out.add(new Offset(1, dy, 0));
            out.add(new Offset(-1, dy, 0));
            out.add(new Offset(0, dy, 1));
            out.add(new Offset(0, dy, -1));
        }
        out.add(new Offset(0, h, 0));
        out.add(new Offset(0, -1, 0));
        return Collections.unmodifiableList(out);
    }

    /** The dome waits this long wrapped in water before it freezes. */
    public static final int DOME_WATER_TICKS = 10;
    /** Ice climbs one layer every this many ticks (the dome closes about 0.4 s after it starts; the encasement in 0.3 s). */
    public static final int DOME_LAYER_TICKS = 2;
    public static final int ENCASE_LAYER_TICKS = 2;

    /**
     * The shape split into horizontal layers, lowest first (a layer is every offset with the same {@code dy}), so
     * ice can be placed bottom-up: the freeze climbs the body (or the dome wall) instead of appearing all at once.
     */
    public static List<List<Offset>> layers(List<Offset> shape) {
        java.util.TreeMap<Integer, List<Offset>> byHeight = new java.util.TreeMap<>();
        for (Offset o : shape) byHeight.computeIfAbsent(o.dy(), k -> new ArrayList<>()).add(o);
        List<List<Offset>> out = new ArrayList<>(byHeight.size());
        for (List<Offset> layer : byHeight.values()) out.add(Collections.unmodifiableList(layer));
        return Collections.unmodifiableList(out);
    }

    /** Ticks from the start of a freeze until layer {@code index} is placed. */
    public static int layerDelay(int startTicks, int index, int ticksPerLayer) {
        return Math.max(0, startTicks) + Math.max(0, index) * Math.max(1, ticksPerLayer);
    }

    /** The ice shackles of creeping ice: the four sides of the feet block. */
    public static List<Offset> shackles() {
        return List.of(new Offset(1, 0, 0), new Offset(-1, 0, 0), new Offset(0, 0, 1), new Offset(0, 0, -1));
    }

    /** Height of the {@code i}-th column of the ice line: they twist up 2, 3, 2, 3... */
    public static int lineHeight(int i) { return (i & 1) == 0 ? 2 : 3; }

    /** The ice line rises one column per this many ticks, racing away from the bender. */
    public static final int LINE_TICKS_PER_COLUMN = 2;
}
