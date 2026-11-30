package com.avatarbending.animation;

import com.avatarbending.ability.Abilities;
import com.avatarbending.primitive.AnimationClipSet;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.data.gson.AnimationSerializing;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Generic guard for EVERY ability's animation clips (Plan 1D, animation ruling R-ANIM-NOW): each
 * clip named in {@code Abilities.ANIMATIONS} must exist as
 * {@code assets/avatarbending/player_animation/<name>.json}, parse through playerAnimator's own
 * loader into exactly one animation with a positive length.
 * A missing or malformed clip otherwise fails silently in game (the player just does not animate).
 */
class AbilityClipJsonTest {

    @Test
    void everyRegisteredClipExistsAndParses() throws Exception {
        Abilities.bootstrap();
        List<String> names = new ArrayList<>();
        Abilities.ANIMATIONS.forEach((id, set) -> collect(set, names));
        Abilities.ANIMATIONS.forEachChargedRelease((id, clip) -> names.add(clip));
        assertFalse(names.isEmpty(), "no animation clips are registered at all");
        for (String clip : names) {
            assertTrue(clip.startsWith("avatarbending:"), "clip id must be namespaced: " + clip);
            String base = clip.substring("avatarbending:".length());
            String path = "/assets/avatarbending/player_animation/" + base + ".json";
            try (InputStream in = AbilityClipJsonTest.class.getResourceAsStream(path)) {
                assertNotNull(in, "missing clip resource " + path);
                List<KeyframeAnimation> parsed = AnimationSerializing.deserializeAnimation(in);
                assertEquals(1, parsed.size(), path + " must hold exactly one animation");
                KeyframeAnimation anim = parsed.get(0);
                assertTrue(anim.endTick > 0, path + " must have a positive length");
            }
        }
    }

    private static void collect(AnimationClipSet set, List<String> out) {
        out.add(set.windup());
        out.add(set.release());
        if (set.loop() != null) out.add(set.loop());
        if (set.modifier() != null) out.add(set.modifier());
    }
}
