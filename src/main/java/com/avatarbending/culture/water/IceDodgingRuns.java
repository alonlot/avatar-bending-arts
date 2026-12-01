package com.avatarbending.culture.water;

import com.avatarbending.block.water.IceDodgingMarkerBlock;
import com.avatarbending.core.water.IceDodgingScoring;
import com.avatarbending.core.water.WaterProfile;
import com.avatarbending.core.water.WaterProfiles;
import com.avatarbending.item.water.GearSounds;
import com.avatarbending.item.water.WaterSkinItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Tracks ice-dodging runs (water spec 6). Server side, in memory: a server restart abandons a
 * run in progress, like stepping out of the boat. {@link #observe} is called every tick for
 * every player in a boat or with a run open.
 */
public final class IceDodgingRuns {
    public static final int SCAN_RADIUS = 2;
    public static final long TIMEOUT_TICKS = 6000;

    public enum Outcome { NONE, STARTED, FINISHED, CANCELLED }

    private static final class Run {
        final BlockPos start;
        final long startTick;
        float damage;
        int collisions;
        boolean wasColliding;

        Run(BlockPos start, long startTick) {
            this.start = start;
            this.startTick = startTick;
        }
    }

    private static final Map<UUID, Run> RUNS = new HashMap<>();

    private IceDodgingRuns() {}

    public static boolean isRunning(UUID player) {
        return RUNS.containsKey(player);
    }

    /** Collisions counted so far in the player's open run, or -1 without one. */
    public static int collisions(UUID player) {
        Run run = RUNS.get(player);
        return run == null ? -1 : run.collisions;
    }

    public static void forget(UUID player) {
        RUNS.remove(player);
    }

    /** Drops every open run (server stop). */
    public static void clearAll() {
        RUNS.clear();
    }

    public static void recordDamage(ServerPlayer player, float amount) {
        Run run = RUNS.get(player.getUUID());
        if (run != null && amount > 0f) run.damage += amount;
    }

    public static Outcome observe(ServerPlayer player, Entity vehicle) {
        Level level = player.level();
        long now = level.getGameTime();
        Run run = RUNS.get(player.getUUID());

        if (!(vehicle instanceof Boat boat)) {
            if (run == null) return Outcome.NONE;
            RUNS.remove(player.getUUID());
            player.displayClientMessage(Component.translatable("message.avatarbending.ice_dodging.abandoned"), true);
            return Outcome.CANCELLED;
        }

        if (run == null) {
            BlockPos start = findMarker(level, boat.blockPosition(), IceDodgingMarkerBlock.Kind.START);
            if (start == null) return Outcome.NONE;
            RUNS.put(player.getUUID(), new Run(start, now));
            GearSounds.play(boat, GearSounds.ICE_DODGING_START);
            player.displayClientMessage(Component.translatable("message.avatarbending.ice_dodging.started"), true);
            return Outcome.STARTED;
        }

        if (now - run.startTick > TIMEOUT_TICKS) {
            RUNS.remove(player.getUUID());
            player.displayClientMessage(Component.translatable("message.avatarbending.ice_dodging.timeout"), true);
            return Outcome.CANCELLED;
        }
        boolean colliding = boat.horizontalCollision;
        if (colliding && !run.wasColliding) {
            run.collisions++;
            GearSounds.play(boat, GearSounds.ICE_DODGING_COLLISION);
        }
        run.wasColliding = colliding;

        BlockPos finish = findMarker(level, boat.blockPosition(), IceDodgingMarkerBlock.Kind.FINISH);
        if (finish == null) return Outcome.NONE;
        RUNS.remove(player.getUUID());
        complete(player, run, finish, now);
        return Outcome.FINISHED;
    }

    private static void complete(ServerPlayer player, Run run, BlockPos finish, long now) {
        long ticks = Math.max(1, now - run.startTick);
        long par = IceDodgingScoring.parTicks(Math.sqrt(run.start.distSqr(finish)));
        IceDodgingScoring.Mark mark = IceDodgingScoring.choose(ticks, par, run.damage, run.collisions);

        WaterProfile profile = WaterProfiles.get(player);
        boolean firstMark = profile.getIceDodgingMark() == null || profile.getIceDodgingMark().isEmpty();
        boolean firstSkin = !profile.isWaterSkinGranted();
        if (firstMark) profile.setIceDodgingMark(mark.id());
        if (firstSkin) profile.setWaterSkinGranted(true);
        WaterProfiles.save(player, profile);

        GearSounds.play(player, GearSounds.ICE_DODGING_FINISH);
        player.displayClientMessage(Component.translatable("message.avatarbending.ice_dodging.finished",
                String.format(Locale.ROOT, "%.1f", ticks / 20.0)), false);
        if (firstMark) {
            GearSounds.play(player, GearSounds.ICE_DODGING_MARK);
            player.displayClientMessage(Component.translatable("message.avatarbending.ice_dodging.mark",
                    Component.translatable("mark.avatarbending." + mark.id())), false);
            IceDodgingMarks.onGranted(player);
        }
        if (firstSkin) {
            ItemStack skin = WaterSkinItem.full();
            if (!player.getInventory().add(skin)) player.drop(skin, false);
            player.displayClientMessage(Component.translatable("message.avatarbending.ice_dodging.water_skin"), false);
        }
    }

    private static BlockPos findMarker(Level level, BlockPos center, IceDodgingMarkerBlock.Kind kind) {
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-SCAN_RADIUS, -2, -SCAN_RADIUS),
                center.offset(SCAN_RADIUS, 1, SCAN_RADIUS))) {
            if (level.getBlockState(p).getBlock() instanceof IceDodgingMarkerBlock marker && marker.kind() == kind) {
                return p.immutable();
            }
        }
        return null;
    }
}
