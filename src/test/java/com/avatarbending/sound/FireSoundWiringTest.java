package com.avatarbending.sound;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.core.Element;
import com.avatarbending.core.sound.Beat;
import com.avatarbending.core.sound.FireCueTable;
import com.avatarbending.core.sound.SoundCue;
import com.avatarbending.core.sound.SoundLayer;
import com.avatarbending.sound.FireSoundAssetsTest.ManifestCue;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Plan 1E Task 12: the 48 custom sounds (44 ability cues, 4 world cues) are WIRED into the cue table (not merely present as files):
 * each is the primary (first) layer of the cue for the beat it was generated for, every manifest cue is
 * reachable from an ability beat, every ability still has cues, and the seven loop cues have both a
 * start site and an owner that stops them. Pure source and table checks, no game.
 */
class FireSoundWiringTest {

    private static final String FIRE = "avatarbending:fire.";
    private static final Path MAIN = Paths.get("src", "main", "java", "com", "avatarbending");

    /** manifest cue -> the table cue whose FIRST layer is that file (the wiring table in the Task 12 report). */
    private static final Map<String, String> WIRING = new LinkedHashMap<>();

    static {
        WIRING.put("fire_fists_release", "fire_fists.cast");
        WIRING.put("fire_fists_charge_hold", "fire_fists.charge");
        WIRING.put("fire_fists_charged_release", "fire_fists.charged_cast");
        WIRING.put("fireball_impact", "fire_fists.impact");
        WIRING.put("fire_stream_release", "fire_stream.cast");
        WIRING.put("fire_stream_roar", "fire_stream.loop");
        WIRING.put("fire_stream_track_release", "fire_stream_track.cast");
        WIRING.put("fireball_barrage_jab", "fireball_barrage.jab");
        WIRING.put("fireball_barrage_volley", "fireball_barrage.cast");
        WIRING.put("fire_dart_impact", "fireball_barrage_scatter.impact");
        WIRING.put("fireball_barrage_scatter_release", "fireball_barrage_scatter.cast");
        WIRING.put("flame_knives_slash", "flame_knives.cast");
        WIRING.put("flame_knives_blowtorch_loop", "flame_knives_blowtorch.loop");
        WIRING.put("flame_knives_metal_melt", "flame_knives_blowtorch.impact");
        WIRING.put("flame_knives_heat_touch", "flame_knives_heat_touch.cast");
        WIRING.put("blazing_ring_sweep", "blazing_ring.cast");
        WIRING.put("blazing_ring_sun_warrior_release", "blazing_ring_sun_warrior.cast");
        WIRING.put("fire_whip_crack", "fire_whip.cast");
        WIRING.put("fire_whip_barrage_release", "fire_whip_barrage.cast");
        WIRING.put("fire_blade_slash", "fire_blade.cast");
        WIRING.put("fire_blade_disc_throw", "fire_blade_disc.cast");
        WIRING.put("fire_blade_disc_hum", "fire_blade_disc.loop");
        WIRING.put("flame_shield_raise", "flame_shield.cast");
        WIRING.put("flame_shield_crackle", "flame_shield.loop");
        WIRING.put("flame_shield_deflect", "flame_shield.absorb");
        WIRING.put("flame_shield_wall_place", "flame_shield_wall.cast");
        WIRING.put("flame_shield_sphere_whoosh", "flame_shield_sphere.cast");
        WIRING.put("leg_forms_somersault", "leg_forms.cast");
        WIRING.put("leg_forms_dropkick", "leg_forms_dropkick.cast");
        WIRING.put("leg_forms_fire_bomb", "leg_forms_fire_bomb.cast");
        WIRING.put("flame_charge_launch", "flame_charge.cast");
        WIRING.put("flame_charge_impact", "flame_charge.impact");
        WIRING.put("flame_charge_recoil", "flame_charge_recoil.cast");
        WIRING.put("jet_propulsion_launch", "jet_propulsion.cast");
        WIRING.put("jet_propulsion_thrust", "jet_propulsion.loop");
        WIRING.put("jet_air_walk_step", "jet_propulsion_air_walk.loop");
        WIRING.put("jet_wall_run", "jet_propulsion_wall_run.cast");
        WIRING.put("fire_breathing_inhale", "fire_breathing.charge");
        WIRING.put("fire_breathing_exhale", "fire_breathing.cast");
        WIRING.put("fire_breathing_wall", "fire_breathing_wall.cast");
        WIRING.put("fire_breathing_smoke", "fire_breathing_smoke.cast");
        WIRING.put("lightning_charge", "lightning.charge");
        WIRING.put("lightning_strike", "lightning.cast");
        WIRING.put("lightning_redirect", "lightning_redirect.cast");
        WIRING.put("combustion_charge", "combustion.charge");
        WIRING.put("combustion_release", "combustion.cast");
        WIRING.put("combustion_explosion", "combustion.impact");
        WIRING.put("ran_shaw_roar", "ran_shaw.roar");
        WIRING.put("ran_shaw_rainbow_fire", "ran_shaw.fire");
        WIRING.put("awakening", "awakening");
        WIRING.put("dancing_dragon_complete", "dancing_dragon.complete");
    }

    private static List<Ability> fireAbilities() {
        Abilities.bootstrap();
        List<Ability> out = new ArrayList<>();
        for (Ability a : Abilities.REGISTRY.all()) if (a.element() == Element.FIRE) out.add(a);
        return out;
    }

    private static boolean referencesCustom(SoundCue cue, String name) {
        for (SoundLayer layer : cue.layers()) if (layer.soundId().equals(FIRE + name)) return true;
        return false;
    }

    /** Every table cue the ability can play: its own cues plus, for each beat, the own-or-family-root cue. */
    private static Set<String> cuesUsedBy(String abilityId) {
        Set<String> used = new LinkedHashSet<>(FireCueTable.ABILITY_CUES.getOrDefault(abilityId, List.of()));
        for (Beat beat : Beat.values()) FireCueTable.beatCue(abilityId, beat).ifPresent(used::add);
        return used;
    }

    // ------------------------------------------------------------------ (b) the table references the files

    @Test
    void everyManifestCueIsReferencedByAtLeastOneLayerAndEveryFireIdIsInTheManifest() throws IOException {
        Set<String> names = FireSoundAssetsTest.manifestNames();
        Set<String> referenced = new TreeSet<>();
        List<String> unknown = new ArrayList<>();
        FireCueTable.CUES.forEach((cueName, cue) -> {
            for (SoundLayer layer : cue.layers()) {
                if (layer.soundId().startsWith(FIRE)) {
                    String n = layer.soundId().substring(FIRE.length());
                    referenced.add(n);
                    if (!names.contains(n)) unknown.add(cueName + " -> " + layer.soundId());
                }
            }
        });
        Set<String> unreferenced = new TreeSet<>(names);
        unreferenced.removeAll(referenced);
        assertTrue(unreferenced.isEmpty(), "manifest cues no table layer plays: " + unreferenced);
        assertTrue(unknown.isEmpty(), "layers naming an avatarbending:fire.* id that is not in the manifest: " + unknown);
    }

    @Test
    void theWiringTableCoversTheWholeManifestAndEachFileIsTheFirstLayerOfItsCue() throws IOException {
        assertEquals(FireSoundAssetsTest.manifestNames(), new TreeSet<>(WIRING.keySet()),
                "the wiring table in this test must name exactly the manifest cues");
        List<String> problems = new ArrayList<>();
        WIRING.forEach((file, cueName) -> {
            SoundCue cue = FireCueTable.CUES.get(cueName);
            if (cue == null) {
                problems.add(file + ": table cue " + cueName + " does not exist");
                return;
            }
            if (!cue.layers().get(0).soundId().equals(FIRE + file)) {
                problems.add(file + ": first layer of " + cueName + " is " + cue.layers().get(0).soundId());
            }
        });
        assertTrue(problems.isEmpty(), String.join("\n", problems));
    }

    @Test
    void customLayersAreFullVolumeAndUnretunedAndStartAtOnce() {
        List<String> problems = new ArrayList<>();
        FireCueTable.CUES.forEach((cueName, cue) -> {
            SoundLayer first = cue.layers().get(0);
            if (first.soundId().startsWith(FIRE)) {
                if (first.pitch() != 1.0f) problems.add(cueName + ": custom primary layer is retuned to pitch " + first.pitch());
                if (first.volume() < 0.7f || first.volume() > 1.0f) problems.add(cueName + ": primary volume " + first.volume());
                if (first.delayTicks() != 0) problems.add(cueName + ": primary layer is delayed");
            }
        });
        assertTrue(problems.isEmpty(), String.join("\n", problems));
    }

    // ------------------------------------------------------------------ (c) abilities <-> cues

    @Test
    void everyOneOfTheThirtyThreeAbilitiesStillHasCuesAndEveryBeatResolvesToARealCue() {
        List<Ability> abilities = fireAbilities();
        assertEquals(33, abilities.size());
        List<String> problems = new ArrayList<>();
        for (Ability a : abilities) {
            if (FireCueTable.ABILITY_CUES.getOrDefault(a.id(), List.of()).isEmpty()) problems.add(a.id() + " has no cues");
            for (Beat beat : Beat.values()) {
                FireCueTable.beatCue(a.id(), beat).ifPresent(c -> {
                    if (!FireCueTable.CUES.containsKey(c)) problems.add(a.id() + " beat " + beat + " names missing cue " + c);
                });
            }
            if (FireCueTable.beatCue(a.id(), Beat.CAST).isEmpty()) problems.add(a.id() + " has no cast beat");
        }
        assertTrue(problems.isEmpty(), String.join("\n", problems));
    }

    @Test
    void theAbilitiesTheManifestNamesForACueReallyUseItAtSomeBeat() throws IOException {
        Set<String> registered = new HashSet<>();
        for (Ability a : fireAbilities()) registered.add(a.id());
        List<String> problems = new ArrayList<>();
        for (ManifestCue c : FireSoundAssetsTest.manifest()) {
            for (String path : c.abilities()) {
                String id = FireCueTable.P + path;
                if (!registered.contains(id)) {
                    problems.add(c.name() + " names unregistered ability " + path);
                    continue;
                }
                boolean uses = false;
                for (String cueName : cuesUsedBy(id)) {
                    if (referencesCustom(FireCueTable.CUES.get(cueName), c.name())) uses = true;
                }
                if (!uses) problems.add(c.name() + ": manifest says " + path + " uses it, but none of that ability's cues plays it");
            }
        }
        assertTrue(problems.isEmpty(), String.join("\n", problems));
    }

    // ------------------------------------------------------------------ (d) loops

    @Test
    void theLoopCueSetIsExactlyTheManifestLoopsAndEachClipLengthMatchesItsFile() throws IOException {
        Map<String, Integer> ticks = FireSoundAssetsTest.durationTicks();
        Set<String> expectedCues = new TreeSet<>();
        for (ManifestCue c : FireSoundAssetsTest.manifest()) {
            if (!c.loop()) continue;
            String cueName = WIRING.get(c.name());
            expectedCues.add(cueName);
            assertTrue(FireCueTable.isLoopCue(cueName), cueName + " plays " + c.name() + ", a loop clip, but is not a loop cue");
            assertTrue(Math.abs(FireCueTable.loopClipTicks(cueName) - ticks.get(c.name())) <= 1,
                    cueName + ": clip length " + FireCueTable.loopClipTicks(cueName) + " ticks but the file is " + ticks.get(c.name()));
            SoundCue cue = FireCueTable.CUES.get(cueName);
            for (SoundLayer layer : cue.layers()) assertEquals(0, layer.delayTicks(), cueName + ": a loop cue has no delayed layer");
        }
        assertEquals(expectedCues, new TreeSet<>(FireCueTable.LOOP_CLIP_TICKS.keySet()),
                "the table's loop cues must be exactly the seven manifest loops (the per-step air-walk burst is NOT a loop)");
        assertEquals(7, expectedCues.size());
    }

    private static String code(Path file) throws IOException {
        String src = Files.readString(file, StandardCharsets.UTF_8);
        return src.replaceAll("(?s)/\\*.*?\\*/", " ").replaceAll("(?m)//.*$", " ");
    }

    private static boolean startsLoopFor(String code, String beat) {
        return Pattern.compile("LoopingSounds\\s*\\.\\s*startBeat\\s*\\([^;]*Beat\\s*\\.\\s*" + beat + "\\b", Pattern.DOTALL)
                .matcher(code).find();
    }

    @Test
    void everyLoopCueHasAStartSiteAndTheChargeLoopsHaveStopSites() throws IOException {
        // loop table cue -> source files that must start it (the Beat it plays is the cue's suffix)
        Map<String, List<String>> starts = new LinkedHashMap<>();
        starts.put("fire_fists.charge", List.of("network/CBeginChargePacket.java"));
        starts.put("lightning.charge", List.of("network/CBeginChargePacket.java"));
        starts.put("fire_stream.loop", List.of("ability/fire/FireStream.java", "ability/fire/FireStreamTrack.java"));
        starts.put("flame_knives_blowtorch.loop", List.of("ability/fire/FlameKnivesBlowtorch.java"));
        starts.put("fire_blade_disc.loop", List.of("ability/fire/FireBladeDisc.java"));
        starts.put("flame_shield.loop", List.of("entity/fire/FlameShieldConstruct.java"));
        starts.put("jet_propulsion.loop", List.of("entity/fire/JetPropulsionConstruct.java"));
        assertEquals(new TreeSet<>(FireCueTable.LOOP_CLIP_TICKS.keySet()), new TreeSet<>(starts.keySet()),
                "every loop cue in the table needs a row here (and a start site in the code)");
        List<String> problems = new ArrayList<>();
        starts.forEach((cue, files) -> {
            String beat = cue.endsWith(".charge") ? "CHARGE" : "LOOP";
            for (String f : files) {
                try {
                    if (!startsLoopFor(code(MAIN.resolve(f)), beat)) {
                        problems.add(cue + ": " + f + " has no LoopingSounds.startBeat(... Beat." + beat + " ...)");
                    }
                } catch (IOException e) {
                    problems.add(cue + ": cannot read " + f);
                }
            }
        });
        // The key-down loops end when the hold ends: release, cancel, and a replacing begin each stop it.
        for (String f : List.of("network/CUseAbilityPacket.java", "network/CCancelChargePacket.java",
                "network/CBeginChargePacket.java")) {
            if (!Pattern.compile("LoopingSounds\\s*\\.\\s*stop\\s*\\(").matcher(code(MAIN.resolve(f))).find()) {
                problems.add(f + " never calls LoopingSounds.stop(...): a charge loop would outlive the hold");
            }
        }
        assertTrue(problems.isEmpty(), String.join("\n", problems));
    }

    @Test
    void theStartSiteScanCanFail() {
        assertTrue(startsLoopFor("LoopingSounds.startBeat(p, \"charge\", id, Beat.CHARGE, 400);", "CHARGE"));
        assertFalse(startsLoopFor("FireCues.playBeat(level, p, id, Beat.CHARGE);", "CHARGE"));
        assertFalse(startsLoopFor("LoopingSounds.startBeat(p, \"loop\", id, Beat.LOOP, 400);", "CHARGE"));
    }

    @Test
    void theTableAllowsNoMoreThanOneLoopPerCueAndTheWallShieldKeepsItsOwnVanillaPulse() {
        assertFalse(FireCueTable.isLoopCue("flame_shield_wall.loop"),
                "the wall's pulse is a vanilla re-emit (the manifest's crackle belongs to the held shield and sphere)");
        assertTrue(FireCueTable.isLoopCue("flame_shield.loop"));
        assertTrue(FireCueTable.beatCue(FireCueTable.P + "flame_shield_sphere", Beat.LOOP).filter(FireCueTable::isLoopCue).isPresent(),
                "the sphere hums through its family root's crackle loop");
        assertTrue(FireCueTable.beatCue(FireCueTable.P + "fire_stream_track", Beat.LOOP).filter(FireCueTable::isLoopCue).isPresent(),
                "the tracking stream roars through its family root's loop");
        assertTrue(FireCueTable.beatCue(FireCueTable.P + "jet_propulsion_wall_run", Beat.LOOP).filter(FireCueTable::isLoopCue).isPresent(),
                "the wall run thrusts through its family root's loop");
    }
}
