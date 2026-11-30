package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.earth.LargeEarthCoinEntity;
import com.avatarbending.item.earth.LargeEarthCoinItem;
import com.avatarbending.registry.EarthEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class LargeEarthCoinGameTests {
    private LargeEarthCoinGameTests() {}

    @GameTest(template = "empty", batch = "earth_large_coin")
    public static void coinsStandSideBySideAsAWall(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        // Both players look down at the floor three blocks ahead; the coins stand across their view.
        ServerPlayer a = EarthEquipmentTestSupport.detached(helper, 3.5, 1, 3.5, 0f, 28f);
        ServerPlayer b = EarthEquipmentTestSupport.detached(helper, 6.5, 1, 3.5, 0f, 28f);
        LargeEarthCoinEntity left = LargeEarthCoinItem.placeOrThrow(helper.getLevel(), a);
        LargeEarthCoinEntity right = LargeEarthCoinItem.placeOrThrow(helper.getLevel(), b);

        helper.assertTrue(left != null && right != null, "both coins must be placed, side by side");
        helper.assertFalse(left.isFlat(), "placed coins stand upright");
        helper.assertTrue(left.faceAlongZ(), "the disc stands across the placer's view");
        helper.assertTrue(Math.abs(left.getBoundingBox().getXsize() - 3.0) < 1e-6
                && Math.abs(left.getBoundingBox().getZsize() - 0.5) < 1e-6, "3 wide, 0.5 thick");
        helper.assertTrue(left.canBeCollidedWith(), "a coin is a wall, not a ghost");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_large_coin", timeoutTicks = 60)
    public static void flatCoinsStackIntoATower(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer placer = EarthEquipmentTestSupport.detached(helper, 8.5, 1, 3.5, 0f, 28f);
        placer.setShiftKeyDown(true);
        LargeEarthCoinEntity base = LargeEarthCoinItem.placeOrThrow(helper.getLevel(), placer);
        helper.assertTrue(base != null && base.isFlat(), "sneak-placing lays the coin flat");

        // From the side, the stacker looks at the flat coin: the item stacks onto the coin it sees.
        ServerPlayer stacker = EarthEquipmentTestSupport.detached(helper, 4.5, 1, 6.5, -90f, 17f);
        LargeEarthCoinEntity top = LargeEarthCoinItem.placeOrThrow(helper.getLevel(), stacker);
        helper.assertTrue(top != null, "the second coin must be stacked");
        helper.assertTrue(Math.abs(top.getY() - base.getBoundingBox().maxY) < 1e-6, "it rests on the first coin");

        helper.runAtTickTime(20, () -> {
            helper.assertTrue(top.getY() >= base.getBoundingBox().maxY - 1e-3,
                    "after a second of gravity the upper coin still stands on the lower one");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = "earth_large_coin")
    public static void anEarthbenderRiderDrivesTheCoin(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        Vec3 start = EarthEquipmentTestSupport.at(helper, 8.5, 1, 2.5);
        LargeEarthCoinEntity coin = LargeEarthCoinEntity.create(helper.getLevel(), start, 90f, false);
        helper.getLevel().addFreshEntity(coin);
        ServerPlayer rider = EarthEquipmentTestSupport.networked(helper, 8.5, 2, 2.5, 0f, 0f);
        EarthEquipmentTestSupport.bend(rider, Element.EARTH, MasteryTier.NOVICE);

        helper.assertTrue(coin.interact(rider, InteractionHand.MAIN_HAND).consumesAction(), "a player steps into the hole");
        helper.assertTrue(rider.getVehicle() == coin, "the rider stands in the centre hole");
        rider.stopRiding();   // the detached rider is never ticked by the level; drive the real step directly

        rider.zza = 1.0f;
        for (int i = 0; i < 10; i++) coin.driveTick(rider);
        helper.assertTrue(coin.getZ() - start.z >= 2.0,
                "an earthbender rolls the coin along (moved " + (coin.getZ() - start.z) + ")");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_large_coin")
    public static void aNonbenderCannotDriveTheCoin(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        Vec3 start = EarthEquipmentTestSupport.at(helper, 8.5, 1, 2.5);
        LargeEarthCoinEntity coin = LargeEarthCoinEntity.create(helper.getLevel(), start, 90f, false);
        helper.getLevel().addFreshEntity(coin);
        ServerPlayer rider = EarthEquipmentTestSupport.detached(helper, 8.5, 2, 2.5, 0f, 0f);
        rider.zza = 1.0f;
        for (int i = 0; i < 10; i++) coin.driveTick(rider);
        helper.assertTrue(Math.abs(coin.getZ() - start.z) < 0.01, "a non-bender only stands in it");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_large_coin", timeoutTicks = 60)
    public static void anEarthbenderHurlsTheCoin(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer thrower = EarthEquipmentTestSupport.detached(helper, 8.5, 1, 0.5, 0f, 0f);
        EarthEquipmentTestSupport.bend(thrower, Element.EARTH, MasteryTier.NOVICE);
        Zombie target = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(8, 1, 8));
        float health = target.getHealth();

        LargeEarthCoinEntity coin = LargeEarthCoinItem.placeOrThrow(helper.getLevel(), thrower);
        helper.assertTrue(coin != null && coin.isThrown(), "looking at the air, an earthbender throws the coin");
        helper.assertTrue(coin.getType() == EarthEntities.LARGE_EARTH_COIN.get(), "it is the interfaces.md entity type");
        helper.succeedWhen(() -> helper.assertTrue(target.getHealth() < health, "the thrown coin strikes"));
    }
}
