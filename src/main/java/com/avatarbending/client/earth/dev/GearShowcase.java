package com.avatarbending.client.earth.dev;

import com.avatarbending.AvatarBending;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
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
import org.slf4j.Logger;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * Dev-only screenshot harness for equipment art. Completely inert unless the JVM system property
 * {@code avatarbending.gearShowcase} names a scene file; then, from the title screen, it creates a
 * fresh superflat creative world, runs the scene's directives and writes PNG shots into
 * {@code avatarbending.gearShowcaseOut}. Driven by {@code build_scripts/earth/gear_showcase.sh}.
 *
 * <p>Scene directives, one per line ({@code #} starts a comment):
 * {@code cmd <server command>}, {@code wait <client ticks>}, {@code frames <rendered frames>},
 * {@code camera first|third_back|third_front}, {@code hidegui true|false}, {@code fov <degrees>},
 * {@code slot <0-8>}, {@code use true|false} (hold / release the use key), {@code shot <name>},
 * {@code quit}.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class GearShowcase {
    private static final Logger LOG = LogUtils.getLogger();
    private static final String TAG = "[GearShowcase] ";
    private static final String SCENE = System.getProperty("avatarbending.gearShowcase");
    private static final String WORLD = "gear_showcase";
    /** Client ticks to let the world load and the first chunks compile before the first directive. */
    private static final int SETTLE_TICKS = 100;
    /** Upper bound on extra ticks spent waiting for chunk compilation before the scene or a shot. */
    private static final int CHUNK_WAIT_CAP = 400;

    private enum Stage { MENU, CREATING, SETTLING, RUNNING, DONE }

    private static Stage stage = Stage.MENU;
    private static List<String> lines;
    private static int cursor;
    private static int menuTicks;
    private static int ticks;          // client ticks in the current wait / settle
    private static int waitTicks;      // remaining ticks of a `wait`
    private static int frames;         // rendered frames since the last reset
    private static int waitFrames;     // frames a `frames` directive or a shot still needs
    private static String pendingShot;
    private static File outDir;

    private GearShowcase() {}

    private static boolean active() {
        return SCENE != null && !SCENE.isBlank();
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (!active() || event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        try {
            tick(mc);
        } catch (Exception e) {
            LOG.error(TAG + "failed; quitting", e);
            stage = Stage.DONE;
            mc.stop();
        }
    }

    private static void tick(Minecraft mc) throws IOException {
        switch (stage) {
            case MENU -> {
                if (mc.level != null || mc.getOverlay() != null || mc.screen == null) return;
                if (++menuTicks < 20) return;
                startWorld(mc);
            }
            case CREATING -> {
                if (mc.level != null && mc.player != null) {
                    LOG.info(TAG + "joined world; settling");
                    stage = Stage.SETTLING;
                    ticks = 0;
                    frames = 0;
                }
            }
            case SETTLING -> {
                ticks++;
                boolean chunks = mc.levelRenderer.hasRenderedAllChunks();
                if (ticks >= SETTLE_TICKS && frames >= 20 && (chunks || ticks >= SETTLE_TICKS + CHUNK_WAIT_CAP)) {
                    LOG.info(TAG + "settled after {} ticks / {} frames (all chunks: {})", ticks, frames, chunks);
                    stage = Stage.RUNNING;
                }
            }
            case RUNNING -> run(mc);
            case DONE -> { }
        }
    }

    private static void startWorld(Minecraft mc) throws IOException {
        lines = Files.readAllLines(Path.of(SCENE), StandardCharsets.UTF_8);
        String out = System.getProperty("avatarbending.gearShowcaseOut");
        outDir = out != null && !out.isBlank() ? new File(out) : new File(mc.gameDirectory, "screenshots/gear_showcase");
        Files.createDirectories(outDir.toPath());

        mc.options.pauseOnLostFocus = false;
        mc.options.onboardAccessibility = false;
        mc.options.tutorialStep = TutorialSteps.NONE;
        mc.options.renderDistance().set(6);
        mc.options.simulationDistance().set(6);
        mc.options.save();

        // Always a fresh world, so leftovers of an earlier scene never show up in the shots.
        Path saves = mc.gameDirectory.toPath().resolve("saves").resolve(WORLD);
        if (Files.exists(saves)) {
            try (Stream<Path> walk = Files.walk(saves)) {
                for (Path p : walk.sorted(Comparator.reverseOrder()).toList()) Files.delete(p);
            }
        }
        GameRules rules = new GameRules();
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
        rules.getRule(GameRules.RULE_SENDCOMMANDFEEDBACK).set(false, null);
        rules.getRule(GameRules.RULE_ANNOUNCE_ADVANCEMENTS).set(false, null);
        LevelSettings settings = new LevelSettings(WORLD, GameType.CREATIVE, false, Difficulty.PEACEFUL,
                true, rules, WorldDataConfiguration.DEFAULT);
        LOG.info(TAG + "creating superflat world '{}' for scene {} -> {}", WORLD, SCENE, outDir);
        stage = Stage.CREATING;
        mc.createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(0L, false, false),
                access -> access.registryOrThrow(Registries.WORLD_PRESET)
                        .getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
    }

    private static void run(Minecraft mc) {
        if (pendingShot != null) return;
        if (waitTicks > 0) {
            waitTicks--;
            return;
        }
        if (waitFrames > 0) return;
        while (cursor < lines.size()) {
            String raw = lines.get(cursor++).strip();
            if (raw.isEmpty() || raw.startsWith("#")) continue;
            int sp = raw.indexOf(' ');
            String op = (sp < 0 ? raw : raw.substring(0, sp)).toLowerCase(Locale.ROOT);
            String arg = sp < 0 ? "" : raw.substring(sp + 1).strip();
            LOG.info(TAG + "> {}", raw);
            switch (op) {
                case "cmd" -> command(mc, arg);
                case "wait" -> { waitTicks = Integer.parseInt(arg); return; }
                case "frames" -> { frames = 0; waitFrames = Integer.parseInt(arg); return; }
                case "camera" -> mc.options.setCameraType(switch (arg.toLowerCase(Locale.ROOT)) {
                    case "first" -> CameraType.FIRST_PERSON;
                    case "third_back" -> CameraType.THIRD_PERSON_BACK;
                    case "third_front" -> CameraType.THIRD_PERSON_FRONT;
                    default -> throw new IllegalArgumentException("camera " + arg);
                });
                case "hidegui" -> mc.options.hideGui = Boolean.parseBoolean(arg);
                case "fov" -> mc.options.fov().set(Integer.parseInt(arg));
                case "slot" -> { if (mc.player != null) mc.player.getInventory().selected = Integer.parseInt(arg); }
                case "use" -> {
                    // Holds (true) or releases (false) the use key, as a player right-clicking:
                    // throws a thrown weapon, raises a shield until released.
                    boolean down = Boolean.parseBoolean(arg);
                    KeyMapping.set(mc.options.keyUse.getKey(), down);
                    if (down) KeyMapping.click(mc.options.keyUse.getKey());
                }
                case "shot" -> {
                    // Taken at the end of a later frame, once chunks are compiled (bounded wait).
                    mc.getToasts().clear();
                    mc.gui.getChat().clearMessages(false);
                    pendingShot = arg;
                    frames = 0;
                    ticks = 0;
                    return;
                }
                case "creative" -> openCreativeTab(mc, arg);
                case "quit" -> { finish(mc); return; }
                default -> LOG.warn(TAG + "unknown directive: {}", raw);
            }
        }
        finish(mc);
    }

    /** Opens the creative inventory on the tab with this registry id (e.g. avatarbending:fire_nation). */
    private static void openCreativeTab(Minecraft mc, String id) {
        if (mc.player == null) return;
        var tab = net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB
                .get(new net.minecraft.resources.ResourceLocation(id));
        if (tab == null) {
            LOG.warn(TAG + "no creative tab {}", id);
            return;
        }
        var features = mc.player.connection.enabledFeatures();
        boolean op = mc.options.operatorItemsTab().get();
        var screen = new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(mc.player, features, op);
        mc.setScreen(screen);
        // selectTab is private: find it by signature so the harness survives name mappings.
        for (var m : net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen.class.getDeclaredMethods()) {
            var p = m.getParameterTypes();
            if (p.length == 1 && p[0] == net.minecraft.world.item.CreativeModeTab.class && m.getReturnType() == void.class
                    && java.lang.reflect.Modifier.isPrivate(m.getModifiers())) {
                try {
                    m.setAccessible(true);
                    m.invoke(screen, tab);
                    return;
                } catch (ReflectiveOperationException e) {
                    LOG.warn(TAG + "selectTab failed", e);
                }
            }
        }
        LOG.warn(TAG + "selectTab not found");
    }

    private static void command(Minecraft mc, String command) {
        IntegratedServer server = mc.getSingleplayerServer();
        if (server == null || mc.player == null) {
            LOG.warn(TAG + "no integrated server; skipped: {}", command);
            return;
        }
        java.util.UUID id = mc.player.getUUID();
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            CommandSourceStack source = (player != null ? player.createCommandSourceStack() : server.createCommandSourceStack())
                    .withPermission(4).withSource(new LogSource());
            server.getCommands().performPrefixedCommand(source, command);
        });
    }

    private static void finish(Minecraft mc) {
        LOG.info(TAG + "scene done; stopping client");
        stage = Stage.DONE;
        mc.stop();
    }

    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (!active() || event.phase != TickEvent.Phase.END) return;
        frames++;
        if (waitFrames > 0 && frames >= waitFrames) waitFrames = 0;
        if (pendingShot == null) return;
        Minecraft mc = Minecraft.getInstance();
        ticks++; // counts frames here; bounded wait for chunk compilation
        boolean chunks = mc.levelRenderer.hasRenderedAllChunks();
        if (frames < 4 || (!chunks && ticks < CHUNK_WAIT_CAP)) return;
        File file = new File(outDir, pendingShot + ".png");
        try (NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            image.writeToFile(file);
            LOG.info(TAG + "shot {} ({}x{}, all chunks: {})", file, image.getWidth(), image.getHeight(), chunks);
        } catch (IOException e) {
            LOG.error(TAG + "could not write " + file, e);
        }
        pendingShot = null;
    }

    /** Command output goes to the log, never to the chat (which would show up in the shots). */
    private static final class LogSource implements CommandSource {
        @Override public void sendSystemMessage(Component message) { LOG.info(TAG + "  {}", message.getString()); }
        @Override public boolean acceptsSuccess() { return true; }
        @Override public boolean acceptsFailure() { return true; }
        @Override public boolean shouldInformAdmins() { return false; }
    }
}
