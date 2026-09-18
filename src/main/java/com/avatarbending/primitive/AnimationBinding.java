package com.avatarbending.primitive;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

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

    public void clear() { byAbility.clear(); }
}
