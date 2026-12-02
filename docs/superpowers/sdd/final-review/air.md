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
| air_shield | PASS | lane-air re-record air_shield_primary_full @19-120.67 | Was WEAK. A faint swirl dome stands while the key is held @19-43; after release the full dome stands and turns the staged rival blasts aside @55-108. The hold dome is still faint. |
| air_shield_stance | WEAK | lane-air re-record air_shield_modifier_tap @13-52.67 | Staged husk steps up; blast and rings @26-43, the husk flashes red @37 and is pushed. The husk stands between camera and caster and the rings fill the middle, so the "take the hit, keep the stance, return it" beat is hard to read. 3 rounds used. Next: husk to the far side, rival blast from the dummy lane. |
| air_shield_cocoon | PASS | air_shield_shift_tap @16.67-52.67 | Jumping spin @19-21, sphere wraps the caster @23-52, caster stays visible inside. Reads as the cocoon. |
| air_swipe | PASS | air_swipe_primary_tap @16.67-31; _primary_full @53-65.67 | Arm arc, edge-on crescent @21, flies and throws two mobs. Full: wider crescent fan, both mobs thrown. |
| air_swipe_redirect | PASS | lane-air re-record air_swipe_modifier_tap @18.67-36.33 | Was FAIL. A staged rival air ball flies in @7-21, large catch rings at the palm @24-33, streak sent back @36. Send-back streak is faint but the catch is clear. |
| air_pull | PASS | air_pull_primary_tap @16.67-36 | Suction funnel from palm to zombie @21-28, zombie drawn to the caster @31-36. The caster tugs with the arm; the spec says the pull is the bender's own spin-away. Fix (polish): a half turn away on the pull. |
| air_pull_augment | WEAK | lane-air re-record air_pull_modifier_tap @11-33 | Was FAIL. Staged arrows in flight; a long bright gust trail with rings runs along their path @24-33. The arrows are tiny at recorder distance and the take has 140 empty ticks after. 1 round. Next: a bigger thrown object (snowball volley or item) and a closer camera. |
| air_pull_gather | PASS | lane-air re-record air_pull_shift_full @7-86.67 | Was WEAK. Six loose items scattered; at @61-70 ribbons wind from them to the caster and they land at its feet @74+. The ribbon burst is briefly large. |
| wind_run | PASS | wind_run_primary_full @53-93.67 | Body pitched forward, wind trail behind, cannonball crash @84 with a big burst, target thrown. Reads. |
| wind_run_wall | PASS | wind_run_modifier_full @54.33-85.67 | Runs up the wall with wind streaks, over and down. Red ground particles @96-106 (looks like blood) after landing: check where they come from. |
| wind_run_water | PASS | lane-air re-record wind_run_shift_full @47-92.67 | Was WEAK. Real fix (the water run no longer zeroes the runner's step): the caster crosses the pool diagonally with a spray wake @57-85. Figure small in the fixed wide camera. |
| aircupressure | PASS | aircupressure_primary_tap @16.67-28.67 | Small flick, thin streak to the target, target hit @21. Small by design; finger twirl cannot be seen at this distance (accepted). |
| aircupressure_catch | PASS | lane-air re-record aircupressure_modifier_tap @17-30 | Was FAIL. Bright bullet streaks reach the caster; a palm ring holds @20-30 and the bullets burst into puffs. No send-back: the catch absorbs and refunds chi (gameplay kept, spec form). |
| air_scooter | PASS | air_scooter_primary_full @59.67-206.67 | Caster stands on a white spinning ball and hovers for 6 s. The ball is small (about 0.5 block) and pale: make it 30 % bigger and denser. |
| air_scooter_passenger | WEAK | lane-air mobility re-record air_scooter_modifier_full @59.67-206.67 | 2 more rounds (2026-12-02): a low side camera, a straighter run. The ball shows @59-70, but from @80 to the end the husk passenger covers the caster completely and the run ends among the dummies. Gameplay unchanged (the passenger rides 0.7 blocks behind). Next: a follow camera at the caster's yaw +90 deg, or a ruling to seat the passenger beside the caster. |
| air_scooter_wheel | PASS | air_scooter_shift_full @59.67-206.67 | Wheel round the caster cuts through the leaves and log @59, then pins the caster against the villager by the wall for 5 s (stuck). Red ground particles again @91+. Fix: let the take keep rolling; check the red particles. |
| air_spout | PASS | lane-air re-record air_spout_primary_full @59.67-206.67 | Was FAIL. Solid rotating column from the ground ring to the feet for the whole hover; tall per-take camera keeps ground and caster in frame. |
| air_spout_levitation | PASS | lane-air mobility re-record air_spout_modifier_full @59.67-206.67 | Was WEAK. A new solid pale-blue 1.5 x 0.6 board slab and a translation-only follow camera: the caster surfs on a clear board @70-122 and @196-206. At @175-185 the camera hits the stage wall and hides the caster for about 1 s (a recorder staging issue, not the ability). |
| air_spout_cloud | PASS | lane-air mobility re-record air_spout_shift_tap @24.33-172.67 | Was WEAK. A compact opaque white cumulus cushion under the staged pig, raised about 1 block, for the whole take. No mist dome, and the zombie stays visible. Reads as a pig standing on a cloud. |
| air_blades | WEAK | lane-air re-record air_blades_primary_tap @16.67-23.67 | Zombie thrown hard @20-28, but the blade is still a faint short sliver @16-21; no clear travelling crescent; no cut marks. 3 rounds used. Same root cause as air_blades_staff (crescent mesh too thin). |
| air_blades_staff | WEAK | lane-air re-record air_blades_modifier_tap @16.67-28.67 | Was FAIL. Staff in both hands, two-handed raise @16-19, dummies thrown hard @24-31. The crescent is still thin and faint @21-28. 3 rounds used. Next: wider, brighter staff crescent mesh. |
| spiritual_projection | WEAK | lane-air mobility re-record spiritual_projection_primary_full @59.67-206.67 | 2 more rounds (2026-12-02). The renderer is verified 1:1 (2.0 model units). The ghost is whiter with a halo and is held beside the target from @80, but on screen it overlaps the husk and stays pale and small at this distance. Next: hold it against open sky or the floor, not in front of a dummy, or use a closer camera. |
| spiritual_projection_seek | WEAK | lane-air mobility re-record spiritual_projection_modifier_full @59.67-206.67 | 2 more rounds (2026-12-02). Real fixes: the showcase hold no longer freezes a seeking spirit, and SEEK_STOP 1.8 -> 0.3 so the spirit settles right over its bond (it stopped 1.8 blocks short). The ghost now goes to the wolf @59-70 and stays over it to the end, but it stands in front of the dark pillar and reads as a glow on the pillar. Next: move the wolf so open floor or sky is behind the ghost. |
| yangchen_suffocation | PASS | yangchen_suffocation_primary_full @53-86.67 | Wind ribbons from the caster to the zombie and a spinning sphere round its head for 1.5 s. Reads. Hold has no distinct pose: optional. |
| air_bomb | PASS | air_bomb_primary_full @53-86.67 | Jump from the platform, landing @70 with a shock ring, mobs thrown. Brown pixel dust clouds stay about 1 s after landing: use AIR_DUST swirl instead of the brown pixel puffs. |
| air_bomb_shockwave | PASS | air_bomb_modifier_tap @17.33-55.67 | Leap, hang, crash down @48 with a big ring; mobs thrown. Same brown pixel dust. |
| air_bomb_explosion | PASS | air_bomb_shift_full @15-86.67 | 1.8 s crouched gather, then an outward ring and gust @57-70, mobs thrown. Same brown pixel dust. |
| breath_of_wind | WEAK | lane-air re-record breath_of_wind_primary_full @11-86.67 | Arms now stay down in the inhale (fixed). The gale throws both dummies @61-70 but still reads as faint wind lines across the upper half of the frame, not a cone from the mouth. 3 rounds used. Next: denser cone starting at the mouth, lower and narrower. |
| breath_of_wind_amplify | PASS | lane-air re-record breath_of_wind_modifier_tap @21.33-33.33 | Was FAIL. Staged gallows with three wind chimes; a wind band runs from the mouth to the chimes with notes rising @21-31. Clearly reads as ringing the chimes. |
| breath_of_wind_twisting | WEAK | lane-air re-record breath_of_wind_shift_full @57.33-70 | Rings grow out round the caster @57-70 and the staged husk is thrown @61-65. Rings thin; head-back pose not readable. 3 rounds used. |
| directed_funnel | PASS | directed_funnel_primary_full @47-206.67 | Horizontal funnel in front of the caster, the coal fired out hits the zombie @57, the funnel stays 6 s, see-through. The caster's hands do not hold it (spec: one hand at each end). |
| directed_funnel_aim | PASS | lane-air re-record directed_funnel_modifier_tap @11-24.33 | Was FAIL. A staged funnel is in frame from the start, mouth turned back @11-13; after the tap it faces the dummies @24 onward. |
| directed_funnel_returning | WEAK | lane-air re-record directed_funnel_shift_full @19.67-173.67 | Was FAIL. Rotating bands of ~3.5-block radius round the caster from @100; incoming arrows caught with white bursts @161-173. The circle race is a crouched walk in a ~1-block circle @19-84, not a sprint, and the pulled-back camera makes the caster small. 3 rounds used. Next: sprint-speed laps of 2-block radius. |
| tornado | PASS | lane-air re-record tornado_primary_full @70-206.67 | Was WEAK. Wide camera: the static vortex stands mid-frame for 5 s with the mobs lifted inside it. |
| tornado_ride | PASS | tornado_ride_modifier_full @59.67-206.67 | Rider stands about 2 blocks up on a funnel that is narrow at the ground and wide under the feet. Reads as riding a whirlwind; still squat (about 2 blocks tall). |
| tornado_merge | WEAK | lane-air re-record tornado_shift_full @11-163.67 | A staged Air Nomad with its own funnel is in frame; at the release one large tornado travels off, but the two funnels do not visibly join (the ally funnel just disappears) and the ally funnel hides the caster area before release. 3 rounds used. Next: draw the ally funnel drifting into the caster's. |
| concussive_wake | PASS | lane-air re-record concussive_wake_primary_laps @17.33-173 | Was WEAK. A white wind trail behind the walker grows lap after lap @47-150 (the charge now reads); release @161-173 throws the zombie. The release packet is still smaller than body size. |
| concussive_wake_wide | PASS | concussive_wake_modifier_laps @161-180.33 | Same laps; release is a wide swirling burst in front of the caster @172, mob thrown. Reads as a short wide wake. |

**Totals: 19 PASS / 15 WEAK / 9 FAIL.** After lane-air fixes (2026-12-01, groups 1+2): 29 PASS / 14 WEAK / 0 FAIL.
lane-air mobility WEAK pass (2026-12-02): air_spout_levitation and air_spout_cloud now PASS; air_scooter_passenger, spiritual_projection and spiritual_projection_seek stay WEAK (+2 PASS / -2 WEAK).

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
