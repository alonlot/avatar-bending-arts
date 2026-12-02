# SDD ledger: lane-water-gear (Phase 2 Plan B: gear, culture, sound)

Branch `lane-water-gear` from origin/dev 7b27c76 (2026-11-30). Plan:
docs/superpowers/plans/2026-09-18-phase-2-water-b-gear-culture-sound.md (14 tasks). Rules:
docs/superpowers/sdd/LANE_RULES.md. Sound id table shared with lane-water: water-gear/sound-ids.md.

## Done
| Commit | What | Verified |
|---|---|---|
| (sound-ids) | sound id table, coordinator told | doc only |
| M1 | Task 1 (catalog, WaterSounds, WaterSoundPlayer, sounds.json, 105 subtitles) + water skin item, real `WaterPlanHooks.skin()` (installed in `WaterItems` static init), cauldron fill, icon + full-variant model, creative-tab icon, I7 test replaced | unit 1489/0; GameTests 575/575; RED: hook install removed -> `theplanhookistherealskinandcastsdrainit` failed, restored |

| (gearphoto) | dev-only in-game photo tool `verification/gearphoto/GearPhoto` + `build_scripts/water/gear_photo.sh` (scene scripts in build_scripts/water/scenes/) | water skin photographed in frames, hand, hotbar: evidence/water-gear/water_skin.jpg |
| (gear sounds) | 21 item/culture cues from ElevenLabs (`generate_water_gear_sounds.py`), manifest oracle `WaterGearSoundAssetsTest` | proof cue first (9 credits), batch 20 (159 credits, 0 retries); loudness checked with volumedetect; RED: a missing OGG fails the test |

Judgement (water skin, evidence/water-gear/water_skin.jpg): reads as a seal-leather pouch with a blue
tie, cord and white wave crest; the full skin is visibly plumper and darker than the empty one. At
16 px it is clear in an item frame and in the hotbar. Not yet seen: a third-person hip carry (no
custom model; it is a flat item).

| 3b8847e | merge origin/dev (lane-water catalog adopted, 21 gear cues folded into ITEM_AND_CULTURE, flat layout) + Tasks 2-3 armor (wg-task-2-3: 1d28579, f657c35) | unit 1579/0, GameTests 636/636; RED: 5 armor breaks each failed its own test; texture --check fails on 2 red lines / 1 wolf eye. READY sent |
| 065f1c9 | Task 4 bone spear + notched wolf shield (wg-task-4: ca15eaa) | unit 1582/0, GameTests 642/642; RED: handler removed -> 3 fail, guards removed -> 4 fail, notch widened -> unit fails |

Judgement (armor, evidence/water-gear/water_armor.jpg, water_armor_side_worn.jpg): all five sets are
distinct and recognisable on stands and worn: parka with fur hood ring and wave band; Southern
warrior wolf face paint and white circles on gray bracers; wolf-head helmet with amber eyes and muzzle;
Northern warrior dark hood and mask; Foggy Swamp leaf hat, wooden guards, wrappings. Weak points: the
Northern warrior's three vertical red lines on white read a little like flag stripes; the leaf hat
reads as a bush, not one giant leaf (vanilla armor shape limit; a custom armor model would fix it);
the snout is flat paint. Open polish items, not blockers.

Judgement (weapons, evidence/water-gear/weapons.jpg): the shield is a real 3D tall hexagon with a
bone rim, both side notches visible, blue face with a white wolf mask and wave; back boards and straps
show in first person; blocking pose works in both views. The spear reads as driftwood haft, blue/white
binding, ivory leaf head, in hand and in frames. Weak point: the wolf crest is a stylised mask at
~12 texels.

| 42b43e4 | Northern warrior helmet fix (coordinator review): red lines on black paint, white eye band, silver-rimmed navy mask; --check + unit test forbid red beside white | photographed worn: evidence/water-gear/northern_warrior_fix.jpg; reads as war paint, no flag look |
| 4bbacda | Task 6 thrown weapons (wg-task-6: 82bf82f, efab992), Task 5 village weapons (wg-task-5: cc63dff), origin/dev merge (en_us union, no dev key lost) | unit 1798/0; GameTests 812/812 (run 3; run 1: 4 bloodbending-config flakes, run 2: one fire sustained-effect flake; reported). READY sent |

Judgement (thrown, evidence/water-gear/thrown.jpg): boomerang and flower star are crisp in frames
and hand; in flight both render as their spinning 3D item model (never invisible); the star's shatter
on stone is a clear icy shard + snowflake burst. Weak: star translucency subtle; far boomerang tiny.
Judgement (village weapons, evidence/water-gear/village_weapons.jpg): five distinct icons (club with
hook notch, toothed jaw blade, curved scimitar, toothed machete, blue-headed axe); flat sprites in hand.
Weak: the jaw blade reads as a toothed bone blade more than a jaw; the club's hook is ~4 px.

| 3e85919 | Task 8 foods + swamp skiff (wg-task-8: 12096ed) | branch: unit 1804/0, GameTests 816/816; RED: 6 breaks each failed its own test |
| 16337b66 | Task 7 tangle mine + portable pump (wg-task-7: bb23da3) | unit 1804/0, GameTests 821/821; RED: 7 breaks each failed its own test |
| b3735d16 | origin/dev merge | unit 1962/0; GameTests 953: earth BadgermoleGameTests.calmWearsOff fails twice (earth-gear batch isolation: a note block in a neighbour test re-pacifies), earthFists once; no 2B failure. READY sent |
| 4909178d | Task 9 Spirit Oasis spring + vial (wg-task-9: b493b02e) | unit 1962/0; GameTests 957: only earth calmWearsOff (known, not 2B); RED: 5 breaks each failed its own test |
| 3b1875a5 | Task 10 betrothal (wg-task-10: e9c6c007) | unit 1965/0; GameTests 963: only earth calmWearsOff (known); RED: 7 breaks each failed its own test |

Judgement (provisions, evidence/water-gear/provisions.jpg): four foods distinct at 16 px (prunes on
bone dish, loaf, noodle bowl with chopsticks, cookies); skiff clearly not vanilla: dark wet planks,
moss, vine lashings, seen beside a vanilla raft. Weak: moss a little noisy; hull geometry is vanilla raft.
Judgement (devices, evidence/water-gear/devices.jpg): mines float half-submerged with trailing kelp; the
burst covers a mob in splash/kelp/green stink with no block damage; the pump clears a fire ring and
leaves a fire 9 blocks away; pump model reads as stave tank, blue band, spout, bone lever. Weak: the
16 px mine icon is busy; the 3D net reads a bit like a checker up close.

Judgement (Spirit Oasis, evidence/water-gear/spirit_oasis.jpg): at night the spring reads as a small
mossy stone basin with a pale glowing surface, sparkles and light; the vial (corked flask, silver-blue
fill) is clear in frames, hotbar and hand; the revive burst (glow + end-rod sparkles) is visible. Weak:
the surface glow is a lit texture, subtle at distance.

Judgement (betrothal, evidence/water-gear/betrothal.jpg, betrothal_icons.jpg): necklace = blue ribbon U
with bone bead and carved pale stone; three motifs distinct (square swirl, moon disc, waves) and the
armband reads as a blue cord ring with a lashed stone. Weak: the wave motif is closest to a scribble;
held/worn the items are flat sprites (no worn-necklace layer: open polish item); bond particles not
photographed (needs two players).

## Rulings
- Ruling WG-S1: palette ids renamed to the ids 2D already plays on dev (impact_slap->impact,
  ice_creep->creeping_ice, ice_scrape_loop->sled, steam_hiss->steam, plant_rustle->plant) - cost if
  wrong: none (ids only; 2D needs no change).
- Ruling WG-1: the skin hook is installed from `WaterItems`' static initialiser (runs when
  WaterRegistries registers ITEMS, before any cast or GameTest) - cost if wrong: hook missing in a
  context that never loads WaterItems (none in a running mod).
- Ruling WG-2: the water skin also fills from a water cauldron (one level, like a bottle); spec 5
  "refilled from any source" - cost if wrong: one branch.
- Ruling WG-3: `WaterDamageGameTests.unregisteredCueFallsBackToVanilla` (2D finding I7) replaced by
  `everyWaterSoundCueResolvesToAModEvent`; it could only pass while 2B was absent - cost if wrong:
  no test of the fallback path (the fallback is now dead code for registered cues).
- Ruling WG-4: lang sub-key for the charge line is `.tooltip` (AbilityLangTest only accepts
  .lore/.desc/.description/.tooltip) - cost if wrong: none.

- Ruling WG-5: all 21 item/culture cues are ElevenLabs-generated (LANE_RULES "ElevenLabs only"),
  not Tier 1/2 vanilla composites; the shared layout rule `water.a.b -> sounds/water/a/b.ogg`
  lets generate_water_sounds_json.py pick up any generated file - cost if wrong: ~168 credits.
- Ruling WG-6: hero cues and family/palette cues are NOT generated by this lane (LANE_RULES
  sound ownership, 2026-11-30): plan Task 14 moves to lane-water unless the coordinator says
  otherwise - cost if wrong: the 8 hero cues stay Tier 2 until someone generates them.
- Ruling WG-7: in-game evidence for items comes from the gearphoto tool (scenes are versioned
  next to the generators), not the ability recorder - cost if wrong: none (dev only, excluded
  from the jar with verification/**).

- Ruling WG-8 (Task 4): the notch thrust fires from whichever hand is not raising the shield (B-1 "the
  other hand") - cost if wrong: one line.
- Ruling WG-9 (Task 4): the spear is 3D in hand (forge:separate_transforms, trident transforms) and
  a flat icon elsewhere; Task 13 must NEVER write bone_spear*.json or wolf_shield*.json - cost if
  wrong: the 3D models are overwritten by flat ones.
- Ruling WG-10 (Task 4): item textures may be any square multiple of 16 (the shield atlas is 64x64)
  - cost if wrong: one assert.
- Ruling WG-11 (Tasks 2-3): the three Northern warrior forehead lines are vertical (columns 2/4/6);
  --check uses colour classes because the sheets are shaded; icons live in icons/armor.py - cost if
  wrong: repaint one pattern.

- Ruling WG-12..16 (Task 6): wooden boomerang with wrapped grip (art over spec's "metal"); spinning
  item-model renderer; outbound 3 deg/tick curve + homing after 20 ticks; hit tests accept >=0.9x
  damage (zombie armor); saved FlightTicks read as is (photo hover) - cost if wrong: constants/one icon.
- Ruling WG-17 (Task 5): jaw blade = arctic wolf jawbone (spec), club/jaw blade extend
  WaterMeleeItem, axe on WHALE_TOOTH tier, disarm cooldown only when something was hooked - cost
  if wrong: one icon / one base class / one argument.

- Ruling WG-18..23 (Task 7): custom burst instead of Level.explode (no block damage, snare lands);
  Slowness IV snare + zero horizontal motion; mine set on the water surface when aimed at water; 3D
  mine everywhere but GUI slots (Task 13 must not write tangle_mine*.json); block art driver
  generate_water_block_textures.py over blocks/*.py (Task 13 adds modules there, never writes
  portable_water_pump*.json); pump FACING + barrel hitbox - cost if wrong: constants/one method.
- Ruling WG-24..27 (Task 8): food chi for anyone who bends water (the Avatar too); warmth deadline in
  persistent data root (ends on death); SwampSkiffRenderer with own texture on the raft geometry;
  .tooltip lines for foods and skiff - cost if wrong: one line each.

- Ruling WG-28 (Task 9): Plan 2C already owns SpiritOasisGameTests (the rite), moon_gate_threshold
  and an oasis structure that places avatarbending:spirit_oasis_spring by NAME (pending Plan B); 2B
  registers spirit_oasis_spring and spirit_oasis_vial with exactly those ids; the plan's test class is
  renamed SpiritVialGameTests - cost if wrong: one class rename.
- Ruling WG-29 (Task 9): the vial has no enchant glint (purple glint turned the water violet); EPIC
  rarity marks it - cost if wrong: one method.
- Ruling WG-30 (Task 9): the spring is a 14/16 basin, noOcclusion, light 12, sparkle particles;
  placed as one block-state-free block - cost if wrong: 2C placement tweak.

- Ruling WG-31..33 (Task 10): icons in icons/betrothal.py; armband carries the same three motifs;
  flat models with an avatarbending:motif override (Task 13 must never write betrothal_*.json);
  BATCH_GEAR_2 "water_gear_2" added (water_gear was at 38) - cost if wrong: none / one tuple.

## Open findings
- Polish (not blocking): a worn betrothal necklace render layer (canon: always worn) does not exist;
  the ocean-wave motif reads weakly at 16 px.
- Pump is not in the mineable/axe tag (shared tag file); Task 13 may add it with "replace": false.
- Flaky (not 2B code, reported to coordinator 4bbacda): bloodbending-config GameTests failed once in 3
  runs (suspect WaterConfig set() vs Forge async config reload); FireBreathing sustained-effect once.
- 2D-owned (lane-water): I1 `WaterCastGate` still decides "has a skin" by item id and
  `WaterSources.findSkin` returns the FIRST skin even if empty; with the real hook an empty skin now
  makes `consumeSkinCharge` return false after chi was spent (the free-cast bug is real until 2D's
  fix batch checks `WaterPlanHooks.skin().charges(stack) > 0`).

## Coordinator ruling (2026-11-30 18:39)
lane-water's catalog (WaterSoundCatalog/WaterSounds/WaterSoundPlayer, manifest
build_scripts/water_sounds_manifest.json, ITEM_AND_CULTURE extension point) is the single water
catalog; 2B Tasks 1 and 14 and the I7 test belong to lane-water. When origin/lane-water is pushed:
merge it, take ITS catalog classes and I7 test, drop ours (WG-S1, WG-3 superseded), register the 21
generated gear cues through ITEM_AND_CULTURE, keep the skin + hook, resend READY TO MERGE.

## Owner rule (2026-11-30 21:01, LANE_RULES "Process", dev aa692d85)
This session only plans, briefs, reviews diffs/contact sheets and integrates. ALL coding (code,
tests, asset scripts, fixes) goes to sub-agents with model "sonnet". Wave C agents (started before)
finish as they are; every later implementer is sonnet.

### Tasks 11-12: ice dodging course + forehead mark (finished from the WIP commit 5c73a9d7)
- Built the WIP (it compiled as written). Fixes: IceDodgingScoring.choose no longer awards Wise to an
  all-zero run (slow, bumpy, unhurt): Wise needs a score above 0, the fallback is Trusted (the plan names
  none); IceDodgingRuns.clearAll() wired to ServerStoppingEvent; IceDodgingRuns.collisions(UUID) accessor.
- Tests: IceDodgingScoringTest (+ all-zero case), SIceDodgingMarkPacketTest (new, unit: round trip,
  unknown id, over-long refused); GameTests added: finish marker alone, TIMEOUT_TICKS cancel, collision
  rising edge, Trusted mark + rider through a run, server stop clears runs. Unit 2461/0.
  GameTests: 1484 run, 1 failure, the earth `duststeppingraisesathinpillartothefoot` (not this lane); every
  IceDodging and mark-sync test passed.
- RED proofs (plan Step 8), on the unit packet test: removing sanitizeMarkId from decode fails
  anUnknownMarkDecodesToNoMark; replacing readUtf(MAX_MARK_LENGTH) with readUtf() fails
  anOverlongMarkIsRefusedByTheBoundedDecoder. Both restored.
- Evidence: evidence/water-gear/ice_dodging_marks.jpg (gearphoto scenes ice_dodging_{wise,brave,trusted}):
  start/finish markers on the ice lane, and the three marks on the forehead, front and three-quarter.
  Judgement: marks read clearly on the forehead above the eyes, distinct shapes (Wise a diamond with a
  light centre, Brave a slanted band, Trusted a flat band), no z-fighting; markers read as a banner
  and bone post on an ice base with a blue water glyph. The mark is small at normal distance (it is one
  forehead strip), visible but not loud.

## RESUME POINT (2026-12-01, after READY TO MERGE of Tasks 9-12)
- Done: Tasks 2-12 on lane-water-gear. Tasks 11-12 (ice dodging course, forehead mark) finished from
  WIP 5c73a9d7: all-zero run no longer earns Wise (Trusted), RUNS cleared on server stop, new tests
  (timeout, finish-only, collision edge, Trusted run, packet decode); RED proofs done on the JUnit
  packet test (sanitize, readUtf bound). Evidence `evidence/water-gear/ice_dodging_marks.jpg`; lead
  judgement: the three marks are clearly visible on the forehead and look different (diamond / slanted
  band / flat band), no z-fighting; markers read as banner posts on an ice base. Marks are small at
  normal distance.
- Tests at the READY commit (dev merged): unit 2469/0, GameTests all 1495 required passed. Earlier
  runs that day each had ONE different non-water failure that passed in the other runs (flakes in
  other lanes): DustCloudGameTests.dustSteppingRaisesAThinPillarToTheFoot,
  a smoke-screen test (asmokescreenkeepsmobsfromholdingthecasterevenwhentheytryagain),
  SeismicSenseFeelsThroughWalls (seen on lane-water-world).
- WIP branches: none (wg-task-11-12 is merged and may be deleted).
- Open: the Brave-mark path (survival + /damage during a run) is unit/GameTest-covered but not checked
  in a client; the plan's GameTest RED proof for the packet bound was done on JUnit only.
- Next step for a fresh session: merge origin/dev; Task 13 (recipes, remaining art, asset-completeness
  test; must not overwrite the 3D models of WG-9, WG-21, WG-22, betrothal_*.json or icon-module
  textures); optional polish: worn betrothal necklace layer, wave motif. Task 14 is lane-water's.

## Final polish: skin, betrothal pendants, tangle mine (reviewer findings, world.md)
- Water skin redrawn (icons/travel.py, new generate_water_skin_models.py): soft leather pouch, blue cord, cork,
  strap, stitched seam; 3D model everywhere but the GUI slot. Worn: client/water/WornGearLayer draws a small pouch
  on a belt at the right front hip. Rule (core/water/WornGear): carried = hotbar or off-hand; not drawn while a skin
  is held in the main hand.
- Betrothal necklace/armband worn layer (same layer): carried anywhere in the main inventory/hotbar/off-hand
  (canon: always worn); blue band + carved stone pendant at the throat; blue band on the left upper arm. State is
  synced by culture/water/WornGearSync -> SWornGearPacket (every 10 ticks, on change, and on StartTracking).
- Tangle mine: tan skin drum in a bright yellow-green bamboo frame (hoop, upright and crossed ribs), tied cord,
  seaweed only a small accent (icons/devices.py, generate_device_models.py). Pump untouched.
- Evidence: evidence/water-gear/{water_skin,betrothal,devices}_final_r2.jpg (scene scenes/water_items_final.txt).
- Open: the mine is still box-like (two stacked boxes) from the side; the pendant is small at 4+ blocks.

## RESUME POINT (2026-12-02, lane-gear-water-final, final polish round)
- Rows done (final-review/world.md, updated with evidence): Foggy Swamp set PASS, Water skin PASS,
  Betrothal PASS, Tangle mine and pump PASS, Southern warrior kit WEAK (2 rounds used, the max).
- New: SculptedArmor water headgear (headgear/water_gear.json, build_scripts/water/generate_water_headgear.py,
  WaterHeadgearGeometryTest); worn-gear layer for the hip water skin and betrothal pendants (core/water/WornGear,
  culture/water/WornGearSync, network/water/SWornGearPacket, client/water/WornGearLayer, WornGearTest);
  new water skin and tangle mine models. Scenes: scenes/water_armor_final.txt, scenes/water_items_final.txt.
- Open findings, in order of value: (1) Southern face paint: narrower black eye band, skin gaps on the
  forehead, no skin-coloured top corners (they read as ears). (2) Tangle mine is a boxy parcel; make it a
  round drum. (3) Pump SMOKE puffs are large black squares up close; use a lighter steam particle.
  (4) Foggy Swamp arm/leg wraps are busy. (5) Betrothal "worn when in inventory" rule (see ruling in world.md).
- WIP branches: none.
- Tests at READY (dev merged): unit 2761/0; GameTests run 1: 1 failure, LightningGameTests.aFullChargeHitsMuchHarderThanATap
  (fire, not touched here: full charge hit 0.0, a flake); run 2: all 1569 required passed.
