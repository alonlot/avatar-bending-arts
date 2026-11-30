# Phase 2 (Water) Plan B — Gear, Items, Culture and Sound Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Everything a Water Tribe player wears, carries, eats, rides and hears exists and
works: five armor sets and the functional notched wolf shield, every section-5 item except
scrolls (submarine cut, D12), the Spirit Oasis vial and its one-per-world spring, betrothal
pendants, the ice-dodging run with its three marks, and a full Tier 1/2 sound layer for all
16 ability families plus the eight Tier-3 hero cues, generated once.

**Architecture:** All registrations live in the Water* registry classes Plan A created
(`WaterItems`, `WaterBlocks`, `WaterEntities`, `WaterSounds`, `WaterArmorMaterials`,
`WaterCreativeTab`) and are hooked by Plan A's single `WaterRegistries.register(modBus)` line,
so this plan never touches `AvatarBending`, `ModItems` or any 1E class. Pure rules (sound
catalog, ice-dodging scoring, betrothal range, skiff speed) live in `core/water/` and are
JUnit-tested; everything that touches the world has a GameTest in `gametest/water/`. Server
code decides; the one client feature (the painted forehead mark) receives its data through a
bounded, direction-pinned packet on a separate `avatarbending:water` channel. Textures are
procedural Pillow scripts under `build_scripts/water/`; sounds are data (`sounds.json`
`"type":"event"` composites written by a merge-safe generator) until the eight hero cues are
generated exactly once.

**Tech Stack:** Minecraft 1.20.1, Forge 47.4.23, Java 17, ForgeGradle 6, JUnit 5, GameTest
framework, Python 3 + Pillow 10.4, ffmpeg (on PATH at `C:\ffmpeg\bin`), ElevenLabs
sound-generation API (Task 14 only).

**Spec:**
- `docs/superpowers/specs/2026-09-17-water-tribes-design.md` — the authority for content;
  this plan implements sections 4, 5 (except scrolls and the submarine), 6 (ice dodging,
  betrothal) and 7.
- `docs/superpowers/specs/2026-09-17-avatar-bending-arts-design.md` — master; 5.4, 10.1 and
  11 are binding.
- `.superpowers/sdd/phase-2/architecture.md` — the cross-plan contract (names fixed); rulings
  P-1..P-12 in `.superpowers/sdd/phase-2/progress.md` are binding.

## Global Constraints

- Minecraft **1.20.1**, Forge **47.4.23**, Java **17**. mod_id `avatarbending`, package
  `com.avatarbending`. Never change versions.
- Worktree `C:\Users\alonl\avatar_wt\phase-2-water`, branch `phase-2-water`. Work only there.
- **Memory lock — never skip.** Every Gradle command in this plan is written as
  `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew <args> --console=plain`
  run from the worktree root. Waiting for the lock is normal; never kill or bypass it.
- **No GUI, ever.** In-game verification = GameTests via `runGameTestServer`, plus
  `runClient`/`runServer` log inspection. Never script mouse or keyboard input.
- **Purity.** Classes under `core/`, `primitive/`, `ability/` (except ability implementations)
  import nothing from `net.minecraft.*` / `net.minecraftforge.*`. `ClientBoundaryTest` must
  stay green.
- **Server authority.** Items, blocks and entities decide on the server (`!level.isClientSide`);
  no damage, chi change or world edit runs on the client.
- **Packets:** only the 6-argument `registerMessage` with an explicit `NetworkDirection`;
  decoders are bounded (string length capped, values validated).
- **World edits** (master 5.4): the only block edit in this plan is the portable water pump
  removing fire blocks. It is not bending (no player actor), so no place/break event is
  posted; it still never touches a block with a block entity and never drops items.
  Any future bending edit follows snapshot → set → post Forge event with the player as actor →
  `snapshot.restore(true,false)` on veto, real hit face, per-cast caps, and seeds positions
  with `hit.getBlockPos().relative(hit.getDirection())`.
- **Namespaced ids in every JSON** (`avatarbending:...`, `minecraft:...`).
- **Reflection** on Minecraft members only through `ObfuscationReflectionHelper` with SRG names
  (this plan uses none).
- **Never commit** `build/`, `.gradle/`, `run/`, `.superpowers/`. `git add` specific paths only.
  Commit trailer: `Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>`. If git complains
  about identity: `git -c user.email=david.bolotnikoff@gmail.com -c user.name=alonl commit ...`.
- **Merge safety.** Never edit `ModItems`, `ModSounds`, `ModEntities`, `ModArmorMaterials`,
  `ModBlocks` (1E's) or `AvatarBending.java`. Shared files touched here: `en_us.json` and
  `sounds.json` (append/merge only, P-10), `data/minecraft/tags/items/freeze_immune_wearables.json`
  (`"replace": false`). New network traffic uses its own channel class `network/water/WaterNet`,
  so `Net.java` is untouched.
- **Sound budget is real money.** Every cue is Tier 1/2 first. Only the eight P-9 hero cues are
  generated, once each, in Task 14, by a script that skips any cue whose file exists.
- **Tests must be able to fail.** Every test guarding key behaviour has a "temporarily break X,
  run, confirm RED, restore" step. Do it and report it.
- Before touching a file and before the final review of each task run
  `git log --oneline 5727180..master`; if master moved, `git merge master`, resolve, re-test,
  ledger it (CONTROLLER_RULES "Master moves while you work").
- If a build fails with a dependency suddenly missing or a zero-length jar (shared Gradle cache),
  just re-run the command. Never change `build.gradle` to "fix" it.

### Standard commands (used by every task)

| Name | Command (from `C:\Users\alonl\avatar_wt\phase-2-water`) |
|---|---|
| UNIT | `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew test --console=plain` |
| UNIT-ONE | `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew test --tests <FQCN> --console=plain` |
| GAMETEST | `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew runGameTestServer --console=plain` |
| BUILD | `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew build --console=plain` |

GAMETEST prints `========= <n> GAME TESTS COMPLETE ======================` and then either
`All <n> required tests passed :)` or `<k> required tests failed :(` followed by each failing
test's name and message. `<n>` is the suite total at that moment (15 at the phase base, plus
whatever Plan A added, plus the tests each task below adds). A task's GameTest step is green
only when the "All ... passed" line appears **and** every test name the task added appears in
the log (grep the log for the method names in lower case: Forge names tests
`<classname>.<methodname>` in lower case).

## Drift amendments (lane-water-gear, 2026-11-30) — AUTHORITATIVE over the task text

Checked against `lane-water-gear` = origin/dev + Task 1 + the water skin (progress.md M1), every
consumed symbol grepped in `src/` and every vanilla/Forge member checked with `javap` against
`forge-1.20.1-47.4.23_mapped_official_1.20.1.jar`. Where this section and a task disagree, this
section wins. Ledger: `docs/superpowers/sdd/water-gear/progress.md`; binding rules:
`docs/superpowers/sdd/LANE_RULES.md`.

### Environment (replaces the Windows items of Global Constraints, Standard commands and every task step)

- Repo `/home/user/avatar-bending-arts`, branch `lane-water-gear` (never switch). Linux; no
  `heavy.py`, no memory lock, no `C:\...` paths. At most two Gradle builds at once per container
  (a headless client or `gear_photo.sh` counts as one).
- Commands, from the repo root: UNIT `./gradlew test`; UNIT-ONE `./gradlew test --tests <FQCN>`;
  GAMETEST `./gradlew runGameTestServer`; BUILD `./gradlew build`. The suite is now ~575 GameTests,
  not "15 at the phase base"; grep the log for `<class>.<method>` in lower case as before.
- Python is `python3` (3.13) with Pillow 13.0; ffmpeg is on PATH (`/usr/bin/ffmpeg`). Every
  `python ...` in the tasks means `python3 ...`; JSON check: `python3 -c "import json;json.load(open(...))"`.
  Scratch images (contact sheets) go to the session scratchpad, never `C:/Users/.../Temp`.
- Headless client (log checks in Tasks 3, 12, 13): `Xvfb :99 -screen 0 1280x720x24 &` then
  `DISPLAY=:99 LIBGL_ALWAYS_SOFTWARE=1 GALLIUM_DRIVER=llvmpipe ./gradlew runClient`. Visual
  evidence for gear: `build_scripts/water/gear_photo.sh <scene> <out>` (scenes in
  `build_scripts/water/scenes/`), JPEG q~80, width <= 1600 at
  `docs/superpowers/evidence/water-gear/<item>.jpg`, judgement in progress.md (lane practice, commit 6fe15db).
- Commits: `git add` exact paths; message ends with the two trailers
  `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>` and
  `Claude-Session: https://claude.ai/code/session_01RfGAovrohtKyiqfgr6M42A`. Every "Claude Opus 5"
  trailer and the `git -c user.email=...` fallback in the tasks are void. No model names in code/docs.
- Master tracking: the `git log 5727180..master` / `git merge master` rule is void. Per LANE_RULES:
  `git fetch origin && git merge origin/dev` at the start of each work block and before reporting
  `READY TO MERGE lane-water-gear <commit>` to the coordinator (send_message). Push after every milestone.
  `./gradlew test` and `runGameTestServer` green first (known flake `FireBreathingGameTests.theWallLightsALineOfFire...`: report, never hide).
- Merge safety (replaces the plan's list): `AvatarBending.java` untouched (WaterRegistries is
  already hooked); registry classes are registered ONCE (ruling P-32): only add entries to
  `WaterItems/WaterBlocks/WaterEntities/WaterBlockEntities/WaterSounds`, never a new
  `DeferredRegister` class or a second `WaterRegistries` line; `en_us.json` keys only inside the water
  block (D-6); `Net.java` append-only at the END of `register()` (D-12); `sounds.json` only through
  `generate_water_sounds_json.py`. Spec/contract paths: `.superpowers/sdd/phase-2/*` is now
  `docs/superpowers/sdd/phase-2/{architecture,progress}.md`.
- Sound (LANE_RULES "Sound"): ElevenLabs only, each cue once, key only via env
  (`ELEVENLABS_KEY_VIA_PROXY=1`), one cue first, manifest = test oracle. See D-15.

### Amendments

D-1 (Tasks 2-13, every GameTest) `WaterGameTestSupport` already exists (Plan 2D,
`gametest/water/WaterGameTestSupport.java`). Task 2 Step 1 is DROPPED (do not create or replace it).
Map the plan's calls:
| plan call | use instead |
|---|---|
| `WaterGameTestSupport.floor(h, block)` | same (`:125`) |
| `WaterGameTestSupport.WIDTH / DEPTH` | same (16 / 12) |
| `WaterGameTestSupport.player(h, "name", x, y, z, yaw, pitch)` | `caster(h, x, y, z, yaw, pitch)` (`:149`; random UUID, profile name `avatarbending-test`) |
| same, where the test reads the NAME (Task 10 `carvedBy`/`give` tests: `"wt-giver"`, `"wt-fallen"`) | `named(h, "name", x, y, z, yaw, pitch)` (addition below) |
| `WaterGameTestSupport.bender(p).state()` | `BenderData.of(p).resolve().orElseThrow().state()` |
| `bender(p).state().forceElement(Element.WATER)` (Tasks 6, 8) | `BenderState s = water(p, MasteryTier.NOVICE);` (`:166`; also `WaterTestPlayers.makeBender(p, Element.WATER, MasteryTier.NOVICE)`) |
| `@GameTest(template = "empty")` | `@GameTest(template = TEMPLATE, batch = BATCH_GEAR)` with `import static com.avatarbending.gametest.water.WaterGameTestSupport.*;` (as `WaterSkinGameTests`) |
Additions to `WaterGameTestSupport` (imports `com.mojang.authlib.GameProfile`,
`net.minecraft.network.Connection`, `net.minecraft.network.protocol.PacketFlow`,
`net.minecraft.server.network.ServerGamePacketListenerImpl`, `java.util.UUID`):
```java
    /** Plan 2B gear/culture tests: no time or weather change; <= 40 tests (AbilityGameTestSupport BATCHES note). */
    public static final String BATCH_GEAR = "water_gear";

    /** Like {@link #caster} but with a chosen profile name, for tests that read a player's name. */
    public static ServerPlayer named(GameTestHelper h, String name, int x, int y, int z, float yaw, float pitch) {
        var level = h.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), name));
        AbilityGameTestSupport.containProjectilesOf(h, player);
        new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), player);
        Vec3 abs = h.absoluteVec(new Vec3(x + 0.5, y, z + 0.5));
        player.moveTo(abs.x, abs.y, abs.z, yaw, pitch);
        return player;
    }
```

D-2 (all 2B GameTests) Batches (ruling R-D6 + `AbilityGameTestSupport` BATCHES note, `:66`): no
water test may run in the default batch, and the existing `water` batch already holds ~36 tests,
so every 2B test uses `batch = BATCH_GEAR` (~34 tests). 2B tests never move day time or weather
(the one night check in D-5 uses `WaterTestPlayers.pinned`, which restores), so
`WaterBatchHygiene` needs no new `@AfterBatch`. If `water_gear` passes 40 tests, add `water_gear_2`.

D-3 (Task 2 Step 4) `registry/WaterArmorMaterials.java` does NOT exist (Plan A never made it): it
is "Create", not "replace". Recommended (not required): take the equip sound as
`Supplier<SoundEvent>` like `FireArmorMaterials` so a future JUnit test can load the enum without
a vanilla bootstrap.

D-4 (Task 2 Step 6) The loop `ITEMS.register(id, ...)` hides the 20 ids from
`AbilityLangTest.noEntityOrItemKeyIsStale`, which finds registered names by regex
`\bregister\w*\s*\(\s*"name"` over `registry/*.java` (`AbilityLangTest.java:107`): all 20 armor
lang keys would fail as stale. Register one literal line per piece (the `FireItems.registerArmor`
pattern). Replace Step 6's block with:
```java
    // ---- Plan B Task 2: the five Water Tribe armor sets (water spec section 4) ----
    // One literal line per piece: AbilityLangTest scans registry/*.java for register*("name").
    private static final Map<String, RegistryObject<Item>> ARMOR = new LinkedHashMap<>();

    private static RegistryObject<Item> registerArmor(String id, WaterArmorMaterials m, ArmorItem.Type t) {
        if (!id.equals(m.setName() + "_" + t.getName())) throw new IllegalStateException("armor id " + id);
        RegistryObject<Item> item = ITEMS.register(id, () -> new WaterArmorItem(m, t, new Item.Properties()));
        ARMOR.put(id, item);
        return item;
    }

    static {
        registerArmor("water_tribe_parka_helmet", WaterArmorMaterials.WATER_TRIBE_PARKA, ArmorItem.Type.HELMET);
        registerArmor("water_tribe_parka_chestplate", WaterArmorMaterials.WATER_TRIBE_PARKA, ArmorItem.Type.CHESTPLATE);
        registerArmor("water_tribe_parka_leggings", WaterArmorMaterials.WATER_TRIBE_PARKA, ArmorItem.Type.LEGGINGS);
        registerArmor("water_tribe_parka_boots", WaterArmorMaterials.WATER_TRIBE_PARKA, ArmorItem.Type.BOOTS);
        // ... the same four lines for southern_warrior / SOUTHERN_WARRIOR, wolf_armor / WOLF_ARMOR,
        // northern_water_warrior / NORTHERN_WATER_WARRIOR, foggy_swamp / FOGGY_SWAMP (20 lines, literal ids)
    }

    public static final List<String> ARMOR_IDS = List.copyOf(ARMOR.keySet()); // keeps insertion order
    public static RegistryObject<Item> armor(String id) { /* as in the plan */ }
```
(`ARMOR` must be declared above the static block and `ARMOR_IDS` below it: textual init order.)

D-5 (Task 2) The plan never wires the Northern Water Warrior detector into Plan A's seam
`WaterChiSampler.setNorthernWarriorSetCheck(Predicate<ServerPlayer>)` (`WaterChiSampler.java:32`;
default `player -> false`). Add to the EXISTING `static {}` of `WaterItems` (`WaterItems.java:20`,
next to `WaterPlanHooks.setSkin`, ruling WG-1 pattern):
`WaterChiSampler.setNorthernWarriorSetCheck(WaterArmorSets::isNorthernWarriorFullSet);`
and add to `WaterArmorGameTests`:
```java
    @GameTest(template = TEMPLATE, batch = BATCH_GEAR)
    public static void northernWarriorFullSetFeedsTheNightChiBonus(GameTestHelper h) {
        floor(h, Blocks.STONE);
        ServerPlayer p = caster(h, 2, 1, 2, 0f, 0f);
        p.setItemSlot(EquipmentSlot.HEAD, piece("northern_water_warrior_helmet"));
        p.setItemSlot(EquipmentSlot.CHEST, piece("northern_water_warrior_chestplate"));
        p.setItemSlot(EquipmentSlot.LEGS, piece("northern_water_warrior_leggings"));
        p.setItemSlot(EquipmentSlot.FEET, piece("northern_water_warrior_boots"));
        boolean[] bonus = new boolean[1];
        WaterTestPlayers.pinned(h, ordinaryDayTime() + 17000L, false,   // 18000 = midnight, not a full moon
                () -> bonus[0] = WaterChiSampler.inputsFor(p).northernWarriorArmorAtNight());
        h.assertTrue(bonus[0], "the full Northern warrior set must feed WaterChiConditions' night bonus");
        h.succeed();
    }
```
RED: comment out the install line -> this test fails. Commit list gains `WaterItems.java` (already there).

D-6 (Tasks 2, 4-12 lang steps) "append before the closing brace" violates LANE_RULES (keys in the
element's own contiguous block). Add every key with
`python3 build_scripts/water/lang_put.py 'key=value' ...` (inserts right after the water anchor
`itemGroup.avatarbending.water_tribes`, never reorders other keys).

D-7 (Tasks 8, 10 lang) Keys that `AbilityLangTest.noEntityOrItemKeyIsStale` rejects (an
`item.avatarbending.<x>.<y>` key whose base `<x>` is not a registered name and whose suffix is not
.lore/.desc/.description/.tooltip, `AbilityLangTest.java:53`):
`item.avatarbending.betrothal.carver|heirloom|given` -> rename to
`tooltip.avatarbending.betrothal.carver|heirloom|given` (keys and the three
`Component.translatable` calls in `BetrothalItem.appendHoverText`).
`item.avatarbending.water_skin.charges` -> dropped (exists as `item.avatarbending.water_skin.tooltip`,
ruling WG-4; see D-11). `item.avatarbending.spirit_oasis_vial.tooltip` is fine.

D-8 (Task 4 Step 7; Tasks 6-8, 12 add methods) `client/water/WaterClientSetup.java` exists with
`clientSetup(FMLClientSetupEvent)` (`:19`) registering the skin's `avatarbending:fill` property.
Do not add a second `onClientSetup`: put the wolf-shield `ItemProperties.register(...
new ResourceLocation("blocking") ...)` call inside the existing `event.enqueueWork(() -> { ... })`.
`registerRenderers` (Tasks 6/7/8) and `addLayers` (Task 12) are new methods on this class, as planned.

D-9 (Task 5 tests) `jawBladeSensesAMovingIntruder` / `...SneakingIntruder` count every Mob within
16 blocks, which reaches neighbouring test plots of the same batch (rows ~17 blocks apart, columns
closer), where `WolfShieldGameTests`, `WaterWeaponGameTests` and `WaterDeviceGameTests` spawn zombies:
flaky. Split the query: `public static int senseWithin(ServerPlayer holder, AABB area)` (the plan's
`intruders` filter applied to `area`), production `sense(holder)` =
`senseWithin(holder, holder.getBoundingBox().inflate(SENSE_RADIUS))`; the tests call
`senseWithin(player, testBox(h))` where `testBox` is the AABB `WaterGameTestSupport.inTest` builds
(add `public static AABB testBox(GameTestHelper h)` to the support class and use it in `inTest`).

D-10 (Tasks 2-13) Plan A names: `WaterProfiles.get(ServerPlayer)` / `save(ServerPlayer, WaterProfile)`,
`WaterProfile.get/setIceDodgingMark`, `get/setBetrothedTo(UUID)`, `is/setWaterSkinGranted` exist
exactly as the plan spells them (`WaterProfile.java:55-68`, `WaterProfiles.java:25,30`): no
rename. Note `setIceDodgingMark` already stores "" for anything but ""/brave/wise/trusted
(`WaterProfile.MARKS`); `IceDodgingScoring.sanitizeMarkId` must keep the same set.
`BenderData.of(Player)` returns `LazyOptional<BenderData>` (`.map(...).orElse(...)` and
`.ifPresent` as written compile); `BenderState.getElement()`, `forceElement`, `chi()`,
`ChiPool.spend/refund/get`, `Element.isBender()`, `BenderCapability.sync(ServerPlayer)` exist.
Task 1 names used by Tasks 4-12 (`WaterSoundCatalog.*` item/culture constants,
`WaterSoundPlayer.play(Entity,String)` and `play(Level,x,y,z,cue,vol,pitch)`,
`WaterSounds.get(String)` -> `SoundEvent`) all exist.

D-11 (Task 8) The water skin is DONE (M1). Drop: Step 7 (`WaterSkinItem` exists with the
`WaterPlanHooks` HOOK, cauldron fill and tooltip/lore; do not replace it), the `WATER_SKIN` line in
Step 10 (a second `ITEMS.register("water_skin")` crashes startup with a duplicate registration),
the `water_skin` / `water_skin.charges` lang keys, the GameTests
`waterSkinFillsFromAWaterSource` and `waterSkinConsumesAndRefusesOverdraw` (covered by
`gametest/water/WaterSkinGameTests`), RED steps 1-2, and `WaterSkinItem.java` from the commit list.
`WaterProvisionGameTests` keeps `seaweedNoodlesWarmAndRestoreChi` and `swampSkiffLaunchesOntoWater`.
`WaterSkinItem.full()`, `charges`, `MAX_CHARGES` (consumed by Task 11) exist unchanged.

D-12 (Task 12) LANE_RULES makes `network/Net.java` the one channel ("append `registerMessage` lines
at the END only"; air did the same, `Net.java:86`). Drop `WaterNet.java` and its
`FMLCommonSetupEvent` subscriber. Append at the END of `Net.register()`:
```java
        // Plan 2B (water gear) - appended block, keep contiguous for merges. Pinned PLAY_TO_CLIENT:
        // the handler reaches client-only classes (IceDodgingMarkClient).
        CHANNEL.registerMessage(id++, com.avatarbending.network.water.SIceDodgingMarkPacket.class,
                com.avatarbending.network.water.SIceDodgingMarkPacket::encode,
                com.avatarbending.network.water.SIceDodgingMarkPacket::decode,
                com.avatarbending.network.water.SIceDodgingMarkPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
```
In `IceDodgingMarks`: `Net.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), packetFor(player))`
and `Net.sendToClient(viewer, packetFor(target))`. Commit list: `network/Net.java` instead of
`network/water/WaterNet.java`; the Step 9 log check looks for `avatarbending:main`, not `avatarbending:water`.

D-13 (Task 13 Step 3 and Task 3 icons) `build_scripts/water/generate_water_item_textures.py` now
exists as a module driver (commit 81b29e2): it imports every `build_scripts/water/icons/*.py`, each
exposing `ICONS = {texture_name: () -> 16x16 RGBA Image}` and optional `check(images)`, drawn with
`pixelart.Icon` (shaded, 1 px outline); `icons/travel.py` already draws `water_skin` /
`water_skin_full`. Do NOT overwrite the driver with the plan's script: verified in a scratch copy,
the plan's script writes `models/item/water_skin.json` as a plain generated model (destroying the
`avatarbending:fill` override to `water_skin_full`) and `textures/item/water_skin.png`. Instead:
(a) port the plan's icon functions into modules, one per task (`icons/weapons.py` T4-5 incl.
`wolf_shield_model`, `icons/thrown.py` T6, `icons/devices.py` T7, add foods + `swamp_skiff` to
`icons/travel.py` T8, `icons/culture.py` T9-10), restyled with `pixelart.Icon`, keeping each canon
detail as a `check()` assert; (b) block textures, item/block models and blockstates go in a new
`build_scripts/water/generate_water_models.py` (the plan's `block_tex`/`block_models`/`FLAT_ITEMS`
model writing), which must never write `water_skin*.json` or `wolf_shield*.json`; (c) the contact
sheet is `python3 build_scripts/water/preview_icons.py <scratch>/sheet.jpg <names...>`, committed as
evidence under `docs/superpowers/evidence/water-gear/`. Task 3's armor script may keep its 20 icons
(names never collide) or move them to `icons/armor.py`; its 64x32 sheets and 20 models stay in
`generate_water_armor_textures.py`. Expected-output strings in Tasks 3/13 change accordingly.

D-14 (Task 13 Step 5) `WaterCreativeTab` already has exactly the planned `displayItems` lambda and
`.icon(() -> WaterSkinItem.full())` (`WaterCreativeTab.java:25-26`): skip the step and drop the file
from the commit list. `WaterAssetGameTests` may call `WaterSoundGameTests.readResource` (package-private
static, `WaterSoundGameTests.java:68`; same package).

D-15 (Task 14, replaced) LANE_RULES "Sound / Ownership" (`LANE_RULES.md:52`, newer than ruling P-9)
gives every ABILITY cue, the eight hero cues included, to the ability lane (lane-water). 2B does
not generate `water.release ... water.full_moon`, does not write `generate_water_sounds.py` (its
`KEY_FILE = C:\...` design is void anyway) and does not add `heroCuesPlayTheirGeneratedFiles`.
2B's Task 14 is: generate its own 21 item/culture cues (`WaterSoundCatalog.ITEM_AND_CULTURE`) once
each with `build_scripts/water/generate_water_gear_sounds.py` (lane script, follows
`generate_fire_sounds.py`): `ELEVENLABS_KEY_VIA_PROXY=1 python3 build_scripts/water/generate_water_gear_sounds.py <one cue>`
first, then the rest; never re-request a cue whose OGG exists; files at `sounds/water/item/<x>.ogg`
and `sounds/water/ice_dodging/<x>.ogg` (layout rule of `generate_water_sounds_json.py:237`);
re-run `python3 build_scripts/water/generate_water_sounds_json.py`; manifest
`build_scripts/water/water_gear_sounds_manifest.json` is the oracle of a new JUnit
`WaterGearSoundAssetsTest` (every manifest cue has a non-empty mono OGG and a sounds.json entry
pointing at it). Tell the coordinator the hero cues are lane-water's.

D-16 (Tasks 8, 10, 11) Add `SkiffRules`, `BetrothalRules`, `IceDodgingScoring` to
`WaterPurityTest.PURE` (`WaterPurityTest.java:27`): it checks an explicit list, so new pure
classes are otherwise unguarded. (core/water already holds Minecraft-aware classes, so "Purity:
classes under core/ import nothing from net.minecraft" in Global Constraints means "the listed pure ones".)

D-17 (Tasks 3, 12, 13 Python) All three plan scripts were run unmodified under python3 3.13 +
Pillow 13.0 with `-W error::DeprecationWarning` in a scratch tree: they work (`wrote 10 armor
sheets, 20 icons and 20 item models`, `armor canon checks passed (5 sets)`, `wrote 3 ice-dodging
mark textures`, `wrote 18 item icons, ...`). They use no removed API (`textsize`, `ANTIALIAS`,
`getdata`): `Image.NEAREST`, `putpixel/getpixel`, `ImageDraw.Draw` primitives are fine. Do not
introduce `Image.getdata()` (deprecated in 13, removed in 14: use `get_flattened_data()`).

D-18 (vanilla/Forge API, all tasks; no change needed) Verified present with the plan's signatures
in 47.4.23 official mappings: `ForgeHooks.onShieldBlock(LivingEntity,DamageSource,float)`,
`ForgeHooks.onLivingDeath`, `ShieldBlockEvent.getDamageSource()`, `IForgeItem.canWalkOnPowderedSnow`,
`PowderSnowBlock.canEntityWalkOnPowderSnow`, `ForgeMod.SWIM_SPEED`, `ArmorItem.Type.getName/getSlot`,
`Item.BASE_ATTACK_DAMAGE_UUID/BASE_ATTACK_SPEED_UUID` (protected), `Item.getPlayerPOVHitResult`,
`ItemStack.copyWithCount`, `LivingEntity.broadcastBreakEvent(InteractionHand)`, `removeAllEffects`,
`ThrowableItemProjectile(EntityType,LivingEntity,Level)`, `ThrowableProjectile.getGravity()`,
`DamageSources.thrown/mobAttack/playerAttack/generic/fellOutOfWorld`, `Boat.getDropItem/getPaddleSound/setVariant`,
`Entity.onGround()` (method), `Level.explode(Entity,x,y,z,float,ExplosionInteraction)`,
`FoodProperties.Builder.saturationMod/fast`, `DimensionDataStorage.computeIfAbsent(load,create,name)`,
`BlockBehaviour.Properties.noLootTable/mapColor/lightLevel`, `GameTestHelper.spawn/spawnWithNoFreeWill/
getEntities(type,pos,radius)/assertBlockPresent(Block,x,y,z)/runAtTickTime/succeedWhen/assertFalse`,
`ThrownItemRenderer(ctx,float,boolean)`, `BoatRenderer(ctx,boolean)`, `EntityRenderersEvent.AddLayers.getSkins/getSkin`,
`HumanoidModel.hat`, `LivingEntityRenderer.getOverlayCoords`, `FriendlyByteBuf.readUtf(int)/writeUtf(String,int)`,
`PlayerEvent.StartTracking.getTarget()`, `ClientPlayerNetworkEvent.LoggingOut`, `ItemTags.SMALL_FLOWERS`.

D-19 (Tasks 2, 8, 12, 13 commit lists) Adjust `git add`: Task 2 adds the MODIFIED
`WaterGameTestSupport.java` (D-1); Task 8 drops `WaterSkinItem.java`; Task 12 swaps
`network/water/WaterNet.java` for `network/Net.java`; Task 13 drops `WaterCreativeTab.java` and adds
`build_scripts/water/icons/*.py`, `generate_water_models.py` and the evidence JPEG; `git add`
directory paths (`textures/item`, `models/item`) must be checked with `git status --short` first.

D-20 (all) No 2B id collides with anything on dev or the other water lanes (checked
`origin/dev`, `origin/lane-water`, `origin/lane-water-world`): keep every id exactly as planned;
lane-water-world (Plan 2C amendments AM-11/12) consumes `spirit_oasis_spring`,
`ice_dodging_start|finish`, the armor ids and `betrothal_necklace` by name.

D-21 (coordinator ruling 2026-11-30 18:39, supersedes D-15's catalog parts). All tasks: lane-water's
catalog (WaterSoundCatalog/WaterSounds/WaterSoundPlayer on origin/lane-water) is the ONLY water
catalog; lane-water-gear drops its Task 1 classes when it merges origin/lane-water. Gear code NEVER
imports WaterSoundCatalog/WaterSoundPlayer: it plays item/culture cues through
`item/water/GearSounds.play(entity, GearSounds.X)` / `play(level,x,y,z,cue,vol,pitch)` (resolve by
id). Plan text such as `WaterSoundPlayer.play(player, WaterSoundCatalog.BOOMERANG_THROW)` becomes
`GearSounds.play(player, GearSounds.BOOMERANG_THROW)`. Ability cues (water.<root>.<phase>, hero,
palette) are not 2B's to play. Task 14 is not executed by this lane.

Ruling: WG-D drift amendments above supersede the task text - cost if wrong: an implementer follows stale task code and hits a compile error

### Plan A names this plan consumes (read before Task 1)

Plan A runs first and creates, per the architecture contract: `registry/WaterRegistries`
(registers every Water* `DeferredRegister`), `registry/WaterItems` (`ITEMS`),
`registry/WaterBlocks` (`BLOCKS`), `registry/WaterEntities` (`ENTITIES`),
`registry/WaterSounds` (`SOUNDS`), `registry/WaterArmorMaterials`, `registry/WaterCreativeTab`
(`TABS`), `core/water/WaterProfile` + `core/water/WaterProfiles`. Before Task 1 run:

```bash
grep -n "public" src/main/java/com/avatarbending/registry/Water*.java src/main/java/com/avatarbending/core/water/WaterProfile.java src/main/java/com/avatarbending/core/water/WaterProfiles.java
```

This plan uses these exact WaterProfile accessor names (the conventional bean names for the
contract's fields): `String getIceDodgingMark()` / `void setIceDodgingMark(String)`,
`UUID getBetrothedTo()` / `void setBetrothedTo(UUID)`, `boolean isWaterSkinGranted()` /
`void setWaterSkinGranted(boolean)`, and `WaterProfiles.get(ServerPlayer)` /
`WaterProfiles.save(ServerPlayer, WaterProfile)`. If Plan A spelled an accessor differently,
use Plan A's spelling everywhere this plan uses it (a mechanical rename, no behaviour change)
and ledger it. `WaterProfiles.get` returns a profile read from NBT; mutations are persisted
only by `WaterProfiles.save`, so this plan always does get → mutate → save.

---

## File Structure

| File | Responsibility | Task |
|---|---|---|
| `core/water/WaterSoundCatalog.java` | pure: every water cue id (8 hero, 12 palette, 64 family, 21 item/culture), layers, hero file names | 1 |
| `registry/WaterSounds.java` (replace Plan A's empty body, keep `SOUNDS`) | registers every catalog cue as a `SoundEvent`; `get(cue)` | 1 |
| `sound/water/WaterSoundPlayer.java` | server-side play of a cue plus its layers | 1 |
| `build_scripts/water/generate_water_sounds_json.py` | merge-safe writer of all `water.*` sounds.json entries + subtitles | 1, 14 |
| `assets/avatarbending/sounds.json` | created/merged by the script | 1, 14 |
| `registry/WaterArmorMaterials.java` (replace) | the five `ArmorMaterial`s | 2 |
| `item/water/WaterArmorItem.java` | mukluks walk on powder snow; speed/swim bonuses | 2 |
| `item/water/WaterArmorSets.java` | full-set detection (Northern warrior night bonus hook) | 2 |
| `data/minecraft/tags/items/freeze_immune_wearables.json` | parka + Northern warrior are freeze-immune | 2 |
| `gametest/water/WaterGameTestSupport.java` | shared floor + networked-player helpers | 2 |
| `build_scripts/water/generate_water_armor_textures.py` | 5 armor sheets x 2 layers, 20 icons, 20 models, `--check` canon asserts | 3 |
| `item/water/WaterToolTiers.java` | BONE and WHALE_TOOTH tiers | 4 |
| `item/water/WaterMeleeItem.java`, `BoneSpearItem.java` | bone-headed spear | 4 |
| `item/water/WolfShieldItem.java`, `WolfShieldEvents.java` | notched shield; spear thrust through the notch while blocking | 4 |
| `client/water/WaterClientSetup.java` | renderers, item properties, player layer | 4, 6, 7, 8, 12 |
| `assets/.../models/item/wolf_shield*.json` | hexagonal element model with side notches | 4 |
| `item/water/BattleClubItem.java`, `JawBladeItem.java` | notch disarm; vibration sense | 5 |
| `entity/water/BoomerangEntity.java`, `item/water/BoomerangItem.java` | returning boomerang | 6 |
| `entity/water/FlowerStarEntity.java`, `item/water/FlowerStarItem.java` | frozen blossom stars, shatter on hard blocks | 6 |
| `entity/water/TangleMineEntity.java`, `item/water/TangleMineItem.java` | floating contact mine | 7 |
| `block/water/PortableWaterPumpBlock.java` | fire suppression in a radius | 7 |
| `item/water/WaterSkinItem.java` | 8-charge water supply (contract API) | 8 |
| `item/water/WaterFoodItem.java`, `WaterFoodEffects.java` | Water Tribe foods: warmth + chi | 8 |
| `core/water/SkiffRules.java`, `entity/water/SwampSkiffEntity.java`, `item/water/SwampSkiffItem.java` | bender-propelled skiff | 8 |
| `block/water/SpiritOasisSpringBlock.java`, `culture/water/SpiritOasisSpringData.java` | one vial per world | 9 |
| `item/water/SpiritOasisVialItem.java`, `SpiritVialEvents.java` | revive on death, once | 9 |
| `core/water/BetrothalRules.java`, `culture/water/Betrothal.java`, `BetrothalData.java`, `BetrothalEvents.java`, `item/water/BetrothalItem.java` | pendants, link, shared chi, death marker | 10 |
| `core/water/IceDodgingScoring.java` | pure: par time, virtue scores, mark choice | 11 |
| `block/water/IceDodgingMarkerBlock.java`, `culture/water/IceDodgingRuns.java`, `IceDodgingMarks.java`, `IceDodgingEvents.java` | the run, the mark, its stat rider, the first water skin | 11 |
| `network/water/WaterNet.java`, `SIceDodgingMarkPacket.java`, `client/water/IceDodgingMarkClient.java`, `IceDodgingMarkLayer.java` | the painted forehead mark | 12 |
| `build_scripts/water/generate_ice_dodging_mark_textures.py` | 3 mark textures | 12 |
| `build_scripts/water/generate_water_item_textures.py` | every non-armor icon, block textures/models/blockstates | 13 |
| `data/avatarbending/recipes/*.json` | recipes for the everyday kit | 13 |
| `build_scripts/water/generate_water_sounds.py` | the 8 Tier-3 hero cues, generated once | 14 |

All Java paths are under `src/main/java/com/avatarbending/`; unit tests under
`src/test/java/com/avatarbending/core/water/`; GameTests under
`src/main/java/com/avatarbending/gametest/water/` (excluded from the shipped jar by the
existing `gameTestOnlyPatterns` entry `com/avatarbending/gametest/**`); assets under
`src/main/resources/assets/avatarbending/`.

### GameTest registration (how the existing suites do it — follow exactly)

Each suite class is annotated `@GameTestHolder(AvatarBending.MODID)` and
`@PrefixGameTestTemplate(false)`; each test is a `public static void` method taking a
`GameTestHelper`, annotated `@GameTest(template = "empty")`. `"empty"` resolves to
`avatarbending:empty`, the block-free 16x6x12 template at
`src/main/resources/data/avatarbending/structures/empty.nbt` (plural `structures`, 1.20.1).
Forge discovers `@GameTestHolder` classes itself; nothing is registered by hand. The run
config already sets `forge.enabledGameTestNamespaces=avatarbending`. Every test builds its own
stone floor and keeps its footprint inside x 0..15, y 0..5, z 0..11.

Test players are real `ServerPlayer`s built directly (never
`GameTestHelper.makeMockServerPlayerInLevel`, which crashes headless — see
`FireFistsGameTests`), with a channel-less `Connection` wired on (the
`ScrollAndEquipGameTests` technique) so `displayClientMessage`, item cooldown packets and
`BenderCapability.sync` queue harmlessly instead of NPE-ing. They are never added to the
level, so they do not tick: every test drives the production method a tick handler would call.

---

### Task 1: Water sound catalog, Tier 1/2 composites for all 16 families, and `WaterSounds`

Water spec section 7: every ability needs windup, release, impact and loop cues; water cues
**swell**, ice is a separate crystalline palette. Master spec 10.1: Tier 1 (retuned vanilla)
and Tier 2 (layered composites) first. Two verified facts shape this task:

- In `sounds.json`, several entries under one event are **weighted alternatives** (one is
  picked per play), not simultaneous layers. `"type": "event"` entries multiply their own
  `volume`/`pitch` into the referenced event's (verified: `SoundManager$Preparations$1`
  builds `MultipliedFloats` from both). So sounds.json gives retuning and variation; true
  simultaneous layering is done in code by `WaterSoundPlayer`, driven by
  `WaterSoundCatalog.LAYERS`.
- A nested `"type": "event"` reference resolves through the client sound registry, i.e. any
  key of any `sounds.json`; vanilla event ids coincide with `SoundEvents` registry names, so
  the GameTest checks every `minecraft:` reference against `ForgeRegistries.SOUND_EVENTS`.

Cue ids are `avatarbending:water.<name>`. Family cues are `water.<root>.<phase>` for the 16
roots of the architecture contract and phases `windup`, `release`, `impact`, `loop`. The
eight hero ids are exactly the contract's `water.release`, `water.ice_freeze`, `water.whip`,
`water.ice_breath`, `water.spout_loop`, `water.healing`, `water.bloodbending`,
`water.full_moon`; family cues that carry a hero sound reference it (`water.water_whip.release`
→ `avatarbending:water.whip`), so Task 14's swap is one data change. Plan A's `LunarEvents`
already looks up `avatarbending:water.full_moon` by `ResourceLocation`; after this task it
resolves.

**Files:**
- Create: `src/main/java/com/avatarbending/core/water/WaterSoundCatalog.java`
- Modify (replace body, keep `SOUNDS`): `src/main/java/com/avatarbending/registry/WaterSounds.java`
- Create: `src/main/java/com/avatarbending/sound/water/WaterSoundPlayer.java`
- Create: `build_scripts/water/generate_water_sounds_json.py`
- Create/merge (generated): `src/main/resources/assets/avatarbending/sounds.json`
- Modify (generated, append): `src/main/resources/assets/avatarbending/lang/en_us.json`
- Test: `src/test/java/com/avatarbending/core/water/WaterSoundCatalogTest.java`
- Test: `src/main/java/com/avatarbending/gametest/water/WaterSoundGameTests.java`

**Interfaces:**
- Consumes: Plan A `WaterSounds.SOUNDS` (`DeferredRegister<SoundEvent>`), registered by
  `WaterRegistries.register(modBus)`.
- Produces:
  - `WaterSoundCatalog` (pure): `List<String> FAMILIES` (16 roots), `List<String> PHASES`,
    `List<String> HERO`, `List<String> PALETTE`, `List<String> ITEM_AND_CULTURE`,
    `Map<String,List<String>> LAYERS`; `static String familyCue(String root, String phase)`;
    `static List<String> familyCues()`; `static List<String> all()`;
    `static List<String> layersOf(String cue)`; `static String heroFileName(String heroCue)`;
    string constants for every hero, palette and item cue (e.g. `RELEASE`,
    `ICE_FREEZE`, `WATER_SKIN_FILL`, `ICE_DODGING_MARK`).
  - `WaterSounds.get(String cue)` → `SoundEvent` (throws `IllegalArgumentException` for an
    unknown cue); `WaterSounds.id(String cue)` → `ResourceLocation`; fields
    `RELEASE, ICE_FREEZE, WHIP, ICE_BREATH, SPOUT_LOOP, HEALING, BLOODBENDING, FULL_MOON`
    (`RegistryObject<SoundEvent>`).
  - `WaterSoundPlayer.play(Level, double x, double y, double z, String cue, float volume, float pitch)`
    and `WaterSoundPlayer.play(Entity at, String cue)` — server only, no-op on the client.
    **Plan D plays every ability cue through this**, e.g.
    `WaterSoundPlayer.play(level, x, y, z, WaterSoundCatalog.familyCue("water_whip", "release"), 1f, 1f)`
    and `WaterSoundCatalog.ICE_FREEZE` on every R-press freeze.

- [ ] **Step 1: Write the failing unit test**

`src/test/java/com/avatarbending/core/water/WaterSoundCatalogTest.java`:

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WaterSoundCatalogTest {
    // Gradle runs unit tests with the project directory as the working directory.
    private static final Path SOUNDS = Path.of("src/main/resources/assets/avatarbending/sounds.json");
    private static final Path LANG = Path.of("src/main/resources/assets/avatarbending/lang/en_us.json");

    @Test
    void familiesAreExactlyTheSixteenRootsOfTheArchitectureContract() {
        assertEquals(List.of("stream_the_water", "water_bullet", "water_whip", "water_shield",
                "ice_claws", "water_cloak", "ice_spear", "ice_prison", "ice_sled", "ice_breath",
                "water_spout", "water_rings", "phase_change", "healing", "plantbending",
                "bloodbending"), WaterSoundCatalog.FAMILIES);
    }

    @Test
    void everyFamilyHasWindupReleaseImpactAndLoop() {
        assertEquals(List.of("windup", "release", "impact", "loop"), WaterSoundCatalog.PHASES);
        assertEquals(64, WaterSoundCatalog.familyCues().size());
        for (String root : WaterSoundCatalog.FAMILIES) {
            for (String phase : WaterSoundCatalog.PHASES) {
                assertTrue(WaterSoundCatalog.all().contains("water." + root + "." + phase),
                        "missing " + root + " " + phase);
            }
        }
    }

    @Test
    void heroCuesAreExactlyTheEightOfRulingP9() {
        assertEquals(List.of("water.release", "water.ice_freeze", "water.whip", "water.ice_breath",
                "water.spout_loop", "water.healing", "water.bloodbending", "water.full_moon"),
                WaterSoundCatalog.HERO);
    }

    @Test
    void catalogHasNoDuplicatesAndTheExpectedSize() {
        List<String> all = WaterSoundCatalog.all();
        assertEquals(all.size(), new HashSet<>(all).size(), "duplicate cue id");
        assertEquals(8 + 12 + 64 + 21, all.size());
    }

    @Test
    void layersOnlyReferenceCatalogCues() {
        WaterSoundCatalog.LAYERS.forEach((cue, layers) -> {
            assertTrue(WaterSoundCatalog.all().contains(cue), "layered cue not in catalog: " + cue);
            layers.forEach(l -> assertTrue(WaterSoundCatalog.all().contains(l), "unknown layer " + l));
        });
        assertEquals(List.of(), WaterSoundCatalog.layersOf("water.item.skiff_paddle"));
    }

    @Test
    void familyCueRejectsUnknownRootsAndPhases() {
        assertEquals("water.water_whip.release", WaterSoundCatalog.familyCue("water_whip", "release"));
        assertThrows(IllegalArgumentException.class, () -> WaterSoundCatalog.familyCue("fire_whip", "release"));
        assertThrows(IllegalArgumentException.class, () -> WaterSoundCatalog.familyCue("water_whip", "charge"));
    }

    @Test
    void heroFileNamesStripTheElementPrefix() {
        assertEquals("spout_loop", WaterSoundCatalog.heroFileName("water.spout_loop"));
        assertThrows(IllegalArgumentException.class, () -> WaterSoundCatalog.heroFileName("water.draw"));
    }

    @Test
    void soundsJsonDeclaresEveryCueWithItsSubtitle() throws IOException {
        String json = Files.readString(SOUNDS, StandardCharsets.UTF_8);
        for (String cue : WaterSoundCatalog.all()) {
            assertTrue(json.contains("\"" + cue + "\": {"), "sounds.json has no entry for " + cue);
            assertTrue(json.contains("\"subtitle\": \"subtitles.avatarbending." + cue + "\""),
                    "sounds.json entry " + cue + " has no subtitle");
        }
    }

    @Test
    void langDeclaresEverySubtitle() throws IOException {
        String lang = Files.readString(LANG, StandardCharsets.UTF_8);
        for (String cue : WaterSoundCatalog.all()) {
            assertTrue(lang.contains("\"subtitles.avatarbending." + cue + "\":"),
                    "en_us.json has no subtitle for " + cue);
        }
    }
}
```

- [ ] **Step 2: Run it to verify it fails**

Run: UNIT-ONE with `com.avatarbending.core.water.WaterSoundCatalogTest`
Expected: FAIL — compilation error `cannot find symbol: class WaterSoundCatalog`.

- [ ] **Step 3: Implement `WaterSoundCatalog`**

`src/main/java/com/avatarbending/core/water/WaterSoundCatalog.java`:

```java
package com.avatarbending.core.water;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Every Water sound cue id (water spec section 7, master spec 10.1). Pure: no Minecraft types,
 * so the catalog itself is unit tested. Ids are paths under the {@code avatarbending}
 * namespace ({@code avatarbending:water.release}).
 *
 * <p>Water cues swell rather than strike (the gathering draw, the sloshing held mass, the low
 * pressurized surge, the wet slap, the rolling stream loop); ice is the separate signature
 * palette (the crystalline freeze that stops then groans, the dry shatter, the travelling
 * tick of creeping ice, the sled's scraping hiss).
 */
public final class WaterSoundCatalog {
    private WaterSoundCatalog() {}

    /** The 16 ability family roots of the Phase 2 architecture contract, in contract order. */
    public static final List<String> FAMILIES = List.of(
            "stream_the_water", "water_bullet", "water_whip", "water_shield", "ice_claws",
            "water_cloak", "ice_spear", "ice_prison", "ice_sled", "ice_breath",
            "water_spout", "water_rings", "phase_change", "healing", "plantbending",
            "bloodbending");

    public static final List<String> PHASES = List.of("windup", "release", "impact", "loop");

    // --- Tier-3 hero cues (ruling P-9): Tier 2 until Task 14 generates them ---------------
    /** The element's signature release: a low pressurized surge. */
    public static final String RELEASE = "water.release";
    /** Every R-press freeze: a rising crystalline crackle that stops, then a low groan. */
    public static final String ICE_FREEZE = "water.ice_freeze";
    /** Water Whip: a rising draw into a sharp liquid crack. */
    public static final String WHIP = "water.whip";
    /** Ice Breath: inhale, held silence, soft hissing exhale, frost crackle. */
    public static final String ICE_BREATH = "water.ice_breath";
    /** Water Spout: deep rotating rumble with a hollow core, seamless loop. */
    public static final String SPOUT_LOOP = "water.spout_loop";
    /** Healing: the one non-percussive cue, a watery shimmer (silvery-blue glow). */
    public static final String HEALING = "water.healing";
    /** Bloodbending: a low wet pulse at heartbeat tempo. */
    public static final String BLOODBENDING = "water.bloodbending";
    /** The full moon rising (played by Plan A's LunarEvents). */
    public static final String FULL_MOON = "water.full_moon";

    public static final List<String> HERO = List.of(RELEASE, ICE_FREEZE, WHIP, ICE_BREATH,
            SPOUT_LOOP, HEALING, BLOODBENDING, FULL_MOON);

    // --- shared palette ---------------------------------------------------------------------
    public static final String DRAW = "water.draw";
    public static final String HOLD_SLOSH = "water.hold_slosh";
    public static final String IMPACT_SLAP = "water.impact_slap";
    public static final String STREAM_LOOP = "water.stream_loop";
    public static final String ICE_SHATTER = "water.ice_shatter";
    public static final String ICE_GROAN = "water.ice_groan";
    public static final String ICE_CREEP = "water.ice_creep";
    public static final String ICE_SCRAPE_LOOP = "water.ice_scrape_loop";
    public static final String STEAM_HISS = "water.steam_hiss";
    public static final String PLANT_RUSTLE = "water.plant_rustle";
    public static final String PLANT_WITHER = "water.plant_wither";
    public static final String FROST_SPREAD = "water.frost_spread";

    public static final List<String> PALETTE = List.of(DRAW, HOLD_SLOSH, IMPACT_SLAP, STREAM_LOOP,
            ICE_SHATTER, ICE_GROAN, ICE_CREEP, ICE_SCRAPE_LOOP, STEAM_HISS, PLANT_RUSTLE,
            PLANT_WITHER, FROST_SPREAD);

    // --- item and culture cues (water spec 5 and 6) -----------------------------------------
    public static final String WATER_SKIN_FILL = "water.item.water_skin_fill";
    public static final String SPRING_DRAW = "water.item.spring_draw";
    public static final String VIAL_REVIVE = "water.item.vial_revive";
    public static final String BATTLE_CLUB_DISARM = "water.item.battle_club_disarm";
    public static final String JAW_BLADE_SENSE = "water.item.jaw_blade_sense";
    public static final String BOOMERANG_THROW = "water.item.boomerang_throw";
    public static final String BOOMERANG_CATCH = "water.item.boomerang_catch";
    public static final String FLOWER_STAR_THROW = "water.item.flower_star_throw";
    public static final String FLOWER_STAR_SHATTER = "water.item.flower_star_shatter";
    public static final String TANGLE_MINE_ARM = "water.item.tangle_mine_arm";
    public static final String TANGLE_MINE_BURST = "water.item.tangle_mine_burst";
    public static final String PUMP_SPRAY = "water.item.pump_spray";
    public static final String WOLF_SHIELD_THRUST = "water.item.wolf_shield_thrust";
    public static final String BETROTHAL_CARVE = "water.item.betrothal_carve";
    public static final String BETROTHAL_BOND = "water.item.betrothal_bond";
    public static final String BETROTHAL_PARTNER_FELL = "water.item.betrothal_partner_fell";
    public static final String SKIFF_PADDLE = "water.item.skiff_paddle";
    public static final String ICE_DODGING_START = "water.ice_dodging.start";
    public static final String ICE_DODGING_COLLISION = "water.ice_dodging.collision";
    public static final String ICE_DODGING_FINISH = "water.ice_dodging.finish";
    public static final String ICE_DODGING_MARK = "water.ice_dodging.mark";

    public static final List<String> ITEM_AND_CULTURE = List.of(WATER_SKIN_FILL, SPRING_DRAW,
            VIAL_REVIVE, BATTLE_CLUB_DISARM, JAW_BLADE_SENSE, BOOMERANG_THROW, BOOMERANG_CATCH,
            FLOWER_STAR_THROW, FLOWER_STAR_SHATTER, TANGLE_MINE_ARM, TANGLE_MINE_BURST,
            PUMP_SPRAY, WOLF_SHIELD_THRUST, BETROTHAL_CARVE, BETROTHAL_BOND,
            BETROTHAL_PARTNER_FELL, SKIFF_PADDLE, ICE_DODGING_START, ICE_DODGING_COLLISION,
            ICE_DODGING_FINISH, ICE_DODGING_MARK);

    /**
     * Tier-2 layering: cues that {@code WaterSoundPlayer} fires together with their primary
     * cue in the same tick (sounds.json alternatives are picked one at a time, never layered).
     */
    public static final Map<String, List<String>> LAYERS = Map.of(
            // Ice Prison seals: the freeze, then the structural groan of a whole dome of ice.
            "water.ice_prison.release", List.of(ICE_GROAN),
            // An ice spear striking still carries its water: shatter plus slap.
            "water.ice_spear.impact", List.of(IMPACT_SLAP),
            // The spout rises out of a moving body of water.
            "water.water_spout.windup", List.of(STREAM_LOOP),
            // Pakku's counter is three phases in one exchange: freeze with a hiss of steam.
            "water.phase_change.release", List.of(STEAM_HISS));

    public static String familyCue(String root, String phase) {
        if (!FAMILIES.contains(root)) throw new IllegalArgumentException("unknown water family " + root);
        if (!PHASES.contains(phase)) throw new IllegalArgumentException("unknown sound phase " + phase);
        return "water." + root + "." + phase;
    }

    public static List<String> familyCues() {
        List<String> out = new ArrayList<>(FAMILIES.size() * PHASES.size());
        for (String root : FAMILIES) {
            for (String phase : PHASES) out.add("water." + root + "." + phase);
        }
        return Collections.unmodifiableList(out);
    }

    /** Hero, then palette, then family, then item/culture cues: the registration order. */
    public static List<String> all() {
        List<String> out = new ArrayList<>(HERO);
        out.addAll(PALETTE);
        out.addAll(familyCues());
        out.addAll(ITEM_AND_CULTURE);
        return Collections.unmodifiableList(out);
    }

    public static List<String> layersOf(String cue) {
        return LAYERS.getOrDefault(cue, List.of());
    }

    /** {@code water.spout_loop} → {@code spout_loop}: the OGG name under sounds/water/. */
    public static String heroFileName(String heroCue) {
        if (!HERO.contains(heroCue)) throw new IllegalArgumentException("not a hero cue: " + heroCue);
        return heroCue.substring("water.".length());
    }
}
```

- [ ] **Step 4: Write the sounds.json generator and run it**

Create `build_scripts/water/generate_water_sounds_json.py` with exactly this content:

```python
"""Tier 1 / Tier 2 sound definitions for the Water element (master spec 10.1, water spec 7).

    python build_scripts/water/generate_water_sounds_json.py

Writes every `water.*` entry of assets/avatarbending/sounds.json and every
`subtitles.avatarbending.water.*` key of assets/avatarbending/lang/en_us.json. Entries owned
by other elements are preserved untouched (merge safety, ruling P-10): the script loads both
files, replaces only keys that start with "water." / "subtitles.avatarbending.water.", and
writes them back with the same 2-space JSON formatting the repository already uses.

Every cue is a `"type": "event"` composite of retuned vanilla events (Tier 1 = one retuned
event, Tier 2 = several weighted alternatives, plus code-side layering in
WaterSoundCatalog.LAYERS). The eight Tier-3 hero cues (ruling P-9) stay Tier 2 until their
OGG exists under assets/avatarbending/sounds/water/<file>.ogg (Task 14); from then on this
script points the hero entry at the generated file automatically, so re-running it after
generation is the whole swap.

Vanilla event ids were checked against the SoundEvents constants of the 1.20.1 jar; the
WaterSoundGameTests re-check every `minecraft:` name against the live registry.
"""
import json
import os
import sys
from collections import OrderedDict

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending")
SOUNDS_JSON = os.path.join(ASSETS, "sounds.json")
LANG_JSON = os.path.join(ASSETS, "lang", "en_us.json")
HERO_DIR = os.path.join(ASSETS, "sounds", "water")


def mc(event, volume, pitch):
    return ("minecraft:" + event, volume, pitch)


def own(cue, volume, pitch):
    return ("avatarbending:" + cue, volume, pitch)


# ---------------------------------------------------------------------------------------
# Tier-3 hero cues (ruling P-9). Tier-2 stand-ins until Task 14 generates the files.
# cue -> (file name under sounds/water/, tier-2 alternatives, subtitle)
# ---------------------------------------------------------------------------------------
HERO = OrderedDict([
    ("water.release", ("release", [mc("entity.player.splash.high_speed", 0.9, 0.8),
                                   mc("item.bucket.empty", 1.0, 0.6)],
                       "Water surges")),
    ("water.ice_freeze", ("ice_freeze", [mc("block.glass.place", 1.0, 1.6),
                                         mc("block.amethyst_block.resonate", 0.8, 1.4)],
                          "Water freezes solid")),
    ("water.whip", ("whip", [mc("entity.player.attack.sweep", 1.0, 1.4),
                             mc("entity.fishing_bobber.throw", 0.9, 0.7)],
                    "Water whip cracks")),
    ("water.ice_breath", ("ice_breath", [mc("entity.player.breath", 1.0, 0.7),
                                         mc("block.powder_snow.break", 0.8, 0.6)],
                          "Frost breath exhales")),
    ("water.spout_loop", ("spout_loop", [mc("block.bubble_column.whirlpool_inside", 1.0, 0.7),
                                         mc("ambient.underwater.loop", 0.8, 0.8)],
                          "Water spout churns")),
    ("water.healing", ("healing", [mc("block.amethyst_block.chime", 0.9, 1.2),
                                   mc("block.beacon.ambient", 0.5, 1.6)],
                       "Healing water shimmers")),
    ("water.bloodbending", ("bloodbending", [mc("entity.warden.heartbeat", 1.0, 0.8)],
                            "A wet pulse throbs")),
    ("water.full_moon", ("full_moon", [mc("block.conduit.activate", 0.8, 0.7),
                                       mc("block.amethyst_block.resonate", 0.9, 0.6)],
                         "The full moon rises")),
])

# ---------------------------------------------------------------------------------------
# Shared palette (water spec 7): water swells; ice is the separate signature palette.
# ---------------------------------------------------------------------------------------
PALETTE = OrderedDict([
    ("water.draw", ([mc("item.bucket.fill", 0.8, 0.7),
                     mc("block.bubble_column.upwards_inside", 0.7, 1.2)], "Water is drawn up")),
    ("water.hold_slosh", ([mc("entity.player.swim", 0.5, 0.6),
                           mc("entity.generic.swim", 0.5, 0.7)], "Held water sloshes")),
    ("water.impact_slap", ([mc("entity.generic.splash", 1.0, 1.1),
                            mc("entity.player.splash", 0.9, 1.3)], "Water slaps")),
    ("water.stream_loop", ([mc("block.water.ambient", 0.9, 1.1),
                            mc("block.bubble_column.upwards_ambient", 0.8, 0.9)], "Water streams")),
    ("water.ice_shatter", ([mc("block.glass.break", 1.0, 1.2),
                            mc("block.amethyst_cluster.break", 0.9, 1.1)], "Ice shatters")),
    ("water.ice_groan", ([mc("block.basalt.place", 0.8, 0.5),
                          mc("block.amethyst_block.hit", 0.7, 0.5)], "Ice groans")),
    ("water.ice_creep", ([mc("block.powder_snow.step", 1.0, 1.6),
                          mc("block.amethyst_cluster.step", 0.8, 1.5)], "Ice creeps")),
    ("water.ice_scrape_loop", ([mc("block.honey_block.slide", 0.7, 1.6),
                                mc("item.brush.brushing.sand", 0.8, 1.4)], "Ice scrapes")),
    ("water.steam_hiss", ([mc("block.fire.extinguish", 0.9, 0.8),
                           mc("block.lava.extinguish", 0.7, 1.0)], "Steam hisses")),
    ("water.plant_rustle", ([mc("block.azalea_leaves.break", 0.9, 0.8),
                             mc("block.mangrove_roots.step", 0.9, 0.7)], "Plants writhe")),
    ("water.plant_wither", ([mc("block.chorus_flower.death", 0.8, 1.2)], "Plants wither")),
    ("water.frost_spread", ([mc("block.powder_snow.break", 0.8, 1.4),
                             mc("block.glass.step", 0.6, 1.8)], "Frost spreads")),
])

# ---------------------------------------------------------------------------------------
# The 16 ability families (architecture contract) x windup / release / impact / loop.
# Canon family names drive the subtitles.
# ---------------------------------------------------------------------------------------
FAMILY_NAMES = OrderedDict([
    ("stream_the_water", "Stream the Water"),
    ("water_bullet", "Water Bullet"),
    ("water_whip", "Water Whip"),
    ("water_shield", "Water Shield"),
    ("ice_claws", "Ice Claws"),
    ("water_cloak", "Water Cloak"),
    ("ice_spear", "Ice Spear"),
    ("ice_prison", "Ice Prison"),
    ("ice_sled", "Ice Sled"),
    ("ice_breath", "Ice Breath"),
    ("water_spout", "Water Spout"),
    ("water_rings", "Water Rings"),
    ("phase_change", "Phase Change"),
    ("healing", "Healing"),
    ("plantbending", "Plantbending"),
    ("bloodbending", "Bloodbending"),
])

PHASE_VERBS = OrderedDict([
    ("windup", "gathers"),
    ("release", "is released"),
    ("impact", "strikes"),
    ("loop", "flows"),
])

# root -> phase -> list of (event, volume, pitch)
FAMILIES = OrderedDict([
    ("stream_the_water", {"windup": [own("water.draw", 1.0, 1.0)],
                          "release": [own("water.release", 0.7, 1.2)],
                          "impact": [own("water.impact_slap", 0.8, 1.0)],
                          "loop": [own("water.stream_loop", 1.0, 1.0)]}),
    ("water_bullet", {"windup": [own("water.draw", 1.0, 1.1)],
                      "release": [own("water.release", 1.0, 1.0)],
                      "impact": [own("water.impact_slap", 1.0, 0.9)],
                      "loop": [own("water.hold_slosh", 0.8, 1.0)]}),
    ("water_whip", {"windup": [own("water.draw", 1.0, 1.2)],
                    "release": [own("water.whip", 1.0, 1.0)],
                    "impact": [own("water.impact_slap", 1.0, 1.3)],
                    "loop": [own("water.stream_loop", 0.8, 1.3)]}),
    ("water_shield", {"windup": [own("water.draw", 1.0, 0.9)],
                      "release": [own("water.release", 0.8, 0.7)],
                      "impact": [own("water.impact_slap", 1.0, 0.7), mc("item.shield.block", 0.6, 0.8)],
                      "loop": [own("water.hold_slosh", 1.0, 0.8)]}),
    ("ice_claws", {"windup": [own("water.frost_spread", 0.8, 1.3)],
                   "release": [own("water.ice_freeze", 0.8, 1.5)],
                   "impact": [own("water.ice_shatter", 0.9, 1.4)],
                   "loop": [own("water.ice_creep", 0.4, 1.8)]}),
    ("water_cloak", {"windup": [own("water.draw", 1.0, 0.8)],
                     "release": [own("water.release", 1.0, 0.8)],
                     "impact": [own("water.impact_slap", 1.0, 0.8)],
                     "loop": [own("water.hold_slosh", 1.0, 0.7)]}),
    ("ice_spear", {"windup": [own("water.draw", 1.0, 1.0)],
                   "release": [own("water.ice_freeze", 1.0, 1.2)],
                   "impact": [own("water.ice_shatter", 1.0, 1.0)],
                   "loop": [own("water.frost_spread", 0.5, 1.2)]}),
    ("ice_prison", {"windup": [own("water.frost_spread", 1.0, 0.9)],
                    "release": [own("water.ice_freeze", 1.0, 0.9)],
                    "impact": [own("water.ice_groan", 1.0, 0.9)],
                    "loop": [own("water.ice_creep", 1.0, 1.0)]}),
    ("ice_sled", {"windup": [own("water.frost_spread", 0.8, 1.0)],
                  "release": [own("water.ice_freeze", 0.8, 1.1)],
                  "impact": [own("water.ice_shatter", 0.8, 0.8)],
                  "loop": [own("water.ice_scrape_loop", 1.0, 1.0)]}),
    ("ice_breath", {"windup": [own("water.ice_breath", 1.0, 1.0)],
                    "release": [own("water.frost_spread", 1.0, 1.0)],
                    "impact": [own("water.ice_freeze", 0.7, 1.3)],
                    "loop": [own("water.frost_spread", 0.6, 0.9)]}),
    ("water_spout", {"windup": [own("water.draw", 1.0, 0.7)],
                     "release": [own("water.release", 1.0, 0.7)],
                     "impact": [own("water.impact_slap", 1.0, 0.6)],
                     "loop": [own("water.spout_loop", 1.0, 1.0)]}),
    ("water_rings", {"windup": [own("water.draw", 1.0, 1.1)],
                     "release": [own("water.release", 0.8, 1.3)],
                     "impact": [own("water.impact_slap", 0.8, 1.2)],
                     "loop": [own("water.stream_loop", 0.7, 1.2)]}),
    ("phase_change", {"windup": [own("water.frost_spread", 0.8, 0.8)],
                      "release": [own("water.ice_freeze", 1.0, 0.8)],
                      "impact": [own("water.steam_hiss", 0.8, 1.2)],
                      "loop": [own("water.hold_slosh", 0.8, 0.9)]}),
    ("healing", {"windup": [own("water.draw", 0.6, 1.4)],
                 "release": [own("water.healing", 1.0, 1.0)],
                 "impact": [mc("block.amethyst_block.chime", 0.8, 1.5)],
                 "loop": [own("water.healing", 0.6, 1.1)]}),
    ("plantbending", {"windup": [own("water.plant_rustle", 1.0, 1.0)],
                      "release": [own("water.plant_rustle", 1.0, 0.7)],
                      "impact": [own("water.plant_wither", 1.0, 1.0)],
                      "loop": [own("water.plant_rustle", 0.6, 1.2)]}),
    ("bloodbending", {"windup": [own("water.bloodbending", 0.6, 0.9)],
                      "release": [own("water.bloodbending", 1.0, 1.0)],
                      "impact": [mc("entity.player.hurt", 0.6, 0.6)],
                      "loop": [own("water.bloodbending", 0.8, 1.0)]}),
])

# ---------------------------------------------------------------------------------------
# Item and culture cues (water spec 5 and 6).
# ---------------------------------------------------------------------------------------
ITEMS = OrderedDict([
    ("water.item.water_skin_fill", ([mc("item.bottle.fill", 1.0, 0.8), mc("item.bucket.fill", 0.6, 1.2)],
                                    "Water skin fills")),
    ("water.item.spring_draw", ([mc("item.bottle.fill", 1.0, 1.2), mc("block.amethyst_block.chime", 0.6, 1.6)],
                                "Spirit water is drawn")),
    ("water.item.vial_revive", ([mc("item.totem.use", 0.7, 1.3), own("water.healing", 1.0, 1.0)],
                                "Spirit water revives")),
    ("water.item.battle_club_disarm", ([mc("entity.player.attack.knockback", 1.0, 0.8),
                                        mc("block.bone_block.hit", 1.0, 0.7)], "Club hooks a weapon away")),
    ("water.item.jaw_blade_sense", ([mc("block.sculk_sensor.clicking", 0.8, 0.9)], "Jaw blade hums")),
    ("water.item.boomerang_throw", ([mc("item.trident.throw", 0.8, 1.4)], "Boomerang thrown")),
    ("water.item.boomerang_catch", ([mc("item.trident.return", 0.8, 1.5)], "Boomerang returns")),
    ("water.item.flower_star_throw", ([mc("entity.snowball.throw", 1.0, 1.3)], "Flower star flies")),
    ("water.item.flower_star_shatter", ([mc("block.glass.break", 0.6, 1.8), mc("block.azalea_leaves.break", 0.8, 1.4)],
                                        "Flower star shatters")),
    ("water.item.tangle_mine_arm", ([mc("block.bamboo.place", 1.0, 0.9)], "Tangle mine set")),
    ("water.item.tangle_mine_burst", ([mc("entity.generic.explode", 0.6, 1.4), mc("entity.puffer_fish.blow_out", 1.0, 0.7)],
                                      "Tangle mine bursts")),
    ("water.item.pump_spray", ([mc("block.fire.extinguish", 1.0, 1.2), mc("entity.generic.splash", 0.8, 1.0)],
                               "Water pump sprays")),
    ("water.item.wolf_shield_thrust", ([mc("entity.player.attack.strong", 1.0, 1.1), mc("item.trident.hit", 0.8, 1.2)],
                                       "Spear thrusts through the shield notch")),
    ("water.item.betrothal_carve", ([mc("item.axe.scrape", 0.8, 1.6)], "Pendant carved")),
    ("water.item.betrothal_bond", ([mc("block.amethyst_block.chime", 1.0, 0.9), mc("entity.player.levelup", 0.5, 1.3)],
                                   "Betrothal sealed")),
    ("water.item.betrothal_partner_fell", ([mc("entity.wolf.howl", 0.6, 0.9)], "Your betrothed has fallen")),
    ("water.item.skiff_paddle", ([mc("entity.boat.paddle_water", 1.0, 0.8)], "Skiff poles through water")),
    ("water.ice_dodging.start", ([mc("entity.boat.paddle_water", 1.0, 0.7), mc("block.note_block.didgeridoo", 0.8, 0.8)],
                                 "Ice dodging begins")),
    ("water.ice_dodging.collision", ([mc("block.glass.hit", 1.0, 0.6)], "Boat grazes ice")),
    ("water.ice_dodging.finish", ([mc("ui.toast.challenge_complete", 0.8, 1.0)], "Ice dodging complete")),
    ("water.ice_dodging.mark", ([mc("item.brush.brushing.generic", 1.0, 1.2), mc("entity.player.levelup", 0.6, 0.8)],
                                "A mark is painted")),
])


def entry(alternatives, subtitle_key):
    return OrderedDict([
        ("subtitle", subtitle_key),
        ("sounds", [OrderedDict([("name", name), ("volume", vol), ("pitch", pitch), ("type", "event")])
                    for (name, vol, pitch) in alternatives]),
    ])


def build():
    sounds = OrderedDict()
    subtitles = OrderedDict()

    def put(cue, alternatives, subtitle):
        key = "subtitles.avatarbending." + cue
        sounds[cue] = entry(alternatives, key)
        subtitles[key] = subtitle

    for cue, (file_name, alternatives, subtitle) in HERO.items():
        ogg = os.path.join(HERO_DIR, file_name + ".ogg")
        if os.path.isfile(ogg):
            key = "subtitles.avatarbending." + cue
            sounds[cue] = OrderedDict([
                ("subtitle", key),
                ("sounds", [OrderedDict([("name", "avatarbending:water/" + file_name), ("stream", False)])]),
            ])
            subtitles[key] = subtitle
        else:
            put(cue, alternatives, subtitle)
    for cue, (alternatives, subtitle) in PALETTE.items():
        put(cue, alternatives, subtitle)
    for root, phases in FAMILIES.items():
        for phase, verb in PHASE_VERBS.items():
            put("water." + root + "." + phase, phases[phase], FAMILY_NAMES[root] + " " + verb)
    for cue, (alternatives, subtitle) in ITEMS.items():
        put(cue, alternatives, subtitle)
    return sounds, subtitles


def load(path):
    if not os.path.isfile(path):
        return OrderedDict()
    with open(path, encoding="utf-8") as fh:
        return json.load(fh, object_pairs_hook=OrderedDict)


def dump(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as fh:
        json.dump(data, fh, indent=2, ensure_ascii=False)
        fh.write("\n")


def main():
    sounds, subtitles = build()
    if set(FAMILIES) != set(FAMILY_NAMES) or len(FAMILIES) != 16:
        sys.exit("FAMILIES must list exactly the 16 roots of the architecture contract")

    existing = load(SOUNDS_JSON)
    merged = OrderedDict((k, v) for k, v in existing.items() if not k.startswith("water."))
    merged.update(sounds)
    dump(SOUNDS_JSON, merged)

    lang = load(LANG_JSON)
    lang_merged = OrderedDict((k, v) for k, v in lang.items()
                              if not k.startswith("subtitles.avatarbending.water."))
    lang_merged.update(subtitles)
    dump(LANG_JSON, lang_merged)

    heroes_as_files = sum(1 for c in HERO if os.path.isfile(os.path.join(HERO_DIR, HERO[c][0] + ".ogg")))
    print("wrote %d water sound events (%d hero cues as generated files) and %d subtitles"
          % (len(sounds), heroes_as_files, len(subtitles)))


if __name__ == "__main__":
    main()
```

Run: `python build_scripts/water/generate_water_sounds_json.py`
Expected: `wrote 105 water sound events (0 hero cues as generated files) and 105 subtitles`.
`sounds.json` now holds the 105 `water.*` entries (plus any non-water entries that were
already there, untouched); `en_us.json` gained 105 `subtitles.avatarbending.water.*` keys at
the end and every pre-existing line is unchanged (check with `git diff --stat` — additions
only, apart from the comma added to the previous last line).

- [ ] **Step 5: Run the unit test to verify it passes**

Run: UNIT-ONE with `com.avatarbending.core.water.WaterSoundCatalogTest`
Expected: PASS, 9 tests.

- [ ] **Step 6: Temporarily break the data, confirm RED, restore**

In `generate_water_sounds_json.py` delete the `("water.ice_creep", ...)` entry from
`PALETTE`, re-run the script, run UNIT-ONE: expect
`soundsJsonDeclaresEveryCueWithItsSubtitle` and `langDeclaresEverySubtitle` to FAIL naming
`water.ice_creep`. Restore the entry, re-run the script, re-run UNIT-ONE: PASS.

- [ ] **Step 7: Replace `WaterSounds` with the catalog-driven registry**

Plan A created `registry/WaterSounds.java` with an empty `SOUNDS` register. Replace the whole
file with the following (if Plan A added any other member, keep it below `SOUNDS`):

```java
package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.water.WaterSoundCatalog;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Every Water sound event, one per {@link WaterSoundCatalog#all()} id, registered under
 * {@code avatarbending:<cue>}. The sounds themselves are data in
 * {@code assets/avatarbending/sounds.json} (written by
 * {@code build_scripts/water/generate_water_sounds_json.py}).
 */
public final class WaterSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, AvatarBending.MODID);

    private static final Map<String, RegistryObject<SoundEvent>> BY_CUE = new LinkedHashMap<>();

    static {
        for (String cue : WaterSoundCatalog.all()) {
            BY_CUE.put(cue, SOUNDS.register(cue,
                    () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(AvatarBending.MODID, cue))));
        }
    }

    public static final RegistryObject<SoundEvent> RELEASE = BY_CUE.get(WaterSoundCatalog.RELEASE);
    public static final RegistryObject<SoundEvent> ICE_FREEZE = BY_CUE.get(WaterSoundCatalog.ICE_FREEZE);
    public static final RegistryObject<SoundEvent> WHIP = BY_CUE.get(WaterSoundCatalog.WHIP);
    public static final RegistryObject<SoundEvent> ICE_BREATH = BY_CUE.get(WaterSoundCatalog.ICE_BREATH);
    public static final RegistryObject<SoundEvent> SPOUT_LOOP = BY_CUE.get(WaterSoundCatalog.SPOUT_LOOP);
    public static final RegistryObject<SoundEvent> HEALING = BY_CUE.get(WaterSoundCatalog.HEALING);
    public static final RegistryObject<SoundEvent> BLOODBENDING = BY_CUE.get(WaterSoundCatalog.BLOODBENDING);
    public static final RegistryObject<SoundEvent> FULL_MOON = BY_CUE.get(WaterSoundCatalog.FULL_MOON);

    private WaterSounds() {}

    public static SoundEvent get(String cue) {
        RegistryObject<SoundEvent> event = BY_CUE.get(cue);
        if (event == null) throw new IllegalArgumentException("unknown water sound cue " + cue);
        return event.get();
    }

    public static ResourceLocation id(String cue) {
        return new ResourceLocation(AvatarBending.MODID, cue);
    }

    public static Map<String, RegistryObject<SoundEvent>> all() {
        return Collections.unmodifiableMap(BY_CUE);
    }
}
```

- [ ] **Step 8: Implement `WaterSoundPlayer`**

`src/main/java/com/avatarbending/sound/water/WaterSoundPlayer.java`:

```java
package com.avatarbending.sound.water;

import com.avatarbending.core.water.WaterSoundCatalog;
import com.avatarbending.registry.WaterSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/**
 * Plays a Water cue from the server, plus its Tier-2 layers ({@link WaterSoundCatalog#LAYERS})
 * in the same tick. Server only: {@code playSound(null, ...)} broadcasts to every nearby
 * client, so calling this on the client would double the sound.
 */
public final class WaterSoundPlayer {
    /** Layers sit slightly under the primary cue so the primary keeps its identity. */
    public static final float LAYER_VOLUME = 0.8f;

    private WaterSoundPlayer() {}

    public static void play(Level level, double x, double y, double z, String cue, float volume, float pitch) {
        if (level.isClientSide) return;
        level.playSound(null, x, y, z, WaterSounds.get(cue), SoundSource.PLAYERS, volume, pitch);
        for (String layer : WaterSoundCatalog.layersOf(cue)) {
            level.playSound(null, x, y, z, WaterSounds.get(layer), SoundSource.PLAYERS,
                    volume * LAYER_VOLUME, pitch);
        }
    }

    public static void play(Entity at, String cue) {
        play(at.level(), at.getX(), at.getY(), at.getZ(), cue, 1.0f, 1.0f);
    }
}
```

- [ ] **Step 9: Write the GameTests**

`src/main/java/com/avatarbending/gametest/water/WaterSoundGameTests.java`:

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.water.WaterSoundCatalog;
import com.avatarbending.sound.water.WaterSoundPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Task 1 of Phase 2 Plan B: every Water cue is a registered SoundEvent, every vanilla event a
 * Water composite points at really exists in 1.20.1, and the server-side player resolves every
 * cue (and every layer) without throwing.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterSoundGameTests {
    private static final Pattern NAME = Pattern.compile("\"name\"\\s*:\\s*\"([a-z0-9_.-]+):([a-z0-9_./-]+)\"");

    private WaterSoundGameTests() {}

    @GameTest(template = "empty")
    public static void everyCatalogCueIsRegistered(GameTestHelper helper) {
        for (String cue : WaterSoundCatalog.all()) {
            helper.assertTrue(ForgeRegistries.SOUND_EVENTS.containsKey(new ResourceLocation(AvatarBending.MODID, cue)),
                    "sound event avatarbending:" + cue + " is not registered");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everyEventReferencedBySoundsJsonExists(GameTestHelper helper) {
        String json = readResource("/assets/avatarbending/sounds.json");
        Matcher m = NAME.matcher(json);
        int checked = 0;
        while (m.find()) {
            String path = m.group(2);
            if (path.contains("/")) continue; // a sound file (namespace:folder/file), not an event
            ResourceLocation id = new ResourceLocation(m.group(1), path);
            helper.assertTrue(ForgeRegistries.SOUND_EVENTS.containsKey(id),
                    "sounds.json references an event that does not exist in 1.20.1: " + id);
            checked++;
        }
        helper.assertTrue(checked >= WaterSoundCatalog.all().size(),
                "expected at least one event reference per water cue, found " + checked);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void soundPlayerResolvesEveryCueAndLayer(GameTestHelper helper) {
        BlockPos at = helper.absolutePos(new BlockPos(1, 1, 1));
        for (String cue : WaterSoundCatalog.all()) {
            WaterSoundPlayer.play(helper.getLevel(), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, cue, 1.0f, 1.0f);
        }
        helper.succeed();
    }

    static String readResource(String path) {
        try (InputStream in = WaterSoundGameTests.class.getResourceAsStream(path)) {
            if (in == null) throw new IllegalStateException("missing resource " + path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("could not read " + path, e);
        }
    }
}
```

- [ ] **Step 10: Run the GameTests, then prove each can fail**

Run: GAMETEST. Expected: `All <n> required tests passed :)` and the three names
`watersoundgametests.everycatalogcueisregistered`,
`watersoundgametests.everyeventreferencedbysoundsjsonexists`,
`watersoundgametests.soundplayerresolveseverycueandlayer` in the log.

RED checks (one at a time, restoring after each):
1. In `WaterSounds`' static loop add `if (cue.equals("water.ice_creep")) continue;` → GAMETEST:
   `everycatalogcueisregistered` and `soundplayerresolveseverycueandlayer` fail naming
   `water.ice_creep`. Remove the line.
2. In the generator change `mc("block.glass.hit", 1.0, 0.6)` to `mc("block.ice.hit", 1.0, 0.6)`
   (there is no `block.ice.*` event in 1.20.1 — ice uses glass sounds), re-run the script →
   GAMETEST: `everyeventreferencedbysoundsjsonexists` fails naming `minecraft:block.ice.hit`.
   Restore and re-run the script.

- [ ] **Step 11: Full unit suite and commit**

Run: UNIT. Expected: BUILD SUCCESSFUL, `ClientBoundaryTest` green.

```bash
git add src/main/java/com/avatarbending/core/water/WaterSoundCatalog.java \
        src/main/java/com/avatarbending/registry/WaterSounds.java \
        src/main/java/com/avatarbending/sound/water/WaterSoundPlayer.java \
        src/main/java/com/avatarbending/gametest/water/WaterSoundGameTests.java \
        src/test/java/com/avatarbending/core/water/WaterSoundCatalogTest.java \
        build_scripts/water/generate_water_sounds_json.py \
        src/main/resources/assets/avatarbending/sounds.json \
        src/main/resources/assets/avatarbending/lang/en_us.json
git commit -m "feat(water-sound): register every water cue with Tier 1/2 composites for all 16 families

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 2: Armor materials, the five sets, and their canon behaviour

Water spec section 4. Behaviour that the spec states and vanilla can express:

| Set | Canon | Mechanic |
|---|---|---|
| Water Tribe parka | hooded fur coat, **mukluks**; "cold-immunity and freezing resistance" | every piece is in `#minecraft:freeze_immune_wearables` (vanilla `LivingEntity.canFreeze` checks this tag per slot); the mukluks (boots) walk on powder snow through Forge's `IForgeItem#canWalkOnPowderedSnow` (verified: `PowderSnowBlock.canEntityWalkOnPowderSnow` calls `ItemStack.canWalkOnPowderedSnow`) |
| Southern warrior kit | "light armor, movement-friendly" | +2.5 % movement speed per piece (`MULTIPLY_BASE`) |
| Wolf armor | Hakoda's invasion force | best physical protection; the functional shield is Task 4 |
| Northern Water Warrior | "bonuses to construct size and to chi regen at night" | `WaterArmorSets.isNorthernWarriorFullSet` is the detector for Plan A's `WaterChiConditions.Inputs.northernWarriorArmorAtNight`; also freeze-immune (hooded fur) |
| Foggy Swamp | "almost no protection, large movement and swim bonuses" | +5 % movement speed and +0.25 Forge `swim_speed` per piece |

**Files:**
- Modify (replace whole file): `src/main/java/com/avatarbending/registry/WaterArmorMaterials.java`
- Create: `src/main/java/com/avatarbending/item/water/WaterArmorItem.java`
- Create: `src/main/java/com/avatarbending/item/water/WaterArmorSets.java`
- Modify: `src/main/java/com/avatarbending/registry/WaterItems.java` (append the armor block)
- Create: `src/main/resources/data/minecraft/tags/items/freeze_immune_wearables.json`
- Modify: `src/main/resources/assets/avatarbending/lang/en_us.json` (append 20 keys)
- Create: `src/main/java/com/avatarbending/gametest/water/WaterGameTestSupport.java`
- Test: `src/main/java/com/avatarbending/gametest/water/WaterArmorGameTests.java`

**Interfaces:**
- Consumes: Plan A `WaterItems.ITEMS`; `ForgeMod.SWIM_SPEED` (`RegistryObject<Attribute>`).
- Produces:
  - `enum WaterArmorMaterials implements ArmorMaterial { WATER_TRIBE_PARKA, SOUTHERN_WARRIOR, WOLF_ARMOR, NORTHERN_WATER_WARRIOR, FOGGY_SWAMP }`
    with `String setName()`, `double movementBonusPerPiece()`, `double swimBonusPerPiece()`.
  - Item ids `<set>_helmet|_chestplate|_leggings|_boots` for the five set names
    `water_tribe_parka`, `southern_warrior`, `wolf_armor`, `northern_water_warrior`,
    `foggy_swamp` (20 items); `WaterItems.armor(String id)` → `RegistryObject<Item>`;
    `WaterItems.ARMOR_IDS` (`List<String>`). Plan C loots them by these ids.
  - `WaterArmorSets.wearsFullSet(LivingEntity, WaterArmorMaterials)`,
    `WaterArmorSets.isNorthernWarriorFullSet(LivingEntity)`.
  - `WaterGameTestSupport.floor(GameTestHelper, Block)`,
    `WaterGameTestSupport.player(GameTestHelper, String name, int x, int y, int z, float yaw, float pitch)`
    (networked `ServerPlayer`), `WaterGameTestSupport.bender(ServerPlayer)` (`BenderData`),
    `WaterGameTestSupport.WIDTH = 16`, `DEPTH = 12` — used by every later GameTest in this plan.

- [ ] **Step 1: Write the shared GameTest support class**

`src/main/java/com/avatarbending/gametest/water/WaterGameTestSupport.java`:

```java
package com.avatarbending.gametest.water;

import com.avatarbending.core.BenderData;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.block.Block;

import java.util.UUID;

/**
 * Shared setup for the Water GameTests. Players are built the way
 * {@code ScrollAndEquipGameTests#newNetworkedServerPlayer} builds them: a real ServerPlayer
 * with a channel-less Connection, never added to the level and never run through
 * PlayerList#placeNewPlayer (which crashes headless, see FireFistsGameTests). Packets sent to
 * it are queued and dropped; it does not tick, so tests call the production method a tick
 * handler would call.
 */
public final class WaterGameTestSupport {
    public static final int WIDTH = 16;
    public static final int DEPTH = 12;

    private WaterGameTestSupport() {}

    public static void floor(GameTestHelper helper, Block material) {
        for (int x = 0; x < WIDTH; x++) {
            for (int z = 0; z < DEPTH; z++) {
                helper.setBlock(x, 0, z, material);
            }
        }
    }

    /** yaw 0 = facing +Z (south); pitch 90 = straight down. */
    public static ServerPlayer player(GameTestHelper helper, String name, int x, int y, int z,
                                      float yaw, float pitch) {
        var level = helper.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), name));
        new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), player);
        BlockPos abs = helper.absolutePos(new BlockPos(x, y, z));
        player.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, yaw, pitch);
        return player;
    }

    public static BenderData bender(ServerPlayer player) {
        return BenderData.of(player).resolve()
                .orElseThrow(() -> new IllegalStateException("BenderData not attached to the test player"));
    }
}
```

- [ ] **Step 2: Write the failing GameTests**

`src/main/java/com/avatarbending/gametest/water/WaterArmorGameTests.java`:

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.item.water.WaterArmorSets;
import com.avatarbending.registry.WaterItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PowderSnowBlock;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Water spec section 4: the canon behaviour of the five armor sets. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterArmorGameTests {
    private WaterArmorGameTests() {}

    private static ItemStack piece(String id) {
        return new ItemStack(WaterItems.armor(id).get());
    }

    @GameTest(template = "empty")
    public static void parkaMakesTheWearerFreezeImmune(GameTestHelper helper) {
        WaterGameTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer player = WaterGameTestSupport.player(helper, "wt-parka", 2, 1, 2, 0f, 0f);
        helper.assertTrue(player.canFreeze(), "setup: an unarmored player must be able to freeze");
        player.setItemSlot(EquipmentSlot.CHEST, piece("water_tribe_parka_chestplate"));
        helper.assertFalse(player.canFreeze(), "the Water Tribe parka must make its wearer freeze-immune");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void mukluksWalkOnPowderSnow(GameTestHelper helper) {
        WaterGameTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer player = WaterGameTestSupport.player(helper, "wt-mukluk", 2, 1, 2, 0f, 0f);
        helper.assertFalse(PowderSnowBlock.canEntityWalkOnPowderSnow(player),
                "setup: a barefoot player must sink in powder snow");
        player.setItemSlot(EquipmentSlot.FEET, piece("water_tribe_parka_boots"));
        helper.assertTrue(PowderSnowBlock.canEntityWalkOnPowderSnow(player),
                "mukluks must walk on powder snow");
        player.setItemSlot(EquipmentSlot.FEET, piece("wolf_armor_boots"));
        helper.assertFalse(PowderSnowBlock.canEntityWalkOnPowderSnow(player),
                "only the mukluks walk on powder snow, not every water boot");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void swampArmorGrantsSpeedAndSwimAndParkaDoesNot(GameTestHelper helper) {
        var swamp = piece("foggy_swamp_chestplate").getAttributeModifiers(EquipmentSlot.CHEST);
        double speed = swamp.get(Attributes.MOVEMENT_SPEED).stream().mapToDouble(AttributeModifier::getAmount).sum();
        double swim = swamp.get(ForgeMod.SWIM_SPEED.get()).stream().mapToDouble(AttributeModifier::getAmount).sum();
        helper.assertTrue(speed > 0.0, "Foggy Swamp armor must add movement speed, got " + speed);
        helper.assertTrue(swim > 0.0, "Foggy Swamp armor must add swim speed, got " + swim);
        var southern = piece("southern_warrior_leggings").getAttributeModifiers(EquipmentSlot.LEGS);
        helper.assertTrue(southern.containsKey(Attributes.MOVEMENT_SPEED), "the Southern kit is movement-friendly");
        var parka = piece("water_tribe_parka_chestplate").getAttributeModifiers(EquipmentSlot.CHEST);
        helper.assertFalse(parka.containsKey(Attributes.MOVEMENT_SPEED), "the heavy parka grants no speed");
        var wrongSlot = piece("foggy_swamp_chestplate").getAttributeModifiers(EquipmentSlot.HEAD);
        helper.assertFalse(wrongSlot.containsKey(Attributes.MOVEMENT_SPEED), "bonuses apply only in the piece's own slot");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void northernWarriorFullSetIsDetected(GameTestHelper helper) {
        WaterGameTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer player = WaterGameTestSupport.player(helper, "wt-north", 2, 1, 2, 0f, 0f);
        player.setItemSlot(EquipmentSlot.HEAD, piece("northern_water_warrior_helmet"));
        player.setItemSlot(EquipmentSlot.CHEST, piece("northern_water_warrior_chestplate"));
        player.setItemSlot(EquipmentSlot.LEGS, piece("northern_water_warrior_leggings"));
        player.setItemSlot(EquipmentSlot.FEET, piece("northern_water_warrior_boots"));
        helper.assertTrue(WaterArmorSets.isNorthernWarriorFullSet(player), "all four pieces are a full set");
        player.setItemSlot(EquipmentSlot.HEAD, piece("water_tribe_parka_helmet"));
        helper.assertFalse(WaterArmorSets.isNorthernWarriorFullSet(player), "a mixed set is not the full set");
        helper.succeed();
    }
}
```

- [ ] **Step 3: Run to verify it fails**

Run: GAMETEST. Expected: compilation FAILS — `cannot find symbol` for `WaterItems.armor` and
`WaterArmorSets`.

- [ ] **Step 4: Replace `WaterArmorMaterials`**

Replace the whole of `src/main/java/com/avatarbending/registry/WaterArmorMaterials.java`
(Plan A's placeholder) with:

```java
package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.function.Supplier;

/**
 * The five Water Tribe armor sets (water spec section 4). Texture path, per the vanilla
 * HumanoidArmorLayer format {@code %s:textures/models/armor/%s_layer_%d%s.png}:
 * {@code avatarbending:textures/models/armor/<setName>_layer_1.png} / {@code _layer_2.png}.
 */
public enum WaterArmorMaterials implements ArmorMaterial {
    /** Heavy hooded fur coat with wave designs, fur-trimmed leggings, mukluks. */
    WATER_TRIBE_PARKA("water_tribe_parka", 9, 1, 3, 2, 1, 15, SoundEvents.ARMOR_EQUIP_LEATHER,
            0.0f, 0.0f, 0.0, 0.0, () -> Ingredient.of(Items.LEATHER)),
    /** Gray greaves and bracers each marked with a small white circle; wolf-pattern face paint. */
    SOUTHERN_WARRIOR("southern_warrior", 12, 1, 4, 3, 1, 12, SoundEvents.ARMOR_EQUIP_LEATHER,
            0.0f, 0.0f, 0.025, 0.0, () -> Ingredient.of(Items.BONE)),
    /** Hakoda's invasion force: wolf-head helmet, bracers, greaves. */
    WOLF_ARMOR("wolf_armor", 18, 2, 6, 5, 2, 12, SoundEvents.ARMOR_EQUIP_IRON,
            1.0f, 0.05f, 0.0, 0.0, () -> Ingredient.of(Items.BONE)),
    /** Elite defenders of Agna Qel'a: hood, face mask, three red lines across the forehead. */
    NORTHERN_WATER_WARRIOR("northern_water_warrior", 15, 2, 5, 4, 2, 18, SoundEvents.ARMOR_EQUIP_LEATHER,
            0.5f, 0.0f, 0.0, 0.0, () -> Ingredient.of(Items.LEATHER)),
    /** Giant leaf hat, simple wooden chest and arm guards, loincloth, wrappings, barefoot. */
    FOGGY_SWAMP("foggy_swamp", 6, 0, 2, 1, 0, 15, SoundEvents.ARMOR_EQUIP_GENERIC,
            0.0f, 0.0f, 0.05, 0.25, () -> Ingredient.of(ItemTags.PLANKS));

    private final String setName;
    private final int durabilityMultiplier;
    private final int helmet, chestplate, leggings, boots;
    private final int enchantmentValue;
    private final SoundEvent equipSound;
    private final float toughness;
    private final float knockbackResistance;
    private final double movementBonusPerPiece;
    private final double swimBonusPerPiece;
    private final Supplier<Ingredient> repair;

    WaterArmorMaterials(String setName, int durabilityMultiplier, int helmet, int chestplate,
                        int leggings, int boots, int enchantmentValue, SoundEvent equipSound,
                        float toughness, float knockbackResistance, double movementBonusPerPiece,
                        double swimBonusPerPiece, Supplier<Ingredient> repair) {
        this.setName = setName;
        this.durabilityMultiplier = durabilityMultiplier;
        this.helmet = helmet;
        this.chestplate = chestplate;
        this.leggings = leggings;
        this.boots = boots;
        this.enchantmentValue = enchantmentValue;
        this.equipSound = equipSound;
        this.toughness = toughness;
        this.knockbackResistance = knockbackResistance;
        this.movementBonusPerPiece = movementBonusPerPiece;
        this.swimBonusPerPiece = swimBonusPerPiece;
        this.repair = repair;
    }

    public String setName() { return setName; }
    public double movementBonusPerPiece() { return movementBonusPerPiece; }
    public double swimBonusPerPiece() { return swimBonusPerPiece; }

    @Override
    public int getDurabilityForType(ArmorItem.Type type) {
        // Same per-slot base as vanilla ArmorMaterials: helmet 11, chest 16, legs 15, boots 13.
        int base = switch (type) {
            case HELMET -> 11;
            case CHESTPLATE -> 16;
            case LEGGINGS -> 15;
            case BOOTS -> 13;
        };
        return base * durabilityMultiplier;
    }

    @Override
    public int getDefenseForType(ArmorItem.Type type) {
        return switch (type) {
            case HELMET -> helmet;
            case CHESTPLATE -> chestplate;
            case LEGGINGS -> leggings;
            case BOOTS -> boots;
        };
    }

    @Override public int getEnchantmentValue() { return enchantmentValue; }
    @Override public SoundEvent getEquipSound() { return equipSound; }
    @Override public Ingredient getRepairIngredient() { return repair.get(); }
    @Override public String getName() { return AvatarBending.MODID + ":" + setName; }
    @Override public float getToughness() { return toughness; }
    @Override public float getKnockbackResistance() { return knockbackResistance; }
}
```

- [ ] **Step 5: Implement `WaterArmorItem` and `WaterArmorSets`**

`src/main/java/com/avatarbending/item/water/WaterArmorItem.java`:

```java
package com.avatarbending.item.water;

import com.avatarbending.registry.WaterArmorMaterials;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ForgeMod;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

/** A Water Tribe armor piece: vanilla armor plus the set's canon movement behaviour. */
public class WaterArmorItem extends ArmorItem {
    private static final Map<ArmorItem.Type, UUID> BONUS_IDS = new EnumMap<>(Map.of(
            ArmorItem.Type.HELMET, UUID.fromString("5b0c7a41-8f3e-4b8e-9a51-6f0e2d1c3a01"),
            ArmorItem.Type.CHESTPLATE, UUID.fromString("5b0c7a41-8f3e-4b8e-9a51-6f0e2d1c3a02"),
            ArmorItem.Type.LEGGINGS, UUID.fromString("5b0c7a41-8f3e-4b8e-9a51-6f0e2d1c3a03"),
            ArmorItem.Type.BOOTS, UUID.fromString("5b0c7a41-8f3e-4b8e-9a51-6f0e2d1c3a04")));

    /** Built lazily: ForgeMod.SWIM_SPEED is resolved after items are constructed. */
    private Multimap<Attribute, AttributeModifier> withBonus;

    public WaterArmorItem(WaterArmorMaterials material, ArmorItem.Type type, Properties properties) {
        super(material, type, properties);
    }

    public WaterArmorMaterials waterMaterial() {
        return (WaterArmorMaterials) getMaterial();
    }

    /** Mukluks: Water Tribe fur boots carry their wearer over powder snow like leather boots. */
    @Override
    public boolean canWalkOnPowderedSnow(ItemStack stack, LivingEntity wearer) {
        return waterMaterial() == WaterArmorMaterials.WATER_TRIBE_PARKA && getType() == ArmorItem.Type.BOOTS;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        Multimap<Attribute, AttributeModifier> base = super.getDefaultAttributeModifiers(slot);
        if (slot != getType().getSlot()) return base;
        double speed = waterMaterial().movementBonusPerPiece();
        double swim = waterMaterial().swimBonusPerPiece();
        if (speed <= 0.0 && swim <= 0.0) return base;
        if (withBonus == null) {
            UUID id = BONUS_IDS.get(getType());
            ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
            builder.putAll(base);
            if (speed > 0.0) {
                builder.put(Attributes.MOVEMENT_SPEED, new AttributeModifier(id, "Water armor movement",
                        speed, AttributeModifier.Operation.MULTIPLY_BASE));
            }
            if (swim > 0.0) {
                builder.put(ForgeMod.SWIM_SPEED.get(), new AttributeModifier(id, "Water armor swimming",
                        swim, AttributeModifier.Operation.ADDITION));
            }
            withBonus = builder.build();
        }
        return withBonus;
    }
}
```

`src/main/java/com/avatarbending/item/water/WaterArmorSets.java`:

```java
package com.avatarbending.item.water;

import com.avatarbending.registry.WaterArmorMaterials;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

/**
 * Full-set checks. {@link #isNorthernWarriorFullSet} is the detector behind Plan A's
 * {@code WaterChiConditions.Inputs.northernWarriorArmorAtNight} (water spec 4: the bending-tier
 * set, bonuses to construct size and chi regen at night). If Plan A's WaterChiSampler detects
 * the set by item id instead, the ids it must use are
 * {@code avatarbending:northern_water_warrior_{helmet,chestplate,leggings,boots}}.
 */
public final class WaterArmorSets {
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private WaterArmorSets() {}

    public static boolean wearsFullSet(LivingEntity entity, WaterArmorMaterials material) {
        for (EquipmentSlot slot : SLOTS) {
            ItemStack stack = entity.getItemBySlot(slot);
            if (!(stack.getItem() instanceof ArmorItem armor) || armor.getMaterial() != material) return false;
        }
        return true;
    }

    public static boolean isNorthernWarriorFullSet(LivingEntity entity) {
        return wearsFullSet(entity, WaterArmorMaterials.NORTHERN_WATER_WARRIOR);
    }
}
```

- [ ] **Step 6: Register the 20 pieces in `WaterItems`**

Append inside `src/main/java/com/avatarbending/registry/WaterItems.java`, below Plan A's
`ITEMS` field (imports: `com.avatarbending.item.water.WaterArmorItem`,
`net.minecraft.world.item.ArmorItem`, `net.minecraft.world.item.Item`,
`net.minecraftforge.registries.RegistryObject`, `java.util.ArrayList`,
`java.util.Collections`, `java.util.LinkedHashMap`, `java.util.List`, `java.util.Map`):

```java
    // ---- Plan B Task 2: the five Water Tribe armor sets (water spec section 4) ----
    private static final Map<String, RegistryObject<Item>> ARMOR = new LinkedHashMap<>();

    static {
        for (WaterArmorMaterials material : WaterArmorMaterials.values()) {
            for (ArmorItem.Type type : ArmorItem.Type.values()) {
                String id = material.setName() + "_" + type.getName();
                ARMOR.put(id, ITEMS.register(id,
                        () -> new WaterArmorItem(material, type, new Item.Properties())));
            }
        }
    }

    /** helmet/chestplate/leggings/boots ids of all five sets, in registration order. */
    public static final List<String> ARMOR_IDS = Collections.unmodifiableList(new ArrayList<>(ARMOR.keySet()));

    public static RegistryObject<Item> armor(String id) {
        RegistryObject<Item> item = ARMOR.get(id);
        if (item == null) throw new IllegalArgumentException("unknown water armor piece " + id);
        return item;
    }
```

`ArmorItem.Type.getName()` returns `helmet`/`chestplate`/`leggings`/`boots` (verified in the
enum constructor), so the ids are e.g. `water_tribe_parka_boots`.

- [ ] **Step 7: Freeze immunity tag**

`src/main/resources/data/minecraft/tags/items/freeze_immune_wearables.json`:

```json
{
  "replace": false,
  "values": [
    "avatarbending:water_tribe_parka_helmet",
    "avatarbending:water_tribe_parka_chestplate",
    "avatarbending:water_tribe_parka_leggings",
    "avatarbending:water_tribe_parka_boots",
    "avatarbending:northern_water_warrior_helmet",
    "avatarbending:northern_water_warrior_chestplate",
    "avatarbending:northern_water_warrior_leggings",
    "avatarbending:northern_water_warrior_boots"
  ]
}
```

- [ ] **Step 8: Lang (append before the closing brace of `en_us.json`)**

```json
  "item.avatarbending.water_tribe_parka_helmet": "Water Tribe Parka Hood",
  "item.avatarbending.water_tribe_parka_chestplate": "Water Tribe Parka",
  "item.avatarbending.water_tribe_parka_leggings": "Fur-Trimmed Leggings",
  "item.avatarbending.water_tribe_parka_boots": "Mukluks",
  "item.avatarbending.southern_warrior_helmet": "Southern Warrior Face Paint",
  "item.avatarbending.southern_warrior_chestplate": "Southern Warrior Tunic and Bracers",
  "item.avatarbending.southern_warrior_leggings": "Southern Warrior Leggings",
  "item.avatarbending.southern_warrior_boots": "Southern Warrior Greaves",
  "item.avatarbending.wolf_armor_helmet": "Wolf-Head Helmet",
  "item.avatarbending.wolf_armor_chestplate": "Wolf Armor Cuirass and Bracers",
  "item.avatarbending.wolf_armor_leggings": "Wolf Armor Leggings",
  "item.avatarbending.wolf_armor_boots": "Wolf Armor Greaves",
  "item.avatarbending.northern_water_warrior_helmet": "Northern Water Warrior Hood and Mask",
  "item.avatarbending.northern_water_warrior_chestplate": "Northern Water Warrior Coat",
  "item.avatarbending.northern_water_warrior_leggings": "Northern Water Warrior Leggings",
  "item.avatarbending.northern_water_warrior_boots": "Northern Water Warrior Boots",
  "item.avatarbending.foggy_swamp_helmet": "Giant Leaf Hat",
  "item.avatarbending.foggy_swamp_chestplate": "Wooden Chest and Arm Guards",
  "item.avatarbending.foggy_swamp_leggings": "Loincloth",
  "item.avatarbending.foggy_swamp_boots": "Shin Wrappings"
```

(Add a comma after the previous last entry. Keep the file valid JSON:
`python -c "import json;json.load(open('src/main/resources/assets/avatarbending/lang/en_us.json',encoding='utf-8'))"`.)

- [ ] **Step 9: Run the GameTests to verify they pass**

Run: GAMETEST. Expected: all pass, including `waterarmorgametests.parkamakesthewearerfreezeimmune`,
`waterarmorgametests.muklukswalkonpowdersnow`, `waterarmorgametests.swamparmorgrantsspeedandswimandparkadoesnot`,
`waterarmorgametests.northernwarriorfullsetisdetected`.

- [ ] **Step 10: Prove each test can fail**

One at a time, restoring after each:
1. Remove `"avatarbending:water_tribe_parka_chestplate"` from the tag → `parkamakesthewearerfreezeimmune` FAILS.
2. Make `canWalkOnPowderedSnow` return `false` → `mukluksWalkOnPowderSnow` FAILS.
3. Set FOGGY_SWAMP's `0.05, 0.25` to `0.0, 0.0` → `swamparmorgrantsspeedandswimandparkadoesnot` FAILS.
4. In `wearsFullSet` replace `return false;` inside the loop with `continue;` → `northernwarriorfullsetisdetected` FAILS.

- [ ] **Step 11: Commit**

```bash
git add src/main/java/com/avatarbending/registry/WaterArmorMaterials.java \
        src/main/java/com/avatarbending/item/water/WaterArmorItem.java \
        src/main/java/com/avatarbending/item/water/WaterArmorSets.java \
        src/main/java/com/avatarbending/registry/WaterItems.java \
        src/main/java/com/avatarbending/gametest/water/WaterGameTestSupport.java \
        src/main/java/com/avatarbending/gametest/water/WaterArmorGameTests.java \
        src/main/resources/data/minecraft/tags/items/freeze_immune_wearables.json \
        src/main/resources/assets/avatarbending/lang/en_us.json
git commit -m "feat(water-armor): add the five Water Tribe armor sets with freeze immunity, mukluks and swamp swim speed

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 3: Armor textures that show the canon details

Master spec 10: procedural Pillow textures. Unlike 1E's flat colour sheets, each sheet is
painted face by face on the vanilla `HumanoidModel` UV layout (head `texOffs(0,0)` 8x8x8, hat
`(32,0)`, body `(16,16)` 8x12x4, arm `(40,16)` 4x12x4, leg `(0,16)` 4x12x4) so the canon
details land on the right body part: the parka's hood ring, wave design and fur hangings; the
Southern wolf-pattern face paint and white circles; the wolf-head helmet (eyes, muzzle, nose,
ears) on the hat shell; the Northern warrior's mask and **three red forehead lines**; the
Foggy Swamp **giant leaf hat**, wooden guards and bare feet. `--check` asserts each detail
at its pixel, so it is a real test.

**Files:**
- Create: `build_scripts/water/generate_water_armor_textures.py`
- Create (generated): `src/main/resources/assets/avatarbending/textures/models/armor/{water_tribe_parka,southern_warrior,wolf_armor,northern_water_warrior,foggy_swamp}_layer_{1,2}.png`
- Create (generated): `src/main/resources/assets/avatarbending/textures/item/<set>_<piece>.png` (20)
- Create (generated): `src/main/resources/assets/avatarbending/models/item/<set>_<piece>.json` (20)

**Interfaces:**
- Consumes: the 20 armor ids and the material `setName`s from Task 2 (texture file names must
  equal `WaterArmorMaterials.getName()` minus the namespace).
- Produces: the texture files above.

- [ ] **Step 1: Write the script**

Create `build_scripts/water/generate_water_armor_textures.py` with exactly this content:

```python
"""Pillow textures, item icons and item models for the five Water Tribe armor sets
(water spec section 4).

    python build_scripts/water/generate_water_armor_textures.py          # write everything
    python build_scripts/water/generate_water_armor_textures.py --check  # verify canon details

Armor sheets are 64x32 humanoid armor layers (textures/models/armor/<set>_layer_1.png for the
helmet, chestplate and boots; _layer_2.png for the leggings), painted face by face on the
vanilla HumanoidModel UV layout so every canon detail lands on the right part of the body:

  parka         hood with a fur ring around the face, wave design across the chest, fur collar
                with string-like fur hangings, fur cuffs, fur-trimmed leggings, fur mukluks
  southern      black-and-white wolf-pattern face paint, gray bracers and greaves each marked
                with a small white circle
  wolf          wolf-head helmet (eyes, white muzzle, black nose, ears), blue armor with
                bone-white trim
  northern      dark hood, face mask over the mouth, black-and-white paint, three red lines
                across the forehead
  foggy swamp   single giant leaf hat, bare chest with a simple wooden chest guard and arm
                guards, green armbands, loincloth, shin wrappings, bare feet

--check re-opens the written PNGs and asserts those details at their pixel positions, so a
refactor that drops one fails loudly instead of shipping a plain-colour sheet.
"""
import json
import os
import sys

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending")
TEX_ARMOR = os.path.join(ASSETS, "textures", "models", "armor")
TEX_ITEM = os.path.join(ASSETS, "textures", "item")
MODELS = os.path.join(ASSETS, "models", "item")

CLEAR = (0, 0, 0, 0)
FUR = (214, 204, 184, 255)
FUR_DARK = (150, 128, 100, 255)
WHITE = (240, 244, 250, 255)
BLACK = (22, 22, 26, 255)
RED = (200, 30, 30, 255)
BONE = (232, 226, 206, 255)
GRAY = (122, 128, 136, 255)
GRAY_DARK = (92, 96, 104, 255)
PARKA_BLUE = (38, 78, 150, 255)
PARKA_LIGHT = (120, 170, 220, 255)
NAVY = (24, 38, 84, 255)
NORTH_BLUE = (20, 34, 78, 255)
TUNIC_BLUE = (60, 92, 152, 255)
WOLF_FUR = (112, 122, 142, 255)
WOLF_FUR_DARK = (80, 88, 106, 255)
WOLF_EYE = (236, 200, 60, 255)
ARMOR_BLUE = (32, 62, 124, 255)
LEAF = (70, 122, 40, 255)
LEAF_VEIN = (44, 86, 26, 255)
WOOD = (122, 86, 50, 255)
WOOD_DARK = (92, 62, 34, 255)
WRAP_TAN = (176, 150, 104, 255)
WRAP_GREEN = (84, 110, 60, 255)
CLOTH_BROWN = (104, 80, 52, 255)

PIECES = ("helmet", "chestplate", "leggings", "boots")
SETS = ("water_tribe_parka", "southern_warrior", "wolf_armor", "northern_water_warrior", "foggy_swamp")


# --- HumanoidModel UV layout ------------------------------------------------------------
def box(u, v, w, h, d):
    """Face rectangles (x, y, width, height) of a vanilla model box at texOffs (u, v)."""
    return {
        "top": (u + d, v, w, d),
        "bottom": (u + d + w, v, w, d),
        "right": (u, v + d, d, h),
        "front": (u + d, v + d, w, h),
        "left": (u + d + w, v + d, d, h),
        "back": (u + d + w + d, v + d, w, h),
    }


HEAD = box(0, 0, 8, 8, 8)
HAT = box(32, 0, 8, 8, 8)
BODY = box(16, 16, 8, 12, 4)
ARM = box(40, 16, 4, 12, 4)
LEG = box(0, 16, 4, 12, 4)
SIDES = ("front", "back", "left", "right")


def fill(img, face, color, rows=None, cols=None):
    x0, y0, w, h = face
    for y in range(h):
        if rows is not None and y not in rows:
            continue
        for x in range(w):
            if cols is not None and x not in cols:
                continue
            img.putpixel((x0 + x, y0 + y), color)


def dot(img, face, x, y, color):
    x0, y0, _, _ = face
    img.putpixel((x0 + x, y0 + y), color)


def px(img, face, x, y):
    x0, y0, _, _ = face
    return img.getpixel((x0 + x, y0 + y))


def sheet():
    return Image.new("RGBA", (64, 32), CLEAR)


def wave(img, face, top, crest, trough):
    """A wave band: crest pixels in a travelling sine, trough colour beneath (canon wave design)."""
    offsets = (1, 0, 0, 1, 2, 2, 1, 0)
    _, _, w, _ = face
    for x in range(w):
        dy = offsets[x % len(offsets)]
        dot(img, face, x, top + dy, crest)
        for y in range(top + dy + 1, top + 3):
            dot(img, face, x, y, trough)


# --- the five sets -----------------------------------------------------------------------
def water_tribe_parka():
    l1, l2 = sheet(), sheet()
    # Hood: blue over top, back and sides; the front is a fur ring around an open face.
    for f in ("top", "back", "left", "right"):
        fill(l1, HEAD[f], PARKA_BLUE)
    fill(l1, HEAD["front"], FUR, rows=[0])
    fill(l1, HEAD["front"], FUR, cols=[0, 7])
    fill(l1, HAT["front"], FUR, rows=[0])
    fill(l1, HAT["front"], FUR, cols=[0, 7])
    fill(l1, HAT["top"], FUR_DARK, rows=[7])
    # Coat: blue, fur collar, string-like fur hangings from the collar, wave design across the chest.
    for f in ("front", "back", "left", "right", "top"):
        fill(l1, BODY[f], PARKA_BLUE)
    for f in SIDES:
        fill(l1, BODY[f], FUR, rows=[0, 1])
    fill(l1, BODY["front"], FUR, rows=[2, 3], cols=[2, 5])
    wave(l1, BODY["front"], 6, WHITE, PARKA_LIGHT)
    wave(l1, BODY["back"], 6, WHITE, PARKA_LIGHT)
    fill(l1, BODY["front"], FUR, rows=[11])
    # Sleeves with fur cuffs.
    for f in ("front", "back", "left", "right", "top"):
        fill(l1, ARM[f], PARKA_BLUE)
    for f in SIDES:
        fill(l1, ARM[f], FUR, rows=[10, 11])
    # Mukluks (boots, layer 1 legs): fur boots with a pale fur rim.
    for f in SIDES:
        fill(l1, LEG[f], FUR_DARK, rows=range(6, 12))
        fill(l1, LEG[f], FUR, rows=[6])
    fill(l1, LEG["bottom"], FUR_DARK)
    # Fur-trimmed leggings (layer 2): dark blue, fur trim at the hem.
    for f in SIDES:
        fill(l2, BODY[f], NAVY, rows=range(8, 12))
        fill(l2, LEG[f], NAVY)
        fill(l2, LEG[f], FUR, rows=[9])
    return l1, l2


def southern_warrior():
    l1, l2 = sheet(), sheet()
    # Face paint only: black band around the eyes, white brows and white cheek stripes in a
    # wolf-like pattern. Eye pixels (row 4, cols 1-2 and 5-6) stay clear so the eyes show.
    face = HEAD["front"]
    fill(l1, face, WHITE, rows=[2], cols=[1, 2, 5, 6])
    fill(l1, face, BLACK, rows=[3, 5])
    fill(l1, face, BLACK, rows=[4], cols=[0, 3, 4, 7])
    for (x, y) in ((0, 5), (7, 5), (0, 6), (7, 6), (1, 6), (6, 6)):
        dot(l1, face, x, y, WHITE)
    # Tunic and gray bracers, each bracer marked with a small white circle.
    for f in ("front", "back", "left", "right", "top"):
        fill(l1, BODY[f], TUNIC_BLUE)
        fill(l1, ARM[f], TUNIC_BLUE)
    for f in SIDES:
        fill(l1, ARM[f], GRAY, rows=range(6, 12))
    for (x, y) in ((1, 8), (2, 8), (1, 9), (2, 9)):
        dot(l1, ARM["front"], x, y, WHITE)
        dot(l1, ARM["back"], x, y, WHITE)
    # Greaves (boots): gray with the white circle.
    for f in SIDES:
        fill(l1, LEG[f], GRAY, rows=range(4, 12))
    for (x, y) in ((1, 7), (2, 7), (1, 8), (2, 8)):
        dot(l1, LEG["front"], x, y, WHITE)
    # Leggings (layer 2).
    for f in SIDES:
        fill(l2, BODY[f], NAVY, rows=range(8, 12))
        fill(l2, LEG[f], NAVY, rows=range(0, 8))
    return l1, l2


def wolf_armor():
    l1, l2 = sheet(), sheet()
    # Wolf-head helmet: fur over top, back and sides with darker streaks; a fur brow on the face.
    for f in ("top", "back", "left", "right"):
        fill(l1, HEAD[f], WOLF_FUR)
        fill(l1, HEAD[f], WOLF_FUR_DARK, cols=[1, 4, 6])
    fill(l1, HEAD["front"], WOLF_FUR, rows=[0, 1])
    # The wolf's face sits above the wearer's brow on the hat layer: ears, eyes, muzzle, nose.
    hat = HAT["front"]
    fill(l1, hat, WOLF_FUR, rows=[0, 1, 2, 3])
    fill(l1, hat, WHITE, rows=[2, 3], cols=[2, 3, 4, 5])
    dot(l1, hat, 2, 1, WOLF_EYE)
    dot(l1, hat, 5, 1, WOLF_EYE)
    dot(l1, hat, 3, 3, BLACK)
    dot(l1, hat, 4, 3, BLACK)
    fill(l1, HAT["top"], WOLF_FUR)
    for (x, y) in ((0, 6), (1, 7), (0, 7), (7, 6), (6, 7), (7, 7)):
        dot(l1, HAT["top"], x, y, WOLF_FUR_DARK)  # ears at the front corners
    # Cuirass with bone-white trim, bracers with bone trim.
    for f in ("front", "back", "left", "right", "top"):
        fill(l1, BODY[f], ARMOR_BLUE)
        fill(l1, ARM[f], ARMOR_BLUE)
    fill(l1, BODY["front"], BONE, rows=[0, 11])
    fill(l1, BODY["front"], BONE, cols=[0, 7])
    for f in SIDES:
        fill(l1, ARM[f], BONE, rows=[5, 11])
    # Greaves with bone trim.
    for f in SIDES:
        fill(l1, LEG[f], ARMOR_BLUE, rows=range(4, 12))
        fill(l1, LEG[f], BONE, rows=[4])
    for f in SIDES:
        fill(l2, BODY[f], NAVY, rows=range(8, 12))
        fill(l2, LEG[f], NAVY, rows=range(0, 8))
    return l1, l2


def northern_water_warrior():
    l1, l2 = sheet(), sheet()
    # Hood over the head; mask over the mouth; black-and-white paint; three red forehead lines.
    for f in ("top", "back", "left", "right"):
        fill(l1, HEAD[f], NORTH_BLUE)
    face = HEAD["front"]
    fill(l1, face, NORTH_BLUE, rows=[0])
    fill(l1, face, WHITE, rows=[1, 2])
    for x in (2, 4, 6):
        dot(l1, face, x, 1, RED)
        dot(l1, face, x, 2, RED)
    fill(l1, face, BLACK, rows=[3])
    fill(l1, face, BLACK, rows=[4], cols=[0, 3, 4, 7])
    fill(l1, face, NORTH_BLUE, rows=[5, 6, 7])  # the face mask covering the mouth
    fill(l1, HAT["front"], NORTH_BLUE, rows=[0])
    fill(l1, HAT["front"], NORTH_BLUE, cols=[0, 7])
    fill(l1, HAT["top"], NORTH_BLUE)
    # Coat: dark blue, white fur collar, pale wave trim at the hem.
    for f in ("front", "back", "left", "right", "top"):
        fill(l1, BODY[f], NORTH_BLUE)
        fill(l1, ARM[f], NORTH_BLUE)
    for f in SIDES:
        fill(l1, BODY[f], FUR, rows=[0])
    wave(l1, BODY["front"], 9, PARKA_LIGHT, NORTH_BLUE)
    for f in SIDES:
        fill(l1, LEG[f], FUR_DARK, rows=range(7, 12))
    for f in SIDES:
        fill(l2, BODY[f], NAVY, rows=range(8, 12))
        fill(l2, LEG[f], NAVY)
    return l1, l2


def foggy_swamp():
    l1, l2 = sheet(), sheet()
    # Single giant leaf hat on the hat layer: the whole top is leaf, with a vein; brim droops.
    fill(l1, HAT["top"], LEAF)
    for i in range(8):
        dot(l1, HAT["top"], i, 7 - i, LEAF_VEIN)
    for f in SIDES:
        fill(l1, HAT[f], LEAF, rows=[0])
    for x in (0, 2, 4, 6):
        dot(l1, HAT["front"], x, 1, LEAF)
    # Bare chest: only a simple wooden chest guard and wooden arm guards, green armbands.
    fill(l1, BODY["front"], WOOD, rows=range(2, 8), cols=range(2, 6))
    fill(l1, BODY["front"], WOOD_DARK, rows=[4], cols=range(2, 6))
    fill(l1, BODY["back"], WOOD, rows=range(2, 5), cols=range(2, 6))
    for f in SIDES:
        fill(l1, ARM[f], WRAP_GREEN, rows=[3])
        fill(l1, ARM[f], WOOD, rows=range(5, 10))
    # Shin wrappings (boots slot); feet stay bare (rows 10-11 clear).
    for f in SIDES:
        for y in range(4, 10):
            fill(l1, LEG[f], WRAP_TAN if y % 2 == 0 else WRAP_GREEN, rows=[y])
    # Loincloth (leggings, layer 2).
    fill(l2, BODY["front"], CLOTH_BROWN, rows=range(9, 12), cols=range(1, 7))
    fill(l2, BODY["back"], CLOTH_BROWN, rows=range(9, 12), cols=range(1, 7))
    fill(l2, LEG["front"], CLOTH_BROWN, rows=[0, 1, 2], cols=[1, 2])
    return l1, l2


PAINTERS = {
    "water_tribe_parka": water_tribe_parka,
    "southern_warrior": southern_warrior,
    "wolf_armor": wolf_armor,
    "northern_water_warrior": northern_water_warrior,
    "foggy_swamp": foggy_swamp,
}

# Inventory icon palette per set: (main, trim)
ICON_COLORS = {
    "water_tribe_parka": (PARKA_BLUE, FUR),
    "southern_warrior": (GRAY, WHITE),
    "wolf_armor": (ARMOR_BLUE, BONE),
    "northern_water_warrior": (NORTH_BLUE, WHITE),
    "foggy_swamp": (WOOD, LEAF),
}


def icon(set_name, piece):
    main, trim = ICON_COLORS[set_name]
    img = Image.new("RGBA", (16, 16), CLEAR)

    def rect(x0, y0, x1, y1, c):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                img.putpixel((x, y), c)

    if piece == "helmet":
        if set_name == "foggy_swamp":
            rect(1, 6, 14, 9, LEAF)
            for i in range(1, 15):
                img.putpixel((i, 7), LEAF_VEIN)
        elif set_name == "southern_warrior":
            rect(3, 3, 12, 12, (0, 0, 0, 0))
            rect(3, 6, 12, 7, BLACK)
            rect(4, 5, 5, 5, WHITE)
            rect(10, 5, 11, 5, WHITE)
            rect(3, 9, 3, 10, WHITE)
            rect(12, 9, 12, 10, WHITE)
        else:
            rect(3, 2, 12, 11, main)
            rect(5, 6, 10, 11, CLEAR)
            if set_name == "northern_water_warrior":
                rect(5, 4, 10, 5, WHITE)
                for x in (6, 8, 10):
                    rect(x, 4, x, 5, RED)
                rect(5, 9, 10, 11, main)
            if set_name == "wolf_armor":
                rect(3, 0, 4, 1, WOLF_FUR_DARK)
                rect(11, 0, 12, 1, WOLF_FUR_DARK)
                img.putpixel((5, 4), WOLF_EYE)
                img.putpixel((10, 4), WOLF_EYE)
                rect(6, 4, 9, 5, WHITE)
                rect(7, 5, 8, 5, BLACK)
            if set_name == "water_tribe_parka":
                rect(4, 5, 11, 5, trim)
                rect(4, 5, 4, 11, trim)
                rect(11, 5, 11, 11, trim)
    elif piece == "chestplate":
        if set_name == "foggy_swamp":
            rect(5, 3, 10, 10, WOOD)
            rect(5, 6, 10, 6, WOOD_DARK)
            rect(1, 4, 3, 8, WOOD)
            rect(12, 4, 14, 8, WOOD)
        else:
            rect(2, 1, 13, 13, main)
            rect(2, 1, 13, 2, trim)
            if set_name == "water_tribe_parka":
                for x, dy in zip(range(2, 14), (1, 0, 0, 1, 2, 2, 1, 0, 0, 1, 2, 2)):
                    img.putpixel((x, 7 + dy), WHITE)
    elif piece == "leggings":
        color = CLOTH_BROWN if set_name == "foggy_swamp" else NAVY
        rect(3, 0, 12, 4, color)
        if set_name != "foggy_swamp":
            rect(3, 5, 7, 15, color)
            rect(8, 5, 12, 15, color)
            rect(3, 13, 12, 13, trim)
    else:
        if set_name == "foggy_swamp":
            for y in range(4, 12):
                c = WRAP_TAN if y % 2 == 0 else WRAP_GREEN
                rect(3, y, 6, y, c)
                rect(9, y, 12, y, c)
        else:
            color = FUR_DARK if set_name in ("water_tribe_parka", "northern_water_warrior") else main
            rect(3, 7, 6, 15, color)
            rect(9, 7, 12, 15, color)
            rect(3, 7, 6, 7, trim)
            rect(9, 7, 12, 7, trim)
            if set_name == "southern_warrior":
                img.putpixel((4, 10), WHITE)
                img.putpixel((10, 10), WHITE)
    return img


def write_model(name):
    os.makedirs(MODELS, exist_ok=True)
    with open(os.path.join(MODELS, name + ".json"), "w", encoding="utf-8", newline="\n") as fh:
        json.dump({"parent": "minecraft:item/generated",
                   "textures": {"layer0": "avatarbending:item/" + name}}, fh, indent=2)
        fh.write("\n")


def generate():
    os.makedirs(TEX_ARMOR, exist_ok=True)
    os.makedirs(TEX_ITEM, exist_ok=True)
    for set_name in SETS:
        l1, l2 = PAINTERS[set_name]()
        l1.save(os.path.join(TEX_ARMOR, set_name + "_layer_1.png"))
        l2.save(os.path.join(TEX_ARMOR, set_name + "_layer_2.png"))
        for piece in PIECES:
            name = set_name + "_" + piece
            icon(set_name, piece).save(os.path.join(TEX_ITEM, name + ".png"))
            write_model(name)
    print("wrote %d armor sheets, %d icons and %d item models"
          % (len(SETS) * 2, len(SETS) * 4, len(SETS) * 4))


# --- canon detail checks -----------------------------------------------------------------
def load(set_name, layer):
    return Image.open(os.path.join(TEX_ARMOR, "%s_layer_%d.png" % (set_name, layer))).convert("RGBA")


def is_red(c):
    return c[3] > 0 and c[0] > 170 and c[1] < 70 and c[2] < 70


def is_white(c):
    return c[3] > 0 and min(c[0], c[1], c[2]) > 225


def check():
    failures = []

    def expect(ok, what):
        if not ok:
            failures.append(what)

    for set_name in SETS:
        for layer in (1, 2):
            img = load(set_name, layer)
            expect(img.size == (64, 32), "%s layer %d is not 64x32" % (set_name, layer))
        for piece in PIECES:
            path = os.path.join(TEX_ITEM, "%s_%s.png" % (set_name, piece))
            expect(os.path.isfile(path), "missing icon " + path)
            expect(os.path.isfile(os.path.join(MODELS, "%s_%s.json" % (set_name, piece))),
                   "missing model for %s_%s" % (set_name, piece))

    north = load("northern_water_warrior", 1)
    reds = [(x, y) for y in (1, 2) for x in range(8) if is_red(px(north, HEAD["front"], x, y))]
    expect(len(reds) == 6 and sorted({x for x, _ in reds}) == [2, 4, 6],
           "northern warrior: expected three red forehead lines at cols 2/4/6, got %s" % reds)
    expect(all(px(north, HEAD["front"], x, 6)[3] > 0 for x in range(8)),
           "northern warrior: the face mask must cover the mouth row")

    wolf = load("wolf_armor", 1)
    expect(px(wolf, HAT["front"], 2, 1) == WOLF_EYE and px(wolf, HAT["front"], 5, 1) == WOLF_EYE,
           "wolf armor: the wolf-head helmet needs two eyes on the hat layer")
    expect(px(wolf, HAT["front"], 3, 3) == BLACK, "wolf armor: the wolf-head helmet needs a nose")
    expect(px(wolf, HAT["front"], 1, 5)[3] == 0, "wolf armor: the wearer's face must stay visible")

    parka = load("water_tribe_parka", 1)
    crest = [x for x in range(8) for y in range(6, 9) if is_white(px(parka, BODY["front"], x, y))]
    expect(len(crest) >= 8, "parka: the wave design must cross the whole chest (got %d px)" % len(crest))
    expect(px(parka, HEAD["front"], 3, 4)[3] == 0, "parka: the hood must leave the face open")
    expect(px(parka, BODY["front"], 2, 2) == FUR and px(parka, BODY["front"], 5, 3) == FUR,
           "parka: string-like fur hangings from the collar are missing")

    swamp = load("foggy_swamp", 1)
    leaf = sum(1 for x in range(8) for y in range(8) if px(swamp, HAT["top"], x, y)[3] > 0)
    expect(leaf == 64, "foggy swamp: the giant leaf must cover the whole hat top (got %d)" % leaf)
    expect(px(swamp, BODY["front"], 0, 6)[3] == 0, "foggy swamp: the chest must be bare beside the guard")
    expect(px(swamp, LEG["front"], 1, 11)[3] == 0, "foggy swamp: the feet must be bare")

    south = load("southern_warrior", 1)
    expect(is_white(px(south, ARM["front"], 1, 8)), "southern warrior: bracer white circle missing")
    expect(is_white(px(south, LEG["front"], 1, 7)), "southern warrior: greave white circle missing")
    expect(px(south, HEAD["front"], 1, 4)[3] == 0 and px(south, HEAD["front"], 0, 4) == BLACK,
           "southern warrior: wolf-pattern paint must frame the (clear) eyes")

    if failures:
        for f in failures:
            print("FAIL:", f)
        sys.exit(1)
    print("armor canon checks passed (%d sets)" % len(SETS))


if __name__ == "__main__":
    if "--check" in sys.argv:
        check()
    else:
        generate()
```

- [ ] **Step 2: Run the check before generating — it must fail**

Run: `python build_scripts/water/generate_water_armor_textures.py --check`
Expected: exits non-zero with `FileNotFoundError` (no sheets written yet).

- [ ] **Step 3: Generate, then check**

Run: `python build_scripts/water/generate_water_armor_textures.py`
Expected: `wrote 10 armor sheets, 20 icons and 20 item models`
Run: `python build_scripts/water/generate_water_armor_textures.py --check`
Expected: `armor canon checks passed (5 sets)`

- [ ] **Step 4: Prove the check can fail**

In `northern_water_warrior()` change `for x in (2, 4, 6):` to `for x in (2, 4):`, regenerate,
run `--check`: expect `FAIL: northern warrior: expected three red forehead lines ...` and exit
code 1. Restore, regenerate, `--check` passes. Repeat once with `wolf_armor()`: delete the
line `dot(l1, hat, 5, 1, WOLF_EYE)` → `FAIL: wolf armor: the wolf-head helmet needs two eyes`;
restore and regenerate.

- [ ] **Step 5: Look at the sheets (no GUI needed)**

Write a 8x-scaled contact sheet to the scratchpad and open it with the Read tool (image view):

```bash
python -c "
from PIL import Image
d='src/main/resources/assets/avatarbending/textures/models/armor'
sets=['water_tribe_parka','southern_warrior','wolf_armor','northern_water_warrior','foggy_swamp']
out=Image.new('RGBA',(1034,1320),(255,0,255,255))
for i,s in enumerate(sets):
  for l in (1,2):
    im=Image.open(f'{d}/{s}_layer_{l}.png').resize((512,256),Image.NEAREST)
    out.paste(im,((l-1)*522,i*264),im)
out.save('C:/Users/alonl/AppData/Local/Temp/water_armor_contact.png')
"
```

Confirm by eye: parka hood ring + chest wave; Southern face paint and white circles; the wolf
face (two yellow eyes, white muzzle, black nose) on the hat front; three red lines on the
Northern forehead above the black eye band and the blue mouth mask; the Foggy Swamp leaf
covering the whole hat top and wrappings on the shins with bare feet. Note what you saw in the
task report.

- [ ] **Step 6: Build and check the client log**

Run: BUILD (expected BUILD SUCCESSFUL). Then run the client headless-log check:
`python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew runClient --console=plain`
and stop it once the title screen log line `Sound engine started` appears (close the game
window through the normal quit if one opens; never script input). Search
`run/logs/latest.log` for `avatarbending` together with `Missing` or `Unable to load model`:
expected none for any `*_helmet|_chestplate|_leggings|_boots` model or texture.

- [ ] **Step 7: Commit**

```bash
git add build_scripts/water/generate_water_armor_textures.py \
        src/main/resources/assets/avatarbending/textures/models/armor \
        src/main/resources/assets/avatarbending/textures/item/water_tribe_parka_*.png \
        src/main/resources/assets/avatarbending/textures/item/southern_warrior_*.png \
        src/main/resources/assets/avatarbending/textures/item/wolf_armor_*.png \
        src/main/resources/assets/avatarbending/textures/item/northern_water_warrior_*.png \
        src/main/resources/assets/avatarbending/textures/item/foggy_swamp_*.png \
        src/main/resources/assets/avatarbending/models/item/water_tribe_parka_*.json \
        src/main/resources/assets/avatarbending/models/item/southern_warrior_*.json \
        src/main/resources/assets/avatarbending/models/item/wolf_armor_*.json \
        src/main/resources/assets/avatarbending/models/item/northern_water_warrior_*.json \
        src/main/resources/assets/avatarbending/models/item/foggy_swamp_*.json
git commit -m "feat(water-armor): paint the five armor sets with their canon details and a pixel check

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 4: Bone-headed spear and the functional notched wolf shield

Water spec 4: "a **hexagonal blue shield rimmed in white bone-like material, notched on each
side to fit a spear through** ... The shield notch is modelled and functional — spear and
shield can be held together without the shield blocking the thrust." Spec 5: the
**bone-headed spear** (wooden haft, bone head) is the shared Northern/Southern weapon.

Vanilla consumes the attack key while an item is in use, so a player literally cannot swing
while blocking. The notch is therefore implemented on the server where the block happens:
Forge posts `ShieldBlockEvent` when a shield stops a hit; if the blocker is raising the wolf
shield **and** holds the bone-headed spear in the main hand, the spear thrusts through the
notch into the attacker (reach 3.5 blocks, 5 damage, 1 s spear cooldown). A vanilla shield
with a spear, or the wolf shield without one, does nothing extra. See the ruling in the
"Rulings" section.

The model is a real hexagon: the plate is built from stepped cuboids with a two-pixel notch cut
into each side at mid-height. Its coordinates are derived from the vanilla shield so the
vanilla `shield.json` display transforms apply unchanged: `ShieldModel.createLayer` builds the
plate `addBox(-6,-11,-2, 12,22,1)` and handle `addBox(-1,-3,-1, 2,6,6)`, and
`BlockEntityWithoutLevelRenderer` renders it after `poseStack.scale(1,-1,-1)` (both verified in
the jar), so a JSON element at `(x, -y, -z)` occupies the same place: plate `[-6,-11,1]..[6,11,2]`,
handle `[-1,-3,-5]..[1,3,1]`.

**Files:**
- Create: `src/main/java/com/avatarbending/item/water/WaterToolTiers.java`
- Create: `src/main/java/com/avatarbending/item/water/WaterMeleeItem.java`
- Create: `src/main/java/com/avatarbending/item/water/BoneSpearItem.java`
- Create: `src/main/java/com/avatarbending/item/water/WolfShieldItem.java`
- Create: `src/main/java/com/avatarbending/item/water/WolfShieldEvents.java`
- Create or modify: `src/main/java/com/avatarbending/client/water/WaterClientSetup.java`
- Modify: `src/main/java/com/avatarbending/registry/WaterItems.java`
- Create: `src/main/resources/assets/avatarbending/models/item/wolf_shield.json`
- Create: `src/main/resources/assets/avatarbending/models/item/wolf_shield_blocking.json`
- Modify: `src/main/resources/assets/avatarbending/lang/en_us.json`
- Test: `src/main/java/com/avatarbending/gametest/water/WolfShieldGameTests.java`

**Interfaces:**
- Consumes: `WaterSoundCatalog.WOLF_SHIELD_THRUST`, `WaterSoundPlayer.play(Entity, String)`
  (Task 1); `WaterGameTestSupport` (Task 2).
- Produces:
  - `enum WaterToolTiers implements Tier { BONE, WHALE_TOOTH }`.
  - `WaterMeleeItem(Tier, float attackDamage, float attackSpeed, Properties)`.
  - `BoneSpearItem` (`THRUST_DAMAGE = 5.0f`); `WolfShieldItem` (`ShieldItem`).
  - `WolfShieldEvents.counterThrust(LivingEntity blocker, DamageSource source)` → `boolean`
    (`REACH = 3.5`, `COOLDOWN_TICKS = 20`).
  - `WaterItems.BONE_SPEAR`, `WaterItems.WOLF_SHIELD` (`RegistryObject<Item>`), ids
    `bone_spear`, `wolf_shield`.
  - `client/water/WaterClientSetup` (client, MOD bus) with `onClientSetup(FMLClientSetupEvent)`
    registering the `minecraft:blocking` item property for the wolf shield. Later tasks add
    `registerRenderers` and `addLayers` to this same class.
  - Model texture `avatarbending:item/wolf_shield_model` (painted in Task 13).

- [ ] **Step 1: Write the failing GameTests**

`src/main/java/com/avatarbending/gametest/water/WolfShieldGameTests.java`:

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.registry.WaterItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Water spec 4: the wolf shield's notch lets the bone-headed spear strike while the shield is
 * raised. Drives the real Forge path: ForgeHooks.onShieldBlock posts ShieldBlockEvent on the
 * Forge bus, exactly as LivingEntity#hurt does when a shield stops a hit.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WolfShieldGameTests {
    private WolfShieldGameTests() {}

    private static float blockOnce(GameTestHelper helper, ItemStack mainHand, ItemStack offHand, String name) {
        WaterGameTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer player = WaterGameTestSupport.player(helper, name, 2, 1, 2, 0f, 0f);
        player.setItemInHand(InteractionHand.MAIN_HAND, mainHand);
        player.setItemInHand(InteractionHand.OFF_HAND, offHand);
        player.startUsingItem(InteractionHand.OFF_HAND);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 4));
        float before = zombie.getHealth();
        ForgeHooks.onShieldBlock(player, zombie.damageSources().mobAttack(zombie), 4.0f);
        return before - zombie.getHealth();
    }

    @GameTest(template = "empty")
    public static void spearThrustsThroughTheNotchWhileBlocking(GameTestHelper helper) {
        float dealt = blockOnce(helper, new ItemStack(WaterItems.BONE_SPEAR.get()),
                new ItemStack(WaterItems.WOLF_SHIELD.get()), "wt-shield1");
        helper.assertTrue(dealt > 0f, "a blocked hit must be answered by a spear thrust through the notch");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wolfShieldWithoutSpearDoesNotThrust(GameTestHelper helper) {
        float dealt = blockOnce(helper, ItemStack.EMPTY, new ItemStack(WaterItems.WOLF_SHIELD.get()), "wt-shield2");
        helper.assertTrue(dealt == 0f, "no spear, no thrust (dealt " + dealt + ")");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void vanillaShieldHasNoNotch(GameTestHelper helper) {
        float dealt = blockOnce(helper, new ItemStack(WaterItems.BONE_SPEAR.get()), new ItemStack(Items.SHIELD), "wt-shield3");
        helper.assertTrue(dealt == 0f, "a vanilla shield blocks the thrust (dealt " + dealt + ")");
        helper.succeed();
    }
}
```

- [ ] **Step 2: Run to verify it fails**

Run: GAMETEST. Expected: compilation FAILS on `WaterItems.BONE_SPEAR` / `WOLF_SHIELD`.

- [ ] **Step 3: Tiers and the melee base class**

`src/main/java/com/avatarbending/item/water/WaterToolTiers.java`:

```java
package com.avatarbending.item.water;

import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;

/** Water Tribe weapon materials (water spec 5): bone, and the harder whale tooth. */
public enum WaterToolTiers implements Tier {
    BONE(180, 4.0f, 1.0f, 1, 14),
    WHALE_TOOTH(320, 5.0f, 2.0f, 2, 12);

    private final int uses;
    private final float speed;
    private final float damageBonus;
    private final int level;
    private final int enchantmentValue;

    WaterToolTiers(int uses, float speed, float damageBonus, int level, int enchantmentValue) {
        this.uses = uses;
        this.speed = speed;
        this.damageBonus = damageBonus;
        this.level = level;
        this.enchantmentValue = enchantmentValue;
    }

    @Override public int getUses() { return uses; }
    @Override public float getSpeed() { return speed; }
    @Override public float getAttackDamageBonus() { return damageBonus; }
    @Override public int getLevel() { return level; }
    @Override public int getEnchantmentValue() { return enchantmentValue; }
    @Override public Ingredient getRepairIngredient() { return Ingredient.of(Items.BONE); }
}
```

`src/main/java/com/avatarbending/item/water/WaterMeleeItem.java`:

```java
package com.avatarbending.item.water;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TieredItem;

/** A melee weapon whose damage/speed do not follow vanilla sword or axe formulas. */
public class WaterMeleeItem extends TieredItem {
    private final Multimap<Attribute, AttributeModifier> modifiers;

    public WaterMeleeItem(Tier tier, float attackDamage, float attackSpeed, Properties properties) {
        super(tier, properties); // TieredItem sets the durability from the tier
        this.modifiers = ImmutableMultimap.<Attribute, AttributeModifier>builder()
                .put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID,
                        "Weapon modifier", attackDamage + tier.getAttackDamageBonus(), AttributeModifier.Operation.ADDITION))
                .put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID,
                        "Weapon modifier", attackSpeed, AttributeModifier.Operation.ADDITION))
                .build();
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND ? modifiers : super.getDefaultAttributeModifiers(slot);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(1, attacker, e -> e.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        return true;
    }
}
```

`src/main/java/com/avatarbending/item/water/BoneSpearItem.java`:

```java
package com.avatarbending.item.water;

import net.minecraft.world.item.Tier;

/**
 * The bone-headed spear: wooden haft, bone head; the shared Northern and Southern warrior
 * weapon, used for fishing as well as war (water spec 5). Its thrust passes through the wolf
 * shield's notch (see {@link WolfShieldEvents}).
 */
public class BoneSpearItem extends WaterMeleeItem {
    public static final float THRUST_DAMAGE = 5.0f;

    public BoneSpearItem(Tier tier, Properties properties) {
        super(tier, 4.0f, -2.6f, properties);
    }
}
```

- [ ] **Step 4: The shield and its notch**

`src/main/java/com/avatarbending/item/water/WolfShieldItem.java`:

```java
package com.avatarbending.item.water;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;

/**
 * The Water Tribe wolf armor shield (water spec 4): hexagonal, blue, rimmed in white bone-like
 * material, notched on each side to fit a spear through. Blocks like a vanilla shield (it
 * inherits ShieldItem's SHIELD_BLOCK tool action); the notch is {@link WolfShieldEvents}.
 */
public class WolfShieldItem extends ShieldItem {
    public WolfShieldItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isValidRepairItem(ItemStack shield, ItemStack repair) {
        return repair.is(Items.BONE);
    }
}
```

`src/main/java/com/avatarbending/item/water/WolfShieldEvents.java`:

```java
package com.avatarbending.item.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.water.WaterSoundCatalog;
import com.avatarbending.sound.water.WaterSoundPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The functional notch of the wolf shield (water spec 4): while the shield is raised and the
 * bone-headed spear is in the main hand, every blocked melee hit is answered by a spear thrust
 * through the notch. Server side only.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class WolfShieldEvents {
    public static final double REACH = 3.5;
    public static final int COOLDOWN_TICKS = 20;

    private WolfShieldEvents() {}

    @SubscribeEvent
    public static void onShieldBlock(ShieldBlockEvent event) {
        counterThrust(event.getEntity(), event.getDamageSource());
    }

    public static boolean counterThrust(LivingEntity blocker, DamageSource source) {
        if (blocker.level().isClientSide) return false;
        if (!(blocker.getUseItem().getItem() instanceof WolfShieldItem)) return false;
        ItemStack spear = blocker.getMainHandItem();
        if (!(spear.getItem() instanceof BoneSpearItem)) return false;
        if (!(source.getEntity() instanceof LivingEntity attacker) || attacker == blocker) return false;
        if (attacker.distanceToSqr(blocker) > REACH * REACH) return false;
        if (blocker instanceof Player player && player.getCooldowns().isOnCooldown(spear.getItem())) return false;

        DamageSource thrust = blocker instanceof Player player
                ? blocker.damageSources().playerAttack(player)
                : blocker.damageSources().mobAttack(blocker);
        boolean hit = attacker.hurt(thrust, BoneSpearItem.THRUST_DAMAGE);
        if (hit) {
            if (blocker instanceof Player player) player.getCooldowns().addCooldown(spear.getItem(), COOLDOWN_TICKS);
            spear.hurtAndBreak(1, blocker, e -> e.broadcastBreakEvent(InteractionHand.MAIN_HAND));
            WaterSoundPlayer.play(blocker, WaterSoundCatalog.WOLF_SHIELD_THRUST);
        }
        return hit;
    }
}
```

- [ ] **Step 5: Register both items**

Append to `WaterItems.java` (imports `com.avatarbending.item.water.BoneSpearItem`,
`com.avatarbending.item.water.WolfShieldItem`, `com.avatarbending.item.water.WaterToolTiers`):

```java
    // ---- Plan B Task 4: bone-headed spear and the notched wolf shield (water spec 4, 5) ----
    public static final RegistryObject<Item> BONE_SPEAR = ITEMS.register("bone_spear",
            () -> new BoneSpearItem(WaterToolTiers.BONE, new Item.Properties()));
    public static final RegistryObject<Item> WOLF_SHIELD = ITEMS.register("wolf_shield",
            () -> new WolfShieldItem(new Item.Properties().durability(420)));
```

- [ ] **Step 6: The hexagonal notched model and its blocking pose**

`src/main/resources/assets/avatarbending/models/item/wolf_shield.json` (display values copied
from vanilla `assets/minecraft/models/item/shield.json` in the 1.20.1 client jar; every face
samples `avatarbending:item/wolf_shield_model`, whose pixel (0,0) is bone white for the rim):

```json
{
  "gui_light": "front",
  "textures": {
    "face": "avatarbending:item/wolf_shield_model",
    "particle": "avatarbending:item/wolf_shield_model"
  },
  "elements": [
    { "from": [-6, 1, 1], "to": [6, 5, 2],
      "faces": { "south": {"uv": [2, 4.36, 14, 7.27], "texture": "#face"},
                 "north": {"uv": [2, 4.36, 14, 7.27], "texture": "#face"},
                 "east": {"uv": [0, 0, 1, 1], "texture": "#face"},
                 "west": {"uv": [0, 0, 1, 1], "texture": "#face"},
                 "up": {"uv": [0, 0, 1, 1], "texture": "#face"} } },
    { "from": [-4, -1, 1], "to": [4, 1, 2],
      "faces": { "south": {"uv": [4, 7.27, 12, 8.73], "texture": "#face"},
                 "north": {"uv": [4, 7.27, 12, 8.73], "texture": "#face"},
                 "east": {"uv": [0, 0, 1, 1], "texture": "#face"},
                 "west": {"uv": [0, 0, 1, 1], "texture": "#face"} } },
    { "from": [-6, -5, 1], "to": [6, -1, 2],
      "faces": { "south": {"uv": [2, 8.73, 14, 11.64], "texture": "#face"},
                 "north": {"uv": [2, 8.73, 14, 11.64], "texture": "#face"},
                 "east": {"uv": [0, 0, 1, 1], "texture": "#face"},
                 "west": {"uv": [0, 0, 1, 1], "texture": "#face"},
                 "down": {"uv": [0, 0, 1, 1], "texture": "#face"} } },
    { "from": [-4.5, 5, 1], "to": [4.5, 8, 2],
      "faces": { "south": {"uv": [3.5, 2.18, 12.5, 4.36], "texture": "#face"},
                 "north": {"uv": [3.5, 2.18, 12.5, 4.36], "texture": "#face"},
                 "east": {"uv": [0, 0, 1, 1], "texture": "#face"},
                 "west": {"uv": [0, 0, 1, 1], "texture": "#face"},
                 "up": {"uv": [0, 0, 1, 1], "texture": "#face"} } },
    { "from": [-2.5, 8, 1], "to": [2.5, 10, 2],
      "faces": { "south": {"uv": [5.5, 0.73, 10.5, 2.18], "texture": "#face"},
                 "north": {"uv": [5.5, 0.73, 10.5, 2.18], "texture": "#face"},
                 "east": {"uv": [0, 0, 1, 1], "texture": "#face"},
                 "west": {"uv": [0, 0, 1, 1], "texture": "#face"},
                 "up": {"uv": [0, 0, 1, 1], "texture": "#face"} } },
    { "from": [-1, 10, 1], "to": [1, 11, 2],
      "faces": { "south": {"uv": [7, 0, 9, 0.73], "texture": "#face"},
                 "north": {"uv": [7, 0, 9, 0.73], "texture": "#face"},
                 "east": {"uv": [0, 0, 1, 1], "texture": "#face"},
                 "west": {"uv": [0, 0, 1, 1], "texture": "#face"},
                 "up": {"uv": [0, 0, 1, 1], "texture": "#face"} } },
    { "from": [-4.5, -8, 1], "to": [4.5, -5, 2],
      "faces": { "south": {"uv": [3.5, 11.64, 12.5, 13.82], "texture": "#face"},
                 "north": {"uv": [3.5, 11.64, 12.5, 13.82], "texture": "#face"},
                 "east": {"uv": [0, 0, 1, 1], "texture": "#face"},
                 "west": {"uv": [0, 0, 1, 1], "texture": "#face"},
                 "down": {"uv": [0, 0, 1, 1], "texture": "#face"} } },
    { "from": [-2.5, -10, 1], "to": [2.5, -8, 2],
      "faces": { "south": {"uv": [5.5, 13.82, 10.5, 15.27], "texture": "#face"},
                 "north": {"uv": [5.5, 13.82, 10.5, 15.27], "texture": "#face"},
                 "east": {"uv": [0, 0, 1, 1], "texture": "#face"},
                 "west": {"uv": [0, 0, 1, 1], "texture": "#face"},
                 "down": {"uv": [0, 0, 1, 1], "texture": "#face"} } },
    { "from": [-1, -11, 1], "to": [1, -10, 2],
      "faces": { "south": {"uv": [7, 15.27, 9, 16], "texture": "#face"},
                 "north": {"uv": [7, 15.27, 9, 16], "texture": "#face"},
                 "east": {"uv": [0, 0, 1, 1], "texture": "#face"},
                 "west": {"uv": [0, 0, 1, 1], "texture": "#face"},
                 "down": {"uv": [0, 0, 1, 1], "texture": "#face"} } },
    { "from": [-1, -3, -5], "to": [1, 3, 1],
      "faces": { "north": {"uv": [0, 0, 1, 1], "texture": "#face"},
                 "east": {"uv": [0, 0, 1, 1], "texture": "#face"},
                 "west": {"uv": [0, 0, 1, 1], "texture": "#face"},
                 "up": {"uv": [0, 0, 1, 1], "texture": "#face"},
                 "down": {"uv": [0, 0, 1, 1], "texture": "#face"} } }
  ],
  "display": {
    "thirdperson_righthand": { "rotation": [0, 90, 0], "translation": [10, 6, -4], "scale": [1, 1, 1] },
    "thirdperson_lefthand": { "rotation": [0, 90, 0], "translation": [10, 6, 12], "scale": [1, 1, 1] },
    "firstperson_righthand": { "rotation": [0, 180, 5], "translation": [-10, 2, -10], "scale": [1.25, 1.25, 1.25] },
    "firstperson_lefthand": { "rotation": [0, 180, 5], "translation": [10, 0, -10], "scale": [1.25, 1.25, 1.25] },
    "gui": { "rotation": [15, -25, -5], "translation": [2, 3, 0], "scale": [0.65, 0.65, 0.65] },
    "fixed": { "rotation": [0, 180, 0], "translation": [-4.5, 4.5, -5], "scale": [0.55, 0.55, 0.55] },
    "ground": { "rotation": [0, 0, 0], "translation": [2, 4, 2], "scale": [0.25, 0.25, 0.25] }
  },
  "overrides": [
    { "predicate": { "minecraft:blocking": 1 }, "model": "avatarbending:item/wolf_shield_blocking" }
  ]
}
```

Element order: upper body (full width), the waist between the two side notches (2 px in
from each edge — the spear slots), lower body, then the stepped upper and lower points of the
hexagon, then the handle in the vanilla handle's place. UVs map the plate's x∈[-6,6] to
u = x + 8 and y∈[-11,11] to v = (11 − y)·16/22, so the painted texture lies flat across the
hexagon; edge faces sample the bone-white pixel (0,0).

`src/main/resources/assets/avatarbending/models/item/wolf_shield_blocking.json` (vanilla
`shield_blocking.json` display values; elements inherited from the parent):

```json
{
  "parent": "avatarbending:item/wolf_shield",
  "gui_light": "front",
  "display": {
    "thirdperson_righthand": { "rotation": [45, 135, 0], "translation": [3.51, 11, -2], "scale": [1, 1, 1] },
    "thirdperson_lefthand": { "rotation": [45, 135, 0], "translation": [13.51, 3, 5], "scale": [1, 1, 1] },
    "firstperson_righthand": { "rotation": [0, 180, -5], "translation": [-15, 5, -11], "scale": [1.25, 1.25, 1.25] },
    "firstperson_lefthand": { "rotation": [0, 180, -5], "translation": [5, 5, -11], "scale": [1.25, 1.25, 1.25] },
    "gui": { "rotation": [15, -25, -5], "translation": [2, 3, 0], "scale": [0.65, 0.65, 0.65] }
  }
}
```

- [ ] **Step 7: Client setup — the blocking pose property**

If `src/main/java/com/avatarbending/client/water/WaterClientSetup.java` does not exist, create
it with the content below. If Plan A already created it, add the `onClientSetup` method and
imports to the existing class instead (keep everything already there).

```java
package com.avatarbending.client.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.registry.WaterItems;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only Water registrations: item properties, entity renderers, player layers. */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WaterClientSetup {
    private WaterClientSetup() {}

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() ->
                // Vanilla registers "blocking" only for Items.SHIELD; the wolf shield needs its own.
                ItemProperties.register(WaterItems.WOLF_SHIELD.get(), new ResourceLocation("blocking"),
                        (stack, level, entity, seed) ->
                                entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0f : 0.0f));
    }
}
```

- [ ] **Step 8: Lang**

```json
  "item.avatarbending.bone_spear": "Bone-Headed Spear",
  "item.avatarbending.wolf_shield": "Wolf Armor Shield"
```

- [ ] **Step 9: Run the GameTests to verify they pass**

Run: GAMETEST. Expected: all pass, including
`wolfshieldgametests.spearthruststhroughthenotchwhileblocking`,
`wolfshieldgametests.wolfshieldwithoutspeardoesnotthrust`,
`wolfshieldgametests.vanillashieldhasnonotch`.

- [ ] **Step 10: Prove the tests can fail**

1. Make `onShieldBlock` an empty method → `spearthruststhroughthenotchwhileblocking` FAILS. Restore.
2. Delete the line `if (!(spear.getItem() instanceof BoneSpearItem)) return false;` and replace
   `BoneSpearItem.THRUST_DAMAGE` with `5.0f` → `wolfshieldwithoutspeardoesnotthrust` FAILS
   (a fist "thrust" lands). Restore.
3. Delete `if (!(blocker.getUseItem().getItem() instanceof WolfShieldItem)) return false;` →
   `vanillashieldhasnonotch` FAILS. Restore.

- [ ] **Step 11: Commit**

```bash
git add src/main/java/com/avatarbending/item/water/WaterToolTiers.java \
        src/main/java/com/avatarbending/item/water/WaterMeleeItem.java \
        src/main/java/com/avatarbending/item/water/BoneSpearItem.java \
        src/main/java/com/avatarbending/item/water/WolfShieldItem.java \
        src/main/java/com/avatarbending/item/water/WolfShieldEvents.java \
        src/main/java/com/avatarbending/client/water/WaterClientSetup.java \
        src/main/java/com/avatarbending/registry/WaterItems.java \
        src/main/java/com/avatarbending/gametest/water/WolfShieldGameTests.java \
        src/main/resources/assets/avatarbending/models/item/wolf_shield.json \
        src/main/resources/assets/avatarbending/models/item/wolf_shield_blocking.json \
        src/main/resources/assets/avatarbending/lang/en_us.json
git commit -m "feat(water-items): add the bone-headed spear and the notched wolf shield that lets it thrust while blocking

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 5: Village weapons — battle club (notch disarm), jaw blade (vibration sense), scimitar, machete, axe

Water spec 5: **battle club** — polar-bear femur base, heavy ball head and a **hooking notch
for catching enemy weapons — the notch disarms**; **jaw blade** — arctic wolf jawbone and
teeth that **amplifies environmental vibrations, which becomes a held-item intruder
detector**; **whale's tooth scimitar**; **machete with whale teeth** set along the dull side;
**axe** with a blue-and-white blade and medium white handle.

Disarm: every hit that lands while the club is off cooldown knocks the target's main-hand item
out as an item entity (pick-up delay 2 s) and puts the club on a 3 s cooldown. Vibration
sense: while the jaw blade is held (either hand) its holder feels every mob or player within
16 blocks that is moving freely — sneaking entities are muffled, the vanilla sculk rule for
"vibrations" — every 2 seconds, as an action-bar count with the nearest distance.

**Files:**
- Create: `src/main/java/com/avatarbending/item/water/BattleClubItem.java`
- Create: `src/main/java/com/avatarbending/item/water/JawBladeItem.java`
- Modify: `src/main/java/com/avatarbending/registry/WaterItems.java`
- Modify: `src/main/resources/assets/avatarbending/lang/en_us.json`
- Test: `src/main/java/com/avatarbending/gametest/water/WaterWeaponGameTests.java`

**Interfaces:**
- Consumes: `WaterToolTiers` (Task 4), `WaterSoundCatalog.BATTLE_CLUB_DISARM`,
  `JAW_BLADE_SENSE`, `WaterSoundPlayer` (Task 1), `WaterGameTestSupport` (Task 2).
- Produces: `BattleClubItem.tryDisarm(ItemStack club, LivingEntity target, LivingEntity attacker)`
  → `boolean` (`DISARM_COOLDOWN_TICKS = 60`); `JawBladeItem.sense(ServerPlayer holder)` →
  `int` (`SENSE_RADIUS = 16`, `SENSE_INTERVAL_TICKS = 40`); `WaterItems.BATTLE_CLUB`,
  `JAW_BLADE`, `WHALE_TOOTH_SCIMITAR`, `WHALE_TOOTH_MACHETE`, `WATER_TRIBE_AXE` with ids
  `battle_club`, `jaw_blade`, `whale_tooth_scimitar`, `whale_tooth_machete`,
  `water_tribe_axe` (Plan C loots jaw blade, battle club and boomerang in the Southern
  village).

- [ ] **Step 1: Write the failing GameTests**

`src/main/java/com/avatarbending/gametest/water/WaterWeaponGameTests.java`:

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.item.water.JawBladeItem;
import com.avatarbending.registry.WaterItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Water spec 5: the battle club's notch disarms; the jaw blade senses vibrations. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterWeaponGameTests {
    private WaterWeaponGameTests() {}

    private static Zombie armedZombie(GameTestHelper helper, int x, int z) {
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(x, 1, z));
        zombie.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        return zombie;
    }

    @GameTest(template = "empty")
    public static void battleClubNotchDisarms(GameTestHelper helper) {
        WaterGameTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer player = WaterGameTestSupport.player(helper, "wt-club", 2, 1, 2, 0f, 0f);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WaterItems.BATTLE_CLUB.get()));
        Zombie zombie = armedZombie(helper, 2, 3);

        player.attack(zombie); // the real melee path: Player#attack -> ItemStack#hurtEnemy

        helper.assertTrue(zombie.getMainHandItem().isEmpty(), "the club's notch must hook the sword away");
        boolean swordOnGround = helper.getEntities(EntityType.ITEM, new BlockPos(2, 1, 3), 3.0).stream()
                .map(ItemEntity::getItem).anyMatch(s -> s.is(Items.IRON_SWORD));
        helper.assertTrue(swordOnGround, "the disarmed sword must drop as an item, not vanish");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void battleClubDisarmHasACooldown(GameTestHelper helper) {
        WaterGameTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer player = WaterGameTestSupport.player(helper, "wt-club2", 2, 1, 2, 0f, 0f);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WaterItems.BATTLE_CLUB.get()));
        Zombie first = armedZombie(helper, 1, 3);
        Zombie second = armedZombie(helper, 3, 3);

        player.attack(first);
        player.attack(second);

        helper.assertTrue(first.getMainHandItem().isEmpty(), "the first hit disarms");
        helper.assertFalse(second.getMainHandItem().isEmpty(), "a second hit inside the cooldown must not disarm");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void jawBladeSensesAMovingIntruder(GameTestHelper helper) {
        WaterGameTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer player = WaterGameTestSupport.player(helper, "wt-jaw", 2, 1, 2, 0f, 0f);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WaterItems.JAW_BLADE.get()));
        helper.assertTrue(JawBladeItem.sense(player) == 0, "setup: nothing nearby yet");
        helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(10, 1, 9));
        helper.assertTrue(JawBladeItem.sense(player) == 1, "the jaw blade must feel the zombie's vibrations");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void jawBladeCannotFeelASneakingIntruder(GameTestHelper helper) {
        WaterGameTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer player = WaterGameTestSupport.player(helper, "wt-jaw2", 2, 1, 2, 0f, 0f);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WaterItems.JAW_BLADE.get()));
        Zombie sneaker = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(6, 1, 6));
        sneaker.setShiftKeyDown(true);
        helper.assertTrue(JawBladeItem.sense(player) == 0, "sneaking muffles vibrations");
        helper.succeed();
    }
}
```

- [ ] **Step 2: Run to verify it fails**

Run: GAMETEST. Expected: compilation FAILS on `WaterItems.BATTLE_CLUB` / `JawBladeItem`.

- [ ] **Step 3: Implement the two mechanical weapons**

`src/main/java/com/avatarbending/item/water/BattleClubItem.java`:

```java
package com.avatarbending.item.water;

import com.avatarbending.core.water.WaterSoundCatalog;
import com.avatarbending.sound.water.WaterSoundPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;

/**
 * The Water Tribe battle club (water spec 5): a polar bear femur with a heavy ball head and a
 * hooking notch for catching enemy weapons. The notch disarms.
 */
public class BattleClubItem extends SwordItem {
    public static final int DISARM_COOLDOWN_TICKS = 60;
    public static final int PICKUP_DELAY_TICKS = 40;

    public BattleClubItem(Tier tier, Properties properties) {
        super(tier, 4, -3.0f, properties);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        boolean result = super.hurtEnemy(stack, target, attacker);
        tryDisarm(stack, target, attacker);
        return result;
    }

    public static boolean tryDisarm(ItemStack club, LivingEntity target, LivingEntity attacker) {
        if (attacker.level().isClientSide) return false;
        if (attacker instanceof Player player && player.getCooldowns().isOnCooldown(club.getItem())) return false;
        ItemStack held = target.getMainHandItem();
        if (held.isEmpty()) return false;
        target.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        ItemEntity dropped = target.spawnAtLocation(held.copy(), 0.5f);
        if (dropped != null) dropped.setPickUpDelay(PICKUP_DELAY_TICKS);
        if (attacker instanceof Player player) player.getCooldowns().addCooldown(club.getItem(), DISARM_COOLDOWN_TICKS);
        WaterSoundPlayer.play(target, WaterSoundCatalog.BATTLE_CLUB_DISARM);
        return true;
    }
}
```

`src/main/java/com/avatarbending/item/water/JawBladeItem.java`:

```java
package com.avatarbending.item.water;

import com.avatarbending.core.water.WaterSoundCatalog;
import com.avatarbending.sound.water.WaterSoundPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * The jaw blade (water spec 5): the sharpened jawbone and teeth of an arctic wolf. One edge
 * saws, the other scrapes hides, and it amplifies environmental vibrations: held, it is an
 * intruder detector. Sneaking muffles an intruder, as it does for vanilla sculk vibrations.
 */
public class JawBladeItem extends SwordItem {
    public static final int SENSE_RADIUS = 16;
    public static final int SENSE_INTERVAL_TICKS = 40;

    public JawBladeItem(Tier tier, Properties properties) {
        super(tier, 2, -2.0f, properties);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(entity instanceof ServerPlayer player)) return;
        if (!selected && player.getOffhandItem() != stack) return;
        if (player.tickCount % SENSE_INTERVAL_TICKS != 0) return;
        List<LivingEntity> found = intruders(player);
        if (found.isEmpty()) return;
        double nearest = found.stream().mapToDouble(e -> Math.sqrt(e.distanceToSqr(player))).min().orElse(0);
        player.displayClientMessage(Component.translatable("message.avatarbending.jaw_blade.sense",
                found.size(), (int) Math.round(nearest)), true);
        WaterSoundPlayer.play(player.level(), player.getX(), player.getY(), player.getZ(),
                WaterSoundCatalog.JAW_BLADE_SENSE, 0.6f, 1.0f);
    }

    /** How many intruders the holder can feel right now. */
    public static int sense(ServerPlayer holder) {
        return intruders(holder).size();
    }

    private static List<LivingEntity> intruders(ServerPlayer holder) {
        AABB area = holder.getBoundingBox().inflate(SENSE_RADIUS);
        return holder.level().getEntitiesOfClass(LivingEntity.class, area, e ->
                e != holder && e.isAlive() && !e.isSpectator() && !e.isShiftKeyDown()
                        && (e instanceof Mob || e instanceof Player)
                        && e.distanceToSqr(holder) <= (double) SENSE_RADIUS * SENSE_RADIUS);
    }
}
```

- [ ] **Step 4: Register all five weapons**

Append to `WaterItems.java` (imports `BattleClubItem`, `JawBladeItem`,
`net.minecraft.world.item.SwordItem`, `net.minecraft.world.item.AxeItem`,
`net.minecraft.world.item.Tiers`):

```java
    // ---- Plan B Task 5: village weapons (water spec 5) ----
    public static final RegistryObject<Item> BATTLE_CLUB = ITEMS.register("battle_club",
            () -> new BattleClubItem(WaterToolTiers.BONE, new Item.Properties()));
    public static final RegistryObject<Item> JAW_BLADE = ITEMS.register("jaw_blade",
            () -> new JawBladeItem(WaterToolTiers.BONE, new Item.Properties()));
    /** Made from the tooth of a whale dolphin. */
    public static final RegistryObject<Item> WHALE_TOOTH_SCIMITAR = ITEMS.register("whale_tooth_scimitar",
            () -> new SwordItem(WaterToolTiers.WHALE_TOOTH, 3, -2.4f, new Item.Properties()));
    /** Machete with whale teeth set along the dull side of the blade. */
    public static final RegistryObject<Item> WHALE_TOOTH_MACHETE = ITEMS.register("whale_tooth_machete",
            () -> new SwordItem(WaterToolTiers.WHALE_TOOTH, 2, -2.2f, new Item.Properties()));
    /** Blue-and-white blade, medium white handle. */
    public static final RegistryObject<Item> WATER_TRIBE_AXE = ITEMS.register("water_tribe_axe",
            () -> new AxeItem(Tiers.IRON, 5.0f, -3.0f, new Item.Properties()));
```

- [ ] **Step 5: Lang**

```json
  "item.avatarbending.battle_club": "Battle Club",
  "item.avatarbending.jaw_blade": "Jaw Blade",
  "item.avatarbending.whale_tooth_scimitar": "Whale's Tooth Scimitar",
  "item.avatarbending.whale_tooth_machete": "Machete with Whale Teeth",
  "item.avatarbending.water_tribe_axe": "Water Tribe Axe",
  "message.avatarbending.jaw_blade.sense": "The jaw blade hums: %s moving nearby, closest %s blocks"
```

- [ ] **Step 6: Run the GameTests to verify they pass**

Run: GAMETEST. Expected: all pass, including the four `waterweapongametests.*` names.

- [ ] **Step 7: Prove the tests can fail**

1. Make `tryDisarm` return `false` at its top → `battleclubnotchdisarms` FAILS. Restore.
2. Delete the `addCooldown` line → `battleclubdisarmhasacooldown` FAILS. Restore.
3. Change `SENSE_RADIUS` to `4` → `jawbladesensesamovingintruder` FAILS (zombie is ~10 blocks
   away). Restore.
4. Delete `&& !e.isShiftKeyDown()` → `jawbladecannotfeelasneakingintruder` FAILS. Restore.

- [ ] **Step 8: Commit**

```bash
git add src/main/java/com/avatarbending/item/water/BattleClubItem.java \
        src/main/java/com/avatarbending/item/water/JawBladeItem.java \
        src/main/java/com/avatarbending/registry/WaterItems.java \
        src/main/java/com/avatarbending/gametest/water/WaterWeaponGameTests.java \
        src/main/resources/assets/avatarbending/lang/en_us.json
git commit -m "feat(water-items): add the disarming battle club, the vibration-sensing jaw blade, scimitar, machete and axe

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---
### Task 6: Thrown weapons — the returning boomerang and Misu's flower throwing stars

Water spec 5: **boomerang** — "small L-shaped metal weapon that **returns to the thrower**
when thrown correctly"; **flower throwing stars** — Misu's: "**freeze the water inside living
blossoms** to make them rigid and sharp, then propel them by bending. Fragile; they **shatter
on a hard block**."

Boomerang: flies out for 10 ticks (or until it hits something), then homes back to its
thrower's eyes ignoring blocks (a projectile moves by `setPos`, not collision), and is caught
into the thrower's inventory (dropped at the thrower's feet if full). A safety lifetime of 200
ticks drops it where it is; it is never deleted. Flower stars: only a waterbender can propel
them (canon: "propel them by bending"); on a block with destroy speed ≥ 1.5 (stone and
harder, or unbreakable) the star shatters; on a softer block (dirt, leaves, snow) it survives
and drops back as an item; on an entity it deals 4 damage and shatters.

**Files:**
- Create: `src/main/java/com/avatarbending/entity/water/BoomerangEntity.java`
- Create: `src/main/java/com/avatarbending/item/water/BoomerangItem.java`
- Create: `src/main/java/com/avatarbending/entity/water/FlowerStarEntity.java`
- Create: `src/main/java/com/avatarbending/item/water/FlowerStarItem.java`
- Modify: `src/main/java/com/avatarbending/registry/WaterEntities.java`
- Modify: `src/main/java/com/avatarbending/registry/WaterItems.java`
- Modify: `src/main/java/com/avatarbending/client/water/WaterClientSetup.java`
- Modify: `src/main/resources/assets/avatarbending/lang/en_us.json`
- Test: `src/main/java/com/avatarbending/gametest/water/WaterThrownGameTests.java`

**Interfaces:**
- Consumes: Plan A `WaterEntities.ENTITIES` (`DeferredRegister<EntityType<?>>`);
  `WaterSoundCatalog.BOOMERANG_THROW/BOOMERANG_CATCH/FLOWER_STAR_THROW/FLOWER_STAR_SHATTER`;
  `WaterGameTestSupport`.
- Produces: `WaterEntities.BOOMERANG` (`RegistryObject<EntityType<BoomerangEntity>>`),
  `WaterEntities.FLOWER_STAR` (`RegistryObject<EntityType<FlowerStarEntity>>`);
  `WaterItems.BOOMERANG`, `WaterItems.FLOWER_STAR` (ids `boomerang`, `flower_star`);
  `BoomerangEntity(Level, LivingEntity owner)`, constants `OUTBOUND_TICKS = 10`,
  `RETURN_SPEED = 0.8`, `CATCH_DISTANCE = 1.5`, `MAX_LIFETIME = 200`, `DAMAGE = 4.0f`;
  `FlowerStarEntity(Level, LivingEntity owner)`, `HARD_BLOCK_DESTROY_SPEED = 1.5f`,
  `DAMAGE = 4.0f`, `static boolean shattersOn(BlockState, Level, BlockPos)`.

- [ ] **Step 1: Write the failing GameTests**

`src/main/java/com/avatarbending/gametest/water/WaterThrownGameTests.java`:

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.Element;
import com.avatarbending.registry.WaterEntities;
import com.avatarbending.registry.WaterItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Water spec 5: the boomerang returns; flower stars shatter on hard blocks. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterThrownGameTests {
    private WaterThrownGameTests() {}

    @GameTest(template = "empty", timeoutTicks = 120)
    public static void boomerangReturnsToTheThrower(GameTestHelper helper) {
        WaterGameTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer player = WaterGameTestSupport.player(helper, "wt-boom", 7, 1, 1, 0f, 0f);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WaterItems.BOOMERANG.get()));

        WaterItems.BOOMERANG.get().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);

        helper.assertTrue(player.getMainHandItem().isEmpty(), "the thrown boomerang leaves the hand");
        helper.assertTrue(helper.getEntities(WaterEntities.BOOMERANG.get(), new BlockPos(7, 2, 2), 4.0).size() == 1,
                "the boomerang must be in flight");
        helper.succeedWhen(() -> {
            helper.assertTrue(player.getInventory().countItem(WaterItems.BOOMERANG.get()) == 1,
                    "the boomerang must come back into the thrower's inventory");
            helper.assertTrue(helper.getEntities(WaterEntities.BOOMERANG.get(), new BlockPos(7, 2, 6), 12.0).isEmpty(),
                    "the caught boomerang is no longer in flight");
        });
    }

    private static void wall(GameTestHelper helper, int x0, int x1, int z, Block block) {
        for (int x = x0; x <= x1; x++) {
            for (int y = 1; y <= 4; y++) helper.setBlock(x, y, z, block);
        }
    }

    private static ServerPlayer waterbenderWithStar(GameTestHelper helper, String name, int x) {
        ServerPlayer player = WaterGameTestSupport.player(helper, name, x, 1, 1, 0f, 0f);
        WaterGameTestSupport.bender(player).state().forceElement(Element.WATER);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WaterItems.FLOWER_STAR.get()));
        return player;
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void flowerStarShattersOnStoneButSurvivesDirt(GameTestHelper helper) {
        WaterGameTestSupport.floor(helper, Blocks.STONE);
        wall(helper, 1, 4, 6, Blocks.STONE);   // lane A: a hard block
        wall(helper, 10, 13, 6, Blocks.DIRT);  // lane B: a soft block
        ServerPlayer a = waterbenderWithStar(helper, "wt-starA", 2);
        ServerPlayer b = waterbenderWithStar(helper, "wt-starB", 11);

        WaterItems.FLOWER_STAR.get().use(helper.getLevel(), a, InteractionHand.MAIN_HAND);
        WaterItems.FLOWER_STAR.get().use(helper.getLevel(), b, InteractionHand.MAIN_HAND);

        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getEntities(WaterEntities.FLOWER_STAR.get(), new BlockPos(7, 2, 3), 12.0).isEmpty(),
                    "both stars must have hit their walls");
            boolean droppedA = helper.getEntities(EntityType.ITEM, new BlockPos(2, 2, 5), 3.0).stream()
                    .map(ItemEntity::getItem).anyMatch(s -> s.is(WaterItems.FLOWER_STAR.get()));
            boolean droppedB = helper.getEntities(EntityType.ITEM, new BlockPos(11, 2, 5), 3.0).stream()
                    .map(ItemEntity::getItem).anyMatch(s -> s.is(WaterItems.FLOWER_STAR.get()));
            helper.assertFalse(droppedA, "a flower star must shatter on stone, leaving nothing");
            helper.assertTrue(droppedB, "a flower star survives a soft block and drops back as an item");
        });
    }

    @GameTest(template = "empty")
    public static void onlyAWaterbenderCanPropelAFlowerStar(GameTestHelper helper) {
        WaterGameTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer player = WaterGameTestSupport.player(helper, "wt-nostar", 2, 1, 1, 0f, 0f);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WaterItems.FLOWER_STAR.get()));
        WaterItems.FLOWER_STAR.get().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "a non-bender cannot throw it");
        helper.assertTrue(helper.getEntities(WaterEntities.FLOWER_STAR.get(), new BlockPos(2, 2, 2), 6.0).isEmpty(),
                "no star is launched");
        helper.succeed();
    }
}
```

- [ ] **Step 2: Run to verify it fails**

Run: GAMETEST. Expected: compilation FAILS (`WaterEntities.BOOMERANG`, `WaterItems.FLOWER_STAR`).

- [ ] **Step 3: The boomerang**

`src/main/java/com/avatarbending/entity/water/BoomerangEntity.java`:

```java
package com.avatarbending.entity.water;

import com.avatarbending.core.water.WaterSoundCatalog;
import com.avatarbending.registry.WaterEntities;
import com.avatarbending.registry.WaterItems;
import com.avatarbending.sound.water.WaterSoundPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Sokka's boomerang (water spec 5): an L-shaped metal weapon that returns to the thrower.
 * Flies out, turns on a hit or after {@link #OUTBOUND_TICKS}, homes on the thrower and is
 * caught into their inventory. Never deleted: if it cannot get home it drops as an item.
 */
public class BoomerangEntity extends ThrowableItemProjectile {
    public static final int OUTBOUND_TICKS = 10;
    public static final double RETURN_SPEED = 0.8;
    public static final double CATCH_DISTANCE = 1.5;
    public static final int MAX_LIFETIME = 200;
    public static final float DAMAGE = 4.0f;

    private int flightTicks;
    private boolean returning;

    public BoomerangEntity(EntityType<? extends BoomerangEntity> type, Level level) {
        super(type, level);
    }

    public BoomerangEntity(Level level, LivingEntity owner) {
        super(WaterEntities.BOOMERANG.get(), owner, level);
    }

    @Override
    protected Item getDefaultItem() {
        return WaterItems.BOOMERANG.get();
    }

    @Override
    protected float getGravity() {
        return 0.0f;
    }

    public boolean isReturning() {
        return returning;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || isRemoved()) return;
        flightTicks++;
        if (flightTicks > MAX_LIFETIME) {
            dropAndDiscard();
            return;
        }
        if (!returning && flightTicks >= OUTBOUND_TICKS) returning = true;
        if (!returning) return;
        Entity owner = getOwner();
        if (owner == null || !owner.isAlive() || owner.level() != level()) {
            dropAndDiscard();
            return;
        }
        Vec3 toOwner = owner.getEyePosition().subtract(position());
        if (toOwner.length() <= CATCH_DISTANCE) {
            catchBy(owner);
        } else {
            setDeltaMovement(toOwner.normalize().scale(RETURN_SPEED));
            hasImpulse = true;
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        Entity target = hit.getEntity();
        if (level().isClientSide) return;
        if (target == getOwner()) {
            if (returning) catchBy(target);
            return;
        }
        if (!returning) {
            target.hurt(damageSources().thrown(this, getOwner()), DAMAGE);
            returning = true;
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (!level().isClientSide) returning = true; // turns back; never sticks, never breaks
    }

    private void catchBy(Entity owner) {
        ItemStack stack = getItem().copyWithCount(1);
        boolean stored = owner instanceof Player player && player.getInventory().add(stack);
        if (!stored) owner.spawnAtLocation(stack);
        WaterSoundPlayer.play(owner, WaterSoundCatalog.BOOMERANG_CATCH);
        discard();
    }

    private void dropAndDiscard() {
        spawnAtLocation(getItem().copyWithCount(1));
        discard();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("FlightTicks", flightTicks);
        tag.putBoolean("Returning", returning);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        flightTicks = tag.getInt("FlightTicks");
        returning = tag.getBoolean("Returning");
    }
}
```

`src/main/java/com/avatarbending/item/water/BoomerangItem.java`:

```java
package com.avatarbending.item.water;

import com.avatarbending.core.water.WaterSoundCatalog;
import com.avatarbending.entity.water.BoomerangEntity;
import com.avatarbending.sound.water.WaterSoundPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Throws the boomerang (water spec 5). The thrown stack travels with the entity and comes back. */
public class BoomerangItem extends Item {
    public static final float THROW_SPEED = 0.8f;

    public BoomerangItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            BoomerangEntity boomerang = new BoomerangEntity(level, player);
            boomerang.setItem(stack.copyWithCount(1));
            boomerang.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, THROW_SPEED, 0.5f);
            level.addFreshEntity(boomerang);
            WaterSoundPlayer.play(player, WaterSoundCatalog.BOOMERANG_THROW);
            stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
```

The boomerang is removed from the stack even in creative mode, because it comes back.

- [ ] **Step 4: The flower stars**

`src/main/java/com/avatarbending/entity/water/FlowerStarEntity.java`:

```java
package com.avatarbending.entity.water;

import com.avatarbending.core.water.WaterSoundCatalog;
import com.avatarbending.registry.WaterEntities;
import com.avatarbending.registry.WaterItems;
import com.avatarbending.sound.water.WaterSoundPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

/**
 * Misu's flower throwing stars (water spec 5): blossoms with the water inside frozen rigid and
 * sharp. Fragile: they shatter on a hard block or on a target, and survive a soft landing.
 */
public class FlowerStarEntity extends ThrowableItemProjectile {
    /** Stone's destroy speed. Anything at least this hard (or unbreakable) shatters a star. */
    public static final float HARD_BLOCK_DESTROY_SPEED = 1.5f;
    public static final float DAMAGE = 4.0f;

    public FlowerStarEntity(EntityType<? extends FlowerStarEntity> type, Level level) {
        super(type, level);
    }

    public FlowerStarEntity(Level level, LivingEntity owner) {
        super(WaterEntities.FLOWER_STAR.get(), owner, level);
    }

    @Override
    protected Item getDefaultItem() {
        return WaterItems.FLOWER_STAR.get();
    }

    public static boolean shattersOn(BlockState state, Level level, BlockPos pos) {
        float speed = state.getDestroySpeed(level, pos);
        return speed < 0.0f || speed >= HARD_BLOCK_DESTROY_SPEED;
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (level().isClientSide) return;
        hit.getEntity().hurt(damageSources().thrown(this, getOwner()), DAMAGE);
        shatter();
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (level().isClientSide) return;
        BlockPos pos = hit.getBlockPos();
        if (shattersOn(level().getBlockState(pos), level(), pos)) {
            shatter();
        } else {
            spawnAtLocation(getItem().copyWithCount(1));
            discard();
        }
    }

    private void shatter() {
        if (level() instanceof ServerLevel server) {
            server.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, getItem()),
                    getX(), getY(), getZ(), 8, 0.1, 0.1, 0.1, 0.05);
        }
        WaterSoundPlayer.play(this, WaterSoundCatalog.FLOWER_STAR_SHATTER);
        discard();
    }
}
```

`src/main/java/com/avatarbending/item/water/FlowerStarItem.java`:

```java
package com.avatarbending.item.water;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.avatarbending.core.water.WaterSoundCatalog;
import com.avatarbending.entity.water.FlowerStarEntity;
import com.avatarbending.sound.water.WaterSoundPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Propels a frozen blossom by bending: waterbenders only (water spec 5). */
public class FlowerStarItem extends Item {
    public static final float THROW_SPEED = 1.6f;

    public FlowerStarItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.success(stack);
        boolean waterbender = BenderData.of(player).map(d -> d.state().getElement() == Element.WATER).orElse(false);
        if (!waterbender) {
            player.displayClientMessage(Component.translatable("message.avatarbending.flower_star.not_a_waterbender"), true);
            return InteractionResultHolder.fail(stack);
        }
        FlowerStarEntity star = new FlowerStarEntity(level, player);
        star.setItem(stack.copyWithCount(1));
        star.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, THROW_SPEED, 0.5f);
        level.addFreshEntity(star);
        WaterSoundPlayer.play(player, WaterSoundCatalog.FLOWER_STAR_THROW);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResultHolder.success(stack);
    }
}
```

- [ ] **Step 5: Register entities and items**

Append to `WaterEntities.java` (imports `com.avatarbending.entity.water.BoomerangEntity`,
`com.avatarbending.entity.water.FlowerStarEntity`, `net.minecraft.world.entity.EntityType`,
`net.minecraft.world.entity.MobCategory`, `net.minecraftforge.registries.RegistryObject`):

```java
    // ---- Plan B Task 6: thrown weapons ----
    public static final RegistryObject<EntityType<BoomerangEntity>> BOOMERANG = ENTITIES.register("boomerang",
            () -> EntityType.Builder.<BoomerangEntity>of(BoomerangEntity::new, MobCategory.MISC)
                    .sized(0.4f, 0.4f).clientTrackingRange(6).updateInterval(1)
                    .build("avatarbending:boomerang"));
    public static final RegistryObject<EntityType<FlowerStarEntity>> FLOWER_STAR = ENTITIES.register("flower_star",
            () -> EntityType.Builder.<FlowerStarEntity>of(FlowerStarEntity::new, MobCategory.MISC)
                    .sized(0.25f, 0.25f).clientTrackingRange(4).updateInterval(10)
                    .build("avatarbending:flower_star"));
```

(`updateInterval(1)` for the boomerang: it turns in mid-air every tick and the client must
see it.)

Append to `WaterItems.java` (imports `BoomerangItem`, `FlowerStarItem`):

```java
    // ---- Plan B Task 6 ----
    public static final RegistryObject<Item> BOOMERANG = ITEMS.register("boomerang",
            () -> new BoomerangItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> FLOWER_STAR = ITEMS.register("flower_star",
            () -> new FlowerStarItem(new Item.Properties().stacksTo(16)));
```

- [ ] **Step 6: Renderers**

Add to `WaterClientSetup` (imports `net.minecraftforge.client.event.EntityRenderersEvent`,
`net.minecraft.client.renderer.entity.ThrownItemRenderer`,
`com.avatarbending.registry.WaterEntities`):

```java
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        // Both are ItemSupplier projectiles: drawn as their item icon, like snowballs.
        event.registerEntityRenderer(WaterEntities.BOOMERANG.get(), ctx -> new ThrownItemRenderer<>(ctx, 1.25f, false));
        event.registerEntityRenderer(WaterEntities.FLOWER_STAR.get(), ThrownItemRenderer::new);
    }
```

- [ ] **Step 7: Lang**

```json
  "item.avatarbending.boomerang": "Boomerang",
  "item.avatarbending.flower_star": "Flower Throwing Star",
  "entity.avatarbending.boomerang": "Boomerang",
  "entity.avatarbending.flower_star": "Flower Throwing Star",
  "message.avatarbending.flower_star.not_a_waterbender": "Only a waterbender can propel a frozen blossom"
```

- [ ] **Step 8: Run the GameTests to verify they pass**

Run: GAMETEST. Expected: all pass, including `waterthrowngametests.boomerangreturnstothethrower`,
`waterthrowngametests.flowerstarshattersonstonebutsurvivesdirt`,
`waterthrowngametests.onlyawaterbendercanpropelaflowerstar`.

- [ ] **Step 9: Prove the tests can fail**

1. In `BoomerangEntity.tick` replace `returning = true` (the outbound switch) with nothing and
   in `onHitBlock` delete `returning = true` → the boomerang flies away and after
   `MAX_LIFETIME` drops as an item: `boomerangreturnstothethrower` FAILS (timeout). Restore.
2. Make `shattersOn` return `false` → `flowerstarshattersonstonebutsurvivesdirt` FAILS
   (a star drops in lane A). Restore.
3. Make `shattersOn` return `true` → the same test FAILS (no star in lane B). Restore.
4. Delete the `if (!waterbender) {...}` block → `onlyawaterbendercanpropelaflowerstar` FAILS. Restore.

- [ ] **Step 10: Commit**

```bash
git add src/main/java/com/avatarbending/entity/water/BoomerangEntity.java \
        src/main/java/com/avatarbending/item/water/BoomerangItem.java \
        src/main/java/com/avatarbending/entity/water/FlowerStarEntity.java \
        src/main/java/com/avatarbending/item/water/FlowerStarItem.java \
        src/main/java/com/avatarbending/registry/WaterEntities.java \
        src/main/java/com/avatarbending/registry/WaterItems.java \
        src/main/java/com/avatarbending/client/water/WaterClientSetup.java \
        src/main/java/com/avatarbending/gametest/water/WaterThrownGameTests.java \
        src/main/resources/assets/avatarbending/lang/en_us.json
git commit -m "feat(water-items): add the returning boomerang and Misu's flower stars that shatter on hard blocks

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 7: Hakoda's tangle mine and the portable water pump

Water spec 5: **tangle mine** ("Stink 'n Sink") — "bamboo frame, dried animal skin, filled
with skunk fish and seaweed; **floats and detonates on contact**. Hakoda's invention";
**portable water pump** — "Roku-era anti-firebender device; a **placeable that suppresses
fire in a radius**".

Tangle mine: placed from the hand 1.5 blocks ahead; floats on water (buoyancy while in water,
gravity otherwise); arms after 2 s so the placer can step away; any living thing touching it
afterwards (or a hit) sets it off: a small explosion that breaks no blocks
(`Level.ExplosionInteraction.NONE`), then the stink and the seaweed — nausea, blindness and a
heavy slowdown on every living thing within 3 blocks. Pump: every second it removes every
fire block within 6 blocks (spherical) and extinguishes burning entities there. Fire blocks
have no block entity, and removing fire drops nothing.

**Files:**
- Create: `src/main/java/com/avatarbending/entity/water/TangleMineEntity.java`
- Create: `src/main/java/com/avatarbending/item/water/TangleMineItem.java`
- Create: `src/main/java/com/avatarbending/block/water/PortableWaterPumpBlock.java`
- Modify: `src/main/java/com/avatarbending/registry/WaterEntities.java`, `WaterBlocks.java`, `WaterItems.java`
- Modify: `src/main/java/com/avatarbending/client/water/WaterClientSetup.java`
- Modify: `src/main/resources/assets/avatarbending/lang/en_us.json`
- Test: `src/main/java/com/avatarbending/gametest/water/WaterDeviceGameTests.java`

**Interfaces:**
- Consumes: Plan A `WaterBlocks.BLOCKS`, `WaterEntities.ENTITIES`, `WaterItems.ITEMS`;
  `WaterSoundCatalog.TANGLE_MINE_ARM/TANGLE_MINE_BURST/PUMP_SPRAY`; `WaterGameTestSupport`.
- Produces: `WaterEntities.TANGLE_MINE`; `TangleMineEntity(EntityType, Level)`,
  `static TangleMineEntity place(Level, double x, double y, double z)`, `void armNow()`,
  `boolean isArmed()`, `void detonate()`, constants `ARM_TICKS = 40`, `BURST_POWER = 1.0f`,
  `EFFECT_RADIUS = 3.0`; `WaterBlocks.PORTABLE_WATER_PUMP`; `PortableWaterPumpBlock.RADIUS = 6`,
  `PULSE_TICKS = 20`, `static int suppress(ServerLevel, BlockPos)`; `WaterItems.TANGLE_MINE`,
  `WaterItems.PORTABLE_WATER_PUMP` (ids `tangle_mine`, `portable_water_pump`).

- [ ] **Step 1: Write the failing GameTests**

`src/main/java/com/avatarbending/gametest/water/WaterDeviceGameTests.java`:

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.water.TangleMineEntity;
import com.avatarbending.registry.WaterBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Water spec 5: the tangle mine detonates on contact; the portable pump suppresses fire. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterDeviceGameTests {
    private WaterDeviceGameTests() {}

    private static TangleMineEntity mineAt(GameTestHelper helper, int x, int y, int z) {
        BlockPos abs = helper.absolutePos(new BlockPos(x, y, z));
        return TangleMineEntity.place(helper.getLevel(), abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5);
    }

    @GameTest(template = "empty")
    public static void armedTangleMineDetonatesOnContact(GameTestHelper helper) {
        WaterGameTestSupport.floor(helper, Blocks.STONE);
        TangleMineEntity mine = mineAt(helper, 4, 1, 4);
        mine.armNow();
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 1, 4));
        helper.succeedWhen(() -> {
            helper.assertTrue(mine.isRemoved(), "an armed mine must go off when something touches it");
            helper.assertTrue(zombie.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "the seaweed must tangle the target");
            helper.assertTrue(zombie.hasEffect(MobEffects.CONFUSION), "the skunk fish must stink");
        });
    }

    @GameTest(template = "empty")
    public static void unarmedTangleMineWaits(GameTestHelper helper) {
        WaterGameTestSupport.floor(helper, Blocks.STONE);
        TangleMineEntity mine = mineAt(helper, 4, 1, 4);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 1, 4));
        helper.runAtTickTime(20, () -> {
            helper.assertFalse(mine.isRemoved(), "a mine must not go off before it arms (the placer steps away)");
            helper.assertFalse(zombie.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "nothing happened yet");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void portablePumpPutsOutFireInItsRadiusOnly(GameTestHelper helper) {
        WaterGameTestSupport.floor(helper, Blocks.STONE);
        // Netherrack keeps fire burning forever, so only the pump can put these out.
        for (BlockPos p : new BlockPos[]{new BlockPos(3, 0, 3), new BlockPos(5, 0, 5), new BlockPos(13, 0, 10)}) {
            helper.setBlock(p, Blocks.NETHERRACK);
            helper.setBlock(p.above(), Blocks.FIRE);
        }
        helper.setBlock(new BlockPos(2, 1, 2), WaterBlocks.PORTABLE_WATER_PUMP.get());
        helper.runAtTickTime(45, () -> {
            helper.assertBlockNotPresent(Blocks.FIRE, 3, 1, 3);
            helper.assertBlockNotPresent(Blocks.FIRE, 5, 1, 5);
            helper.assertBlockPresent(Blocks.FIRE, 13, 1, 10); // ~13.6 blocks away: outside the radius
            helper.succeed();
        });
    }
}
```

- [ ] **Step 2: Run to verify it fails**

Run: GAMETEST. Expected: compilation FAILS (`TangleMineEntity`, `WaterBlocks.PORTABLE_WATER_PUMP`).

- [ ] **Step 3: The tangle mine**

`src/main/java/com/avatarbending/entity/water/TangleMineEntity.java`:

```java
package com.avatarbending.entity.water;

import com.avatarbending.core.water.WaterSoundCatalog;
import com.avatarbending.registry.WaterEntities;
import com.avatarbending.registry.WaterItems;
import com.avatarbending.sound.water.WaterSoundPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Hakoda's tangle mine, "Stink 'n Sink" (water spec 5): a bamboo frame and dried animal skin
 * filled with skunk fish and seaweed. It floats, and it detonates on contact. The burst breaks
 * no blocks; the stink and the seaweed do the work.
 */
public class TangleMineEntity extends Entity implements ItemSupplier {
    public static final int ARM_TICKS = 40;
    public static final float BURST_POWER = 1.0f;
    public static final double EFFECT_RADIUS = 3.0;

    private int age;

    public TangleMineEntity(EntityType<? extends TangleMineEntity> type, Level level) {
        super(type, level);
    }

    /** Server side: spawns a new, unarmed mine at the given position. */
    public static TangleMineEntity place(Level level, double x, double y, double z) {
        TangleMineEntity mine = new TangleMineEntity(WaterEntities.TANGLE_MINE.get(), level);
        mine.setPos(x, y, z);
        level.addFreshEntity(mine);
        WaterSoundPlayer.play(mine, WaterSoundCatalog.TANGLE_MINE_ARM);
        return mine;
    }

    public void armNow() {
        age = Math.max(age, ARM_TICKS);
    }

    public boolean isArmed() {
        return age >= ARM_TICKS;
    }

    @Override
    protected void defineSynchedData() {}

    @Override
    public void tick() {
        super.tick();
        Vec3 motion = getDeltaMovement();
        if (isInWater()) {
            motion = new Vec3(motion.x * 0.8, Math.min(motion.y + 0.05, 0.08), motion.z * 0.8); // floats
        } else {
            motion = new Vec3(motion.x * 0.9, motion.y - 0.04, motion.z * 0.9);
        }
        setDeltaMovement(motion);
        move(MoverType.SELF, getDeltaMovement());
        if (onGround()) setDeltaMovement(getDeltaMovement().multiply(0.5, 0.0, 0.5));
        if (level().isClientSide) return;
        age++;
        if (isArmed() && !level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.25),
                e -> e.isAlive() && !e.isSpectator()).isEmpty()) {
            detonate();
        }
    }

    public void detonate() {
        if (level().isClientSide || isRemoved()) return;
        discard();
        level().explode(this, getX(), getY(), getZ(), BURST_POWER, Level.ExplosionInteraction.NONE);
        for (LivingEntity victim : level().getEntitiesOfClass(LivingEntity.class,
                getBoundingBox().inflate(EFFECT_RADIUS), LivingEntity::isAlive)) {
            victim.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200));          // the stink
            victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40));
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2)); // the seaweed
        }
        WaterSoundPlayer.play(level(), getX(), getY(), getZ(), WaterSoundCatalog.TANGLE_MINE_BURST, 1.0f, 1.0f);
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source)) return false;
        if (!level().isClientSide) detonate();
        return true;
    }

    @Override
    public ItemStack getItem() {
        return new ItemStack(WaterItems.TANGLE_MINE.get());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        age = tag.getInt("Age");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Age", age);
    }
}
```

`src/main/java/com/avatarbending/item/water/TangleMineItem.java`:

```java
package com.avatarbending.item.water;

import com.avatarbending.entity.water.TangleMineEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Sets a tangle mine 1.5 blocks ahead of the player, drifting gently forward. */
public class TangleMineItem extends Item {
    public TangleMineItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            Vec3 look = player.getLookAngle();
            Vec3 at = player.getEyePosition().add(look.scale(1.5));
            TangleMineEntity mine = TangleMineEntity.place(level, at.x, at.y - 0.5, at.z);
            mine.setDeltaMovement(look.x * 0.2, 0.1, look.z * 0.2);
            if (!player.getAbilities().instabuild) stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
```

- [ ] **Step 4: The pump**

`src/main/java/com/avatarbending/block/water/PortableWaterPumpBlock.java`:

```java
package com.avatarbending.block.water;

import com.avatarbending.core.water.WaterSoundCatalog;
import com.avatarbending.sound.water.WaterSoundPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * The portable water pump (water spec 5): a Roku-era anti-firebender device that suppresses
 * fire in a radius. Every {@link #PULSE_TICKS} it removes fire blocks within {@link #RADIUS}
 * and extinguishes burning entities. Not bending: no player actor; fire has no block entity and
 * drops nothing.
 */
public class PortableWaterPumpBlock extends Block {
    public static final int RADIUS = 6;
    public static final int PULSE_TICKS = 20;

    public PortableWaterPumpBlock(Properties properties) {
        super(properties);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide && !oldState.is(this)) level.scheduleTick(pos, this, PULSE_TICKS);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int suppressed = suppress(level, pos);
        if (suppressed > 0) {
            level.sendParticles(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                    12, 0.4, 0.2, 0.4, 0.1);
            WaterSoundPlayer.play(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    WaterSoundCatalog.PUMP_SPRAY, 0.8f, 1.0f);
        }
        level.scheduleTick(pos, this, PULSE_TICKS);
    }

    /** Puts out every fire within {@link #RADIUS} of the pump. Returns how many it put out. */
    public static int suppress(ServerLevel level, BlockPos pump) {
        int count = 0;
        int r2 = RADIUS * RADIUS;
        for (BlockPos p : BlockPos.betweenClosed(pump.offset(-RADIUS, -RADIUS, -RADIUS), pump.offset(RADIUS, RADIUS, RADIUS))) {
            if (p.distSqr(pump) > r2) continue;
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof BaseFireBlock && !s.hasBlockEntity()) {
                level.removeBlock(p, false);
                count++;
            }
        }
        for (Entity e : level.getEntitiesOfClass(Entity.class, new AABB(pump).inflate(RADIUS), Entity::isOnFire)) {
            if (e.distanceToSqr(pump.getX() + 0.5, pump.getY() + 0.5, pump.getZ() + 0.5) > r2) continue;
            e.clearFire();
            count++;
        }
        return count;
    }
}
```

- [ ] **Step 5: Register**

Append to `WaterEntities.java` (import `TangleMineEntity`):

```java
    // ---- Plan B Task 7 ----
    public static final RegistryObject<EntityType<TangleMineEntity>> TANGLE_MINE = ENTITIES.register("tangle_mine",
            () -> EntityType.Builder.<TangleMineEntity>of(TangleMineEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).clientTrackingRange(6).updateInterval(5)
                    .build("avatarbending:tangle_mine"));
```

Append to `WaterBlocks.java` (imports `com.avatarbending.block.water.PortableWaterPumpBlock`,
`net.minecraft.world.level.block.Block`, `net.minecraft.world.level.block.SoundType`,
`net.minecraft.world.level.block.state.BlockBehaviour`,
`net.minecraft.world.level.material.MapColor`, `net.minecraftforge.registries.RegistryObject`):

```java
    // ---- Plan B Task 7 ----
    public static final RegistryObject<Block> PORTABLE_WATER_PUMP = BLOCKS.register("portable_water_pump",
            () -> new PortableWaterPumpBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD).strength(2.0f, 3.0f).sound(SoundType.WOOD)));
```

Append to `WaterItems.java` (imports `TangleMineItem`, `net.minecraft.world.item.BlockItem`):

```java
    // ---- Plan B Task 7 ----
    public static final RegistryObject<Item> TANGLE_MINE = ITEMS.register("tangle_mine",
            () -> new TangleMineItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> PORTABLE_WATER_PUMP = ITEMS.register("portable_water_pump",
            () -> new BlockItem(WaterBlocks.PORTABLE_WATER_PUMP.get(), new Item.Properties()));
```

The pump drops itself when mined: create
`src/main/resources/data/avatarbending/loot_tables/blocks/portable_water_pump.json`:

```json
{
  "type": "minecraft:block",
  "pools": [
    {
      "rolls": 1,
      "entries": [ { "type": "minecraft:item", "name": "avatarbending:portable_water_pump" } ],
      "conditions": [ { "condition": "minecraft:survives_explosion" } ]
    }
  ]
}
```

- [ ] **Step 6: Renderer**

Add to `WaterClientSetup.registerRenderers`:

```java
        event.registerEntityRenderer(WaterEntities.TANGLE_MINE.get(), ctx -> new ThrownItemRenderer<>(ctx, 1.5f, false));
```

- [ ] **Step 7: Lang**

```json
  "item.avatarbending.tangle_mine": "Tangle Mine",
  "entity.avatarbending.tangle_mine": "Tangle Mine",
  "block.avatarbending.portable_water_pump": "Portable Water Pump"
```

- [ ] **Step 8: Run the GameTests to verify they pass**

Run: GAMETEST. Expected: all pass, including `waterdevicegametests.armedtangleminedetonatesoncontact`,
`waterdevicegametests.unarmedtangleminewaits`, `waterdevicegametests.portablepumpputsoutfireinitsradiusonly`.

- [ ] **Step 9: Prove the tests can fail**

1. Delete the `detonate();` call inside `tick` → `armedtangleminedetonatesoncontact` FAILS (timeout). Restore.
2. Set `ARM_TICKS = 0` → `unarmedtangleminewaits` FAILS. Restore.
3. Set `RADIUS = 1` → `portablepumpputsoutfireinitsradiusonly` FAILS on (3,1,3). Set `RADIUS = 16`
   → it FAILS on (13,1,10). Restore to 6.

- [ ] **Step 10: Commit**

```bash
git add src/main/java/com/avatarbending/entity/water/TangleMineEntity.java \
        src/main/java/com/avatarbending/item/water/TangleMineItem.java \
        src/main/java/com/avatarbending/block/water/PortableWaterPumpBlock.java \
        src/main/java/com/avatarbending/registry/WaterEntities.java \
        src/main/java/com/avatarbending/registry/WaterBlocks.java \
        src/main/java/com/avatarbending/registry/WaterItems.java \
        src/main/java/com/avatarbending/client/water/WaterClientSetup.java \
        src/main/java/com/avatarbending/gametest/water/WaterDeviceGameTests.java \
        src/main/resources/data/avatarbending/loot_tables/blocks/portable_water_pump.json \
        src/main/resources/assets/avatarbending/lang/en_us.json
git commit -m "feat(water-items): add Hakoda's floating tangle mine and the fire-suppressing portable water pump

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---
### Task 8: Travel and provisions — the water skin, Water Tribe foods, the swamp skiff

Water spec 5: the **water skin** is "the standard traveling kit; carries a bendable water
supply into deserts and cities. Refilled from any source, or from condensation and plant
draining. The single most important non-weapon item in the element." The **swamp skiff** is
"a flat-bottomed boat propelled by the rigid Foggy Swamp propeller motion; faster than a
vanilla boat for a bender." **Sea prunes, seaweed bread, seaweed noodles, seaweed cookies** —
"Water Tribe cuisine; sea prunes are the tribe's favorite. Minor cold-resistance and chi-regen
foods."

Water skin: `MAX_CHARGES = 8` in the stack's `Charges` NBT; right-clicking a water source
fills it (the source stays, like a glass bottle: water is renewable and 8 charges are a
carried supply, not a bucket); the durability bar shows the charge. The contract API
(`charges`, `consume`, `fill`) is what Plan A's scanner and Plan D's abilities call —
condensation (`ice_breath_condense`) and plant draining (`plantbending_drain`) refill it
through `fill`. Foods: each restores a little chi to a waterbender and keeps the eater warm
(freeze ticks held at zero) for a while. Skiff: a vanilla bamboo-raft-shaped boat (flat
bottom, `Boat.Type.BAMBOO`) whose controlling waterbender gets `SkiffRules` extra thrust on
water. Boat movement is simulated by the controlling client, so the boost runs wherever the
skiff is `isControlledByLocalInstance()`; the rider's element comes from the synced
`BenderData` (1A's `SSyncBenderPacket` keeps the local player's copy current).

**Files:**
- Create: `src/main/java/com/avatarbending/item/water/WaterSkinItem.java`
- Create: `src/main/java/com/avatarbending/item/water/WaterFoodItem.java`
- Create: `src/main/java/com/avatarbending/item/water/WaterFoodEffects.java`
- Create: `src/main/java/com/avatarbending/core/water/SkiffRules.java`
- Create: `src/main/java/com/avatarbending/entity/water/SwampSkiffEntity.java`
- Create: `src/main/java/com/avatarbending/item/water/SwampSkiffItem.java`
- Modify: `WaterItems.java`, `WaterEntities.java`, `client/water/WaterClientSetup.java`, `en_us.json`
- Test: `src/test/java/com/avatarbending/core/water/SkiffRulesTest.java`
- Test: `src/main/java/com/avatarbending/gametest/water/WaterProvisionGameTests.java`

**Interfaces:**
- Consumes: `BenderData`, `BenderCapability.sync(ServerPlayer)`, `Element` (1A);
  `WaterSoundCatalog.WATER_SKIN_FILL`, `SKIFF_PADDLE`; `WaterGameTestSupport`.
- Produces:
  - `WaterSkinItem` (contract): `MAX_CHARGES = 8`, `static int charges(ItemStack)`,
    `static boolean consume(ItemStack, int)`, `static void fill(ItemStack, int)`,
    `static ItemStack full()`; item id `avatarbending:water_skin` (the id Plan A's
    `WaterSourceScanner` looks up); `WaterItems.WATER_SKIN`.
  - `WaterFoodItem(Properties, float chiRestore, int warmthTicks, boolean returnsBowl)`;
    `WaterFoodEffects.apply(ServerPlayer, float chi, int warmthTicks)`,
    `WaterFoodEffects.keepWarm(ServerPlayer)` → `boolean`,
    `WaterFoodEffects.WARMTH_KEY = "avatarbending_water_warmth_until"`;
    `WaterItems.SEA_PRUNES`, `SEAWEED_BREAD`, `SEAWEED_NOODLES`, `SEAWEED_COOKIES`.
  - `SkiffRules` (pure): `BOOST_PER_TICK = 1.02`, `MAX_SPEED = 0.55`,
    `static double boostedSpeed(double current, boolean waterbender, boolean onWater)`.
  - `WaterEntities.SWAMP_SKIFF`; `WaterItems.SWAMP_SKIFF` (id `swamp_skiff`).

- [ ] **Step 1: Write the failing unit test for the skiff rule**

`src/test/java/com/avatarbending/core/water/SkiffRulesTest.java`:

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkiffRulesTest {
    @Test
    void aWaterbenderOnWaterGoesFaster() {
        assertTrue(SkiffRules.boostedSpeed(0.2, true, true) > 0.2);
    }

    @Test
    void aNonBenderGetsAnOrdinaryBoat() {
        assertEquals(0.2, SkiffRules.boostedSpeed(0.2, false, true), 1e-9);
    }

    @Test
    void noBoostOnLand() {
        assertEquals(0.2, SkiffRules.boostedSpeed(0.2, true, false), 1e-9);
    }

    @Test
    void theBoostIsCapped() {
        assertEquals(SkiffRules.MAX_SPEED, SkiffRules.boostedSpeed(0.54, true, true), 1e-9);
        assertEquals(0.9, SkiffRules.boostedSpeed(0.9, true, true), 1e-9, "never slows a faster boat down");
    }

    @Test
    void aStillSkiffStaysStill() {
        assertEquals(0.0, SkiffRules.boostedSpeed(0.0, true, true), 1e-9);
    }

    @Test
    void steadyStateIsAboutAQuarterFasterThanAVanillaBoat() {
        // Vanilla boat on water: v' = 0.9 v + a (friction 0.9). With the boost: v' = (0.9 v + a) * k.
        double a = 0.04, vanilla = a / (1 - 0.9), boosted = SkiffRules.BOOST_PER_TICK * a / (1 - 0.9 * SkiffRules.BOOST_PER_TICK);
        assertTrue(boosted / vanilla > 1.15 && boosted / vanilla < 1.35, "ratio " + boosted / vanilla);
    }
}
```

- [ ] **Step 2: Run to verify it fails**

Run: UNIT-ONE with `com.avatarbending.core.water.SkiffRulesTest`
Expected: FAIL — `cannot find symbol: class SkiffRules`.

- [ ] **Step 3: Implement `SkiffRules`**

`src/main/java/com/avatarbending/core/water/SkiffRules.java`:

```java
package com.avatarbending.core.water;

/**
 * The swamp skiff (water spec 5): a flat-bottomed boat propelled by the rigid Foggy Swamp
 * propeller motion, faster than a vanilla boat for a bender. Pure.
 *
 * <p>Applied once per tick on top of vanilla boat physics (friction 0.9 on water), a
 * multiplier k settles at k/(1-0.9k) times the paddle acceleration instead of 1/(1-0.9):
 * k = 1.02 is about 24% faster at steady state.
 */
public final class SkiffRules {
    public static final double BOOST_PER_TICK = 1.02;
    public static final double MAX_SPEED = 0.55;

    private SkiffRules() {}

    /** Horizontal speed (blocks/tick) after this tick's bending thrust. */
    public static double boostedSpeed(double current, boolean waterbender, boolean onWater) {
        if (!waterbender || !onWater || current <= 0.0) return current;
        if (current >= MAX_SPEED) return current;
        return Math.min(MAX_SPEED, current * BOOST_PER_TICK);
    }
}
```

- [ ] **Step 4: Run the unit test to verify it passes**

Run: UNIT-ONE with `com.avatarbending.core.water.SkiffRulesTest`. Expected: PASS, 6 tests.

- [ ] **Step 5: Write the failing GameTests**

`src/main/java/com/avatarbending/gametest/water/WaterProvisionGameTests.java`:

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.entity.water.SwampSkiffEntity;
import com.avatarbending.item.water.WaterFoodEffects;
import com.avatarbending.item.water.WaterSkinItem;
import com.avatarbending.registry.WaterEntities;
import com.avatarbending.registry.WaterItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Water spec 5: the water skin, Water Tribe foods, and the swamp skiff. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterProvisionGameTests {
    private WaterProvisionGameTests() {}

    @GameTest(template = "empty")
    public static void waterSkinFillsFromAWaterSource(GameTestHelper helper) {
        WaterGameTestSupport.floor(helper, Blocks.STONE);
        helper.setBlock(2, 0, 4, Blocks.WATER); // a one-block pool set into the floor
        // Standing at (2,1,2) and pitched 45 degrees down, the look ray meets the pool surface.
        ServerPlayer player = WaterGameTestSupport.player(helper, "wt-skin", 2, 1, 2, 0f, 45f);
        ItemStack skin = new ItemStack(WaterItems.WATER_SKIN.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, skin);
        helper.assertTrue(WaterSkinItem.charges(skin) == 0, "setup: a new skin is empty");

        WaterItems.WATER_SKIN.get().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);

        helper.assertTrue(WaterSkinItem.charges(skin) == WaterSkinItem.MAX_CHARGES,
                "right-clicking a water source must fill the skin, got " + WaterSkinItem.charges(skin));
        helper.assertBlockPresent(Blocks.WATER, 2, 0, 4); // like a bottle, the source stays
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void waterSkinConsumesAndRefusesOverdraw(GameTestHelper helper) {
        ItemStack skin = WaterSkinItem.full();
        helper.assertTrue(WaterSkinItem.consume(skin, 3), "drawing 3 of 8 must succeed");
        helper.assertTrue(WaterSkinItem.charges(skin) == 5, "5 left, got " + WaterSkinItem.charges(skin));
        helper.assertFalse(WaterSkinItem.consume(skin, 6), "drawing more than is left must fail");
        helper.assertTrue(WaterSkinItem.charges(skin) == 5, "a refused draw must not change the skin");
        WaterSkinItem.fill(skin, 100);
        helper.assertTrue(WaterSkinItem.charges(skin) == WaterSkinItem.MAX_CHARGES, "filling is capped");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void seaweedNoodlesWarmAndRestoreChi(GameTestHelper helper) {
        WaterGameTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer player = WaterGameTestSupport.player(helper, "wt-food", 2, 1, 2, 0f, 0f);
        BenderState state = WaterGameTestSupport.bender(player).state();
        state.forceElement(Element.WATER);
        state.chi().spend(50f);
        float chiBefore = state.chi().get();
        player.setTicksFrozen(100);
        ItemStack noodles = new ItemStack(WaterItems.SEAWEED_NOODLES.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, noodles);

        ItemStack left = WaterItems.SEAWEED_NOODLES.get().finishUsingItem(noodles, helper.getLevel(), player);

        helper.assertTrue(state.chi().get() > chiBefore, "Water Tribe food must restore a waterbender's chi");
        helper.assertTrue(player.getTicksFrozen() == 0, "eating must warm the player at once");
        player.setTicksFrozen(80);
        helper.assertTrue(WaterFoodEffects.keepWarm(player), "the warmth must last beyond the meal");
        helper.assertTrue(player.getTicksFrozen() == 0, "keepWarm must thaw the player");
        helper.assertTrue(left.is(net.minecraft.world.item.Items.BOWL), "noodles leave the bowl, got " + left);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void swampSkiffLaunchesOntoWater(GameTestHelper helper) {
        WaterGameTestSupport.floor(helper, Blocks.STONE);
        for (int x = 3; x <= 7; x++) {
            for (int z = 5; z <= 9; z++) helper.setBlock(x, 0, z, Blocks.WATER);
        }
        // Standing on the pool edge, pitched 35 degrees down: the ray meets the water near the pool centre
        // (z ~ 7), so the whole skiff hull clears the stone rim.
        ServerPlayer player = WaterGameTestSupport.player(helper, "wt-skiff", 5, 1, 4, 0f, 35f);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WaterItems.SWAMP_SKIFF.get()));

        WaterItems.SWAMP_SKIFF.get().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);

        List<SwampSkiffEntity> skiffs = helper.getEntities(WaterEntities.SWAMP_SKIFF.get(), new BlockPos(5, 1, 7), 5.0);
        helper.assertTrue(skiffs.size() == 1, "one skiff must be launched onto the water, found " + skiffs.size());
        helper.assertTrue(skiffs.get(0).getVariant() == Boat.Type.BAMBOO, "the skiff is flat-bottomed (raft hull)");
        helper.assertTrue(skiffs.get(0).getDropItem() == WaterItems.SWAMP_SKIFF.get(), "a broken skiff drops a skiff");
        helper.succeed();
    }
}
```

- [ ] **Step 6: Run to verify it fails**

Run: GAMETEST. Expected: compilation FAILS (`WaterSkinItem`, `WaterItems.SEAWEED_NOODLES`, ...).

- [ ] **Step 7: The water skin**

`src/main/java/com/avatarbending/item/water/WaterSkinItem.java`:

```java
package com.avatarbending.item.water;

import com.avatarbending.core.water.WaterSoundCatalog;
import com.avatarbending.registry.WaterItems;
import com.avatarbending.sound.water.WaterSoundPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.List;

/**
 * The water skin / pouch (water spec 5): the standard traveling kit that carries a bendable
 * water supply into deserts and cities. Right-click a water source to fill it; waterbending
 * draws from it ({@link #consume}); condensation and plant draining refill it ({@link #fill}).
 */
public class WaterSkinItem extends Item {
    public static final int MAX_CHARGES = 8;
    public static final String TAG = "Charges";
    private static final int BAR_COLOR = 0x3F76E4;

    public WaterSkinItem(Properties properties) {
        super(properties);
    }

    public static int charges(ItemStack stack) {
        return stack.hasTag() ? Mth.clamp(stack.getTag().getInt(TAG), 0, MAX_CHARGES) : 0;
    }

    public static void fill(ItemStack stack, int amount) {
        if (amount <= 0) return;
        stack.getOrCreateTag().putInt(TAG, Math.min(MAX_CHARGES, charges(stack) + amount));
    }

    /** Draws {@code amount} charges; returns false and changes nothing if there are not enough. */
    public static boolean consume(ItemStack stack, int amount) {
        if (amount <= 0) return true;
        int have = charges(stack);
        if (have < amount) return false;
        stack.getOrCreateTag().putInt(TAG, have - amount);
        return true;
    }

    public static ItemStack full() {
        ItemStack stack = new ItemStack(WaterItems.WATER_SKIN.get());
        fill(stack, MAX_CHARGES);
        return stack;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() != HitResult.Type.BLOCK
                || !level.getFluidState(hit.getBlockPos()).is(FluidTags.WATER)
                || charges(stack) >= MAX_CHARGES) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide) {
            fill(stack, MAX_CHARGES);
            WaterSoundPlayer.play(player, WaterSoundCatalog.WATER_SKIN_FILL);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return charges(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0f * charges(stack) / MAX_CHARGES);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return BAR_COLOR;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.avatarbending.water_skin.charges", charges(stack), MAX_CHARGES));
    }
}
```

- [ ] **Step 8: Foods**

`src/main/java/com/avatarbending/item/water/WaterFoodEffects.java`:

```java
package com.avatarbending.item.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Water Tribe cuisine (water spec 5): minor cold resistance and chi regeneration. Warmth is a
 * game-time deadline in the player's persisted Forge NBT; while it lasts, freezing never
 * accumulates. Chi goes only to waterbenders.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class WaterFoodEffects {
    public static final String WARMTH_KEY = "avatarbending_water_warmth_until";

    private WaterFoodEffects() {}

    public static void apply(ServerPlayer player, float chi, int warmthTicks) {
        if (chi > 0f) {
            BenderData.of(player).ifPresent(data -> {
                if (data.state().getElement() == Element.WATER) {
                    data.state().chi().refund(chi);
                    BenderCapability.sync(player);
                }
            });
        }
        if (warmthTicks > 0) {
            CompoundTag persisted = persisted(player);
            long until = player.level().getGameTime() + warmthTicks;
            persisted.putLong(WARMTH_KEY, Math.max(persisted.getLong(WARMTH_KEY), until));
            player.setTicksFrozen(0);
        }
    }

    /** Thaws the player while their meal's warmth lasts. Returns true if it thawed anything. */
    public static boolean keepWarm(ServerPlayer player) {
        if (player.level().getGameTime() >= persisted(player).getLong(WARMTH_KEY)) return false;
        if (player.getTicksFrozen() <= 0) return false;
        player.setTicksFrozen(0);
        return true;
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player) keepWarm(player);
    }

    private static CompoundTag persisted(Player player) {
        CompoundTag root = player.getPersistentData();
        CompoundTag persisted = root.getCompound(Player.PERSISTED_NBT_TAG);
        root.put(Player.PERSISTED_NBT_TAG, persisted);
        return persisted;
    }
}
```

`src/main/java/com/avatarbending/item/water/WaterFoodItem.java`:

```java
package com.avatarbending.item.water;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** Sea prunes, seaweed bread, seaweed noodles, seaweed cookies (water spec 5). */
public class WaterFoodItem extends Item {
    private final float chiRestore;
    private final int warmthTicks;
    private final boolean returnsBowl;

    public WaterFoodItem(Properties properties, float chiRestore, int warmthTicks, boolean returnsBowl) {
        super(properties);
        this.chiRestore = chiRestore;
        this.warmthTicks = warmthTicks;
        this.returnsBowl = returnsBowl;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (entity instanceof ServerPlayer player) WaterFoodEffects.apply(player, chiRestore, warmthTicks);
        if (!returnsBowl || (entity instanceof Player p && p.getAbilities().instabuild)) return result;
        if (result.isEmpty()) return new ItemStack(Items.BOWL);
        if (entity instanceof Player p) {
            ItemStack bowl = new ItemStack(Items.BOWL);
            if (!p.getInventory().add(bowl)) p.drop(bowl, false);
        }
        return result;
    }
}
```

- [ ] **Step 9: The swamp skiff**

`src/main/java/com/avatarbending/entity/water/SwampSkiffEntity.java`:

```java
package com.avatarbending.entity.water;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.avatarbending.core.water.SkiffRules;
import com.avatarbending.core.water.WaterSoundCatalog;
import com.avatarbending.registry.WaterItems;
import com.avatarbending.registry.WaterSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The Foggy Swamp skiff (water spec 5): a flat-bottomed boat (vanilla bamboo-raft hull) that a
 * waterbender propels faster than a vanilla boat. Vanilla boats are simulated by the
 * controlling client, so the thrust applies wherever this instance is locally controlled.
 */
public class SwampSkiffEntity extends Boat {
    public SwampSkiffEntity(EntityType<? extends Boat> type, Level level) {
        super(type, level);
        setVariant(Boat.Type.BAMBOO);
    }

    @Override
    public void tick() {
        super.tick();
        if (!isControlledByLocalInstance() || !(getControllingPassenger() instanceof Player rider)) return;
        boolean bender = BenderData.of(rider).map(d -> d.state().getElement() == Element.WATER).orElse(false);
        boolean onWater = level().getFluidState(blockPosition()).is(FluidTags.WATER)
                || level().getFluidState(blockPosition().below()).is(FluidTags.WATER);
        Vec3 motion = getDeltaMovement();
        double speed = motion.horizontalDistance();
        double boosted = SkiffRules.boostedSpeed(speed, bender, onWater);
        if (boosted > speed && speed > 1.0e-4) {
            double k = boosted / speed;
            setDeltaMovement(motion.x * k, motion.y, motion.z * k);
        }
    }

    @Override
    public Item getDropItem() {
        return WaterItems.SWAMP_SKIFF.get();
    }

    @Override
    protected SoundEvent getPaddleSound() {
        return WaterSounds.get(WaterSoundCatalog.SKIFF_PADDLE);
    }
}
```

`src/main/java/com/avatarbending/item/water/SwampSkiffItem.java`:

```java
package com.avatarbending.item.water;

import com.avatarbending.entity.water.SwampSkiffEntity;
import com.avatarbending.registry.WaterEntities;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Launches a swamp skiff where the player is looking, like a vanilla boat item. */
public class SwampSkiffItem extends Item {
    public SwampSkiffItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
        if (hit.getType() != HitResult.Type.BLOCK) return InteractionResultHolder.pass(stack);
        Vec3 at = hit.getLocation();
        SwampSkiffEntity skiff = new SwampSkiffEntity(WaterEntities.SWAMP_SKIFF.get(), level);
        skiff.setPos(at.x, at.y, at.z);
        skiff.setYRot(player.getYRot());
        if (!level.noCollision(skiff, skiff.getBoundingBox())) return InteractionResultHolder.fail(stack);
        if (!level.isClientSide) {
            level.addFreshEntity(skiff);
            if (!player.getAbilities().instabuild) stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
```

- [ ] **Step 10: Register**

Append to `WaterEntities.java` (import `SwampSkiffEntity`):

```java
    // ---- Plan B Task 8 ----
    public static final RegistryObject<EntityType<SwampSkiffEntity>> SWAMP_SKIFF = ENTITIES.register("swamp_skiff",
            () -> EntityType.Builder.<SwampSkiffEntity>of(SwampSkiffEntity::new, MobCategory.MISC)
                    .sized(1.375f, 0.5625f).clientTrackingRange(10)
                    .build("avatarbending:swamp_skiff"));
```

Append to `WaterItems.java` (imports `WaterSkinItem`, `WaterFoodItem`, `SwampSkiffItem`,
`net.minecraft.world.food.FoodProperties`):

```java
    // ---- Plan B Task 8: travel and provisions (water spec 5) ----
    public static final RegistryObject<Item> WATER_SKIN = ITEMS.register("water_skin",
            () -> new WaterSkinItem(new Item.Properties().stacksTo(1)));
    /** The tribe's favorite. */
    public static final RegistryObject<Item> SEA_PRUNES = ITEMS.register("sea_prunes",
            () -> new WaterFoodItem(new Item.Properties().food(new FoodProperties.Builder()
                    .nutrition(3).saturationMod(0.4f).build()), 8.0f, 600, false));
    public static final RegistryObject<Item> SEAWEED_BREAD = ITEMS.register("seaweed_bread",
            () -> new WaterFoodItem(new Item.Properties().food(new FoodProperties.Builder()
                    .nutrition(5).saturationMod(0.6f).build()), 4.0f, 1200, false));
    public static final RegistryObject<Item> SEAWEED_NOODLES = ITEMS.register("seaweed_noodles",
            () -> new WaterFoodItem(new Item.Properties().stacksTo(1).food(new FoodProperties.Builder()
                    .nutrition(6).saturationMod(0.7f).build()), 6.0f, 2400, true));
    public static final RegistryObject<Item> SEAWEED_COOKIES = ITEMS.register("seaweed_cookies",
            () -> new WaterFoodItem(new Item.Properties().food(new FoodProperties.Builder()
                    .nutrition(2).saturationMod(0.1f).fast().build()), 3.0f, 300, false));
    public static final RegistryObject<Item> SWAMP_SKIFF = ITEMS.register("swamp_skiff",
            () -> new SwampSkiffItem(new Item.Properties().stacksTo(1)));
```

- [ ] **Step 11: Renderer**

Add to `WaterClientSetup.registerRenderers` (import
`net.minecraft.client.renderer.entity.BoatRenderer`):

```java
        // BoatRenderer picks the raft model and texture from the boat's variant (BAMBOO).
        event.registerEntityRenderer(WaterEntities.SWAMP_SKIFF.get(), ctx -> new BoatRenderer(ctx, false));
```

- [ ] **Step 12: Lang**

```json
  "item.avatarbending.water_skin": "Water Skin",
  "item.avatarbending.water_skin.charges": "Water: %s / %s",
  "item.avatarbending.sea_prunes": "Sea Prunes",
  "item.avatarbending.seaweed_bread": "Seaweed Bread",
  "item.avatarbending.seaweed_noodles": "Seaweed Noodles",
  "item.avatarbending.seaweed_cookies": "Seaweed Cookies",
  "item.avatarbending.swamp_skiff": "Swamp Skiff",
  "entity.avatarbending.swamp_skiff": "Swamp Skiff"
```

- [ ] **Step 13: Run the GameTests to verify they pass**

Run: GAMETEST. Expected: all pass, including `waterprovisiongametests.waterskinfillsfromawatersource`,
`waterprovisiongametests.waterskinconsumesandrefusesoverdraw`,
`waterprovisiongametests.seaweednoodleswarmandrestorechi`,
`waterprovisiongametests.swampskifflaunchesontowater`.

- [ ] **Step 14: Prove the tests can fail**

1. In `WaterSkinItem.use` change `ClipContext.Fluid.SOURCE_ONLY` to `ClipContext.Fluid.NONE`
   → `waterskinfillsfromawatersource` FAILS (the ray passes through the water). Restore.
2. In `consume` delete `if (have < amount) return false;` → `waterskinconsumesandrefusesoverdraw` FAILS. Restore.
3. In `WaterFoodEffects.apply` delete `data.state().chi().refund(chi);` → `seaweednoodleswarmandrestorechi` FAILS. Restore.
4. Delete `setVariant(Boat.Type.BAMBOO);` → `swampskifflaunchesontowater` FAILS. Restore.
5. In `SkiffRules.boostedSpeed` return `current` unconditionally → `SkiffRulesTest.aWaterbenderOnWaterGoesFaster` FAILS. Restore.

- [ ] **Step 15: Commit**

```bash
git add src/main/java/com/avatarbending/item/water/WaterSkinItem.java \
        src/main/java/com/avatarbending/item/water/WaterFoodItem.java \
        src/main/java/com/avatarbending/item/water/WaterFoodEffects.java \
        src/main/java/com/avatarbending/core/water/SkiffRules.java \
        src/main/java/com/avatarbending/entity/water/SwampSkiffEntity.java \
        src/main/java/com/avatarbending/item/water/SwampSkiffItem.java \
        src/main/java/com/avatarbending/registry/WaterItems.java \
        src/main/java/com/avatarbending/registry/WaterEntities.java \
        src/main/java/com/avatarbending/client/water/WaterClientSetup.java \
        src/main/java/com/avatarbending/gametest/water/WaterProvisionGameTests.java \
        src/test/java/com/avatarbending/core/water/SkiffRulesTest.java \
        src/main/resources/assets/avatarbending/lang/en_us.json
git commit -m "feat(water-items): add the water skin, Water Tribe foods and the bender-propelled swamp skiff

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---
### Task 9: The Spirit Oasis spring and the one-per-world vial

Water spec 5: **vial of Spirit Oasis water** — "special properties — canonically revived Aang
after a fatal lightning strike. **One-use, one-per-world from the oasis, revives on death**."
Spec 3: the Spirit Oasis "is where the vial of Spirit Oasis water is obtained, once."
Architecture: Plan B owns the `spirit_oasis_spring` block (right-click with a glass bottle →
the vial, tracked in `SavedData`); Plan C places it in the oasis pond.

The spring is unbreakable (a structure fixture; a breakable quest block is a soft-lock — the
1E Task 2 review finding). The claim lives in the **overworld's** data storage under
`avatarbending_spirit_oasis_vial`, so it is one per world however many oases generate. The
vial revives from anywhere in the inventory (off hand, main hand, then the rest): the death is
cancelled, health refilled, burning, freezing and every effect cleared, a short regeneration
given — Katara's revival of Aang. Like the Totem of Undying it does not stop damage that
bypasses invulnerability (`/kill`, the void).

**Files:**
- Create: `src/main/java/com/avatarbending/culture/water/SpiritOasisSpringData.java`
- Create: `src/main/java/com/avatarbending/block/water/SpiritOasisSpringBlock.java`
- Create: `src/main/java/com/avatarbending/item/water/SpiritOasisVialItem.java`
- Create: `src/main/java/com/avatarbending/item/water/SpiritVialEvents.java`
- Modify: `WaterBlocks.java`, `WaterItems.java`, `en_us.json`
- Test: `src/main/java/com/avatarbending/gametest/water/SpiritOasisGameTests.java`

**Interfaces:**
- Consumes: `WaterSoundCatalog.SPRING_DRAW`, `VIAL_REVIVE`; `WaterGameTestSupport`.
- Produces: `WaterBlocks.SPIRIT_OASIS_SPRING` (id `spirit_oasis_spring`, **Plan C places it in
  the Spirit Oasis pond**); `WaterItems.SPIRIT_OASIS_SPRING` (block item, creative/op use),
  `WaterItems.SPIRIT_OASIS_VIAL` (id `spirit_oasis_vial`);
  `SpiritOasisSpringData.get(MinecraftServer)`, `isClaimed()`, `claimedBy()`, `claimedName()`,
  `claim(UUID, String)`, `reset()`, `NAME`;
  `SpiritOasisSpringBlock.draw(ServerPlayer, ItemStack bottle)` → `boolean`;
  `SpiritVialEvents.tryRevive(ServerPlayer, DamageSource)` → `boolean`.

- [ ] **Step 1: Write the failing GameTests**

`src/main/java/com/avatarbending/gametest/water/SpiritOasisGameTests.java`:

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.culture.water.SpiritOasisSpringData;
import com.avatarbending.item.water.SpiritVialEvents;
import com.avatarbending.registry.WaterBlocks;
import com.avatarbending.registry.WaterItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Water spec 3 and 5: the vial of Spirit Oasis water, one per world, revives once. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class SpiritOasisGameTests {
    private SpiritOasisGameTests() {}

    private static void useSpring(GameTestHelper helper, ServerPlayer player, BlockPos rel) {
        BlockPos abs = helper.absolutePos(rel);
        helper.getLevel().getBlockState(abs).use(helper.getLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
    }

    @GameTest(template = "empty")
    public static void springGivesExactlyOneVialPerWorld(GameTestHelper helper) {
        WaterGameTestSupport.floor(helper, Blocks.STONE);
        // The claim is world-wide state: start this test from an unclaimed world.
        SpiritOasisSpringData.get(helper.getLevel().getServer()).reset();
        BlockPos spring = new BlockPos(3, 1, 4);
        helper.setBlock(spring, WaterBlocks.SPIRIT_OASIS_SPRING.get());

        ServerPlayer first = WaterGameTestSupport.player(helper, "wt-oasis1", 3, 1, 2, 0f, 30f);
        first.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
        useSpring(helper, first, spring);
        helper.assertTrue(first.getInventory().countItem(WaterItems.SPIRIT_OASIS_VIAL.get()) == 1,
                "the first bottle held to the spring must become the vial");
        helper.assertTrue(first.getInventory().countItem(Items.GLASS_BOTTLE) == 0, "the bottle is used up");

        ServerPlayer second = WaterGameTestSupport.player(helper, "wt-oasis2", 5, 1, 2, 0f, 30f);
        second.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
        useSpring(helper, second, spring);
        helper.assertTrue(second.getInventory().countItem(WaterItems.SPIRIT_OASIS_VIAL.get()) == 0,
                "the spring gives its water only once per world");
        helper.assertTrue(second.getInventory().countItem(Items.GLASS_BOTTLE) == 1, "a refused bottle is kept");
        helper.assertTrue(SpiritOasisSpringData.get(helper.getLevel().getServer()).isClaimed(), "the claim is recorded");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void vialRevivesOnceThenIsSpent(GameTestHelper helper) {
        WaterGameTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer player = WaterGameTestSupport.player(helper, "wt-vial", 2, 1, 2, 0f, 0f);
        player.getInventory().add(new ItemStack(WaterItems.SPIRIT_OASIS_VIAL.get()));
        player.setHealth(0.0f);
        player.setSecondsOnFire(5);

        boolean firstDeathCancelled = ForgeHooks.onLivingDeath(player, player.damageSources().generic());

        helper.assertTrue(firstDeathCancelled, "the vial must cancel a death");
        helper.assertTrue(player.getHealth() == player.getMaxHealth(), "spirit water restores full health");
        helper.assertFalse(player.isOnFire(), "and puts out the fire");
        helper.assertTrue(player.getInventory().countItem(WaterItems.SPIRIT_OASIS_VIAL.get()) == 0, "one use");
        helper.assertFalse(SpiritVialEvents.tryRevive(player, player.damageSources().generic()),
                "with the vial spent there is no second revival");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void vialDoesNotStopTheVoid(GameTestHelper helper) {
        WaterGameTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer player = WaterGameTestSupport.player(helper, "wt-void", 2, 1, 2, 0f, 0f);
        player.getInventory().add(new ItemStack(WaterItems.SPIRIT_OASIS_VIAL.get()));
        boolean cancelled = ForgeHooks.onLivingDeath(player, player.damageSources().fellOutOfWorld());
        helper.assertFalse(cancelled, "like a totem, the vial cannot save a player from the void");
        helper.assertTrue(player.getInventory().countItem(WaterItems.SPIRIT_OASIS_VIAL.get()) == 1, "and is not spent");
        helper.succeed();
    }
}
```

- [ ] **Step 2: Run to verify it fails**

Run: GAMETEST. Expected: compilation FAILS (`SpiritOasisSpringData`, `WaterBlocks.SPIRIT_OASIS_SPRING`, ...).

- [ ] **Step 3: The world-wide claim**

`src/main/java/com/avatarbending/culture/water/SpiritOasisSpringData.java`:

```java
package com.avatarbending.culture.water;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.UUID;

/**
 * Whether this world's Spirit Oasis has already given its one vial (water spec 3 and 5).
 * Stored in the overworld's data storage so it is one per world, not one per oasis.
 * 1.20.1 has no SavedData.Factory: DimensionDataStorage.computeIfAbsent(load, create, name).
 */
public class SpiritOasisSpringData extends SavedData {
    public static final String NAME = "avatarbending_spirit_oasis_vial";

    private UUID claimedBy;
    private String claimedName = "";

    public static SpiritOasisSpringData get(MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(SpiritOasisSpringData::load, SpiritOasisSpringData::new, NAME);
    }

    public static SpiritOasisSpringData load(CompoundTag tag) {
        SpiritOasisSpringData data = new SpiritOasisSpringData();
        if (tag.hasUUID("ClaimedBy")) data.claimedBy = tag.getUUID("ClaimedBy");
        data.claimedName = tag.getString("ClaimedName");
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        if (claimedBy != null) tag.putUUID("ClaimedBy", claimedBy);
        tag.putString("ClaimedName", claimedName);
        return tag;
    }

    public boolean isClaimed() { return claimedBy != null; }
    public UUID claimedBy() { return claimedBy; }
    public String claimedName() { return claimedName; }

    public void claim(UUID player, String name) {
        claimedBy = player;
        claimedName = name == null ? "" : name;
        setDirty();
    }

    /** Clears the claim (operators and tests). */
    public void reset() {
        claimedBy = null;
        claimedName = "";
        setDirty();
    }
}
```

- [ ] **Step 4: The spring block**

`src/main/java/com/avatarbending/block/water/SpiritOasisSpringBlock.java`:

```java
package com.avatarbending.block.water;

import com.avatarbending.core.water.WaterSoundCatalog;
import com.avatarbending.culture.water.SpiritOasisSpringData;
import com.avatarbending.registry.WaterItems;
import com.avatarbending.sound.water.WaterSoundPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The spring in the Spirit Oasis pond (water spec 3): a glass bottle held to it becomes the
 * vial of Spirit Oasis water, once per world. Unbreakable; Plan C places it.
 */
public class SpiritOasisSpringBlock extends Block {
    public SpiritOasisSpringBlock(Properties properties) {
        super(properties);
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer serverPlayer)) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(Items.GLASS_BOTTLE)) {
            player.displayClientMessage(Component.translatable("message.avatarbending.spirit_spring.hint"), true);
            return InteractionResult.CONSUME;
        }
        draw(serverPlayer, held);
        return InteractionResult.CONSUME;
    }

    /** Fills the held bottle with spirit water if this world's spring has not given it yet. */
    public static boolean draw(ServerPlayer player, ItemStack bottle) {
        SpiritOasisSpringData data = SpiritOasisSpringData.get(player.server);
        if (data.isClaimed()) {
            player.displayClientMessage(Component.translatable("message.avatarbending.spirit_spring.given",
                    data.claimedName()), true);
            return false;
        }
        data.claim(player.getUUID(), player.getGameProfile().getName());
        if (!player.getAbilities().instabuild) bottle.shrink(1);
        ItemStack vial = new ItemStack(WaterItems.SPIRIT_OASIS_VIAL.get());
        if (!player.getInventory().add(vial)) player.drop(vial, false);
        WaterSoundPlayer.play(player, WaterSoundCatalog.SPRING_DRAW);
        player.displayClientMessage(Component.translatable("message.avatarbending.spirit_spring.granted"), false);
        return true;
    }
}
```

- [ ] **Step 5: The vial and the revival**

`src/main/java/com/avatarbending/item/water/SpiritOasisVialItem.java`:

```java
package com.avatarbending.item.water;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** The vial of Spirit Oasis water (water spec 5): carried, it revives its bearer once. */
public class SpiritOasisVialItem extends Item {
    public SpiritOasisVialItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.avatarbending.spirit_oasis_vial.tooltip"));
    }
}
```

`src/main/java/com/avatarbending/item/water/SpiritVialEvents.java`:

```java
package com.avatarbending.item.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.water.WaterSoundCatalog;
import com.avatarbending.sound.water.WaterSoundPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The Spirit Oasis vial's revival (water spec 5: it revived Aang after a fatal lightning
 * strike). Runs at normal priority so it cancels the death before lower-priority listeners
 * (the betrothal death marker, Task 10) see it.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class SpiritVialEvents {
    private SpiritVialEvents() {}

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && tryRevive(player, event.getSource())) {
            event.setCanceled(true);
        }
    }

    public static boolean tryRevive(ServerPlayer player, DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        ItemStack vial = findVial(player);
        if (vial.isEmpty()) return false;
        vial.shrink(1);
        player.setHealth(player.getMaxHealth());
        player.removeAllEffects();
        player.clearFire();
        player.setTicksFrozen(0);
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
        player.serverLevel().sendParticles(ParticleTypes.GLOW, player.getX(), player.getY() + 1.0, player.getZ(),
                30, 0.4, 0.8, 0.4, 0.05);
        WaterSoundPlayer.play(player, WaterSoundCatalog.VIAL_REVIVE);
        player.displayClientMessage(Component.translatable("message.avatarbending.spirit_vial.revived"), false);
        return true;
    }

    private static ItemStack findVial(Player player) {
        if (player.getOffhandItem().getItem() instanceof SpiritOasisVialItem) return player.getOffhandItem();
        if (player.getMainHandItem().getItem() instanceof SpiritOasisVialItem) return player.getMainHandItem();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.getItem() instanceof SpiritOasisVialItem) return stack;
        }
        return ItemStack.EMPTY;
    }
}
```

- [ ] **Step 6: Register**

Append to `WaterBlocks.java` (import `SpiritOasisSpringBlock`):

```java
    // ---- Plan B Task 9: placed by Plan C in the Spirit Oasis pond ----
    public static final RegistryObject<Block> SPIRIT_OASIS_SPRING = BLOCKS.register("spirit_oasis_spring",
            () -> new SpiritOasisSpringBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WATER).strength(-1.0f, 3600000.0f).noLootTable()
                    .lightLevel(state -> 12).sound(SoundType.AMETHYST)));
```

Append to `WaterItems.java` (imports `SpiritOasisVialItem`, `net.minecraft.world.item.Rarity`):

```java
    // ---- Plan B Task 9 ----
    public static final RegistryObject<Item> SPIRIT_OASIS_SPRING = ITEMS.register("spirit_oasis_spring",
            () -> new BlockItem(WaterBlocks.SPIRIT_OASIS_SPRING.get(), new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> SPIRIT_OASIS_VIAL = ITEMS.register("spirit_oasis_vial",
            () -> new SpiritOasisVialItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
```

- [ ] **Step 7: Lang**

```json
  "block.avatarbending.spirit_oasis_spring": "Spirit Oasis Spring",
  "item.avatarbending.spirit_oasis_vial": "Vial of Spirit Oasis Water",
  "item.avatarbending.spirit_oasis_vial.tooltip": "Water from the Spirit Oasis. Revives its bearer once.",
  "message.avatarbending.spirit_spring.hint": "Hold an empty glass bottle to the spring",
  "message.avatarbending.spirit_spring.given": "The spring has already given its water to %s",
  "message.avatarbending.spirit_spring.granted": "The spirits of the oasis fill your vial",
  "message.avatarbending.spirit_vial.revived": "The spirit water brings you back"
```

- [ ] **Step 8: Run the GameTests to verify they pass**

Run: GAMETEST. Expected: all pass, including `spiritoasisgametests.springgivesexactlyonevialperworld`,
`spiritoasisgametests.vialrevivesoncethenisspent`, `spiritoasisgametests.vialdoesnotstopthevoid`.

- [ ] **Step 9: Prove the tests can fail**

1. In `draw` delete `data.claim(...)` → `springgivesexactlyonevialperworld` FAILS (second player gets a vial). Restore.
2. Delete `vial.shrink(1);` → `vialrevivesoncethenisspent` FAILS. Restore.
3. Delete the `event.setCanceled(true);` line → `vialrevivesoncethenisspent` FAILS (death not cancelled). Restore.
4. Delete the `BYPASSES_INVULNERABILITY` check → `vialdoesnotstopthevoid` FAILS. Restore.

- [ ] **Step 10: Commit**

```bash
git add src/main/java/com/avatarbending/culture/water/SpiritOasisSpringData.java \
        src/main/java/com/avatarbending/block/water/SpiritOasisSpringBlock.java \
        src/main/java/com/avatarbending/item/water/SpiritOasisVialItem.java \
        src/main/java/com/avatarbending/item/water/SpiritVialEvents.java \
        src/main/java/com/avatarbending/registry/WaterBlocks.java \
        src/main/java/com/avatarbending/registry/WaterItems.java \
        src/main/java/com/avatarbending/gametest/water/SpiritOasisGameTests.java \
        src/main/resources/assets/avatarbending/lang/en_us.json
git commit -m "feat(water-culture): add the Spirit Oasis spring and its one-per-world reviving vial

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 10: Betrothal necklaces and armbands

Water spec 6: "a **hand-carved** stone pendant on a choker, made by the giver and worn by the
recipient ... **there is no single standard design** ... In-game: a craftable pendant with a
**player-chosen carved motif**, given to another player. Both parties gain a small linked buff
— **shared chi regen while nearby**, and a **death-location marker for the partner**. The
**armband** variant is included so the item is not gendered. The heirloom case matters too: an
inherited necklace **carries the carver's name** ... a loot item found in the Southern village
ruins." Spec 5: "a blue stone pendant on a navy choker, made by the giver."

Mechanics: crafting stamps the crafter as `Carver`; sneak-use cycles the carved motif (the
Water Tribe insignia, the full moon, the ocean wave) until it is given; using it on another
player binds both `WaterProfile.betrothedTo` to each other and moves the pendant into the
recipient's inventory stamped with giver and recipient; either partner already betrothed
refuses. Nearby partners (same dimension, within 16 blocks) each regain 1 extra chi per second
if they are benders. When a betrothed player dies (and nothing cancelled the death), the
partner gets a marker — name, coordinates, dimension — stored in `SavedData` so an offline
partner receives it on login; right-clicking one's pendant repeats it.

**Files:**
- Create: `src/main/java/com/avatarbending/core/water/BetrothalRules.java`
- Create: `src/main/java/com/avatarbending/culture/water/BetrothalData.java`
- Create: `src/main/java/com/avatarbending/culture/water/Betrothal.java`
- Create: `src/main/java/com/avatarbending/culture/water/BetrothalEvents.java`
- Create: `src/main/java/com/avatarbending/item/water/BetrothalItem.java`
- Modify: `WaterItems.java`, `en_us.json`
- Test: `src/test/java/com/avatarbending/core/water/BetrothalRulesTest.java`
- Test: `src/main/java/com/avatarbending/gametest/water/BetrothalGameTests.java`

**Interfaces:**
- Consumes: Plan A `WaterProfiles.get/save`, `WaterProfile.getBetrothedTo/setBetrothedTo`;
  `BenderData`; `WaterSoundCatalog.BETROTHAL_CARVE/BETROTHAL_BOND/BETROTHAL_PARTNER_FELL`;
  `WaterGameTestSupport`.
- Produces:
  - `BetrothalRules` (pure): `RANGE_BLOCKS = 16`, `SHARED_REGEN_PER_SECOND = 1.0f`,
    `MOTIFS = List.of("tribe_insignia", "full_moon", "ocean_wave")`,
    `static boolean sharesChi(boolean sameDimension, double distanceSq)`,
    `static String nextMotif(String current)`.
  - `Betrothal.BondResult { BONDED, SELF, GIVER_ALREADY_BETROTHED, RECIPIENT_ALREADY_BETROTHED }`;
    `Betrothal.bond(ServerPlayer giver, ServerPlayer recipient, ItemStack pendant)`;
    `Betrothal.recordDeath(ServerPlayer dead)`; `Betrothal.shareChi(ServerPlayer)` → `boolean`.
  - `BetrothalData.get(MinecraftServer)`, `record Marker(String fallenName, int x, int y, int z, String dimension, long gameTime)`,
    `Optional<Marker> markerFor(UUID partner)`, `void setMarker(UUID partner, Marker)`,
    `boolean takeUndelivered(UUID partner)`.
  - `BetrothalItem` NBT keys `Carver`, `Motif`, `Giver`, `Recipient`, `Heirloom`;
    `static ItemStack heirloom(Item item, String carver, String motif)`.
    **Plan C's Southern-village heirloom loot** uses `minecraft:set_nbt` with
    `{Carver:"Pakku",Motif:"tribe_insignia",Heirloom:1b}` on `avatarbending:betrothal_necklace`
    (canon: Kanna's necklace, carved by Pakku).
  - `WaterItems.BETROTHAL_NECKLACE`, `WaterItems.BETROTHAL_ARMBAND` (ids `betrothal_necklace`,
    `betrothal_armband`).

- [ ] **Step 0: Confirm Plan A's profile accessors**

Run `grep -n "Betrothed" src/main/java/com/avatarbending/core/water/WaterProfile.java`.
Expected: `getBetrothedTo()` and `setBetrothedTo(UUID)`. If spelled differently, use Plan A's
names below (see "Plan A names this plan consumes").

- [ ] **Step 1: Write the failing unit test**

`src/test/java/com/avatarbending/core/water/BetrothalRulesTest.java`:

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BetrothalRulesTest {
    @Test
    void partnersShareChiOnlyWhenNearAndInTheSameDimension() {
        assertTrue(BetrothalRules.sharesChi(true, 15.9 * 15.9));
        assertTrue(BetrothalRules.sharesChi(true, 16.0 * 16.0));
        assertFalse(BetrothalRules.sharesChi(true, 16.1 * 16.1));
        assertFalse(BetrothalRules.sharesChi(false, 1.0));
    }

    @Test
    void motifsCycleThroughTheCarvedDesigns() {
        assertEquals("full_moon", BetrothalRules.nextMotif("tribe_insignia"));
        assertEquals("ocean_wave", BetrothalRules.nextMotif("full_moon"));
        assertEquals("tribe_insignia", BetrothalRules.nextMotif("ocean_wave"));
        assertEquals("tribe_insignia", BetrothalRules.nextMotif(""), "an uncarved pendant starts at the insignia");
        assertEquals("tribe_insignia", BetrothalRules.nextMotif("dragon"), "unknown motifs reset");
    }
}
```

- [ ] **Step 2: Run to verify it fails**

Run: UNIT-ONE with `com.avatarbending.core.water.BetrothalRulesTest`.
Expected: FAIL — `cannot find symbol: class BetrothalRules`.

- [ ] **Step 3: Implement `BetrothalRules`**

`src/main/java/com/avatarbending/core/water/BetrothalRules.java`:

```java
package com.avatarbending.core.water;

import java.util.List;

/**
 * Betrothal necklaces (water spec 6): hand-carved, no single standard design. Pure rules.
 * The motifs are Water Tribe emblems: the tribe insignia, the full moon, the ocean wave.
 */
public final class BetrothalRules {
    public static final int RANGE_BLOCKS = 16;
    public static final float SHARED_REGEN_PER_SECOND = 1.0f;
    public static final List<String> MOTIFS = List.of("tribe_insignia", "full_moon", "ocean_wave");

    private BetrothalRules() {}

    public static boolean sharesChi(boolean sameDimension, double distanceSq) {
        return sameDimension && distanceSq <= (double) RANGE_BLOCKS * RANGE_BLOCKS;
    }

    public static String nextMotif(String current) {
        int i = MOTIFS.indexOf(current);
        return i < 0 ? MOTIFS.get(0) : MOTIFS.get((i + 1) % MOTIFS.size());
    }
}
```

Run UNIT-ONE again: PASS, 2 tests. RED check: change `<=` to `<` in `sharesChi` → FAIL on the
exactly-16 case; restore.

- [ ] **Step 4: Write the failing GameTests**

`src/main/java/com/avatarbending/gametest/water/BetrothalGameTests.java`:

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.water.WaterProfile;
import com.avatarbending.core.water.WaterProfiles;
import com.avatarbending.culture.water.BetrothalData;
import com.avatarbending.item.water.BetrothalItem;
import com.avatarbending.registry.WaterItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Water spec 6: betrothal pendants link two players and mark a fallen partner. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class BetrothalGameTests {
    private BetrothalGameTests() {}

    private static ItemStack carvedBy(GameTestHelper helper, Item item, ServerPlayer carver) {
        ItemStack stack = new ItemStack(item);
        item.onCraftedBy(stack, helper.getLevel(), carver);
        carver.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return stack;
    }

    private static void give(ItemStack pendant, ServerPlayer giver, ServerPlayer recipient) {
        pendant.getItem().interactLivingEntity(pendant, giver, recipient, InteractionHand.MAIN_HAND);
    }

    private static int count(ServerPlayer p, Item item) {
        return p.getInventory().countItem(item);
    }

    @GameTest(template = "empty")
    public static void givingANecklaceBindsBothPartners(GameTestHelper helper) {
        WaterGameTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer giver = WaterGameTestSupport.player(helper, "wt-giver", 2, 1, 2, 0f, 0f);
        ServerPlayer recipient = WaterGameTestSupport.player(helper, "wt-recip", 2, 1, 3, 180f, 0f);
        ItemStack necklace = carvedBy(helper, WaterItems.BETROTHAL_NECKLACE.get(), giver);

        give(necklace, giver, recipient);

        helper.assertTrue(recipient.getUUID().equals(WaterProfiles.get(giver).getBetrothedTo()), "the giver is betrothed to the recipient");
        helper.assertTrue(giver.getUUID().equals(WaterProfiles.get(recipient).getBetrothedTo()), "and the recipient to the giver");
        helper.assertTrue(necklace.isEmpty(), "the necklace leaves the giver's hand");
        helper.assertTrue(count(recipient, WaterItems.BETROTHAL_NECKLACE.get()) == 1, "the recipient wears it");
        ItemStack worn = recipient.getInventory().items.stream()
                .filter(s -> s.is(WaterItems.BETROTHAL_NECKLACE.get())).findFirst().orElseThrow();
        helper.assertTrue("wt-giver".equals(BetrothalItem.carver(worn)), "a hand-carved necklace carries its carver's name");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void armbandBindsTooAndASecondBondIsRefused(GameTestHelper helper) {
        WaterGameTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer a = WaterGameTestSupport.player(helper, "wt-a", 2, 1, 2, 0f, 0f);
        ServerPlayer b = WaterGameTestSupport.player(helper, "wt-b", 2, 1, 3, 180f, 0f);
        ServerPlayer c = WaterGameTestSupport.player(helper, "wt-c", 3, 1, 3, 180f, 0f);
        give(carvedBy(helper, WaterItems.BETROTHAL_ARMBAND.get(), a), a, b);
        helper.assertTrue(b.getUUID().equals(WaterProfiles.get(a).getBetrothedTo()), "the armband binds like the necklace");

        ItemStack rival = carvedBy(helper, WaterItems.BETROTHAL_NECKLACE.get(), c);
        give(rival, c, b);

        helper.assertTrue(rival.getCount() == 1, "a refused pendant stays with its carver");
        helper.assertTrue(a.getUUID().equals(WaterProfiles.get(b).getBetrothedTo()), "an existing bond is not replaced");
        helper.assertTrue(WaterProfiles.get(c).getBetrothedTo() == null, "the refused giver stays unbound");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aFallenPartnerLeavesADeathMarker(GameTestHelper helper) {
        WaterGameTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer fallen = WaterGameTestSupport.player(helper, "wt-fallen", 6, 1, 7, 0f, 0f);
        ServerPlayer partner = WaterGameTestSupport.player(helper, "wt-mourn", 2, 1, 2, 0f, 0f);
        give(carvedBy(helper, WaterItems.BETROTHAL_NECKLACE.get(), fallen), fallen, partner);

        boolean cancelled = ForgeHooks.onLivingDeath(fallen, fallen.damageSources().generic());

        helper.assertFalse(cancelled, "setup: nothing saves the fallen partner");
        BetrothalData.Marker marker = BetrothalData.get(helper.getLevel().getServer())
                .markerFor(partner.getUUID()).orElse(null);
        helper.assertTrue(marker != null, "the partner must receive a death marker");
        helper.assertTrue(marker.x() == fallen.getBlockX() && marker.y() == fallen.getBlockY() && marker.z() == fallen.getBlockZ(),
                "the marker records where the partner fell");
        helper.assertTrue("wt-fallen".equals(marker.fallenName()), "and who fell");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void unbetrothedDeathLeavesNoMarker(GameTestHelper helper) {
        WaterGameTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer loner = WaterGameTestSupport.player(helper, "wt-loner", 2, 1, 2, 0f, 0f);
        WaterProfile profile = WaterProfiles.get(loner);
        helper.assertTrue(profile.getBetrothedTo() == null, "setup: not betrothed");
        ForgeHooks.onLivingDeath(loner, loner.damageSources().generic());
        helper.assertTrue(BetrothalData.get(helper.getLevel().getServer()).markerFor(loner.getUUID()).isEmpty(),
                "no marker is invented for an unbetrothed player");
        helper.succeed();
    }
}
```

- [ ] **Step 5: Run to verify it fails**

Run: GAMETEST. Expected: compilation FAILS (`BetrothalData`, `BetrothalItem`, `WaterItems.BETROTHAL_NECKLACE`).

- [ ] **Step 6: Persistent markers**

`src/main/java/com/avatarbending/culture/water/BetrothalData.java`:

```java
package com.avatarbending.culture.water;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Death-location markers for betrothed partners (water spec 6), keyed by the partner who
 * should receive them, stored world-wide so an offline partner receives theirs on login.
 */
public class BetrothalData extends SavedData {
    public static final String NAME = "avatarbending_betrothal_markers";

    public record Marker(String fallenName, int x, int y, int z, String dimension, long gameTime) {}

    private final Map<UUID, Marker> markers = new HashMap<>();
    private final Set<UUID> undelivered = new HashSet<>();

    public static BetrothalData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(BetrothalData::load, BetrothalData::new, NAME);
    }

    public static BetrothalData load(CompoundTag tag) {
        BetrothalData data = new BetrothalData();
        ListTag list = tag.getList("Markers", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag m = list.getCompound(i);
            UUID partner = m.getUUID("Partner");
            data.markers.put(partner, new Marker(m.getString("Fallen"), m.getInt("X"), m.getInt("Y"), m.getInt("Z"),
                    m.getString("Dimension"), m.getLong("Time")));
            if (m.getBoolean("Undelivered")) data.undelivered.add(partner);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        markers.forEach((partner, marker) -> {
            CompoundTag m = new CompoundTag();
            m.putUUID("Partner", partner);
            m.putString("Fallen", marker.fallenName());
            m.putInt("X", marker.x());
            m.putInt("Y", marker.y());
            m.putInt("Z", marker.z());
            m.putString("Dimension", marker.dimension());
            m.putLong("Time", marker.gameTime());
            m.putBoolean("Undelivered", undelivered.contains(partner));
            list.add(m);
        });
        tag.put("Markers", list);
        return tag;
    }

    public Optional<Marker> markerFor(UUID partner) {
        return Optional.ofNullable(markers.get(partner));
    }

    public void setMarker(UUID partner, Marker marker) {
        markers.put(partner, marker);
        undelivered.add(partner);
        setDirty();
    }

    /** True once, the first time a pending marker is handed to its partner. */
    public boolean takeUndelivered(UUID partner) {
        boolean pending = undelivered.remove(partner);
        if (pending) setDirty();
        return pending;
    }
}
```

- [ ] **Step 7: The bond, the shared chi, the marker**

`src/main/java/com/avatarbending/culture/water/Betrothal.java`:

```java
package com.avatarbending.culture.water;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.water.BetrothalRules;
import com.avatarbending.core.water.WaterProfile;
import com.avatarbending.core.water.WaterProfiles;
import com.avatarbending.core.water.WaterSoundCatalog;
import com.avatarbending.item.water.BetrothalItem;
import com.avatarbending.sound.water.WaterSoundPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

/** Betrothal (water spec 6): the bond itself, the linked chi buff and the death marker. */
public final class Betrothal {
    public enum BondResult { BONDED, SELF, GIVER_ALREADY_BETROTHED, RECIPIENT_ALREADY_BETROTHED }

    private Betrothal() {}

    public static BondResult bond(ServerPlayer giver, ServerPlayer recipient, ItemStack pendant) {
        if (giver.getUUID().equals(recipient.getUUID())) return BondResult.SELF;
        WaterProfile giverProfile = WaterProfiles.get(giver);
        WaterProfile recipientProfile = WaterProfiles.get(recipient);
        if (giverProfile.getBetrothedTo() != null) return BondResult.GIVER_ALREADY_BETROTHED;
        if (recipientProfile.getBetrothedTo() != null) return BondResult.RECIPIENT_ALREADY_BETROTHED;

        giverProfile.setBetrothedTo(recipient.getUUID());
        recipientProfile.setBetrothedTo(giver.getUUID());
        WaterProfiles.save(giver, giverProfile);
        WaterProfiles.save(recipient, recipientProfile);

        ItemStack gift = pendant.copyWithCount(1);
        BetrothalItem.stampBond(gift, giver.getGameProfile().getName(), recipient.getGameProfile().getName());
        pendant.shrink(1);
        if (!recipient.getInventory().add(gift)) recipient.drop(gift, false);

        WaterSoundPlayer.play(recipient, WaterSoundCatalog.BETROTHAL_BOND);
        giver.displayClientMessage(Component.translatable("message.avatarbending.betrothal.bonded",
                recipient.getGameProfile().getName()), false);
        recipient.displayClientMessage(Component.translatable("message.avatarbending.betrothal.bonded",
                giver.getGameProfile().getName()), false);
        return BondResult.BONDED;
    }

    /** Called once per second per player: a nearby partner adds a little chi regeneration. */
    public static boolean shareChi(ServerPlayer player) {
        UUID partnerId = WaterProfiles.get(player).getBetrothedTo();
        if (partnerId == null) return false;
        ServerPlayer partner = player.server.getPlayerList().getPlayer(partnerId);
        if (partner == null) return false;
        boolean sameDimension = partner.level().dimension().equals(player.level().dimension());
        if (!BetrothalRules.sharesChi(sameDimension, partner.distanceToSqr(player))) return false;
        return BenderData.of(player).map(data -> {
            if (!data.state().getElement().isBender()) return false;
            data.state().chi().refund(BetrothalRules.SHARED_REGEN_PER_SECOND);
            return true;
        }).orElse(false);
    }

    /** Leaves a death marker for the dead player's partner and tells them if they are online. */
    public static void recordDeath(ServerPlayer dead) {
        UUID partnerId = WaterProfiles.get(dead).getBetrothedTo();
        if (partnerId == null) return;
        BetrothalData data = BetrothalData.get(dead.server);
        data.setMarker(partnerId, new BetrothalData.Marker(dead.getGameProfile().getName(),
                dead.getBlockX(), dead.getBlockY(), dead.getBlockZ(),
                dead.level().dimension().location().toString(), dead.level().getGameTime()));
        ServerPlayer partner = dead.server.getPlayerList().getPlayer(partnerId);
        if (partner != null) deliver(partner);
    }

    /** Shows the partner their pending marker; returns whether there was one. */
    public static boolean deliver(ServerPlayer partner) {
        BetrothalData data = BetrothalData.get(partner.server);
        if (!data.takeUndelivered(partner.getUUID())) return false;
        data.markerFor(partner.getUUID()).ifPresent(marker -> {
            partner.displayClientMessage(markerMessage(marker), false);
            WaterSoundPlayer.play(partner, WaterSoundCatalog.BETROTHAL_PARTNER_FELL);
        });
        return true;
    }

    public static Component markerMessage(BetrothalData.Marker marker) {
        return Component.translatable("message.avatarbending.betrothal.partner_fell",
                marker.fallenName(), marker.x(), marker.y(), marker.z(), marker.dimension());
    }
}
```

`src/main/java/com/avatarbending/culture/water/BetrothalEvents.java`:

```java
package com.avatarbending.culture.water;

import com.avatarbending.AvatarBending;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Forge wiring for {@link Betrothal}. */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class BetrothalEvents {
    private BetrothalEvents() {}

    /** LOWEST and not receiveCanceled: a death the Spirit Oasis vial cancelled leaves no marker. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) Betrothal.recordDeath(player);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) Betrothal.deliver(player);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % 20 == 0) Betrothal.shareChi(player);
    }
}
```

- [ ] **Step 8: The pendant item**

`src/main/java/com/avatarbending/item/water/BetrothalItem.java`:

```java
package com.avatarbending.item.water;

import com.avatarbending.core.water.BetrothalRules;
import com.avatarbending.core.water.WaterProfiles;
import com.avatarbending.core.water.WaterSoundCatalog;
import com.avatarbending.culture.water.Betrothal;
import com.avatarbending.culture.water.BetrothalData;
import com.avatarbending.sound.water.WaterSoundPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * A betrothal necklace (blue stone pendant on a navy choker) or armband (Akuudan and
 * Tayagum's, so the item is not gendered) — water spec 5 and 6. Hand-carved: crafting stamps
 * the carver; sneak-use cycles the carved motif; use on another player to propose.
 */
public class BetrothalItem extends Item {
    public static final String CARVER = "Carver";
    public static final String MOTIF = "Motif";
    public static final String GIVER = "Giver";
    public static final String RECIPIENT = "Recipient";
    public static final String HEIRLOOM = "Heirloom";

    public BetrothalItem(Properties properties) {
        super(properties);
    }

    public static String carver(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().getString(CARVER) : "";
    }

    public static boolean isGiven(ItemStack stack) {
        return stack.hasTag() && stack.getTag().contains(RECIPIENT);
    }

    public static void stampBond(ItemStack stack, String giver, String recipient) {
        CompoundTag tag = stack.getOrCreateTag();
        if (!tag.contains(CARVER)) tag.putString(CARVER, giver);
        if (!tag.contains(MOTIF)) tag.putString(MOTIF, BetrothalRules.MOTIFS.get(0));
        tag.putString(GIVER, giver);
        tag.putString(RECIPIENT, recipient);
    }

    /** An inherited pendant (Plan C's Southern-village loot uses the same NBT via set_nbt). */
    public static ItemStack heirloom(Item item, String carver, String motif) {
        ItemStack stack = new ItemStack(item);
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString(CARVER, carver);
        tag.putString(MOTIF, motif);
        tag.putBoolean(HEIRLOOM, true);
        return stack;
    }

    @Override
    public void onCraftedBy(ItemStack stack, Level level, Player player) {
        CompoundTag tag = stack.getOrCreateTag();
        if (!tag.contains(CARVER)) tag.putString(CARVER, player.getGameProfile().getName());
        if (!tag.contains(MOTIF)) tag.putString(MOTIF, BetrothalRules.MOTIFS.get(0));
        if (!level.isClientSide) WaterSoundPlayer.play(player, WaterSoundCatalog.BETROTHAL_CARVE);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof Player)) return InteractionResult.PASS;
        if (player.level().isClientSide) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer giver) || !(target instanceof ServerPlayer recipient)) return InteractionResult.PASS;
        if (isGiven(stack)) {
            giver.displayClientMessage(Component.translatable("message.avatarbending.betrothal.already_given"), true);
            return InteractionResult.FAIL;
        }
        Betrothal.BondResult result = Betrothal.bond(giver, recipient, stack);
        if (result != Betrothal.BondResult.BONDED) {
            giver.displayClientMessage(Component.translatable(
                    "message.avatarbending.betrothal." + result.name().toLowerCase(java.util.Locale.ROOT)), true);
            return InteractionResult.FAIL;
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide || !(player instanceof ServerPlayer serverPlayer)) return InteractionResultHolder.success(stack);
        if (player.isShiftKeyDown() && !isGiven(stack)) {
            String next = BetrothalRules.nextMotif(stack.getOrCreateTag().getString(MOTIF));
            stack.getOrCreateTag().putString(MOTIF, next);
            WaterSoundPlayer.play(player, WaterSoundCatalog.BETROTHAL_CARVE);
            serverPlayer.displayClientMessage(Component.translatable("message.avatarbending.betrothal.motif",
                    Component.translatable("motif.avatarbending." + next)), true);
            return InteractionResultHolder.success(stack);
        }
        if (WaterProfiles.get(serverPlayer).getBetrothedTo() == null) {
            serverPlayer.displayClientMessage(Component.translatable("message.avatarbending.betrothal.unbound"), true);
        } else {
            BetrothalData.get(serverPlayer.server).markerFor(serverPlayer.getUUID()).ifPresentOrElse(
                    marker -> serverPlayer.displayClientMessage(Betrothal.markerMessage(marker), false),
                    () -> serverPlayer.displayClientMessage(Component.translatable("message.avatarbending.betrothal.safe"), true));
        }
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        if (!stack.hasTag()) return;
        CompoundTag tag = stack.getTag();
        if (tag.contains(CARVER)) tooltip.add(Component.translatable("item.avatarbending.betrothal.carver", tag.getString(CARVER)));
        if (tag.contains(MOTIF)) tooltip.add(Component.translatable("motif.avatarbending." + tag.getString(MOTIF)));
        if (tag.getBoolean(HEIRLOOM)) tooltip.add(Component.translatable("item.avatarbending.betrothal.heirloom"));
        if (tag.contains(RECIPIENT)) tooltip.add(Component.translatable("item.avatarbending.betrothal.given",
                tag.getString(GIVER), tag.getString(RECIPIENT)));
    }
}
```

- [ ] **Step 9: Register**

Append to `WaterItems.java` (import `BetrothalItem`):

```java
    // ---- Plan B Task 10: betrothal (water spec 5, 6) ----
    public static final RegistryObject<Item> BETROTHAL_NECKLACE = ITEMS.register("betrothal_necklace",
            () -> new BetrothalItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> BETROTHAL_ARMBAND = ITEMS.register("betrothal_armband",
            () -> new BetrothalItem(new Item.Properties().stacksTo(1)));
```

- [ ] **Step 10: Lang**

```json
  "item.avatarbending.betrothal_necklace": "Betrothal Necklace",
  "item.avatarbending.betrothal_armband": "Betrothal Armband",
  "item.avatarbending.betrothal.carver": "Carved by %s",
  "item.avatarbending.betrothal.heirloom": "An heirloom, passed down",
  "item.avatarbending.betrothal.given": "Given by %s to %s",
  "motif.avatarbending.tribe_insignia": "Carving: the Water Tribe insignia",
  "motif.avatarbending.full_moon": "Carving: the full moon",
  "motif.avatarbending.ocean_wave": "Carving: the ocean wave",
  "message.avatarbending.betrothal.motif": "You carve the pendant anew. %s",
  "message.avatarbending.betrothal.bonded": "You are betrothed to %s",
  "message.avatarbending.betrothal.self": "You cannot give your own pendant to yourself",
  "message.avatarbending.betrothal.giver_already_betrothed": "You are already betrothed",
  "message.avatarbending.betrothal.recipient_already_betrothed": "They are already betrothed",
  "message.avatarbending.betrothal.already_given": "This pendant has already been given",
  "message.avatarbending.betrothal.unbound": "Give the pendant to another to become betrothed",
  "message.avatarbending.betrothal.safe": "Your betrothed is safe",
  "message.avatarbending.betrothal.partner_fell": "Your betrothed %s fell at %s %s %s (%s)"
```

- [ ] **Step 11: Run the GameTests to verify they pass**

Run: GAMETEST. Expected: all pass, including `betrothalgametests.givinganecklacebindsbothpartners`,
`betrothalgametests.armbandbindstooandasecondbondisrefused`,
`betrothalgametests.afallenpartnerleavesadeathmarker`,
`betrothalgametests.unbetrotheddeathleavesnomarker`.

- [ ] **Step 12: Prove the tests can fail**

1. In `bond` delete the two `WaterProfiles.save(...)` lines → `givinganecklacebindsbothpartners` FAILS. Restore.
2. Delete the `RECIPIENT_ALREADY_BETROTHED` check → `armbandbindstooandasecondbondisrefused` FAILS. Restore.
3. Empty `BetrothalEvents.onDeath` → `afallenpartnerleavesadeathmarker` FAILS. Restore.
4. In `recordDeath` replace `if (partnerId == null) return;` with `if (partnerId == null) partnerId = dead.getUUID();`
   → `unbetrotheddeathleavesnomarker` FAILS. Restore.

- [ ] **Step 13: Commit**

```bash
git add src/main/java/com/avatarbending/core/water/BetrothalRules.java \
        src/main/java/com/avatarbending/culture/water/BetrothalData.java \
        src/main/java/com/avatarbending/culture/water/Betrothal.java \
        src/main/java/com/avatarbending/culture/water/BetrothalEvents.java \
        src/main/java/com/avatarbending/item/water/BetrothalItem.java \
        src/main/java/com/avatarbending/registry/WaterItems.java \
        src/main/java/com/avatarbending/gametest/water/BetrothalGameTests.java \
        src/test/java/com/avatarbending/core/water/BetrothalRulesTest.java \
        src/main/resources/assets/avatarbending/lang/en_us.json
git commit -m "feat(water-culture): add betrothal necklaces and armbands with carver names, shared chi and a partner death marker

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---
### Task 11: Ice dodging — the run, the three marks, the first water skin

Water spec 6: "at **fourteen**, a boy is taken to sea by his father and challenged to **guide
the boat through iceberg-studded waters** ... On success the father paints a mark on his
forehead for the virtue most shown — the **Mark of the Wise** for leadership and
decisiveness, the **Mark of the Brave** for courage, the **Mark of the Trusted** for
steadiness ... In-game: a timed boat run through a generated hazard lane. **Which mark you
receive is chosen by how you actually ran it — fastest line, most damage absorbed, or fewest
collisions** — so the three marks are three play patterns rather than a menu choice. It is
the settlement's introductory quest and **the source of the first water skin**." Spec 5:
"cosmetic with a small stat rider each". Canon also allows the run anywhere (Bato ran it in
rocky Earth Kingdom waters and declared Aang an honorary tribe member), so anyone may run it.

Design:
- Two unbreakable marker blocks, `ice_dodging_start` and `ice_dodging_finish`. **Plan C places
  them at the two ends of the hazard lane beside the Southern Water Tribe village** (a marker
  within 2 blocks horizontally, 2 below to 1 above, of the passing boat counts, so they sit on
  the lane's edge or as buoys in it).
- A run starts when a player riding any boat comes within reach of a start marker, and ends at
  a finish marker. Dismounting or exceeding 5 minutes cancels it. While it runs the server
  counts collisions (rising edges of the boat's `horizontalCollision`) and the damage the
  player takes.
- `IceDodgingScoring` turns time, damage and collisions into three virtue scores in [0, 1] and
  picks the highest: **Wise** = the fastest line (1 at or under par, falling to 0 at twice par;
  par = straight-line distance at 0.35 blocks/tick, at least 40 ticks); **Brave** = damage
  absorbed (1 at 6 or more); **Trusted** = fewest collisions (1 at none, 0 at five). Ties go
  Brave, then Wise, then Trusted (the rarer achievement wins; a clean fast run is Wise, a clean
  slow run is Trusted).
- The first completed run paints the mark permanently (`WaterProfile.iceDodgingMark`; canon
  paints it once) and, if the player never had one, gives a full water skin
  (`WaterProfile.waterSkinGranted`). Later runs report the time only.
- Stat riders (transient attribute modifiers, re-applied on login, respawn and dimension
  change): Brave +0.5 attack damage; Wise +1 luck; Trusted +0.1 knockback resistance.

**Files:**
- Create: `src/main/java/com/avatarbending/core/water/IceDodgingScoring.java`
- Create: `src/main/java/com/avatarbending/block/water/IceDodgingMarkerBlock.java`
- Create: `src/main/java/com/avatarbending/culture/water/IceDodgingRuns.java`
- Create: `src/main/java/com/avatarbending/culture/water/IceDodgingMarks.java`
- Create: `src/main/java/com/avatarbending/culture/water/IceDodgingEvents.java`
- Modify: `WaterBlocks.java`, `WaterItems.java`, `en_us.json`
- Test: `src/test/java/com/avatarbending/core/water/IceDodgingScoringTest.java`
- Test: `src/main/java/com/avatarbending/gametest/water/IceDodgingGameTests.java`

**Interfaces:**
- Consumes: Plan A `WaterProfiles.get/save`, `WaterProfile.getIceDodgingMark/setIceDodgingMark`,
  `isWaterSkinGranted/setWaterSkinGranted`; `WaterSkinItem.full()` (Task 8);
  `WaterSoundCatalog.ICE_DODGING_*`; `WaterGameTestSupport`.
- Produces:
  - `IceDodgingScoring` (pure): `enum Mark { BRAVE, WISE, TRUSTED }` with `String id()` and
    `static Mark byId(String)` (null for unknown), `EXPECTED_BOAT_SPEED = 0.35`,
    `MIN_PAR_TICKS = 40`, `static long parTicks(double distance)`,
    `static float wiseScore(long ticks, long par)`, `static float braveScore(float damage)`,
    `static float trustedScore(int collisions)`,
    `static Mark choose(long ticks, long par, float damage, int collisions)`,
    `static String sanitizeMarkId(String)` ("" unless brave/wise/trusted).
  - `WaterBlocks.ICE_DODGING_START`, `ICE_DODGING_FINISH` (ids `ice_dodging_start`,
    `ice_dodging_finish`; **placed by Plan C in the Southern village lane**) and their block
    items `WaterItems.ICE_DODGING_START`, `ICE_DODGING_FINISH`.
  - `IceDodgingMarkerBlock.Kind { START, FINISH }`, `kind()`.
  - `IceDodgingRuns.Outcome { NONE, STARTED, FINISHED, CANCELLED }`;
    `IceDodgingRuns.observe(ServerPlayer, Entity vehicle)` → `Outcome`;
    `IceDodgingRuns.recordDamage(ServerPlayer, float)`; `IceDodgingRuns.isRunning(UUID)`;
    `SCAN_RADIUS = 2`, `TIMEOUT_TICKS = 6000`.
  - `IceDodgingMarks.applyRider(ServerPlayer)`, `IceDodgingMarks.onGranted(ServerPlayer)`
    (Task 12 adds the client sync inside it).

- [ ] **Step 0: Confirm Plan A's profile accessors**

Run `grep -n "IceDodgingMark\|WaterSkinGranted" src/main/java/com/avatarbending/core/water/WaterProfile.java`.
Expected: `getIceDodgingMark()`, `setIceDodgingMark(String)`, `isWaterSkinGranted()`,
`setWaterSkinGranted(boolean)`. If spelled differently, use Plan A's names below.

- [ ] **Step 1: Write the failing unit test**

`src/test/java/com/avatarbending/core/water/IceDodgingScoringTest.java`:

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class IceDodgingScoringTest {
    private static final long PAR = 100;

    @Test
    void parIsDistanceAtBoatSpeedWithAFloor() {
        assertEquals(100, IceDodgingScoring.parTicks(35.0));
        assertEquals(IceDodgingScoring.MIN_PAR_TICKS, IceDodgingScoring.parTicks(1.0));
    }

    @Test
    void theFastestCleanLineEarnsTheMarkOfTheWise() {
        assertEquals(IceDodgingScoring.Mark.WISE, IceDodgingScoring.choose(90, PAR, 0f, 0));
    }

    @Test
    void aSlowCleanRunEarnsTheMarkOfTheTrusted() {
        assertEquals(IceDodgingScoring.Mark.TRUSTED, IceDodgingScoring.choose(190, PAR, 0f, 0));
    }

    @Test
    void takingTheHitsEarnsTheMarkOfTheBrave() {
        assertEquals(IceDodgingScoring.Mark.BRAVE, IceDodgingScoring.choose(150, PAR, 8f, 2));
    }

    @Test
    void aFastButBumpyRunIsStillWise() {
        assertEquals(IceDodgingScoring.Mark.WISE, IceDodgingScoring.choose(95, PAR, 1f, 3));
    }

    @Test
    void scoresAreClampedToTheUnitRange() {
        assertEquals(1f, IceDodgingScoring.wiseScore(10, PAR));
        assertEquals(0f, IceDodgingScoring.wiseScore(500, PAR));
        assertEquals(1f, IceDodgingScoring.braveScore(40f));
        assertEquals(0f, IceDodgingScoring.trustedScore(12));
    }

    @Test
    void markIdsRoundTripAndUnknownIdsAreRejected() {
        for (IceDodgingScoring.Mark m : IceDodgingScoring.Mark.values()) {
            assertEquals(m, IceDodgingScoring.Mark.byId(m.id()));
        }
        assertNull(IceDodgingScoring.Mark.byId("cowardly"));
        assertEquals("wise", IceDodgingScoring.sanitizeMarkId("wise"));
        assertEquals("", IceDodgingScoring.sanitizeMarkId("<script>"));
        assertEquals("", IceDodgingScoring.sanitizeMarkId(null));
    }
}
```

- [ ] **Step 2: Run to verify it fails**

Run: UNIT-ONE with `com.avatarbending.core.water.IceDodgingScoringTest`.
Expected: FAIL — `cannot find symbol: class IceDodgingScoring`.

- [ ] **Step 3: Implement `IceDodgingScoring`**

`src/main/java/com/avatarbending/core/water/IceDodgingScoring.java`:

```java
package com.avatarbending.core.water;

import java.util.Locale;

/**
 * Ice dodging (water spec 6): the mark is chosen by how the run was actually sailed — fastest
 * line (Wise: leadership and decisiveness), most damage absorbed (Brave: courage), fewest
 * collisions (Trusted: steadiness). Pure.
 */
public final class IceDodgingScoring {
    public enum Mark {
        BRAVE("brave"), WISE("wise"), TRUSTED("trusted");

        private final String id;

        Mark(String id) { this.id = id; }

        public String id() { return id; }

        public static Mark byId(String id) {
            if (id == null) return null;
            for (Mark m : values()) {
                if (m.id.equals(id.toLowerCase(Locale.ROOT))) return m;
            }
            return null;
        }
    }

    /** A vanilla boat cruises at roughly 0.35 blocks per tick on open water. */
    public static final double EXPECTED_BOAT_SPEED = 0.35;
    public static final long MIN_PAR_TICKS = 40;
    public static final float BRAVE_FULL_DAMAGE = 6.0f;
    public static final int TRUSTED_ZERO_AT_COLLISIONS = 5;

    private IceDodgingScoring() {}

    public static long parTicks(double distance) {
        return Math.max(MIN_PAR_TICKS, Math.round(distance / EXPECTED_BOAT_SPEED));
    }

    public static float wiseScore(long ticks, long par) {
        if (par <= 0) return 0f;
        if (ticks <= par) return 1f;
        return clamp01(1f - (float) (ticks - par) / par);
    }

    public static float braveScore(float damageTaken) {
        return clamp01(damageTaken / BRAVE_FULL_DAMAGE);
    }

    public static float trustedScore(int collisions) {
        return clamp01(1f - (float) collisions / TRUSTED_ZERO_AT_COLLISIONS);
    }

    /** Highest score wins; ties go Brave, then Wise, then Trusted. */
    public static Mark choose(long ticks, long par, float damageTaken, int collisions) {
        float brave = braveScore(damageTaken);
        float wise = wiseScore(ticks, par);
        float trusted = trustedScore(collisions);
        if (brave >= wise && brave >= trusted && brave > 0f) return Mark.BRAVE;
        if (wise >= trusted) return Mark.WISE;
        return Mark.TRUSTED;
    }

    /** "" unless the id names a real mark: used on data arriving over the network or from NBT. */
    public static String sanitizeMarkId(String id) {
        Mark mark = Mark.byId(id);
        return mark == null ? "" : mark.id();
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }
}
```

- [ ] **Step 4: Run the unit test to verify it passes, then break it**

Run: UNIT-ONE with `com.avatarbending.core.water.IceDodgingScoringTest`. Expected: PASS, 7 tests.
RED check: swap the order of the Wise and Trusted lines in `choose`
(`if (trusted >= wise) return Mark.TRUSTED; return Mark.WISE;`) → 
`theFastestCleanLineEarnsTheMarkOfTheWise` FAILS. Restore.

- [ ] **Step 5: Write the failing GameTests**

`src/main/java/com/avatarbending/gametest/water/IceDodgingGameTests.java`:

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.water.WaterProfile;
import com.avatarbending.core.water.WaterProfiles;
import com.avatarbending.culture.water.IceDodgingRuns;
import com.avatarbending.item.water.WaterSkinItem;
import com.avatarbending.registry.WaterBlocks;
import com.avatarbending.registry.WaterItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Water spec 6: a boat run from the start marker to the finish marker paints a mark chosen by
 * how it was sailed and gives the first water skin. The tests drive IceDodgingRuns.observe —
 * the method the player tick handler calls with the player's vehicle — and move the boat
 * between markers themselves (a test player does not tick).
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class IceDodgingGameTests {
    private IceDodgingGameTests() {}

    private static Boat laneWithBoat(GameTestHelper helper) {
        WaterGameTestSupport.floor(helper, Blocks.STONE);
        helper.setBlock(new BlockPos(1, 1, 1), WaterBlocks.ICE_DODGING_START.get());
        helper.setBlock(new BlockPos(1, 1, 10), WaterBlocks.ICE_DODGING_FINISH.get());
        return helper.spawn(EntityType.BOAT, new BlockPos(2, 1, 2));
    }

    private static void moveBoat(GameTestHelper helper, Boat boat, int x, int y, int z) {
        BlockPos abs = helper.absolutePos(new BlockPos(x, y, z));
        boat.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, 0f, 0f);
    }

    @GameTest(template = "empty")
    public static void aCleanFastRunPaintsTheMarkOfTheWiseAndGivesTheFirstWaterSkin(GameTestHelper helper) {
        Boat boat = laneWithBoat(helper);
        ServerPlayer player = WaterGameTestSupport.player(helper, "wt-dodge1", 2, 1, 2, 0f, 0f);

        helper.assertTrue(IceDodgingRuns.observe(player, boat) == IceDodgingRuns.Outcome.STARTED,
                "a boat beside the start marker starts the run");
        helper.runAtTickTime(10, () -> {
            moveBoat(helper, boat, 2, 1, 10);
            helper.assertTrue(IceDodgingRuns.observe(player, boat) == IceDodgingRuns.Outcome.FINISHED,
                    "reaching the finish marker completes the run");
            WaterProfile profile = WaterProfiles.get(player);
            helper.assertTrue("wise".equals(profile.getIceDodgingMark()),
                    "a clean run well under par is the Mark of the Wise, got '" + profile.getIceDodgingMark() + "'");
            helper.assertTrue(profile.isWaterSkinGranted(), "the run grants the first water skin");
            ItemStack skin = player.getInventory().items.stream()
                    .filter(s -> s.is(WaterItems.WATER_SKIN.get())).findFirst().orElse(ItemStack.EMPTY);
            helper.assertTrue(WaterSkinItem.charges(skin) == WaterSkinItem.MAX_CHARGES, "a full water skin");
            helper.assertTrue(player.getAttribute(Attributes.LUCK).getValue() > 0.0, "the Wise mark's rider applies");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aSecondRunKeepsTheFirstMarkAndGivesNoSecondSkin(GameTestHelper helper) {
        Boat boat = laneWithBoat(helper);
        ServerPlayer player = WaterGameTestSupport.player(helper, "wt-dodge2", 2, 1, 2, 0f, 0f);
        WaterProfile profile = WaterProfiles.get(player);
        profile.setIceDodgingMark("brave");
        profile.setWaterSkinGranted(true);
        WaterProfiles.save(player, profile);

        IceDodgingRuns.observe(player, boat);
        moveBoat(helper, boat, 2, 1, 10);
        helper.assertTrue(IceDodgingRuns.observe(player, boat) == IceDodgingRuns.Outcome.FINISHED, "the run completes");
        helper.assertTrue("brave".equals(WaterProfiles.get(player).getIceDodgingMark()), "a mark is painted once");
        helper.assertTrue(player.getInventory().countItem(WaterItems.WATER_SKIN.get()) == 0, "the first skin is given once");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void leavingTheBoatCancelsTheRun(GameTestHelper helper) {
        Boat boat = laneWithBoat(helper);
        ServerPlayer player = WaterGameTestSupport.player(helper, "wt-dodge3", 2, 1, 2, 0f, 0f);
        IceDodgingRuns.observe(player, boat);
        helper.assertTrue(IceDodgingRuns.isRunning(player.getUUID()), "setup: the run started");
        helper.assertTrue(IceDodgingRuns.observe(player, null) == IceDodgingRuns.Outcome.CANCELLED,
                "stepping out of the boat abandons the run");
        helper.assertFalse(IceDodgingRuns.isRunning(player.getUUID()), "no run is left behind");
        helper.assertTrue(WaterProfiles.get(player).getIceDodgingMark().isEmpty(), "no mark for an abandoned run");
        helper.succeed();
    }
}
```

- [ ] **Step 6: Run to verify it fails**

Run: GAMETEST. Expected: compilation FAILS (`IceDodgingRuns`, `WaterBlocks.ICE_DODGING_START`).

- [ ] **Step 7: Marker blocks**

`src/main/java/com/avatarbending/block/water/IceDodgingMarkerBlock.java`:

```java
package com.avatarbending.block.water;

import net.minecraft.world.level.block.Block;

/**
 * The two ends of an ice-dodging lane (water spec 6). Unbreakable fixtures placed by Plan C
 * beside the Southern Water Tribe village's iceberg lane; {@link
 * com.avatarbending.culture.water.IceDodgingRuns} looks for them around a passing boat.
 */
public class IceDodgingMarkerBlock extends Block {
    public enum Kind { START, FINISH }

    private final Kind kind;

    public IceDodgingMarkerBlock(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }
}
```

Append to `WaterBlocks.java` (import `IceDodgingMarkerBlock`):

```java
    // ---- Plan B Task 11: placed by Plan C at the ends of the Southern village's ice-dodging lane ----
    public static final RegistryObject<Block> ICE_DODGING_START = BLOCKS.register("ice_dodging_start",
            () -> new IceDodgingMarkerBlock(IceDodgingMarkerBlock.Kind.START, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_BLUE).strength(-1.0f, 3600000.0f).noLootTable().sound(SoundType.WOOD)));
    public static final RegistryObject<Block> ICE_DODGING_FINISH = BLOCKS.register("ice_dodging_finish",
            () -> new IceDodgingMarkerBlock(IceDodgingMarkerBlock.Kind.FINISH, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_BLUE).strength(-1.0f, 3600000.0f).noLootTable().sound(SoundType.WOOD)));
```

Append to `WaterItems.java`:

```java
    // ---- Plan B Task 11 ----
    public static final RegistryObject<Item> ICE_DODGING_START = ITEMS.register("ice_dodging_start",
            () -> new BlockItem(WaterBlocks.ICE_DODGING_START.get(), new Item.Properties()));
    public static final RegistryObject<Item> ICE_DODGING_FINISH = ITEMS.register("ice_dodging_finish",
            () -> new BlockItem(WaterBlocks.ICE_DODGING_FINISH.get(), new Item.Properties()));
```

- [ ] **Step 8: Marks and their riders**

`src/main/java/com/avatarbending/culture/water/IceDodgingMarks.java`:

```java
package com.avatarbending.culture.water;

import com.avatarbending.core.water.IceDodgingScoring;
import com.avatarbending.core.water.WaterProfiles;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.UUID;

/**
 * The painted marks' small stat riders (water spec 5): Brave +0.5 attack damage, Wise +1 luck,
 * Trusted +0.1 knockback resistance. Transient modifiers, so they are re-applied on login,
 * respawn and dimension change ({@link IceDodgingEvents}).
 */
public final class IceDodgingMarks {
    public static final UUID RIDER_ID = UUID.fromString("8f8d2a6e-4c1b-4f3a-9d7e-2b6c1a0e5f11");

    private IceDodgingMarks() {}

    /** A mark was just painted: apply its rider now. Task 12 adds the client sync here. */
    public static void onGranted(ServerPlayer player) {
        applyRider(player);
    }

    public static void applyRider(ServerPlayer player) {
        clear(player, Attributes.ATTACK_DAMAGE);
        clear(player, Attributes.LUCK);
        clear(player, Attributes.KNOCKBACK_RESISTANCE);
        IceDodgingScoring.Mark mark = IceDodgingScoring.Mark.byId(WaterProfiles.get(player).getIceDodgingMark());
        if (mark == null) return;
        switch (mark) {
            case BRAVE -> add(player, Attributes.ATTACK_DAMAGE, 0.5, "Mark of the Brave");
            case WISE -> add(player, Attributes.LUCK, 1.0, "Mark of the Wise");
            case TRUSTED -> add(player, Attributes.KNOCKBACK_RESISTANCE, 0.1, "Mark of the Trusted");
        }
    }

    private static void clear(ServerPlayer player, Attribute attribute) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) instance.removeModifier(RIDER_ID);
    }

    private static void add(ServerPlayer player, Attribute attribute, double amount, String name) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) {
            instance.addTransientModifier(new AttributeModifier(RIDER_ID, name, amount, AttributeModifier.Operation.ADDITION));
        }
    }
}
```

- [ ] **Step 9: The run tracker and its Forge wiring**

`src/main/java/com/avatarbending/culture/water/IceDodgingRuns.java`:

```java
package com.avatarbending.culture.water;

import com.avatarbending.block.water.IceDodgingMarkerBlock;
import com.avatarbending.core.water.IceDodgingScoring;
import com.avatarbending.core.water.WaterProfile;
import com.avatarbending.core.water.WaterProfiles;
import com.avatarbending.core.water.WaterSoundCatalog;
import com.avatarbending.item.water.WaterSkinItem;
import com.avatarbending.sound.water.WaterSoundPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Tracks ice-dodging runs (water spec 6). Server side, in memory: a server restart abandons a
 * run in progress, like stepping out of the boat. {@link #observe} is called every tick for
 * every player in a boat or with a run open.
 */
public final class IceDodgingRuns {
    public static final int SCAN_RADIUS = 2;
    public static final long TIMEOUT_TICKS = 6000;

    public enum Outcome { NONE, STARTED, FINISHED, CANCELLED }

    private static final class Run {
        final BlockPos start;
        final long startTick;
        float damage;
        int collisions;
        boolean wasColliding;

        Run(BlockPos start, long startTick) {
            this.start = start;
            this.startTick = startTick;
        }
    }

    private static final Map<UUID, Run> RUNS = new HashMap<>();

    private IceDodgingRuns() {}

    public static boolean isRunning(UUID player) {
        return RUNS.containsKey(player);
    }

    public static void recordDamage(ServerPlayer player, float amount) {
        Run run = RUNS.get(player.getUUID());
        if (run != null && amount > 0f) run.damage += amount;
    }

    public static Outcome observe(ServerPlayer player, Entity vehicle) {
        Level level = player.level();
        long now = level.getGameTime();
        Run run = RUNS.get(player.getUUID());

        if (!(vehicle instanceof Boat boat)) {
            if (run == null) return Outcome.NONE;
            RUNS.remove(player.getUUID());
            player.displayClientMessage(Component.translatable("message.avatarbending.ice_dodging.abandoned"), true);
            return Outcome.CANCELLED;
        }

        if (run == null) {
            BlockPos start = findMarker(level, boat.blockPosition(), IceDodgingMarkerBlock.Kind.START);
            if (start == null) return Outcome.NONE;
            RUNS.put(player.getUUID(), new Run(start, now));
            WaterSoundPlayer.play(boat, WaterSoundCatalog.ICE_DODGING_START);
            player.displayClientMessage(Component.translatable("message.avatarbending.ice_dodging.started"), true);
            return Outcome.STARTED;
        }

        if (now - run.startTick > TIMEOUT_TICKS) {
            RUNS.remove(player.getUUID());
            player.displayClientMessage(Component.translatable("message.avatarbending.ice_dodging.timeout"), true);
            return Outcome.CANCELLED;
        }
        boolean colliding = boat.horizontalCollision;
        if (colliding && !run.wasColliding) {
            run.collisions++;
            WaterSoundPlayer.play(boat, WaterSoundCatalog.ICE_DODGING_COLLISION);
        }
        run.wasColliding = colliding;

        BlockPos finish = findMarker(level, boat.blockPosition(), IceDodgingMarkerBlock.Kind.FINISH);
        if (finish == null) return Outcome.NONE;
        RUNS.remove(player.getUUID());
        complete(player, run, finish, now);
        return Outcome.FINISHED;
    }

    private static void complete(ServerPlayer player, Run run, BlockPos finish, long now) {
        long ticks = Math.max(1, now - run.startTick);
        long par = IceDodgingScoring.parTicks(Math.sqrt(run.start.distSqr(finish)));
        IceDodgingScoring.Mark mark = IceDodgingScoring.choose(ticks, par, run.damage, run.collisions);

        WaterProfile profile = WaterProfiles.get(player);
        boolean firstMark = profile.getIceDodgingMark() == null || profile.getIceDodgingMark().isEmpty();
        boolean firstSkin = !profile.isWaterSkinGranted();
        if (firstMark) profile.setIceDodgingMark(mark.id());
        if (firstSkin) profile.setWaterSkinGranted(true);
        WaterProfiles.save(player, profile);

        WaterSoundPlayer.play(player, WaterSoundCatalog.ICE_DODGING_FINISH);
        player.displayClientMessage(Component.translatable("message.avatarbending.ice_dodging.finished",
                String.format(java.util.Locale.ROOT, "%.1f", ticks / 20.0)), false);
        if (firstMark) {
            WaterSoundPlayer.play(player, WaterSoundCatalog.ICE_DODGING_MARK);
            player.displayClientMessage(Component.translatable("message.avatarbending.ice_dodging.mark",
                    Component.translatable("mark.avatarbending." + mark.id())), false);
            IceDodgingMarks.onGranted(player);
        }
        if (firstSkin) {
            ItemStack skin = WaterSkinItem.full();
            if (!player.getInventory().add(skin)) player.drop(skin, false);
            player.displayClientMessage(Component.translatable("message.avatarbending.ice_dodging.water_skin"), false);
        }
    }

    private static BlockPos findMarker(Level level, BlockPos center, IceDodgingMarkerBlock.Kind kind) {
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-SCAN_RADIUS, -2, -SCAN_RADIUS),
                center.offset(SCAN_RADIUS, 1, SCAN_RADIUS))) {
            if (level.getBlockState(p).getBlock() instanceof IceDodgingMarkerBlock marker && marker.kind() == kind) {
                return p.immutable();
            }
        }
        return null;
    }
}
```

`src/main/java/com/avatarbending/culture/water/IceDodgingEvents.java`:

```java
package com.avatarbending.culture.water;

import com.avatarbending.AvatarBending;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Forge wiring for ice dodging: the per-tick observer, damage tally, mark riders. */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class IceDodgingEvents {
    private IceDodgingEvents() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.getVehicle() instanceof Boat || IceDodgingRuns.isRunning(player.getUUID())) {
            IceDodgingRuns.observe(player, player.getVehicle());
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) IceDodgingRuns.recordDamage(player, event.getAmount());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) IceDodgingMarks.applyRider(player);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) IceDodgingMarks.applyRider(player);
    }

    @SubscribeEvent
    public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) IceDodgingMarks.applyRider(player);
    }
}
```

- [ ] **Step 10: Lang**

```json
  "block.avatarbending.ice_dodging_start": "Ice Dodging Start Marker",
  "block.avatarbending.ice_dodging_finish": "Ice Dodging Finish Marker",
  "mark.avatarbending.brave": "the Mark of the Brave",
  "mark.avatarbending.wise": "the Mark of the Wise",
  "mark.avatarbending.trusted": "the Mark of the Trusted",
  "message.avatarbending.ice_dodging.started": "Ice dodging: guide the boat through the ice",
  "message.avatarbending.ice_dodging.abandoned": "Ice dodging abandoned",
  "message.avatarbending.ice_dodging.timeout": "Ice dodging: the tide has turned; the run is over",
  "message.avatarbending.ice_dodging.finished": "Ice dodging complete in %s seconds",
  "message.avatarbending.ice_dodging.mark": "Your forehead is painted with %s",
  "message.avatarbending.ice_dodging.water_skin": "The elders give you your first water skin"
```

- [ ] **Step 11: Run the GameTests to verify they pass**

Run: GAMETEST. Expected: all pass, including
`icedodginggametests.acleanfastrunpaintsthemarkofthewiseandgivesthefirstwaterskin`,
`icedodginggametests.asecondrunkeepsthefirstmarkandgivesnosecondskin`,
`icedodginggametests.leavingtheboatcancelstherun`.

- [ ] **Step 12: Prove the tests can fail**

1. In `complete` replace `if (firstMark) profile.setIceDodgingMark(mark.id());` with
   `profile.setIceDodgingMark(mark.id());` → `asecondrunkeepsthefirstmarkandgivesnosecondskin` FAILS. Restore.
2. Delete the `if (firstSkin) { ... }` block that gives the skin →
   `acleanfastrunpaintsthemarkofthewiseandgivesthefirstwaterskin` FAILS. Restore.
3. In `IceDodgingMarks.onGranted` delete `applyRider(player);` → the same test FAILS on the
   luck rider. Restore.
4. In `observe` return `Outcome.NONE` instead of removing the run when `vehicle` is not a boat
   → `leavingtheboatcancelstherun` FAILS. Restore.

- [ ] **Step 13: Commit**

```bash
git add src/main/java/com/avatarbending/core/water/IceDodgingScoring.java \
        src/main/java/com/avatarbending/block/water/IceDodgingMarkerBlock.java \
        src/main/java/com/avatarbending/culture/water/IceDodgingRuns.java \
        src/main/java/com/avatarbending/culture/water/IceDodgingMarks.java \
        src/main/java/com/avatarbending/culture/water/IceDodgingEvents.java \
        src/main/java/com/avatarbending/registry/WaterBlocks.java \
        src/main/java/com/avatarbending/registry/WaterItems.java \
        src/main/java/com/avatarbending/gametest/water/IceDodgingGameTests.java \
        src/test/java/com/avatarbending/core/water/IceDodgingScoringTest.java \
        src/main/resources/assets/avatarbending/lang/en_us.json
git commit -m "feat(water-culture): add the ice-dodging run whose mark is chosen by how it was sailed

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 12: The painted forehead mark (client cosmetic)

Water spec 5/6: the marks are "**painted on the forehead**"; the cosmetic is half of the
item. Every client must see every player's mark, so the server sends it on a bounded,
server-to-client packet over a Water-only channel (`avatarbending:water`, so `Net.java` stays
untouched): when a mark is granted (to the player and everyone tracking them), on login and
respawn (to the player and trackers), and when a player starts tracking another player (to
the tracker). The client keeps `entityId → mark` and a player render layer paints the mark
onto the forehead of the model's `hat` shell (slightly inflated, so it never z-fights the
skin), using a 64x64 skin-layout texture whose only opaque pixels are the forehead rows of the
hat front.

**Files:**
- Create: `src/main/java/com/avatarbending/network/water/WaterNet.java`
- Create: `src/main/java/com/avatarbending/network/water/SIceDodgingMarkPacket.java`
- Create: `src/main/java/com/avatarbending/client/water/IceDodgingMarkClient.java`
- Create: `src/main/java/com/avatarbending/client/water/IceDodgingMarkLayer.java`
- Modify: `src/main/java/com/avatarbending/client/water/WaterClientSetup.java`
- Modify: `src/main/java/com/avatarbending/culture/water/IceDodgingMarks.java`
- Modify: `src/main/java/com/avatarbending/culture/water/IceDodgingEvents.java`
- Create: `build_scripts/water/generate_ice_dodging_mark_textures.py`
- Create (generated): `src/main/resources/assets/avatarbending/textures/entity/water/ice_dodging_mark_{brave,wise,trusted}.png`
- Test: `src/main/java/com/avatarbending/gametest/water/IceDodgingMarkSyncGameTests.java`

**Interfaces:**
- Consumes: `IceDodgingScoring.sanitizeMarkId` (Task 11), `IceDodgingMarks.onGranted`,
  `WaterProfiles.get`.
- Produces: `WaterNet.CHANNEL` (`SimpleChannel`, `avatarbending:water`, protocol `"1"`),
  `WaterNet.register()` (runs from `FMLCommonSetupEvent` through its own MOD-bus subscriber —
  no hook in `AvatarBending`); `record SIceDodgingMarkPacket(int entityId, String mark)` with
  `encode`, bounded `decode` (`MAX_MARK_LENGTH = 16`, sanitized), `handle`;
  `IceDodgingMarks.sync(ServerPlayer)` / `sendTo(ServerPlayer target, ServerPlayer viewer)`;
  client `IceDodgingMarkClient.set(int, String)`, `get(int)`, `clear()`;
  `IceDodgingMarkLayer`.

- [ ] **Step 1: Write the failing GameTests**

`src/main/java/com/avatarbending/gametest/water/IceDodgingMarkSyncGameTests.java`:

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.water.WaterProfile;
import com.avatarbending.core.water.WaterProfiles;
import com.avatarbending.culture.water.IceDodgingMarks;
import com.avatarbending.network.water.SIceDodgingMarkPacket;
import io.netty.buffer.Unpooled;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Task 12: the forehead-mark packet is bounded and sanitized, and syncing never crashes. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class IceDodgingMarkSyncGameTests {
    private IceDodgingMarkSyncGameTests() {}

    private static SIceDodgingMarkPacket roundTrip(int id, String mark) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeVarInt(id);
        buf.writeUtf(mark);
        return SIceDodgingMarkPacket.decode(buf);
    }

    @GameTest(template = "empty")
    public static void markPacketRoundTripsAndRejectsGarbage(GameTestHelper helper) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        SIceDodgingMarkPacket.encode(new SIceDodgingMarkPacket(42, "trusted"), buf);
        SIceDodgingMarkPacket back = SIceDodgingMarkPacket.decode(buf);
        helper.assertTrue(back.entityId() == 42 && "trusted".equals(back.mark()), "a real mark survives the wire");
        helper.assertTrue(roundTrip(7, "cowardly").mark().isEmpty(), "an unknown mark decodes to no mark");
        boolean rejected;
        try {
            roundTrip(7, "x".repeat(64));
            rejected = false;
        } catch (RuntimeException expected) {
            rejected = true; // readUtf(MAX_MARK_LENGTH) refuses an over-long string
        }
        helper.assertTrue(rejected, "the decoder must be bounded");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void grantingAMarkSyncsWithoutCrashing(GameTestHelper helper) {
        WaterGameTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer player = WaterGameTestSupport.player(helper, "wt-mark", 2, 1, 2, 0f, 0f);
        ServerPlayer viewer = WaterGameTestSupport.player(helper, "wt-view", 4, 1, 2, 0f, 0f);
        WaterProfile profile = WaterProfiles.get(player);
        profile.setIceDodgingMark("brave");
        WaterProfiles.save(player, profile);
        IceDodgingMarks.onGranted(player);          // sends to the player and every tracker
        IceDodgingMarks.sendTo(player, viewer);      // what StartTracking sends
        helper.succeed();
    }
}
```

- [ ] **Step 2: Run to verify it fails**

Run: GAMETEST. Expected: compilation FAILS (`SIceDodgingMarkPacket`, `IceDodgingMarks.sendTo`).

- [ ] **Step 3: The channel and the packet**

`src/main/java/com/avatarbending/network/water/WaterNet.java`:

```java
package com.avatarbending.network.water;

import com.avatarbending.AvatarBending;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

/**
 * The Water element's own network channel, so Phase 2 never edits the shared Net.java
 * (merge safety). Registers itself from FMLCommonSetupEvent; no hook in AvatarBending.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class WaterNet {
    private static final String PROTOCOL = "1";
    private static int id = 0;

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(AvatarBending.MODID, "water"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private WaterNet() {}

    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(WaterNet::register);
    }

    public static void register() {
        // Pinned server-to-client: the handler touches client-only rendering state.
        CHANNEL.registerMessage(id++, SIceDodgingMarkPacket.class,
                SIceDodgingMarkPacket::encode, SIceDodgingMarkPacket::decode, SIceDodgingMarkPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }
}
```

`src/main/java/com/avatarbending/network/water/SIceDodgingMarkPacket.java`:

```java
package com.avatarbending.network.water;

import com.avatarbending.core.water.IceDodgingScoring;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server to client: entity {@code entityId} wears ice-dodging mark {@code mark} ("" = none). */
public record SIceDodgingMarkPacket(int entityId, String mark) {
    public static final int MAX_MARK_LENGTH = 16;

    public static void encode(SIceDodgingMarkPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId());
        buf.writeUtf(msg.mark(), MAX_MARK_LENGTH);
    }

    public static SIceDodgingMarkPacket decode(FriendlyByteBuf buf) {
        int entityId = buf.readVarInt();
        String mark = IceDodgingScoring.sanitizeMarkId(buf.readUtf(MAX_MARK_LENGTH));
        return new SIceDodgingMarkPacket(entityId, mark);
    }

    public static void handle(SIceDodgingMarkPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.avatarbending.client.water.IceDodgingMarkClient.set(msg.entityId(), msg.mark())));
        ctx.get().setPacketHandled(true);
    }
}
```

(`FriendlyByteBuf.writeUtf(String, int)` and `readUtf(int)` enforce the length on both
ends; `readUtf` throws `DecoderException` for a longer string, which Forge turns into a
dropped packet.)

- [ ] **Step 4: Server-side sync**

Replace `onGranted` in `IceDodgingMarks.java` and add the two sync methods (imports
`com.avatarbending.network.water.SIceDodgingMarkPacket`,
`com.avatarbending.network.water.WaterNet`, `net.minecraftforge.network.PacketDistributor`):

```java
    /** A mark was just painted: apply its rider and show it to everyone who can see the player. */
    public static void onGranted(ServerPlayer player) {
        applyRider(player);
        sync(player);
    }

    /** Sends the player's mark to the player and to every client tracking them. */
    public static void sync(ServerPlayer player) {
        WaterNet.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), packetFor(player));
    }

    /** Sends {@code target}'s mark to one {@code viewer} (on StartTracking). */
    public static void sendTo(ServerPlayer target, ServerPlayer viewer) {
        WaterNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> viewer), packetFor(target));
    }

    private static SIceDodgingMarkPacket packetFor(ServerPlayer player) {
        String mark = IceDodgingScoring.sanitizeMarkId(WaterProfiles.get(player).getIceDodgingMark());
        return new SIceDodgingMarkPacket(player.getId(), mark);
    }
```

In `IceDodgingEvents.java`, make `onLogin` and `onRespawn` also sync, and add the tracking
handler:

```java
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            IceDodgingMarks.applyRider(player);
            IceDodgingMarks.sync(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            IceDodgingMarks.applyRider(player);
            IceDodgingMarks.sync(player);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer viewer) {
            IceDodgingMarks.sendTo(target, viewer);
        }
    }
```

- [ ] **Step 5: Client cache and layer**

`src/main/java/com/avatarbending/client/water/IceDodgingMarkClient.java`:

```java
package com.avatarbending.client.water;

import com.avatarbending.AvatarBending;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

/** Client-only: which entity wears which ice-dodging mark, as told by the server. */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class IceDodgingMarkClient {
    private static final Map<Integer, String> MARKS = new HashMap<>();

    private IceDodgingMarkClient() {}

    public static void set(int entityId, String mark) {
        if (mark == null || mark.isEmpty()) MARKS.remove(entityId);
        else MARKS.put(entityId, mark);
    }

    public static String get(int entityId) {
        return MARKS.getOrDefault(entityId, "");
    }

    public static void clear() {
        MARKS.clear();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }
}
```

`src/main/java/com/avatarbending/client/water/IceDodgingMarkLayer.java`:

```java
package com.avatarbending.client.water;

import com.avatarbending.AvatarBending;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

/**
 * Paints the ice-dodging mark on the forehead (water spec 5/6). Renders the player model's
 * inflated {@code hat} part with a skin-layout texture that is opaque only on the forehead
 * rows of the hat front, so the paint sits just above the skin and follows every head pose.
 */
public class IceDodgingMarkLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public IceDodgingMarkLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    private static ResourceLocation texture(String mark) {
        return new ResourceLocation(AvatarBending.MODID, "textures/entity/water/ice_dodging_mark_" + mark + ".png");
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffers, int packedLight, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (player.isInvisible()) return;
        String mark = IceDodgingMarkClient.get(player.getId());
        if (mark.isEmpty()) return;
        ModelPart hat = getParentModel().hat;
        boolean wasVisible = hat.visible;
        hat.visible = true; // the paint shows even if the player hides their skin's hat layer
        hat.render(poseStack, buffers.getBuffer(RenderType.entityTranslucent(texture(mark))), packedLight,
                LivingEntityRenderer.getOverlayCoords(player, 0.0f));
        hat.visible = wasVisible;
    }
}
```

Add to `WaterClientSetup` (imports `net.minecraft.client.renderer.entity.player.PlayerRenderer`):

```java
    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            PlayerRenderer renderer = event.getSkin(skin);
            if (renderer != null) renderer.addLayer(new IceDodgingMarkLayer(renderer));
        }
    }
```

- [ ] **Step 6: The mark textures**

Create `build_scripts/water/generate_ice_dodging_mark_textures.py` with exactly this content:

```python
"""The three ice-dodging forehead marks (water spec 5 and 6): Mark of the Brave, Mark of the
Wise, Mark of the Trusted, "painted on the forehead" in blue.

    python build_scripts/water/generate_ice_dodging_mark_textures.py

Each output is a 64x64 player-skin-layout texture that is transparent everywhere except the
forehead rows of the HAT layer's front face (u 40..47, v 8..15; forehead = v 9..10). The
client IceDodgingMarkLayer renders the player model's `hat` part with this texture, so the
paint sits on the slightly inflated hat shell and never z-fights the skin's own face.
"""
import os
import sys

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending", "textures",
                   "entity", "water")
PAINT = (38, 84, 196, 255)
FACE_U, FACE_V = 40, 8

# Face-relative pixels (x 0..7, y 0..7); the forehead is y 1..2.
MARKS = {
    # two rising strokes, like a spearhead: courage
    "brave": [(2, 2), (3, 1), (4, 1), (5, 2)],
    # a circle with a centre point: leadership and decisiveness
    "wise": [(3, 1), (4, 1), (2, 2), (5, 2), (3, 2), (4, 2)],
    # a steady horizontal bar: steadiness
    "trusted": [(1, 2), (2, 2), (3, 2), (4, 2), (5, 2), (6, 2)],
}


def main():
    os.makedirs(OUT, exist_ok=True)
    for mark, pixels in MARKS.items():
        img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
        for (x, y) in pixels:
            img.putpixel((FACE_U + x, FACE_V + y), PAINT)
        img.save(os.path.join(OUT, "ice_dodging_mark_%s.png" % mark))
    if len(set(tuple(p) for p in MARKS.values())) != 3:
        sys.exit("the three marks must be distinct")
    print("wrote %d ice-dodging mark textures" % len(MARKS))


if __name__ == "__main__":
    main()
```

Run: `python build_scripts/water/generate_ice_dodging_mark_textures.py`
Expected: `wrote 3 ice-dodging mark textures`.

- [ ] **Step 7: Run the GameTests to verify they pass**

Run: GAMETEST. Expected: all pass, including
`icedodgingmarksyncgametests.markpacketroundtripsandrejectsgarbage`,
`icedodgingmarksyncgametests.grantingamarksyncswithoutcrashing`, and the three
`icedodginggametests.*` from Task 11 (they now exercise `sync` too).

- [ ] **Step 8: Prove the packet test can fail**

1. In `decode` replace `readUtf(MAX_MARK_LENGTH)` with `readUtf()` → the "decoder must be
   bounded" assertion FAILS. Restore.
2. In `decode` drop the `sanitizeMarkId(...)` wrapper → "an unknown mark decodes to no mark"
   FAILS. Restore.

- [ ] **Step 9: Client smoke check (log only, no GUI)**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew runClient --console=plain`;
once `run/logs/latest.log` shows the title screen loaded, quit normally. Expected in the log:
no exception mentioning `IceDodgingMarkLayer`, `WaterClientSetup` or `avatarbending:water`
(the channel), and no `Missing` texture warning for `ice_dodging_mark_*`. Rendering the mark
itself needs a player in a world with a mark; that is covered by the data path tests above and
recorded as the one unverified-by-eye item of this plan (no GUI).

- [ ] **Step 10: Commit**

```bash
git add src/main/java/com/avatarbending/network/water/WaterNet.java \
        src/main/java/com/avatarbending/network/water/SIceDodgingMarkPacket.java \
        src/main/java/com/avatarbending/client/water/IceDodgingMarkClient.java \
        src/main/java/com/avatarbending/client/water/IceDodgingMarkLayer.java \
        src/main/java/com/avatarbending/client/water/WaterClientSetup.java \
        src/main/java/com/avatarbending/culture/water/IceDodgingMarks.java \
        src/main/java/com/avatarbending/culture/water/IceDodgingEvents.java \
        src/main/java/com/avatarbending/gametest/water/IceDodgingMarkSyncGameTests.java \
        build_scripts/water/generate_ice_dodging_mark_textures.py \
        src/main/resources/assets/avatarbending/textures/entity/water
git commit -m "feat(water-culture): paint the ice-dodging mark on the forehead via a bounded water-channel packet

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 13: Item and block art, recipes, the creative tab, and an asset-completeness test

Every registered Water item needs a model, a texture it points at and a lang name; every
block a blockstate. A GameTest walks the live registries and the classpath resources so a
missing asset fails a test instead of shipping a purple-and-black cube. Recipes cover the
everyday kit the spec describes as made by hand (the water skin, foods, Misu's stars — frozen
blossoms, the ice standing in for the freeze — Hakoda's mine, the pump, the hand-carved
pendants, the skiff); armor and weapons are found as loot (Plan C), as the spec's structure
sections place them.

**Files:**
- Create: `build_scripts/water/generate_water_item_textures.py`
- Create (generated): `textures/item/*.png` for the 18 non-armor icons +
  `textures/item/wolf_shield_model.png`; `textures/block/{spirit_oasis_spring,portable_water_pump_side,portable_water_pump_top,ice_dodging_start,ice_dodging_finish}.png`;
  `models/item/*.json`, `models/block/*.json`, `blockstates/*.json` for the 4 blocks
- Create: `src/main/resources/data/avatarbending/recipes/{water_skin,sea_prunes,seaweed_bread,seaweed_noodles,seaweed_cookies,flower_star,tangle_mine,portable_water_pump,betrothal_necklace,betrothal_armband,swamp_skiff}.json`
- Modify (only if needed): `src/main/java/com/avatarbending/registry/WaterCreativeTab.java`
- Test: `src/main/java/com/avatarbending/gametest/water/WaterAssetGameTests.java`

**Interfaces:**
- Consumes: every `WaterItems`/`WaterBlocks` entry from Tasks 2-11; Plan A `WaterCreativeTab.TABS`.
- Produces: the asset files; `WaterAssetGameTests.RECIPES` (the recipe id list). Plan C, when it
  adds scroll items, must add their models/lang or this test fails — by design.

- [ ] **Step 1: Write the failing GameTests**

`src/main/java/com/avatarbending/gametest/water/WaterAssetGameTests.java`:

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.registry.WaterBlocks;
import com.avatarbending.registry.WaterItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Every Water item has a model, its texture and a name; every block a blockstate; every recipe loads. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterAssetGameTests {
    public static final List<String> RECIPES = List.of("water_skin", "sea_prunes", "seaweed_bread",
            "seaweed_noodles", "seaweed_cookies", "flower_star", "tangle_mine", "portable_water_pump",
            "betrothal_necklace", "betrothal_armband", "swamp_skiff");
    /** Texture references inside a model (not "parent", which names another model). */
    private static final Pattern TEXTURE = Pattern.compile(
            "\"(?:layer0|face|particle|all|end|side)\"\\s*:\\s*\"avatarbending:((?:item|block)/[a-z0-9_]+)\"");

    private WaterAssetGameTests() {}

    private static boolean exists(String path) {
        return WaterAssetGameTests.class.getResource(path) != null;
    }

    @GameTest(template = "empty")
    public static void everyWaterItemHasAModelTextureAndName(GameTestHelper helper) {
        String lang = WaterSoundGameTests.readResource("/assets/avatarbending/lang/en_us.json");
        WaterItems.ITEMS.getEntries().forEach(entry -> {
            String id = entry.getId().getPath();
            String model = "/assets/avatarbending/models/item/" + id + ".json";
            helper.assertTrue(exists(model), "missing item model " + model);
            Matcher m = TEXTURE.matcher(WaterSoundGameTests.readResource(model));
            while (m.find()) {
                String tex = "/assets/avatarbending/textures/" + m.group(1) + ".png";
                helper.assertTrue(exists(tex), id + " points at missing texture " + tex);
            }
            boolean named = lang.contains("\"item.avatarbending." + id + "\"") || lang.contains("\"block.avatarbending." + id + "\"");
            helper.assertTrue(named, "no en_us name for " + id);
        });
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everyWaterBlockHasABlockstateAndEveryRecipeLoads(GameTestHelper helper) {
        WaterBlocks.BLOCKS.getEntries().forEach(entry -> {
            String path = "/assets/avatarbending/blockstates/" + entry.getId().getPath() + ".json";
            helper.assertTrue(exists(path), "missing blockstate " + path);
        });
        var recipes = helper.getLevel().getRecipeManager();
        for (String id : RECIPES) {
            helper.assertTrue(recipes.byKey(new ResourceLocation(AvatarBending.MODID, id)).isPresent(),
                    "recipe avatarbending:" + id + " did not load");
        }
        helper.succeed();
    }
}
```

- [ ] **Step 2: Run to verify it fails**

Run: GAMETEST. Expected: `everywateritemhasamodeltextureandname` FAILS with
`missing item model ...` for the first icon-only item in registration order (the armor models
exist since Task 3 and the wolf shield's since Task 4, but its texture does not — either
message is a correct RED); `everywaterblockhasablockstateandeveryrecipeloads` FAILS on
`missing blockstate /assets/avatarbending/blockstates/portable_water_pump.json`.

- [ ] **Step 3: Write and run the art script**

Create `build_scripts/water/generate_water_item_textures.py` with exactly this content:

```python
"""Pillow icons, block textures, item/block models and blockstates for every Water Tribe item
and block that is not armor (water spec sections 5 and 6).

    python build_scripts/water/generate_water_item_textures.py

Every icon carries the canon detail the spec names: the battle club's polar-bear-femur shaft,
ball head and hooking notch; the jaw blade's teeth; the L-shaped metal boomerang; the whale
tooth scimitar and the machete with teeth along the dull side; the bone-headed spear; the
blue-and-white axe blade on a white handle; Misu's frozen blossom stars; the bamboo-framed
skin of the tangle mine; the blue stone pendant on a navy choker; the flat swamp skiff.

The wolf shield's 3D element model is hand-written in Task 4 (models/item/wolf_shield.json and
wolf_shield_blocking.json); this script only paints the texture it samples
(textures/item/wolf_shield_model.png) and never overwrites those two model files.
"""
import json
import math
import os

from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending")
TEX_ITEM = os.path.join(ASSETS, "textures", "item")
TEX_BLOCK = os.path.join(ASSETS, "textures", "block")
MODEL_ITEM = os.path.join(ASSETS, "models", "item")
MODEL_BLOCK = os.path.join(ASSETS, "models", "block")
BLOCKSTATES = os.path.join(ASSETS, "blockstates")

CLEAR = (0, 0, 0, 0)
BONE = (232, 226, 206, 255)
BONE_SHADE = (190, 182, 160, 255)
METAL = (178, 184, 194, 255)
METAL_DARK = (110, 116, 128, 255)
WOOD = (120, 84, 48, 255)
WOOD_DARK = (84, 58, 32, 255)
LEATHER = (140, 96, 58, 255)
LEATHER_DARK = (100, 66, 38, 255)
WATER = (64, 120, 220, 255)
WATER_LIGHT = (140, 190, 245, 255)
SPIRIT = (200, 225, 255, 255)
SPIRIT_GLOW = (150, 190, 255, 255)
GLASS = (220, 235, 245, 160)
NAVY = (26, 40, 90, 255)
PENDANT = (54, 110, 200, 255)
PENDANT_LIGHT = (130, 180, 240, 255)
ICE = (190, 225, 250, 255)
PETAL = (240, 160, 200, 255)
PETAL_LIGHT = (255, 214, 234, 255)
BAMBOO = (170, 170, 70, 255)
BAMBOO_DARK = (120, 124, 44, 255)
SKIN = (160, 120, 80, 255)
KELP = (60, 100, 50, 255)
PRUNE = (86, 44, 88, 255)
PRUNE_LIGHT = (130, 80, 130, 255)
BREAD = (196, 150, 90, 255)
BOWL = (110, 76, 44, 255)
MOSS_STONE = (96, 110, 92, 255)
STONE = (126, 126, 126, 255)
BLUE_BAND = (40, 80, 170, 255)
TOOTH = (244, 240, 226, 255)

FLAT_ITEMS = []


def new():
    return Image.new("RGBA", (16, 16), CLEAR)


def save_item(name, img):
    img.save(os.path.join(TEX_ITEM, name + ".png"))
    FLAT_ITEMS.append(name)


# --- items -------------------------------------------------------------------------------
def water_skin():
    img = new()
    d = ImageDraw.Draw(img)
    d.ellipse([3, 5, 12, 15], fill=LEATHER, outline=LEATHER_DARK)
    d.rectangle([6, 2, 9, 5], fill=LEATHER_DARK)
    d.line([(4, 3), (11, 3)], fill=BLUE_BAND)          # the blue cord
    d.line([(5, 9), (10, 9)], fill=WATER_LIGHT)         # water sloshing inside
    save_item("water_skin", img)


def spirit_oasis_vial():
    img = new()
    d = ImageDraw.Draw(img)
    d.rectangle([6, 1, 9, 3], fill=WOOD)                # cork
    d.rectangle([5, 4, 10, 14], fill=GLASS, outline=METAL_DARK)
    d.rectangle([6, 7, 9, 13], fill=SPIRIT)              # silvery-blue spirit water
    d.point([(7, 8), (8, 10)], fill=SPIRIT_GLOW)
    save_item("spirit_oasis_vial", img)


def battle_club():
    img = new()
    d = ImageDraw.Draw(img)
    d.line([(2, 14), (9, 7)], fill=BONE, width=2)        # polar bear femur shaft
    d.point([(2, 15), (1, 14)], fill=BONE_SHADE)          # femur knuckle at the grip
    d.ellipse([8, 2, 14, 8], fill=BONE_SHADE, outline=WOOD_DARK)  # heavy ball head
    d.point([(10, 9), (11, 10)], fill=CLEAR)              # hooking notch
    d.line([(9, 9), (10, 10)], fill=WOOD_DARK)
    save_item("battle_club", img)


def jaw_blade():
    img = new()
    d = ImageDraw.Draw(img)
    d.arc([1, 3, 15, 17], start=200, end=340, fill=BONE, width=3)   # arctic wolf jawbone
    for x in range(4, 13, 2):
        d.point((x, 7), fill=TOOTH)                                  # teeth on the sawing edge
        d.point((x, 6), fill=BONE_SHADE)
    d.rectangle([1, 11, 3, 14], fill=LEATHER)                        # wrapped grip
    save_item("jaw_blade", img)


def boomerang():
    img = new()
    d = ImageDraw.Draw(img)
    d.polygon([(2, 3), (5, 2), (7, 11), (13, 10), (14, 13), (4, 14)], fill=METAL, outline=METAL_DARK)
    d.line([(4, 4), (6, 12)], fill=METAL_DARK)
    save_item("boomerang", img)


def whale_tooth_scimitar():
    img = new()
    d = ImageDraw.Draw(img)
    d.arc([2, -6, 22, 14], start=110, end=200, fill=TOOTH, width=3)  # curved whale tooth blade
    d.line([(3, 12), (5, 14)], fill=LEATHER, width=2)
    d.line([(2, 11), (6, 11)], fill=BONE_SHADE)
    save_item("whale_tooth_scimitar", img)


def whale_tooth_machete():
    img = new()
    d = ImageDraw.Draw(img)
    d.polygon([(4, 12), (13, 2), (15, 3), (7, 13)], fill=METAL, outline=METAL_DARK)
    for (x, y) in ((6, 9), (8, 7), (10, 5), (12, 3)):
        d.point((x - 1, y - 1), fill=TOOTH)                           # teeth along the dull side
    d.line([(1, 15), (4, 12)], fill=LEATHER, width=2)
    save_item("whale_tooth_machete", img)


def bone_spear():
    img = new()
    d = ImageDraw.Draw(img)
    d.line([(1, 15), (11, 5)], fill=WOOD, width=1)                   # wooden haft
    d.polygon([(10, 4), (15, 0), (12, 6)], fill=BONE, outline=BONE_SHADE)  # bone head
    d.point((10, 6), fill=LEATHER)
    save_item("bone_spear", img)


def water_tribe_axe():
    img = new()
    d = ImageDraw.Draw(img)
    d.line([(3, 15), (10, 4)], fill=BONE, width=2)                   # medium white handle
    d.polygon([(8, 1), (14, 2), (14, 8), (10, 6)], fill=BLUE_BAND)    # blue-and-white blade
    d.line([(14, 2), (14, 8)], fill=(245, 248, 255, 255))
    save_item("water_tribe_axe", img)


def flower_star():
    img = new()
    cx, cy = 7.5, 7.5
    for i in range(5):
        a = i * 2 * math.pi / 5 - math.pi / 2
        for r in range(1, 7):
            x, y = int(round(cx + r * math.cos(a))), int(round(cy + r * math.sin(a)))
            img.putpixel((x, y), ICE if r >= 5 else PETAL)             # frozen, sharpened tips
        for r in (2, 3):
            x, y = int(round(cx + r * math.cos(a + 0.35))), int(round(cy + r * math.sin(a + 0.35)))
            img.putpixel((x, y), PETAL_LIGHT)
    img.putpixel((7, 7), (250, 220, 90, 255))
    img.putpixel((8, 8), (250, 220, 90, 255))
    save_item("flower_star", img)


def tangle_mine():
    img = new()
    d = ImageDraw.Draw(img)
    d.ellipse([3, 4, 12, 13], fill=SKIN, outline=LEATHER_DARK)       # dried animal skin
    d.line([(2, 3), (13, 14)], fill=BAMBOO, width=1)                  # bamboo frame
    d.line([(13, 3), (2, 14)], fill=BAMBOO, width=1)
    d.line([(7, 2), (7, 15)], fill=BAMBOO_DARK)
    d.point([(5, 12), (10, 12)], fill=KELP)                           # seaweed poking out
    save_item("tangle_mine", img)


def betrothal(name, band_len):
    img = new()
    d = ImageDraw.Draw(img)
    if band_len == "choker":
        d.arc([2, 0, 13, 11], start=0, end=180, fill=NAVY, width=2)  # navy choker
    else:
        d.rectangle([2, 5, 13, 8], fill=NAVY)                          # armband
    d.ellipse([5, 8, 10, 14], fill=PENDANT, outline=NAVY)              # hand-carved blue stone
    d.arc([6, 9, 9, 13], start=180, end=360, fill=PENDANT_LIGHT)       # carved crescent motif
    save_item(name, img)


def swamp_skiff():
    img = new()
    d = ImageDraw.Draw(img)
    d.rectangle([1, 8, 14, 11], fill=BAMBOO, outline=BAMBOO_DARK)      # flat bottom
    for x in range(3, 14, 3):
        d.line([(x, 8), (x, 11)], fill=BAMBOO_DARK)
    d.line([(9, 1), (4, 12)], fill=WOOD)                                # the pole
    save_item("swamp_skiff", img)


def foods():
    img = new()
    d = ImageDraw.Draw(img)
    for (x, y) in ((3, 6), (8, 4), (7, 10)):
        d.ellipse([x, y, x + 4, y + 3], fill=PRUNE, outline=PRUNE_LIGHT)
    save_item("sea_prunes", img)

    img = new()
    d = ImageDraw.Draw(img)
    d.ellipse([2, 5, 13, 12], fill=BREAD, outline=WOOD)
    for p in ((5, 7), (8, 9), (10, 7)):
        d.point(p, fill=KELP)
    save_item("seaweed_bread", img)

    img = new()
    d = ImageDraw.Draw(img)
    d.pieslice([2, 2, 13, 14], start=0, end=180, fill=BOWL)
    for x in range(4, 12, 2):
        d.line([(x, 5), (x + 1, 9)], fill=KELP)
    save_item("seaweed_noodles", img)

    img = new()
    d = ImageDraw.Draw(img)
    for (x, y) in ((2, 3), (8, 8)):
        d.ellipse([x, y, x + 5, y + 5], fill=BREAD, outline=WOOD)
        d.point((x + 2, y + 2), fill=KELP)
    save_item("seaweed_cookies", img)


def wolf_shield_model_texture():
    """16x16 sampled by the element model: blue field, bone-white rim, white wolf mark."""
    img = Image.new("RGBA", (16, 16), (36, 72, 150, 255))
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 15, 15], outline=BONE)
    d.rectangle([1, 1, 14, 14], outline=BONE_SHADE)
    d.polygon([(8, 4), (11, 7), (10, 11), (8, 12), (6, 11), (5, 7)], fill=(225, 232, 245, 255))
    d.point([(6, 3), (10, 3)], fill=(225, 232, 245, 255))                # ears
    d.point([(7, 8), (9, 8)], fill=NAVY)                                  # eyes
    img.putpixel((0, 0), BONE)                                            # edge-face sample pixel
    img.save(os.path.join(TEX_ITEM, "wolf_shield_model.png"))


# --- blocks ------------------------------------------------------------------------------
def block_tex(name, img):
    img.save(os.path.join(TEX_BLOCK, name + ".png"))


def spirit_oasis_spring():
    img = Image.new("RGBA", (16, 16), MOSS_STONE)
    d = ImageDraw.Draw(img)
    for p in ((1, 1), (14, 2), (2, 13), (12, 14), (7, 0)):
        d.point(p, fill=STONE)
    d.ellipse([3, 3, 12, 12], fill=SPIRIT_GLOW)
    d.ellipse([5, 5, 10, 10], fill=SPIRIT)
    block_tex("spirit_oasis_spring", img)


def portable_water_pump():
    side = Image.new("RGBA", (16, 16), WOOD)
    d = ImageDraw.Draw(side)
    for y in (3, 12):
        d.line([(0, y), (15, y)], fill=METAL_DARK)                      # iron bands
    for x in (4, 9, 14):
        d.line([(x, 0), (x, 15)], fill=WOOD_DARK)
    d.rectangle([6, 6, 9, 9], fill=METAL)                                # pump spout
    block_tex("portable_water_pump_side", side)
    top = Image.new("RGBA", (16, 16), WOOD_DARK)
    d = ImageDraw.Draw(top)
    d.ellipse([4, 4, 11, 11], fill=WATER)
    d.rectangle([7, 0, 8, 6], fill=METAL)                                # pump handle
    block_tex("portable_water_pump_top", top)


def ice_dodging_marker(name, mark_color):
    img = Image.new("RGBA", (16, 16), BONE)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 15, 15], outline=BONE_SHADE)
    d.rectangle([0, 5, 15, 10], fill=BLUE_BAND)                          # tribe banner stripe
    for x in range(16):
        y = 7 + (1 if (x // 2) % 2 else 0)
        img.putpixel((x, y), WATER_LIGHT)                                # wave line
    d.rectangle([6, 1, 9, 3], fill=mark_color)
    block_tex(name, img)


def write_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as fh:
        json.dump(data, fh, indent=2)
        fh.write("\n")


def block_models():
    cube_all = {"spirit_oasis_spring": "spirit_oasis_spring",
                "ice_dodging_start": "ice_dodging_start",
                "ice_dodging_finish": "ice_dodging_finish"}
    for block, tex in cube_all.items():
        write_json(os.path.join(MODEL_BLOCK, block + ".json"),
                   {"parent": "minecraft:block/cube_all",
                    "textures": {"all": "avatarbending:block/" + tex}})
    write_json(os.path.join(MODEL_BLOCK, "portable_water_pump.json"),
               {"parent": "minecraft:block/cube_column",
                "textures": {"end": "avatarbending:block/portable_water_pump_top",
                             "side": "avatarbending:block/portable_water_pump_side"}})
    for block in list(cube_all) + ["portable_water_pump"]:
        write_json(os.path.join(BLOCKSTATES, block + ".json"),
                   {"variants": {"": {"model": "avatarbending:block/" + block}}})
        write_json(os.path.join(MODEL_ITEM, block + ".json"),
                   {"parent": "avatarbending:block/" + block})


def main():
    for d in (TEX_ITEM, TEX_BLOCK, MODEL_ITEM, MODEL_BLOCK, BLOCKSTATES):
        os.makedirs(d, exist_ok=True)
    water_skin()
    spirit_oasis_vial()
    battle_club()
    jaw_blade()
    boomerang()
    whale_tooth_scimitar()
    whale_tooth_machete()
    bone_spear()
    water_tribe_axe()
    flower_star()
    tangle_mine()
    betrothal("betrothal_necklace", "choker")
    betrothal("betrothal_armband", "band")
    swamp_skiff()
    foods()
    wolf_shield_model_texture()
    spirit_oasis_spring()
    portable_water_pump()
    ice_dodging_marker("ice_dodging_start", (60, 170, 90, 255))
    ice_dodging_marker("ice_dodging_finish", (200, 40, 40, 255))
    handheld = {"battle_club", "jaw_blade", "whale_tooth_scimitar", "whale_tooth_machete",
                "bone_spear", "water_tribe_axe"}
    for name in FLAT_ITEMS:
        parent = "minecraft:item/handheld" if name in handheld else "minecraft:item/generated"
        write_json(os.path.join(MODEL_ITEM, name + ".json"),
                   {"parent": parent, "textures": {"layer0": "avatarbending:item/" + name}})
    block_models()
    print("wrote %d item icons, 5 block textures, 4 block models and blockstates" % len(FLAT_ITEMS))


if __name__ == "__main__":
    main()
```

Run: `python build_scripts/water/generate_water_item_textures.py`
Expected: `wrote 18 item icons, 5 block textures, 4 block models and blockstates`.
Check `git status`: `models/item/wolf_shield.json` and `wolf_shield_blocking.json` are
**unchanged** (the script never writes them).

Look at the icons (no GUI): write an 8x contact sheet to
`C:/Users/alonl/AppData/Local/Temp/water_items_contact.png` the same way as Task 3 Step 5 and
open it with the Read tool. Confirm the club's ball head and notch, the jaw blade's teeth,
the L-shaped boomerang, the blue-and-white axe, the pink-and-ice flower star, the navy choker
with the blue pendant, the flat skiff. Note what you saw in the task report.

- [ ] **Step 4: Recipes**

Create each file under `src/main/resources/data/avatarbending/recipes/`:

`water_skin.json`:
```json
{
  "type": "minecraft:crafting_shaped",
  "category": "equipment",
  "pattern": [" S ", "L L", " L "],
  "key": { "S": { "item": "minecraft:string" }, "L": { "item": "minecraft:leather" } },
  "result": { "item": "avatarbending:water_skin" }
}
```

`sea_prunes.json`:
```json
{
  "type": "minecraft:crafting_shapeless",
  "category": "misc",
  "ingredients": [ { "item": "minecraft:dried_kelp" }, { "item": "minecraft:sweet_berries" } ],
  "result": { "item": "avatarbending:sea_prunes", "count": 2 }
}
```

`seaweed_bread.json`:
```json
{
  "type": "minecraft:crafting_shaped",
  "category": "misc",
  "pattern": ["WKW"],
  "key": { "W": { "item": "minecraft:wheat" }, "K": { "item": "minecraft:dried_kelp" } },
  "result": { "item": "avatarbending:seaweed_bread" }
}
```

`seaweed_noodles.json`:
```json
{
  "type": "minecraft:crafting_shapeless",
  "category": "misc",
  "ingredients": [ { "item": "minecraft:bowl" }, { "item": "minecraft:dried_kelp" },
                   { "item": "minecraft:dried_kelp" }, { "item": "minecraft:wheat" } ],
  "result": { "item": "avatarbending:seaweed_noodles" }
}
```

`seaweed_cookies.json`:
```json
{
  "type": "minecraft:crafting_shapeless",
  "category": "misc",
  "ingredients": [ { "item": "minecraft:wheat" }, { "item": "minecraft:dried_kelp" }, { "item": "minecraft:sugar" } ],
  "result": { "item": "avatarbending:seaweed_cookies", "count": 4 }
}
```

`flower_star.json` (living blossoms, frozen):
```json
{
  "type": "minecraft:crafting_shapeless",
  "category": "equipment",
  "ingredients": [ { "tag": "minecraft:small_flowers" }, { "item": "minecraft:ice" } ],
  "result": { "item": "avatarbending:flower_star", "count": 4 }
}
```

`tangle_mine.json` (bamboo frame, dried skin, skunk fish and seaweed):
```json
{
  "type": "minecraft:crafting_shaped",
  "category": "equipment",
  "pattern": ["BLB", "KPK", "BLB"],
  "key": {
    "B": { "item": "minecraft:bamboo" },
    "L": { "item": "minecraft:leather" },
    "K": { "item": "minecraft:dried_kelp" },
    "P": { "item": "minecraft:pufferfish" }
  },
  "result": { "item": "avatarbending:tangle_mine", "count": 2 }
}
```

`portable_water_pump.json`:
```json
{
  "type": "minecraft:crafting_shaped",
  "category": "redstone",
  "pattern": [" I ", "PWP", "PPP"],
  "key": {
    "I": { "item": "minecraft:iron_ingot" },
    "W": { "item": "minecraft:water_bucket" },
    "P": { "tag": "minecraft:planks" }
  },
  "result": { "item": "avatarbending:portable_water_pump" }
}
```

`betrothal_necklace.json` (a blue stone pendant on a navy choker):
```json
{
  "type": "minecraft:crafting_shapeless",
  "category": "misc",
  "ingredients": [ { "item": "minecraft:string" }, { "item": "minecraft:blue_dye" }, { "item": "minecraft:lapis_lazuli" } ],
  "result": { "item": "avatarbending:betrothal_necklace" }
}
```

`betrothal_armband.json`:
```json
{
  "type": "minecraft:crafting_shapeless",
  "category": "misc",
  "ingredients": [ { "item": "minecraft:leather" }, { "item": "minecraft:blue_dye" }, { "item": "minecraft:lapis_lazuli" } ],
  "result": { "item": "avatarbending:betrothal_armband" }
}
```

`swamp_skiff.json` (mangrove planks lashed with vines; distinct from the vanilla mangrove boat's pattern):
```json
{
  "type": "minecraft:crafting_shaped",
  "category": "misc",
  "pattern": ["MVM", "MMM"],
  "key": { "M": { "item": "minecraft:mangrove_planks" }, "V": { "item": "minecraft:vine" } },
  "result": { "item": "avatarbending:swamp_skiff" }
}
```

(`crafting_shaped` result stacks default to count 1; the water bucket's crafting remainder
returns the bucket, as in vanilla cake.)

- [ ] **Step 5: The creative tab lists everything**

Open `src/main/java/com/avatarbending/registry/WaterCreativeTab.java`. Its tab builder's
`displayItems` must be exactly
`(params, output) -> WaterItems.ITEMS.getEntries().forEach(entry -> output.accept(entry.get()))`,
so every item from every Phase 2 plan appears in the "Water Tribes" tab with no per-item
list to maintain. If Plan A wrote anything else there, replace that lambda with this one; if
the tab has no `icon`, add `.icon(() -> new ItemStack(WaterItems.WATER_SKIN.get()))` (the
spec's "single most important non-weapon item").

- [ ] **Step 6: Run the GameTests to verify they pass**

Run: GAMETEST. Expected: all pass, including `waterassetgametests.everywateritemhasamodeltextureandname`
and `waterassetgametests.everywaterblockhasablockstateandeveryrecipeloads`. Also grep the
server log for `Parsing error loading recipe avatarbending:`: expected none.

- [ ] **Step 7: Prove the tests can fail**

1. Delete `textures/item/jaw_blade.png` → `everywateritemhasamodeltextureandname` FAILS
   naming it. Regenerate.
2. Change `"minecraft:vine"` to `"minecraft:vines"` in `swamp_skiff.json` →
   `everywaterblockhasablockstateandeveryrecipeloads` FAILS on `swamp_skiff`. Restore.

- [ ] **Step 8: Build and client log check**

Run: BUILD (expected BUILD SUCCESSFUL, all unit tests green). Run the client log check as in
Task 3 Step 6: no `Missing`/`Unable to load model` lines for any `avatarbending:` Water
model or texture, and no `Exception loading blockstate` for the four Water blocks.

- [ ] **Step 9: Commit**

```bash
git add build_scripts/water/generate_water_item_textures.py \
        src/main/resources/assets/avatarbending/textures/item \
        src/main/resources/assets/avatarbending/textures/block/spirit_oasis_spring.png \
        src/main/resources/assets/avatarbending/textures/block/portable_water_pump_side.png \
        src/main/resources/assets/avatarbending/textures/block/portable_water_pump_top.png \
        src/main/resources/assets/avatarbending/textures/block/ice_dodging_start.png \
        src/main/resources/assets/avatarbending/textures/block/ice_dodging_finish.png \
        src/main/resources/assets/avatarbending/models/item \
        src/main/resources/assets/avatarbending/models/block/spirit_oasis_spring.json \
        src/main/resources/assets/avatarbending/models/block/portable_water_pump.json \
        src/main/resources/assets/avatarbending/models/block/ice_dodging_start.json \
        src/main/resources/assets/avatarbending/models/block/ice_dodging_finish.json \
        src/main/resources/assets/avatarbending/blockstates/spirit_oasis_spring.json \
        src/main/resources/assets/avatarbending/blockstates/portable_water_pump.json \
        src/main/resources/assets/avatarbending/blockstates/ice_dodging_start.json \
        src/main/resources/assets/avatarbending/blockstates/ice_dodging_finish.json \
        src/main/resources/data/avatarbending/recipes \
        src/main/java/com/avatarbending/registry/WaterCreativeTab.java \
        src/main/java/com/avatarbending/gametest/water/WaterAssetGameTests.java
git commit -m "feat(water-items): paint every Water item and block, add recipes, and test asset completeness

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

(`textures/item` and `models/item` are added as directories: before committing run
`git status --short src/main/resources/assets/avatarbending/textures/item src/main/resources/assets/avatarbending/models/item`
and confirm every listed file is a Water file — `scroll_fire_fists.*` is 1A's and is
already committed, so it does not appear.)

---

### Task 14: The eight Tier-3 hero cues — generated once

Ruling P-9 names exactly eight hero cues, the only ElevenLabs spend for Water: `water.release`,
`water.ice_freeze`, `water.whip`, `water.ice_breath`, `water.spout_loop`, `water.healing`,
`water.bloodbending`, `water.full_moon`. Each has had a working Tier-2 composite since Task 1;
there is no GUI to audition those, so (as 1E ruled, R10) the eight are generated once each
without an in-game listen. The prompts are written from the water spec's section 7 as
direction to a sound designer. The script is modelled on the Hogwarts mod's
`generate_dementor_sounds.py` (key file, MP3, ffmpeg to mono OGG Vorbis) with two
credit-protecting changes: it skips every cue whose OGG exists, and it re-uses a
paid-for MP3 left in the scratch folder if only the conversion failed. It takes no
arguments, so there is no "re-take one cue" path.

**Files:**
- Create: `build_scripts/water/generate_water_sounds.py`
- Create (generated, once): `src/main/resources/assets/avatarbending/sounds/water/{release,ice_freeze,whip,ice_breath,spout_loop,healing,bloodbending,full_moon}.ogg`
- Modify (regenerated): `src/main/resources/assets/avatarbending/sounds.json`
- Modify: `src/test/java/com/avatarbending/core/water/WaterSoundCatalogTest.java`

**Interfaces:**
- Consumes: `generate_water_sounds_json.py` (Task 1) — it switches a hero entry to its file as
  soon as the OGG exists; `WaterSoundCatalog.HERO`, `heroFileName`.
- Produces: eight OGGs; hero sounds.json entries `{"name": "avatarbending:water/<file>", "stream": false}`.

- [ ] **Step 1: Write the failing unit test**

Add to `WaterSoundCatalogTest.java`:

```java
    @Test
    void heroCuesPlayTheirGeneratedFiles() throws IOException {
        String json = Files.readString(SOUNDS, StandardCharsets.UTF_8);
        for (String hero : WaterSoundCatalog.HERO) {
            String file = WaterSoundCatalog.heroFileName(hero);
            assertTrue(json.contains("\"name\": \"avatarbending:water/" + file + "\""),
                    "sounds.json must point " + hero + " at its generated file");
            Path ogg = Path.of("src/main/resources/assets/avatarbending/sounds/water/" + file + ".ogg");
            assertTrue(Files.isRegularFile(ogg) && Files.size(ogg) > 1000, "missing or empty " + ogg);
        }
    }
```

Run: UNIT-ONE with `com.avatarbending.core.water.WaterSoundCatalogTest`.
Expected: FAIL — `sounds.json must point water.release at its generated file`.

- [ ] **Step 2: Write the generation script**

Create `build_scripts/water/generate_water_sounds.py` with exactly this content:

```python
"""Generate the eight Tier-3 hero sound cues for the Water element through the ElevenLabs SFX
API (ruling P-9; master spec 10.1; water spec section 7). This is the entire Tier-3 budget
for Water. Do not add a ninth cue.

Modelled on the Hogwarts Magic mod's build_scripts/generate_dementor_sounds.py: read the key
from C:\\Users\\alonl\\eleven_key.txt (never printed, never committed), generate an MP3,
convert it to mono OGG Vorbis with ffmpeg, drop it into the resource pack.

Each cue is generated ONCE. The script skips every cue whose OGG already exists, and reuses an
MP3 already sitting in the scratch directory when only the ffmpeg step failed, so re-running
it after a crash or a network error never spends credit on a cue that was already paid for.
There is no per-cue re-take argument on purpose.

    python build_scripts/water/generate_water_sounds.py

After it runs, re-run build_scripts/water/generate_water_sounds_json.py: it notices the OGG
files and points the eight hero events at them.
"""

import json
import os
import subprocess
import sys
import urllib.request

KEY_FILE = r"C:\Users\alonl\eleven_key.txt"
API = "https://api.elevenlabs.io/v1/sound-generation"

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT_DIR = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending",
                       "sounds", "water")
TMP_DIR = os.path.join(os.environ.get("TEMP", "."), "water_sfx")

# file name -> (prompt, seconds, prompt_influence). Prompts are direction to a sound designer,
# written from the water spec's section 7: water cues swell rather than strike; ice is a
# separate crystalline palette.
SOUNDS = {
    "release": (
        "A low pressurized surge of water released outward. It swells instead of striking: a "
        "heavy held mass of water sloshing, then driven forward in one rushing push that ends "
        "in a soft wet slap. Deep and controlled, never an explosion. No music, no voice.",
        2.0,
        0.6,
    ),
    "ice_freeze": (
        "Water freezing solid in an instant: a fast rising crystalline crackle that suddenly "
        "stops dead, then settles into a low structural groan of fresh ice taking its own "
        "weight. Crisp, glassy and close. No music, no voice.",
        2.5,
        0.6,
    ),
    "whip": (
        "A whip made of water: a quick rising draw of water pulled up out of a pool, ending in a "
        "sharp liquid crack like a wet bullwhip snapping, with a fine spray of droplets after. "
        "Unmistakably water, not fire and not leather. No music, no voice.",
        1.5,
        0.6,
    ),
    "ice_breath": (
        "A long slow inhale with real human breath noise, a held beat of silence, then a soft "
        "steady hissing exhale that turns into a thin crackle of frost spreading outward across "
        "a surface. Intimate and quiet. No music, no voice, no words.",
        5.0,
        0.55,
    ),
    "spout_loop": (
        "A deep rotating rumble of a spinning column of water with a hollow core, like a "
        "whirlpool standing upright and churning steadily. Even and continuous so it loops "
        "without an obvious seam: no swell at the start, no fade at the end. No music, no voice.",
        4.0,
        0.5,
    ),
    "healing": (
        "A soft sustained chime with a watery shimmer, gentle and luminous, like silvery-blue "
        "light moving through water. Calm and non-percussive, slowly fading. No melody, no "
        "music, no voice.",
        3.0,
        0.5,
    ),
    "bloodbending": (
        "Deliberately unpleasant and unlike any water sound: a low wet pulse at heartbeat "
        "tempo, thick and organic, with a faint creaking tension under it, as if a body is being "
        "held against its will. Dark and close, the surroundings muffled. No music, no voice, "
        "no words.",
        4.0,
        0.6,
    ),
    "full_moon": (
        "An ambient cue for a full moon rising over a frozen sea: a slow swelling tone like cold "
        "air over still water, with a faint high glassy shimmer that rises and resolves softly. "
        "Calm, vast and reverent. No melody, no music, no voice.",
        5.0,
        0.45,
    ),
}


def read_key():
    with open(KEY_FILE, encoding="utf-8") as fh:
        return fh.read().strip()


def generate(key, name, prompt, seconds, influence):
    payload = {
        "text": prompt,
        "duration_seconds": seconds,
        "prompt_influence": influence,
    }
    req = urllib.request.Request(
        API,
        data=json.dumps(payload).encode("utf-8"),
        headers={"xi-api-key": key, "Content-Type": "application/json"},
        method="POST",
    )
    with urllib.request.urlopen(req, timeout=180) as resp:
        data = resp.read()
    mp3 = os.path.join(TMP_DIR, name + ".mp3")
    with open(mp3, "wb") as fh:
        fh.write(data)
    return mp3


def to_ogg(mp3, name):
    ogg = os.path.join(OUT_DIR, name + ".ogg")
    subprocess.run(
        ["ffmpeg", "-y", "-i", mp3, "-ac", "1", "-c:a", "libvorbis", "-q:a", "5", ogg],
        check=True,
        capture_output=True,
    )
    return ogg


def main():
    if len(sys.argv) > 1:
        sys.exit("this script takes no arguments: it generates each missing hero cue exactly once")
    if len(SOUNDS) != 8:
        sys.exit("the Water Tier-3 budget is exactly eight cues (ruling P-9)")
    os.makedirs(TMP_DIR, exist_ok=True)
    os.makedirs(OUT_DIR, exist_ok=True)

    missing = [n for n in SOUNDS if not os.path.isfile(os.path.join(OUT_DIR, n + ".ogg"))]
    for name in SOUNDS:
        if name not in missing:
            print("skip %s: %s.ogg already exists (generated once, never again)" % (name, name))
    if not missing:
        print("nothing to generate")
        return

    key = None
    for name in missing:
        prompt, seconds, influence = SOUNDS[name]
        mp3 = os.path.join(TMP_DIR, name + ".mp3")
        if os.path.isfile(mp3) and os.path.getsize(mp3) > 0:
            print("reusing the already-paid-for %s.mp3" % name)
        else:
            if key is None:
                key = read_key()
            print("generating", name, "...")
            mp3 = generate(key, name, prompt, seconds, influence)
        ogg = to_ogg(mp3, name)
        print("  wrote %s (%d bytes)" % (ogg, os.path.getsize(ogg)))


if __name__ == "__main__":
    main()
```

- [ ] **Step 3: Pre-flight (no credit spent)**

1. `ls src/main/resources/assets/avatarbending/sounds/water/` — expected: the directory does
   not exist or holds none of the eight names. If any of the eight OGGs exists, it was already
   paid for: leave it; the script will skip it.
2. `test -s C:/Users/alonl/eleven_key.txt && echo key-present` — prints `key-present`. Never
   `cat` the key, never echo it, never pass it on a command line.
3. `ffmpeg -version | head -1` — prints an ffmpeg version.
4. `git check-ignore -q C:/Users/alonl/eleven_key.txt; echo $?` is irrelevant (the key lives
   outside the repo); confirm `git status --short` shows no file containing the key.

- [ ] **Step 4: Run the generator — exactly once**

Run exactly once, and do not re-run it to "improve" a cue:

```bash
python build_scripts/water/generate_water_sounds.py
```

Expected: eight `generating <name> ...` / `wrote .../sounds/water/<name>.ogg (N bytes)` pairs.
If it stops part-way (network error, API error), fix the cause and run the same command
**once more**: it prints `skip <name>: <name>.ogg already exists` for every cue already
generated and only generates the missing ones (or converts a paid-for MP3 left in
`%TEMP%/water_sfx`). A cue that exists is never regenerated, whatever it sounds like —
ledger any cue that seems wrong for a human listen later instead of spending credit.

- [ ] **Step 5: Point the hero events at the files**

Run: `python build_scripts/water/generate_water_sounds_json.py`
Expected: `wrote 105 water sound events (8 hero cues as generated files) and 105 subtitles`.
The eight hero entries in `sounds.json` now read
`{"name": "avatarbending:water/<file>", "stream": false}`; the 97 other Water entries are
unchanged; so are all non-water entries.

- [ ] **Step 6: Run the tests**

Run: UNIT-ONE with `com.avatarbending.core.water.WaterSoundCatalogTest` → PASS (10 tests).
Run: GAMETEST → all pass; `everyeventreferencedbysoundsjsonexists` skips the eight file
entries (their names contain `/`) and still checks every event reference.
Grep the server log for `Unable to` and `sounds.json`: expected nothing for `avatarbending`.
Then the client log check (Task 3 Step 6): the log must not contain
`Invalid sound` / `missing sound` / `Unable to play unknown soundEvent` for any
`avatarbending:water/*`.

RED check (no credit): rename `sounds/water/whip.ogg` to `whip.bak`, re-run the JSON
generator → `heroCuesPlayTheirGeneratedFiles` FAILS (`water.whip` falls back to its Tier-2
composite). Rename it back, re-run the generator, PASS. Do **not** run
`generate_water_sounds.py` during this check.

- [ ] **Step 7: Full verification and commit**

Run: BUILD → BUILD SUCCESSFUL. Run: GAMETEST → `All <n> required tests passed :)` with every
Water suite present (`watersoundgametests`, `waterarmorgametests`, `wolfshieldgametests`,
`waterweapongametests`, `waterthrowngametests`, `waterdevicegametests`,
`waterprovisiongametests`, `spiritoasisgametests`, `betrothalgametests`,
`icedodginggametests`, `icedodgingmarksyncgametests`, `waterassetgametests`).

```bash
git add build_scripts/water/generate_water_sounds.py \
        src/main/resources/assets/avatarbending/sounds/water \
        src/main/resources/assets/avatarbending/sounds.json \
        src/test/java/com/avatarbending/core/water/WaterSoundCatalogTest.java
git commit -m "feat(water-sound): generate the eight Tier-3 Water hero cues once and point their events at them

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

## Rulings made while writing this plan

- Ruling: B-1 the wolf shield's "functional notch" is a server-side counter-thrust — while the
  wolf shield is raised and the bone-headed spear is in the main hand, each blocked melee hit
  triggers a 5-damage spear thrust into an attacker within 3.5 blocks (1 s cooldown) — vanilla
  consumes the attack key while an item is in use, so "thrust while blocking" cannot be an
  input without client-side input hacks that cannot be verified headless; the ShieldBlockEvent
  path is server-authoritative and GameTest-able — cost if wrong: the notch reacts instead of
  letting the player choose when to strike.
- Ruling: B-2 sounds.json alternatives are not layers — several entries in one sounds.json event
  are picked one per play (verified in `SoundManager$Preparations$1`); Tier-2 layering is done
  in code (`WaterSoundCatalog.LAYERS` played by `WaterSoundPlayer`) and sounds.json supplies
  retuning (event-type pitch/volume multiply) and variation — the master spec's "two or three
  vanilla events fired together" is otherwise not achievable as data — cost if wrong: none
  (both mechanisms are used).
- Ruling: B-3 each of the 16 families gets exactly four cue ids `water.<root>.{windup,release,impact,loop}`
  (64 events), and the R/shift variants reuse their family's cues or the palette/hero cues
  (e.g. every R-press freeze plays `water.ice_freeze`) — the spec asks for windup/release/impact/loop
  per ability, not per variant, and 48 more events would be unused names — cost if wrong: Plan D
  asks for a variant-specific event, a one-line catalog + generator addition.
- Ruling: B-4 ice-dodging mark tie-break is Brave > Wise > Trusted, par = distance / 0.35 blocks
  per tick (minimum 40 ticks), Brave full at 6 damage, Trusted zero at 5 collisions — the spec
  names the three play patterns but no thresholds — cost if wrong: constants in
  `IceDodgingScoring`.
- Ruling: B-5 the mark is painted once (first completed run) and the first water skin is given
  once, both recorded on `WaterProfile` — canon paints the mark at fourteen, once; the spec
  calls the run "the source of the first water skin" — cost if wrong: players cannot re-roll a
  mark.
- Ruling: B-6 ice-dodging mark stat riders: Brave +0.5 attack damage, Wise +1 luck, Trusted +0.1
  knockback resistance (transient, re-applied on login/respawn/dimension change) — the spec
  says "a small stat rider each" without values; each maps the mark's virtue (courage, judgement,
  steadiness) — cost if wrong: three constants.
- Ruling: B-7 the forehead mark travels on a new `avatarbending:water` SimpleChannel registered
  by its own MOD-bus subscriber — keeps `Net.java` and `AvatarBending.java` untouched
  (merge safety) — cost if wrong: a second channel id to keep in protocol sync (version "1").
- Ruling: B-8 filling the water skin leaves the water source in place (like a glass bottle) —
  8 charges are a carried supply and vanilla bottles do the same; draining a real source per
  charge would make an 8-charge skin a bucket duplicate with a bar — cost if wrong: one
  `level.setBlock` in `WaterSkinItem.use` (and then the place/break-event routine).
- Ruling: B-9 flower stars require the thrower to be a waterbender and are crafted from a small
  flower + ice (4 stars) — canon: "freeze the water inside living blossoms ... then propel them
  by bending"; crafting cannot require bending, so ice stands in for the freeze — cost if
  wrong: non-benders cannot use a canon item they could craft.
- Ruling: B-10 the Spirit Oasis vial works from anywhere in the inventory and, like the Totem
  of Undying, not against damage that bypasses invulnerability — the spec says "revives on
  death" with no hand requirement; `/kill` and the void must stay absolute — cost if wrong: a
  hand requirement is one method.
- Ruling: B-11 betrothal motifs are three Water Tribe emblems (tribe insignia, full moon, ocean
  wave) cycled by sneak-use; shared chi = +1 chi/s for a bender whose partner is within 16
  blocks in the same dimension — the spec says "player-chosen carved motif" and "small linked
  buff" without values; a text-entry motif would need a GUI screen — cost if wrong: motif list
  and two constants.
- Ruling: B-12 swamp skiff = a `Boat` subclass on the vanilla bamboo-raft hull (flat-bottomed)
  with a 1.02x per-tick thrust for a waterbender on water (~24 % faster at steady state, capped
  at 0.55 b/t), applied where the boat is locally controlled — vanilla boats are simulated by
  the controlling client, so a server-only boost would be overwritten — cost if wrong: feel only.
- Ruling: B-13 weapons and armor get no crafting recipes; they come from Plan C's loot (Southern
  village: jaw blade, battle club, boomerang, heirloom necklace; armory: armor/weapons) — the
  spec places them as loot and says nothing of crafting them — cost if wrong: add recipe JSONs.
- Ruling: B-14 the portable water pump is always on (no redstone) and removes fire blocks
  without posting a break event — it is a placed device, not bending (master 5.4's routine
  names the bending player as actor); fire blocks have no block entity and drop nothing —
  cost if wrong: a claim mod cannot veto a pump's fire suppression inside its claim.

---

## What this plan deliberately does not include

| Excluded | Why | Owner |
|---|---|---|
| Waterbending scrolls and `hama_scroll` | scrolls are world/loot content | Plan C |
| Placing the spirit spring, ice-dodging markers, heirloom necklace and village weapon loot in structures | structures and loot tables | Plan C (uses the ids and NBT in this plan's Produces blocks) |
| Full-moon offering blessing, koi, koi-harm eclipse, rite arming | Spirit Oasis structure mechanics | Plan C |
| The Southern village ice-dodging hazard lane itself (icebergs, buoys) | a structure | Plan C |
| Playing ability cues (windup/release/impact/loop), the freeze cue on R, spout loop, healing glow cue | the abilities | Plan D, through `WaterSoundPlayer.play` + `WaterSoundCatalog` ids |
| Refilling the water skin by condensation and plant draining | ability effects | Plan D (`ice_breath_condense`, `plantbending_drain` call `WaterSkinItem.fill`) |
| Northern Water Warrior "construct size + chi regen at night" bonus | chi sampler and constructs | Plan A (`WaterChiConditions.Inputs.northernWarriorArmorAtNight`) via this plan's `WaterArmorSets.isNorthernWarriorFullSet`; Plan D wires the sampler |
| Detecting the water skin as a water source | the source scanner | Plan A (`WaterSourceScanner`, by id `avatarbending:water_skin`) |
| Full-moon ambient trigger | lunar events | Plan A (`LunarEvents` plays `avatarbending:water.full_moon`) |
| Waterbending-powered submarine and ice torpedoes | cut (D12, spec section 8 item 2) | — |
| Sculpted 3D armor silhouettes (a real wolf-head model, a leaf-hat brim) | needs Blockbench modelling, not Pillow; the canon details are painted on the vanilla layers | a later modelling pass |
| Style-variant animations for the three styles; playerAnimator clips | ruling P-2 | a later animation pass |
| Hearing the Tier-2 and Tier-3 cues in game | no GUI (CONTROLLER_RULES) | a human listen after the phase |

---

## Self-Review

**1. Spec coverage** (water spec rows owned by Plan B → task):

| Spec row | Task |
|---|---|
| §4 Water Tribe parka (hood, wave designs, fur, mukluks; cold/freeze immunity) | 2 (behaviour), 3 (art) |
| §4 Southern warrior kit (gray greaves/bracers with white circle, wolf face paint; movement) | 2, 3 |
| §4 Wolf armor (wolf-head helmet, bracers, greaves) | 2, 3 |
| §4 Wolf shield (hexagonal, blue, bone rim, side notches, functional with spear) | 4 (model + mechanic), 13 (texture) |
| §4 Northern Water Warrior (hood, mask, three red forehead lines; night bonus hook) | 2, 3 |
| §4 Foggy Swamp (leaf hat, wooden guards, barefoot; movement + swim) | 2, 3 |
| §5 Water skin (refill from any source; condensation/plant draining) | 8 (+ Plan D fills) |
| §5 Vial of Spirit Oasis water (one-use, one per world, revives) | 9 |
| §5 Battle club (femur, ball head, notch disarms) | 5, 13 |
| §5 Jaw blade (intruder detector) | 5, 13 |
| §5 Boomerang (returns) | 6, 13 |
| §5 Whale's tooth scimitar; machete with whale teeth; axe | 5, 13 |
| §5 Bone-headed spear | 4, 13 |
| §5 Flower throwing stars (frozen blossoms, bending-propelled, shatter on hard block) | 6, 13 |
| §5 Tangle mine (floats, detonates on contact) | 7, 13 |
| §5 Portable water pump (suppresses fire in a radius) | 7, 13 |
| §5 Betrothal necklace (blue stone on navy choker, made by the giver) | 10, 13 |
| §5 Ice-dodging marks (Brave/Wise/Trusted, forehead, stat rider) | 11, 12 |
| §5 Swamp skiff (flat-bottomed, faster for a bender) | 8, 13 |
| §5 Sea prunes, seaweed bread, noodles, cookies (cold resistance, chi) | 8, 13 |
| §5 Waterbending scroll; submarine | excluded (Plan C; D12) |
| §6 Ice dodging (timed boat run, mark by play pattern, first water skin, honorary runners) | 11 |
| §6 Betrothal (motif, give, shared chi nearby, partner death marker, armband, heirloom carver) | 10 (heirloom NBT for Plan C) |
| §6 Spirit Oasis offering blessing / koi eclipse | excluded (Plan C) |
| §7 Water palette (swell, draw, slosh, surge, slap, rolling loop) | 1 |
| §7 Ice palette (freeze crackle-stop-groan, shatter, creeping tick, sled hiss) | 1 |
| §7 windup/release/impact/loop for all 16 families | 1 |
| §7 named cues: whip, ice breath, spout, healing, bloodbending, full moon (+ release, ice freeze) | 1 (Tier 2), 14 (Tier 3, once) |
| Master 10.1 Tier 1/2 first, Tier 3 only named cues, key never committed | 1, 14 |
| Architecture: `WaterSkinItem` contract API, `WaterSounds` event ids, marker block ids, spring block | 8, 1, 11, 9 |

**2. Placeholder scan.** Searched the plan for "TBD", "TODO", "implement later", "similar to
Task", "add validation", "handle edge cases": none. Every code step has complete code; every
generated asset has its complete generator script; every JSON is written out. The two
conditional steps are explicit about both branches: `WaterClientSetup` (create it, or add the
method if Plan A created it — Task 4 Step 7) and the creative-tab lambda (Task 13 Step 5).

**3. Type consistency.** `WaterSoundCatalog` constants used by later tasks (`WATER_SKIN_FILL`,
`SPRING_DRAW`, `VIAL_REVIVE`, `BATTLE_CLUB_DISARM`, `JAW_BLADE_SENSE`, `BOOMERANG_THROW`,
`BOOMERANG_CATCH`, `FLOWER_STAR_THROW`, `FLOWER_STAR_SHATTER`, `TANGLE_MINE_ARM`,
`TANGLE_MINE_BURST`, `PUMP_SPRAY`, `WOLF_SHIELD_THRUST`, `BETROTHAL_CARVE`, `BETROTHAL_BOND`,
`BETROTHAL_PARTNER_FELL`, `SKIFF_PADDLE`, `ICE_DODGING_START/COLLISION/FINISH/MARK`) are all
defined in Task 1 and all 21 appear in the generator's `ITEMS` dict with the same ids;
`WaterSoundPlayer.play(Entity, String)` and the 7-argument form are the only two signatures
used. `WaterGameTestSupport.player(helper, name, x, y, z, yaw, pitch)` is called with that
shape everywhere. `WaterItems` fields referenced across tasks (`WATER_SKIN`, `BONE_SPEAR`,
`WOLF_SHIELD`, `BATTLE_CLUB`, `JAW_BLADE`, `BOOMERANG`, `FLOWER_STAR`, `TANGLE_MINE`,
`PORTABLE_WATER_PUMP`, `SPIRIT_OASIS_SPRING`, `SPIRIT_OASIS_VIAL`, `BETROTHAL_NECKLACE`,
`BETROTHAL_ARMBAND`, `SWAMP_SKIFF`, `SEA_PRUNES`, `SEAWEED_BREAD`, `SEAWEED_NOODLES`,
`SEAWEED_COOKIES`, `ICE_DODGING_START`, `ICE_DODGING_FINISH`, `armor(String)`) are each
defined exactly once. `WaterSkinItem.full()` (Task 8) is used by `IceDodgingRuns` (Task 11),
which runs later. `IceDodgingMarks.onGranted` is defined in Task 11 and extended (same
signature) in Task 12. `IceDodgingScoring.sanitizeMarkId` (Task 11) is used by the Task 12
packet. The item ids in `WaterAssetGameTests.RECIPES` match the recipe file names in Task 13
Step 4, and the icon names written by `generate_water_item_textures.py` match every
non-armor, non-block item id registered in Tasks 4-11 (`wolf_shield` samples
`wolf_shield_model`).

---

## API verification

Checked against the 1.20.1 official-mapped Forge jar
(`forge-1.20.1-47.4.23_mapped_official_1.20.1.jar`, via `javap`), the Forge 47.4.23 sources
jar, and the 1.20.1 `client-extra.jar` (vanilla assets). "jar" = javap on the mapped jar.

Additionally, while writing the plan every Java block in it (62 files, with the WaterItems /
WaterBlocks / WaterEntities appends, the Task 12 edits applied, and two-method stubs standing
in for Plan A's `WaterProfile`/`WaterProfiles`) was compiled with `javac` 17 against the
mapped Forge jar, the Gradle-cached dependency jars and the worktree's compiled 1A-1B classes:
zero errors. The four unit-test classes were run with the JUnit 5 launcher against the
generator's output: 24 of 25 pass; the 25th is Task 14's `heroCuesPlayTheirGeneratedFiles`,
which fails as intended until the hero OGGs exist. All three Python scripts were run
(`--check` passes; the Tier-3 script was exercised only on its skip path, with placeholder
files, spending nothing). GameTests could not be run (no Gradle for plan authors).

| Name | Where verified | Verdict |
|---|---|---|
| `ArmorMaterial` (8 abstract methods incl. `getDurabilityForType(ArmorItem.Type)`, `getDefenseForType`) | jar | OK |
| `ArmorItem(ArmorMaterial, ArmorItem.Type, Item.Properties)`, `getType()`, `getMaterial()`, `getDefaultAttributeModifiers(EquipmentSlot)` | jar | OK |
| `ArmorItem.Type` HELMET/CHESTPLATE/LEGGINGS/BOOTS, `getName()` = helmet/chestplate/leggings/boots, `getSlot()` | jar (`javap -c` constructor strings) | OK |
| Armor texture path `%s:textures/models/armor/%s_layer_%d%s.png` from `getName()` | jar (`HumanoidArmorLayer.getArmorResource` string constant) | OK |
| `IForgeItem#canWalkOnPowderedSnow(ItemStack, LivingEntity)` and `PowderSnowBlock.canEntityWalkOnPowderSnow` calling `ItemStack.canWalkOnPowderedSnow` | Forge sources; jar (`javap -c PowderSnowBlock`) | OK |
| `ItemTags.FREEZE_IMMUNE_WEARABLES` checked per slot by `LivingEntity.canFreeze()` | jar (`javap -c LivingEntity`) | OK |
| `ForgeMod.SWIM_SPEED` (`RegistryObject<Attribute>`) | Forge sources | OK |
| `Attributes.MOVEMENT_SPEED/ATTACK_DAMAGE/ATTACK_SPEED/LUCK/KNOCKBACK_RESISTANCE`; `AttributeModifier(UUID, String, double, Operation)`; `AttributeInstance.addTransientModifier/removeModifier(UUID)/getValue` | jar | OK |
| `Item.BASE_ATTACK_DAMAGE_UUID`, `BASE_ATTACK_SPEED_UUID` (protected static) | jar | OK |
| `Tier` (6 methods + default `getTag`), `Tiers.IRON`, `TieredItem(Tier, Properties)`, `SwordItem(Tier, int, float, Properties)`, `AxeItem(Tier, float, float, Properties)` | jar | OK |
| `ShieldItem(Properties)`, `isValidRepairItem`, inherits `canPerformAction` (SHIELD_BLOCK) | jar | OK |
| `ShieldBlockEvent(LivingEntity, DamageSource, float)`, `getDamageSource()`; `ForgeHooks.onShieldBlock(LivingEntity, DamageSource, float)` | Forge sources | OK |
| Vanilla shield geometry: plate `addBox(-6,-11,-2,12,22,1)`, handle `addBox(-1,-3,-1,2,6,6)`; BEWLR `scale(1,-1,-1)`; `shield.json` / `shield_blocking.json` display values | jar (`javap -c ShieldModel`, `BlockEntityWithoutLevelRenderer`); client-extra.jar | OK |
| `ItemProperties.register(Item, ResourceLocation, ItemPropertyFunction)` | jar | OK |
| `LivingEntity.startUsingItem/getUseItem/isUsingItem`, `broadcastBreakEvent(InteractionHand|EquipmentSlot)`, `getItemBySlot/setItemSlot`, `addEffect`, `hasEffect`, `setHealth/getMaxHealth`, `removeAllEffects` | jar | OK |
| `Player.attack(Entity)`, `getCooldowns()` → `ItemCooldowns.addCooldown/isOnCooldown`, `getInventory()`, `Inventory.add/countItem/items/getItem/getContainerSize`, `drop(ItemStack, boolean)`, `PERSISTED_NBT_TAG`, `getGameProfile()` | jar | OK |
| `Entity.spawnAtLocation(ItemStack[, float])`, `setShiftKeyDown`, `isShiftKeyDown`, `horizontalCollision`, `getPersistentData`, `getBlockX/Y/Z`, `setTicksFrozen/getTicksFrozen`, `clearFire`, `isOnFire`, `setSecondsOnFire`, `isControlledByLocalInstance`, `move(MoverType, Vec3)`, `getAddEntityPacket()` non-abstract, `hasImpulse` | jar | OK |
| `ItemEntity.setPickUpDelay(int)` | jar | OK |
| `ThrowableItemProjectile(EntityType, LivingEntity, Level)`, `getDefaultItem`, `setItem/getItem`; `ThrowableProjectile.getGravity()` (protected); `Projectile.onHitEntity/onHitBlock/getOwner/shootFromRotation` | jar | OK |
| `ItemSupplier.getItem()`; `ThrownItemRenderer(Context)` and `(Context, float, boolean)`; `BoatRenderer(Context, boolean)` | jar | OK |
| `EntityRenderersEvent.RegisterRenderers.registerEntityRenderer`, `AddLayers.getSkins()/getSkin(String)` | jar | OK |
| `EntityType.Builder.of/sized/clientTrackingRange/updateInterval/build(String)`; `MobCategory.MISC` | jar | OK |
| `Boat(EntityType, Level)`, `setVariant/getVariant`, `Boat.Type.BAMBOO`, `getDropItem()`, protected `getPaddleSound()`, `getControllingPassenger()`; `controlBoat` is private (hence the tick override) | jar | OK |
| `Level.explode(Entity, double, double, double, float, Level.ExplosionInteraction)`, `ExplosionInteraction.NONE`, `playSound(Player, double, double, double, SoundEvent, SoundSource, float, float)`, `getGameTime`, `removeBlock(BlockPos, boolean)`, `getFluidState`, `noCollision(Entity, AABB)`, `getEntitiesOfClass(Class, AABB[, Predicate])`, `dimension()` | jar | OK |
| `LevelAccessor.scheduleTick(BlockPos, Block, int)`; `BlockBehaviour.onPlace(...)`, `tick(BlockState, ServerLevel, BlockPos, RandomSource)`, `use(BlockState, Level, BlockPos, Player, InteractionHand, BlockHitResult)`; `BlockStateBase.use(Level, Player, InteractionHand, BlockHitResult)`, `getDestroySpeed`, `hasBlockEntity` | jar | OK |
| `BaseFireBlock` (FIRE and SOUL_FIRE extend it) | jar | OK |
| `BlockBehaviour.Properties.of/mapColor/strength(float,float)/noLootTable/lightLevel/sound`; `SoundType.WOOD/AMETHYST`; `MapColor.WOOD/WATER/COLOR_LIGHT_BLUE` | jar | OK |
| `BlockPos.betweenClosed(BlockPos, BlockPos)`, `immutable()`, `Vec3i.distSqr(Vec3i)`, `Vec3.atCenterOf`, `horizontalDistance`, `BlockHitResult(Vec3, Direction, BlockPos, boolean)` | jar | OK |
| `Item.use/useOn/finishUsingItem/interactLivingEntity/inventoryTick/onCraftedBy/isBarVisible/getBarWidth/getBarColor/appendHoverText/isFoil`, protected static `getPlayerPOVHitResult(Level, Player, ClipContext.Fluid)`; `ClipContext.Fluid.SOURCE_ONLY/ANY/NONE` | jar | OK |
| `ItemStack.copyWithCount/getOrCreateTag/hasTag/getTag/getAttributeModifiers(EquipmentSlot)/hurtAndBreak` | jar | OK |
| `FoodProperties.Builder.nutrition/saturationMod/fast/build`; `Item.Properties.food/stacksTo/durability/rarity` | jar | OK |
| `DamageSources.generic/thrown/mobAttack/playerAttack/fellOutOfWorld`; `DamageSource.is(TagKey)`; `DamageTypeTags.BYPASSES_INVULNERABILITY` | jar | OK |
| `LivingDeathEvent` (cancelable); `ForgeHooks.onLivingDeath(LivingEntity, DamageSource)` returns true when cancelled | Forge sources | OK |
| `SavedData.save(CompoundTag)/setDirty`; `DimensionDataStorage.computeIfAbsent(Function, Supplier, String)`; `ServerLevel.getDataStorage`; `MinecraftServer.overworld()/getPlayerList()`; `PlayerList.getPlayer(UUID)`; `ServerPlayer.server` (public field), `serverLevel()` | jar (no `SavedData.Factory` in 1.20.1) | OK |
| `CompoundTag.putUUID/getUUID/hasUUID`; `Tag.TAG_COMPOUND` | jar | OK |
| `ServerLevel.sendParticles(ParticleOptions, double×3, int, double×4)`; `ParticleTypes.SPLASH/GLOW/ITEM`; `ItemParticleOption(ParticleType, ItemStack)` | jar | OK |
| `SoundEvent.createVariableRangeEvent(ResourceLocation)`; every `minecraft:` event id in the generator (e.g. `entity.player.splash.high_speed`, `block.bubble_column.whirlpool_inside`, `entity.warden.heartbeat`, `block.sculk_sensor.clicking`, `ui.toast.challenge_complete`) | jar (`javap -c SoundEvents` string constants, cross-checked by script); re-checked at runtime by `WaterSoundGameTests` | OK |
| sounds.json `"type":"event"` multiplies its volume/pitch into the referenced event's (`MultipliedFloats`); alternatives are weighted picks | jar (`javap -c SoundManager$Preparations$1`) | OK |
| `FriendlyByteBuf.writeVarInt/readVarInt/writeUtf(String, int)/readUtf(int)` | jar | OK |
| `NetworkRegistry.newSimpleChannel`, 6-arg `SimpleChannel.registerMessage(..., Optional<NetworkDirection>)`, `PacketDistributor.TRACKING_ENTITY_AND_SELF/PLAYER`, `DistExecutor.unsafeRunWhenOn` | Forge sources; existing `Net.java` | OK |
| `ChunkMap.broadcastAndSend` ignores untracked entities (why syncing a test player never NPEs) | jar (`javap -c ChunkMap`) | OK |
| `PlayerEvent.StartTracking.getTarget()`, `PlayerLoggedInEvent`, `PlayerRespawnEvent`, `PlayerChangedDimensionEvent`, `TickEvent.PlayerTickEvent.player/phase`, `LivingHurtEvent.getAmount()`, `ClientPlayerNetworkEvent.LoggingOut` | jar / Forge sources | OK |
| `RenderLayer(RenderLayerParent)`, `getParentModel()`; `HumanoidModel.hat`; `ModelPart.visible`, `render(PoseStack, VertexConsumer, int, int)`; `RenderType.entityTranslucent(ResourceLocation)`; `LivingEntityRenderer.getOverlayCoords`, `addLayer`; `PlayerRenderer extends LivingEntityRenderer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>>` | jar | OK |
| `RecipeManager.byKey(ResourceLocation)` | jar | OK |
| `GameTestHelper.spawn/spawnWithNoFreeWill/setBlock/getBlockState/absolutePos/getEntities(EntityType, BlockPos, double)/succeedWhen/runAtTickTime/assertBlockPresent/assertBlockNotPresent/assertTrue/assertFalse/getLevel`; `@GameTest(timeoutTicks=...)`; log strings `All {} required tests passed :)` / `{} required tests failed :(` | jar | OK |
| `Container.countItem(Item)` (default, used via `Inventory`) | jar | OK |
| ElevenLabs `POST /v1/sound-generation` with `text`, `duration_seconds`, `prompt_influence` | copied from the working Hogwarts `generate_dementor_sounds.py`; not re-checked against current ElevenLabs docs | UNVERIFIED (call site: `generate_water_sounds.py` `generate()`; a changed API fails the one run loudly with an HTTP error before any file is written, and the skip guard makes the retry free for finished cues) |
| In-hand look of the wolf-shield element model and the forehead-mark layer | no GUI | UNVERIFIED by eye (geometry derived from the vanilla shield's verified boxes and display values; data paths GameTested) |
