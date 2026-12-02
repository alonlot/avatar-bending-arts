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
| fire_stream | PASS (was WEAK; lane-fire 13c304e2, 1 round) | fire_stream_primary_tap @16-21, @23-31; _primary_full @15-47, @56-78 | Tap: 0.3 s cock-back, then the jet leaves the extended fist on the strike beat (DelayedCasts, strikeSeconds 0.4). Full: fire orb at the lead fist grows for the whole hold, then a thick stream (about 2.5x the tap) flows about 1.1 s. The stream engulfs the targets @61-78 (partly visible): accepted for a flamethrower. Open (minor): the extra flow is visual only (damage stays one hit at the strike). |
| fire_stream_track | PASS | fire_stream_modifier_tap @16.67-23.67 | Clear flame jet from the extended fist with fireballs along it. The take does not show the tracking (static target), but the effect reads. |
| fire_blade | PASS | fire_blade_primary_tap @16.67-21.33 | Large orange crescent slash, clearly a fire blade. No target in the take: add one to show the hit. |
| fire_blade_disc | WEAK | fire_blade_modifier_tap @16.67, @18-26 | The disc shape shows for only one frame (@16.67), after which it reads as a straight streak like Fire Stream. Fix: keep a spinning disc visible in flight (shorter trail, disc 1 block wide), crack/flash on the hit. |
| fireball_barrage | PASS | fireball_barrage_primary_tap @16.67-31 | Fast alternating jabs, fireballs and streaks reach the far side. Muzzle bloom is large and whites out the fists for about 0.5 s: reduce the bloom by about 30 %. |
| fireball_barrage_scatter | WEAK | fireball_barrage_modifier_tap @16.67-28.67 | Looks the same as the primary barrage: no visible spread. White bloom at the fists covers the caster's upper body for about 0.5 s. Fix: 3-5 streaks that diverge in a fan, smaller muzzle bloom. |
| fire_whip | PASS | fire_whip_primary_tap @16.67-33; _primary_full @58-65 | 0.4 s cock-back, rope arcs from the hand to the target, crack flash on the hit. Root glow covers the caster's head @26-28 (about 0.2 s): acceptable. Held charge shows only a small hand glow. |
| fire_whip_barrage | WEAK | fire_whip_modifier_tap @13-21.33 | No anticipation (release @13, full fan @17). The lashes merge into one wide rainbow arc with a pink haze that covers the target @17-21. Fix: 0.3 s cock-back, lashes staggered 2 ticks apart, thinner outer haze. |
| fire_breathing | PASS (was WEAK; lane-fire 752dc90e, 1 round) | fire_breathing_primary_tap @16.67-28.67; _primary_full @15-44, @53-61.67 | No hand orb: arms stay down, deep lean-back with head tipped up and a warm mouth/chest glow growing @23-44, head drives forward and a large cone leaves the mouth @53-61. Tap cone unchanged. Open (minor): no real chest expansion (the rig has no scale channel); the inhale reads through the lean. |
| fire_breathing_wall | PASS (was WEAK; lane-fire dd117860, 51cae43a, 22b04742; 3 rounds) | fire_breathing_modifier_tap @19.67-29, @54 | 3/4 camera from behind the caster (per take). A continuous upright band of flame, taller than the target and about 4.4 wide, stands at about 64 % of the way, holds 0.5 s then sinks; target behind it about 0.35 s (it is a barrier), visible again @32. Ground flames 40 ticks, gone by @54. No vanilla fire. Open (minor): flickering top edge; target small at this camera distance. |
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
| jet_propulsion | PASS (was WEAK; lane-fire 4137759e + 21857768, 2 rounds) | jet_propulsion_primary_tap @19-37; _primary_full @54-102 | Two 1.9-block foot jets (pale core, orange shell) opposite to the motion with an ember trail; jets stay on while the caster coasts fast (FLIGHT_COAST_TICKS 40), off when slow. Open-lane stage and per-take camera: no wall clipping, jets fully in frame. Open (minor): fist jets on a full hold do not read apart from the foot jets; loose trail flames hang after the flight; the caster lands among the dummies. |
| jet_propulsion_air_walk | PASS (was WEAK; lane-fire 4137759e, 1 round) | jet_propulsion_modifier_tap @17-42 | Each step is a 1.3-block downward flame cone with flash and ring, clearly visible; dummies staged off to the side (no crowding). Open (minor): cones partly cropped at the left frame edge late in the walk. |
| jet_propulsion_wall_run | PASS (was WEAK; lane-fire 4b26ad74, then b383f798) | jet_propulsion_shift_tap @19-36, @39, @45-51, @54-63 | Climb about 1 s with a continuous foot jet, a jet burst on the vault, braking foot-jet pulses on the descent (Slow Fall removed), a landing flare. Caster readable in every frame. Open (minor): loose flame puffs float near the wall @28-48; vault pose key slightly late. |
| leg_forms | PASS | leg_forms_primary_tap @16.67-23.67 | Flip kick with a rising flame arc and burst: reads. Close-up camera cuts the caster @16.67. |
| leg_forms_dropkick | PASS | leg_forms_modifier_tap @16.67-21.33 | Low flying kick with a flame trail along the ground: reads. |
| leg_forms_fire_bomb | PASS (was FAIL; lane-fire 42e0d00a) | leg_forms_shift_tap @16.67-21.33, @23.67, @26.33-31 | Leap @16.67, tuck at the apex @19, dive with a flame jet under the feet @21.33, short landing flash @23.67 (lower body only), flat shockwave rings and embers on the ground @26-31, caster clear from @33. No vanilla fire blocks (gameplay ring fire removed, damage/knockback kept). Open (minor): apex touches the frame top; the ring is thin at recorder distance. |
| lightning | PASS | lightning_primary_tap @13-24; _primary_full @15-50 | Tap: circular windup about 0.4 s, branching white-blue bolt. Full: 1.8 s slow circular charge, bolt @50. The bolt is on screen for only about 0.15 s and the charge is a small spark: add crackling arcs around the arms during the charge. |
| lightning_redirect | PASS (was WEAK; lane-fire b51dff4f, then b0e7ac5f) | lightning_modifier_tap @26-31 | High front per-take camera, hurler about 80 degrees to the side: in-bolt from the hurler and out-bolt to the other side make a clear V @26-31; absorb flash small, caster visible every frame. Open: the moving body-path arc head is too thin to see at sheet resolution, and the out-bolt leaves before the arc head finishes (GameTests count it at the strike). |

**Totals: 12 PASS / 14 WEAK / 4 FAIL.** After lane-fire fixes (2026-12-01): 16 PASS / 14 WEAK / 0 FAIL.  After lane-fire group 1 (2026-12-02): 23 PASS / 7 WEAK / 0 FAIL.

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
