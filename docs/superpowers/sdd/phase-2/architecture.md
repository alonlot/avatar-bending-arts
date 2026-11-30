# Phase 2 (Water) — cross-plan architecture contract

Binding on the authors and implementers of plans A, B, C, D. If a plan needs a name that is not
here, it defines it in its own task's **Produces** block and never renames anything below.
Paths are relative to `src/main/java/com/avatarbending/` unless they start with `src/` or
`docs/`. Package root `com.avatarbending`. mod_id `avatarbending`.

## Deviations added by Phase 2 (append to the water spec's section 2.4 in Plan A Task 1)
| # | Deviation | Why |
|---|---|---|
| D8 | Lunar eclipse is a deterministic schedule: every 8th full moon, night ticks 16000-20000 | vanilla has no eclipse; spec open item 6 recommends a shortened window |
| D9 | ADEPT tier is granted on learning all five Novice water abilities | no spec or plan grants Adept |
| D10 | Masters and elders are interaction blocks with chat dialogue, not NPC entities | NPC behaviour is master-spec Phase 5 |
| D11 | Plantbending costs 16 emeralds at the banyan elder | spec says "purchasable" without a price |
| D12 | Waterbending submarine cut | spec section 8 item 2 recommends it |

## Plan A — foundation (pure logic, no 1D dependency)

Pure = no `net.minecraft.*` / `net.minecraftforge.*` imports; JUnit-tested.

| Class | Kind | Contract |
|---|---|---|
| `core/water/WaterPhase` | pure enum | `LIQUID, ICE, VAPOR`; `next()` cycles LIQUID→ICE→VAPOR→LIQUID |
| `core/water/LunarCalendar` | pure | `static int moonPhase(long dayTime)` (0 = full, same formula as vanilla `DimensionType.moonPhase`: `(int)(dayTime / 24000L % 8L + 8L) % 8`); `static boolean isNight(long dayTime)` (time-of-day in [13000, 23000)); `static boolean isFullMoonNight(long dayTime)`; `static float nightStrength(long dayTime)` 0..1 peaking at 18000; `static float moonFullness(int phase)` 1 at 0, 0 at 4 |
| `core/water/LunarEclipseSchedule` | pure | `PERIOD_FULL_MOONS = 8`, `WINDOW_START = 16000`, `WINDOW_END = 20000`; `static boolean isEclipse(long dayTime)`; `static long nextFullMoonDay(long dayTime)` |
| `core/water/WaterChiConditions` | pure | `record Inputs(long dayTime, boolean raining, boolean snowing, boolean coldBiome, boolean hotBiome, boolean nether, boolean inOrAdjacentWater, boolean anySourceInRange, boolean oasisBlessing, boolean northernWarriorArmorAtNight, boolean eclipseStripped)`; `static float multiplier(Inputs)` (0 during eclipse or when stripped); `static float costMultiplier(Inputs)` (≈0.5 at full moon night); `static float constructScale(Inputs)` (≈2.0 at full moon night, 1.0 baseline) |
| `core/water/WaterSourceRules` | pure | `enum SourceKind { WATER_SOURCE, FLOWING_WATER, ICE, SNOW, CAULDRON, RAIN, WATER_SKIN, PLANT, CONDENSATION }`; `record SourceReport(Set<SourceKind> kinds, double nearestDistance)`; `static boolean canDraw(String abilityFamily, SourceReport)` — only `ice_claws` and `ice_breath` work with CONDENSATION alone; `static float volumeScale(SourceReport)` |
| `core/water/WaterPassives` | pure | `static boolean allowedWhileArmsBound(String abilityId)` (true only for `water_whip_kick`, the `ice_sled` family, the `ice_breath` family); `static float conductivityMultiplier(boolean holdingLiquidConstruct)` (1.75 liquid, 1.0 otherwise); `static float emotionalScale(float healthFraction)` / `emotionalAccuracyPenalty(float healthFraction)` (kick in below 0.3); `static float healersTouchRegenPerSecond(boolean inWater, boolean inCombat)`; `PUSH_PULL_WINDOW_TICKS = 60`, `static float pushPullCostMultiplier(boolean windowOpen)` (0.6), `pushPullDamageMultiplier(boolean)` (1.4) |
| `core/water/PhaseChangeRules` | pure | `record Freeze(int setTicks, int lifetimeTicks, float brittleness)`; `static Freeze freezeFor(MasteryTier tier, boolean phaseChangeLearned)` — D1: NOVICE slow (20 ticks set), brittle, short; phase_change learned: instant (0 ticks); `static boolean canCounterPhase(boolean phaseChangeLearned)` |
| `core/water/MeltTimer` | pure | D2: `static int meltTicks(float biomeTemperature, boolean packed)`; hotter = faster; `Integer.MAX_VALUE` at or below 0.15 (frozen biomes never melt) |
| `core/water/WaterEditRules` | pure | `enum Target { FIRE, FARMLAND, DIRT, WATER_SOURCE, ICE, SNOW_LAYER_SPOT, WATERLOGGABLE, OTHER }`; `enum Action { EXTINGUISH, HYDRATE, MUD, FREEZE, MELT, LAY_SNOW, WATERLOG, NONE }`; `static Action onWater(Target, boolean coldBiome)`, `static Action onFreeze(Target)`, `static Action onMelt(Target)` |
| `core/water/WaterProfile` | pure | fields + getters/setters: `boolean bloodbender`, `long eclipseStrippedUntilDay` (−1 = none), `long oasisBlessingUntil` (game time, −1 none), `long pushPullWindowUntil` (game time), `String iceDodgingMark` (""/"brave"/"wise"/"trusted"), `UUID betrothedTo` (nullable), `boolean waterSkinGranted`; `Map<String,Object> write()` / `static WaterProfile read(Map<String,Object>)` round-trip (same pattern as `core/BenderCodec`) |
| `core/water/WaterProgression` | pure | `NOVICE_FAMILIES = List.of("stream_the_water","water_bullet","water_whip","water_shield","ice_claws")`; `static boolean earnsAdept(Set<String> learnedIds)` (D9) |
| `core/water/WaterProfiles` | MC-aware | `static WaterProfile get(ServerPlayer)`, `static void save(ServerPlayer, WaterProfile)` — stored under `player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound("avatarbending_water")` |
| `core/water/WaterSourceScanner` | MC-aware | `static WaterSourceRules.SourceReport scan(ServerPlayer player, int radius)` — bounded cube scan, counts rain at the player, water skin in inventory |
| `core/water/WaterChiSampler` | MC-aware | `static WaterChiConditions.Inputs inputsFor(ServerPlayer)`, `static float multiplierFor(ServerPlayer)`, `static void tick(ServerPlayer, ChiPool, int ticksElapsed)` — base regen 0.2/tick like FireChiSampler; **wired into BenderCapability only in Plan D** (after 1D rewrites that line) |
| `core/water/LunarEvents` | MC-aware, Forge bus | once per night transition per level: broadcasts full-moon rise (plays `WaterSounds.FULL_MOON` to water benders) and eclipse start/end (message to water benders) |
| `core/water/WaterPassiveHandler` | MC-aware, Forge bus | healer's touch regen; D9 Adept promotion check once per second for water benders (so it also covers /bending learn and trial-taught abilities); conductivity hook (`LivingHurtEvent` lightning damage × `conductivityMultiplier(HeldWaterTracker.holdsLiquid(uuid))`) |
| `core/water/HeldWaterTracker` | pure | `static void set(UUID, WaterPhase)` / `clear(UUID)` / `holdsLiquid(UUID)` / `phaseOf(UUID)` — Plan D's constructs call it |
| `config/WaterConfig` | Forge `ForgeConfigSpec` SERVER | `BLOODBENDING_ENABLED` (bool, default true), `ECLIPSE_PERIOD_FULL_MOONS` (int, default 8), `MAX_WATER_EDITS_PER_CAST` (int, default 64); `static void register()` called once from `AvatarBending` |

## Registries (one-line hook each; created by the first plan that needs them)
- `registry/WaterRegistries.register(IEventBus modBus)` — the ONLY line added to `AvatarBending`'s constructor by Phase 2 (plus `WaterConfig.register()`); it registers every `DeferredRegister` below. Created in Plan A Task 1 with empty registers.
- `registry/WaterBlocks` (`BLOCKS`), `registry/WaterBlockEntities` (`BLOCK_ENTITIES`), `registry/WaterItems` (`ITEMS`), `registry/WaterEntities` (`ENTITIES`), `registry/WaterSounds` (`SOUNDS`), `registry/WaterArmorMaterials` (plain enum/class, not a registry), `registry/WaterCreativeTab` (`TABS`, one "Water Tribes" tab).
- Client: `client/water/WaterClientSetup` (`@Mod.EventBusSubscriber(value = Dist.CLIENT, bus = MOD)`) — renderers, item properties, layers.
- Abilities (Plan D): `ability/water/WaterAbilities.registerAll(AbilityRegistry)` called by ONE line inside `Abilities.bootstrap()`.

## Ability ids (Plan D registers; Plans B/C reference as strings only)
Family root = primary (L tap, hold L = charge on the same id). R = MODIFIER chord variant, shift = sneak chord variant (1D R-INPUT). Scrolls teach the root.

| # | Tier | Root | R variant | shift variant |
|---|---|---|---|---|
| 1 | NOVICE | `stream_the_water` | `stream_the_water_freeze` | `stream_the_water_return` |
| 2 | NOVICE | `water_bullet` | `water_bullet_frozen` | `water_bullet_snowball` |
| 3 | NOVICE | `water_whip` | `water_whip_ice` | `water_whip_kick` |
| 4 | NOVICE | `water_shield` | `water_shield_ice_wall` | `water_shield_sphere` |
| 5 | NOVICE | `ice_claws` | `ice_claws_darts` | `ice_claws_gauntlet` |
| 6 | ADEPT | `water_cloak` | `water_cloak_octopus` | `water_cloak_ice_spears` |
| 7 | ADEPT | `ice_spear` | `ice_spear_discs` | `ice_spear_anchor` |
| 8 | ADEPT | `ice_prison` | `ice_prison_encase` | `ice_prison_line` |
| 9 | ADEPT | `ice_sled` | `ice_sled_ramp` | `ice_sled_mist_step` |
| 10 | ADEPT | `ice_breath` | `ice_breath_steam` | `ice_breath_condense` |
| 11 | ADEPT | `water_spout` | `water_spout_drill` | `water_spout_maelstrom` |
| 12 | ADEPT | `water_rings` | `water_rings_razor` | `water_rings_suspend_rain` |
| 13 | MASTER | `phase_change` | `phase_change_counter` | `phase_change_tunnel` |
| 14 | MASTER | `healing` | `healing_ally` | `healing_cleanse` |
| 15 | MASTER | `plantbending` | `plantbending_drain` | `plantbending_liquids` |
| 16 | MASTER | `bloodbending` | `bloodbending_marionette` | — |

All ids are `avatarbending:<name>`. Lang keys `ability.avatarbending.<name>`.

## Shared seams between C/D and B
- `block/water/WaterBendingTarget` (interface, Plan C): `void onWaterBending(ServerLevel level, BlockPos pos, ServerPlayer bender, WaterPhase phase)`. Plan D's `WaterWorldEdit` calls it on any block implementing it that a water ability hits. Implemented by the canal lock stone (Plan C). Plan C tests it by calling the interface directly in a GameTest.
- `worldgen/water/SpiritOasisRite` (Plan C) exposes `static boolean isRiteArmed(ServerLevel, ServerPlayer)` and `static void completeCounter(ServerLevel, ServerPlayer)`; Plan D's `phase_change_counter` calls `completeCounter` when it seizes the rite stream. Plan C builds the offering, koi, and arming; Plan D finishes the counter.
- Scroll items (Plan C): `item/water/WaterScrollItem extends ScrollItem` registered as `scroll_<root>` for all 16 roots except the three trial-taught masters (`healing`, `phase_change`, `plantbending` get no scroll item); `hama_scroll` teaches `bloodbending` and applies the P-3/P-7 consequences.
- Sounds (Plan B registers in `WaterSounds`; Plan D plays them). Event ids `avatarbending:water.<name>`; Tier-3 hero cues: `water.release`, `water.ice_freeze`, `water.whip`, `water.ice_breath`, `water.spout_loop`, `water.healing`, `water.bloodbending`, `water.full_moon`. Plan A's `LunarEvents` plays `water.full_moon` through a `ResourceLocation` lookup so it compiles before Plan B registers it (falls back silently to vanilla `block.amethyst_block.chime` if missing).
- Water skin (Plan B): `item/water/WaterSkinItem` with `static int charges(ItemStack)`, `static boolean consume(ItemStack, int)`, `static void fill(ItemStack, int)`, `MAX_CHARGES = 8`. Plan A's scanner detects it by item id `avatarbending:water_skin` (string lookup) so it compiles before Plan B.

## File/path conventions
- Structures: `src/main/resources/data/avatarbending/structures/water/<name>.nbt` (PLURAL `structures`, 1.20.1).
- Worldgen JSON: `data/avatarbending/worldgen/{structure,structure_set,template_pool}/water/<name>.json`; biome tags `data/avatarbending/tags/worldgen/biome/has_structure/<name>.json`.
- Loot: `data/avatarbending/loot_tables/chests/water/<name>.json`.
- Build scripts: `build_scripts/water/*.py`; own NBT writer `build_scripts/water/water_nbt.py`.
- Textures: `assets/avatarbending/textures/{block,item,entity,models/armor}/water_*.png` or clearly water-named files.
- Tests: `src/test/java/com/avatarbending/core/water/*Test.java`; GameTests in `src/main/java/com/avatarbending/gametest/water/*GameTests.java` following `gametest/FireFistsGameTests.java` and `verification/ScrollAndEquipGameTests.java`.

## Plan ownership (who builds what)
- **A — foundation:** every class in the Plan A table, `WaterRegistries` + empty registers + creative tab, `WaterConfig`, the D8-D12 rows appended to the water spec, `LunarEvents`, `WaterPassiveHandler`.
- **B — gear, items, culture, sound:** armor (5 sets + wolf shield), all section-5 items except scrolls (water skin, vial of Spirit Oasis water, weapons, flower stars, tangle mine entity, portable water pump block, betrothal necklace/armband, ice-dodging marks, swamp skiff, foods), the `spirit_oasis_spring` block (right-click with a glass bottle → the one-per-world vial, `SavedData`), the ice-dodging run (start/finish marker blocks `ice_dodging_start` / `ice_dodging_finish`, run tracker, mark choice, first water skin), every `WaterSounds` event + sounds.json composites + the 8 Tier-3 generations, all item/armor textures.
- **C — world:** water blocks (carved ice family, chi-path mannequin nodes, moon gate set, totem column, canal lock stone, training targets, master's lectern, swamp elder seat, whale-bone-free vanilla bone is used for ribs), the awakening trial, the healing-hut trial, the Spirit Oasis offering + Tui/La koi entities + koi-harm eclipse + rite arming, the canal lock, bloodbending consequences on blocks, scroll items + `hama_scroll`, loot tables, every structure (Agna Qel'a with palace/school/huts/armory/canals/lock/oasis/spike field, Southern village raided + rebuilt, Foggy Swamp stilt village, banyan-grove tree, Fire Nation prison ruin) with jigsaw worldgen, the rendering skill copy, textured renders. C places B's marker blocks and loots B's items.
- **D — abilities:** merge `phase-1d-fire-abilities`, reconcile names against the merged engine, `WaterDamage`, `WaterWorldEdit` (on 1D's corrected routine), water constructs, water particle sprite + VFX via 1D's generic emitter (blue), chi sampler wiring + eclipse/arm-binding/bloodbending-config gates in the cast path, all 16 ability families, the rite counter finish, GameTests per ability.
