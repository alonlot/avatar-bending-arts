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

    public static final List<String> OSTRICH_HORSE = List.of(
            "creature.ostrich_horse.ambient", "creature.ostrich_horse.hurt",
            "creature.ostrich_horse.death", "creature.ostrich_horse.angry", "creature.ostrich_horse.footfalls");
    public static final List<String> POLAR_BEAR_DOG = List.of(
            "creature.polar_bear_dog.ambient", "creature.polar_bear_dog.hurt",
            "creature.polar_bear_dog.death", "creature.polar_bear_dog.angry",
            "creature.polar_bear_dog.happy_whine");
    public static final List<String> KOMODO_RHINO = List.of(
            "creature.komodo_rhino.ambient", "creature.komodo_rhino.hurt",
            "creature.komodo_rhino.death", "creature.komodo_rhino.angry", "creature.komodo_rhino.charge");

    public static final List<String> EEL_HOUND = List.of(
            "creature.eel_hound.ambient", "creature.eel_hound.hurt",
            "creature.eel_hound.death", "creature.eel_hound.leap");

    public static final List<String> TURTLE_DUCK = List.of(
            "creature.turtle_duck.ambient", "creature.turtle_duck.peep",
            "creature.turtle_duck.hurt", "creature.turtle_duck.death");

    public static final List<String> WINGED_LEMUR = List.of(
            "creature.winged_lemur.ambient",
            "creature.winged_lemur.happy",
            "creature.winged_lemur.hurt",
            "creature.winged_lemur.death",
            "creature.winged_lemur.flap");

    public static final List<String> ARMADILLO_LION = List.of(
            "creature.armadillo_lion.roar",
            "creature.armadillo_lion.growl",
            "creature.armadillo_lion.roll",
            "creature.armadillo_lion.hurt",
            "creature.armadillo_lion.death");

    public static final List<String> CAT_OWL = List.of(
            "creature.cat_owl.hoot",
            "creature.cat_owl.screech",
            "creature.cat_owl.flap",
            "creature.cat_owl.hurt",
            "creature.cat_owl.death");

    /** Every species' cue list, in registration order. */
    private static final List<List<String>> SPECIES = List.of(FLYING_BISON, OSTRICH_HORSE, POLAR_BEAR_DOG,
            KOMODO_RHINO, EEL_HOUND, TURTLE_DUCK, WINGED_LEMUR, ARMADILLO_LION, CAT_OWL);

    /** Every cue, in registration order. */
    public static List<String> all() {
        return SPECIES.stream().flatMap(List::stream).toList();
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
