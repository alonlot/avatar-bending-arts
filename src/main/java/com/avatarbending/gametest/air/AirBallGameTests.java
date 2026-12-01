package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.air.AirBall;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.avatarbending.registry.AirItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.cast;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.caster;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.constructsOf;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.freshAirState;

/**
 * Plan 4B Task 10: Air Ball through the real AbilityCaster - the thrown ball (knockback and
 * off-balance; held: larger, slower), the levitation of a small creature, the R4B-LEVITATE-SMALL
 * refusal of a person-sized mob, and the harmless fruit pie launch (R4B-PIE). Everything lands on the
 * release clip's strike keyframe (R-AIR-STRIKE). Casters are detached (yaw 0 faces +Z, feet y = 1,
 * eye y = 2.62); every test names the production line that turns it red.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirBallGameTests {
    private static final String BATCH = "AirBallGameTests";

    private AirBallGameTests() {}

    private static int strike(String id) {
        Abilities.bootstrap();
        return Abilities.ANIMATIONS.strikeTicks(id);
    }

    private static List<AirProjectileConstruct> balls(GameTestHelper helper, ServerPlayer p) {
        return constructsOf(helper, p, AirProjectileConstruct.class);
    }

    // Red if: AirBall.ball's .offBalance(30 + Math.round(30f * p)) is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void theBallKnocksBackAndThrowsOffBalance(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 2, 1, 1, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 6));
        double z0 = husk.getZ();
        helper.assertTrue(cast(p, freshAirState(MasteryTier.NOVICE, AirBall.ID), AirBall.ID, 0f), "a tap is accepted");
        helper.succeedWhen(() -> {
            helper.assertTrue(husk.getZ() > z0 + 0.3, "knocked back, z " + husk.getZ());
            helper.assertTrue(husk.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "off-balance (spec 2)");
        });
    }

    // Red if: AirBall.ball's .speed(1.2 - 0.5 * p) becomes .speed(1.2) (a hold is no slower).
    @GameTest(template = "empty", batch = BATCH)
    public static void aHeldBallIsLargerSlowerAndHeavier(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer tap = caster(helper, 2, 1, 1, 0f, 0f);
        ServerPlayer held = caster(helper, 10, 1, 1, 0f, 0f);
        cast(tap, freshAirState(MasteryTier.NOVICE, AirBall.ID), AirBall.ID, 0f);
        cast(held, freshAirState(MasteryTier.NOVICE, AirBall.ID), AirBall.ID, 1f);
        helper.succeedWhen(() -> {
            helper.assertTrue(balls(helper, tap).size() == 1 && balls(helper, held).size() == 1, "both in flight");
            var a = balls(helper, tap).get(0).params();
            var b = balls(helper, held).get(0).params();
            helper.assertTrue(a.shape() == AirProjectileConstruct.Shape.BALL && b.shape() == AirProjectileConstruct.Shape.BALL,
                    "both are balls of air");
            helper.assertTrue(b.halfWidth() > a.halfWidth(), "larger");
            helper.assertTrue(b.speed() < a.speed(), "slower");
            helper.assertTrue(b.damage() > a.damage() && b.knockback() > a.knockback(), "heavier");
        });
    }

    // Red if: AirBall.levitate's `if (load != null) sphere.carry(load);` is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void levitateCarriesASmallCreatureInsideTheBall(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 2, 1, 1, 0f, 0f);
        Chicken chicken = helper.spawnWithNoFreeWill(EntityType.CHICKEN, new BlockPos(2, 2, 3));
        chicken.setNoGravity(true); // keep it on the look line until the ball takes it
        double z0 = chicken.getZ();
        helper.assertTrue(cast(p, freshAirState(MasteryTier.NOVICE, AirBall.ID), AirBall.LEVITATE, 0f), "modifier variant");
        helper.runAfterDelay(strike(AirBall.LEVITATE) + 12, () -> {
            helper.assertTrue(chicken.getZ() > z0 + 2.0, "the chicken rides the ball forward, z " + chicken.getZ());
            helper.assertTrue(chicken.getHealth() == chicken.getMaxHealth(), "a carry, not a hit");
            helper.succeed();
        });
    }

    // Red if: AirProjectileConstruct.constructTick's hover branch (carryRun >= AirBall.CARRY_RUN -> hoverTick) is deleted:
    // the sphere would fly on, drop its load at the end of its range and never hold it up.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 160)
    public static void levitateHoldsTheLoadUpInPlaceForSeveralSeconds(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 2, 1, 1, 0f, 0f);
        Chicken chicken = helper.spawnWithNoFreeWill(EntityType.CHICKEN, new BlockPos(2, 2, 3));
        chicken.setNoGravity(true);
        helper.assertTrue(cast(p, freshAirState(MasteryTier.NOVICE, AirBall.ID), AirBall.LEVITATE, 0f), "modifier variant");
        int strike = strike(AirBall.LEVITATE);
        double[] early = new double[3];
        helper.runAfterDelay(strike + 12, () -> {
            early[0] = chicken.getX(); early[1] = chicken.getY(); early[2] = chicken.getZ();
            helper.assertTrue(balls(helper, p).size() == 1 && balls(helper, p).get(0).carriedEntity() == chicken,
                    "the sphere has it");
        });
        helper.runAfterDelay(strike + 55, () -> {
            helper.assertTrue(balls(helper, p).size() == 1 && balls(helper, p).get(0).carriedEntity() == chicken,
                    "still held about two seconds later");
            helper.assertTrue(Math.abs(chicken.getX() - early[0]) < 0.05 && Math.abs(chicken.getZ() - early[2]) < 0.05,
                    "it hangs in place, not flying on: z " + chicken.getZ() + " vs " + early[2]);
            helper.assertTrue(chicken.getY() > early[1] + 0.5, "and it has been lifted about a block, y " + chicken.getY()
                    + " vs " + early[1]);
        });
        helper.runAfterDelay(strike + 100, () -> {
            helper.assertTrue(balls(helper, p).isEmpty(), "the sphere has let go after the hover");
            helper.succeed();
        });
    }

    // Red if: AirBall.isSmall returns true (any size rides the ball).
    @GameTest(template = "empty", batch = BATCH)
    public static void aPersonSizedMobIsNeverLevitated(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 2, 1, 1, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 6));
        double z0 = husk.getZ();
        helper.assertTrue(cast(p, freshAirState(MasteryTier.NOVICE, AirBall.ID), AirBall.LEVITATE, 0f), "modifier variant");
        helper.runAfterDelay(strike(AirBall.LEVITATE) + 2, () -> {
            helper.assertTrue(balls(helper, p).size() == 1, "the sphere is in flight");
            helper.assertTrue(balls(helper, p).get(0).carriedEntity() == null, "it carries nothing (R4B-LEVITATE-SMALL)");
            helper.assertFalse(husk.isNoGravity(), "the husk was never lifted into the ball");
        });
        helper.runAfterDelay(strike(AirBall.LEVITATE) + 20, () -> {
            helper.assertTrue(husk.getZ() < z0 + 2.0, "only nudged by the gentle sphere, z " + husk.getZ());
            helper.succeed();
        });
    }

    // Red if: AirBall.levitation's .damage(0f) becomes .damage(3f).
    @GameTest(template = "empty", batch = BATCH)
    public static void aFruitPieInTheOffHandIsLaunchedHarmlessly(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 2, 1, 1, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 7));
        float h0 = husk.getHealth();
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(AirItems.FRUIT_PIE_ORANGE.get(), 2));
        BenderState s = freshAirState(MasteryTier.NOVICE, AirBall.ID);
        helper.assertTrue(cast(p, s, AirBall.LEVITATE, 0f), "modifier variant");
        int strike = strike(AirBall.LEVITATE);
        helper.runAfterDelay(strike + 2, () -> {
            helper.assertTrue(p.getOffhandItem().getCount() == 1, "exactly one pie leaves the hand");
            List<ItemEntity> pies = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                    new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(16), i -> i.getItem().is(AirItems.FRUIT_PIE_ORANGE.get()));
            helper.assertFalse(pies.isEmpty(), "the pie is in the air");
            helper.assertTrue(balls(helper, p).size() == 1 && pies.contains(balls(helper, p).get(0).carriedEntity()),
                    "riding inside the sphere");
        });
        helper.runAfterDelay(strike + 30, () -> {
            helper.assertTrue(husk.getHealth() == h0, "the fruit pie launch is harmless (spec 8)");
            helper.succeed();
        });
    }
}
