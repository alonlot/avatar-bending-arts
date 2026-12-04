package com.avatarbending.core.sound;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.core.Element;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Plan 1E Task 11: the code-layered fire cue table (CONTROLLER_RULES "Sound layering is done in CODE").
 * Pure data, so every check runs without a game; the companion GameTest resolves every layer against the
 * REAL sound-event registry and plays cues through a real level.
 *
 * <p>What each group guards: the roster is covered (a new fire ability with no cue fails here), every
 * cue is playable (volume, pitch, delay and id syntax), every move sounds DISTINCT (no two cues share a
 * layer stack, a variant never shares its root's cast stack), and every vanilla id is a real 1.20.1 sound
 * event (a typo is a build failure, not a silent runtime error), checked against a fixture extracted from
 * vanilla's own sounds.json by {@code build_scripts/extract_vanilla_sound_events.py}.
 */
class FireCueTableTest {

    private static final Path VANILLA_EVENTS = Paths.get("src", "test", "resources", "vanilla_sound_events.txt");

    private static List<Ability> fireAbilities() {
        Abilities.bootstrap();
        List<Ability> out = new ArrayList<>();
        for (Ability a : Abilities.REGISTRY.all()) if (a.element() == Element.FIRE) out.add(a);
        return out;
    }

    private static Set<String> vanillaEvents() throws IOException {
        Set<String> names = new HashSet<>();
        for (String line : Files.readAllLines(VANILLA_EVENTS, StandardCharsets.UTF_8)) {
            if (!line.isBlank()) names.add(line.strip());
        }
        return names;
    }

    private static String path(String id) {
        return id.substring(id.indexOf(':') + 1);
    }

    // ------------------------------------------------------------------ roster coverage

    @Test
    void theRegistryHoldsTheThirtyThreeFireAbilities() {
        assertEquals(33, fireAbilities().size(), "the roster this task covers changed: update FireCueTable and this count");
    }

    @Test
    void everyFireAbilityMapsToAtLeastOneCueAndEveryNamedCueExists() {
        List<String> problems = new ArrayList<>();
        for (Ability a : fireAbilities()) {
            List<String> cues = FireCueTable.ABILITY_CUES.get(a.id());
            if (cues == null || cues.isEmpty()) {
                problems.add(a.id() + " has no cue");
                continue;
            }
            for (String cue : cues) {
                if (!FireCueTable.CUES.containsKey(cue)) problems.add(a.id() + " names a cue that does not exist: " + cue);
            }
        }
        assertTrue(problems.isEmpty(), "ability -> cue mapping gaps: " + problems);
    }

    @Test
    void noAbilityMapEntryNamesAnUnregisteredAbility() {
        Set<String> registered = new HashSet<>();
        for (Ability a : fireAbilities()) registered.add(a.id());
        Set<String> stale = new TreeSet<>(FireCueTable.ABILITY_CUES.keySet());
        stale.removeAll(registered);
        assertTrue(stale.isEmpty(), "ability map names ids that are not registered fire abilities: " + stale);
    }

    /** A cue named {@code <path>.<something>} belongs to the ability {@code <path>}: both directions must agree. */
    @Test
    void anAbilitysCueListIsExactlyTheCuesNamedAfterIt() {
        List<String> problems = new ArrayList<>();
        for (Ability a : fireAbilities()) {
            Set<String> listed = new TreeSet<>(FireCueTable.ABILITY_CUES.getOrDefault(a.id(), List.of()));
            Set<String> named = new TreeSet<>();
            for (String cue : FireCueTable.CUES.keySet()) {
                if (cue.startsWith(path(a.id()) + ".")) named.add(cue);
            }
            if (!listed.equals(named)) problems.add(a.id() + ": listed " + listed + " but cues named after it are " + named);
        }
        assertTrue(problems.isEmpty(), String.join("\n", problems));
    }

    @Test
    void everyCueBelongsToAnAbilityOrIsADeclaredWorldCue() {
        Set<String> owned = new HashSet<>(FireCueTable.WORLD_CUES);
        FireCueTable.ABILITY_CUES.values().forEach(owned::addAll);
        Set<String> orphans = new TreeSet<>(FireCueTable.CUES.keySet());
        orphans.removeAll(owned);
        assertTrue(orphans.isEmpty(), "cues nothing maps to (dead table rows): " + orphans);
        for (String world : FireCueTable.WORLD_CUES) {
            assertTrue(FireCueTable.CUES.containsKey(world), "WORLD_CUES names a missing cue: " + world);
        }
    }

    @Test
    void theTrialAndItemMomentsHaveCues() {
        for (String cue : List.of("awakening", "dancing_dragon.complete", "eternal_flame.feed", "stiletto.throw")) {
            assertTrue(FireCueTable.CUES.containsKey(cue), "missing world cue " + cue);
            assertTrue(FireCueTable.WORLD_CUES.contains(cue), "not declared a world cue: " + cue);
        }
    }

    /** The charge cue plays from the key-down hook, so exactly the abilities that charge have one. */
    @Test
    void aChargeCueExistsExactlyForTheAbilitiesThatUseCharge() {
        List<String> problems = new ArrayList<>();
        for (Ability a : fireAbilities()) {
            boolean has = FireCueTable.CUES.containsKey(Beat.CHARGE.cueName(a.id()));
            if (has != a.usesCharge()) {
                problems.add(a.id() + " usesCharge=" + a.usesCharge() + " but charge cue present=" + has);
            }
        }
        assertTrue(problems.isEmpty(), String.join("\n", problems));
    }

    @Test
    void everyAbilityHasACastBeatOfItsOwn() {
        for (Ability a : fireAbilities()) {
            assertTrue(FireCueTable.CUES.containsKey(Beat.CAST.cueName(a.id())), a.id() + " has no <name>.cast cue");
        }
    }

    // ------------------------------------------------------------------ playability

    @Test
    void everyCueHasLayersAndEveryLayerIsPlayable() {
        assertFalse(FireCueTable.CUES.isEmpty(), "the cue table is empty");
        List<String> problems = new ArrayList<>();
        FireCueTable.CUES.forEach((name, cue) -> {
            assertEquals(name, cue.name(), "cue stored under the wrong key");
            if (cue.layers().isEmpty()) problems.add(name + " has no layers");
            for (int i = 0; i < cue.layers().size(); i++) {
                for (String p : cue.layers().get(i).problems()) problems.add(name + " layer " + i + ": " + p);
            }
        });
        assertTrue(problems.isEmpty(), String.join("\n", problems));
    }

    @Test
    void theLayerValidatorRejectsEachKindOfBadLayer() {
        assertTrue(new SoundLayer("minecraft:block.fire.ambient", 1f, 1f, 0).problems().isEmpty());
        assertFalse(new SoundLayer("Minecraft:Block Fire", 1f, 1f, 0).problems().isEmpty(), "bad id");
        assertFalse(new SoundLayer("no_namespace", 1f, 1f, 0).problems().isEmpty(), "no namespace");
        assertFalse(new SoundLayer("minecraft:a", 0f, 1f, 0).problems().isEmpty(), "zero volume");
        assertFalse(new SoundLayer("minecraft:a", 2.5f, 1f, 0).problems().isEmpty(), "too loud");
        assertFalse(new SoundLayer("minecraft:a", 1f, 0.4f, 0).problems().isEmpty(), "pitch too low");
        assertFalse(new SoundLayer("minecraft:a", 1f, 2.1f, 0).problems().isEmpty(), "pitch too high");
        assertFalse(new SoundLayer("minecraft:a", 1f, 1f, -1).problems().isEmpty(), "negative delay");
        assertFalse(new SoundLayer("minecraft:a", 1f, 1f, 41).problems().isEmpty(), "delay over the bound");
        assertFalse(new SoundLayer("minecraft:a", Float.NaN, 1f, 0).problems().isEmpty(), "NaN volume");
    }

    @Test
    void pitchScalingClampsToTheAudibleRangeAndTheDelayIsBounded() {
        SoundLayer l = new SoundLayer("minecraft:a", 1f, 1.5f, 0);
        assertEquals(1.5f, l.withPitchScale(1f).pitch());
        assertEquals(0.75f, l.withPitchScale(0.5f).pitch(), 1e-6);
        assertEquals(SoundLayer.MAX_PITCH, l.withPitchScale(5f).pitch());
        assertEquals(SoundLayer.MIN_PITCH, l.withPitchScale(0.01f).pitch());
        assertEquals(1f, SoundLayer.clampPitch(Float.NaN));
        assertEquals(40, new SoundLayer("minecraft:a", 1f, 1f, 999).boundedDelay());
        assertEquals(0, new SoundLayer("minecraft:a", 1f, 1f, -5).boundedDelay());
    }

    // ------------------------------------------------------------------ distinctness

    @Test
    void noTwoCuesShareAnIdenticalLayerStack() {
        Map<List<SoundLayer>, String> seen = new HashMap<>();
        List<String> twins = new ArrayList<>();
        FireCueTable.CUES.forEach((name, cue) -> {
            String other = seen.put(cue.layers(), name);
            if (other != null) twins.add(other + " == " + name);
        });
        assertTrue(twins.isEmpty(), "cues that sound identical: " + twins);
    }

    @Test
    void everyVariantsCastDiffersFromItsRootsCast() {
        List<String> problems = new ArrayList<>();
        for (Ability a : fireAbilities()) {
            if (a.family().equals(a.id())) continue; // a root
            String own = Beat.CAST.cueName(a.id());
            String root = Beat.CAST.cueName(a.family());
            SoundCue variantCue = FireCueTable.CUES.get(own);
            SoundCue rootCue = FireCueTable.CUES.get(root);
            if (variantCue == null || rootCue == null) {
                problems.add(a.id() + ": missing " + own + " or " + root);
            } else if (variantCue.layers().equals(rootCue.layers())) {
                problems.add(a.id() + " casts with the same layers as its root " + a.family());
            }
        }
        assertTrue(problems.isEmpty(), String.join("\n", problems));
    }

    @Test
    void siblingVariantsOfAFamilyAlsoSoundDifferentFromEachOther() {
        Map<String, List<String>> byFamily = new HashMap<>();
        for (Ability a : fireAbilities()) byFamily.computeIfAbsent(a.family(), k -> new ArrayList<>()).add(a.id());
        List<String> problems = new ArrayList<>();
        byFamily.forEach((family, ids) -> {
            for (int i = 0; i < ids.size(); i++) {
                for (int j = i + 1; j < ids.size(); j++) {
                    SoundCue x = FireCueTable.CUES.get(Beat.CAST.cueName(ids.get(i)));
                    SoundCue y = FireCueTable.CUES.get(Beat.CAST.cueName(ids.get(j)));
                    if (x != null && y != null && x.layers().equals(y.layers())) {
                        problems.add(ids.get(i) + " and " + ids.get(j) + " cast identically");
                    }
                }
            }
        });
        assertTrue(problems.isEmpty(), String.join("\n", problems));
    }

    // ------------------------------------------------------------------ the vanilla oracle

    @Test
    void theOracleFixtureIsTheRealVanillaList() throws IOException {
        Set<String> events = vanillaEvents();
        assertTrue(events.size() > 1400, "fixture looks truncated: " + events.size());
        for (String known : List.of("block.fire.ambient", "entity.blaze.shoot", "item.firecharge.use",
                "entity.lightning_bolt.thunder")) {
            assertTrue(events.contains(known), "fixture lacks " + known);
        }
        assertFalse(events.contains("block.fire.ambiant"), "the fixture must not contain a typo");
    }

    @Test
    void everyVanillaSoundIdIsARealEvent() throws IOException {
        Set<String> events = vanillaEvents();
        List<String> bad = new ArrayList<>();
        FireCueTable.CUES.forEach((name, cue) -> {
            for (SoundLayer layer : cue.layers()) {
                String id = layer.soundId();
                if (id.startsWith("minecraft:")) {
                    if (!events.contains(id.substring("minecraft:".length()))) bad.add(name + " -> " + id);
                } else if (!id.startsWith("avatarbending:fire.")) {
                    // the Task 12 hook: custom layers are avatarbending:fire.<name> and nothing else
                    bad.add(name + " -> " + id + " (neither vanilla nor avatarbending:fire.<name>)");
                }
            }
        });
        assertTrue(bad.isEmpty(), "sound ids that are not real events: " + bad);
    }

    // ------------------------------------------------------------------ beat lookup

    @Test
    void beatLookupFindsTheVariantsOwnCueThenFallsBackToItsFamilyRoot() {
        String shield = FireCueTable.P + "flame_shield";
        String sphere = FireCueTable.P + "flame_shield_sphere";
        assertEquals("flame_shield.cast", FireCueTable.beatCue(shield, Beat.CAST).orElseThrow());
        assertEquals("flame_shield_sphere.cast", FireCueTable.beatCue(sphere, Beat.CAST).orElseThrow());
        // the sphere has no sustain of its own: it hums like its root
        assertEquals("flame_shield.loop", FireCueTable.beatCue(sphere, Beat.LOOP).orElseThrow());
        // a beat nobody has, and an id nobody knows, are empty (not an error)
        assertTrue(FireCueTable.beatCue(FireCueTable.P + "fire_blade", Beat.LOOP).isEmpty());
        assertTrue(FireCueTable.beatCue("avatarbending:not_an_ability", Beat.CAST).isEmpty());
    }

    @Test
    void everyFamilyRootEntryNamesARegisteredRoot() {
        Set<String> ids = new HashSet<>();
        Map<String, String> families = new HashMap<>();
        for (Ability a : fireAbilities()) {
            ids.add(a.id());
            families.put(a.id(), a.family());
        }
        for (var e : FireCueTable.FAMILY_ROOT.entrySet()) {
            assertEquals(families.get(e.getKey()), e.getValue(), "wrong family root for " + e.getKey());
        }
        for (Ability a : fireAbilities()) {
            if (!a.family().equals(a.id())) {
                assertEquals(a.family(), FireCueTable.FAMILY_ROOT.get(a.id()), "variant missing from FAMILY_ROOT: " + a.id());
            }
        }
    }
}
