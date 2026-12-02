# Final review: waterbending (47 ability ids, 16 families)

Reviewer: final-review session, branch `review-water` from origin/dev a6dd56ca. No mod code changed.
Evidence: I recorded ALL water takes again in one client run (`build_scripts/showcase/run_showcase.sh water`,
65 takes, all `ok`, no action-bar refusals). Reason: most committed sheets were older than aaea13af (recorder
camera fix) or older than the latest look changes (Tai Chi retime 36139c66, ice claws beat 553a6343, phase
change 713fa7f9/67d80b35), and 24 variant ids had no sheet at all. The new wide contact sheets are in
`docs/superpowers/evidence/water/final/<family>_<take>.jpg` (plus 5 `_caster.jpg` close-ups that I used).
The older sheets in `evidence/water/` are left in place.

Judged strictly by the LANE_RULES "Token-efficient mode" rule: would a viewer recognise the ability from the
show in this frame; main effect visible at recorder distance; caster/target not hidden for more than a
moment; taps need about 0.3-0.4 s anticipation, held/charged moves a long windup. Water is judged against
Tai Chi (flowing, circular, push-pull). Plantbending and Bloodbending are judged against their own spec
style (Foggy Swamp stiff propeller arms; rigid puppeteer), not Tai Chi.

Sound: `WaterSoundCatalog` makes windup/release/impact/loop cues for all 16 families (101 cues in
`build_scripts/water_sounds_manifest.json`), and every family class (`ability/water/*.java`) plays cues
through `WaterSoundCues`. Contact sheets carry no audio, so I did not hear the cues.

Frame references are "take @ time" (time after the release marker, as printed on the sheet).

| id | verdict | frames | finding and fix proposal |
|---|---|---|---|
| stream_the_water | PASS | stream_the_water_primary_tap @1.0-8.0; _primary_full @1.15-8.0 | The draw arrives as a spray burst at the pool, then a glossy blue ball is held at the lead hand for the whole hold. No stream ribbon from the source is visible (the mass appears from a burst). Droplets still pile up at the feet in a long hold and the ball covers the caster's hip. Fix: a 0.3 s ribbon from source to hand, fewer falling droplets, hold the ball at chest height. |
| stream_the_water_freeze | PASS (lane-water re-judge, was FAIL) | stream_the_water_modifier_tap @0-1.45 | Staged owned mass at the hand; R turns it with a frost burst @0.57 into a clear ice bolus @1.0-1.45, held to the end. |
| stream_the_water_return | PASS (lane-water re-judge, round 2, was FAIL) | stream_the_water_shift_tap @0.67-1.62 | Mass held until the strike beat, then a tall water arc from the hand down into the pool @0.78-1.5, drops land in the pool, gone @1.75. Round 1 stray ice-blue shape was the arc ribbon seen end-on; fixed. |
| water_bullet | PASS | water_bullet_primary_tap @0.67-1.15; _primary_full @0.73-1.35 | Tap: 0.67 s rock-back and push, a teardrop with spray tail hits and throws the zombie. Full: a bigger blast and a wave along the floor that throws the target far. The 1.8 s hold has no charge visual (no growing mass between the palms). Fix: grow a water ball between the palms during the hold. |
| water_bullet_frozen | PASS | water_bullet_modifier_tap @0.53-1.15 | 0.5 s windup, white faceted slug, hit with ice chips and knockback. A grey haze stays at the caster for about 1 s. Spec says it "leaves ice on impact": only scattered chips, no ice patch. Optional: a small ice decal or block patch at the hit. |
| water_bullet_snowball | PASS (lane-water re-judge G2, was WEAK) | water_bullet_shift_tap.jpg @0.78-1.3 | Round white snow clump with a short soft trail @0.78, snow puff and flakes on the hit @0.95-1.3. Ball is small at recorder distance. |
| water_whip | PASS weak (lane-water re-judge G3, was WEAK) | water_whip_primary_full.jpg @-1.58-0.0, 0.70-0.93 | A glowing water orb with spinning ribbons and drips gathers at the right hand from -1.58 s and grows until the release; a thin tapered rope from palm to target with a bright flash at the tip on the 0.70 strike, knockback. Weak: rope thin at recorder distance, tip flick not visible as a curl, the full orb covers the torso on the hand side. |
| water_whip_ice | PASS weak (lane-water re-judge G3, was WEAK) | water_whip_modifier_tap.jpg @0.55-1.5 | Rope to the target @0.55; a chunky faceted pale-cyan ice mass grips the target end @0.67-1.02; target hauled back with it @1.15-1.5; nothing left behind. Weak: the ice mass is a blob of facets, not a clean cuff, and partly covers the target for a few ticks. |
| water_whip_kick | PASS | water_whip_shift_tap @0.6-1.15 | High arcing kick with a water crescent at the foot and a low stream along the floor that throws the target. The crescent covers the caster's upper body for about 0.5 s: acceptable. |
| water_shield | PASS (lane-water re-judge G2, was WEAK) | water_shield_primary_full.jpg @0.83-6.5 | Over-the-shoulder camera: a large round water-and-ice disc at the hands from 0.83 s, caster visible beside it. The staged arrow and the parry splash are not visible in the sheet (parry unverified). |
| water_shield_ice_wall | PASS | water_shield_modifier_tap @0.67-1.98 | 0.67 s windup, white flash, ring on the floor, translucent ice column with chips. Reads as an ice wall. The wall is the vanilla ice block look (lane finding, still open). |
| water_shield_sphere | PASS | water_shield_shift_tap @1.13-6.53 | Rotating water bands form a cage round the caster, who stays visible inside, then drop as a shower. It reads as bands, not a closed sphere; acceptable. The cage clips the left frame edge (recorder framing). |
| water_spout | PASS | water_spout_primary_tap @1.0-6.7; _primary_full @1.15-8.0 | Coiling helix column lifts the caster, who stays visible on top; the column ends and the caster drops. The full hold is not visibly taller at this framing (camera re-frames). Optional: solid water core inside the helix. |
| water_spout_drill | PASS weak (lane-water re-judge G2, was WEAK) | water_spout_drill_modifier_tap.jpg @0.67-1.98 | Over-shoulder camera: the twisting jet hits the stone face @0.67, chips and grit burst @0.9-1.6, a dark bore hole is clear @1.5-2.0. Weak: the caster is almost out of frame at the left edge. |
| water_spout_maelstrom | PASS | water_spout_maelstrom_shift_tap @0.9-6.9 | Wide swirling whirlpool disc round the caster for 6 s; clearly a maelstrom. No mob in reach, so the pull is unseen. Fix (recorder): place a mob at the rim. |
| water_rings | PASS (lane-water re-judge G2, was WEAK) | water_rings_primary_full.jpg @1.15-8.0 | Three thin separate rings at waist, chest and head height with gaps; caster visible between them for the whole hold. Top ring nearly edge-on. |
| water_rings_razor | PASS | water_rings_razor_modifier_tap @0.57-8.0 | A flat ring with a bright white edge circles the waist for 7 s; reads as a sharp ring. No target in reach, so the cut is unseen. |
| water_rings_suspend_rain | PASS weak (lane-water re-judge G2 round 3, was WEAK) | water_rings_suspend_rain_shift_tap.jpg @0-1.45-5.8 | Real rain falls from the first frame; from 1.45 s round white drops hang in the field while rain keeps falling around it, until ~5.8 s. Weak: the beads are large and spread across the whole frame; no arrow seen hanging. |
| ice_claws | PASS (lane-water re-judge G2, was WEAK) | ice_claws_primary_tap.jpg @0.55-1.17 | Tall white claw arcs on the 0.55 beat rake a dummy 2 blocks ahead, which is knocked back. Talons on the hands are small at this distance. |
| ice_claws_darts | PASS | ice_claws_darts_modifier_tap @0.67-1.15 | Gather, darts fly as a white streak and hit both mobs with chips and knockback. Clear. |
| ice_claws_gauntlet | PASS weak (lane-water re-judge G2b round 2, was WEAK) | ice_claws_shift_tap_caster.jpg @1.0-8.0 | An ice sheath with three knuckle claws now sits ON the animated right arm; the fist rises into a guard pose with the gauntlet clearly visible @1.0-1.9, then the arm returns to the hip with the claws still visible. Weak: small and bluish once the arm is at the hip; frost flakes invisible at this distance. |
| ice_breath | PASS weak (lane-water re-judge G2 round 2, was WEAK) | ice_breath_primary_full.jpg @0.33-3.5 | Exhale crosses first (0.33-0.92, still a hard bright streak there), then a soft pale blue-white cloud with sparkle at the targets @1.2-3.5; both targets show through. Weak: the streak in the exhale, and the 1.8 s inhale has no cue. |
| ice_breath_steam | PASS (lane-water re-judge, round 2, was FAIL) | ice_breath_modifier_tap @1.0-8.0 | Soft white steam cloud rises from its pool 5 blocks ahead, 2-3 blocks tall, partly hides the dummies; caster outside it and visible in every frame; no streak sprites, nothing on the camera. Boil bubbles not seen in the sheet. |
| ice_breath_condense | PASS | ice_breath_shift_tap @0.57-1.45 | Mist puff at the caster @1.0 condenses into water drops and a held mass. Reads as water drawn from the air. Afterwards it looks the same as Stream the Water. |
| water_cloak | PASS weak (lane-water re-judge G2, was WEAK) | water_cloak_primary_tap.jpg @0.25-8.0 | Water arms from the shoulders sweep out and strike the staged dummy @0.25-1.0; head visible. Weak: a wide water band stays over the caster's chest for the take. |
| water_cloak_octopus | PASS weak (lane-water re-judge G2, was WEAK) | water_cloak_modifier_tap.jpg @0.25-8.0 | Several tendrils fan out at different heights and fling the staged dummy @0.25-1.0, then keep weaving. Weak: separate strikes hard to count, tendrils partly cover the caster. |
| water_cloak_ice_spears | PASS (lane-water re-judge, was FAIL) | water_cloak_shift_tap @0.25-8.0 | A tendril lashes at the staged dummy @0.25; long pointed translucent ice spears stand on the tendril ends through the take; head visible in every frame (white swirl beside it). The struck dummy is knocked out of reach after ~1 s. |
| ice_spear | PASS (lane-water re-judge, was FAIL) | ice_spear_primary_tap @0.18-0.6; _primary_full @0.45-1.98 | Tap: heel kick @0.18-0.3, spear streak leaves @0.42 (strike beat via WaterStrikes), zombie hit and thrown @0.6. Hold: staged water ring under the zombie; ice erupts and throws it high @0.73, ice stays. Limit: the spike is a 2-block ice mass, not a pointed spike. Discs and encase also on their beats now (discs @0.70, encase @1.27). |
| ice_spear_discs | PASS weak (lane-water re-judge G2b round 2, was WEAK) | ice_spear_modifier_tap.jpg @0.65-1.33 | Round pale-blue ice discs (~0.85 block, slower flight) fly in a fan with short soft trails and hit both zombies @1.1. Weak: discs look oval when tilted and the rim is subtle. |
| ice_spear_anchor | PASS weak (lane-water re-judge, round 2, was FAIL) | ice_spear_anchor_shift_tap @0.53-1.98 | Side camera, wall in view; nothing on the wall until the throw, stream to the wall @0.53-0.78, tapered ice spear planted in the wall @0.67 with a frost puff, stays. Weak: one block long, small in frame; caster cut at the left edge. |
| ice_prison | PASS weak (lane-water re-judge G2b round 2, was WEAK) | ice_prison_primary_full.jpg @0.63-8.0 | A deep-blue water envelope closes over the target @0.63, then a smooth round pale-cyan ice dome stands for the take (round ellipsoid block shell under a rendered shell). Weak: plain surface, target only faint inside; the sheet skips the bottom-up freeze frame. |
| ice_prison_encase | PASS weak (lane-water re-judge G2b round 2, was WEAK) | ice_prison_modifier_tap.jpg @1.45-8.0 | A fitted faceted ice shell climbs the zombie in ~0.4 s @1.45 with a frost burst, then stays around it for the whole bind (no block cube). Weak: the shell hugs the body, so it is small at recorder distance. |
| ice_prison_line | PASS | ice_prison_line_shift_tap @0.18-1.98 | An ice wall grows from the caster to the target and throws the zombie into the air. It reads as a solid wall rather than twisting columns, and it starts at 0.18 s; acceptable because it grows along the line. |
| ice_sled | PASS (lane-water re-judge, was FAIL) | ice_sled_primary_tap @0.57-8.0 | Translucent ice board with a pointed bow under both feet, spray behind, side camera following on an open lane. Limit: ride pose reads as a bent-leg lean, not a deep squat. |
| ice_sled_ramp | PASS weak (lane-water re-judge, was FAIL) | ice_sled_modifier_tap @0.18-1.98 | Side camera; an ice staircase stands up the wall face with a block on top. Weak: it appears whole @0.18 (no growth), before the arm move. |
| ice_sled_mist_step | PASS weak (lane-water re-judge G3, was WEAK) | ice_sled_shift_tap.jpg @0.57-2.75 | The caster hops into the staged channel; chunky pale-cyan ice crystal clusters rise from the water under and ahead of the feet @1.0-1.88 with mist puffs; the caster lands on the far floor @2.3-2.75 and stays visible. Weak: a spiky crystal field more than separate stepping pillars, on the old flat slab; nothing after 3 s in an 8 s take. |
| phase_change | PASS | phase_change_primary_tap @0-1.05 | Held mass through a 0.9 s sink and turn, freezes on the beat with a ring flash, the ice slug flies and knocks the zombie back. Note on the coordinator's "2-tick tap windup": the 2 ticks are the recorder key hold; the visible anticipation is 0.9 s. |
| phase_change_counter | PASS | phase_change_modifier_tap @0-1.5 | The enemy's mass is drawn in, the bender squats, a ring sweeps round and an ice shard goes back to the zombie @1.40. A grey haze stays round the caster for about 0.5 s. |
| phase_change_tunnel | PASS (lane-water re-judge G2, was WEAK) | phase_change_tunnel_shift_tap.jpg @0.78-1.98 | Per-take over-shoulder camera: a door-shaped opening appears in the ice @0.78 with a large white steam puff from the mouth; caster and opening both visible. |
| healing | PASS | healing_primary_tap @0.7-2.08; _primary_full @0.8-4.63 | A glowing water band spirals round the healer with rising droplets; body stays readable. The full hold shows nothing for 1.8 s: the glove should glow on the hands DURING the hold (spec: "L hold: watery glove"). |
| healing_ally | PASS | healing_modifier_full @0.77-4.58 | An arcing water stream goes from the hands to the villager with sparkles round it. Clear. |
| healing_cleanse | PASS | healing_shift_full @1.4-2.03 | Black ink is drawn out of the poisoned villager, then sparkles. Small at recorder distance. |
| plantbending | PASS (lane-water re-judge G2, was WEAK) | plantbending_primary_tap.jpg @0.65-2.2 | The zombie is hit when the glowing vines wrap it @0.65 (no early hit). Full take unchanged. |
| plantbending_drain | PASS | plantbending_modifier_full @1.15-8.0 | Plants turn brown and water arcs from them to the caster's hand. Clear. |
| plantbending_liquids | PASS weak (lane-water re-judge G2, was WEAK) | plantbending_shift_full.jpg @0.63-8.0 | The held mass is pink (regeneration potion), not plain blue. Weak: small, with blue spray around it. |
| bloodbending | PASS | bloodbending_primary_full @0.27-6.58 | Full-moon tint, hunched puppeteer pose, red strings to the target, target lifted and held. Clearly not Tai Chi, as the spec wants. |
| bloodbending_marionette | PASS | bloodbending_modifier_full @0.25-6.53 | Strings to the target, which is walked into the villager and forced to hit it @1.05. The target leaves the right frame edge @1.6 (recorder framing). |

**Totals: 20 PASS / 18 WEAK / 9 FAIL.**

**After the lane-water Group 1 pass (2026-12-02): 28 PASS (2 of them weak) / 19 WEAK / 0 FAIL.**

**After the lane-water Group 2 pass (2026-12-02): 40 PASS (8 of them weak) / 7 WEAK / 0 FAIL.** Rows marked "lane-water re-judge G2"; evidence file names are in the rows. The 9 FAIL rows were fixed and re-judged by lane-water from new sheets in `evidence/water/final/` (verdicts marked "lane-water re-judge"). Evidence files (family_variant_hold): freeze = stream_the_water_modifier_tap.jpg, return = stream_the_water_shift_tap.jpg, steam = ice_breath_modifier_tap.jpg, cloak ice spears = water_cloak_shift_tap.jpg, ice spear = ice_spear_primary_tap.jpg + ice_spear_primary_full.jpg, anchor = ice_spear_shift_tap.jpg, sled = ice_sled_primary_tap.jpg, ramp = ice_sled_modifier_tap.jpg, mist step = ice_sled_shift_tap.jpg; discs = ice_spear_modifier_tap.jpg and encase = ice_prison_modifier_tap.jpg re-recorded (on the strike beat now, look still WEAK). The `_caster.jpg` close-ups of sled and cloak are from the old run.

Common findings:
- 5 of the 9 FAILs are mostly staging problems: the effect is not in the take (freeze/return with no held mass,
  anchor and ramp hidden behind the staged pillar, iceberg spike with no source under the target). These need a
  recorder roster fix first, then a new judgement. Ice Sled (all 3), Ice Breath steam and Cloak ice spears are
  real look failures.
- Anticipation: Ice Spear, Ice Spear discs and Ice Prison encase take effect at 0.18-0.2 s, before the strike beat.
  The Tai Chi timing test checks the clips, not the moment the effect spawns. Apply the darts fix (effect on the
  clip's strike beat via WaterStrikes) to these three.
- Held moves with no charge visual: Water Bullet, Water Whip, Ice Breath full and Healing show nothing during the
  1.8 s hold. Add a hand/chest build-up during the hold.
- Effects that cover the caster for the whole take: Water Cloak (all 3) and Water Rings full.

Recorder notes: one client run, 65 takes, `_status.json` ok. The default camera cannot see effects that go INTO a
block ahead of the caster (tunnel, drill) or that are behind the staged pillar (anchor, ramp). The Ice Sled take
runs the camera into the wall. Tap sheets of Healing ally/cleanse, Plantbending drain/liquids and Bloodbending
were recorded; I judged these ids from their full takes (I spot-checked the Healing tap).


**After the lane-water Group 2b pass (2026-12-02): 44 PASS (12 of them weak) / 3 WEAK / 0 FAIL.** Still WEAK: water_whip (no hold visual), water_whip_ice (thin ice end), ice_sled_mist_step (thin slabs). Ruling: the encasement holds the target with the arm binding + slowness + a jump block and a fitted shell entity, no side/roof ice blocks (cost if wrong: a held target could be pushed sideways; restore blocks in IcePrisonRules.encase).

**After the lane-water Group 3 pass (2026-12-02): 47 PASS (15 of them weak) / 0 WEAK / 0 FAIL.** water_whip has a charge-hold build-up (WaterChargeVisual/WaterChargeTicker, opt-in by id); ice whip end = chunky ice grip; mist step = rising ice crystal pillar constructs (client-drawn, no extra blocks).
