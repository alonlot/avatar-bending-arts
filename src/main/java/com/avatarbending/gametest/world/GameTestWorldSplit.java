package com.avatarbending.gametest.world;

import com.avatarbending.AvatarBending;
import com.mojang.logging.LogUtils;
import net.minecraft.gametest.framework.GameTestBatch;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.forgespi.language.ModFileScanData;
import net.minecraftforge.gametest.GameTestHolder;
import org.objectweb.asm.Type;
import org.slf4j.Logger;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Splits the GameTests between two GameTest server runs (Forge 1.20.1 can only filter by namespace):
 * <ul>
 *   <li>{@code -Davatarbending.gametest.world=flat} ({@code runGameTestServer}): every test NOT marked
 *       {@link WorldgenGameTest}. The world is superflat, so no cave, gravel, mineshaft or structure
 *       sits next to a plot, wherever the plot lands.</li>
 *   <li>{@code -Davatarbending.gametest.world=worldgen} ({@code runGameTestServerWorldgen}): only the
 *       tests marked {@link WorldgenGameTest}, in a normal-terrain world with a fixed seed.</li>
 *   <li>Property absent (the {@code /test} command in a dev client or server): nothing is filtered.</li>
 * </ul>
 * Each test runs in exactly one of the two runs. Both runs log the registered total, the count they
 * run and the count they skip ("GameTest world split: ..."), so the union can be checked from the logs.
 * The filter runs at {@link ServerAboutToStartEvent}, after Forge registered every test and before the
 * GameTest server starts its batches (it starts them on its first tick).
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class GameTestWorldSplit {
    public static final String PROPERTY = "avatarbending.gametest.world";
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Type GAME_TEST_HOLDER = Type.getType(GameTestHolder.class);

    private GameTestWorldSplit() {}

    @SubscribeEvent
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        String mode = System.getProperty(PROPERTY);
        if (mode == null || mode.isBlank() || !(event.getServer() instanceof GameTestServer server)) {
            return;
        }
        boolean worldgen;
        switch (mode.trim().toLowerCase(Locale.ROOT)) {
            case "flat" -> worldgen = false;
            case "worldgen" -> worldgen = true;
            default -> throw new IllegalStateException(PROPERTY + " must be 'flat' or 'worldgen', got '" + mode + "'");
        }
        Set<String> marked = markedTestNames();
        List<GameTestBatch> batches = batchesOf(server);
        List<GameTestBatch> kept = new ArrayList<>();
        int total = 0;
        int running = 0;
        Set<String> matched = new HashSet<>();
        for (GameTestBatch batch : batches) {
            List<TestFunction> functions = new ArrayList<>();
            for (TestFunction function : batch.getTestFunctions()) {
                total++;
                boolean isWorldgen = isMarked(function.getTestName(), marked, matched);
                if (isWorldgen == worldgen) {
                    functions.add(function);
                }
            }
            if (!functions.isEmpty()) {
                running += functions.size();
                kept.add(new GameTestBatch(batch.getName(), functions,
                        batch::runBeforeBatchFunction, batch::runAfterBatchFunction));
            }
        }
        Set<String> unmatched = new HashSet<>(marked);
        unmatched.removeAll(matched);
        if (!unmatched.isEmpty()) {
            throw new IllegalStateException("@WorldgenGameTest marks no registered test: " + unmatched);
        }
        batches.clear();
        batches.addAll(kept);
        LOGGER.info("GameTest world split: world={}, registered={}, running={}, skipped={} (run in the other world)",
                worldgen ? "worldgen" : "flat", total, running, total - running);
    }

    /**
     * Names of marked tests ("simpleclassname.method", as vanilla names a GameTest), and marked classes
     * as a prefix "simpleclassname." that covers every test of the class.
     */
    private static Set<String> markedTestNames() {
        Set<String> names = new HashSet<>();
        for (ModFileScanData data : ModList.get().getAllScanData()) {
            for (ModFileScanData.AnnotationData annotation : data.getAnnotations()) {
                if (!GAME_TEST_HOLDER.equals(annotation.annotationType())) {
                    continue;
                }
                Class<?> holder;
                try {
                    holder = Class.forName(annotation.clazz().getClassName());
                } catch (ClassNotFoundException e) {
                    throw new IllegalStateException("GameTest holder class not loadable: " + annotation.clazz(), e);
                }
                String prefix = holder.getSimpleName().toLowerCase(Locale.ROOT) + ".";
                if (holder.isAnnotationPresent(WorldgenGameTest.class)) {
                    names.add(prefix);
                }
                for (Method method : holder.getDeclaredMethods()) {
                    if (method.isAnnotationPresent(WorldgenGameTest.class)) {
                        names.add(prefix + method.getName());
                    }
                }
            }
        }
        return names;
    }

    private static boolean isMarked(String testName, Set<String> marked, Set<String> matched) {
        boolean result = false;
        if (marked.contains(testName)) {
            matched.add(testName);
            result = true;
        }
        int dot = testName.indexOf('.');
        if (dot >= 0) {
            String prefix = testName.substring(0, dot + 1);
            if (marked.contains(prefix)) {
                matched.add(prefix);
                result = true;
            }
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    private static List<GameTestBatch> batchesOf(GameTestServer server) {
        for (Field field : GameTestServer.class.getDeclaredFields()) {
            if (List.class.isAssignableFrom(field.getType())) {
                try {
                    field.setAccessible(true);
                    return (List<GameTestBatch>) field.get(server);
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException("Cannot read the GameTest server's batch list", e);
                }
            }
        }
        throw new IllegalStateException("GameTestServer has no batch list field");
    }
}
