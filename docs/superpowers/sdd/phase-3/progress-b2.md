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

## Group 2: Seismic Sense polish (829aa120, 8cfaa56c, merge a963c07c, 16578c15; merge origin/dev; fc6390cd)
Lane judgement of the OLD sheets: primary passable (silhouettes) but caster still (2-tick tap); truth-seeing only a
pink tint, caster still; cavity probe FAIL (only a blue sliver at the frame edge).
Changes: clips - primary 1.4 s stomp landing at 0.5 s; truth-seeing plants the bare foot at 0.4 s, holds 4 s palm
down; probe 1.8 s heavy stomp landing at 0.6 s, head tipped down. Wide bright depth-tested shock ring that starts
outside the caster's feet. Truth-seeing: pink lub-dub rings at the target's feet in time with the heart rate and a
ground ripple line caster->target. Probe: brighter cubes; showcase hollow moved to the caster's left, higher camera
for that take only. Merged lane-earth 827a1579 overlay (through walls, wider rings) and kept it; no duplicate toe-tap.
Ruling: gameplay stays immediate; the client hides the overlay until the stomp lands and the server dust/sound wait
via EarthScheduler - cost if wrong: the overlay shows 0.4-0.6 s after the key.
GameTests: seismic tests hold their plot and spawn after it settles (cause: plot chunks not entity-ticking); dust
stepping tests hold the plot, "leaves nothing behind" compares item counts to a baseline (fixes the coordinator's
dustSteppingRaisesAThinPillarToTheFoot failure); new stomp-timing GameTest; heartbeat unit test comparison fixed.
Earth Fists (fc6390cd): all six "nothing may drop" checks compare new items near the action line against a start
baseline; abandoned-hold test holds its plot (it failed once on the merged branch: earthFistsAbandonedHoldDropsTheRock).
Judgement (lane, read all three final sheets; 3 record rounds used):
- Primary: PASS. Knee lift t16-21, stomp ~+0.5 s with grit, wide amber ring sweeps out, two red hostiles and a green
  sheep read through the wall, blue cavity ahead. Caster small in the wide shot; ring pale at its far edge.
- Truth-seeing: PASS. Caster crouches with the foot planted, pink ground line to the target, pink lub-dub rings pulse
  at the target's feet, amber stomp ring at ~+1 s. Take ends at 2 s (3 s read not fully shown).
- Cavity probe: PASS. Heavy stomp, a big ring sweeps across the floor, a large blue hollow stays in frame beside the
  caster. The hollow is a flat blue slab with weak edges (no outline).
Verified on the merged branch (origin/dev 16876a36 + fc6390cd): unit 2491/0, GameTests 1512/1512. Flake seen in one
run: FireBreathingGameTests.aSmokeScreenKeepsMobsFromHoldingTheCasterEvenWhenTheyTryAgain ("must have forgotten the
caster as its last attacker"; fire lane), passed on the rerun with no code change.

## RESUME POINT (2026-12-01, after the second READY of lane-earth-b2)
lane-earth-b2 tip = the commit after this ledger. Both groups done; no WIP branches.
Open findings: Dust Cloud puffs separate (want one rolling body); storm ring rotation not readable in stills (longer
take / denser one-height ring / top-down camera); dust cloud stance moderate; seismic probe hollow lacks outline;
truth-seeing take shorter than the 3 s read; fire flake aSmokeScreenKeepsMobs... (report to the fire lane).
Next for a fresh earth-b2 session (if the coordinator wants one): storm swirl readability (one round), then the
remaining earth polish list in progress.md that lane-earth has not taken (Rock Gloves hands, Gauntlet findings).
