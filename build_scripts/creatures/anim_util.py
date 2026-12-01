"""Small keyframe helpers shared by the species scripts (creatures lane)."""

import math


def kf(t, v, i="catmullrom"):
    return (round(t, 4), tuple(round(x, 3) for x in v), i)


def loop_channel(length, n, fn, interp="catmullrom"):
    """n evenly spaced keyframes of fn(phase in [0, 1)) closing the loop at t = length."""
    return [kf(length * k / n, fn((k / n) % 1.0), interp) for k in range(n + 1)]


def const(length, v):
    return [kf(0, v), kf(length, v)]


def sin(ph, offset=0.0, cycles=1.0):
    return math.sin(2 * math.pi * (ph * cycles + offset))


def cos(ph, offset=0.0, cycles=1.0):
    return math.cos(2 * math.pi * (ph * cycles + offset))


def slab_body(model, bone, cy, hh, hw, hl, slabs, tag="fur", k=2.6):
    """Adds a rounded body to `bone` as `slabs` stacked boxes following a superellipse
    (y centre cy, half height hh, half width hw, half length hl; bone-space units)."""
    boxes = []
    for i in range(slabs):
        y0 = cy - hh + i * (2 * hh / slabs)
        h = 2 * hh / slabs
        t = (y0 + h / 2 - cy) / hh
        f = (1 - abs(t) ** k) ** (1 / k)
        w = max(2, round(2 * hw * f))
        d = max(2, round(2 * hl * f))
        boxes.append(model.box(bone, (-w / 2, y0, -d / 2), (w, h, d), tag=tag))
    return boxes


def is_lower_ledge(box, top_y):
    """True for a slab whose top face is a ledge (not the topmost slab)."""
    return box.origin[1] > top_y + 0.1
