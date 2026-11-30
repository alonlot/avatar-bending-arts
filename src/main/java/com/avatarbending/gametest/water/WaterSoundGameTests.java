package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.water.WaterSoundCatalog;
import com.avatarbending.sound.water.WaterSoundPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Task 1 of Phase 2 Plan B: every Water cue is a registered SoundEvent, every vanilla event a
 * Water composite points at really exists in 1.20.1, and the server-side player resolves every
 * cue (and every layer) without throwing.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterSoundGameTests {
    private static final Pattern NAME = Pattern.compile("\"name\"\\s*:\\s*\"([a-z0-9_.-]+):([a-z0-9_./-]+)\"");

    private WaterSoundGameTests() {}

    @GameTest(template = "empty")
    public static void everyCatalogCueIsRegistered(GameTestHelper helper) {
        for (String cue : WaterSoundCatalog.all()) {
            helper.assertTrue(ForgeRegistries.SOUND_EVENTS.containsKey(new ResourceLocation(AvatarBending.MODID, cue)),
                    "sound event avatarbending:" + cue + " is not registered");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everyEventReferencedBySoundsJsonExists(GameTestHelper helper) {
        String json = readResource("/assets/avatarbending/sounds.json");
        Matcher m = NAME.matcher(json);
        int checked = 0;
        while (m.find()) {
            String path = m.group(2);
            if (path.contains("/")) continue; // a sound file (namespace:folder/file), not an event
            ResourceLocation id = new ResourceLocation(m.group(1), path);
            helper.assertTrue(ForgeRegistries.SOUND_EVENTS.containsKey(id),
                    "sounds.json references an event that does not exist in 1.20.1: " + id);
            checked++;
        }
        helper.assertTrue(checked >= WaterSoundCatalog.all().size(),
                "expected at least one event reference per water cue, found " + checked);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void soundPlayerResolvesEveryCueAndLayer(GameTestHelper helper) {
        BlockPos at = helper.absolutePos(new BlockPos(1, 1, 1));
        for (String cue : WaterSoundCatalog.all()) {
            WaterSoundPlayer.play(helper.getLevel(), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, cue, 1.0f, 1.0f);
        }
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
