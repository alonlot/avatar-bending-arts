package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.fire.BlazingRingMath;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.entity.fire.BlazingRingConstruct;
import com.avatarbending.network.AnimationSync;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.registry.FireEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.AbilityGameTestSupport.cast;
import static com.avatarbending.gametest.AbilityGameTestSupport.freshFireState;
import static com.avatarbending.gametest.AbilityGameTestSupport.spawnCaster;
import static com.avatarbending.gametest.ProjectileGameTestSupport.AttackLog;
import static com.avatarbending.gametest.ProjectileGameTestSupport.blockAttacksOn;
import static com.avatarbending.gametest.ProjectileGameTestSupport.logAttacksOn;

/**
 * Plan 1D Task 9: Blazing Ring (Fire spec ability 5). L = the instant 360 degree low spin kick
 * ({@code BlazingRing}), R = the Sun Warrior's suspended burning circle
 * ({@code BlazingRingSunWarrior}, a {@code BlazingRingConstruct}). Every cast goes through the real
 * {@code AbilityCaster} ({@link AbilityGameTestSupport#cast}); the caster has Blazing Ring learned
 * and equipped at Novice (it is a Novice ability), and the circle is cast by its own id exactly as
 * the modifier key would send it.
 *
 * <p>Geometry: casters stand on a stone floor (feet y = 1, eye y = 2.62) and are NOT in the level
 * (see {@link AbilityGameTestSupport#spawnCaster}). Targets are husks (1.95 tall, 0.6 wide, no
 * daylight burning) standing on the floor. A husk spawned with {@code spawnWithNoFreeWill} has no AI:
 * it never walks or falls, so velocity set on it stays put and can be read back. To prove
 * Blazing Ring's OWN knockback (not vanilla's hurt-knockback, which also pushes away from the
 * attacker), tests that read velocity cancel Forge's {@code LivingKnockBackEvent} for their targets.
 *
 * <p>WRITTEN, NOT RUN (the controller runs GameTests once per merged batch); each test names the
 * production line that turns it red.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class BlazingRingGameTests {

    private static final String RING = "avatarbending:blazing_ring";
    private static final String CIRCLE = "avatarbending:blazing_ring_sun_warrior";
    private static final ResourceLocation CIRCLE_ID = new ResourceLocation(CIRCLE);

    private BlazingRingGameTests() {}

    private static BenderState novice() {
        return freshFireState(MasteryTier.NOVICE, RING);
    }

    private static LivingEntity husk(GameTestHelper helper, int x, int z) {
        return helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(x, 1, z));
    }

    /** The live circles cast by {@code caster}; filtered by owner because tests of one batch share a level. */
    private static List<BlazingRingConstruct> circlesOf(GameTestHelper helper, ServerPlayer caster) {
        AABB wide = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(64.0);
        return helper.getLevel().getEntitiesOfClass(BlazingRingConstruct.class, wide,
                c -> caster.getUUID().equals(c.ownerId()));
    }

    /** Cancels vanilla's hurt-knockback for the given entities while open; see the class javadoc. */
    private static AutoCloseable noVanillaKnockback(Set<LivingEntity> targets) {
        Consumer<LivingKnockBackEvent> listener = e -> {
            if (targets.contains(e.getEntity())) e.setCanceled(true);
        };
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, LivingKnockBackEvent.class, listener);
        return () -> MinecraftForge.EVENT_BUS.unregister(listener);
    }

    private static void closeQuietly(AutoCloseable closeable) {
        try {
            closeable.close();
        } catch (Exception e) {
            throw new IllegalStateException(e); // unregistering a listener cannot fail
        }
    }

    private static long fireBlocksInTestArea(GameTestHelper helper) {
        long n = 0;
        for (int x = 0; x < AbilityGameTestSupport.WIDTH; x++) {
            for (int y = 0; y < 6; y++) {
                for (int z = 0; z < AbilityGameTestSupport.DEPTH; z++) {
                    if (helper.getBlockState(new BlockPos(x, y, z)).is(Blocks.FIRE)) n++;
                }
            }
        }
        return n;
    }

    // ==================================================================
    // L - the spin kick
    // ==================================================================

    // ------------------------------------------------------------------
    // L: a full circle. Four husks 2 blocks away on the four compass sides (including straight
    // BEHIND the caster) are all hurt in the tick of the cast, and each is thrown straight away from
    // the caster: BlazingRing's own push (vanilla's is cancelled), outward and up. The cast emits
    // exactly one cast-time effect (that play carries the release clip).
    // Red if: BlazingRing.execute stops calling target.hurt (health), drops or mis-signs the
    // knockback (velocity), restricts the sweep to a cone, or drops ctx.vfx().play (emission count).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "blazingring")
    public static void kickHurtsEveryoneAroundTheCasterAndThrowsThemOutward(GameTestHelper helper) throws Exception {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 6, 1, 6, 0f, 0f);
        LivingEntity north = husk(helper, 6, 4);  // -Z
        LivingEntity south = husk(helper, 6, 8);  // +Z
        LivingEntity west = husk(helper, 4, 6);   // -X
        LivingEntity east = husk(helper, 8, 6);   // +X
        List<LivingEntity> all = List.of(north, south, west, east);
        float[] start = new float[4];
        for (int i = 0; i < 4; i++) start[i] = all.get(i).getHealth();
        int emissionsBefore = AnimationSync.vfxEmissions(caster);

        try (AutoCloseable ignored = noVanillaKnockback(Set.copyOf(all))) {
            helper.assertTrue(cast(caster, novice(), RING, 0f), "setup: the kick must be accepted");
        }

        for (int i = 0; i < 4; i++) {
            helper.assertTrue(all.get(i).getHealth() < start[i],
                    "the kick must hurt creature " + i + " in the tick it is cast (it is not a projectile)");
        }
        double push = BlazingRingMath.SWEEP_KNOCKBACK - 0.05;
        helper.assertTrue(north.getDeltaMovement().z < -push, "north husk must be thrown -Z, got " + north.getDeltaMovement());
        helper.assertTrue(south.getDeltaMovement().z > push, "south husk must be thrown +Z, got " + south.getDeltaMovement());
        helper.assertTrue(west.getDeltaMovement().x < -push, "west husk must be thrown -X, got " + west.getDeltaMovement());
        helper.assertTrue(east.getDeltaMovement().x > push, "east husk must be thrown +X, got " + east.getDeltaMovement());
        for (LivingEntity e : all) {
            helper.assertTrue(e.getDeltaMovement().y > BlazingRingMath.SWEEP_LIFT - 0.05,
                    "every husk must be lifted as well, got " + e.getDeltaMovement());
        }
        helper.assertTrue(AnimationSync.vfxEmissions(caster) == emissionsBefore + 1,
                "the cast must emit exactly one cast-time effect (it carries the release clip), got "
                        + (AnimationSync.vfxEmissions(caster) - emissionsBefore));
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // L: only the low circle is hit. Caster at (8,1,6): a control husk 2 ahead is hurt; one 5 blocks
    // away (out of reach), and one 2 away but lifted to 3 blocks above the floor (a mob flying
    // overhead) are not. The lifted husk is placed in the tick of the cast, so it has not fallen.
    // Red if: BlazingRingMath.inSweep loses its radius test or its vertical band (any bystander is
    // hurt: the plan's sphere would hurt the overhead one), or goes false for everything (control).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "blazingring")
    public static void kickHurtsOnlyWhatIsWithinReachAndLow(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 8, 1, 6, 0f, 0f);
        LivingEntity inReach = husk(helper, 8, 8);
        LivingEntity tooFar = husk(helper, 8, 11);     // nearest face 4.7 blocks away
        LivingEntity overhead = husk(helper, 10, 6);   // 2 blocks away, then lifted
        overhead.setPos(overhead.getX(), overhead.getY() + 3.0, overhead.getZ());
        float[] start = {inReach.getHealth(), tooFar.getHealth(), overhead.getHealth()};

        helper.assertTrue(cast(caster, novice(), RING, 0f), "setup: the kick must be accepted");

        helper.assertTrue(inReach.getHealth() < start[0], "the control target within reach must be hurt");
        helper.assertTrue(tooFar.getHealth() == start[1], "a target beyond the kick's reach must not be hurt");
        helper.assertTrue(overhead.getHealth() == start[2],
                "a creature three blocks above the floor is above a LOW kick (the plan's sphere hit it)");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // L: cover matters. A husk directly behind a two-high stone wall is spared; an exposed one at
    // the same distance on the other side is hurt (so the cast demonstrably ran).
    // Red if BlazingRing.canReach / the block clip is removed (the sheltered husk is hurt).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "blazingring")
    public static void kickDoesNotReachThroughAWall(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        helper.setBlock(2, 1, 4, Blocks.STONE);
        helper.setBlock(2, 2, 4, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity sheltered = husk(helper, 2, 5);  // box nearest face 2.7 away: in reach, only the wall stops it
        LivingEntity exposed = husk(helper, 0, 2);    // 2 blocks to the -X side, nothing between
        float shelteredStart = sheltered.getHealth();
        float exposedStart = exposed.getHealth();

        helper.assertTrue(cast(caster, novice(), RING, 0f), "the cast itself must be accepted");

        helper.assertTrue(exposed.getHealth() < exposedStart, "control: the exposed husk must be hurt");
        helper.assertTrue(sheltered.getHealth() == shelteredStart, "a wall between caster and target must stop the kick");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // L: the damage is real fire-bending damage from the caster (Amendment 1): in minecraft:is_fire,
    // naming the caster. A fire-immune blaze takes nothing AND is not knocked back (a refused hit does
    // nothing more: milestone review M1), while a husk beside it is thrown.
    // Red if BlazingRing deals damageSources().playerAttack(...) instead of FireDamage.source (source
    // type / tag / health), or if the knockback is no longer gated on target.hurt(...) (the blaze moves).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "blazingring")
    public static void kickIsFireBendingDamageAndARefusedHitIsNotKnockedBack(GameTestHelper helper) throws Exception {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 5));
        LivingEntity blaze = helper.spawnWithNoFreeWill(EntityType.BLAZE, new BlockPos(3, 1, 4));
        float blazeStart = blaze.getHealth();
        Vec3 blazeVelocity = blaze.getDeltaMovement();
        AttackLog huskLog = logAttacksOn(husk);
        AttackLog blazeLog = logAttacksOn(blaze);
        try (AutoCloseable ignored = noVanillaKnockback(Set.of(husk, blaze))) {
            helper.assertTrue(cast(caster, novice(), RING, 0f), "setup: the kick must be accepted");
            DamageSource source = huskLog.sources.isEmpty() ? null : huskLog.sources.get(0);
            helper.assertTrue(source != null, "the husk must have been attacked");
            helper.assertTrue(source.is(FireDamage.FIRE_BENDING), "must be avatarbending:fire_bending, got "
                    + source.type().msgId());
            helper.assertTrue(source.is(DamageTypeTags.IS_FIRE), "must be in minecraft:is_fire");
            helper.assertTrue(source.getEntity() == caster, "the causing entity must be the bender");
            helper.assertTrue(blazeLog.sources.size() == 1 && blazeLog.sources.get(0).is(FireDamage.FIRE_BENDING),
                    "setup: the blaze must have been kicked once with fire-bending damage, or 'no damage' proves nothing");
            helper.assertTrue(blaze.getHealth() == blazeStart, "a fire-immune blaze must take no damage");
            helper.assertTrue(blaze.getDeltaMovement().equals(blazeVelocity),
                    "a refused hit must not be knocked back, but the blaze moved: " + blaze.getDeltaMovement());
            helper.assertTrue(husk.getDeltaMovement().z > 0.3, "control: the husk that WAS hurt is thrown away");
        } finally {
            huskLog.close();
            blazeLog.close();
        }
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // L: a hit another system vetoes (claim mod, PvP off: LivingAttackEvent cancelled) deals no damage
    // and no knockback.
    // Red if the knockback is applied without checking target.hurt(...)'s result.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "blazingring")
    public static void kickVetoedByAnotherSystemDoesNothingToTheTarget(GameTestHelper helper) throws Exception {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = husk(helper, 2, 5);
        float start = target.getHealth();
        Vec3 velocity = target.getDeltaMovement();
        try (AttackLog veto = blockAttacksOn(target); AutoCloseable ignored = noVanillaKnockback(Set.of(target))) {
            helper.assertTrue(cast(caster, novice(), RING, 0f), "setup: the cast itself is accepted");
            helper.assertTrue(!veto.sources.isEmpty(), "setup: the target must have been attacked (and the attack vetoed)");
            helper.assertTrue(target.getHealth() == start, "the vetoed attack must do no damage");
            helper.assertTrue(target.getDeltaMovement().equals(velocity), "the vetoed attack must not push the target");
        }
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // L: chi, cooldown and tier. 10 chi per cast; a 30 tick cooldown refuses an immediate repeat
    // without spending; a NOVICE can cast it (it is a Novice ability).
    // Red if chiCost() changes (exact amount), cooldownTicks() becomes 0, or requiredTier() rises
    // above NOVICE (the Novice cast is refused).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "blazingring")
    public static void kickSpendsChiHasACooldownAndNeedsOnlyNovice(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        BenderState state = novice();
        float chi0 = state.chi().get();
        helper.assertTrue(cast(caster, state, RING, 0f), "a Novice must be able to cast Blazing Ring");
        helper.assertTrue(Math.abs((chi0 - state.chi().get()) - 10f) < 0.001f,
                "a kick must cost exactly 10 chi, cost " + (chi0 - state.chi().get()));
        float chi1 = state.chi().get();
        helper.assertFalse(cast(caster, state, RING, 0f), "an immediate second kick must hit the cooldown");
        helper.assertTrue(state.chi().get() == chi1, "a refused cast must not spend chi");
        helper.assertFalse(state.cooldowns().isReady(RING), "the kick must be on cooldown");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // L: the ring of fire on the ground. Open stone floor: at least 10 of the 12 ring points ignite
    // (adjacent points can share a block), all at the edge of the sweep (2.5-4.5 blocks from the
    // caster, never in the middle), none inside the kicked area's centre.
    // Red if: BlazingRing.igniteRing is dropped, or seeds pos.below() as the plan did (the floor is
    // never air: zero fires), or the radius / budget change (count / distance).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "blazingring")
    public static void kickLeavesARingOfFireAtTheEdgeOfTheSweep(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 8, 1, 6, 0f, 0f);

        helper.assertTrue(cast(caster, novice(), RING, 0f), "setup: the kick must be accepted");

        List<BlockPos> fires = new ArrayList<>();
        for (int x = 0; x < AbilityGameTestSupport.WIDTH; x++) {
            for (int z = 0; z < AbilityGameTestSupport.DEPTH; z++) {
                if (helper.getBlockState(new BlockPos(x, 1, z)).is(Blocks.FIRE)) fires.add(new BlockPos(x, 1, z));
            }
        }
        helper.assertTrue(fires.size() >= 10 && fires.size() <= BlazingRingMath.FIRE_BLOCK_BUDGET,
                "the kick must leave a ring of 10-" + BlazingRingMath.FIRE_BLOCK_BUDGET + " fires, got " + fires.size());
        for (BlockPos p : fires) {
            double d = Math.hypot(p.getX() + 0.5 - 8.5, p.getZ() + 0.5 - 6.5);
            helper.assertTrue(d >= 2.5 && d <= 4.5,
                    "every fire must be on the edge of the sweep, but " + p + " is " + d + " from the caster");
        }
        helper.assertTrue(fireBlocksInTestArea(helper) == fires.size(), "no fire above or below the floor row");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // L: ground fire is vetoable and capped. Every placement is offered to Forge's place event with the
    // CASTER as the actor; a listener that cancels them all leaves no fire; the attempts never exceed
    // the budget.
    // Red if the ring bypasses FireWorldEdit (no event is seen / the fire stays), loses the actor,
    // or the budget is removed (attempts > cap).
    // ------------------------------------------------------------------
    // L: the kick's ring of fire respects cover. A two-high stone wall stands at x = 10 across the whole
    // test floor, 1.5 blocks east of the caster at (8,1,6) (centre x 8.5, kick radius 3.5). The ground
    // spots east of the wall (x = 11, 12) have no cover-free line from the caster's waist and must stay
    // unlit; the open west side is lit (so the cast demonstrably ran).
    // Red if BlazingRing.igniteRing loses its `clear(level, player, waist, spot)` check: the spots
    // behind the wall are lit through it.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "blazingring")
    public static void kickFireIsNotLitBehindAWall(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        for (int z = 0; z < AbilityGameTestSupport.DEPTH; z++) {
            for (int y = 1; y <= 2; y++) helper.setBlock(10, y, z, Blocks.STONE);
        }
        ServerPlayer caster = spawnCaster(helper, 8, 1, 6, 0f, 0f);

        helper.assertTrue(cast(caster, novice(), RING, 0f), "setup: the kick must be accepted");

        long west = 0, behindWall = 0;
        for (int x = 0; x < AbilityGameTestSupport.WIDTH; x++) {
            for (int y = 0; y < 6; y++) {
                for (int z = 0; z < AbilityGameTestSupport.DEPTH; z++) {
                    if (!helper.getBlockState(new BlockPos(x, y, z)).is(Blocks.FIRE)) continue;
                    if (x < 10) west++;
                    if (x > 10) behindWall++;
                }
            }
        }
        helper.assertTrue(west > 0, "control: the open side of the ring must be lit");
        helper.assertTrue(behindWall == 0, "no fire may be lit behind the wall, found " + behindWall);
        helper.succeed();
    }

    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "blazingring")
    public static void kickFireIsVetoableCappedAndAttributedToTheCaster(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 8, 1, 6, 0f, 0f);
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        List<BlockPos> attempts = new ArrayList<>();
        boolean[] foreignActor = {false};
        Consumer<BlockEvent.EntityPlaceEvent> listener = e -> {
            // Only placements on this test's own floor row: GameTests of one batch share a level.
            BlockPos p = e.getPos();
            boolean mine = p.getY() == origin.getY() + 1
                    && p.getX() >= origin.getX() && p.getX() < origin.getX() + AbilityGameTestSupport.WIDTH
                    && p.getZ() >= origin.getZ() && p.getZ() < origin.getZ() + AbilityGameTestSupport.DEPTH;
            if (!mine) return;
            if (e.getEntity() != caster) {
                foreignActor[0] = true;
                return;
            }
            attempts.add(p.immutable());
            e.setCanceled(true);
        };
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, BlockEvent.EntityPlaceEvent.class, listener);
        try {
            helper.assertTrue(cast(caster, novice(), RING, 0f), "setup: the kick must be accepted");
        } finally {
            MinecraftForge.EVENT_BUS.unregister(listener);
        }
        helper.assertTrue(attempts.size() >= 10, "the ring must offer its fires to the place event, saw " + attempts.size());
        helper.assertTrue(attempts.size() <= BlazingRingMath.FIRE_BLOCK_BUDGET,
                "the cast must respect its block cap of " + BlazingRingMath.FIRE_BLOCK_BUDGET + ", saw " + attempts.size());
        helper.assertFalse(foreignActor[0], "every placement must name the caster as the actor");
        helper.assertTrue(fireBlocksInTestArea(helper) == 0, "a vetoed ring must leave no fire at all");
        helper.succeed();
    }

    // ==================================================================
    // R - the Sun Warrior circle
    // ==================================================================

    // ------------------------------------------------------------------
    // R: aimed at open air, ONE circle hangs where the caster looks (the end of the 6 block ray), it is
    // still there halfway through its life and gone after it; the cast emitted one cast-time effect.
    // Red if: the spawn is dropped (no circle), the placement ignores the look (position), the life is
    // not RING_LIFE_TICKS (alive/gone checks), or ctx.vfx().play is dropped (emission count).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "blazingring", timeoutTicks = 200)
    public static void circleHangsWhereAimedPersistsThenExpires(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 4, 1, 2, 0f, 0f); // looking +Z, level: no block within 6
        int emissionsBefore = AnimationSync.vfxEmissions(caster);

        helper.assertTrue(cast(caster, novice(), CIRCLE, 0f), "setup: the circle must be accepted");
        List<BlazingRingConstruct> rings = circlesOf(helper, caster);
        helper.assertTrue(rings.size() == 1, "the cast must spawn exactly one circle, got " + rings.size());
        BlazingRingConstruct ring = rings.get(0);
        Vec3 eye = caster.getEyePosition();
        Vec3 expected = eye.add(0, 0, BlazingRingMath.RING_RANGE);
        helper.assertTrue(ring.position().distanceTo(expected) < 0.01,
                "the circle must hang at the end of the look ray " + expected + ", but is at " + ring.position());
        helper.assertTrue(CIRCLE_ID.equals(ring.abilityId()), "the circle carries the variant's id");
        helper.assertTrue(AnimationSync.vfxEmissions(caster) == emissionsBefore + 1,
                "the cast must emit exactly one cast-time effect (it carries the circle's release clip)");

        helper.runAfterDelay(BlazingRingMath.RING_LIFE_TICKS / 2, () -> {
            helper.assertTrue(circlesOf(helper, caster).size() == 1, "the circle must still hang halfway through its life");
            helper.runAfterDelay(BlazingRingMath.RING_LIFE_TICKS / 2 + 4, () -> {
                helper.assertTrue(circlesOf(helper, caster).isEmpty(), "the circle must be gone after its life");
                helper.succeed();
            });
        });
    }

    // ------------------------------------------------------------------
    // R: aimed at the floor, the circle's centre hangs RING_HANG above the surface that was hit (surfacePick
    // with the real face), not inside it.
    // Red if BlazingRingSunWarrior.ringCentre drops the hang offset (centre y = 1.0, the floor top) or
    // seeds the position from BlockPos.containing (a block off).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "blazingring")
    public static void circleAimedAtTheFloorHangsAboveIt(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 4, 1, 2, 0f, 45f); // pitch 45: looking down at the floor
        double floorTop = helper.absolutePos(new BlockPos(0, 1, 0)).getY();

        helper.assertTrue(cast(caster, novice(), CIRCLE, 0f), "setup: the circle must be accepted");
        List<BlazingRingConstruct> rings = circlesOf(helper, caster);
        helper.assertTrue(rings.size() == 1, "the cast must spawn exactly one circle, got " + rings.size());
        helper.assertTrue(Math.abs(rings.get(0).getY() - (floorTop + BlazingRingMath.RING_HANG)) < 0.01,
                "the circle must hang " + BlazingRingMath.RING_HANG + " above the floor it was aimed at (" + floorTop
                        + "), but is at y " + rings.get(0).getY());
        rings.get(0).discard();
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // R: what touches the circle is burned, and only that. Circle centre (8.5, 2.62, 8.5) (cast from
    // (8,1,2) looking +Z). A husk ON the line, one in the safe middle, one far outside, plus one with
    // the OWNER's UUID on the line (the owner's own circle never burns its owner). After a few ticks:
    // the on-line husk is hurt, set alight and thrown outward (-Z, Blazing Ring's own push); the
    // others, including the owner, are untouched.
    // Red if: BlazingRingConstruct.constructTick stops hitting (health), the band test is a disc
    // instead of a ring (the middle husk is hurt), the radius is wrong (outside is hurt / on-line is
    // not), the owner filter is lost (owner husk hurt), the ignite is dropped, or the push is.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "blazingring")
    public static void circleBurnsWhatTouchesItNotTheInsideNorTheOutsideNorTheOwner(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 8, 1, 2, 0f, 0f);
        LivingEntity onLine = husk(helper, 8, 6);    // box z 6.2-6.8; the band's near edge is at z 6.7-6.3
        LivingEntity inside = husk(helper, 8, 8);    // the middle of the circle
        LivingEntity outside = husk(helper, 13, 8);  // 4.5 blocks from the middle
        Husk ownerLookalike = EntityType.HUSK.create(helper.getLevel());
        helper.assertTrue(ownerLookalike != null, "setup: a husk must be creatable");
        ownerLookalike.setNoAi(true);
        ownerLookalike.setUUID(caster.getUUID());     // owner immunity is by UUID (it survives a relog)
        Vec3 where = helper.absoluteVec(new Vec3(10.5, 1.0, 6.5)); // 2.4 from the middle: on the band
        ownerLookalike.moveTo(where.x, where.y, where.z);
        helper.getLevel().addFreshEntity(ownerLookalike);
        float[] start = {onLine.getHealth(), inside.getHealth(), outside.getHealth(), ownerLookalike.getHealth()};
        // The ring pushes at the tick it hits; whether an AI-less mob's velocity then decays through
        // friction is not something this test relies on, so it keeps the most outward velocity seen.
        double[] mostOutward = {0.0};
        helper.onEachTick(() -> mostOutward[0] = Math.min(mostOutward[0], onLine.getDeltaMovement().z));
        AutoCloseable noKnockback = noVanillaKnockback(Set.of(onLine, inside, outside, ownerLookalike));

        try {
            helper.assertTrue(cast(caster, novice(), CIRCLE, 0f), "setup: the circle must be accepted");
        } catch (RuntimeException | Error e) {
            closeQuietly(noKnockback);
            throw e;
        }
        helper.runAfterDelay(4, () -> {
            try {
                helper.assertTrue(onLine.getHealth() < start[0], "a creature on the line of the circle must be hurt");
                helper.assertTrue(onLine.isOnFire(), "the landed hit must set it alight");
                helper.assertTrue(mostOutward[0] < -0.1,
                        "it must be thrown outward (away from the middle, -Z); the most outward z velocity seen was "
                                + mostOutward[0]);
                helper.assertTrue(inside.getHealth() == start[1], "the middle of the circle is safe");
                helper.assertTrue(outside.getHealth() == start[2], "a creature outside the circle is not touched");
                helper.assertTrue(ownerLookalike.getHealth() == start[3], "the owner is never hurt by their own circle");
                circlesOf(helper, caster).forEach(c -> c.discard());
                ownerLookalike.discard();
                helper.succeed();
            } finally {
                closeQuietly(noKnockback);
            }
        });
    }

    // ------------------------------------------------------------------
    // R: each creature is hit ONCE over the circle's whole life even though it keeps touching the band
    // every tick, and a REFUSED hit (an attack another system cancels) still counts as that creature's
    // one hit, burns nothing and moves nothing. 35 ticks of continuous contact.
    // Red if: the HitTracker dedup is lost in BlazingRingConstruct (more than one attack is recorded),
    // the ignite is not gated on the hit landing (the target is on fire), or the push is not gated
    // (velocity), or the damage source is not fire-bending from the circle naming the owner.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "blazingring", timeoutTicks = 100)
    public static void circleHitsEachCreatureOnceAndARefusedHitDoesNothingMore(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 8, 1, 2, 0f, 0f);
        LivingEntity onLine = husk(helper, 8, 6);
        Vec3 velocity = onLine.getDeltaMovement();
        AttackLog log = blockAttacksOn(onLine);
        AutoCloseable noKnockback = noVanillaKnockback(Set.of(onLine));
        try {
            helper.assertTrue(cast(caster, novice(), CIRCLE, 0f), "setup: the circle must be accepted");
        } catch (RuntimeException | Error e) {
            log.close();
            closeQuietly(noKnockback);
            throw e;
        }
        helper.runAfterDelay(35, () -> {
            try {
                long attacks = log.sources.stream().filter(s -> s.is(FireDamage.FIRE_BENDING)).count();
                helper.assertTrue(attacks == 1,
                        "the circle must attack a creature exactly once over its whole life, got " + attacks);
                DamageSource source = log.sources.get(0);
                helper.assertTrue(source.getEntity() == caster, "the causing entity must be the owner");
                helper.assertTrue(source.getDirectEntity() instanceof BlazingRingConstruct,
                        "the direct entity must be the circle");
                helper.assertTrue(source.is(DamageTypeTags.IS_FIRE), "must be in minecraft:is_fire");
                helper.assertFalse(onLine.isOnFire(), "a refused hit must not ignite (M1)");
                // Horizontal only: a husk standing on the floor carries gravity's constant -0.0784 in y.
                Vec3 now = onLine.getDeltaMovement();
                helper.assertTrue(Math.abs(now.x - velocity.x) < 1e-6 && Math.abs(now.z - velocity.z) < 1e-6
                                && now.y <= velocity.y + 1e-6,
                        "a refused hit must not push, got " + now);
                circlesOf(helper, caster).forEach(c -> c.discard());
                helper.succeed();
            } finally {
                log.close();
                closeQuietly(noKnockback);
            }
        });
    }

    // ------------------------------------------------------------------
    // R: chi, cooldown, family. 14 chi; an immediate repeat of the circle is refused without spending;
    // the kick (its own variant id, its own cooldown) is still available; a Novice may cast it.
    // Red if chiCost() / cooldownTicks() change, requiredTier() rises above NOVICE, or the cooldown were
    // shared across the family.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "blazingring")
    public static void circleSpendsChiAndKeepsItsOwnCooldown(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        BenderState state = novice();
        float chi0 = state.chi().get();
        helper.assertTrue(cast(caster, state, CIRCLE, 0f), "a Novice must be able to cast the circle");
        helper.assertTrue(Math.abs((chi0 - state.chi().get()) - 14f) < 0.001f,
                "a circle must cost exactly 14 chi, cost " + (chi0 - state.chi().get()));
        float chi1 = state.chi().get();
        helper.assertFalse(cast(caster, state, CIRCLE, 0f), "an immediate second circle must hit the cooldown");
        helper.assertTrue(state.chi().get() == chi1, "a refused cast must not spend chi");
        helper.assertTrue(circlesOf(helper, caster).size() == 1, "a refused cast must not spawn a second circle");
        helper.assertTrue(cast(caster, state, RING, 0f),
                "the kick has its own cooldown and must still be castable right after the circle");
        circlesOf(helper, caster).forEach(c -> c.discard());
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // R: the circle survives save and load as a circle (own entity type, same damage / ramp / life /
    // owner / ability), and a save with no damage is recognisably unconfigured.
    // Red if FireEntities.BLAZING_RING_CONSTRUCT is not the type spawned, or a key is lost in
    // BlazingRingConstruct's save/load.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "blazingring")
    public static void circleSurvivesSaveAndLoad(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        Vec3 centre = helper.absoluteVec(new Vec3(8.5, 2.5, 6.5));
        BlazingRingConstruct original = BlazingRingConstruct.spawnRing(caster, CIRCLE_ID, centre, 4.25f,
                VfxRamp.BLUE_FIRE, 77);

        CompoundTag tag = original.saveWithoutId(new CompoundTag());
        BlazingRingConstruct copy = FireEntities.BLAZING_RING_CONSTRUCT.get().create(helper.getLevel());
        helper.assertTrue(copy != null, "setup: a circle must be creatable");
        copy.load(tag);
        helper.assertTrue(copy.damage() == 4.25f, "the damage must survive NBT, got " + copy.damage());
        helper.assertTrue(copy.ramp() == VfxRamp.BLUE_FIRE, "the ramp must survive NBT, got " + copy.ramp());
        helper.assertTrue(copy.lifeTicks() == 77, "the remaining life must survive NBT");
        helper.assertTrue(caster.getUUID().equals(copy.ownerId()), "the owner must survive NBT");
        helper.assertTrue(CIRCLE_ID.equals(copy.abilityId()), "the ability id must survive NBT");

        CompoundTag corrupt = original.saveWithoutId(new CompoundTag());
        corrupt.remove("Damage");
        BlazingRingConstruct broken = FireEntities.BLAZING_RING_CONSTRUCT.get().create(helper.getLevel());
        broken.load(corrupt);
        helper.assertTrue(broken.damage() < 0f, "a save without its damage must read back unconfigured (it discards itself)");
        original.discard();
        helper.succeed();
    }
}
