# Final review: firebending (30 ability ids, 13 families)

Reviewer: final-review session, branch `review-fire` from origin/dev 2cd8af7a. No mod code changed.
Evidence: the committed contact sheets in `docs/superpowers/evidence/fire/`. All sheets are newer than
aaea13af (recorder camera fix). The sheets of Fire Breathing wall/smoke, Flame Shield sphere and Leg Forms
fire bomb were from 5a8436b4, before the soft-smoke change 57878917; I recorded these 4 again (see their rows).
Judged strictly by the LANE_RULES "Token-efficient mode" rule: would a viewer recognise the ability from
the show in this frame; main effect visible at recorder distance; caster/target not hidden for more than a
moment; taps need about 0.3-0.4 s anticipation, held/charged moves a long windup.

Sound: every id has its cue in `build_scripts/fire_sounds_manifest.json` (48 cues) and every manifest id
is referenced in `src/main/java`. Contact sheets carry no audio, so I did not hear the cues.

Frame references are "sheet @ tick" (tick as printed on the sheet).

| id | verdict | frames | finding and fix proposal |
|---|---|---|---|
| fire_fists | PASS | fire_fists_primary_tap @16.67-23.67; _primary_full @15-60; _primary_full_beat @46-57 | Tap: jab with fist flash and a fireball that flies clear. Charged: hand orb grows for 1.8 s, 10-tick cock-back, large flash and fireball. Tap anticipation is about 0.15 s (no cock-back between @13 and @16.67): acceptable for a jab. Optional: horse-stance drop during the charge. |
| fire_stream | WEAK | fire_stream_primary_tap @14; _primary_full @19-48 | Tap: the beam starts @14 while the arm is still down (the beam comes out of the chest). Hold: 1.8 s with the fist held out and no charge visual, then the beam lasts about 0.3 s. Fix: spawn on the strike tick with DelayedCasts (as Fire Whip), add a hand glow that grows during the hold, and keep the stream for longer on a full hold. |
| fire_stream_track | PASS | fire_stream_modifier_tap @16.67-23.67 | Clear flame jet from the extended fist with fireballs along it. The take does not show the tracking (static target), but the effect reads. |
| fire_blade | PASS | fire_blade_primary_tap @16.67-21.33 | Large orange crescent slash, clearly a fire blade. No target in the take: add one to show the hit. |
| fire_blade_disc | WEAK | fire_blade_modifier_tap @16.67, @18-26 | The disc shape shows for only one frame (@16.67), after which it reads as a straight streak like Fire Stream. Fix: keep a spinning disc visible in flight (shorter trail, disc 1 block wide), crack/flash on the hit. |
| fireball_barrage | PASS | fireball_barrage_primary_tap @16.67-31 | Fast alternating jabs, fireballs and streaks reach the far side. Muzzle bloom is large and whites out the fists for about 0.5 s: reduce the bloom by about 30 %. |
| fireball_barrage_scatter | WEAK | fireball_barrage_modifier_tap @16.67-28.67 | Looks the same as the primary barrage: no visible spread. White bloom at the fists covers the caster's upper body for about 0.5 s. Fix: 3-5 streaks that diverge in a fan, smaller muzzle bloom. |
| fire_whip | PASS | fire_whip_primary_tap @16.67-33; _primary_full @58-65 | 0.4 s cock-back, rope arcs from the hand to the target, crack flash on the hit. Root glow covers the caster's head @26-28 (about 0.2 s): acceptable. Held charge shows only a small hand glow. |
| fire_whip_barrage | WEAK | fire_whip_modifier_tap @13-21.33 | No anticipation (release @13, full fan @17). The lashes merge into one wide rainbow arc with a pink haze that covers the target @17-21. Fix: 0.3 s cock-back, lashes staggered 2 ticks apart, thinner outer haze. |
| fire_breathing | WEAK | fire_breathing_primary_tap @16.67-28.67; _primary_full @15-61.67 | Tap cone is good. The full hold charges with a glowing orb in the raised hand @15-44; the spec requires zero arm motion and a deep inhale with the chest expanding. Fix: arms stay down, chest/mouth glow with a lean-back inhale, head drives forward on release. |
| fire_breathing_wall | WEAK (lane-fire dd117860, 1 round; round 2 stopped at the budget stop) | fire_breathing_modifier_tap @19.67-32.33, @38-120 | Fixed: no vanilla fire blocks and no vanilla smoke; the ground line is construct-owned toolkit flames (BlazingRingFlamesConstruct, hurt and ignite at 0.25 of the wall damage per pulse) with scorch marks, caster and target clear from @38. Still WEAK: the front @19.67-32.33 reads as a chaotic flame cluster ON the target (covers it about 0.6 s), not a flat upright wall between caster and target; the ground tongues stay about 5 s (target about 2 s). Fix left: continuous band of even height at 60-70 % of the way, hold 0.5 s then sink; ground flames about 40 ticks. |
| fire_breathing_smoke | PASS (was FAIL; lane-fire 11d21dd0, 2 rounds) | fire_breathing_shift_tap @19.33-31.67, @36-48.67 | Low soft-grey smoke rolls out in front of the caster towards the target @19-29; the caster is readable in every frame; no blue drop sprites, no vanilla large_smoke (visual 1.6 blocks ahead, 1 block lower, radius 2, emission 6 ticks; gameplay cloud unchanged). Open (minor): one thin grey column stays beside the caster @31-48 (about 1.5 s, longer than the 1 s target). |
| blazing_ring | PASS | blazing_ring_primary_tap @20.33-27; _primary_tap_beat | 0.37 s squat windup, low spin kick, full ring sweep around the caster @27. Lingering ground flames stay for 5 s as isolated candle-like tongues: shorten to about 2 s. |
| blazing_ring_sun_warrior | WEAK | blazing_ring_modifier_tap @19.33-111.33 | The suspended burning circle around the target reads, but its tall flames cover the target's body for about 4.6 s (only the legs visible). No visible windup (stance only from @19). Fix: thinner band at waist height, wider radius, fewer tall tongues; 0.3 s windup. |
| flame_charge | PASS (was WEAK; lane-fire d1841bf8 + 945ba1c0, 1 round) | flame_charge_primary_tap @16.67-23, @26.33-31, @33-52.67 | Dash with rear jet and impact flash reads; the post-impact burst is now compact at the hit point (shockwave radius 1.6, all at most 8 ticks), the caster is readable in every frame, no vanilla large_smoke, the 2 light puffs are gone by @31. The hit target flies off with the vanilla entity-burn overlay (@26-43): ruling: allowed, it is how Minecraft shows a burning mob; only vanilla fire BLOCKS are banned. Burn time kept at 4 s (a 1 s cut was a balance change, reverted). |
| flame_charge_recoil | PASS | flame_charge_modifier_tap @16.67-23.67 | Forward blast throws the caster back; clear. The close-up camera loses the caster @16.67 (recorder framing, not the ability). |
| flame_knives | PASS | flame_knives_primary_tap @16.67-21.33 | Orange-red crescent with a hot edge in front of the hand, visible at recorder distance. Still small; no target hit shown. |
| flame_knives_blowtorch | WEAK | flame_knives_modifier_tap @16.67-19 | A thin pencil beam for about 0.3 s: reads as a laser, not a torch. No held take and no metal melt shown. Fix: short wide torch cone near the hand (pale core, orange shell), add a hold take against an iron block. |
| flame_knives_heat_touch | PASS | flame_knives_heat_touch @16.67-45.33 | Hand on the wall, orange spot that cools to red: clear. Note: flame_knives_shift_tap.jpg is a byte copy of flame_knives_heat_touch.jpg (same md5): delete one. |
| flame_shield | WEAK | flame_shield_primary_tap @19.67-83.33; _primary_full @52-169 | From the recorder angle the shield is a tall narrow flame oval beside the caster, so it reads as a flame pillar, not a shield. Caster stands in a neutral pose while it burns (ruling). Spec: crossed forearms, then a circular parry. Fix: shield wider than tall, centred in front of the hands, guard pose held; 3/4 front camera. |
| flame_shield_wall | WEAK | flame_shield_modifier_tap @24.33-172.67 | The wall is placed at the right frame edge; only its end is visible for 8 s. Caster neutral. Fix: recorder wide shot for placed walls and a shorter take; a placing gesture of 0.3 s. |
| flame_shield_sphere | PASS (was WEAK; lane-fire b6107b33, 2 rounds) | flame_shield_shift_tap @19.33-111.33, @117.67-123.67 | Bright see-through flame shell with rim rings; no grey smoke anywhere (both vanilla large_smoke emitters removed); the caster is readable inside at every tick and backs away inside the shell @44-74 (new step_out take profile); ends in warm flame tongues and embers. Open (minor): the middle is still a yellow veil @86-111; the sphere touches the left frame edge. |
| jet_propulsion | WEAK | jet_propulsion_primary_tap @19-48.67; _primary_full @54-101 | Flight pose reads, but the thrust is only a small glow ball at the feet; no visible jets. Recorder camera clips into the wall @51.67-63.67. Fix: two flame jets 1.5-2 blocks long from the feet (and the fists on a full hold) with a heat trail; recorder: open lane for flight. |
| jet_propulsion_air_walk | WEAK | jet_propulsion_modifier_tap @17-39.67 | Small flame puffs and rings under the feet are visible but small; mobs crowd into the caster at the end. Fix: bigger downward flame burst on each step. |
| jet_propulsion_wall_run | WEAK (was FAIL; lane-fire 4b26ad74, 3 rounds, cap) | jet_propulsion_shift_tap @18-21.67, @25-60, @62-65.67 | New side camera: the wall no longer hides the caster during the run. A continuous 1-1.5 block foot jet (white core, orange shell) shows on the wall @18-21.67, so the move reads, but only for about 0.4 s; after the top @25 only ember wisps; @62-65.67 the caster slow-falls beside the wall with no flame (Slow Fall tail, not thrust). Fix left: longer wall contact or a jet on the vault off the top, a landing burst, shorter Slow Fall tail. |
| leg_forms | PASS | leg_forms_primary_tap @16.67-23.67 | Flip kick with a rising flame arc and burst: reads. Close-up camera cuts the caster @16.67. |
| leg_forms_dropkick | PASS | leg_forms_modifier_tap @16.67-21.33 | Low flying kick with a flame trail along the ground: reads. |
| leg_forms_fire_bomb | PASS (was FAIL; lane-fire 42e0d00a) | leg_forms_shift_tap @16.67-21.33, @23.67, @26.33-31 | Leap @16.67, tuck at the apex @19, dive with a flame jet under the feet @21.33, short landing flash @23.67 (lower body only), flat shockwave rings and embers on the ground @26-31, caster clear from @33. No vanilla fire blocks (gameplay ring fire removed, damage/knockback kept). Open (minor): apex touches the frame top; the ring is thin at recorder distance. |
| lightning | PASS | lightning_primary_tap @13-24; _primary_full @15-50 | Tap: circular windup about 0.4 s, branching white-blue bolt. Full: 1.8 s slow circular charge, bolt @50. The bolt is on screen for only about 0.15 s and the charge is a small spark: add crackling arcs around the arms during the charge. |
| lightning_redirect | WEAK (was FAIL; lane-fire b51dff4f, 3 rounds, cap) | lightning_modifier_tap @23.67-26.33, @28.67-33.33, @36-43 | Staged Fire Nation hurler throws a real bolt through the real redirect handler; it hits the caster @26-28 and bright bolts leave @36-43, so "caught a bolt" reads. Not readable: that the out-bolt leaves in a different direction (in and out look like one line to the hurler side), and the arm-stomach-arm body arc (it reads as a glowing torso). White flash covers the caster @28.67-33.33 (about 0.2 s). Fix left: 3/4 front camera with the hurler to one side and the out-bolt to the other, a thinner absorb flash. |

**Totals: 12 PASS / 14 WEAK / 4 FAIL.** After lane-fire fixes (2026-12-01): 16 PASS / 14 WEAK / 0 FAIL.

Common finding: most taps have about 0.15 s of visible anticipation (input @13, strike @16.67). Fire Whip, Lightning,
Blazing Ring and charged Fire Fists have proper beats; the rest are below the 0.3-0.4 s ruling. Apply the Fire Whip
strike-beat pattern (DelayedCasts) family by family, starting with Fire Stream and Whip Barrage.

Recorder notes: the 4 re-recorded takes use the wide stage camera; Jet Propulsion takes clip the camera into walls.

## Known test flakes
- `asmokescreenkeepsmobsfromholdingthecasterevenwhentheytryagain` (Fire Breathing smokescreen): failed once on dev
  (integration batch 9) and once in a water-gear run; not diagnosed.
- `FlameChargeGameTests.theDashKeepsPushingAlongTheLineFadingThenEnds` ("the dash is running, elapsed 0"): failed
  2 of 6 runs (earth-gear notes); fix 770473e merged, seen once more since (water-s2 notes). Watch.
- FireBreathing "construct missing after an accepted cast" / sustained-VFX test: fix c416cfa1/f611108f
  (plot chunks held loaded); root cause inferred, not reproduced. Watch.
- Fire breathing wall-fire test: re-keyed to the breaths' age (after the wrong netherrack fix); green since, not proven gone.
