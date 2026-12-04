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
    /** Two tall walls facing each other 3 blocks apart, the caster against one (the wall run's wall-to-wall kicks). */
    public static final String PROFILE_WALL_SHAFT = "wall_shaft";
    /** A wall ahead (as wall_ahead) filmed from behind the caster's right, so the touched face is in view. */
    public static final String PROFILE_WALL_TOUCH = "wall_touch";
    /** A plate of iron blocks three blocks ahead of the caster, for this take only (fire: the blowtorch heats it). */
    public static final String PROFILE_IRON_TORCH = "iron_torch";
    /** Wall ahead, filmed from the caster's right side so the wall never hides the runner (jet propulsion wall run). */
    public static final String PROFILE_WALL_SIDE = "wall_side";
    /**
     * An open lane for a long horizontal flight (jet propulsion, air walk): no landmark pillars or back wall
     * along the line of travel, and the dummies stand off to the caster's left so nobody is crowded.
     */
    public static final String PROFILE_OPEN_LANE = "open_lane";
    /** A long strip of sand ahead of the caster, dummies off to the side (earth #11 sand sailing). */
    public static final String PROFILE_SAND_RUN = "sand_run";
    /**
     * Earth Wall's rock shield (lane-earth-a): the staging lifts the caster's shield out of the
     * ground just as the take starts recording, so the take's press shows the second input - the
     * hurl - after the lift (one take cannot press twice).
     */
    public static final String PROFILE_ROCK_SHIELD_RAISED = "rock_shield_raised";

    /** A stone-brick wall five blocks ahead: rock shoes slide into it and cling (earth #9). */
    public static final String PROFILE_SLIDE_TO_WALL = "slide_to_wall";
    /** A wall right ahead under a stone ceiling, caster looking up: magnetization walks up it and onto the ceiling. */
    public static final String PROFILE_WALL_AND_CEILING = "wall_and_ceiling";

    /** A slab of ice right ahead in the line of fire: ice tunneling melts a passage through it (water #13 shift). */
    public static final String PROFILE_ICE_WALL = "ice_wall";
    /** A wall between the caster and the dummies, a sheep behind it and a hollow under the floor (earth #12). */
    public static final String PROFILE_SEISMIC_WALL = "seismic_wall";
    /** A hollow under the floor right beneath the caster (earth #12 cavity probe). */
    public static final String PROFILE_SEISMIC_HOLLOW = "seismic_hollow";
    /** The plain stage with the caster on bendable stone (earth #12 truth-seeing reads dummy 1). */
    public static final String PROFILE_SEISMIC_PLAIN = "seismic_plain";
    /** A husk standing just ahead-left of the caster: inside the dust cloud and the storm (earth #10). */
    public static final String PROFILE_NEAR_DUMMY = "near_dummy";
    /** Earth ground deep enough for a full-height raise (Rock Column's 3-block column needs 4 below). */
    public static final String PROFILE_EARTH_DEEP = "earth_deep";

    /** Iron blocks beside the caster to lift and shove, with iron in the pack for the shard cloud (earth #13). */
    public static final String PROFILE_METAL_HURL = "metal_hurl";
    /** An unbroken iron strip in the floor from the caster to the first dummy (earth #13 creeping metal). */
    public static final String PROFILE_METAL_RIPPLE = "metal_ripple";
    /** Iron and meteorite ingots in the pack (earth #13 metal armor). */
    public static final String PROFILE_METAL_ARMOR = "metal_armor";
    /** Meteor fall (earth #15 shift) needs a drop of 3+ blocks: the caster is let fall from a perch like Mire's soft landing. */
    public static final String PROFILE_METEOR_PERCH = "meteor_perch";
    /** A cable spool in hand and a tall wall ahead to grapple to (earth #13). */
    public static final String PROFILE_METAL_GRAPPLE = "metal_grapple";
    /** A cable spool in hand on a long iron strip with no dummies in the way (earth #13 line skating). */
    public static final String PROFILE_METAL_SKATE = "metal_skate";

    /**
     * Earthquake Stomp (lane-earth-a): two extra dummies right beside the caster, inside a plain stomp's
     * 5-block radius (the stage's own dummies stand 7 or more ahead, out of it).
     */
    public static final String PROFILE_STOMP_NEAR = "stomp_near";
    /** Earthquake Stomp with a war hammer in the caster's hands (the hammer's reach covers dummy 1). */
    public static final String PROFILE_WAR_HAMMER = "war_hammer";
    /** Target name of the hammer takes (family earthquake_stomp, recorded under its own folder). */
    public static final String TARGET_STOMP_HAMMER = "earthquake_stomp_hammer";

    /** Earth Fists' low kick-launch: the tap with the caster looking down at the floor ahead (earth gap 13). */
    public static final String PROFILE_FISTS_KICK = "fists_kick";
    /** Target name of the kick take (family earth_fists, recorded under its own folder). */
    public static final String TARGET_FISTS_KICK = "earth_fists_kick";
    /** Degrees below the horizon the kick take looks (a kick is anything past EarthFistsRules.KICK_PITCH_DEG). */
    public static final float FISTS_KICK_PITCH = 30f;

    /**
     * The caster stands on a ledge {@code ShowcaseStage.LEDGE_HEIGHT} blocks up and walks off it after
     * the release (air lane: Air Bomb's PRIMARY only detonates on a landing from height).
     */
    public static final String PROFILE_LEDGE = "ledge";

    /**
     * The caster backs away from the dummies a few blocks after the release (fire lane: the Flame
     * Shield sphere follows the caster, "a sphere of fire that masks an escape").
     */
    public static final String PROFILE_STEP_OUT = "step_out";

    /**
     * The caster walks {@link #CIRCLE_LAPS} Baguazhang circles while the bend key is held (air lane:
     * Concussive Wake's charge is the laps walked), ending facing the dummies. Its long take is
     * labelled {@code laps}; the variant's ordinary standing tap is kept for comparison.
     */
    public static final String PROFILE_CIRCLE = "circle_walk";
    public static final int CIRCLE_LAPS = 3;
    /** Client ticks of the circle-walk hold: three laps at walking speed (radius about 1.7 blocks). */
    public static final int CIRCLE_HOLD_TICKS = 150;

    /** Coal lies right under where a placed air funnel's intake will hang (air lane: the coal cannon fires it). */
    public static final String PROFILE_FUNNEL_FEED = "funnel_feed";
    /** Arrows fly in at the caster from its left, one every 16 ticks (air lane: returning wind sends them back). */
    public static final String PROFILE_ARROWS_INCOMING = "arrows_incoming";
    /**
     * Returning wind's take (air lane): the caster races {@link #RACE_LAPS} tight laps while the key is held (its full take
     * holds {@link #RACE_HOLD_TICKS}), then the cyclone catches the arrows that fly in after the release.
     */
    public static final String PROFILE_ARROWS_RACE = "arrows_race";
    public static final int RACE_LAPS = 3;
    /** Three sprinted laps of about 2 blocks' radius (sprint speed 0.28 blocks/tick, 8 degrees a tick), turning left, away from the camera. */
    public static final int RACE_HOLD_TICKS = 135;

    /** Rival air balls fly in at the caster's front-left, each inside the swipe's reach at the strike (air lane: the redirect). */
    public static final String PROFILE_SWIPE_INCOMING = "swipe_incoming";
    /** Arrows the caster has just thrown are in flight at the strike (air lane: Air Pull's augment speeds them). */
    public static final String PROFILE_AUGMENT_THROWN = "augment_thrown";
    /** A funnel owned by the caster hangs ahead of it, its mouth turned away (air lane: Directed Funnel's aim turns it). */
    public static final String PROFILE_FUNNEL_PLACED = "funnel_placed";
    /** The airbender staff is in the caster's main hand (air lane: Air Blades' staff crescent). */
    public static final String PROFILE_AIR_STAFF = "air_staff";
    /** Wind chimes hang on a frame a few blocks ahead (air lane: Breath of Wind's amplify rings them). */
    public static final String PROFILE_CHIMES = "chimes";
    /** A chicken stands on a block in the look line (air lane: Air Ball's levitation lifts it into the sphere). */
    public static final String PROFILE_LEVITATE_LOAD = "levitate_load";

    /** Rival air blasts fly in at the caster while its guard is up (air lane: the shield turns them aside). */
    public static final String PROFILE_BLASTS_INCOMING = "blasts_incoming";
    /** A husk steps up and its blow lands during the stance (air lane: the stunning stance returns it). */
    public static final String PROFILE_STANCE_BLOW = "stance_blow";
    /** Six loose items lie round the caster (air lane: Air Pull's gather draws them in). */
    public static final String PROFILE_ITEMS_SCATTERED = "items_scattered";
    /** A rival's boulder flies in at the caster down the lane (air lane: a crescent splits it into dust). */
    public static final String PROFILE_ROCK_INCOMING = "rock_incoming";
    /** An air Avatar over a sand floor (air lane: the spout rises on a sand-loaded column, bigger in the Avatar State). */
    public static final String PROFILE_SPOUT_AVATAR_SAND = "spout_avatar_sand";
    /** A lava trough lies 4 to 8 blocks ahead at the height of the swing (air lane: a held swipe cools it to basalt). */
    public static final String PROFILE_LAVA_AHEAD = "lava_ahead";
    /** An Air Nomad stands beside a funnel of its own (air lane: the tornado merge takes both into one). */
    public static final String PROFILE_ALLY_FUNNEL = "ally_funnel";

    /** A husk stands 3 blocks from the caster at its left front (air lane: the twisting wind's shout staggers it). */
    public static final String PROFILE_SHOUT_NEAR = "shout_near";
    /** A wolf the caster has tamed waits 5 blocks ahead (air lane: the seeking spirit drifts to its bond). */
    public static final String PROFILE_SPIRIT_BOND = "spirit_bond";
    /** A pig stands where the cloud will be laid (air lane: cloudbending's platform carries a creature). */
    public static final String PROFILE_CLOUD_MOB = "cloud_mob";

    /** Rival air bullets fly in at the caster's palm from its left front for a while (air lane: the catch swallows them). */
    public static final String PROFILE_BULLETS_INCOMING = "bullets_incoming";

    /** A stone block three deep straight ahead in the line of fire: the water drill bores through it (water #11 R). */
    public static final String PROFILE_DRILL_WALL = "drill_wall";

    /** A small snow drift beside the water pool, in plain sight: the snowball is refused with no snow to pack (water). */
    public static final String PROFILE_SNOW = "snow_drift";

    /** A Fire Nation master hurls a real bolt at the caster once the redirection stance is up (fire lane). */
    public static final String PROFILE_LIGHTNING_INCOMING = "lightning_incoming";
    /**
     * Fire Stream's tracking missile (fire lane): the lock target stands about 27 degrees off the look line (inside the
     * 30 degree lock cone), the other dummies outside it, so the missile has to curve onto it.
     */
    public static final String PROFILE_TRACK_ASIDE = "track_aside";
    /** A Fire Nation master hurls a real fireball at the caster's flame shield once the disc is up (fire lane). */
    public static final String PROFILE_FIREBALL_INCOMING = "fireball_incoming";
    /** The same hurler looses the fireball while the shield is still new: the parry catches it and sends it back (fire lane). */
    public static final String PROFILE_FIREBALL_PARRY = "fireball_parry";
    /** A Fire Nation master 2 blocks away aims a bolt at the stance: the wrist is grabbed and the bolt goes up (fire lane). */
    public static final String PROFILE_LIGHTNING_GRAB = "lightning_grab";
    /**
     * Earth writing: the caster, holding a note named {@link ShowcaseStage#WRITING_TEXT}, looks at the floor
     * just short of the first dummy, so the text lies on the ground between caster and dummy. The
     * {@code _TOPDOWN} take is the same staging seen from straight above, where the letters can be read.
     */
    public static final String PROFILE_WRITING_AHEAD = "writing_ahead";
    public static final String PROFILE_WRITING_TOPDOWN = "writing_topdown";

    /** Lavabending (earth #14): the tap throws the disc at a dummy behind a two-plank wall that it burns through. */
    public static final String PROFILE_LAVA_DISC = "lava_disc";
    /** Lavabending's hold: the caster looks down at the ground under the first dummy, where the column erupts. */
    public static final String PROFILE_LAVA_COLUMN = "lava_column";
    /** Lava moat: the first dummy stands at the ring's radius straight ahead and is wading in the molten ring. */
    public static final String PROFILE_LAVA_MOAT = "lava_moat";
    /** Cool to stone: a moat of the caster's own is already molten round the caster, so there is something to cool. */
    public static final String PROFILE_LAVA_COOL = "lava_cool";

    /** Combustion: the first dummy stands 15 blocks straight ahead, with open floor around it for the crater. */
    public static final String PROFILE_COMBUSTION_FAR = "combustion_far";
    /** Combustion's misfire take: the same stage, and a blow lands on the caster a few ticks into the charge. */
    public static final String PROFILE_COMBUSTION_MISFIRE = "combustion_misfire";

    private static final Map<String, String> PROFILES = Map.ofEntries(
            Map.entry("avatarbending:combustion", PROFILE_COMBUSTION_FAR),
            Map.entry("avatarbending:combustion_spark", PROFILE_COMBUSTION_FAR),
            Map.entry("avatarbending:lavabending", PROFILE_LAVA_DISC),
            Map.entry("avatarbending:lavabending_lava_moat", PROFILE_LAVA_MOAT),
            Map.entry("avatarbending:lavabending_cool_to_stone", PROFILE_LAVA_COOL),
            Map.entry("avatarbending:lightning_redirect", PROFILE_LIGHTNING_INCOMING),
            Map.entry("avatarbending:flame_shield", PROFILE_FIREBALL_INCOMING),
            Map.entry("avatarbending:fire_stream_track", PROFILE_TRACK_ASIDE),
            // One staging profile per ability id (air mobility ids use ShowcaseMotion profiles).
            Map.entry("avatarbending:water_spout_drill", PROFILE_DRILL_WALL),
            Map.entry("avatarbending:water_bullet_snowball", PROFILE_SNOW),
            Map.entry("avatarbending:phase_change_tunnel", PROFILE_ICE_WALL),
            Map.entry("avatarbending:jet_propulsion_wall_run", PROFILE_WALL_SIDE),
            Map.entry("avatarbending:jet_propulsion", PROFILE_OPEN_LANE),
            Map.entry("avatarbending:jet_propulsion_air_walk", PROFILE_OPEN_LANE),
            Map.entry("avatarbending:earth_wall_rock_shield", PROFILE_ROCK_SHIELD_RAISED),
            Map.entry("avatarbending:rock_gloves_rock_shoes", PROFILE_SLIDE_TO_WALL),
            Map.entry("avatarbending:rock_gloves_magnetization", PROFILE_WALL_AND_CEILING),
            Map.entry("avatarbending:rock_column", PROFILE_EARTH_DEEP),
            Map.entry("avatarbending:rock_column_ground_shift", PROFILE_EARTH_DEEP),
            Map.entry("avatarbending:ice_sled_ramp", PROFILE_WALL_AHEAD),   // water-s2: ramp and hooks need a wall
            Map.entry("avatarbending:ice_spear_anchor", PROFILE_WALL_AHEAD),   // water-s2: the anchor is planted in a wall
            Map.entry("avatarbending:seismic_sense", PROFILE_SEISMIC_WALL),
            Map.entry("avatarbending:seismic_sense_truth_seeing", PROFILE_SEISMIC_PLAIN),
            Map.entry("avatarbending:seismic_sense_cavity_probe", PROFILE_SEISMIC_HOLLOW),
            Map.entry("avatarbending:dust_cloud", PROFILE_NEAR_DUMMY),
            Map.entry("avatarbending:dust_cloud_summon_the_storm", PROFILE_NEAR_DUMMY),
            Map.entry("avatarbending:sand_spout_sail", PROFILE_SAND_RUN),
            Map.entry("avatarbending:earth_wave_earth_elevator", PROFILE_WALL_AHEAD),
            Map.entry("avatarbending:wind_run_wall", PROFILE_WALL_AHEAD),
            Map.entry("avatarbending:flame_knives_heat_touch", PROFILE_WALL_TOUCH), // fire: a block within the touch's reach
            Map.entry("avatarbending:wind_run_water", ShowcaseMotion.PROFILE_WATER_AHEAD),
            Map.entry("avatarbending:air_scooter_passenger", ShowcaseMotion.PROFILE_CLOSE_DUMMY),
            Map.entry("avatarbending:air_scooter_wheel", ShowcaseMotion.PROFILE_TIMBER_AHEAD),
            Map.entry("avatarbending:air_bomb", PROFILE_LEDGE),
            Map.entry("avatarbending:flame_shield_sphere", PROFILE_STEP_OUT),
            Map.entry("avatarbending:concussive_wake", PROFILE_CIRCLE),
            Map.entry("avatarbending:concussive_wake_wide", PROFILE_CIRCLE),
            Map.entry("avatarbending:directed_funnel", PROFILE_FUNNEL_FEED),
            Map.entry("avatarbending:directed_funnel_returning", PROFILE_ARROWS_RACE),
            Map.entry("avatarbending:aircupressure_catch", PROFILE_BULLETS_INCOMING),
            Map.entry("avatarbending:earthquake_stomp", PROFILE_STOMP_NEAR),
            Map.entry("avatarbending:earth_gauntlet_earth_writing", PROFILE_WRITING_AHEAD),
            Map.entry("avatarbending:metalbending", PROFILE_METAL_HURL),
            Map.entry("avatarbending:metalbending_creeping_metal", PROFILE_METAL_RIPPLE),
            Map.entry("avatarbending:metalbending_metal_armor", PROFILE_METAL_ARMOR),
            Map.entry("avatarbending:earth_armor_meteor_fall", PROFILE_METEOR_PERCH),
            Map.entry("avatarbending:earth_armor_earth_tunneling", PROFILE_EARTH_DEEP), // a dive needs rock to go under
            // air lane: final-review staging (what each variant acts on must be in the take)
            Map.entry("avatarbending:air_swipe_redirect", PROFILE_SWIPE_INCOMING),
            Map.entry("avatarbending:air_pull_augment", PROFILE_AUGMENT_THROWN),
            Map.entry("avatarbending:directed_funnel_aim", PROFILE_FUNNEL_PLACED),
            Map.entry("avatarbending:air_blades_staff", PROFILE_AIR_STAFF),
            Map.entry("avatarbending:air_blades", PROFILE_ROCK_INCOMING),
            Map.entry("avatarbending:breath_of_wind_amplify", PROFILE_CHIMES),
            Map.entry("avatarbending:air_ball_levitate", PROFILE_LEVITATE_LOAD),
            Map.entry("avatarbending:air_shield", PROFILE_BLASTS_INCOMING),
            Map.entry("avatarbending:air_shield_stance", PROFILE_STANCE_BLOW),
            Map.entry("avatarbending:air_pull_gather", PROFILE_ITEMS_SCATTERED),
            Map.entry("avatarbending:tornado_merge", PROFILE_ALLY_FUNNEL),
            Map.entry("avatarbending:air_spout_cloud", PROFILE_CLOUD_MOB),
            Map.entry("avatarbending:breath_of_wind_twisting", PROFILE_SHOUT_NEAR),
            Map.entry("avatarbending:spiritual_projection_seek", PROFILE_SPIRIT_BOND));

    /**
     * Earth Wave's stair folding (lane-earth-a): the same shift variant as the earth elevator, aimed
     * at a stone-brick staircase climbing away from the caster. Recorded as an EXTRA tap take
     * ({@code shift_tap_stairs}) next to the elevator's own take.
     */
    public static final String PROFILE_STAIRCASE_AHEAD = "staircase_ahead";

    /**
     * The neutral-jing meter staged full (the caster has stood still for five seconds): the release gets the
     * Jing-full bonus. Earth Wave's outward surge draws the Dai Li palisade on it (its modifier has no held charge).
     */
    public static final String PROFILE_JING_FULL = "jing_full";

    /**
     * Rock Column's flying island: the neutral-jing meter staged full (as {@link #PROFILE_JING_FULL}) and five guards
     * standing close together ahead on the ground; the camera stands off to the side and back to see the plate rise and travel.
     */
    public static final String PROFILE_ISLAND = "island";

    /**
     * Mire's mud surge (mudbending on a Jing-full release): the neutral-jing meter staged full and the caster standing
     * knee-deep in a pool of slurry on the soil patch, the dummies ahead on the dirt.
     */
    public static final String PROFILE_MUD_SURGE = "mud_surge";

    /** A gravel floor round the caster and ahead (a loose source: Earth Wave's crest is a sheet of block particles). */
    public static final String PROFILE_GRAVEL_FLOOR = "gravel_floor";


    /**
     * Variants with a second staging (one extra tap take each): {@code ability id -> {hold kind label,
     * profile}}. Metalbending's L is a grapple and its shift is line skating only with a cable spool held.
     */
    private static final Map<String, String[]> EXTRA_TAKES = Map.ofEntries(
            Map.entry("avatarbending:earth_gauntlet_earth_writing", new String[]{"tap_topdown", PROFILE_WRITING_TOPDOWN}),
            Map.entry("avatarbending:earth_wave_earth_elevator", new String[]{"tap_stairs", PROFILE_STAIRCASE_AHEAD}),
            Map.entry("avatarbending:earth_wave_outward_surge", new String[]{"tap_jing", PROFILE_JING_FULL}),
            Map.entry("avatarbending:rock_column_ground_shift", new String[]{"tap_island", PROFILE_ISLAND}),
            Map.entry("avatarbending:mire_mudbending", new String[]{"tap_surge", PROFILE_MUD_SURGE}),
            Map.entry("avatarbending:metalbending", new String[]{"tap_spool", PROFILE_METAL_GRAPPLE}),
            Map.entry("avatarbending:metalbending_metal_armor", new String[]{"tap_spool", PROFILE_METAL_SKATE}),
            Map.entry("avatarbending:flame_knives_blowtorch", new String[]{"tap_iron", PROFILE_IRON_TORCH}),
            Map.entry("avatarbending:flame_shield", new String[]{"tap_parry", PROFILE_FIREBALL_PARRY}),
            Map.entry("avatarbending:lightning_redirect", new String[]{"tap_grab", PROFILE_LIGHTNING_GRAB}),
            Map.entry("avatarbending:combustion", new String[]{"misfire", PROFILE_COMBUSTION_MISFIRE, "full"}),
            // air lane: a third entry makes the extra take a full-length hold
            Map.entry("avatarbending:air_spout", new String[]{"full_avatar_sand", PROFILE_SPOUT_AVATAR_SAND, "full"}),
            Map.entry("avatarbending:air_swipe", new String[]{"full_lava", PROFILE_LAVA_AHEAD, "full"}));

    /** A third staging for some variants (one more tap take each). */
    private static final Map<String, String[]> EXTRA_TAKES_2 = Map.of(
            "avatarbending:earth_wave_outward_surge", new String[]{"tap_gravel", PROFILE_GRAVEL_FLOOR});

    /** Abilities whose held ("full") take is staged differently from their tap: {@code ability id -> profile}. */
    private static final Map<String, String> FULL_PROFILES = Map.of(
            "avatarbending:lavabending", PROFILE_LAVA_COLUMN);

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
            if (PROFILE_WAR_HAMMER.equals(profile)) return TARGET_STOMP_HAMMER; // the hammer takes get their own folder
            if (PROFILE_FISTS_KICK.equals(profile)) return TARGET_FISTS_KICK; // so does the kick
            // NPC/Avatar lane scenes (NpcScenes) record under run/showcase/scene_<name>/.
            if (ShowcaseMotion.PROFILE_FLIGHT.equals(profile)) return "air_flight"; // air mobility: not an ability
            if (ShowcaseMotion.LEAP_TAKE.equals(abilityId)) return "wind_run_leap"; // a Wind Run take of its own: the leap
            if (ShowcaseMotion.WALL_KICKS_TAKE.equals(abilityId)) return "wind_run_wall_kicks"; // the wall run up a two-wall gap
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
        List<Take> all = buildAll(registry, target);
        // Dev knob: -Davatarbending.showcase.only=<family>/<variant>_<hold>,... keeps only those takes (a re-record of one take).
        String only = System.getProperty("avatarbending.showcase.only", "").trim();
        if (only.isEmpty()) return all;
        List<String> keep = List.of(only.split(","));
        List<Take> out = new ArrayList<>();
        for (Take take : all) if (keep.contains(take.familyDir() + "/" + take.variantDir())) out.add(take);
        return out;
    }

    private static List<Take> buildAll(AbilityRegistry registry, String target) {
        String t = target == null ? "" : target.trim().toLowerCase(Locale.ROOT);
        List<Take> out = new ArrayList<>();
        if (t.isEmpty()) return out;
        if (t.startsWith(NpcScenes.PREFIX) && !t.contains(",")) { // NPC/Avatar lane: a staged scene, recorded like one take
            String scene = t.substring(NpcScenes.PREFIX.length());
            if ((NpcScenes.NAMES.contains(scene) || FireScenes.NAMES.contains(scene) // + fire lane scenes
                    || WaterScenes.NAMES.contains(scene)) // water lane

                    && registry.get("avatarbending:fire_fists").isPresent()) {
                out.add(new Take("avatarbending:fire_fists", scene.equals("avatar_state_fly") ? ShowcaseMotion.AVATAR_FLY_TAKE
                        : "avatarbending:fire_fists", AbilityVariant.PRIMARY,
                        "tap", TAP_TICKS, NpcScenes.PREFIX + scene, Element.FIRE));
            }
            return out;
        }
        // Earthquake Stomp with a war hammer (earth lane): the root's tap and hold, the hammer in hand.
        String bare = t.startsWith("avatarbending:") ? t.substring("avatarbending:".length()) : t;
        if (bare.equals(TARGET_STOMP_HAMMER)) {
            Optional<Ability> root = registry.get("avatarbending:earthquake_stomp");
            if (root.isPresent()) {
                out.add(new Take(root.get().id(), root.get().id(), AbilityVariant.PRIMARY, "tap", TAP_TICKS,
                        PROFILE_WAR_HAMMER, root.get().element()));
                out.add(new Take(root.get().id(), root.get().id(), AbilityVariant.PRIMARY, "full", FULL_TICKS,
                        PROFILE_WAR_HAMMER, root.get().element()));
            }
            return out;
        }
        // Earth Fists' low kick (earth lane): the root's tap with the look pitched down at the floor.
        if (bare.equals(TARGET_FISTS_KICK)) {
            Optional<Ability> root = registry.get("avatarbending:earth_fists");
            if (root.isPresent()) {
                out.add(new Take(root.get().id(), root.get().id(), AbilityVariant.PRIMARY, "tap", TAP_TICKS,
                        PROFILE_FISTS_KICK, root.get().element()));
            }
            return out;
        }
        // Creature takes (creatures lane, append-only): creatures, creature:<species>[:<action>].
        if (!t.contains(",") && CreatureTakes.isCreatureTarget(t)) return CreatureTakes.build(t);
        // Air gear takes (append-only): air_gear, air_glider, air_tattoo, air_items.
        if (!t.contains(",") && GearTakes.isGearTarget(t)) return GearTakes.build(t);
        if (t.equals("air_flight") || t.equals(ShowcaseMotion.FLIGHT_TAKE)) { // air mobility: unassisted flight (R-FLIGHT)
            if (registry.get("avatarbending:air_spout").isPresent()) {
                out.add(new Take("avatarbending:air_spout", ShowcaseMotion.FLIGHT_TAKE, AbilityVariant.PRIMARY, "tap",
                        TAP_TICKS, ShowcaseMotion.PROFILE_FLIGHT, Element.AIR));
            }
            return out;
        }
        if (t.equals("wind_run_wall_kicks") || t.equals(ShowcaseMotion.WALL_KICKS_TAKE)) { // air mobility: the wall run's wall-to-wall kicks
            if (registry.get("avatarbending:wind_run_wall").isPresent()) {
                out.add(new Take("avatarbending:wind_run", ShowcaseMotion.WALL_KICKS_TAKE, AbilityVariant.MODIFIER, "full",
                        FULL_TICKS, PROFILE_WALL_SHAFT, Element.AIR));
            }
            return out;
        }
        if (t.equals("wind_run_leap") || t.equals(ShowcaseMotion.LEAP_TAKE)) { // air mobility: the Wind Run leap (a jump during the run)
            if (registry.get("avatarbending:wind_run").isPresent()) {
                out.add(new Take("avatarbending:wind_run", ShowcaseMotion.LEAP_TAKE, AbilityVariant.PRIMARY, "tap",
                        TAP_TICKS, PROFILE_OPEN_LANE, Element.AIR));
            }
            return out;
        }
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
        if (PROFILE_CIRCLE.equals(profile)) { // the standing tap, then the walked laps
            out.add(new Take(root.id(), ability.id(), ability.variant(), "tap", TAP_TICKS, PROFILE_DEFAULT,
                    root.element()));
            out.add(new Take(root.id(), ability.id(), ability.variant(), "laps", CIRCLE_HOLD_TICKS, PROFILE_CIRCLE,
                    root.element()));
            return;
        }
        out.add(new Take(root.id(), ability.id(), ability.variant(), "tap", TAP_TICKS, profile,
                root.element()));
        if (ability.usesCharge()) {
            out.add(new Take(root.id(), ability.id(), ability.variant(), "full",
                    PROFILE_ARROWS_RACE.equals(profile) ? RACE_HOLD_TICKS : FULL_TICKS,
                    FULL_PROFILES.getOrDefault(ability.id(), profile), root.element()));
        }
        String[] extra = EXTRA_TAKES.get(ability.id());
        if (extra != null) {
            out.add(new Take(root.id(), ability.id(), ability.variant(), extra[0], extra.length > 2 ? FULL_TICKS : TAP_TICKS,
                    extra[1], root.element()));
        }
        String[] third = EXTRA_TAKES_2.get(ability.id());
        if (third != null) {
            out.add(new Take(root.id(), ability.id(), ability.variant(), third[0], TAP_TICKS, third[1], root.element()));
        }
    }
}
