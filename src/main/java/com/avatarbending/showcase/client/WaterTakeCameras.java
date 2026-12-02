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
            case "avatarbending:ice_sled_ramp" -> Optional.of(new double[]{3.5, 2.6, -3.5, -0.3, 1.8, 2.5, 56.0});
            // The anchor is a small planted shaft: a closer side view, the planted spear in the middle of the frame.
            case "avatarbending:ice_spear_anchor" -> Optional.of(new double[]{3.6, 2.0, 0.8, 0.3, 1.7, 2.6, 55.0});
            // Over the caster's right shoulder, looking down the bore: the jet, the struck face and the hole share the frame.
            case "avatarbending:water_spout_drill" -> Optional.of(new double[]{1.8, 2.2, -0.8, -0.1, 1.7, 4.5, 50.0});
            case "avatarbending:phase_change_tunnel" -> Optional.of(new double[]{-2.8, 2.1, -2.0, 0.3, 1.2, 4.5, 58.0});
            default -> Optional.empty();
        };
    }
}
