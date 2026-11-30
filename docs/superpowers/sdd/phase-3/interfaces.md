# Phase 3 cross-plan interface contract (controller-owned)

Four plans are written in parallel. These names are FIXED so they agree. A plan may add members, never rename these.
Execution order: 3A -> 3C -> 3D -> (merge phase-1d-fire-abilities) -> 3B. One implementer at a time.

## Packages
- pure logic: `com.avatarbending.core.earth` (no net.minecraft / net.minecraftforge imports)
- MC-aware earth services: `com.avatarbending.world.earth`
- abilities: `com.avatarbending.ability.earth` (+ `EarthAbilities` registration class there)
- entities: `com.avatarbending.entity.earth`; blocks: `com.avatarbending.block.earth`; items: `com.avatarbending.item.earth`
- registries: `com.avatarbending.registry.EarthBlocks / EarthItems / EarthEntities / EarthSounds / EarthArmorMaterials / EarthBlockEntities`
- client: `com.avatarbending.client.earth`
- gametests: `com.avatarbending.gametest.earth`
- scripts: `build_scripts/earth/`; structure templates `src/main/resources/data/avatarbending/structures/earth/*.nbt` (template id `avatarbending:earth/<name>`)

## 3A produces (foundation)
- `core.earth.EarthMatter` — `enum Bendability { BENDABLE, METAL, NEVER }`; `static Bendability classify(boolean hasBlockEntity, boolean platinum, boolean unbendable, boolean metal, boolean bendable)`; `static boolean canBend(Bendability b, boolean metalbender)`.
- `world.earth.EarthBlockTags` — `TagKey<Block> BENDABLE, UNBENDABLE, METAL, PLATINUM` (ids `avatarbending:bendable|unbendable|metal|platinum`); `static Bendability of(BlockGetter level, BlockPos pos, BlockState state)`; `static boolean canBend(BlockGetter level, BlockPos pos, BlockState state, boolean metalbender)`.
- `core.earth.GroundKind` enum { NATURAL, SAND, WOOD, METAL, ICE, WOOL, GLASS, WATER, OTHER, AIR }.
- `core.earth.EarthGround` record(GroundKind kind, boolean barefoot, boolean underground, boolean stoneBiome, boolean spring, boolean enclosedInMetal, boolean enclosedInPlatinum, boolean metalbender).
- `core.earth.EarthChiConditions` — `static float regenMultiplier(EarthGround g)`, `static float rangeMultiplier(EarthGround g)`, `static boolean negated(EarthGround g)` (metal enclosure; metalbenders exempt unless platinum).
- `core.earth.SeismicFidelity` enum { FULL, DEGRADED, FUZZY, NONE } + `static SeismicFidelity of(EarthGround g)` + `int radius()` + `boolean entityDetail()` + `boolean heartbeat()`.
- `core.earth.JingMeter` — `void tick(boolean still, boolean fleeing)`, `void interrupt()` (attack or cast), `float value()` in [0,1], `boolean full()`, `boolean fleeing()`, `float releaseMultiplier()` (bonus if full, then resets), `float costMultiplier()` (2.0 while fleeing else 1.0).
- `core.earth.SpringCalendar` — `static boolean isSpring(long dayTime, int springDays, int yearDays)`.
- `core.earth.EditJournalModel` (pure) + `world.earth.EarthEditJournal` (SavedData via DimensionDataStorage.computeIfAbsent) — `static EarthEditJournal get(ServerLevel)`; `long beginOperation(UUID owner, String abilityId)`; `void record(long op, BlockPos pos, BlockState oldState, @Nullable CompoundTag oldBeNbt, BlockState newState)`; `void endOperation(long op)`; `int undo(ServerLevel, UUID owner, int count)`; `boolean atLiveCap(UUID owner)`.
- `world.earth.EarthConfig` — server ForgeConfigSpec (file avatarbending-earth-server.toml): `WORLD_EDITS` (enum WorldEditMode {PERMANENT, REVERTING, CONSTRUCTS_ONLY}), `BORROWED_DURATION_TICKS`, `JOURNAL_CAP_PER_PLAYER`, `SPRING_DAYS`, `YEAR_DAYS`, per-ability cap helper `static int capFor(String abilityPath, int dflt)`.
- `world.earth.EarthGroundSampler` — `static EarthGround sample(ServerPlayer p)`.
- `world.earth.EarthPlayerTracker` — own @SubscribeEvent PlayerTickEvent; `static JingMeter jing(ServerPlayer)`; `static EarthGround ground(ServerPlayer)` (sampled each tick for earthbenders).
- `world.earth.EarthPersistentFlags` — stored under player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG) key `avatarbending_earth`: `static boolean blindBandit(Player)`, `static void setBlindBandit(Player, boolean)`.
- `world.earth.EarthCastBus` — `static void addListener(BiConsumer<ServerPlayer,String> l)`; `static void fire(ServerPlayer caster, String abilityId)` (called by 3B's cast hook for every successful cast; JingMeter interrupt is a listener).
- `world.earth.EarthPulseReceiver` interface — `void onEarthPulse(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer bender, EarthPulseKind kind)`; `world.earth.EarthPulseKind` enum { STRIKE, RAISE, WAVE, WALL }; `world.earth.EarthPulses.deliver(ServerLevel, BlockPos, ServerPlayer, EarthPulseKind)` returns boolean (true if a receiver handled it).
- `command.EarthCommand` — `/bending earth undo <player> [count]` registered through its own RegisterCommandsEvent subscriber (do not edit BendCommand).

## 3C produces (world)
- `registry.EarthBlocks` (DeferredRegister<Block> + its BlockItems registered in EarthItems) — `EARTHBENT_GATE` (EarthbentGateBlock implements EarthPulseReceiver, BooleanProperty OPEN), `CHUTE_LIFT_PAD` (ChuteLiftPadBlock implements EarthPulseReceiver, FACING), `EARTH_AWAKENING_STONE`.
- `registry.EarthItems` (DeferredRegister<Item>) — the 14 earth scrolls `scroll_<family>` using the existing `item.ScrollItem(Properties, String abilityId)` with family-root ids.
- Structures: walled_town (+ academy), omashu (mountain city), earth_rumble (arena + marketplace); jigsaw JSON under data/avatarbending/worldgen/{structure,structure_set,template_pool}/earth_*; biome tags data/avatarbending/tags/worldgen/biome/has_structure/earth_*.json; loot tables data/avatarbending/loot_tables/chests/earth_*.json.

## 3D produces (equipment + gates)
- `registry.EarthArmorMaterials`, armor items in EarthItems; weapons/tools/items in EarthItems; `registry.EarthSounds` (DeferredRegister<SoundEvent>) + sounds.json entries — sound event names `earth.<ability_family>.<cue>` and hero cues `earth.hero.<name>`; 3B wires them.
- `registry.EarthEntities` (DeferredRegister<EntityType<?>>) — `BADGERMOLE`, `LARGE_EARTH_COIN` (+ 3B appends its construct types here).
- Badgermole cavern structure + `BadgermoleTrial` (SavedData-backed) + trial controller block; metal coin lesson.
- Items 3B relies on: `EarthItems.WAR_HAMMER` (Earthquake Stomp hammer variant), `EarthItems.METAL_CABLE_SPOOL` (metalbending grapple / line skating), `EarthItems.EARTH_KINGDOM_COIN`, `EarthItems.METEORITE_INGOT`.

## 3B produces (abilities; after 1D merge)
- Family ids (FIXED; scrolls and gates use these): novice `avatarbending:earth_fists`, `rock_column`, `earth_wall`, `earth_gauntlet`, `earthquake_stomp`; adept `slab_shackles`, `mire`, `earth_wave`, `rock_gloves`, `dust_cloud`, `sand_spout`; master `seismic_sense`, `metalbending`, `earth_armor`. (All namespaced `avatarbending:`.) Lavabending not registered (P-2).
- Variant ids `avatarbending:<family>_<canon_variant_name>` — 3B names them.
- `world.earth.EarthWorldEdit` (built on 1D's block-edit routine/BlockEditBudget), `entity.earth.EarthBlockConstruct` (extends 1D's BendingConstruct, carries a BlockState), client renderer.

## Amendments folded on 2026-10-02 (plan completion; plans are authoritative where they differ)
- 3A: `EarthGround` has a 9th component `palmContact` (8-arg constructor kept); `EarthGround.earthContact()`, `groundIsBendable()`; `world.earth.EarthChiSampler` (`regenMultiplier/rangeMultiplier/negated/seismic/maxChiBonus(ServerPlayer)`) — 3B adds only the overload `regenMultiplier(ServerPlayer, BenderState)`; `JingMeter.fullTicks()`, `static isStill(dx,dy,dz,onGround)`, `static isFleeing(moveX,moveZ,awayX,awayZ)`; `EarthPlayerTracker.tickPlayer`; `EarthEditJournal.beginOperation(UUID,String,long expiryTick)` overload (2-arg form sets reverting expiry itself); `undo` returns blocks restored; `EarthConfig.worldEdits()` safe accessor; cast-hook order negation -> cost multiplier -> release -> `EarthCastBus.fire`.
- 3D: `EarthEntities.ENTITIES` (not ENTITY_TYPES); `world.earth.EarthArmorEffects.immuneToDustBlind(Player)`; `world.earth.SurveyorsChains.inhibited(ServerPlayer)` / `bind(ServerPlayer)`; `EarthItems.SI_WONG_SANDBENDER_HELMET`; play earth cues through `registry.EarthSounds.play` (Tier 2 layers in code); extra cues `earth.metalbending.cable_zip/cable_crack`, `earth.seismic_sense.ping`.
- 3B: adds `EarthEntities.EARTH_SHARD`; `EarthStatus` behaviours for METAL_ARMOR, LINE_SKATING, EARTH_ARMOR, EARTH_TUNNELING, METEOR_FALL.
