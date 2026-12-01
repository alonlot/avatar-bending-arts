"""Writes the Metalbending player-animation clips (earth spec #13) the game loads.

    python3 build_scripts/earth/generate_metalbending_clips.py

Output: src/main/resources/assets/avatarbending/player_animation/metalbending_*.json

Style (earth spec #13 row, LANE_RULES quality bar): the signature beat is the SQUEEZE - both hands close
slowly on nothing, forearms tensing, before anything moves (it must be legible) - in a sunk, rooted
stance. Hurl is then a flat two-handed shove; creeping metal presses both palms down and pushes them along
the floor; metal armor sweeps both hands down the body as the plates close; line skating is upright with
knees bent and one arm extended along the cable. Head and both legs are keyed in every clip.

Clips (the seconds of each strike beat are the Java constants Metalbending.STRIKE_SECONDS,
MetalbendingCreepingMetal.STRIKE_SECONDS, MetalbendingMetalArmor.STRIKE_SECONDS):
  metalbending_windup 0.75 s        the squeeze, ending on the fan of the hold
  metalbending_charge_loop 1.0 s    loop: the hands spread, fingers splayed, the shard cloud trembling
  metalbending_release 1.2 s        squeeze (0 - 0.4), flat two-handed shove at 0.55, follow-through
  metalbending_creeping_metal 1.6 s squeeze (0 - 0.7), palms pressed down and pushed along the floor
  metalbending_metal_armor 1.4 s    squeeze (0 - 0.6), hands swept down the body
  metalbending_line_skating 1.0 s   loop: upright skater, knees bent, one arm along the cable

Rig conventions: see generate_earth_fists_clips.py.
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import generate_earth_fists_clips as ef  # noqa: E402

OUT = ef.OUT


def stance(roll=34, knee=-15, spread=0.6, back=1.0, sink=1.0, arms=(-60, 10), arm_px=(0, 0, 0), torso=(4, 0),
           head=(10, 0), **kw):
    """The rooted stance with both arms mirrored: arms=(pitch, roll) of the right arm (left = -roll)."""
    pitch, aroll = arms
    return ef.horse(roll=roll, knee=knee, spread=spread, back=back, sink=sink, torso=torso, head=head,
                    right_arm=(pitch, aroll), left_arm=(pitch, -aroll),
                    right_arm_px=arm_px, left_arm_px=(-arm_px[0], arm_px[1], arm_px[2]), **kw)


NEUTRAL = ef.NEUTRAL
# Hands open before the chest, as if feeling the metal.
OPEN = stance(arms=(-62, 14), arm_px=(-0.4, 0, -0.8), sink=1.2, head=(12, 0))
# Fingers closing: the palms have come together and tense.
CLOSE = stance(roll=36, knee=-17, sink=1.8, arms=(-68, -9), arm_px=(0.9, 0, -1.0), torso=(8, 0), head=(18, 0))
CLENCH = stance(roll=38, knee=-18, sink=2.2, arms=(-70, -13), arm_px=(1.2, 0, -1.2), torso=(10, 0), head=(20, 0))
FAN = stance(roll=36, knee=-16, sink=1.6, arms=(-72, 30), arm_px=(-1.0, 0, -0.8), torso=(2, 0), head=(2, 0))


def windup():
    """0.75 s: drop into the stance, hands rise open (0.2), close SLOWLY on nothing, forearms tensing (0.55), then open into the fan."""
    rise = stance(roll=22, knee=-9, sink=0.8, arms=(-40, 16), arm_px=(-0.4, 0, -0.4), head=(8, 0))
    tremble = stance(roll=37, knee=-17, sink=2.0, arms=(-69, -11), arm_px=(1.0, 0, -1.1), torso=(9, 0), head=(19, 0))
    return ef.clip("metalbending_windup", 0.75, [
        (0.0, NEUTRAL, "easeOutCubic"),
        (0.2, rise, "easeInOutSine"),
        (0.4, CLOSE, "easeInOutQuad"),
        (0.55, tremble, "easeOutBack"),
        (0.75, FAN, None),
    ])


def charge_loop():
    """1.0 s loop: the hands spread wide and slightly raised, fingers splayed, the whole figure trembling as the cloud gathers."""
    a = stance(roll=36, knee=-16, sink=1.6, arms=(-72, 30), arm_px=(-1.0, 0, -0.8), torso=(2, 0), head=(2, 0))
    b = stance(roll=37, knee=-16, sink=1.9, arms=(-75, 34), arm_px=(-1.2, 0, -0.9), torso=(3, 0), head=(0, 3))
    c = stance(roll=36, knee=-17, sink=1.7, arms=(-70, 27), arm_px=(-0.9, 0, -0.8), torso=(2, 0), head=(3, -3))
    return ef.clip("metalbending_charge_loop", 1.0, [
        (0.0, a, "easeInOutSine"),
        (0.3, b, "easeInOutQuad"),
        (0.65, c, "easeInOutSine"),
        (1.0, a, None),
    ], loop=True)


def release():
    """1.2 s: hands up open (0.1), the slow squeeze (0.1-0.4), a last clench (0.4), ONE flat two-handed shove, arms level and
    straight, front leg planted, weight thrown forward (0.55 = the strike beat), follow-through hold, settle."""
    up = stance(roll=26, knee=-10, sink=1.0, arms=(-55, 14), arm_px=(-0.4, 0, -0.6), head=(10, 0))
    shove = ef.horse(roll=34, knee=-12, spread=0.7, back=1.6, sink=2.6, torso=(12, 0), head=(4, 0),
                     right_leg=(-26, 32), left_leg=(14, -34),
                     right_arm=(-90, -3), left_arm=(-90, 3), right_arm_px=(0.8, 0, -2.0), left_arm_px=(-0.8, 0, -2.0))
    hold = ef.horse(roll=33, knee=-12, spread=0.7, back=1.5, sink=2.4, torso=(10, 0), head=(5, 0),
                    right_leg=(-24, 31), left_leg=(13, -33),
                    right_arm=(-87, -2), left_arm=(-87, 2), right_arm_px=(0.7, 0, -1.8), left_arm_px=(-0.7, 0, -1.8))
    return ef.clip("metalbending_release", 1.2, [
        (0.0, OPEN, "easeOutQuad"),
        (0.1, up, "easeInOutSine"),
        (0.3, CLOSE, "easeInOutCubic"),
        (0.4, CLENCH, "easeOutExpo"),
        (0.55, shove, "easeOutSine"),
        (0.8, hold, "easeInOutQuad"),
        (1.2, NEUTRAL, None),
    ])


def creeping_metal():
    """1.6 s: a deep stance, hands low and open (0.15), the SLOW squeeze with a tremor (0.15-0.6), the clench (0.6),
    then both palms pressed down and pushed along the floor (0.7 = the beat), held while the metal runs, up."""
    low = stance(roll=38, knee=-18, sink=2.4, arms=(-40, 16), arm_px=(-0.4, 0.8, -0.6), torso=(14, 0), head=(26, 0))
    squeeze = stance(roll=39, knee=-19, sink=2.8, arms=(-48, -8), arm_px=(1.0, 0.8, -1.0), torso=(18, 0), head=(30, 0))
    shiver = stance(roll=39, knee=-19, sink=3.0, arms=(-50, -11), arm_px=(1.2, 0.8, -1.1), torso=(20, 0), head=(32, 0))
    push = ef.horse(roll=38, knee=-20, spread=0.8, back=1.8, sink=3.6, torso=(30, 0), head=(26, 0),
                    right_leg=(-30, 34), left_leg=(18, -36),
                    right_arm=(-35, -2), left_arm=(-35, 2), right_arm_px=(0.8, 1.2, -2.4), left_arm_px=(-0.8, 1.2, -2.4))
    hold = ef.horse(roll=38, knee=-20, spread=0.8, back=1.7, sink=3.4, torso=(28, 0), head=(24, 0),
                    right_leg=(-28, 33), left_leg=(17, -35),
                    right_arm=(-30, -1), left_arm=(-30, 1), right_arm_px=(0.8, 1.2, -2.2), left_arm_px=(-0.8, 1.2, -2.2))
    return ef.clip("metalbending_creeping_metal", 1.6, [
        (0.0, OPEN, "easeOutCubic"),
        (0.15, low, "easeInOutSine"),
        (0.4, squeeze, "easeInOutQuad"),
        (0.6, shiver, "easeOutExpo"),
        (0.7, push, "easeOutSine"),
        (1.1, hold, "easeInOutCubic"),
        (1.6, NEUTRAL, None),
    ])


def metal_armor():
    """1.4 s: hands rise open (0.15), the slow squeeze (0.15-0.5), clench (0.6 = the beat), then both hands swept DOWN the
    body as the plates close (0.9), arms braced slightly out, then upright."""
    rise = stance(roll=26, knee=-10, sink=1.0, arms=(-55, 14), arm_px=(-0.4, 0, -0.6), head=(8, 0))
    sweep = stance(roll=30, knee=-13, sink=2.0, arms=(-8, 18), arm_px=(0.2, 0, 0.4), torso=(-2, 0), head=(-4, 0))
    braced = stance(roll=32, knee=-14, sink=2.2, arms=(6, 22), arm_px=(0.0, 0, 0.2), torso=(-3, 0), head=(-6, 0))
    return ef.clip("metalbending_metal_armor", 1.4, [
        (0.0, OPEN, "easeOutQuad"),
        (0.15, rise, "easeInOutSine"),
        (0.45, CLOSE, "easeInOutCubic"),
        (0.6, CLENCH, "easeOutQuart"),
        (0.9, sweep, "easeInOutQuad"),
        (1.1, braced, "easeInOutSine"),
        (1.4, NEUTRAL, None),
    ])


def skater(sway=0.0, arm=-85):
    """Upright skater, knees bent (the body sinks), one foot ahead, weight forward; the right arm along the cable, the left out for balance."""
    return ef.pose(right_leg=(-20 + sway, 4), left_leg=(14 - sway, -4), spread=0.2, torso=(6 + sway * 0.3, 0),
                   head=(-4, 0), sink=2.6 + 0.3 * abs(sway), back=0.8,
                   right_arm=(arm, -4), left_arm=(-20 + sway, -28),
                   right_arm_px=(0.4, 0, -1.2), left_arm_px=(0, 0, 0))


def line_skating():
    a = skater(0.0)
    b = skater(3.0, arm=-88)
    c = skater(-3.0, arm=-82)
    return ef.clip("metalbending_line_skating", 1.0, [
        (0.0, a, "easeInOutSine"),
        (0.3, b, "easeInOutQuad"),
        (0.7, c, "easeInOutSine"),
        (1.0, a, None),
    ], loop=True)


def main():
    for data in (windup(), charge_loop(), release(), creeping_metal(), metal_armor(), line_skating()):
        name = next(iter(data["animations"]))
        path = os.path.join(OUT, name + ".json")
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, indent=2)
            f.write("\n")
        print("wrote", os.path.relpath(path, ef.ROOT))


if __name__ == "__main__":
    main()
