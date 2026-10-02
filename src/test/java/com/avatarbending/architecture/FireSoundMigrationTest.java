package com.avatarbending.architecture;

import com.avatarbending.core.sound.FireCueTable;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Plan 1E Task 11 migration guard (source scan, same spirit as {@link ItemEntityClientBoundaryTest}).
 * Every fire sound goes through {@code FireCues.play(...)} so the cue table owns the layers; a raw
 * {@code level.playSound(} or {@code SoundEvents.X} in fire code is a sound the table cannot retune or
 * replace with generated audio. Also checks the other direction: every cue name written as a string
 * literal at a {@code FireCues} call site exists in {@link FireCueTable}, so a typo'd cue name fails the
 * build instead of logging an error the first time a player casts.
 *
 * <p>Scope: all of {@code ability/fire}, {@code entity/fire}, {@code worldgen/fire}, plus the fire
 * block/items listed in {@link #FIRE_FILES}. NOT scanned: {@code client/} (plays no sounds),
 * {@code sound/} and {@code core/sound/} (they ARE the mechanism), and other elements' packages.
 */
class FireSoundMigrationTest {

    private static final Path MAIN = Paths.get("src", "main", "java", "com", "avatarbending");

    private static final List<Path> FIRE_DIRS = List.of(
            MAIN.resolve("ability").resolve("fire"),
            MAIN.resolve("entity").resolve("fire"),
            MAIN.resolve("worldgen").resolve("fire"));

    /** Fire-specific files outside those folders (the shared block/ and item/ folders hold other elements' classes too). */
    private static final List<Path> FIRE_FILES = List.of(
            MAIN.resolve("block").resolve("AwakeningBrazierBlock.java"),
            MAIN.resolve("item").resolve("EternalFlameItem.java"),
            MAIN.resolve("item").resolve("StilettoItem.java"));

    /**
     * The explicit allow-list. These two fire-related files keep a vanilla sound on purpose, and the
     * test pins EXACTLY what they may keep, so adding a second raw sound to either still fails:
     * <ul>
     *   <li>{@code ScrollItem}: the generic level-up chime when ANY element's scroll teaches an ability
     *       (a shared master file, not a fire cue; one {@code playSound} using {@code PLAYER_LEVELUP}).</li>
     *   <li>{@code FireArmorMaterials}: armor equip sounds are {@code ArmorMaterial.getEquipSound()}
     *       suppliers, not {@code playSound} calls: only {@code ARMOR_EQUIP_*} constants allowed.</li>
     * </ul>
     */
    private static final Map<Path, Pattern> ALLOWED_RAW = Map.of(
            MAIN.resolve("item").resolve("ScrollItem.java"), Pattern.compile("SoundEvents\\.PLAYER_LEVELUP"),
            MAIN.resolve("registry").resolve("FireArmorMaterials.java"), Pattern.compile("SoundEvents\\.ARMOR_EQUIP_[A-Z_]+"));

    private static final Pattern RAW_PLAY = Pattern.compile("\\.playSound\\s*\\(");
    private static final Pattern RAW_EVENTS = Pattern.compile("SoundEvents\\s*\\.\\s*[A-Z_0-9]+|import\\s+net\\.minecraft\\.sounds\\.SoundEvents");

    /** {@code FireCues.play(... "cue.name" ...)} (any overload; cue literal anywhere before the closing ';'). */
    private static final Pattern CUE_LITERAL = Pattern.compile(
            "FireCues\\s*\\.\\s*play\\w*\\s*\\([^;]*?\"([a-z0-9_.]+)\"", Pattern.DOTALL);

    /** Source text with comments and string-free noise removed enough that javadoc mentioning playSound is not a violation. */
    static String stripComments(String src) {
        String noBlock = src.replaceAll("(?s)/\\*.*?\\*/", " ");
        return noBlock.replaceAll("(?m)//.*$", " ");
    }

    private static List<Path> scanned() throws IOException {
        List<Path> files = new ArrayList<>();
        for (Path dir : FIRE_DIRS) {
            assertTrue(Files.isDirectory(dir), "scan root missing: " + dir);
            try (Stream<Path> s = Files.walk(dir)) {
                s.filter(p -> p.toString().endsWith(".java")).forEach(files::add);
            }
        }
        for (Path f : FIRE_FILES) {
            assertTrue(Files.isRegularFile(f), "listed fire file is gone (update FIRE_FILES): " + f);
            files.add(f);
        }
        return files;
    }

    /** Raw-sound violations in {@code source}: any playSound call or SoundEvents reference. Pure, so the proofs can feed it text. */
    static List<String> rawSoundUses(String source) {
        String code = stripComments(source);
        List<String> out = new ArrayList<>();
        Matcher m = RAW_PLAY.matcher(code);
        while (m.find()) out.add("playSound(");
        m = RAW_EVENTS.matcher(code);
        while (m.find()) out.add(m.group().strip());
        return out;
    }

    @Test
    void noFireClassPlaysARawVanillaSound() throws IOException {
        List<Path> files = scanned();
        assertTrue(files.size() > 60, "the scan must really see the fire code (found " + files.size() + " files)");
        List<String> violations = new ArrayList<>();
        for (Path file : files) {
            for (String use : rawSoundUses(Files.readString(file, StandardCharsets.UTF_8))) {
                violations.add(MAIN.relativize(file) + " -> " + use);
            }
        }
        assertTrue(violations.isEmpty(),
                "raw sounds in fire code: route them through FireCues.play(level, ..., \"<cue>\") and add the cue to FireCueTable:\n"
                        + String.join("\n", violations));
    }

    @Test
    void theAllowListedFilesKeepOnlyWhatTheyAreAllowedTo() throws IOException {
        for (var entry : ALLOWED_RAW.entrySet()) {
            Path file = entry.getKey();
            assertTrue(Files.isRegularFile(file), "allow-listed file is gone (update ALLOWED_RAW): " + file);
            String code = stripComments(Files.readString(file, StandardCharsets.UTF_8));
            Matcher m = RAW_EVENTS.matcher(code);
            while (m.find()) {
                String use = m.group().strip();
                if (use.startsWith("import")) continue;
                assertTrue(entry.getValue().matcher(use).matches(),
                        file.getFileName() + " uses " + use + ", which its allow-list entry does not cover");
            }
        }
        // ScrollItem's one chime stays exactly one: a second raw play there would be a fire sound with no cue.
        String scroll = stripComments(Files.readString(MAIN.resolve("item").resolve("ScrollItem.java"), StandardCharsets.UTF_8));
        Matcher plays = RAW_PLAY.matcher(scroll);
        int n = 0;
        while (plays.find()) n++;
        assertEquals(1, n, "ScrollItem may play exactly its one level-up chime");
    }

    @Test
    void everyCueNameWrittenAtACallSiteExistsInTheTable() throws IOException {
        List<String> missing = new ArrayList<>();
        int found = 0;
        for (Path file : scanned()) {
            Matcher m = CUE_LITERAL.matcher(stripComments(Files.readString(file, StandardCharsets.UTF_8)));
            while (m.find()) {
                found++;
                if (!FireCueTable.CUES.containsKey(m.group(1))) {
                    missing.add(MAIN.relativize(file) + " plays unknown cue \"" + m.group(1) + "\"");
                }
            }
        }
        assertTrue(found >= 25, "the scan must really see FireCues call sites (found " + found + ")");
        assertTrue(missing.isEmpty(), String.join("\n", missing));
    }

    // ------------------------------------------------------------------ the scans themselves can fail

    @Test
    void theScanFlagsEachFormOfRawSoundAndIgnoresComments() {
        assertFalse(rawSoundUses("level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1f, 1f);").isEmpty());
        assertFalse(rawSoundUses("player.serverLevel().playSound (null, p, s, c, 1f, 1f);").isEmpty());
        assertFalse(rawSoundUses("Object o = SoundEvents.BLAZE_SHOOT;").isEmpty());
        assertFalse(rawSoundUses("import net.minecraft.sounds.SoundEvents;").isEmpty());
        assertTrue(rawSoundUses("// level.playSound( and SoundEvents.X in a comment\n/* playSound( */ int x;").isEmpty());
        assertTrue(rawSoundUses("FireCues.play(level, player, \"fire_fists.cast\");").isEmpty());
    }

    @Test
    void theCueLiteralPatternFindsMultiLineCallsAndEveryOverload() {
        String src = "FireCues.play(level,\n        player, \"a.b\", 0.5f);\nFireCues.playBeatOr(l, v, id, Beat.CAST, \"c_d.e\");";
        Matcher m = CUE_LITERAL.matcher(src);
        List<String> names = new ArrayList<>();
        while (m.find()) names.add(m.group(1));
        assertEquals(List.of("a.b", "c_d.e"), names);
    }
}
