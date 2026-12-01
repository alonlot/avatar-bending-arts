Read docs/superpowers/sdd/phase-4/IMPLEMENTER_BRIEF.md first (binding), but with these changes:
- You work directly in /home/user/avatar-bending-arts on branch lane-air (no worktree). Commit there, do not push.
- Use this trailer instead of the one in the brief:
  Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>
  Claude-Session: https://claude.ai/code/session_01RfGAovwmbmptBhCtuV5odt
- You MAY run runGameTestServer, but only filtered to the air tests you touch if the build supports a filter;
  otherwise run it once at the end. One Gradle build at a time. Read files with grep/line ranges.

TASK: Plan 4B Task 27 (docs/superpowers/plans/2026-10-02-phase-4-air-b-abilities.md lines 9201-9445), adapted:
1. Replace the four `// 4C-SEAM` stand-ins in src/main/java/com/avatarbending/core/air/bending/AirLinks.java
   (templeBlock, templeEntity, scooterActive, ringChimesNear) with calls to the real hooks now in the tree:
   world/air/AirTempleHooks.onAirHitsBlock / onAirHitsEntity / onAirScooterActive (map AirLinks.Hit to
   AirTempleHooks.AirHit by name). ringChimesNear: scan the box (r horizontal, 4 vertical) for WindChimesBlock and
   call WindChimesBlock.ringByAir for each; return the count. Update the class javadoc (no more seams).
   CHECK FOR DOUBLE EFFECTS: grep whether lane-air-world already calls AirTempleHooks itself from air ability code
   or events (e.g. its own hooks on Air Blast / scooter). If an effect would now fire twice, keep exactly one path
   (prefer AirLinks) and say so in your report.
   Check that every AirLinks caller (28 call sites) passes sane args and that a hook returning true does not
   break the ability (e.g. a consumed hit should still not crash or skip cleanup).
2. AirRosterTest (JUnit) as in the plan Step 2; adapt names to the real tree (AirTuning.ROSTER, AirCueTable,
   MasterBrackets, lang block layout). If an assertion of the plan is wrong for the real tree (e.g. the lang block
   was legitimately split by the integrator), report it; do not weaken it silently.
3. Plan Steps 3-4: AirTempleIntegrationGameTests (capability-backed air players if needed): at minimum one test per
   wired hook proving the real effect happens through an ability cast (blast rings/spins a temple block, a gust
   pushes an AirballEntity, scooter witnessed by a master seat if feasible, chimes ring). Each with a // Red if: line.
   Follow LANE_RULES GameTest plot rules (build the volume, do not depend on terrain).
4. Ruling (controller): plan Step 6 full S1/S2 sabotage runs are SKIPPED (token budget); prove red only for the
   new integration tests (break the hook call once, see them fail, restore). Step 7 (runClient log check) SKIPPED.
5. ./gradlew test must be 0 failures; then run runGameTestServer once; report counts and any failure names
   (known flake owned by lane-water: holdLIsAWaveLikeBlastThatShovesAndDrenchesNeighbours; report, never hide).
Report: commit hash, files, double-effect findings, JUnit count, GameTest count/failures, red proofs.
