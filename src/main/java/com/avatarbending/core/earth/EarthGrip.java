package com.avatarbending.core.earth;

/**
 * How earth is holding a bender off the ground right now (rock shoes / magnetization, earth spec
 * #9; later tunneling): it decides which hanging pose the client shows. Pure; synced by ordinal,
 * so only ever append.
 */
public enum EarthGrip {
    /** Not held. */
    NONE,
    /** Against a sheer wall. */
    WALL,
    /** Under a ceiling. */
    CEILING;

    public static EarthGrip of(int ordinal) {
        EarthGrip[] all = values();
        return ordinal >= 0 && ordinal < all.length ? all[ordinal] : NONE;
    }
}
