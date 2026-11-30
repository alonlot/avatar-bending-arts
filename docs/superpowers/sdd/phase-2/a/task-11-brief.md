### Task 11: `LunarEvents` — the full-moon rise and the eclipse, announced

Water spec 7: "**Full moon** — an ambient cue when the moon rises full, so the player learns the buff
without reading the HUD." Spec 2.1 "Lunar eclipse": waterbending is lost for the duration (D8). The
cue `avatarbending:water.full_moon` is Plan B's Tier-3 sound (ruling P-9); `LunarEvents` looks it up by
id so it compiles now and falls back to vanilla `block.amethyst_block.chime` until Plan B registers it.

**Files:**
- Create: `src/main/java/com/avatarbending/core/water/LunarEvents.java`
- Modify: `src/main/resources/assets/avatarbending/lang/en_us.json` (append three keys)
- Test: `src/main/java/com/avatarbending/gametest/water/LunarEventsGameTests.java`

**Interfaces:**
- Consumes: `LunarWatch.Phase.at/between/Event`; `WaterChiSampler.lunarDayTime`; `WaterConfig.eclipsePeriod()`; `BenderData.of`; `Element.WATER`.
- Produces:
  - `LunarEvents.FULL_MOON_SOUND_ID` (`ResourceLocation` `avatarbending:water.full_moon`).
  - `static SoundEvent fullMoonSound()` — the registered event, else `SoundEvents.AMETHYST_BLOCK_CHIME`.
  - `static int announce(List<ServerPlayer> players, LunarWatch.Event event)` — notifies only water benders; returns how many were notified.
  - `static boolean isWaterBender(ServerPlayer)`.
  - Forge-bus handlers: `onLevelTick(TickEvent.LevelTickEvent)` (server END phase, once every 20 game ticks, skips fixed-time dimensions, one `LunarWatch.Phase` remembered per dimension key; the first observation after start fires nothing) and `onServerStopped(ServerStoppedEvent)` (clears the memory).
  - Lang keys `message.avatarbending.water.full_moon`, `message.avatarbending.water.eclipse_start`, `message.avatarbending.water.eclipse_end`.
- Constructs collapsing at eclipse start is **Plan D** (constructs poll `WaterChiSampler.negatedNow`).

- [ ] **Step 1: Write the failing GameTests**

`src/main/java/com/avatarbending/gametest/water/LunarEventsGameTests.java`:

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.LunarEvents;
import com.avatarbending.core.water.LunarWatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

/** Plan A Task 11: lunar announcements reach water benders only; the full-moon cue resolves. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class LunarEventsGameTests {

    private LunarEventsGameTests() {}

    @GameTest(template = "empty")
    public static void lunarAnnouncementsReachOnlyWaterBenders(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        ServerPlayer waterBender = WaterTestPlayers.networked(helper);
        WaterTestPlayers.makeBender(waterBender, Element.WATER, MasteryTier.NOVICE);
        ServerPlayer fireBender = WaterTestPlayers.networked(helper);
        WaterTestPlayers.makeBender(fireBender, Element.FIRE, MasteryTier.NOVICE);
        ServerPlayer nonBender = WaterTestPlayers.networked(helper);
        List<ServerPlayer> everyone = List.of(waterBender, fireBender, nonBender);

        for (LunarWatch.Event event : LunarWatch.Event.values()) {
            int notified = LunarEvents.announce(everyone, event);
            helper.assertTrue(notified == 1,
                    event + " must reach exactly the one water bender, reached " + notified);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fullMoonSoundResolvesToARegisteredEvent(GameTestHelper helper) {
        SoundEvent sound = LunarEvents.fullMoonSound();
        helper.assertTrue(sound != null, "fullMoonSound() must never be null");
        helper.assertTrue(ForgeRegistries.SOUND_EVENTS.getKey(sound) != null,
                "fullMoonSound() must be a registered sound event (Plan B's water.full_moon, "
                        + "or the vanilla amethyst chime before Plan B lands)");
        helper.succeed();
    }
}
```

- [ ] **Step 2: Build to confirm it fails to compile**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew compileJava --console=plain`
Expected: FAIL — `cannot find symbol: class LunarEvents`.

- [ ] **Step 3: Implement `LunarEvents`**

`src/main/java/com/avatarbending/core/water/LunarEvents.java`:

```java
package com.avatarbending.core.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.config.WaterConfig;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Announces the lunar events of water spec 2.1 / 7 to water benders: the full moon rising (Tui,
 * the moon spirit, at her zenith — the ambient full-moon cue) and a lunar eclipse starting and
 * ending (D8). Once per transition per level: the tick handler samples every 20 game ticks and
 * LunarWatch reports only changes. Fixed-time dimensions (Nether, End) have no moon and are skipped.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class LunarEvents {
    public static final ResourceLocation FULL_MOON_SOUND_ID =
            new ResourceLocation(AvatarBending.MODID, "water.full_moon");

    private static final Map<ResourceKey<Level>, LunarWatch.Phase> LAST = new ConcurrentHashMap<>();

    private LunarEvents() {}

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side != LogicalSide.SERVER) return;
        if (!(event.level instanceof ServerLevel level)) return;
        if (level.dimensionType().hasFixedTime()) return;
        if (level.getGameTime() % 20L != 0L) return;

        LunarWatch.Phase now = LunarWatch.Phase.at(
                WaterChiSampler.lunarDayTime(level), WaterConfig.eclipsePeriod());
        LunarWatch.Phase before = LAST.put(level.dimension(), now);
        for (LunarWatch.Event e : LunarWatch.between(before, now)) {
            announce(level.players(), e);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        LAST.clear();
    }

    /** @return how many players were notified (water benders only). */
    public static int announce(List<ServerPlayer> players, LunarWatch.Event event) {
        int notified = 0;
        for (ServerPlayer player : players) {
            if (!isWaterBender(player)) continue;
            switch (event) {
                case FULL_MOON_RISE -> {
                    player.playNotifySound(fullMoonSound(), SoundSource.AMBIENT, 1.0f, 1.0f);
                    player.displayClientMessage(
                            Component.translatable("message.avatarbending.water.full_moon"), true);
                }
                case ECLIPSE_START -> player.sendSystemMessage(
                        Component.translatable("message.avatarbending.water.eclipse_start"));
                case ECLIPSE_END -> player.sendSystemMessage(
                        Component.translatable("message.avatarbending.water.eclipse_end"));
            }
            notified++;
        }
        return notified;
    }

    /** Plan B's avatarbending:water.full_moon once registered, else a vanilla chime. */
    public static SoundEvent fullMoonSound() {
        if (ForgeRegistries.SOUND_EVENTS.containsKey(FULL_MOON_SOUND_ID)) {
            SoundEvent registered = ForgeRegistries.SOUND_EVENTS.getValue(FULL_MOON_SOUND_ID);
            if (registered != null) return registered;
        }
        return SoundEvents.AMETHYST_BLOCK_CHIME;
    }

    public static boolean isWaterBender(ServerPlayer player) {
        return BenderData.of(player).map(d -> d.state().getElement() == Element.WATER).orElse(false);
    }
}
```

- [ ] **Step 4: Add the lang keys**

In `src/main/resources/assets/avatarbending/lang/en_us.json`, add a comma to the end of the current
last entry line and insert just before the closing `}`:

```json
  "message.avatarbending.water.full_moon": "The full moon rises. Your waterbending swells with it.",
  "message.avatarbending.water.eclipse_start": "The moon is gone. Your waterbending leaves you.",
  "message.avatarbending.water.eclipse_end": "The moon returns, and your waterbending with it."
```

- [ ] **Step 5: Build and run the GameTests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew build --console=plain`
Expected: `BUILD SUCCESSFUL`.

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew runGameTestServer --console=plain`
Expected: `All 25 required tests passed :)` (15 baseline + 10 water).

- [ ] **Step 6: Prove the announcement test can fail**

In `announce` temporarily delete the line `if (!isWaterBender(player)) continue;`. Re-run
`runGameTestServer`. Expected: RED — `lunarannouncementsreachonlywaterbenders` ("must reach exactly
the one water bender, reached 3"). Restore; green.

- [ ] **Step 7: Commit**

```bash
git add src/main/java/com/avatarbending/core/water/LunarEvents.java src/main/resources/assets/avatarbending/lang/en_us.json src/main/java/com/avatarbending/gametest/water/LunarEventsGameTests.java
git commit -m "feat(water): announce full-moon rise and lunar eclipse to water benders

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

