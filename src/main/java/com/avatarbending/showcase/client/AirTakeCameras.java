package com.avatarbending.showcase.client;

import com.avatarbending.showcase.ShowcaseMotion;
import com.avatarbending.showcase.ShowcaseRoster;

import java.util.Optional;

/**
 * Per-take camera framings of the air final-review takes (dev tooling): {@code {right, up, forward, lookRight, lookUp,
 * lookForward, vfov}} in the caster's frame, for the takes whose subject the default frame crops.
 */
final class AirTakeCameras {
    private AirTakeCameras() {}

    /** True when the take's camera keeps its place instead of following the caster. */
    static boolean fixed(ShowcaseRoster.Take take) {
        return "avatarbending:wind_run_water".equals(take.abilityId()) || ShowcaseMotion.LEAP_TAKE.equals(take.abilityId());
    }

    static Optional<double[]> of(ShowcaseRoster.Take take) {
        boolean full = take.holdTicks() > ShowcaseRoster.TAP_TICKS;
        // staged air takes keyed by their profile: a side view of the whole Avatar State column, a wide view across the lava
        if (ShowcaseRoster.PROFILE_SPOUT_AVATAR_SAND.equals(take.profile())) return Optional.of(new double[]{7.0, 3.6, 0.0, 0.0, 3.2, 0.0, 70.0});
        if (ShowcaseRoster.PROFILE_LAVA_AHEAD.equals(take.profile())) return Optional.of(new double[]{5.5, 3.6, -2.0, 0.0, 1.0, 6.0, 64.0});
        return switch (take.abilityId()) {
            // the static vortex stands where the caster looks (about 12 blocks ahead): the lens is on it, not beside it
            case "avatarbending:tornado" -> full ? Optional.of(new double[]{14.0, 6.0, 5.0, 0.0, 3.5, 10.0, 66.0}) : Optional.empty();
            // the swipe's lens band crosses flat: seen from the caster's right, a little behind and level with the band, so its 3-block chord crosses the frame
            // (further back and aimed nearer, so the whole caster stays in frame at the left and the target row sits right of centre; SHOWCASE_CAMERA wins when set)
            case "avatarbending:air_swipe" -> System.getProperty("avatarbending.showcase.camera", "").isBlank()
                    ? Optional.of(new double[]{4.5, 2.0, -1.5, 0.0, 1.0, 3.5, 60.0}) : Optional.empty();
            // the coal cannon: a 3/4 front view at about 3 blocks, off the funnel's axis, so the palms and the intake show
            case "avatarbending:directed_funnel" -> Optional.of(new double[]{3.4, 1.8, 1.6, 0.0, 1.2, 1.6, 58.0});
            // the air ball held in the cupped palms: close, from the front quarter
            case "avatarbending:air_ball" -> Optional.of(new double[]{2.4, 1.6, 1.4, 0.0, 1.15, 0.45, 46.0});
            // the thrown volley leaves the caster's side and runs down the lane: nearer, level with the throw
            case "avatarbending:air_pull_augment" -> Optional.of(new double[]{5.5, 2.3, -2.0, 0.0, 1.8, 4.0, 58.0});
            // the levitated creature hangs about 5 blocks ahead of the caster in an empty lane: both in one close frame
            case "avatarbending:air_ball_levitate" -> Optional.of(new double[]{5.5, 2.4, 2.0, -0.2, 2.0, 4.5, 50.0});
            // the husk far down the lane, the blast crossing to the caster, and the stance kept: one side-on frame
            case "avatarbending:air_shield_stance" -> Optional.of(new double[]{6.5, 2.3, 3.2, 0.0, 1.4, 3.0, 50.0});
            // the merged funnel peels off ahead and travels: both funnels and the nomad in one wide shot
            case "avatarbending:tornado_merge" -> Optional.of(new double[]{11.0, 4.5, 1.8, 0.5, 3.0, 5.0, 64.0});
            // the run crosses the pool lengthways: a camera that does not follow, wide enough for the whole 15-block lane
            case "avatarbending:wind_run_water" -> Optional.of(new double[]{12.0, 4.5, 9.5, 3.0, 0.8, 9.5, 64.0});
            // the leap goes up 3.5 blocks and about 7 across from a run-up: a camera that does not follow, level and side-on
            // about 7.5 ahead of the start, so take-off, the tucked flight and the landing are all in one frame
            case "avatarbending:wind_run_leap" -> Optional.of(new double[]{10.5, 2.6, 8.0, 0.0, 2.6, 8.0, 56.0});
            // the caster stands, the passenger sits 0.65 behind on the ball: a pure side view (the caster's yaw + 90 degrees),
            // low, so both figures read apart in profile with the spinning ball under them
            case "avatarbending:air_scooter_passenger" -> Optional.of(new double[]{6.0, 2.3, 2.0, 0.0, 1.1, 0.0, 44.0});
            // the board surfs: a lens that follows the caster by translation only (fixed yaw and pitch), close to the board
            case "avatarbending:air_spout_levitation" -> Optional.of(new double[]{4.5, 1.6, 0.0, 0.0, 0.4, 0.0, 50.0});
            // body and ghost side by side at the same distance (the ghost is held 2.5 to the caster's right, the camera side), seen from in
            // front and a little to that side, so neither crops nor hides the other, with open floor and sky behind them
            case "avatarbending:spiritual_projection" -> Optional.of(new double[]{1.4, 1.8, 6.0, 1.25, 0.95, 0.0, 46.0});
            // the ghost settles over the wolf (3 to the camera side, 1.5 ahead) and stands taller than the wolf: a little further back and higher
            case "avatarbending:spiritual_projection_seek" -> Optional.of(new double[]{4.6, 2.6, 6.8, 1.6, 1.4, 0.8, 52.0});
            default -> Optional.empty();
        };
    }
}
