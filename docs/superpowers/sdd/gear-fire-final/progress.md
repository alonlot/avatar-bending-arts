# lane-gear-fire-final progress

Branch `lane-gear-fire-final` from origin/dev 04e36829. Final polish round, max 2 record/render rounds per row.
Rows: final-review/world.md Fire Army light, Yuyan Archer, Fire weapons, Sunstone and Eternal Flame.

## Log
- Round 1 (1ec49c85): shaded layers (build_scripts/fire/generate_fire_army_layers.py), sculpted
  `fire_army_light_helmet` and `yuyan_headband` (fire_headgear.json via generate_fire_headgear.py),
  scenes build_scripts/fire/scenes/fire_light_yuyan.txt, fire_weapons.txt, fire_sunstone_flame.txt,
  contact sheets via build_scripts/fire/contact_sheet.py. Judged: light helmet a fez (thick gold brow), body
  candy-striped; Yuyan band a crowned cap; weapons black silhouettes against the sky + chat text: FAIL as evidence;
  Eternal Flame particles invisible.
- Round 2 (4843f42e): 1 px brow, lower dome, gold as trim only; Yuyan 2 px band on a hair shell; weapons on a
  white wall + item frames, no chat; Eternal Flame burns at the holding hand (EternalFlameItem).
- Verdicts: Fire Army light WEAK (near PASS), Yuyan PASS, Fire weapons PASS, Sunstone/Eternal Flame PASS.
  Evidence: docs/superpowers/evidence/gear/fire_light_yuyan.jpg, fire_weapons.jpg, fire_sunstone_flame.jpg.

Ruling: Sunstone and Eternal Flame are judged as items (they are items, not blocks) - cost if wrong: the
Sunstone may need a placed block/chamber piece later (the ruins already have the chamber).

## Resume point
Group done (READY sent). Open findings, in order of value:
1. Fire Army light helmet reads as a flat pillbox cap: widen and angle down the neck guard, side flaps to the jaw
   (build_scripts/fire/generate_fire_headgear.py, style fire_army_light_helmet; test FireHeadgearGeometryTest).
2. Yuyan hair shell sticks out like a dark brim from the side: reduce inflate; trousers plain tan stripes.
3. fire_sunstone_flame.txt: re-run once to replace the 3 cells carried from round 1 (scene already fixed).
4. Weapons: closer husk cells; stiletto/arrow in flight are frozen summons (stiletto discards on block hit).
5. Fire set bodies of heavy/imperial/sage still use the vanilla body model (from armour-models).
