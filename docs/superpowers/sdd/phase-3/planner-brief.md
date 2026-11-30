# Brief for Phase 3 plan authors

You are writing ONE implementation plan for Phase 3 (Earthbending) of the Minecraft Forge 1.20.1 mod "Avatar: Bending Arts". Implementers (fresh opus subagents who see only one task at a time) will execute it task by task, each followed by a reviewer.

## Read first (in this order)
1. C:\Users\alonl\.avatar-tools\CONTROLLER_RULES.md (binding)
2. C:\Users\alonl\avatar_wt\phase-3-earth\.superpowers\sdd\phase-3\hard-rules.md (binding)
3. C:\Users\alonl\avatar_wt\phase-3-earth\.superpowers\sdd\phase-3\progress.md — "Phase rulings" P-1..P-20 are binding decisions; design to them.
4. C:\Users\alonl\avatar_wt\phase-3-earth\.superpowers\sdd\phase-3\interfaces.md — FIXED cross-plan names. Other plans are being written right now against the same file. Never rename those names; you may add members.
5. Specs: docs/superpowers/specs/2026-09-17-earth-kingdom-design.md (your content, the authority) and 2026-09-17-avatar-bending-arts-design.md (master).
6. Format template: docs/superpowers/plans/2026-09-17-phase-1a-foundation.md (skim for structure), and the sibling-element example of your kind of work (named in your scope below).
7. The real code on this branch: src/main/java/com/avatarbending/** (small — read what you consume).

## Output
Write the plan to the path in your scope, following the superpowers writing-plans format exactly:
header (Goal / Architecture / Tech Stack / Spec), "## Global Constraints" (one line each, verbatim values), "## File Structure" table, then "### Task N:" sections each with **Files**, **Interfaces** (Consumes / Produces with exact signatures), checkbox steps with COMPLETE code (no TBD/TODO/"similar to Task N"/"add error handling"), exact run commands through the memory lock (`python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --console=plain` / `runGameTestServer`), expected results, and a commit step (specific paths, trailer `Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>`). Then "## Deviations" (every gameplay deviation from the spec, labelled), "## Deferred" (what is out of scope and who owns it), "## API verification" (table of every Minecraft/Forge API you used that is not already used on this branch, each checked against the jars — see below), and "## Self-Review" per the skill.

Task sizing: a task is the smallest unit with its own test cycle that a reviewer could reject independently. Fold setup into the task that needs it. Every task with gameplay behaviour ends with GameTests driving REAL production code (pattern FireFistsGameTests.java; detached ServerPlayer; ScrollAndEquipGameTests shows a channel-less Connection for anything that syncs/sends). Pure logic gets JUnit TDD (failing test first). Every test guarding key behaviour must state in the step how the implementer proves it can fail (break the code, see red, restore).

## API verification is mandatory
Do not write Minecraft/Forge names from memory. For every class/method/field you use:
- official names + descriptors: C:\Users\alonl\avatar_wt\phase-3-earth\build\createMcpToSrg\output.tsrg (tsrg: class lines unindented `official/Name srgName`, members indented; grep it)
- Forge classes/events: C:\Users\alonl\.gradle\caches\forge_gradle\maven_downloader\net\minecraftforge\forge\1.20.1-47.4.23\forge-1.20.1-47.4.23-sources.jar (unzip -p to read a file)
- vanilla source if you need bodies/signatures in detail: look for a sources/decompiled jar under C:\Users\alonl\.gradle\caches\forge_gradle (e.g. find -name "*1.20.1*sources*.jar" or the mcp/ "recompiled"/"decompiled" outputs); javap -cp on the deobf'd minecraft jar in C:\Users\alonl\.gradle\caches\forge_gradle\minecraft_user_repo also works for signatures.
- GeckoLib 4.8.4: find the jar under C:\Users\alonl\.gradle\caches (geckolib-forge-1.20.1-4.8.4) and javap it.
Record each check in the plan's "## API verification" table (name, where verified, verdict). Anything you could not verify: say so explicitly in that table — never silently guess.

## Constraints on you
- Do NOT write or modify any file other than your plan file. Do NOT commit. Do NOT run Gradle (the build dir already has output.tsrg). Do not dispatch subagents.
- Stay within your scope; where you need something another plan produces, consume it by the interfaces.md name. If you need a name interfaces.md lacks from another plan, put it in "## Cross-plan requests" at the end of your plan instead of inventing it silently.
- No invented content: every ability/structure/item traces to the earth spec; canon names in javadoc and lang.
- Keep the plan executable by someone with zero context: exact file paths (absolute worktree root C:\Users\alonl\avatar_wt\phase-3-earth), exact code.

## Return
Return under 200 words: the plan path, task count and one line per task, any cross-plan requests, and anything you could not verify.
