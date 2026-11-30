package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AwakeningVigilTest {

    private static AwakeningVigil.Outcome run(AwakeningVigil v, int ticks) {
        AwakeningVigil.Outcome last = AwakeningVigil.Outcome.IDLE;
        for (int i = 0; i < ticks; i++) last = v.tick(true, true, true, true);
        return last;
    }

    @Test
    void awakensOnExactlyTheRequiredTick() {
        AwakeningVigil v = new AwakeningVigil();
        assertEquals(AwakeningVigil.Outcome.VIGIL, run(v, AwakeningVigil.REQUIRED_TICKS - 1));
        assertEquals(AwakeningVigil.REQUIRED_TICKS - 1, v.ticks());
        assertEquals(AwakeningVigil.Outcome.AWAKENED, v.tick(true, true, true, true));
        assertEquals(0, v.ticks(), "the vigil resets after it fires");
    }

    @Test
    void bootsResetTheVigil() {
        AwakeningVigil v = new AwakeningVigil();
        run(v, 150);
        assertEquals(AwakeningVigil.Outcome.IDLE, v.tick(true, true, false, true));
        assertEquals(0, v.ticks());
        assertEquals(AwakeningVigil.Outcome.VIGIL, run(v, AwakeningVigil.REQUIRED_TICKS - 1));
    }

    @Test
    void movingResetsTheVigil() {
        AwakeningVigil v = new AwakeningVigil();
        run(v, 150);
        assertEquals(AwakeningVigil.Outcome.IDLE, v.tick(true, true, true, false));
        assertEquals(0, v.ticks());
    }

    @Test
    void steppingOffTheStoneResetsTheVigil() {
        AwakeningVigil v = new AwakeningVigil();
        run(v, 150);
        assertEquals(AwakeningVigil.Outcome.IDLE, v.tick(true, false, true, true));
        assertEquals(0, v.ticks());
    }

    @Test
    void benderNeverStartsAVigil() {
        AwakeningVigil v = new AwakeningVigil();
        for (int i = 0; i < 1000; i++) {
            assertEquals(AwakeningVigil.Outcome.IDLE, v.tick(false, true, true, true));
        }
        assertEquals(0, v.ticks());
    }

    @Test
    void progressIsTheFractionOfTheVigil() {
        AwakeningVigil v = new AwakeningVigil();
        run(v, AwakeningVigil.REQUIRED_TICKS / 2);
        assertEquals(0.5F, v.progress(), 1.0E-6F);
    }
}
