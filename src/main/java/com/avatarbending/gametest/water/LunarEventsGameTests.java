package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.LunarEvents;
import com.avatarbending.core.water.LunarWatch;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

/** Plan A Task 11: lunar announcements reach water benders only; the full-moon cue resolves. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class LunarEventsGameTests {

    private LunarEventsGameTests() {}

    @GameTest(template = "empty")
    public static void lunarAnnouncementsReachOnlyWaterBenders(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        ServerPlayer waterBender = WaterTestPlayers.networked(helper);
        WaterTestPlayers.makeBender(waterBender, Element.WATER, MasteryTier.NOVICE);
        ServerPlayer fireBender = WaterTestPlayers.networked(helper);
        WaterTestPlayers.makeBender(fireBender, Element.FIRE, MasteryTier.NOVICE);
        ServerPlayer nonBender = WaterTestPlayers.networked(helper);
        List<ServerPlayer> everyone = List.of(waterBender, fireBender, nonBender);

        for (LunarWatch.Event event : LunarWatch.Event.values()) {
            int notified = LunarEvents.announce(everyone, event);
            helper.assertTrue(notified == 1,
                    event + " must reach exactly the one water bender, reached " + notified);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fullMoonSoundResolvesToARegisteredEvent(GameTestHelper helper) {
        SoundEvent sound = LunarEvents.fullMoonSound();
        helper.assertTrue(sound != null, "fullMoonSound() must never be null");
        helper.assertTrue(ForgeRegistries.SOUND_EVENTS.getKey(sound) != null,
                "fullMoonSound() must be a registered sound event (Plan B's water.full_moon, "
                        + "or the vanilla amethyst chime before Plan B lands)");
        helper.succeed();
    }

    /** First observation after start fires nothing; a phase change fires exactly once. */
    @GameTest(template = "empty")
    public static void firstObservationFiresNothingAndChangeFiresOnce(GameTestHelper helper) {
        ResourceKey<Level> dim = ResourceKey.create(Registries.DIMENSION,
                new ResourceLocation(AvatarBending.MODID, "lunar_events_test"));
        LunarEvents.forget(dim);
        try {
            LunarWatch.Phase day = new LunarWatch.Phase(false, false);
            LunarWatch.Phase fullMoon = new LunarWatch.Phase(true, false);
            LunarWatch.Phase eclipse = new LunarWatch.Phase(true, true);

            helper.assertTrue(LunarEvents.observe(dim, fullMoon).isEmpty(),
                    "the first observation after start must fire nothing, even mid full moon");
            helper.assertTrue(LunarEvents.observe(dim, fullMoon).isEmpty(),
                    "an unchanged phase must fire nothing");
            helper.assertTrue(LunarEvents.observe(dim, day).isEmpty(),
                    "the moon setting is not an announced event");
            List<LunarWatch.Event> rise = LunarEvents.observe(dim, fullMoon);
            helper.assertTrue(rise.equals(List.of(LunarWatch.Event.FULL_MOON_RISE)),
                    "day -> full moon must fire FULL_MOON_RISE exactly once, got " + rise);
            helper.assertTrue(LunarEvents.observe(dim, fullMoon).isEmpty(),
                    "the full moon must not be re-announced on the next sample");
            List<LunarWatch.Event> start = LunarEvents.observe(dim, eclipse);
            helper.assertTrue(start.equals(List.of(LunarWatch.Event.ECLIPSE_START)),
                    "eclipse onset must fire ECLIPSE_START exactly once, got " + start);
            List<LunarWatch.Event> end = LunarEvents.observe(dim, fullMoon);
            helper.assertTrue(end.equals(List.of(LunarWatch.Event.ECLIPSE_END)),
                    "eclipse over must fire ECLIPSE_END exactly once, got " + end);
        } finally {
            LunarEvents.forget(dim);
        }
        helper.succeed();
    }
}
