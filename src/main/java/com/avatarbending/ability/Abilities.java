package com.avatarbending.ability;

import com.avatarbending.ability.fire.FireFists;

public final class Abilities {
    public static final AbilityRegistry REGISTRY = new AbilityRegistry();
    public static final FireFists FIRE_FISTS = new FireFists();

    private static boolean bootstrapped = false;

    private Abilities() {}

    public static synchronized void bootstrap() {
        if (bootstrapped) return;
        REGISTRY.register(FIRE_FISTS);
        bootstrapped = true;
    }
}
