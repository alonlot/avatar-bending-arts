package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.air.DirectedFunnel;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.air.AirFunnelConstruct;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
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
 * Plan 4B Task 17: Directed Funnel through the real AbilityCaster. The funnel appears on the release
 * clip's strike keyframe; the funnel construct ticks with the level. Every test names the line that
 * turns it red.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class DirectedFunnelGameTests {
    private static final String BATCH = "DirectedFunnelGameTests";

    private DirectedFunnelGameTests() {}

    private static int strike(String id) {
        Abilities.bootstrap();
        return Abilities.ANIMATIONS.strikeTicks(id);
    }

    private static List<AirFunnelConstruct> funnels(GameTestHelper helper, ServerPlayer p) {
        return constructsOf(helper, p, AirFunnelConstruct.class);
    }

    // Red if: in AirFunnelConstruct.fire, the AirMotion.velocity(...) line for non-air entities is deleted.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 120)
    public static void anItemFedIntoTheFunnelIsFiredOutOfTheMuzzle(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        cast(p, freshAirState(MasteryTier.ADEPT, DirectedFunnel.ID), DirectedFunnel.ID, 0f);
        helper.assertTrue(funnels(helper, p).isEmpty(), "the hands shape it first");
        helper.runAfterDelay(strike(DirectedFunnel.ID) + 2, () -> {
            helper.assertTrue(funnels(helper, p).size() == 1, "one funnel after the strike");
            AirFunnelConstruct funnel = funnels(helper, p).get(0);
            Vec3 in = funnel.intake();
            ItemEntity coal = new ItemEntity(helper.getLevel(), in.x, in.y, in.z, new ItemStack(Items.COAL));
            coal.setDeltaMovement(Vec3.ZERO);
            helper.getLevel().addFreshEntity(coal);
            helper.succeedWhen(() -> helper.assertTrue(funnel.isLiveShot(coal)
                            && coal.getDeltaMovement().dot(funnel.axis()) > 1.0,
                    "the coal cannon fires it out of the muzzle along the barrel, v " + coal.getDeltaMovement()));
        });
    }

    // Red if: DirectedFunnel.place's loop discarding the bender's old funnels is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void oneFunnelAtATime(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, DirectedFunnel.ID);
        cast(p, s, DirectedFunnel.ID, 0f);
        helper.runAfterDelay(strike(DirectedFunnel.ID) + 2, () -> {
            s.cooldowns().clear();
            cast(p, s, DirectedFunnel.ID, 0f);
            helper.runAfterDelay(strike(DirectedFunnel.ID) + 2, () -> {
                helper.assertTrue(funnels(helper, p).size() == 1, "a new funnel replaces the old (R4B-FUNNEL-ONE)");
                helper.succeed();
            });
        });
    }

    // Red if: DirectedFunnel.aim's atStrike body (nearest(p).ifPresent(f -> f.aim(...))) is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void aimTurnsTheFunnelToWhereTheBenderLooks(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, DirectedFunnel.ID);
        cast(p, s, DirectedFunnel.ID, 0f);
        helper.runAfterDelay(strike(DirectedFunnel.ID) + 2, () -> {
            p.setYRot(-90f); // now looking +X
            cast(p, s, DirectedFunnel.AIM, 0f);
            helper.runAfterDelay(strike(DirectedFunnel.AIM) + 2, () -> {
                AirFunnelConstruct funnel = funnels(helper, p).get(0);
                helper.assertTrue(funnel.axis().x > 0.99, "the mouth follows the look, axis " + funnel.axis());
                helper.succeed();
            });
        });
    }

    // Red if: in DirectedFunnel.ReturningWindChannel.tick, the returnToSender loop is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void returningWindSendsArrowsBack(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        LivingEntity shooter = helper.spawnWithNoFreeWill(EntityType.SKELETON, new BlockPos(3, 1, 10));
        BenderState s = freshAirState(MasteryTier.ADEPT, DirectedFunnel.ID);
        cast(p, s, DirectedFunnel.RETURNING, 0f);
        tickChannels(p, s, strike(DirectedFunnel.RETURNING));
        Arrow arrow = new Arrow(helper.getLevel(), shooter);
        arrow.setPos(p.getX(), p.getY() + 1, p.getZ() + 2);
        arrow.setDeltaMovement(0, 0, -1.0);
        helper.getLevel().addFreshEntity(arrow);
        tickChannels(p, s, 1);
        helper.assertTrue(arrow.getDeltaMovement().z > 0.5 && arrow.getOwner() == p, "caught and sent back, now the bender's");
        helper.succeed();
    }
}
