# lane-missing-items progress

Scope (coordinator brief 2026-12-02): register the spec items that were missing (fire: poison knife,
pearl-handled dagger, kabuki mask, paper dragon, fire flakes, chili; air: Pai Sho tile set) and give
every item a survival source (final-review/world.md "(c) No survival source": 80 items).

## Plan
- Task A (sonnet, this checkout): the 7 items: registration in FireItems/AirItems, behaviour, original
  16x16 textures (build_scripts/generate_fire_festival_textures.py), lang, recipes, JUnit + GameTests.
- Task B (sonnet, worktree branch missing-items-loot): one equipment loot pool per nation
  (build_scripts/append_nation_equipment_loot.py), Kyoshi leggings/boots, avatar relic,
  build_scripts/check_item_sources.py, young airbender shawl recoloured orange.

## Done
- 5cce6525: poison_knife (poison 5 s on hit), pearl_handled_dagger (inscription tooltip), kabuki_mask
  (head-slot equippable), paper_dragon (flame/spark toy, 20-tick cooldown), fire_flakes (food, fire
  resistance 10 s), chili (food; firebenders get +10 chi and 1.5x fire chi regen for 600 ticks, stored in
  persistent data, read by FireChiSampler.tickRegen; core/fire/ChiliBuff.java), pai_sho_tile_set
  (AirLoreItem). Textures: build_scripts/generate_fire_festival_textures.py,
  build_scripts/air/gen_pai_sho_texture.py. Recipes for all but chili (loot only). Items added to vanilla
  Combat/Food/Tools tabs (item/festival/FestivalCreativeTabs.java). Tests: FestivalGoodsGameTests (5),
  FestivalResourcesTest (JUnit).
- 9866e1d9 (merged): build_scripts/append_nation_equipment_loot.py appends one equipment pool per nation
  (fire: caldera_town_novice, sun_warrior_adept, fire_nation_prison; water: southern_village,
  agna_qela_armory, foggy_swamp; air: summit_temple_novice, hanging_temple_adept; avatar_relic also in
  eternal_flame_chamber); Kyoshi leggings/boots in the earth town pool; young airbender shawl icon orange.
- build_scripts/check_item_sources.py: 284 items, 4 without a data source, all handed out by code
  (bison_whistle, koi_bucket, spirit_oasis_vial, sunstone). Spawn eggs, master scrolls and raised pies
  excluded by design.
- Textures checked on one contact image: all 8 read clearly as their item.

- 5723b2b1, a5c881e1: FireScrollResourcesTest and FireScrollGameTests check only the scroll entries of
  caldera_town_novice / sun_warrior_adept (the chests now also hold the equipment pool); the scroll sets
  are still checked exactly.
- Tests: ./gradlew test green (2583); ./gradlew runGameTestServer green (1539/1539).

## Open findings
- HogMonkeyGameTests "ahog monkey spawns and wanders off its spot" failed once (15:12 UTC run), passed in
  the next run and in the implementer's run: a flake, not caused by this lane.
- kabuki_mask has no worn head model (icon only; it equips like a carved pumpkin, with no overlay).
- Chili regen bonus has no GameTest (instant chi and the active flag are tested; the maths is JUnit).
- Survival source of the airbender staff is loot in hanging_temple_adept, not a temple rite (review
  suggested a rite); a rite would be an air-lane task.
- The review's worn-image evidence for air clothing (young airbender garb, monk robes) is not recorded.

## Resume point
Lane done (READY). Next work, if any: worn kabuki mask model; staff from an air temple rite.
