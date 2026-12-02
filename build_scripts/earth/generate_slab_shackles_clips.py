"""Writes the four Slab Shackles player-animation clips (Hung Gar, earth spec #6) the game loads.

    python build_scripts/earth/generate_slab_shackles_clips.py

Output: src/main/resources/assets/avatarbending/player_animation/slab_shackles_{windup,sink_loop,release,shackles}.json

Same rig, conventions and connected-figure maths as generate_earth_fists_clips.py (imported from it):
legs hang from the torso's hip line, the body drops by what the rolled-out legs lose in height so the
soles stay planted, plus an explicit "sink" for the stance going lower.

Style (earth spec #6 animation reference; pose reference EA-4 mantis guard, 3.2 Hung Gar horse stance):
  * windup  - settle into a low horse stance, both hands rise open and wide at chest height, eyes on the
              target: the mantis trap is set.
  * sink_loop (hold: earth sinking) - "a slow two-palm press downward from chest to knee in a widening
              horse stance, the whole body sinking with it"; the press trembles at the bottom.
  * release (tap: rock cuffs) - "both hands snap from open to closed fists at the same height, a short sharp
              clap of the wrists" (the cast fires on the clap at 0.35 s, after 0.35 s of anticipation; the cuffs close 0.3 s later), then the fists drive down to the knees
              as the stance sinks, hold, recover.
  * shackles (R: slab shackles) - the clap done big: both arms sweep low and wide to scoop the two slabs out of
              the ground, heave them up wide, then swing in and clap at chest height (0.55 s, the tick the slabs
              clap shut on the server) in a deep stance; rebound, hold, recover.
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from generate_earth_fists_clips import NEUTRAL, OUT, ROOT, clip, horse  # noqa: E402


def arms(pitch, out, inward=0.0, down=0.0, fwd=0.0):
    """Both arms mirrored: pitch (negative = forward/up), roll outward (+), shoulders moved inward/down/forward (px)."""
    return dict(right_arm=(pitch, out), left_arm=(pitch, -out),
                right_arm_px=(inward, down, -fwd), left_arm_px=(-inward, down, -fwd))


def windup():
    """0.6 s: weight drops into the horse stance, hands rise open and wide to chest height, eyes on the target."""
    rising = horse(roll=20, spread=0.3, torso=(3, 0), head=(5, 0), sink=0.3, **arms(-40, 26, fwd=0.2))
    guard = horse(roll=36, spread=0.8, torso=(4, 0), head=(8, 0), sink=1.0, **arms(-78, 42, fwd=0.6))
    return clip("slab_shackles_windup", 0.6, [
        (0.0, NEUTRAL, "easeInOutSine"),
        (0.3, rising, "easeOutCubic"),
        (0.6, guard, None),
    ])


def sink_loop():
    """1.2 s loop: both palms press slowly down from chest to knee, the stance widens and the body sinks;
    a tremor at the bottom (the earth resisting), then the hands come back up to press again."""
    chest = horse(roll=38, spread=0.9, torso=(5, 0), head=(10, 0), sink=1.0, **arms(-66, 16, down=0.2, fwd=0.6))
    knee = horse(roll=46, spread=1.2, torso=(9, 0), head=(16, 0), sink=2.2, **arms(-24, 12, down=0.8, fwd=0.8))
    tremor = horse(roll=46.5, spread=1.2, torso=(9.5, 0), head=(17, 0), sink=2.4, **arms(-22, 11, down=0.9, fwd=0.8))
    return clip("slab_shackles_sink_loop", 1.2, [
        (0.0, chest, "easeInOutSine"),
        (0.6, knee, None),
        (0.65, tremor, None),
        (0.7, knee, "easeInOutCubic"),
        (1.2, chest, None),
    ], loop=True)


def release():
    """1.2 s: open hands wide at chest height, the lead knee lifts through 0.35 s of anticipation (0.2) -> the heel
    stamps and the two fists clap together (0.35, the cast beat; the cuffs close 0.3 s later) -> tiny rebound ->
    the closed fists drive down to the knees as the stance sinks (0.7) -> hold -> recover."""
    open_ = horse(roll=36, spread=0.8, torso=(4, 0), head=(8, 0), sink=1.0, **arms(-78, 42, fwd=0.6))
    # the lead knee lifts as the hands spread; the heel stamps down on the clap
    lift = horse(roll=30, spread=0.6, torso=(2, 0), head=(6, 0), sink=0.4, right_leg=(-48, 8),
                 **arms(-84, 52, fwd=0.4))
    clap = horse(roll=40, spread=0.9, torso=(6, 0), head=(6, 0), sink=1.5, **arms(-86, -8, inward=1.1, fwd=0.9))
    rebound = horse(roll=40, spread=0.9, torso=(5, 0), head=(7, 0), sink=1.4, **arms(-84, -4, inward=1.0, fwd=0.8))
    drive = horse(roll=46, spread=1.2, torso=(9, 0), head=(14, 0), sink=2.4, **arms(-30, -4, inward=0.9, down=0.6, fwd=0.6))
    settle = horse(roll=45, spread=1.2, torso=(8, 0), head=(12, 0), sink=2.2, **arms(-32, -3, inward=0.9, down=0.5, fwd=0.6))
    return clip("slab_shackles_release", 1.2, [
        (0.0, open_, "easeOutCubic"),
        (0.2, lift, "easeInQuart"),
        (0.35, clap, "easeOutSine"),
        (0.45, rebound, "easeInQuad"),
        (0.7, drive, "easeOutBack"),
        (0.8, settle, None),
        (0.95, settle, "easeInOutCubic"),
        (1.2, NEUTRAL, None),
    ])


def shackles():
    """1.4 s: arms sweep low and wide to scoop the slabs out of the ground (0.3), heave them up wide (0.4),
    swing in and clap at chest height (0.55, the clap tick) in a deep stance -> rebound -> hold -> recover."""
    guard = horse(roll=36, spread=0.8, torso=(4, 0), head=(8, 0), sink=1.0, **arms(-78, 42, fwd=0.6))
    scoop = horse(roll=46, spread=1.2, torso=(14, 0), head=(16, 0), sink=2.6, **arms(-14, 62, down=0.6))
    heave = horse(roll=40, spread=1.0, torso=(2, 0), head=(0, 0), sink=1.3, **arms(-100, 85, down=-0.4))
    clap = horse(roll=44, spread=1.1, torso=(6, 0), head=(6, 0), sink=2.2, **arms(-88, -9, inward=1.2, fwd=1.0))
    rebound = horse(roll=44, spread=1.1, torso=(5, 0), head=(7, 0), sink=2.4, **arms(-86, -4, inward=1.1, fwd=0.9))
    return clip("slab_shackles_shackles", 1.4, [
        (0.0, guard, "easeInOutSine"),
        (0.3, scoop, "easeOutCubic"),
        (0.4, heave, "easeInExpo"),
        (0.55, clap, "easeInOutQuad"),
        (0.65, rebound, None),
        (0.95, rebound, "easeInOutCubic"),
        (1.4, NEUTRAL, None),
    ])


def main():
    for data in (windup(), sink_loop(), release(), shackles()):
        name = next(iter(data["animations"]))
        path = os.path.join(OUT, name + ".json")
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, indent=2)
            f.write("\n")
        print("wrote", os.path.relpath(path, ROOT))


if __name__ == "__main__":
    main()
