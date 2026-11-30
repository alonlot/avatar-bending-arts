# lane-npc-avatar progress

Spec: `docs/superpowers/specs/2026-11-30-npc-avatar-design.md`
Plan: `docs/superpowers/plans/2026-11-30-npc-avatar.md`

## Resume point

Spec and plan committed. Next: Milestone A (A1 pure roster/tactics, then A2 caster proxy).

## Rulings

- N-1: NPCs cast through `AbilityCaster.cast` with a `FakePlayer` caster proxy that shares the
  NPC's UUID and entity id. Cost if wrong: an ability that keys on the proxy object (not UUID) may
  treat the NPC body as a stranger; mitigated by `NpcDamageRedirect` (cancels self-damage) and a
  snapshot/restore of self-effects around each cast. On `pvp=false` servers NPC bending cannot hurt
  players (vanilla refuses Player-sourced damage before Forge's event).
- N-2: Movement families are excluded from NPC rosters. Cost if wrong: NPCs look less mobile than
  players; fixable later by copying proxy motion back to the NPC.
- N-3: Masters are NPC entities, replacing water D10 / ruling P-3 "interaction blocks".
- N-4: The Avatar is stored in `BenderState` (avatar flag + extra element tiers); `CastRules` and
  `learn` use `bends()`/`tierFor()`. Cost if wrong: an engine edit other lanes merge against;
  kept additive and back-compatible in the codec.

## Open findings

(none yet)

## Evidence judgements

(none yet - recorder not on dev)
