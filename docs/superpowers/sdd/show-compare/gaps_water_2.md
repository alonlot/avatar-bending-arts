# Waterbending, round 2: new footage vs mod gap list

Scope: the water rows of `catalogue_new.md` marked NEW or BETTER REF (W01-W06, W10, W11, W14, W15, W18, W19,
W23, W24), plus V01 (Avatar State water spout) and V02 (Ocean Spirit tendril). Show parts p1_1, p3_2, p4_2,
p9_2, p11_2 and p13_1 (640x360, 23.976 fps). Compared against the mod's committed contact sheets. No in-game
recording was made for this report. Test: "would a viewer of the show recognise this move in our frame?"

Evidence paths below are relative to `docs/superpowers/evidence/`. Time codes are `part m:ss.ss` in the
uploaded part files (absolute file time). Hex colours are dominant colours sampled from the show frames
(5-colour quantise of the effect area), not exact production values; night and sunset scenes shift them.
Sizes in blocks assume a person is about 1.8 blocks tall. Show sheets: `cmp2/water/s_*.jpg`; side-by-sides:
`cmp2/water/NN_*.jpg` (all in the scratchpad `ref/` folder, never in the repo).

Round-1 items (gaps_water.md) are not repeated. Where the new footage changes a round-1 target, the item says
"UPDATES round-1 item <n>". A fix lane is already working on round-1 items on `lane-show-water`; I could not
see that branch locally, so everything below is judged against the committed sheets on this checkout.

## What the catalogue moments turned out to be

- p3_2 6:07-6:14 (W01): Pakku's ring is a thick torus spinning round KATARA (the target), not round Pakku.
- p3_2 7:00-7:07 (W02): Pakku first raises a big wave behind himself (7:00); Katara's two-palm push (7:02) sends low foaming waves up the ice stairs. Usable.
- p3_2 10:20-10:27 (W04): one tall spire bursts through a catapult ship (10:21), then a field of spikes locks a warship (10:26.5). Usable.
- p4_2 0:47-0:54 (W05) and 1:27-1:36 (W06): Spirit Oasis, night. Ice spikes race to Zuko and wall him in; then a wave carries him and freezes him to the cliff with only face and hands out. Usable. This is the scene the mod's ice_prison spec quotes ("Katara's dome on Zuko at the Spirit Oasis").
- p4_2 4:18-4:33 (V02): the Ocean Spirit's body is a dark blue water mass with glowing cyan blotches that wraps Zhao and pulls him under. Usable.
- p9_2 1:40-2:00 (W10, W11): crystal catacombs, green-cyan light. Twin whips, a long jet, then octopus tendrils. Usable.
- p9_2 4:25-4:37 (W14) and 4:57-5:02 (W15): torus, ride on a mound, radial crash; then the spout off the waterfall with Aang. Usable.
- p11_2 3:36-3:52 (W18): I only see submarines surging with white wake jets and a splash on the wall. The "four benders thrusting water lances" were not in my frames, so W18 is judged as wake propulsion only.
- p11_2 5:35-5:39 (W19): two swamp benders, two whips each, wrap and flip a tank. Usable.
- p11_2 7:29-7:31 (W11 second ref): water wrapped round Katara's forearms as white streamers at night. Usable as "tendrils rooted at the arms".
- p13_1 2:14-2:19 (W23): Pakku's waterfall-like curtain crashing on soldiers, sunset-lit. Usable.
- p13_1 5:05-5:27 (W24): grate jets, joint freeze of Katara and Azula, breath thaw, chain to the grate. Usable.
- p1_1 4:26-4:48 (V01): Avatar State underwater vortex, thin spout, giant spiral column, wave ride onto the ship, deck water tornado. Usable.

## Not compared

Bending catalogue rows marked DUP (W07-W09, W12, W13, W16, W17, W20-W22) are covered by round 1. The p4_2
spirit-oasis koi themselves (Tui and La as fish) were not in the clips; only La's water body (V02) is used.

---

## 01 Pakku's snare ring round the opponent (W01)

- Show: p3_2 6:07.30-6:14.00.
  - Windup (6:07.3): Pakku in a low wide stance, lead arm sweeping forward, a big water arc behind him.
  - Body motion (6:10.0-6:11.6): both hands circle round each other in front of the chest, weight shifting side to side, like winding a reel.
  - Effect (6:08.3-6:13.4): a thick torus of water spins round KATARA, who stands inside it. It is tilted about 30-60 degrees off the ground and rolls like a gyroscope. Diameter about 3-5x her height (5-9 blocks), tube about 0.4-0.5 block. Opaque and glossy: shade #5481b9, body #abcbe8 to #c3def1, highlight #d5ebf6.
  - Close (6:14): it tightens on her and knocks her down. About 5-6 s in total.
- Ours: water_rings (primary tap/full) and water_rings_razor (modifier tap). Rings orbit the CASTER only. Sheets `water/final/water_rings_modifier_tap.jpg`, `water/final/water_rings_primary_tap.jpg`. Side-by-side: `cmp2/water/01_W01_water_rings.jpg`.
- Verdict: MISSING
- Gaps:
  - There is no way to put a ring round someone else. Our rings sit round the caster at radius about 1.2 and are flat (horizontal).
  - Our ring tube is a thin ribbon. The show torus is about 0.45 block thick and clearly round in section.
  - There is no tilt or gyroscope roll.
- Suggested fix: make it a variant of water_rings, because it is the same ring construct, only centred on the target. On a hold of L aimed at a creature within 12 blocks (`WaterRings`, the hold path), spawn the ward centred on the target instead of the caster: radius 2.5-3, tube 0.45 (draw it as a tube like `WaterBodyRenderer.column`'s coil, not a ribbon), tilted 40 degrees and precessing once per 1.2 s. On release, contract to radius 0.6 over 0.4 s, apply slowness IV for 2 s and knockback. Reuse `water_rings_release.json` arm circles with the hands circling each other at chest height.
- Priority: M (Pakku vs Katara is a well-known duel; the move is distinct from our self-ward).
- FIXED f66b0fa4/44954941: a hold of L aimed at a creature within 12 blocks puts a round tube ring (radius 2.75, tube 0.45, tilt 40 degrees, one precession per 1.2 s) round the target, holds it with Slowness IV for up to 4.5 s, then a tap or the timeout tightens it to 0.6 over 0.4 s, hurts and knocks the target down with the clean splash. New clip `water_rings_snare_release` (hands circle like winding a reel). Evidence: `evidence/water/final/water_rings_snare_m1_hold_10fps.jpg`, `water_rings_snare_m1_close_10fps.jpg`; caster head and limbs attached. Remaining: the lower half of the ring dips into the floor, so it reads as an arc in some frames; the colour is flatter than the show; a few small droplets still fall from the ring (same family as CF3).
- WEAK (coordinator review, batch 75): the snare reads as a thick hoop that swings round the target, not a ring that closes on it. No new round (coordinator decision).

## 02 Two-palm push wave up the stairs (W02)

UPDATES round-1 item 15 (big wave from a large source): the new footage gives a ground-hugging version.

- Show: p3_2 7:00.00-7:05.00.
  - Body motion (7:02.0): both palms thrust forward at chest height, fingers spread, from a slight crouch.
  - Effect (7:02-7:05): two waves run up the ice stairs side by side. Each is about 1-1.5 blocks tall and 2-3 wide, with a curling white foam crest. Colours: deep #183062, body #bfdded, foam #e1f0f7.
  - The wave keeps its height and climbs the steps for about 2 s (about 5-6 blocks/s), then sweeps the target off its feet (7:04).
- Ours: water_bullet, primary, full. Sheet `water/final/water_bullet_primary_full.jpg`. Side-by-side: `cmp2/water/02_W02_water_bullet_full.jpg`.
- Verdict: GAP
- Gaps:
  - The two-palm push pose matches (round 1).
  - Our floor wave (+0.73-1.15 s) is a low spray of blue droplets about 0.3-0.5 block tall and about 0.6 wide. The show wave is a solid 1-1.5 block body with a foam crest.
  - Ours lasts about 0.4 s and travels fast. The show wave is a visible 2 s run.
  - Colour: ours is saturated #2e73e6 droplets; the show daylight wave is pale #bfdded with white foam.
- Suggested fix: in `ability/water/WaterProjectileVfx` add `groundWave(from, dir, width, height)`: a ribbon wall 2.5 wide x 1.2 tall (2 tubes stacked: body plus a 0.25-block foam crest using a white stop #e8f6fb) that follows the ground (step up 1 block per block of rise), 6 blocks/s for up to 12 blocks. Use it for the floor-wave part of water_bullet full in `WaterBullet` instead of the droplet line. This also covers the round-1 item 15 wave.
- Priority: M.
- NOT FIXED (gameplay merged in 5d5130b6, look not accepted): a charged water_bullet next to 20+ water sources fires a GROUND_WAVE (2.5 wide, 1.2 tall, 6 blocks/s, up to 12 blocks, climbs 1-block steps, breaks on walls over 1, sweeps each target once); GameTests prove the stair climb and the sweep. The images do not: in evidence/water/final/water_bullet_primary_full_bigwater_10fps.jpg the wave reads as large dark grey faceted lumps (like boulders), not a pale #bfdded body with a foam crest, and the camera loses the caster. Three record rounds were used up. Likely cause (code read, not proven in images): WaterBodyRenderer.groundWave draws its tubes nearly opaque (alpha 0.9-1.0, versus ~0.55 on the other liquid bodies) through drawLiquid's lit shading, so the pale tints (#c7e6f7 body, #80b3e6 deep) turn into flat grey on the side away from the light, and the fat round tubes (radius up to 0.44 x height) read as lumps instead of a wall. Open work: lower the alpha, flatten the tubes into a wall profile, and re-record from behind the caster.

## 03 Ice-spike prison up to the neck (W03)

- Show: p3_2 7:45.30-7:53.30.
  - Katara is held in a sheaf of tall, thin ice needles that fan outward slightly, about 2.3-2.5 blocks tall (higher than her head) and about 1.2 blocks wide, roughly 15-25 needles each 0.15-0.3 block wide.
  - Her head and both fists stick out; she struggles inside it (7:45.3-7:48).
  - Colour: #e3f2f7 faces with #b4d3e7 lines; it is opaque white-blue, not glassy.
  - It stays for the whole scene (8+ s) while Pakku walks off.
- Ours: ice_prison_encase, modifier, tap. Sheet `water/final/ice_prison_modifier_tap.jpg` (+1.45-2.75 s). Side-by-side: `cmp2/water/03_W03_ice_prison_encase.jpg`.
- Verdict: CLOSE
- Gaps:
  - A viewer reads ours as "frozen in ice": a frosty faceted shell climbs the zombie in about 0.4 s and stays.
  - Shape: ours hugs the body as a lumpy shell about 1.2 x 2.2 blocks and covers the head. The show is a sheaf of vertical needles taller than the head, with the head free.
  - Colour: ours is translucent pale grey-cyan. The show is opaque white with blue lines.
- Suggested fix: in `client/water/WaterConstructRenderer` (the encase shell render), build the shell from 16-20 tapered needles (`crystal(...)` shards, 0.2 wide, 1.6-2.4 tall, leaning out 5-15 degrees) round the body, leaving a gap of 0.35 block round the head. Raise opacity to about 0.85 with a white stop #e3f2f7.
- Priority: L (it already reads).
- FIXED b8a602d1: the encase shell is a sheaf of 18 tapered needles (0.15-0.30 wide; 12 tall at 2.05-2.5 and 6 short at 1.6-2.05, scaled to the body), leaning out 10-15 degrees, head gap >= 0.6 from the axis, alpha 0.85 with #e3f2f7 faces and #b4d3e7 lines; fully grown 4 ticks after contact (keeps the fight-feel freeze). Seen in evidence/water/final/ice_prison_modifier_tap_10fps.jpg (needles rise above the zombie's head, head stays visible). Limits: reads pale grey-blue and semi-clear rather than opaque near-white; the old frost and water particle burst clutters the base for several frames.

## 04 Ice spire through a ship and ice field (W04)

- Show: p3_2 10:20.00-10:26.50.
  - Spire (10:20.0-10:21.0): one tall, pointed, jagged ice spire bursts up through a catapult ship in under 1 s, throwing wood debris. It is about 8-12 blocks tall and 2-3 wide at the base, tapering to a point.
  - Field (10:22-10:26.5): a crowd of jagged spikes 2-6 blocks tall rises out of the sea round a warship and locks it in an iceberg.
  - Colour: light faces #d4eef9, mid #96c4df, shade #3f77b0 to #2e5989. The facets are sharp and cel-shaded.
- Ours: ice_spear, primary, full (iceberg spike). Sheet `water/final/ice_spear_primary_full.jpg` (+0.45-1.15 s). Side-by-side: `cmp2/water/04_W04_ice_spear_full.jpg`.
- Verdict: GAP
- Gaps:
  - Shape: ours is a 2x2 cube of vanilla translucent ice blocks 2-3 blocks tall (+0.73 s). There is no point and no taper, so it reads as "ice blocks appeared", not "spike".
  - Height: 2-3 blocks vs 8-12 in the show (the spec itself says 2, 3 at full hold).
  - No debris or burst from below; the target is thrown, which is good.
- Suggested fix:
  - `core/water/IceSpearRules` / `ability/water/IceSpear` iceberg path: place a tapering stack (3x3 base, 2x2 middle, 1x1 top, then the existing `ice_spear_anchor` pointed block as the tip), height 4 at tap-full and 6 when standing in deep water.
  - Draw a client spike mesh over the blocks (a 4-sided `crystal(seed, 4, ...)` cone 1.5 wide x height) so the silhouette is a point even where the blocks are square.
  - `IceSpearVfx.eruption`: add an upward shard and spray fountain 1.5 blocks wide on the rise tick.
- Priority: M (the Northern Water Tribe's defence is a classic image, and ours does not read as a spike).
- FIXED b8dcfdd9: the iceberg spike is a packed-ice stack tapering 3x3 -> plus -> 1x1 with a cone mesh on top (4 blocks partial hold, 5 full, 6 full in water 2+ deep; cone tip 1.3 above the top block), 7 leaning shards round the foot plus 4 small ones, and a 1.5-wide water fountain past the tip on the rise; the target is still struck and thrown, blocks melt on the old timer. Seen in evidence/water/final/ice_spear_primary_full_10fps.jpg (pointed spire within ~0.2 s, zombie thrown above the tip, spray past the tip). Limits: 5-7 blocks, not the show's 8-12; the cone is smooth and low-contrast; the base reads blocky; the close camera leaves the caster out of the windup frames.

## 05 Creeping ice line that walls in the target (W05)

- Show: p4_2 0:47.30-0:54.00 (night, Spirit Oasis).
  - A line of jagged ice spikes races along the ground toward Zuko (0:49.8), each 0.5-1 block tall, in a band about 1-1.5 blocks wide.
  - At the target the spikes grow to 1.5-2 blocks and close round him as a jagged wall (0:51.5-0:54.0). Total about 2-4 s.
  - Colour (night): #1e5ad9 body, #4184f3 highlights, #0f3c91 shade.
  - I could not see Katara's stomp clearly in these frames, so the body motion is not judged.
- Ours: ice_prison, primary, tap (creeping ice), and ice_prison_line, shift, tap. Sheets `water/final/ice_prison_primary_tap.jpg`, `water/final/ice_prison_shift_tap.jpg`. Side-by-side: `cmp2/water/05_W05_ice_prison_creep.jpg`.
- Verdict: GAP
- Gaps:
  - Creeping ice (tap): nothing is visible travelling along the floor (+0.18-0.42 s); `IcePrisonVfx.creep` is 3-4 small ICE sprites and a vapour puff per step, which vanish at recorder distance over stone. At +0.53 s a lump of block ice appears at the zombie's feet. A viewer sees "ice at the feet", not "ice racing to him".
  - Ice line (shift): a translucent blocky wall 1.5-2 blocks tall grows along the line. It reads as a wall, not as spikes.
  - Neither forms jagged spikes round the target.
- Suggested fix:
  - `ability/water/IcePrisonVfx.creep(...)`: add a short-lived pointed shard mesh per step (2-3 `crystal` shards 0.3-0.8 tall, leaning forward, life 30 ticks), so the path is a visible row of spikes even on stone.
  - `IcePrisonVfx.lock(...)`: add a ring of 6-8 shards 1.2-1.8 tall round the target, leaning in.
  - `ice_prison_line`: draw pointed crystal caps on the block columns so the line reads as spikes.
- Priority: M.
- FIXED 17bcbfc1 (with b8dcfdd9): ice_prison tap: each grid step spawns a row of 3 forward-leaning pointed shards (0.45-0.95 tall) that race along the floor to the target, then 6-8 shards 1.2-1.8 tall lean in round it at radius 1.65 with the shackle blocks; ice_prison_line columns get crystal caps and base shards. Seen in evidence/water/final/ice_prison_primary_tap_10fps.jpg (spike row racing to the zombie, then the lock). Limits: the lock ring is modest next to the shackle blocks (not a jagged wall); the shift line still reads as a block wall with spikes; no night tint.

## 06 Wave that pins and freezes the target (W06)

- Show: p4_2 1:27.30-1:36.00 (night, Spirit Oasis).
  - A wave lifts Zuko (1:27.3-1:28.5) and carries him into the cliff (1:30.5).
  - It freezes in about 1.5 s into a jagged ice mass about 3 blocks tall that covers him up to the neck; only his face and hands stick out (1:33.5-1:35).
  - The wide shot (1:36) shows the ice as a large jagged sheet on the cliff, 10+ blocks across.
  - Colour (night): #4183eb body, #6facfd to #72b0fd highlights, #305695 shade.
- Ours: ice_prison, primary, full (ice dome). Sheet `water/final/ice_prison_primary_full.jpg` (+0.63 s envelope, dome to +8 s). Side-by-side: `cmp2/water/06_W06_ice_prison_dome.jpg`.
- Verdict: KEEP OURS?
- Gaps:
  - Ours: a deep-blue water envelope, then a smooth, round, glassy pale-cyan dome about 4 wide and 3 tall over the target, roofed. The show ice is jagged, matte and leaves the head free.
  - There is no "carry into a wall" stage.
- Why keep ours: the full roofed dome is real ice that holds the target, it reads clearly in Minecraft as "trapped in ice", the envelope-then-freeze beat matches the show, and the head-free pin is better served by encase (item 03). A show viewer recognises "ice prison", but not this exact scene.
- Suggested fix (if the coordinator wants it closer): keep the dome mechanics. In the dome render, replace the smooth ellipsoid with a jagged shell (add 20-30 outward `crystal` shards over the surface, lower the gloss) and frost the base ring. Optional: if a solid wall is within 3 blocks behind the target, push the target to it during the envelope stage.
- Priority: L.
- KEPT OURS (coordinator ruling): the roofed dome is real ice that holds the target and reads clearly in Minecraft as trapped in ice; the envelope-then-freeze beat matches the show; the head-free pin is covered by encase (item 03, now needles). Since fight-feel 2.2 the dome also closes within 4 ticks.

## 07 Twin thick water whips (W10)

UPDATES round-1 item 02 (water whip): the new reference shows twin whips and an even thicker rope.

- Show: p9_2 1:40.00-1:45.60 (crystal catacombs).
  - Body motion (1:43-1:44): a wide stance; both arms swing in big opposed arcs, one high and one low, with the torso turning.
  - Effect: two whips, one from each hand, at the same time. Each is about 0.5-0.8 block thick at the hand and about 0.2 at the tip, 5-6 blocks long, sweeping S-curves round her before lashing out (1:40-1:44).
  - At 1:45.6 she sends a straight jet about 0.3 block thick and 6+ blocks long at Zuko.
  - Colour (green cave light): #2c7077 to #5facae with white streaks; shade #1e5157.
- Ours: water_whip, primary, tap and full. Sheets `water/final/water_whip_primary_full.jpg`, `water/final/water_whip_primary_tap.jpg`. Side-by-side: `cmp2/water/07_W10_water_whip_twin.jpg`.
- Verdict: GAP
- Gaps:
  - One rope from one hand, 0.055-0.095 block wide (round 1). The show has two ropes, 5-10x thicker at the root.
  - The full hold shows a glowing orb at the hand (-1.58 s to release). The show has no orb; the water is already a whip that swirls round her during the build-up.
  - Round 1 asked for a base width of about 0.18 + 0.05*h. The new footage says a root width of 0.35-0.5 tapering to 0.15 is needed to match.
- Suggested fix:
  - `ability/water/WaterWhipVfx.lash(...)`: root width about 0.4, tapering to 0.15 at the tip.
  - Make water_whip primary FULL a twin lash: two `lash` calls, one from each hand anchor, 0.3 s apart (second on the off-hand beat).
  - Replace the full-hold orb (`WaterChargeVisual` for water_whip) with two short whips (2 blocks) circling the body at waist and shoulder height that grow during the hold.
  - `player_animation/water_whip_release.json` (or a new `water_whip_full_release.json`): alternating arms, lead arm overhead then down, off arm low then up, torso yaw ±30 degrees.
- Priority: H (Katara's most recognisable attack, and the clearest new reference).
- FIXED f8a43493: a held water_whip fires a second rope from the left hand 0.3 s after the first (lower arc, 0.4 of the overhead hump); rope width 0.4 at the hand tapering to 0.15 (tap too); the hold orb is replaced by two short whips circling at shoulder and waist height, growing 0.9 -> 2 blocks; new clip water_whip_full_release.json (right arm overhead then across, left arm lashes 0.3 s later, torso turns +/-30). Seen in evidence/water/final/water_whip_primary_full_10fps.jpg (two thick ropes to the target) and water_whip_primary_full_charge_10fps.jpg (two circling whips, head visible). Limits: the two ropes overlap from the recorder angle; the circling whips cover much of the torso during the hold; the root is 0.4, not the show's 0.5-0.8.

## 08 Octopus tendrils (W11)

- Show: p9_2 1:56.00-1:59.80; p11_2 7:29.00-7:30.40.
  - p9_2 1:58-1:59: 4-6 thick tendrils, each about 0.3-0.4 block round in section and 2-3 blocks long, grow from water wrapped round her forearms and body. They curl at the ends like octopus arms, strike, and block fire (fire splashes off them, 1:57).
  - p11_2 7:29.7-7:30.4: water wraps round both forearms as glowing white-blue streamers, then lashes out.
  - Colour (cave): glossy opaque cyan #3d858a to #5facae with white specular streaks. At night (p11_2): pale #d0e8ff with white.
  - Her face and torso stay clear; the tendrils sit at the sides and above.
- Ours: water_cloak_octopus, modifier, tap. Sheet `water/final/water_cloak_modifier_tap.jpg` (+0.25-8.0 s). Side-by-side: `cmp2/water/08_W11_water_cloak_octopus.jpg`.
- Verdict: GAP
- Gaps:
  - Look: our tendrils are flat, translucent, pale cyan-white blades with sharp points (ribbon width 0.2 in `WaterCloakVfx.cloak`). They read as ice fronds or wings, not as round water arms.
  - Root: ours all rise from the back and over one shoulder. The show tendrils come from the arms and round the body.
  - Tips: ours are pointed. The show tips are rounded and curl.
  - Count and timing are fine: six independent strikes match "multiple water whips".
  - Cover: ours partly covers the caster (review note). The show keeps the torso clear.
- Suggested fix:
  - `ability/water/WaterCloakVfx.cloak(...)` and the construct render: draw the liquid tendrils as tubes (reuse `WaterBodyRenderer.tube`, as in the spout coil) with radius 0.17 at the root, 0.08 at the tip, opaque WATER ramp (alpha about 0.9).
  - Add a 0.25-block curl (half a loop) at each tip.
  - Root two of the six tendrils at the forearms (wrapped 1.5 turns round each forearm) and the other four at the shoulders and hips, so none crosses the chest.
  - Keep the ice-spear variant's pointed tips.
- Priority: H (a signature move from the Crossroads fight, and ours reads as a different thing).
- FIXED bc3c36ec (with ec78ec7a): liquid tendrils are 8-sided tubes, radius 0.17 at the root tapering to 0.08, rounded caps and a 0.25 half-loop curl at every tip; two arms root at the forearms (1.5-turn wrap elbow to wrist), four at the shoulders and hips leaving sideways and back, then curving forward above the shoulders or below the hips; no path enters the chest box (tested); translucent water blue (~#4f9fd8, alpha ~0.55 + fresnel rim); old flat ribbons and the chest band removed; min reach kept at 2.7. Seen in evidence/water/final/water_cloak_modifier_tap_10fps.jpg (round arms with curled tips; head visible in every frame, body visible through the water). Limits: busy near the caster from the recorder camera; shaded parts look blue-grey; the ice-spears take (shift tap) was re-recorded but not judged.

## 09 Torus, mound ride and radial crash wave (W14)

- Show: p9_2 4:25.30-4:36.70.
  - Gather (4:25.3): two big swirling water masses at Katara's sides, each about 1-1.5 blocks thick, spinning round her at waist height (a horizontal torus).
  - Ride (4:28.5-4:29.5): she stands on a rounded mound of water about 2-3 blocks tall and 4+ wide, knees bent, one arm raised, surfing forward.
  - Crash (4:33.5-4:35.5): the mound drops in front of a line of 12+ Dai Li agents and crashes outward as a radial wave with a big white splash, sweeping them all away. The wave front reaches about 6-10 blocks.
  - Colour: #46949c body, #24656e shade, white foam. Total about 10 s.
- Ours: no single move. The nearest pieces are water_shield_sphere (bands round the caster, then a shower; `water/final/water_shield_shift_tap.jpg`) and water_spout (lift on water; `water/final/water_spout_primary_tap.jpg`). Side-by-side: `cmp2/water/09_W14_wave_ride.jpg`.
- Verdict: MISSING
- Gaps:
  - There is no radial ground wave that knocks a crowd outward.
  - Our sphere ends as a falling shower straight down, not an outward crash.
- Suggested fix: make it the release of water_shield_sphere, because the sphere's bands already form the torus round the caster. On a second tap (or when the sphere ends early by choice), the bands drop and an expanding ring wave runs out: a tube ring 1.0-1.2 tall with a foam crest, radius growing from 1.5 to 8 over 1.2 s, knockback 1.2 outward to everyone it passes (`WaterShield` sphere end, new `WaterWardVfx.crashRing(centre, r)`). The mound ride is optional: water_spout already gives the lift.
- Priority: M (one of Katara's biggest moments, and crowd control has no water equivalent in ours).
- FIXED a11304e8/ca2640b5: a second tap on the standing water_shield_sphere drops it into a ring wave on the strike beat of `water_shield_sphere_release`. The ring (`WaterWardConstruct.Kind.CRASH`, 48 sectors that follow the floor) grows from 1.5 to 8 blocks over 1.2 s, hits each target once (damage 3 x power, knockback 1.2 outward, small lift), spares the caster and allies, and breaks on walls. Evidence: `evidence/water/final/water_shield_sphere_crashwave_10fps.jpg` (all 5 dummies thrown outward, a clear notch where it breaks on the pillar, clean splash blobs that vanish). Remaining: the body is darker grey-teal than the show's #46949c, and the foam crest is a thin lip, not a white break. The raised camera makes the caster small; head and body are attached in all frames. The torus ride before the crash is not done.

## 10 Rising on a water spout (W15)

- Show: p9_2 4:57.30-5:02.00.
  - Draw (4:58.2): a small stream pulled off the waterfall to her raised hand.
  - Gather (4:59.0-4:59.8): the water wraps round her feet in a spiral ring about 1.5-2 blocks across.
  - Rise (5:00.6): a solid twisting column about 1-1.2 blocks thick and 3-4 blocks tall, with white spiral streaks and a splash ring at the base.
  - Ride (5:01.4-5:02.0): she stands on top with her right arm straight overhead and Aang under her left arm. Total about 3 s.
  - Colour: body #74bac6 to #8ed4dd, highlight #b3d9db to #d3e9eb, shade #2d6874.
- Ours: water_spout, primary, tap. Sheet `water/final/water_spout_primary_tap.jpg` (+1.0-6.7 s). Side-by-side: `cmp2/water/10_W15_water_spout.jpg`.
- Verdict: CLOSE
- Gaps:
  - A viewer recognises it: a coiling column lifts the caster, who stays visible on top.
  - Look: at recorder distance ours reads as a hollow helix of dark ribbon (#2e73e6 to deeper blue) more than a solid column; the show column is solid and pale with white streaks.
  - Height in this take: about 2.5-3 blocks (the staged pool caps it), close to the show's 3-4.
  - The spiral at the feet before the rise is present in ours as the coil strands round the legs, which matches 4:59.
  - Ride pose: I could not judge whether our caster raises an arm on top.
- Suggested fix: in `client/water/WaterBodyRenderer.column(...)`, raise the core's opacity and lighten it toward #74bac6 / #8ed4dd, and add 3 thin white streak ribbons (#d3e9eb, width 0.05) spiralling up the surface. Add a flat splash ring (radius 1.2) at the base in `WaterSpoutVfx.spout`.
- Priority: L.
- FIXED b8a602d1: the spout column is solid and pale (1.1 thick, alpha 0.93; shade #2d6874, body #74bac6 to #8ed4dd, highlight #b3d9db to #d3e9eb) with 3 white spiral streaks (#d3e9eb, 0.06 wide) and a 1.2-radius splash ring at the base. Seen in evidence/water/final/water_spout_primary_tap_10fps.jpg (solid pale teal twisting column, streaks round it and the legs; caster whole in every frame). Limits: the base ring shows only in the first frame (the camera crops the base later); the column reads slightly grey-teal; the droplets round it are still the saturated old blue.

## 11 Water-jet propulsion of a vessel (W18)

- Show: p11_2 3:36.00-3:39.30 and 3:52.00.
  - Submarines surge forward with long white wake jets behind and beside the hull (#ffffff foam on dark sea), and a white splash bursts against the harbour wall (3:36).
  - I could not find the benders' "water lances" in my frames; only the wake is judged.
- Ours: none. The nearest is ice_sled, primary, tap (a ridden ice board with spray behind; `water/final/ice_sled_primary_tap.jpg`). Side-by-side: `cmp2/water/11_W18_jet_propulsion.jpg`.
- Verdict: MISSING
- Gaps: no move pushes a vehicle (boat) with water.
- Suggested fix: make it a variant of ice_sled, because it is the water-travel ability and already has the spray wake. When ice_sled L is cast while riding a vanilla boat, push the boat at sled speed with a white wake jet behind it (`IceSledVfx`, reuse the sled spray at 2x count with a white #ffffff stop) instead of forming the board.
- Priority: L (a vehicle scene, not a duel move).
- NOT FIXED db3f7f00/b9590cd5 (look): the mechanic exists. ice_sled L while riding a boat pushes the boat along the caster's yaw at sled speed (0.55 blocks/tick, 100 t, ends on dismount or with a clean splash on a hit) instead of forming the board; the plain sled is unchanged. But in `evidence/water/final/ice_sled_boat_m3_10fps.jpg` the wake is a row of evenly spaced fat white balls, not a long white foam jet. Round cap passed (4 judged recordings). Next try: a continuous foam ribbon behind the hull (like the whip rope body) with a few blobs at its root, not spaced spheres.

## 12 Whips that wrap and flip a tank (W19)

- Show: p11_2 5:35.00-5:39.00.
  - Body motion (5:36.6): two swamp benders stand side by side and swing both arms out horizontally, one whip per arm.
  - Effect (5:38.2): two long curved whips, each about 0.4 block thick and 5-6 blocks long, hook UNDER the tank from both sides and roll it over (5:39). The tank is about 4x3 blocks.
  - Colour: pale #d8e4ec with white spray at the hooks.
- Ours: water_whip_ice, modifier, tap (rope, ice grip, target hauled toward the caster). Sheet `water/final/water_whip_modifier_tap.jpg`. Side-by-side: `cmp2/water/12_W19_whip_flip.jpg`.
- Verdict: GAP
- Gaps:
  - Our grip hauls the target toward the caster. The show grips and lifts and rolls a heavy object.
  - The rope is thin (round 1), so a wrap under a large target cannot read.
- Suggested fix: with the twin-whip full (item 07), if the target is large (bounding box at least 1.4 wide: iron golem, ravager) or a boat or minecart, hook both ropes under it and toss it up 1.5 blocks with a half roll instead of a single lash (`WaterWhip` full path; the ropes end under the target's feet).
- Priority: L.
- FIXED 1c851535: a full-hold water_whip on a heavy target (box >= 1.4 wide, or a boat or minecart) sends both ropes under its two edges and tosses it 1.5 blocks with a 180-degree half roll; white spray at the hooks; a small mob or a tap keeps the lash. Seen in evidence/water/final/water_whip_primary_full_flip_10fps.jpg (two thick ropes arch to the golem's feet, golem lifted and turned; caster whole in every frame). Limits: from the side camera the two ropes overlap into one arch, so 'from both sides' reads weakly; ropes are the standard water blue, not pale #d8e4ec; the hook spray is small.

## 13 Huge water curtain crashing on soldiers (W23)

UPDATES round-1 item 15 (and touches item 14): the new footage shows the large-source wave as a standing curtain.

- Show: p13_1 2:14.00-2:19.30.
  - Pakku raises a curtain of water from the bay about 4x a man's height (6-8 blocks) and 4-6 blocks wide. It pours down like a waterfall onto soldiers and tanks for about 5 s, and spreads into a white foam flood about 5 blocks round its foot.
  - Colour (sunset-lit): #c2b7b6 to #cdc2c1 body, #9d8e8c shade, white foam.
- Ours: none at this scale. The nearest is water_shield primary tap (a rising curved wall about 2 blocks tall; `water/final/water_shield_primary_tap.jpg`). Side-by-side: `cmp2/water/13_W23_curtain.jpg`.
- Verdict: MISSING
- Gaps:
  - There is no move that raises a wall of water several times the bender's height and drops it on a group.
- Suggested fix: make it a variant of water_shield (the wall), because the move is "raise a wall of water, then drop it forward". When water_shield tap is cast next to 20+ water blocks, raise the wall 6 blocks tall and 5 wide; a second tap within 3 s topples it forward as a 5-wide wave (reuse item 02's `groundWave`) that knocks everyone in a 5x6 area back and down. Use the existing liquid wall look with a foam top edge.
- Priority: M.
- FIXED 5d5130b6 (new variant): a primary water_shield next to 20+ water sources raises a CURTAIN 4 blocks ahead, 6 tall x 5 wide over 12 ticks; it swallows other people's projectiles; a second cast (or 50 ticks) topples it: damage 7, knockback, lift and slowness in a 5x6x3 zone, then a 5-wide flood runs on. Seen in evidence/water/final/water_shield_primary_full_bigwater_10fps.jpg (wall face-on, lean, crash, dummies thrown high, flood; caster whole in every frame). Limits: body is translucent pale blue-grey, the foam top is modest, no long waterfall pour (it falls in under 1 s, not the show's ~5 s).

## 14 Joint flash-freeze, then chain to the grate (W24)

- Show: p13_1 5:05.00-5:27.00.
  - Jets (5:07-5:09): about 30 thin water jets spray up from a floor grate in a fan, 2-3 blocks tall.
  - Freeze (5:11-5:19): Katara and Azula are frozen together in one block of cloudy ice with bubbles; Katara breathes out through the ice to thaw herself.
  - Break (5:21-5:25): the ice bursts and Katara moves free while Azula stays bound; she then chains Azula to the grate (5:27).
- Ours: none. The nearest is ice_prison_encase (modifier tap), which encases one target and binds its arms. Side-by-side: `cmp2/water/14_W24_joint_freeze.jpg`.
- Verdict: MISSING
- Gaps: there is no self-plus-target freeze and no "jets from a grate" source draw.
- Suggested fix: make it a variant of ice_prison_encase, because encase already holds a target with arm binding. When cast while the caster stands in water or on a water source and the target is within 2 blocks, encase both; the caster breaks out after 1.5 s with a steam puff (reuse `PhaseChangeVfx` steam) while the target stays bound. Optional: let `WaterSources` treat water under a trapdoor or grate as a source and draw it as a fan of 8-12 thin jets.
- Priority: L (a finale moment, niche as a mechanic).
- FIXED db3f7f00/b9590cd5: ice_prison_encase cast while standing in water with the target within 2 blocks encases both; the caster breaks out after 1.5 s with a steam puff (`IcePrisonVfx.breakOutSteam`) while the target stays bound for 160 t. Out of water or beyond 2 blocks keeps the single encase. Evidence `evidence/water/final/ice_prison_encase_joint_m3_10fps.jpg`; heads and limbs attached. Remaining: the shells are the thin spiky encase look, not one cloudy block with bubbles; the steam puff is modest; the freeze rows still show small droplets (CF5 family). Grate jets not done.

## 15 Avatar State spout and water tornado (V01)

- Show: p1_1 4:26.00-4:48.00.
  - Vortex (4:28): underwater, Aang with arms out; small spiral water rings round his forearms.
  - Spout (4:30): a thin spiral spout shoots him up through the sea.
  - Column (4:34-4:36): a giant spiral column of water about 15-20 blocks tall, with spiral white streaks. Colour #88b0be body, #b7d2d9 highlight, #547a96 shade.
  - Ride (4:38): he rides the curling crest onto the ship deck with arms spread wide.
  - Tornado (4:46): a twisting water funnel about 6-8 blocks tall and 1-3 wide travels across the deck and sweeps soldiers away. Colour #639eb8, #a6d3e1, #d9f6fc.
- Ours: water_spout primary (max 12 blocks, capped at 1 block per 3 water blocks; `core/water/SpoutMath`) and water_spout_maelstrom shift (a flat whirlpool disc that stays put). The Avatar State only multiplies damage by 1.5 (`AvatarRules.DAMAGE_MULTIPLIER`). Sheets `water/final/water_spout_primary_tap.jpg`, `water/final/water_spout_shift_tap.jpg`. Side-by-side: `cmp2/water/15_V01_avatar_spout.jpg`.
- Verdict: GAP
- Gaps:
  - Height: our spout cannot reach the show's 15-20 blocks, and the Avatar State does not change it.
  - Tornado: our maelstrom is a flat disc on the floor round the caster (+0.9-6.9 s). The show tornado is an upright funnel that moves away from the bender. A viewer would not recognise the tornado in our disc.
- Suggested fix:
  - `core/water/SpoutMath.cappedHeight`: in the Avatar State, raise MAX_HEIGHT to 20 and halve WATER_PER_BLOCK (pass a flag from `WaterSpout`).
  - water_spout_maelstrom in the Avatar State: render the funnel standing up (`WaterBodyRenderer.funnel` stretched to 6 tall, radius 0.6 at the base to 2.5 at the top) and move it forward at 3 blocks/s for 4 s, pulling and throwing what it passes.
- Priority: L (Avatar State only, but it is the first big Avatar State image of the series).
- FIXED 1c851535: in the Avatar State the spout reaches 20 blocks for half the water (normal cap 12 unchanged), and the shift maelstrom becomes an upright TORNADO funnel (6 tall, radius 0.6 to 2.5) that travels 3 blocks/s for 4 s (12 blocks), climbs steps, pulls in and throws bodies (2 damage). Seen in evidence/water/final/water_spout_shift_avatar_tornado_10fps.jpg (upright spiral funnel travels down the lane and swallows the dummies; caster whole). Limits: the camera crops the funnel top; the body reads grey-blue translucent, not #639eb8; the throw reads as pull-and-spin with a short fling; the 20-block spout is proven by GameTest only, not recorded.

## 16 Ocean Spirit tendril drags the offender (V02)

- Show: p4_2 4:18.00-4:33.00.
  - The Ocean Spirit's water body is dark blue (#1659cb, shade #072e8c) covered in glowing cyan blotches (#83cfea), each about 0.3-0.6 block, like koi markings.
  - A tendril about 1.5-2.5 blocks thick reaches out of the canal (4:20, 4:28), wraps Zhao (4:24, 4:30-4:33) and drags him under the water. About 13 s in the clip.
- Ours: none. The Spirit Oasis has the Tui and La koi (`entity/water/SpiritKoi`); harming one triggers `SpiritOasisRite.onKoiHarmed` (eclipse, Darkness, bending stripped), with no tendril. Side-by-side: `cmp2/water/16_V02_ocean_spirit.jpg` (ours: water_whip_ice grip, the nearest grab look).
- Verdict: MISSING
- Gaps: no spirit tendril, no glowing-spot water look anywhere in the mod.
- Suggested fix: this is a world event, not a player ability. Add it to `worldgen/water/SpiritOasisRite.onKoiHarmed`: a tendril construct rises from the nearest water within 16 blocks (tube radius 0.8, WATER ramp darkened to #1659cb with 8-12 emissive #83cfea spots), wraps the offender for 1.5 s and pulls them 4-6 blocks into the water, alongside the existing eclipse. The tube and grab can reuse the water_whip_ice grip code path for the pull.
- Priority: L.
- FIXED aa762c79: `SpiritOasisRite.onKoiHarmed` now also raises `SpiritTendrilConstruct` from the nearest water within 16 blocks (eclipse, Darkness and bending strip kept). Tube radius 0.8 tapering to 0.28, body #1659cb shaded to #072e8c, 8-12 glowing #83cfea spots; it rises over 12 t, wraps the offender in two coils, holds 1.5 s, pulls 4-6 blocks into the water, sinks. No water in range: no tendril; creative and spectator are not dragged. Evidence `evidence/water/final/spirit_oasis_tendril_m4_10fps.jpg`. Remaining: the glow spots read small (3-4 visible per frame); the coils hide the offender's body, so head and limbs cannot be checked in the wrap frames; the take carries a red shield-sphere cast from the base take in its first rows.

---

## Coordinator findings (review of batch 64, 1365ae12)

- CF1 water_bullet_primary_tap_massflow_10fps: the splash is a cloud of many small droplets that lie along the lane on the floor for about 6 frames (0.6 s). SPEC 1.7: 5-10 big blobs, gone in 14 t or less, nothing on the floor. WEAK. Note: that strip was recorded before the clean-splash change merged; the clean splash covers the impact, but the bullet's flight and muzzle droplets still fall on the floor (seen in water_bullet_primary_tap_splash_10fps.jpg, about 16 t). Open.
- CF2 source-draw/water_shield_water: the draw is clear, but the shield body is a thin bright vertical line with an almost invisible glass box; it does not read as a wall of water. WEAK. Open.
- CF3 whip and bullet idle frames: a constant spray of small blue droplets round the held sphere. Cut to a few bold drops (SPEC 1.7). Open.
- CF1 FIXED 5a994160: liquid bullet flight is one big blob per tick (life 6 t) plus the ribbon; the muzzle is 7-8 big blobs (life 8 t); no spray, mist or drip cone, no decals. Evidence `evidence/water/final/water_bullet_primary_tap_cf1_10fps.jpg`: impact blobs gone in 2 frames, floor clear.
- CF2 FIXED 5a994160: the liquid shield is a translucent blue water lens with two faces, a slow ripple and a foam rim (`WaterBodyRenderer.shieldDisc`), turned to the caster's look. Evidence `evidence/water/final/water_shield_water_cf2_10fps.jpg` (reads as a wall of water; caster seen through it). Only the angled rear camera was recorded; small draw droplets still show round the caster's legs for about 4 frames while the water rises.
- CF3 FIXED 5a994160: the held sphere sheds one bold blob every 4th tick (about 2-3 in the air), no spray. Evidence `evidence/water/final/water_whip_primary_tap_cf3_10fps.jpg` rows 1-2 and the CF1 strip rows 1-3.
- CF4 (new, open): water_whip flight and impact still throw a cloud of small blue droplets that lie on the floor for about 0.8 s (CF3 strip rows 3-4). Source: `WaterWhipVfx`. Same clean-splash rule (SPEC 1.7).
- CF4 FIXED 84e7e87e: `WaterWhipVfx` liquid spray and mist replaced by big blobs (rope 2 blobs life 6 t, snap 4, hit `cleanSplash`, flip hooks and kick the same); rope, travel and timing unchanged. Evidence `evidence/water/final/water_whip_primary_tap_cf4_10fps.jpg`, `water_whip_primary_full_cf4_10fps.jpg`: blobs gone within about 4 frames, floor clear.
- CF5 (new, open): the shared source draw (`WaterSourceDrawClient` spray) still throws small droplets round the caster's feet and the pool edge during the wind-up of every water move (CF4 full strip rows 1-3, CF2 strip rows 2-4).
- CF5 FIXED 70023d38 (droplets): every source kind in `WaterSourceDrawClient` (pure `drawSpec`) and the wind-up charge visuals (`WaterChargeVfx.hold`, `twinLoops`, `twinWhips`, `NpcWaterWindupVisual`) throw only big blobs (1-2 every 2nd-4th tick, life <= 10 t, no spray, mist or decals); ribbons, swell, ring and timing unchanged. Evidence `evidence/water/final/water_whip_primary_full_cf5_10fps.jpg`, `water_whip_primary_full_plant_cf5_10fps.jpg`: no small droplets, nothing on the floor.
- CF6 (open, lane review of CF5): in those two strips the draw itself does not read well. The water ribbon from the pool shows only in the last wind-up frame, and the plant draw shows no visible stream from the plants. The charge blobs are about half a block, a little heavy. Snow, rain and skin draws were not re-recorded. Re-record the source-draw set (`AVATARBENDING_SHOWCASE_SOURCE_DRAW`) and compare with `evidence/water/source-draw/` before calling the draw done.
- CF6 FIXED 6b1c8e36 (MET): a held whip now plays its source draw from hold tick 2 (`WaterSourceDraw.playHeld`, 13-16 t travel, ribbon 0.5-0.8 block, 1.6x the cast thickness), so the stream runs from the source to the hands long before the release; the release no longer plays a second draw. `resolve` now falls back to plants for water_whip too; plant streaks 0.2 block with an 85% leaf tint. Strike timing unchanged. My frame count: `evidence/water/final/water_whip_primary_full_cf6_10fps.jpg` pool arc solid in frames 8-12 (5 in a row); `water_whip_primary_full_plant_cf6_10fps.jpg` green arcs from the plants in frames 8-11 (4 in a row); `water_shield_water_cf6_10fps.jpg` shield draw unchanged (frames 25-27). Weak: the blue blobs at the plants linger about 3 frames after the stream and look cluttered. Only the whip's held draw was changed; other held abilities still draw on release.
- CF7 FIXED fcd6d12b (MET for 7 abilities): bullet, rings, spout, ice prison, ice breath, stream the water and the shield disc now play their source draw from hold tick 2 like the whip (`WaterChargeVisual.DRAW_ON_HOLD`, `WaterChargeTicker`), one draw per cast (`takeHeldDrawn` now per ability), strike timing and taps unchanged; ice spear (its hold takes no water) and the no-hold moves are unchanged. Bullet now falls back to plants too. Plant-source blobs stop halfway through the stream (about 1 frame left, was 3). Evidence in `evidence/water/final/`: `water_bullet_full_cf7_10fps.jpg`, `water_rings_full_cf7_10fps.jpg`, `water_spout_full_cf7_10fps.jpg`, `ice_prison_full_cf7_10fps.jpg`, `ice_breath_full_cf7_10fps.jpg`, `stream_the_water_full_cf7_10fps.jpg`, `water_shield_full_cf7_10fps.jpg` (stream source to caster in frames 7-12), plants `water_bullet_full_plant_cf7_10fps.jpg`, `water_rings_full_plant_cf7_10fps.jpg`. I read bullet (plant), shield and prison: arc solid in frames 8-11. Not done: spout, prison, breath, stream and shield have no plant source (their no-water fallback is condensation).
- CF8 (new, open, lane review of CF7): for held abilities with no held-water visual (shield disc, ice prison; likely spout, breath, stream), the drawn water reaches the hands at frame 12-16 and then vanishes; the shield or the ice appears about 1 s later (frame 23-27) with no water in between. Fix: keep a small held mass at the hands from the end of the draw to the release (reuse the whip/bullet charge visual, `WaterChargeVisual.OPT_IN`).
- CF8 FIXED c4fcbfc3 (MET for 4 recorded, 2 unrecorded): rings, spout, ice prison, ice breath, stream the water and the shield disc (`WaterChargeVisual.HELD_MASS`) keep the whip/bullet orb (`WaterChargeVfx.hold`, charge capped at 0.5, about 0.6 block) at the lead palm from the draw's arrival (`heldDrawTravel`) to the release; no release burst. Evidence `evidence/water/final/water_rings_full_cf8_10fps.jpg`, `water_spout_full_cf8_10fps.jpg`, `ice_prison_full_cf8_10fps.jpg`, `water_shield_full_cf8_10fps.jpg`: draw 6-12, mass at the hands in every frame 13-24 (spout 13-26), no second pop. I read shield and spout. Weak: in the shield strip big blobs fall and sit at the feet in frames 16-27 (clean-splash rule); in the close spout camera the mass covers the caster's chest; shield (3 frames) and spout (4 frames) have an empty-hands windup beat before the move appears; ice breath and stream the water were not recorded. Seen in passing, existing look: the spout column and the shield's end still throw small droplets.
- CF9 ANSWERED (a), scene problem, 254fffe8: the plain held water_rings cast works (GameTests `ringsTurnAnArrowAndFeedTheBullet`, `aHoldWithNoTargetKeepsTheOldRings`). In the full take dummy 1 stands about 7 blocks ahead in the aim, so `WaterRings.raiseOrFire` routes the hold to the snare (f66b0fa4), which rings the dummy outside the caster close-up crop. Fix: staging flag `AVATARBENDING_SHOWCASE_PLAINRINGS=1` clears the dummies for that take; no gameplay change. Evidence `evidence/water/final/water_rings_full_cf9_10fps.jpg`: draw 6-12, mass at the hands 13-24, release 25-30, three rings round the caster from frame 31. Spout was fine (column at frame 31 in the CF8 strip). Design note: any hold aimed at a creature within 12 blocks becomes the snare, so a player who wants the self-rings in a fight must aim away from the target.
- Accepted by the coordinator: whip travels (no hit-scan), the mass flies back, no draw-arc over the whip, ice prison spike line and encase read well.
- Rule from dev: any new KeyMapping takes its default from BendingKeyDefaults (KeyDefaultsTest scans every KeyMapping).

## Verdict counts

16 moves compared: MATCH 0, CLOSE 2 (03, 10), GAP 7 (02, 04, 05, 07, 08, 12, 15), MISSING 6 (01, 09, 11, 13, 14, 16), KEEP OURS? 1 (06).

## Top fixes (round 2)

1. **Twin thick whips** (07, UPDATES round-1 item 02): root width about 0.4 tapering to 0.15; water_whip full fires two ropes from both hands 0.3 s apart; replace the hold orb with two short circling whips (`WaterWhipVfx.lash`, `WaterChargeVisual`, `water_whip_release.json`).
2. **Octopus tendrils as round water arms** (08): tubes radius 0.17 to 0.08, opaque, curled tips, two rooted at the forearms, none across the chest (`WaterCloakVfx.cloak`, cloak render).
3. **Iceberg spike as a pointed spire** (04): tapering 3x3 to 1x1 stack, 4-6 tall, with a cone mesh over it and a fountain on the rise (`IceSpear` iceberg path, `IceSpearVfx.eruption`).
4. **Creeping ice visible as racing spikes** (05): pointed shard meshes per step and a ring of leaning spikes round the target; crystal caps on ice_prison_line columns (`IcePrisonVfx.creep`, `lock`).
5. **Ground wave and big-source curtain** (02, 13, UPDATES round-1 item 15): a 2.5 x 1.2 foam-crested ground wave that climbs steps (`WaterProjectileVfx.groundWave`), used by water_bullet full and by a toppling 6-block water_shield wall next to large water.
6. **Snare ring round the target** (01): water_rings hold aimed at a creature puts a tilted, precessing torus (radius 2.5-3, tube 0.45) round it, then contracts and binds (`WaterRings`).
7. **Radial crash wave** (09): water_shield_sphere ends in an outward ring wave radius 1.5 to 8 over 1.2 s with knockback (`WaterShield`, new `WaterWardVfx.crashRing`).
8. **Encase as a sheaf of needles with the head free** (03, and the optional dome tweak in 06): 16-20 tapered needles, opaque white-blue, head gap (`WaterConstructRenderer` encase).
9. **Avatar State spout and travelling water tornado** (15): height cap 20 in the Avatar State; an upright moving funnel for maelstrom (`SpoutMath`, `WaterBodyRenderer.funnel`).
10. **Spout column look** (10): solid pale column #74bac6-#8ed4dd with white spiral streaks and a base splash ring (`WaterBodyRenderer.column`, `WaterSpoutVfx.spout`).

## Re-record wanted

- water_whip primary full at 10 fps, side camera, after the twin-whip change: to check both ropes and their thickness at recorder distance.
- water_cloak_octopus modifier tap, front-on caster camera at 4-5 blocks: to judge tendril roots, tips and whether the torso stays clear.
- ice_prison primary tap (creeping ice) with a top-down or low side camera along the path: the creep is invisible in the current wide sheet.
- ice_spear primary full with the target standing in a 3x3 pool at least 2 deep: the spike needs water under it, and the current take shows only the 2x2 block stack.
- water_spout primary full over a large pool (40+ water blocks) with a wide camera at 10+ blocks: to see the full 12-block column and the ride pose on top. Repeat in the Avatar State if the cap is raised.
- water_spout_maelstrom with a mob at the rim (round-1 recorder note still open), and in the Avatar State if the funnel is added.
- water_shield_sphere end, wide camera, with 3-4 mobs round the caster: to judge an outward crash if it is added.
- water_rings hold aimed at a mob: needed once a target-centred ring exists.
