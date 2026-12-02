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
        assertTrue(c[1] < 3.0, "low: eye level with the figures, not top-down");
    }

    @Test
    void theLevitationBoardTakeFollowsByTranslationOnly() {
        assertFalse(AirTakeCameras.fixed(take("avatarbending:air_spout_levitation")), "follows the caster");
        assertTrue(AirTakeCameras.of(take("avatarbending:air_spout_levitation")).isPresent());
        assertEquals(7, AirTakeCameras.of(take("avatarbending:air_spout_levitation")).orElseThrow().length);
    }
}
