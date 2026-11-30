# Standing rules for every Phase 2 implementer and reviewer (binding)

0. Read `C:\Users\alonl\.avatar-tools\CONTROLLER_RULES.md` in full before anything else. It is binding.
1. Work ONLY in `C:\Users\alonl\avatar_wt\phase-2-water` (branch `phase-2-water`). Never touch another worktree
   or `C:\Users\alonl\OneDrive\Desktop\avatar_mod`. Reading the Hogwarts repo
   (`C:\Users\alonl\OneDrive\Desktop\harry potter mod`) is fine; never write there. Absolute paths always.
2. Memory lock: every Gradle/Minecraft command is
   `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew <args> --console=plain`
   from the worktree root. Never run ./gradlew directly; never kill or bypass the lock; waiting is normal.
   Use long timeouts (up to 10 min); run long jobs in the background and wait for them.
3. No GUI. Never request desktop control. Verification = unit tests, `runGameTestServer`, and log inspection
   (`run/logs/latest.log`, or the GameTest server's log). Headless Playwright with system Chrome for the
   structure viewer is allowed.
4. The architecture contract `.superpowers/sdd/phase-2/architecture.md` and the rulings in
   `.superpowers/sdd/phase-2/progress.md` are binding. Names in the contract are fixed.
5. Tests must be able to fail: for each test guarding key behaviour, temporarily break the code, run it,
   confirm RED, restore, and report that you did so (command + the red line).
6. Commits: `git add` exact paths only (never `-A`), never commit build/ .gradle/ run/ run-data/ .superpowers/.
   Trailer `Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>`. Identity if needed:
   `git -c user.email=david.bolotnikoff@gmail.com -c user.name=alonl commit ...`. Do not push, merge, rebase,
   or switch branches.
7. Do not dispatch subagents. Do not edit the plan files. If the plan's code does not compile or is wrong against
   the real 1.20.1/Forge 47.4.23 API, fix it minimally, verify the real name in
   `build/createMcpToSrg/output.tsrg` or the mapped jar
   `C:\Users\alonl\.gradle\caches\forge_gradle\minecraft_user_repo\net\minecraftforge\forge\1.20.1-47.4.23_mapped_official_1.20.1\forge-1.20.1-47.4.23_mapped_official_1.20.1.jar`,
   and list every deviation from the plan text in your report.
8. Report file: write the full report where the dispatch says; return only the short status contract.
