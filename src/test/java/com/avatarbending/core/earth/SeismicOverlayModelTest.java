package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SeismicOverlayModelTest {
    private static SeismicMarker m(float x) {
        return new SeismicMarker(SeismicMarker.HOSTILE, x, 0, 0, 1, 1);
    }

    @Test
    void markersExpireAfterTheirLife() {
        SeismicOverlayModel model = new SeismicOverlayModel();
        model.apply(true, 3, List.of(m(1)));
        model.tick();
        model.tick();
        assertEquals(1, model.markers().size());
        model.tick();
        assertEquals(0, model.markers().size());
        assertTrue(model.active());
    }

    @Test
    void turningTheSenseOffClearsEverything() {
        SeismicOverlayModel model = new SeismicOverlayModel();
        model.apply(true, SeismicFidelity.FULL, 90, 100, List.of(m(1), m(2)));
        model.apply(false, 1, List.of());
        assertFalse(model.active());
        assertTrue(model.markers().isEmpty());
        assertEquals(0, model.heartBpm());
        assertEquals(SeismicFidelity.NONE, model.fidelity(), "no rings while the sense is off");
    }

    @Test
    void aProbeWithTheSenseOffShowsItsCellsWithoutSwitchingTheSenseOn() {
        SeismicOverlayModel model = new SeismicOverlayModel();
        model.apply(false, SeismicFidelity.FULL, 0, 200,
                List.of(new SeismicMarker(SeismicMarker.CAVITY, 0.5f, 10, 0.5f, 1, 1)));
        assertFalse(model.active(), "a probe does not duck sound or draw rings");
        assertEquals(1, model.markers().size());
    }

    @Test
    void aCreatureFeltByTwoScansIsDrawnOnceAtItsNewestPlace() {
        SeismicOverlayModel model = new SeismicOverlayModel();
        model.apply(true, 15, List.of(new SeismicMarker(SeismicMarker.HOSTILE, 1, 0, 0, 1, 1, 42)));
        model.apply(true, 15, List.of(new SeismicMarker(SeismicMarker.HOSTILE, 3, 0, 0, 1, 1, 42)));
        List<SeismicMarker> live = model.markers();
        assertEquals(1, live.size());
        assertEquals(3f, live.get(0).x(), 1e-6);
    }

    @Test
    void theHeartRateLivesAsLongAsItsMarker() {
        SeismicOverlayModel model = new SeismicOverlayModel();
        model.apply(false, SeismicFidelity.FULL, 120, 2,
                List.of(new SeismicMarker(SeismicMarker.HEART, 1, 0, 0, 1, 2, 7)));
        assertEquals(120, model.heartBpm());
        model.tick();
        model.tick();
        assertEquals(0, model.heartBpm());
    }

    @Test
    void storageIsBounded() {
        SeismicOverlayModel model = new SeismicOverlayModel();
        List<SeismicMarker> many = new ArrayList<>();
        for (int i = 0; i < 150; i++) many.add(m(i));
        for (int k = 0; k < 5; k++) model.apply(true, 100, many);
        assertTrue(model.markers().size() <= SeismicOverlayModel.MAX_STORED);
    }

    @Test
    void markersWaitForTheFootToLandThenLiveTheirLife() {
        SeismicOverlayModel model = new SeismicOverlayModel();
        model.apply(true, SeismicFidelity.FULL, 0, 3, List.of(m(1)), 5);
        assertTrue(model.markers().isEmpty(), "hidden while the foot is coming down");
        for (int i = 0; i < 5; i++) model.tick();
        assertEquals(1, model.markers().size(), "revealed on the landing");
        model.tick();
        model.tick();
        assertEquals(1, model.markers().size());
        model.tick();
        assertTrue(model.markers().isEmpty(), "then it lives its own life");
    }
}
