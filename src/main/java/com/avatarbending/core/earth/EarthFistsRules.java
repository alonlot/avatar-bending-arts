package com.avatarbending.core.earth;

/**
 * Pure rules of Earth Fists' tap shapes (earth show gaps 01, 11 and 13): when a tap is a low
 * <b>kick-launch</b> instead of the lift-and-punch, the height of a kicked rock, and the geometry of
 * the low rolling dust wall a charged throw sends along with its rock.
 *
 * <p>Kick rule: the caster is looking DOWN below the horizon by more than {@link #KICK_PITCH_DEG}
 * (Minecraft pitch is positive downwards). A level or raised look is the ordinary punch; a look at
 * the floor ahead of the feet is the show's kick, so a caster chooses by where they look.
 */
public final class EarthFistsRules {
    private EarthFistsRules() {}

    /** Degrees below the horizon the look must exceed for a tap to be a kick. */
    public static final float KICK_PITCH_DEG = 20f;

    /** Height above the floor of a kicked rock's centre (show: shin to knee height, about half a block). */
    public static final double KICK_FLIGHT_HEIGHT = 0.5;

    /** Draw scale of a kicked rock (show: about 0.6 m across). */
    public static final float KICK_ROCK_SCALE = 0.7f;

    /** Dust wall of a charged throw (show: a waist-high wall of dust, about 1.2 blocks high, 3 across). */
    public static final double WALL_HEIGHT = 1.2;
    public static final double WALL_WIDTH = 3.0;
    /** Thickness of the wall along the throw line. */
    public static final double WALL_DEPTH = 1.6;
    /** The small extra shove a wall gives a creature it reaches (blocks per tick of knockback strength). */
    public static final double WALL_SHOVE = 0.35;

    /** True when a tap with this look pitch (degrees, positive = looking down) is the low kick. NaN is not. */
    public static boolean isKick(float pitchDeg) {
        return pitchDeg > KICK_PITCH_DEG;
    }

    /**
     * Whether a point lies inside the dust wall whose foot centre is {@code (wx, wy, wz)} and which travels
     * along the horizontal unit direction {@code (dx, dz)}: within half the width to either side, half the
     * depth along the line, and between the foot and {@link #WALL_HEIGHT} above it.
     */
    public static boolean wallCovers(double wx, double wy, double wz, double dx, double dz,
                                     double px, double py, double pz) {
        double rx = px - wx;
        double rz = pz - wz;
        double along = rx * dx + rz * dz;
        double side = rx * -dz + rz * dx;
        double up = py - wy;
        return Math.abs(along) <= WALL_DEPTH / 2.0 && Math.abs(side) <= WALL_WIDTH / 2.0
                && up >= 0.0 && up <= WALL_HEIGHT;
    }
}
