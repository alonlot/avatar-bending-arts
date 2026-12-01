package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.air.AirChannel;
import com.avatarbending.ability.air.AirChannels;
import com.avatarbending.ability.air.AirSpout;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.air.CloudPlatformConstruct;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.cast;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.caster;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.constructsOf;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.freshAirState;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.tickChannels;

/**
 * Plan 4B Task 20: Air Spout through the real AbilityCaster and the channel runtime - the column
 * lifts, hovers, blows out a fire at its foot and lets the bender down softly; the board surfs along
 * the look; a laid cloud holds up a husk. Casters are detached (yaw 0 faces +Z, feet y = 1).
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirSpoutGameTests {
    private static final String BATCH = "AirSpoutGameTests";

    private AirSpoutGameTests() {}

    // Red if: SpoutChannel.end's SLOW_FALLING line is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void theSpoutRisesThenHoversAndLandsSoftly(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = AirTestSupport.placedPlayer(helper, 3, 1, 3, 0f, 0f); // networked: the soft landing sends an effect packet
        BenderState s = freshAirState(MasteryTier.ADEPT, AirSpout.ID);
        helper.assertTrue(cast(p, s, AirSpout.ID, 0f), "the column rises");
        tickChannels(p, s, 1);
        helper.assertTrue(p.getDeltaMovement().y > 0.2, "rising on the column, vy " + p.getDeltaMovement().y);
        helper.assertTrue(p.getAbilities().mayfly, "float exemption (R4B-FLOAT)");
        p.moveTo(p.getX(), p.getY() + AirSpout.BASE_HEIGHT, p.getZ(), 0f, 0f); // at the column's height (5-arg: no connection reset)
        tickChannels(p, s, 2);
        helper.assertTrue(Math.abs(p.getDeltaMovement().y) < 0.05, "hovering, vy " + p.getDeltaMovement().y);
        p.setShiftKeyDown(true);
        tickChannels(p, s, 1);
        helper.assertFalse(AirChannels.isRunning(p, AirChannel.Slot.MOVEMENT), "a fresh sneak brings the bender down");
        helper.assertFalse(p.getAbilities().mayfly, "the float exemption is handed back");
        helper.assertTrue(p.hasEffect(MobEffects.SLOW_FALLING), "a soft way down");
        helper.succeed();
    }

    // Red if: the SpoutChannel foot-of-column AirWorldEdit.extinguish call is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void theColumnsFootBlowsOutACampfire(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        helper.setBlock(new BlockPos(4, 1, 3), Blocks.CAMPFIRE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, AirSpout.ID);
        cast(p, s, AirSpout.ID, 0f);
        p.moveTo(p.getX(), p.getY() + 2, p.getZ(), 0f, 0f); // a little way up the column
        tickChannels(p, s, 10);
        helper.assertFalse(helper.getBlockState(new BlockPos(4, 1, 3)).getValue(CampfireBlock.LIT), "the campfire is out");
        helper.succeed();
    }

    // Red if: BoardChannel.tick's AirMotion.velocity(... boardVelocity ...) line is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void theCloudBoardSurfsWhereTheBenderLooks(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, AirSpout.ID);
        cast(p, s, AirSpout.LEVITATION, 0f);
        tickChannels(p, s, 1);
        helper.assertTrue(Math.abs(p.getDeltaMovement().z - AirSpout.BOARD_SPEED) < 1e-6, "surfing +Z, vz " + p.getDeltaMovement().z);
        p.setYRot(90f); // look west
        tickChannels(p, s, 2);
        helper.assertTrue(p.getDeltaMovement().x < -0.5, "turning the head turns the board, vx " + p.getDeltaMovement().x);
        helper.succeed();
    }

    // Red if: CloudPlatformConstruct.canBeCollidedWith's override is deleted.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void aCloudPlatformHoldsUpAHusk(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 1, 0f, 0f); // looking level into empty air: a mid-air cloud 4 ahead
        cast(p, freshAirState(MasteryTier.ADEPT, AirSpout.ID), AirSpout.CLOUD, 0f);
        helper.runAfterDelay(Abilities.ANIMATIONS.strikeTicks(AirSpout.CLOUD) + 2, () -> {
            List<CloudPlatformConstruct> clouds = constructsOf(helper, p, CloudPlatformConstruct.class);
            helper.assertTrue(clouds.size() == 1, "one cloud laid at the strike, found " + clouds.size());
            CloudPlatformConstruct cloud = clouds.get(0);
            double top = cloud.getBoundingBox().maxY;
            helper.assertTrue(top - helper.absolutePos(BlockPos.ZERO).getY() > 2, "in mid-air");
            Husk h = EntityType.HUSK.create(helper.getLevel());
            h.moveTo(cloud.getX(), top + 0.2, cloud.getZ());
            h.setNoAi(false);
            h.removeFreeWill();
            helper.getLevel().addFreshEntity(h);
            helper.runAfterDelay(20, () -> {
                helper.assertTrue(h.getY() >= top - 0.05, "the husk stands on the cloud, y " + h.getY() + " top " + top);
                h.discard();
                helper.succeed();
            });
        });
    }

    // Red if: AirSpout.cloudSpot drops CLOUD_LIFT (a cloud laid on a surface lies on the floor again).
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void aCloudLaidOnTheFloorHangsAboveIt(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 1, 0f, 45f); // looking down at the floor 2 blocks ahead
        cast(p, freshAirState(MasteryTier.ADEPT, AirSpout.ID), AirSpout.CLOUD, 0f);
        helper.runAfterDelay(Abilities.ANIMATIONS.strikeTicks(AirSpout.CLOUD) + 2, () -> {
            List<CloudPlatformConstruct> clouds = constructsOf(helper, p, CloudPlatformConstruct.class);
            helper.assertTrue(clouds.size() == 1, "one cloud laid at the strike, found " + clouds.size());
            double floorTop = helper.absolutePos(new BlockPos(7, 1, 1)).getY();
            double lift = clouds.get(0).getY() - floorTop;
            helper.assertTrue(lift >= AirSpout.CLOUD_LIFT - 0.05, "the cloud hangs above the surface it was laid on, lift " + lift);
            clouds.get(0).discard();
            helper.succeed();
        });
    }
}
