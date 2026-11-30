package com.avatarbending.client.dev;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.server.AbilityCaster;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * DEV ONLY - a headless VFX test bench for the engine work, inert unless the environment variable
 * {@code AVATARBENDING_VFX_DEMO} is set (comma-separated ability ids, or {@code fire} for every
 * fire id). It opens (or creates) a flat creative world "vfxdemo", makes the player a fire Master
 * with every fire ability learned, sets noon and clear weather, builds a stone wall and an
 * invulnerable target, then casts each listed ability in turn from a fixed spot and saves a burst
 * of screenshots after each cast to {@code run/screenshots/vfx_<ability>_<n>.png}.
 *
 * <p>Options (env): {@code AVATARBENDING_VFX_QUIT=1} quits when done;
 * {@code AVATARBENDING_VFX_BLUE=1} turns blue fire on; {@code AVATARBENDING_VFX_CAMERA} =
 * {@code back} (default), {@code front} or {@code first}; {@code AVATARBENDING_VFX_FRAMES} =
 * comma-separated tick offsets of the shots (default 2,4,6,9,13,18,25).
 * The recorder ({@code /bending showcase}) supersedes this for evidence; this exists so the engine
 * could be iterated on before it landed.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class VfxDemoDriver {

    private static final String WORLD = "vfxdemo";
    private static final String SPEC = System.getenv("AVATARBENDING_VFX_DEMO");
    private static final int STEP_TICKS = 50;

    private enum Phase { TITLE, LOADING, SETUP, CASTING, DONE }

    private static Phase phase = Phase.TITLE;
    private static int wait;
    private static int index;
    private static int stepTick;
    private static List<String> abilities = List.of();
    private static int[] shots = {2, 4, 6, 9, 13, 18, 25};
    private static final List<Integer> pendingShots = new ArrayList<>();
    /** The side-view camera stand (server entity id; the client entity shares it). */
    private static volatile int cameraId = -1;

    private VfxDemoDriver() {}

    private static boolean enabled() {
        return SPEC != null && !SPEC.isBlank();
    }

    @SubscribeEvent
    public static void onScreen(ScreenEvent.Init.Post event) {
        if (!enabled() || phase != Phase.TITLE || !(event.getScreen() instanceof TitleScreen)) return;
        Minecraft mc = Minecraft.getInstance();
        phase = Phase.LOADING;
        abilities = parse(SPEC);
        String frames = System.getenv("AVATARBENDING_VFX_FRAMES");
        if (frames != null && !frames.isBlank()) {
            shots = java.util.Arrays.stream(frames.split(",")).map(String::trim).mapToInt(Integer::parseInt).toArray();
        }
        AvatarBending.LOGGER.info("VFX demo: {} abilities: {}", abilities.size(), abilities);
        mc.options.pauseOnLostFocus = false;
        if (mc.getLevelSource().levelExists(WORLD)) {
            mc.createWorldOpenFlows().loadLevel(event.getScreen(), WORLD);
        } else {
            GameRules rules = new GameRules();
            rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
            rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
            rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
            rules.getRule(GameRules.RULE_DOFIRETICK).set(false, null);
            LevelSettings settings = new LevelSettings(WORLD, GameType.CREATIVE, false, Difficulty.PEACEFUL, true,
                    rules, WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(20261130L, false, false),
                    access -> access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT)
                            .value().createWorldDimensions());
        }
    }

    private static List<String> parse(String spec) {
        List<String> out = new ArrayList<>();
        for (String s : spec.split(",")) {
            s = s.trim().toLowerCase(Locale.ROOT);
            if (s.isEmpty()) continue;
            if (s.equals("fire")) {
                Abilities.REGISTRY.forElement(Element.FIRE).forEach(a -> out.add(a.id()));
            } else {
                out.add(s.contains(":") ? s : AvatarBending.MODID + ":" + s);
            }
        }
        return out;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (!enabled() || event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        switch (phase) {
            case LOADING -> {
                if (mc.player != null && mc.getSingleplayerServer() != null && mc.player.tickCount > 20) {
                    setupStage(mc);
                    phase = Phase.SETUP;
                    wait = 60;
                }
            }
            case SETUP -> {
                if (wait == 20 && cameraId >= 0 && mc.level != null) {
                    var camEntity = mc.level.getEntity(cameraId);
                    if (camEntity != null) {
                        mc.options.setCameraType(CameraType.FIRST_PERSON);
                        mc.setCameraEntity(camEntity);
                    }
                }
                if (--wait <= 0) {
                    phase = Phase.CASTING;
                    index = 0;
                    stepTick = 0;
                }
            }
            case CASTING -> {
                if (index >= abilities.size()) {
                    phase = Phase.DONE;
                    AvatarBending.LOGGER.info("VFX demo: done");
                    if ("1".equals(System.getenv("AVATARBENDING_VFX_QUIT"))) mc.stop();
                    return;
                }
                String id = abilities.get(index);
                if (stepTick == 0) cast(mc, id);
                for (int s : shots) if (s == stepTick) pendingShots.add(s);
                stepTick++;
                if (stepTick >= STEP_TICKS) {
                    stepTick = 0;
                    index++;
                }
            }
            default -> { }
        }
    }

    /** Shots are taken after the frame is rendered, so they show exactly what was on screen. */
    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (!enabled() || event.phase != TickEvent.Phase.END || pendingShots.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        String id = abilities.get(Math.min(index, abilities.size() - 1));
        String name = "vfx_" + id.substring(id.indexOf(':') + 1) + "_" + String.format("%02d", pendingShots.get(0)) + ".png";
        pendingShots.remove(0);
        Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), msg -> { });
    }

    private static void setupStage(Minecraft mc) {
        String cam = System.getenv("AVATARBENDING_VFX_CAMERA");
        boolean side = cam == null || cam.isBlank() || "side".equals(cam);
        mc.options.setCameraType("first".equals(cam) ? CameraType.FIRST_PERSON
                : "front".equals(cam) ? CameraType.THIRD_PERSON_FRONT : CameraType.THIRD_PERSON_BACK);
        mc.options.hideGui = true;
        mc.getSingleplayerServer().execute(() -> {
            ServerPlayer player = mc.getSingleplayerServer().getPlayerList().getPlayers().get(0);
            ServerLevel level = player.serverLevel();
            mc.getSingleplayerServer().setDifficulty(Difficulty.EASY, true);
            level.setDayTime(6000);
            level.setWeatherParameters(6000, 0, false, false);
            int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, 0, 0);
            // A stone wall to hit, and a target in front of it.
            for (int x = -4; x <= 4; x++) {
                for (int dy = 0; dy < 5; dy++) {
                    level.setBlockAndUpdate(new BlockPos(x, y + dy, 12), Blocks.STONE.defaultBlockState());
                }
            }
            for (int x = -6; x <= 6; x++) {
                for (int z = -6; z <= 11; z++) {
                    level.setBlockAndUpdate(new BlockPos(x, y - 1, z), Blocks.STONE.defaultBlockState());
                }
            }
            Husk dummy = EntityType.HUSK.create(level);
            if (dummy != null) {
                dummy.moveTo(0.5, y, 8.5, 180f, 0f);
                dummy.setNoAi(true);
                dummy.setInvulnerable(true);
                dummy.setSilent(true);
                dummy.setPersistenceRequired();
                dummy.finalizeSpawn(level, level.getCurrentDifficultyAt(dummy.blockPosition()), MobSpawnType.COMMAND, null, null);
                level.addFreshEntity(dummy);
            }
            if (side) {
                // A side view of the whole lane: caster on the left, wall on the right.
                var stand = EntityType.ARMOR_STAND.create(level);
                if (stand != null) {
                    stand.moveTo(11.0, y + 1.0, 6.5, 90f, 10f);
                    stand.setYHeadRot(90f);
                    stand.setYBodyRot(90f);
                    stand.setNoGravity(true);
                    stand.setInvisible(true);
                    stand.setInvulnerable(true);
                    level.addFreshEntity(stand);
                    cameraId = stand.getId();
                }
            }
            BenderData.of(player).ifPresent(d -> {
                d.state().forceElement(Element.FIRE);
                d.state().setTier(MasteryTier.MASTER);
                d.state().setBlueFireEnabled("1".equals(System.getenv("AVATARBENDING_VFX_BLUE")));
                for (var a : Abilities.REGISTRY.forElement(Element.FIRE)) Abilities.REGISTRY.learn(d.state(), a.id());
            });
            BenderCapability.sync(player);
            placePlayer(player, y);
        });
    }

    private static void placePlayer(ServerPlayer player, int y) {
        player.connection.teleport(0.5, y, 0.5, 0f, 5f);
        player.setDeltaMovement(0, 0, 0);
    }

    private static void cast(Minecraft mc, String id) {
        mc.getSingleplayerServer().execute(() -> {
            ServerPlayer player = mc.getSingleplayerServer().getPlayerList().getPlayers().get(0);
            int y = player.serverLevel().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, 0, 0);
            placePlayer(player, y);
            player.clearFire();
            BenderData.of(player).ifPresent(d -> {
                d.state().equip(Abilities.REGISTRY.familyRoot(id).map(a -> a.id()).orElse(id));
                var result = AbilityCaster.cast(player, d.state(), id, 1.0f);
                AvatarBending.LOGGER.info("VFX demo: cast {} -> {}", id, result);
            });
        });
    }

    /** Where the shots land (for the log). */
    public static File screenshotDir() {
        return new File(Minecraft.getInstance().gameDirectory, Screenshot.SCREENSHOT_DIR);
    }
}
