package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.fire.FireFistsCurve;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.fire.FireProjectileConstruct;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.registry.FireEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

import static com.avatarbending.gametest.AbilityGameTestSupport.FIRE_FISTS_ID;
import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.AbilityGameTestSupport.cast;
import static com.avatarbending.gametest.AbilityGameTestSupport.freshFireState;
import static com.avatarbending.gametest.AbilityGameTestSupport.spawnCaster;
import static com.avatarbending.gametest.ProjectileGameTestSupport.Arrival;
import static com.avatarbending.gametest.ProjectileGameTestSupport.anyFireInTestArea;
import static com.avatarbending.gametest.ProjectileGameTestSupport.projectilesOf;
import static com.avatarbending.gametest.ProjectileGameTestSupport.watch;

/**
 * Plan 1D T1+FFP: the travelling fire projectile ({@link FireProjectileConstruct}) driven through
 * the real Fire Fists cast path. The Fire Fists acceptance checks that changed with it (not
 * instant, wall stops it, hit-face ignition) are in {@link FireFistsGameTests} and
 * {@link FireDamageGameTests}; this class holds the checks that only exist because it is a
 * projectile: speed over charge, no tunnelling, owner immunity, first-target-only, range expiry,
 * muzzle clipping against a wall, wiring from the charge curve, and save/load.
 *
 * <p>Geometry (caster at relative (2,1,2), yaw 0 = +Z, so the eye is at (2.5, 2.62, 2.5) and the
 * fireball starts {@link FireProjectileConstruct#MUZZLE_OFFSET} ahead of it): every target is a
 * husk (about 0.6 wide, 1.95 tall, no daylight burning) standing on the stone floor, so a level
 * shot at eye height always lies inside its box. Where a test's maths depends on speeds it reads
 * {@link FireFistsCurve} instead of repeating the numbers.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class FireProjectileGameTests {

    private static final ResourceLocation FIRE_FISTS = new ResourceLocation(FIRE_FISTS_ID);

    private FireProjectileGameTests() {}

    // ------------------------------------------------------------------
    // A full charge is slower than a tap (it arrives LATER at the same distance) and hits harder.
    // Lanes run along +X (yaw -90), 6 blocks apart in Z, so neither fireball can meet the other
    // lane's target. Tap: ~5 ticks to cover 11 blocks; charged (60% speed): ~8.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireprojectile")
    public static void chargedShotFliesSlowerButHitsHarder(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer tapCaster = spawnCaster(helper, 1, 1, 2, -90f, 0f);
        LivingEntity tapTarget = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(13, 1, 2));
        ServerPlayer chargedCaster = spawnCaster(helper, 1, 1, 8, -90f, 0f);
        LivingEntity chargedTarget = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(13, 1, 8));
        Arrival tap = watch(helper, tapTarget);
        Arrival charged = watch(helper, chargedTarget);

        helper.assertTrue(cast(tapCaster, freshFireState(), FIRE_FISTS_ID, 0f), "setup: the tap must be accepted");
        helper.assertTrue(cast(chargedCaster, freshFireState(), FIRE_FISTS_ID, 1f), "setup: the charged cast must be accepted");

        helper.succeedWhen(() -> {
            helper.assertTrue(tap.tick >= 0, "the tap must reach its target");
            helper.assertTrue(charged.tick >= 0, "the charged shot must reach its target");
            helper.assertTrue(charged.tick > tap.tick,
                    "at the same distance a charged (slower) shot must arrive LATER than a tap (tap tick "
                            + tap.tick + ", charged tick " + charged.tick + ")");
            helper.assertTrue(charged.damage > tap.damage,
                    "the charged shot must still hit harder (tap " + tap.damage + ", charged " + charged.damage + ")");
        });
    }

    // ------------------------------------------------------------------
    // The fireball really travels: aimed straight up into open air, it advances by exactly its
    // configured speed on every tick, instead of appearing at the target (a teleport/laser).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireprojectile")
    public static void fireballAdvancesByItsSpeedEachTick(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, -90f); // straight up
        List<Double> heights = new ArrayList<>();
        helper.onEachTick(() -> projectilesOf(helper, caster).forEach(p -> heights.add(p.getY())));

        helper.assertTrue(cast(caster, freshFireState(), FIRE_FISTS_ID, 0f), "setup: the cast must be accepted");

        helper.runAfterDelay(7, () -> {
            double speed = FireFistsCurve.speed(0f);
            helper.assertTrue(heights.size() >= 4,
                    "the fireball must exist across several ticks, sampled " + heights.size() + " times");
            // Only the whole steps: the final step before the range runs out is shortened (m3).
            int wholeSteps = (int) Math.floor(FireFistsCurve.RANGE / speed);
            for (int i = 1; i < heights.size() && i <= wholeSteps; i++) {
                double step = heights.get(i) - heights.get(i - 1);
                helper.assertTrue(Math.abs(step - speed) < 0.01,
                        "each tick the fireball must advance by its speed " + speed + ", got " + step
                                + " (samples " + heights + ")");
            }
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // Swept collision: a husk (0.6 wide) stands exactly midway between where the fireball is at
    // the end of one tick and the end of the next. Neither endpoint is inside its (inflated) box,
    // so only a swept test finds it. The setup assertion proves that geometry from the real
    // constants, so a speed change cannot silently turn this into a plain overlap test.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireprojectile")
    public static void sweptCollisionHitsAThinTargetBetweenTwoSteps(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        double speed = FireFistsCurve.speed(0f);
        double start = 2.5 + FireProjectileConstruct.MUZZLE_OFFSET; // relative z of the fireball at spawn
        double middle = start + speed * 2.5;                         // halfway between steps 2 and 3
        LivingEntity target = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(2.5, 1, middle));

        double originZ = helper.absoluteVec(Vec3.ZERO).z;
        double lo = target.getBoundingBox().minZ - FireFistsCurve.hitRadius(0f);
        double hi = target.getBoundingBox().maxZ + FireFistsCurve.hitRadius(0f);
        for (int k = 0; k <= 8; k++) {
            double endpoint = originZ + start + speed * k;
            // The endpoints sit exactly ON the box edges (speed / 2 == husk half-width + hit radius), so float noise
            // from the plot origin decides; a touch of the edge (1e-6) is not "inside".
            helper.assertFalse(endpoint > lo + 1e-6 && endpoint < hi - 1e-6,
                    "setup: a step endpoint (z=" + endpoint + ") lies inside the target's box [" + lo + ", " + hi
                            + "], so this would not test tunnelling");
        }
        Arrival arrival = watch(helper, target);

        helper.assertTrue(cast(caster, freshFireState(), FIRE_FISTS_ID, 0f), "setup: the cast must be accepted");

        helper.succeedWhen(() -> helper.assertTrue(arrival.tick >= 0,
                "a thin target lying between two steps must still be hit (no tunnelling)"));
    }

    // ------------------------------------------------------------------
    // The owner is never hit by their own fireball. The caster is a detached player (not an
    // entity in the level), so "never hit" cannot be observed on the player. Instead a husk is
    // given the caster's UUID: the fireball treats an entity with its owner's UUID as the owner
    // (that is how it identifies them, which also holds across a relog), so this stand-in must be
    // skipped and a second, ordinary husk BEHIND it hit.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireprojectile")
    public static void ownerIsNeverHitByTheirOwnFireball(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        Husk standIn = EntityType.HUSK.create(helper.getLevel());
        helper.assertTrue(standIn != null, "setup: a husk must be creatable");
        standIn.setUUID(caster.getUUID());
        Vec3 at = helper.absoluteVec(new Vec3(2.5, 1, 5.5));
        standIn.moveTo(at.x, at.y, at.z, 0f, 0f);
        standIn.setPersistenceRequired();
        standIn.removeFreeWill();
        helper.getLevel().addFreshEntity(standIn);
        LivingEntity behind = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 8));
        float standInHealth = standIn.getHealth();
        float behindHealth = behind.getHealth();

        helper.assertTrue(cast(caster, freshFireState(), FIRE_FISTS_ID, 0f), "setup: the cast must be accepted");

        helper.succeedWhen(() -> {
            helper.assertTrue(behind.getHealth() < behindHealth,
                    "the fireball must fly through its owner and hit the husk behind"
                            + " (if the owner is not excluded it stops at the first body instead)");
            helper.assertTrue(standIn.getHealth() == standInHealth,
                    "an entity with the owner's UUID must never be hit by the owner's own fireball");
        });
    }

    // ------------------------------------------------------------------
    // The fireball hits the FIRST entity in its path and is destroyed: the one behind is spared.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireprojectile")
    public static void fireballStopsAtTheFirstTargetAndSparesThoseBehind(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity first = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 5));
        LivingEntity second = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 8));
        float firstHealth = first.getHealth();
        float secondHealth = second.getHealth();

        helper.assertTrue(cast(caster, freshFireState(), FIRE_FISTS_ID, 0f), "setup: the cast must be accepted");

        helper.runAfterDelay(15, () -> {
            helper.assertTrue(first.getHealth() < firstHealth, "the nearer husk must be hit");
            helper.assertTrue(second.getHealth() == secondHealth,
                    "the husk behind the first must be spared: the fireball is destroyed by the first hit");
            helper.assertFalse(second.isOnFire(), "the husk behind must not be ignited either");
            helper.assertTrue(projectilesOf(helper, caster).isEmpty(), "the fireball must be gone");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // Entity hit = damage + ignite the ENTITY. It must not also set the world alight.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireprojectile")
    public static void entityHitDoesNotIgniteBlocks(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 6));
        float health = target.getHealth();

        helper.assertTrue(cast(caster, freshFireState(), FIRE_FISTS_ID, 1f), "setup: the cast must be accepted");

        helper.runAfterDelay(15, () -> {
            helper.assertTrue(target.getHealth() < health, "setup: the husk must have been hit");
            helper.assertFalse(anyFireInTestArea(helper),
                    "hitting an entity must not place fire blocks (only a block hit ignites blocks)");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // Range is EXACT (milestone review m3): an unhit shot flies exactly FireFistsCurve.RANGE from
    // where it spawned, then fizzles - a tap no longer overshoots by most of a step (it used to
    // fly ~22.5 blocks, out-ranging a charged shot's ~19.5). Straight up into open air. The
    // fireball is sampled every tick, so the last sample before it is removed is its fizzle
    // position. Goes red if the last step is not shortened (the farthest sample is then
    // start + 22.5 for a tap, 19.5 for a full charge) or if the range is ignored.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireprojectile")
    public static void unhitShotsFlyExactlyTheRangeAtEveryCharge(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer tapCaster = spawnCaster(helper, 2, 1, 2, 0f, -90f);
        ServerPlayer chargedCaster = spawnCaster(helper, 10, 1, 8, 0f, -90f);
        double tapStart = tapCaster.getEyeY() + FireProjectileConstruct.MUZZLE_OFFSET;
        double chargedStart = chargedCaster.getEyeY() + FireProjectileConstruct.MUZZLE_OFFSET;
        double[] tapTop = {Double.NEGATIVE_INFINITY};
        double[] chargedTop = {Double.NEGATIVE_INFINITY};
        helper.onEachTick(() -> {
            projectilesOf(helper, tapCaster).forEach(p -> tapTop[0] = Math.max(tapTop[0], p.getY()));
            projectilesOf(helper, chargedCaster).forEach(p -> chargedTop[0] = Math.max(chargedTop[0], p.getY()));
        });

        helper.assertTrue(cast(tapCaster, freshFireState(), FIRE_FISTS_ID, 0f), "setup: the tap must be accepted");
        helper.assertTrue(cast(chargedCaster, freshFireState(), FIRE_FISTS_ID, 1f), "setup: the charged cast must be accepted");

        helper.runAfterDelay(FireFistsCurve.lifeTicks(1f) + 4, () -> {
            helper.assertTrue(Math.abs((tapTop[0] - tapStart) - FireFistsCurve.RANGE) < 1e-6,
                    "a tap must fly exactly " + FireFistsCurve.RANGE + " blocks, flew " + (tapTop[0] - tapStart));
            helper.assertTrue(Math.abs((chargedTop[0] - chargedStart) - FireFistsCurve.RANGE) < 1e-6,
                    "a full charge must fly exactly " + FireFistsCurve.RANGE + " blocks, flew " + (chargedTop[0] - chargedStart));
            helper.assertTrue(projectilesOf(helper, tapCaster).isEmpty() && projectilesOf(helper, chargedCaster).isEmpty(),
                    "both fireballs must have fizzled");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // Range: an unhit fireball expires after its life and is removed, rather than flying on.
    // Straight up into open air so nothing can stop it and the chunk stays loaded.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireprojectile")
    public static void unhitFireballExpiresAtMaxRange(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, -90f);

        helper.assertTrue(cast(caster, freshFireState(), FIRE_FISTS_ID, 0f), "setup: the cast must be accepted");
        helper.assertTrue(projectilesOf(helper, caster).size() == 1, "setup: the fireball must exist after the cast");

        helper.runAfterDelay(FireFistsCurve.lifeTicks(0f) + 4, () -> {
            helper.assertTrue(projectilesOf(helper, caster).isEmpty(),
                    "an unhit fireball must expire after its life (" + FireFistsCurve.lifeTicks(0f) + " ticks)");
            helper.assertFalse(anyFireInTestArea(helper), "fizzling out must not place fire");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // Harness guard (milestone review M2): a fireball that misses everything must not fly out of
    // its own test volume into the next test's. Aimed along +Z with nothing to hit, it would reach
    // relative z 25 (the next structure starts at z 17); the harness discards it once it leaves
    // the 12-deep footprint. Goes red if AbilityGameTestSupport.cullStrays does nothing: the
    // sampled z then climbs to about 23.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireprojectile")
    public static void aStrayFireballIsContainedInItsOwnTestVolume(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        double edgeZ = helper.absoluteVec(new Vec3(0, 0, AbilityGameTestSupport.DEPTH)).z;
        double[] farthest = {Double.NEGATIVE_INFINITY};
        int[] samples = {0};
        helper.onEachTick(() -> projectilesOf(helper, caster).forEach(p -> {
            farthest[0] = Math.max(farthest[0], p.getZ());
            samples[0]++;
        }));

        helper.assertTrue(cast(caster, freshFireState(), FIRE_FISTS_ID, 0f), "setup: the cast must be accepted");

        helper.runAfterDelay(FireFistsCurve.lifeTicks(0f) + 2, () -> {
            helper.assertTrue(samples[0] >= 3, "setup: the fireball must have been seen flying, samples " + samples[0]);
            helper.assertTrue(farthest[0] <= edgeZ,
                    "a fireball must be culled once it leaves the test footprint (z edge " + edgeZ
                            + ", it reached " + farthest[0] + ")");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // Muzzle clipping: a caster pressed against a wall must not spawn the fireball on the far
    // side of it (eye + 0.6 ahead would be inside / past a thin wall). It starts at the eye, so
    // it hits THIS wall: the wall's near side ignites and the husk behind is untouched.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireprojectile")
    public static void fireballFiredFlushAgainstAWallHitsThatWall(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        // The wall's near face is at z=3.0, 0.5 in front of the eye (z=2.5): inside the 0.6 muzzle offset.
        helper.setBlock(2, 1, 3, Blocks.OAK_PLANKS);
        helper.setBlock(2, 2, 3, Blocks.OAK_PLANKS);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity behind = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 7));
        float health = behind.getHealth();

        helper.assertTrue(cast(caster, freshFireState(), FIRE_FISTS_ID, 0f), "setup: the cast must be accepted");

        helper.runAfterDelay(15, () -> {
            helper.assertTrue(helper.getBlockState(new BlockPos(2, 2, 2)).is(Blocks.FIRE),
                    "the flush wall must be ignited on its near side, got "
                            + helper.getBlockState(new BlockPos(2, 2, 2)));
            helper.assertTrue(behind.getHealth() == health,
                    "the fireball must not have spawned beyond the wall and hit the husk behind it");
            helper.assertTrue(projectilesOf(helper, caster).isEmpty(), "the fireball must be gone");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // The same muzzle rule against a THIN wall, which is the case that actually needs it: an open
    // trapdoor spans z in [2.8125, 3.0] of the caster's own block (eye z = 2.5), entirely before the
    // muzzle point (z = 3.1). Without the eye-to-muzzle clip the fireball would spawn BEYOND it and
    // fly on through; (a full-block wall would be caught by the first sweep anyway, because a sweep
    // that starts inside a block hits at once). The husk behind must stay untouched.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireprojectile")
    public static void fireballCannotSpawnPastAThinWallInFrontOfTheCaster(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        helper.setBlock(2, 2, 2, Blocks.OAK_TRAPDOOR.defaultBlockState()
                .setValue(TrapDoorBlock.OPEN, true)
                .setValue(TrapDoorBlock.FACING, Direction.NORTH)); // open panel on the block's south edge
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity behind = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 7));
        float health = behind.getHealth();
        helper.assertTrue(!helper.getBlockState(new BlockPos(2, 2, 2)).getCollisionShape(helper.getLevel(),
                        helper.absolutePos(new BlockPos(2, 2, 2))).isEmpty(),
                "setup: the open trapdoor must have a collision shape");

        helper.assertTrue(cast(caster, freshFireState(), FIRE_FISTS_ID, 0f), "setup: the cast must be accepted");

        helper.runAfterDelay(15, () -> {
            helper.assertTrue(behind.getHealth() == health,
                    "the fireball must not spawn past a thin wall right in front of the caster and hit the husk behind it");
            helper.assertTrue(projectilesOf(helper, caster).isEmpty(), "the fireball must be gone");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // Fire Fists configures the fireball from its charge curve, the caster's look vector, their
    // tier (blue fire at Master) and its own ability id / owner.
    // ------------------------------------------------------------------
    /** A Master firebender who has opted in to blue fire (/bending bluefire on). */
    private static BenderState optedInMaster() {
        BenderState state = freshFireState(MasteryTier.MASTER, FIRE_FISTS_ID);
        state.setBlueFireEnabled(true);
        return state;
    }

    @GameTest(template = "empty", batch = "fireprojectile")
    public static void fireFistsConfiguresTheFireballFromTheChargeCurve(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f); // looking +Z
        ServerPlayer master = spawnCaster(helper, 10, 1, 2, 0f, 0f);
        float charge = 0.5f;

        helper.assertTrue(cast(caster, freshFireState(), FIRE_FISTS_ID, charge), "setup: the novice cast must be accepted");
        helper.assertTrue(cast(master, optedInMaster(), FIRE_FISTS_ID, charge),
                "setup: the master cast must be accepted");

        List<FireProjectileConstruct> novice = projectilesOf(helper, caster);
        List<FireProjectileConstruct> masterShots = projectilesOf(helper, master);
        helper.assertTrue(novice.size() == 1 && masterShots.size() == 1, "each cast must spawn exactly one fireball");
        FireProjectileConstruct ball = novice.get(0);
        FireProjectileConstruct.Params p = ball.params();
        helper.assertTrue(p != null, "the fireball must be configured");
        helper.assertTrue(Math.abs(p.speed() - FireFistsCurve.speed(charge)) < 1e-9, "speed from the curve, got " + p.speed());
        // Plan Task 5: the curve's base damage goes through FireDamage.scale (stance, sun, tier) once.
        float expectedDamage = com.avatarbending.core.fire.FireDamage.scale(caster, false, FireFistsCurve.damage(charge));
        helper.assertTrue(Math.abs(p.damage() - expectedDamage) < 1e-4f, "damage from the scaled curve (" + expectedDamage + "), got " + p.damage());
        helper.assertTrue(p.hitRadius() == FireFistsCurve.hitRadius(charge), "hit radius from the curve, got " + p.hitRadius());
        helper.assertTrue(p.igniteSeconds() == FireFistsCurve.igniteSeconds(charge), "ignite seconds from the curve, got " + p.igniteSeconds());
        helper.assertTrue(p.blockIgniteRadius() == FireFistsCurve.blockIgniteRadius(charge), "block radius from the curve, got " + p.blockIgniteRadius());
        helper.assertTrue(p.direction().distanceTo(new Vec3(0, 0, 1)) < 1e-6, "flies along the look vector (+Z), got " + p.direction());
        helper.assertTrue(p.ramp() == VfxRamp.FIRE, "a novice throws orange fire, got " + p.ramp());
        helper.assertTrue(masterShots.get(0).params().ramp() == VfxRamp.BLUE_FIRE, "a master who opted in to blue fire throws blue fire");
        helper.assertTrue(ball.lifeTicks() == FireFistsCurve.lifeTicks(charge), "life from the curve, got " + ball.lifeTicks());
        helper.assertTrue(caster.getUUID().equals(ball.ownerId()), "the fireball must belong to the caster");
        helper.assertTrue(FIRE_FISTS.equals(ball.abilityId()), "the fireball must carry its ability id, got " + ball.abilityId());
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Save/load: a fireball's configuration, life, owner and ability survive NBT.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireprojectile")
    public static void fireballSurvivesSaveAndLoad(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, -90f);
        FireProjectileConstruct.Params params = new FireProjectileConstruct.Params(
                new Vec3(0.0, 1.0, 0.0), 1.5, 18.0, 0.5f, 9f, 7, 1, 27, VfxRamp.BLUE_FIRE, 1f);
        FireProjectileConstruct original = FireProjectileConstruct.launch(caster, FIRE_FISTS, params, 14);

        CompoundTag tag = original.saveWithoutId(new CompoundTag());
        FireProjectileConstruct copy = FireEntities.FIRE_PROJECTILE.get().create(helper.getLevel());
        helper.assertTrue(copy != null, "setup: a fireball must be creatable");
        copy.load(tag);

        helper.assertTrue(params.equals(copy.params()),
                "the configuration must survive NBT, got " + copy.params() + " expected " + params);
        helper.assertTrue(copy.lifeTicks() == 14, "the remaining life must survive NBT, got " + copy.lifeTicks());
        helper.assertTrue(caster.getUUID().equals(copy.ownerId()), "the owner must survive NBT");
        helper.assertTrue(FIRE_FISTS.equals(copy.abilityId()), "the ability id must survive NBT, got " + copy.abilityId());
        original.discard();
        helper.succeed();
    }
}
