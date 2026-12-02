package com.avatarbending.showcase.client;

import com.avatarbending.showcase.ShowcaseRoster;

import java.util.Optional;

/**
 * Per-take camera framings of the water look takes (dev tooling): {@code {right, up, forward, lookRight, lookUp,
 * lookForward, vfov}} in the caster's frame.
 */
final class WaterLookCameras {
    private WaterLookCameras() {}

    static Optional<double[]> of(ShowcaseRoster.Take take) {
        return switch (take.abilityId()) {
            // a pure side view, low: the board under the rider's feet, the crouch and the spray behind both in frame
            case "avatarbending:ice_sled" -> Optional.of(new double[]{4.4, 1.1, 0.6, 0.0, 0.5, 0.6, 52.0});
            // the hopping caster seen from the side, the water channel and the ice forming under the feet in frame
            case "avatarbending:ice_sled_mist_step" -> Optional.of(new double[]{5.2, 2.0, 0.8, 0.0, 0.3, 1.6, 62.0});
            default -> Optional.empty();
        };
    }
}
