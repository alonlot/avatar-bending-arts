# Waterbending: show vs mod gap list

Scope: waterbending, plantbending, bloodbending and ice moves visible in show parts p5, p9, p10 and p11
(640x360, 23.976 fps), compared against the mod's committed contact sheets. No in-game recording was made
for this report. Test: "would a viewer of the show recognise this move in our frame?"

Evidence paths below are relative to `docs/superpowers/evidence/`. Time codes are `part m:ss.ss` in the
uploaded part files. Hex colours are dominant colours sampled from the show frames, not exact
production values. Sizes in blocks assume the bender is about 1.8 blocks tall.

## What the hinted moments turned out to be

- p5 0:00-0:56 Foggy Swamp: Huu's vine creature, Katara's swamp whips and spin-slash, vines seizing Katara. All usable.
- p9 0:14-0:38 and 4:08-4:55: the fog is waterbent fog (Katara as the Painted Lady; she spreads her arms and the fog rolls in). The white radial burst at p9 4:37-4:38 happens inside the fog. I could not tell whether it is Katara's mist blast or Aang's airbending, so I used it only as fog context.
- p9 7:35-7:45 "blue swirl": NOT water. It is a firebending explosion and a night camp scene.
- p10 2:46-4:58 Hama fight: bloodbending, drawing water from plants, whips, Hama's twin rings into a torrent, a water wall, ice daggers, a ring drawn from grass and a water blob shot. All usable.
- p10 5:45-6:38 invasion: Katara's crescent blade cuts a chain at 6:11-6:13.5, and a waterbender's palm-push jet at 6:30.5-6:31.5. The bubble at 5:55-6:06 is Aang's air bubble, and the geysers at 6:35-6:37 are submarines surfacing, so neither is used.
- p11 6:08-6:16 Western Air Temple: Katara pulls a wave and a waterfall curtain onto Combustion Man. Usable.
- p11 6:18-6:22 and 7:25-7:30: a thin blue column onto a glowing platform. I could not identify it, so it is not used.
- p11 8:00-8:06 "water whip on the gondola": NOT water. It is Azula's blue fire.

## Not compared

The clips do not show these, so they are not judged here: healing, ice_prison, ice_spear, ice_sled,
phase_change, water_cloak, the water_spout lift and ice_claws claws/gauntlet. The p10 6:16-6:20 submarine
"spouts" are vehicle spray, not a bender's spout.

---

## 01 Huu's vine construct

- Show: p5 0:00.00-0:03.67, and Huu revealed inside the vines at 0:54-0:55.
  - The construct is an amorphous, hunched mass of thick vine strands about 3x a human's height (about 5-6 blocks tall, 3-4 wide). It rises out of swamp water with a dark hole for a "face", and tentacle arms coil round Katara and carry her (0:00.67-0:01.33). It drops her with a big splash (0:02.00), then looms (0:02.67-0:03.67).
  - Colour: matte dark moss green (#252f1d to #424c3a), no glow. Its strands are 0.2-0.4 block thick.
- Ours: plantbending, primary, hold (full). Sheet `water/final/plantbending_primary_full.jpg` (also `water/plantbending_huu_vine_full.jpg`). Side-by-side: `cmp/water/01_plantbending_huu_vine.jpg` (scratchpad).
- Verdict: GAP
- Gaps:
  - Size: ours is the vanilla iron-golem body (`sized(1.4f, 2.7f)`), about 1.5x the bender. The show creature is about 3x and much bulkier.
  - Silhouette: ours is a blocky golem with a moss texture. The show creature is a heap of strands with no clear limbs, plus tentacles.
  - Glow: a bright lime glowing helix (SWAMP ramp, brightness 1.5) wraps the construct as it forms (+1.15 to +1.98 s). The show has no glow at all.
  - Rise: the show creature heaves up out of water with a splash. Ours appears beside grass with no water or earth upheaval.
  - Carry or grab: in the show the creature carries people in coils. Ours shows no grab in this take.
- Suggested fix:
  - `registry/WaterEntities.java` HUU_VINE: raise `sized` to about 2.4x5.0.
  - `client/water/HuuVineRenderer.java`: scale the model about 1.8x in `scale()` or `render`, or replace the golem model with a hunched vine-heap model with dangling strand tentacles.
  - `ability/water/PlantbendingVfx.java` (vine construct method near line 62-75): drop the glowing helix ribbon, or set brightness to at most 1.0 and use a dark SWAMP ramp. Add a splash, mud and water burst ring at the base.
- Priority: M (signature of the Foggy Swamp, shown in one episode).
- FIXED d9267c4e (with a26a5999): HUU_VINE sized 2.4x5.0; the golem model is no longer drawn (AI, hurt hooks and box unchanged); the renderer draws a procedural heap of 40 matte dark-moss strands (0.2-0.4 block) about 5 tall and 3-4 wide, with a dark face opening, two tentacle arms (4 strands each) that sway and lash on the attack timer, and 12 dangling strands. It rises out of the ground over about 0.6-1 s with a splash ring and mud/leaf burst. No glow (the lime helix is now dark strands at brightness 0.9; SWAMP ramp darkened; RibbonRenderer has a matte renderVine path). Seen in evidence/water/final/plantbending_primary_full_10fps.jpg (rise and strand heap). Limits: the heap reads as an upright egg of strands more than a hunched creature; the face and arms are not visible from the recorder camera behind the caster.

## 02 Water whip (overhead lash from a source)

- Show: p5 0:19.33-0:24.67 (first whip), 0:27.00-0:30.67 (alternating whips, one about every 0.67 s), p10 3:38.33-3:40.67 and 4:15.67-4:17.00 (night whips and multi-strand slashes).
  - Windup (0:19.33): right arm straight up overhead, left arm low, feet planted in the water.
  - Release (0:20.67-0:21.33): the water leaves the swamp surface as a long scythe-shaped arc that rises well above her head (apex about 2x her height, about 3.5 blocks) and curls into a hooked tip.
  - In flight: the arc is 4-5 blocks long and thick (about 0.2-0.3 block, like her upper arm). It is opaque, flat-shaded and takes the local water colour: swamp grey-green #88988c, night blue #1e4170 to #244979 with white streak highlights.
  - Impact (0:22.33-0:24.67): several arcs at once slice into the vine body and cut it apart.
  - Timing: 1.3 s from arm raise to the first slash, then repeats every 0.67 s.
- Ours: water_whip, primary, tap. Sheet `water/final/water_whip_primary_tap.jpg`. Side-by-side: `cmp/water/02_water_whip.jpg`.
- Verdict: GAP
- Gaps:
  - Thickness: rope width `w = 0.045 + 0.02*h` is 0.055-0.095 block, 3-5x thinner than the show. At recorder distance it reads as a dotted spray line.
  - Path: the rope runs nearly straight at waist height from palm to target. `WaterWhipRules.lift` peaks at about 0.35*bow (at most about 0.56 block). The show whip is a high overhead arc, so the arc shape is missing.
  - Tip: no visible hooked or curled tip. The show tip is a sharp scythe hook.
  - Colour: ours is pale cyan-white spray (WATER ramp head #cceeff, body #2e73e6). This is acceptable in daylight.
  - Body motion: the release clip strikes at 0.65 s with both forearms bent in front of the chest. The show strike is a full-arm overhead-to-diagonal sweep with a torso turn.
  - Repeats: the show chains 3-4 lashes quickly. Ours is one lash per press, which is acceptable.
- Suggested fix:
  - `ability/water/WaterWhipVfx.java` `lash(...)` line 89: raise the base width to about 0.18 + 0.05*h, and keep the 0.72/0.5/0.3 taper.
  - `core/water/WaterWhipRules.java` `lift(f, len)`: add an overhead hump for the primary lash, for example peak lift = 0.35*len capped at 2.5 blocks, rising from the hand over the head before dropping onto the target.
  - Add a 0.3-block curl hook at the tip in `snap(...)`; the `curl` ribbon at width 0.07 is too thin, use about 0.15.
  - `src/main/resources/assets/avatarbending/player_animation/water_whip_release.json`: at about 0.35-0.55 s raise the lead arm straight overhead (pitch about -170 degrees), then sweep it down diagonally across the body on the 0.65 beat, with a torso yaw of about 30 degrees.
- Priority: H (the most-shown waterbending move, and ours is clearly different).
- FIXED 826e4e59 (with e8f29dd9, e227d2c6): rope width 0.18+0.05*h (about 0.23 block), overhead hump min(2.5, 0.35*len) so the apex is about 3.5 blocks above the feet; the rope grows out of the hand over 4 ticks (20-80 % partial paths) with a 0.5-block scythe hook and white edge on the tip, then lands on the 0.65 s beat. Pose: right arm -172..-176 deg at 0.25-0.5 s after release, then a diagonal sweep across the body with a 30 deg torso turn. Seen in evidence/water/final/water_whip_primary_tap_10fps.jpg (growth and hook in 3 frames) and water_whip_primary_tap_caster_10fps.jpg (arm raised frames 2-4, sweep 6-10, limbs attached). Limit: the hand only reaches head-top height, not well above it; the wide sheets were recorded before the last pose change (rope VFX unchanged).

## 03 Crescent water blade (Katara cuts the chain)

- Show: p10 6:10.50-6:13.75.
  - Windup (6:10.5-6:11.5): deep crouch on the submarine deck.
  - Release (6:11.75-6:12.25): both arms snap wide and two thin arcs rise from the sea on both sides. She whirls them in a circle round her body at chest height.
  - In flight (6:13.25-6:13.5): she hurls one thin crescent overhand. It is about 2 blocks long and 0.25 thick, with a pale cyan body (#c5c7c0 to #e7e3d7 in daylight) and a bright white leading edge.
  - Impact (6:13.5): it slices the chain.
- Ours: no thrown crescent exists. The nearest are water_whip primary full (rope, `water/final/water_whip_primary_full.jpg`) and a ring launched from water_rings (code: launched as a bullet or a spinning ice disc; not in any sheet). Side-by-side: `cmp/water/03_water_whip_blade.jpg`.
- Verdict: MISSING
- Gaps:
  - There is no flat, crescent-shaped cutting projectile.
  - There is no two-arm "gather the circle, then hurl" body motion.
  - Ours shows a glowing orb at the hand for 1.6 s (the charge visual), which the show does not have.
- Suggested fix: make the launched ring (`WaterRings` tap with rings up, which currently calls `WaterBullet.fire`) fly as a crescent arc: a ribbon of about 8 points on a 120-degree arc of radius 1 block, width 0.25, with a white leading edge. Add it to `WaterProjectileVfx` as `crescentFlight()`, and use the `water_rings_release` sweep for the throw.
- Priority: M (a recurring Katara and Pakku move, and the main cutting attack).
- NOT FIXED f66b0fa4/44954941 (look): the thrown crescent now exists (tap of water_rings with rings up: 8-point 120-degree arc, radius 1, white leading-edge tube, 2.0 blocks/tick, cuts up to 12 `water_cuttable` blocks, then stops at stone). The cut and the hit show in `evidence/water/final/water_rings_crescent_m1_10fps.jpg` (holes in the leaf curtain, dummies knocked back with the clean splash). But the blade itself does not read at 10 fps: it crosses about 13 blocks in under 3 frames, and I cannot point to it in any frame with confidence. Round cap reached (4 rounds used). Next try: a slower speed (about 1.2-1.5 blocks/tick) or a longer trail, plus the overhand two-arm throw clip.

## 04 Spin-gather and thrown horizontal blade (razor ring)

- Show: p5 0:36.00-0:38.33.
  - Windup (0:36.00): low wide stance, arms out low. The swamp water circles her feet in ripple rings (0:36.33).
  - Release (0:36.67-0:37.33): she spins with her arms extended. A broad flat band of water, 4-5 blocks long at waist height, sweeps round her (pale grey-green #88988c to #c8d0cc).
  - Impact (0:38.00): the band leaves as a thin horizontal blade and cuts across the creature's face.
- Ours: water_rings_razor, modifier, tap. Sheet `water/final/water_rings_modifier_tap.jpg`. Side-by-side: `cmp/water/04_water_rings_razor.jpg`.
- Verdict: CLOSE
- Gaps:
  - Ours forms a flat ring at the waist with a white edge (+0.57 s). The ring reads, but it then orbits for 7 s.
  - The show ring exists for about 1 s and is thrown. Our evidence has no launch, so I could not judge the throw.
  - Our ring radius is about 1.2 blocks; the show band is 2-2.5 blocks.
  - Arms: the razor clip has horizontal arm circles, which match the show.
- Suggested fix: let the razor ring be thrown on a second tap as a horizontal blade (same visual as 03, flat orientation). Raise the ring radius for razor to about 2 blocks in `WaterWardVfx.forming(...)` for `WaterPhase.ICE` rings.
- Priority: L (the ring itself already reads).
- FIXED 8c113fd6 (radius part): razor ring radius 1.2 -> 2.0 (+0.1 per extra ring); the cut reach follows (radius + 0.8 = 2.8). Seen in evidence/water/final/water_rings_modifier_tap.jpg (wider ring past the pool). The throw is done with the new crescent move (step 3).

## 05 Vines seize a person

- Show: p5 0:43.50-0:44.50; Huu's vine body at 0:54-0:55.
  - Thick dark vines (about 0.3 block, #252f1d to #424c3a, matte) rise out of the water and coil round Katara from the legs to the shoulders in about 1 s. She is held upright.
- Ours: plantbending, primary, tap (seize). Sheet `water/final/plantbending_primary_tap.jpg`. Side-by-side: `cmp/water/05_plantbending.jpg`.
- Verdict: GAP
- Gaps:
  - Colour and glow: our vines are thin, bright lime, glowing helix lines (SWAMP ramp #519e33 at brightness 1.5 to 2.2). The show vines are dark and matte.
  - Thickness: ours is 0.05-0.2 block. The show is about 0.3 block, and the coils hide the body like rope.
  - Source: the show vines come up from the ground or water under the victim. Ours spiral in the air round the zombie.
- Suggested fix in `ability/water/PlantbendingVfx.java` (seize, lines 48-54):
  - Set the ribbon brightness to 0.8-1.0 and add a dark SWAMP stop of about (0.16, 0.22, 0.12).
  - Width: 0.2 to 0.3 for the vine lines, and 0.15 for the helices.
  - Start the helices at the feet with growth from the ground.
  - Add leaf and dirt debris at the base, which already exists.
- Priority: M.
- FIXED a26a5999: four 0.25-block and two 0.15-block dark matte strands grow up from under the victim's feet to 0.92 of its height in 1 s, plus up to 3 vines from nearby plants and a dirt/leaf ring; brightness 0.9 on a dark SWAMP ramp (max channel ~0.30). Seen in evidence/water/final/plantbending_primary_tap_10fps.jpg (dark coils from the legs up, no glow). Limit: the zombie is small at recorder distance and grass hides the base.

## 06 Whirlpool

- Show: p9 0:14 (water churning by the hull), 0:20-0:21 (underwater blue swirl), 0:27 (a whirlpool funnel beside the factory ship, a dark dimple with spiral foam lines, about 3-4 blocks across).
- Ours: water_spout_maelstrom, shift, tap. Sheet `water/final/water_spout_shift_tap.jpg`. Side-by-side: `cmp/water/06_water_spout_maelstrom.jpg`.
- Verdict: CLOSE
- Gaps:
  - Ours is a wide swirling disc that sits on the floor round the caster, and it reads as a whirlpool.
  - The show whirlpool is a sunken funnel with a dark centre and foam spiral lines, on open water away from the bender. Ours is a raised disc with no depression in the middle.
- Suggested fix: in `ability/water/WaterSpoutVfx.java` (maelstrom), lower the centre about 0.5-1 block below the rim (cone mesh) and darken the core. Add 3-4 white foam spiral ribbons.
- Priority: L.
- FIXED (partly) 1f14eaba: the maelstrom funnel is sunken (eye 0.85 block below a 0.45 rim, cone wall), the inner wall is a deep-blue core, and 4 white foam spiral arms turn inward. Seen in evidence/water/final/water_spout_shift_tap_10fps.jpg (5 fps). Limits: the foam reads as thin jagged white wire lines, the dark core is hard to see, and the depth is modest because the staged pool is a pit. Still CLOSE, not a match. Round-2 item 15 (travelling Avatar-State water tornado) is separate.

## 07 Waterbent fog bank (Painted Lady)

- Show: p9 0:28-0:38 and 4:08-4:55.
  - Katara stands on the ship deck and spreads her caped arms (0:31-0:32). A dense, opaque grey-white fog (#acb4bc to #bec5cb) rolls over the whole factory ship and harbour (0:28-0:38).
  - At night the fog covers the river village at waist-to-roof height (4:08-4:55) and lasts for minutes. The fog is 20+ blocks wide and 3-8 blocks tall.
- Ours: ice_breath_steam (modifier tap) and ice_breath mist (primary full). Sheets `water/final/ice_breath_modifier_tap.jpg` and `water/final/ice_breath_primary_full.jpg`. Side-by-side: `cmp/water/07_ice_breath.jpg`.
- Verdict: GAP
- Gaps:
  - Scale: our steam is small low puffs, about 2-3 blocks tall at one pool. The mist is radius 3, capped at 6 (`CondensationRules.MIST_RADIUS = 3`, `mistRadius` max 6.0). The show fog is 5-10x wider.
  - Density: ours is translucent puffs. The show fog is a nearly opaque wall that hides people inside it.
  - There is no "conceal the area" fog move (arms spread, fog rolls out from a river or lake).
- Suggested fix: add a big fog mode to ice_breath steam when the bender stands next to a large water body: raise the radius cap to about 16 for `VaporCloudConstruct.Kind.STEAM` (`core/water/CondensationRules.steamRadius`) and give it higher alpha (VAPOR ramp alpha 0.45 to about 0.8). Alternatively add a dedicated fog variant.
- Priority: M (one episode, but very iconic).
- FIXED 1698e5fe: ice_breath_steam with 5+ water sources within 10 blocks becomes a fog bank centred on the water: radius 7 + 0.27 per extra source, cap 16; 3 layers x 4 rings of large soft sprites on a new VAPOR_FOG ramp (#bec5cb..#acb4bc, alpha 0.8); rolls out in 1.8 s, lasts 30 s; caster hidden only from tick 40. Small pools keep the old small steam. The recorder stages a 9x6 pond for this take. Seen in evidence/water/final/ice_breath_modifier_tap_wide.jpg (camera ~22 blocks away: the fog covers the arena from +1.9 s). Limits: lower and more translucent than the show's wall, blocky edges at the floor, visibly thinning by +6 s in the sheet.

## 08 Bloodbending

- Show: p10 2:50-2:54 (Hama on Katara), 3:17-3:30 (Katara turns it on Hama), 4:50-4:52 (Hama on Aang and Sokka), 4:57 (victims stiff).
  - Hama's pose: hunched forward, both forearms out at chest height with elbows bent, hands clawed with fingers curled down (2:50-2:54). Later she stands upright with both arms spread wide to the sides at shoulder height, forearms angled up and claws out (4:50-4:51).
  - The victims are rigid, jerked into poses, or forced to their knees.
  - Nothing is drawn between the bender and the victim. There are no strings and no glow; only the full moon is shown (3:17).
- Ours: bloodbending, primary, full. Sheets `water/bloodbending_hold_full_caster.jpg` and `water/final/bloodbending_primary_full.jpg`; pose sheet `water/anim/water_bloodbending_release.jpg`. Side-by-side: `cmp/water/08_bloodbending.jpg`.
- Verdict: GAP
- Gaps:
  - Pose: our caster hunches with one forearm raised across the face, the other up high (release 0.2-0.65 s). From 0.85 s the right arm goes forward and the left stays up by the face. This reads as shielding the face, not as claws held out at the victim. The spread-arms puppeteer pose (4:50) is absent.
  - Strings: thin red lines with red dots (BLOOD ramp, brightness 3.2) run to the target. They are non-canon; the show has no visible link. They do help gameplay readability.
  - Tint: the purple full-moon tint over the frame is a good cue, and the show also cuts to the moon.
  - Victim: lifted and held, which is fine. The show victims are held rigid on the ground or in a kneel.
- Suggested fix:
  - `player_animation/water_bloodbending_release.json` and `water_bloodbending_charge_loop.json`: both arms forward at chest height (pitch about -70 degrees, small outward yaw), elbows bent, torso pitched forward about 15 degrees. Add short upward jerks of the forearms (5-10 degrees, 0.1 s) for "pulling strings".
  - Marionette variant: arms spread wide (roll about ±80 degrees) with forearms raised.
  - `ability/water/BloodbendingVfx.java` line 25: drop the brightness from 3.2 to about 0.6 and the alpha, or show the strings only to the caster or in first person.
- Priority: H (the defining move of the Hama episode, and our pose reads differently).
- FIXED fefa5f68: both forearms forward at chest height (arm pitch -72, yaw +/-12), torso hunch 15 deg, 8-deg string-pull jerks every ~0.5 s in the hold; marionette upright with arms spread at roll +/-80; strings brightness 3.2 -> 0.6, width 0.035 -> 0.02; victim lift 0.6 -> -0.4 (held about 0.3 block off the ground). Seen in evidence/water/final/bloodbending_primary_full_caster_10fps.jpg (Hama hold, limbs attached in all 15 frames) and bloodbending_modifier_full_caster_10fps.jpg (spread arms). Limits: the marionette reads as a T-pose (forearms not angled up); strings still thin red lines (KEPT OURS for readability); the low victim hold was not seen in an image. Follow-up 03f55d04: LIFT -0.25 (about 0.4 block clearance) so the hold GameTest (rise > 0.3) passes; full GameTest server on that branch: all 1572 required tests passed.

## 09 Drawing water out of plants

- Show: p10 3:36.33-3:38.00.
  - Katara crouches with her arms spread wide and low. Water seeps out of all the plants around her at once and forms one horizontal band at shin-to-waist height, about 4 blocks across (3:37.00). The band is deep blue with white highlights (#1e4170, #a5c2da).
  - The band sweeps inward and gathers into one mass at her hands (3:37.67-3:38.00), about 1.7 s in total.
  - The plants visibly wilt in later shots.
- Ours: plantbending_drain, modifier, full. Sheet `water/final/plantbending_modifier_full.jpg`. Side-by-side: `cmp/water/09_plantbending_drain.jpg`.
- Verdict: CLOSE
- Gaps:
  - Ours: plants go brown and several thin arcs (width 0.09) travel from individual plants to the hand, then a held mass forms. This reads as the same idea.
  - The show water rises as one ring or band round the bender before gathering. Our arcs are thin and separate.
  - Ours shows water at about +0.63-1.15 s, comparable to the show.
- Suggested fix in `ability/water/PlantbendingVfx.java` drain (around line 86):
  - Widen the arcs to about 0.2.
  - Before the arcs, add a 0.5 s horizontal ring ribbon at 0.4-0.8 block height with radius equal to the drain radius, contracting to the hands.
- Priority: L.
- FIXED 6ea45049: a 0.5 s horizontal band (0.4 wide at 0.6 block height, thin bright line at 0.8) forms at the drain radius and contracts to the hands in 5 steps, then the plant-to-hand arcs (now 0.2 wide) run and the plants wilt. Seen in evidence/water/final/plantbending_modifier_full_10fps.jpg. Limits: light cyan (shared WATER ramp) instead of deep #1e4170; the band starts at radius 5 (10 blocks across), wider than the show's ~4.

## 10 Water drawn from grass into a waist ring

- Show: p10 4:28.50-4:30.00.
  - Katara raises both arms overhead. About 20 thin vertical streaks of water rise out of the grass all round her (about 1.5 blocks tall, 4:29.00).
  - On the next beat they form one thick horizontal ring at waist height, radius about 1.5 blocks, ribbon about 0.3 block, deep blue (4:29.50).
  - She swings it out as an attack (4:30.00-4:32.00).
- Ours: water_rings, primary, tap. Sheet `water/final/water_rings_primary_tap.jpg`. Side-by-side: `cmp/water/10_water_rings.jpg`.
- Verdict: CLOSE
- Gaps:
  - The ring at the waist from +1.0 s reads well, and the radius (about 1.2 blocks) is close.
  - The source draw is a pool splash. The "streaks rising from the grass" draw is missing (the mod can drain plants, see 09).
  - Our ring ribbon looks thinner and brighter cyan than the show's deep blue (night scene, so colour is not a strong gap).
- Suggested fix: optional. When water_rings draws from plants or wet grass, emit 12-20 short vertical water ribbons from the ground ring for 0.4 s before the ring forms (`ability/water/WaterWardVfx.forming`).
- Priority: L.
- FIXED 9fb646ef (with 8c113fd6): when the caster stands on grass or plants, 16 thin water ropes (0.05 wide, 8-point ribbons) grow up to ~1.5 blocks in 0.2 s, starting 0.4 s before the strike beat, then lean in and merge into the waist ring; ring ribbon 0.13 -> 0.3 wide. Pool sources keep the splash draw. Seen in evidence/water/final/water_rings_primary_tap_10fps.jpg (trailer meadow arena). Limits: the ropes taper at both ends (slightly grass-blade-like); the ring colour is the shared light WATER ramp, not the show's night blue.

## 11 Water blob shot

- Show: p10 4:33.00-4:34.50.
  - A water blob about 0.5 block, teardrop with a white highlight, leaves the hand (4:33.0).
  - It stretches into a long streak with a bright core (4:33.5), then bursts against the target in a radial splash that knocks him down (4:34.0-4:34.5).
- Ours: water_bullet, primary, tap. Sheet `water/final/water_bullet_primary_tap.jpg`. Side-by-side: `cmp/water/11_water_bullet.jpg`.
- Verdict: CLOSE
- Gaps:
  - Ours has a teardrop with a spray tail at +0.67 s, a splash and knockback at +0.80 s, which matches the beats.
  - Our blob is small at recorder distance, and the stretched streak phase is short.
  - Our splash is spread-out droplets rather than a burst of radial spikes.
- Suggested fix: optional. Lengthen the water trail in `ability/water/WaterProjectileVfx.flight` (TRAIL_TICKS, about +50%). Add a radial spike burst mesh to `WaterLook.splash` for liquid hits.
- Priority: L.
- FIXED 1f14eaba: tap bullet trail history 3 -> 5 ticks (Kind.BULLET only; the torrent is unchanged) and 8 radial water-spike ribbons added to the tap splash. Seen in evidence/water/final/water_bullet_primary_tap_10fps.jpg (clearly longer streak). Limit: at recorder distance the spikes are hard to tell apart from the droplet spray.

## 12 Hama's twin rings into a torrent (big water blast)

- Show: p10 3:41.67-3:45.67.
  - Windup (3:41.67-3:42.00): Hama stands upright and spins two small loops of water at her hands, each about 0.5 block, with bright rims (#a5c2da).
  - Gather (3:42.33-3:43.00): she sweeps both arms out like wings, which leaves two long blades of water. She then winds the water into one spinning ring in front of her, about 1 block across.
  - Release (3:43.33-3:45.67): she drives it out as a twisting torrent, 1-1.5 blocks thick and many blocks long (#173159 to #244979 with white streaks), that fills the frame and floods Katara.
- Ours: water_bullet, primary, full (hold). Sheet `water/final/water_bullet_primary_full.jpg`. Side-by-side: `cmp/water/12_water_bullet_full.jpg`.
- Verdict: GAP
- Gaps:
  - Charge: there is no visual during the 1.8 s hold. `WaterChargeVisual.OPT_IN = Set.of("water_whip")`, so bullet is not opted in. The show charge is very visible (rings at the hands).
  - Size: our release at +0.85 s is a blob about the size of the bullet tap plus a floor wave. The show torrent is a continuous body of water 1-1.5 blocks thick from the hands to the target.
  - Shape: the show torrent is a continuous twisting column. Ours is a blob and droplets.
- Suggested fix:
  - Add `water_bullet` to `core/water/WaterChargeVisual.OPT_IN`, with two hand loops (about 0.25 block radius) during the hold, merging into one ring in front of the chest at full charge.
  - In `ability/water/WaterProjectileVfx.flight` for a charged liquid bullet: trail width `0.36 + 0.2*s` should scale with charge to about 1.2 blocks, with TRAIL_TICKS long enough to connect the hands to the bullet (a column, not a tail).
- Priority: H (Hama's and Katara's big water attack, and ours looks like a tap).
- FIXED 8ac9941e (with 664fb7e8): water_bullet opted into the charge visual with its own look: two hollow spinning hand loops (radius 0.25 to 0.5) that merge into one ring about 1 block across in front of the chest. A charged blast (Kind.BLAST) renders as one connected translucent blue tube from the hands to the head: radius 0.25 at the hands, full width 1.05 blocks from 3 blocks out, broken white foam streaks on the surface, a heavy splash with a geyser and mist at the target. The column stays 10 ticks after the hit and drains from the hand end. Gameplay: BLAST speed 1.2 -> 0.8 blocks/tick. Seen in evidence/water/final/water_bullet_primary_full_10fps.jpg (connected column, caster visible in every frame, measured ~0.5 block near the hands and ~1.0-1.1 at the far end) and water_bullet_primary_full_charge_10fps.jpg (rings at the hands merging into one ring). Limits: a smooth tube with little foam and only a slight twist; it reads as the blast, but the show torrent is wilder.

## 13 Ice daggers (swarm)

- Show: p10 3:48.33-3:53.33.
  - Hama freezes Katara's water wall. The dark-blue dome breaks into about 30 white ice fragments (3:48.33-3:49.33).
  - These become a swarm of about 20-30 small daggers or teardrops, each about 0.15-0.25 block. They are translucent steel-blue (#7e93ab) with a bright white crescent highlight on each piece.
  - The swarm hangs and drifts at the target over a volume of about 3x3 blocks (3:49.67-3:51.33). It is then hurled back at Hama, filling the space round her (3:51.67-3:53.33).
  - Total on screen: about 4 s.
- Ours: ice_claws_darts, modifier, tap. Sheet `water/final/ice_claws_modifier_tap.jpg`. Side-by-side: `cmp/water/13_ice_claws_darts.jpg`.
- Verdict: GAP
- Gaps:
  - Count: `CondensationRules.DART_COUNT = 3`. The show swarm has 20+ pieces.
  - Read: at recorder speed the three darts merge into one white horizontal bar (+0.75 s), so no individual daggers are visible.
  - Speed: ours crosses in about 0.2 s. The show daggers hang for about 1.5 s and then fly.
  - Colour: ours is opaque white. The show daggers are translucent blue with white highlights.
- Suggested fix:
  - `ability/water/IceClawsVfx.darts(...)`: add 15-20 visual-only small shard meshes (no extra damage; keep DART_COUNT for gameplay) spread in a 1.5-block cone.
  - Slow the visual flight to about 12 blocks/s.
  - Use the ICE ramp at alpha about 0.6 with a glint per shard.
  - In `client/water/WaterConstructRenderer` ICE_DART `crystal(seed, 4, 1.6f, 0.9f, 0.16f, 0.16f)`: make the shard tapered at both ends (dagger), about 0.35 block long.
- Priority: H (ice daggers recur for Hama and Katara, and ours reads as one streak).
- FIXED ff9512fb (with 1b23b859): 24 visual-only daggers (0.35 block, tapered both ends, steel-blue alpha 0.6 with rim glints) spread from the hands into a cloud of radius 1.4 about 2.2 blocks ahead, hang about 0.8 s with 0-5 tick stagger, then fly at about 12 blocks/s; the 3 real darts (DART_COUNT unchanged) hang and fly with the swarm and render the same, and arrivals are small chip bursts instead of haze. Seen in evidence/water/final/ice_claws_modifier_tap_10fps.jpg: separate daggers in the hang and in flight, no white bar, targets visible on impact. Limit: daggers are small at recorder distance; some pass through the staged pillar. Follow-up after coordinator review, b5d0cacb: daggers 0.4 block, thicker mesh, bright blue (0.36,0.62,1.0) alpha 0.72 with the white rim/glint, slow spin; hang 1.2-1.45 s with drift and bob; visual shards weave in flight (real darts stay straight so hits match). Seen in ice_claws_modifier_tap_10fps.jpg: clearly blue daggers in a loose hanging cloud for ~1.3 s, then a weaving swarm that hits both targets. Full GameTest server on that branch: all 1572 required tests passed.

## 14 Water wall / sheet shield

- Show: p10 3:47.00-3:48.00 and 4:18.33-4:18.67.
  - Katara swings an arm and a tall curved sheet of water rises between her and Hama, about 2 blocks tall and 3 wide. It is translucent mid-blue (#3c5772) with white glints, and she is visible through it (3:47.0).
  - At 4:18.33 a translucent oval sheet with bright edges stops a strike, then bursts into a radial splash (4:18.67).
- Ours: water_shield primary tap and full. Sheets `water/final/water_shield_primary_tap.jpg` and `water/final/water_shield_primary_full.jpg`. Side-by-side: `cmp/water/14_water_shield.jpg`.
- Verdict: CLOSE
- Gaps:
  - Ours reads as a water shield: a rising curved wall (tap) and a round disc (full).
  - Ours is busy with ice-like cyan facets and crystals, and is fairly opaque. The show sheet is smooth liquid, translucent, with few highlights.
  - The parry burst is not visible in our sheet.
- Suggested fix: in `ability/water/WaterWardVfx.java` (liquid shield), cut the ICE-ramp facet and chip emitters for the LIQUID phase, and raise translucency (WATER ramp alpha 0.85 to about 0.55 on the sheet). Re-record with a projectile to judge the burst.
- Priority: L.
- FIXED 77a6d20f: the liquid disc is a new liquidDisc on a WATER_SHEET ramp (alpha 0.55): soft translucent sheet particles, a faint swirl, a bright rim of two half-offset loops and one white glint per tick; no faceted bands. Ice disc, wall and sphere unchanged. Seen in evidence/water/final/water_shield_primary_tap.jpg (see-through sheet, targets visible through it). Limits: the rim reads as an arc, not a full oval; the parry burst was not re-recorded with a projectile.

## 15 Waterfall drawn into a wave and curtain

- Show: p11 6:08.50-6:15.50.
  - Katara pulls water off a waterfall into a broad wave sheet, about 1.5 blocks thick and 4-6 wide. It is pale blue (#7fa2b9 to #bcdae8) with a white foam crest (#f7fcfc), and she sweeps it horizontally across the floor (6:09.0-6:09.5).
  - Then she leaps, brings both arms overhead (6:12.5) and hauls a whole curtain off the falls (6:13.0). She slams it down as a torrent of white streaks (6:13.5) that pounds Combustion Man in spray (6:15.0).
- Ours: stream_the_water primary tap (draw) and water_bullet primary full (wave along the floor). Sheets `water/final/stream_the_water_primary_tap.jpg` and `water/final/water_bullet_primary_full.jpg`. Side-by-side: `cmp/water/15_stream_the_water.jpg`.
- Verdict: GAP
- Gaps:
  - Ours draws a ball about 0.6 block from a 1-block pool, and the full bullet adds a low floor wave of droplets.
  - There is no move that lifts a large volume of water (a wave 4+ blocks wide or a curtain) from a big source and crashes it.
  - The show colour in daylight is pale (#7fa2b9 to #bcdae8) with white foam. Ours is a more saturated blue (#2e73e6 body) with little foam.
- Suggested fix: when water_bullet full is cast next to a large source (5+ water blocks, or a waterfall/flowing column), render the blast as a wave ribbon of width about 2 and height about 1.5, with a foam crest emitter, instead of the blob. Add this to `ability/water/WaterProjectileVfx` (new `waveFlight(size)`) and the wave path in `WaterBullet`. Also consider lightening the WATER ramp mid stop (0.18, 0.45, 0.90) toward (0.45, 0.65, 0.80) for daylight.
- Priority: M.
- NOT FIXED here: superseded by round-2 gaps_water_2.md items 02 and 13 (they UPDATE this item); handled with round 2.

## 16 Palm-push water jet (invasion)

- Show: p10 6:30.50-6:31.50.
  - A waterbender thrusts both palms forward (6:30.5).
  - A long horizontal jet of white-foam water (#deeff9, #cde2ef), about 0.7 block thick and 8+ blocks long, shoots out and stays continuous for about 1 s (6:31.5).
- Ours: water_bullet, primary, full. Sheet `water/final/water_bullet_primary_full.jpg`. Side-by-side: `cmp/water/16_water_jet.jpg`.
- Verdict: GAP
- Gaps:
  - Our two-palm push pose matches (Grasp Sparrow's Tail, Push).
  - Our output is a single short blob, not a continuous jet.
- Suggested fix: the same as 12. A charged bullet should render as a connected column from the hands to the head for its whole flight.
- FIXED 8ac9941e: covered by fix 12 (connected column for the whole flight, ~8 blocks to the staged target, about 1 s on screen with the linger).
- Priority: M (covered by fix 12).

---

## Verdict counts

16 moves compared: MATCH 0, CLOSE 6 (04, 06, 09, 10, 11, 14), GAP 9 (01, 02, 05, 07, 08, 12, 13, 15, 16), MISSING 1 (03).

## Top fixes (ranked)

1. **Water whip shape** (02): make the rope 0.2-0.3 block thick (`WaterWhipVfx.lash` width), give it a high overhead arc path (`WaterWhipRules.lift`), add a hooked tip (`snap` curl width), and use an overhead-to-diagonal arm sweep (`water_whip_release.json`).
2. **Ice daggers swarm** (13): 15-20 visual shards, translucent blue with white glints, slower and visibly separate (`IceClawsVfx.darts`, ICE_DART mesh in `WaterConstructRenderer`).
3. **Big water blast = torrent** (12, 16, 15): opt water_bullet into the charge visual (`WaterChargeVisual.OPT_IN`) with twin hand loops. Render a charged bullet as a continuous column 1-1.5 blocks thick (`WaterProjectileVfx.flight` trail width and length).
4. **Bloodbending pose** (08): arms forward with clawed hands and small jerks, plus a spread-arms variant (`water_bloodbending_*.json`). Tone the red strings down to faint or caster-only (`BloodbendingVfx` brightness 3.2).
5. **Crescent water blade** (03): a thrown flat crescent for a launched ring (`WaterRings` launch, new `WaterProjectileVfx.crescentFlight`).
6. **Plant vines dark and matte** (05, 01): SWAMP ramp to dark moss (#2c3a26), brightness at most 1, vines 0.2-0.3 block, growing from the ground (`PlantbendingVfx`).
7. **Huu construct scale and silhouette** (01): about 5 blocks tall, a vine-heap model instead of an iron golem at 2.7 blocks (`WaterEntities.HUU_VINE sized`, `HuuVineRenderer`). Remove the lime helix.
8. **Fog bank** (07): a large, dense steam or fog mode (radius up to about 16, alpha about 0.8) next to large water (`CondensationRules.steamRadius`, `VaporCloudConstruct`).
9. **Plant drain gather ring** (09): a contracting horizontal ring before the arcs, with arcs widened to about 0.2.
10. **Liquid shield translucency** (14): fewer ice facets on the LIQUID shield, alpha about 0.55 (`WaterWardVfx`).

## Re-record wanted (10 fps, judged only partly from the existing sheets)

- water_whip primary tap and full, side camera at 10 fps: to measure the arc height and the arm path. The sheets are only about 3.3 fps around the strike.
- water_rings tap with rings up (the launch) and water_rings_razor launch: the throw is not in any sheet.
- plantbending primary full (Huu construct), with the camera 6-8 blocks away and the whole construct in frame for 8 s, plus a grab on a mob.
- bloodbending primary and modifier, front-on caster camera: to judge the arm and claw pose in-game rather than from the JSON projection.
- ice_claws_darts at 10 fps: dart flight is about 0.2 s, so the darts blur into one streak in the sheet.
- water_bullet primary full at 10 fps, including the hold: to judge the charge and the release size.
- ice_breath steam and primary full, wide camera (15+ blocks): to judge the fog scale against the show's fog bank.
- water_shield primary full with an arrow fired into it: the parry burst has not been seen.

## Source draw (owner priority: each ability shows where it takes the water from)

Shared core: WaterSourceDraw + SWaterSourceDrawPacket + WaterSourceDrawClient (01911aeb, merged 2380d922). Source order: nearest drawable block (water, ice, snow, cauldron), flowing water, water skin, rain, plants, condensation. The draw takes 6-12 ticks (0.3-0.6 s) and arrives on the strike tick; it never delays the cast. Design: source_draw_design.md. GameTests: SourceDrawGameTests (14). Evidence: evidence/water/source-draw/.

- SOURCE-DRAW stream_the_water: 01911aeb, seen (stream_the_water_water.jpg: stub rises at the pond 4-6 blocks away, arched ribbon pond to hands, fades into the held mass).
- SOURCE-DRAW water_whip: 01911aeb, seen for pond (water_whip_water.jpg) and snow (water_whip_snow.jpg: ribbon leaves the snow mound with chips and spray; the white-to-blue fade is faint). Water skin (water_whip_skin.jpg) and rain (water_whip_rain.jpg): WEAK, the pour loop at the hip and the rain streaks are hard to see at recorder distance; first-person skin not recorded.
- SOURCE-DRAW water_rings: 01911aeb, seen (water_rings_water.jpg).
- SOURCE-DRAW plantbending: 01911aeb, seen (plantbending_plant.jpg: thin streaks from many plants, plants turn brown, mass in the hands).
- SOURCE-DRAW water_spout: 01911aeb, seen (water_spout_water.jpg, recorded in phase B: ribbon reaches the hands, then the spiral forms).
- SOURCE-DRAW water_cloak: 01911aeb, seen but partly hidden (water_cloak_water.jpg: a dummy in front of the pond hides part of the arc).
- SOURCE-DRAW ice_claws: 01911aeb, seen from a pond (ice_claws_water.jpg); the dry-ground condensation draw is checked by GameTest only.
- SOURCE-DRAW healing: 01911aeb, WEAK (healing_water.jpg: the staged puddle is next to the caster, so only a swirl at the hands reads).
- SOURCE-DRAW ice_sled, ice_breath, phase_change: 01911aeb, hooked and checked by GameTest; NOT seen in images.
- SOURCE-DRAW water_bullet: cedd958d, seen (water_bullet_water.jpg: stub rises at the pond, arc to the hands, then the bullet leaves). Covers L, frozen R and the charged ground wave next to a lake (ground wave by GameTest only).
- SOURCE-DRAW water_shield: cedd958d, seen (water_shield_water.jpg: arc arrives, then the wall rises). The curtain draws pond to hands (GameTest only).
- SOURCE-DRAW ice_spear: cedd958d, seen (ice_spear_water.jpg: arc arrives, white spear leaves, target hit).
- SOURCE-DRAW ice_prison: cedd958d, seen but WEAK on order (ice_prison_water.jpg: the creep starts on the press, so the arc arrives with the ice, not before it).
- Not hooked by design: bloodbending (no world water), plantbending seize/vine, snowball bullet and ice wall (no water taken). Tests: 21 source-draw GameTests; full server "All 1602 required tests passed" on the phase B branch.
