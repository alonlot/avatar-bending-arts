# Tasks 5-7 report (Plan A, water foundation)

Status: DONE_WITH_CONCERNS (one minimal plan-code fix in Task 7; test-count baseline differs from plan text)
Base: 138e67e. Commits: e05c9d3 (Task 5), 6335f22 (Task 6), 3f47d9a (Task 7).
Note: the controller committed 6d2c267 (Plan B doc) between my Task 6 and Task 7 commits; I did not touch it.

Method: all code/test files were extracted verbatim from the brief's fenced blocks by a script
(scratchpad `extract.py`), so the text matches the plan exactly except the one deviation below.
The same script was used to restore files after each break-to-red.
All Gradle runs via `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew ... --console=plain`.

## Task 5 — WaterPassives, WaterProgression (D9), HeldWaterTracker

Files:
- src/main/java/com/avatarbending/core/water/WaterPassives.java
- src/main/java/com/avatarbending/core/water/WaterProgression.java
- src/main/java/com/avatarbending/core/water/HeldWaterTracker.java
- src/test/java/com/avatarbending/core/water/WaterPassivesTest.java
- src/test/java/com/avatarbending/core/water/WaterProgressionTest.java
- src/test/java/com/avatarbending/core/water/HeldWaterTrackerTest.java

Red: `test --tests '*WaterPassivesTest*' --tests '*WaterProgressionTest*' --tests '*HeldWaterTrackerTest*'`
-> `:compileTestJava FAILED`, `HeldWaterTrackerTest.java:15: error: cannot find symbol` (etc.).
Green: BUILD SUCCESSFUL; XML: WaterPassivesTest 7/0 fail, WaterProgressionTest 6/0, HeldWaterTrackerTest 4/0 = 17.

Break-to-red (both breaks applied together, one run):
(a) `WaterIds.path(abilityId).equals("water_whip_kick")` -> `WaterIds.inFamily(abilityId, "water_whip")`
(b) `paths.containsAll(NOVICE_FAMILIES)` -> `paths.stream().filter(NOVICE_FAMILIES::contains).count() >= 4`
Result: `WaterPassivesTest > armBindingAllowsOnlyLowerBodyAndBreath() FAILED`,
`WaterProgressionTest > fourOfFiveDoNot() FAILED`, `WaterProgressionTest > variantsDoNotStandInForRoots() FAILED`
("17 tests completed, 3 failed"). Restored verbatim; green again (BUILD SUCCESSFUL).

Deviations: none.

## Task 6 — PhaseChangeRules (D1), MeltTimer (D2), WaterEditRules

Files:
- src/main/java/com/avatarbending/core/water/PhaseChangeRules.java
- src/main/java/com/avatarbending/core/water/MeltTimer.java
- src/main/java/com/avatarbending/core/water/WaterEditRules.java
- src/test/java/com/avatarbending/core/water/PhaseChangeRulesTest.java
- src/test/java/com/avatarbending/core/water/MeltTimerTest.java
- src/test/java/com/avatarbending/core/water/WaterEditRulesTest.java

Red: `WaterEditRulesTest.java:3: error: package com.avatarbending.core.water.WaterEditRules does not exist`,
`MeltTimerTest.java:9: error: cannot find symbol`.
Green: PhaseChangeRulesTest 5, MeltTimerTest 5, WaterEditRulesTest 5 = 15, 0 failures.

Break-to-red (both together):
(a) MeltTimer `!(biomeTemperature > FROZEN_BIOME_THRESHOLD)` -> `biomeTemperature < FROZEN_BIOME_THRESHOLD`
-> `MeltTimerTest > frozenBiomesNeverMelt() FAILED`, message `expected: <2147483647> but was: <72000>` (the 0.15 case).
(b) PhaseChangeRules: phase-change line moved below the null-tier line and gated on `tier == MasteryTier.MASTER`
-> `PhaseChangeRulesTest > phaseChangeMakesItInstantAtAnyTier() FAILED`, message `NOVICE ==> expected: <0> but was: <20>`.
"15 tests completed, 2 failed". Restored verbatim; green.

Deviations: none.

## Task 7 — WaterProfile + WaterPurityTest

Files:
- src/main/java/com/avatarbending/core/water/WaterProfile.java
- src/test/java/com/avatarbending/core/water/WaterProfileTest.java
- src/test/java/com/avatarbending/core/water/WaterPurityTest.java

Red: `WaterProfileTest.java:12: error: cannot find symbol` (compile).
First run with plan code verbatim: `WaterProfileTest > invalidMarkIsNormalised() FAILED` — `java.lang.NullPointerException`.

DEVIATION (plan code bug): `setIceDodgingMark` did `MARKS.contains(mark)` where `MARKS = Set.of(...)`;
immutable `Set.of` sets throw NPE on `contains(null)`, but the interface says null must be stored as "".
Minimal fix:
```java
public void setIceDodgingMark(String mark) {
    iceDodgingMark = mark != null && MARKS.contains(mark) ? mark : "";
}
```
(Javadoc gained one sentence explaining the null check.) `read()` was unaffected because it only passes Strings.
The plan's own test `invalidMarkIsNormalised` is the break-to-red evidence for this fix (it was red on the original line).

Green: WaterProfileTest 8/0, WaterPurityTest 1/0, skipped=0 (PASSED, not SKIPPED; no `<skipped` element in the XML).

Break-to-red (both together):
(a) deleted `out.put(WATER_SKIN_GRANTED, waterSkinGranted);` from `write()`
-> `WaterProfileTest > roundTripPreservesEveryField() FAILED`.
(b) added `if (biomeTemperature == 12345f) return net.minecraft.util.Mth.floor(biomeTemperature);` as the first
statement of `MeltTimer.meltTicks` -> `WaterPurityTest > pureWaterClassesNeverReferenceMinecraftOrForge() FAILED`,
message `pure water classes must not touch Minecraft/Forge: MeltTimer.class references net/minecraft`.
"9 tests completed, 2 failed". Restored (MeltTimer re-extracted verbatim — git shows it unmodified vs 6335f22;
WaterProfile line re-inserted); green.

Full suite (`test`, once, before the Task 7 commit): BUILD SUCCESSFUL — 33 suites, 193 tests, 0 skipped,
0 failures, 0 errors. ClientBoundaryTest 1/0.

## Concerns

1. Test count: plan Step 6 expects 182 (91 baseline + 91). Actual 193. The water suites total exactly 91
   (4+7+9+5+5+5+15+5+2+7+3+8+6+1+9), so Tasks 2-7 match the plan; the non-water baseline is 102, not 91
   (includes e.g. `primitive.WheelInputTest` from the master hotfix d40cbef). Plan text is stale, not a defect.
2. The Set.of null-contains deviation above. Reviewers of later tasks: any other `Set.of/List.of/Map.of`
   `.contains(x)` with a possibly-null x in plan code has the same trap (I did not audit other plans).
3. Git warned "LF will be replaced by CRLF" on the new files (files written with LF; repo autocrlf). Harmless.
