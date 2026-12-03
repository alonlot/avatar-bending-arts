package com.avatarbending.animation;

import com.avatarbending.client.anim.EnergyPoseKeeper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The energybending stance is re-played only when its clip is not playing and no charge holds the layer. */
class EnergyPoseKeeperTest {
    @Test
    void replaysWhenDisplacedAndIdle() {
        assertTrue(EnergyPoseKeeper.shouldReplay(-1, false));
    }

    @Test
    void leavesAPlayingPoseAlone() {
        assertFalse(EnergyPoseKeeper.shouldReplay(0, false));
        assertFalse(EnergyPoseKeeper.shouldReplay(12, false));
    }

    @Test
    void waitsOutAnActiveCharge() {
        assertFalse(EnergyPoseKeeper.shouldReplay(-1, true));
    }
}
