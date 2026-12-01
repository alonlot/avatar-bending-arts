package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.air.BreathOfWind;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.item.air.BisonWhistleItem;
import com.avatarbending.registry.AirItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.cast;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.caster;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.freshAirState;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.tickChannels;

/**
 * Plan 4B Task 16: Breath of Wind through the real AbilityCaster. The breath channel waits for the
 * release clip's strike keyframe (the inhale), so tests tick it past {@code strike}. Casters are
 * detached (yaw 0 faces +Z, eye y = 2.62). Every test names the production line that turns it red.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class BreathOfWindGameTests {
    private static final String BATCH = "BreathOfWindGameTests";

    private BreathOfWindGameTests() {}

    private static int strike(String id) {
        Abilities.bootstrap();
        return Abilities.ANIMATIONS.strikeTicks(id);
    }

    // Red if: in BreathOfWind.BreathChannel.jet, the first extinguish(... hit.getBlockPos() ...) line is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void theJetBlowsOutOneCandleAndSparesItsNeighbour(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        // Aim from the eye (3.5, 2.62, 1.5) at the candle's centre (3.5, ~1.19, 7.5): pitch atan(1.43/6) = 13.4 deg.
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 13.4f);
        helper.setBlock(new BlockPos(3, 1, 7), Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        helper.setBlock(new BlockPos(4, 1, 7), Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        BenderState s = freshAirState(MasteryTier.ADEPT, BreathOfWind.ID);
        helper.assertTrue(cast(p, s, BreathOfWind.ID, 0f), "a tap is accepted");
        int strike = strike(BreathOfWind.ID);
        tickChannels(p, s, strike - 1);
        helper.assertTrue(helper.getBlockState(new BlockPos(3, 1, 7)).getValue(BlockStateProperties.LIT), "still the inhale");
        tickChannels(p, s, 2);
        helper.assertFalse(helper.getBlockState(new BlockPos(3, 1, 7)).getValue(BlockStateProperties.LIT), "the aimed candle is out");
        helper.assertTrue(helper.getBlockState(new BlockPos(4, 1, 7)).getValue(BlockStateProperties.LIT), "precise: its neighbour still burns");
        helper.succeed();
    }

    // Red if: in BreathOfWind.BreathChannel.gale, the coolLava line is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void theGaleCoolsLavaAndBlowsPeopleBack(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 30f);
        helper.setBlock(new BlockPos(3, 0, 4), Blocks.LAVA); // in the floor, inside the 30 deg cone
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 5));
        BenderState s = freshAirState(MasteryTier.ADEPT, BreathOfWind.ID);
        cast(p, s, BreathOfWind.ID, 1f);
        tickChannels(p, s, strike(BreathOfWind.ID) + 1);
        helper.assertTrue(helper.getBlockState(new BlockPos(3, 0, 4)).is(Blocks.BASALT), "the gale cools magma into rock (R4B-MAGMA)");
        helper.assertTrue(husk.getDeltaMovement().z > 0.3, "gale-force gust, vz " + husk.getDeltaMovement().z);
        helper.succeed();
    }

    // Red if: BreathOfWind.isGale returns true for every charge (a tap would cool lava too).
    @GameTest(template = "empty", batch = BATCH)
    public static void theJetCoolsNoLava(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 30f);
        helper.setBlock(new BlockPos(3, 0, 4), Blocks.LAVA);
        BenderState s = freshAirState(MasteryTier.ADEPT, BreathOfWind.ID);
        cast(p, s, BreathOfWind.ID, 0f);
        tickChannels(p, s, strike(BreathOfWind.ID) + 12);
        helper.assertTrue(helper.getBlockState(new BlockPos(3, 0, 4)).is(Blocks.LAVA), "a jet is no gale");
        helper.succeed();
    }

    // Red if: in BreathOfWind.twisting, the CONFUSION effect line is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void twistingWindStaggersEveryoneAround(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 6, 0f, 0f);
        LivingEntity a = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(4, 1, 6));
        LivingEntity b = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(10, 1, 6));
        cast(p, freshAirState(MasteryTier.ADEPT, BreathOfWind.ID), BreathOfWind.TWISTING, 0f);
        helper.runAfterDelay(strike(BreathOfWind.TWISTING) + 2, () -> {
            for (LivingEntity e : new LivingEntity[] {a, b}) {
                helper.assertTrue(e.hasEffect(MobEffects.CONFUSION) && e.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "staggered");
            }
            helper.succeed();
        });
    }

    // Red if: in BreathOfWind.amplify, the whistle and chime branches are swapped.
    @GameTest(template = "empty", batch = BATCH)
    public static void anAmplifiedWhistleIsHeard(GameTestHelper helper) {
        buildFloor(helper, Blocks.GRASS_BLOCK);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(10, 1, 9));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AirItems.BISON_WHISTLE.get()));
        cast(p, freshAirState(MasteryTier.ADEPT, BreathOfWind.ID), BreathOfWind.AMPLIFY, 0f);
        helper.runAfterDelay(strike(BreathOfWind.AMPLIFY) + 2, () -> {
            helper.assertTrue(cow.getPersistentData().contains(BisonWhistleItem.HEARD_KEY), "the animal reacted to the whistle (4A)");
            helper.succeed();
        });
    }
}
