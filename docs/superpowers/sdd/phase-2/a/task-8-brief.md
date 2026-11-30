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

