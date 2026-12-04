# lane-combat-core: progress

Brief: `core-brief.md`. Branch `lane-combat-core`.

## Resume point
- 2026-12-03: brief written.
- 2026-12-04: T1, T2, T7 (2f99f6d) and T3, T4, T8 (merge 3e0e49c) merged; unit 2927/0 on the merged tree.
  T5 clashes and T6 dodges dispatched in worktrees. Next: T9 duels, then visual check of flash/poses.

## Tasks
| Task | State | Commit | Notes |
|---|---|---|---|
| T1 timing, buffer, cancel | done | 1838d4d | 160 entries, 77 gated; lock in CUseAbilityPacket only (ruling C-1); 3 GameTests |
| T2 shake policy | done | ccfe8ed | ShakeKind on VfxSpec.Shake; 11 sites kept, 32 filtered; survey core-shake-survey.md |
| T3 hit reactions | done, not seen in client | 2068971 | flinch <5, skid 5-8, knockdown >=8 (air 3/6); 12 GameTests |
| T4 flash, hit-stop | done, not seen in client | 3748cee | overlay re-render, about 75% white (vanilla overlay cap) |
| T5 clashes | todo | | |
| T6 dodges | todo | | |
| T7 no hit-scan | audit done | 2f99f6d | 6 hit-scan abilities listed in core-hitscan-audit.md; conversions belong to element lanes |
| T8 clean VFX helpers | done | af1592f | CleanVfx; ramps 52-55 |
| T9 duel showcase | todo | | |

## Findings
- Knockback-resistant bodies are not moved by reactions (needed by fire whip GameTests).
- No catch-up for clients that start tracking a body mid-reaction. NpcBenderEntity hit clip is overridden by react_flinch.
- Dropped presses during the cast lock are silent (no action-bar message).
