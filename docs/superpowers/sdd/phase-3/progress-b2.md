# lane-earth-b2 progress (second earth lane: Dust Cloud, Seismic Sense polish)

Branch lane-earth-b2 from origin/dev (ae0a939a). Earth Armor and metalbending belong to lane-earth.

## Group 1: Dust Cloud polish (191cbc91, 18ac6bc3, aa5040e0; merge origin/dev after)
Lane judgement of the OLD sheets (strict): primary FAIL (2-tick windup, stamps not visible, opaque 5-block brown
wall hid caster and husk for ~7 s); storm FAIL (brown blob, no swirl, take started with leftover cloud); stepping reads.
Changes: three visible stamps with ground-level foot bursts, cloud rises on the last stamp (tick 23) as a low
(~2.6 block) translucent body billowing outward; haze only within ~2.3 blocks of the caster and round creatures inside;
thins over its last 3 s (DustCloudLookMath + JUnit). Storm: 3-layer tangential grit band at radius 2.5 with streak
ribbons and an open eye. Stepping: dust puff at each foot plant. Stage reset: EarthScheduler.cancelAll() in
ShowcaseStage.earthStage (no leftover cloud). GameTests: all DustCloud tests clear the volume above the floor;
new dustCloudStampsBeforeItRises; dustCloudBlindsTheSightedOnly checks at tick 60 (blinding starts ~0.9 s later,
because the cloud now rises after the stamps).
Ruling: the cloud rises on the LAST stamp, not the first - cost if wrong: blinding starts 0.9 s later than before.
Judgement (lane, read the final sheets; 3 record rounds used, the round limit):
- Primary: PARTIAL PASS. Stamps and foot dust read at t24-33; caster and husk stay visible in most frames; the cloud
  is low and wide. Faults: it is a scatter of separate lumpy "cauliflower" puffs, not one rolling body; caster partly
  covered t76-85; the late thinning is not in the take (cloud outlives 172 ticks).
- Storm: WEAK. Caster visible in the eye, husk flashes red, clean stage. White curved streaks at waist height hint at
  rotation in some frames, but the band does not read as a rotating ring in stills; take only 2 s.
- Stepping: reads (climb on thin pillars, stand on air); foot puffs small but visible.
Open findings: dust cloud puffs too separate (want one rolling body); storm ring rotation not readable (try a longer
take, a denser continuous ring of grit at one height, or a top-down camera); stance moderate, not a deep horse stance.
Verified after merging origin/dev (ba3b41d1): unit 2460/0, GameTests 1473/1473, no flake in this run.
