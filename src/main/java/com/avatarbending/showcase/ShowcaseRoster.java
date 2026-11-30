package com.avatarbending.showcase;

import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.ChargeClock;
import com.avatarbending.core.Element;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Which takes the ability recorder plays for a {@code /bending showcase <target>} (dev tooling, see
 * {@code docs/superpowers/sdd/recorder/progress.md}). Pure: no Minecraft types, unit-tested.
 *
 * <p>A take is one performance of one variant of one family through the real client input path:
 * the bend key held for {@link Take#holdTicks()} client ticks with the variant's key held, then
 * released. Every variant gets a tap; a variant whose ability {@linkplain Ability#usesCharge() uses
 * charge} also gets a full-charge hold.
 *
 * <p>Targets: {@code all} (every family of every element, registry order), an element name
 * ({@code fire}), a family root id (all its variants) or a variant id (that variant only). Ids may
 * omit the {@code avatarbending:} namespace. A comma-separated list of targets plays each in turn.
 */
public final class ShowcaseRoster {
    /** A tap: key down for two client ticks (a quick press), so the server sees almost no charge. */
    public static final int TAP_TICKS = 2;
    /** A full charge: a few ticks past the charge clock's maximum so the server reads 1.0. */
    public static final int FULL_TICKS = ChargeClock.MAX_CHARGE_TICKS + 6;

    /** Staging extras some variants need to do anything at all (they never change the ability). */
    public static final String PROFILE_DEFAULT = "default";
    /** A tall wall right in front of the caster (Jet Propulsion's wall run needs a wall to climb). */
    public static final String PROFILE_WALL_AHEAD = "wall_ahead";

    /** A stone-brick wall five blocks ahead: rock shoes slide into it and cling (earth #9). */
    public static final String PROFILE_SLIDE_TO_WALL = "slide_to_wall";
    /** A wall right ahead under a stone ceiling, caster looking up: magnetization walks up it and onto the ceiling. */
    public static final String PROFILE_WALL_AND_CEILING = "wall_and_ceiling";

    /** A wall between the caster and the dummies, a sheep behind it and a hollow under the floor (earth #12). */
    public static final String PROFILE_SEISMIC_WALL = "seismic_wall";
    /** A hollow under the floor right beneath the caster (earth #12 cavity probe). */
    public static final String PROFILE_SEISMIC_HOLLOW = "seismic_hollow";
    /** The plain stage with the caster on bendable stone (earth #12 truth-seeing reads dummy 1). */
    public static final String PROFILE_SEISMIC_PLAIN = "seismic_plain";

    /** Iron blocks beside the caster to lift and shove, with iron in the pack for the shard cloud (earth #13). */
    public static final String PROFILE_METAL_HURL = "metal_hurl";
    /** An unbroken iron strip in the floor from the caster to the first dummy (earth #13 creeping metal). */
    public static final String PROFILE_METAL_RIPPLE = "metal_ripple";
    /** Iron and meteorite ingots in the pack (earth #13 metal armor). */
    public static final String PROFILE_METAL_ARMOR = "metal_armor";
    /** A cable spool in hand and a tall wall ahead to grapple to (earth #13). */
    public static final String PROFILE_METAL_GRAPPLE = "metal_grapple";
    /** A cable spool in hand on a long iron strip with no dummies in the way (earth #13 line skating). */
    public static final String PROFILE_METAL_SKATE = "metal_skate";

    private static final Map<String, String> PROFILES = Map.ofEntries(
            Map.entry("avatarbending:jet_propulsion_wall_run", PROFILE_WALL_AHEAD),
            Map.entry("avatarbending:rock_gloves_rock_shoes", PROFILE_SLIDE_TO_WALL),
            Map.entry("avatarbending:rock_gloves_magnetization", PROFILE_WALL_AND_CEILING),
            Map.entry("avatarbending:seismic_sense", PROFILE_SEISMIC_WALL),
            Map.entry("avatarbending:seismic_sense_truth_seeing", PROFILE_SEISMIC_PLAIN),
            Map.entry("avatarbending:seismic_sense_cavity_probe", PROFILE_SEISMIC_HOLLOW),
            Map.entry("avatarbending:metalbending", PROFILE_METAL_HURL),
            Map.entry("avatarbending:metalbending_creeping_metal", PROFILE_METAL_RIPPLE),
            Map.entry("avatarbending:metalbending_metal_armor", PROFILE_METAL_ARMOR));

    /**
     * Extra takes of a variant under another staging profile (the same ability, a different thing in
     * the caster's hand): {@code ability id -> {hold kind label, profile}}. Metalbending's L is a
     * grapple and its shift is line skating only with a cable spool held.
     */
    private static final Map<String, String[]> EXTRA_TAKES = Map.of(
            "avatarbending:metalbending", new String[]{"tap_spool", PROFILE_METAL_GRAPPLE},
            "avatarbending:metalbending_metal_armor", new String[]{"tap_spool", PROFILE_METAL_SKATE});

    private ShowcaseRoster() {}

    /**
     * One recorded performance.
     *
     * @param family     the family root id (what is learned and equipped)
     * @param abilityId  the id the client is expected to send at release
     * @param variant    which variant key is held at release
     * @param holdKind   {@code tap} or {@code full}
     * @param holdTicks  client ticks the bend key is held down
     * @param profile    staging profile ({@link #PROFILE_DEFAULT} or an extra)
     */
    public record Take(String family, String abilityId, AbilityVariant variant, String holdKind,
                       int holdTicks, String profile, Element element) {
        /** {@code run/showcase/<familyDir>/<variantDir>/}. */
        public String familyDir() {
            // NPC/Avatar lane scenes (NpcScenes) record under run/showcase/scene_<name>/.
            return profile.startsWith(NpcScenes.PREFIX) ? "scene_" + profile.substring(NpcScenes.PREFIX.length())
                    : AbilityRegistry.shortId(family);
        }

        public String variantDir() {
            return variant.name().toLowerCase(Locale.ROOT) + "_" + holdKind;
        }

        public String label() { return AbilityRegistry.shortId(abilityId) + " " + variantDir(); }
    }

    /** The takes for {@code target}; empty when the target names nothing registered. */
    public static List<Take> build(AbilityRegistry registry, String target) {
        String t = target == null ? "" : target.trim().toLowerCase(Locale.ROOT);
        List<Take> out = new ArrayList<>();
        if (t.isEmpty()) return out;
        if (t.startsWith(NpcScenes.PREFIX) && !t.contains(",")) { // NPC/Avatar lane: a staged scene, recorded like one take
            String scene = t.substring(NpcScenes.PREFIX.length());
            if (NpcScenes.NAMES.contains(scene) && registry.get("avatarbending:fire_fists").isPresent()) {
                out.add(new Take("avatarbending:fire_fists", "avatarbending:fire_fists", AbilityVariant.PRIMARY,
                        "tap", TAP_TICKS, NpcScenes.PREFIX + scene, Element.FIRE));
            }
            return out;
        }
        // Creature takes (creatures lane, append-only): creatures, creature:<species>[:<action>].
        if (!t.contains(",") && CreatureTakes.isCreatureTarget(t)) return CreatureTakes.build(t);
        if (t.contains(",")) { // a comma list: each part in order, a take listed twice played once
            for (String part : t.split(",")) {
                for (Take take : build(registry, part)) if (!out.contains(take)) out.add(take);
            }
            return out;
        }
        if (t.equals("all")) {
            for (Element e : Element.values()) {
                if (!e.isBender()) continue;
                for (Ability root : registry.familyRoots(e)) addFamily(registry, root, out);
            }
            return out;
        }
        Optional<Element> element = elementNamed(t);
        if (element.isPresent()) {
            for (Ability root : registry.familyRoots(element.get())) addFamily(registry, root, out);
            return out;
        }
        String id = AbilityRegistry.normalizeId(t);
        Optional<Ability> ability = registry.get(id);
        if (ability.isEmpty()) return out;
        if (ability.get().variant() == AbilityVariant.PRIMARY) {
            addFamily(registry, ability.get(), out);
        } else {
            Ability root = registry.familyRoot(id).orElseThrow();
            addVariant(root, ability.get(), out);
        }
        return out;
    }

    private static Optional<Element> elementNamed(String name) {
        for (Element e : Element.values()) {
            if (e.isBender() && e.getSerializedName().equals(name)) return Optional.of(e);
        }
        return Optional.empty();
    }

    private static void addFamily(AbilityRegistry registry, Ability root, List<Take> out) {
        for (AbilityVariant v : AbilityVariant.values()) {
            String id = registry.resolve(root.id(), v);
            if (v != AbilityVariant.PRIMARY && id.equals(root.id())) continue; // no such variant
            registry.get(id).ifPresent(a -> addVariant(root, a, out));
        }
    }

    private static void addVariant(Ability root, Ability ability, List<Take> out) {
        String profile = PROFILES.getOrDefault(ability.id(), PROFILE_DEFAULT);
        out.add(new Take(root.id(), ability.id(), ability.variant(), "tap", TAP_TICKS, profile,
                root.element()));
        if (ability.usesCharge()) {
            out.add(new Take(root.id(), ability.id(), ability.variant(), "full", FULL_TICKS, profile,
                    root.element()));
        }
        String[] extra = EXTRA_TAKES.get(ability.id());
        if (extra != null) {
            out.add(new Take(root.id(), ability.id(), ability.variant(), extra[0], TAP_TICKS, extra[1], root.element()));
        }
    }
}
