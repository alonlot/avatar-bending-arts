package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.GroundKind;
import com.avatarbending.core.earth.JingMeter;
import com.avatarbending.world.earth.EarthCastBus;
import com.avatarbending.world.earth.EarthPersistentFlags;
import com.avatarbending.world.earth.EarthPlayerTracker;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/**
 * Neutral jing and the tracker, driven through EarthPlayerTracker.tickPlayer — the exact method
 * the PlayerTickEvent subscriber calls. Detached players are not in the level's player list, so
 * vanilla never ticks them; each call here is one simulated server tick.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthTrackerGameTests {
    private EarthTrackerGameTests() {}

    private static void fill(ServerPlayer p) {
        for (int i = 0; i < JingMeter.TICKS_TO_FULL + 2; i++) EarthPlayerTracker.tickPlayer(p);
    }

    @GameTest(template = "empty", batch = "earth_tracker")
    public static void standingStillFillsJingAndCachesGround(GameTestHelper helper) {
        EarthTestPlayers.floor(helper, Blocks.STONE);
        ServerPlayer p = EarthTestPlayers.earthbender(helper, 3, 1, 3, false);
        fill(p);
        helper.assertTrue(EarthPlayerTracker.jing(p).full(), "100+ still ticks must fill Jing, value="
                + EarthPlayerTracker.jing(p).value());
        helper.assertTrue(EarthPlayerTracker.ground(p).kind() == GroundKind.NATURAL, "ground must be cached");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_tracker")
    public static void fleeingFromAHostileDrainsJingAndDoublesCost(GameTestHelper helper) {
        EarthTestPlayers.floor(helper, Blocks.STONE);
        helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 1, 1));
        ServerPlayer p = EarthTestPlayers.earthbender(helper, 3, 1, 3, false);
        fill(p);
        double x = p.getX(), y = p.getY(), z = p.getZ();

        for (int i = 1; i <= 6; i++) {           // straight away from the zombie (+z)
            p.moveTo(x, y, z + 0.25 * i, 0f, 0f);
            EarthPlayerTracker.tickPlayer(p);
        }
        JingMeter jing = EarthPlayerTracker.jing(p);
        helper.assertTrue(jing.fleeing(), "running straight away from a zombie is fleeing");
        helper.assertTrue(jing.value() == 0f, "fleeing must drain Jing to zero, was " + jing.value());
        helper.assertTrue(jing.costMultiplier() == JingMeter.FLEEING_COST_MULTIPLIER, "fleeing doubles cost");

        double z2 = z + 1.5;
        for (int i = 1; i <= 6; i++) {           // sideways: not fleeing
            p.moveTo(x + 0.25 * i, y, z2, 0f, 0f);
            EarthPlayerTracker.tickPlayer(p);
        }
        helper.assertTrue(!jing.fleeing() && jing.costMultiplier() == 1f, "strafing is not fleeing");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_tracker")
    public static void aTeleportAwayFromAHostileIsNotFleeing(GameTestHelper helper) {
        EarthTestPlayers.floor(helper, Blocks.STONE);
        helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 1, 0));
        ServerPlayer p = EarthTestPlayers.earthbender(helper, 3, 1, 3, false);
        fill(p);
        // 8 blocks straight away from the zombie (+z) in one tick: still within the 16 block threat radius.
        p.moveTo(p.getX(), p.getY(), p.getZ() + 8.5, 0f, 0f);
        EarthPlayerTracker.tickPlayer(p);
        helper.assertTrue(!EarthPlayerTracker.jing(p).fleeing(), "a one-tick jump is a teleport, not a flight");
        helper.assertTrue(EarthPlayerTracker.jing(p).value() > 0.9f,
                "a teleport must not empty a full Jing meter, was " + EarthPlayerTracker.jing(p).value());
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_tracker")
    public static void deathEmptiesJing(GameTestHelper helper) {
        EarthTestPlayers.floor(helper, Blocks.STONE);
        ServerPlayer p = EarthTestPlayers.earthbender(helper, 3, 1, 3, false);
        fill(p);
        helper.assertTrue(EarthPlayerTracker.jing(p).full(), "precondition: full Jing");
        p.setHealth(0f);
        EarthPlayerTracker.tickPlayer(p);
        helper.assertTrue(EarthPlayerTracker.jing(p).value() == 0f, "a dead player's Jing must be emptied");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_tracker")
    public static void attackingInterruptsJing(GameTestHelper helper) {
        EarthTestPlayers.floor(helper, Blocks.STONE);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(6, 1, 6));
        ServerPlayer p = EarthTestPlayers.earthbender(helper, 3, 1, 3, false);
        fill(p);
        MinecraftForge.EVENT_BUS.post(new AttackEntityEvent(p, zombie)); // real bus -> real subscriber
        helper.assertTrue(EarthPlayerTracker.jing(p).value() == 0f, "an attack must empty the Jing meter");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_tracker")
    public static void aSuccessfulCastInterruptsJing(GameTestHelper helper) {
        EarthTestPlayers.floor(helper, Blocks.STONE);
        ServerPlayer p = EarthTestPlayers.earthbender(helper, 3, 1, 3, false);
        fill(p);
        EarthCastBus.fire(p, "avatarbending:earth_fists");
        helper.assertTrue(EarthPlayerTracker.jing(p).value() == 0f, "a cast must empty the Jing meter");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_tracker")
    public static void logoutAndNonEarthbendersDropState(GameTestHelper helper) {
        EarthTestPlayers.floor(helper, Blocks.STONE);
        ServerPlayer p = EarthTestPlayers.earthbender(helper, 3, 1, 3, false);
        fill(p);
        // Called directly rather than posted: posting a logout event would also reach every other
        // mod's logout listener for a player that never logged in.
        EarthPlayerTracker.onLogout(new PlayerEvent.PlayerLoggedOutEvent(p));
        helper.assertTrue(EarthPlayerTracker.jing(p).value() == 0f, "logout must clear tracker state");

        ServerPlayer fire = EarthTestPlayers.firebender(helper, 5, 1, 5);
        fill(fire);
        helper.assertTrue(EarthPlayerTracker.jing(fire).value() == 0f, "non-earthbenders are not tracked");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_tracker")
    public static void blindBanditFlagSurvivesSaveAndLoad(GameTestHelper helper) {
        ServerPlayer p = EarthTestPlayers.earthbender(helper, 3, 1, 3, false);
        helper.assertTrue(!EarthPersistentFlags.blindBandit(p), "flag must default to false");
        EarthPersistentFlags.setBlindBandit(p, true);
        CompoundTag saved = p.saveWithoutId(new CompoundTag());
        helper.assertTrue(saved.getCompound("ForgeData").getCompound(Player.PERSISTED_NBT_TAG)
                        .getCompound(EarthPersistentFlags.KEY).getBoolean(EarthPersistentFlags.BLIND_BANDIT),
                "the flag must live under ForgeData/PlayerPersisted, not the root ForgeData (lost on death)");
        helper.assertTrue(p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG)
                        .getCompound(EarthPersistentFlags.KEY).getBoolean(EarthPersistentFlags.BLIND_BANDIT),
                "live persistent data must hold the flag under PERSISTED_NBT_TAG");

        var level = helper.getLevel();
        ServerPlayer reloaded = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "earth-test"));
        reloaded.load(saved);
        helper.assertTrue(EarthPersistentFlags.blindBandit(reloaded), "Blind Bandit flag must persist through NBT");
        helper.succeed();
    }
}
