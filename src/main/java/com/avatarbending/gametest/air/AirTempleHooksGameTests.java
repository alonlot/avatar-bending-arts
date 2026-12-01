package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.air.AirDoorBlock;
import com.avatarbending.block.air.AirDoorLockBlock;
import com.avatarbending.block.air.StrawBurnerBlock;
import com.avatarbending.block.air.entity.SandPaintingBlockEntity;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.air.AirballEntity;
import com.avatarbending.registry.AirItems;
import com.avatarbending.registry.AirBlocks;
import com.avatarbending.registry.AirEntities;
import com.avatarbending.world.air.AirTempleHooks;
import com.avatarbending.world.air.AirTempleHooks.AirHit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirTempleHooksGameTests {
    private AirTempleHooksGameTests() {}

    @GameTest(batch = "airhooks", template = "empty")
    public static void onlyASustainedBlastDrivesThePipes(GameTestHelper h) {
        AirTestKit.floor(h);
        BlockPos lock = new BlockPos(6, 3, 6), door = new BlockPos(6, 2, 6);
        h.setBlock(door, AirBlocks.AIR_DOOR.get());
        h.setBlock(lock, AirBlocks.AIR_DOOR_LOCK.get().defaultBlockState().setValue(AirDoorLockBlock.MASTER_ONLY, false));
        ServerPlayer p = AirTestKit.airbender(h, 6.5, 1, 3.5, MasteryTier.NOVICE);
        for (int i = 0; i < 3; i++) AirTempleHooks.onAirHitsBlock(h.getLevel(), h.absolutePos(lock), p, 1f, AirHit.GUST, new Vec3(0, 0, 1));
        h.assertFalse(h.getBlockState(door).getValue(AirDoorBlock.OPEN), "a passing gust does not drive the pipes");
        for (int i = 0; i < 3; i++) AirTempleHooks.onAirHitsBlock(h.getLevel(), h.absolutePos(lock), p, 1f, AirHit.SUSTAINED, new Vec3(0, 0, 1));
        h.assertTrue(h.getBlockState(door).getValue(AirDoorBlock.OPEN), "a sustained Air Blast does (spec 5)");
        h.succeed();
    }

    @GameTest(batch = "airhooks", template = "empty")
    public static void theFacadeRoutesStrawAndBall(GameTestHelper h) {
        AirTestKit.floor(h);
        BlockPos burner = new BlockPos(8, 1, 6);
        h.setBlock(burner, AirBlocks.STRAW_BURNER.get());
        ServerPlayer p = AirTestKit.airbender(h, 3.5, 1, 6.5, MasteryTier.NOVICE);
        AirTempleHooks.onAirHitsBlock(h.getLevel(), h.absolutePos(burner), p, 1f, AirHit.SPIRAL, new Vec3(1, 0, 0));
        h.assertFalse(h.getBlockState(burner).getValue(StrawBurnerBlock.LIT), "a SPIRAL hit puts the fire out");

        AirballEntity ball = h.spawn(AirEntities.AIRBALL.get(), new BlockPos(3, 1, 3));
        h.assertTrue(AirTempleHooks.onAirHitsEntity(ball, new Vec3(0.5, 0, 0), p), "the ball takes the push");
        h.assertTrue(ball.getDeltaMovement().x > 0.4, "in the push's direction");
        h.succeed();
    }

    @GameTest(batch = "airhooks", template = "empty")
    public static void aVialPaintsAndAGustScattersThePainting(GameTestHelper h) {
        AirTestKit.floor(h);
        BlockPos stone = new BlockPos(5, 1, 5);
        h.setBlock(stone, AirBlocks.SAND_PAINTING.get());
        Item vial = AirItems.SAND_VIAL_BLUE.get(); // 4A's vials are AirLoreItems; AirAccess maps them to dyes
        ServerPlayer p = AirTestKit.airbender(h, 5.5, 2, 3.5, MasteryTier.NOVICE);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(vial));
        BlockPos abs = h.absolutePos(stone);
        BlockHitResult hit = new BlockHitResult(new Vec3(abs.getX() + 0.25, abs.getY() + 1.0, abs.getZ() + 0.75), Direction.UP, abs, false);
        h.getLevel().getBlockState(abs).use(h.getLevel(), p, InteractionHand.MAIN_HAND, hit);

        SandPaintingBlockEntity be = (SandPaintingBlockEntity) h.getLevel().getBlockEntity(abs);
        h.assertTrue(be.grid().colorAt(4, 12) == net.minecraft.world.item.DyeColor.BLUE.getId(),
                "a blue grain lands where the vial pointed (u=4, v=12)");
        AirTempleHooks.onAirHitsBlock(h.getLevel(), abs, p, 0.5f, AirHit.GUST, new Vec3(1, 0, 0));
        h.assertTrue(be.grid().paintedCells() == 0, "impermanent: any air scatters it");
        h.succeed();
    }
}
