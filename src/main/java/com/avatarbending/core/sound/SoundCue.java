package com.avatarbending.core.sound;

import java.util.List;

/** A named stack of {@link SoundLayer}s played together (some delayed). The cue table, not the ability, owns the layers. */
public record SoundCue(String name, List<SoundLayer> layers) {
    public SoundCue {
        layers = List.copyOf(layers);
    }
}
