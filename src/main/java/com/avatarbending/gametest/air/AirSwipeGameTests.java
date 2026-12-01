package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.air.AirSwipe;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.air.AirProjectileConstruct;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.cast;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.caster;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.constructsOf;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.freshAirState;

/**
 * Plan 4B Task 12: Air Swipe through the real AbilityCaster - the wide crescent strikes two targets
 * side by side and shears the flower in its path (gale slice), it turns an arrow it crosses into the
 * bender's, nothing leaves before the strike keyframe (R-AIR-STRIKE), and the redirect sends an arrow
 * back at its shooter. Casters are detached (yaw 0 faces +Z, feet y = 1, eye y = 2.62); every test
 * names the production line that turns it red.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirSwipeGameTests {
    private static final String BATCH = "AirSwipeGameTests";

    private AirSwipeGameTests() {}

    private static int strike(String id) {
        Abilities.bootstrap();
        return Abilities.ANIMATIONS.strikeTicks(id);
    }

    // Red if: AirSwipe.crescent's .size(halfWidth, 1.0f) becomes .size(0.2f, 1.0f) (a narrow packet).
    @GameTest(template = "empty", batch = BATCH)
    public static void theCrescentSweepsTwoTargetsAndShearsThePlantsInItsPath(GameTestHelper helper) {
        buildFloor(helper, Blocks.GRASS_BLOCK);
        ServerPlayer p = caster(helper, 7, 1, 1, 0f, 0f);
        LivingEntity a = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(6, 1, 6));
        LivingEntity b = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 1, 6));
        helper.setBlock(new BlockPos(7, 1, 4), Blocks.POPPY);
        float ha = a.getHealth(), hb = b.getHealth();
        helper.assertTrue(cast(p, freshAirState(MasteryTier.NOVICE, AirSwipe.ID), AirSwipe.ID, 0f), "a tap is accepted");
        helper.succeedWhen(() -> {
            helper.assertTrue(a.getHealth() < ha && b.getHealth() < hb, "the crescent is wide: both struck");
            helper.assertTrue(helper.getBlockState(new BlockPos(7, 1, 4)).isAir(), "gale slice shears the flower");
        });
    }

    // Red if: AirSwipe.crescent's .deflects(true) is deleted (the arrow is only pushed, never turned or taken).
    @GameTest(template = "empty", batch = BATCH)
    public static void theCrescentTurnsAnArrowItCrossesIntoTheBenders(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 1, 0f, 0f);
        Arrow arrow = new Arrow(helper.getLevel(), p.getX() - 0.6, p.getY() + 1.2, p.getZ() + 5.0);
        arrow.setNoGravity(true);
        arrow.setDeltaMovement(0.08, 0, 0); // drifting across the crescent's path
        helper.getLevel().addFreshEntity(arrow);
        cast(p, freshAirState(MasteryTier.NOVICE, AirSwipe.ID), AirSwipe.ID, 0f);
        helper.succeedWhen(() -> {
            helper.assertTrue(arrow.getDeltaMovement().z > 0.5, "sent along the crescent's heading, vz " + arrow.getDeltaMovement().z);
            helper.assertTrue(arrow.getOwner() == p, "and it is the bender's now");
        });
    }

    // Red if: AirSwipe.swipe's c.atStrike(() -> {...}) runs its launch at once instead of on the strike.
    @GameTest(template = "empty", batch = BATCH)
    public static void theCrescentLeavesOnTheStrikeKeyframe(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 1, 0f, 0f);
        int strike = strike(AirSwipe.ID);
        helper.assertTrue(strike >= 4, "the swipe has an anticipation to see, " + strike);
        cast(p, freshAirState(MasteryTier.NOVICE, AirSwipe.ID), AirSwipe.ID, 0f);
        helper.runAfterDelay(strike - 2, () ->
                helper.assertTrue(constructsOf(helper, p, AirProjectileConstruct.class).isEmpty(), "nothing before the strike"));
        helper.runAfterDelay(strike + 2, () -> {
            var out = constructsOf(helper, p, AirProjectileConstruct.class);
            helper.assertTrue(out.size() == 1 && out.get(0).params().shape() == AirProjectileConstruct.Shape.CRESCENT,
                    "one crescent in flight after it");
            helper.succeed();
        });
    }

    // Red if: in AirForce.returnToSender, `p.setOwner(bender);` is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void theRedirectSendsAnArrowBackAtItsShooter(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        LivingEntity shooter = helper.spawnWithNoFreeWill(EntityType.SKELETON, new BlockPos(3, 1, 10));
        Arrow arrow = new Arrow(helper.getLevel(), shooter);
        arrow.setPos(p.getX(), p.getEyeY(), p.getZ() + 6.0);
        arrow.setNoGravity(true);
        arrow.setDeltaMovement(0, 0, -0.3); // coming at the bender, slowly enough to meet the catch
        helper.getLevel().addFreshEntity(arrow);
        helper.assertTrue(cast(p, freshAirState(MasteryTier.NOVICE, AirSwipe.ID), AirSwipe.REDIRECT, 0f), "modifier variant");
        helper.succeedWhen(() -> {
            helper.assertTrue(arrow.getDeltaMovement().z > 0.5, "it flies back toward the skeleton, vz " + arrow.getDeltaMovement().z);
            helper.assertTrue(arrow.getOwner() == p, "and it is the bender's now");
        });
    }
}
