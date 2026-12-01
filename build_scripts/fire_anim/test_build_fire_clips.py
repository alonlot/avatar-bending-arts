"""Self-test for the loop-flag check: python3 build_scripts/fire_anim/test_build_fire_clips.py"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_fire_clips as b  # noqa: E402
from families import fire_whip as fw  # noqa: E402
from families import jet_propulsion as jp  # noqa: E402


def flags(chain):
    out = []
    b.check_loop_flags(chain, out)
    return out


class Fake:
    def __init__(self, clip, loop):
        self.name, self.loop = clip.name, loop


assert flags(fw.CHAINS[0]) == [], "real fire_whip chain must pass"
for ch in jp.CHAINS:
    assert flags(ch) == [], "real jet chain must pass"

bad = dict(fw.CHAINS[0], loop=Fake(fw.LOOP, False))
assert flags(bad) == ["fire_whip_charge_loop: chain loop clip must have loop=True"], flags(bad)

bad = dict(fw.CHAINS[0], releases=[Fake(fw.RELEASE, True)])
assert any("release/landing must not have loop=True" in p for p in flags(bad)), flags(bad)

bad = dict(fw.CHAINS[0], windup=Fake(fw.WINDUP, True))
assert any("windup must have loop=False" in p for p in flags(bad)), flags(bad)

bad = dict(jp.CHAINS[1], windup=Fake(jp.FLIGHT_HOLD, False))
assert any("hold windup must have loop=True" in p for p in flags(bad)), flags(bad)
print("test_build_fire_clips OK")
