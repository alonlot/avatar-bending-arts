"""Generates every fire playerAnimator clip from families/*.py and checks the style bar.

    python3 build_scripts/fire_anim/build_fire_clips.py            # write all + check
    python3 build_scripts/fire_anim/build_fire_clips.py lightning  # one family
    python3 build_scripts/fire_anim/build_fire_clips.py --check    # check only, write nothing

A family module defines CHAINS: a list of dicts
    {"windup": Clip, "loop": Clip or None, "releases": [Clip, ...], "signature": bool,
     "followups": [Clip, ...]  # optional: clips played on a later event (written and style-checked, no seam check)
     "airborne_ok": {clip names allowed to leave the ground},
     "windup_loops": True  # only for a hold chain whose "windup" is a looping hold clip}
Loop flags are checked: the "loop" clip and a "windup_loops" hold must have loop=True; every other
windup, release and landing must have loop=False.
"""
import importlib
import json
import math
import os
import pkgutil
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import rig  # noqa: E402

QUAD = {"easeInQuad", "easeOutQuad", "easeInOutQuad", "linear", None}


def families():
    import families as pkg
    return sorted(m.name for m in pkgutil.iter_modules(pkg.__path__))


def load_family(name):
    return importlib.import_module("families." + name)


def channels(j):
    a = next(iter(j["animations"].values()))
    out = {}
    for bone, chans in a["bones"].items():
        for ch, keys in chans.items():
            out[(bone, ch)] = sorted(((float(t), k["vector"], k.get("easing")) for t, k in keys.items()),
                                     key=lambda x: x[0])
    return a, out


def check_clip(clip, problems, airborne_ok, signature, is_release):
    j = clip.to_json()
    a, ch = channels(j)
    n = clip.name
    L = a["animation_length"]
    if round(L * 20) != L * 20:
        problems.append("%s: length %s not whole ticks" % (n, L))
    for bone in rig.LIMBS + ("body",):
        if bone not in a["bones"]:
            problems.append("%s: bone %s not keyed" % (n, bone))
    for (bone, c), keys in ch.items():
        if abs(keys[0][0]) > 1e-9:
            problems.append("%s %s.%s: not keyed at t=0" % (n, bone, c))
        if abs(keys[-1][0] - L) > 1e-9:
            problems.append("%s %s.%s: last key %s != length %s" % (n, bone, c, keys[-1][0], L))
        if clip.loop and keys[0][1] != keys[-1][1]:
            problems.append("%s %s.%s: loop does not close" % (n, bone, c))
        if is_release and any(abs(v) > 1e-9 for v in keys[-1][1]):
            problems.append("%s %s.%s: release does not end neutral %s" % (n, bone, c, keys[-1][1]))
    # grounded: the lower sole on the ground at every key
    for t, p, _ in clip.keys:
        if p.body_y is not None:
            if n not in airborne_ok:
                problems.append("%s @%s: explicit body_y but clip not airborne_ok" % (n, t))
            continue
        low = min(rig.lift(p.rl), rig.lift(p.ll)) + clip.body_y(p)
        if abs(low) > 0.5:
            problems.append("%s @%s: lower sole %.2f px off ground" % (n, t, low))
    # style bar
    def moves(bone, idx=None):
        for (b, c), keys in ch.items():
            if b != bone or c != "rotation":
                continue
            for _, v, _ in keys:
                vals = v if idx is None else [v[idx]]
                if any(abs(x) > 1e-9 for x in vals):
                    return True
        return False
    if not moves("head"):
        problems.append("%s: head never moves" % n)
    if not (moves("right_leg") or moves("left_leg")):
        problems.append("%s: legs never move" % n)
    if not moves("torso", 1):
        problems.append("%s: no torso twist (yaw)" % n)
    eases = {e for keys in ch.values() for _, _, e in keys}
    if eases <= QUAD:
        problems.append("%s: only quad/linear easing %s" % (n, sorted(e for e in eases if e)))
    if signature and is_release and not (1.0 <= L <= 2.5):
        problems.append("%s: signature release length %s outside 1-2.5 s" % (n, L))


def first_last(clip):
    _, ch = channels(clip.to_json())
    return ({k: v[0][1] for k, v in ch.items()}, {k: v[-1][1] for k, v in ch.items()})


def check_loop_flags(chain, problems):
    w = chain["windup"]
    wants = bool(chain.get("windup_loops", False))
    if bool(w.loop) != wants:
        problems.append("%s: %s must have loop=%s" % (w.name, "hold windup" if wants else "windup", wants))
    lp = chain.get("loop")
    if lp is not None and not lp.loop:
        problems.append("%s: chain loop clip must have loop=True" % lp.name)
    for r in chain["releases"]:
        if r.loop:
            problems.append("%s: release/landing must not have loop=True" % r.name)


def check_family(mod, problems):
    for chain in mod.CHAINS:
        check_loop_flags(chain, problems)
        w = chain["windup"]
        airborne = set(chain.get("airborne_ok", ()))
        sig = chain.get("signature", False)
        check_clip(w, problems, airborne, False, False)
        _, wend = first_last(w)
        nexts = ([chain["loop"]] if chain.get("loop") else []) + list(chain["releases"])
        if chain.get("loop"):
            check_clip(chain["loop"], problems, airborne, False, False)
        for r in chain["releases"]:
            check_clip(r, problems, airborne, sig, True)
        for r in chain.get("followups", ()):  # played on a later event, not after the windup: no seam
            check_clip(r, problems, airborne, False, True)
        for nxt in nexts:
            start, _ = first_last(nxt)
            for key, v in wend.items():
                if key not in start:
                    problems.append("%s -> %s: %s.%s missing" % (w.name, nxt.name, *key))
                elif any(abs(a - b) > 1e-6 for a, b in zip(v, start[key])):
                    problems.append("%s -> %s: seam broken on %s.%s %s != %s" % (w.name, nxt.name, *key, v, start[key]))


def main(argv):
    check_only = "--check" in argv
    names = [a for a in argv if not a.startswith("--")] or families()
    problems = []
    for name in names:
        mod = load_family(name)
        check_family(mod, problems)
        if not check_only:
            seen = set()
            for chain in mod.CHAINS:
                for c in [chain["windup"], chain.get("loop")] + list(chain["releases"]) + list(chain.get("followups", ())):
                    if c is not None and c.name not in seen:
                        seen.add(c.name)
                        c.write()
            print("%s: wrote %d clips" % (name, len(seen)))
    for p in problems:
        print("PROBLEM", p)
    if problems:
        sys.exit(1)
    print("style check OK")


if __name__ == "__main__":
    main(sys.argv[1:])
