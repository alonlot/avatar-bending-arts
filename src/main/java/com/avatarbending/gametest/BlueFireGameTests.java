package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.fire.FireProjectileConstruct;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Map;

import static com.avatarbending.gametest.AbilityGameTestSupport.FIRE_FISTS_ID;
import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.AbilityGameTestSupport.cast;
import static com.avatarbending.gametest.AbilityGameTestSupport.newNetworkedServerPlayer;
import static com.avatarbending.gametest.ProjectileGameTestSupport.projectilesOf;

/**
 * Fire is ORANGE by default at every tier; blue fire (Azula's trait) is an opt-in for MASTER
 * firebenders only, via {@code /bending bluefire <on|off>}. These tests drive the REAL commands
 * (through the server's command dispatcher, as an operator) and the REAL Fire Fists cast, so they
 * go red if the command, the persisted flag, {@code FirePassives.rampFor} or the damage bonus
 * drift apart. The pure rule itself is unit tested in {@code FirePassivesTest}.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class BlueFireGameTests {

    private BlueFireGameTests() {}

    /** Runs a {@code /bending ...} command as {@code player} with operator permission. */
    private static int run(GameTestHelper helper, ServerPlayer player, String command) {
        var source = player.createCommandSourceStack().withPermission(2);
        return helper.getLevel().getServer().getCommands().performPrefixedCommand(source, command);
    }

    private static BenderData dataOf(ServerPlayer player) {
        return BenderData.of(player).orElseThrow(() -> new IllegalStateException("no bender data"));
    }

    private static BenderState stateOf(ServerPlayer player) {
        return dataOf(player).state();
    }

    /** Lets the same state cast again at once: the first cast spent chi and started the cooldown. */
    private static void refresh(BenderState state) {
        state.cooldowns().restore(Map.of());
        state.chi().setAbsolute(state.chi().getMax());
    }

    // ------------------------------------------------------------------
    // An awakened master throws ORANGE fire; after /bending bluefire on, BLUE with the bonus;
    // after off, orange again. Red if the ramp ignores the flag (the original bug: every master
    // was blue) or ignores the tier/flag combination.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "bluefire")
    public static void anAwakenedMastersFireFistsIsOrangeUntilTheyOptInToBlueFire(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer player = newNetworkedServerPlayer(helper);
        BlockPos abs = helper.absolutePos(new BlockPos(2, 1, 2));
        player.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, 0f, 0f);

        helper.assertTrue(run(helper, player, "bending awaken fire") == 1, "setup: awaken fire must succeed");
        helper.assertTrue(run(helper, player, "bending learn fire_fists") == 1, "setup: learn must succeed");
        BenderState state = stateOf(player);
        helper.assertTrue(state.getTier() == MasteryTier.MASTER && state.getElement() == Element.FIRE,
                "setup: /bending awaken makes a Master firebender");
        helper.assertFalse(state.isBlueFireEnabled(), "blue fire must be OFF by default after awakening");

        // 1) Default: orange.
        helper.assertTrue(cast(player, state, FIRE_FISTS_ID, 0f), "setup: the first cast must be accepted");
        List<FireProjectileConstruct> first = projectilesOf(helper, player);
        helper.assertTrue(first.size() == 1, "one fireball per cast, got " + first.size());
        FireProjectileConstruct.Params orange = first.get(0).params();
        helper.assertTrue(orange.ramp() == VfxRamp.FIRE,
                "an awakened master with no opt-in throws ORANGE fire, got " + orange.ramp());
        first.get(0).discard();

        // 2) Opt in through the real command: blue, and 30% harder.
        helper.assertTrue(run(helper, player, "bending bluefire on") == 1, "bluefire on must succeed for a master");
        helper.assertTrue(state.isBlueFireEnabled(), "the command must set the persisted flag");
        refresh(state);
        helper.assertTrue(cast(player, state, FIRE_FISTS_ID, 0f), "setup: the second cast must be accepted");
        List<FireProjectileConstruct> second = projectilesOf(helper, player);
        helper.assertTrue(second.size() == 1, "one fireball per cast, got " + second.size());
        FireProjectileConstruct.Params blue = second.get(0).params();
        helper.assertTrue(blue.ramp() == VfxRamp.BLUE_FIRE,
                "after /bending bluefire on the same master throws BLUE fire, got " + blue.ramp());
        helper.assertTrue(orange.damage() > 0f, "setup: the test world must not be in a solar eclipse");
        helper.assertTrue(Math.abs(blue.damage() / orange.damage() - 1.3f) < 0.001f,
                "blue fire adds exactly the 30% bonus (orange " + orange.damage() + ", blue " + blue.damage() + ")");
        second.get(0).discard();

        // 3) Opt out again: orange.
        helper.assertTrue(run(helper, player, "bending bluefire off") == 1, "bluefire off must succeed");
        refresh(state);
        helper.assertTrue(cast(player, state, FIRE_FISTS_ID, 0f), "setup: the third cast must be accepted");
        List<FireProjectileConstruct> third = projectilesOf(helper, player);
        helper.assertTrue(third.size() == 1 && third.get(0).params().ramp() == VfxRamp.FIRE,
                "after /bending bluefire off the fire is orange again");
        third.get(0).discard();
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // The command refuses non-firebenders and anyone below MASTER, and leaves the flag false.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "bluefire")
    public static void bluefireIsRefusedForNonFirebendersAndBelowMaster(GameTestHelper helper) {
        ServerPlayer nonBender = newNetworkedServerPlayer(helper);
        helper.assertTrue(run(helper, nonBender, "bending bluefire on") == 0, "a non-bender must be refused");
        helper.assertFalse(stateOf(nonBender).isBlueFireEnabled(), "a refused command must not set the flag");

        ServerPlayer waterMaster = newNetworkedServerPlayer(helper);
        run(helper, waterMaster, "bending awaken water");
        helper.assertTrue(run(helper, waterMaster, "bending bluefire on") == 0, "a waterbender must be refused");
        helper.assertFalse(stateOf(waterMaster).isBlueFireEnabled(), "a refused command must not set the flag");

        ServerPlayer adept = newNetworkedServerPlayer(helper);
        run(helper, adept, "bending awaken fire");
        stateOf(adept).setTier(MasteryTier.ADEPT);
        helper.assertTrue(run(helper, adept, "bending bluefire on") == 0, "an Adept firebender must be refused");
        helper.assertFalse(stateOf(adept).isBlueFireEnabled(), "a refused command must not set the flag");

        ServerPlayer master = newNetworkedServerPlayer(helper);
        run(helper, master, "bending awaken fire");
        helper.assertTrue(run(helper, master, "bending bluefire sideways") == 0, "an unknown argument must be refused");
        helper.assertFalse(stateOf(master).isBlueFireEnabled(), "a refused command must not set the flag");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // The flag is part of the player's persisted data: it survives the real BenderData NBT
    // round trip (death clone, relog), and a tag from an old save (no field) loads as false.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "bluefire")
    public static void theBlueFireFlagSurvivesThePlayersNbtAndOldSavesLoadOrange(GameTestHelper helper) {
        ServerPlayer player = newNetworkedServerPlayer(helper);
        run(helper, player, "bending awaken fire");
        run(helper, player, "bending bluefire on");
        BenderData data = dataOf(player);
        CompoundTag saved = data.serializeNBT();
        helper.assertTrue(saved.contains("blueFire") && saved.getBoolean("blueFire"), "the flag must be written to NBT");

        ServerPlayer reborn = newNetworkedServerPlayer(helper);
        dataOf(reborn).deserializeNBT(saved);
        helper.assertTrue(stateOf(reborn).isBlueFireEnabled(), "the flag must survive an NBT round trip");

        CompoundTag old = saved.copy();
        old.remove("blueFire");
        dataOf(reborn).deserializeNBT(old);
        helper.assertFalse(stateOf(reborn).isBlueFireEnabled(), "an old save without the field must load as false");
        helper.succeed();
    }
}
