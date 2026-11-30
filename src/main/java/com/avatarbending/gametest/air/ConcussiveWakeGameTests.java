package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.air.AirChannels;
import com.avatarbending.ability.air.ConcussiveWake;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.air.AirProjectileConstruct;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.cast;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.caster;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.constructsOf;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.freshAirState;

/**
 * Plan 4B Task 23: Concussive Wake through the real AbilityCaster. The laps are walked by moving a
 * networked player round a circle while its hold is stamped and driving {@code AirChannels.tickPlayer};
 * the wake leaves on the release clip's strike keyframe. Every test names the line that turns it red.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class ConcussiveWakeGameTests {
    private static final String BATCH = "ConcussiveWakeGameTests";

    private ConcussiveWakeGameTests() {}

    private static int strike(String id) {
        Abilities.bootstrap();
        return Abilities.ANIMATIONS.strikeTicks(id);
    }

    private static List<AirProjectileConstruct> wakes(GameTestHelper helper, ServerPlayer p) {
        return constructsOf(helper, p, AirProjectileConstruct.class);
    }

    // Red if: ConcussiveWake.fire uses WakePower.of(0) instead of the consumed laps.
    @GameTest(template = "empty", batch = BATCH)
    public static void lapsWalkedDuringTheHoldMakeTheWakeStronger(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer still = caster(helper, 3, 1, 1, 0f, 0f);
        helper.assertTrue(cast(still, freshAirState(MasteryTier.ADEPT, ConcussiveWake.ID), ConcussiveWake.ID, 0f), "accepted");

        ServerPlayer walker = AirTestSupport.placedPlayer(helper, 11, 1, 6, 0f, 0f); // networked, as in AirChannelGameTests
        BenderState s = freshAirState(MasteryTier.ADEPT, ConcussiveWake.ID);
        s.stampChargeStart(ConcussiveWake.ID, walker.server.getTickCount());
        double cx = walker.getX(), cz = walker.getZ();
        for (int i = 0; i <= 125; i++) { // three Baguazhang laps of radius 2
            double a = 2 * Math.PI * i / 40.0;
            walker.moveTo(cx + 2 * Math.cos(a), walker.getY(), cz + 2 * Math.sin(a));
            AirChannels.tickPlayer(walker, s);
        }
        walker.moveTo(cx, walker.getY(), cz);
        helper.assertTrue(cast(walker, s, ConcussiveWake.ID, 0f), "accepted after the laps");
        helper.runAfterDelay(strike(ConcussiveWake.ID) + 2, () -> {
            helper.assertTrue(wakes(helper, still).size() == 1 && wakes(helper, walker).size() == 1, "both wakes in flight");
            float weak = wakes(helper, still).get(0).params().damage();
            float strong = wakes(helper, walker).get(0).params().damage();
            helper.assertTrue(strong > weak + 3f, "three laps make a far stronger wake (" + weak + " vs " + strong + ")");
            helper.succeed();
        });
    }

    // Red if: ConcussiveWake.wake builds the body wake with .pierce(false).
    @GameTest(template = "empty", batch = BATCH)
    public static void theBodyShapedWakeHitsEveryoneInItsPath(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        LivingEntity a = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 4));
        LivingEntity b = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 7));
        float ha = a.getHealth(), hb = b.getHealth();
        cast(p, freshAirState(MasteryTier.ADEPT, ConcussiveWake.ID), ConcussiveWake.ID, 0f);
        helper.succeedWhen(() -> helper.assertTrue(a.getHealth() < ha && b.getHealth() < hb, "piercing: both struck"));
    }

    // Red if: ConcussiveWake.fire launches at once instead of inside c.atStrike(...).
    @GameTest(template = "empty", batch = BATCH)
    public static void theWakeLeavesOnTheDoublePalmThrust(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        cast(p, freshAirState(MasteryTier.ADEPT, ConcussiveWake.ID), ConcussiveWake.WIDE, 0f);
        helper.assertTrue(wakes(helper, p).isEmpty(), "the full stop comes first");
        helper.runAfterDelay(strike(ConcussiveWake.WIDE) + 2, () -> {
            helper.assertTrue(wakes(helper, p).size() == 1, "then the thrust");
            helper.assertTrue(wakes(helper, p).get(0).params().halfWidth() >= ConcussiveWake.WIDE_HALF_WIDTH, "the wide wake");
            helper.succeed();
        });
    }
}
