package com.avatarbending.world.earth;

import com.avatarbending.core.earth.EarthArmorRule;
import com.avatarbending.core.earth.EarthGrip;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.core.earth.TunnelTrace;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Earth tunneling (earth spec #15 R): swim through the ground. Each tick the cells the bender's
 * body is about to enter along the heading are dug through the earth session - a permanent,
 * journalled tunnel (spec 2.1: "an earthbender who cannot dig a tunnel that stays dug is not an
 * earthbender") - while the bender drifts forward with gravity held.
 *
 * <p>Ruling (how the swim goes, Plan 3B Task 19): a cast made standing on open ground first DIVES
 * into the floor ({@link EarthArmorRule#DIVE_TICKS} ticks, 55 degrees down) and then follows the
 * look; the bender is never carried through open air - when nothing solid lies ahead they have
 * come up: they pop out with a burst and the status ends. Running into something that refuses to
 * be dug (obsidian, metal, a claim veto) makes them turn up and climb out once; refused again, the
 * status ends where they are. Sneak ends it on the spot. At most {@code earth_armor_earth_tunneling}
 * blocks per cast (default 96). "Out of sight" is literal - the bender is inside the earth - so no
 * invisibility effect is added. Cost if wrong: a stealth effect, or a different surfacing rule.
 */
public final class EarthTunnelingBehaviour implements StatusBehaviour {
    public static final String ABILITY_ID = "avatarbending:earth_armor_earth_tunneling";

    private static final class State {
        int dug;
        int diveLeft;
        boolean climbing;
        boolean underground;
        Vec3 mouth;
        BlockState mouthState;
        int ticks;
        double surfaceY;
        /** Cells this cast dug: air we made ourselves is not "open sky ahead". */
        final Set<BlockPos> dugCells = new HashSet<>();
        /** The surface track above the swim ({x, y, z}), for the visible ground ripple. */
        final List<double[]> trace = new ArrayList<>();
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    /** True when the bender can start: solid earth lies in the way of the first stroke. */
    public static boolean hasEarthToSwim(ServerPlayer player) {
        boolean dive = diveWanted(player);
        Vec3 dir = heading(player, dive, false);
        return !solidCells(player, dir).isEmpty();
    }

    /** Blocks dug so far in the current cast (tests). */
    public static int dug(ServerPlayer player) {
        State s = STATES.get(player.getUUID());
        return s == null ? 0 : s.dug;
    }

    /**
     * A cast from the ground dives into it, unless the bender faces a wall (something solid at head height
     * straight ahead): that is burrowed into level. A low lump or step at the feet does not stop the dive.
     */
    private static boolean diveWanted(ServerPlayer player) {
        if (!player.onGround()) return false;
        Vec3 look = player.getLookAngle();
        BlockPos ahead = BlockPos.containing(player.getX() + look.x * 0.9, player.getY() + 1.5, player.getZ() + look.z * 0.9);
        BlockState s = player.level().getBlockState(ahead);
        return s.isAir() || s.getCollisionShape(player.level(), ahead).isEmpty();
    }

    private static Vec3 heading(ServerPlayer player, boolean diving, boolean climbing) {
        Vec3 look = player.getLookAngle();
        double[] h = EarthArmorRule.heading(look.x, look.y, look.z, diving, climbing);
        return new Vec3(h[0], h[1], h[2]);
    }

    /** Solid cells the body will occupy over the next stretch of the swim along {@code dir}. */
    private static Set<BlockPos> solidCells(ServerPlayer player, Vec3 dir) {
        ServerLevel level = player.serverLevel();
        Set<BlockPos> cells = new LinkedHashSet<>();
        AABB body = player.getBoundingBox().deflate(0.1, 0.1, 0.1);
        // Three strides ahead: the dive digs ahead-and-down, so the level swim that follows must look past the
        // cells the dive already took or the swim would end (and pop out) the tick the dive does.
        for (double reach : new double[]{0.45, 0.9, 1.35}) {
            AABB swept = body.move(dir.scale(reach));
            for (BlockPos c : BlockPos.betweenClosed(BlockPos.containing(swept.minX, swept.minY, swept.minZ),
                    BlockPos.containing(swept.maxX, swept.maxY, swept.maxZ))) {
                BlockState state = level.getBlockState(c);
                if (state.isAir() || state.getCollisionShape(level, c).isEmpty()) continue;
                cells.add(c.immutable());
            }
        }
        return cells;
    }

    /** True when the stretch ahead holds air that was not dug by this swim: the bender has reached open air. */
    private static boolean openAirAhead(ServerPlayer player, Vec3 dir, State s) {
        ServerLevel level = player.serverLevel();
        AABB body = player.getBoundingBox().deflate(0.1, 0.1, 0.1);
        for (double reach : new double[]{0.45, 0.9, 1.35}) {
            AABB swept = body.move(dir.scale(reach));
            for (BlockPos c : BlockPos.betweenClosed(BlockPos.containing(swept.minX, swept.minY, swept.minZ),
                    BlockPos.containing(swept.maxX, swept.maxY, swept.maxZ))) {
                BlockState state = level.getBlockState(c);
                boolean empty = state.isAir() || state.getCollisionShape(level, c).isEmpty();
                if (empty && !s.dugCells.contains(c)) return true;
            }
        }
        return false;
    }

    @Override
    public void start(ServerPlayer player, float magnitude) {
        State s = new State();
        s.diveLeft = diveWanted(player) ? EarthArmorRule.DIVE_TICKS : 0;
        s.mouth = player.position();
        s.surfaceY = player.getY();
        BlockPos under = BlockPos.containing(player.getX(), player.getY() - 0.2, player.getZ());
        s.mouthState = player.level().getBlockState(under);
        STATES.put(player.getUUID(), s);
        EarthGravity.hold(player, EarthGrip.NONE);
        if (s.diveLeft > 0) EarthArmorVfx.diveIn(player.serverLevel(), player.position(), s.mouthState);
    }

    @Override
    public void tick(ServerPlayer player, float magnitude) {
        State s = STATES.get(player.getUUID());
        if (s == null) return;
        if (player.isShiftKeyDown()) {
            EarthStatuses.clear(player, EarthStatus.EARTH_TUNNELING);
            return;
        }
        ServerLevel level = player.serverLevel();
        int cap = EarthConfig.capFor("earth_armor_earth_tunneling", EarthArmorRule.DEFAULT_DIG_CAP);
        s.ticks++;
        // The dive ends once the whole body is under the surface it started on, not after a fixed time.
        if (s.diveLeft > 0 && player.getY() <= s.surfaceY - EarthArmorRule.DIVE_DEPTH) s.diveLeft = 0;
        boolean diving = s.diveLeft > 0;
        Vec3 dir = heading(player, diving, s.climbing);
        Set<BlockPos> cells = solidCells(player, dir);
        boolean blocked = false;
        for (int attempt = 0; attempt < 2; attempt++) {
            blocked = false;
            try (EarthEditSession session = EarthWorldEdit.begin(level, player, ABILITY_ID, 12)) {
                for (BlockPos cell : cells) {
                    BlockState state = level.getBlockState(cell);
                    if (s.dug >= cap) { blocked = true; break; }
                    EarthEditSession.Outcome o = session.remove(cell, Direction.UP);
                    if (o == EarthEditSession.Outcome.EDITED) {
                        s.dug++;
                        s.dugCells.add(cell.immutable());
                        s.underground = true;
                        EarthArmorVfx.dug(level, cell, state);
                    } else {
                        blocked = true;
                    }
                }
            }
            if (!blocked || s.climbing || s.dug >= cap) break;
            // Something refuses to be dug: turn up and climb out, once.
            s.climbing = true;
            s.diveLeft = 0;
            diving = false;
            dir = heading(player, false, true);
            cells = solidCells(player, dir);
        }
        if (blocked) {
            EarthStatuses.clear(player, EarthStatus.EARTH_TUNNELING);
            return;
        }
        if (cells.isEmpty() && !diving && openAirAhead(player, dir, s)) {
            // Nothing solid ahead: the bender has come up (or never had earth to swim in). While the
            // opening dive is still going the body is simply on its way down to the next layer.
            if (s.underground) emerge(player, s, dir);
            EarthStatuses.clear(player, EarthStatus.EARTH_TUNNELING);
            return;
        }
        if (s.diveLeft > 0) s.diveLeft--;
        EarthGravity.hold(player, EarthGrip.NONE);
        player.setDeltaMovement(dir.scale(EarthArmorRule.DRIFT));
        player.hurtMarked = true;
        wake(level, player, s);
        if (s.ticks % 8 == 1) {
            EarthSoundCues.play(level, player.position(), EarthArmorVfx.FAMILY, "loop", 0.6f, 0.8f);
        }
    }

    private static void wake(ServerLevel level, ServerPlayer player, State s) {
        BlockPos top = new BlockPos(player.getBlockX(),
                level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, player.getBlockX(), player.getBlockZ()) - 1,
                player.getBlockZ());
        double depth = top.getY() + 1 - player.getY();
        BlockState surface = level.getBlockState(top);
        EarthArmorVfx.wake(level, player.position(), s.mouth, s.mouthState, top, surface, depth, s.ticks);
        if (depth > 0 && depth <= 6 && !surface.isAir()) {
            TunnelTrace.record(s.trace, new double[]{player.getX(), top.getY() + 1.0, player.getZ()});
            EarthArmorVfx.surfaceTrace(level, TunnelTrace.ripple(s.trace, TunnelTrace.SPACING, TunnelTrace.MAX_POINTS), surface);
        }
    }

    private static void emerge(ServerPlayer player, State s, Vec3 dir) {
        ServerLevel level = player.serverLevel();
        BlockPos under = BlockPos.containing(player.getX(), player.getY() - 0.3, player.getZ());
        BlockState ground = level.getBlockState(under);
        if (ground.isAir()) ground = s.mouthState;
        EarthArmorVfx.emerge(level, player.position(), ground);
        EarthSoundCues.play(level, player.position(), EarthArmorVfx.FAMILY, "impact", 0.9f, 0.9f);
        // The bender bursts out ONTO the ground beside the hole they dug, never back into their own tunnel.
        Vec3 spot = surfaceAhead(level, player.position(), dir);
        if (spot != null) {
            player.teleportTo(level, spot.x, spot.y, spot.z, player.getYRot(), player.getXRot());
        }
        player.setDeltaMovement(dir.x * 0.1, 0.45, dir.z * 0.1);
        player.hurtMarked = true;
        player.resetFallDistance();
    }

    /**
     * Where the bender stands once out: the top of the ground a little ahead of the shaft they came up
     * (1.5 to 3 blocks along the heading), the first column whose top is solid, with room for the body above.
     */
    static Vec3 surfaceAhead(ServerLevel level, Vec3 from, Vec3 dir) {
        double len = Math.sqrt(dir.x * dir.x + dir.z * dir.z);
        double hx = len > 1.0E-6 ? dir.x / len : 0.0, hz = len > 1.0E-6 ? dir.z / len : 0.0;
        for (double reach : new double[]{1.5, 2.0, 2.5, 3.0, 0.0}) {
            double x = from.x + hx * reach, z = from.z + hz * reach;
            int top = (int) Math.floor(from.y) + 4;
            for (int y = top; y >= (int) Math.floor(from.y) - 1; y--) {
                BlockPos below = new BlockPos((int) Math.floor(x), y - 1, (int) Math.floor(z));
                BlockPos feet = below.above();
                BlockState b = level.getBlockState(below);
                boolean solid = !b.isAir() && !b.getCollisionShape(level, below).isEmpty();
                if (!solid) continue;
                boolean room = level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                        && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty();
                if (room) return new Vec3(x, y, z);
                break; // the top of this column is blocked: try the next reach
            }
        }
        return null;
    }

    @Override
    public void end(ServerPlayer player) {
        STATES.remove(player.getUUID());
        EarthGravity.release(player);
    }
}
