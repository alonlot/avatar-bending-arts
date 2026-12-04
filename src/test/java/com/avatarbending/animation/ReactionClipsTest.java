package com.avatarbending.animation;

import com.avatarbending.core.combat.ReactionTimeline;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.data.gson.AnimationSerializing;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The four hit-reaction clips load and cover the phases they play for (the rig guard is RigAttachmentTest). */
class ReactionClipsTest {
    private static final Path CLIPS = Paths.get("src/main/resources/assets/avatarbending/player_animation");

    private static KeyframeAnimation load(String name) throws IOException {
        try (InputStream in = Files.newInputStream(CLIPS.resolve(name + ".json"))) {
            List<KeyframeAnimation> anims = AnimationSerializing.deserializeAnimation(in);
            assertFalse(anims.isEmpty(), name + " has no animation");
            return anims.get(0);
        }
    }

    @Test
    void flinchCoversTheFlinchPhase() throws IOException {
        assertTrue(load("react_flinch").endTick >= ReactionTimeline.FLINCH_TICKS - 1);
    }

    @Test
    void fallCoversTheAirbornePhase() throws IOException {
        assertTrue(load("react_knockdown_fall").endTick >= ReactionTimeline.AIRBORNE_MAX);
    }

    @Test
    void groundRollHoldsThroughTheSlideAndTheLongestDown() throws IOException {
        assertTrue(load("react_ground_roll").endTick >= ReactionTimeline.SLIDE_TICKS + ReactionTimeline.DOWN_MAX);
    }

    @Test
    void getUpCoversTheGetUpPhase() throws IOException {
        KeyframeAnimation up = load("react_get_up");
        assertTrue(up.endTick >= ReactionTimeline.GETUP_TICKS);
        assertEquals(false, up.isInfinite());
    }
}
