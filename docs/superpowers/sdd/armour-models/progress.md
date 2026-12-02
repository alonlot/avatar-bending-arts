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

## Resume point
In progress. See log.
