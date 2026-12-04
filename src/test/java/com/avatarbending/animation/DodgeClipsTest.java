package com.avatarbending.animation;

import com.avatarbending.core.combat.dodge.DodgeKind;
import com.avatarbending.core.combat.dodge.DodgeMotion;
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

/** Every dodge kind has a clip that loads, is not a loop and lasts at least as long as the move (rig guard: RigAttachmentTest). */
class DodgeClipsTest {
    private static final Path CLIPS = Paths.get("src/main/resources/assets/avatarbending/player_animation");

    private static KeyframeAnimation load(String name) throws IOException {
        try (InputStream in = Files.newInputStream(CLIPS.resolve(name + ".json"))) {
            List<KeyframeAnimation> anims = AnimationSerializing.deserializeAnimation(in);
            assertFalse(anims.isEmpty(), name + " has no animation");
            return anims.get(0);
        }
    }

    @Test
    void everyDodgeKindHasAClipThatCoversItsMove() throws IOException {
        for (DodgeKind kind : DodgeKind.values()) {
            KeyframeAnimation clip = load(kind.clip());
            assertFalse(clip.isInfinite(), kind.clip() + " must not loop");
            assertTrue(clip.endTick >= DodgeMotion.driveTicks(kind) - 1,
                    kind.clip() + " ends at " + clip.endTick + ", the move lasts " + DodgeMotion.driveTicks(kind));
        }
    }

    @Test
    void theLeapClipHangsAboutAsLongAsTheFlight() throws IOException {
        int flight = DodgeMotion.airTicks(DodgeKind.AIR_LEAP);
        assertEquals(flight, load(DodgeKind.AIR_LEAP.clip()).endTick, 2);
    }
}
