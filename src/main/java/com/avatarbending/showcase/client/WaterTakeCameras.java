package com.avatarbending.showcase.client;

import com.avatarbending.showcase.ShowcaseRoster;

import java.util.Optional;

/**
 * Per-take camera framings of the water final-review takes (dev tooling): {@code {right, up, forward, lookRight, lookUp,
 * lookForward, vfov}} in the caster's frame, for the takes whose subject the default frame crops.
 */
final class WaterTakeCameras {
    private WaterTakeCameras() {}

    static Optional<double[]> of(ShowcaseRoster.Take take) {
        return switch (take.abilityId()) {
            // The staging moves the wall to four blocks ahead (WaterMasterStaging.openWall): from behind the caster's
            // right shoulder the caster and the wall face the spear or ramp meets share the frame.
            case "avatarbending:ice_spear_anchor", "avatarbending:ice_sled_ramp" ->
                    Optional.of(new double[]{3.5, 2.6, -3.5, -0.3, 1.8, 2.5, 56.0});
            default -> Optional.empty();
        };
    }
}
