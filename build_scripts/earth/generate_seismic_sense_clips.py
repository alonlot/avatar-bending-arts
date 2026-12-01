"""Writes the Seismic Sense player-animation clips (stillness) the game loads.

    python3 build_scripts/earth/generate_seismic_sense_clips.py

Output: src/main/resources/assets/avatarbending/player_animation/seismic_sense_*.json

Style (earth spec #12 row, the spec's declared exception to Hung Gar): "Absolute stillness, which
is the whole point after ten abilities of stomping. Feet flat and parallel, knees soft, arms
hanging, head level and eyes closed. A single toe-tap begins it; thereafter only the breathing
moves." So: no horse stance, no stomp, no swing. Head and both legs are keyed in every clip (held
still); the toe-tap is the leg beat of the release; the probe is one heavier heel-tap.

Cast clips: windup (settle into the stance), release (the single toe-tap; the tap lands at
SeismicSenseToggle.TAP_SECONDS = 0.35 s), truth_seeing (one palm turned toward the subject and
held), cavity_probe (weight onto one heel, a heavier heel-tap, the head tips a little to listen).
Sustained loop the client holds while the sense is on and the bender stands still
(ClientEarthStatuses): still (3.0 s, one slow breath: chest lifts, shoulders open a hair).

Rig conventions: see generate_earth_fists_clips.py (arm/leg pitch negative = forward/up; head
pitch positive = chin down; body position (-x, y, z) px, +y up).
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import generate_earth_fists_clips as ef  # noqa: E402

OUT = ef.OUT

KNEE = -4.0      # legs angled a hair forward: soft knees on a knee-less rig
SOFT = 0.7       # px the body settles for the soft knees


def still(right_leg=(KNEE, 1.5), left_leg=(KNEE, -1.5), torso=(0, 0), right_arm=(2, 3), left_arm=(2, -3),
          right_arm_px=(0, 0, 0), left_arm_px=(0, 0, 0), head=(0, 0), sink=SOFT, sway=0.0, right_arm_yaw=0.0):
    """The stance: feet flat and parallel under the hips, knees soft, arms hanging, head level.
    sway shifts the whole body sideways in px (+ = toward the bender's left)."""
    p = ef.pose(right_leg=right_leg, left_leg=left_leg, torso=torso, right_arm=right_arm, left_arm=left_arm,
                right_arm_px=right_arm_px, left_arm_px=left_arm_px, head=head, sink=sink, back=0.2,
                right_arm_yaw=right_arm_yaw)
    if sway:
        base = p["body"]["position"]
        p["body"]["position"] = ef.r6([base[0] - sway, base[1], base[2]])
    return p


NEUTRAL = ef.NEUTRAL
STILL = still()
# One breath in: the chest lifts (torso back a hair), the shoulders open, the body rises a fraction.
INHALE = still(torso=(-1.5, 0), right_arm=(1, 4.5), left_arm=(1, -4.5), sink=SOFT - 0.35,
               right_arm_px=(0, -0.15, 0), left_arm_px=(0, -0.15, 0))


def windup():
    """0.5 s: the bender stops: arms fall to hang, feet square under the hips, knees soften."""
    half = still(right_leg=(-2, 1), left_leg=(-2, -1), right_arm=(4, 5), left_arm=(4, -5), sink=0.35)
    return ef.clip("seismic_sense_windup", 0.5, [
        (0.0, NEUTRAL, "easeOutSine"),
        (0.25, half, "easeInOutQuad"),
        (0.5, STILL, None),
    ])


def release():
    """1.0 s: the weight eases onto the left foot (0.15) -> the right toe lifts (0.3) -> taps the
    ground once (0.35 = the tap) -> the weight comes back to centre (0.55) -> stillness."""
    shift = still(sway=0.4, right_leg=(KNEE, 1.5), left_leg=(KNEE + 1, -1.5))
    lift = still(sway=0.5, right_leg=(-20, 1.5), left_leg=(KNEE + 1, -1.5), sink=SOFT - 0.2)
    tap = still(sway=0.45, right_leg=(KNEE + 1, 1.5), left_leg=(KNEE + 1, -1.5), sink=SOFT + 0.25)
    return ef.clip("seismic_sense_release", 1.0, [
        (0.0, STILL, "easeInOutSine"),
        (0.15, shift, "easeOutCubic"),
        (0.3, lift, "easeInQuart"),
        (0.35, tap, "easeOutQuad"),
        (0.55, STILL, None),
        (1.0, STILL, None),
    ])


def still_loop():
    """3.0 s loop: one slow breath; nothing else moves (head and legs keyed, held)."""
    return ef.clip("seismic_sense_still", 3.0, [
        (0.0, STILL, "easeInOutSine"),
        (1.3, INHALE, "easeInOutSine"),
        (3.0, STILL, None),
    ], loop=True)


def truth_seeing():
    """1.0 s: the right palm turns slowly toward the subject at waist height (0.4) and is held;
    the rest of the body stays exactly still."""
    palm = still(right_arm=(-32, -6), right_arm_yaw=-12, right_arm_px=(0, 0, -0.4))
    palm2 = still(right_arm=(-33, -6), right_arm_yaw=-12, right_arm_px=(0, 0, -0.4), torso=(-1, 0), sink=SOFT - 0.2)
    return ef.clip("seismic_sense_truth_seeing", 1.0, [
        (0.0, STILL, "easeInOutCubic"),
        (0.4, palm, "easeInOutSine"),
        (0.8, palm2, "easeInOutSine"),
        (1.0, palm, None),
    ])


def cavity_probe():
    """1.0 s: weight onto the left foot (0.2) -> the right heel lifts behind (0.35) -> drops hard
    (0.45 = the heel-tap, the body dips) -> the head tips a few degrees to listen (0.65) -> still."""
    shift = still(sway=0.5, left_leg=(KNEE + 1, -1.5))
    lift = still(sway=0.6, right_leg=(15, 1.5), left_leg=(KNEE + 1, -1.5), sink=SOFT - 0.3)
    tap = still(sway=0.4, right_leg=(KNEE, 1.5), left_leg=(KNEE, -1.5), sink=SOFT + 0.7, torso=(2, 0))
    listen = still(head=(7, 0), sink=SOFT + 0.2, torso=(1, 0))
    return ef.clip("seismic_sense_cavity_probe", 1.0, [
        (0.0, STILL, "easeInOutQuad"),
        (0.2, shift, "easeOutSine"),
        (0.35, lift, "easeInExpo"),
        (0.45, tap, "easeOutBack"),
        (0.65, listen, "easeInOutSine"),
        (1.0, STILL, None),
    ])


def main():
    for data in (windup(), release(), still_loop(), truth_seeing(), cavity_probe()):
        name = next(iter(data["animations"]))
        path = os.path.join(OUT, name + ".json")
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, indent=2)
            f.write("\n")
        print("wrote", os.path.relpath(path, ef.ROOT))


if __name__ == "__main__":
    main()
