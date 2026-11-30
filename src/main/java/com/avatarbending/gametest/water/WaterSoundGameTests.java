package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.water.WaterSoundCues;
import com.avatarbending.core.water.WaterSoundCatalog;
import com.avatarbending.registry.WaterSounds;
import com.avatarbending.sound.water.WaterSoundPlayer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Plan B Task 1 / Task 14: every registered water sound event resolves in the live registry, every
 * {@code WaterSoundCues.Cue} (the ids ability code already plays) resolves to its mod event and never to the
 * vanilla fallback, every event reference in the water entries of sounds.json names a registered event,
 * and the server-side players resolve every cue, layer and family beat without throwing.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterSoundGameTests {
    private WaterSoundGameTests() {}

    @GameTest(template = "empty")
    public static void everyRegisteredWaterSoundEventResolves(GameTestHelper helper) {
        helper.assertTrue(WaterSounds.all().size() == WaterSoundCatalog.all().size(),
                "WaterSounds must register exactly the catalog, got " + WaterSounds.all().size());
        for (Map.Entry<String, RegistryObject<SoundEvent>> e : WaterSounds.all().entrySet()) {
            ResourceLocation id = WaterSounds.id(e.getKey());
            helper.assertTrue(ForgeRegistries.SOUND_EVENTS.containsKey(id), id + " is not registered");
            SoundEvent event = e.getValue().get();
            helper.assertTrue(event == ForgeRegistries.SOUND_EVENTS.getValue(id), id + " resolves to another event");
            helper.assertTrue(event == WaterSounds.get(e.getKey()), "WaterSounds.get(" + e.getKey() + ")");
            helper.assertTrue(id.equals(event.getLocation()), id + " has location " + event.getLocation());
        }
        helper.assertTrue(WaterSounds.FULL_MOON.get().getLocation().getPath().equals("water.full_moon"), "full moon hero");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everyWaterSoundCueResolvesToAModEvent(GameTestHelper helper) {
        for (WaterSoundCues.Cue cue : WaterSoundCues.Cue.values()) {
            SoundEvent event = WaterSoundCues.resolve(cue);
            helper.assertTrue(event.getLocation().equals(cue.id()),
                    cue + " must resolve to " + cue.id() + ", got " + event.getLocation());
        }
        for (String root : WaterSoundCatalog.FAMILIES) {
            for (String phase : WaterSoundCatalog.PHASES) {
                ResourceLocation id = WaterSounds.id(WaterSoundCatalog.familyCue(root, phase));
                helper.assertTrue(WaterSoundCues.resolveOr(id, null) != null, "playFamily would fall back for " + id);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everyEventReferencedByWaterSoundsJsonExists(GameTestHelper helper) {
        JsonObject json = JsonParser.parseString(readResource("/assets/avatarbending/sounds.json")).getAsJsonObject();
        int checked = 0;
        for (String key : json.keySet()) {
            if (!key.startsWith("water.")) continue;
            for (JsonElement s : json.getAsJsonObject(key).getAsJsonArray("sounds")) {
                JsonObject sound = s.getAsJsonObject();
                if (!sound.has("type") || !"event".equals(sound.get("type").getAsString())) continue;
                ResourceLocation id = new ResourceLocation(sound.get("name").getAsString());
                helper.assertTrue(ForgeRegistries.SOUND_EVENTS.containsKey(id), key + " references unregistered " + id);
                checked++;
            }
        }
        helper.assertTrue(checked == WaterSoundCatalog.HERO_REFERENCES.size(),
                "expected one event reference per hero reference, found " + checked);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void soundPlayersResolveEveryCueLayerAndFamilyBeat(GameTestHelper helper) {
        BlockPos at = helper.absolutePos(new BlockPos(1, 1, 1));
        Vec3 v = Vec3.atCenterOf(at);
        for (String cue : WaterSoundCatalog.all()) {
            WaterSoundPlayer.play(helper.getLevel(), v.x, v.y, v.z, cue, 1.0f, 1.0f);
        }
        for (String root : WaterSoundCatalog.FAMILIES) {
            for (String phase : WaterSoundCatalog.PHASES) {
                WaterSoundCues.playFamily(helper.getLevel(), v, root, phase, 1.0f);
                WaterSoundPlayer.playFamily(helper.getLevel(), v.x, v.y, v.z, root, phase, 1.0f);
            }
        }
        // An unregistered family falls back to the phase's generic cue instead of throwing.
        WaterSoundCues.playFamily(helper.getLevel(), v, "not_a_family", "release", 1.0f);
        helper.assertTrue(WaterSoundCues.phaseFallback("loop") == WaterSoundCues.Cue.SPOUT_LOOP, "loop fallback");
        boolean threw = false;
        try {
            WaterSoundPlayer.play(helper.getLevel(), v.x, v.y, v.z, "water.not_a_cue", 1.0f, 1.0f);
        } catch (IllegalArgumentException expected) {
            threw = true;
        }
        helper.assertTrue(threw, "an unknown cue must throw, not play silence");
        helper.succeed();
    }

    static String readResource(String path) {
        try (InputStream in = WaterSoundGameTests.class.getResourceAsStream(path)) {
            if (in == null) throw new IllegalStateException("missing resource " + path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("could not read " + path, e);
        }
    }
}
