package com.avatarbending.gametest.creatures;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.creatures.GlideModel;
import com.avatarbending.entity.creatures.WingedLemurEntity;
import com.avatarbending.gametest.air.AirTestSupport;
import com.avatarbending.registry.CreatureEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Behaviour of the winged lemur (creatures spec 3.2): taming, fetching, sitting, the shoulder, gliding, spawns. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WingedLemurGameTests {
    private static final String BATCH = "creatures_lemur";

    private WingedLemurGameTests() {}

    private static WingedLemurEntity lemur(GameTestHelper helper, int x, int y, int z, boolean freeWill) {
        BlockPos at = new BlockPos(x, y, z);
        return freeWill ? helper.spawn(CreatureEntities.WINGED_LEMUR.get(), at)
                : helper.spawnWithNoFreeWill(CreatureEntities.WINGED_LEMUR.get(), at);
    }

    private static List<ItemEntity> itemsNear(GameTestHelper helper, ServerPlayer player, double r,
                                              net.minecraft.world.item.Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(r),
                e -> e.isAlive() && e.getItem().is(item));
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void fruitTamesALemurAndSetsTheOwner(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.GRASS_BLOCK);
        ServerPlayer player = AirTestSupport.placedPlayer(helper, 2, 1, 2, 0f, 0f);
        WingedLemurEntity lemur = lemur(helper, 5, 1, 5, false);
        for (int i = 0; i < 5; i++) lemur.mobInteract(player, InteractionHand.MAIN_HAND); // empty hand: nothing
        helper.assertFalse(lemur.isTame(), "an empty hand does not tame");
        int fruits = 0;
        while (!lemur.isTame() && fruits < 60) {
            ItemStack apple = new ItemStack(Items.APPLE, 1);
            lemur.feed(player, apple);
            helper.assertTrue(apple.isEmpty(), "every fruit is eaten");
            fruits++;
        }
        helper.assertTrue(lemur.isTame(), "fruit tames the lemur (1 in " + WingedLemurEntity.TAME_CHANCE + ")");
        helper.assertTrue(player.getUUID().equals(lemur.getOwnerUUID()) && lemur.isOwnedBy(player),
                "the feeder is the owner");
        helper.assertFalse(lemur.isOrderedToSit(), "a fresh tame lemur follows, it does not sit");
        WingedLemurEntity other = lemur(helper, 9, 1, 9, false);
        helper.assertFalse(other.isFood(new ItemStack(Items.WHEAT)), "wheat is not lemur food");
        helper.assertTrue(other.isFood(new ItemStack(Items.SWEET_BERRIES)) && other.isFood(new ItemStack(Items.MELON_SLICE))
                && other.isFood(new ItemStack(Items.GLOW_BERRIES)), "berries and melon are");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 500)
    public static void aTameLemurFetchesADroppedAppleToItsOwner(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.GRASS_BLOCK);
        ServerPlayer player = AirTestSupport.placedPlayer(helper, 2, 1, 2, 0f, 0f);
        WingedLemurEntity lemur = lemur(helper, 7, 1, 7, true);
        lemur.tame(player);
        BlockPos at = helper.absolutePos(new BlockPos(12, 1, 12));
        ItemEntity apple = new ItemEntity(helper.getLevel(), at.getX() + 0.5, at.getY(), at.getZ() + 0.5,
                new ItemStack(Items.APPLE));
        apple.setDeltaMovement(Vec3.ZERO);
        helper.getLevel().addFreshEntity(apple);
        helper.succeedWhen(() -> {
            helper.assertTrue(itemsNear(helper, player, 2.5, Items.APPLE).size() == 1,
                    "the apple lies at the owner's feet");
            helper.assertFalse(lemur.hasCarried(), "and the lemur let go of it");
            FlyingBisonGameTests.tidy(helper); // leave no items for other lanes' "nothing drops" tests
        });
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 600)
    public static void aTameLemurPicksARipeBerryBushForItsOwner(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.GRASS_BLOCK);
        ServerPlayer player = AirTestSupport.placedPlayer(helper, 2, 1, 2, 0f, 0f);
        BlockPos bush = new BlockPos(11, 1, 11);
        helper.setBlock(bush, Blocks.SWEET_BERRY_BUSH.defaultBlockState().setValue(SweetBerryBushBlock.AGE, 3));
        WingedLemurEntity lemur = lemur(helper, 7, 1, 6, true);
        lemur.tame(player);
        float health = lemur.getHealth();
        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getBlockState(bush).getValue(SweetBerryBushBlock.AGE) == 1,
                    "the bush is picked back to age 1, as a player would");
            helper.assertTrue(!itemsNear(helper, player, 2.5, Items.SWEET_BERRIES).isEmpty(),
                    "the berries lie at the owner's feet");
            helper.assertTrue(lemur.getHealth() >= health, "the thorns do not hurt a lemur");
            FlyingBisonGameTests.tidy(helper);
        });
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void aSittingLemurStaysWhileAStandingOneFollows(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.GRASS_BLOCK);
        ServerPlayer player = AirTestSupport.placedPlayer(helper, 2, 1, 2, 0f, 0f);
        WingedLemurEntity sitter = lemur(helper, 13, 1, 4, true);
        WingedLemurEntity follower = lemur(helper, 13, 1, 12, true);
        sitter.tame(player);
        follower.tame(player);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        sitter.mobInteract(player, InteractionHand.MAIN_HAND); // empty hand: sit
        helper.assertTrue(sitter.isOrderedToSit(), "an empty-hand use orders it to sit");
        Vec3 sitAt = sitter.position();
        double followFrom = follower.distanceTo(player);
        helper.runAfterDelay(140, () -> {
            helper.assertTrue(sitter.position().distanceTo(sitAt) < 0.6,
                    "the sitting lemur stays (moved " + sitter.position().distanceTo(sitAt) + ")");
            helper.assertTrue(follower.distanceTo(player) < followFrom - 3,
                    "the standing one follows (" + followFrom + " -> " + follower.distanceTo(player) + ")");
            sitter.mobInteract(player, InteractionHand.MAIN_HAND);
            helper.assertFalse(sitter.isOrderedToSit(), "a second use gets it up again");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aLemurRidesItsOwnersShoulder(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.GRASS_BLOCK);
        ServerPlayer player = AirTestSupport.placedPlayer(helper, 2, 1, 2, 0f, 0f);
        player.setOnGround(true);
        WingedLemurEntity lemur = lemur(helper, 3, 1, 2, false);
        lemur.tame(player);
        helper.assertTrue(lemur.setEntityOnShoulder(player), "the lemur hops on the shoulder");
        helper.assertTrue("avatarbending:winged_lemur".equals(player.getShoulderEntityLeft().getString("id")),
                "the shoulder tag holds a winged lemur: " + player.getShoulderEntityLeft());
        helper.assertTrue(lemur.isRemoved(), "the lemur entity rides as shoulder data");
        helper.assertTrue(player.getShoulderEntityLeft().hasUUID("Owner")
                        && player.getShoulderEntityLeft().getUUID("Owner").equals(player.getUUID()),
                "it keeps its owner on the shoulder");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void aFallingLemurGlidesDownUnhurt(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.GRASS_BLOCK);
        // The glide runs about 9-10 blocks. On some plot positions it lost 1 health: gravel falling blocks from a
        // parallel earth test landed in the plot and pushed it into a wall (inWall). Start at the centre and wall the
        // plot's own edge cells with barriers, so the glide and landing stay on this plot's floor in any direction.
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 12; z++) {
                if (x != 0 && x != 15 && z != 0 && z != 11) continue;
                for (int y = 1; y <= 8; y++) helper.setBlock(x, y, z, Blocks.BARRIER);
            }
        }
        // Parallel neighbour plots (earth tests) drop gravel falling blocks from above: a roof keeps them out.
        for (int x = 0; x < 16; x++) for (int z = 0; z < 12; z++) helper.setBlock(x, 9, z, Blocks.BARRIER);
        WingedLemurEntity lemur = lemur(helper, 8, 7, 6, false);
        lemur.setNoAi(false);
        lemur.goalSelector.removeAllGoals(g -> true);
        lemur.setYRot(-45f); // glides diagonally across the plot
        lemur.yBodyRot = -45f;
        float health = lemur.getHealth();
        double[] fastest = {0};
        boolean[] glided = {false};
        String[] firstHurt = {"none"};
        helper.onEachTick(() -> {
            fastest[0] = Math.min(fastest[0], lemur.getDeltaMovement().y);
            if (lemur.isGliding()) glided[0] = true;
            if (lemur.getHealth() < health && "none".equals(firstHurt[0])) {
                BlockPos o = helper.absolutePos(BlockPos.ZERO);
                firstHurt[0] = "tick " + lemur.tickCount + " src " + lemur.getLastDamageSource() + " at "
                        + (lemur.blockPosition().getX() - o.getX()) + "," + (lemur.blockPosition().getY() - o.getY()) + ","
                        + (lemur.blockPosition().getZ() - o.getZ()) + " on " + lemur.getBlockStateOn();
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(lemur.onGround(), "it lands");
            helper.assertTrue(glided[0], "it glided on the way down");
            helper.assertTrue(fastest[0] > -GlideModel.GLIDE_SINK - 0.1, "it sank slowly (fastest " + fastest[0] + ")");
            helper.assertTrue(lemur.getHealth() >= health, "no fall damage (first hurt: " + firstHurt[0] + ")");
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void wildLemursSpawnInTheLightOnGrassOrTrees(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        BlockPos dark = helper.absolutePos(new BlockPos(8, 1, 6));
        helper.assertFalse(WingedLemurEntity.checkSpawnRules(CreatureEntities.WINGED_LEMUR.get(), helper.getLevel(),
                MobSpawnType.NATURAL, dark, helper.getLevel().getRandom()), "not on dark stone deep underground");
        helper.assertTrue(WingedLemurEntity.checkSpawnRules(CreatureEntities.WINGED_LEMUR.get(), helper.getLevel(),
                MobSpawnType.SPAWN_EGG, dark, helper.getLevel().getRandom()), "eggs always work");
        helper.setBlock(new BlockPos(8, 0, 6), Blocks.OAK_LEAVES);
        helper.assertFalse(WingedLemurEntity.checkSpawnRules(CreatureEntities.WINGED_LEMUR.get(), helper.getLevel(),
                MobSpawnType.NATURAL, dark, helper.getLevel().getRandom()), "leaves, but in the dark: no");
        helper.succeed();
    }
}
