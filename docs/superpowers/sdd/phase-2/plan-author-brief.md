# Brief for every Phase 2 plan author

You are writing ONE implementation plan for Phase 2 (Waterbending) of the Minecraft Forge 1.20.1
mod "Avatar: Bending Arts". Worktree: `C:\Users\alonl\avatar_wt\phase-2-water` (branch
`phase-2-water`). Work only there; read-only elsewhere.

## Read first (in this order)
1. `C:\Users\alonl\.avatar-tools\CONTROLLER_RULES.md` — binding on you and on everyone who executes your plan.
2. `C:\Users\alonl\avatar_wt\phase-2-water\.superpowers\sdd\phase-2\architecture.md` — the cross-plan contract. Names there are fixed; use them verbatim. If you need a new name, define it in your task's **Produces** block.
3. `C:\Users\alonl\avatar_wt\phase-2-water\.superpowers\sdd\phase-2\progress.md` — the controller's rulings (P-1..P-12). They are binding.
4. `docs\superpowers\specs\2026-09-17-water-tribes-design.md` (the authority for content) and `docs\superpowers\specs\2026-09-17-avatar-bending-arts-design.md` (master; 5.4 world edits, 10.1 sound, 11 verification are binding).
5. `docs\superpowers\plans\2026-09-17-phase-1a-foundation.md` — the FORMAT TEMPLATE (header, Global Constraints, File Structure, tasks with Files / Interfaces / checkbox steps with complete code, Self-Review). Skim enough to copy the format.
6. The real code under `src\main\java\com\avatarbending\` and `src\test\java\...` — read what your plan touches. `gametest\FireFistsGameTests.java` and `verification\ScrollAndEquipGameTests.java` are the GameTest patterns.

Invoke the `superpowers:writing-plans` skill and follow it, with these overrides.

## Hard requirements for the plan
- Header per writing-plans, with **Spec:** listing both specs and the architecture contract.
- **Global Constraints** copied from CONTROLLER_RULES.md where relevant: MC 1.20.1, Forge 47.4.23, Java 17, mod_id `avatarbending`; memory lock — EVERY Gradle command in the plan is written as `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew <args> --console=plain` run from the worktree root; no GUI ever (in-game verification = GameTests via `runGameTestServer`, plus `runClient`/`runServer` log inspection); purity of `core/`, `primitive/`, `ability/` (except ability implementations); server authority; 6-arg `registerMessage` with explicit `NetworkDirection`, bounded decoders; world edits snapshot → set → post Forge place/break event with the player as actor → `snapshot.restore(true,false)` on veto, real hit face, per-cast caps, never touch block entities, never drop items; block seeds via `hit.getBlockPos().relative(hit.getDirection())`; namespaced resource ids in JSON; SRG names for any reflection; never commit build/ .gradle/ run/ .superpowers/; `git add` specific paths only; commit trailer `Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>`; merge safety (Water* registry classes, one-line hooks in shared files).
- **Every task:** Files (Create/Modify/Test with exact paths), Interfaces (Consumes / Produces with exact signatures), TDD steps with COMPLETE code (no "TBD", no "similar to Task N", no "add validation"), the exact test command with expected failure then pass, and a commit step with explicit `git add <paths>`.
- **Tests that can fail:** for each test guarding key behaviour, include a step "temporarily break X (exact edit), run the test, confirm RED, restore" — the rules require it.
- **Gameplay → GameTests.** Anything that touches the world gets a GameTest in `src/main/java/com/avatarbending/gametest/water/`. Work out how the existing GameTests are registered (template namespace, `@GameTestHolder`/`@PrefixGameTestTemplate`, `empty.nbt` under `data/avatarbending/structures/`) and follow it exactly.
- **Verify every Minecraft/Forge API name you use against the real jars, not memory.** Mappings: `C:\Users\alonl\avatar_wt\phase-2-water\build\createMcpToSrg\output.tsrg` (official ↔ SRG; grep it for class/method names — official names are the first column of class lines `net/minecraft/...` and method lines). Forge sources: `C:\Users\alonl\.gradle\caches\forge_gradle\maven_downloader\net\minecraftforge\forge\1.20.1-47.4.23\forge-1.20.1-47.4.23-sources.jar` (use `unzip -p <jar> <path>` to read a file). Vanilla class signatures: grep the tsrg; for full method signatures you may `unzip -l` / `javap` the mapped Minecraft+Forge jar `C:\Users\alonl\.gradle\caches\forge_gradle\minecraft_user_repo\net\minecraftforge\forge\1.20.1-47.4.23_mapped_official_1.20.1\forge-1.20.1-47.4.23_mapped_official_1.20.1.jar` (official names; e.g. `javap -cp <jar> net.minecraft.world.level.block.IceBlock`). Add a final section **"API verification"** with a table: name → where verified → verdict. Anything you could not verify is listed as UNVERIFIED with the call site, never silently guessed.
- Content must trace to the water spec. Canon technique/feature names go in Javadoc and the lang file. Deviations are labelled (D1-D12).
- Right-size tasks: each task is one reviewable deliverable with its own test cycle. Aim for 8-16 tasks.
- End with a **Self-Review** (spec coverage table: every spec row your plan owns → task number; placeholder scan; type consistency) and a **"What this plan deliberately does not include"** table naming the owner of each excluded item.

## Do not
- Do not run Gradle or Minecraft at all (the controller does builds). Reading jars/tsrg with unzip/grep/javap is fine.
- Do not commit. Do not touch any file except your one plan file. The controller commits the plans.
- Do not dispatch subagents.

## Return (under 30 lines)
The plan path, line count, one line per task, any new rulings you had to make (format `Ruling: <what> — <why> — <cost if wrong>`), and every UNVERIFIED API.
