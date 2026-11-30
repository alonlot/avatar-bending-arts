package com.avatarbending.verification.gearphoto;

import com.avatarbending.AvatarBending;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.GenericDirtMessageScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Dev-only evidence tool for gear lanes (excluded from the jar with the rest of
 * {@code verification/**}): photographs items, armor and blocks in a real client. Inert unless the
 * JVM gets {@code -Davatarbending.gearphoto=<scene file>}; in the cloud container pass it through
 * {@code JAVA_TOOL_OPTIONS} to {@code ./gradlew runClient} (see build_scripts/water/gear_photo.sh).
 *
 * <p>The client opens (or creates) the superflat creative world {@code gearphoto} and runs the scene
 * file line by line: {@code /command} runs on the integrated server as the player with op level 4;
 * {@code wait N} waits N client ticks; {@code shot NAME} saves {@code screenshots/NAME.png} under the
 * game directory; {@code hud on|off}; {@code view first|third|front}; {@code use on|off} (hold the use key, e.g. to
 * raise a shield); {@code quit}. Lines starting
 * with {@code #} are comments.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class GearPhoto {
    private static final String SCENE = System.getProperty("avatarbending.gearphoto", "").trim();
    private static final String WORLD = "gearphoto";

    private enum Phase { WAIT_TITLE, LOADING, RUNNING, DONE }

    private static Phase phase = Phase.WAIT_TITLE;
    private static int counter;
    private static int wait;
    private static int line;
    private static List<String> script;

    private GearPhoto() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (SCENE.isEmpty() || event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        try {
            switch (phase) {
                case WAIT_TITLE -> {
                    if (mc.screen instanceof TitleScreen && mc.getOverlay() == null && ++counter > 20) {
                        script = load();
                        openWorld(mc);
                        counter = 0;
                        phase = Phase.LOADING;
                    }
                }
                case LOADING -> {
                    if (mc.player != null && mc.level != null && mc.screen == null && ++counter > 60) {
                        phase = Phase.RUNNING;
                    } else if (counter > 20 * 600) {
                        quit(mc, "world did not load");
                    }
                }
                case RUNNING -> step(mc);
                default -> { }
            }
        } catch (Exception e) {
            AvatarBending.LOGGER.error("[gearphoto] failed", e);
            quit(mc, e.toString());
        }
    }

    private static List<String> load() throws IOException {
        List<String> out = new ArrayList<>();
        for (String raw : Files.readAllLines(Path.of(SCENE), StandardCharsets.UTF_8)) {
            String s = raw.trim();
            if (!s.isEmpty() && !s.startsWith("#")) out.add(s);
        }
        AvatarBending.LOGGER.info("[gearphoto] scene {} has {} lines", SCENE, out.size());
        return out;
    }

    private static void step(Minecraft mc) {
        if (wait > 0) { wait--; return; }
        if (line >= script.size()) { quit(mc, null); return; }
        String s = script.get(line++);
        AvatarBending.LOGGER.info("[gearphoto] {}", s);
        if (s.startsWith("/")) {
            MinecraftServer server = mc.getSingleplayerServer();
            String command = s.substring(1);
            server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayers().get(0);
                server.getCommands().performPrefixedCommand(player.createCommandSourceStack().withPermission(4), command);
            });
            wait = 2;
        } else if (s.startsWith("wait ")) {
            wait = Integer.parseInt(s.substring(5).trim());
        } else if (s.startsWith("shot ")) {
            String name = s.substring(5).trim() + ".png";
            Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(),
                    msg -> AvatarBending.LOGGER.info("[gearphoto] {}", msg.getString()));
            wait = 2;
        } else if (s.startsWith("hud ")) {
            mc.options.hideGui = s.endsWith("off");
        } else if (s.startsWith("view ")) {
            mc.options.setCameraType(switch (s.substring(5).trim()) {
                case "third" -> CameraType.THIRD_PERSON_BACK;
                case "front" -> CameraType.THIRD_PERSON_FRONT;
                default -> CameraType.FIRST_PERSON;
            });
        } else if (s.startsWith("use ")) {
            // hold (or release) the use key, e.g. to raise a shield for a blocking-pose photo
            boolean down = s.endsWith("on");
            mc.options.keyUse.setDown(down);
            if (down) net.minecraft.client.KeyMapping.click(mc.options.keyUse.getKey());
        } else if (s.equals("quit")) {
            quit(mc, null);
        } else {
            AvatarBending.LOGGER.error("[gearphoto] unknown scene line: {}", s);
        }
    }

    private static void openWorld(Minecraft mc) {
        if (mc.getLevelSource().levelExists(WORLD)) {
            mc.createWorldOpenFlows().loadLevel(mc.screen, WORLD);
            return;
        }
        GameRules rules = new GameRules();
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
        LevelSettings settings = new LevelSettings(WORLD, GameType.CREATIVE, false, Difficulty.PEACEFUL, true,
                rules, WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(20261130L, false, false),
                registries -> registries.registryOrThrow(Registries.WORLD_PRESET)
                        .getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
    }

    private static void quit(Minecraft mc, String error) {
        if (phase == Phase.DONE) return;
        phase = Phase.DONE;
        if (error != null) AvatarBending.LOGGER.error("[gearphoto] giving up: {}", error);
        AvatarBending.LOGGER.info("[gearphoto] done; screenshots in {}", new File(mc.gameDirectory, "screenshots"));
        if (mc.level != null) {
            mc.level.disconnect();
            mc.clearLevel(new GenericDirtMessageScreen(Component.translatable("menu.savingLevel")));
        }
        mc.stop();
    }
}
