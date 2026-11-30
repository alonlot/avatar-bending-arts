package com.avatarbending.core.water;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Every Water sound cue id (water spec section 7, master spec 10.1). Pure: no Minecraft types,
 * so the catalog itself is unit tested. Ids are paths under the {@code avatarbending}
 * namespace ({@code avatarbending:water.release}).
 *
 * <p>Water cues swell rather than strike (the gathering draw, the sloshing held mass, the low
 * pressurized surge, the wet slap, the rolling stream loop); ice is the separate signature
 * palette (the crystalline freeze that stops then groans, the dry shatter, the travelling
 * tick of creeping ice, the sled's scraping hiss).
 */
public final class WaterSoundCatalog {
    private WaterSoundCatalog() {}

    /** The 16 ability family roots of the Phase 2 architecture contract, in contract order. */
    public static final List<String> FAMILIES = List.of(
            "stream_the_water", "water_bullet", "water_whip", "water_shield", "ice_claws",
            "water_cloak", "ice_spear", "ice_prison", "ice_sled", "ice_breath",
            "water_spout", "water_rings", "phase_change", "healing", "plantbending",
            "bloodbending");

    public static final List<String> PHASES = List.of("windup", "release", "impact", "loop");

    // --- Tier-3 hero cues (ruling P-9): Tier 2 until Task 14 generates them ---------------
    /** The element's signature release: a low pressurized surge. */
    public static final String RELEASE = "water.release";
    /** Every R-press freeze: a rising crystalline crackle that stops, then a low groan. */
    public static final String ICE_FREEZE = "water.ice_freeze";
    /** Water Whip: a rising draw into a sharp liquid crack. */
    public static final String WHIP = "water.whip";
    /** Ice Breath: inhale, held silence, soft hissing exhale, frost crackle. */
    public static final String ICE_BREATH = "water.ice_breath";
    /** Water Spout: deep rotating rumble with a hollow core, seamless loop. */
    public static final String SPOUT_LOOP = "water.spout_loop";
    /** Healing: the one non-percussive cue, a watery shimmer (silvery-blue glow). */
    public static final String HEALING = "water.healing";
    /** Bloodbending: a low wet pulse at heartbeat tempo. */
    public static final String BLOODBENDING = "water.bloodbending";
    /** The full moon rising (played by Plan A's LunarEvents). */
    public static final String FULL_MOON = "water.full_moon";

    public static final List<String> HERO = List.of(RELEASE, ICE_FREEZE, WHIP, ICE_BREATH,
            SPOUT_LOOP, HEALING, BLOODBENDING, FULL_MOON);

    // --- shared palette ---------------------------------------------------------------------
    public static final String DRAW = "water.draw";
    public static final String HOLD_SLOSH = "water.hold_slosh";
    public static final String IMPACT = "water.impact";
    public static final String STREAM_LOOP = "water.stream_loop";
    public static final String ICE_SHATTER = "water.ice_shatter";
    public static final String ICE_GROAN = "water.ice_groan";
    public static final String CREEPING_ICE = "water.creeping_ice";
    public static final String SLED = "water.sled";
    public static final String STEAM = "water.steam";
    public static final String PLANT = "water.plant";
    public static final String PLANT_WITHER = "water.plant_wither";
    public static final String FROST_SPREAD = "water.frost_spread";

    public static final List<String> PALETTE = List.of(DRAW, HOLD_SLOSH, IMPACT, STREAM_LOOP,
            ICE_SHATTER, ICE_GROAN, CREEPING_ICE, SLED, STEAM, PLANT,
            PLANT_WITHER, FROST_SPREAD);

    // --- item and culture cues (water spec 5 and 6) -----------------------------------------
    public static final String WATER_SKIN_FILL = "water.item.water_skin_fill";
    public static final String SPRING_DRAW = "water.item.spring_draw";
    public static final String VIAL_REVIVE = "water.item.vial_revive";
    public static final String BATTLE_CLUB_DISARM = "water.item.battle_club_disarm";
    public static final String JAW_BLADE_SENSE = "water.item.jaw_blade_sense";
    public static final String BOOMERANG_THROW = "water.item.boomerang_throw";
    public static final String BOOMERANG_CATCH = "water.item.boomerang_catch";
    public static final String FLOWER_STAR_THROW = "water.item.flower_star_throw";
    public static final String FLOWER_STAR_SHATTER = "water.item.flower_star_shatter";
    public static final String TANGLE_MINE_ARM = "water.item.tangle_mine_arm";
    public static final String TANGLE_MINE_BURST = "water.item.tangle_mine_burst";
    public static final String PUMP_SPRAY = "water.item.pump_spray";
    public static final String WOLF_SHIELD_THRUST = "water.item.wolf_shield_thrust";
    public static final String BETROTHAL_CARVE = "water.item.betrothal_carve";
    public static final String BETROTHAL_BOND = "water.item.betrothal_bond";
    public static final String BETROTHAL_PARTNER_FELL = "water.item.betrothal_partner_fell";
    public static final String SKIFF_PADDLE = "water.item.skiff_paddle";
    public static final String ICE_DODGING_START = "water.ice_dodging.start";
    public static final String ICE_DODGING_COLLISION = "water.ice_dodging.collision";
    public static final String ICE_DODGING_FINISH = "water.ice_dodging.finish";
    public static final String ICE_DODGING_MARK = "water.ice_dodging.mark";

    public static final List<String> ITEM_AND_CULTURE = List.of(WATER_SKIN_FILL, SPRING_DRAW,
            VIAL_REVIVE, BATTLE_CLUB_DISARM, JAW_BLADE_SENSE, BOOMERANG_THROW, BOOMERANG_CATCH,
            FLOWER_STAR_THROW, FLOWER_STAR_SHATTER, TANGLE_MINE_ARM, TANGLE_MINE_BURST,
            PUMP_SPRAY, WOLF_SHIELD_THRUST, BETROTHAL_CARVE, BETROTHAL_BOND,
            BETROTHAL_PARTNER_FELL, SKIFF_PADDLE, ICE_DODGING_START, ICE_DODGING_COLLISION,
            ICE_DODGING_FINISH, ICE_DODGING_MARK);

    /**
     * Tier-2 layering: cues that {@code WaterSoundPlayer} fires together with their primary
     * cue in the same tick (sounds.json alternatives are picked one at a time, never layered).
     */
    public static final Map<String, List<String>> LAYERS = Map.of(
            // Ice Prison seals: the freeze, then the structural groan of a whole dome of ice.
            "water.ice_prison.release", List.of(ICE_GROAN),
            // An ice spear striking still carries its water: shatter plus slap.
            "water.ice_spear.impact", List.of(IMPACT),
            // The spout rises out of a moving body of water.
            "water.water_spout.windup", List.of(STREAM_LOOP),
            // Pakku's counter is three phases in one exchange: freeze with a hiss of steam.
            "water.phase_change.release", List.of(STEAM));

    public static String familyCue(String root, String phase) {
        if (!FAMILIES.contains(root)) throw new IllegalArgumentException("unknown water family " + root);
        if (!PHASES.contains(phase)) throw new IllegalArgumentException("unknown sound phase " + phase);
        return "water." + root + "." + phase;
    }

    public static List<String> familyCues() {
        List<String> out = new ArrayList<>(FAMILIES.size() * PHASES.size());
        for (String root : FAMILIES) {
            for (String phase : PHASES) out.add("water." + root + "." + phase);
        }
        return Collections.unmodifiableList(out);
    }

    /** Hero, then palette, then family, then item/culture cues: the registration order. */
    public static List<String> all() {
        List<String> out = new ArrayList<>(HERO);
        out.addAll(PALETTE);
        out.addAll(familyCues());
        out.addAll(ITEM_AND_CULTURE);
        return Collections.unmodifiableList(out);
    }

    public static List<String> layersOf(String cue) {
        return LAYERS.getOrDefault(cue, List.of());
    }

    /** {@code water.spout_loop} → {@code spout_loop}: the OGG name under sounds/water/. */
    public static String heroFileName(String heroCue) {
        if (!HERO.contains(heroCue)) throw new IllegalArgumentException("not a hero cue: " + heroCue);
        return heroCue.substring("water.".length());
    }
}
