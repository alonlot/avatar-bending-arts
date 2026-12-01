"""Writes the Earth Armor player-animation clips (earth spec #15) the game loads.

    python3 build_scripts/earth/generate_earth_armor_clips.py

Output: src/main/resources/assets/avatarbending/player_animation/earth_armor_*.json

Style (earth spec #15 row): "armour assembles in a wide crane stance, arms swept up then crossed hard
over the chest as plates clap on; tunneling starts as a diving breaststroke into the floor; meteor
fall lands in a full-depth horse stance, both fists driven into the ground." Hung Gar crane (hok
kuen) for the armour, the dive for the tunnel, the deepest horse of the style for the landing.

Cast clips:
  earth_armor_windup        0.8 s  wide crane: heavy weight shift onto the left leg, the right knee lifted, both
                                   arms swept up and out like wings, a pre-stomp load (also meteor fall's windup).
  earth_armor_plating       1.8 s  L: a short load (knee up, arms swept up), a heavy stamp at 0.3 s into a DEEP horse
                                   (thighs near horizontal, torso upright, fists chambered), forearms crossed hard
                                   at 0.5 s (EarthArmor.STRIKE_SECONDS: the plates clap on), the stance held
                                   rooted to 1.1 s, then a slow rise.
  earth_armor_dive_windup   0.5 s  R windup: a horse-stance squat, knees bend, both hands join in front, the chin tucks.
  earth_armor_tunneling     1.6 s  R: a diving breaststroke into the floor - hands joined forward, the
                                   body folding head first and sinking, two strokes (sweep wide, pull
                                   back to the hips).
  earth_armor_meteor_fall   1.1 s  shift: both fists high overhead, then hurled down - a tuck that turns
                                   into the dive.
Sustained poses the client plays off the synced status (ClientEarthStatuses):
  earth_armor_tunnel_swim   1.2 s  loop: the swimmer's glide through the rock, alternating kicks.
  earth_armor_meteor_dive   0.8 s  loop: head down, both fists leading, the legs trailing and trembling.
  earth_armor_meteor_land   2.0 s  played when the status ends on the ground: the full-depth horse
                                   stance, both fists driven into the floor on the impact (0.0 s).

Head and both legs are keyed in every clip, and every clip drops the body. Rig conventions: see
generate_earth_fists_clips.py.
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import generate_earth_fists_clips as ef  # noqa: E402

OUT = ef.OUT
NEUTRAL = ef.NEUTRAL
pose = ef.pose


def crane(lift=-52, wings=104, sink=2.0, torso=(-5, 0), head=(-4, 0), pitch=-14):
    """Wide crane: the right knee drawn up and out, the left leg planted a little bent, both arms up and
    out like wings (roll `wings`), the chest open."""
    return pose(right_leg=(lift, 16), left_leg=(-9, -10), spread=0.5, back=0.4, sink=sink, torso=torso, head=head,
                right_arm=(pitch, wings), left_arm=(pitch, -wings))


def horse(sink=2.6, torso=(10, 0), head=(8, 0), right_arm=(-62, -52), left_arm=(-62, 52), **kw):
    return ef.horse(roll=38, knee=-17, spread=0.8, back=1.0, sink=sink, torso=torso, head=head,
                    right_arm=right_arm, left_arm=left_arm, **kw)


# --- the armour --------------------------------------------------------------------------------

def windup():
    """0.8 s, Hung Gar's long anticipation: a heavy weight shift onto the left leg with the body sunk
    (0.25), the right knee drawn up (0.5) and held there loaded, the arms swelling out to wings, then
    the pre-stomp load (0.7: a deeper sink, the lifted knee higher, the chest lifted) before the stamp."""
    shift = pose(right_leg=(-8, 10), left_leg=(-14, -12), spread=0.5, back=0.5, sink=3.2, torso=(8, -4), head=(4, 0),
                 right_arm=(-26, 34), left_arm=(-34, -46))
    held = crane(lift=-58, wings=112, sink=2.6, torso=(-4, 0), head=(-4, 0), pitch=-18)
    load = crane(lift=-72, wings=128, sink=4.2, torso=(-12, 0), head=(-10, 0), pitch=-24)
    return ef.clip("earth_armor_windup", 0.8, [
        (0.0, NEUTRAL, "easeInOutCubic"),
        (0.25, shift, "easeInOutSine"),
        (0.5, held, "easeInOutSine"),
        (0.7, load, "easeOutQuad"),
        (0.8, load, None),
    ])


def deep(sink=0.8, torso=(2, 0), head=(0, 0), **kw):
    """The deep Hung Gar horse: thighs near horizontal (the legs splayed hard outward and a little forward, the
    hips dropped nearly half a block), torso upright, head level. Used by the plating."""
    return ef.horse(roll=55, knee=-24, spread=1.6, back=1.6, sink=sink, torso=torso, head=head, **kw)


def plating():
    """1.8 s, the clap at 0.5 s: a short load (0.2: the right knee drawn up, both arms swept up, the torso only
    a degree or two off upright) -> a heavy STAMP into the deep horse (0.3, fists chambered at the hips, a
    little overshoot deeper) -> forearms slammed crossed over the chest while the legs stay rooted (0.5, the
    plates clap on) -> held, pressed harder (0.65-1.1) -> a slow rise through a guard to standing (1.8)."""
    load = pose(right_leg=(-54, 14), left_leg=(-10, -10), spread=0.6, back=0.5, sink=1.4, torso=(-3, 0),
                head=(-3, 0), right_arm=(-26, 118), left_arm=(-26, -118))
    stamp = deep(sink=1.8, right_arm=ef.HIP_CHAMBER_R, left_arm=ef.HIP_CHAMBER_L,
                 right_arm_px=(0, 0, 1.4), left_arm_px=(0, 0, 1.4))
    clap = deep(sink=1.8, right_arm=(-72, -58), left_arm=(-76, 58),
                right_arm_px=(0.8, 0, -1.2), left_arm_px=(-0.8, 0, -1.6))
    press = deep(sink=2.0, torso=(3, 0), head=(1, 0), right_arm=(-76, -64), left_arm=(-80, 64),
                 right_arm_px=(1.0, 0, -1.4), left_arm_px=(-1.0, 0, -1.8))
    held = deep(sink=1.8, right_arm=ef.HIP_CHAMBER_R, left_arm=ef.HIP_CHAMBER_L,
                right_arm_px=(0, 0, 1.4), left_arm_px=(0, 0, 1.4))
    rising = ef.horse(roll=40, knee=-17, spread=0.9, back=1.0, sink=1.2, torso=(4, 0), head=(2, 0),
                      right_arm=(-48, 14), left_arm=(-48, -14))
    return ef.clip("earth_armor_plating", 1.8, [
        (0.0, pose(right_leg=(-34, 12), left_leg=(-6, -8), spread=0.4, back=0.3, sink=0.8, torso=(-1, 0),
                   head=(-1, 0), right_arm=(-12, 80), left_arm=(-12, -80)), "easeOutQuad"),
        (0.2, load, "easeInExpo"),
        (0.3, stamp, "easeOutBack"),
        (0.5, clap, "easeOutQuart"),
        (0.65, press, "easeInOutSine"),
        (1.1, held, "easeInOutCubic"),
        (1.45, rising, "easeInOutSine"),
        (1.8, NEUTRAL, None),
    ])


# --- tunneling ---------------------------------------------------------------------------------

def dive_windup():
    """0.5 s: sink into a horse-stance squat (0.25), then the hands join in front at the chest and the
    chin tucks - about to dive."""
    squat = horse(sink=4.0, torso=(8, 0), head=(6, 0), right_arm=(-60, -30), left_arm=(-60, 30))
    ready = pose(right_leg=(-26, 20), left_leg=(-26, -20), spread=0.7, back=0.8, sink=3.4, torso=(20, 0),
                 head=(16, 0), right_arm=(-84, -14), left_arm=(-84, 14))
    return ef.clip("earth_armor_dive_windup", 0.5, [
        (0.0, NEUTRAL, "easeOutSine"),
        (0.25, squat, "easeInOutSine"),
        (0.5, ready, None),
    ])


def swim(arms, kick_r, kick_l, torso=58, sink=6.0, head=36):
    """A swimmer folded forward over the hips: arms (pitch, roll) as given, legs trailing behind."""
    return pose(right_leg=kick_r, left_leg=kick_l, spread=0.2, back=-0.5, sink=sink, torso=(torso, 0), head=(head, 0),
                right_arm=arms[0], left_arm=arms[1])


JOINED = ((-168, -4), (-168, 4))      # hands joined, stretched forward past the head
WIDE = ((-100, 80), (-100, -80))      # breaststroke: swept wide
PULLED = ((-24, 14), (-24, -14))      # pulled in to the hips


def tunneling():
    """1.6 s: rooted in a horse-stance stamp (0.0-0.25) -> fold into a dive, hands joined (0.25) -> deep, body sunk (0.45) -> stroke one:
    sweep wide (0.7), pull back (0.9) -> glide (1.05) -> stroke two (1.25 wide, 1.4 pulled) -> glide."""
    ready = pose(right_leg=(-26, 20), left_leg=(-26, -20), spread=0.7, back=0.8, sink=3.4, torso=(20, 0),
                 head=(16, 0), right_arm=(-84, -14), left_arm=(-84, 14))
    stamp = horse(sink=4.4, torso=(12, 0), head=(8, 0), right_arm=(-70, -22), left_arm=(-70, 22))
    return ef.clip("earth_armor_tunneling", 1.6, [
        (0.0, stamp, "easeOutCubic"),
        (0.25, swim(JOINED, (10, 4), (4, -4), torso=42, sink=3.0, head=24), "easeOutQuad"),
        (0.45, swim(JOINED, (20, 5), (14, -5), torso=62, sink=7.0, head=40), "easeInOutSine"),
        (0.7, swim(WIDE, (26, 8), (8, -8), torso=64, sink=7.5, head=42), "easeInQuad"),
        (0.9, swim(PULLED, (10, 6), (24, -6), torso=60, sink=7.0, head=38), "easeOutCubic"),
        (1.05, swim(JOINED, (22, 5), (16, -5), torso=62, sink=7.0, head=40), "easeInOutSine"),
        (1.25, swim(WIDE, (8, 8), (26, -8), torso=64, sink=7.5, head=42), "easeInQuad"),
        (1.4, swim(PULLED, (24, 6), (10, -6), torso=60, sink=7.0, head=38), "easeInOutSine"),
        (1.6, swim(JOINED, (20, 5), (14, -5), torso=62, sink=7.0, head=40), None),
    ])


def tunnel_swim():
    """1.2 s loop: the swimmer's glide, hands joined ahead, a slow alternating kick and a small stroke."""
    a = swim(JOINED, (24, 5), (12, -5), torso=62, sink=7.0, head=40)
    b = swim(((-150, 30), (-150, -30)), (14, 5), (24, -5), torso=64, sink=7.4, head=42)
    return ef.clip("earth_armor_tunnel_swim", 1.2, [
        (0.0, a, "easeInOutSine"),
        (0.6, b, "easeInOutSine"),
        (1.2, a, None),
    ], loop=True)


# --- meteor fall ----------------------------------------------------------------------------------

def meteor_fall():
    """1.1 s: from the crane's high wings both fists are clenched overhead (0.3, the body loaded and
    risen), held a beat, then hurled down as the body tucks head-first (0.75): the meteor pose."""
    over = pose(right_leg=(-30, 10), left_leg=(-14, -10), spread=0.4, back=0.4, sink=1.6, torso=(-10, 0), head=(-14, 0),
                right_arm=(-172, 8), left_arm=(-172, -8))
    return ef.clip("earth_armor_meteor_fall", 1.1, [
        (0.0, crane(), "easeInQuad"),
        (0.3, over, "easeInOutSine"),
        (0.45, over, "easeInExpo"),
        (0.75, dive_pose(0), "easeOutQuad"),
        (1.1, dive_pose(1), None),
    ])


def dive_pose(k):
    """Head down, both fists leading, the legs trailing together; k 0/1 trembles the fists a little."""
    return pose(right_leg=(26 + 4 * k, 5), left_leg=(22 - 4 * k, -5), spread=0.1, back=-0.4, sink=2.0, torso=(70, 0),
                head=(46, 0), right_arm=(-168 + 6 * k, -6), left_arm=(-168 - 6 * k, 6))


def meteor_dive():
    """0.8 s loop: the plummet - fists leading, legs trailing and trembling."""
    return ef.clip("earth_armor_meteor_dive", 0.8, [
        (0.0, dive_pose(0), "easeInOutSine"),
        (0.4, dive_pose(1), "easeInOutSine"),
        (0.8, dive_pose(0), None),
    ], loop=True)


def meteor_land():
    """2.0 s: the impact at 0.0 s - the full-depth horse stance, both fists driven down into the floor
    ahead of the feet (0.0, overshooting deeper at 0.1) -> held in the crater, trembling (0.4-1.0) ->
    the fists drawn up to the hips (1.4) -> rise."""
    def fists(sink, torso=32, head=22, pitch=-24, roll=12):
        return horse(sink=sink, torso=(torso, 0), head=(head, 0), right_arm=(pitch, roll), left_arm=(pitch, -roll),
                     right_arm_px=(0.4, 0.6, -1.4), left_arm_px=(-0.4, 0.6, -1.4))
    impact = fists(5.2)
    deeper = fists(6.4, torso=36, head=26)
    return ef.clip("earth_armor_meteor_land", 2.0, [
        (0.0, impact, "easeOutBack"),
        (0.1, deeper, "easeOutQuad"),
        (0.4, fists(5.6), "easeInOutSine"),
        (0.6, fists(5.9, head=24), "easeInOutSine"),
        (1.0, fists(5.5), "easeInOutCubic"),
        (1.4, horse(sink=3.4, torso=(12, 0), head=(6, 0), right_arm=(14, 8), left_arm=(14, -8)), "easeInOutSine"),
        (2.0, NEUTRAL, None),
    ])


def main():
    for data in (windup(), plating(), dive_windup(), tunneling(), tunnel_swim(), meteor_fall(), meteor_dive(),
                 meteor_land()):
        name = next(iter(data["animations"]))
        path = os.path.join(OUT, name + ".json")
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, indent=2)
            f.write("\n")
        print("wrote", os.path.relpath(path, ef.ROOT))


if __name__ == "__main__":
    main()
