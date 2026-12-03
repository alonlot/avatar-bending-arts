package com.avatarbending.showcase;

import com.avatarbending.core.Element;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.WallBannerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.PalettedContainer;

/**
 * Per-element trailer sets (env {@code AVATARBENDING_SHOWCASE_TRAILER=1} and {@code AVATARBENDING_SHOWCASE_SET=element}):
 * the stage's base (floor and backdrop) and light depend on the take's element. Fire: dusk, dry ground, campfires.
 * Water: snow, ice, a sea strip with floating ice behind the dummies, snowfall. Earth: a canyon with layered walls, afternoon.
 * Air: a quartz and terracotta temple court, morning. Everything (except the air set's distant mountains) stays inside the box the arena clears each take; the
 * camera side (the caster's right, -X) is kept open or low; the per-profile staging places its blocks afterwards.
 */
final class TrailerSets {
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    /** The biome last applied to the stage's chunks (null = not touched this run). */
    private static Holder<Biome> original;
    private static boolean snowy;

    private TrailerSets() {}

    static boolean enabled(ShowcaseRoster.Take take) {
        return ShowcaseStage.trailer() && "element".equals(System.getenv("AVATARBENDING_SHOWCASE_SET"))
                && take != null && !take.profile().startsWith(NpcScenes.PREFIX) && take.element() != null;
    }

    // ---- light and weather ----------------------------------------------------------------------

    /** Time of day, weather and biome for the take's element; called where the recorder sets noon. */
    static void environment(ServerLevel level, ShowcaseRoster.Take take) {
        long time = switch (take.element()) {
            case FIRE -> 12000L;   // sunset: orange horizon (later times go grey-blue)
            case WATER -> 1000L;   // early morning
            case EARTH -> 7000L;   // afternoon
            default -> 1500L;      // air: morning
        };
        if (!"1".equals(System.getenv("AVATARBENDING_SHOWCASE_NIGHT"))) level.setDayTime(time);
        boolean snow = take.element() == Element.WATER;
        setBiome(level, snow);
        if (snow) { // snowfall: rain in a snowy biome, a light level so the frame stays readable
            level.setWeatherParameters(0, 1_000_000, true, false);
            level.setRainLevel(0.17f);
            ShowcaseStage.broadcastWeather(level, 0.17f);
        }
    }

    /** Back to the world's own biome (after the last take). */
    static void restore(ServerLevel level) {
        if (original != null && snowy) setBiome(level, false);
    }

    private static void setBiome(ServerLevel level, boolean snow) {
        if (original == null) {
            original = level.getBiome(new BlockPos(-ShowcaseStage.HALF - 48, ShowcaseStage.floorY(level), -ShowcaseStage.HALF - 48));
            snowy = false;
        }
        if (snow == snowy) return;
        Holder<Biome> biome = snow ? level.registryAccess().registryOrThrow(Registries.BIOME)
                .getHolderOrThrow(ResourceKey.create(Registries.BIOME, new ResourceLocation("minecraft", "snowy_plains"))) : original;
        int r = ShowcaseStage.HALF + ShowcaseStage.MARGIN;
        for (int cx = Math.floorDiv(-r, 16); cx <= Math.floorDiv(r, 16); cx++) {
            for (int cz = Math.floorDiv(-r, 16); cz <= Math.floorDiv(r, 16); cz++) {
                var chunk = level.getChunk(cx, cz);
                for (var section : chunk.getSections()) {
                    @SuppressWarnings("unchecked")
                    var biomes = (PalettedContainer<Holder<Biome>>) section.getBiomes();
                    for (int bx = 0; bx < 4; bx++) for (int by = 0; by < 4; by++) for (int bz = 0; bz < 4; bz++)
                        biomes.getAndSetUnchecked(bx, by, bz, biome);
                }
                chunk.setUnsaved(true);
                var packet = new net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket(chunk, level.getLightEngine(), null, null);
                for (var player : level.getChunkSource().chunkMap.getPlayers(new ChunkPos(cx, cz), false)) player.connection.send(packet);
            }
        }
        snowy = snow;
    }

    // ---- building -------------------------------------------------------------------------------

    private static int hash(int x, int z) {
        int h = x * 374761393 + z * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        return (h ^ (h >>> 16)) & 0x7fffffff;
    }

    private static void put(ServerLevel level, BlockPos.MutableBlockPos p, int x, int y, int z, Block b) {
        put(level, p, x, y, z, b.defaultBlockState());
    }

    private static void put(ServerLevel level, BlockPos.MutableBlockPos p, int x, int y, int z, BlockState s) {
        p.set(x, y, z);
        if (level.getBlockState(p) != s) level.setBlock(p, s, Block.UPDATE_CLIENTS);
    }

    /** Clears the arena box and lays the element's ground, walls and props. */
    static void build(ServerLevel level, int y0, Element element) {
        int r = ShowcaseStage.HALF + ShowcaseStage.MARGIN;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = -r; x < r; x++) {
            for (int z = -r; z < r; z++) {
                for (int y = y0 + 1; y <= y0 + ShowcaseStage.CLEAR_HEIGHT; y++) put(level, p, x, y, z, AIR);
                ground(level, p, x, z, y0, element);
            }
        }
        switch (element) {
            case FIRE -> fireProps(level, p, y0);
            case WATER -> waterProps(level, p, y0, r);
            case EARTH -> canyon(level, p, y0, r);
            default -> temple(level, p, y0, r);
        }
        mountains(level, p, y0, r, element == Element.AIR);
    }

    private static void ground(ServerLevel level, BlockPos.MutableBlockPos p, int x, int z, int y0, Element element) {
        int h = hash(x / 2, z / 2), g = hash(x, z);
        Block top, under = Blocks.DIRT;
        switch (element) {
            case FIRE -> {
                int m = h % 20;
                top = m < 7 ? Blocks.COARSE_DIRT : m < 12 ? Blocks.PODZOL : m < 15 ? Blocks.DIRT
                        : m < 17 ? Blocks.BASALT : m < 19 ? Blocks.BLACKSTONE : Blocks.COARSE_DIRT;
                if (g % 53 == 0) top = Blocks.MAGMA_BLOCK; // a few embers in the dirt, well apart
                if (Math.abs(x) < 8 && z > -12 && z < 10 && top == Blocks.MAGMA_BLOCK) top = Blocks.COARSE_DIRT;
            }
            case WATER -> {
                int m = h % 12;
                top = m < 7 ? Blocks.SNOW_BLOCK : m < 10 ? Blocks.PACKED_ICE : m < 11 ? Blocks.BLUE_ICE : Blocks.SNOW_BLOCK;
                under = Blocks.PACKED_ICE;
            }
            case EARTH -> {
                int m = h % 10;
                top = m < 4 ? Blocks.COARSE_DIRT : m < 7 ? Blocks.GRAVEL : m < 9 ? Blocks.DIRT : Blocks.PACKED_MUD;
                under = Blocks.STONE;
            }
            default -> {
                // Air Temple terrace: smooth sandstone / white terracotta in big slabs, orange and yellow trim lines.
                int patch = hash(Math.floorDiv(x, 6), Math.floorDiv(z, 6)) % 5;
                top = patch < 3 ? Blocks.SMOOTH_SANDSTONE : patch < 4 ? Blocks.WHITE_TERRACOTTA : Blocks.SMOOTH_QUARTZ;
                int mx = Math.floorMod(x, 18), mz = Math.floorMod(z, 18);
                if (mx == 0 || mz == 0) top = Blocks.ORANGE_TERRACOTTA;
                else if (mx == 1 || mz == 1) top = Blocks.YELLOW_TERRACOTTA;
                under = Blocks.QUARTZ_BLOCK;
            }
        }
        put(level, p, x, y0, z, top);
        put(level, p, x, y0 - 1, z, under);
    }

    /** True for cells in the action area (caster, dummies and their lane), which props must keep clear. */
    private static boolean action(int x, int z) {
        return x > -9 && x < 8 && z > -10 && z < 8;
    }

    // ---- fire ---------------------------------------------------------------------------------

    private static void fireProps(ServerLevel level, BlockPos.MutableBlockPos p, int y0) {
        int r = ShowcaseStage.HALF + ShowcaseStage.MARGIN;
        for (int x = -r + 1; x < r - 1; x++) {
            for (int z = -r + 1; z < r - 1; z++) {
                if (action(x, z)) continue;
                int h = hash(x, z) % 41;
                if (h == 0) put(level, p, x, y0 + 1, z, Blocks.DEAD_BUSH);
                else if (h == 1) put(level, p, x, y0 + 1, z, Blocks.FIRE.defaultBlockState().setValue(net.minecraft.world.level.block.FireBlock.AGE, 15)); // an ember patch
            }
        }
        int[][] camps = {{15, 4}, {-17, 12}, {19, 17}, {-5, 21}, {6, 22}};
        for (int i = 0; i < camps.length; i++) {
            int x = camps[i][0], z = camps[i][1];
            put(level, p, x, y0, z, Blocks.COARSE_DIRT);
            put(level, p, x, y0 + 1, z, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
            put(level, p, x + 1, y0 + 1, z, Blocks.DEAD_BUSH);
        }
        int[][] posts = {{11, 12}, {-12, 19}, {-20, 5}, {16, -2}};
        for (int[] c : posts) { // a lantern on a spruce-fence post
            put(level, p, c[0], y0 + 1, c[1], Blocks.SPRUCE_FENCE);
            put(level, p, c[0], y0 + 2, c[1], Blocks.SPRUCE_FENCE);
            put(level, p, c[0], y0 + 3, c[1], Blocks.LANTERN);
        }
        // dead trunks at the back
        for (int[] t : new int[][]{{-14, 23}, {2, 24}, {14, 22}, {22, 10}}) {
            int hgt = 4 + hash(t[0], t[1]) % 3;
            for (int y = 1; y <= hgt; y++) put(level, p, t[0], y0 + y, t[1], Blocks.SPRUCE_LOG);
            put(level, p, t[0] + 1, y0 + hgt - 1, t[1], Blocks.SPRUCE_WOOD);
            put(level, p, t[0], y0 + hgt + 1, t[1] - 1, Blocks.SPRUCE_WOOD);
        }
    }

    // ---- water --------------------------------------------------------------------------------

    private static void waterProps(ServerLevel level, BlockPos.MutableBlockPos p, int y0, int r) {
        BlockState water = Blocks.WATER.defaultBlockState();
        // A strip of sea behind the dummies (far side, z 11..19), with floating ice on it.
        for (int x = -r; x < r; x++) {
            for (int z = 11; z <= 19; z++) {
                int edge = (z == 11 || z == 19) ? 1 : 0;
                put(level, p, x, y0 - 1, z, Blocks.PACKED_ICE);
                put(level, p, x, y0, z, edge == 1 && hash(x, z) % 3 == 0 ? Blocks.BLUE_ICE.defaultBlockState() : water);
                int h = hash(x, z) % 23;
                if (edge == 0 && h < 2) put(level, p, x, y0, z, Blocks.PACKED_ICE); // floes: ice at the surface
                if (edge == 0 && h == 2) { put(level, p, x, y0, z, Blocks.BLUE_ICE); put(level, p, x, y0 + 1, z, Blocks.PACKED_ICE); }
            }
        }
        // Ice wall at the back and the left (away from the camera), spikes and pillars at the edges.
        for (int x = -r; x < r; x++) {
            for (int z = 20; z < r; z++) {
                int h = 3 + hash(x / 2, z) % 5;
                for (int y = 1; y <= h; y++) put(level, p, x, y0 + y, z, hash(x, y) % 5 == 0 ? Blocks.BLUE_ICE : Blocks.PACKED_ICE);
            }
        }
        for (int x = 15; x < r; x++) {
            for (int z = -r; z < 20; z++) {
                int h = 2 + hash(x, z / 2) % 5;
                for (int y = 1; y <= h; y++) put(level, p, x, y0 + y, z, hash(x + y, z) % 4 == 0 ? Blocks.BLUE_ICE : Blocks.PACKED_ICE);
            }
        }
        for (int[] s : new int[][]{{12, 20, 9}, {-9, 22, 11}, {9, 12, 7}, {-18, 9, 6}, {-19, -8, 5}, {14, -12, 8}, {-3, 23, 8}}) spike(level, p, s[0], s[1], y0, s[2]);
        // Snow layers on the open ground, clear of the action area and the pool.
        for (int x = -r + 1; x < r - 1; x++) {
            for (int z = -r + 1; z < 11; z++) {
                if (action(x, z) && !(x < -7)) continue;
                int h = hash(x, z * 3) % 7;
                if (h < 3) put(level, p, x, y0 + 1, z, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1 + h));
            }
        }
        // Low snow banks on the camera side (the caster's right, -X): never above 2 blocks.
        for (int x = -r; x < -16; x++) {
            for (int z = -r; z < r; z++) {
                int h = hash(x, z) % 4;
                for (int y = 1; y <= Math.min(2, h); y++) put(level, p, x, y0 + y, z, Blocks.SNOW_BLOCK);
            }
        }
    }

    private static void spike(ServerLevel level, BlockPos.MutableBlockPos p, int cx, int cz, int y0, int height) {
        for (int y = 1; y <= height; y++) {
            int rad = (height - y) * 2 / height; // 2 at the foot, 0 at the tip
            for (int dx = -rad; dx <= rad; dx++) for (int dz = -rad; dz <= rad; dz++) {
                if (Math.abs(dx) + Math.abs(dz) > rad + (y < 3 ? 1 : 0)) continue;
                put(level, p, cx + dx, y0 + y, cz + dz, y % 3 == 0 ? Blocks.BLUE_ICE : Blocks.PACKED_ICE);
            }
        }
    }

    // ---- earth --------------------------------------------------------------------------------

    private static final Block[] STRATA = {Blocks.STONE, Blocks.ANDESITE, Blocks.TERRACOTTA, Blocks.ORANGE_TERRACOTTA,
            Blocks.SANDSTONE, Blocks.TERRACOTTA, Blocks.RED_SANDSTONE, Blocks.ANDESITE, Blocks.YELLOW_TERRACOTTA, Blocks.STONE};

    private static void canyon(ServerLevel level, BlockPos.MutableBlockPos p, int y0, int r) {
        // Left wall (+X) from x = 13 and the far wall (+Z) from z = 19: 10 to 16 blocks, layered, stepped in plan.
        for (int x = -r; x < r; x++) {
            for (int z = -r; z < r; z++) {
                int dEdge = Math.max(x - 13, z - 19); // distance into a wall (x or z side)
                if (dEdge < 0) continue;
                int wob = hash(x / 2, z / 2) % 5;
                int h = Math.min(16, 10 + wob + Math.min(dEdge, 2));
                if (dEdge == 0) h = 6 + wob; // the foot of the wall steps up
                for (int y = 1; y <= h; y++) put(level, p, x, y0 + y, z, STRATA[(y + hash(0, z / 6) % 3) % STRATA.length]);
            }
        }
        // The camera side (-X): scattered low rocks only, never above 3 blocks and none within 15 blocks of the caster.
        for (int x = -r; x < -15; x++) {
            for (int z = -r; z < r; z++) {
                int h = hash(x, z) % 9;
                if (h > 3) continue;
                for (int y = 1; y <= h; y++) put(level, p, x, y0 + y, z, y % 2 == 0 ? Blocks.ANDESITE : Blocks.STONE);
            }
        }
        // Boulders and ledges on the canyon floor, off the action area; a ledge against the left wall.
        for (int[] b : new int[][]{{9, 13}, {-12, 15}, {11, 6}, {6, 17}, {-14, -4}}) {
            int hgt = 2 + hash(b[0], b[1]) % 3;
            for (int dx = 0; dx < 2; dx++) for (int dz = 0; dz < 2; dz++)
                for (int y = 1; y <= hgt - (dx + dz) / 2; y++) put(level, p, b[0] + dx, y0 + y, b[1] + dz, y == hgt ? Blocks.ANDESITE : Blocks.STONE);
        }
        for (int x = 10; x < 13; x++) for (int z = -r; z < 19; z++) {
            int h = hash(x, z / 3) % 3;
            for (int y = 1; y <= h; y++) put(level, p, x, y0 + y, z, y == h ? Blocks.COARSE_DIRT : Blocks.STONE);
        }
    }

    // ---- air ----------------------------------------------------------------------------------

    private static void temple(ServerLevel level, BlockPos.MutableBlockPos p, int y0, int r) {
        // A colonnade along the left (+X) and the back (+Z), the camera side (-X) left open, with a stepped terrace at the back.
        for (int z = -r + 2; z < r - 1; z += 5) {
            if (z < 19) column(level, p, 14, z, y0, 9);
        }
        for (int x = -r + 2; x < 15; x += 5) {
            column(level, p, x, 20, y0, 9);
        }
        for (int x = -r; x < r; x++) { // architrave between the columns on the back row
            for (int dy = 0; dy < 2; dy++) put(level, p, x, y0 + 10 + dy, 20, dy == 0 ? Blocks.SMOOTH_QUARTZ : Blocks.QUARTZ_SLAB);
        }
        for (int z = -r; z < 20; z++) {
            for (int dy = 0; dy < 2; dy++) put(level, p, 14, y0 + 10 + dy, z, dy == 0 ? Blocks.SMOOTH_QUARTZ : Blocks.QUARTZ_SLAB);
        }
        // Low balustrade round the open (camera) side, no higher than one block.
        for (int z = -r; z < 20; z += 1) if (z % 3 != 0) put(level, p, -r + 1, y0 + 1, z, Blocks.QUARTZ_SLAB);
        // Low stone-brick railing round the terrace edge (the mountains beyond hide the plain).
        for (int i = -r; i < r; i++) {
            if (i % 4 != 0) { put(level, p, i, y0 + 1, r - 1, Blocks.STONE_BRICK_WALL); put(level, p, r - 1, y0 + 1, i, Blocks.STONE_BRICK_WALL); }
        }
        // Orange and yellow banners on the colonnade, facing the court.
        for (int z = -r + 2; z < 19; z += 5) {
            Block b = (z / 5) % 2 == 0 ? Blocks.ORANGE_WALL_BANNER : Blocks.YELLOW_WALL_BANNER;
            put(level, p, 13, y0 + 6, z, b.defaultBlockState().setValue(WallBannerBlock.FACING, Direction.WEST));
        }
        for (int x = -r + 2; x < 14; x += 5) {
            Block b = (x / 5) % 2 == 0 ? Blocks.YELLOW_WALL_BANNER : Blocks.ORANGE_WALL_BANNER;
            put(level, p, x, y0 + 6, 19, b.defaultBlockState().setValue(WallBannerBlock.FACING, Direction.NORTH));
        }
    }

    private static void column(ServerLevel level, BlockPos.MutableBlockPos p, int x, int z, int y0, int h) {
        for (int y = 1; y <= h; y++) put(level, p, x, y0 + y, z, y <= 1 || y == h ? Blocks.CHISELED_QUARTZ_BLOCK : Blocks.QUARTZ_PILLAR);
        put(level, p, x, y0 + h + 1, z, Blocks.SMOOTH_QUARTZ);
    }

    // ---- distant mountains (air set) -------------------------------------------------------------

    private static double vnoise(double x, double z, int cell, int seed) {
        double fx = x / cell, fz = z / cell;
        int ix = (int) Math.floor(fx), iz = (int) Math.floor(fz);
        double tx = fx - ix, tz = fz - iz;
        tx = tx * tx * (3 - 2 * tx); tz = tz * tz * (3 - 2 * tz);
        double a = (hash(ix + seed, iz) % 1000) / 1000.0, b = (hash(ix + 1 + seed, iz) % 1000) / 1000.0;
        double c = (hash(ix + seed, iz + 1) % 1000) / 1000.0, d = (hash(ix + 1 + seed, iz + 1) % 1000) / 1000.0;
        return (a + (b - a) * tx) * (1 - tz) + (c + (d - c) * tx) * tz;
    }

    /** Terrain height above the floor for a column outside the arena box on its back (+Z) and left (+X) sides; 0 = none. */
    private static int mountainHeight(int x, int z, int r) {
        int u = Math.max(x, z) - r;
        if (u < 0 || x < -r - 30 || u > 95) return 0;
        double base = 2 + 4 * Math.min(1.0, u / 30.0) * (0.6 + 0.8 * vnoise(x, z, 6, 11));
        double env = u < 30 ? 0 : u < 55 ? (u - 30) / 25.0 : u < 78 ? 1.0 : Math.max(0, (95 - u) / 17.0);
        double n = 0.65 * vnoise(x, z, 14, 3) + 0.35 * vnoise(x, z, 6, 7);
        double ridge = Math.pow(Math.max(0, n - 0.25) / 0.75, 1.4);
        return (int) Math.round(base + env * 55 * ridge);
    }

    /** Builds (or, when {@code build} is false, removes) the mountains; the world persists across runs, so other sets clear them. */
    private static void mountains(ServerLevel level, BlockPos.MutableBlockPos p, int y0, int r, boolean build) {
        for (int x = -r - 30; x < r + 96; x++) { // wipe whatever an earlier run left (the shape may have changed)
            for (int z = -r; z < r + 96; z++) {
                if (Math.max(x, z) < r) continue;
                for (int y = 1; y <= 75; y++) {
                    p.set(x, y0 + y, z);
                    if (!level.getBlockState(p).isAir()) level.setBlock(p, AIR, Block.UPDATE_CLIENTS);
                }
            }
        }
        if (!build) return;
        for (int x = -r - 30; x < r + 96; x++) {
            for (int z = -r; z < r + 96; z++) {
                int h = mountainHeight(x, z, r);
                if (h <= 0) continue;
                int lo = Math.min(Math.min(mountainHeight(x + 1, z, r), mountainHeight(x - 1, z, r)),
                        Math.min(mountainHeight(x, z + 1, r), mountainHeight(x, z - 1, r)));
                lo = Math.max(1, Math.min(lo, h) - 1);
                for (int y = lo; y <= h; y++) {
                    Block b;
                    if (y >= 16 && y >= h - 4 - (hash(x, z) % 3)) b = hash(x, y) % 4 == 0 ? Blocks.PACKED_ICE : Blocks.SNOW_BLOCK;
                    else b = hash(x / 3, y) % 10 < 3 ? Blocks.ANDESITE : hash(x, y / 2) % 10 < 3 ? Blocks.CALCITE : Blocks.STONE;
                    put(level, p, x, y0 + y, z, build ? b.defaultBlockState() : AIR);
                }
            }
        }
    }
}
