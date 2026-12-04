"""Writes the Sand Sailing player-animation clips (Sand Spout's shift variant) the game loads.

    python3 build_scripts/earth/generate_sand_sail_clips.py

Output: src/main/resources/assets/avatarbending/player_animation/sand_spout_sail{,_loop}.json

Rig conventions: see generate_earth_fists_clips.py (arm pitch negative = raised forward, positive = swung
back behind the body; torso pitch positive = leaning forward).

Show (Si Wong sandbenders driving their sand-sailers): a low wide stance leaning into the run, both
arms thrust back and down behind the body, shoving the plume out behind.
  sand_spout_sail       0.8 s  cast: arms sweep forward and in (0.1-0.2), then both thrust back and down at
                               0.3 s (SandSpoutSail.STRIKE_SECONDS: the plume leaves), settle into the pose.
  sand_spout_sail_loop  0.6 s  held by the client while sailing: the low wide stance, the arms pumping
                               back and down behind the hips, the torso leaning, the feet planted.
Head and both legs are keyed in every clip.
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from generate_earth_fists_clips import NEUTRAL, OUT, ROOT, clip, horse  # noqa: E402


def sail(push=0.0, lean=24.0, sink=2.4):
    """The sailing stance. `push` (0..1): how far back the arms are thrust (0 = just behind the hips)."""
    pitch = 38.0 + 30.0 * push
    return horse(roll=34, knee=-16, spread=1.3, back=1.2, sink=sink, torso=(lean, 0), head=(-12, 0),
                 right_arm=(pitch, 14 + 8 * push), left_arm=(pitch, -14 - 8 * push),
                 right_arm_px=(0, 0, 0.8), left_arm_px=(0, 0, 0.8))


def cast():
    gather = horse(roll=26, knee=-12, spread=0.8, back=0.8, sink=0.8, torso=(8, 0), head=(-8, 0),
                   right_arm=(-62, 30), left_arm=(-62, -30))
    return clip("sand_spout_sail", 0.8, [
        (0.0, NEUTRAL, "easeOutCubic"),
        (0.15, gather, "easeInQuad"),
        (0.3, sail(1.0), "easeOutBack"),
        (0.5, sail(0.3), "easeInOutSine"),
        (0.8, sail(0.6), None),
    ])


def loop():
    return clip("sand_spout_sail_loop", 0.6, [
        (0.0, sail(0.9), "easeInOutSine"),
        (0.3, sail(0.2, lean=21.0), "easeInOutSine"),
        (0.6, sail(0.9), None),
    ], loop=True)


def main():
    for data in (cast(), loop()):
        name = next(iter(data["animations"]))
        path = os.path.join(OUT, name + ".json")
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, indent=2)
            f.write("\n")
        print("wrote", os.path.relpath(path, ROOT))


if __name__ == "__main__":
    main()
