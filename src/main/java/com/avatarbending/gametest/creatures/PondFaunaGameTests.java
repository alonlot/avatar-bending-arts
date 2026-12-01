package com.avatarbending.gametest.creatures;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.creatures.KoiEntity;
import com.avatarbending.entity.creatures.TurtleDuckEntity;
import com.avatarbending.registry.CreatureEntities;
import com.avatarbending.registry.CreatureItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Turtle ducks and koi (creatures spec 3.9, 3.10). */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class PondFaunaGameTests {
    private static final String BATCH = "creatures_pond";

    private PondFaunaGameTests() {}

    private static void pond(GameTestHelper helper) {
        for (int x = 0; x < 16; x++) for (int z = 0; z < 12; z++) {
            helper.setBlock(new BlockPos(x, 0, z), Blocks.SAND);
            for (int y = 1; y <= 2; y++) helper.setBlock(new BlockPos(x, y, z), Blocks.WATER);
        }
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void ducklingsClimbOntoTheirSwimmingMothersShell(GameTestHelper helper) {
        pond(helper);
        TurtleDuckEntity mother = helper.spawnWithNoFreeWill(CreatureEntities.TURTLE_DUCK.get(), new BlockPos(8, 2, 6));
        TurtleDuckEntity[] ducklings = new TurtleDuckEntity[4];
        for (int i = 0; i < 4; i++) {
            ducklings[i] = helper.spawnWithNoFreeWill(CreatureEntities.TURTLE_DUCK.get(), new BlockPos(7 + i % 2, 2, 5 + i / 2));
            ducklings[i].setAge(-24000);
        }
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(mother.getPassengers().size() == TurtleDuckEntity.MAX_DUCKLINGS,
                    "three ducklings ride the shell (" + mother.getPassengers().size() + ")");
            helper.assertTrue(mother.getPassengers().stream().allMatch(e -> e instanceof TurtleDuckEntity d && d.isBaby()),
                    "only ducklings");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void turtleDucksBreedWithBreadAndSeeds(GameTestHelper helper) {
        pond(helper);
        TurtleDuckEntity d = helper.spawnWithNoFreeWill(CreatureEntities.TURTLE_DUCK.get(), new BlockPos(8, 2, 6));
        helper.assertTrue(d.isFood(new ItemStack(Items.BREAD)) && d.isFood(new ItemStack(Items.WHEAT_SEEDS)), "bread and seeds");
        helper.assertFalse(d.isFood(new ItemStack(Items.COD)), "not fish");
        helper.assertTrue(d.getBreedOffspring(helper.getLevel(), d) instanceof TurtleDuckEntity, "ducklings");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aBucketKeepsTheKoisPattern(GameTestHelper helper) {
        pond(helper);
        KoiEntity koi = helper.spawnWithNoFreeWill(CreatureEntities.KOI.get(), new BlockPos(8, 1, 6));
        koi.setPattern(KoiEntity.Pattern.WHITE_CROWN);
        ItemStack bucket = koi.getBucketItemStack();
        helper.assertTrue(bucket.is(CreatureItems.KOI_BUCKET.get()), "a koi bucket");
        koi.saveToBucketTag(bucket);
        KoiEntity released = helper.spawnWithNoFreeWill(CreatureEntities.KOI.get(), new BlockPos(4, 1, 6));
        CompoundTag tag = bucket.getOrCreateTag();
        released.loadFromBucketTag(tag);
        helper.assertTrue(released.pattern() == KoiEntity.Pattern.WHITE_CROWN, "the white crown pattern survives the bucket");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void anAnchoredKoiCirclesItsAnchor(GameTestHelper helper) {
        pond(helper);
        KoiEntity koi = helper.spawn(CreatureEntities.KOI.get(), new BlockPos(8, 1, 6));
        BlockPos anchor = helper.absolutePos(new BlockPos(8, 1, 6));
        koi.setCirclingAnchor(anchor, 3.0);
        helper.assertTrue(koi.isCircling(), "circling");
        Vec3 centre = Vec3.atBottomCenterOf(anchor);
        helper.runAfterDelay(160, () -> {
            double r = Math.sqrt(Math.pow(koi.getX() - centre.x, 2) + Math.pow(koi.getZ() - centre.z, 2));
            helper.assertTrue(r > 1.5 && r < 4.5, "stays on its circle (r = " + r + ")");
            helper.assertTrue(koi.circleAngle() > 2.0, "goes round (angle " + koi.circleAngle() + ")");
            helper.succeed();
        });
    }
}
