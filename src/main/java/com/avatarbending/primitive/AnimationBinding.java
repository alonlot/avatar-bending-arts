package com.avatarbending.primitive;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;

/** Id to clip-set lookup. Pure logic: no Minecraft types, mirrors AbilityRegistry's shape. */
public class AnimationBinding {
    private final Map<String, AnimationClipSet> byAbility = new LinkedHashMap<>();

    public void register(String abilityId, AnimationClipSet clips) {
        Objects.requireNonNull(abilityId, "abilityId");
        Objects.requireNonNull(clips, "clips");
        if (byAbility.putIfAbsent(abilityId, clips) != null) {
            throw new IllegalArgumentException("Duplicate animation binding for: " + abilityId);
        }
    }

    public Optional<AnimationClipSet> get(String abilityId) {
        return Optional.ofNullable(byAbility.get(abilityId));
    }

    /** Empty for RECOVER always, and for any phase whose slot is null for this ability. */
    public Optional<String> clipFor(String abilityId, AnimationPhase phase) {
        AnimationClipSet clips = byAbility.get(abilityId);
        if (clips == null) return Optional.empty();
        String clip = switch (phase) {
            case WINDUP -> clips.windup();
            case LOOP -> clips.loop();
            case RELEASE -> clips.release();
            case MODIFIER -> clips.modifier();
            case RECOVER -> null;
        };
        return Optional.ofNullable(clip);
    }

    /**
     * Read-only walk over every binding, in registration order. Used by the client's
     * clip-resolution check to name every clip the game expects to find.
     */
    public void forEach(BiConsumer<String, AnimationClipSet> action) {
        Objects.requireNonNull(action, "action");
        byAbility.forEach(action);
    }

    public void clear() { byAbility.clear(); }
}
