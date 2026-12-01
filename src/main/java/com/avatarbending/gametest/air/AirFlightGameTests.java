package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.air.AirClips;
import com.avatarbending.ability.air.AirFlight;
import com.avatarbending.core.air.AirData;
import com.avatarbending.core.air.AirState;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.caster;

/**
 * Plan 4B Task 26: unassisted flight (R-FLIGHT) - granted only at zero attachment in every canon sense
 * with all thirty-six tiers, lost the instant a valuable is carried; the flight pose shows on take-off
 * and clears on landing. Casters are detached survival players (yaw 0, feet y = 1).
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirFlightGameTests {
    private static final String BATCH = "AirFlightGameTests";

    private AirFlightGameTests() {}

    private static AirState air(ServerPlayer p) { return AirData.of(p).resolve().orElseThrow().state(); }

    // Red if: AirFlight.evaluate's `else AirMotion.revokeFloat(...)` branch is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void aTetherlessMasterMayFlyUntilAValuableIsPickedUp(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        AirState air = air(p);
        air.setClearedTierCount(AirState.TIER_COUNT); // all thirty-six tiers
        air.setAttachment(0f);                       // never killed: secondsSinceLastKill starts at the cap
        helper.assertTrue(AirFlight.evaluate(p), "zero attachment in every canon sense");
        helper.assertTrue(p.getAbilities().mayfly, "unassisted flight");
        p.getInventory().add(new ItemStack(Items.DIAMOND)); // a valuable (4A air_valuables)
        helper.assertFalse(AirFlight.evaluate(p), "the last earthly tether");
        helper.assertFalse(p.getAbilities().mayfly, "flight switches off at once");
        helper.succeed();
    }

    // Red if: AirLinks.canFlyUnassisted's predicate is replaced with true.
    @GameTest(template = "empty", batch = BATCH)
    public static void thirtyFiveTiersIsNotEnough(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        air(p).setClearedTierCount(AirState.TIER_COUNT - 1); // Aang passed thirty-five
        helper.assertFalse(AirFlight.evaluate(p), "R-FLIGHT needs all thirty-six");
        helper.assertFalse(p.getAbilities().mayfly, "no flight");
        helper.succeed();
    }

    // Red if: AirFlight.poses' FLIGHT_SHOWN.remove(...) (the landing RECOVER) is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void flyingShowsTheFlightPoseAndLandingClearsIt(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        air(p).setClearedTierCount(AirState.TIER_COUNT);
        AirFlight.evaluate(p);
        p.getAbilities().flying = true;
        AirFlight.poses(p);
        helper.assertTrue(AirFlight.isShowing(p, AirClips.FLIGHT_POSE), "LOOP broadcast on take-off");
        p.getAbilities().flying = false;
        AirFlight.poses(p);
        helper.assertFalse(AirFlight.isShowing(p, AirClips.FLIGHT_POSE), "RECOVER on landing");
        helper.succeed();
    }
}
