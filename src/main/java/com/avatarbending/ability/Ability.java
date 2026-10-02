package com.avatarbending.ability;

import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;

/**
 * The element-agnostic description of an ability. Deliberately free of Minecraft types so the
 * registry and its tests can run without a game. Execution lives in {@code ServerAbility}.
 */
public interface Ability {
    /** Namespaced id, e.g. {@code avatarbending:fire_fists}. */
    String id();

    Element element();

    MasteryTier requiredTier();

    /** Chi spent on a basic (uncharged) use. */
    float chiCost();

    int cooldownTicks();

    /**
     * The id's path with its namespace stripped, e.g. {@code fire_fists} for
     * {@code avatarbending:fire_fists}. Callers building a lang key (e.g.
     * {@code "ability.avatarbending." + translationKey()}) or any other per-ability derived
     * key should go through this shared default rather than re-deriving it, so the one rule
     * lives in one place as Plan 1D/1E add a dozen more abilities, scrolls and sound events.
     * Deliberately returns a plain {@code String}: this interface must stay free of
     * {@code net.minecraft.*} types.
     */
    default String translationKey() {
        String id = id();
        int colon = id.indexOf(':');
        return colon >= 0 ? id.substring(colon + 1) : id;
    }

    /**
     * The id of this ability's family root: the primary ability that learning, equipping and the
     * wheel work in terms of. A primary is its own family; a variant overrides this with its
     * primary's id (Plan 1D amendment 4). The server checks {@code hasLearned(family())}, and the
     * learned set only ever contains family roots.
     */
    default String family() {
        return id();
    }

    /** Which input flavour of its family this ability is. Variants override it. */
    default AbilityVariant variant() {
        return AbilityVariant.PRIMARY;
    }
}
