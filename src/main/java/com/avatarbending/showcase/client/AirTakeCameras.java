package com.avatarbending.showcase.client;

import com.avatarbending.showcase.ShowcaseRoster;

import java.util.Optional;

/**
 * Per-take camera framings of the air final-review takes (dev tooling): {@code {right, up, forward, lookRight, lookUp,
 * lookForward, vfov}} in the caster's frame, for the takes whose subject the default frame crops.
 */
final class AirTakeCameras {
    private AirTakeCameras() {}

    static Optional<double[]> of(ShowcaseRoster.Take take) {
        boolean full = take.holdTicks() > ShowcaseRoster.TAP_TICKS;
        return switch (take.abilityId()) {
            // the static vortex stands where the caster looks (about 12 blocks ahead): the lens is on it, not beside it
            case "avatarbending:tornado" -> full ? Optional.of(new double[]{14.0, 6.0, 5.0, 0.0, 3.5, 10.0, 66.0}) : Optional.empty();
            // the merged funnel peels off ahead and travels: both funnels and the nomad in one wide shot
            case "avatarbending:tornado_merge" -> Optional.of(new double[]{13.0, 5.0, 6.0, 0.0, 3.0, 8.0, 66.0});
            default -> Optional.empty();
        };
    }
}
