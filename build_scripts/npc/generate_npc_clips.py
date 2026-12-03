"""Lane-owned NPC clips (NPC/Avatar spec 1.4) in each nation's martial-arts style, written as
playerAnimator/geckolib JSON: npc_<nation>_guard (combat idle loop), npc_<nation>_hit (stagger),
npc_<nation>_bark (shout gesture). Sign conventions follow the fire clips: arm rotation x < 0 raises
the arm forward, leg z +/- spreads a horse stance, body position y < 0 sinks the stance.
Run from the repo root: python3 build_scripts/npc/generate_npc_clips.py"""
import json, math, os

OUT = os.path.join(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))),
                   'src/main/resources/assets/avatarbending/player_animation')


def kf(*frames, ease='easeInOutSine'):
    """frames: (time, [x, y, z]) ... -> keyframe dict with easing on every key but the last."""
    out = {}
    for i, (t, v) in enumerate(frames):
        k = {'vector': list(v)}
        if i < len(frames) - 1:
            k['easing'] = ease
        out['%g' % t] = k
    return out


def carry_arms(bones):
    """playerAnimator arms are root parts: a torso yaw does not move them. Like the fire clips, key
    each shoulder's position so the arms ride the turned chest: right (5(1-cos), 0, 5 sin),
    left the negation (fire_fists_windup: yaw 15 -> right (0.17, 0, 1.29))."""
    torso = bones.get('torso', {}).get('rotation')
    if not torso:
        return
    for arm, sign in (('right_arm', 1), ('left_arm', -1)):
        if arm not in bones or 'position' in bones[arm]:
            continue
        pos = {}
        for t, k in torso.items():
            yaw = math.radians(k['vector'][1])
            v = {'vector': [round(sign * 5 * (1 - math.cos(yaw)), 4), 0, round(sign * 5 * math.sin(yaw), 4)]}
            if 'easing' in k:
                v['easing'] = k['easing']
            pos[t] = v
        bones[arm]['position'] = pos


def clip(name, length, bones, loop=False):
    carry_arms(bones)
    data = {'format_version': '1.8.0', 'animations': {name: {
        'animation_length': length, 'loop': loop, 'bones': bones}}, 'geckolib_format_version': 2}
    with open(os.path.join(OUT, name + '.json'), 'w') as fh:
        json.dump(data, fh, indent=1)
        fh.write('\n')


def guard(name, stance, breathe, period):
    """stance: bone -> (rotation, position or None); breathe: bone -> rotation delta at mid-cycle."""
    bones = {}
    for bone, (rot, pos) in stance.items():
        d = breathe.get(bone, (0, 0, 0))
        mid = [r + dd for r, dd in zip(rot, d)]
        b = {'rotation': kf((0, rot), (period / 2, mid), (period, rot))}
        if pos is not None:
            sink = [pos[0], pos[1] - (0.25 if bone == 'body' else 0), pos[2]]
            b['position'] = kf((0, pos), (period / 2, sink), (period, pos))
        bones[bone] = b
    clip(name, period, bones, loop=True)


def main():
    # FIRE - Northern Shaolin: long bow stance, torso bladed, lead fist forward, rear fist chambered.
    guard('npc_fire_guard', {
        'left_leg': ((-26, 0, -4), None), 'right_leg': ((24, 0, 6), None),
        'torso': ((0, 28, 0), None), 'head': ((0, -24, 0), None),
        'left_arm': ((-78, 0, 6), None), 'right_arm': ((-28, 0, -18), None),
        'body': ((0, 0, 0), (0, -1.3, 0))}, {'left_arm': (-4, 0, 0), 'right_arm': (3, 0, 0)}, 1.6)
    # WATER - Tai Chi: soft knees, rounded arms low and forward, slow weight shift side to side.
    guard('npc_water_guard', {
        'left_leg': ((-8, 0, -12), None), 'right_leg': ((8, 0, 12), None),
        'torso': ((0, -12, 0), None), 'head': ((0, 10, 0), None),
        'left_arm': ((-48, 0, 22), None), 'right_arm': ((-38, 0, -18), None),
        'body': ((0, 0, 0), (0, -0.8, 0))},
        {'torso': (0, 24, 0), 'head': (0, -20, 0), 'left_arm': (8, 0, -10), 'right_arm': (-12, 0, 10)}, 3.0)
    # WATER windup - Tai Chi, 1.5 s: both arms sweep a large circle in front of the body (one up while the other
    # goes down), a weight shift and side step (the right leg steps out, the hip sinks, the torso turns with the
    # arms, the head follows the hands), ending in a two-palm push. Arm pitch keys mirror
    # NpcWaterWindupVisual.RIGHT_ARM / LEFT_ARM (the droplets that follow the hands).
    T = (0, 0.3, 0.6, 0.9, 1.2, 1.5)

    def track(vals, last_ease='easeOutCubic', ease='linear'):
        out = {}
        for i, (t, v) in enumerate(zip(T, vals)):
            out['%g' % t] = {'vector': list(v)}
            if i < len(T) - 1:
                out['%g' % t]['easing'] = last_ease if i == len(T) - 2 else ease
        return out
    clip('npc_water_windup', 1.5, {
        'right_arm': {'rotation': track([(a, 0, -14) for a in (-10, -95, -175, -255, -330, -450)])},
        'left_arm': {'rotation': track([(a, 0, 14) for a in (-190, -270, -350, -420, -450, -450)])},
        'torso': {'rotation': track([(0, -34, 0), (0, -8, 0), (4, 22, 0), (6, 36, 0), (2, 14, 0), (0, 0, 0)], ease='easeInOutSine')},
        'head': {'rotation': track([(6, -30, 0), (-4, -14, 0), (-22, 14, 0), (-8, 34, 0), (4, 14, 0), (0, 0, 0)], ease='easeInOutSine')},
        'right_leg': {'rotation': track([(0, 0, 12), (-10, 0, 26), (-20, 0, 38), (-22, 0, 40), (-26, 0, 30), (-30, 0, 16)], ease='easeInOutSine')},
        'left_leg': {'rotation': track([(0, 0, -10), (4, 0, -14), (10, 0, -18), (14, 0, -20), (18, 0, -16), (22, 0, -10)], ease='easeInOutSine')},
        'body': {'position': track([(0, -0.6, 0), (0, -0.9, 0), (0, -1.4, 0), (0, -1.6, 0), (0, -1.4, 0), (0, -1.1, 0.3)], ease='easeInOutSine')}})
    # WATER pull-back - the hands draw back to the chest after the strike (the pull of the push-pull).
    clip('npc_water_pullback', 0.6, {
        'right_arm': {'rotation': kf((0, (-90, 0, -14)), (0.6, (-50, 0, -22)))},
        'left_arm': {'rotation': kf((0, (-90, 0, 14)), (0.6, (-50, 0, 22)))},
        'torso': {'rotation': kf((0, (0, 0, 0)), (0.6, (0, -10, 0)))},
        'head': {'rotation': kf((0, (0, 0, 0)), (0.6, (4, -8, 0)))},
        'body': {'position': kf((0, (0, -1.1, 0.3)), (0.6, (0, -0.8, 0)))}})
    # EARTH - Hung Gar: wide low horse stance, tiger claws at chest, rooted and nearly still.
    guard('npc_earth_guard', {
        'left_leg': ((0, 0, -34), None), 'right_leg': ((0, 0, 34), None),
        'torso': ((6, 0, 0), None), 'head': ((-6, 0, 0), None),
        'left_arm': ((-62, 0, 28), None), 'right_arm': ((-30, 0, -26), None),
        'body': ((0, 0, 0), (0, -2.2, 0))}, {'left_arm': (-3, 0, 0), 'right_arm': (-3, 0, 0)}, 2.4)
    # AIR - Baguazhang: circle-walking step, torso turned to the centre, lead palm out, rear palm guarding.
    bones = {
        'left_leg': {'rotation': kf((0, (-16, 0, 0)), (0.5, (14, 0, 0)), (1.0, (-16, 0, 0)))},
        'right_leg': {'rotation': kf((0, (14, 0, 0)), (0.5, (-16, 0, 0)), (1.0, (14, 0, 0)))},
        'torso': {'rotation': kf((0, (0, 34, 0)), (0.5, (0, 30, 0)), (1.0, (0, 34, 0)))},
        'head': {'rotation': kf((0, (0, 10, 0)), (1.0, (0, 10, 0)))},
        'left_arm': {'rotation': kf((0, (-74, 0, 26)), (0.5, (-70, 0, 30)), (1.0, (-74, 0, 26)))},
        'right_arm': {'rotation': kf((0, (-52, 0, -24)), (0.5, (-56, 0, -20)), (1.0, (-52, 0, -24)))},
        'body': {'position': kf((0, (0, -0.6, 0)), (0.25, (0, -0.4, 0)), (0.5, (0, -0.6, 0)),
                                (0.75, (0, -0.4, 0)), (1.0, (0, -0.6, 0)))}}
    clip('npc_air_guard', 1.0, bones, loop=True)

    # HIT - a sharp recoil then recovery; each style recovers into its own root.
    for nation, root_sink in (('fire', -1.3), ('water', -0.8), ('earth', -2.2), ('air', -0.6)):
        heavy = nation == 'earth'
        bones = {
            'torso': {'rotation': kf((0, (0, 0, 0)), (0.08, (-16 if not heavy else -8, 0, 4)), (0.5, (0, 0, 0)), ease='easeOutCubic')},
            'head': {'rotation': kf((0, (0, 0, 0)), (0.08, (-22, 8, 0)), (0.5, (0, 0, 0)), ease='easeOutCubic')},
            'left_arm': {'rotation': kf((0, (-30, 0, 0)), (0.1, (-10, 0, -38)), (0.5, (-40, 0, 6)), ease='easeOutCubic')},
            'right_arm': {'rotation': kf((0, (-30, 0, 0)), (0.1, (-6, 0, 40)), (0.5, (-40, 0, -6)), ease='easeOutCubic')},
            'right_leg': {'rotation': kf((0, (0, 0, 0)), (0.1, (14, 0, 6)), (0.5, (0, 0, 0)), ease='easeOutCubic')},
            'body': {'position': kf((0, (0, root_sink, 0)), (0.1, (0, root_sink + 0.6, 1.0 if not heavy else 0.4)),
                                    (0.5, (0, root_sink, 0)), ease='easeOutCubic')}}
        clip('npc_%s_hit' % nation, 0.5, bones)

    # BARK - shout gestures.
    clip('npc_fire_bark', 0.9, {  # a fist driven straight up, chin raised
        'right_arm': {'rotation': kf((0, (-30, 0, -10)), (0.2, (20, 0, -10)), (0.35, (-170, 0, -8)), (0.9, (-40, 0, -10)), ease='easeOutQuart')},
        'head': {'rotation': kf((0, (0, 0, 0)), (0.35, (-25, 0, 0)), (0.9, (0, 0, 0)))},
        'torso': {'rotation': kf((0, (0, 20, 0)), (0.35, (-6, 0, 0)), (0.9, (0, 20, 0)))},
        'body': {'position': kf((0, (0, -1.3, 0)), (0.2, (0, -1.8, 0)), (0.35, (0, -0.6, 0)), (0.9, (0, -1.3, 0)))}})
    clip('npc_water_bark', 1.2, {  # arms open in a wide circle and settle
        'left_arm': {'rotation': kf((0, (-48, 0, 22)), (0.6, (-100, 0, 70)), (1.2, (-48, 0, 22)))},
        'right_arm': {'rotation': kf((0, (-38, 0, -18)), (0.6, (-100, 0, -70)), (1.2, (-38, 0, -18)))},
        'head': {'rotation': kf((0, (0, 0, 0)), (0.6, (-12, 0, 0)), (1.2, (0, 0, 0)))}})
    clip('npc_earth_bark', 1.0, {  # knee raised, heavy stomp, both fists down
        'right_leg': {'rotation': kf((0, (0, 0, 20)), (0.35, (-70, 0, 20)), (0.5, (0, 0, 34)), (1.0, (0, 0, 34)), ease='easeInQuad')},
        'left_arm': {'rotation': kf((0, (-62, 0, 28)), (0.5, (10, 0, 20)), (1.0, (-62, 0, 28)))},
        'right_arm': {'rotation': kf((0, (-30, 0, -26)), (0.5, (10, 0, -20)), (1.0, (-30, 0, -26)))},
        'body': {'position': kf((0, (0, -2.2, 0)), (0.35, (0, -1.0, 0)), (0.5, (0, -2.8, 0)), (1.0, (0, -2.2, 0)), ease='easeInQuad')}})
    clip('npc_air_bark', 1.0, {  # a spinning palm sweep that ends facing a new way
        'torso': {'rotation': kf((0, (0, 34, 0)), (0.5, (0, -40, 0)), (1.0, (0, 34, 0)))},
        'left_arm': {'rotation': kf((0, (-74, 0, 26)), (0.5, (-90, 0, 80)), (1.0, (-74, 0, 26)))},
        'right_arm': {'rotation': kf((0, (-52, 0, -24)), (0.5, (-90, 0, -80)), (1.0, (-52, 0, -24)))},
        'head': {'rotation': kf((0, (0, 10, 0)), (0.5, (0, -20, 0)), (1.0, (0, 10, 0)))}})
    # TEACH - the master presents the technique to the student before demonstrating it.
    clip('npc_fire_teach', 1.3, {  # fist-in-palm salute, then an open palm offered forward, then a sharp chamber
        'right_arm': {'rotation': kf((0, (0, 0, 0)), (0.3, (-80, 0, 30)), (0.7, (-80, 0, 30)), (1.0, (-85, 0, -5)), (1.3, (-30, 0, -10)))},
        'left_arm': {'rotation': kf((0, (0, 0, 0)), (0.3, (-80, 0, -30)), (0.7, (-80, 0, -30)), (1.3, (-20, 0, 5)))},
        'head': {'rotation': kf((0, (0, 0, 0)), (0.3, (15, 0, 0)), (0.7, (15, 0, 0)), (1.0, (0, 0, 0)))},
        'torso': {'rotation': kf((0, (0, 0, 0)), (0.3, (12, 0, 0)), (0.7, (12, 0, 0)), (1.0, (0, 15, 0)), (1.3, (0, 0, 0)))}})
    clip('npc_water_teach', 1.6, {  # both palms rise slowly in front, turn over, and sink: push and pull
        'left_arm': {'rotation': kf((0, (-10, 0, 10)), (0.6, (-80, 0, 15)), (1.0, (-80, 0, 15)), (1.6, (-30, 0, 10)))},
        'right_arm': {'rotation': kf((0, (-10, 0, -10)), (0.6, (-80, 0, -15)), (1.0, (-80, 0, -15)), (1.6, (-30, 0, -10)))},
        'body': {'position': kf((0, (0, -0.4, 0)), (0.6, (0, 0, 0)), (1.6, (0, -0.8, 0)))}})
    clip('npc_earth_teach', 1.3, {  # a planted stomp, then one open palm pressed down toward the ground
        'right_leg': {'rotation': kf((0, (0, 0, 20)), (0.25, (-45, 0, 20)), (0.4, (0, 0, 32)), (1.3, (0, 0, 32)), ease='easeInQuad')},
        'right_arm': {'rotation': kf((0, (-20, 0, -10)), (0.4, (-20, 0, -10)), (0.8, (-70, 0, -5)), (1.3, (-40, 0, -10)))},
        'body': {'position': kf((0, (0, -1.0, 0)), (0.4, (0, -2.2, 0)), (1.3, (0, -2.0, 0)), ease='easeInQuad')}})
    clip('npc_air_teach', 1.4, {  # a bow with palms together, then the hands open outward like a gust
        'left_arm': {'rotation': kf((0, (0, 0, 0)), (0.4, (-70, 0, -35)), (0.8, (-70, 0, -35)), (1.4, (-60, 0, 70)))},
        'right_arm': {'rotation': kf((0, (0, 0, 0)), (0.4, (-70, 0, 35)), (0.8, (-70, 0, 35)), (1.4, (-60, 0, -70)))},
        'head': {'rotation': kf((0, (0, 0, 0)), (0.4, (20, 0, 0)), (0.8, (20, 0, 0)), (1.4, (-5, 0, 0)))},
        'torso': {'rotation': kf((0, (0, 0, 0)), (0.4, (15, 0, 0)), (0.8, (15, 0, 0)), (1.4, (0, 0, 0)))}})
    # WATER healer, hands laid on a kneeling ally's back: both arms reach forward and down, head bowed, slow breathing loop
    clip('npc_water_heal_hands', 2.0, {
        'left_arm': {'rotation': kf((0, (-48, 0, -6)), (1.0, (-52, 0, -6)), (2.0, (-48, 0, -6)))},
        'right_arm': {'rotation': kf((0, (-48, 0, 6)), (1.0, (-52, 0, 6)), (2.0, (-48, 0, 6)))},
        'head': {'rotation': kf((0, (20, 0, 0)), (1.0, (24, 0, 0)), (2.0, (20, 0, 0)))}}, loop=True)
    print('wrote 19 clips')


if __name__ == '__main__':
    main()
