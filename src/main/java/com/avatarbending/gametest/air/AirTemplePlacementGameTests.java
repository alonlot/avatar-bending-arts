package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.air.AirDoorLockBlock;
import com.avatarbending.block.air.TrialCheckpointBlock;
import com.avatarbending.registry.AirBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.decoration.Painting;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Places the two real temple templates (rotation NONE) in a dedicated far-away area of the
 * GameTest world and checks the gameplay blocks the generators promise are where the Java side
 * expects them: positions are template-relative, read from the written .nbt files
 * (build_scripts/air/generate_summit_temple.py writes layout coords shifted by PAD=14 in x and
 * PADN=26 in z). The areas are far from every test plot (plots sit near the world origin), so no
 * other test overlaps; the chunks are force-loaded for the test and released afterwards.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirTemplePlacementGameTests {
    private static final String BATCH = "airplacement";
    /** Dedicated areas, 512 blocks apart, thousands of blocks from the GameTest plots. */
    private static final BlockPos SUMMIT_AT = new BlockPos(6144, -60, 6144);
    private static final BlockPos HANGING_AT = new BlockPos(6144, -60, 6656);
    private static final ResourceLocation BISON = new ResourceLocation(AvatarBending.MODID, "flying_bison");

    private AirTemplePlacementGameTests() {}

    private static StructureTemplate template(GameTestHelper h, String path) {
        ResourceLocation id = new ResourceLocation(AvatarBending.MODID, path);
        return h.getLevel().getStructureManager().get(id)
                .orElseThrow(() -> new IllegalStateException("template " + id + " does not load"));
    }

    private static void forceChunks(ServerLevel level, BlockPos at, Vec3i size, boolean on) {
        for (int cx = at.getX() >> 4; cx <= (at.getX() + size.getX() - 1) >> 4; cx++) {
            for (int cz = at.getZ() >> 4; cz <= (at.getZ() + size.getZ() - 1) >> 4; cz++) {
                level.setChunkForced(cx, cz, on);
            }
        }
    }

    private static void place(GameTestHelper h, StructureTemplate t, BlockPos at) {
        ServerLevel level = h.getLevel();
        forceChunks(level, at, t.getSize(), true);
        boolean ok = t.placeInWorld(level, at, at, new StructurePlaceSettings(), level.getRandom(), Block.UPDATE_CLIENTS);
        h.assertTrue(ok, "the template must place");
    }

    private static BlockState at(GameTestHelper h, BlockPos origin, int x, int y, int z) {
        return h.getLevel().getBlockState(origin.offset(x, y, z));
    }

    private static void assertBlock(GameTestHelper h, BlockPos origin, int x, int y, int z, Block block, String what) {
        BlockState s = at(h, origin, x, y, z);
        h.assertTrue(s.is(block), what + " at template (" + x + "," + y + "," + z + ") must be "
                + block + ", found " + s);
    }

    private static void assertLoot(GameTestHelper h, BlockPos origin, int x, int y, int z, String table) {
        BlockEntity be = h.getLevel().getBlockEntity(origin.offset(x, y, z));
        h.assertTrue(be instanceof ChestBlockEntity, "a chest at template (" + x + "," + y + "," + z + "), found " + be);
        String loot = be.saveWithoutMetadata().getString("LootTable");
        h.assertTrue(table.equals(loot), "chest at (" + x + "," + y + "," + z + ") must roll " + table + ", has '" + loot + "'");
    }

    private static int count(GameTestHelper h, BlockPos origin, Vec3i size, java.util.function.Predicate<BlockState> what) {
        int n = 0;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        ServerLevel level = h.getLevel();
        for (int x = 0; x < size.getX(); x++)
            for (int y = 0; y < size.getY(); y++)
                for (int z = 0; z < size.getZ(); z++)
                    if (what.test(level.getBlockState(p.set(origin.getX() + x, origin.getY() + y, origin.getZ() + z)))) n++;
        return n;
    }

    // Break it: move the sanctuary's insignia in generate_summit_temple.py (or assert one block off) -> red.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 2400)
    public static void theSummitTemplePlacesItsTrialsDoorsAndLoot(GameTestHelper h) {
        StructureTemplate t = template(h, "air/summit_temple");
        place(h, t, SUMMIT_AT);
        BlockPos o = SUMMIT_AT;
        // Sanctuary (layout centre (60, 34), floor y 60): the insignia at the floor centre ...
        assertBlock(h, o, 74, 60, 60, AirBlocks.AIR_INSIGNIA.get(), "the sanctuary floor centre");
        // ... and its master-only door: 3 wide x 4 tall on the south face, the pipe ring above.
        for (int x = 73; x <= 75; x++) {
            for (int y = 61; y <= 64; y++) assertBlock(h, o, x, y, 69, AirBlocks.AIR_DOOR.get(), "the sanctuary door");
        }
        BlockState lock = at(h, o, 74, 65, 69);
        h.assertTrue(lock.is(AirBlocks.AIR_DOOR_LOCK.get()) && lock.getValue(AirDoorLockBlock.MASTER_ONLY),
                "a master-only pipe ring above the sanctuary door, found " + lock);
        assertBlock(h, o, 41, 43, 95, AirBlocks.AIRBALL_GOAL.get(), "the airball goal");
        for (int[] c : new int[][]{{59, 61, 67}, {99, 61, 76}, {115, 46, 41}}) {
            assertLoot(h, o, c[0], c[1], c[2], "avatarbending:chests/summit_temple_novice");
        }
        int caps = count(h, o, t.getSize(), s -> s.is(AirBlocks.TRIAL_CHECKPOINT.get())
                && s.getValue(TrialCheckpointBlock.MARKER) == TrialCheckpointBlock.Marker.POLE_CAP);
        h.assertTrue(caps >= 16, "the pole field needs at least 16 marked caps (level 4), found " + caps);
        forceChunks(h.getLevel(), o, t.getSize(), false);
        h.succeed();
    }

    // Break it: assert 5 paintings instead of 4 -> red.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 2400)
    public static void theHangingTemplePlacesTheMasterSiteTheLibraryAndItsPaintings(GameTestHelper h) {
        StructureTemplate t = template(h, "air/hanging_temple");
        place(h, t, HANGING_AT);
        BlockPos o = HANGING_AT;
        assertBlock(h, o, 58, 82, 35, AirBlocks.PRESIDING_MASTER.get(), "the presiding master's dais");
        assertBlock(h, o, 58, 82, 32, AirBlocks.MASTER_SEAT.get(), "the master's seat");
        for (int[] c : new int[][]{{13, 81, 26}, {33, 81, 26}, {33, 81, 42}}) {
            assertLoot(h, o, c[0], c[1], c[2], "avatarbending:chests/hanging_temple_adept");
        }
        Vec3i size = t.getSize();
        AABB box = new AABB(o, o.offset(size));
        h.runAfterDelay(40, () -> { // entities join once the forced chunks are entity-ticking
            long bison = h.getLevel().getEntitiesOfClass(Painting.class, box).stream()
                    .filter(p -> p.getVariant().unwrapKey().map(k -> k.location().equals(BISON)).orElse(false))
                    .count();
            forceChunks(h.getLevel(), o, size, false);
            h.assertTrue(bison == 4, "the hanging temple hangs 4 flying-bison paintings, found " + bison);
            h.succeed();
        });
    }
}
