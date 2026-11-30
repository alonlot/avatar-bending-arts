### Task 8: `WaterProfiles` — the profile in persisted player NBT, surviving death

**How death is handled (verified, not assumed).** `javap -c` on `ServerPlayer.restoreFrom(ServerPlayer, boolean)`
in the mapped Forge 47.4.23 jar shows Forge's patch, at offsets 296-328, copying the old player's
`getPersistentData().get("PlayerPersisted")` into the new player's persistent data
**unconditionally** (for death and for End-portal return alike), and only then, at offset 340,
calling `ForgeEventFactory.onPlayerClone`. `Player.PERSISTED_NBT_TAG` is the constant
`"PlayerPersisted"`, and `Entity.saveWithoutId` writes `persistentData` under `"ForgeData"`.
So a profile stored under `PlayerPersisted` survives death and save/load with **no `PlayerEvent.Clone`
handler** — adding one would copy the same tag twice. The GameTest below proves it through the real
`restoreFrom`, and its break step proves that data stored *outside* `PlayerPersisted` is lost.

**Files:**
- Create: `src/main/java/com/avatarbending/core/water/WaterProfiles.java`
- Create: `src/main/java/com/avatarbending/gametest/water/WaterTestPlayers.java`
- Test: `src/main/java/com/avatarbending/gametest/water/WaterProfilesGameTests.java`

**Interfaces:**
- Consumes: `WaterProfile.write/read` and its key constants; `BenderData.of(Player)`, `BenderState.forceElement/setTier` (Plan 1A).
- Produces:
  - `WaterProfiles.KEY = "avatarbending_water"`; `static WaterProfile get(ServerPlayer)` (a fresh copy — callers mutate it and then `save`); `static void save(ServerPlayer, WaterProfile)`; `static CompoundTag toTag(WaterProfile)`; `static WaterProfile fromTag(CompoundTag)`.
  - Test helper `gametest/water/WaterTestPlayers` (not a GameTest holder): `WIDTH = 16`, `DEPTH = 12`; `static void buildFloor(GameTestHelper, Block)`; `static ServerPlayer detached(GameTestHelper)`; `static ServerPlayer networked(GameTestHelper)`; `static ServerPlayer at(ServerPlayer, GameTestHelper, int relX, int relY, int relZ)` (moves the player to the block centre, returns it); `static BenderState makeBender(ServerPlayer, Element, MasteryTier)`.

- [ ] **Step 1: Create the shared GameTest helper**

`src/main/java/com/avatarbending/gametest/water/WaterTestPlayers.java`:

```java
package com.avatarbending.gametest.water;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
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
 * Shared setup for the Plan A water GameTests. Players are built exactly as FireFistsGameTests
 * (detached: never through PlayerList#placeNewPlayer, whose join sync NPEs headless) and
 * ScrollAndEquipGameTests (networked: a channel-less Connection so messages, sounds and
 * BenderCapability.sync are queued and dropped instead of NPEing). Neither is added to the level,
 * so neither appears in ServerLevel#players().
 */
public final class WaterTestPlayers {
    public static final int WIDTH = 16;
    public static final int DEPTH = 12;

    private WaterTestPlayers() {}

    public static void buildFloor(GameTestHelper helper, Block material) {
        for (int x = 0; x < WIDTH; x++) {
            for (int z = 0; z < DEPTH; z++) {
                helper.setBlock(x, 0, z, material);
            }
        }
    }

    public static ServerPlayer detached(GameTestHelper helper) {
        var level = helper.getLevel();
        return new ServerPlayer(level.getServer(), level,
                new GameProfile(UUID.randomUUID(), "avatarbending-water-test"));
    }

    public static ServerPlayer networked(GameTestHelper helper) {
        ServerPlayer player = detached(helper);
        // The constructor wires itself: player.connection = this; connection.setListener(this).
        new ServerGamePacketListenerImpl(helper.getLevel().getServer(),
                new Connection(PacketFlow.SERVERBOUND), player);
        return player;
    }

    /** Stands the player at the centre of the given relative block, looking south. */
    public static ServerPlayer at(ServerPlayer player, GameTestHelper helper, int relX, int relY, int relZ) {
        BlockPos abs = helper.absolutePos(new BlockPos(relX, relY, relZ));
        player.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, 0f, 0f);
        return player;
    }

    public static BenderState makeBender(ServerPlayer player, Element element, MasteryTier tier) {
        BenderState state = BenderData.of(player).resolve()
                .orElseThrow(() -> new IllegalStateException("BenderData not attached"))
                .state();
        state.forceElement(element);
        state.setTier(tier);
        return state;
    }
}
```

- [ ] **Step 2: Write the failing GameTests**

`src/main/java/com/avatarbending/gametest/water/WaterProfilesGameTests.java`:

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.water.WaterProfile;
import com.avatarbending.core.water.WaterProfiles;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** Plan A Task 8: WaterProfile survives death (the real ServerPlayer.restoreFrom) and saving. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterProfilesGameTests {

    private WaterProfilesGameTests() {}

    private static WaterProfile sample() {
        WaterProfile p = new WaterProfile();
        p.setBloodbender(true);
        p.setEclipseStrippedUntilDay(64L);
        p.setOasisBlessingUntil(5000L);
        p.setIceDodgingMark("wise");
        p.setBetrothedTo(UUID.randomUUID());
        p.setWaterSkinGranted(true);
        return p;
    }

    @GameTest(template = "empty")
    public static void waterProfileSurvivesDeathClone(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        ServerPlayer beforeDeath = WaterTestPlayers.networked(helper);
        WaterProfile profile = sample();
        WaterProfiles.save(beforeDeath, profile);

        ServerPlayer respawned = WaterTestPlayers.networked(helper);
        helper.assertTrue(WaterProfiles.get(respawned).equals(new WaterProfile()),
                "setup: a fresh player must start with a default profile");

        respawned.restoreFrom(beforeDeath, false); // false = the death path of PlayerList.respawn

        WaterProfile after = WaterProfiles.get(respawned);
        helper.assertTrue(after.equals(profile),
                "the water profile must survive a death clone, expected " + profile + " got " + after);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void waterProfileIsWrittenIntoSavedPlayerData(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        ServerPlayer player = WaterTestPlayers.networked(helper);
        WaterProfile profile = sample();
        WaterProfiles.save(player, profile);

        CompoundTag saved = player.saveWithoutId(new CompoundTag());
        CompoundTag stored = saved.getCompound("ForgeData")
                .getCompound(Player.PERSISTED_NBT_TAG)
                .getCompound(WaterProfiles.KEY);

        helper.assertTrue(WaterProfiles.fromTag(stored).equals(profile),
                "the saved player NBT must carry the water profile under "
                        + "ForgeData/PlayerPersisted/" + WaterProfiles.KEY);
        helper.succeed();
    }
}
```

- [ ] **Step 3: Build to confirm it fails to compile**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew compileJava --console=plain`
Expected: FAIL — `cannot find symbol: class WaterProfiles`.

- [ ] **Step 4: Implement `WaterProfiles`**

`src/main/java/com/avatarbending/core/water/WaterProfiles.java`:

```java
package com.avatarbending.core.water;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;

/**
 * Stores a player's {@link WaterProfile} at
 * {@code getPersistentData()/PlayerPersisted/avatarbending_water} (ruling P-11). Forge's patched
 * {@code ServerPlayer.restoreFrom} copies the whole {@code PlayerPersisted} compound to the new
 * player before firing {@code PlayerEvent.Clone}, on death and on End return alike, so no clone
 * handler is needed; {@code Entity.saveWithoutId} writes it under {@code ForgeData}. The format is
 * owned by WaterProfile.write/read; this class only converts to and from CompoundTag.
 */
public final class WaterProfiles {
    public static final String KEY = "avatarbending_water";

    private WaterProfiles() {}

    /** A fresh copy; mutate it and call {@link #save} to persist. */
    public static WaterProfile get(ServerPlayer player) {
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        return fromTag(persisted.getCompound(KEY));
    }

    public static void save(ServerPlayer player, WaterProfile profile) {
        CompoundTag root = player.getPersistentData();
        // getCompound returns the live child when present, or a new detached tag when absent,
        // so always put it back.
        CompoundTag persisted = root.getCompound(Player.PERSISTED_NBT_TAG);
        persisted.put(KEY, toTag(profile));
        root.put(Player.PERSISTED_NBT_TAG, persisted);
    }

    public static CompoundTag toTag(WaterProfile profile) {
        Map<String, Object> flat = profile.write();
        CompoundTag tag = new CompoundTag();
        tag.putBoolean(WaterProfile.BLOODBENDER, (Boolean) flat.get(WaterProfile.BLOODBENDER));
        tag.putLong(WaterProfile.ECLIPSE_STRIPPED_UNTIL_DAY,
                ((Number) flat.get(WaterProfile.ECLIPSE_STRIPPED_UNTIL_DAY)).longValue());
        tag.putLong(WaterProfile.OASIS_BLESSING_UNTIL,
                ((Number) flat.get(WaterProfile.OASIS_BLESSING_UNTIL)).longValue());
        tag.putLong(WaterProfile.PUSH_PULL_WINDOW_UNTIL,
                ((Number) flat.get(WaterProfile.PUSH_PULL_WINDOW_UNTIL)).longValue());
        tag.putString(WaterProfile.ICE_DODGING_MARK, (String) flat.get(WaterProfile.ICE_DODGING_MARK));
        if (flat.get(WaterProfile.BETROTHED_TO) instanceof String partner) {
            tag.putString(WaterProfile.BETROTHED_TO, partner);
        }
        tag.putBoolean(WaterProfile.WATER_SKIN_GRANTED, (Boolean) flat.get(WaterProfile.WATER_SKIN_GRANTED));
        return tag;
    }

    /** Only keys the tag actually has reach the map, so missing fields take WaterProfile's defaults. */
    public static WaterProfile fromTag(CompoundTag tag) {
        Map<String, Object> flat = new HashMap<>();
        if (tag.contains(WaterProfile.BLOODBENDER)) {
            flat.put(WaterProfile.BLOODBENDER, tag.getBoolean(WaterProfile.BLOODBENDER));
        }
        for (String key : new String[] {WaterProfile.ECLIPSE_STRIPPED_UNTIL_DAY,
                WaterProfile.OASIS_BLESSING_UNTIL, WaterProfile.PUSH_PULL_WINDOW_UNTIL}) {
            if (tag.contains(key)) flat.put(key, tag.getLong(key));
        }
        if (tag.contains(WaterProfile.ICE_DODGING_MARK)) {
            flat.put(WaterProfile.ICE_DODGING_MARK, tag.getString(WaterProfile.ICE_DODGING_MARK));
        }
        if (tag.contains(WaterProfile.BETROTHED_TO)) {
            flat.put(WaterProfile.BETROTHED_TO, tag.getString(WaterProfile.BETROTHED_TO));
        }
        if (tag.contains(WaterProfile.WATER_SKIN_GRANTED)) {
            flat.put(WaterProfile.WATER_SKIN_GRANTED, tag.getBoolean(WaterProfile.WATER_SKIN_GRANTED));
        }
        return WaterProfile.read(flat);
    }
}
```

- [ ] **Step 5: Build and run the GameTests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew build --console=plain`
Expected: `BUILD SUCCESSFUL`.

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew runGameTestServer --console=plain`
Expected: `All 18 required tests passed :)` (15 baseline + 3 water).

- [ ] **Step 6: Prove the death test can fail — and why the location matters**

In `WaterProfiles.save` temporarily replace the three body lines with
`player.getPersistentData().put(KEY, toTag(profile));` and in `get` replace the first line's
`player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG)` with `player.getPersistentData()`
(i.e. store at the root of Forge data instead of under `PlayerPersisted`). Re-run
`runGameTestServer`. Expected: RED — `waterprofilesurvivesdeathclone` fails ("the water profile must
survive a death clone"), because `restoreFrom` copies only `PlayerPersisted`. Restore both methods
and re-run to green.

- [ ] **Step 7: Commit**

```bash
git add src/main/java/com/avatarbending/core/water/WaterProfiles.java src/main/java/com/avatarbending/gametest/water/WaterTestPlayers.java src/main/java/com/avatarbending/gametest/water/WaterProfilesGameTests.java
git commit -m "feat(water): persist WaterProfile under PlayerPersisted so it survives death

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 9: `WaterSourceScanner` — bounded, cached source scan

Water spec 2.1 "Water source proximity": "a scaling radius check on water, ice, snow, cauldrons,
rain and the water skin"; condensation is always available except where water cannot exist.

**Files:**
- Create: `src/main/java/com/avatarbending/core/water/WaterSourceScanner.java`
- Test: `src/main/java/com/avatarbending/gametest/water/WaterSourceGameTests.java`

**Interfaces:**
- Consumes: `WaterSourceRules.SourceKind/SourceReport/isBulkBlockKind`; `WaterTestPlayers`.
- Produces:
  - `WaterSourceScanner.DEFAULT_RADIUS = 5`, `MAX_RADIUS = 8`, `RESCAN_INTERVAL_TICKS = 10`, `WATER_SKIN_ID = "avatarbending:water_skin"`.
  - `static WaterSourceRules.SourceReport scan(ServerPlayer player, int radius)` — radius clamped to `0..MAX_RADIUS`; cube of `(2r+1)^3` positions (1331 at the default).
  - `static WaterSourceRules.SourceReport cached(ServerPlayer player)` — rescans at `DEFAULT_RADIUS` at most once every 10 game ticks per player.
  - `static void forget(UUID player)` (logout), `static void forgetAll()` (server stop).
  - `static Biome.Precipitation precipitationAt(ServerLevel level, BlockPos pos)` — `NONE` unless it is raining, the position sees the sky, and the biome precipitates there (reused by `WaterChiSampler`).
  - `static WaterSourceRules.SourceKind classify(BlockState, FluidState)` (null when not a source).

**Classification (one kind per block, first match wins):** water fluid (includes waterlogged
blocks and kelp) → `WATER_SOURCE` if `isSource()` else `FLOWING_WATER`; `BlockTags.ICE` (ice,
packed, blue, frosted — verified in the 1.20.1 data tag) → `ICE`; `Blocks.SNOW`, `SNOW_BLOCK`,
`POWDER_SNOW` → `SNOW`; `Blocks.WATER_CAULDRON` → `CAULDRON`; `BlockTags.LEAVES`, `BlockTags.CROPS`,
`Blocks.VINE` → `PLANT`. Weather: rain **or snowfall** at the head → `RAIN` ("draw from the weather").
Inventory: any stack whose registry id is `avatarbending:water_skin` → `WATER_SKIN` (string lookup, so
this compiles before Plan B; Ruling A-4: presence counts, charge level is Plan B/D's concern).
`CONDENSATION` everywhere except `ultraWarm` dimensions (the Nether, where vanilla evaporates water).

- [ ] **Step 1: Write the failing GameTests**

`src/main/java/com/avatarbending/gametest/water/WaterSourceGameTests.java`:

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.water.WaterSourceRules;
import com.avatarbending.core.water.WaterSourceRules.SourceKind;
import com.avatarbending.core.water.WaterSourceScanner;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.EnumSet;

/**
 * Plan A Tasks 9-10: the source scanner and the chi sampler against a real level. The dry spot
 * (12, 1, 6) is more than DEFAULT_RADIUS (5) blocks from any water placed at x <= 6 in this
 * structure, and GameTestBatchRunner spaces neighbouring structures at least 5 (x) / 6 (z) blocks
 * apart, so no other test's water can reach it. GameTestServer starts with clear weather.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterSourceGameTests {

    private WaterSourceGameTests() {}

    @GameTest(template = "empty")
    public static void standingInWaterReportsWaterSource(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        helper.setBlock(3, 1, 3, Blocks.WATER);
        ServerPlayer player = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 3, 1, 3);

        WaterSourceRules.SourceReport report = WaterSourceScanner.scan(player, WaterSourceScanner.DEFAULT_RADIUS);

        helper.assertTrue(report.has(SourceKind.WATER_SOURCE),
                "a player standing in a water source must get WATER_SOURCE, got " + report.kinds());
        helper.assertTrue(report.nearestDistance() < 1.0,
                "the water block the player stands in is < 1 block away, got " + report.nearestDistance());
        helper.assertTrue(WaterSourceRules.canDraw("avatarbending:water_bullet", report),
                "any ability can draw while standing in water");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void waterCauldronCountsAsASource(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        helper.setBlock(6, 1, 3, Blocks.WATER_CAULDRON);
        ServerPlayer player = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 3, 1, 3);

        WaterSourceRules.SourceReport report = WaterSourceScanner.scan(player, WaterSourceScanner.DEFAULT_RADIUS);

        helper.assertTrue(report.has(SourceKind.CAULDRON),
                "a water cauldron 3 blocks away must be reported, got " + report.kinds());
        helper.assertTrue(report.nearestDistance() > 2.5 && report.nearestDistance() < 3.5,
                "the cauldron is ~3 blocks away, got " + report.nearestDistance());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void dryGroundLeavesOnlyCondensation(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        ServerPlayer player = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 12, 1, 6);

        WaterSourceRules.SourceReport report = WaterSourceScanner.scan(player, WaterSourceScanner.DEFAULT_RADIUS);

        helper.assertTrue(report.kinds().equals(EnumSet.of(SourceKind.CONDENSATION)),
                "dry overworld ground must report only CONDENSATION, got " + report.kinds());
        helper.assertTrue(WaterSourceRules.canDraw("ice_claws", report),
                "Ice Claws works off condensation alone");
        helper.assertFalse(WaterSourceRules.canDraw("water_whip", report),
                "Water Whip must not work with no source in range");
        helper.succeed();
    }
}
```

- [ ] **Step 2: Build to confirm it fails to compile**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew compileJava --console=plain`
Expected: FAIL — `cannot find symbol: class WaterSourceScanner`.

- [ ] **Step 3: Implement `WaterSourceScanner`**

`src/main/java/com/avatarbending/core/water/WaterSourceScanner.java`:

```java
package com.avatarbending.core.water;

import com.avatarbending.core.water.WaterSourceRules.SourceKind;
import com.avatarbending.core.water.WaterSourceRules.SourceReport;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.EnumSet;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Reads the world around a player into a {@link SourceReport} — water spec 2.1 "Water source
 * proximity". Bounded (radius clamped to {@link #MAX_RADIUS}) and cheap: {@link #cached} rescans at
 * most once every {@link #RESCAN_INTERVAL_TICKS} game ticks per player (the 16 GB constraint, as
 * FireChiSampler's throttle). Read-only: never edits a block.
 */
public final class WaterSourceScanner {
    public static final int DEFAULT_RADIUS = 5;
    public static final int MAX_RADIUS = 8;
    public static final int RESCAN_INTERVAL_TICKS = 10;
    public static final String WATER_SKIN_ID = "avatarbending:water_skin";

    private static final ResourceLocation WATER_SKIN = new ResourceLocation(WATER_SKIN_ID);
    private static final Map<UUID, Cached> CACHE = new ConcurrentHashMap<>();

    private record Cached(long gameTime, SourceReport report) {}

    private WaterSourceScanner() {}

    public static SourceReport scan(ServerPlayer player, int radius) {
        int r = Math.max(0, Math.min(MAX_RADIUS, radius));
        ServerLevel level = player.serverLevel();
        BlockPos center = player.blockPosition();
        double px = player.getX();
        double py = player.getY();
        double pz = player.getZ();

        EnumSet<SourceKind> kinds = EnumSet.noneOf(SourceKind.class);
        double nearestSq = Double.POSITIVE_INFINITY;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-r, -r, -r), center.offset(r, r, r))) {
            SourceKind kind = classify(level.getBlockState(pos), level.getFluidState(pos));
            if (kind == null) continue;
            kinds.add(kind);
            if (WaterSourceRules.isBulkBlockKind(kind)) {
                double dx = pos.getX() + 0.5 - px;
                double dy = pos.getY() + 0.5 - py;
                double dz = pos.getZ() + 0.5 - pz;
                nearestSq = Math.min(nearestSq, dx * dx + dy * dy + dz * dz);
            }
        }
        if (precipitationAt(level, center.above()) != Biome.Precipitation.NONE) kinds.add(SourceKind.RAIN);
        if (hasWaterSkin(player)) kinds.add(SourceKind.WATER_SKIN);
        if (!level.dimensionType().ultraWarm()) kinds.add(SourceKind.CONDENSATION);
        return new SourceReport(kinds, Math.sqrt(nearestSq));
    }

    public static SourceReport cached(ServerPlayer player) {
        long now = player.serverLevel().getGameTime();
        Cached c = CACHE.get(player.getUUID());
        if (c != null && now >= c.gameTime() && now - c.gameTime() < RESCAN_INTERVAL_TICKS) {
            return c.report();
        }
        SourceReport fresh = scan(player, DEFAULT_RADIUS);
        CACHE.put(player.getUUID(), new Cached(now, fresh));
        return fresh;
    }

    public static void forget(UUID player) {
        if (player != null) CACHE.remove(player);
    }

    public static void forgetAll() {
        CACHE.clear();
    }

    /** NONE unless it is raining, the position sees the sky, and the biome precipitates there. */
    public static Biome.Precipitation precipitationAt(ServerLevel level, BlockPos pos) {
        if (!level.isRaining() || !level.canSeeSky(pos)) return Biome.Precipitation.NONE;
        return level.getBiome(pos).value().getPrecipitationAt(pos);
    }

    /** @return the source kind this block provides, or null. One kind per block, first match wins. */
    public static SourceKind classify(BlockState state, FluidState fluid) {
        if (fluid.is(FluidTags.WATER)) {
            return fluid.isSource() ? SourceKind.WATER_SOURCE : SourceKind.FLOWING_WATER;
        }
        if (state.is(BlockTags.ICE)) return SourceKind.ICE;
        if (state.is(Blocks.SNOW) || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.POWDER_SNOW)) {
            return SourceKind.SNOW;
        }
        if (state.is(Blocks.WATER_CAULDRON)) return SourceKind.CAULDRON;
        if (state.is(BlockTags.LEAVES) || state.is(BlockTags.CROPS) || state.is(Blocks.VINE)) {
            return SourceKind.PLANT;
        }
        return null;
    }

    private static boolean hasWaterSkin(ServerPlayer player) {
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty() && WATER_SKIN.equals(ForgeRegistries.ITEMS.getKey(stack.getItem()))) {
                return true;
            }
        }
        return false;
    }
}
```

- [ ] **Step 4: Build and run the GameTests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew build --console=plain`
Expected: `BUILD SUCCESSFUL`.

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew runGameTestServer --console=plain`
Expected: `All 21 required tests passed :)` (15 baseline + 6 water).

- [ ] **Step 5: Prove the scanner tests can fail**

In `classify`, temporarily delete the whole `if (fluid.is(FluidTags.WATER)) { ... }` block. Re-run
`runGameTestServer`. Expected: RED — `standinginwaterreportswatersource` fails ("must get
WATER_SOURCE"). Restore. Then temporarily change `if (!level.dimensionType().ultraWarm())` to
`if (level.dimensionType().ultraWarm())`. Re-run. Expected: RED — `drygroundleavesonlycondensation`.
Restore; green.

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/avatarbending/core/water/WaterSourceScanner.java src/main/java/com/avatarbending/gametest/water/WaterSourceGameTests.java
git commit -m "feat(water): add bounded, cached WaterSourceScanner with GameTests

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 10: `WaterChiSampler` — world → `WaterChiConditions` → `ChiPool.tick`

The water twin of 1D Task 4's `FireChiSampler`: same public shape (`tick(ServerPlayer, ChiPool, int)`,
`multiplierFor(ServerPlayer)`, base regen `0.2f` per tick), same "the only place water's chi conditions
touch Minecraft types" role.

**Not wired here — Plan D does it.** Plan A does **not** modify `core/BenderCapability.java`. Plan 1D
Task 4 Step 8 rewrites the single chi line in `BenderCapability.tickPlayer` into an element-aware,
10-tick-throttled branch; Plan D (after merging 1D) adds the water branch there:
`else if (state.getElement() == Element.WATER) { if (player.tickCount % 10 == 0) WaterChiSampler.tick(player, state.chi(), 10); }`.
Until then water benders keep 1A's flat `0.25f` regen. The throttle matters because `inputsFor` asks
`WaterSourceScanner.cached`, which itself rescans at most every 10 ticks.

**Files:**
- Create: `src/main/java/com/avatarbending/core/water/WaterChiSampler.java`
- Modify: `src/main/java/com/avatarbending/gametest/water/WaterSourceGameTests.java` (add two GameTests)

**Interfaces:**
- Consumes: `WaterChiConditions.Inputs/multiplier/costMultiplier/constructScale/negated`; `LunarCalendar.isNight/dayIndex`; `LunarEclipseSchedule.isEclipse(long, int)`; `WaterSourceScanner.cached/precipitationAt`; `WaterProfiles.get`; `WaterProfile.hasOasisBlessing/isStripped`; `WaterConfig.eclipsePeriod()`; `ChiPool.tick(float, float)`.
- Produces:
  - `WaterChiSampler.BASE_REGEN_PER_TICK = 0.2f`, `NO_SKY_DAY_TIME = 6000L`.
  - `static WaterChiConditions.Inputs inputsFor(ServerPlayer)`; `static float multiplierFor(ServerPlayer)`; `static float costMultiplierFor(ServerPlayer)`; `static float constructScaleFor(ServerPlayer)`; `static boolean negatedNow(ServerPlayer)` (eclipse or stripped — Plan D's cast gate and construct collapse use it); `static void tick(ServerPlayer, ChiPool, int ticksElapsed)`.
  - `static long lunarDayTime(ServerLevel)` — `NO_SKY_DAY_TIME` (noon: no night, no moon) in fixed-time dimensions (Nether, End), else `getDayTime()`. Ruling A-5.
  - `static boolean inOrAdjacentWater(ServerPlayer)` — `isInWater()`, or water fluid at the feet, below the feet, or at any of the four horizontal neighbours of the feet.
  - `static void setNorthernWarriorSetCheck(Predicate<ServerPlayer>)` — seam for Plan B's Northern Water Warrior armour set (default: always false; null resets it). The input is `isNight(dayTime) && check.test(player)`.

- [ ] **Step 1: Add the failing GameTests**

In `src/main/java/com/avatarbending/gametest/water/WaterSourceGameTests.java` add these imports:

```java
import com.avatarbending.core.ChiPool;
import com.avatarbending.core.water.WaterChiConditions;
import com.avatarbending.core.water.WaterChiSampler;
```

and these two methods inside the class, after `dryGroundLeavesOnlyCondensation`:

```java
    @GameTest(template = "empty")
    public static void samplerSeesWaterContactAndSources(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        helper.setBlock(3, 1, 3, Blocks.WATER);
        ServerPlayer wet = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 3, 1, 3);
        ServerPlayer dry = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 12, 1, 6);

        WaterChiConditions.Inputs wetIn = WaterChiSampler.inputsFor(wet);
        WaterChiConditions.Inputs dryIn = WaterChiSampler.inputsFor(dry);

        helper.assertTrue(wetIn.inOrAdjacentWater(), "standing in water must set inOrAdjacentWater");
        helper.assertTrue(wetIn.anySourceInRange(), "standing in water must set anySourceInRange");
        helper.assertFalse(dryIn.inOrAdjacentWater(), "dry ground must not set inOrAdjacentWater");
        helper.assertFalse(dryIn.anySourceInRange(),
                "dry ground with only condensation must not count as a source in range");
        float wetM = WaterChiSampler.multiplierFor(wet);
        float dryM = WaterChiSampler.multiplierFor(dry);
        helper.assertTrue(wetM > dryM,
                "a water bender standing in water must regenerate faster than one on dry stone "
                        + "(wet=" + wetM + ", dry=" + dryM + ")");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void samplerTickRegeneratesChi(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        helper.setBlock(3, 1, 3, Blocks.WATER);
        ServerPlayer wet = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 3, 1, 3);
        ChiPool chi = new ChiPool(100f);
        chi.setAbsolute(10f);

        WaterChiSampler.tick(wet, chi, 10);

        helper.assertTrue(chi.get() > 10f,
                "ten ticks of water chi sampling must regenerate chi, got " + chi.get());
        helper.succeed();
    }
```

- [ ] **Step 2: Build to confirm it fails to compile**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew compileJava --console=plain`
Expected: FAIL — `cannot find symbol: class WaterChiSampler`.

- [ ] **Step 3: Implement `WaterChiSampler`**

`src/main/java/com/avatarbending/core/water/WaterChiSampler.java`:

```java
package com.avatarbending.core.water;

import com.avatarbending.config.WaterConfig;
import com.avatarbending.core.ChiPool;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraftforge.common.Tags;

import java.util.function.Predicate;

/**
 * Gathers the world state WaterChiConditions needs and feeds the result into a player's
 * ChiPool.tick() — the water twin of FireChiSampler, and the only place water's chi conditions
 * touch Minecraft types. NOT wired into BenderCapability by Plan A: Plan D adds the WATER branch
 * to the element-aware tick line Plan 1D writes (every 10 ticks, ticksElapsed = 10).
 */
public final class WaterChiSampler {
    public static final float BASE_REGEN_PER_TICK = 0.2f;
    /** Fixed-time dimensions (Nether, End) have no moon or night: treat them as noon. */
    public static final long NO_SKY_DAY_TIME = 6000L;

    private static volatile Predicate<ServerPlayer> northernWarriorSet = player -> false;

    private WaterChiSampler() {}

    /** Plan B installs the Northern Water Warrior full-set check here (water spec 4). */
    public static void setNorthernWarriorSetCheck(Predicate<ServerPlayer> check) {
        northernWarriorSet = check == null ? player -> false : check;
    }

    public static void tick(ServerPlayer player, ChiPool chi, int ticksElapsed) {
        chi.tick(BASE_REGEN_PER_TICK * ticksElapsed, multiplierFor(player));
    }

    public static float multiplierFor(ServerPlayer player) {
        return WaterChiConditions.multiplier(inputsFor(player), WaterConfig.eclipsePeriod());
    }

    public static float costMultiplierFor(ServerPlayer player) {
        return WaterChiConditions.costMultiplier(inputsFor(player));
    }

    public static float constructScaleFor(ServerPlayer player) {
        return WaterChiConditions.constructScale(inputsFor(player), WaterConfig.eclipsePeriod());
    }

    /** True during a lunar eclipse or while the bender is stripped (koi harm). No block scan. */
    public static boolean negatedNow(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        return WaterProfiles.get(player).isStripped(LunarCalendar.dayIndex(level.getDayTime()))
                || LunarEclipseSchedule.isEclipse(lunarDayTime(level), WaterConfig.eclipsePeriod());
    }

    public static WaterChiConditions.Inputs inputsFor(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos pos = player.blockPosition();
        long dayTime = lunarDayTime(level);
        Holder<Biome> biome = level.getBiome(pos);
        Biome.Precipitation weather = WaterSourceScanner.precipitationAt(level, pos.above());
        WaterSourceRules.SourceReport sources = WaterSourceScanner.cached(player);
        WaterProfile profile = WaterProfiles.get(player);

        return new WaterChiConditions.Inputs(
                dayTime,
                weather == Biome.Precipitation.RAIN,
                weather == Biome.Precipitation.SNOW,
                biome.is(Tags.Biomes.IS_COLD),
                biome.is(Tags.Biomes.IS_HOT) || biome.is(Tags.Biomes.IS_DRY),
                level.dimension() == Level.NETHER,
                inOrAdjacentWater(player),
                sources.hasBulk(),
                profile.hasOasisBlessing(level.getGameTime()),
                LunarCalendar.isNight(dayTime) && northernWarriorSet.test(player),
                profile.isStripped(LunarCalendar.dayIndex(level.getDayTime())));
    }

    public static long lunarDayTime(ServerLevel level) {
        return level.dimensionType().hasFixedTime() ? NO_SKY_DAY_TIME : level.getDayTime();
    }

    /** "Standing in or adjacent to water": in it, or water at/below the feet or beside them. */
    public static boolean inOrAdjacentWater(ServerPlayer player) {
        if (player.isInWater()) return true;
        ServerLevel level = player.serverLevel();
        BlockPos feet = player.blockPosition();
        for (BlockPos p : new BlockPos[] {feet, feet.below(), feet.north(), feet.south(),
                feet.east(), feet.west()}) {
            if (level.getFluidState(p).is(FluidTags.WATER)) return true;
        }
        return false;
    }
}
```

- [ ] **Step 4: Build and run the GameTests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew build --console=plain`
Expected: `BUILD SUCCESSFUL` (the unit suite is unchanged and green; `WaterPurityTest` still passes because `WaterChiSampler` is not on its pure list).

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew runGameTestServer --console=plain`
Expected: `All 23 required tests passed :)` (15 baseline + 8 water).

- [ ] **Step 5: Prove the sampler test can fail**

In `inputsFor` temporarily replace `sources.hasBulk(),` with `true,`. Re-run `runGameTestServer`.
Expected: RED — `samplerseeswatercontactandsources` fails ("dry ground with only condensation must
not count as a source in range"). Restore; green.

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/avatarbending/core/water/WaterChiSampler.java src/main/java/com/avatarbending/gametest/water/WaterSourceGameTests.java
git commit -m "feat(water): add WaterChiSampler (wired into BenderCapability by Plan D)

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

