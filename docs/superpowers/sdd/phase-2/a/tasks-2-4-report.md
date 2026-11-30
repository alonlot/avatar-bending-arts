# Plan A Tasks 2-4 report (water foundation, pure logic)

Base: eaba246. Branch phase-2-water. All code and tests are verbatim from the brief; no deviations.
Task 1's files were not touched. The untracked controller plan file(s) were left alone. All Gradle runs went through `heavy.py P2`.

## Task 2: WaterPhase, LunarCalendar, LunarEclipseSchedule (D8), LunarWatch. Commit c32c497

Built: `src/main/java/com/avatarbending/core/water/{WaterPhase,LunarCalendar,LunarEclipseSchedule,LunarWatch}.java`
Tests: `src/test/java/com/avatarbending/core/water/{WaterPhaseTest,LunarCalendarTest,LunarEclipseScheduleTest,LunarWatchTest}.java`

- RED (before implementation): `gradlew test --tests '*WaterPhaseTest*' --tests '*LunarCalendarTest*' --tests '*LunarEclipseScheduleTest*' --tests '*LunarWatchTest*'` failed with `:compileTestJava FAILED`, `LunarCalendarTest.java:11: error: cannot find symbol`, etc.
- GREEN: the same command passed 24 tests (3 + 7 + 9 + 5) with 0 failures.
- Break-to-red: in `isEclipse(long,int)` I changed `== periodFullMoons - 1` to `== 0`. The tests failed 6 of 14: LunarEclipseScheduleTest `theEighthFullMoonIsEclipsedInsideTheWindow`, `aNewWorldsFirstFullMoonIsNotEclipsed`, `theSixteenthFullMoonIsEclipsed` and `otherFullMoonsAreNotEclipsed`, plus LunarWatchTest `eclipseStartAndEndAreBothReported` and `jumpingStraightIntoAnEclipseReportsRiseAndStart`. The brief expected at least the first two. After restoring, `git diff` was clean and 24 tests passed again.

## Task 3: WaterIds, WaterSourceRules. Commit 77b56b7

Built: `src/main/java/com/avatarbending/core/water/{WaterIds,WaterSourceRules}.java`
Tests: `src/test/java/com/avatarbending/core/water/{WaterIdsTest,WaterSourceRulesTest}.java`

- RED: `:compileTestJava FAILED`, `package com.avatarbending.core.water.WaterSourceRules does not exist`.
- GREEN: 11 tests passed (2 + 9).
- Break-to-red: in `canDraw` I replaced `CONDENSATION_FAMILIES.contains(family) && report.has(CONDENSATION)` with `report.has(CONDENSATION)`. RED:
  - `condensationAloneOnlyFeedsIceClawsAndIceBreath() FAILED` at WaterSourceRulesTest.java:22, the `water_bullet` assertion
  - `plantsFeedOnlyPlantbending() FAILED` at line 40, where condensation leaked into water_whip

  After restoring, all 11 passed.

## Task 4: WaterChiConditions. Commit 138e67e

Built: `src/main/java/com/avatarbending/core/water/WaterChiConditions.java`
Test: `src/test/java/com/avatarbending/core/water/WaterChiConditionsTest.java`

- RED: `:compileTestJava FAILED`, `package WaterChiConditions does not exist`.
- GREEN: 15 tests passed.
- Break (a): I deleted `if (negated(in, periodFullMoons)) return 0f;` from `multiplier(Inputs,int)`. RED on `eclipseNegatesEverything`, `strippedBenderIsNegatedAtAnyTime` and `configuredPeriodIsHonoured` (3 of 15), as expected. Restored.
- Break (b): I set `FULL_MOON_BONUS = 0.0f`. RED on `fullMoonMidnightIsTheZenith`, `configuredPeriodIsHonoured` and `everythingGoodHitsTheCeiling` (3 of 15). Restored from a byte copy, and 15 passed.

## Full suite (before the final commit)

`python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew test --console=plain` finished BUILD SUCCESSFUL. The `:test` task actually ran and was not up to date. Across 25 suites: 152 tests, 0 failures, 0 errors, 0 skipped. ClientBoundaryTest was included and passed.
Purity: grepping `build/classes/java/main/com/avatarbending/core/water/*.class` for `net/minecraft` or `net/minecraftforge` found nothing.

## Deviations

None. Every file matches the brief's text.

## Concerns (minor, no action taken)

- `LunarEclipseSchedule.isEclipse` rejects any negative `dayTime` outright, while `moonPhase` keeps vanilla's truncation for negatives. This is harmless because vanilla dayTime is never negative in practice.
- `costMultiplier` does not check `negated`, so the cost is still reduced during an eclipse. This follows the plan, and a negated multiplier of 0 blocks casting anyway. Plan D callers should gate on `negated` first.
- Files were written with LF endings, and git warns they will become CRLF on checkout. This is cosmetic.
