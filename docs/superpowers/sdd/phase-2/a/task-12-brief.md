### Task 12: `WaterPassiveHandler` — healer's touch, D9 promotion, conductivity; final verification

Water spec 2.1 "Healer's touch" ("slow out-of-combat regeneration while standing in water, and a small
bonus to potion/food effects applied to nearby allies"), "Conductivity" ("holding a liquid construct
when struck by lightning amplifies the damage. Freezing it first removes the penalty"), and D9
(Adept on all five Novice abilities, checked once per second so `/bending learn` and trial-taught
abilities are covered). Also the lifecycle cleanup for the static maps of Tasks 5 and 9.

**Files:**
- Create: `src/main/java/com/avatarbending/core/water/WaterPassiveHandler.java`
- Modify: `src/main/resources/assets/avatarbending/lang/en_us.json` (append one key)
- Test: `src/main/java/com/avatarbending/gametest/water/WaterPassiveGameTests.java`

**Interfaces:**
- Consumes: `WaterPassives.healersTouchRegenPerSecond/consumeHealBonus/conductivityMultiplier/HEALERS_TOUCH_ALLY_RADIUS`; `WaterProgression.earnsAdept`; `HeldWaterTracker.holdsLiquid/clear/clearAll`; `WaterSourceScanner.forget/forgetAll`; `WaterChiSampler.negatedNow`; `LunarEvents.isWaterBender`; `BenderData.of`, `BenderState.getElement/getTier/setTier/getLearned`, `BenderCapability.sync` (Plan 1A).
- Produces:
  - `static float applyHealersTouch(ServerPlayer)` — heals and returns the amount (0 when not a water bender, eclipsed/stripped, dry, in combat, dead, or at full health).
  - `static boolean standingInWater(ServerPlayer)` — `isInWater()` or water fluid at the feet block.
  - `static boolean inCombat(LivingEntity)` — `getLastHurtByMob() != null || getLastHurtMob() != null` (vanilla clears both 100 ticks after the last exchange).
  - `static boolean checkAdeptPromotion(ServerPlayer)` — WATER + NOVICE + `earnsAdept` → sets ADEPT, syncs, sends `message.avatarbending.water.adept`; returns whether it promoted. Never demotes, never touches ADEPT/MASTER.
  - `static float applyConsumeBonus(LivingEntity consumer, ItemStack consumed)` — a **player** who finishes eating food (`isEdible()`) or drinking a `PotionItem` heals `+1` if they are, or are within 6 blocks of, a water bender; returns the amount.
  - `static boolean isLightning(DamageSource)` — `is(DamageTypes.LIGHTNING_BOLT)` or direct entity is a `LightningBolt` (1D's Lightning ability spawns a real bolt and deals `damageSources().lightningBolt()`).
  - Forge-bus handlers: `onPlayerTick` (server END, every 20 ticks: healer's touch then D9), `onHurt(LivingHurtEvent)` (lightning × conductivity), `onFinishUsing(LivingEntityUseItemEvent.Finish)`, `onLogout(PlayerEvent.PlayerLoggedOutEvent)` and `onDeath(LivingDeathEvent)` (clear held water + scanner cache), `onServerStopped(ServerStoppedEvent)` (clear all).
  - Lang key `message.avatarbending.water.adept`.

- [ ] **Step 1: Write the failing GameTests**

`src/main/java/com/avatarbending/gametest/water/WaterPassiveGameTests.java`:

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.HeldWaterTracker;
import com.avatarbending.core.water.WaterPassiveHandler;
import com.avatarbending.core.water.WaterPhase;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Plan A Task 12: WaterPassiveHandler's real entry points against real players. Conductivity is
 * driven through ForgeHooks.onLivingHurt — the exact call vanilla's LivingEntity.actuallyHurt makes
 * — rather than player.hurt(), because a freshly constructed ServerPlayer has 60 ticks of spawn
 * invulnerability that would swallow the hit before LivingHurtEvent fires.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterPassiveGameTests {

    private static final String[] NOVICES = {
            "stream_the_water", "water_bullet", "water_whip", "water_shield", "ice_claws"};

    private WaterPassiveGameTests() {}

    private static Set<String> learned(int count) {
        Set<String> ids = new LinkedHashSet<>();
        for (int i = 0; i < count; i++) ids.add("avatarbending:" + NOVICES[i]);
        return ids;
    }

    @GameTest(template = "empty")
    public static void healersTouchHealsAWaterBenderStandingInWater(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        helper.setBlock(3, 1, 3, Blocks.WATER);
        ServerPlayer wet = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 3, 1, 3);
        ServerPlayer dry = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 12, 1, 6);
        ServerPlayer wetNonBender = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 3, 1, 3);
        WaterTestPlayers.makeBender(wet, Element.WATER, MasteryTier.NOVICE);
        WaterTestPlayers.makeBender(dry, Element.WATER, MasteryTier.NOVICE);
        wet.setHealth(10f);
        dry.setHealth(10f);
        wetNonBender.setHealth(10f);

        float healed = WaterPassiveHandler.applyHealersTouch(wet);
        float healedDry = WaterPassiveHandler.applyHealersTouch(dry);
        float healedNonBender = WaterPassiveHandler.applyHealersTouch(wetNonBender);

        helper.assertTrue(healed > 0f && wet.getHealth() > 10f,
                "a damaged water bender standing in water must regenerate, healed=" + healed);
        helper.assertTrue(healedDry == 0f && dry.getHealth() == 10f,
                "a water bender on dry stone must not regenerate from healer's touch");
        helper.assertTrue(healedNonBender == 0f && wetNonBender.getHealth() == 10f,
                "a non-bender standing in water must not get healer's touch");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void healersTouchBoostsFoodForAWaterBender(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 3, 1, 3);
        ServerPlayer nonBender = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 12, 1, 6);
        WaterTestPlayers.makeBender(bender, Element.WATER, MasteryTier.NOVICE);
        bender.setHealth(10f);
        nonBender.setHealth(10f);

        float bread = WaterPassiveHandler.applyConsumeBonus(bender, new ItemStack(Items.BREAD));
        float stone = WaterPassiveHandler.applyConsumeBonus(bender, new ItemStack(Items.STONE));
        float alone = WaterPassiveHandler.applyConsumeBonus(nonBender, new ItemStack(Items.BREAD));

        helper.assertTrue(bread == 1f && bender.getHealth() == 11f,
                "a water bender eating bread must get the +1 healer's-touch bonus, got " + bread);
        helper.assertTrue(stone == 0f, "a non-food item must give no bonus");
        helper.assertTrue(alone == 0f && nonBender.getHealth() == 10f,
                "a non-bender with no water bender nearby must get no bonus");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void adeptPromotionWithAllFiveNovices(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        ServerPlayer player = WaterTestPlayers.networked(helper);
        BenderState state = WaterTestPlayers.makeBender(player, Element.WATER, MasteryTier.NOVICE);
        state.restoreLearned(learned(5));

        boolean promoted = WaterPassiveHandler.checkAdeptPromotion(player);

        helper.assertTrue(promoted, "all five Novice water abilities must promote (D9)");
        helper.assertTrue(state.getTier() == MasteryTier.ADEPT,
                "the tier must now be ADEPT, got " + state.getTier());
        helper.assertFalse(WaterPassiveHandler.checkAdeptPromotion(player),
                "promotion happens once; an ADEPT is not promoted again");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void adeptPromotionRefusals(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);

        ServerPlayer fourOfFive = WaterTestPlayers.networked(helper);
        BenderState four = WaterTestPlayers.makeBender(fourOfFive, Element.WATER, MasteryTier.NOVICE);
        four.restoreLearned(learned(4));

        ServerPlayer fireBender = WaterTestPlayers.networked(helper);
        BenderState fire = WaterTestPlayers.makeBender(fireBender, Element.FIRE, MasteryTier.NOVICE);
        fire.restoreLearned(learned(5));

        ServerPlayer master = WaterTestPlayers.networked(helper);
        BenderState masterState = WaterTestPlayers.makeBender(master, Element.WATER, MasteryTier.MASTER);
        masterState.restoreLearned(learned(5));

        helper.assertFalse(WaterPassiveHandler.checkAdeptPromotion(fourOfFive), "4 of 5 must not promote");
        helper.assertTrue(four.getTier() == MasteryTier.NOVICE, "4 of 5 stays NOVICE");
        helper.assertFalse(WaterPassiveHandler.checkAdeptPromotion(fireBender), "fire benders are not promoted");
        helper.assertTrue(fire.getTier() == MasteryTier.NOVICE, "the fire bender stays NOVICE");
        helper.assertFalse(WaterPassiveHandler.checkAdeptPromotion(master), "a MASTER is never touched");
        helper.assertTrue(masterState.getTier() == MasteryTier.MASTER, "a MASTER is never demoted");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void lightningIsAmplifiedOnlyWhileHoldingLiquid(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 3, 1, 3);
        WaterTestPlayers.makeBender(bender, Element.WATER, MasteryTier.NOVICE);
        var sources = helper.getLevel().damageSources();
        try {
            HeldWaterTracker.set(bender.getUUID(), WaterPhase.LIQUID);
            float liquid = ForgeHooks.onLivingHurt(bender, sources.lightningBolt(), 4f);
            float generic = ForgeHooks.onLivingHurt(bender, sources.generic(), 4f);
            HeldWaterTracker.set(bender.getUUID(), WaterPhase.ICE);
            float ice = ForgeHooks.onLivingHurt(bender, sources.lightningBolt(), 4f);
            HeldWaterTracker.clear(bender.getUUID());
            float empty = ForgeHooks.onLivingHurt(bender, sources.lightningBolt(), 4f);

            helper.assertTrue(Math.abs(liquid - 7f) < 1e-4f,
                    "lightning while holding LIQUID must deal 4 x 1.75 = 7, got " + liquid);
            helper.assertTrue(Math.abs(generic - 4f) < 1e-4f,
                    "non-lightning damage must not be amplified, got " + generic);
            helper.assertTrue(Math.abs(ice - 4f) < 1e-4f,
                    "freezing the construct first removes the penalty, got " + ice);
            helper.assertTrue(Math.abs(empty - 4f) < 1e-4f,
                    "holding nothing means no amplification, got " + empty);
            helper.succeed();
        } finally {
            HeldWaterTracker.clear(bender.getUUID());
        }
    }
}
```

- [ ] **Step 2: Build to confirm it fails to compile**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew compileJava --console=plain`
Expected: FAIL — `cannot find symbol: class WaterPassiveHandler`.

- [ ] **Step 3: Implement `WaterPassiveHandler`**

`src/main/java/com/avatarbending/core/water/WaterPassiveHandler.java`:

```java
package com.avatarbending.core.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Optional;

/**
 * Water spec 2.1 passives that need the world: "Healer's touch" (Northern healers; Katara becomes
 * the best healer in the world), "Conductivity" (impure water conducts — how Mako beat Ming-Hua),
 * plus deviation D9's Adept promotion, checked once per second so every way of learning is covered.
 * Arm dependence, emotional state and push/pull are applied by Plan D's cast path.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class WaterPassiveHandler {
    private WaterPassiveHandler() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % 20 != 0) return;
        if (!LunarEvents.isWaterBender(player)) return;
        applyHealersTouch(player);
        checkAdeptPromotion(player);
    }

    /** One second of healer's touch. @return HP healed. */
    public static float applyHealersTouch(ServerPlayer player) {
        if (!LunarEvents.isWaterBender(player)) return 0f;
        if (player.isDeadOrDying() || player.getHealth() >= player.getMaxHealth()) return 0f;
        if (WaterChiSampler.negatedNow(player)) return 0f;
        float amount = WaterPassives.healersTouchRegenPerSecond(standingInWater(player), inCombat(player));
        if (amount > 0f) player.heal(amount);
        return amount;
    }

    public static boolean standingInWater(ServerPlayer player) {
        return player.isInWater()
                || player.serverLevel().getFluidState(player.blockPosition()).is(FluidTags.WATER);
    }

    public static boolean inCombat(LivingEntity entity) {
        return entity.getLastHurtByMob() != null || entity.getLastHurtMob() != null;
    }

    /** D9: a NOVICE water bender who knows all five Novice roots becomes ADEPT. */
    public static boolean checkAdeptPromotion(ServerPlayer player) {
        Optional<BenderData> data = BenderData.of(player).resolve();
        if (data.isEmpty()) return false;
        BenderState state = data.get().state();
        if (state.getElement() != Element.WATER || state.getTier() != MasteryTier.NOVICE) return false;
        if (!WaterProgression.earnsAdept(state.getLearned())) return false;
        state.setTier(MasteryTier.ADEPT);
        BenderCapability.sync(player);
        player.displayClientMessage(Component.translatable("message.avatarbending.water.adept"), false);
        return true;
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (!isLightning(event.getSource())) return;
        float m = WaterPassives.conductivityMultiplier(
                HeldWaterTracker.holdsLiquid(event.getEntity().getUUID()));
        if (m != 1f) event.setAmount(event.getAmount() * m);
    }

    public static boolean isLightning(DamageSource source) {
        return source.is(DamageTypes.LIGHTNING_BOLT) || source.getDirectEntity() instanceof LightningBolt;
    }

    @SubscribeEvent
    public static void onFinishUsing(LivingEntityUseItemEvent.Finish event) {
        applyConsumeBonus(event.getEntity(), event.getItem());
    }

    /** Healer's touch: +1 HP when a player finishes food or a potion near (or as) a water bender. */
    public static float applyConsumeBonus(LivingEntity consumer, ItemStack consumed) {
        if (!(consumer instanceof Player)) return 0f;
        if (!(consumer.level() instanceof ServerLevel level)) return 0f;
        if (!(consumed.isEdible() || consumed.getItem() instanceof PotionItem)) return 0f;
        if (consumer.isDeadOrDying() || consumer.getHealth() >= consumer.getMaxHealth()) return 0f;
        boolean benderNearby = consumer instanceof ServerPlayer self && LunarEvents.isWaterBender(self);
        if (!benderNearby) {
            double r2 = WaterPassives.HEALERS_TOUCH_ALLY_RADIUS * WaterPassives.HEALERS_TOUCH_ALLY_RADIUS;
            for (ServerPlayer other : level.players()) {
                if (other != consumer && other.distanceToSqr(consumer) <= r2
                        && LunarEvents.isWaterBender(other)) {
                    benderNearby = true;
                    break;
                }
            }
        }
        float bonus = WaterPassives.consumeHealBonus(benderNearby);
        if (bonus > 0f) consumer.heal(bonus);
        return bonus;
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        HeldWaterTracker.clear(event.getEntity().getUUID());
        WaterSourceScanner.forget(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide()) {
            HeldWaterTracker.clear(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        HeldWaterTracker.clearAll();
        WaterSourceScanner.forgetAll();
    }
}
```

- [ ] **Step 4: Add the lang key**

In `src/main/resources/assets/avatarbending/lang/en_us.json`, add a comma to the end of the current
last entry line and insert just before the closing `}`:

```json
  "message.avatarbending.water.adept": "You have mastered the five novice forms. You are now an Adept waterbender."
```

- [ ] **Step 5: Build and run the GameTests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew build --console=plain`
Expected: `BUILD SUCCESSFUL`.

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew runGameTestServer --console=plain`
Expected: `All 30 required tests passed :)` (15 baseline + 15 water).

- [ ] **Step 6: Prove each passive test can fail**

Run `runGameTestServer` after each break, confirm RED, restore:
(a) healer's touch — in `applyHealersTouch` replace `standingInWater(player)` with `true`. RED:
`healerstouchhealsawaterbenderstandinginwater` ("on dry stone must not regenerate").
(b) consume bonus — replace `consumed.isEdible() || consumed.getItem() instanceof PotionItem` with `true`.
RED: `healerstouchboostsfoodforawaterbender` ("a non-food item must give no bonus").
(c) D9 — replace `state.getTier() != MasteryTier.NOVICE` with `state.getTier() == MasteryTier.ADEPT`.
RED: `adeptpromotionrefusals` ("a MASTER is never touched").
(d) conductivity — in `onHurt` delete `if (!isLightning(event.getSource())) return;`. RED:
`lightningisamplifiedonlywhileholdingliquid` ("non-lightning damage must not be amplified").
Restore all four; green.

- [ ] **Step 7: Final verification of the whole plan**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew build --console=plain`
Expected: `BUILD SUCCESSFUL`; unit tests = 91 baseline + 91 water, zero failures; `ClientBoundaryTest`
and `WaterPurityTest` pass (not skipped).

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew runGameTestServer --console=plain`
Expected: `All 30 required tests passed :)`.

Then:
`grep -n "Water registries registered\|Water config loaded" run/logs/latest.log` → both lines present.
`grep -n "ERROR" run/logs/latest.log | grep -i "avatarbending\|water"` → no output.
`git diff --stat 5727180 -- src/main/java/com/avatarbending/AvatarBending.java` → exactly 2 insertions.
`git diff 5727180 --stat -- src/main/java/com/avatarbending/core/BenderCapability.java` → no output
(Plan A never touches it).

- [ ] **Step 8: Commit**

```bash
git add src/main/java/com/avatarbending/core/water/WaterPassiveHandler.java src/main/resources/assets/avatarbending/lang/en_us.json src/main/java/com/avatarbending/gametest/water/WaterPassiveGameTests.java
git commit -m "feat(water): add healer's touch, D9 Adept promotion and lightning conductivity

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

## Rulings made by this plan

- Ruling A-1: `WaterConfig` registers as `avatarbending-water-server.toml`, with dotted paths `bloodbending.enabled`, `lunar.eclipse_period_full_moons`, `world.max_water_edits_per_cast` — Forge 47.4.23 throws "Config conflict detected!" on duplicate file names and any other plan's SERVER config would default to `avatarbending-server.toml`; P-7 names the key `bloodbending.enabled` — cost if wrong: a renamed config file for server owners.
- Ruling A-2: `bloodbending` and `phase_change` families can draw with no source at all (`SOURCE_FREE_FAMILIES`) — bloodbending bends the target's own blood, Phase Change re-phases water the bender already holds; without this both are unusable away from water — cost if wrong: one set constant.
- Ruling A-3: no `PlayerEvent.Clone` handler for `WaterProfile` — verified that Forge's `ServerPlayer.restoreFrom` copies `PlayerPersisted` before firing Clone, on death too; a handler would double-copy — cost if wrong: profile lost on death (the Task 8 GameTest would catch it).
- Ruling A-4: a water skin counts as a source when present in the inventory, regardless of charges — Plan B's `WaterSkinItem.charges` does not exist yet and the contract says detect by id string — cost if wrong: an empty skin still counts until Plan D checks charges when drawing.
- Ruling A-5: fixed-time dimensions (Nether, End) are treated as noon for lunar purposes (`NO_SKY_DAY_TIME = 6000`) — no sky, no moon; the Nether's fixed 18000 would otherwise read as permanent midnight — cost if wrong: lunar bonuses in the End.
- Ruling A-6: eclipses fall on full-moon index `% period == period − 1` (first on day 56), not index 0 — "every 8th full moon", and a brand-new world is never eclipsed on its first night — cost if wrong: timing only.
- Ruling A-7: healer's touch's "bonus to potion/food effects applied to nearby allies" is a flat +1 HP when a player finishes food or a potion within 6 blocks of (or as) a water bender — vanilla effect instances cannot be safely rescaled after application — cost if wrong: a weak passive.
- Ruling A-8: `LunarEvents` samples once per 20 ticks and seeds silently on the first observation — a restart never replays an announcement — cost if wrong: an announcement up to 1 s late.

## What this plan deliberately does not include

| Item | Owner |
|---|---|
| Wiring `WaterChiSampler.tick` into `BenderCapability.tickPlayer` (after 1D rewrites that line) | Plan D |
| Eclipse/strip gate, arm-binding gate (`allowedWhileArmsBound`), emotional scale/accuracy, push-pull window, `costMultiplierFor`/`constructScaleFor` use, bloodbending config gate in the cast path | Plan D |
| Constructs collapsing when an eclipse starts; `HeldWaterTracker.set/clear` calls | Plan D |
| Executing `WaterEditRules` actions and `MeltTimer` melt timers against the world (`WaterWorldEdit`) | Plan D |
| Every sound event, including `water.full_moon`, and `sounds.json` | Plan B |
| Water skin item (and its charges), Northern Water Warrior armour + `setNorthernWarriorSetCheck` install, oasis vial, marks, betrothal items, creative-tab icon swap | Plan B |
| Spirit Oasis offering (sets `oasisBlessingUntil`), koi harm (sets `eclipseStrippedUntilDay` via `nextFullMoonDay`), Hama's scroll (sets `bloodbender`), trials, structures, scrolls | Plan C |
| Pushing the push-pull window (`pushPullWindowUntil`) when #4/#12 block | Plan D |
| Any new packet or client code | none needed |

## Self-Review

**1. Spec coverage.**

| Spec row / contract item | Task |
|---|---|
| Spec 2.4 deviations D8-D12 appended | 1 |
| `WaterRegistries` + empty `WaterBlocks`/`WaterBlockEntities`/`WaterItems`/`WaterEntities`/`WaterSounds` + `WaterCreativeTab` | 1 |
| `WaterConfig` (`BLOODBENDING_ENABLED`, `ECLIPSE_PERIOD_FULL_MOONS`, `MAX_WATER_EDITS_PER_CAST`, `register()`) | 1 |
| `WaterPhase`, `LunarCalendar`, `LunarEclipseSchedule` (D8) | 2 |
| Spec 1 chi conditions: stronger night / full moon / rain & snow / cold / in-or-adjacent water; weaker hot-dry / nether / no source; negated eclipse | 4 (math), 10 (world) |
| 2.1 Lunar attunement (regen, cost, construct size) | 2, 4 |
| 2.1 Lunar eclipse (disabled, constructs collapse → scale 0; announcements) | 2, 4, 11 |
| 2.1 Rain and snow (draw from weather, regen bonus, smaller cold bonus) | 3, 4, 9 |
| 2.1 Water source proximity (radius check; Ice Claws / Ice Breath via condensation) | 3, 9 |
| 2.1 Healer's touch (regen in water out of combat; food/potion ally bonus) | 5, 12 |
| 2.1 Push and pull (math) | 5 |
| 2.1 Arm dependence (math) | 5 |
| 2.1 Conductivity (1.75 liquid, freezing removes it) | 5, 12 |
| 2.1 Emotional state (math) | 5 |
| D1 freeze rules, D2 melt timer | 6 |
| Master spec 5.4 water row (`WaterEditRules`) | 6 |
| `WaterProfile` + codec round-trip; `WaterProfiles` persisted, survives death | 7, 8 |
| `WaterProgression` (D9) + once-per-second promotion | 5, 12 |
| `HeldWaterTracker` | 5 |
| `WaterSourceScanner` (bounded, ≤ every 10 ticks) | 9 |
| `WaterChiSampler` (not wired; symmetric with `FireChiSampler`) | 10 |
| `LunarEvents` (full-moon cue by id with vanilla fallback; eclipse messages) | 11 |
| `WaterPassiveHandler` | 12 |
| Spec 6 lunar blessing / Northern warrior night regen (inputs) | 4, 10 |
| Spec 7 full-moon ambient cue | 11 |

**2. Placeholder scan.** No "TBD", "TODO", "similar to Task N" or "add validation" — every step carries
its full code or exact command. Every test that guards a rule has a concrete break-and-restore step.

**3. Type consistency.** Contract signatures used verbatim: `WaterChiConditions.Inputs` field order;
`SourceReport(Set<SourceKind>, double)`; `canDraw(String, SourceReport)`; `volumeScale(SourceReport)`;
`freezeFor(MasteryTier, boolean)`; `meltTicks(float, boolean)`; `onWater(Target, boolean)` /
`onFreeze(Target)` / `onMelt(Target)`; `earnsAdept(Set<String>)`; `WaterProfiles.get/save(ServerPlayer…)`;
`scan(ServerPlayer, int)`; `inputsFor/multiplierFor/tick(ServerPlayer, ChiPool, int)`;
`HeldWaterTracker.set/clear/holdsLiquid/phaseOf`; `WaterRegistries.register(IEventBus)`;
`WaterConfig.register()`. Additions beyond the contract, each declared in its task's Produces block:
`LunarWatch`, `WaterIds`, `LunarCalendar.timeOfDay/dayIndex`, the two-argument `isEclipse` /
`multiplier` / `constructScale` / `negated` overloads, `WaterProfile.isStripped/hasOasisBlessing/pushPullWindowOpen`,
`WaterProfiles.toTag/fromTag/KEY`, `WaterSourceScanner.cached/forget/forgetAll/precipitationAt/classify`,
`WaterChiSampler.negatedNow/costMultiplierFor/constructScaleFor/lunarDayTime/inOrAdjacentWater/setNorthernWarriorSetCheck`,
`LunarEvents.announce/fullMoonSound/isWaterBender`, `WaterPassiveHandler.applyHealersTouch/applyConsumeBonus/checkAdeptPromotion/isLightning/standingInWater/inCombat`,
`WaterPassives.consumeHealBonus`, `HeldWaterTracker.clearAll`, `WaterConfig.FILE_NAME` and safe readers,
`WaterCreativeTab.WATER_TRIBES`, and the test helper `WaterTestPlayers`. Test counts: unit +91
(24 + 11 + 15 + 17 + 15 + 9), GameTests +15 (1 + 2 + 3 + 2 + 2 + 5).

## API verification

Checked with `javap` against `forge-1.20.1-47.4.23_mapped_official_1.20.1.jar` (official names, Forge
patches included), `javap` against `fmlcore-1.20.1-47.4.23.jar`, and the 1.20.1 `client-extra.jar` data
files. No reflection is used, so no SRG names are needed.

| Name | Where verified | Verdict |
|---|---|---|
| `DimensionType.moonPhase(long)` = `(int)(t/24000 % 8 + 8) % 8` | javap -c DimensionType | ✅ exact bytecode |
| `LevelTimeAccess.getMoonPhase()` → `dimensionType().moonPhase(dayTime())`; `MOON_BRIGHTNESS_PER_PHASE[0] = 1.0` (phase 0 = full) | javap -c LevelTimeAccess / DimensionType `<clinit>` | ✅ |
| `DimensionType.hasFixedTime()`, `fixedTime()`, `ultraWarm()` | javap DimensionType | ✅ |
| `Level.getDayTime()`, `getGameTime()`, `isRaining()`, `isRainingAt(BlockPos)`, `dimension()`, `Level.NETHER`, `damageSources()`, `isClientSide()` | javap Level | ✅ |
| `LevelReader.getBiome(BlockPos)` → `Holder<Biome>`; `BlockAndTintGetter.canSeeSky(BlockPos)` | javap | ✅ |
| `Holder.is(TagKey)`, `Holder.value()` | javap Holder | ✅ |
| `Biome.getPrecipitationAt(BlockPos)`, `Biome.Precipitation.{NONE,RAIN,SNOW}`, `getBaseTemperature()`; `getTemperature(BlockPos)` is **private** | javap -p Biome | ✅ (Plan D must use `getBaseTemperature`) |
| `ServerLevel.players()` → `List<ServerPlayer>` | javap ServerLevel | ✅ |
| `Player.PERSISTED_NBT_TAG = "PlayerPersisted"`; `Entity.getPersistentData()` | javap -constants Player / Entity | ✅ |
| `ServerPlayer.restoreFrom(ServerPlayer, boolean)` copies `PlayerPersisted` then calls `ForgeEventFactory.onPlayerClone` | javap -c ServerPlayer offsets 296-340 | ✅ (no Clone handler needed) |
| `Entity.saveWithoutId(CompoundTag)` writes `"ForgeData"` | javap -c Entity | ✅ |
| `ServerPlayer(MinecraftServer, ServerLevel, GameProfile)`, `ServerGamePacketListenerImpl(MinecraftServer, Connection, ServerPlayer)`, `Connection(PacketFlow)` | javap | ✅ |
| `ServerPlayer.serverLevel()`, `playNotifySound(SoundEvent, SoundSource, float, float)`, `sendSystemMessage(Component)`, `displayClientMessage(Component, boolean)` | javap ServerPlayer | ✅ |
| `ServerPlayer` 60-tick `spawnInvulnerableTime` in `hurt` | javap -c ServerPlayer | ✅ (why the GameTest uses `ForgeHooks.onLivingHurt`) |
| `LivingEntity.heal(float)`, `getHealth()`, `setHealth(float)`, `getMaxHealth()`, `isDeadOrDying()`, `getLastHurtByMob()`, `getLastHurtMob()` | javap LivingEntity | ✅ |
| `Entity.isInWater()`, `blockPosition()`, `getX/Y/Z()`, `getUUID()`, `level()`, `distanceToSqr(Entity)`, `moveTo(double,double,double,float,float)`, `tickCount` | javap Entity | ✅ |
| `Player.getInventory()`, `Inventory.getContainerSize()`, `getItem(int)` | javap | ✅ |
| `ItemStack.isEdible()`, `getItem()`, `isEmpty()`; `PotionItem`; `Items.BREAD/STONE/WATER_BUCKET` | javap | ✅ |
| `BlockPos.betweenClosed(BlockPos, BlockPos)`, `offset(int,int,int)`, `above()`, `below()`, `north/south/east/west()` | javap BlockPos | ✅ |
| `BlockGetter.getBlockState/getFluidState(BlockPos)`; `BlockStateBase.is(TagKey)`, `is(Block)` | javap | ✅ |
| `FluidState.is(TagKey)`, `isSource()`; `FluidTags.WATER` | javap | ✅ |
| `BlockTags.ICE` (= ice, packed_ice, blue_ice, frosted_ice), `LEAVES`, `CROPS` | javap BlockTags + client-extra data/minecraft/tags/blocks/ice.json | ✅ |
| `Blocks.WATER, SNOW, SNOW_BLOCK, POWDER_SNOW, WATER_CAULDRON, VINE, STONE` | javap Blocks | ✅ |
| `Tags.Biomes.IS_HOT`, `IS_COLD`, `IS_DRY` | javap Tags$Biomes | ✅ |
| `DamageSource.is(ResourceKey<DamageType>)`, `getDirectEntity()`; `DamageTypes.LIGHTNING_BOLT`; `DamageSources.lightningBolt()`, `generic()`; `LightningBolt` | javap | ✅ |
| `SoundEvents.AMETHYST_BLOCK_CHIME` (a `SoundEvent`), `SoundSource.AMBIENT` | javap | ✅ |
| `Component.translatable(String)` | javap Component | ✅ |
| `Registries.CREATIVE_MODE_TAB`; `CreativeModeTab.builder()`, `Builder.title/icon/displayItems/build`, `Output.accept(ItemLike)`, `shouldDisplay()`/`hasAnyItems()` | javap | ✅ |
| `ForgeRegistries.BLOCKS/ITEMS/ENTITY_TYPES/BLOCK_ENTITY_TYPES/SOUND_EVENTS`; `IForgeRegistry.containsKey/getValue/getKey` | javap | ✅ |
| `DeferredRegister.create(IForgeRegistry, String)`, `create(ResourceKey, String)`, `register(IEventBus)`, `getEntries()`; `RegistryObject.isPresent()/get()` | javap | ✅ |
| `ForgeConfigSpec.Builder.push/pop/comment(String...)/define(String, boolean)/defineInRange(String,int,int,int)/build`; `ConfigValue.get()/getDefault()`; `ForgeConfigSpec.isLoaded()` | javap | ✅ |
| `ModLoadingContext.registerConfig(Type, IConfigSpec, String)`; `ModConfig.getFileName()`; `ConfigTracker.trackConfig` throws on duplicate file name | javap fmlcore | ✅ |
| `ModConfigEvent.Loading`, `ModConfigEvent.getConfig()` | javap | ✅ |
| `GameTestServer.initServer` calls `ServerLifecycleHooks.handleServerAboutToStart` (SERVER configs load in GameTests) and sets clear weather | javap -c GameTestServer | ✅ |
| `GameTestBatchRunner` spacing: x + 5, z + 6 between structures | javap -c GameTestBatchRunner | ✅ |
| `GameTestHelper.setBlock(int,int,int,Block)`, `absolutePos`, `getLevel`, `assertTrue/assertFalse`, `succeed` | javap | ✅ |
| `ForgeHooks.onLivingHurt(LivingEntity, DamageSource, float)` → float | javap ForgeHooks | ✅ |
| `LivingHurtEvent.getSource/getAmount/setAmount`; `LivingEntityUseItemEvent.Finish` + `getItem()`; `LivingDeathEvent`; `PlayerEvent.PlayerLoggedOutEvent`; `ServerStoppedEvent` | javap | ✅ |
| `TickEvent.LevelTickEvent.level/side/phase`, `TickEvent.PlayerTickEvent.player/phase`; `LogicalSide.SERVER` | javap | ✅ |
| `CompoundTag.putBoolean/getBoolean/putLong/getLong/putString/getString/contains/getCompound/put` | javap CompoundTag | ✅ |
| `net.minecraft.util.Mth.floor(float)` (used only in the Task 7 break step) | tsrg `net/minecraft/util/Mth` | ✅ |

**UNVERIFIED:** none. One behavioural assumption is stated rather than verified by bytecode:
`ServerPlayer.saveWithoutId` on a detached (never-placed) test player completes without touching the
network (`WaterProfilesGameTests.waterProfileIsWrittenIntoSavedPlayerData`); if it throws, the Task 8
GameTest fails loudly rather than passing silently.
