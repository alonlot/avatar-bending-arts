package com.avatarbending.showcase.client;

import com.avatarbending.showcase.ShowcaseRoster;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Per-take framings of the air mobility takes. */
class AirTakeCamerasTest {
    private static ShowcaseRoster.Take take(String id) {
        return new ShowcaseRoster.Take("air", id, null, "full", 0, null, null);
    }

    @Test
    void theScooterPassengerIsSeenFromTheSideNotFromAbove() {
        double[] c = AirTakeCameras.of(take("avatarbending:air_scooter_passenger")).orElseThrow();
        assertTrue(c[0] > 3.0, "to the caster's side");
        assertTrue(c[1] > 1.8 && c[1] < 3.0, "slightly raised, not top-down");
        assertTrue(c[2] > 0.5 && c[2] < c[0], "a side view leaning to the front quarter, so the seated passenger does not hide the caster");
        assertEquals(0.0, c[5], 1e-9, "looking straight across");
    }

    @Test
    void theSpiritTakesFrameBodyAndGhostSideBySideFromTheCameraSide() {
        for (String id : new String[] {"avatarbending:spiritual_projection", "avatarbending:spiritual_projection_seek"}) {
            double[] c = AirTakeCameras.of(take(id)).orElseThrow();
            assertTrue(c[0] > 1.0, "on the camera side (the caster's right)");
            assertTrue(c[2] > 2.0, "in front, so the seated body is not behind its ghost");
            assertTrue(c[5] < c[2] - 3.0, "looking back across the figures");
        }
    }

    @Test
    void theLevitationBoardTakeFollowsByTranslationOnly() {
        assertFalse(AirTakeCameras.fixed(take("avatarbending:air_spout_levitation")), "follows the caster");
        assertTrue(AirTakeCameras.of(take("avatarbending:air_spout_levitation")).isPresent());
        assertEquals(7, AirTakeCameras.of(take("avatarbending:air_spout_levitation")).orElseThrow().length);
    }
}
