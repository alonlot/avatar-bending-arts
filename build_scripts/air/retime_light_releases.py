#!/usr/bin/env python3
"""Fight feel 2.4 (air): retimes the light attack release clips to under 1.0 s with an earlier strike.

Each key time is mapped piecewise-linearly (before the strike and after it scale separately, so the strike pose stays a
keyframe), rounded to whole ticks (0.05 s); colliding keys are dropped. Run from the repo root. Idempotent only on the
original clips: it reads the OLD lengths from OLD below and skips a clip already at its new length.
"""
import json, os

DIR = "src/main/resources/assets/avatarbending/player_animation"
# clip: (old length, old strike, new length, new strike)
PLAN = {
    "air_blast_release": (1.0, 0.3, 0.9, 0.15),
    "air_blast_kick_release": (1.2, 0.35, 0.9, 0.2),
    "air_ball_release": (1.3, 0.45, 0.95, 0.3),
    "air_swipe_release": (1.4, 0.4, 0.95, 0.2),
    "air_swipe_redirect_release": (1.4, 0.55, 0.8, 0.15),
    "air_pull_release": (1.3, 0.35, 0.95, 0.25),
    "air_pull_augment_release": (1.0, 0.3, 0.9, 0.25),
    "air_shield_stance_release": (1.2, 0.45, 0.8, 0.15),
    "air_acu_release": (1.0, 0.2, 0.9, 0.15),
    "air_acu_catch_release": (1.2, 0.2, 0.8, 0.15),
    "air_blades_release": (1.0, 0.15, 0.8, 0.15),
    "air_blades_staff_release": (1.3, 0.4, 0.95, 0.3),
}
TICK = 0.05

def tick(t):
    return round(t / TICK)

def retime(clip, ol, os_, nl, ns):
    path = os.path.join(DIR, clip + ".json")
    d = json.load(open(path))
    anim = d["animations"][clip]
    if abs(anim["animation_length"] - nl) < 1e-9:
        return False
    def new_t(t):
        t = float(t)
        if t <= os_:
            f = t * ns / os_ if os_ > 0 else 0
        else:
            f = ns + (t - os_) * (nl - ns) / (ol - os_)
        return min(tick(f), tick(nl))
    for bone in anim["bones"].values():
        for ch, keys in bone.items():
            items = sorted(((float(k), v) for k, v in keys.items()))
            out, last = {}, -1
            for i, (t, v) in enumerate(items):
                n = new_t(t)
                if i == len(items) - 1:
                    n = tick(nl)
                    # the end key wins a collision
                    for k in [k for k in out if k >= n]:
                        del out[k]
                elif n <= last:
                    continue
                out[n] = v
                last = n
            bone[ch] = {repr(round(n * TICK, 2)): v for n, v in sorted(out.items())}
    anim["animation_length"] = nl
    json.dump(d, open(path, "w"), indent=1)
    open(path, "a").write("\n")
    return True

if __name__ == "__main__":
    for clip, (ol, os_, nl, ns) in PLAN.items():
        print(clip, "retimed" if retime(clip, ol, os_, nl, ns) else "already done")
