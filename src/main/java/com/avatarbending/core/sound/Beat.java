package com.avatarbending.core.sound;

/**
 * The moments of an ability that can have a sound. A cue for a beat is named
 * {@code <ability path>.<suffix>} (for example {@code fire_fists.charge}, {@code fire_stream.cast}).
 * Only the beats an ability really has get a cue.
 */
public enum Beat {
    /** Key-down windup (server: {@code CBeginChargePacket.begin}); only abilities that use charge. */
    CHARGE("charge"),
    /** The release / cast itself. */
    CAST("cast"),
    /** Fire Fists' fully charged release (the double-palm blast); the ordinary jab is {@link #CAST}. */
    CHARGED_CAST("charged_cast"),
    /** One jab of a multi-jab volley (Fireball Barrage): the per-jab pop, over the volley's single {@link #CAST}. */
    JAB("jab"),
    /** The repeating sustain of a construct (ring, shield, jet exhaust, breath wall). */
    LOOP("loop"),
    /** Where a projectile, bolt, lash or dash ends. */
    IMPACT("impact"),
    /** A flame shield swallowing a projectile. */
    ABSORB("absorb"),
    /** A flame shield throwing a projectile back. */
    REFLECT("reflect");

    private final String suffix;

    Beat(String suffix) {
        this.suffix = suffix;
    }

    public String suffix() {
        return suffix;
    }

    /** {@code avatarbending:fire_fists} + CHARGE gives {@code fire_fists.charge}. */
    public String cueName(String abilityId) {
        int colon = abilityId.indexOf(':');
        return (colon < 0 ? abilityId : abilityId.substring(colon + 1)) + "." + suffix;
    }
}
