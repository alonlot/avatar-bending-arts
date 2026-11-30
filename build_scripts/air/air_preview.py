#!/usr/bin/env python3
"""Contact strips for the airbending clips (Plan 4B Task 8), reusing build_scripts/anim_preview/water_preview.py.

    python3 build_scripts/air/air_preview.py --out DIR [filter]    # one JPEG per air_*.json clip in DIR

Same honest box projection of the committed JSON as the water preview (sampled the way playerAnimator does;
NOT a game render), with three rows: front-left 3/4, right side, and a HIGH front view (the Bagua footwork and the
spins read best from above). The front face of each leg is darkened like the face, so toe-in / toe-out
(the leg's yaw) is visible. The strike frame is framed in yellow.
"""
import inspect
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
sys.path.insert(0, os.path.join(ROOT, "build_scripts", "anim_preview"))
sys.path.insert(0, HERE)
import water_preview as wp  # noqa: E402
import gen_air_clips as gen  # noqa: E402

# darken the legs' front faces too (toe direction), by re-defining draw_cell from its own source
_src = inspect.getsource(wp.draw_cell)
_src = _src.replace('if name == "head" and fi == HEAD_FRONT:',
                    'if name in ("head", "right_leg", "left_leg") and fi == HEAD_FRONT:')
exec(compile(_src, wp.__file__, "exec"), wp.__dict__)
wp.VIEWS = [("front-left 3/4", wp.camera(40, 12)), ("right side", wp.camera(-90, 6)),
            ("high front", wp.camera(15, 58))]


def main(argv):
    out = argv[argv.index("--out") + 1]
    argv = [a for i, a in enumerate(argv) if a != "--out" and (i == 0 or argv[i - 1] != "--out")]
    filt = argv[0] if argv else ""
    for name in gen.CLIPS:
        if filt not in name:
            continue
        clip = wp.Clip(name, os.path.join(wp.CLIP_DIR, name + ".json"))
        lo, hi, _ = wp.render(clip, gen.STRIKES.get(name), gen.CLIPS[name]["title"], os.path.join(out, name + ".jpg"))
        print("%-36s soles %+5.2f..%+5.2f px" % (name, lo, hi))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
