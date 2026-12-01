"""Drift guard: the Python mirror, the committed JSON clips and the Java source must agree.

    python build_scripts/anim_preview/drift_check.py     (exit 0 = agree, exit 1 = DRIFT)

Three independent comparisons (master spec 11 names drift as the mirror pattern's known risk):
  1. JSON clips (sampled with playerAnimator's sign/ease/tick rules) vs the Python mirror of
     FireFistsAnimation, over a dense grid (every quarter tick, 1/80 s) of every clip, all 14 Pose
     components, plus "unlisted components are zero" and the strike-beat keyframe.
  2. The Python mirror's scalar constants vs the numbers literally written in FireFistsAnimation.java and
     FistAnchor.java (regex over the source text; a constant that cannot be found is itself a failure).
  3. The mirror's FistAnchor vs the skeleton's own matrix chain is checked in render_pose_strip.py.
Keyframe tables themselves are Java <-> JSON checked by FireFistsClipDriftTest (JUnit); together the
three links close the loop Java -> JSON -> Python.
"""
import math
import os
import re
import sys

import fire_fists_pose as mirror
import json_clips

TOL = 1e-3          # degrees / px: the clip generator (fire_anim/rig.py) rounds JSON values to 3 decimals
GRID_PER_SECOND = 80

JAVA_DIR = os.path.join(json_clips.ROOT, "src", "main", "java", "com", "avatarbending")
JAVA_CONSTANTS = {
    os.path.join(JAVA_DIR, "ability", "fire", "FireFistsAnimation.java"): (
        "WINDUP_SECONDS", "RELEASE_SECONDS", "CHARGE_LOOP_SECONDS", "CHARGED_RELEASE_SECONDS", "STRIKE_SECONDS", "CHARGED_STRIKE_SECONDS", "SHOULDER_RADIUS_PX",
        "LEG_PX", "CHAMBER_PITCH", "CHAMBER_ROLL", "OFF_HAND_PULL_PITCH", "HORSE_ROLL_DEG", "BOW_REAR_PITCH_DEG",
        "HORSE_BREATH_ROLL_DEG", "BOW_LEAD_PITCH_DEG", "BOW_ROLL_DEG", "WOUND_YAW"),
    os.path.join(JAVA_DIR, "primitive", "FistAnchor.java"): (
        "RIGHT_ARM_PIVOT_X_PX", "RIGHT_ARM_PIVOT_Y_PX", "RIGHT_ARM_PIVOT_Z_PX", "FIST_DOWN_ARM_PX",
        "MODEL_SCALE", "MODEL_ROOT_HEIGHT_BLOCKS", "PX_PER_BLOCK"),
}


def check_java_constants():
    failures = []
    for path, names in JAVA_CONSTANTS.items():
        try:
            with open(path, "r", encoding="utf-8") as f:
                src = f.read()
        except OSError as e:
            failures.append("cannot read Java source %s: %s" % (path, e))
            continue
        for name in names:
            m = re.search(r"static\s+final\s+float\s+%s\s*=\s*(-?[0-9]*\.?[0-9]+)f\s*;" % name, src)
            if not m:
                failures.append("%s: constant %s not found as 'static final float %s = <number>f;'"
                                % (os.path.basename(path), name, name))
                continue
            java_v, py_v = float(m.group(1)), getattr(mirror, name)
            if abs(java_v - py_v) > 1e-9:
                failures.append("%s.%s = %s in Java but %s in fire_fists_pose.py"
                                % (os.path.basename(path), name, java_v, py_v))
    return failures


def check_clips(clips):
    """Dense-grid JSON vs mirror comparison. Returns (failures, sample_count, max_abs_diff)."""
    failures = []
    samples = 0
    worst = 0.0
    for name in mirror.CLIP_NAMES:
        clip = clips[name]
        want_len = mirror.CLIP_SECONDS[name]
        if abs(clip.length_s - want_len) > 1e-9:
            failures.append("%s: JSON animation_length %s != mirror %s" % (name, clip.length_s, want_len))
        want_loop = name == "fire_fists_charge_loop"
        if clip.loop != want_loop:
            failures.append("%s: JSON loop=%s but the mirror expects %s" % (name, clip.loop, want_loop))
        steps = int(round(want_len * GRID_PER_SECOND))
        reported = set()
        for i in range(steps + 1):
            t = i / GRID_PER_SECOND
            states = clip.state_at(t)
            got = json_clips.to_pose(states)
            want = mirror.charge_loop_pose_at(t) if want_loop else mirror.pose_at(name, t)
            if want_loop and i == steps:           # t == 1.0 wraps to 0.0 in the Java API; same pose
                want = mirror.pose_at(name, 0.0)
            samples += 1
            for field, g, w in zip(mirror.Pose._fields, got, want):
                d = abs(g - w)
                worst = max(worst, d)
                if d > TOL and field not in reported:
                    reported.add(field)
                    failures.append("%s t=%.4f s: %s JSON=%.6f mirror=%.6f (|d|=%.6f)" % (name, t, field, g, w, d))
            for what, v in json_clips.unlisted_components(states).items():
                if abs(v) > TOL and ("unlisted " + what) not in reported:
                    reported.add("unlisted " + what)
                    failures.append("%s t=%.4f s: %s = %.6f but the Java docs say it is keyed 0" % (name, t, what, v))
    rel = clips["fire_fists_release"].state_at(mirror.STRIKE_SECONDS)
    pitch, roll = rel["right_arm"].rot[0], rel["right_arm"].rot[2]
    if abs(pitch + 90.0) > TOL or abs(roll - 90.0) > TOL:
        failures.append("STRIKE_SECONDS=%s is not the full-extension keyframe in the release JSON "
                        "(pitch %.3f, roll %.3f; expected -90, 90)" % (mirror.STRIKE_SECONDS, pitch, roll))
    return failures, samples, worst


def run(directory=json_clips.CLIP_DIR):
    """(ok, summary_line, failures)."""
    failures = []
    try:
        clips = json_clips.load_all(directory)
    except (json_clips.ClipError, OSError, ValueError, KeyError) as e:
        return False, "clip load failed", ["cannot load/parse clips: %s" % e]
    failures += check_java_constants()
    clip_failures, samples, worst = check_clips(clips)
    failures += clip_failures
    if failures:
        return False, "DRIFT (%d problem%s)" % (len(failures), "" if len(failures) == 1 else "s"), failures
    return True, "PASS: %d grid samples x 14 components, max |d| = %.2e; %d Java constants match" % (
        samples, worst, sum(len(v) for v in JAVA_CONSTANTS.values())), []


def main():
    ok, summary, failures = run()
    if not ok:
        bar = "!" * 78
        print(bar, file=sys.stderr)
        print("ANIMATION DRIFT: the Python mirror, the JSON clips and the Java source disagree.", file=sys.stderr)
        for f in failures:
            print("  - " + f, file=sys.stderr)
        print("Reconcile fire_fists_pose.py <-> player_animation/*.json <-> FireFistsAnimation.java/"
              "FistAnchor.java, then re-run. No image was written.", file=sys.stderr)
        print(bar, file=sys.stderr)
        return 1
    print("drift check " + summary)
    return 0


if __name__ == "__main__":
    sys.exit(main())
