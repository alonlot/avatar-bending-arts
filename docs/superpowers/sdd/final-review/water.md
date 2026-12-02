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
| water_bullet_snowball | WEAK | water_bullet_shift_tap @0.78-1.15 | The snow drift is staged and the throw lands, but the projectile is the same white streak as the frozen slug: no round snowball and no snow puff on the hit. A viewer cannot tell it from R. Fix: round white ball with a short soft trail, burst of snow flakes on impact. |
| water_whip | WEAK | water_whip_primary_tap @0.70-1.27; _primary_full @0.70-1.15 | 0.7 s Single Whip windup and a hit with knockback: good timing. But the lash is a wide flat water lens from hand to target, not a rope, and the 1.8 s full hold looks the same as the tap (no charge visual, no longer or heavier whip). Fix: thinner tapered rope that trails the palm and cracks at the end; on a full hold a visibly longer, thicker whip and a hand-water glow during the hold. |
| water_whip_ice | WEAK | water_whip_modifier_tap @0.55-1.5 | The haul reads (the zombie is pulled to the caster @1.15-1.5). But the whip is plain liquid blue; the "frozen far end" is only a white puff that stays behind at the old target spot for 1 s. Fix: a white-blue ice segment on the far third of the whip that grips the target and comes back with it. |
| water_whip_kick | PASS | water_whip_shift_tap @0.6-1.15 | High arcing kick with a water crescent at the foot and a low stream along the floor that throws the target. The crescent covers the caster's upper body for about 0.5 s: acceptable. |
| water_shield | WEAK | water_shield_primary_tap @0.63-3.2; _primary_full @0.83-6.98 | From the recorder angle the shield is a tall narrow water slab about 2 blocks in front of the caster: it reads as a water pillar, not a disc held at the hands. Caster pose at this distance looks neutral. No projectile, so the parry is unseen. Fix: round disc wider than tall, at arm's length and centred on the hands, Ward-off pose held; stage an arrow for the parry. |
| water_shield_ice_wall | PASS | water_shield_modifier_tap @0.67-1.98 | 0.67 s windup, white flash, ring on the floor, translucent ice column with chips. Reads as an ice wall. The wall is the vanilla ice block look (lane finding, still open). |
| water_shield_sphere | PASS | water_shield_shift_tap @1.13-6.53 | Rotating water bands form a cage round the caster, who stays visible inside, then drop as a shower. It reads as bands, not a closed sphere; acceptable. The cage clips the left frame edge (recorder framing). |
| water_spout | PASS | water_spout_primary_tap @1.0-6.7; _primary_full @1.15-8.0 | Coiling helix column lifts the caster, who stays visible on top; the column ends and the caster drops. The full hold is not visibly taller at this framing (camera re-frames). Optional: solid water core inside the helix. |
| water_spout_drill | WEAK | water_spout_drill_modifier_tap @0.67-1.38 | A horizontal twisting column goes from the hand into the stone cube for about 0.6 s, but the bore is on the far face: only two small dark holes show @1.38. A viewer sees water hitting a wall. Fix: chip and dust burst at the contact point while drilling; per-profile recorder camera (same need as the tunnel). |
| water_spout_maelstrom | PASS | water_spout_maelstrom_shift_tap @0.9-6.9 | Wide swirling whirlpool disc round the caster for 6 s; clearly a maelstrom. No mob in reach, so the pull is unseen. Fix (recorder): place a mob at the rim. |
| water_rings | WEAK | water_rings_primary_tap @1.0-8.0; _primary_full @1.15-8.0 | Tap: one ring at the waist, reads. Full: the three rings merge into a tall coil wall that hides the caster's body for 7 s; it looks like the spout helix, not three rings at waist, chest and head height. Fix: three thin separate rings with gaps, radius about 1.5 blocks, so the caster is visible between them. |
| water_rings_razor | PASS | water_rings_razor_modifier_tap @0.57-8.0 | A flat ring with a bright white edge circles the waist for 7 s; reads as a sharp ring. No target in reach, so the cut is unseen. |
| water_rings_suspend_rain | WEAK | water_rings_suspend_rain_shift_tap @1.55-6.0 | Ice shards hang in the air for 4.5 s, but no rain is falling before the cast, so the take shows ice crystals, not rain being frozen. Large shards near the camera fill the foreground. Fix: stage rain, show drops slow and freeze over 0.3 s; smaller drop-sized shards; stage an arrow that stops in the field. |
| ice_claws | WEAK | ice_claws_primary_tap @0.53-1.27 | Strike on the 0.5 s beat (Tai Chi retime holds). The claws on the hands are not visible at recorder distance and the rake is two small white arcs; no target in reach. Fix: visible ice talons on both hands from the chamber on, longer arcs, stage a target at 2 blocks. |
| ice_claws_darts | PASS | ice_claws_darts_modifier_tap @0.67-1.15 | Gather, darts fly as a white streak and hit both mobs with chips and knockback. Clear. |
| ice_claws_gauntlet | WEAK | ice_claws_shift_tap_caster @1.0-8.0 | A small white-blue glow at one hand for 7 s, even in the close-up. Not a hand sheath. Fix: ice shell around the forearm and fist (faceted, 1.3x hand size), parry flash when hit. Same finding as the lane's own. |
| ice_breath | WEAK | ice_breath_primary_tap @0.67-1.5; _primary_full @0.38-5.53 | Tap: inhale, then a strong white frost cone to the target: good. Full: the freezing cloud appears AT the targets @0.38, before any breath crosses, then covers both targets for 5 s. The 1.8 s inhale has no visible cue at this distance. Fix: long exhale stream from the mouth that builds the cloud, cloud life about 2 s and thinner; chest/shoulder drop visible on the inhale. |
| ice_breath_steam | PASS (lane-water re-judge, round 2, was FAIL) | ice_breath_modifier_tap @1.0-8.0 | Soft white steam cloud rises from its pool 5 blocks ahead, 2-3 blocks tall, partly hides the dummies; caster outside it and visible in every frame; no streak sprites, nothing on the camera. Boil bubbles not seen in the sheet. |
| ice_breath_condense | PASS | ice_breath_shift_tap @0.57-1.45 | Mist puff at the caster @1.0 condenses into water drops and a held mass. Reads as water drawn from the air. Afterwards it looks the same as Stream the Water. |
| water_cloak | WEAK | water_cloak_primary_tap @0.57-8.0 | Water climbs onto the shoulders and forms a hump with short loops round the head; it covers the head and upper body for the whole 7 s. No tentacle arms reach out. Fix: water on the back and shoulder blades only, two arms that extend from the shoulders, head kept clear. |
| water_cloak_octopus | WEAK | water_cloak_modifier_tap @0.57-8.0; _caster @0.57-8.0 | Close-up shows curling tendrils, but they wrap round the body; at recorder distance it is a blue blob over the upper body for 7 s. No tendril strikes out (no target). Fix: six tendrils rooted at the back that reach 3-4 blocks out and move independently; stage targets in reach. |
| water_cloak_ice_spears | PASS (lane-water re-judge, was FAIL) | water_cloak_shift_tap @0.25-8.0 | A tendril lashes at the staged dummy @0.25; long pointed translucent ice spears stand on the tendril ends through the take; head visible in every frame (white swirl beside it). The struck dummy is knocked out of reach after ~1 s. |
| ice_spear | PASS (lane-water re-judge, was FAIL) | ice_spear_primary_tap @0.18-0.6; _primary_full @0.45-1.98 | Tap: heel kick @0.18-0.3, spear streak leaves @0.42 (strike beat via WaterStrikes), zombie hit and thrown @0.6. Hold: staged water ring under the zombie; ice erupts and throws it high @0.73, ice stays. Limit: the spike is a 2-block ice mass, not a pointed spike. Discs and encase also on their beats now (discs @0.70, encase @1.27). |
| ice_spear_discs | WEAK | ice_spear_discs_modifier_tap @0.18-0.53 | Leaves @0.18 s (no anticipation) as one broad white streak; no disc shapes and no fan. Hits two mobs. Fix: 3-5 spinning flat discs in a fan, on the strike beat. |
| ice_spear_anchor | PASS weak (lane-water re-judge, round 2, was FAIL) | ice_spear_anchor_shift_tap @0.53-1.98 | Side camera, wall in view; nothing on the wall until the throw, stream to the wall @0.53-0.78, tapered ice spear planted in the wall @0.67 with a frost puff, stays. Weak: one block long, small in frame; caster cut at the left edge. |
| ice_prison | WEAK | ice_prison_primary_tap @0.42-1.98; _primary_full @0.30-1.98 | Tap creeping ice: low sweep, a frost line runs to the target and ice locks the feet: good. Full ice dome: a large stepped mound of vanilla ice appears complete @0.30, with no water envelope first, and fills a third of the frame. Fix: water wraps the target for about 0.5 s, then freezes from the bottom up into a rounded dome. |
| ice_prison_encase | WEAK | ice_prison_modifier_tap @0.18-1.98 | The ice blocks are around the target @0.18 s, before the push of the clip (no anticipation, no growth). It reads as ice blocks placed, not a freeze. Fix: on the strike beat, ice grows up the body over 0.3 s with a frost flash. |
| ice_prison_line | PASS | ice_prison_line_shift_tap @0.18-1.98 | An ice wall grows from the caster to the target and throws the zombie into the air. It reads as a solid wall rather than twisting columns, and it starts at 0.18 s; acceptable because it grows along the line. |
| ice_sled | PASS (lane-water re-judge, was FAIL) | ice_sled_primary_tap @0.57-8.0 | Translucent ice board with a pointed bow under both feet, spray behind, side camera following on an open lane. Limit: ride pose reads as a bent-leg lean, not a deep squat. |
| ice_sled_ramp | PASS weak (lane-water re-judge, was FAIL) | ice_sled_modifier_tap @0.18-1.98 | Side camera; an ice staircase stands up the wall face with a block on top. Weak: it appears whole @0.18 (no growth), before the arm move. |
| ice_sled_mist_step | WEAK (lane-water re-judge, round 2 of 3, was FAIL) | ice_sled_shift_tap @1.0-2.3 | The caster hops across a staged water channel; thin flat ice slabs form at water level under and ahead of the feet @1.0-1.9, lands on the far side @2.3. Weak: slabs are thin and faint, not pillars; nothing after 2.75 s. Round 1 piled floating ice blocks (fixed). |
| phase_change | PASS | phase_change_primary_tap @0-1.05 | Held mass through a 0.9 s sink and turn, freezes on the beat with a ring flash, the ice slug flies and knocks the zombie back. Note on the coordinator's "2-tick tap windup": the 2 ticks are the recorder key hold; the visible anticipation is 0.9 s. |
| phase_change_counter | PASS | phase_change_modifier_tap @0-1.5 | The enemy's mass is drawn in, the bender squats, a ring sweeps round and an ice shard goes back to the zombie @1.40. A grey haze stays round the caster for about 0.5 s. |
| phase_change_tunnel | WEAK | phase_change_tunnel_shift_tap @0.67-1.98 | At the default camera the opening is a thin dark slit at the slab's corner and no steam is visible. The lane's PASS needs a `SHOWCASE_CAMERA` override that the roster does not have. Fix: per-profile recorder camera (over the shoulder) and a bigger steam puff at the bore mouth. |
| healing | PASS | healing_primary_tap @0.7-2.08; _primary_full @0.8-4.63 | A glowing water band spirals round the healer with rising droplets; body stays readable. The full hold shows nothing for 1.8 s: the glove should glow on the hands DURING the hold (spec: "L hold: watery glove"). |
| healing_ally | PASS | healing_modifier_full @0.77-4.58 | An arcing water stream goes from the hands to the villager with sparkles round it. Clear. |
| healing_cleanse | PASS | healing_shift_full @1.4-2.03 | Black ink is drawn out of the poisoned villager, then sparkles. Small at recorder distance. |
| plantbending | WEAK | plantbending_primary_tap @0.05-2.42; _primary_full @0.73-1.98 | Tap: the zombie takes the hit @0.05 s, before any vine shows; the glowing vines wrap it only from @0.65. Full: Huu's vine body rises in a green spiral and the moss golem attacks @1.85: good. Fix: apply the seize/damage when the vines reach the target. |
| plantbending_drain | PASS | plantbending_modifier_full @1.15-8.0 | Plants turn brown and water arcs from them to the caster's hand. Clear. |
| plantbending_liquids | WEAK | plantbending_shift_full @0.63-8.0 | The potion is visible in the hand, then a plain blue water mass is held. The potion's colour is lost, so it looks like Stream the Water. Fix: tint the held mass with the liquid's colour (potion pink, stew brown). |
| bloodbending | PASS | bloodbending_primary_full @0.27-6.58 | Full-moon tint, hunched puppeteer pose, red strings to the target, target lifted and held. Clearly not Tai Chi, as the spec wants. |
| bloodbending_marionette | PASS | bloodbending_modifier_full @0.25-6.53 | Strings to the target, which is walked into the villager and forced to hit it @1.05. The target leaves the right frame edge @1.6 (recorder framing). |

**Totals: 20 PASS / 18 WEAK / 9 FAIL.**

**After the lane-water Group 1 pass (2026-12-02): 28 PASS (2 of them weak) / 19 WEAK / 0 FAIL.** The 9 FAIL rows were fixed and re-judged by lane-water from new sheets in `evidence/water/final/` (verdicts marked "lane-water re-judge"). Evidence files (family_variant_hold): freeze = stream_the_water_modifier_tap.jpg, return = stream_the_water_shift_tap.jpg, steam = ice_breath_modifier_tap.jpg, cloak ice spears = water_cloak_shift_tap.jpg, ice spear = ice_spear_primary_tap.jpg + ice_spear_primary_full.jpg, anchor = ice_spear_shift_tap.jpg, sled = ice_sled_primary_tap.jpg, ramp = ice_sled_modifier_tap.jpg, mist step = ice_sled_shift_tap.jpg; discs = ice_spear_modifier_tap.jpg and encase = ice_prison_modifier_tap.jpg re-recorded (on the strike beat now, look still WEAK). The `_caster.jpg` close-ups of sled and cloak are from the old run.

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
