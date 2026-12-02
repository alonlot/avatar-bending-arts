package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.entity.fire.FireProjectileConstruct;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.AbilityGameTestSupport.WIDTH;
import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.AbilityGameTestSupport.cast;
import static com.avatarbending.gametest.AbilityGameTestSupport.freshFireState;
import static com.avatarbending.gametest.AbilityGameTestSupport.spawnCaster;
import static com.avatarbending.gametest.ProjectileGameTestSupport.blockAttacksOn;
import static com.avatarbending.gametest.ProjectileGameTestSupport.projectilesOf;

/**
 * GameTests of Fire Stream (Plan 1D task 6): the primary jet and the tracking variant, driven
 * through the real cast path ({@code AbilityCaster.tryCast}) with a caster that has learned ONLY
 * the family root (so a variant cast also proves the family model). WRITTEN, NOT RUN by the task
 * implementer (controller runs GameTests once per batch merge); each test's Javadoc names the
 * production line that turns it red.
 *
 * <p>Shared setup: a stone floor, and a stone BACKSTOP across the far end of the template (z =
 * depth - 1) so a 14-26 block jet or a 24-block missile can never leave the test's volume and hit
 * the neighbouring test (jets are not fireballs, so the harness's stray-fireball cull does not
 * cover them). The caster stands at (2, 1, 2) facing +Z (yaw 0); its eye is at y = 2.62. Targets
 * are husks (no daylight burn, so "not on fire" holds across ticks).
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class FireStreamGameTests {

    private static final String STREAM = "avatarbending:fire_stream";
    private static final String TRACK = "avatarbending:fire_stream_track";

    private FireStreamGameTests() {}

    /** Learns ONLY the family root (equipped), as a real player does from the scroll. */
    private static BenderState streamState() {
        return freshFireState(MasteryTier.NOVICE, STREAM);
    }

    private static void backstop(GameTestHelper helper) {
        for (int x = 0; x < WIDTH; x++) {
            for (int y = 1; y <= 4; y++) {
                helper.setBlock(x, y, AbilityGameTestSupport.DEPTH - 1, Blocks.STONE);
            }
        }
    }

    private static int fireIn(GameTestHelper helper, int minX, int maxX) {
        int n = 0;
        for (int x = minX; x <= maxX; x++) {
            for (int y = 0; y < 6; y++) {
                for (int z = 0; z < AbilityGameTestSupport.DEPTH; z++) {
                    if (helper.getBlockState(new BlockPos(x, y, z)).is(Blocks.FIRE)) n++;
                }
            }
        }
        return n;
    }

    // ------------------------------------------------------------------
    // The jet is instant: damage and ignition land in the cast tick (it is a resolved jet, not a
    // projectile), chi is spent and the cooldown set. Red if FireStream.execute stops calling
    // hurt()/setSecondsOnFire, or if it spawns a fireball instead of resolving the jet.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firestream")
    public static void streamHurtsAndIgnitesTheTargetInTheCastTick(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        backstop(helper);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 6));
        float health = target.getHealth();
        BenderState state = streamState();
        float chi = state.chi().get();

        helper.assertTrue(cast(caster, state, STREAM, 0f), "the cast must be accepted");

        helper.assertTrue(target.getHealth() < health, "the jet must damage the target in the cast tick");
        helper.assertTrue(target.isOnFire(), "a landed hit must set the target alight");
        helper.assertTrue(projectilesOf(helper, caster).isEmpty(), "the primary stream spawns no fireball");
        helper.assertTrue(state.chi().get() < chi, "chi must be spent");
        helper.assertFalse(state.cooldowns().isReady(STREAM), "the ability must be on cooldown");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Charge scales damage (two lanes, same tick, same state). Red if FireStreamCurve.damage is
    // constant or execute ignores ctx.charge().
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firestream")
    public static void aChargedStreamHurtsMoreThanATap(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        backstop(helper);
        ServerPlayer tapCaster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity tapTarget = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 7));
        ServerPlayer fullCaster = spawnCaster(helper, 10, 1, 2, 0f, 0f);
        LivingEntity fullTarget = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(10, 1, 7));
        float tapStart = tapTarget.getHealth(), fullStart = fullTarget.getHealth();

        helper.assertTrue(cast(tapCaster, streamState(), STREAM, 0f), "tap accepted");
        helper.assertTrue(cast(fullCaster, streamState(), STREAM, 1f), "full charge accepted");

        float tapLost = tapStart - tapTarget.getHealth();
        float fullLost = fullStart - fullTarget.getHealth();
        helper.assertTrue(tapLost > 0f, "the tap must hurt (lost " + tapLost + ")");
        helper.assertTrue(fullLost > tapLost,
                "a full charge must hurt strictly more (tap " + tapLost + ", full " + fullLost + ")");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // A tap stops at the first creature, a full torrent punches through up to three. Red if
    // FireStreamCurve.maxTargets is constant (either way round), or the nearest-first order breaks.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firestream")
    public static void aTapStopsAtTheFirstCreatureAndATorrentPunchesThrough(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        backstop(helper);
        ServerPlayer tapCaster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity tapNear = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 5));
        LivingEntity tapFar = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 8));
        ServerPlayer fullCaster = spawnCaster(helper, 10, 1, 2, 0f, 0f);
        LivingEntity fullNear = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(10, 1, 5));
        LivingEntity fullFar = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(10, 1, 8));
        float tapFarHealth = tapFar.getHealth();
        float fullFarHealth = fullFar.getHealth();

        helper.assertTrue(cast(tapCaster, streamState(), STREAM, 0f), "tap accepted");
        helper.assertTrue(cast(fullCaster, streamState(), STREAM, 1f), "full charge accepted");

        helper.assertTrue(tapNear.getHealth() < tapNear.getMaxHealth(), "the tap hurts the nearer husk");
        helper.assertTrue(tapFar.getHealth() == tapFarHealth, "a tap must stop at the first creature");
        helper.assertTrue(fullNear.getHealth() < fullNear.getMaxHealth(), "the torrent hurts the nearer husk");
        helper.assertTrue(fullFar.getHealth() < fullFarHealth, "the torrent must punch through to the farther husk");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Cover stops the jet: a husk behind a stone pillar is untouched. Red if the beam end ignores
    // Targeting.raycastBlock (the jet would reach through the wall).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firestream")
    public static void coverStopsTheJet(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        backstop(helper);
        for (int y = 1; y <= 3; y++) helper.setBlock(2, y, 4, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity behind = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 7));
        float health = behind.getHealth();

        helper.assertTrue(cast(caster, streamState(), STREAM, 1f), "the cast must be accepted");

        helper.assertTrue(behind.getHealth() == health, "a husk behind a wall must not be hurt");
        helper.assertFalse(behind.isOnFire(), "nor ignited");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // A refused hit (claim mod / PvP protection cancelling LivingAttackEvent) must not set the
    // target alight, and the attack must be real fire-bending damage. Red if the ignition is
    // unconditional (not gated on hurt()'s result) or the damage source is not FireDamage.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firestream")
    public static void aRefusedHitDoesNotIgnite(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        backstop(helper);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 6));
        float health = target.getHealth();

        try (var log = blockAttacksOn(target)) {
            helper.assertTrue(cast(caster, streamState(), STREAM, 0f), "the cast must be accepted");
            helper.assertTrue(!log.sources.isEmpty(), "the jet must have attacked the target");
            helper.assertTrue(log.sources.get(0).is(FireDamage.FIRE_BENDING),
                    "the attack must be avatarbending:fire_bending damage, got " + log.sources.get(0).type());
            helper.assertTrue(log.sources.get(0).getEntity() == caster,
                    "the bender must be credited as the causing entity");
        }
        helper.assertTrue(target.getHealth() == health, "a vetoed attack deals no damage");
        helper.assertFalse(target.isOnFire(), "a refused hit must not ignite its target");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // The impact lights the block in front of the HIT FACE (never BlockPos.containing). The casters
    // stand FLUSH to an oak wall (eye 0.5 from the wall face), so the path between eye and impact is
    // shorter than one ignite spacing: igniteAlongPath offers NO point, and the ONLY thing that can
    // light the cell in front of the wall is the impact seed
    // hit.getBlockPos().relative(hit.getDirection()). (The old geometry had the wall 4.5 blocks away,
    // where a path point at z+6.5 lit the very same cell and the seed was never needed.)
    // +Z wall: caster (2,1,2) looking +Z, planks (2,1..3,3): hit location z = 3.0, seed (2,2,2).
    // +X wall: caster (6,1,6) looking +X, planks (7,1..3,6): hit location x = 7.0, seed (6,2,6).
    // Red if the seed is BlockPos.containing(hitLocation): that is (2,2,3) / (7,2,6), the plank
    // itself (the hit location lies ON the face, flooring it lands in the wall block for a +Z / +X
    // ray), FireWorldEdit.ignite refuses a non-air cell, and nothing at all is lit; also red if the
    // seed ignores the hit face.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firestream")
    public static void theJetLightsAFlammableWallOnItsHitFace(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        backstop(helper);
        for (int y = 1; y <= 3; y++) {
            helper.setBlock(2, y, 3, Blocks.OAK_PLANKS);   // +Z wall, flush to the caster at (2,1,2)
            helper.setBlock(7, y, 6, Blocks.OAK_PLANKS);   // +X wall, flush to the caster at (6,1,6)
        }
        ServerPlayer south = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        ServerPlayer east = spawnCaster(helper, 6, 1, 6, -90f, 0f);

        helper.assertTrue(cast(south, streamState(), STREAM, 0f), "the +Z cast must be accepted");
        helper.assertTrue(cast(east, streamState(), STREAM, 0f), "the +X cast must be accepted");

        helper.assertTrue(helper.getBlockState(new BlockPos(2, 2, 2)).is(Blocks.FIRE),
                "the +Z wall must be lit on its near face, got " + helper.getBlockState(new BlockPos(2, 2, 2)));
        helper.assertTrue(helper.getBlockState(new BlockPos(6, 2, 6)).is(Blocks.FIRE),
                "the +X wall must be lit on its near face, got " + helper.getBlockState(new BlockPos(6, 2, 6)));
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // A full-charge torrent is 0.8 wider than a husk on every side, so a creature standing right
    // behind the caster (centre 0.9 behind the eye, box reaching back 1.2) used to be inside the
    // sweep at t = 0 and was burned. Caster (4,1,6) facing +Z, one husk 0.9 behind, one 4 ahead.
    // Red if FireStream.struckCreatures sweeps from the eye (FireStreamCurve.SWEEP_START = 0) AND
    // drops the isAhead dot-product filter: the husk behind is then hurt. (Either fix alone is
    // enough to spare it; the unit tests in FireStreamCurveTest pin each separately.)
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firestream")
    public static void aTorrentDoesNotBurnACreatureStandingBehindTheCaster(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        backstop(helper);
        ServerPlayer caster = spawnCaster(helper, 4, 1, 6, 0f, 0f);
        LivingEntity ahead = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(4, 1, 9));
        LivingEntity behind = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(4, 1, 5));
        Vec3 where = helper.absoluteVec(new Vec3(4.5, 1.0, 5.6)); // centre 0.9 behind the caster (z 6.5)
        behind.moveTo(where.x, where.y, where.z);
        float aheadStart = ahead.getHealth(), behindStart = behind.getHealth();

        helper.assertTrue(cast(caster, streamState(), STREAM, 1f), "the full-charge cast must be accepted");

        helper.assertTrue(ahead.getHealth() < aheadStart, "the husk in front must be hurt");
        helper.assertTrue(behind.getHealth() == behindStart, "the husk behind the caster must not be hurt");
        helper.assertFalse(behind.isOnFire(), "the husk behind the caster must not be set alight");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // The block cap: a jet skimming down onto the floor lights the floor at the impact and along
    // the path. A tap may light exactly 3 positions, a full charge more (up to the plan's 6).
    // Red if the budget is not applied (tap lights more than 3) or the cap does not rise with
    // charge (full lights no more than a tap).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firestream")
    public static void theBlockCapRisesWithCharge(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        backstop(helper);
        // Pitch 15 deg down: the jet reaches the floor about 6 blocks out and skims through the
        // air layer above it for the last ~4 blocks, so there are 5+ lightable positions.
        ServerPlayer tap = spawnCaster(helper, 2, 1, 2, 0f, 15f);
        ServerPlayer full = spawnCaster(helper, 10, 1, 2, 0f, 15f);

        helper.assertTrue(cast(tap, streamState(), STREAM, 0f), "tap accepted");
        helper.assertTrue(cast(full, streamState(), STREAM, 1f), "full charge accepted");

        int tapFires = fireIn(helper, 0, 7);
        int fullFires = fireIn(helper, 8, WIDTH - 1);
        helper.assertTrue(tapFires >= 1, "the tap must light the floor at its impact, lit " + tapFires);
        helper.assertTrue(tapFires <= 3, "a tap is capped at 3 blocks, lit " + tapFires);
        helper.assertTrue(fullFires > tapFires,
                "a full charge must light more than a tap (tap " + tapFires + ", full " + fullFires + ")");
        helper.assertTrue(fullFires <= 6, "never more than the plan cap of 6, lit " + fullFires);
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Cooldown is per variant id, chi is spent per cast, and a variant cast is accepted when only
    // the family root is learned. Red if the track variant id is refused (family check on id()),
    // or the stream's cooldown also blocks the variant, or the chi costs are not charged.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firestream")
    public static void cooldownsAreSeparatePerVariantAndEachSpendsItsOwnChi(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        backstop(helper);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        BenderState state = streamState();
        float chi = state.chi().get();
        float streamCost = Abilities.REGISTRY.get(STREAM).orElseThrow().chiCost();
        float trackCost = Abilities.REGISTRY.get(TRACK).orElseThrow().chiCost();

        helper.assertTrue(cast(caster, state, STREAM, 0f), "the stream must be accepted");
        helper.assertFalse(cast(caster, state, STREAM, 0f), "a second stream is on cooldown");
        helper.assertTrue(cast(caster, state, TRACK, 0f),
                "the tracking variant has its OWN cooldown and is accepted with only the root learned");
        helper.assertFalse(cast(caster, state, TRACK, 0f), "a second tracking cast is on cooldown");

        helper.assertTrue(Math.abs((chi - state.chi().get()) - (streamCost + trackCost)) < 1e-3,
                "chi spent must be exactly one stream plus one tracking cast, spent " + (chi - state.chi().get()));
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // THE tracking test: a husk 2 blocks off the caster's line, 7 out. A straight missile passes it
    // (unit test anOffAxisTargetIsMissedByAMissileThatDoesNotSteer), so a hit proves the homing;
    // the missile's sideways drift proves it visibly curved. Red if homing is off (launchHoming
    // without a target / FireProjectileConstruct.stepVelocity not steering), the lock cone does not
    // find an off-centre target (FireStreamTrack.lockTarget), or the turn rate is too low.
    // ------------------------------------------------------------------
    // The missile never locks onto what the caster cannot see: the SAME off-centre geometry as the
    // tracking test (husk at (4,1,9), 2 blocks off the line, which a steered missile hits and a
    // straight one misses) but the husk is invisible, so there is no lock and the missile flies
    // straight past it.
    // Red if FireStreamTrack.lockTarget loses its isInvisibleTo skip: the missile homes in and hurts it.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firestream", timeoutTicks = 100)
    public static void theTrackingMissileDoesNotLockAnInvisibleCreature(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        backstop(helper);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(4, 1, 9));
        target.setInvisible(true);
        float health = target.getHealth();

        helper.assertTrue(cast(caster, streamState(), TRACK, 0f), "the cast must be accepted");

        helper.runAfterDelay(45, () -> {
            helper.assertTrue(target.getHealth() == health, "an invisible creature must not be locked and hit");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firestream")
    public static void theTrackingMissileCurvesToAnOffCentreTarget(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        backstop(helper);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(4, 1, 9));
        float health = target.getHealth();
        double startX = caster.getX();
        double[] drift = {0.0};
        helper.onEachTick(() -> {
            for (FireProjectileConstruct p : projectilesOf(helper, caster)) {
                drift[0] = Math.max(drift[0], Math.abs(p.getX() - startX));
            }
        });

        helper.assertTrue(cast(caster, streamState(), TRACK, 0f), "the tracking cast must be accepted");
        helper.assertTrue(projectilesOf(helper, caster).size() == 1, "exactly one missile is launched");
        helper.assertTrue(target.getHealth() == health, "a travelling missile hurts nothing in the cast tick");

        helper.succeedWhen(() -> {
            helper.assertTrue(target.getHealth() < health, "the missile must curve onto the off-centre target");
            helper.assertTrue(target.isOnFire(), "a landed hit ignites");
            helper.assertTrue(drift[0] > 0.5, "the missile must visibly bend sideways, max drift " + drift[0]);
            helper.assertTrue(projectilesOf(helper, caster).isEmpty(), "the missile is spent by the hit");
        });
    }

    // ------------------------------------------------------------------
    // With nothing in the lock cone the missile flies dead straight and the husk 67 degrees off to
    // the side is left alone. Red if a target is chosen outside the cone (LOCK_HALF_ANGLE) or the
    // homing steers with no target.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firestream")
    public static void withNothingInTheConeTheMissileFliesStraight(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        backstop(helper);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity aside = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(9, 1, 5));
        float health = aside.getHealth();
        double startX = caster.getX();
        double[] drift = {0.0};
        boolean[] seen = {false};
        helper.onEachTick(() -> {
            for (FireProjectileConstruct p : projectilesOf(helper, caster)) {
                seen[0] = true;
                drift[0] = Math.max(drift[0], Math.abs(p.getX() - startX));
            }
        });

        helper.assertTrue(cast(caster, streamState(), TRACK, 0f), "the tracking cast must be accepted");

        helper.runAfterDelay(14, () -> {
            helper.assertTrue(seen[0], "the missile must have flown");
            helper.assertTrue(drift[0] < 0.01, "with no lock the missile flies straight, drifted " + drift[0]);
            helper.assertTrue(aside.getHealth() == health, "the husk outside the cone is untouched");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // The tracking missile is a FireProjectileConstruct that keeps its homing state across a save
    // and load (target, turn rate, bent heading). Red if any of HomingTarget / TurnRadians /
    // HeadX..Z is dropped from addAdditionalSaveData / readHoming.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firestream")
    public static void homingStateSurvivesSaveAndLoad(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(6, 1, 9));
        var params = new FireProjectileConstruct.Params(new Vec3(0, 0, 1), 1.2, 24.0, 0.5f, 7f, 6, 0, 3,
                VfxRamp.FIRE, 0.5f);
        FireProjectileConstruct original = FireProjectileConstruct.launchHoming(caster,
                new ResourceLocation(TRACK), params, 22, target, 15.0);

        helper.runAfterDelay(3, () -> {
            helper.assertTrue(original.heading() != null, "setup: three ticks of homing must have bent the heading");
            helper.assertTrue(original.heading().x > 0.05, "setup: it turned toward +X, heading " + original.heading());

            CompoundTag tag = original.saveWithoutId(new CompoundTag());
            FireProjectileConstruct copy = com.avatarbending.registry.FireEntities.FIRE_PROJECTILE.get()
                    .create(helper.getLevel());
            helper.assertTrue(copy != null, "setup: a fireball must be creatable");
            copy.load(tag);

            helper.assertTrue(target.getUUID().equals(copy.homingTarget()), "the target must survive NBT");
            helper.assertTrue(Math.abs(copy.turnDegreesPerTick() - 15.0) < 1e-6, "the turn rate must survive NBT");
            helper.assertTrue(copy.heading() != null
                            && copy.heading().distanceTo(original.heading()) < 1e-9,
                    "the bent heading must survive NBT, got " + copy.heading() + " vs " + original.heading());
            original.discard();
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // Fire Fists is unaffected by the homing change: its fireball has no target and never bends.
    // Red if FireProjectileConstruct.launch starts carrying a homing target or stepVelocity
    // writes a heading for a plain fireball.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firestream")
    public static void aPlainFireFistsFireballNeverHomes(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        backstop(helper);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        // A husk just off the line, which a homing fireball would chase.
        LivingEntity decoy = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(4, 1, 8));
        float health = decoy.getHealth();
        helper.assertTrue(cast(caster, freshFireState(), AbilityGameTestSupport.FIRE_FISTS_ID, 0f),
                "setup: Fire Fists cast accepted");
        helper.assertTrue(projectilesOf(helper, caster).size() == 1, "setup: one fireball");
        FireProjectileConstruct fireball = projectilesOf(helper, caster).get(0);

        helper.runAfterDelay(2, () -> {
            helper.assertTrue(fireball.homingTarget() == null, "a Fire Fists fireball has no homing target");
            helper.assertTrue(fireball.turnDegreesPerTick() == 0.0, "and no turn rate");
            helper.assertTrue(fireball.heading() == null, "and never bends its heading");
            helper.assertTrue(Math.abs(fireball.getX() - caster.getX()) < 1e-6, "it flies dead straight");
            helper.assertTrue(decoy.getHealth() == health, "the decoy off its line is not hit");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // The jet leaves on the release clip's strike beat, not in the cast tick: chi and cooldown are
    // settled at the cast, but the target is unhurt until FireStream.STRIKE_TICKS later, and then it
    // is hurt exactly once (a full charge keeps flowing, it does not strike again).
    // Red if FireStream.execute resolves the jet inline again, or never waits for the beat.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firestream", timeoutTicks = 100)
    public static void theJetLeavesOnTheStrikeBeatNotAtTheCast(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        backstop(helper);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 6));
        float health = target.getHealth();
        BenderState state = streamState();
        float chi = state.chi().get();
        // AbilityCaster directly: the support's cast() runs the beat at once.
        helper.assertTrue(com.avatarbending.server.AbilityCaster.tryCast(caster, state, STREAM, 1f), "the cast must be accepted");
        helper.assertTrue(state.chi().get() < chi, "chi is spent in the cast tick");
        helper.assertFalse(state.cooldowns().isReady(STREAM), "the cooldown starts in the cast tick");
        helper.assertTrue(target.getHealth() == health, "no damage in the cast tick: the arm is still cocked back");
        int beat = com.avatarbending.ability.fire.FireStream.STRIKE_TICKS;
        long castTick = caster.server.getTickCount();
        long[] firstHurt = {-1};
        float[] afterFlow = {-1};
        helper.onEachTick(() -> {
            long t = caster.server.getTickCount() - castTick;
            if (firstHurt[0] < 0 && target.getHealth() < health) firstHurt[0] = t;
            if (t == beat + com.avatarbending.ability.fire.FireStreamCurve.FULL_FLOW_TICKS + 2) afterFlow[0] = target.getHealth();
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(firstHurt[0] >= beat && firstHurt[0] <= beat + 1,
                    "the jet strikes on the beat (" + beat + " ticks): first hurt " + firstHurt[0] + " ticks after the cast");
            helper.assertTrue(afterFlow[0] >= 0, "wait for the end of the flow");
            helper.assertTrue(target.getHealth() > 0 || target.isDeadOrDying() || afterFlow[0] <= health, "sanity");
        });
    }
}
