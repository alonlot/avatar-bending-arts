"""Stick-figure preview of the lane's NPC clips (side and front orthographic views, vanilla model
pivots, rotation Z*Y*X, +Y down, -Z forward). Not a game render: it checks pose direction and
stance only. Usage: python3 build_scripts/npc/preview_npc_clips.py OUT.png"""
import json, math, os, sys
from PIL import Image, ImageDraw

DIR = 'src/main/resources/assets/avatarbending/player_animation'
PIVOT = {'head': (0, 0, 0), 'torso': (0, 0, 0), 'right_arm': (-5, 2, 0), 'left_arm': (5, 2, 0),
         'right_leg': (-1.9, 12, 0), 'left_leg': (1.9, 12, 0)}
LIMB = {'head': (0, -8, 0), 'torso': (0, 12, 0), 'right_arm': (0, 10, 0), 'left_arm': (0, 10, 0),
        'right_leg': (0, 12, 0), 'left_leg': (0, 12, 0)}


def interp(track, t):
    keys = sorted((float(k), v['vector']) for k, v in track.items())
    if t <= keys[0][0]: return keys[0][1]
    for (t0, v0), (t1, v1) in zip(keys, keys[1:]):
        if t0 <= t <= t1:
            f = (t - t0) / (t1 - t0) if t1 > t0 else 0
            return [a + (b - a) * f for a, b in zip(v0, v1)]
    return keys[-1][1]


def rot(v, r):
    x, y, z = v
    rx, ry, rz = (math.radians(a) for a in r)
    y, z = y * math.cos(rx) - z * math.sin(rx), y * math.sin(rx) + z * math.cos(rx)
    x, z = x * math.cos(ry) + z * math.sin(ry), -x * math.sin(ry) + z * math.cos(ry)
    x, y = x * math.cos(rz) - y * math.sin(rz), x * math.sin(rz) + y * math.cos(rz)
    return x, y, z


def pose(bones, t):
    body = interp(bones['body']['position'], t) if 'body' in bones and 'position' in bones['body'] else [0, 0, 0]
    segs = {}
    for b in PIVOT:
        r = interp(bones[b]['rotation'], t) if b in bones and 'rotation' in bones[b] else [0, 0, 0]
        p = PIVOT[b]
        e = rot(LIMB[b], r)
        segs[b] = ((p[0], p[1] - body[1], p[2]), (p[0] + e[0], p[1] + e[1] - body[1], p[2] + e[2]))
    return segs


def draw(d, segs, ox, oy, view):
    for b, (a, c) in segs.items():
        pa = (a[2], a[1]) if view == 'side' else (a[0], a[1])
        pc = (c[2], c[1]) if view == 'side' else (c[0], c[1])
        col = {'head': 'white', 'torso': 'gray'}.get(b, 'red' if 'right' in b else 'cyan')
        d.line([(ox + pa[0] * 5, oy + pa[1] * 5), (ox + pc[0] * 5, oy + pc[1] * 5)], fill=col, width=4)
    d.line([(ox - 60, oy + 24 * 5), (ox + 60, oy + 24 * 5)], fill='green', width=1)


def main(out):
    names = sorted(f[:-5] for f in os.listdir(DIR) if f.startswith('npc_'))
    W, H = 300, 220
    img = Image.new('RGB', (W * 3, H * len(names)), (30, 30, 36))
    d = ImageDraw.Draw(img)
    for i, n in enumerate(names):
        a = list(json.load(open(os.path.join(DIR, n + '.json')))['animations'].values())[0]
        t = a['animation_length'] * (0.5 if a.get('loop') else 0.35)
        segs = pose(a['bones'], t)
        d.text((5, i * H + 5), '%s t=%.2f' % (n, t), fill='white')
        draw(d, segs, 150, i * H + 60, 'side')
        draw(d, segs, 450, i * H + 60, 'front')
        d.text((110, i * H + 200), 'side (forward = left)', fill='gray')
        d.text((410, i * H + 200), 'front (red = right)', fill='gray')
    img.save(out)


if __name__ == '__main__':
    main(sys.argv[1])
