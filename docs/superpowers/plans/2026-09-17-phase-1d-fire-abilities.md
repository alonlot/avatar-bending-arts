# Phase 1D - Remaining Fire Abilities, Bending Construct, Chi and Passives

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** The remaining twelve Fire abilities (#2-#13 of the Fire spec's thirteen-ability
roster), the `BendingConstruct` entity base that several of them ride on, fire's element chi
conditions (sun height, biome, eclipse), and fire's five passives - all server-authoritative,
all genuinely affecting the world per master spec 5.4, all built on the interfaces Plan 1A
already shipped and proved with Fire Fists.

**Architecture:** Every ability is a `ServerAbility` registered into `Abilities.REGISTRY`,
40-80 lines, built from `Targeting`, vanilla placeholder particles, and the two new shared
primitives this plan adds: `FireWorldEdit` (permanent, vetoable, capped block edits) and
`BendingConstruct` (a real server-side entity for anything that flies, floats or persists).
Chi-condition math and cooldown/charge curves live in classes with no `net.minecraft.*`
imports, covered by JUnit, exactly as Plan 1A's `ChiPool` and `CooldownTracker` are.

**Tech Stack:** Minecraft 1.20.1, Forge **47.4.23**, Java 17, ForgeGradle 6, JUnit 5.

**Spec:**
- `docs/superpowers/specs/2026-09-17-avatar-bending-arts-design.md` (master - 5.2, 5.3, 5.4 are binding)
- `docs/superpowers/specs/2026-09-17-fire-nation-design.md` (Fire content - section 2 roster, passives table)
- `docs/superpowers/plans/2026-09-17-phase-1a-foundation.md` (interfaces this plan builds on)

**Built interfaces this plan consumes, unchanged (Plan 1A, complete and tested):**

| Type | Members used here |
|---|---|
| `core.BenderState` | `getElement()`, `awaken`, `forceElement`, `getTier()`, `setTier`, `learn(String, Element, MasteryTier)` -> `LearnResult`, `hasLearned`, `getLearned`, `getEquipped`, `equip`, `chi()`, `cooldowns()` |
| `core.ChiPool` | `get`, `getMax`, `setMax`, `canSpend`, `spend`, `refund`, `tick(float regenPerTick, float multiplier)`, `setAbsolute` |
| `core.CooldownTracker` | `set(String,int)`, `isReady`, `remaining`, `tick` |
| `ability.Ability` | `id`, `element`, `requiredTier`, `chiCost`, `cooldownTicks` |
| `ability.ServerAbility` | extends `Ability`, adds `void execute(AbilityContext ctx)` |
| `ability.AbilityContext` | `record AbilityContext(ServerPlayer player, BenderState state, float charge)`, charge in `[0,1]` |
| `ability.Abilities` | `REGISTRY` (`AbilityRegistry`), `bootstrap()` |
| `primitive.Targeting` | `raycastEntity(Player, double range)` -> `@Nullable LivingEntity`; `lookPoint(Player, double range)` -> `Vec3` |
| `core.BenderCapability` | `sync(ServerPlayer)`; owns the per-tick `TickEvent.PlayerTickEvent` handler this plan extends |

`CUseAbilityPacket`'s handler (Plan 1A Task 8) already resolves charge, spends
`chiCost() * (1f + charge)`, sets the cooldown and calls `execute` - no ability in this plan
touches networking directly. The **R modifier** and **shift** variants are each given their own
`id()` (e.g. `avatarbending:fire_stream_track` for the R-tracking variant of Fire Stream) and
registered separately, matching Plan 1A's one-id-per-registration model without changing
`CUseAbilityPacket`'s wire format. Which physical input sends which id is a `client/KeyBinds.java`
/ radial-HUD concern (Plan 1A/1E territory) and is called out per task but not re-litigated here.

## Global Constraints

- Minecraft **1.20.1**, Forge **47.4.23**, Java 17. Do not upgrade.
- mod_id is exactly `avatarbending`. Base package `com.avatarbending`.
- **Server is authoritative.** No ability may apply damage, consume chi, or change the world
  from the client. `CUseAbilityPacket`'s existing server-side handler is the only entry point.
- **Classes under `core/`, `ability/` (except ability implementations) and `primitive/` that
  hold pure logic must not import `net.minecraft.*` or `net.minecraftforge.*`.** Where a
  primitive is inherently Minecraft-aware (`FireWorldEdit`, `BendingConstruct`), its pure
  bookkeeping is factored into a sibling class with no such imports, unit tested.
- **No invented abilities.** Every ability maps to the canon technique named in the Fire spec's
  section 2 table; the canon name is quoted in the class Javadoc and appears in the lang file.
- **VFX and animation are out of scope.** Every ability uses vanilla particles
  (`ParticleTypes.FLAME`, `LAVA`, `LARGE_SMOKE`, `SMOKE`, `SOUL_FIRE_FLAME`, `CRIT`) and
  vanilla sounds, exactly as `FireFists` does. Stated once here, not repeated per task - assume
  every particle/sound call below is a Plan 1B/1C placeholder.
- **World edits are permanent by default, vetoable, capped, and never drop items** (master
  spec 5.4): every edit goes through `FireWorldEdit`, which posts `BlockEvent.BreakEvent` /
  `ForgeEventFactory.onBlockPlace` with the bending player as actor, checks a per-call
  `BlockEditBudget`, and skips any position with a block entity.
- Every task ends with a passing test run, an in-game verification step, and a commit.

---

## File Structure

| File | Responsibility |
|---|---|
| `primitive/HitTracker.java` | pure per-construct "already hit this target" bookkeeping |
| `primitive/BlockEditBudget.java` | pure per-ability-call block edit cap accounting |
| `primitive/FireWorldEdit.java` | Minecraft-aware, vetoable, capped block edits fire abilities share |
| `entity/BendingConstruct.java` | abstract server-side entity base: flies, floats or persists |
| `entity/fire/FireballConstruct.java` | Fireball Barrage's flying bolt |
| `entity/fire/BlazingRingConstruct.java` | Blazing Ring's suspended burning ring |
| `entity/fire/FireWhipConstruct.java` | Fire Whip's reaching, grabbing lash |
| `entity/fire/FlameShieldConstruct.java` | Flame Shield's deflecting wall / sphere |
| `entity/fire/FireBreathConstruct.java` | Fire Breathing's cone / wall / smokescreen volume |
| `entity/fire/LightningBoltConstruct.java` | Lightning's charge-then-bolt and redirected return |
| `registry/ModEntities.java` | `EntityType<?>` `DeferredRegister` for every construct above |
| `client/ConstructRenderers.java` | no-op client renderers (Plan 1B/1C replace them) |
| `core/fire/FireChiConditions.java` | pure: sun height, biome, eclipse, moon -> chi multiplier |
| `core/fire/FireChiSampler.java` | Minecraft-aware: reads the world, calls `FireChiConditions`, feeds `ChiPool.tick` |
| `core/fire/FirePassives.java` | pure: proper-form damage scalar, solar-attunement damage scalar, blue-fire gate |
| `core/fire/BreathOfFireHandler.java` | Minecraft-aware: negates freeze/cold penalty for fire benders |
| `core/fire/FanTheFlameHandler.java` | Minecraft-aware: nearby fires intensify/pull passive |
| `ability/fire/FireStream.java` | #2 Fire Stream |
| `ability/fire/FireballBarrage.java` | #3 Fireball Barrage |
| `ability/fire/FlameKnives.java` | #4 Flame Knives |
| `ability/fire/BlazingRing.java` | #5 Blazing Ring |
| `ability/fire/FireWhip.java` | #6 Fire Whip |
| `ability/fire/FireBlade.java` | #7 Fire Blade |
| `ability/fire/FlameShield.java` | #8 Flame Shield |
| `ability/fire/LegForms.java` | #9 Leg Forms |
| `ability/fire/FlameCharge.java` | #10 Flame Charge |
| `ability/fire/JetPropulsion.java` | #12 Jet Propulsion |
| `ability/fire/FireBreathing.java` | #11 Fire Breathing |
| `ability/fire/Lightning.java` | #13 Lightning |

---

### Task 1: `HitTracker` and the `BendingConstruct` entity base

Master spec 5.2: "`BendingConstruct` - base entity for anything that flies, floats or
persists"; 5.2 also says constructs "are real server-side entities... so they collide, damage,
interact with the world and work in multiplayer." Six of the twelve abilities in this plan ride
on it: Fireball Barrage, Blazing Ring, Fire Whip, Flame Shield, Fire Breathing and Lightning.
The rest use direct raycast-and-effect, the pattern Fire Fists already established.

**Files:**
- Create: `src/main/java/com/avatarbending/primitive/HitTracker.java`
- Create: `src/main/java/com/avatarbending/entity/BendingConstruct.java`
- Create: `src/main/java/com/avatarbending/registry/ModEntities.java`
- Create: `src/main/java/com/avatarbending/client/ConstructRenderers.java`
- Modify: `src/main/java/com/avatarbending/AvatarBending.java`
- Test: `src/test/java/com/avatarbending/primitive/HitTrackerTest.java`

**Interfaces:**
- Consumes: nothing new (Entity, EntityType, ServerLevel, ServerPlayer, DeferredRegister — all
  vanilla/Forge)
- Produces: `HitTracker.tryHit(UUID)`, `reset()`, `count()`; `BendingConstruct.configure(ServerPlayer, int lifeTicks)`, `owner()`, `hitOnce(AABB, float)`, `moveByDelta(Vec3)`, abstract `constructTick()`, overridable `onExpire()`; `BendingConstruct.spawn(ServerLevel, EntityType<T>, ServerPlayer, Vec3, int)`; `ModEntities.ENTITY_TYPES`, `ModEntities.register(IEventBus)`

- [ ] **Step 1: Write the failing test**

```java
package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class HitTrackerTest {
    @Test
    void firstHitOnAnIdSucceeds() {
        HitTracker t = new HitTracker();
        UUID id = UUID.randomUUID();
        assertTrue(t.tryHit(id));
    }

    @Test
    void secondHitOnTheSameIdFails() {
        HitTracker t = new HitTracker();
        UUID id = UUID.randomUUID();
        t.tryHit(id);
        assertFalse(t.tryHit(id));
    }

    @Test
    void differentIdsAreIndependent() {
        HitTracker t = new HitTracker();
        assertTrue(t.tryHit(UUID.randomUUID()));
        assertTrue(t.tryHit(UUID.randomUUID()));
        assertEquals(2, t.count());
    }

    @Test
    void resetClearsEveryId() {
        HitTracker t = new HitTracker();
        UUID id = UUID.randomUUID();
        t.tryHit(id);
        t.reset();
        assertTrue(t.tryHit(id));
        assertEquals(1, t.count());
    }
}
```

- [ ] **Step 2: Run it to make sure it fails**

Run: `./gradlew test --tests '*HitTrackerTest*' --console=plain`
Expected: FAIL — cannot find symbol `HitTracker`.

- [ ] **Step 3: Implement `HitTracker`**

```java
package com.avatarbending.primitive;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Tracks which targets a single persisting construct (a whip, a wall, a ring) has already
 * damaged, so a construct that lives for several ticks hits each target once rather than every
 * tick it overlaps them. Pure logic: no Minecraft types, so it is unit testable.
 */
public final class HitTracker {
    private final Set<UUID> hit = new HashSet<>();

    /** True the first time this id is seen; false on every later call for the same id. */
    public boolean tryHit(UUID id) {
        return hit.add(id);
    }

    public void reset() { hit.clear(); }

    public int count() { return hit.size(); }
}
```

- [ ] **Step 4: Run the tests**

Run: `./gradlew test --tests '*HitTrackerTest*' --console=plain`
Expected: PASS, 4 tests.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/avatarbending/primitive/HitTracker.java src/test/java/com/avatarbending/primitive/HitTrackerTest.java
git commit -m "feat(primitive): add HitTracker for construct hit deduplication"
```

- [ ] **Step 6: Implement `BendingConstruct`**

```java
package com.avatarbending.entity;

import com.avatarbending.primitive.HitTracker;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * Base entity for anything a fire ability flies, floats or persists in the world with real
 * collision, damage and multiplayer sync (master spec 5.2). Concrete constructs extend this and
 * implement constructTick(). Driven entirely server-side; tick() is a no-op on the client,
 * which only renders what the server already decided (a no-op placeholder renderer until Plan
 * 1B/1C add real visuals — see ConstructRenderers).
 */
public abstract class BendingConstruct extends Entity {
    protected int life;
    @Nullable private UUID ownerId;
    private final HitTracker hitTracker = new HitTracker();

    protected BendingConstruct(EntityType<? extends BendingConstruct> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public static <T extends BendingConstruct> T spawn(ServerLevel level, EntityType<T> type,
                                                        ServerPlayer owner, Vec3 pos, int lifeTicks) {
        T entity = type.create(level);
        if (entity == null) throw new IllegalStateException("Failed to create construct: " + type);
        entity.configure(owner, lifeTicks);
        entity.setPos(pos.x, pos.y, pos.z);
        level.addFreshEntity(entity);
        return entity;
    }

    public void configure(ServerPlayer owner, int lifeTicks) {
        this.ownerId = owner.getUUID();
        this.life = lifeTicks;
    }

    @Nullable
    protected ServerPlayer owner() {
        if (ownerId == null || level().getServer() == null) return null;
        return level().getServer().getPlayerList().getPlayer(ownerId);
    }

    protected abstract void constructTick();

    protected void onExpire() {}

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (life-- <= 0) {
            onExpire();
            discard();
            return;
        }
        constructTick();
    }

    /**
     * Damages every living entity in box once each, excluding the owner. Two separate
     * single-pass queries on purpose: combining the alive/owner filter with the HitTracker
     * dedup in one lambda risks Minecraft's collision query evaluating the predicate more than
     * once per candidate, which would corrupt the hit count.
     */
    protected List<LivingEntity> hitOnce(AABB box, float damage) {
        ServerPlayer owner = owner();
        List<LivingEntity> candidates =
                level().getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && e != owner);
        List<LivingEntity> fresh = candidates.stream()
                .filter(e -> hitTracker.tryHit(e.getUUID()))
                .toList();
        for (LivingEntity target : fresh) {
            var source = owner != null
                    ? level().damageSources().playerAttack(owner)
                    : level().damageSources().generic();
            target.hurt(source, damage);
        }
        return fresh;
    }

    protected void moveByDelta(Vec3 delta) {
        this.setDeltaMovement(delta);
        this.move(MoverType.SELF, delta);
    }

    @Override
    protected void defineSynchedData() {
        // No extra synced fields: position/rotation sync inherited from Entity is enough for a
        // server-driven, currently-invisible construct. Plan 1B/1C may add visual-only fields.
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.life = tag.getInt("Life");
        if (tag.hasUUID("Owner")) this.ownerId = tag.getUUID("Owner");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Life", this.life);
        if (ownerId != null) tag.putUUID("Owner", ownerId);
    }

    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushable() { return false; }
}
```

- [ ] **Step 7: Implement `ModEntities` (empty for now — each ability task adds one entry)**

```java
package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, AvatarBending.MODID);

    private ModEntities() {}

    public static void register(IEventBus modBus) {
        ENTITY_TYPES.register(modBus);
    }
}
```

- [ ] **Step 8: Implement `ConstructRenderers` (empty for now)**

```java
package com.avatarbending.client;

import com.avatarbending.AvatarBending;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Every BendingConstruct needs a client renderer registered or Forge refuses to show it to a
 * nearby player. Each renders nothing for now — real ribbon and particle visuals are Plan
 * 1B/1C. Each ability task that adds a construct type adds one registration line here.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ConstructRenderers {
    private ConstructRenderers() {}

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        // Populated incrementally: see NoopRenderer below and each ability task's step.
    }

    /** Renders nothing. A stand-in until the VFX engine (Plan 1B) attaches real visuals. */
    static final class NoopRenderer<T extends net.minecraft.world.entity.Entity>
            extends net.minecraft.client.renderer.entity.EntityRenderer<T> {
        private static final net.minecraft.resources.ResourceLocation BLANK =
                new net.minecraft.resources.ResourceLocation("minecraft", "textures/entity/creeper/creeper.png");

        NoopRenderer(net.minecraft.client.renderer.entity.EntityRendererProvider.Context ctx) { super(ctx); }

        @Override
        public net.minecraft.resources.ResourceLocation getTextureLocation(T entity) { return BLANK; }

        @Override
        public void render(T entity, float entityYaw, float partialTicks,
                            com.mojang.blaze3d.vertex.PoseStack pose,
                            net.minecraft.client.renderer.MultiBufferSource buffer, int light) {
            // Intentionally nothing. Real visuals arrive in Plan 1B and 1C.
        }
    }
}
```

- [ ] **Step 9: Register `ModEntities` in `AvatarBending`**

In the constructor, alongside the existing `ModItems.ITEMS.register(modBus);` line from Plan 1A Task 9:

```java
com.avatarbending.registry.ModEntities.register(modBus);
```

- [ ] **Step 10: Build**

Run: `./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL. `BendingConstruct` has no concrete subclass yet — this task is
scaffolding the six later ability tasks build on.

- [ ] **Step 11: Commit**

```bash
git add -A
git commit -m "feat(entity): add BendingConstruct entity base and empty registries"
```

---

### Task 2: `BlockEditBudget` and `FireWorldEdit` — world interaction primitive

Master spec 5.4: fire "ignites flammable blocks with real spreading fire; melts ice to water
and removes snow; burns away leaves, grass and crops; lights campfires, candles... and TNT;
heat control smelts in place." Every write here goes through Forge's `BlockEvent.BreakEvent` /
`ForgeEventFactory.onBlockPlace` with the bending player as actor, is capped per call, skips
block entities, and never drops an item.

**Files:**
- Create: `src/main/java/com/avatarbending/primitive/BlockEditBudget.java`
- Create: `src/main/java/com/avatarbending/primitive/FireWorldEdit.java`
- Test: `src/test/java/com/avatarbending/primitive/BlockEditBudgetTest.java`

**Interfaces:**
- Consumes: nothing new
- Produces: `BlockEditBudget(int cap)`, `take()`, `spent()`, `remaining()`, `exhausted()`;
  `FireWorldEdit.ignite`, `meltIce`, `removeSnow`, `burnAway`, `lightIfLightable`,
  `heatTransform` — each `(ServerLevel, ServerPlayer, BlockPos, BlockEditBudget) -> boolean`

- [ ] **Step 1: Write the failing test**

```java
package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BlockEditBudgetTest {
    @Test
    void takeSucceedsUntilTheCapIsReached() {
        BlockEditBudget budget = new BlockEditBudget(2);
        assertTrue(budget.take());
        assertTrue(budget.take());
        assertFalse(budget.take());
    }

    @Test
    void spentAndRemainingTrackEachOther() {
        BlockEditBudget budget = new BlockEditBudget(5);
        budget.take();
        budget.take();
        assertEquals(2, budget.spent());
        assertEquals(3, budget.remaining());
    }

    @Test
    void exhaustedReflectsTheCap() {
        BlockEditBudget budget = new BlockEditBudget(1);
        assertFalse(budget.exhausted());
        budget.take();
        assertTrue(budget.exhausted());
    }

    @Test
    void zeroCapNeverAllowsATake() {
        BlockEditBudget budget = new BlockEditBudget(0);
        assertFalse(budget.take());
        assertTrue(budget.exhausted());
    }

    @Test
    void negativeCapIsTreatedAsZero() {
        BlockEditBudget budget = new BlockEditBudget(-5);
        assertEquals(0, budget.remaining());
        assertFalse(budget.take());
    }
}
```

- [ ] **Step 2: Run it to make sure it fails**

Run: `./gradlew test --tests '*BlockEditBudgetTest*' --console=plain`
Expected: FAIL — cannot find symbol `BlockEditBudget`.

- [ ] **Step 3: Implement `BlockEditBudget`**

```java
package com.avatarbending.primitive;

/**
 * Bounds how many blocks a single ability invocation may edit — master spec 5.4's per-ability
 * block cap, so one move cannot try to move or burn thousands of blocks and stall the server.
 * Pure logic: no Minecraft types, so it is unit testable.
 */
public final class BlockEditBudget {
    private final int cap;
    private int spent;

    public BlockEditBudget(int cap) {
        this.cap = Math.max(0, cap);
    }

    /** True and increments the counter if there is budget left; false and changes nothing otherwise. */
    public boolean take() {
        if (spent >= cap) return false;
        spent++;
        return true;
    }

    public int spent() { return spent; }
    public int remaining() { return Math.max(0, cap - spent); }
    public boolean exhausted() { return spent >= cap; }
}
```

- [ ] **Step 4: Run the tests**

Run: `./gradlew test --tests '*BlockEditBudgetTest*' --console=plain`
Expected: PASS, 5 tests.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/avatarbending/primitive/BlockEditBudget.java src/test/java/com/avatarbending/primitive/BlockEditBudgetTest.java
git commit -m "feat(primitive): add BlockEditBudget for per-ability block edit caps"
```

- [ ] **Step 6: Implement `FireWorldEdit`**

```java
package com.avatarbending.primitive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.level.BlockEvent;

/**
 * Shared block-edit helpers for every fire ability, implementing master spec 5.4: fire changes
 * the world, permanently by default, but every edit is vetoable by a claim mod and bounded by a
 * per-call BlockEditBudget. Nothing here drops an item, and any position with a block entity is
 * skipped outright so a storage room can never be dissolved.
 */
public final class FireWorldEdit {
    private FireWorldEdit() {}

    /** Ignites pos if it is air next to something flammable. */
    public static boolean ignite(ServerLevel level, ServerPlayer actor, BlockPos pos, BlockEditBudget budget) {
        if (!level.getBlockState(pos).isAir()) return false;
        if (!BaseFireBlock.canBePlacedAt(level, pos, Direction.UP)) return false;
        return place(level, actor, pos, BaseFireBlock.getState(level, pos), budget);
    }

    /** Melts ice to water in place. */
    public static boolean meltIce(ServerLevel level, ServerPlayer actor, BlockPos pos, BlockEditBudget budget) {
        if (!level.getBlockState(pos).is(BlockTags.ICE)) return false;
        return place(level, actor, pos, Blocks.WATER.defaultBlockState(), budget);
    }

    /** Removes a snow layer or snow block. */
    public static boolean removeSnow(ServerLevel level, ServerPlayer actor, BlockPos pos, BlockEditBudget budget) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(Blocks.SNOW) && !state.is(Blocks.SNOW_BLOCK)) return false;
        return breakBlock(level, actor, pos, budget);
    }

    /** Burns away leaves, grass and crops. */
    public static boolean burnAway(ServerLevel level, ServerPlayer actor, BlockPos pos, BlockEditBudget budget) {
        BlockState state = level.getBlockState(pos);
        boolean flammable = state.is(BlockTags.LEAVES)
                || state.is(Blocks.GRASS) || state.is(Blocks.TALL_GRASS)
                || state.is(BlockTags.CROPS);
        if (!flammable) return false;
        return breakBlock(level, actor, pos, budget);
    }

    /** Lights an unlit campfire or candle. */
    public static boolean lightIfLightable(ServerLevel level, ServerPlayer actor, BlockPos pos, BlockEditBudget budget) {
        BlockState state = level.getBlockState(pos);
        if (state.hasProperty(BlockStateProperties.LIT) && !state.getValue(BlockStateProperties.LIT)) {
            return place(level, actor, pos, state.setValue(BlockStateProperties.LIT, true), budget);
        }
        return false;
    }

    /** Heat control: smelts a block in place — sand to glass, cobblestone to stone, clay to terracotta. */
    public static boolean heatTransform(ServerLevel level, ServerPlayer actor, BlockPos pos, BlockEditBudget budget) {
        BlockState result = smeltedFormOf(level.getBlockState(pos));
        if (result == null) return false;
        return place(level, actor, pos, result, budget);
    }

    private static BlockState smeltedFormOf(BlockState state) {
        if (state.is(Blocks.SAND) || state.is(Blocks.RED_SAND)) return Blocks.GLASS.defaultBlockState();
        if (state.is(Blocks.COBBLESTONE)) return Blocks.STONE.defaultBlockState();
        if (state.is(Blocks.CLAY)) return Blocks.TERRACOTTA.defaultBlockState();
        return null;
    }

    private static boolean hasBlockEntity(ServerLevel level, BlockPos pos) {
        return level.getBlockEntity(pos) != null;
    }

    /** Places or replaces a block, going through the place event so claim mods can veto it. */
    private static boolean place(ServerLevel level, ServerPlayer actor, BlockPos pos, BlockState state, BlockEditBudget budget) {
        if (hasBlockEntity(level, pos)) return false;
        if (!budget.take()) return false;
        BlockSnapshot snapshot = BlockSnapshot.create(level.dimension(), level, pos);
        if (ForgeEventFactory.onBlockPlace(actor, snapshot, Direction.UP)) return false;
        level.setBlockAndUpdate(pos, state);
        return true;
    }

    /** Removes a block without dropping its item, going through BreakEvent so claim mods can veto it. */
    private static boolean breakBlock(ServerLevel level, ServerPlayer actor, BlockPos pos, BlockEditBudget budget) {
        if (hasBlockEntity(level, pos)) return false;
        if (!budget.take()) return false;
        BlockEvent.BreakEvent event = new BlockEvent.BreakEvent(level, pos, level.getBlockState(pos), actor);
        MinecraftForge.EVENT_BUS.post(event);
        if (event.isCanceled()) return false;
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        return true;
    }
}
```

- [ ] **Step 7: Verify it compiles**

Run: `./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL. `FireWorldEdit` is Minecraft-aware and has no direct unit test —
its callers are exercised in game per ability task below, consistent with how Plan 1A's
`Targeting` and `FireFists.igniteAt` were verified.

- [ ] **Step 8: Commit**

```bash
git add src/main/java/com/avatarbending/primitive/FireWorldEdit.java
git commit -m "feat(primitive): add FireWorldEdit shared vetoable block-edit helpers"
```

---

### Task 3: `FirePassives` and `BreathOfFireHandler`

Fire spec passives table: "proper form" (a planted stance hits harder than mid-sprint), "blue
fire" (at full mastery, flames turn blue and gain damage), and "Breath of Fire" (Zuko at the
North Pole, Boiling Rock coolers — negates the cold/wet penalty, resists freezing). Solar
attunement's own math lands in Task 4 alongside the chi conditions it shares a sun-height
calculation with.

**Files:**
- Create: `src/main/java/com/avatarbending/core/fire/FirePassives.java`
- Create: `src/main/java/com/avatarbending/core/fire/BreathOfFireHandler.java`
- Test: `src/test/java/com/avatarbending/core/fire/FirePassivesTest.java`

**Interfaces:**
- Consumes: `MasteryTier`, `BenderData`, `Element`
- Produces: `FirePassives.formMultiplier(boolean planted)`, `blueFireUnlocked(MasteryTier)`,
  `totalDamageMultiplier(boolean planted, MasteryTier)`; `BreathOfFireHandler.isActive(ServerPlayer)`

- [ ] **Step 1: Write the failing test**

```java
package com.avatarbending.core.fire;

import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FirePassivesTest {
    @Test
    void plantedFormHitsHarderThanSprinting() {
        assertTrue(FirePassives.formMultiplier(true) > FirePassives.formMultiplier(false));
    }

    @Test
    void blueFireIsMasterOnly() {
        assertFalse(FirePassives.blueFireUnlocked(MasteryTier.NOVICE));
        assertFalse(FirePassives.blueFireUnlocked(MasteryTier.ADEPT));
        assertTrue(FirePassives.blueFireUnlocked(MasteryTier.MASTER));
    }

    @Test
    void totalMultiplierStacksFormAndBlueFire() {
        float plantedMaster = FirePassives.totalDamageMultiplier(true, MasteryTier.MASTER);
        float expected = FirePassives.PLANTED_FORM_BONUS * FirePassives.BLUE_FIRE_BONUS;
        assertEquals(expected, plantedMaster, 0.001f);
    }

    @Test
    void totalMultiplierSkipsBlueFireBelowMaster() {
        float plantedAdept = FirePassives.totalDamageMultiplier(true, MasteryTier.ADEPT);
        assertEquals(FirePassives.PLANTED_FORM_BONUS, plantedAdept, 0.001f);
    }
}
```

- [ ] **Step 2: Run it to make sure it fails**

Run: `./gradlew test --tests '*FirePassivesTest*' --console=plain`
Expected: FAIL — cannot find symbol `FirePassives`.

- [ ] **Step 3: Implement `FirePassives`**

```java
package com.avatarbending.core.fire;

import com.avatarbending.core.MasteryTier;

/**
 * Fire's pure passive damage scalars — Fire spec passives table: "proper form" and "blue
 * fire". Solar attunement's sun-height scalar lives in FireChiConditions, next to the chi math
 * it shares a sun-height input with. No Minecraft types, so this is unit testable.
 */
public final class FirePassives {
    public static final float PLANTED_FORM_BONUS = 1.25f;
    public static final float SPRINTING_FORM_PENALTY = 0.8f;
    public static final float BLUE_FIRE_BONUS = 1.3f;

    private FirePassives() {}

    /** Canon: strong stances at 90/180/45-degree angles. Planted beats mid-sprint. */
    public static float formMultiplier(boolean planted) {
        return planted ? PLANTED_FORM_BONUS : SPRINTING_FORM_PENALTY;
    }

    /** Canon: blue fire is attributed to prodigious skill — it unlocks only at full mastery. */
    public static boolean blueFireUnlocked(MasteryTier tier) {
        return tier == MasteryTier.MASTER;
    }

    public static float totalDamageMultiplier(boolean planted, MasteryTier tier) {
        float total = formMultiplier(planted);
        if (blueFireUnlocked(tier)) total *= BLUE_FIRE_BONUS;
        return total;
    }
}
```

- [ ] **Step 4: Run the tests**

Run: `./gradlew test --tests '*FirePassivesTest*' --console=plain`
Expected: PASS, 4 tests.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/avatarbending/core/fire/FirePassives.java src/test/java/com/avatarbending/core/fire/FirePassivesTest.java
git commit -m "feat(core): add FirePassives proper-form and blue-fire damage scalars"
```

- [ ] **Step 6: Implement `BreathOfFireHandler`**

```java
package com.avatarbending.core.fire;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Fire spec passive "Breath of Fire" — Zuko surviving the North Pole, the Boiling Rock's
 * coolers. Body warming that negates the cold/wet chi penalty (FireChiSampler reads isActive())
 * and resists freezing outright by clearing vanilla's freeze-tick counter every tick. Any
 * awakened firebender has this — it is not a separately learned ability.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class BreathOfFireHandler {
    private BreathOfFireHandler() {}

    public static boolean isActive(ServerPlayer player) {
        return BenderData.of(player)
                .map(data -> data.state().getElement() == Element.FIRE)
                .orElse(false);
    }

    @SubscribeEvent
    public static void resistFreezing(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer player)) return;
        if (isActive(player) && player.getTicksFrozen() > 0) {
            player.setTicksFrozen(0);
        }
    }
}
```

- [ ] **Step 7: Build**

Run: `./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 8: Verify in game**

Run: `./gradlew runClient`. `/bending awaken fire`, then stand in powder snow. The freeze
overlay/screen tint must never build up while you remain a firebender; a non-bender standing in
the same spot freezes normally.

- [ ] **Step 9: Commit**

```bash
git add src/main/java/com/avatarbending/core/fire/BreathOfFireHandler.java
git commit -m "feat(core): add Breath of Fire passive negating cold and freezing"
```

---

### Task 4: `FireChiConditions`, `SolarEclipseSchedule` and `FireChiSampler`

Fire spec chi conditions table, verbatim: stronger by day (peak at noon), in hot/dry biomes,
near lava or fire, in the Nether; weaker by night, in rain or snow, in cold biomes, standing in
water, at a full moon; **negated during a solar eclipse**.

**Design note, declared explicitly per master spec section 4's deviation rule:** vanilla
Minecraft has no solar eclipse event. `SolarEclipseSchedule` defines one as a deterministic
day-count schedule (a rare periodic in-game event) rather than inventing a bending technique —
the deviation is in the calendar, not in what fire does.

**Files:**
- Create: `src/main/java/com/avatarbending/core/fire/FireChiConditions.java`
- Create: `src/main/java/com/avatarbending/core/fire/SolarEclipseSchedule.java`
- Create: `src/main/java/com/avatarbending/core/fire/FireChiSampler.java`
- Modify: `src/main/java/com/avatarbending/core/BenderCapability.java`
- Test: `src/test/java/com/avatarbending/core/fire/FireChiConditionsTest.java`
- Test: `src/test/java/com/avatarbending/core/fire/SolarEclipseScheduleTest.java`

**Interfaces:**
- Consumes: `ChiPool.tick(float, float)`, `BreathOfFireHandler.isActive`
- Produces: `FireChiConditions.Inputs` record, `FireChiConditions.multiplier(Inputs)`,
  `FireChiConditions.solarDamageMultiplier(float sunHeight, boolean eclipse)`;
  `SolarEclipseSchedule.isEclipseDay(long dayCount)`;
  `FireChiSampler.tick(ServerPlayer, ChiPool, int ticksElapsed)`, `sunHeight(ServerLevel)`, `isEclipseNow(ServerLevel)`

- [ ] **Step 1: Write the failing tests**

```java
package com.avatarbending.core.fire;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FireChiConditionsTest {
    private static FireChiConditions.Inputs baseline(float sunHeight) {
        return new FireChiConditions.Inputs(sunHeight, false, false, false, false,
                false, false, false, false, false, false);
    }

    @Test
    void peakNoonWithNoOtherFactorsIsAboveBaseline() {
        assertEquals(1.5f, FireChiConditions.multiplier(baseline(1f)), 0.001f);
    }

    @Test
    void midnightWithNoOtherFactorsIsBelowBaseline() {
        assertEquals(0.5f, FireChiConditions.multiplier(baseline(-1f)), 0.001f);
    }

    @Test
    void eclipseNegatesEverythingRegardlessOfOtherBonuses() {
        var inputs = new FireChiConditions.Inputs(1f, true, false, true, true,
                false, false, false, false, true, false);
        assertEquals(0f, FireChiConditions.multiplier(inputs), 0.001f);
    }

    @Test
    void netherStacksWithDaytimeBonus() {
        var noonOnly = baseline(1f);
        var noonInNether = new FireChiConditions.Inputs(1f, false, false, false, true,
                false, false, false, false, false, false);
        assertTrue(FireChiConditions.multiplier(noonInNether) > FireChiConditions.multiplier(noonOnly));
    }

    @Test
    void rainReducesTheMultiplier() {
        var dry = baseline(0f);
        var raining = new FireChiConditions.Inputs(0f, false, false, false, false,
                true, false, false, false, false, false);
        assertTrue(FireChiConditions.multiplier(raining) < FireChiConditions.multiplier(dry));
    }

    @Test
    void breathOfFireNegatesTheRainPenaltyButNotTheNightPenalty() {
        var rainingWithPassive = new FireChiConditions.Inputs(-1f, false, false, false, false,
                true, false, false, false, false, true);
        var nightDryWithPassive = new FireChiConditions.Inputs(-1f, false, false, false, false,
                false, false, false, false, false, true);
        assertEquals(FireChiConditions.multiplier(nightDryWithPassive),
                FireChiConditions.multiplier(rainingWithPassive), 0.001f);
        assertTrue(FireChiConditions.multiplier(rainingWithPassive) < 1.5f);
    }

    @Test
    void resultNeverGoesBelowTheFloor() {
        var everythingBad = new FireChiConditions.Inputs(-1f, false, true, false, false,
                true, true, true, true, false, false);
        assertEquals(FireChiConditions.MIN_MULTIPLIER,
                FireChiConditions.multiplier(everythingBad), 0.001f);
    }

    @Test
    void resultNeverExceedsTheCeiling() {
        var everythingGood = new FireChiConditions.Inputs(1f, true, false, true, true,
                false, false, false, false, false, false);
        assertTrue(FireChiConditions.multiplier(everythingGood) <= FireChiConditions.MAX_MULTIPLIER);
    }

    @Test
    void solarDamageMultiplierIsZeroDuringEclipse() {
        assertEquals(0f, FireChiConditions.solarDamageMultiplier(1f, true), 0.001f);
    }

    @Test
    void solarDamageMultiplierScalesWithSunHeight() {
        assertTrue(FireChiConditions.solarDamageMultiplier(1f, false)
                > FireChiConditions.solarDamageMultiplier(-1f, false));
    }
}
```

```java
package com.avatarbending.core.fire;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SolarEclipseScheduleTest {
    @Test
    void dayZeroIsAnEclipseDay() {
        assertTrue(SolarEclipseSchedule.isEclipseDay(0L));
    }

    @Test
    void oneFullPeriodLaterIsAlsoAnEclipseDay() {
        assertTrue(SolarEclipseSchedule.isEclipseDay(SolarEclipseSchedule.ECLIPSE_PERIOD_DAYS));
    }

    @Test
    void aDayInTheMiddleOfThePeriodIsNot() {
        assertFalse(SolarEclipseSchedule.isEclipseDay(SolarEclipseSchedule.ECLIPSE_PERIOD_DAYS / 2));
    }

    @Test
    void negativeDayCountsAreHandledWithoutThrowing() {
        assertDoesNotThrow(() -> SolarEclipseSchedule.isEclipseDay(-1L));
    }
}
```

- [ ] **Step 2: Run them to make sure they fail**

Run: `./gradlew test --tests '*FireChiConditionsTest*' --tests '*SolarEclipseScheduleTest*' --console=plain`
Expected: FAIL — cannot find symbol `FireChiConditions` / `SolarEclipseSchedule`.

- [ ] **Step 3: Implement `FireChiConditions`**

```java
package com.avatarbending.core.fire;

/**
 * Fire's chi multiplier — Fire spec chi conditions: stronger by day (peak at noon), in hot/dry
 * biomes, near lava or fire, in the Nether; weaker by night, in rain or snow, in cold biomes,
 * standing in water, at a full moon; negated during a solar eclipse. Pure logic: no Minecraft
 * types, so it is unit testable — FireChiSampler gathers these booleans from the world.
 */
public final class FireChiConditions {
    public static final float MIN_MULTIPLIER = 0.05f;
    public static final float MAX_MULTIPLIER = 3.0f;

    private FireChiConditions() {}

    /** @param sunHeight -1 (midnight) to 1 (solar noon). */
    public record Inputs(float sunHeight, boolean hotBiome, boolean coldBiome,
                          boolean nearFireOrLava, boolean isNether, boolean isRaining,
                          boolean isSnowing, boolean inWater, boolean isFullMoon,
                          boolean isSolarEclipse, boolean breathOfFireActive) {}

    public static float multiplier(Inputs in) {
        if (in.isSolarEclipse()) return 0f;

        float m = 1f + 0.5f * clamp(in.sunHeight(), -1f, 1f);

        if (in.hotBiome()) m += 0.3f;
        if (in.coldBiome() && !in.breathOfFireActive()) m -= 0.3f;
        if (in.nearFireOrLava()) m += 0.25f;
        if (in.isNether()) m += 0.5f;
        if (in.isRaining() && !in.breathOfFireActive()) m -= 0.3f;
        if (in.isSnowing() && !in.breathOfFireActive()) m -= 0.3f;
        if (in.inWater() && !in.breathOfFireActive()) m -= 0.4f;
        if (in.isFullMoon()) m -= 0.3f;

        return clamp(m, MIN_MULTIPLIER, MAX_MULTIPLIER);
    }

    /** Solar attunement's damage-side scalar: "chi and damage scale with sun height; zero during a solar eclipse." */
    public static float solarDamageMultiplier(float sunHeight, boolean isSolarEclipse) {
        if (isSolarEclipse) return 0f;
        return 1f + 0.25f * clamp(sunHeight, -1f, 1f);
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }
}
```

- [ ] **Step 4: Implement `SolarEclipseSchedule`**

```java
package com.avatarbending.core.fire;

/**
 * Minecraft has no native solar eclipse event, so this mod defines one as a deterministic
 * day-count schedule — a declared deviation per master spec section 4, not an invented bending
 * technique. A solar eclipse lasts one full in-game day every ECLIPSE_PERIOD_DAYS days.
 */
public final class SolarEclipseSchedule {
    public static final long ECLIPSE_PERIOD_DAYS = 100L;

    private SolarEclipseSchedule() {}

    public static boolean isEclipseDay(long dayCount) {
        return Math.floorMod(dayCount, ECLIPSE_PERIOD_DAYS) == 0L;
    }
}
```

- [ ] **Step 5: Run the tests**

Run: `./gradlew test --tests '*FireChiConditionsTest*' --tests '*SolarEclipseScheduleTest*' --console=plain`
Expected: PASS, 14 tests (10 + 4).

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/avatarbending/core/fire/FireChiConditions.java src/main/java/com/avatarbending/core/fire/SolarEclipseSchedule.java src/test/java/com/avatarbending/core/fire
git commit -m "feat(core): add FireChiConditions and the solar eclipse schedule"
```

- [ ] **Step 7: Implement `FireChiSampler`**

```java
package com.avatarbending.core.fire;

import com.avatarbending.core.ChiPool;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraftforge.common.Tags;

/**
 * Gathers the world state FireChiConditions needs and feeds the result into a player's
 * ChiPool.tick(). The only place fire's chi conditions touch Minecraft types; FireDamage
 * reuses sunHeight() and isEclipseNow() so the two calculations never drift apart.
 */
public final class FireChiSampler {
    private static final int SCAN_RADIUS = 3;
    private static final float BASE_REGEN_PER_TICK = 0.2f;

    private FireChiSampler() {}

    public static void tick(ServerPlayer player, ChiPool chi, int ticksElapsed) {
        chi.tick(BASE_REGEN_PER_TICK * ticksElapsed, multiplierFor(player));
    }

    public static float multiplierFor(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos pos = player.blockPosition();
        boolean snowWeather = level.isRaining() && coldEnoughToSnow(level, pos);

        FireChiConditions.Inputs inputs = new FireChiConditions.Inputs(
                sunHeight(level),
                level.getBiome(pos).is(Tags.Biomes.IS_HOT),
                level.getBiome(pos).is(Tags.Biomes.IS_COLD),
                nearFireOrLava(level, pos),
                level.dimension() == Level.NETHER,
                level.isRaining() && !snowWeather,
                snowWeather,
                player.isInWater(),
                level.getMoonPhase() == 0,
                isEclipseNow(level),
                BreathOfFireHandler.isActive(player));

        return FireChiConditions.multiplier(inputs);
    }

    public static float sunHeight(ServerLevel level) {
        float timeOfDay = (level.getDayTime() % 24000L) / 24000f;
        return (float) Math.cos((timeOfDay - 0.25f) * (Math.PI * 2));
    }

    public static boolean isEclipseNow(ServerLevel level) {
        return SolarEclipseSchedule.isEclipseDay(level.getDayTime() / 24000L);
    }

    private static boolean nearFireOrLava(ServerLevel level, BlockPos center) {
        for (BlockPos pos : BlockPos.betweenClosed(
                center.offset(-SCAN_RADIUS, -SCAN_RADIUS, -SCAN_RADIUS),
                center.offset(SCAN_RADIUS, SCAN_RADIUS, SCAN_RADIUS))) {
            if (level.getBlockState(pos).is(BlockTags.FIRE)) return true;
            if (level.getFluidState(pos).is(FluidTags.LAVA)) return true;
        }
        return false;
    }

    private static boolean coldEnoughToSnow(ServerLevel level, BlockPos pos) {
        Biome biome = level.getBiome(pos).value();
        return biome.coldEnoughToSnow(pos);
    }
}
```

Note the 3-block scan radius (343 positions) is throttled to once every 10 ticks by the wiring
in Step 8 below, not every tick — the 16 GB development machine constraint from the master spec
applies to chi sampling as much as it does to particles.

- [ ] **Step 8: Wire `FireChiSampler` into `BenderCapability.tickPlayer`**

Plan 1A's `tickPlayer` calls `state.chi().tick(0.25f, 1.0f)` unconditionally every tick. Replace
that one line with an element-aware, throttled version:

```java
if (!state.getElement().isBender()) return;
state.cooldowns().tick();
if (state.getElement() == com.avatarbending.core.Element.FIRE) {
    if (player.tickCount % 10 == 0) {
        com.avatarbending.core.fire.FireChiSampler.tick(player, state.chi(), 10);
    }
} else {
    state.chi().tick(0.25f, 1.0f);
}
if (player.tickCount % 20 == 0) sync(player);
```

- [ ] **Step 9: Build**

Run: `./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 10: Verify in game**

Run: `./gradlew runClient`. `/bending awaken fire`. Use `/time set noon`, spend chi down with
Fire Fists, and watch it regenerate faster than at `/time set midnight`. Stand in a river —
regeneration must visibly slow. `/time set day` then check the F3 debug screen's "Day" counter;
every 100th day (`/time set day 0` puts you on an eclipse day) chi must stop regenerating
entirely while firebending.

- [ ] **Step 11: Commit**

```bash
git add -A
git commit -m "feat(core): wire FireChiSampler into the per-tick chi regeneration"
```

---

### Task 5: `FireDamage` and `FanTheFlameHandler`

`FireDamage` bundles the three passive scalars (proper form, solar attunement, blue fire) into
one call so every ability below applies them identically instead of re-deriving the same three
numbers. `FanTheFlameHandler` is the Fire spec passive "nearby fires visibly intensify; can
pull or extinguish them" (Zuko's candles; Roku vs. Zhao).

**Files:**
- Create: `src/main/java/com/avatarbending/core/fire/FireDamage.java`
- Create: `src/main/java/com/avatarbending/core/fire/FanTheFlameHandler.java`

**Interfaces:**
- Consumes: `FirePassives`, `FireChiConditions`, `FireChiSampler.sunHeight/isEclipseNow`, `FireWorldEdit.ignite`, `BlockEditBudget`
- Produces: `FireDamage.scale(ServerPlayer, MasteryTier, float baseDamage)`; `FanTheFlameHandler` (self-registering passive tick)

- [ ] **Step 1: Implement `FireDamage`**

```java
package com.avatarbending.core.fire;

import com.avatarbending.core.MasteryTier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Applies fire's passives — proper form, solar attunement, blue fire — to a base damage value.
 * Every ability's damage goes through this rather than re-deriving the same three scalars.
 */
public final class FireDamage {
    private FireDamage() {}

    public static float scale(ServerPlayer player, MasteryTier tier, float baseDamage) {
        ServerLevel level = player.serverLevel();
        boolean planted = player.onGround() && !player.isSprinting();
        float form = FirePassives.totalDamageMultiplier(planted, tier);
        float solar = FireChiConditions.solarDamageMultiplier(
                FireChiSampler.sunHeight(level), FireChiSampler.isEclipseNow(level));
        return baseDamage * form * solar;
    }
}
```

- [ ] **Step 2: Implement `FanTheFlameHandler`**

```java
package com.avatarbending.core.fire;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.FireWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Fire spec passive "fan the flame" — Zuko's candles, Roku vs. Zhao: nearby fires visibly
 * intensify. Implemented as a real mechanic rather than a visual only: every few seconds, a
 * firebender standing near existing fire has a chance to spread it one block further than it
 * would on its own, bounded by a small per-tick budget so an idle player near a bonfire cannot
 * silently torch a forest. Extinguishing on demand is Flame Knives/Fire Breathing's job
 * (direct player intent); this passive only ever adds fire, never removes it.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class FanTheFlameHandler {
    private static final int RADIUS = 5;
    private static final int PERIOD_TICKS = 40;
    private static final int MAX_SPREAD_PER_PULSE = 2;

    private FanTheFlameHandler() {}

    @SubscribeEvent
    public static void pulse(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % PERIOD_TICKS != 0) return;

        BenderData.of(player).ifPresent(data -> {
            if (data.state().getElement() != Element.FIRE) return;
            ServerLevel level = player.serverLevel();
            BlockEditBudget budget = new BlockEditBudget(MAX_SPREAD_PER_PULSE);
            BlockPos center = player.blockPosition();

            for (BlockPos pos : BlockPos.betweenClosed(
                    center.offset(-RADIUS, -RADIUS, -RADIUS), center.offset(RADIUS, RADIUS, RADIUS))) {
                if (budget.exhausted()) return;
                if (!level.getBlockState(pos).is(BlockTags.FIRE)) continue;
                for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.values()) {
                    if (budget.exhausted()) break;
                    FireWorldEdit.ignite(level, player, pos.relative(dir), budget);
                }
            }
        });
    }
}
```

- [ ] **Step 3: Build**

Run: `./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Verify in game**

Run: `./gradlew runClient`. `/bending awaken fire`. Light a single block of vanilla fire next to
flammable planks and stand nearby — within a few seconds it must spread noticeably faster than
the same setup with a non-bender standing there. Confirm it never spreads more than 2 new fire
blocks per pulse.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/avatarbending/core/fire/FireDamage.java src/main/java/com/avatarbending/core/fire/FanTheFlameHandler.java
git commit -m "feat(core): add FireDamage passive scaling and the fan-the-flame passive"
```

---

### Task 6: Fire Stream (#2)

Canon: "fire streams / pressurized fire blast / fire missiles" — Iroh's steady open-palm
pressure. Fire spec, ability 2. `AbilityContext` has no held-duration field (Plan 1A resolves
an ability once, at release, with an accumulated `charge`), so "hold L: continuous stream"
becomes charge scaling range/width/damage of one resolved beam, exactly as `FireFists` already
does — this convention, established here, is not re-explained in later tasks. The R
"tracking" variant gets its own id and a short synchronous homing arc within one `execute()`
call, since there is no per-tick ability lifecycle to hook a multi-tick homing behavior into.

**Files:**
- Create: `src/main/java/com/avatarbending/ability/fire/FireStream.java` (contains `FireStream` and `FireStreamTrack`)
- Modify: `src/main/java/com/avatarbending/ability/Abilities.java`
- Test: `src/test/java/com/avatarbending/ability/FireStreamDefinitionTest.java`

**Interfaces:**
- Consumes: `ServerAbility`, `Targeting`, `FireWorldEdit`, `BlockEditBudget`, `FireDamage`
- Produces: `avatarbending:fire_stream`, `avatarbending:fire_stream_track`

- [ ] **Step 1: Write the failing test**

```java
package com.avatarbending.ability;

import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FireStreamDefinitionTest {
    @Test
    void bothVariantsAreRegisteredAsNoviceFireAbilities() {
        Abilities.bootstrap();
        for (String id : new String[]{"avatarbending:fire_stream", "avatarbending:fire_stream_track"}) {
            Ability a = Abilities.REGISTRY.get(id).orElseThrow();
            assertEquals(Element.FIRE, a.element());
            assertEquals(MasteryTier.NOVICE, a.requiredTier());
            assertTrue(a.chiCost() > 0f);
        }
    }
}
```

- [ ] **Step 2: Run it to make sure it fails**

Run: `./gradlew test --tests '*FireStreamDefinitionTest*' --console=plain`
Expected: FAIL — cannot find symbol `avatarbending:fire_stream` in the registry.

- [ ] **Step 3: Implement `FireStream` and `FireStreamTrack`**

```java
package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.FireWorldEdit;
import com.avatarbending.primitive.Targeting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Canon: "fire streams / pressurized fire blast" — Iroh's steady open-palm pressure. Fire spec, ability 2. */
public class FireStream implements ServerAbility {
    private static final double BASE_RANGE = 14.0;
    private static final double CHARGED_RANGE = 26.0;
    private static final float BASE_DAMAGE = 4.0f;
    private static final float CHARGED_DAMAGE = 10.0f;
    private static final int BLOCK_CAP = 6;

    @Override public String id() { return "avatarbending:fire_stream"; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.NOVICE; }
    @Override public float chiCost() { return 8f; }
    @Override public int cooldownTicks() { return 15; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float charge = Math.max(0f, Math.min(1f, ctx.charge()));
        double range = BASE_RANGE + (CHARGED_RANGE - BASE_RANGE) * charge;

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = Targeting.lookPoint(player, range);

        int steps = (int) (eye.distanceTo(end) * 2);
        BlockEditBudget budget = new BlockEditBudget(BLOCK_CAP);
        for (int i = 0; i < steps; i++) {
            Vec3 p = eye.add(look.scale(i * 0.5));
            level.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 2 + (int) (charge * 4), 0.08, 0.08, 0.08, 0.01);
            if (i % 3 == 0) FireWorldEdit.ignite(level, player, BlockPos.containing(p), budget);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.GHAST_SHOOT,
                SoundSource.PLAYERS, 1.0f, 1.6f - charge * 0.4f);

        LivingEntity target = Targeting.raycastEntity(player, range);
        if (target != null) {
            float base = BASE_DAMAGE + (CHARGED_DAMAGE - BASE_DAMAGE) * charge;
            target.hurt(level.damageSources().playerAttack(player),
                    FireDamage.scale(player, ctx.state().getTier(), base));
            target.setSecondsOnFire(4 + (int) (charge * 4));
        }
    }
}
```

Add to the same file, below `FireStream`:

```java
/** R modifier: "streams that track the target" — a short homing arc resolved in one execute() call. */
class FireStreamTrack implements ServerAbility {
    private static final int HOMING_STEPS = 20;
    private static final double STEP_LENGTH = 1.5;
    private static final double LOCK_RANGE = 20.0;
    private static final float DAMAGE = 7.0f;

    @Override public String id() { return "avatarbending:fire_stream_track"; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.NOVICE; }
    @Override public float chiCost() { return 10f; }
    @Override public int cooldownTicks() { return 30; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        LivingEntity target = Targeting.raycastEntity(player, LOCK_RANGE);

        Vec3 pos = player.getEyePosition();
        Vec3 dir = player.getLookAngle();
        for (int i = 0; i < HOMING_STEPS; i++) {
            if (target != null) {
                Vec3 toTarget = target.position().add(0, target.getBbHeight() * 0.5, 0).subtract(pos).normalize();
                dir = dir.scale(0.7).add(toTarget.scale(0.3)).normalize();
            }
            pos = pos.add(dir.scale(STEP_LENGTH));
            level.sendParticles(ParticleTypes.FLAME, pos.x, pos.y, pos.z, 3, 0.1, 0.1, 0.1, 0.01);
            if (target != null && pos.closerThan(target.position(), 1.2)) {
                target.hurt(level.damageSources().playerAttack(player),
                        FireDamage.scale(player, ctx.state().getTier(), DAMAGE));
                target.setSecondsOnFire(6);
                break;
            }
        }
        level.playSound(null, player.blockPosition(), SoundEvents.GHAST_SHOOT, SoundSource.PLAYERS, 1.0f, 1.8f);
    }
}
```

- [ ] **Step 4: Register both variants in `Abilities`**

```java
public static final FireStream FIRE_STREAM = new FireStream();
public static final FireStreamTrack FIRE_STREAM_TRACK = new FireStreamTrack();
```

and inside `bootstrap()`:

```java
REGISTRY.register(FIRE_STREAM);
REGISTRY.register(FIRE_STREAM_TRACK);
```

- [ ] **Step 5: Run the tests**

Run: `./gradlew test --tests '*FireStreamDefinitionTest*' --console=plain`
Expected: PASS, 1 test.

- [ ] **Step 6: Verify in game**

Run: `./gradlew runClient`.

```
/bending awaken fire
/bending learn "avatarbending:fire_stream"
/bending learn "avatarbending:fire_stream_track"
```

Tap **V** at a wall — a short flame beam. Hold and release — a longer, wider beam that ignites
more of what it passes over, capped at 6 blocks. Equip the tracking variant and fire at a mob
standing off-center from your aim — the beam must visibly curve toward it before impact.

- [ ] **Step 7: Build and commit**

Run: `./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL.

```bash
git add -A
git commit -m "feat(ability): add Fire Stream and its tracking variant"
```

---

### Task 7: Fireball Barrage (#3)

Canon: "fireball barrage / cloud of flame darts". Fire spec, ability 3. First ability to use
`BendingConstruct`: each bolt is a real flying entity that collides, damages once, and (R
variant) ignites where it lands.

**Files:**
- Create: `src/main/java/com/avatarbending/entity/fire/FireballConstruct.java`
- Create: `src/main/java/com/avatarbending/ability/fire/FireballBarrage.java` (contains `FireballBarrage` and `FireballBarrageScatter`)
- Modify: `src/main/java/com/avatarbending/registry/ModEntities.java`
- Modify: `src/main/java/com/avatarbending/client/ConstructRenderers.java`
- Modify: `src/main/java/com/avatarbending/ability/Abilities.java`
- Test: `src/test/java/com/avatarbending/ability/FireballBarrageDefinitionTest.java`

**Interfaces:**
- Consumes: `BendingConstruct.spawn/hitOnce/moveByDelta`, `FireWorldEdit.ignite`, `FireDamage.scale`
- Produces: `ModEntities.FIREBALL_CONSTRUCT`; `avatarbending:fireball_barrage`, `avatarbending:fireball_barrage_scatter`

- [ ] **Step 1: Write the failing test**

```java
package com.avatarbending.ability;

import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FireballBarrageDefinitionTest {
    @Test
    void bothVariantsAreRegistered() {
        Abilities.bootstrap();
        for (String id : new String[]{"avatarbending:fireball_barrage", "avatarbending:fireball_barrage_scatter"}) {
            Ability a = Abilities.REGISTRY.get(id).orElseThrow();
            assertEquals(Element.FIRE, a.element());
            assertEquals(MasteryTier.NOVICE, a.requiredTier());
        }
    }
}
```

- [ ] **Step 2: Run it to make sure it fails**

Run: `./gradlew test --tests '*FireballBarrageDefinitionTest*' --console=plain`
Expected: FAIL — cannot find symbol.

- [ ] **Step 3: Implement `FireballConstruct`**

```java
package com.avatarbending.entity.fire;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.FireWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Fireball Barrage's flying bolt — canon "fireball barrage / cloud of flame darts". Fire spec, ability 3. */
public class FireballConstruct extends BendingConstruct {
    private static final double SPEED = 1.1;
    private static final float DAMAGE = 4.0f;
    private Vec3 direction = Vec3.ZERO;
    private boolean startsFires = false;

    public FireballConstruct(EntityType<? extends FireballConstruct> type, Level level) {
        super(type, level);
    }

    public void launch(Vec3 direction, boolean startsFires) {
        this.direction = direction.normalize();
        this.startsFires = startsFires;
    }

    @Override
    protected void constructTick() {
        ServerLevel level = (ServerLevel) level();
        moveByDelta(direction.scale(SPEED));
        level.sendParticles(ParticleTypes.FLAME, getX(), getY(), getZ(), 3, 0.05, 0.05, 0.05, 0.01);

        ServerPlayer owner = owner();
        float damage = DAMAGE;
        if (owner != null) {
            MasteryTier tier = BenderData.of(owner).map(d -> d.state().getTier()).orElse(MasteryTier.NOVICE);
            damage = FireDamage.scale(owner, tier, DAMAGE);
        }

        if (!hitOnce(getBoundingBox().inflate(0.4), damage).isEmpty()) {
            discard();
            return;
        }

        if (horizontalCollision || verticalCollision) {
            if (startsFires && owner != null) {
                FireWorldEdit.ignite(level, owner, BlockPos.containing(position()), new BlockEditBudget(3));
            }
            discard();
        }
    }
}
```

- [ ] **Step 4: Implement `FireballBarrage` and `FireballBarrageScatter`**

```java
package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.entity.fire.FireballConstruct;
import com.avatarbending.registry.ModEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** Canon: "fireball barrage / cloud of flame darts". Fire spec, ability 3. */
public class FireballBarrage implements ServerAbility {
    private static final int VOLLEY_COUNT = 5;
    private static final double SPREAD = 0.12;
    private static final int LIFE_TICKS = 40;

    @Override public String id() { return "avatarbending:fireball_barrage"; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.NOVICE; }
    @Override public float chiCost() { return 9f; }
    @Override public int cooldownTicks() { return 25; }

    @Override
    public void execute(AbilityContext ctx) {
        fire(ctx, VOLLEY_COUNT, false);
    }

    static void fire(AbilityContext ctx, int count, boolean startsFires) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();

        for (int i = 0; i < count; i++) {
            Vec3 jitter = new Vec3(
                    (level.random.nextDouble() - 0.5) * SPREAD,
                    (level.random.nextDouble() - 0.5) * SPREAD,
                    (level.random.nextDouble() - 0.5) * SPREAD);
            Vec3 dir = look.add(jitter).normalize();
            FireballConstruct bolt = BendingConstruct.spawn(level, ModEntities.FIREBALL_CONSTRUCT.get(),
                    player, eye.add(dir.scale(0.6)), LIFE_TICKS);
            bolt.launch(dir, startsFires);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0f, 1.4f);
    }
}

/** R modifier: "scattering darts that start fires" — same volley, more bolts, each one ignites on landing. */
class FireballBarrageScatter implements ServerAbility {
    @Override public String id() { return "avatarbending:fireball_barrage_scatter"; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.NOVICE; }
    @Override public float chiCost() { return 11f; }
    @Override public int cooldownTicks() { return 35; }

    @Override
    public void execute(AbilityContext ctx) {
        FireballBarrage.fire(ctx, 9, true);
    }
}
```

- [ ] **Step 5: Register the entity type in `ModEntities`**

```java
public static final RegistryObject<EntityType<FireballConstruct>> FIREBALL_CONSTRUCT =
        ENTITY_TYPES.register("fireball_construct", () -> EntityType.Builder
                .<FireballConstruct>of(FireballConstruct::new, MobCategory.MISC)
                .sized(0.35f, 0.35f).clientTrackingRange(64).updateInterval(1)
                .build("fireball_construct"));
```

Add the matching imports (`com.avatarbending.entity.fire.FireballConstruct`, `net.minecraft.world.entity.EntityType`,
`net.minecraft.world.entity.MobCategory`, `net.minecraftforge.registries.RegistryObject`).

- [ ] **Step 6: Register the renderer**

In `ConstructRenderers.register`:

```java
event.registerEntityRenderer(ModEntities.FIREBALL_CONSTRUCT.get(), NoopRenderer::new);
```

- [ ] **Step 7: Register both abilities in `Abilities`**

```java
public static final FireballBarrage FIREBALL_BARRAGE = new FireballBarrage();
public static final com.avatarbending.ability.fire.FireballBarrageScatter FIREBALL_BARRAGE_SCATTER =
        new com.avatarbending.ability.fire.FireballBarrageScatter();
```

and in `bootstrap()`:

```java
REGISTRY.register(FIREBALL_BARRAGE);
REGISTRY.register(FIREBALL_BARRAGE_SCATTER);
```

- [ ] **Step 8: Run the tests, build, verify in game**

Run: `./gradlew test --tests '*FireballBarrageDefinitionTest*' --console=plain` — PASS, 1 test.
Run: `./gradlew build --console=plain` — BUILD SUCCESSFUL.

`./gradlew runClient`:

```
/bending awaken fire
/bending learn "avatarbending:fireball_barrage"
/bending learn "avatarbending:fireball_barrage_scatter"
```

Tap **V** at a mob — five small bolts fly out with a slight spread and each one that connects
damages once and disappears. Switch to the scatter variant and fire at a wooden structure —
the bolts that miss and hit blocks must ignite them.

- [ ] **Step 9: Commit**

```bash
git add -A
git commit -m "feat(ability): add Fireball Barrage on the new BendingConstruct entity"
```

---

### Task 8: Flame Knives (#4)

Canon: "flame knives / finger flame jet / heat metal" — knife-hand guard, short slashing arcs;
Korra cutting Tenzin's chains. Fire spec, ability 4. Three inputs: L melee, R a blowtorch beam
that melts metal, shift heats an object by touch. `FireWorldEdit` gains one new helper here
(`meltMetal`), added the same way `ModEntities` and `ConstructRenderers` already grow
incrementally task to task.

**Files:**
- Modify: `src/main/java/com/avatarbending/primitive/FireWorldEdit.java`
- Create: `src/main/java/com/avatarbending/ability/fire/FlameKnives.java` (contains `FlameKnives`, `FlameKnivesBlowtorch`, `FlameKnivesHeatTouch`)
- Modify: `src/main/java/com/avatarbending/ability/Abilities.java`
- Test: `src/test/java/com/avatarbending/ability/FlameKnivesDefinitionTest.java`

**Interfaces:**
- Consumes: `Targeting.raycastEntity/lookPoint`, `FireDamage.scale`, `FireWorldEdit.heatTransform`
- Produces: `FireWorldEdit.meltMetal`; `avatarbending:flame_knives`, `avatarbending:flame_knives_blowtorch`, `avatarbending:flame_knives_heat_touch`

- [ ] **Step 1: Write the failing test**

```java
package com.avatarbending.ability;

import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FlameKnivesDefinitionTest {
    @Test
    void allThreeVariantsAreRegistered() {
        Abilities.bootstrap();
        for (String id : new String[]{"avatarbending:flame_knives",
                "avatarbending:flame_knives_blowtorch", "avatarbending:flame_knives_heat_touch"}) {
            Ability a = Abilities.REGISTRY.get(id).orElseThrow();
            assertEquals(Element.FIRE, a.element());
            assertEquals(MasteryTier.NOVICE, a.requiredTier());
        }
    }
}
```

- [ ] **Step 2: Run it to make sure it fails**

Run: `./gradlew test --tests '*FlameKnivesDefinitionTest*' --console=plain`
Expected: FAIL — cannot find symbol.

- [ ] **Step 3: Add `meltMetal` to `FireWorldEdit`**

Add near `heatTransform`:

```java
private static final java.util.Set<net.minecraft.world.level.block.Block> MELTABLE_METAL = java.util.Set.of(
        Blocks.IRON_BARS, Blocks.IRON_DOOR, Blocks.IRON_TRAPDOOR, Blocks.CHAIN, Blocks.LANTERN);

/** "Heat metal" — Korra cutting Tenzin's chains. Melts through thin metal fixtures; never armor or ore. */
public static boolean meltMetal(ServerLevel level, ServerPlayer actor, BlockPos pos, BlockEditBudget budget) {
    if (!MELTABLE_METAL.contains(level.getBlockState(pos).getBlock())) return false;
    return breakBlock(level, actor, pos, budget);
}
```

- [ ] **Step 4: Implement `FlameKnives`, `FlameKnivesBlowtorch` and `FlameKnivesHeatTouch`**

```java
package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.FireWorldEdit;
import com.avatarbending.primitive.Targeting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Canon: "flame knives" — knife-hand guard, short slashing arcs. Fire spec, ability 4. */
public class FlameKnives implements ServerAbility {
    private static final double RANGE = 3.5;
    private static final float DAMAGE = 5.0f;

    @Override public String id() { return "avatarbending:flame_knives"; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.NOVICE; }
    @Override public float chiCost() { return 5f; }
    @Override public int cooldownTicks() { return 6; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        LivingEntity target = Targeting.raycastEntity(player, RANGE);
        level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.7f, 1.8f);
        Vec3 hand = player.getEyePosition().add(player.getLookAngle().scale(1.2));
        level.sendParticles(ParticleTypes.FLAME, hand.x, hand.y, hand.z, 8, 0.2, 0.2, 0.2, 0.02);

        if (target != null) {
            target.hurt(level.damageSources().playerAttack(player),
                    FireDamage.scale(player, ctx.state().getTier(), DAMAGE));
            target.setSecondsOnFire(3);
        }
    }
}

/** R modifier: "blowtorch beam that melts metal". */
class FlameKnivesBlowtorch implements ServerAbility {
    private static final double RANGE = 10.0;

    @Override public String id() { return "avatarbending:flame_knives_blowtorch"; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.NOVICE; }
    @Override public float chiCost() { return 7f; }
    @Override public int cooldownTicks() { return 20; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        BlockEditBudget budget = new BlockEditBudget(8);

        int steps = (int) RANGE * 2;
        for (int i = 0; i < steps; i++) {
            Vec3 p = eye.add(look.scale(i * 0.5));
            level.sendParticles(ParticleTypes.LAVA, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0.0);
            FireWorldEdit.meltMetal(level, player, BlockPos.containing(p), budget);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.LAVA_AMBIENT, SoundSource.PLAYERS, 0.6f, 1.5f);
    }
}

/** Shift modifier: "heat an object by touch" — heat control applied at melee range. */
class FlameKnivesHeatTouch implements ServerAbility {
    private static final double RANGE = 2.5;

    @Override public String id() { return "avatarbending:flame_knives_heat_touch"; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.NOVICE; }
    @Override public float chiCost() { return 4f; }
    @Override public int cooldownTicks() { return 10; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        BlockPos pos = BlockPos.containing(Targeting.lookPoint(player, RANGE));
        boolean changed = FireWorldEdit.heatTransform(level, player, pos, new BlockEditBudget(1));
        if (changed) {
            level.sendParticles(ParticleTypes.LAVA, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    10, 0.3, 0.3, 0.3, 0.02);
            level.playSound(null, pos, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS, 0.8f, 1.0f);
        }
    }
}
```

- [ ] **Step 5: Register all three in `Abilities`**

```java
public static final FlameKnives FLAME_KNIVES = new FlameKnives();
public static final com.avatarbending.ability.fire.FlameKnivesBlowtorch FLAME_KNIVES_BLOWTORCH =
        new com.avatarbending.ability.fire.FlameKnivesBlowtorch();
public static final com.avatarbending.ability.fire.FlameKnivesHeatTouch FLAME_KNIVES_HEAT_TOUCH =
        new com.avatarbending.ability.fire.FlameKnivesHeatTouch();
```

and in `bootstrap()`:

```java
REGISTRY.register(FLAME_KNIVES);
REGISTRY.register(FLAME_KNIVES_BLOWTORCH);
REGISTRY.register(FLAME_KNIVES_HEAT_TOUCH);
```

- [ ] **Step 6: Run the tests, build, verify in game**

Run: `./gradlew test --tests '*FlameKnivesDefinitionTest*' --console=plain` — PASS, 1 test.
Run: `./gradlew build --console=plain` — BUILD SUCCESSFUL.

`./gradlew runClient`: learn all three ids. Melee a mob up close — quick low-cooldown hits.
Aim the blowtorch at an iron door or iron bars — it must break within a couple of seconds.
Look at a sand block from 2 blocks away and use the heat-touch variant — it must turn to glass.

- [ ] **Step 7: Commit**

```bash
git add -A
git commit -m "feat(ability): add Flame Knives with blowtorch and heat-touch variants"
```

---

### Task 9: Blazing Ring (#5)

Canon: "blazing rings and arcs / ring of flames" — full 360-degree low sweeping kick; the R
variant is the Sun Warriors' suspended burning circle. Fire spec, ability 5, still Novice tier
for both variants (the scroll teaches the technique; R is a modifier of the same technique, not
a separate unlock). The R variant is this plan's second `BendingConstruct` user.

**Files:**
- Create: `src/main/java/com/avatarbending/entity/fire/BlazingRingConstruct.java`
- Create: `src/main/java/com/avatarbending/ability/fire/BlazingRing.java` (contains `BlazingRing` and `BlazingRingSunWarrior`)
- Modify: `src/main/java/com/avatarbending/registry/ModEntities.java`
- Modify: `src/main/java/com/avatarbending/client/ConstructRenderers.java`
- Modify: `src/main/java/com/avatarbending/ability/Abilities.java`
- Test: `src/test/java/com/avatarbending/ability/BlazingRingDefinitionTest.java`

**Interfaces:**
- Consumes: `BendingConstruct.hitOnce/spawn`, `FireWorldEdit.ignite`, `FireDamage.scale`, `Targeting.lookPoint`
- Produces: `ModEntities.BLAZING_RING_CONSTRUCT`; `avatarbending:blazing_ring`, `avatarbending:blazing_ring_sun_warrior`

- [ ] **Step 1: Write the failing test**

```java
package com.avatarbending.ability;

import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BlazingRingDefinitionTest {
    @Test
    void bothVariantsAreRegisteredAtNoviceTier() {
        Abilities.bootstrap();
        for (String id : new String[]{"avatarbending:blazing_ring", "avatarbending:blazing_ring_sun_warrior"}) {
            Ability a = Abilities.REGISTRY.get(id).orElseThrow();
            assertEquals(Element.FIRE, a.element());
            assertEquals(MasteryTier.NOVICE, a.requiredTier());
        }
    }
}
```

- [ ] **Step 2: Run it to make sure it fails**

Run: `./gradlew test --tests '*BlazingRingDefinitionTest*' --console=plain`
Expected: FAIL — cannot find symbol.

- [ ] **Step 3: Implement `BlazingRingConstruct`**

```java
package com.avatarbending.entity.fire;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.entity.BendingConstruct;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Blazing Ring's R modifier — canon "Sun Warrior suspended burning circle". Fire spec, ability 5. */
public class BlazingRingConstruct extends BendingConstruct {
    private static final double RING_RADIUS = 2.2;
    private static final int SAMPLE_POINTS = 12;
    private static final float DAMAGE = 3.0f;

    public BlazingRingConstruct(EntityType<? extends BlazingRingConstruct> type, Level level) {
        super(type, level);
    }

    @Override
    protected void constructTick() {
        ServerLevel level = (ServerLevel) level();
        ServerPlayer owner = owner();
        float damage = DAMAGE;
        if (owner != null) {
            MasteryTier tier = BenderData.of(owner).map(d -> d.state().getTier()).orElse(MasteryTier.NOVICE);
            damage = FireDamage.scale(owner, tier, DAMAGE);
        }

        for (int i = 0; i < SAMPLE_POINTS; i++) {
            double angle = (Math.PI * 2 * i) / SAMPLE_POINTS;
            double px = getX() + Math.cos(angle) * RING_RADIUS;
            double pz = getZ() + Math.sin(angle) * RING_RADIUS;
            level.sendParticles(ParticleTypes.FLAME, px, getY(), pz, 1, 0.02, 0.02, 0.02, 0.0);
            AABB point = new AABB(px - 0.4, getY() - 0.4, pz - 0.4, px + 0.4, getY() + 0.4, pz + 0.4);
            for (LivingEntity target : hitOnce(point, damage)) {
                Vec3 away = target.position().subtract(getX(), getY(), getZ()).normalize();
                target.setDeltaMovement(target.getDeltaMovement().add(away.x * 0.4, 0.3, away.z * 0.4));
            }
        }
    }
}
```

- [ ] **Step 4: Implement `BlazingRing` and `BlazingRingSunWarrior`**

```java
package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.FireWorldEdit;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Canon: "blazing rings and arcs / ring of flames" — a full 360-degree low sweeping kick. Fire spec, ability 5. */
public class BlazingRing implements ServerAbility {
    private static final double RADIUS = 3.5;
    private static final float DAMAGE = 5.0f;
    private static final int RING_BLOCKS = 16;

    @Override public String id() { return "avatarbending:blazing_ring"; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.NOVICE; }
    @Override public float chiCost() { return 10f; }
    @Override public int cooldownTicks() { return 30; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        Vec3 center = player.position();
        BlockEditBudget budget = new BlockEditBudget(6);

        AABB area = new AABB(center.x - RADIUS, center.y - 1, center.z - RADIUS,
                center.x + RADIUS, center.y + 2, center.z + RADIUS);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                e -> e.isAlive() && e != player && e.distanceToSqr(center) <= RADIUS * RADIUS)) {
            target.hurt(level.damageSources().playerAttack(player),
                    FireDamage.scale(player, ctx.state().getTier(), DAMAGE));
            Vec3 away = target.position().subtract(center).normalize();
            target.setDeltaMovement(target.getDeltaMovement().add(away.x * 0.6, 0.4, away.z * 0.6));
        }

        for (int i = 0; i < RING_BLOCKS; i++) {
            double angle = (Math.PI * 2 * i) / RING_BLOCKS;
            BlockPos pos = BlockPos.containing(center.x + Math.cos(angle) * RADIUS, center.y,
                    center.z + Math.sin(angle) * RADIUS);
            level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5,
                    3, 0.05, 0.05, 0.05, 0.01);
            FireWorldEdit.ignite(level, player, pos.below(), budget);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.7f, 0.7f);
    }
}

/** R modifier: canon "Sun Warrior suspended burning circle" — a persisting hazard, not an instant sweep. */
class BlazingRingSunWarrior implements ServerAbility {
    private static final int LIFE_TICKS = 100;

    @Override public String id() { return "avatarbending:blazing_ring_sun_warrior"; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.NOVICE; }
    @Override public float chiCost() { return 14f; }
    @Override public int cooldownTicks() { return 60; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        Vec3 spot = Targeting.lookPoint(player, 6.0).add(0, 1.0, 0);
        BendingConstruct.spawn(level, ModEntities.BLAZING_RING_CONSTRUCT.get(), player, spot, LIFE_TICKS);
        level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_AMBIENT, SoundSource.PLAYERS, 1.0f, 0.6f);
    }
}
```

- [ ] **Step 5: Register the entity type in `ModEntities`**

```java
public static final RegistryObject<EntityType<BlazingRingConstruct>> BLAZING_RING_CONSTRUCT =
        ENTITY_TYPES.register("blazing_ring_construct", () -> EntityType.Builder
                .<BlazingRingConstruct>of(BlazingRingConstruct::new, MobCategory.MISC)
                .sized(3.0f, 0.5f).clientTrackingRange(64).updateInterval(5)
                .build("blazing_ring_construct"));
```

- [ ] **Step 6: Register the renderer**

```java
event.registerEntityRenderer(ModEntities.BLAZING_RING_CONSTRUCT.get(), NoopRenderer::new);
```

- [ ] **Step 7: Register both abilities in `Abilities`, run tests, build, verify, commit**

```java
public static final BlazingRing BLAZING_RING = new BlazingRing();
public static final com.avatarbending.ability.fire.BlazingRingSunWarrior BLAZING_RING_SUN_WARRIOR =
        new com.avatarbending.ability.fire.BlazingRingSunWarrior();
```

```java
REGISTRY.register(BLAZING_RING);
REGISTRY.register(BLAZING_RING_SUN_WARRIOR);
```

Run: `./gradlew test --tests '*BlazingRingDefinitionTest*' --console=plain` — PASS, 1 test.
Run: `./gradlew build --console=plain` — BUILD SUCCESSFUL.

`./gradlew runClient`: surround yourself with a few mobs and use **V** — all in range take damage
and are knocked outward, and a ring of fire ignites the ground under them. Equip the R variant
and use it facing an open area — a burning ring must hang in the air where you were looking and
persist for several seconds, damaging anything that touches it once.

```bash
git add -A
git commit -m "feat(ability): add Blazing Ring with the Sun Warrior suspended circle variant"
```

---

### Task 10: Fire Whip (#6)

Canon: "fire whip / fire lashes / fire ribbon" — big circular arc from the shoulder, torso
whipping through; Zuko countering Katara's water whip in Ba Sing Se. Fire spec, ability 6,
Adept tier. L is a semi-tactile lash that grabs and pulls; charge extends its reach; R fires
several lashes at once, blanketing an area, and does not pull (multiple simultaneous grapples
would fight each other).

**Files:**
- Create: `src/main/java/com/avatarbending/entity/fire/FireWhipConstruct.java`
- Create: `src/main/java/com/avatarbending/ability/fire/FireWhip.java` (contains `FireWhip` and `FireWhipBarrage`)
- Modify: `src/main/java/com/avatarbending/registry/ModEntities.java`
- Modify: `src/main/java/com/avatarbending/client/ConstructRenderers.java`
- Modify: `src/main/java/com/avatarbending/ability/Abilities.java`
- Test: `src/test/java/com/avatarbending/ability/FireWhipDefinitionTest.java`

**Interfaces:**
- Consumes: `BendingConstruct.hitOnce/spawn`, `FireDamage.scale`, `Targeting.lookPoint`
- Produces: `ModEntities.FIRE_WHIP_CONSTRUCT`; `avatarbending:fire_whip`, `avatarbending:fire_whip_barrage`

- [ ] **Step 1: Write the failing test**

```java
package com.avatarbending.ability;

import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FireWhipDefinitionTest {
    @Test
    void bothVariantsAreRegisteredAtAdeptTier() {
        Abilities.bootstrap();
        for (String id : new String[]{"avatarbending:fire_whip", "avatarbending:fire_whip_barrage"}) {
            Ability a = Abilities.REGISTRY.get(id).orElseThrow();
            assertEquals(Element.FIRE, a.element());
            assertEquals(MasteryTier.ADEPT, a.requiredTier());
        }
    }
}
```

- [ ] **Step 2: Run it to make sure it fails**

Run: `./gradlew test --tests '*FireWhipDefinitionTest*' --console=plain`
Expected: FAIL — cannot find symbol.

- [ ] **Step 3: Implement `FireWhipConstruct`**

```java
package com.avatarbending.entity.fire;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.entity.BendingConstruct;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Fire Whip's reaching lash — canon "fire whip / fire lashes / fire ribbon". Fire spec, ability 6. */
public class FireWhipConstruct extends BendingConstruct {
    private static final float DAMAGE = 4.0f;
    private static final int SEGMENTS = 10;
    private Vec3 tip = Vec3.ZERO;
    private boolean pulls = true;

    public FireWhipConstruct(EntityType<? extends FireWhipConstruct> type, Level level) {
        super(type, level);
    }

    public void aim(Vec3 tip, boolean pulls) {
        this.tip = tip;
        this.pulls = pulls;
    }

    @Override
    protected void constructTick() {
        ServerLevel level = (ServerLevel) level();
        ServerPlayer owner = owner();
        if (owner == null) { discard(); return; }

        Vec3 base = owner.getEyePosition();
        for (int i = 1; i <= SEGMENTS; i++) {
            Vec3 p = base.lerp(tip, i / (double) SEGMENTS);
            level.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 2, 0.03, 0.03, 0.03, 0.0);
        }

        MasteryTier tier = BenderData.of(owner).map(d -> d.state().getTier()).orElse(MasteryTier.NOVICE);
        float damage = FireDamage.scale(owner, tier, DAMAGE);
        AABB reach = new AABB(base, tip).inflate(0.6);
        for (LivingEntity target : hitOnce(reach, damage)) {
            if (pulls) {
                Vec3 toOwner = base.subtract(target.position()).normalize();
                target.setDeltaMovement(target.getDeltaMovement().add(toOwner.x * 0.5, 0.1, toOwner.z * 0.5));
            }
        }
    }
}
```

- [ ] **Step 4: Implement `FireWhip` and `FireWhipBarrage`**

```java
package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.entity.fire.FireWhipConstruct;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.ModEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** Canon: "fire whip / fire lashes / fire ribbon" — big circular arc, torso whipping through. Fire spec, ability 6. */
public class FireWhip implements ServerAbility {
    private static final double BASE_REACH = 6.0;
    private static final double CHARGED_REACH = 12.0;
    private static final int LIFE_TICKS = 8;

    @Override public String id() { return "avatarbending:fire_whip"; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.ADEPT; }
    @Override public float chiCost() { return 9f; }
    @Override public int cooldownTicks() { return 20; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float charge = Math.max(0f, Math.min(1f, ctx.charge()));
        double reach = BASE_REACH + (CHARGED_REACH - BASE_REACH) * charge;

        FireWhipConstruct whip = BendingConstruct.spawn(level, ModEntities.FIRE_WHIP_CONSTRUCT.get(),
                player, player.getEyePosition(), LIFE_TICKS);
        whip.aim(Targeting.lookPoint(player, reach), true);
        level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.8f, 0.8f);
    }
}

/** R modifier: "multiple lashes blanketing an area" — several simultaneous, non-pulling lashes. */
class FireWhipBarrage implements ServerAbility {
    private static final int LASH_COUNT = 5;
    private static final double REACH = 8.0;
    private static final int LIFE_TICKS = 8;

    @Override public String id() { return "avatarbending:fire_whip_barrage"; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.ADEPT; }
    @Override public float chiCost() { return 15f; }
    @Override public int cooldownTicks() { return 45; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 forward = player.getLookAngle();

        for (int i = 0; i < LASH_COUNT; i++) {
            double yawOffsetDeg = (i - (LASH_COUNT - 1) / 2.0) * 18.0;
            Vec3 dir = forward.yRot((float) Math.toRadians(yawOffsetDeg));
            FireWhipConstruct whip = BendingConstruct.spawn(level, ModEntities.FIRE_WHIP_CONSTRUCT.get(),
                    player, eye, LIFE_TICKS);
            whip.aim(eye.add(dir.scale(REACH)), false);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0f, 0.6f);
    }
}
```

- [ ] **Step 5: Register the entity type in `ModEntities`**

```java
public static final RegistryObject<EntityType<FireWhipConstruct>> FIRE_WHIP_CONSTRUCT =
        ENTITY_TYPES.register("fire_whip_construct", () -> EntityType.Builder
                .<FireWhipConstruct>of(FireWhipConstruct::new, MobCategory.MISC)
                .sized(0.5f, 0.5f).clientTrackingRange(64).updateInterval(1)
                .build("fire_whip_construct"));
```

- [ ] **Step 6: Register the renderer**

```java
event.registerEntityRenderer(ModEntities.FIRE_WHIP_CONSTRUCT.get(), NoopRenderer::new);
```

- [ ] **Step 7: Register both abilities, run tests, build, verify, commit**

```java
public static final FireWhip FIRE_WHIP = new FireWhip();
public static final com.avatarbending.ability.fire.FireWhipBarrage FIRE_WHIP_BARRAGE =
        new com.avatarbending.ability.fire.FireWhipBarrage();
```

```java
REGISTRY.register(FIRE_WHIP);
REGISTRY.register(FIRE_WHIP_BARRAGE);
```

Run: `./gradlew test --tests '*FireWhipDefinitionTest*' --console=plain` — PASS, 1 test.
Run: `./gradlew build --console=plain` — BUILD SUCCESSFUL.

`./gradlew runClient`: `/bending awaken fire` (Plan 1A's debug command sets `MASTER` tier on
awaken, so Adept and Master abilities are immediately learnable through it). Learn both ids and
tap **V** at a distant mob — a lash reaches out and, on contact, visibly pulls it toward you.
Hold before releasing — the lash reaches further. Fire the R variant into a group — five lashes
fan out and hit everything in their spread without pulling.

```bash
git add -A
git commit -m "feat(ability): add Fire Whip with the multi-lash barrage variant"
```

---

### Task 11: Fire Blade (#7)

Canon: "fire blade / fire pinwheel" — crescent arm slash with a tight, sharp stop, the
"condensing" beat; Azula cutting open a wall. Fire spec, ability 7, Adept tier. L is a
condensed melee arc that damages without igniting anything (canon: it slices without
destroying); R is a whirling long-range disc. Both are direct-effect, construct-free — not
every ability needs `BendingConstruct`, and a straight-line disc resolved as one pass along its
path is simpler than a flying entity for a hit-and-done effect with no persistence or grapple
behavior.

**Files:**
- Create: `src/main/java/com/avatarbending/ability/fire/FireBlade.java` (contains `FireBlade` and `FireBladeDisc`)
- Modify: `src/main/java/com/avatarbending/ability/Abilities.java`
- Test: `src/test/java/com/avatarbending/ability/FireBladeDefinitionTest.java`

**Interfaces:**
- Consumes: `FireDamage.scale`
- Produces: `avatarbending:fire_blade`, `avatarbending:fire_blade_disc`

- [ ] **Step 1: Write the failing test**

```java
package com.avatarbending.ability;

import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FireBladeDefinitionTest {
    @Test
    void bothVariantsAreRegisteredAtAdeptTier() {
        Abilities.bootstrap();
        for (String id : new String[]{"avatarbending:fire_blade", "avatarbending:fire_blade_disc"}) {
            Ability a = Abilities.REGISTRY.get(id).orElseThrow();
            assertEquals(Element.FIRE, a.element());
            assertEquals(MasteryTier.ADEPT, a.requiredTier());
        }
    }
}
```

- [ ] **Step 2: Run it to make sure it fails**

Run: `./gradlew test --tests '*FireBladeDefinitionTest*' --console=plain`
Expected: FAIL — cannot find symbol.

- [ ] **Step 3: Implement `FireBlade` and `FireBladeDisc`**

```java
package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Canon: "fire blade / fire pinwheel" — a crescent arm slash that slices without destroying. Fire spec, ability 7. */
public class FireBlade implements ServerAbility {
    private static final double RANGE = 4.0;
    private static final double HALF_ANGLE_DEG = 40.0;
    private static final float DAMAGE = 6.0f;

    @Override public String id() { return "avatarbending:fire_blade"; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.ADEPT; }
    @Override public float chiCost() { return 8f; }
    @Override public int cooldownTicks() { return 15; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();

        List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class,
                new AABB(eye, eye).inflate(RANGE), e -> e.isAlive() && e != player);
        for (LivingEntity target : candidates) {
            Vec3 toTarget = target.position().subtract(eye).normalize();
            double angleDeg = Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, look.dot(toTarget)))));
            if (angleDeg <= HALF_ANGLE_DEG) {
                target.hurt(level.damageSources().playerAttack(player),
                        FireDamage.scale(player, ctx.state().getTier(), DAMAGE));
            }
        }

        // "Slices without destroying": unlike Fire Fists, Fire Blade never ignites blocks.
        Vec3 arc = eye.add(look.scale(2.0));
        level.sendParticles(ParticleTypes.CRIT, arc.x, arc.y, arc.z, 10, 0.4, 0.2, 0.4, 0.02);
        level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.6f, 1.6f);
    }
}
```

Add to the same file, below `FireBlade`:

```java
/** R modifier: "whirling long-range disc" — travels the full distance, hitting each target once. */
class FireBladeDisc implements ServerAbility {
    private static final double RANGE = 24.0;
    private static final float DAMAGE = 8.0f;

    @Override public String id() { return "avatarbending:fire_blade_disc"; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.ADEPT; }
    @Override public float chiCost() { return 12f; }
    @Override public int cooldownTicks() { return 35; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Set<UUID> hit = new HashSet<>();

        int steps = (int) (RANGE * 2);
        for (int i = 0; i < steps; i++) {
            Vec3 p = eye.add(look.scale(i * 0.5));
            level.sendParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 2, 0.15, 0.15, 0.15, 0.01);

            List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(p, p).inflate(0.9), e -> e.isAlive() && e != player);
            for (LivingEntity target : candidates) {
                if (!hit.add(target.getUUID())) continue;
                target.hurt(level.damageSources().playerAttack(player),
                        FireDamage.scale(player, ctx.state().getTier(), DAMAGE));
            }
        }
        level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.8f, 1.2f);
    }
}
```

- [ ] **Step 4: Register both abilities in `Abilities`**

```java
public static final FireBlade FIRE_BLADE = new FireBlade();
public static final com.avatarbending.ability.fire.FireBladeDisc FIRE_BLADE_DISC =
        new com.avatarbending.ability.fire.FireBladeDisc();
```

```java
REGISTRY.register(FIRE_BLADE);
REGISTRY.register(FIRE_BLADE_DISC);
```

- [ ] **Step 5: Run the tests, build, verify in game**

Run: `./gradlew test --tests '*FireBladeDefinitionTest*' --console=plain` — PASS, 1 test.
Run: `./gradlew build --console=plain` — BUILD SUCCESSFUL.

`./gradlew runClient`: `/bending awaken fire`, learn both ids. Face a mob within 4 blocks and
use **V** — it takes damage and nothing around it catches fire. Fire the disc variant down a
long corridor with several mobs lined up — every one of them takes damage as the disc passes.

- [ ] **Step 6: Commit**

```bash
git add -A
git commit -m "feat(ability): add Fire Blade with the long-range disc variant"
```

---

### Task 12: Flame Shield (#8)

Canon: "flame shield / wall of flames / disappearing fire" — crossed forearms, then a circular
parry outward; Jeong Jeong. Fire spec, ability 8, Adept tier for hold-L deflection and R's
placed wall; the spec marks the shift sphere variant "(master)" explicitly, so it alone
requires Master tier even though it shares a scroll with the other two. One
`FlameShieldConstruct` class covers all three shapes via a `Mode` enum, since they are the same
hazard positioned and tracked differently. **Simplification, declared explicitly:**
"deflection" here damages anything that closes to melee range of the shielded player rather
than negating incoming projectile damage outright — a full projectile-intercept system is
Plan 1B/1C territory once real projectile visuals exist to intercept.

**Files:**
- Create: `src/main/java/com/avatarbending/entity/fire/FlameShieldConstruct.java`
- Create: `src/main/java/com/avatarbending/ability/fire/FlameShield.java` (contains `FlameShield`, `FlameShieldWall`, `FlameShieldSphere`)
- Modify: `src/main/java/com/avatarbending/registry/ModEntities.java`
- Modify: `src/main/java/com/avatarbending/client/ConstructRenderers.java`
- Modify: `src/main/java/com/avatarbending/ability/Abilities.java`
- Test: `src/test/java/com/avatarbending/ability/FlameShieldDefinitionTest.java`

**Interfaces:**
- Consumes: `BendingConstruct.hitOnce/spawn`, `FireDamage.scale`, `Targeting.lookPoint`
- Produces: `ModEntities.FLAME_SHIELD_CONSTRUCT`; `avatarbending:flame_shield`, `avatarbending:flame_shield_wall`, `avatarbending:flame_shield_sphere`

- [ ] **Step 1: Write the failing test**

```java
package com.avatarbending.ability;

import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FlameShieldDefinitionTest {
    @Test
    void deflectAndWallAreAdeptButSphereIsMaster() {
        Abilities.bootstrap();
        assertEquals(MasteryTier.ADEPT, Abilities.REGISTRY.get("avatarbending:flame_shield").orElseThrow().requiredTier());
        assertEquals(MasteryTier.ADEPT, Abilities.REGISTRY.get("avatarbending:flame_shield_wall").orElseThrow().requiredTier());
        assertEquals(MasteryTier.MASTER, Abilities.REGISTRY.get("avatarbending:flame_shield_sphere").orElseThrow().requiredTier());
    }
}
```

- [ ] **Step 2: Run it to make sure it fails**

Run: `./gradlew test --tests '*FlameShieldDefinitionTest*' --console=plain`
Expected: FAIL — cannot find symbol.

- [ ] **Step 3: Implement `FlameShieldConstruct`**

```java
package com.avatarbending.entity.fire;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.entity.BendingConstruct;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Canon: "flame shield / wall of flames / disappearing fire" — Jeong Jeong. Fire spec, ability 8. */
public class FlameShieldConstruct extends BendingConstruct {
    public enum Mode { DEFLECT, WALL, SPHERE }

    private static final float DAMAGE = 3.0f;
    private Mode mode = Mode.WALL;

    public FlameShieldConstruct(EntityType<? extends FlameShieldConstruct> type, Level level) {
        super(type, level);
    }

    public void configureMode(Mode mode) { this.mode = mode; }

    @Override
    protected void constructTick() {
        ServerLevel level = (ServerLevel) level();
        ServerPlayer owner = owner();

        if (mode != Mode.WALL && owner != null) {
            Vec3 base = owner.position().add(0, 1.0, 0);
            Vec3 target = mode == Mode.DEFLECT ? base.add(owner.getLookAngle().scale(1.5)) : base;
            setPos(target.x, target.y, target.z);
        }

        double ringRadius = mode == Mode.SPHERE ? 1.6 : 0.8;
        for (int i = 0; i < 6; i++) {
            double a = (Math.PI * 2 * i) / 6;
            level.sendParticles(ParticleTypes.FLAME, getX() + Math.cos(a) * ringRadius, getY(),
                    getZ() + Math.sin(a) * ringRadius, 1, 0.02, 0.02, 0.02, 0.0);
        }

        float damage = DAMAGE;
        if (owner != null) {
            MasteryTier tier = BenderData.of(owner).map(d -> d.state().getTier()).orElse(MasteryTier.NOVICE);
            damage = FireDamage.scale(owner, tier, DAMAGE);
        }
        AABB box = mode == Mode.SPHERE ? getBoundingBox().inflate(1.8) : getBoundingBox().inflate(0.6);
        hitOnce(box, damage);
    }
}
```

- [ ] **Step 4: Implement `FlameShield`, `FlameShieldWall` and `FlameShieldSphere`**

```java
package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.entity.fire.FlameShieldConstruct;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** Canon: "flame shield" hold-L variant — crossed forearms, then a circular parry outward. Fire spec, ability 8. */
public class FlameShield implements ServerAbility {
    private static final int LIFE_TICKS = 60;

    @Override public String id() { return "avatarbending:flame_shield"; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.ADEPT; }
    @Override public float chiCost() { return 10f; }
    @Override public int cooldownTicks() { return 40; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        FlameShieldConstruct shield = BendingConstruct.spawn(level, ModEntities.FLAME_SHIELD_CONSTRUCT.get(),
                player, player.position().add(0, 1, 0), LIFE_TICKS);
        shield.configureMode(FlameShieldConstruct.Mode.DEFLECT);
        level.playSound(null, player.blockPosition(), SoundEvents.FIRE_AMBIENT, SoundSource.PLAYERS, 1.0f, 0.9f);
    }
}

/** R modifier: "wall of flames" — a short fixed line, not tracking the player. */
class FlameShieldWall implements ServerAbility {
    private static final int LIFE_TICKS = 200;
    private static final int HALF_SEGMENTS = 1;

    @Override public String id() { return "avatarbending:flame_shield_wall"; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.ADEPT; }
    @Override public float chiCost() { return 12f; }
    @Override public int cooldownTicks() { return 60; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        Vec3 center = Targeting.lookPoint(player, 6.0);
        Vec3 side = player.getLookAngle().cross(new Vec3(0, 1, 0)).normalize();

        for (int i = -HALF_SEGMENTS; i <= HALF_SEGMENTS; i++) {
            Vec3 pos = center.add(side.scale(i * 1.6)).add(0, 1.0, 0);
            FlameShieldConstruct segment = BendingConstruct.spawn(level, ModEntities.FLAME_SHIELD_CONSTRUCT.get(),
                    player, pos, LIFE_TICKS);
            segment.configureMode(FlameShieldConstruct.Mode.WALL);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.FIRE_AMBIENT, SoundSource.PLAYERS, 1.2f, 0.7f);
    }
}

/** Shift modifier, Master only: "disappearing fire" — a sphere that follows the caster and masks an escape. */
class FlameShieldSphere implements ServerAbility {
    private static final int LIFE_TICKS = 100;

    @Override public String id() { return "avatarbending:flame_shield_sphere"; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.MASTER; }
    @Override public float chiCost() { return 16f; }
    @Override public int cooldownTicks() { return 100; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        FlameShieldConstruct sphere = BendingConstruct.spawn(level, ModEntities.FLAME_SHIELD_CONSTRUCT.get(),
                player, player.position().add(0, 1, 0), LIFE_TICKS);
        sphere.configureMode(FlameShieldConstruct.Mode.SPHERE);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, player.getX(), player.getY() + 1, player.getZ(),
                30, 1.0, 1.0, 1.0, 0.02);
        level.playSound(null, player.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.0f, 0.6f);
    }
}
```

- [ ] **Step 5: Register the entity type in `ModEntities`**

```java
public static final RegistryObject<EntityType<FlameShieldConstruct>> FLAME_SHIELD_CONSTRUCT =
        ENTITY_TYPES.register("flame_shield_construct", () -> EntityType.Builder
                .<FlameShieldConstruct>of(FlameShieldConstruct::new, MobCategory.MISC)
                .sized(1.5f, 2.0f).clientTrackingRange(64).updateInterval(5)
                .build("flame_shield_construct"));
```

- [ ] **Step 6: Register the renderer**

```java
event.registerEntityRenderer(ModEntities.FLAME_SHIELD_CONSTRUCT.get(), NoopRenderer::new);
```

- [ ] **Step 7: Register all three abilities, run tests, build, verify, commit**

```java
public static final FlameShield FLAME_SHIELD = new FlameShield();
public static final com.avatarbending.ability.fire.FlameShieldWall FLAME_SHIELD_WALL =
        new com.avatarbending.ability.fire.FlameShieldWall();
public static final com.avatarbending.ability.fire.FlameShieldSphere FLAME_SHIELD_SPHERE =
        new com.avatarbending.ability.fire.FlameShieldSphere();
```

```java
REGISTRY.register(FLAME_SHIELD);
REGISTRY.register(FLAME_SHIELD_WALL);
REGISTRY.register(FLAME_SHIELD_SPHERE);
```

Run: `./gradlew test --tests '*FlameShieldDefinitionTest*' --console=plain` — PASS, 1 test.
Run: `./gradlew build --console=plain` — BUILD SUCCESSFUL.

`./gradlew runClient`: `/bending awaken fire`, learn all three. Use **V** and let a hostile mob
approach — it takes damage before reaching melee range. Use R facing an open doorway — a short
line of fire hazards appears and stays put as you walk away. Use shift — a sphere of fire
particles surrounds you and follows as you move.

```bash
git add -A
git commit -m "feat(ability): add Flame Shield with wall and Master-tier sphere variants"
```

---

### Task 13: Leg Forms (#9)

Canon: "somersault kick / fire dropkick / spiral flare kick / fire bomb" — backflip with rising
arc; airborne downward double-leg; jumping tornado kick. Azula on the drill; Korra vs. Zaheer.
Fire spec, ability 9, Adept tier. The spec lists four inputs for one ability; this plan maps
L's ground state onto two of them (the somersault kick when planted, the spiral flare kick when
already airborne — literally "jump+L") rather than inventing a fourth id for what canon
describes as the same button read differently by the player's own stance, and gives R (dropkick)
and shift (fire bomb) their own ids.

**Files:**
- Create: `src/main/java/com/avatarbending/ability/fire/LegForms.java` (contains `LegForms`, `LegFormsDropkick`, `LegFormsFireBomb`)
- Modify: `src/main/java/com/avatarbending/ability/Abilities.java`
- Test: `src/test/java/com/avatarbending/ability/LegFormsDefinitionTest.java`

**Interfaces:**
- Consumes: `Targeting.raycastEntity`, `FireDamage.scale`, `FireWorldEdit.ignite`, `BlockEditBudget`
- Produces: `avatarbending:leg_forms`, `avatarbending:leg_forms_dropkick`, `avatarbending:leg_forms_fire_bomb`

- [ ] **Step 1: Write the failing test**

```java
package com.avatarbending.ability;

import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LegFormsDefinitionTest {
    @Test
    void allThreeVariantsAreRegisteredAtAdeptTier() {
        Abilities.bootstrap();
        for (String id : new String[]{"avatarbending:leg_forms",
                "avatarbending:leg_forms_dropkick", "avatarbending:leg_forms_fire_bomb"}) {
            Ability a = Abilities.REGISTRY.get(id).orElseThrow();
            assertEquals(Element.FIRE, a.element());
            assertEquals(MasteryTier.ADEPT, a.requiredTier());
        }
    }
}
```

- [ ] **Step 2: Run it to make sure it fails**

Run: `./gradlew test --tests '*LegFormsDefinitionTest*' --console=plain`
Expected: FAIL — cannot find symbol.

- [ ] **Step 3: Implement `LegForms`, `LegFormsDropkick` and `LegFormsFireBomb`**

```java
package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.FireWorldEdit;
import com.avatarbending.primitive.Targeting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

/**
 * Canon: L covers both "somersault kick" (grounded) and "spiral flare kick" (jump+L, already
 * airborne) — a backflip launcher versus a jumping tornado sweep. Fire spec, ability 9.
 */
public class LegForms implements ServerAbility {
    private static final double RANGE = 4.0;
    private static final double SPIN_RADIUS = 2.5;
    private static final float DAMAGE = 6.0f;
    private static final double LAUNCH_UP = 1.2;

    @Override public String id() { return "avatarbending:leg_forms"; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.ADEPT; }
    @Override public float chiCost() { return 9f; }
    @Override public int cooldownTicks() { return 25; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        if (player.onGround()) {
            somersaultKick(ctx, player, level);
        } else {
            spiralFlareKick(ctx, player, level);
        }
    }

    private void somersaultKick(AbilityContext ctx, ServerPlayer player, ServerLevel level) {
        LivingEntity target = Targeting.raycastEntity(player, RANGE);
        if (target != null) {
            target.hurt(level.damageSources().playerAttack(player),
                    FireDamage.scale(player, ctx.state().getTier(), DAMAGE));
            target.setDeltaMovement(target.getDeltaMovement().add(0, LAUNCH_UP, 0));
        }
        level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1, player.getZ(),
                10, 0.3, 0.3, 0.3, 0.02);
        level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.8f, 1.3f);
    }

    private void spiralFlareKick(AbilityContext ctx, ServerPlayer player, ServerLevel level) {
        AABB area = new AABB(player.position(), player.position()).inflate(SPIN_RADIUS);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                e -> e.isAlive() && e != player)) {
            target.hurt(level.damageSources().playerAttack(player),
                    FireDamage.scale(player, ctx.state().getTier(), DAMAGE * 0.8f));
        }
        for (int i = 0; i < 10; i++) {
            double a = (Math.PI * 2 * i) / 10;
            level.sendParticles(ParticleTypes.FLAME, player.getX() + Math.cos(a) * 1.5, player.getY() + 1,
                    player.getZ() + Math.sin(a) * 1.5, 2, 0.02, 0.02, 0.02, 0.0);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0f, 1.6f);
    }
}
```

Add to the same file, below `LegForms`:

```java
/** R modifier: "fire dropkick" — an airborne downward double-leg kick. */
class LegFormsDropkick implements ServerAbility {
    private static final double RANGE = 3.0;
    private static final float DAMAGE = 7.0f;

    @Override public String id() { return "avatarbending:leg_forms_dropkick"; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.ADEPT; }
    @Override public float chiCost() { return 8f; }
    @Override public int cooldownTicks() { return 20; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        player.setDeltaMovement(player.getDeltaMovement().x, -1.1, player.getDeltaMovement().z);

        LivingEntity target = Targeting.raycastEntity(player, RANGE);
        if (target != null) {
            target.hurt(level.damageSources().playerAttack(player),
                    FireDamage.scale(player, ctx.state().getTier(), DAMAGE));
            target.setDeltaMovement(target.getDeltaMovement().add(0, -0.3, 0));
        }
        level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY(), player.getZ(), 8, 0.2, 0.1, 0.2, 0.02);
        level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.8f, 0.8f);
    }
}

/** Shift modifier: "fire bomb" — a downward explosive thrust that ignites the ground around the landing. */
class LegFormsFireBomb implements ServerAbility {
    private static final float DAMAGE = 8.0f;
    private static final double RADIUS = 3.0;
    private static final int RING_BLOCKS = 8;

    @Override public String id() { return "avatarbending:leg_forms_fire_bomb"; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.ADEPT; }
    @Override public float chiCost() { return 13f; }
    @Override public int cooldownTicks() { return 45; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        AABB area = new AABB(player.position(), player.position()).inflate(RADIUS);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                e -> e.isAlive() && e != player)) {
            target.hurt(level.damageSources().playerAttack(player),
                    FireDamage.scale(player, ctx.state().getTier(), DAMAGE));
            var away = target.position().subtract(player.position()).normalize();
            target.setDeltaMovement(target.getDeltaMovement().add(away.x * 0.5, 0.3, away.z * 0.5));
        }

        BlockEditBudget budget = new BlockEditBudget(RING_BLOCKS);
        for (int i = 0; i < RING_BLOCKS; i++) {
            double a = (Math.PI * 2 * i) / RING_BLOCKS;
            BlockPos pos = BlockPos.containing(player.getX() + Math.cos(a) * RADIUS, player.getY(),
                    player.getZ() + Math.sin(a) * RADIUS);
            FireWorldEdit.ignite(level, player, pos, budget);
        }
        level.sendParticles(ParticleTypes.LARGE_SMOKE, player.getX(), player.getY(), player.getZ(), 20, 1.0, 0.3, 1.0, 0.03);
        level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.6f, 1.4f);
    }
}
```

- [ ] **Step 4: Register all three abilities in `Abilities`**

```java
public static final LegForms LEG_FORMS = new LegForms();
public static final com.avatarbending.ability.fire.LegFormsDropkick LEG_FORMS_DROPKICK =
        new com.avatarbending.ability.fire.LegFormsDropkick();
public static final com.avatarbending.ability.fire.LegFormsFireBomb LEG_FORMS_FIRE_BOMB =
        new com.avatarbending.ability.fire.LegFormsFireBomb();
```

```java
REGISTRY.register(LEG_FORMS);
REGISTRY.register(LEG_FORMS_DROPKICK);
REGISTRY.register(LEG_FORMS_FIRE_BOMB);
```

- [ ] **Step 5: Run the tests, build, verify in game**

Run: `./gradlew test --tests '*LegFormsDefinitionTest*' --console=plain` — PASS, 1 test.
Run: `./gradlew build --console=plain` — BUILD SUCCESSFUL.

`./gradlew runClient`: learn all three ids. Standing on the ground facing a mob, use **V** — it
launches upward. Jump first, then use **V** in mid-air — a spinning AoE around you instead.
Jump and use the R id — you drop fast and anything below takes damage. Use the shift id — a ring
of fire ignites around your landing spot and nearby mobs are knocked outward.

- [ ] **Step 6: Commit**

```bash
git add -A
git commit -m "feat(ability): add Leg Forms covering all four canon kicks across three inputs"
```

---

### Task 14: Flame Charge (#10) and Jet Propulsion (#12)

Grouped per the plan's "group two closely-related abilities" allowance: both move the player
rather than the world or a target, and both apply a velocity impulse plus `hurtMarked = true`
(the standard way a server-set velocity change reaches the client instead of being silently
overwritten by the client's own movement prediction — the same mechanism vanilla knockback and
firework-boosted elytra use). Flame Charge (#10, Adept): canon "flame charge / fire dash;
recoiling jet" — deep launch crouch, arms flung back, body arrow-straight. Jet Propulsion (#12,
**Master**): canon "jet propulsion / jet flight; jet-stepping; wall run" — Azula over the
Boiling Rock lake.

**Files:**
- Create: `src/main/java/com/avatarbending/ability/fire/FlameCharge.java` (contains `FlameCharge` and `FlameChargeRecoil`)
- Create: `src/main/java/com/avatarbending/ability/fire/JetPropulsion.java` (contains `JetPropulsion`, `JetPropulsionAirWalk`, `JetPropulsionWallRun`)
- Modify: `src/main/java/com/avatarbending/ability/Abilities.java`
- Test: `src/test/java/com/avatarbending/ability/FlameChargeAndJetPropulsionDefinitionTest.java`

**Interfaces:**
- Consumes: `Targeting.lookPoint`, `FireWorldEdit.ignite`, `BlockEditBudget`, `FireDamage.scale`
- Produces: `avatarbending:flame_charge`, `avatarbending:flame_charge_recoil`,
  `avatarbending:jet_propulsion`, `avatarbending:jet_propulsion_air_walk`, `avatarbending:jet_propulsion_wall_run`

- [ ] **Step 1: Write the failing test**

```java
package com.avatarbending.ability;

import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FlameChargeAndJetPropulsionDefinitionTest {
    @Test
    void flameChargeVariantsAreAdept() {
        Abilities.bootstrap();
        assertEquals(MasteryTier.ADEPT, Abilities.REGISTRY.get("avatarbending:flame_charge").orElseThrow().requiredTier());
        assertEquals(MasteryTier.ADEPT, Abilities.REGISTRY.get("avatarbending:flame_charge_recoil").orElseThrow().requiredTier());
    }

    @Test
    void jetPropulsionVariantsAreMaster() {
        Abilities.bootstrap();
        for (String id : new String[]{"avatarbending:jet_propulsion",
                "avatarbending:jet_propulsion_air_walk", "avatarbending:jet_propulsion_wall_run"}) {
            assertEquals(MasteryTier.MASTER, Abilities.REGISTRY.get(id).orElseThrow().requiredTier());
        }
    }
}
```

- [ ] **Step 2: Run it to make sure it fails**

Run: `./gradlew test --tests '*FlameChargeAndJetPropulsionDefinitionTest*' --console=plain`
Expected: FAIL — cannot find symbol.

- [ ] **Step 3: Implement `FlameCharge` and `FlameChargeRecoil`**

```java
package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.FireWorldEdit;
import com.avatarbending.primitive.Targeting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Canon: "flame charge / fire dash" — deep launch crouch, body arrow-straight. Fire spec, ability 10. */
public class FlameCharge implements ServerAbility {
    private static final double DASH_DISTANCE = 8.0;
    private static final double DASH_POWER = 1.6;
    private static final float IMPACT_DAMAGE = 6.0f;
    private static final int TRAIL_BLOCK_CAP = 5;

    @Override public String id() { return "avatarbending:flame_charge"; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.ADEPT; }
    @Override public float chiCost() { return 11f; }
    @Override public int cooldownTicks() { return 40; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle();
        Vec3 end = Targeting.lookPoint(player, DASH_DISTANCE);
        BlockEditBudget budget = new BlockEditBudget(TRAIL_BLOCK_CAP);

        Vec3 eye = player.getEyePosition();
        int steps = (int) (eye.distanceTo(end) * 2);
        for (int i = 0; i < steps; i++) {
            Vec3 p = eye.add(look.scale(i * 0.5));
            level.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 3, 0.1, 0.1, 0.1, 0.01);
            if (i % 3 == 0) FireWorldEdit.ignite(level, player, BlockPos.containing(p).below(), budget);
        }

        player.setDeltaMovement(look.scale(DASH_POWER).add(0, 0.15, 0));
        player.hurtMarked = true;

        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(end, end).inflate(1.5), e -> e.isAlive() && e != player)) {
            target.hurt(level.damageSources().playerAttack(player),
                    FireDamage.scale(player, ctx.state().getTier(), IMPACT_DAMAGE));
            target.setSecondsOnFire(4);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0f, 0.7f);
    }
}

/** R modifier: "recoiling jet" — hurl yourself clear backward. */
class FlameChargeRecoil implements ServerAbility {
    private static final double RECOIL_POWER = 1.4;

    @Override public String id() { return "avatarbending:flame_charge_recoil"; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.ADEPT; }
    @Override public float chiCost() { return 9f; }
    @Override public int cooldownTicks() { return 30; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        Vec3 back = player.getLookAngle().scale(-1);
        player.setDeltaMovement(back.scale(RECOIL_POWER).add(0, 0.4, 0));
        player.hurtMarked = true;
        level.sendParticles(ParticleTypes.LARGE_SMOKE, player.getX(), player.getY() + 0.5, player.getZ(),
                12, 0.2, 0.2, 0.2, 0.02);
        level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0f, 1.9f);
    }
}
```

- [ ] **Step 4: Implement `JetPropulsion`, `JetPropulsionAirWalk` and `JetPropulsionWallRun`**

```java
package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.primitive.Targeting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

/** Canon: "jet propulsion / jet flight" — arms and legs angled back, leaning into travel. Fire spec, ability 12, Master tier. */
public class JetPropulsion implements ServerAbility {
    private static final int BASE_SLOW_FALL_TICKS = 60;
    private static final int CHARGED_SLOW_FALL_TICKS = 160;

    @Override public String id() { return "avatarbending:jet_propulsion"; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.MASTER; }
    @Override public float chiCost() { return 14f; }
    @Override public int cooldownTicks() { return 30; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float charge = Math.max(0f, Math.min(1f, ctx.charge()));

        Vec3 boost = player.getLookAngle().scale(1.0 + charge * 1.5).add(0, 0.8 + charge * 0.8, 0);
        player.setDeltaMovement(boost);
        player.hurtMarked = true;
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING,
                BASE_SLOW_FALL_TICKS + (int) (charge * (CHARGED_SLOW_FALL_TICKS - BASE_SLOW_FALL_TICKS)), 0, false, false));

        level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY(), player.getZ(), 15, 0.2, 0.3, 0.2, 0.03);
        level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0f, 0.5f);
    }
}

/** R modifier: "jet-stepping" — a brief air-walk on flame bursts. */
class JetPropulsionAirWalk implements ServerAbility {
    private static final int SLOW_FALL_TICKS = 40;

    @Override public String id() { return "avatarbending:jet_propulsion_air_walk"; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.MASTER; }
    @Override public float chiCost() { return 8f; }
    @Override public int cooldownTicks() { return 60; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, SLOW_FALL_TICKS, 0, false, false));
        level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() - 0.2, player.getZ(),
                10, 0.3, 0.05, 0.3, 0.02);
        level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_AMBIENT, SoundSource.PLAYERS, 0.8f, 1.2f);
    }
}

/** Shift modifier: "wall run" — a burst up a vertical surface the player is facing. */
class JetPropulsionWallRun implements ServerAbility {
    private static final double CHECK_RANGE = 1.2;
    private static final double CLIMB_POWER = 0.9;

    @Override public String id() { return "avatarbending:jet_propulsion_wall_run"; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.MASTER; }
    @Override public float chiCost() { return 10f; }
    @Override public int cooldownTicks() { return 40; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        BlockPos ahead = BlockPos.containing(Targeting.lookPoint(player, CHECK_RANGE));
        if (level.getBlockState(ahead).isAir()) return;

        player.setDeltaMovement(player.getDeltaMovement().x, CLIMB_POWER, player.getDeltaMovement().z);
        player.hurtMarked = true;
        level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY(), player.getZ(), 10, 0.1, 0.4, 0.1, 0.02);
        level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.7f, 1.5f);
    }
}
```

- [ ] **Step 5: Register all five abilities in `Abilities`**

```java
public static final FlameCharge FLAME_CHARGE = new FlameCharge();
public static final com.avatarbending.ability.fire.FlameChargeRecoil FLAME_CHARGE_RECOIL =
        new com.avatarbending.ability.fire.FlameChargeRecoil();
public static final JetPropulsion JET_PROPULSION = new JetPropulsion();
public static final com.avatarbending.ability.fire.JetPropulsionAirWalk JET_PROPULSION_AIR_WALK =
        new com.avatarbending.ability.fire.JetPropulsionAirWalk();
public static final com.avatarbending.ability.fire.JetPropulsionWallRun JET_PROPULSION_WALL_RUN =
        new com.avatarbending.ability.fire.JetPropulsionWallRun();
```

```java
REGISTRY.register(FLAME_CHARGE);
REGISTRY.register(FLAME_CHARGE_RECOIL);
REGISTRY.register(JET_PROPULSION);
REGISTRY.register(JET_PROPULSION_AIR_WALK);
REGISTRY.register(JET_PROPULSION_WALL_RUN);
```

- [ ] **Step 6: Run the tests, build, verify in game**

Run: `./gradlew test --tests '*FlameChargeAndJetPropulsionDefinitionTest*' --console=plain` — PASS, 2 tests.
Run: `./gradlew build --console=plain` — BUILD SUCCESSFUL.

`./gradlew runClient`: `/bending awaken fire` (grants Master tier via Plan 1A's debug command).
Learn all five ids. Aim at a wall of wood and use **V** for Flame Charge — you rocket toward it,
scorch marks appear along the path, and anything standing near the impact point is hit and
ignited. Use the recoil id — you are thrown backward away from your look direction. Use the Jet
Propulsion id off a ledge — you get a strong forward-and-up boost and fall noticeably slower for
a few seconds; charging first extends both. Use the air-walk id mid-fall — the fall slows
briefly without a big velocity change. Face a wall and use the wall-run id — you climb briefly;
facing open air, nothing happens.

- [ ] **Step 7: Commit**

```bash
git add -A
git commit -m "feat(ability): add Flame Charge and Jet Propulsion movement abilities"
```

---

### Task 15: Fire Breathing (#11)

Canon: "fire breathing / wall of fiery breath / smokescreen" — deep inhale, held beat, explosive
exhale with the head driving forward; **zero arm motion**, which is why it still works when the
arms are bound. Fire spec, ability 11, Master tier. All three inputs originate at the player's
mouth and are modeled as one `FireBreathConstruct` with a `Mode`; the smokescreen mode
deliberately deals no damage and instead blinds nearby hostiles, a genuine mechanical
smokescreen rather than a visual-only cloud.

**Files:**
- Create: `src/main/java/com/avatarbending/entity/fire/FireBreathConstruct.java`
- Create: `src/main/java/com/avatarbending/ability/fire/FireBreathing.java` (contains `FireBreathing`, `FireBreathingWall`, `FireBreathingSmoke`)
- Modify: `src/main/java/com/avatarbending/registry/ModEntities.java`
- Modify: `src/main/java/com/avatarbending/client/ConstructRenderers.java`
- Modify: `src/main/java/com/avatarbending/ability/Abilities.java`
- Test: `src/test/java/com/avatarbending/ability/FireBreathingDefinitionTest.java`

**Interfaces:**
- Consumes: `BendingConstruct.hitOnce/spawn`, `FireDamage.scale`
- Produces: `ModEntities.FIRE_BREATH_CONSTRUCT`; `avatarbending:fire_breathing`, `avatarbending:fire_breathing_wall`, `avatarbending:fire_breathing_smoke`

- [ ] **Step 1: Write the failing test**

```java
package com.avatarbending.ability;

import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FireBreathingDefinitionTest {
    @Test
    void allThreeVariantsAreRegisteredAtMasterTier() {
        Abilities.bootstrap();
        for (String id : new String[]{"avatarbending:fire_breathing",
                "avatarbending:fire_breathing_wall", "avatarbending:fire_breathing_smoke"}) {
            Ability a = Abilities.REGISTRY.get(id).orElseThrow();
            assertEquals(Element.FIRE, a.element());
            assertEquals(MasteryTier.MASTER, a.requiredTier());
        }
    }
}
```

- [ ] **Step 2: Run it to make sure it fails**

Run: `./gradlew test --tests '*FireBreathingDefinitionTest*' --console=plain`
Expected: FAIL — cannot find symbol.

- [ ] **Step 3: Implement `FireBreathConstruct`**

```java
package com.avatarbending.entity.fire;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.entity.BendingConstruct;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Canon: "fire breathing / wall of fiery breath / smokescreen" — zero arm motion required. Fire spec, ability 11. */
public class FireBreathConstruct extends BendingConstruct {
    public enum Mode { CONE, WALL, SMOKE }

    private static final float DAMAGE = 2.5f;
    private static final int TRAIL_STEPS = 10;
    private Mode mode = Mode.CONE;
    private double width = 1.5;

    public FireBreathConstruct(EntityType<? extends FireBreathConstruct> type, Level level) {
        super(type, level);
    }

    public void configureMode(Mode mode, double width) {
        this.mode = mode;
        this.width = width;
    }

    @Override
    protected void constructTick() {
        ServerLevel level = (ServerLevel) level();
        ServerPlayer owner = owner();
        if (owner == null) { discard(); return; }

        Vec3 base = owner.getEyePosition();
        Vec3 look = owner.getLookAngle();
        setPos(base.x, base.y, base.z);

        if (mode == Mode.SMOKE) {
            level.sendParticles(ParticleTypes.LARGE_SMOKE, base.x, base.y, base.z, 20, 1.5, 1.0, 1.5, 0.02);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(base, base).inflate(4.0), e -> e.isAlive() && e != owner)) {
                target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, false, false));
            }
            return;
        }

        double length = mode == Mode.WALL ? 6.0 : 5.0;
        for (int i = 0; i < TRAIL_STEPS; i++) {
            Vec3 p = base.add(look.scale(length * i / (double) TRAIL_STEPS));
            level.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 3, width * 0.3, width * 0.3, width * 0.3, 0.02);
        }

        MasteryTier tier = BenderData.of(owner).map(d -> d.state().getTier()).orElse(MasteryTier.NOVICE);
        float damage = FireDamage.scale(owner, tier, DAMAGE);
        AABB box = new AABB(base, base.add(look.scale(length))).inflate(width);
        hitOnce(box, damage);
    }
}
```

- [ ] **Step 4: Implement `FireBreathing`, `FireBreathingWall` and `FireBreathingSmoke`**

```java
package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.entity.fire.FireBreathConstruct;
import com.avatarbending.registry.ModEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** Canon: "fire breathing" — deep inhale, held beat, explosive exhale; zero arm motion. Fire spec, ability 11, Master tier. */
public class FireBreathing implements ServerAbility {
    private static final int LIFE_TICKS = 10;
    private static final double BASE_WIDTH = 1.0;
    private static final double CHARGED_WIDTH = 2.5;

    @Override public String id() { return "avatarbending:fire_breathing"; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.MASTER; }
    @Override public float chiCost() { return 12f; }
    @Override public int cooldownTicks() { return 30; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float charge = Math.max(0f, Math.min(1f, ctx.charge()));
        double width = BASE_WIDTH + (CHARGED_WIDTH - BASE_WIDTH) * charge;

        FireBreathConstruct breath = BendingConstruct.spawn(level, ModEntities.FIRE_BREATH_CONSTRUCT.get(),
                player, player.getEyePosition(), LIFE_TICKS);
        breath.configureMode(FireBreathConstruct.Mode.CONE, width);
        level.playSound(null, player.blockPosition(), SoundEvents.GHAST_SHOOT, SoundSource.PLAYERS, 1.0f, 0.6f);
    }
}

/** R modifier: "wall of fiery breath" — wider, longer-held. */
class FireBreathingWall implements ServerAbility {
    private static final int LIFE_TICKS = 20;

    @Override public String id() { return "avatarbending:fire_breathing_wall"; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.MASTER; }
    @Override public float chiCost() { return 16f; }
    @Override public int cooldownTicks() { return 50; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        FireBreathConstruct breath = BendingConstruct.spawn(level, ModEntities.FIRE_BREATH_CONSTRUCT.get(),
                player, player.getEyePosition(), LIFE_TICKS);
        breath.configureMode(FireBreathConstruct.Mode.WALL, 2.5);
        level.playSound(null, player.blockPosition(), SoundEvents.GHAST_SHOOT, SoundSource.PLAYERS, 1.2f, 0.4f);
    }
}

/** Shift modifier: "smokescreen" — no damage, blinds anything nearby, masks a retreat. */
class FireBreathingSmoke implements ServerAbility {
    private static final int LIFE_TICKS = 30;

    @Override public String id() { return "avatarbending:fire_breathing_smoke"; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.MASTER; }
    @Override public float chiCost() { return 10f; }
    @Override public int cooldownTicks() { return 70; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        FireBreathConstruct breath = BendingConstruct.spawn(level, ModEntities.FIRE_BREATH_CONSTRUCT.get(),
                player, player.getEyePosition(), LIFE_TICKS);
        breath.configureMode(FireBreathConstruct.Mode.SMOKE, 0.0);
        level.playSound(null, player.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.0f, 0.5f);
    }
}
```

- [ ] **Step 5: Register the entity type in `ModEntities`**

```java
public static final RegistryObject<EntityType<FireBreathConstruct>> FIRE_BREATH_CONSTRUCT =
        ENTITY_TYPES.register("fire_breath_construct", () -> EntityType.Builder
                .<FireBreathConstruct>of(FireBreathConstruct::new, MobCategory.MISC)
                .sized(2.0f, 1.5f).clientTrackingRange(64).updateInterval(3)
                .build("fire_breath_construct"));
```

- [ ] **Step 6: Register the renderer**

```java
event.registerEntityRenderer(ModEntities.FIRE_BREATH_CONSTRUCT.get(), NoopRenderer::new);
```

- [ ] **Step 7: Register all three abilities, run tests, build, verify, commit**

```java
public static final FireBreathing FIRE_BREATHING = new FireBreathing();
public static final com.avatarbending.ability.fire.FireBreathingWall FIRE_BREATHING_WALL =
        new com.avatarbending.ability.fire.FireBreathingWall();
public static final com.avatarbending.ability.fire.FireBreathingSmoke FIRE_BREATHING_SMOKE =
        new com.avatarbending.ability.fire.FireBreathingSmoke();
```

```java
REGISTRY.register(FIRE_BREATHING);
REGISTRY.register(FIRE_BREATHING_WALL);
REGISTRY.register(FIRE_BREATHING_SMOKE);
```

Run: `./gradlew test --tests '*FireBreathingDefinitionTest*' --console=plain` — PASS, 1 test.
Run: `./gradlew build --console=plain` — BUILD SUCCESSFUL.

`./gradlew runClient`: `/bending awaken fire`, learn all three. Face a mob and use **V** —
damage without moving your arms (no attack swing animation is expected yet; Plan 1C adds one).
Charge before releasing — a visibly wider cone. Use the R id — a longer-lived, wider wall. Use
the shift id near a mob — it must gain the vanilla blindness effect and take no damage.

```bash
git add -A
git commit -m "feat(ability): add Fire Breathing with wall and smokescreen variants"
```

---

### Task 16: Lightning (#13) — the ultimate

Canon: "lightning generation / lightning redirection" — slow circular arm motions with tension,
two fingers extended, sweeping wide before the point; redirection follows Iroh's stated path —
in through one arm, guided through the stomach, out the other. Fire spec, ability 13, Master
tier, the highest-cost and longest-cooldown ability in the roster. The charge (hold L) resolves
into a traveling bolt on release, same convention as every other charge-based ability here; a
real vanilla `LightningBolt` entity is spawned at impact so the strike gets vanilla's own fire
and thunder for free, layered under this mod's own damage and travel visuals. Redirection is a
timed stance: while active, a `EntityStruckByLightningEvent` on the player is canceled and a new
bolt is sent back out at whatever the player is looking at.

**Files:**
- Create: `src/main/java/com/avatarbending/entity/fire/LightningBoltConstruct.java`
- Create: `src/main/java/com/avatarbending/core/fire/LightningRedirectHandler.java`
- Create: `src/main/java/com/avatarbending/ability/fire/Lightning.java` (contains `Lightning` and `LightningRedirect`)
- Modify: `src/main/java/com/avatarbending/registry/ModEntities.java`
- Modify: `src/main/java/com/avatarbending/client/ConstructRenderers.java`
- Modify: `src/main/java/com/avatarbending/ability/Abilities.java`
- Test: `src/test/java/com/avatarbending/ability/LightningDefinitionTest.java`

**Interfaces:**
- Consumes: `BendingConstruct.hitOnce/spawn`, `FireDamage.scale`, `Targeting.raycastEntity/lookPoint`
- Produces: `ModEntities.LIGHTNING_BOLT_CONSTRUCT`; `avatarbending:lightning`, `avatarbending:lightning_redirect`; `LightningRedirectHandler.activate(ServerPlayer, int)`

**1.20.1 API names used here that are worth double-checking against the deobfuscated source
before relying on them** (see this plan's closing summary for the full list): `LightningBolt#setCause(ServerPlayer)`,
`DamageSources#lightningBolt()`, and the exact package of `EntityStruckByLightningEvent`.

- [ ] **Step 1: Write the failing test**

```java
package com.avatarbending.ability;

import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LightningDefinitionTest {
    @Test
    void bothVariantsAreMasterTierAndCostTheMostChi() {
        Abilities.bootstrap();
        Ability bolt = Abilities.REGISTRY.get("avatarbending:lightning").orElseThrow();
        Ability redirect = Abilities.REGISTRY.get("avatarbending:lightning_redirect").orElseThrow();
        assertEquals(MasteryTier.MASTER, bolt.requiredTier());
        assertEquals(MasteryTier.MASTER, redirect.requiredTier());
        assertTrue(bolt.chiCost() >= 25f, "lightning must be the most expensive Fire ability");
        assertTrue(bolt.cooldownTicks() >= 100, "lightning must have the longest cooldown");
    }
}
```

- [ ] **Step 2: Run it to make sure it fails**

Run: `./gradlew test --tests '*LightningDefinitionTest*' --console=plain`
Expected: FAIL — cannot find symbol.

- [ ] **Step 3: Implement `LightningBoltConstruct`**

```java
package com.avatarbending.entity.fire;

import com.avatarbending.entity.BendingConstruct;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Canon: "lightning generation" — the bolt travels from the caster before it strikes. Fire spec, ability 13. */
public class LightningBoltConstruct extends BendingConstruct {
    private static final double TRAVEL_SPEED = 4.0;
    private static final double ARRIVAL_DISTANCE = 1.0;

    private Vec3 target = Vec3.ZERO;
    private float damage = 10f;
    private boolean struck = false;

    public LightningBoltConstruct(EntityType<? extends LightningBoltConstruct> type, Level level) {
        super(type, level);
    }

    public void aim(Vec3 target, float damage) {
        this.target = target;
        this.damage = damage;
    }

    @Override
    protected void constructTick() {
        if (struck) { discard(); return; }
        ServerLevel level = (ServerLevel) level();
        Vec3 toTarget = target.subtract(position());
        double distance = toTarget.length();

        if (distance < ARRIVAL_DISTANCE) {
            strike(level);
            struck = true;
            return;
        }

        moveByDelta(toTarget.normalize().scale(Math.min(distance, TRAVEL_SPEED)));
        level.sendParticles(ParticleTypes.END_ROD, getX(), getY(), getZ(), 4, 0.05, 0.05, 0.05, 0.02);
    }

    private void strike(ServerLevel level) {
        ServerPlayer owner = owner();
        var bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(target.x, target.y, target.z);
            if (owner != null) ((LightningBolt) bolt).setCause(owner);
            level.addFreshEntity(bolt);
        }
        // Bonus charge damage on top of vanilla's own lightning damage, applied once.
        hitOnce(new AABB(target, target).inflate(1.5), damage);
    }
}
```

- [ ] **Step 4: Implement `LightningRedirectHandler`**

```java
package com.avatarbending.core.fire;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.primitive.Targeting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityStruckByLightningEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Lightning's redirection stance — canon: Iroh's stated path, in through one arm, guided
 * through the stomach, out the other. While the stance is active, a strike on the player is
 * canceled outright and sent back out at whatever the player is looking at. Fire spec, ability 13.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class LightningRedirectHandler {
    private static final Map<UUID, Integer> STANCE_UNTIL_TICK = new HashMap<>();
    private static final double REDIRECT_RANGE = 20.0;
    private static final float REDIRECT_DAMAGE = 12.0f;

    private LightningRedirectHandler() {}

    public static void activate(ServerPlayer player, int durationTicks) {
        STANCE_UNTIL_TICK.put(player.getUUID(), player.tickCount + durationTicks);
    }

    private static boolean isActive(ServerPlayer player) {
        Integer until = STANCE_UNTIL_TICK.get(player.getUUID());
        return until != null && player.tickCount <= until;
    }

    @SubscribeEvent
    public static void onStruck(EntityStruckByLightningEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !isActive(player)) return;
        event.setCanceled(true);

        var level = player.serverLevel();
        LivingEntity target = Targeting.raycastEntity(player, REDIRECT_RANGE);
        var bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt == null) return;

        Vec3 strikePos = target != null ? target.position() : player.position().add(player.getLookAngle().scale(6.0));
        bolt.moveTo(strikePos.x, strikePos.y, strikePos.z);
        ((LightningBolt) bolt).setCause(player);
        level.addFreshEntity(bolt);

        if (target != null) {
            target.hurt(level.damageSources().lightningBolt(),
                    FireDamage.scale(player, MasteryTier.MASTER, REDIRECT_DAMAGE));
        }
    }
}
```

- [ ] **Step 5: Implement `Lightning` and `LightningRedirect`**

```java
package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.LightningRedirectHandler;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.entity.fire.LightningBoltConstruct;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Canon: "lightning generation" — slow circular arm motions with tension, two fingers
 * extended, sweeping wide before the point. Fire spec, ability 13, Master tier, the most
 * expensive and slowest-recharging ability in the roster: this is the ultimate.
 */
public class Lightning implements ServerAbility {
    private static final double RANGE = 30.0;
    private static final float BASE_DAMAGE = 10.0f;
    private static final float CHARGED_DAMAGE = 22.0f;
    private static final int LIFE_TICKS = 20;

    @Override public String id() { return "avatarbending:lightning"; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.MASTER; }
    @Override public float chiCost() { return 30f; }
    @Override public int cooldownTicks() { return 160; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float charge = Math.max(0f, Math.min(1f, ctx.charge()));

        for (int i = 0; i < 16; i++) {
            double a = (Math.PI * 2 * i) / 16;
            level.sendParticles(ParticleTypes.END_ROD,
                    player.getX() + Math.cos(a) * 0.8, player.getY() + 1.2, player.getZ() + Math.sin(a) * 0.8,
                    1, 0.0, 0.0, 0.0, 0.0);
        }

        LivingEntity target = Targeting.raycastEntity(player, RANGE);
        Vec3 strikePos = target != null ? target.position() : Targeting.lookPoint(player, RANGE);

        LightningBoltConstruct bolt = BendingConstruct.spawn(level, ModEntities.LIGHTNING_BOLT_CONSTRUCT.get(),
                player, player.getEyePosition(), LIFE_TICKS);
        bolt.aim(strikePos, BASE_DAMAGE + (CHARGED_DAMAGE - BASE_DAMAGE) * charge);

        level.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER,
                SoundSource.PLAYERS, 0.6f, 1.0f);
    }
}

/** R modifier: the redirection stance — canon "lightning redirection", Iroh's stated path. */
class LightningRedirect implements ServerAbility {
    private static final int STANCE_TICKS = 60;

    @Override public String id() { return "avatarbending:lightning_redirect"; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.MASTER; }
    @Override public float chiCost() { return 8f; }
    @Override public int cooldownTicks() { return 60; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        LightningRedirectHandler.activate(player, STANCE_TICKS);
        level.sendParticles(ParticleTypes.CRIT, player.getX(), player.getY() + 1, player.getZ(), 12, 0.3, 0.5, 0.3, 0.02);
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.6f, 1.6f);
    }
}
```

- [ ] **Step 6: Register the entity type in `ModEntities`**

```java
public static final RegistryObject<EntityType<LightningBoltConstruct>> LIGHTNING_BOLT_CONSTRUCT =
        ENTITY_TYPES.register("lightning_bolt_construct", () -> EntityType.Builder
                .<LightningBoltConstruct>of(LightningBoltConstruct::new, MobCategory.MISC)
                .sized(0.3f, 0.3f).clientTrackingRange(80).updateInterval(1)
                .build("lightning_bolt_construct"));
```

- [ ] **Step 7: Register the renderer**

```java
event.registerEntityRenderer(ModEntities.LIGHTNING_BOLT_CONSTRUCT.get(), NoopRenderer::new);
```

- [ ] **Step 8: Register both abilities in `Abilities`**

```java
public static final Lightning LIGHTNING = new Lightning();
public static final com.avatarbending.ability.fire.LightningRedirect LIGHTNING_REDIRECT =
        new com.avatarbending.ability.fire.LightningRedirect();
```

```java
REGISTRY.register(LIGHTNING);
REGISTRY.register(LIGHTNING_REDIRECT);
```

- [ ] **Step 9: Run the tests, build, verify in game**

Run: `./gradlew test --tests '*LightningDefinitionTest*' --console=plain` — PASS, 1 test.
Run: `./gradlew build --console=plain` — BUILD SUCCESSFUL.

`./gradlew runClient`: `/bending awaken fire`, learn both ids. Aim at a mob at range and use
**V** — after a brief travel, a real vanilla lightning bolt strikes it (thunder sound, vanilla
lightning visual, the mob catches fire and takes damage). Charging first must visibly raise the
damage. Use the redirect id, then have another player or a dispenser-fired trident with
Channeling strike you (or `/summon minecraft:lightning_bolt` on your own position while the
stance is active) — you must take no damage and a new bolt must land on whatever you were
looking at instead.

- [ ] **Step 10: Commit**

```bash
git add -A
git commit -m "feat(ability): add Lightning generation and the redirection stance"
```

---

### Task 17: Lang file, full registry check and final verification

Every task above registered its own ids incrementally. This task adds display names for all of
them (scrolls and the radial wheel both read these), asserts the full roster is present in one
place, and runs the complete suite end to end.

**Files:**
- Modify: `src/main/resources/assets/avatarbending/lang/en_us.json`
- Test: `src/test/java/com/avatarbending/ability/FireRosterTest.java`

**Interfaces:**
- Consumes: `Abilities.REGISTRY`
- Produces: nothing new — this is a coverage and naming pass

- [ ] **Step 1: Write the failing roster test**

```java
package com.avatarbending.ability;

import com.avatarbending.core.Element;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FireRosterTest {
    /** One id per canon ability #2-#13; every variant of that ability shares its base id's prefix. */
    private static final String[] BASE_IDS = {
            "avatarbending:fire_fists", "avatarbending:fire_stream", "avatarbending:fireball_barrage",
            "avatarbending:flame_knives", "avatarbending:blazing_ring", "avatarbending:fire_whip",
            "avatarbending:fire_blade", "avatarbending:flame_shield", "avatarbending:leg_forms",
            "avatarbending:flame_charge", "avatarbending:fire_breathing", "avatarbending:jet_propulsion",
            "avatarbending:lightning"
    };

    @Test
    void allThirteenFireAbilitiesHaveAtLeastOneRegisteredVariant() {
        Abilities.bootstrap();
        for (String baseId : BASE_IDS) {
            boolean present = Abilities.REGISTRY.forElement(Element.FIRE).stream()
                    .anyMatch(a -> a.id().equals(baseId));
            assertTrue(present, "missing base ability: " + baseId);
        }
    }

    @Test
    void everyFireAbilityHasAPositiveChiCostAndNonNegativeCooldown() {
        Abilities.bootstrap();
        for (Ability a : Abilities.REGISTRY.forElement(Element.FIRE)) {
            assertTrue(a.chiCost() > 0f, a.id() + " must cost chi");
            assertTrue(a.cooldownTicks() >= 0, a.id() + " must not have a negative cooldown");
        }
    }

    @Test
    void registrySizeMatchesTheFullFireRosterIncludingVariants() {
        Abilities.bootstrap();
        assertEquals(30, Abilities.REGISTRY.forElement(Element.FIRE).size(),
                "1 Fire Fists + 29 variants across the other twelve abilities");
    }
}
```

- [ ] **Step 2: Run it to make sure it fails or passes for the wrong reason**

Run: `./gradlew test --tests '*FireRosterTest*' --console=plain`
Expected: FAIL if any prior task's registration step was skipped — this test is the safety net
that catches a forgotten `REGISTRY.register(...)` line anywhere above.

- [ ] **Step 3: Fix any gap the test reveals**

If a base id is missing, the fix is always the same: find its task above and confirm both the
`public static final X Y = new X();` field and the `REGISTRY.register(Y);` line were added to
`Abilities.java` — this is the most common way a multi-variant ability task gets half-applied.

- [ ] **Step 4: Extend the lang file**

Add these entries to `src/main/resources/assets/avatarbending/lang/en_us.json` (merge into the
existing object from Plan 1A Task 9 — do not duplicate the `key.*`/`message.*` entries already there):

```json
"ability.avatarbending.fire_stream": "Fire Stream",
"ability.avatarbending.fire_stream_track": "Fire Stream (Tracking)",
"ability.avatarbending.fireball_barrage": "Fireball Barrage",
"ability.avatarbending.fireball_barrage_scatter": "Fireball Barrage (Scatter)",
"ability.avatarbending.flame_knives": "Flame Knives",
"ability.avatarbending.flame_knives_blowtorch": "Flame Knives (Blowtorch)",
"ability.avatarbending.flame_knives_heat_touch": "Flame Knives (Heat Touch)",
"ability.avatarbending.blazing_ring": "Blazing Ring",
"ability.avatarbending.blazing_ring_sun_warrior": "Blazing Ring (Sun Warrior Circle)",
"ability.avatarbending.fire_whip": "Fire Whip",
"ability.avatarbending.fire_whip_barrage": "Fire Whip (Barrage)",
"ability.avatarbending.fire_blade": "Fire Blade",
"ability.avatarbending.fire_blade_disc": "Fire Blade (Disc)",
"ability.avatarbending.flame_shield": "Flame Shield",
"ability.avatarbending.flame_shield_wall": "Flame Shield (Wall)",
"ability.avatarbending.flame_shield_sphere": "Flame Shield (Sphere)",
"ability.avatarbending.leg_forms": "Leg Forms",
"ability.avatarbending.leg_forms_dropkick": "Leg Forms (Dropkick)",
"ability.avatarbending.leg_forms_fire_bomb": "Leg Forms (Fire Bomb)",
"ability.avatarbending.flame_charge": "Flame Charge",
"ability.avatarbending.flame_charge_recoil": "Flame Charge (Recoil)",
"ability.avatarbending.fire_breathing": "Fire Breathing",
"ability.avatarbending.fire_breathing_wall": "Fire Breathing (Wall)",
"ability.avatarbending.fire_breathing_smoke": "Fire Breathing (Smokescreen)",
"ability.avatarbending.jet_propulsion": "Jet Propulsion",
"ability.avatarbending.jet_propulsion_air_walk": "Jet Propulsion (Air Walk)",
"ability.avatarbending.jet_propulsion_wall_run": "Jet Propulsion (Wall Run)",
"ability.avatarbending.lightning": "Lightning",
"ability.avatarbending.lightning_redirect": "Lightning (Redirection)"
```

- [ ] **Step 5: Run the full test suite**

Run: `./gradlew test --console=plain`
Expected: PASS, every test from Plan 1A plus every test added across this plan's seventeen
tasks — none skipped, none newly failing.

- [ ] **Step 6: Full build**

Run: `./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 7: Final in-game pass**

Run: `./gradlew runClient`.

```
/bending awaken fire
```

Open the radial wheel (Plan 1A Task 10) — it should now show a genuinely crowded selection
instead of Fire Fists alone. Learn a handful of ids across tiers with `/bending learn` and
confirm: no ability crashes the client or server on use, every construct-based ability
(Fireball Barrage, Blazing Ring, Sun Warrior variant, Fire Whip, Flame Shield, Fire Breathing,
Lightning) spawns and despawns cleanly with no leaked entities after its life ends (check with
`/forge entities` or the F3 entity count before and after), and every world-editing ability
respects claim protection: `/gamerule sendCommandFeedback false` off, place a
`golden_apple`-marked WorldGuard-style region if available, or simplest — stand just outside
spawn protection in a fresh world (`/gamerule spawnRadius 16`, default) and confirm Fire Stream
and Flame Charge cannot ignite blocks inside the protected radius while they still work outside
it.

- [ ] **Step 8: Commit**

```bash
git add -A
git commit -m "feat(ability): finish the Fire ability roster with lang entries and a full roster test"
```

---

## What this plan deliberately does not include

| Concern | Owner |
|---|---|
| Real particle/ribbon visuals replacing vanilla placeholders | Plan 1B |
| playerAnimator windup/release/recover clips for every ability | Plan 1C |
| The Dancing Dragon master-gate structure and the Ran/Shaw Eternal Flame rite | Plan 1E |
| Caldera town, Sun Warrior ruins, armor, items, ElevenLabs sound pass | Plan 1E |
| A full projectile-intercept model for Flame Shield's "deflection" (see Task 12) | later polish pass, once real projectile visuals exist to intercept |
| Water/Earth/Air chi conditions and passives | Phases 2-4 |

## Self-Review

**1. Spec coverage.** All twelve remaining Fire abilities (#2-#13) are implemented against the
Fire spec section 2 table, each with the inputs the spec lists: Fire Stream (L, R-track), 
Fireball Barrage (L, R-scatter), Flame Knives (L, R-blowtorch, shift-heat-touch), Blazing Ring
(L, R-suspended), Fire Whip (L with charge-scaled reach, R-barrage), Fire Blade (L, R-disc),
Flame Shield (hold-L-deflect, R-wall, shift-sphere at Master), Leg Forms (L covering both
somersault-grounded and spiral-flare-airborne, R-dropkick, shift-fire-bomb), Flame Charge (L,
R-recoil), Fire Breathing (hold-L-cone, R-wall, shift-smoke), Jet Propulsion (hold-L-flight,
R-air-walk, shift-wall-run), and Lightning (hold-L-charge-then-bolt, R-redirect). The
`BendingConstruct` entity base (Task 1) is used by six of them (Fireball Barrage, Blazing Ring,
Fire Whip, Flame Shield, Fire Breathing, Lightning), matching master spec 5.2's "several fire
abilities need it" rather than forcing every ability onto it. Fire's chi conditions (Task 4) —
daytime/noon peak, hot/dry biomes, near lava or fire, Nether, night, rain, snow, cold biomes,
water, full moon, solar eclipse — are implemented exactly against the Fire spec's chi
conditions table, with the solar eclipse itself a declared deviation (no vanilla equivalent
exists) rather than a silently invented bending technique. All five passives are present:
solar attunement (`FireChiConditions.solarDamageMultiplier`, wired through `FireDamage`),
Breath of Fire (Task 3, negates cold/wet and clears freeze ticks), fan-the-flame (Task 5, a
real spread mechanic, not cosmetic), proper form (`FirePassives.formMultiplier`), and blue fire
(`FirePassives.blueFireUnlocked`, Master-gated). World interaction (master spec 5.4) is
centralized in `FireWorldEdit`: ignite, melt ice, remove snow, burn leaves/grass/crops, light
campfires/candles, heat-transform (sand-glass, cobblestone-stone, clay-terracotta), and
melt-metal, every one of them vetoable via `BlockEvent.BreakEvent`/`ForgeEventFactory.onBlockPlace`
with the bending player as actor, capped via `BlockEditBudget`, skipping block entities, and
never dropping items.

**2. Placeholder scan.** Every ability uses vanilla particles (`FLAME`, `LAVA`, `LARGE_SMOKE`,
`CRIT`, `END_ROD`, `SOUL_FIRE_FLAME` where relevant) and vanilla sounds, stated once in Global
Constraints and not re-flagged per task. Every `BendingConstruct` subclass gets a `NoopRenderer`
(Task 1), explicitly commented as a Plan 1B/1C placeholder. `FlameShield`'s "deflection" is a
named, explicit simplification (damages attackers in melee range rather than intercepting
projectiles) rather than a silent shortcut. No "TODO", no "add error handling", no "similar to
Task N" appears anywhere above — every step has complete code.

**3. Type consistency.** Every `ServerAbility` implementation uses the exact
`AbilityContext(ServerPlayer player, BenderState state, float charge)` record from Plan 1A
Task 8, unchanged. Every damage call goes through `FireDamage.scale(ServerPlayer, MasteryTier,
float)`, which itself composes `FirePassives.totalDamageMultiplier` and
`FireChiConditions.solarDamageMultiplier` — both pure functions exercised directly by
`FirePassivesTest` and `FireChiConditionsTest`, so a bug in either shows up without launching
the game. Every `BendingConstruct` subclass constructor matches its `EntityType.Builder.of`
factory reference exactly (`(EntityType<? extends X>, Level) -> X`). `ModEntities` and
`ConstructRenderers` grow by exactly one registration per construct-owning task, mirroring how
Plan 1A's `Net.register()` grew by one line per new packet. `Abilities.java` gains one
`public static final` field and one `REGISTRY.register(...)` call per id across all seventeen
tasks; `FireRosterTest` (Task 17) is the safety net that fails loudly if any single one of
those thirty registrations is missing.

**One gap found and fixed during review:** `LightningBoltConstruct.strike()` originally called
`EntityType.LIGHTNING_BOLT.create(level)` twice by accident while drafting (once to check
non-null, once to actually use) — fixed to a single call whose result is null-checked before use,
matching the null-safety pattern `BendingConstruct.spawn` already uses for its own `type.create(level)`.

**4. 1.20.1 / Forge 47.4.23 API names flagged for verification, not silently guessed:**
`Tags.Biomes.IS_HOT` / `IS_COLD` (Forge biome tag names may be split into `_OVERWORLD`/`_NETHER`
variants), `Biome#coldEnoughToSnow(BlockPos)`, `CompoundTag#hasUUID(String)`,
`BlockEvent.BreakEvent`'s exact constructor signature, `BlockTags.CROPS`,
`EntityStruckByLightningEvent`'s package and accessor name, `LightningBolt#setCause(ServerPlayer)`,
`DamageSources#lightningBolt()`, and `Vec3#yRot(float)`'s rotation sign convention. None of these
block the plan's logic — each is isolated to one call site — but each should be confirmed
against the actual 1.20.1/Forge 47.4.23 deobfuscated sources during Task 1/2/4/16
implementation rather than assumed correct from memory.

---

## API verification (added by the controller, 2026-09-18)

Every name the plan author flagged was checked against the real 1.20.1 official mappings
(`build/createMcpToSrg/output.tsrg`) and the Forge 47.4.23 sources jar.

**ALL NINE FLAGGED NAMES ARE CORRECT. No corrections needed.**

| Flagged name | Verdict |
|---|---|
| `Tags.Biomes.IS_HOT` / `IS_COLD` | ✅ both present in Forge 47.4.23 `Tags.java` |
| `Biome.coldEnoughToSnow` | ✅ present |
| `CompoundTag.hasUUID` | ✅ present |
| `BlockEvent.BreakEvent` | ✅ present |
| `BlockTags.CROPS` | ✅ present |
| `EntityStruckByLightningEvent` | ✅ present |
| `LightningBolt.setCause` | ✅ present |
| `DamageSources.lightningBolt` | ✅ present |
| `Vec3.yRot` | ✅ present |

Implement against these as written.

---

## AMENDMENTS FROM PLAN 1A's FINAL REVIEW (controller, 2026-09-18)

### AMENDMENT 1 — fire damage must not be a generic melee attack

`FireFists` deals damage with `level.damageSources().playerAttack(player)`, which is **not** in
the `minecraft:is_fire` damage type tag. Consequences: Fire Resistance does not reduce it; blazes,
magma cubes, wither skeletons and the Wither take full damage from a fire blast; Protection rather
than Fire Protection mitigates it; thorns triggers. Meanwhile the very next line calls
`setSecondsOnFire`, which **is** a no-op against fire-immune mobs — so the ability's two effects
currently disagree about what fire is.

This plan already lists a `FireDamage` helper. Make it the **first** thing implemented, before any
of the twelve abilities, and register a proper custom damage type in the `is_fire` tag. Fix
`FireFists` in the same task: it is the reference implementation the other twelve get
pattern-matched against.

### AMENDMENT 2 — `Targeting` has only three of the six primitives this plan needs

Master spec 5.2 names six: `raycastEntity`, `raycastBlock`, `cone`, `sphere`, `surfacePick`,
`tether`. Plan 1A shipped `raycastEntity` and `lookPoint`, and its final review added `lookBlock`
(returning a full `BlockHitResult`) while fixing a Critical ignition bug caused precisely by
`lookPoint` discarding the hit face.

This plan needs the rest: **cone** for Fire Breathing and the widened Fire Stream, **sphere** for
Blazing Ring's AoE, **surfacePick** for placing Flame Shield walls and the Sun Warrior ring, and
**tether** for Fire Whip's grab-and-pull. Add them to `Targeting` as one early task rather than
letting each ability hand-roll its aiming — that drift is what the primitives exist to prevent.

**Learn from the bug that was just fixed:** any primitive resolving a block must return or respect
the **hit face**. Seeding a position with `BlockPos.containing(hitLocation)` lands *inside* the hit
block for +X, +Y and +Z rays and silently does nothing — it only works when aiming downward, which
is why the original GameTest missed it. Use `hit.getBlockPos().relative(hit.getDirection())`.

### AMENDMENT 3 — `FireWorldEdit` must copy the CORRECTED block-edit routine

This plan generalises `FireFists.igniteAt` into a `FireWorldEdit` used by all twelve abilities.
That routine was wrong in two ways and has since been fixed — copy the fixed version:

1. **Event ordering.** Forge's contract is snapshot → **set the block** → post
   `ForgeEventFactory.onBlockPlace` → `snapshot.restore(true, false)` on veto. Posting the event
   before setting the block makes every listener see a placement of `minecraft:air`, because
   `BlockSnapshot.getCurrentBlock()` reads level state live at event-construction time. Verified
   against the Forge 47.4.23 sources.
2. **Real hit face** as the `placedAgainst` argument, not a hard-coded `Direction.UP`.

### AMENDMENT 4 — nobody owns the input mapping, and this plan needs it decided

Master spec 5.3 says left click fires and right click is the modifier. Plan 1A bound `V` to fire
and `R` to the wheel. This plan resolves the *wire* question well — modifier and shift variants
each get their own ability id — but explicitly punts *which physical input sends which id* back to
`KeyBinds` as "Plan 1A/1E territory". Plan 1A is finished and did not decide it.

**Decide it in this plan**, as an early task, because thirteen abilities times up to three variants
is where the decision actually bites. Also confirm the consequence: a variant with its own ability
id will be refused by `hasLearned` unless learning teaches the whole variant family — so either
`ScrollItem` teaches all variants of an ability at once, or the wheel must only offer variants the
player has actually learned.

---

## AMENDMENTS FROM PLAN 1B's FINAL REVIEW (controller, 2026-09-18)

Plan 1B (VFX engine) is merged. These findings were deferred into this plan because they bite
exactly when twelve more abilities start emitting effects.

**A. Adding an effect shape currently means editing four places (1B's R3).** A new record in the
sealed `VfxSpec`, a branch in `SPlayVfxPacket.encode`, a hand-numbered case in `decode`, and an
`instanceof` in `ClientVfxHandler.play`. Twelve abilities will turn that into a long manual
dispatch that must stay in sync across a wire format. Before adding abilities, collapse it: a
codec registry keyed by `ResourceLocation`, or one generic emitter-description record as master
spec 5.2 actually describes (emitter shape, sprite, lifetime, turbulence, colour ramp, light).

**B. The client handler reaches into a specific ability (1B's I6).** `ClientVfxHandler` calls
`FireFists.particleCountFor`. With twelve abilities it would import every one. Move the base count
onto the spec and the scaling into `primitive/`.

**C. Colour is thrown away (1B's I4).** `FlameParticleOptions` transmits r/g/b and the provider
discards it; colour comes only from `FlameParticle`'s static ramp. Blue fire at full mastery (a
canon Fire passive in this plan) cannot work until the options' colour is honoured. Also note the
sprite sheet bakes orange into the texture while the ramp multiplies again (1B's M11) — a
greyscale sprite plus ramp-only colour fixes both.

**D. Ribbons need arbitrary arcs (1B's R4).** The only ribbon consumer passes three collinear
points, so no curve is ever drawn. Fire Whip and Fire Blade must send their own control points in
the spec. The geometry side (`Spline`, `RibbonMath`) is already correct and tested.

**E. All ribbons share one triangle strip (1B's I7).** Separate ribbons are joined by
non-degenerate bridging triangles, invisible today only because every ribbon's alpha reaches ~0 at
both ends. A ribbon with a bright tip — Fire Whip — will draw stray world-spanning polygons. End the
batch per ribbon, or switch to `TRIANGLES`.

**F. Sustained effects need a handle (1B's R2).** Fire Breathing (a held cone), Fire Stream and
Blazing Ring's suspended circle need start/update/stop. Nothing today can stop an effect once sent.

**G. Heat haze ignores position (1B's I2).** `markHeatSource` discards its position, so any cast
within tracking range — behind you, through a wall — wobbles the whole screen. With twelve
abilities and several players this becomes permanent. Gate on distance and frustum at minimum.

**H. `FlameParticle.age` shadows `Particle.age` (1B's M1).** `setSpriteFromAge` reads the
superclass field, which never advances, so it is a no-op. The first multi-sprite particle this plan
adds will freeze on frame 0. Rename the field.

**I. Two `client.*` classes load on a dedicated server (1B's I8).** `VfxConfig.register()` is
called from the common mod constructor and `ModParticles` imports `FlameParticleOptions`. Both are
safe only because neither happens to import a client type. Move them to a common package before
adding more registrations.
