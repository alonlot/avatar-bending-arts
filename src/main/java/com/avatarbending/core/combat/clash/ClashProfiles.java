package com.avatarbending.core.combat.clash;

import com.avatarbending.core.Element;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The core-owned table of clash bodies: ability id (path, without the namespace) to the base element, strength,
 * shape and look flags of the construct it spawns, so no element file needs an edit. Strengths: a light shot is
 * about 1, a charged or heavy shot 2-3, a stream 1.5-2, a shield 3-4, a wall 4-5. A construct that exposes its
 * charge scales the base with {@link #scaled}.
 *
 * <p>Survey of the 26 {@code BendingConstruct} classes (see {@code entity/BendingConstruct}):
 * <ul>
 *   <li>profiled: FireProjectileConstruct, FireDartConstruct, FireBladeDiscConstruct, LightningBoltConstruct,
 *       FireballVolleyConstruct, FireBreathConstruct (breath stream and wall), AirProjectileConstruct,
 *       AirVortexConstruct (spin), AirFunnelConstruct (stream), EarthBlockConstruct (thrown rock, rock-shield
 *       slab), LavaDiscConstruct, WaterProjectileConstruct (bullet, spear, razor, darts), WaterMassConstruct
 *       (a held stream);</li>
 *   <li>profiled but resolved by their own code, so not auto-registered: FlameShieldConstruct and
 *       WaterWardConstruct already swallow incoming fire and water shots themselves (their entries stay for
 *       the public register hook and for documentation);</li>
 *   <li>not a body (no clash): BlazingRingFlamesConstruct, FlameChargeConstruct, JetPropulsionConstruct,
 *       FireMovementConstruct, FireWhipConstruct, BlazingRingConstruct (the ring is a fire shield for its
 *       caster only), AirScooterConstruct, CloudPlatformConstruct, SpiritProjectionConstruct, DustCloud,
 *       DustStep, SandSpout, LavaMoat, LavaColumn, RockBinding, EarthWave, and the water utility constructs
 *       (healing, vapour cloud, vine bind, blood hold, creeping ice, ice prison shell, suspended rain, cloak,
 *       sled, spout, ice gauntlet, ice whip).</li>
 * </ul>
 */
public final class ClashProfiles {

    /** A table entry. {@code radius} is the contact radius in blocks (0 = use the construct's own box). */
    public record Profile(Element element, double strength, ClashShape shape, boolean blueFire, boolean ice,
                          double radius) {
        public ClashBody body() { return new ClashBody(element, strength, shape, blueFire, ice, false); }
    }

    private static final Map<String, Profile> TABLE = new LinkedHashMap<>();

    static {
        // ---- fire (orange; blue is read from the construct's ramp)
        shot("fire_fists", Element.FIRE, 1.0, 0.5);
        shot("fire_stream", Element.FIRE, 1.0, 0.5);
        shot("fire_stream_track", Element.FIRE, 1.0, 0.5);
        shot("fire_blade", Element.FIRE, 1.5, 0.7);
        shot("fire_blade_disc", Element.FIRE, 1.5, 0.7);
        shot("fireball_barrage", Element.FIRE, 1.5, 0.6);
        shot("fireball_barrage_scatter", Element.FIRE, 0.7, 0.4);
        shot("lightning", Element.FIRE, 3.0, 0.5);
        shot("lightning_redirect", Element.FIRE, 3.0, 0.5);
        stream("fire_breathing", Element.FIRE, 2.0, 0.8);
        put("fire_breathing_wall", Element.FIRE, 3.0, ClashShape.WALL, false, false, 1.6);
        put("flame_shield", Element.FIRE, 3.0, ClashShape.SHIELD, false, false, 1.6);
        put("flame_shield_sphere", Element.FIRE, 4.0, ClashShape.SHIELD, false, false, 2.2);
        put("flame_shield_wall", Element.FIRE, 4.0, ClashShape.WALL, false, false, 2.0);
        put("blazing_ring_sun_warrior", Element.FIRE, 3.5, ClashShape.SHIELD, false, false, 2.5);

        // ---- air
        shot("air_swipe", Element.AIR, 1.0, 0.8);
        shot("air_swipe_redirect", Element.AIR, 1.0, 0.8);
        shot("air_blast", Element.AIR, 1.5, 0.7);
        shot("air_blast_kick", Element.AIR, 1.5, 0.7);
        shot("air_blast_push", Element.AIR, 1.5, 0.7);
        shot("air_blades", Element.AIR, 1.0, 0.6);
        shot("air_blades_staff", Element.AIR, 1.0, 0.6);
        shot("air_ball", Element.AIR, 1.0, 0.5);
        shot("concussive_wake", Element.AIR, 1.5, 0.7);
        shot("concussive_wake_wide", Element.AIR, 2.0, 1.0);
        stream("directed_funnel", Element.AIR, 2.0, 0.8);
        stream("directed_funnel_aim", Element.AIR, 2.0, 0.8);
        stream("directed_funnel_returning", Element.AIR, 2.0, 0.8);
        put("tornado", Element.AIR, 4.0, ClashShape.SPIN, false, false, 2.0);
        put("tornado_ride", Element.AIR, 4.0, ClashShape.SPIN, false, false, 2.0);
        put("air_shield", Element.AIR, 3.0, ClashShape.SHIELD, false, false, 1.6);
        put("air_shield_stance", Element.AIR, 3.0, ClashShape.SHIELD, false, false, 1.6);
        put("air_shield_cocoon", Element.AIR, 4.0, ClashShape.SHIELD, false, false, 1.8);

        // ---- water (ice flag from the construct's phase)
        shot("water_bullet", Element.WATER, 1.5, 0.5);
        put("water_bullet_frozen", Element.WATER, 1.5, ClashShape.SHOT, false, true, 0.5);
        put("water_bullet_snowball", Element.WATER, 1.0, ClashShape.SHOT, false, true, 0.5);
        put("ice_spear", Element.WATER, 2.0, ClashShape.SHOT, false, true, 0.5);
        put("ice_spear_discs", Element.WATER, 1.5, ClashShape.SHOT, false, true, 0.6);
        put("ice_claws_darts", Element.WATER, 1.0, ClashShape.SHOT, false, true, 0.4);
        shot("water_rings_razor", Element.WATER, 1.0, 0.6);
        stream("stream_the_water", Element.WATER, 2.0, 0.8);
        put("stream_the_water_freeze", Element.WATER, 2.0, ClashShape.STREAM, false, true, 0.8);
        stream("stream_the_water_return", Element.WATER, 2.0, 0.8);
        stream("water_whip", Element.WATER, 1.5, 0.8);
        put("water_whip_ice", Element.WATER, 1.5, ClashShape.STREAM, false, true, 0.8);
        put("water_shield", Element.WATER, 3.0, ClashShape.SHIELD, false, false, 1.6);
        put("water_shield_sphere", Element.WATER, 4.0, ClashShape.SHIELD, false, false, 2.2);
        put("water_shield_ice_wall", Element.WATER, 4.0, ClashShape.WALL, false, true, 2.0);
        put("water_rings", Element.WATER, 3.0, ClashShape.SHIELD, false, false, 1.6);

        // ---- earth
        shot("earth_fists", Element.EARTH, 2.0, 0.6);
        shot("earth_fists_earth_smash", Element.EARTH, 3.0, 0.8);
        shot("rock_gloves", Element.EARTH, 1.5, 0.5);
        shot("earthquake_stomp_earth_bomb", Element.EARTH, 3.0, 0.8);
        shot("lavabending", Element.EARTH, 2.0, 0.7);
        shot("metalbending", Element.EARTH, 1.5, 0.4);
        shot("sand_spout_compaction", Element.EARTH, 1.0, 0.4);
        put("earth_wall", Element.EARTH, 5.0, ClashShape.WALL, false, false, 2.0);
        put("earth_wall_rock_shield", Element.EARTH, 4.5, ClashShape.WALL, false, false, 1.5);
        put("earth_wall_earth_shelter", Element.EARTH, 5.0, ClashShape.WALL, false, false, 2.0);
    }

    private ClashProfiles() {}

    private static void shot(String id, Element e, double strength, double radius) {
        put(id, e, strength, ClashShape.SHOT, false, false, radius);
    }

    private static void stream(String id, Element e, double strength, double radius) {
        put(id, e, strength, ClashShape.STREAM, false, false, radius);
    }

    private static void put(String id, Element e, double strength, ClashShape shape, boolean blue, boolean ice,
                            double radius) {
        TABLE.put(id, new Profile(e, strength, shape, blue, ice, radius));
    }

    /** The profile of an ability id, with or without the {@code avatarbending:} namespace. */
    public static Optional<Profile> get(String abilityId) {
        if (abilityId == null) return Optional.empty();
        int colon = abilityId.indexOf(':');
        return Optional.ofNullable(TABLE.get(colon >= 0 ? abilityId.substring(colon + 1) : abilityId));
    }

    public static boolean has(String abilityId) { return get(abilityId).isPresent(); }

    public static Set<String> ids() { return Collections.unmodifiableSet(TABLE.keySet()); }

    public static int size() { return TABLE.size(); }

    /**
     * The profile's body with its strength scaled by a charge or power in 0-1 (0 = a tap at 0.75x, 1 = a full
     * charge at 1.5x); non-finite input counts as 0.
     */
    public static ClashBody scaled(Profile profile, double charge01, boolean blueFire, boolean ice) {
        double c = Double.isFinite(charge01) ? Math.max(0.0, Math.min(1.0, charge01)) : 0.0;
        return new ClashBody(profile.element(), profile.strength() * (0.75 + 0.75 * c), profile.shape(),
                blueFire || profile.blueFire(), ice || profile.ice(), false);
    }
}
