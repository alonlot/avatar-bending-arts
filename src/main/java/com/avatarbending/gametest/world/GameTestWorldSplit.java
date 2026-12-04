package com.avatarbending.gametest.world;

import com.avatarbending.AvatarBending;
import com.mojang.logging.LogUtils;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestBatch;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.forgespi.language.ModFileScanData;
import net.minecraftforge.gametest.ForgeGameTestHooks;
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
 * The filter runs at {@link ServerAboutToStartEvent}: after Forge registered every test and built the
 * batches, before the GameTest server starts them (on its first tick).
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class GameTestWorldSplit {
    public static final String PROPERTY = "avatarbending.gametest.world";
    /** Dev only: comma-separated, lower-case substrings of test names; only matching tests run (gradle -PgameTestOnly). */
    public static final String ONLY_PROPERTY = "avatarbending.gametest.only";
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
        List<String> only = onlyFilter();
        Set<String> marked = markedTestNames();
        List<GameTestBatch> batches = batchesOf(server);
        List<GameTestBatch> kept = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        int total = 0;
        int running = 0;
        for (GameTestBatch batch : batches) {
            List<TestFunction> functions = new ArrayList<>();
            for (TestFunction function : batch.getTestFunctions()) {
                total++;
                seen.add(function.getTestName());
                if (marked.contains(function.getTestName()) == worldgen && matchesOnly(only, function.getTestName())) {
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
        unmatched.removeAll(seen);
        if (!unmatched.isEmpty()) {
            throw new IllegalStateException("@WorldgenGameTest marks tests that are not registered: " + unmatched);
        }
        batches.clear();
        batches.addAll(kept);
        LOGGER.info("GameTest world split: world={}, registered={}, running={}, skipped={} (they run in the other world)",
                worldgen ? "worldgen" : "flat", total, running, total - running);
    }

    private static List<String> onlyFilter() {
        String value = System.getProperty(ONLY_PROPERTY);
        List<String> parts = new ArrayList<>();
        if (value != null) {
            for (String part : value.split(",")) {
                if (!part.isBlank()) parts.add(part.trim().toLowerCase(Locale.ROOT));
            }
        }
        return parts;
    }

    private static boolean matchesOnly(List<String> only, String testName) {
        if (only.isEmpty()) return true;
        String name = testName.toLowerCase(Locale.ROOT);
        for (String part : only) {
            if (name.contains(part)) return true;
        }
        return false;
    }

    /**
     * Test names of the marked tests, built the way Forge names a GameTest: the method name in lower
     * case, after "simpleclassname." unless the class or method has {@code @PrefixGameTestTemplate(false)}.
     * Without the class prefix two classes can give a test the same name. A marked and an unmarked
     * test with one name stop the run, because the filter could not tell them apart.
     */
    private static Set<String> markedTestNames() {
        Set<String> marked = new HashSet<>();
        Set<String> unmarked = new HashSet<>();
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
                boolean classMarked = holder.isAnnotationPresent(WorldgenGameTest.class);
                for (Method method : holder.getDeclaredMethods()) {
                    boolean methodMarked = classMarked || method.isAnnotationPresent(WorldgenGameTest.class);
                    if (methodMarked && method.isAnnotationPresent(GameTestGenerator.class)) {
                        throw new IllegalStateException("@WorldgenGameTest cannot mark a @GameTestGenerator: " + method);
                    }
                    if (!method.isAnnotationPresent(GameTest.class)) {
                        continue;
                    }
                    String name = method.getName().toLowerCase(Locale.ROOT);
                    if (ForgeGameTestHooks.prefixGameTestTemplate(method)) {
                        name = holder.getSimpleName().toLowerCase(Locale.ROOT) + "." + name;
                    }
                    (methodMarked ? marked : unmarked).add(name);
                }
            }
        }
        Set<String> clash = new HashSet<>(marked);
        clash.retainAll(unmarked);
        if (!clash.isEmpty()) {
            throw new IllegalStateException("A @WorldgenGameTest test shares its name with an unmarked test: " + clash);
        }
        return marked;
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
