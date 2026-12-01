# Final review: airbending (43 ability ids, 17 families)

Reviewer: final-review session, branch `review-air` from origin/dev 0844dcf5. No mod code changed.
Evidence: all committed air sheets were older than aaea13af (not ancestors of it) or did not cover the variants, so I
recorded the whole element again in one run (`run_showcase.sh air`, 78 takes, all ok). The new sheets are
`docs/superpowers/evidence/air/<family>_<take>.jpg` (for example `air_ball_modifier_full.jpg`). The older
sheets with names like `air_ball.jpg` or `air_ball_v1.jpg` are now replaced by these.
Judged strictly by the LANE_RULES "Token-efficient mode" rule: would a viewer recognise the ability from the show in
this frame; main effect visible at recorder distance; caster/target not hidden for more than a moment; taps about
0.3-0.4 s anticipation, held/charged moves a long windup; Baguazhang (circle walking, evasive spirals).

Sound: all 43 ids have a row in `core/sound/AirCueTable.java`. All 55 cues in
`build_scripts/air/air_sounds_manifest.json` have an .ogg file, and the table refers to each of them. Contact
sheets have no audio, so I did not hear the cues.

Frame references are "sheet @ tick" (the tick printed on the sheet). Staging gaps (no incoming projectile, no item,
no ally) are counted against the id: the coordinator asked for what a viewer sees, and the fire review did the same
(lightning_redirect).

| id | verdict | frames | finding and fix proposal |
|---|---|---|---|
| air_blast | PASS | air_blast_primary_tap @16.67-31; _primary_full @11-65.67 | Tap: lunge punch, packet, swirl impact @23, target thrown. Full: 1.8 s stance with a faint hand swirl, then a larger packet and a big impact swirl @59-61. The packet is faint in flight (@21): make the streak brighter. |
| air_blast_kick | PASS | air_blast_modifier_tap @16.67-28.67 | Snap kick @19, swirl off the foot @21, impact @24. Reads. |
| air_blast_push | PASS | air_blast_shift_full @47-86.67 | Large gust cone, see-through; target and second mob are pushed back for 1.5 s. The spec has the caster walking sideways round the target while pushing, but here the caster stands still. Fix: a side-step loop in the hold animation. |
| air_ball | PASS | air_ball_primary_tap @16.67-33.33; _primary_full @11-70 | Tap: hands circle @16-19, ball forms off the palm @23.67, flies, impact @28. Full: 1.8 s hold with only faint wisps and no ball between the hands; ball after release is the same size as the tap ball. Fix: show a ball that grows between the hands during the hold, and make the charged ball bigger. |
| air_ball_levitate | WEAK | lane-air re-record air_ball_modifier_tap @31-93 | Was FAIL. A staged chicken is carried by the ball and held up in a faint swirl for 2.5 s (@45-93), then dropped. The lift reads, but the chicken is small, the ball is faint and it hovers in front of the zombie's head. 3 rounds used. Next: hover spot clear of the dummies, denser sphere shell. |
| air_shield | WEAK | air_shield_primary_tap @16.67-43; _primary_full @11-86.67 | Tap: a see-through dome comes up at once and stays 1.7 s with the caster visible: good. Full hold: NO shield for the 1.8 s that the key is held; the dome comes up only after release @53. A held shield must be up while held. No incoming attack in either take, and there is no circular parry step. Fix: raise the dome on press, keep it while held; stage a projectile that is pushed aside; forearm sweep plus a rear-foot step round the line. |
| air_shield_stance | WEAK | air_shield_modifier_tap @16.67-52.67 | Crouch-turn @19, gust to the front @23-28, then a low dome ring stays round the feet for 1.2 s with no use. No hit is taken first, so the "keep stance and return the blast" cannot be seen. Fix: stage an incoming blast; drop the left-over ring. |
| air_shield_cocoon | PASS | air_shield_shift_tap @16.67-52.67 | Jumping spin @19-21, sphere wraps the caster @23-52, caster stays visible inside. Reads as the cocoon. |
| air_swipe | PASS | air_swipe_primary_tap @16.67-31; _primary_full @53-65.67 | Arm arc, edge-on crescent @21, flies and throws two mobs. Full: wider crescent fan, both mobs thrown. |
| air_swipe_redirect | PASS | lane-air re-record air_swipe_modifier_tap @18.67-36.33 | Was FAIL. A staged rival air ball flies in @7-21, large catch rings at the palm @24-33, streak sent back @36. Send-back streak is faint but the catch is clear. |
| air_pull | PASS | air_pull_primary_tap @16.67-36 | Suction funnel from palm to zombie @21-28, zombie drawn to the caster @31-36. The caster tugs with the arm; the spec says the pull is the bender's own spin-away. Fix (polish): a half turn away on the pull. |
| air_pull_augment | WEAK | lane-air re-record air_pull_modifier_tap @11-33 | Was FAIL. Staged arrows in flight; a long bright gust trail with rings runs along their path @24-33. The arrows are tiny at recorder distance and the take has 140 empty ticks after. 1 round. Next: a bigger thrown object (snowball volley or item) and a closer camera. |
| air_pull_gather | WEAK | air_pull_shift_full @47-70 | No loose items on the stage. After release a suction dome surrounds the caster for about 0.3 s @61-66; nothing comes in. Fix: scatter 4-6 items in the take and draw spiral ribbons from each item to the caster. |
| wind_run | PASS | wind_run_primary_full @53-93.67 | Body pitched forward, wind trail behind, cannonball crash @84 with a big burst, target thrown. Reads. |
| wind_run_wall | PASS | wind_run_modifier_full @54.33-85.67 | Runs up the wall with wind streaks, over and down. Red ground particles @96-106 (looks like blood) after landing: check where they come from. |
| wind_run_water | WEAK | wind_run_shift_full @59.67-206.67 | The caster runs in place on the water from @70 to the end (6 s, the background does not move); small blue splashes only. It reads as treading water, not crossing it. Fix: forward travel across the pool, a wake/spray trail behind each stride. |
| aircupressure | PASS | aircupressure_primary_tap @16.67-28.67 | Small flick, thin streak to the target, target hit @21. Small by design; finger twirl cannot be seen at this distance (accepted). |
| aircupressure_catch | PASS | lane-air re-record aircupressure_modifier_tap @17-30 | Was FAIL. Bright bullet streaks reach the caster; a palm ring holds @20-30 and the bullets burst into puffs. No send-back: the catch absorbs and refunds chi (gameplay kept, spec form). |
| air_scooter | PASS | air_scooter_primary_full @59.67-206.67 | Caster stands on a white spinning ball and hovers for 6 s. The ball is small (about 0.5 block) and pale: make it 30 % bigger and denser. |
| air_scooter_passenger | WEAK | air_scooter_modifier_full @59.67-206.67 | The husk passenger rides, but from @122 to the end (2.8 s+) the passenger is between the camera and the caster, so the caster cannot be seen. Fix: passenger beside the caster on a wider ball, or a side camera. |
| air_scooter_wheel | PASS | air_scooter_shift_full @59.67-206.67 | Wheel round the caster cuts through the leaves and log @59, then pins the caster against the villager by the wall for 5 s (stuck). Red ground particles again @91+. Fix: let the take keep rolling; check the red particles. |
| air_spout | PASS | lane-air re-record air_spout_primary_full @59.67-206.67 | Was FAIL. Solid rotating column from the ground ring to the feet for the whole hover; tall per-take camera keeps ground and caster in frame. |
| air_spout_levitation | WEAK | air_spout_modifier_full @59.67-206.67 | Surfing pose with a ring and white puffs under the feet; no board shape (it reads as skating). Fix: a flat cloud board under the feet, about 1.5 x 0.6 blocks, with a trail. |
| air_spout_cloud | WEAK | air_spout_shift_tap @24.33-172.67 | A white cloud forms on the ground in front of the caster and stays 6 s. It is made of square pixel particles and lies on the floor, so it reads as a snow pile, not a cloud platform. Fix: soft cloud meshes, raised 1-2 blocks, show a mob standing on it. |
| air_blades | WEAK | air_blades_primary_tap @16.67-23.67; _primary_full @47-57.33 | Knife-hand drop @16.67, target hit @20, but the blade is a faint thin sliver next to the caster for one frame; no travelling blade. Fix: a crescent blade (width 0.12, brighter edge) that flies to the target; cut marks on a block. |
| air_blades_staff | WEAK | lane-air re-record air_blades_modifier_tap @16.67-28.67 | Was FAIL. Staff in both hands, two-handed raise @16-19, dummies thrown hard @24-31. The crescent is still thin and faint @21-28. 3 rounds used. Next: wider, brighter staff crescent mesh. |
| spiritual_projection | WEAK | spiritual_projection_primary_full @28-206.67 | Seated meditation, then a pale-blue ghost beside the zombie for 6 s. The ghost is about 60 % of the zombie's height and faint at this distance (as logged by the lane). Fix: full-size ghost, slightly brighter outline. |
| spiritual_projection_seek | WEAK | spiritual_projection_modifier_full @28-206.67 | Frame for frame the same as the primary take; no bonded target, no seeking path. Fix: stage a bonded mob/bison and draw the ghost drifting to it. |
| yangchen_suffocation | PASS | yangchen_suffocation_primary_full @53-86.67 | Wind ribbons from the caster to the zombie and a spinning sphere round its head for 1.5 s. Reads. Hold has no distinct pose: optional. |
| air_bomb | PASS | air_bomb_primary_full @53-86.67 | Jump from the platform, landing @70 with a shock ring, mobs thrown. Brown pixel dust clouds stay about 1 s after landing: use AIR_DUST swirl instead of the brown pixel puffs. |
| air_bomb_shockwave | PASS | air_bomb_modifier_tap @17.33-55.67 | Leap, hang, crash down @48 with a big ring; mobs thrown. Same brown pixel dust. |
| air_bomb_explosion | PASS | air_bomb_shift_full @15-86.67 | 1.8 s crouched gather, then an outward ring and gust @57-70, mobs thrown. Same brown pixel dust. |
| breath_of_wind | WEAK | breath_of_wind_primary_tap @16.67-38.33; _primary_full @11-86.67 | Tap: cone from the mouth pushes the zombie: good. Full: the caster raises an arm during the 1.8 s inhale (spec: zero arm motion) and the gale is a sheet of wind texture over the WHOLE upper frame for 1.5 s, not a gust from the mouth. Fix: arms down, chest-rise inhale; gale = wide gustCone from the mouth, end radius about 3 blocks. |
| breath_of_wind_amplify | PASS | lane-air re-record breath_of_wind_modifier_tap @21.33-33.33 | Was FAIL. Staged gallows with three wind chimes; a wind band runs from the mouth to the chimes with notes rising @21-31. Clearly reads as ringing the chimes. |
| breath_of_wind_twisting | WEAK | breath_of_wind_shift_full @15-65.67 | Crouched hold with an arm up, then thin rings round the caster @57-61 for 0.3 s; the zombie hardly moves. The head-back / forward-snap shout and the rings travelling outward cannot be seen. Fix: head-back pose, rings that grow out to 5 blocks, a visible stagger. |
| directed_funnel | PASS | directed_funnel_primary_full @47-206.67 | Horizontal funnel in front of the caster, the coal fired out hits the zombie @57, the funnel stays 6 s, see-through. The caster's hands do not hold it (spec: one hand at each end). |
| directed_funnel_aim | PASS | lane-air re-record directed_funnel_modifier_tap @11-24.33 | Was FAIL. A staged funnel is in frame from the start, mouth turned back @11-13; after the tap it faces the dummies @24 onward. |
| directed_funnel_returning | WEAK | lane-air re-record directed_funnel_shift_full @19.67-173.67 | Was FAIL. Rotating bands of ~3.5-block radius round the caster from @100; incoming arrows caught with white bursts @161-173. The circle race is a crouched walk in a ~1-block circle @19-84, not a sprint, and the pulled-back camera makes the caster small. 3 rounds used. Next: sprint-speed laps of 2-block radius. |
| tornado | WEAK | tornado_primary_tap @26.67-61.33; _primary_full @59.67-206.67 | Tap: jump roundhouse @31, funnel peels off @36, travels and throws mobs: good. Full (static vortex): the vortex sits at the right edge of the frame and is more than half off the frame for 5 s. Fix: place the vortex in the middle of the stage, or recorder wide shot. |
| tornado_ride | PASS | tornado_ride_modifier_full @59.67-206.67 | Rider stands about 2 blocks up on a funnel that is narrow at the ground and wide under the feet. Reads as riding a whirlwind; still squat (about 2 blocks tall). |
| tornado_merge | WEAK | tornado_shift_full @60.67-134.67 | No other airbender in the take; it makes the same tornado as the tap. Fix: stage an allied airbender NPC and show two funnels joining into a larger one. |
| concussive_wake | WEAK | concussive_wake_primary_laps @17.33-180.33; _primary_tap @16.67-33.33 | 7.5 s of circle walking (the right Baguazhang charge), but nothing builds during the laps, and the release @173 is a thin packet like Air Blast, not a wave shaped like the body. Fix: a wind trail that grows each lap; release a body-sized compressed silhouette/crescent. |
| concussive_wake_wide | PASS | concussive_wake_modifier_laps @161-180.33 | Same laps; release is a wide swirling burst in front of the caster @172, mob thrown. Reads as a short wide wake. |

**Totals: 19 PASS / 15 WEAK / 9 FAIL.** After lane-air fixes (2026-12-01): 24 PASS / 19 WEAK / 0 FAIL.

Common findings:
- Staging: 7 of the 9 FAILs and 4 WEAKs are variants whose trigger is not in the take (incoming projectile, thrown
  item, staff, ally, bond, instrument, placed funnel). Most can only be judged after the recorder stages them.
  Recommended first fix: a recorder staging pass (rival projectile, loose items, staff in hand, ally airbender,
  chimes, a funnel placed before the aim take).
- Held moves that show nothing during the hold (air_shield full, air_ball full, concussive_wake laps): show the
  build-up while the key is held.
- Anticipation: taps go from input @13 to strike @16.67-21 (0.2-0.4 s); acceptable for air. Charged takes have the
  1.8 s hold.
- Brown pixel dust (air_bomb family, tornado) and red ground particles (wind_run_wall, air_scooter_wheel): replace
  or explain.

Recorder notes: one run of `run_showcase.sh air` (78 takes, about 25 min with make_media). The ids were judged on
the sheets listed above. I did not open the other takes of an id that already had a full or tap take (for example
air_blast_shift_tap or tornado_modifier_tap). Camera clips: wind_run_wall and air_spout follow the caster up, so the
column/wall leaves the frame. The scooter passenger take puts the passenger between the camera and the caster.
