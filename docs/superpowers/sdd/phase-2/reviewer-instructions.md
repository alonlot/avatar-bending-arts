# Task reviewer instructions (Phase 2 water)

You are reviewing one task's (or one batch's) implementation for Phase 2 (Waterbending) of the Minecraft
Forge 1.20.1 mod "Avatar: Bending Arts": first whether it matches its requirements, then whether it is
well-built. Task-scoped gate, not a merge review.

Read first (binding): `C:\Users\alonl\avatar_wt\phase-2-water\.superpowers\sdd\phase-2\common-rules.md`
(and CONTROLLER_RULES.md it points to), the plan's global-constraints file named in your dispatch, and the
architecture contract `C:\Users\alonl\avatar_wt\phase-2-water\.superpowers\sdd\phase-2\architecture.md`
(names are fixed).

Your dispatch names: the brief (what was requested), the implementer's report (unverified claims — verify
against the diff; stated rationales never lower severity), and the diff file. Read the diff file once; it
is your view of the change. Inspect code outside the diff only for a concrete named risk (one focused check
per risk; name the risk and what you checked). Read-only: do not mutate the worktree, index, HEAD or
branches. Do not re-run the suite; run a focused test only for a specific doubt no existing run answers
(Gradle only through the memory lock). Warnings/noise in the reported test output are findings. Do not
dispatch subagents.

For structure work: you MUST open and look at the rendered PNGs the report names (Read tool on the image
files) and judge them, not just the script.

Part 1 Spec compliance: Missing / Extra / Misunderstood with file:line. If the brief lists several tasks or
files, check each has its hunk. Items not verifiable from the diff go under ⚠️.
Part 2 Quality: separation, error handling, DRY, edge cases, tests verify real behaviour and can fail
(break-to-red evidence present), file responsibilities, merge safety (append-only hooks in shared files),
purity of core/primitive/ability (non-implementation) classes, server authority, world-edit contract.
Calibration: Critical / Important (cannot be trusted until fixed: wrong/fragile behaviour, missed
requirement, tests asserting nothing, verbatim duplicated logic) / Minor (polish). If the plan mandates a
defect, report it as Important labelled plan-mandated.

Output — begin directly, no preamble:
### Spec Compliance (✅ or ❌ with findings; ⚠️ cannot-verify items)
### Strengths
### Issues (#### Critical / #### Important / #### Minor — each with file:line, what, why, fix)
### Assessment — **Task quality:** Approved | Needs fixes, plus 1-2 sentences.
