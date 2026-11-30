package com.avatarbending.core.creatures;

import java.util.List;

/**
 * Every creature sound cue (creatures spec section 4). Pure, so tests can compare it with the
 * generator's manifest ({@code build_scripts/creatures/creature_sounds_manifest.json}) and with
 * {@code sounds.json}. A cue id is {@code creature.<species>.<beat>}; its audio is
 * {@code sounds/creatures/<species>/<beat>.ogg}. Later species append their cues here.
 */
public final class CreatureSoundCatalog {
    private CreatureSoundCatalog() {}

    public static final List<String> FLYING_BISON = List.of(
            "creature.flying_bison.ambient",
            "creature.flying_bison.calf_ambient",
            "creature.flying_bison.hurt",
            "creature.flying_bison.death",
            "creature.flying_bison.takeoff",
            "creature.flying_bison.tail_beat",
            "creature.flying_bison.tail_slam",
            "creature.flying_bison.answer",
            "creature.flying_bison.bond");

    /** Every cue, in registration order. */
    public static List<String> all() {
        return FLYING_BISON;
    }

    /** {@code creature.flying_bison.ambient} -> {@code creatures/flying_bison/ambient}. */
    public static String soundPath(String cue) {
        String[] parts = cue.split("\\.");
        if (parts.length != 3 || !parts[0].equals("creature")) {
            throw new IllegalArgumentException("not a creature cue: " + cue);
        }
        return "creatures/" + parts[1] + "/" + parts[2];
    }
}
