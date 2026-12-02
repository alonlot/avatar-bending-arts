# lane-sound-audit progress

## Done
- Audit: `build_scripts/audit_sounds.py` writes `report.md` and `gaps.json` here. JUnit oracle:
  `SoundCatalogAuditTest` (sounds.json vs ogg vs manifests, mono 44.1 kHz, every ability has a cue,
  KNOWN_GAPS must shrink).
- First run: 160 abilities, all have a custom cast/release cue. 3 GAPs, 16 registered cues with no caller.
- Generated (ElevenLabs, once each, 29 credits, no refusals): `earth.hero.neutral_jing_gate`,
  `creature.ostrich_horse.footfalls`, `creature.polar_bear_dog.happy_whine`. Wired: badgermole trial
  JING_FULL, ostrich horse step sound, polar bear dog fed-and-tamed.
- Wired 14 cues that existed but had no caller (earth badgermole rumble, seismic sense, metalbending loop;
  fire NPC victory barks; water ice breath, frost spread, ice prison/spear loops, hold slosh, stream loop,
  plantbending impact).
- Fixed `build_scripts/creatures/generate_creature_sounds.py` (a bad merge left 9 orphan strings in CUES;
  it did not parse).

## Open findings
- `water.water_whip.loop` stays unwired: the whip is an instant lash with no sustained state.
- 9 UNCLEAR impact rows in report.md (regex guess; verify in game): e.g. blazing_ring, flame_knives,
  leg_forms. Fire/air impact rows that use vanilla layers only are "vanilla-only", not gaps.
- NPC victory bark fires on any kill by an NPC bender (including animals). Ruling: accept - cost if wrong:
  a fire soldier shouts victory after killing a chicken.
- Ostrin Kell uses the generic earth master voice (teach/refuse only); the spec gives him no own voice.
- The 7 missing-items items: the spec gives them no sound; 6 are silent (optional).

## Resume point
Group done. Next (only if the coordinator asks): judge the UNCLEAR impact rows in game, and an optional
Ostrin Kell voice set via Fish Audio in the NPC bark catalog.
