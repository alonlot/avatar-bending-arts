package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.air.AirAmbienceBlock;
import com.avatarbending.core.sound.AirCueTable;
import com.avatarbending.world.air.TempleSfx;
import com.avatarbending.world.air.TempleSfx.Moment;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Map;

/**
 * Spec 9: the temple's hero moments and ambience markers play the generated Air Nomad world cues
 * that lane-air registers ({@link AirCueTable} rows {@code world_*}, events
 * {@code avatarbending:air.world_*}); the assets themselves are lane-air's AirSoundAssetsTest.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirSoundGameTests {
    private AirSoundGameTests() {}

    private static SoundEvent event(GameTestHelper h, String cue) {
        String id = AirCueTable.row(cue).orElseThrow(() -> new IllegalStateException("no AirCueTable row " + cue)).eventId();
        ResourceLocation rl = new ResourceLocation(id);
        h.assertTrue(ForgeRegistries.SOUND_EVENTS.containsKey(rl), id + " is not a registered sound event");
        return ForgeRegistries.SOUND_EVENTS.getValue(rl);
    }

    // Break it: route DOOR_OPEN straight to the vanilla flute in TempleSfx.cue -> red.
    @GameTest(template = "empty", batch = "airsound")
    public static void theHeroMomentsAndAmbiencePlayTheWorldCues(GameTestHelper h) {
        Map<Moment, String> hero = Map.of(
                Moment.AWAKENING, "world_gates_awakening",
                Moment.GATE_SPIN, "world_gate_panels_spin_loop",
                Moment.DOOR_OPEN, "world_air_door_open",
                Moment.CHIMES, "world_chimes_ring",
                Moment.ANOINTING, "world_anointing_chimes",
                Moment.AIRBALL_GOAL, "world_airball_goal");
        for (var e : hero.entrySet()) {
            SoundEvent want = event(h, e.getValue());
            SoundEvent got = TempleSfx.cue(e.getKey()).event();
            h.assertTrue(got == want, e.getKey() + " must play " + want.getLocation() + ", plays " + got.getLocation());
        }
        h.assertTrue(TempleSfx.cue(Moment.DOOR_OPEN).volume() == TempleSfx.DOOR_OPEN_VOLUME,
                "the loud door cue plays at half volume");
        h.assertTrue(TempleSfx.ambientEvent(AirAmbienceBlock.Ambience.ZEPHYR_HUM) == event(h, "world_zephyr_yard_hum"),
                "the Zephyr Yard hums with its own loop");
        h.assertTrue(TempleSfx.ambientEvent(AirAmbienceBlock.Ambience.WIND_HALLWAY) == event(h, "world_wind_hallway_loop"),
                "the wind hallways play theirs");
        for (Moment m : Moment.values()) h.assertTrue(TempleSfx.cue(m) != null, m + " plays something");
        h.succeed();
    }
}
