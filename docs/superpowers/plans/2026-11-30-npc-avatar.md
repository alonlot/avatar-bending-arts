# Plan: NPC Benders, the Avatar, Energybending and Scrolls

Spec: `docs/superpowers/specs/2026-11-30-npc-avatar-design.md`. Lane branch: `lane-npc-avatar`.
Progress and resume point: `docs/superpowers/sdd/npc-avatar/progress.md`.

Global constraints
- Package `com.avatarbending.npc` (server/common), `com.avatarbending.client.npc` (client),
  `com.avatarbending.client.anim.NpcAnimDriver` (the only lane class importing playerAnimator).
- Registration: one lane block in `AvatarBending.java` (`// NPC / Avatar lane`), packets appended at
  the END of `Net.java`, lang keys in one contiguous `npc`/`avatar` block of `en_us.json`.
- Never edit element ability classes. Engine edits allowed only where the spec says so
  (`CastRules`, `BenderState`, `BenderCodec`, `AbilityCaster` cost hook), kept minimal and
  backward compatible, and reported to the coordinator.
- Every task: JUnit for pure logic, GameTests for behaviour, `./gradlew test` and
  `./gradlew runGameTestServer` green before the milestone report.

## Milestone A - NPC framework with fire

| # | Task | Tests |
|---|---|---|
| A1 | `NpcRank`, `NpcRole`, `NpcTactics` (fire rows), `NpcRoster` (deterministic pool pick by rank and UUID) - pure | JUnit: tiers per rank; roster only holds families the rank's tier allows; movement families never chosen; determinism |
| A2 | `NpcCasterProxy` (FakePlayer, shared UUID and entity id, pose sync), `NpcDamageRedirect` (LivingAttackEvent), self-effect snapshot/restore | GameTest: damage from an NPC cast names the NPC; the NPC takes no damage from its own cast |
| A3 | `NpcBenderEntity` (state in NBT, rank/role/skin synced, chi regen, cooldown tick), entity types per nation, attributes, spawn egg items | GameTest: save/load round trip keeps state; chi regen ticks |
| A4 | `NpcBendGoal` + `NpcDecision` (pure scorer) + `NpcCastLog`; targeting goals; flee; patrol | JUnit scorer (range bands, defense when threatened, back-off after refusal); GameTest: novice fire NPC vs. a target: target damaged, every logged cast is NOVICE-allowed, a master family in its pool is never fired |
| A5 | Client: `NpcBenderRenderer` (player model, slim/wide), skins, `NpcAnimDriver` (keyframe clips on the humanoid model), `SNpcAnimPacket` | compile + recorder contact sheet |
| A6 | Lane clips: `npc_fire_guard`, `npc_fire_hit`, `npc_fire_bark` (Northern Shaolin) | ClipResolution-style test: every clip the NPC can request resolves |
| A7 | Barks: `build_scripts/npc/generate_npc_barks.py` (Fish Audio, cached, mono 44.1 kHz OGG, manifest), `NpcBarks` sound events, sounds.json block | JUnit: manifest <-> sounds.json <-> registered events |
| A8 | Skins: `build_scripts/npc/generate_npc_skins.py` (original procedural 64x64 skins per nation/role) | JUnit: every skin index resolves to a file |

## Milestone B - Fire Nation in Caldera Town and the wild

| # | Task | Tests |
|---|---|---|
| B1 | `SettlementPopulator` + `SettlementNpcData` + `SettlementRosters` (Caldera Town roster) | GameTest: populate once per start; roster composition |
| B2 | Biome modifier for fire patrols, spawn placement | JSON resource test |
| B3 | Fire Sage and named master dialogue (lang lines + barks) | GameTest: interact lines |

## Milestone C - The Avatar

| # | Task | Tests |
|---|---|---|
| C1 | `BenderState.avatar`, `extraElements`, `bends`, `tierFor`; `BenderCodec`; `CastRules`/`learn` use them; `AvatarCycle` (Fire->Air->Water->Earth) | JUnit: codec back-compat, cycle order, cast rules for extra elements |
| C2 | `AvatarWorldData` (one per world), Avatar relic item, recognition at a Sage NPC | GameTest: recognition rules |
| C3 | Master acceptance and promotion for the Avatar's next element | GameTest: cannot skip the cycle; promotion after learning the tier |
| C4 | Avatar State: `AvatarStateManager`, triggers, effects, cost, death rule, cast cost hook in `AbilityCaster` | GameTest: involuntary trigger; free chi and cooldown scale; exit cost; death ends cycle |
| C5 | Avatar State visuals: eye/tattoo glow layer, aura particles, sound | recorder contact sheet |
| C6 | Energybending: Lion Turtle entity + blessing, channel, struggle, remove/restore, limits | GameTest for each limit |

## Milestone D - Scrolls and teaching

| # | Task | Tests |
|---|---|---|
| D1 | `NpcScrolls` registry: scroll items for every water, earth and air family root named by the specs; per-nation scroll textures | JUnit: id list matches the specs; resources exist |
| D2 | Loot: NPC drops, settlement chest tables (fire now, others as worldgen lands) | loot JSON tests |
| D3 | Teaching flow at MASTER/NAMED_MASTER NPCs (fee, gating, demonstration cast) | GameTest: teaches the next family; refuses master family below MASTER |

## Milestone E - Other nations (as element lanes merge)

Tactics rows + roster pools + clips (Tai Chi, Hung Gar, Baguazhang) + skins + barks per nation,
then the settlement roster for each nation's structure id.

## Evidence

Merge `origin/recorder` (or dev once it has `build_scripts/showcase/run_showcase.sh`) and record
an NPC fight and the Avatar State; contact sheets as JPEG under `docs/superpowers/evidence/npc/`.
