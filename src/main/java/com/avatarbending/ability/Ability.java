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
}
