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
    /** Joint flash-freeze (show: Katara frozen with Azula in one block of ice): the target must be within this many blocks of the caster... */
    public static final double JOINT_REACH = 2.0;
    /** ...and the caster breaks out of her own ice after this long (1.5 s) while the target stays bound for {@link #ENCASE_BIND_TICKS}. */
    public static final int JOINT_CASTER_FREE_TICKS = 30;
    public static final int DOME_RADIUS = 2;
    public static final int LINE_LENGTH = 8;
    public static final float LINE_DAMAGE = 4f;
    public static final double LINE_THROW = 0.7;
    /** How far the bender can seal a dome or a prison around a target. */
    public static final double TARGET_RANGE = 16;

    /** The dome's cell shell is an ellipsoid of these radii (cell-centre space, from the feet block's floor)... */
    public static final double DOME_RH = 2.6, DOME_RV = 3.8;
    /** ...one cell thick: the inner ellipsoid is this much smaller. */
    public static final double DOME_WALL = 1.0;

    /**
     * The ice dome: a one-cell-thick ellipsoidal shell ({@link #DOME_RH} wide, {@link #DOME_RV} tall) standing on the
     * feet block's floor, so it reads round and closed overhead. Never the target's own cells.
     */
    public static List<Offset> dome() {
        List<Offset> out = new ArrayList<>();
        int r = DOME_RADIUS;
        for (int dy = 0; dy <= 4; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    double h = dx * dx + dz * dz, v = (dy + 0.5) * (dy + 0.5);
                    boolean outer = h / (DOME_RH * DOME_RH) + v / (DOME_RV * DOME_RV) <= 1.0;
                    boolean inner = h / ((DOME_RH - DOME_WALL) * (DOME_RH - DOME_WALL))
                            + v / ((DOME_RV - DOME_WALL) * (DOME_RV - DOME_WALL)) <= 1.0;
                    if (outer && !inner) out.add(new Offset(dx, dy, dz));
                }
            }
        }
        return Collections.unmodifiableList(out);
    }

    /**
     * The real ice of a full encasement: only the block under the prisoner's feet (a floor of ice it cannot dig
     * out of). The body is held by the arm binding and a crippling slow; its LOOK is the fitted ice shell
     * ({@code IceShellConstruct}), which stands for the whole binding.
     */
    public static List<Offset> encase(int height) {
        return List.of(new Offset(0, -1, 0));
    }

    /**
     * Fight-feel spec 2.2: a trap reads as a colour step, not a build. From contact to visible solid ice (and the
     * hold applied) takes {@link #FREEZE_MIN_TICKS} to {@link #FREEZE_MAX_TICKS} ticks, for every trap variant.
     */
    public static final int FREEZE_MIN_TICKS = 2;
    public static final int FREEZE_MAX_TICKS = 4;
    /** Ticks from contact to the hold (slow, arm binding, shackles) being applied: the same tick (the spec allows up to {@link #FREEZE_MAX_TICKS}). */
    public static final int HOLD_APPLY_TICKS = 0;

    /** The dome waits this long wrapped in water (rising and closing over the target) before it freezes. */
    public static final int DOME_WATER_TICKS = 1;
    /** Ice climbs one layer every this many ticks (four layers: the last lands at water + 3 layers = {@link #domeClosedTicks}). */
    public static final int DOME_LAYER_TICKS = 1;
    public static final int ENCASE_LAYER_TICKS = 1;
    /** The rendered ice shell climbs the dome this many ticks (it leads the block layers, which follow it). */
    public static final int DOME_RISE_TICKS = 3;
    /** The rendered ice shell climbs the prisoner's body from feet to head in this many ticks. */
    public static final int ENCASE_RISE_TICKS = 3;
    /** The encasement's floor block lands as the shell tops the head. */
    public static final int ENCASE_BLOCK_START_TICKS = 3;
    /** The creeping-ice lock ring of shards grows in over this many ticks, the last shard starting by {@link #RING_STAGGER_TICKS}. */
    public static final int RING_GROW_TICKS = 2;
    public static final double RING_STAGGER_TICKS = 1.5;

    /** Ticks from contact until the dome is whole, real ice. */
    public static int domeClosedTicks() {
        return layerDelay(DOME_WATER_TICKS, layers(dome()).size() - 1, DOME_LAYER_TICKS);
    }

    /** Ticks from contact until the encasement shell is solid ice and its floor block is down. */
    public static int encaseSolidTicks() {
        return Math.max(ENCASE_RISE_TICKS, ENCASE_BLOCK_START_TICKS);
    }

    /** Ticks from contact until the lock ring of shards stands fully grown (the last shard staggers in, then grows). */
    public static int ringSolidTicks() {
        return (int) Math.ceil(RING_STAGGER_TICKS + RING_GROW_TICKS);
    }

    /** Whether {@code ticks} reads as a fast freeze (2-4 ticks from contact). */
    public static boolean readsAsFastFreeze(int ticks) {
        return ticks >= FREEZE_MIN_TICKS && ticks <= FREEZE_MAX_TICKS;
    }

    /** Stagger (ticks) of the {@code i}-th of {@code n} shards of the lock ring: they snap up round the target in one sweep. */
    public static double ringStagger(int i, int n) {
        return n <= 1 ? 0 : RING_STAGGER_TICKS * Math.max(0, Math.min(i, n - 1)) / (n - 1);
    }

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

    /**
     * Whether an encasement also freezes the caster: she stands in water (or on a water source) and the target is within
     * {@link #JOINT_REACH} blocks. Otherwise it is the normal single encasement.
     */
    public static boolean isJoint(boolean casterInWater, double distanceToTarget) {
        return casterInWater && distanceToTarget >= 0 && distanceToTarget <= JOINT_REACH;
    }
}
