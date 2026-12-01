"""Writes the Dust Cloud player-animation clips (earth spec #10) the game loads.

    python3 build_scripts/earth/generate_dust_cloud_clips.py

Output: src/main/resources/assets/avatarbending/player_animation/dust_cloud_*.json

Style (earth spec #10 row): "Dust cloud is a fast low shimmy, both feet stamping alternately,
hands shaking palm-down at hip height. Dust-stepping is the elegant one: upright, chin level, an
unhurried walking cadence with each foot landing on nothing, arms floating at the sides."

Cast clips:
  dust_cloud_windup        0.4 s  drop into a low, narrow horse; palms turn down at the hips.
  dust_cloud_shimmy        1.6 s  L: four fast alternating stamps (0.25 / 0.55 / 0.85 / 1.15 s - the
                                  server raises a burst of dust under each, DustCloud.STAMP_TICKS),
                                  hands shaking palm-down at hip height, the body dropping on every
                                  stamp, then the settle.
  dust_cloud_storm         1.8 s  R, summon the storm: rooted horse stance, both arms circling low in
                                  front (two turns, 0.15-1.05 s, half a turn apart) to wind the grit up, then flung
                                  wide at 1.3 s as the storm takes hold; follow-through.
  dust_cloud_step_windup   0.4 s  shift windup: up onto the toes, arms begin to float.
  dust_cloud_dust_stepping 2.0 s  shift: four unhurried climbing strides, a foot planted on nothing
                                  every 0.5 s (DustCloudRules.CLIMB_STRIDE_TICKS), arms floating.
Sustained loops the client plays while dust-stepping (ClientDustStepping):
  dust_cloud_step_walk     1.2 s  the unhurried walk on air.
  dust_cloud_step_float    2.0 s  standing on air, feet together, a slow breath in the arms.

The dust-stepping clips are the spec's declared upright exception: no horse stance, no stomp.
Head and both legs are keyed in every clip. Rig conventions: see generate_earth_fists_clips.py.
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import generate_earth_fists_clips as ef  # noqa: E402

OUT = ef.OUT
NEUTRAL = ef.NEUTRAL


# --- the low shimmy (Hung Gar root) ---------------------------------------------------------------

def low(right_leg=None, left_leg=None, right_arm=(-22, 16), left_arm=(-22, -16), sink=1.0, head=(6, 0),
        torso=(8, 0)):
    """A low, narrow horse; palms down at the hips (arms angled a little forward and out)."""
    return ef.horse(roll=24, knee=-14, spread=0.4, back=0.8, sink=sink, torso=torso, head=head,
                    right_leg=right_leg, left_leg=left_leg, right_arm=right_arm, left_arm=left_arm)


LOW = low()


def windup():
    """0.4 s: the knees drop, the palms turn down at the hips, the chin tucks."""
    half = low(sink=0.4, right_arm=(-12, 10), left_arm=(-12, -10), head=(3, 0), torso=(4, 0))
    return ef.clip("dust_cloud_windup", 0.4, [
        (0.0, NEUTRAL, "easeOutCubic"),
        (0.2, half, "easeInOutSine"),
        (0.4, LOW, None),
    ])


def stamp_lift(side):
    """The foot on `side` ('R' or 'L') snatched up high in front, weight on the other; hands shake up."""
    if side == "R":
        return low(right_leg=(-44, 12), left_leg=(-14, -26), sink=0.6, head=(4, -6), torso=(6, -6),
                   right_arm=(-32, 22), left_arm=(-14, -10))
    return low(left_leg=(-44, -12), right_leg=(-14, 26), sink=0.6, head=(4, 6), torso=(6, 6),
               right_arm=(-14, 10), left_arm=(-32, -22))


def stamp_down(side):
    """The foot on `side` slammed flat, the whole body dropping through it; hands shake down."""
    if side == "R":
        return low(right_leg=(-10, 30), left_leg=(-16, -28), sink=2.2, head=(12, -3), torso=(10, -3),
                   right_arm=(-14, 12), left_arm=(-30, -20))
    return low(left_leg=(-10, -30), right_leg=(-16, 28), sink=2.2, head=(12, 3), torso=(10, 3),
               right_arm=(-30, 20), left_arm=(-14, -12))


def shimmy():
    """1.6 s: four alternating stamps on the beats 0.25 / 0.55 / 0.85 / 1.15 s (each foot snatched up
    0.1 s before and slammed down on the beat), hands shaking palm-down at hip height, then the
    settle and the rise."""
    keys = [(0.0, LOW, "easeOutQuad")]
    for i, beat in enumerate((0.25, 0.55, 0.85, 1.15)):
        side = "R" if i % 2 == 0 else "L"
        keys.append((round(beat - 0.1, 2), stamp_lift(side), "easeInExpo"))
        keys.append((beat, stamp_down(side), "easeOutBack"))
    keys.append((1.35, low(sink=1.6, head=(8, 0)), "easeInOutSine"))
    keys.append((1.6, NEUTRAL, None))
    return ef.clip("dust_cloud_shimmy", 1.6, keys)


# --- summon the storm -------------------------------------------------------------------------

# One turn of an arm circling low in front of the body, as (pitch, roll) for the RIGHT arm; the left
# arm mirrors the roll and runs half a turn behind.
CIRCLE = [(-24, 38), (-62, 30), (-86, 4), (-58, -14), (-30, 6)]


def storm_pose(i, sink=1.4, wide=False):
    r = CIRCLE[i % len(CIRCLE)]
    l = CIRCLE[(i + 2) % len(CIRCLE)]
    yaw = (-14, -6, 8, 14, 4)[i % len(CIRCLE)]
    return ef.horse(roll=36, knee=-17, spread=0.7, back=1.0, sink=sink, torso=(6, yaw), head=(2, yaw * 0.5),
                    right_arm=r, left_arm=(l[0], -l[1]))


def storm():
    """1.8 s: rooted horse; both arms circle twice low in front, half a turn apart, the torso turning
    with them (0-1.1) -> flung wide and up, palms out, as the storm takes hold (1.3) -> held, sinking
    deeper (1.5) -> recover."""
    keys = [(0.0, LOW, "easeInOutSine")]
    for i in range(10):
        keys.append((round(0.15 + 0.1 * i, 2), storm_pose(i, sink=1.2 + 0.08 * i),
                     "easeInOutSine" if i % 2 else "easeInOutQuad"))
    wide = ef.horse(roll=40, knee=-19, spread=0.8, back=1.0, sink=2.4, torso=(-4, 0), head=(-6, 0),
                    right_arm=(-40, 78), left_arm=(-40, -78))
    keys.append((1.3, wide, "easeOutQuart"))
    keys.append((1.5, ef.horse(roll=40, knee=-19, spread=0.8, back=1.0, sink=2.6, torso=(-2, 0), head=(-4, 0),
                               right_arm=(-34, 74), left_arm=(-34, -74)), "easeInOutCubic"))
    keys.append((1.8, NEUTRAL, None))
    return ef.clip("dust_cloud_storm", 1.8, keys)


# --- dust-stepping (upright exception) ----------------------------------------------------------

def upright(right_leg=(0, 2), left_leg=(0, -2), arms=42, arm_pitch=-16, swing=0, head=(-2, 0), torso=(0, 0),
            lift=0.0):
    """Upright, chin level, arms floating out at the sides (roll `arms` deg), `swing` counter-swings
    the arms against the legs; `lift` raises the body (px) at the top of a stride."""
    p = ef.pose(right_leg=right_leg, left_leg=left_leg, torso=torso, head=head,
                right_arm=(arm_pitch - swing, arms), left_arm=(arm_pitch + swing, -arms))
    b = p["body"]["position"]
    p["body"]["position"] = ef.r6([b[0], b[1] + lift, b[2]])
    return p


FLOAT = upright()


def step_windup():
    """0.4 s: up onto the toes, the arms begin to float out."""
    return ef.clip("dust_cloud_step_windup", 0.4, [
        (0.0, NEUTRAL, "easeOutSine"),
        (0.4, upright(right_leg=(4, 2), left_leg=(-4, -2), arms=24, lift=0.6), None),
    ])


def lift_leg(side, lift=0.8):
    """A foot raised high and forward onto nothing (the stride's top); arms counter-swing."""
    if side == "L":
        return upright(left_leg=(-38, -2), right_leg=(10, 2), arms=46, swing=8, lift=lift, torso=(-2, 0))
    return upright(right_leg=(-38, 2), left_leg=(10, -2), arms=46, swing=-8, lift=lift, torso=(-2, 0))


def plant(side):
    """The raised foot set down on the pillar rising under it; the other trails."""
    if side == "L":
        return upright(left_leg=(-14, -2), right_leg=(18, 2), arms=42, swing=4, lift=0.0)
    return upright(right_leg=(-14, 2), left_leg=(18, -2), arms=42, swing=-4, lift=0.0)


def dust_stepping():
    """2.0 s: four unhurried climbing strides - a foot rises (x.25) and is planted on nothing on each
    half second (0.5 / 1.0 / 1.5 / 2.0, the server's pillar beats), chin level, arms floating."""
    keys = [(0.0, upright(arms=24, lift=0.6), "easeInOutSine")]
    for i in range(4):
        side = "L" if i % 2 == 0 else "R"
        keys.append((round(0.25 + 0.5 * i, 2), lift_leg(side), "easeInOutCubic"))
        keys.append((round(0.5 + 0.5 * i, 2), plant(side) if i < 3 else FLOAT, "easeOutSine" if i < 3 else None))
    return ef.clip("dust_cloud_dust_stepping", 2.0, keys)


def step_walk():
    """1.2 s loop: the unhurried walk on air - long, slow strides, arms floating, chin level."""
    a = upright(right_leg=(-24, 2), left_leg=(18, -2), arms=42, swing=-6)
    up1 = upright(right_leg=(-4, 2), left_leg=(-6, -2), arms=46, swing=0, lift=0.5)
    b = upright(left_leg=(-24, -2), right_leg=(18, 2), arms=42, swing=6)
    up2 = upright(right_leg=(-6, 2), left_leg=(-4, -2), arms=46, swing=0, lift=0.5)
    return ef.clip("dust_cloud_step_walk", 1.2, [
        (0.0, a, "easeInOutSine"),
        (0.3, up1, "easeInOutQuad"),
        (0.6, b, "easeInOutSine"),
        (0.9, up2, "easeInOutQuad"),
        (1.2, a, None),
    ], loop=True)


def step_float():
    """2.0 s loop: standing on air - feet together, one toe pointed, arms floating with the breath."""
    a = upright(right_leg=(-6, 2), left_leg=(2, -2), arms=40, lift=0.0)
    b = upright(right_leg=(-8, 2), left_leg=(3, -2), arms=50, arm_pitch=-22, lift=0.4, head=(-3, 0))
    return ef.clip("dust_cloud_step_float", 2.0, [
        (0.0, a, "easeInOutSine"),
        (1.0, b, "easeInOutSine"),
        (2.0, a, None),
    ], loop=True)


def main():
    for data in (windup(), shimmy(), storm(), step_windup(), dust_stepping(), step_walk(), step_float()):
        name = next(iter(data["animations"]))
        path = os.path.join(OUT, name + ".json")
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, indent=2)
            f.write("\n")
        print("wrote", os.path.relpath(path, ef.ROOT))


if __name__ == "__main__":
    main()
