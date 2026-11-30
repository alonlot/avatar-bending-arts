package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.air.AirBlades;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.avatarbending.registry.AirItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.cast;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.caster;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.constructsOf;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.freshAirState;

/**
 * Plan 4B Task 22: Air Blades through the real AbilityCaster - a tap cuts only the first log in a
 * line while a full hold cuts through all three, the staff crescent cuts a three-wide row of planks,
 * the staff form without a staff is the ordinary blade (R4B-STAFF-FALLBACK), and the blade leaves on
 * the strike keyframe (R-AIR-STRIKE). Casters are detached (yaw 0 faces +Z, feet y = 1, eye y = 2.62,
 * the blade flies at y = 2); every test names the production line that turns it red.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirBladesGameTests {
    private static final String BATCH = "AirBladesGameTests";

    private AirBladesGameTests() {}

    private static int strike(String id) {
        Abilities.bootstrap();
        return Abilities.ANIMATIONS.strikeTicks(id);
    }

    private static void logs(GameTestHelper h, int x) {
        for (int z = 4; z <= 6; z++) h.setBlock(new BlockPos(x, 2, z), Blocks.OAK_LOG);
    }

    // Red if: AirBlades.blade's `.editBudget(staffForm ? 3 * rows : rows)` becomes `.editBudget(1)` (the hold no longer cuts through).
    @GameTest(template = "empty", batch = BATCH)
    public static void aTapCutsOneLogAndAFullChargeCutsThrough(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        logs(helper, 3);
        logs(helper, 11);
        ServerPlayer tap = caster(helper, 3, 1, 1, 0f, 0f);
        ServerPlayer full = caster(helper, 11, 1, 1, 0f, 0f);
        helper.assertTrue(cast(tap, freshAirState(MasteryTier.ADEPT, AirBlades.ID), AirBlades.ID, 0f), "a tap is accepted");
        helper.assertTrue(cast(full, freshAirState(MasteryTier.ADEPT, AirBlades.ID), AirBlades.ID, 1f), "a full hold is accepted");
        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getBlockState(new BlockPos(3, 2, 4)).isAir(), "the tap cuts the first log");
            helper.assertTrue(helper.getBlockState(new BlockPos(3, 2, 5)).is(Blocks.OAK_LOG), "...and only the first");
            for (int z = 4; z <= 6; z++) {
                helper.assertTrue(helper.getBlockState(new BlockPos(11, 2, z)).isAir(), "charged: cuts through at z=" + z);
            }
        });
    }

    // Red if: in AirProjectileConstruct.passThrough, the neighbour-cut loop (`for (int k = 1; k <= reach; k++) {...}`) is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void theStaffCrescentCutsAThreeWideRow(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        for (int x = 2; x <= 4; x++) helper.setBlock(new BlockPos(x, 2, 5), Blocks.OAK_PLANKS);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AirItems.AIRBENDER_STAFF.get()));
        helper.assertTrue(cast(p, freshAirState(MasteryTier.ADEPT, AirBlades.ID), AirBlades.STAFF, 0f), "modifier variant");
        helper.succeedWhen(() -> {
            for (int x = 2; x <= 4; x++) {
                helper.assertTrue(helper.getBlockState(new BlockPos(x, 2, 5)).isAir(), "three wide at x=" + x);
            }
        });
    }

    // Red if: AirBlades.launch's strike reads `boolean staffForm = staffVariant;` (no staff check).
    @GameTest(template = "empty", batch = BATCH)
    public static void withoutAStaffTheStaffFormIsTheOrdinaryBlade(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 1, 0f, 0f);
        int strike = strike(AirBlades.STAFF);
        cast(p, freshAirState(MasteryTier.ADEPT, AirBlades.ID), AirBlades.STAFF, 0f);
        helper.runAfterDelay(strike + 1, () -> {
            var out = constructsOf(helper, p, AirProjectileConstruct.class);
            helper.assertTrue(out.size() == 1, "one blade in flight");
            AirProjectileConstruct.Params blade = out.get(0).params();
            helper.assertTrue(blade.halfWidth() < 0.5f && !blade.pierce(), "R4B-STAFF-FALLBACK: the thin, non-piercing blade");
            helper.succeed();
        });
    }

    // Red if: AirBlades.launch's c.atStrike(() -> {...}) runs its launch at once instead of on the strike.
    @GameTest(template = "empty", batch = BATCH)
    public static void theBladeLeavesOnTheStrikeKeyframe(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 1, 0f, 0f);
        int strike = strike(AirBlades.ID);
        helper.assertTrue(strike >= 2, "the knife-hand has an anticipation to see, " + strike);
        cast(p, freshAirState(MasteryTier.ADEPT, AirBlades.ID), AirBlades.ID, 0f);
        helper.runAfterDelay(strike - 1, () ->
                helper.assertTrue(constructsOf(helper, p, AirProjectileConstruct.class).isEmpty(), "nothing before the strike"));
        helper.runAfterDelay(strike + 1, () -> {
            var out = constructsOf(helper, p, AirProjectileConstruct.class);
            helper.assertTrue(out.size() == 1 && out.get(0).params().shape() == AirProjectileConstruct.Shape.BLADE,
                    "one blade in flight after it");
            helper.succeed();
        });
    }
}
