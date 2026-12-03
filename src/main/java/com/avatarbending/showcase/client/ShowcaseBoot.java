package com.avatarbending.showcase.client;

import com.avatarbending.AvatarBending;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.GenericDirtMessageScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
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

/**
 * Unattended recorder mode: with {@code -Davatarbending.showcase=<target>} (see
 * {@code runShowcase} in build.gradle and {@code build_scripts/showcase/run_showcase.sh}) the client
 * opens the superflat world {@code showcase} from the title screen (creating it the first time),
 * runs {@code /bending showcase <target>} once the world has loaded, and quits the game cleanly
 * when the roster is done. The run's outcome is in {@code <out>/_status.json}.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class ShowcaseBoot {
    public static final String WORLD = "showcase";
    private static final String TARGET = System.getProperty("avatarbending.showcase", "").trim();

    private enum Phase { WAIT_TITLE, LOADING, IN_WORLD, RUNNING, QUITTING, DONE }

    private static Phase phase = Phase.WAIT_TITLE;
    private static int counter;

    private ShowcaseBoot() {}

    public static boolean unattended() { return !TARGET.isEmpty(); }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (!unattended() || event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        try {
            switch (phase) {
                case WAIT_TITLE -> {
                    if (mc.screen instanceof TitleScreen && mc.getOverlay() == null && ++counter > 20) {
                        openWorld(mc);
                        counter = 0;
                        phase = Phase.LOADING;
                    }
                }
                case LOADING -> {
                    if (mc.player != null && mc.level != null && mc.screen == null) {
                        if ("ui".equals(TARGET) && ++counter > 60) {
                            UiShotDriver.start(ShowcaseBoot::quit);
                            counter = 0;
                            phase = Phase.RUNNING;
                        } else if ("ui".equals(TARGET)) {
                            // waiting for the spawn chunks
                        } else if (++counter > 60) { // let the spawn chunks arrive and render
                            ShowcaseDirector.onFinished(ShowcaseBoot::quit);
                            String quoted = '"' + TARGET.replace("\"", "") + '"';
                            ShowcaseDirector.log("unattended: /bending showcase {}", quoted);
                            mc.player.connection.sendCommand("bending showcase " + quoted);
                            counter = 0;
                            phase = Phase.IN_WORLD;
                        }
                    } else if (++counter > 20 * 600) {
                        giveUp(mc, "the showcase world did not load in time (screen: "
                                + (mc.screen == null ? "none" : mc.screen.getClass().getName()) + ")");
                    }
                }
                case IN_WORLD -> {
                    if (ShowcaseDirector.isRunning()) {
                        phase = Phase.RUNNING;
                    } else if (++counter > 200) {
                        giveUp(mc, "/bending showcase did not start a run (see the log for the command's reply)");
                    }
                }
                case QUITTING -> {
                    phase = Phase.DONE;
                    if (mc.level != null) {
                        mc.level.disconnect();
                        mc.clearLevel(new GenericDirtMessageScreen(Component.translatable("menu.savingLevel")));
                    }
                    ShowcaseDirector.log("unattended run complete; stopping the game");
                    mc.stop();
                }
                default -> { }
            }
        } catch (Exception e) {
            AvatarBending.LOGGER.error("[showcase] unattended boot failed", e);
            giveUp(mc, "unattended boot failed: " + e);
        }
    }

    private static void openWorld(Minecraft mc) {
        if (mc.getLevelSource().levelExists(WORLD)) {
            ShowcaseDirector.log("unattended: opening world {}", WORLD);
            mc.createWorldOpenFlows().loadLevel(mc.screen, WORLD);
            return;
        }
        ShowcaseDirector.log("unattended: creating superflat world {}", WORLD);
        GameRules rules = new GameRules();
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
        LevelSettings settings = new LevelSettings(WORLD, GameType.CREATIVE, false, Difficulty.NORMAL, true,
                rules, WorldDataConfiguration.DEFAULT);
        WorldOptions options = new WorldOptions(20261130L, false, false);
        mc.createWorldOpenFlows().createFreshLevel(WORLD, settings, options, registries ->
                registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT)
                        .value().createWorldDimensions());
    }

    private static void quit() {
        phase = Phase.QUITTING;
    }

    private static void giveUp(Minecraft mc, String why) {
        ShowcaseDirector.failRun(why);
        phase = Phase.QUITTING;
    }
}
