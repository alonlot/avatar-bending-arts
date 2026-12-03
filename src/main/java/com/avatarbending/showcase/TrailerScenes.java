package com.avatarbending.showcase;

/**
 * Trailer structure views for the recorder ({@code scene:trailer_view_omashu} ...): the big world
 * templates alone on the flat world, framed for a 16:9 postcard. They reuse the water lane's VIEW
 * mechanism ({@link WaterScenes#addView}: place the template, fixed camera, footprint restored
 * afterwards); only the framing lives here. Meant for {@code AVATARBENDING_SHOWCASE_TRAILER=1}
 * (grass meadow arena) and a wide client render distance.
 *
 * <p>Template coordinates: x east, y up, z south; the template is placed with its corner at
 * {@code (-sx/2, floorY + originDy, -sz/2)}, so template y {@code -originDy} is the first block
 * above the floor. The camera stands at the eye point; the (unseen) caster stands four blocks
 * behind it, looking the same way.
 */
final class TrailerScenes {
    private TrailerScenes() {}

    private static final java.util.Set<String> REGISTERED = new java.util.LinkedHashSet<>();
    /**
     * Full scene names of the trailer views, derived from what {@link #register} registers. It fills when
     * {@link WaterScenes} initialises (which calls register), so touch WaterScenes first.
     */
    static final java.util.Set<String> NAMES = java.util.Collections.unmodifiableSet(REGISTERED);

    /**
     * @param azimuth degrees from the template's north (-z) side towards east: 0 looks from the north, 90 from the east
     * @param dist    horizontal distance from the aim point to the camera
     * @param eyeUp   camera height above the ground (blocks)
     * @param aim     aim point (template coordinates)
     */
    private static void hero(String name, String template, int originDy, double[] aim, double azimuth, double dist,
                             double eyeUp, double lookY, double fov, int settle, int render, boolean keepTerrain) {
        double a = Math.toRadians(azimuth);
        double ex = aim[0] + dist * Math.sin(a), ez = aim[2] - dist * Math.cos(a);
        double ey = -originDy + eyeUp;
        double dx = aim[0] - ex, dz = aim[2] - ez;
        double len = Math.hypot(dx, dz);
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        double cx = ex - 4 * dx / len, cz = ez - 4 * dz / len;
        REGISTERED.add("trailer_view_" + name);
        WaterScenes.addView("trailer_view_" + name, template, originDy, new double[]{cx, -originDy + 1, cz}, yaw,
                new double[]{ex, ey, ez}, new double[]{aim[0], lookY, aim[2]}, fov, settle, 40, render, keepTerrain);
    }

    static void register() {
        // Omashu (124 x 125 x 124): rim at template y 20, the bridge and gate 1 on the north side.
        hero("omashu", "earth/omashu", -3, new double[]{62, 0, 62}, 38, 120, 40, 58, 56, 700, 12, true);
        hero("omashu_close", "earth/omashu", -3, new double[]{62, 0, 24}, 18, 36, 21, 36, 62, 500, 12, true);
        // Summit air temple (148 x 146 x 160): mountain on a 12-deep apron, spires on the terraces.
        hero("summit_temple", "air/summit_temple", -11, new double[]{74, 0, 80}, 205, 170, 58, 60, 56, 700, 12, false);
        hero("summit_temple_close", "air/summit_temple", -11, new double[]{74, 0, 80}, 205, 115, 78, 90, 55, 600, 12, false);
        // Caldera town (65 x 44 x 65): the town on its crater terrace, ground layer y 0.
        hero("caldera_town", "caldera_town", 1, new double[]{32, 0, 30}, 175, 44, 52, 6, 62, 400, 10, false);
        // Earth Rumble (100 x 75 x 100): the arena at the surface (layer 55) over its cavern; terrain kept under the floor.
        hero("earth_rumble", "earth/earth_rumble", -54, new double[]{50, 0, 50}, 200, 95, 40, 56, 52, 500, 12, true);
    }
}
