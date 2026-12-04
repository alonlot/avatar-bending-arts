package com.avatarbending.ability.water;

import com.avatarbending.core.water.WaterWhipRules;
import com.avatarbending.core.water.WaterAbilityIds;
import com.avatarbending.core.water.IceSledRules;
import com.avatarbending.primitive.AirborneHold;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.AnimationClipSet;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The waterbending animation catalog: for each of the 47 water ability ids, its clip set (windup,
 * charge loop, release, modifier) and its <b>strike time</b>, the beat in the RELEASE clip at
 * which the water leaves the palms ({@link AnimationBinding#register(String, AnimationClipSet,
 * float)}). Pure Java, no Minecraft types.
 *
 * <p>The clips are {@code assets/avatarbending/player_animation/<clip>.json}, written by
 * {@code build_scripts/anim_preview/water_clips.py} (the readable source of every pose; JSON
 * cannot carry comments) and previewed by {@code water_preview.py}. Naming: every water clip
 * starts with {@code water_}: {@link #clipBase} is the ability name, prefixed with {@code water_}
 * unless it already starts with it ({@code stream_the_water -> water_stream_the_water},
 * {@code water_bullet -> water_bullet}). Per family:
 * <ul>
 *   <li>{@code <family>_windup}: neutral to the family's ready pose; shared by all three ids;</li>
 *   <li>{@code <family>_charge_loop}: only for families whose root has a hold-L charge
 *       ({@link #LOOP_FAMILIES}); also offered to the variants, which simply never reach it on a
 *       tap;</li>
 *   <li>{@code <id>_release}: one per ability id, starting on the ready pose and ending on
 *       neutral. The root's MODIFIER slot is its R variant's release, as the fire families do.</li>
 * </ul>
 * Style: Tai Chi (rooted, circular, push-pull, the waist drives the hands), except Plantbending
 * (Foggy Swamp: rigid back, propeller arms, stomps) and Bloodbending (rigid, abrupt marionette).
 *
 * <p>Not wired by this class. The integrator adds, inside {@code Abilities.bootstrap()} after the
 * water abilities are registered: {@code WaterAnimations.registerAll(ANIMATIONS);}
 */
public final class WaterAnimations {

    /** Clip ids are this mod's animation ids: {@code avatarbending:<clip base>_<phase>}. */
    public static final String CLIP_NAMESPACE = WaterAbilityIds.NAMESPACE + ":";

    /** Family roots whose L can be held (spec section 2 "hold L"), so they have a charge loop. */
    public static final Set<String> LOOP_FAMILIES = Set.of(
            "stream_the_water", "water_bullet", "water_whip", "water_shield", "ice_spear", "ice_prison",
            "ice_breath", "water_spout", "healing", "plantbending", "bloodbending");

    /**
     * Seconds into each id's release clip at which the water leaves the palms. Whole ticks
     * (multiples of 0.05), copied from {@code water_clips.py}'s {@code strike=} values;
     * {@code WaterAnimationClipTest} checks each one lies inside its release clip.
     */
    private static final Map<String, Float> STRIKES = Map.ofEntries(
            Map.entry("stream_the_water", 0.65f),
            Map.entry("stream_the_water_freeze", 0.55f),
            Map.entry("stream_the_water_return", 0.75f),
            Map.entry("water_bullet", 0.55f),
            Map.entry("water_bullet_frozen", 0.5f),
            Map.entry("water_bullet_snowball", 0.7f),
            Map.entry("water_whip", 0.3f),   // the snap: strike 6 ticks after the release (fight feel 1.1 Light class)
            Map.entry("water_whip_ice", 0.5f),
            Map.entry("water_whip_kick", 0.55f),
            Map.entry("water_shield", 0.45f),
            Map.entry("water_shield_ice_wall", 0.7f),
            Map.entry("water_shield_sphere", 1.0f),
            Map.entry("ice_claws", 0.5f),
            Map.entry("ice_claws_darts", 0.55f),
            Map.entry("ice_claws_gauntlet", 0.6f),
            Map.entry("water_cloak", 0.5f),
            Map.entry("water_cloak_octopus", 0.6f),
            Map.entry("water_cloak_ice_spears", 0.55f),
            Map.entry("ice_spear", 0.4f),
            Map.entry("ice_spear_discs", 0.45f),
            Map.entry("ice_spear_anchor", 0.5f),
            Map.entry("ice_prison", 0.5f),
            Map.entry("ice_prison_encase", 1.2f),
            Map.entry("ice_prison_line", 0.75f),
            Map.entry("ice_sled", 0.45f),
            Map.entry("ice_sled_ramp", 0.7f),
            Map.entry("ice_sled_mist_step", 0.3f),
            Map.entry("ice_breath", 0.55f),
            Map.entry("ice_breath_steam", 0.6f),
            Map.entry("ice_breath_condense", 0.8f),
            Map.entry("water_spout", 0.8f),
            Map.entry("water_spout_drill", 0.55f),
            Map.entry("water_spout_maelstrom", 0.8f),
            Map.entry("water_rings", 0.8f),
            Map.entry("water_rings_razor", 0.5f),
            Map.entry("water_rings_suspend_rain", 1.2f),
            Map.entry("phase_change", 0.8f),
            Map.entry("phase_change_counter", 1.15f),   // beat 2 of Pakku's counter: the palm freezes the sheet
            Map.entry("phase_change_tunnel", 0.65f),
            Map.entry("healing", 0.6f),
            Map.entry("healing_ally", 0.6f),
            Map.entry("healing_cleanse", 1.15f),
            Map.entry("plantbending", 0.6f),
            Map.entry("plantbending_drain", 0.9f),
            Map.entry("plantbending_liquids", 0.6f),
            Map.entry("bloodbending", 0.2f),
            Map.entry("bloodbending_marionette", 0.15f));

    /** One ability's binding: its id path (no namespace), clips and strike time. */
    public record Entry(String ability, AnimationClipSet clips, float strikeSeconds) {
        /** The namespaced ability id the binding is registered under. */
        public String abilityId() { return WaterAbilityIds.id(ability); }
    }

    private static final Map<String, Entry> ENTRIES = new LinkedHashMap<>();

    static {
        for (WaterAbilityIds.Family f : WaterAbilityIds.FAMILIES) {
            String windup = clipId(f.root(), "windup");
            String loop = LOOP_FAMILIES.contains(f.root()) ? clipId(f.root(), "charge_loop") : null;
            for (String name : f.names()) {
                String modifier = name.equals(f.root()) ? clipId(f.modifier(), "release") : null;
                put(name, new AnimationClipSet(windup, loop, clipId(name, "release"), modifier));
            }
        }
        if (ENTRIES.size() != STRIKES.size()) {
            throw new IllegalStateException("strike table and roster disagree: " + STRIKES.size()
                    + " strikes for " + ENTRIES.size() + " abilities");
        }
    }

    private static void put(String name, AnimationClipSet clips) {
        Float strike = STRIKES.get(name);
        if (strike == null) throw new IllegalStateException("no strike time for " + name);
        ENTRIES.put(name, new Entry(name, clips, strike));
    }

    private WaterAnimations() {}

    /** {@code stream_the_water -> water_stream_the_water}; {@code water_bullet -> water_bullet}. */
    public static String clipBase(String idOrName) {
        String n = WaterAbilityIds.name(idOrName);
        return n.startsWith("water_") ? n : "water_" + n;
    }

    /** The namespaced clip id for an ability (or family root) and a phase suffix. */
    public static String clipId(String idOrName, String phase) {
        return CLIP_NAMESPACE + clipBase(idOrName) + "_" + phase;
    }

    /** Every entry, in roster order (family by family, root, R, shift). */
    public static List<Entry> all() {
        return Collections.unmodifiableList(new ArrayList<>(ENTRIES.values()));
    }

    /** The entry for an ability id or name; throws for anything that is not a water ability. */
    public static Entry entry(String idOrName) {
        Entry e = ENTRIES.get(WaterAbilityIds.name(idOrName));
        if (e == null) throw new IllegalArgumentException("not a waterbending ability: " + idOrName);
        return e;
    }

    public static AnimationClipSet clips(String idOrName) { return entry(idOrName).clips(); }

    public static float strikeSeconds(String idOrName) { return entry(idOrName).strikeSeconds(); }

    /** Tick of {@code water_ice_sled_release} where its pose equals the first frame of the ride hold. */
    public static final int SLED_HOLD_HANDOFF_TICKS = 18;

    /** Registers all 47 water bindings (ids namespaced, e.g. {@code avatarbending:water_whip}). */
    public static void registerAll(AnimationBinding animations) {
        for (Entry e : ENTRIES.values()) {
            animations.register(e.abilityId(), e.clips(), e.strikeSeconds());
        }
        // A held whip lashes with both arms in turn (the twin whips): its own release clip, same strike beat.
        animations.registerChargedRelease("avatarbending:water_whip", clipId("water_whip", "full_release"),
                WaterWhipRules.FULL_CHARGE);
        // A held Water Rings aimed at a foe winds Pakku's snare: both hands circle round each other like winding a
        // reel (its own release clip, same strike beat; a hold with no foe aimed plays it too).
        animations.registerChargedRelease("avatarbending:water_rings", clipId("water_rings", "snare_release"),
                WaterCast.HOLD_THRESHOLD);
        // The sled ride: the release's low crouch is held (swaying) for as long as the caster rides, then stands up.
        animations.registerAirborneHold(new AirborneHold(clipId("ice_sled", "release"), SLED_HOLD_HANDOFF_TICKS,
                CLIP_NAMESPACE + "ice_sled_ride_hold", CLIP_NAMESPACE + "ice_sled_ride_land",
                IceSledRules.SLED_TICKS + 20, true));
    }
}
