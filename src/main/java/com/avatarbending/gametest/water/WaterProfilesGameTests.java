package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.water.WaterProfile;
import com.avatarbending.core.water.WaterProfiles;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** Plan A Task 8: WaterProfile survives death (the real ServerPlayer.restoreFrom) and saving. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterProfilesGameTests {

    private WaterProfilesGameTests() {}

    private static WaterProfile sample() {
        WaterProfile p = new WaterProfile();
        p.setBloodbender(true);
        p.setEclipseStrippedUntilDay(64L);
        p.setOasisBlessingUntil(5000L);
        p.setPushPullWindowUntil(7777L); // non-default, so losing it in toTag/fromTag fails the tests
        p.setIceDodgingMark("wise");
        p.setBetrothedTo(UUID.randomUUID());
        p.setWaterSkinGranted(true);
        return p;
    }

    @GameTest(template = "empty")
    public static void waterProfileSurvivesDeathClone(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        ServerPlayer beforeDeath = WaterTestPlayers.networked(helper);
        WaterProfile profile = sample();
        WaterProfiles.save(beforeDeath, profile);

        ServerPlayer respawned = WaterTestPlayers.networked(helper);
        helper.assertTrue(WaterProfiles.get(respawned).equals(new WaterProfile()),
                "setup: a fresh player must start with a default profile");

        respawned.restoreFrom(beforeDeath, false); // false = the death path of PlayerList.respawn

        WaterProfile after = WaterProfiles.get(respawned);
        helper.assertTrue(after.equals(profile),
                "the water profile must survive a death clone, expected " + profile + " got " + after);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void waterProfileIsWrittenIntoSavedPlayerData(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        ServerPlayer player = WaterTestPlayers.networked(helper);
        WaterProfile profile = sample();
        WaterProfiles.save(player, profile);

        CompoundTag saved = player.saveWithoutId(new CompoundTag());
        CompoundTag stored = saved.getCompound("ForgeData")
                .getCompound(Player.PERSISTED_NBT_TAG)
                .getCompound(WaterProfiles.KEY);

        helper.assertTrue(WaterProfiles.fromTag(stored).equals(profile),
                "the saved player NBT must carry the water profile under "
                        + "ForgeData/PlayerPersisted/" + WaterProfiles.KEY);
        helper.succeed();
    }

    /**
     * A field added to WaterProfile.write() later must also be persisted by WaterProfiles.toTag, or
     * it would silently reset on every death and relog. Every key write() produces (with the
     * optional betrothedTo present) must appear in the tag.
     */
    @GameTest(template = "empty")
    public static void everyWrittenKeyIsPersistedByToTag(GameTestHelper helper) {
        WaterProfile profile = sample();
        CompoundTag tag = WaterProfiles.toTag(profile);
        for (String key : profile.write().keySet()) {
            helper.assertTrue(tag.contains(key),
                    "WaterProfile.write() produces '" + key + "' but WaterProfiles.toTag does not persist it");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wronglyTypedTagsFallBackToDefaults(GameTestHelper helper) {
        CompoundTag tag = new CompoundTag();
        // Strings and ints where longs belong: getLong would coerce these to 0 / the int value
        // instead of the "unset" default of -1.
        tag.putString(WaterProfile.ECLIPSE_STRIPPED_UNTIL_DAY, "soon");
        tag.putInt(WaterProfile.OASIS_BLESSING_UNTIL, 99);
        tag.putString(WaterProfile.PUSH_PULL_WINDOW_UNTIL, "later");
        tag.putLong(WaterProfile.ICE_DODGING_MARK, 5L);
        tag.putString(WaterProfile.WATER_SKIN_GRANTED, "true");

        WaterProfile parsed = WaterProfiles.fromTag(tag);

        helper.assertTrue(parsed.equals(new WaterProfile()),
                "wrongly typed tags must fall back to the defaults, got " + parsed);
        helper.succeed();
    }
}
