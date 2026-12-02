# lane-air-weak-b: non-mobility air WEAK rows (2026-12-02)

Scope: the 9 WEAK rows of the non-mobility air families in `docs/superpowers/sdd/final-review/air.md`.
The mobility rows (wind_run, air_scooter, air_spout, spiritual_projection, flight) belong to lane-air.

## Work
- Sonnet implementer, commits e3b16263..a3176157: bolder travelling blade crescent (BLADE_SPEED 2.2 -> 1.4), dense shell
  round a carried load, dense gale cone from the mouth, thicker twisting rings and a held head-back wind-up, the ally's
  funnel drifts into the merged tornado (AirVortexConstruct drift), staging and cameras for the 9 takes
  (AirStaging / AirTakeCameras), SHOWCASE_ONLY env to record single takes. 9 sheets re-recorded.
- Verdicts (mine, strict, 1 round each): all 9 PASS. Rows updated with tick ranges. Residual notes in the rows:
  air_ball_levitate caster out of frame (camera follows the ball); breath_of_wind cone reads as a wide tube;
  directed_funnel_returning caster small in the wide camera during laps; tornado_merge funnel tops cut by the frame.

## Rulings
- Ruling: air blade speed 2.2 -> 1.4 blocks/tick so the crescent is seen crossing the stage - cost if wrong: blades are
  easier to dodge at range.
- Ruling: the staff blade crescent is now bolder and longer than the air swipe's (test changed from "blade < half a swipe")
  and the blade edge width window is 0.2-0.36 (was 0.1-0.15) - cost if wrong: blades lose the "razor" look.
- Ruling: on a tornado merge the partner's funnel drifts into the merged one over AirVortexConstruct.DRIFT_TICKS before
  it is absorbed (was discarded at once) - cost if wrong: the merge takes a moment longer to clean up.

## RESUME POINT
- Status: READY. Verified by me on this branch (origin/dev merged in c93cc7c4): JUnit 2709/0, runGameTestServer 1568/1568, no flakes.
- Next task: none in this group. Remaining air WEAK rows are mobility only (lane-air).
- Open findings: the residual notes above; possible fire flake from session 9 (aSmokescreenKeepsMobsFromHoldingTheCaster).
- WIP branches: none.
