"""Insert/replace en_us.json keys inside the water block (after the anchor key) without touching
other keys (LANE_RULES: merge-friendly). Usage: python lang_put.py key=value [...]"""
import json, os, sys
from collections import OrderedDict
P = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources",
                 "assets", "avatarbending", "lang", "en_us.json")
ANCHOR = "itemGroup.avatarbending.water_tribes"
def put(pairs):
    d = json.load(open(P, encoding="utf-8"), object_pairs_hook=OrderedDict)
    new = OrderedDict()
    for k, v in d.items():
        if k in pairs: continue
        new[k] = v
        if k == ANCHOR:
            # keep gear keys contiguous right after the anchor, existing gear keys first
            pass
    out = OrderedDict()
    for k, v in new.items():
        out[k] = v
        if k == ANCHOR:
            for pk, pv in pairs.items(): out[pk] = pv
    with open(P, "w", encoding="utf-8", newline="\n") as fh:
        json.dump(out, fh, indent=2, ensure_ascii=False); fh.write("\n")
if __name__ == "__main__":
    put(OrderedDict(a.split("=", 1) for a in sys.argv[1:]))
