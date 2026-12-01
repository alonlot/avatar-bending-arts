package com.avatarbending.core.creatures;

import com.avatarbending.core.creatures.FlightModel.Input;
import com.avatarbending.core.creatures.FlightModel.Params;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FlightModelTest {
    private static final Params P = Params.FLYING_BISON;

    private static double[] run(Input in, float yaw, float pitch, int ticks) {
        double[] v = {0, 0, 0};
        for (int i = 0; i < ticks; i++) v = FlightModel.step(v[0], v[1], v[2], in, yaw, pitch, P);
        return v;
    }

    @Test
    void jumpClimbsTowardTheClimbRate() {
        double[] v = run(new Input(0, 0, true, false), 0, 0, 80);
        assertEquals(P.climb(), v[1], 1e-3);
        assertEquals(0, v[0], 1e-9);
    }

    @Test
    void descendSinks() {
        double[] v = run(new Input(0, 0, false, true), 0, 0, 80);
        assertEquals(-P.sink(), v[1], 1e-3);
    }

    @Test
    void noInputHoversWithASlowSink() {
        double[] v = run(Input.NONE, 0, 0, 80);
        assertTrue(v[1] < 0 && v[1] > -0.05, "slow sink, got " + v[1]);
    }

    @Test
    void forwardAtYawZeroCruisesAlongPlusZ() {
        double[] v = run(new Input(1, 0, false, false), 0, 0, 200);
        assertEquals(P.cruise(), v[2], 1e-3);
        assertEquals(0, v[0], 1e-9);
    }

    @Test
    void forwardAtYawNinetyCruisesAlongMinusX() {
        double[] v = run(new Input(1, 0, false, false), 90, 0, 200);
        assertEquals(-P.cruise(), v[0], 1e-3);
        assertEquals(0, v[2], 1e-6);
    }

    @Test
    void lookingUpWhileCruisingClimbsAndLookingDownDives() {
        double[] up = run(new Input(1, 0, false, false), 0, -30, 200);
        double[] down = run(new Input(1, 0, false, false), 0, 40, 200);
        assertTrue(up[1] > 0.2, "climb, got " + up[1]);
        assertTrue(down[1] < -0.3, "dive, got " + down[1]);
        assertTrue(down[1] >= -P.maxDiveSpeed() - 1e-9);
    }

    @Test
    void velocityEasesRatherThanSnapping() {
        double[] one = FlightModel.step(0, 0, 0, new Input(1, 0, false, false), 0, 0, P);
        assertTrue(one[2] > 0 && one[2] < P.cruise() * 0.2, "a heavy animal accelerates gently");
    }

    @Test
    void backwardIsSlowerThanForward() {
        double[] v = run(new Input(-1, 0, false, false), 0, 0, 200);
        assertEquals(-P.backward(), v[2], 1e-3);
    }

    @Test
    void landsOnlyWhenOnGroundAndNotClimbing() {
        assertTrue(FlightModel.shouldLand(true, -0.1, Input.NONE));
        assertFalse(FlightModel.shouldLand(false, -0.1, Input.NONE));
        assertFalse(FlightModel.shouldLand(true, -0.1, new Input(0, 0, true, false)));
        assertFalse(FlightModel.shouldLand(true, 0.3, Input.NONE));
    }

    @Test
    void aSwimmerFloatsUpWithNoInput() {
        double[] v = {0, 0, 0};
        for (int i = 0; i < 80; i++) {
            v = FlightModel.step(v[0], v[1], v[2], Input.NONE, 0, 0, Params.EEL_HOUND_SWIM);
        }
        assertTrue(v[1] > 0.03, "buoyant, got " + v[1]);
    }
}
