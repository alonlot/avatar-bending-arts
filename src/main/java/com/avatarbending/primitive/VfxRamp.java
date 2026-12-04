package com.avatarbending.primitive;

/**
 * The named colour ramps an effect can ask for (Plan 1D task F3, controller ruling R-VFX). Pure:
 * an ability names a ramp in its {@code VfxSpec}; the client samples the matching
 * {@link ColorRamp} over each particle's life (and along each ribbon). The flame sprite sheet is
 * greyscale, so the ramp is the ONLY source of colour - which is what lets blue fire exist.
 *
 * <p>Every ramp starts and ends at alpha 0 (additive sprites otherwise pop in/out). The wire id
 * is explicit rather than {@link #ordinal()} so reordering constants never changes the packet
 * format; append new ramps with a new id, never reuse one.
 */
public enum VfxRamp {

    /** Ordinary firebending orange (fight feel 1.7 / 2.1): one solid shape in four flat tones, core #fcf7af, #f5d34b,
     *  #f8991a, #c14b11, with the darker rim #af2809 at the tail. Flat: drawn opaque and cel shaped, never additive
     *  white-hot. */
    FIRE(0, flatRamp(0xfcf7af, 0xf5d34b, 0xf8991a, 0xc14b11, 0xaf2809), true),

    /** Azula's blue fire (opt-in, MASTER only; /bending bluefire): the blue tones #e0f9fc, #a4f4fc, #59d8f9, #5191ba, the
     *  last also the rim, on FIRE's keyframe times and alpha envelope; flat like FIRE. */
    BLUE_FIRE(1, flatRamp(0xe0f9fc, 0xa4f4fc, 0x59d8f9, 0x5191ba, 0x5191ba), true),

    /** The additive white-hot fire look FIRE had before fight feel 2.1 (wire id 44), kept for the other elements that
     *  borrow fire's colour (metalbending sparks, the Avatar State). */
    FIRE_GLOW(44, new ColorRamp(
            new ColorRamp.Stop(0.00f, 1.00f, 0.95f, 0.55f, 0.00f),
            new ColorRamp.Stop(0.10f, 1.00f, 0.85f, 0.12f, 0.95f),
            new ColorRamp.Stop(0.55f, 0.95f, 0.55f, 0.02f, 0.85f),
            new ColorRamp.Stop(1.00f, 0.35f, 0.10f, 0.05f, 0.00f))),

    /** The pale additive blue FIRE's blue sibling had before 2.1 (wire id 45): energybending's light keeps this look. */
    BLUE_GLOW(45, new ColorRamp(
            new ColorRamp.Stop(0.00f, 0.88f, 0.95f, 1.00f, 0.00f),
            new ColorRamp.Stop(0.10f, 0.60f, 0.93f, 0.99f, 0.95f),
            new ColorRamp.Stop(0.55f, 0.30f, 0.62f, 0.90f, 0.85f),
            new ColorRamp.Stop(1.00f, 0.10f, 0.30f, 0.65f, 0.00f))),

    /** Lightning generation/redirection: flashes white almost immediately, decays through cyan
     *  to teal, and is mostly gone by mid-life - a spark, not a flame. */
    LIGHTNING(2, new ColorRamp(
            new ColorRamp.Stop(0.00f, 1.00f, 1.00f, 1.00f, 0.00f),
            new ColorRamp.Stop(0.04f, 1.00f, 1.00f, 1.00f, 1.00f),
            new ColorRamp.Stop(0.30f, 0.75f, 0.95f, 1.00f, 0.60f),
            new ColorRamp.Stop(0.60f, 0.30f, 0.75f, 0.82f, 0.15f),
            new ColorRamp.Stop(1.00f, 0.20f, 0.55f, 0.70f, 0.00f))),

    /** Grey smoke/soot. Note: on an ADDITIVE render type (flame embers, ribbons) a dark ramp can
     *  only brighten, so it reads as a faint grey haze; for real occluding smoke use a vanilla
     *  sprite such as {@code minecraft:large_smoke}, which ignores ramps. */
    SMOKE(3, new ColorRamp(
            new ColorRamp.Stop(0.00f, 0.40f, 0.38f, 0.36f, 0.00f),
            new ColorRamp.Stop(0.15f, 0.34f, 0.33f, 0.32f, 0.55f),
            new ColorRamp.Stop(0.70f, 0.25f, 0.25f, 0.25f, 0.35f),
            new ColorRamp.Stop(1.00f, 0.18f, 0.18f, 0.18f, 0.00f))),

    // Phase 2 water (Plan D Task 5). Wire ids 16-31 are reserved for water (ruling R-T1-4) so other
    // elements append from 4 upward without colliding. Stop tables live in primitive/water/WaterRamps.
    WATER(16, com.avatarbending.primitive.water.WaterRamps.WATER),
    ICE(17, com.avatarbending.primitive.water.WaterRamps.ICE),
    VAPOR(18, com.avatarbending.primitive.water.WaterRamps.VAPOR),
    HEALING(19, com.avatarbending.primitive.water.WaterRamps.HEALING),
    BLOOD(20, com.avatarbending.primitive.water.WaterRamps.BLOOD),

    // Earth (wire ids 4-7 are earth's): dust, debris and smoke tinted like the block. Stops in primitive/earth/EarthRamps.
    EARTH_DIRT(4, com.avatarbending.primitive.earth.EarthRamps.DIRT),
    EARTH_STONE(5, com.avatarbending.primitive.earth.EarthRamps.STONE),
    EARTH_DARK(6, com.avatarbending.primitive.earth.EarthRamps.DARK),
    EARTH_SAND(7, com.avatarbending.primitive.earth.EarthRamps.SAND),

    // Lavabending (earth #14). Wire ids 28-29 are the first free ones after the fire whip layers (24-27):
    // fire 0-3, earth 4-7, air 8-15 (10-12 used), water 16-31 reserved with 16-21 used, 22-23 free, 28-29 lava.
    // Stop tables live in primitive/earth/EarthRamps.
    LAVA(28, com.avatarbending.primitive.earth.EarthRamps.LAVA),
    LAVA_CRUST(29, com.avatarbending.primitive.earth.EarthRamps.LAVA_CRUST),

    // Plan 4B air (ruling R4B-RAMP, drift E23). Wire ids 8-15 are reserved for air; earth takes 4-7.
    // Stop tables live in primitive/air/AirRamps.
    AIR(10, com.avatarbending.primitive.air.AirRamps.AIR),
    AIR_CYAN(9, com.avatarbending.primitive.air.AirRamps.AIR_CYAN),
    AIR_STREAK(11, com.avatarbending.primitive.air.AirRamps.AIR_STREAK),
    AIR_DUST(12, com.avatarbending.primitive.air.AirRamps.AIR_DUST),
    AIR_BILLOW(13, com.avatarbending.primitive.air.AirRamps.AIR_BILLOW),
    AIR_TEAL(14, com.avatarbending.primitive.air.AirRamps.AIR_TEAL),
    AIR_GREY(15, com.avatarbending.primitive.air.AirRamps.AIR_GREY),
    /** Wire id 38 (the coordinator reserves 32-33; 38 and up for new ramps): the sand-loaded column of an Avatar State spout. */
    AIR_SAND(38, com.avatarbending.primitive.air.AirRamps.AIR_SAND),
    /** Wire id 39: Air Swipe's flat lens band (show: #BFE3E8, about 80 % opaque, a bright white core line over it). */
    AIR_LENS(39, com.avatarbending.primitive.air.AirRamps.AIR_LENS),
    /** Wire id 40: flat two-tone beige dust (fight feel 1.7): air dust puffs and billow plumes; 52-55 stay reserved for combat-core. */
    AIR_BEIGE(40, com.avatarbending.primitive.air.AirRamps.AIR_BEIGE),
    /** Wire ids 41-43: the Avatar State's big moves (fight feel 2.5): white water, the white stroke / ground ring, the translucent dome. */
    WATER_WHITE(41, com.avatarbending.primitive.avatar.BigMoveRamps.WATER_WHITE),
    RING_WHITE(42, com.avatarbending.primitive.avatar.BigMoveRamps.RING_WHITE),
    DOME_GLASS(43, com.avatarbending.primitive.avatar.BigMoveRamps.DOME_GLASS),

    // Plan 2D water (Task 15): plantbending swamp ramp.
    SWAMP(21, com.avatarbending.primitive.water.WaterRamps.SWAMP),

    /** La's glow: a soft dark blue-violet, one hue end to end (additive, so it reads as light, not smoke). */
    SPIRIT_DUSK(22, solid(0.30f, 0.22f, 0.90f)),

    /** Energybending: the Avatar's blue-white light, one hue end to end (additive glow). */
    ENERGY_BLUE(23, solid(0.38f, 0.78f, 0.93f)),

    // Fire Whip rope layers (ids 24-27), flat like FIRE (fight feel 2.1): one palette tone each end to end -
    // body #f8991a, outer = the dark tone #c14b11 (the widest layer; the ribbon renderer adds the #af2809 rim strip under flat ribbons), licks #f5d34b,
    // core #fcf7af. Only fire uses them. FIRE's alpha envelope.
    WHIP_BODY(24, solidHex(0xf8991a), true),
    WHIP_OUTER(25, solidHex(0xc14b11), true),
    WHIP_LICKS(26, solidHex(0xf5d34b), true),
    WHIP_CORE(27, solidHex(0xfcf7af), true),

    /** Energybending's orange (the target's light), kept apart from the fire whip (the whip ramps were retuned). */
    ENERGY_ORANGE_BODY(32, solid(1.00f, 0.416f, 0.10f)),
    ENERGY_ORANGE_CORE(33, solid(1.00f, 0.93f, 0.62f)),

    /** Combustion blast body (wire id 50): the fireball's yellow, #f9e144, one hue end to end. */
    COMBUSTION_BLAST(50, solid(0.976f, 0.882f, 0.267f)),
    /** Combustion core (wire id 51): the blast's white-yellow heart, #fef8d1. */
    COMBUSTION_CORE(51, solid(0.996f, 0.973f, 0.820f)),
    // Fight feel (combat core): flat one-hue ramps, ids 52-55 only.
    /** A clash or break-out flash: pure white. */
    CLASH_FLASH(52, solid(1.00f, 1.00f, 1.00f)),
    /** Steam from fire meeting water: a flat white-grey puff. */
    STEAM(53, solid(0.86f, 0.88f, 0.90f)),
    /** The body of a dust puff: beige (#d9c49a). */
    DUST_LIGHT(54, solid(0.851f, 0.769f, 0.604f)),
    /** The rim of a dust puff: brown (#8a6a44). */
    DUST_DARK(55, solid(0.541f, 0.416f, 0.267f)),

    /** The liquid shield's sheet: mid-blue (#3c5772 lifted for the light) at alpha 0.55, so the bender shows through. */
    WATER_SHEET(31, new ColorRamp(
            new ColorRamp.Stop(0.00f, 0.30f, 0.45f, 0.60f, 0.00f),
            new ColorRamp.Stop(0.20f, 0.30f, 0.45f, 0.60f, 0.55f),
            new ColorRamp.Stop(0.75f, 0.33f, 0.49f, 0.64f, 0.55f),
            new ColorRamp.Stop(1.00f, 0.36f, 0.52f, 0.66f, 0.00f))),

    /** The steam fog bank (water wire ids 16-31): dense grey-white (#bec5cb to #acb4bc), alpha 0.8 held for most of
     *  its life, so overlapping sprites read as an opaque wall. */
    VAPOR_FOG(30, new ColorRamp(
            new ColorRamp.Stop(0.00f, 0.745f, 0.773f, 0.796f, 0.00f),
            new ColorRamp.Stop(0.15f, 0.745f, 0.773f, 0.796f, 0.80f),
            new ColorRamp.Stop(0.70f, 0.675f, 0.706f, 0.737f, 0.80f),
            new ColorRamp.Stop(1.00f, 0.675f, 0.706f, 0.737f, 0.00f)));

    private final int wireId;
    private final ColorRamp ramp;
    private final boolean flat;

    VfxRamp(int wireId, ColorRamp ramp) { this(wireId, ramp, false); }

    VfxRamp(int wireId, ColorRamp ramp, boolean flat) {
        this.wireId = wireId;
        this.ramp = ramp;
        this.flat = flat;
    }

    /** True when the renderers draw this ramp as flat opaque cel tones (no additive blend, no white-hot band). */
    public boolean flat() { return flat; }

    public int wireId() { return wireId; }

    public ColorRamp ramp() { return ramp; }

    /** @return the ramp with this wire id, or {@code null} if none (the decoder rejects it). */
    public static VfxRamp byWireId(int id) {
        for (VfxRamp r : values()) if (r.wireId == id) return r;
        return null;
    }

    /** Four flat tones held in steps (core, light, body, dark) then the rim; times 0.12 / 0.5 / 0.8 sample the
     *  renderers' palette (hot, body, rim). Alpha envelope as {@link #solid}. */
    private static ColorRamp flatRamp(int core, int light, int body, int dark, int rim) {
        float[] c = rgb(core), l = rgb(light), b = rgb(body), d = rgb(dark), r = rgb(rim);
        return new ColorRamp(
                new ColorRamp.Stop(0.00f, c[0], c[1], c[2], 0.00f),
                new ColorRamp.Stop(0.10f, c[0], c[1], c[2], 0.95f),
                new ColorRamp.Stop(0.20f, c[0], c[1], c[2], 0.95f),
                new ColorRamp.Stop(0.26f, l[0], l[1], l[2], 0.95f),
                new ColorRamp.Stop(0.40f, l[0], l[1], l[2], 0.92f),
                new ColorRamp.Stop(0.46f, b[0], b[1], b[2], 0.90f),
                new ColorRamp.Stop(0.55f, b[0], b[1], b[2], 0.90f),
                new ColorRamp.Stop(0.66f, d[0], d[1], d[2], 0.88f),
                new ColorRamp.Stop(0.76f, d[0], d[1], d[2], 0.86f),
                new ColorRamp.Stop(0.80f, r[0], r[1], r[2], 0.80f),
                new ColorRamp.Stop(1.00f, r[0], r[1], r[2], 0.00f));
    }

    private static ColorRamp solidHex(int hex) {
        float[] c = rgb(hex);
        return solid(c[0], c[1], c[2]);
    }

    private static float[] rgb(int hex) {
        return new float[] {((hex >> 16) & 255) / 255f, ((hex >> 8) & 255) / 255f, (hex & 255) / 255f};
    }

    /** A single-hue ramp with FIRE's alpha envelope. */
    private static ColorRamp solid(float r, float g, float b) {
        return new ColorRamp(
                new ColorRamp.Stop(0.00f, r, g, b, 0.00f),
                new ColorRamp.Stop(0.10f, r, g, b, 0.95f),
                new ColorRamp.Stop(0.55f, r, g, b, 0.90f),
                new ColorRamp.Stop(1.00f, r, g, b, 0.00f));
    }
}
