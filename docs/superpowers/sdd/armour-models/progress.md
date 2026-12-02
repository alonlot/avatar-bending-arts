# lane-armour-models progress

Branch `lane-armour-models` from origin/dev 471efcea. Budget: about 3 h (stop about 17:45 UTC).

## Plan (one group)
1. Shared mechanism: item interface `item/SculptedArmor` + client `client/gear/SculptedGear` (geometry JSON
   per element under `assets/avatarbending/headgear/`, same format and pattern as `client/earth/EarthHeadgear`).
2. Fire headgear: imperial three-spike helmet, Fire Lord five-prong crown, Crown Prince two-prong piece,
   Fire Sage tall headpiece, Fire Army heavy helmet (crest, neck guard, skull faceplate).
3. Air garments: orange shawl over yellow (young airbender), shaded monk/nun robes with a 3D wooden
   insignia necklace.
4. Evidence: gearphoto tool scenes, contact sheets under `docs/superpowers/evidence/gear/`.

Ruling: earth keeps its own `EarthHeadgear` class; the new mechanism copies its pattern instead of
moving earth onto it - cost if wrong: two near-identical loaders to merge later (small).
Ruling: only the helmets of the fire sets get sculpted models; chest/legs/boots keep the vanilla model -
cost if wrong: fire bodies still look flat next to earth bodies (open finding).

## Log
- 14:58 UTC: two sonnet implementers started (fire headgear + mechanism; air garments), one Gradle lock.

- Air garments (2 rounds used, budget max): evidence/gear/air_robes.jpg.
  Judgement round 2: the young airbender garb now reads at once as an orange shawl over a yellow shirt with
  an orange sash (WEAK only because there is no robe skirt). Monk (orange robe, yellow V collar, cuffs and
  sash) and nun (yellow robe, orange mantle) are clearly different and shaded with fold stripes. FAIL
  points that stay open: (1) the pendant is a 5x5 tan square with a glyph that reads as a letter, about a
  third of the chest wide, and the cord makes a V like antlers. Fix: a 3x3 px disc, cord as a U of 1 px beads,
  swirl as a 2-tone curl. (2) Sleeves are still wide box sleeves (arm inflate 0.4 vs body 0.6). (3) No robe
  skirt: legs show plain trousers. Verdict: young airbender WEAK, monk/nun WEAK (round 1 pendant was a
  checkerboard; round 2 is too large).

## Resume point
In progress. See log.
