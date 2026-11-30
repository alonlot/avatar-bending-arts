package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.water.BoomerangEntity;
import com.avatarbending.entity.water.FlowerStarEntity;
import com.avatarbending.registry.WaterEntities;
import com.avatarbending.registry.WaterItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/** Water spec 5: Sokka's boomerang returns; Misu's flower stars shatter on hard blocks (ruling B-9). */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterThrownGameTests {
    private WaterThrownGameTests() {}

    /** A zombie's natural armour (2) takes a few percent off a 4-damage hit. */
    private static final float ARMORED_HIT = 0.9f;

    private static boolean droppedNear(GameTestHelper h, Item item, BlockPos at, double radius) {
        return h.getEntities(EntityType.ITEM, at, radius).stream()
                .map(ItemEntity::getItem).anyMatch(s -> s.is(item));
    }

    // ---------------------------------------------------------------- boomerang

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR, timeoutTicks = 120)
    public static void boomerangReturnsToTheThrower(GameTestHelper h) {
        floor(h, Blocks.STONE);
        ServerPlayer player = caster(h, 7, 1, 1, 0f, 0f);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WaterItems.BOOMERANG.get()));

        WaterItems.BOOMERANG.get().use(h.getLevel(), player, InteractionHand.MAIN_HAND);

        h.assertTrue(player.getMainHandItem().isEmpty(), "the thrown boomerang leaves the hand");
        h.assertTrue(h.getEntities(WaterEntities.BOOMERANG.get(), new BlockPos(7, 2, 2), 4.0).size() == 1,
                "the boomerang must be in flight");
        double[] farthest = new double[1];
        h.onEachTick(() -> h.getEntities(WaterEntities.BOOMERANG.get(), new BlockPos(7, 2, 6), 12.0)
                .forEach(b -> farthest[0] = Math.max(farthest[0], b.position().distanceTo(player.getEyePosition()))));
        h.succeedWhen(() -> {
            h.assertTrue(player.getInventory().countItem(WaterItems.BOOMERANG.get()) == 1,
                    "the boomerang must come back into the thrower's inventory");
            h.assertTrue(h.getEntities(WaterEntities.BOOMERANG.get(), new BlockPos(7, 2, 6), 12.0).isEmpty(),
                    "the caught boomerang is no longer in flight");
            h.assertTrue(farthest[0] > 4.0, "it must really fly out before it comes back, max " + farthest[0]);
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR, timeoutTicks = 120)
    public static void boomerangStrikesOnTheWayOutAndStillComesBack(GameTestHelper h) {
        floor(h, Blocks.STONE);
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(7, 1, 4));
        float before = zombie.getHealth();
        ServerPlayer player = caster(h, 7, 1, 1, 0f, 0f);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WaterItems.BOOMERANG.get()));

        WaterItems.BOOMERANG.get().use(h.getLevel(), player, InteractionHand.MAIN_HAND);

        h.succeedWhen(() -> {
            h.assertTrue(before - zombie.getHealth() >= ARMORED_HIT * BoomerangEntity.DAMAGE,
                    "the boomerang must strike the zombie in its path, health " + zombie.getHealth());
            h.assertTrue(player.getInventory().countItem(WaterItems.BOOMERANG.get()) == 1,
                    "after the strike it still comes home");
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR, timeoutTicks = 60)
    public static void boomerangWithNoThrowerDropsInsteadOfVanishing(GameTestHelper h) {
        floor(h, Blocks.STONE);
        BoomerangEntity loose = WaterEntities.BOOMERANG.get().create(h.getLevel());
        h.assertTrue(loose != null, "setup: entity type must create");
        Vec3 at = h.absoluteVec(new Vec3(7.5, 2.5, 3.5));
        loose.moveTo(at.x, at.y, at.z, 0f, 0f);
        loose.setDeltaMovement(0.0, 0.0, 0.3);
        h.getLevel().addFreshEntity(loose);
        h.succeedWhen(() -> {
            h.assertTrue(h.getEntities(WaterEntities.BOOMERANG.get(), new BlockPos(7, 2, 6), 10.0).isEmpty(),
                    "with nobody to return to, it must stop flying");
            h.assertTrue(droppedNear(h, WaterItems.BOOMERANG.get(), new BlockPos(7, 2, 6), 8.0),
                    "a boomerang is never deleted: it drops as an item");
        });
    }

    // ---------------------------------------------------------------- flower stars

    private static void wall(GameTestHelper h, int x0, int x1, int z, Block block) {
        for (int x = x0; x <= x1; x++) {
            for (int y = 1; y <= 4; y++) h.setBlock(x, y, z, block);
        }
    }

    private static ServerPlayer waterbenderWithStar(GameTestHelper h, int x) {
        ServerPlayer player = caster(h, x, 1, 1, 0f, 0f);
        water(player, MasteryTier.NOVICE);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WaterItems.FLOWER_STAR.get()));
        return player;
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR, timeoutTicks = 60)
    public static void flowerStarShattersOnStoneButSurvivesDirt(GameTestHelper h) {
        floor(h, Blocks.STONE);
        wall(h, 1, 4, 6, Blocks.STONE);   // lane A: a hard block
        wall(h, 10, 13, 6, Blocks.DIRT);  // lane B: a soft block
        ServerPlayer a = waterbenderWithStar(h, 2);
        ServerPlayer b = waterbenderWithStar(h, 11);

        WaterItems.FLOWER_STAR.get().use(h.getLevel(), a, InteractionHand.MAIN_HAND);
        WaterItems.FLOWER_STAR.get().use(h.getLevel(), b, InteractionHand.MAIN_HAND);

        h.assertTrue(a.getMainHandItem().isEmpty(), "a thrown star leaves the hand");
        h.succeedWhen(() -> {
            h.assertTrue(h.getEntities(WaterEntities.FLOWER_STAR.get(), new BlockPos(7, 2, 3), 12.0).isEmpty(),
                    "both stars must have hit their walls");
            h.assertFalse(droppedNear(h, WaterItems.FLOWER_STAR.get(), new BlockPos(2, 2, 5), 3.0),
                    "a flower star must shatter on stone, leaving nothing");
            h.assertTrue(droppedNear(h, WaterItems.FLOWER_STAR.get(), new BlockPos(11, 2, 5), 3.0),
                    "a flower star survives a soft block and drops back as an item");
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR, timeoutTicks = 60)
    public static void flowerStarCutsATargetAndShatters(GameTestHelper h) {
        floor(h, Blocks.STONE);
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 4));
        float before = zombie.getHealth();
        ServerPlayer p = waterbenderWithStar(h, 2);

        WaterItems.FLOWER_STAR.get().use(h.getLevel(), p, InteractionHand.MAIN_HAND);

        h.succeedWhen(() -> {
            h.assertTrue(before - zombie.getHealth() >= ARMORED_HIT * FlowerStarEntity.DAMAGE,
                    "the star must cut the zombie, health " + zombie.getHealth());
            h.assertTrue(h.getEntities(WaterEntities.FLOWER_STAR.get(), new BlockPos(2, 2, 3), 8.0).isEmpty(),
                    "the star is spent");
            h.assertFalse(droppedNear(h, WaterItems.FLOWER_STAR.get(), new BlockPos(2, 2, 4), 4.0),
                    "a star that struck a target shatters, it does not drop");
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR)
    public static void onlyAWaterbenderCanPropelAFlowerStar(GameTestHelper h) {
        floor(h, Blocks.STONE);
        ServerPlayer player = caster(h, 2, 1, 1, 0f, 0f);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WaterItems.FLOWER_STAR.get()));
        WaterItems.FLOWER_STAR.get().use(h.getLevel(), player, InteractionHand.MAIN_HAND);
        h.assertTrue(player.getMainHandItem().getCount() == 1, "a non-bender cannot throw it");
        h.assertTrue(h.getEntities(WaterEntities.FLOWER_STAR.get(), new BlockPos(2, 2, 2), 6.0).isEmpty(),
                "no star is launched");
        h.succeed();
    }
}
