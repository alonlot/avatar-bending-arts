package com.avatarbending.core.water;

import com.avatarbending.core.water.WaterSourceRules.SourceKind;
import com.avatarbending.core.water.WaterSourceRules.SourceReport;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.EnumSet;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Reads the world around a player into a {@link SourceReport} — water spec 2.1 "Water source
 * proximity". Bounded (radius clamped to {@link #MAX_RADIUS}) and cheap: {@link #cached} rescans at
 * most once every {@link #RESCAN_INTERVAL_TICKS} game ticks per player (the 16 GB constraint, as
 * FireChiSampler's throttle) and whenever the player changes dimension or moves more than
 * {@link #RESCAN_MOVE_BLOCKS} blocks. Read-only: never edits a block, and never loads a chunk.
 */
public final class WaterSourceScanner {
    public static final int DEFAULT_RADIUS = 5;
    public static final int MAX_RADIUS = 8;
    public static final int RESCAN_INTERVAL_TICKS = 10;
    public static final int RESCAN_MOVE_BLOCKS = 2;
    public static final String WATER_SKIN_ID = "avatarbending:water_skin";

    private static final ResourceLocation WATER_SKIN = new ResourceLocation(WATER_SKIN_ID);
    private static final Map<UUID, Cached> CACHE = new ConcurrentHashMap<>();

    private record Cached(long gameTime, ResourceKey<Level> dimension, BlockPos pos, SourceReport report) {}

    private WaterSourceScanner() {}

    public static SourceReport scan(ServerPlayer player, int radius) {
        int r = Math.max(0, Math.min(MAX_RADIUS, radius));
        ServerLevel level = player.serverLevel();
        BlockPos center = player.blockPosition();
        double px = player.getX();
        double py = player.getY();
        double pz = player.getZ();

        EnumSet<SourceKind> kinds = EnumSet.noneOf(SourceKind.class);
        double nearestSq = Double.POSITIVE_INFINITY;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-r, -r, -r), center.offset(r, r, r))) {
            if (!level.isLoaded(pos)) continue; // never force-load a chunk from a throttled scan
            BlockState state = level.getBlockState(pos);
            SourceKind kind = classify(state, state.getFluidState());
            if (kind == null) continue;
            kinds.add(kind);
            if (WaterSourceRules.isBulkBlockKind(kind)) {
                double dx = pos.getX() + 0.5 - px;
                double dy = pos.getY() + 0.5 - py;
                double dz = pos.getZ() + 0.5 - pz;
                nearestSq = Math.min(nearestSq, dx * dx + dy * dy + dz * dz);
            }
        }
        if (precipitationAt(level, center.above()) != Biome.Precipitation.NONE) kinds.add(SourceKind.RAIN);
        if (hasWaterSkin(player)) kinds.add(SourceKind.WATER_SKIN);
        if (!level.dimensionType().ultraWarm()) kinds.add(SourceKind.CONDENSATION);
        return new SourceReport(kinds, Math.sqrt(nearestSq));
    }

    public static SourceReport cached(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        BlockPos here = player.blockPosition();
        Cached c = CACHE.get(player.getUUID());
        if (c != null && now >= c.gameTime() && now - c.gameTime() < RESCAN_INTERVAL_TICKS
                && c.dimension() == level.dimension()
                && c.pos().distSqr(here) <= (double) RESCAN_MOVE_BLOCKS * RESCAN_MOVE_BLOCKS) {
            return c.report();
        }
        SourceReport fresh = scan(player, DEFAULT_RADIUS);
        CACHE.put(player.getUUID(), new Cached(now, level.dimension(), here, fresh));
        return fresh;
    }

    public static void forget(UUID player) {
        if (player != null) CACHE.remove(player);
    }

    public static void forgetAll() {
        CACHE.clear();
    }

    /** NONE unless it is raining, the position sees the sky, and the biome precipitates there. */
    public static Biome.Precipitation precipitationAt(ServerLevel level, BlockPos pos) {
        if (!level.isRaining() || !level.canSeeSky(pos)) return Biome.Precipitation.NONE;
        return level.getBiome(pos).value().getPrecipitationAt(pos);
    }

    /** @return the source kind this block provides, or null. One kind per block, first match wins. */
    public static SourceKind classify(BlockState state, FluidState fluid) {
        if (fluid.is(FluidTags.WATER)) {
            return fluid.isSource() ? SourceKind.WATER_SOURCE : SourceKind.FLOWING_WATER;
        }
        if (state.is(BlockTags.ICE)) return SourceKind.ICE;
        if (state.is(Blocks.SNOW) || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.POWDER_SNOW)) {
            return SourceKind.SNOW;
        }
        if (state.is(Blocks.WATER_CAULDRON)) return SourceKind.CAULDRON;
        if (state.is(BlockTags.LEAVES) || state.is(BlockTags.CROPS) || state.is(Blocks.VINE)) {
            return SourceKind.PLANT;
        }
        return null;
    }

    private static boolean hasWaterSkin(ServerPlayer player) {
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty() && WATER_SKIN.equals(ForgeRegistries.ITEMS.getKey(stack.getItem()))) {
                return true;
            }
        }
        return false;
    }
}
