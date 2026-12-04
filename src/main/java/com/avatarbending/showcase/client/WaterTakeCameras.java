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
        // Source-draw evidence: the default side view, which shows the pond ahead and the ribbon to the hands.
        if (com.avatarbending.showcase.WaterSourceDrawStaging.active()) return Optional.empty();
        // The held iceberg spire stands 5-7 blocks tall seven blocks ahead: a raised side view keeps the point in frame.
        if (take.abilityId().equals("avatarbending:ice_spear") && take.holdTicks() > ShowcaseRoster.TAP_TICKS) {
            return Optional.of(new double[]{4.2, 2.6, 1.2, 0.0, 3.0, 7.0, 58.0});
        }
        // The large-source takes (round-2 items 02 and 13): the bullet from the lake side (the staircase in profile, the wave climbing it), the curtain from behind the caster's right shoulder (the wall face-on, the crash running away from the camera).
        if (com.avatarbending.showcase.WaterMasterStaging.bigWater() && take.holdTicks() > ShowcaseRoster.TAP_TICKS) {
            if (take.abilityId().equals("avatarbending:water_bullet")) {
                return Optional.of(new double[]{-5.5, 3.4, 4.0, 0.0, 2.3, 6.0, 50.0});
            }
            if (take.abilityId().equals("avatarbending:water_shield")) {
                return Optional.of(new double[]{7.5, 4.2, -4.5, 0.0, 2.6, 5.5, 62.0});
            }
        }
        // Round-2 item 16: the Ocean Spirit tendril from the caster's right, level with the canal: the caster, the arch and the canal in one frame.
        if (com.avatarbending.showcase.WaterMasterStaging.tendril() && take.abilityId().equals("avatarbending:water_shield_sphere")) {
            return Optional.of(new double[]{8.0, 3.2, 3.5, 0.0, 1.3, 3.8, 64.0});
        }
        // Round-2 item 09: the sphere release from behind the caster's right shoulder, high, the dummies round the caster in frame.
        if (com.avatarbending.showcase.WaterMasterStaging.crashWave() && take.abilityId().equals("avatarbending:water_shield_sphere")) {
            return Optional.of(new double[]{4.0, 10.0, -9.0, -0.2, 0.0, 2.0, 66.0});
        }
        // Water-jet propulsion (round-2 item 11): a side view from the right, behind the hull, so the boat and the white wake jet share the frame while the camera follows the ride.
        if (com.avatarbending.showcase.WaterMasterStaging.boatJet() && take.abilityId().equals("avatarbending:ice_sled")) {
            return Optional.of(new double[]{4.2, 1.7, 0.2, 0.0, 0.9, -1.2, 62.0});
        }
        // Joint flash-freeze (round-2 item 14): caster and target one block apart; a side view from the caster's right, level with the shells.
        if (com.avatarbending.showcase.WaterMasterStaging.jointFreeze() && take.abilityId().equals("avatarbending:ice_prison_encase")) {
            return Optional.of(new double[]{5.5, 1.9, 1.0, 0.0, 1.0, 1.0, 50.0});
        }
        return switch (take.abilityId()) {
            // The staging moves the wall to four blocks ahead (WaterMasterStaging.openWall): from behind the caster's
            // right shoulder the caster and the wall face the spear or ramp meets share the frame.
            case "avatarbending:ice_sled_ramp" -> Optional.of(new double[]{3.5, 2.6, -3.5, -0.3, 1.8, 2.5, 56.0});
            // The anchor is a small planted shaft: a closer side view, the planted spear in the middle of the frame.
            case "avatarbending:ice_spear_anchor" -> Optional.of(new double[]{3.6, 2.0, 0.8, 0.3, 1.7, 2.6, 55.0});
            // The disc faces the crosshair, so from the side it is edge-on: from behind the caster's right shoulder it
            // reads as a round pane held at the hands, the staged arrow flying into it ahead.
            case "avatarbending:water_shield" -> Optional.of(new double[]{2.6, 2.3, -2.8, -0.2, 1.2, 2.4, 58.0});
            // The tap throws a crescent down the lane through a leaf curtain at the first dummy: a side view from the
            // caster's right, level with the blade, keeps the bender, the curtain and the dummy in one frame. The hold
            // rings the first dummy (7 blocks ahead, ring radius 2.75): a side view from farther back and higher.
            case "avatarbending:water_rings" -> take.holdTicks() > ShowcaseRoster.TAP_TICKS
                    ? Optional.of(new double[]{7.0, 3.0, 3.5, 0.0, 1.3, 5.5, 58.0})
                    : Optional.of(new double[]{3.5, 5.0, -2.5, 0.0, 1.0, 7.0, 62.0});
            // Over the caster's right shoulder, looking down the bore: the jet, the struck face and the hole share the frame.
            case "avatarbending:water_spout_drill" -> Optional.of(new double[]{1.8, 2.2, -0.8, -0.1, 1.7, 4.5, 50.0});
            case "avatarbending:phase_change_tunnel" -> Optional.of(new double[]{-2.8, 2.1, -2.0, 0.3, 1.2, 4.5, 58.0});
            default -> Optional.empty();
        };
    }
}
