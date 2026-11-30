package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.fire.FlameChargeMath;
import com.avatarbending.ability.fire.MovementRules;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.entity.fire.FireMovementConstruct;
import com.avatarbending.entity.fire.FlameChargeConstruct;
import com.avatarbending.network.AnimationSync;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.AbilityGameTestSupport.cast;
import static com.avatarbending.gametest.AbilityGameTestSupport.freshFireState;
import static com.avatarbending.gametest.AbilityGameTestSupport.spawnCaster;
import static com.avatarbending.gametest.ProjectileGameTestSupport.AttackLog;
import static com.avatarbending.gametest.ProjectileGameTestSupport.blockAttacksOn;
import static com.avatarbending.gametest.ProjectileGameTestSupport.logAttacksOn;

/**
 * GameTests of Flame Charge (Plan 1D task 14; canon "flame charge / fire dash; recoiling jet", Fire
 * spec ability 10, Adept): the primary dash and its recoil variant, driven through the real cast path
 * ({@code AbilityCaster.tryCast}) with a caster that has learned ONLY the family root (so a recoil
 * cast also proves the family model). WRITTEN, NOT RUN by the task implementer (the controller runs
 * GameTests once per batch merge); each test's comment names the production line that turns it red.
 *
 * <p><b>The harness caster is detached</b> (not in the level, never ticked: see
 * {@code AbilityGameTestSupport.spawnCaster}), so it never actually MOVES. What the tests observe is
 * what the production code WRITES: the velocity the cast sets and the construct re-asserts each tick
 * ({@code getDeltaMovement}), the {@code hurtMarked} flag, the damage and fire the construct causes
 * around a caster that stays where it stands, and the construct's lifetime. A moving caster is not
 * simulated; the wall tests therefore put the wall inside the dash's probe reach instead of letting the
 * caster arrive at it. Unverified here (needs a real, ticking player): the client-side feel of the
 * velocity, the caster's own {@code horizontalCollision}, the owner-exclusion in the creature sweep
 * (the detached caster is not in the level, so it is not a candidate anyway) and a dimension change.
 *
 * <p>Geometry: caster at relative (2,1,2) facing +Z (yaw 0) on a stone floor, eye 2.62 high; husks
 * (no daylight burning, 0.6 wide) are the targets. Facing +X is yaw -90, -X is yaw 90.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class FlameChargeGameTests {

    private static final String CHARGE = "avatarbending:flame_charge";
    private static final String RECOIL = "avatarbending:flame_charge_recoil";

    /** Test ticks until a dash that hits nothing is certainly over (its life, plus slack). */
    private static final int OVER = FlameChargeMath.DASH_TICKS + 5;

    private FlameChargeGameTests() {}

    private static BenderState adept() {
        return freshFireState(MasteryTier.ADEPT, CHARGE);
    }

    private static LivingEntity husk(GameTestHelper helper, int x, int z) {
        return helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(x, 1, z));
    }

    private static List<FlameChargeConstruct> dashesOf(GameTestHelper helper, ServerPlayer caster) {
        AABB wide = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(64.0);
        return helper.getLevel().getEntitiesOfClass(FlameChargeConstruct.class, wide,
                c -> caster.getUUID().equals(c.ownerId()));
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < 1e-6;
    }

    private static double speed(Vec3 v) {
        return Math.sqrt(v.x * v.x + v.y * v.y + v.z * v.z);
    }

    private static void wallX(GameTestHelper helper, int x) {
        for (int y = 1; y <= 3; y++) {
            for (int z = 0; z < AbilityGameTestSupport.DEPTH; z++) helper.setBlock(x, y, z, Blocks.OAK_PLANKS);
        }
    }

    // ------------------------------------------------------------------
    // L: the cast gives the caster the dash impulse along the aim, bounded, flagged for the client,
    // spends exactly the ability's chi, starts the cooldown and spawns ONE dash timer.
    // Red if FlameCharge.execute stops calling setDeltaMovement (velocity 0), drops hurtMarked (the
    // flag assert), uses a velocity other than FlameChargeMath.dashVelocity (the z value), stops
    // spawning the construct (the dash count), or forgets chi/cooldown (AbilityCaster; the asserts).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flamecharge")
    public static void dashLaunchesTheCasterAlongTheAimWithBoundedVelocity(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        BenderState state = adept();
        float chiBefore = state.chi().get();

        helper.assertTrue(cast(caster, state, CHARGE, 0f), "setup: the dash must be accepted");

        Vec3 v = caster.getDeltaMovement();
        helper.assertTrue(near(v.z, FlameChargeMath.DASH_SPEED) && near(v.x, 0.0) && near(v.y, 0.0),
                "a level dash along +Z must be (0, 0, " + FlameChargeMath.DASH_SPEED + "), got " + v);
        helper.assertTrue(speed(v) <= FlameChargeMath.MAX_SPEED + 1e-9, "the dash is capped at " + FlameChargeMath.MAX_SPEED);
        helper.assertTrue(caster.hurtMarked, "the velocity must be flagged so the client receives it");
        helper.assertTrue(dashesOf(helper, caster).size() == 1, "one cast must spawn exactly one dash timer");
        helper.assertTrue(Math.abs((chiBefore - state.chi().get()) - 11f) < 0.001f, "the dash costs 11 chi");
        helper.assertFalse(state.cooldowns().isReady(CHARGE), "the cast starts the cooldown");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // cancelMovementOf finds the owner's running movement timer by owner UUID across the whole level, not
    // within a spatial radius: a dash timer left 40 blocks from its owner is still cancelled (it would
    // otherwise keep fighting a newly cast jet over the player's velocity).
    // Red if FireMovementConstruct.cancelMovementOf goes back to a bounded getEntitiesOfClass search
    // (the far timer survives).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flamecharge")
    public static void cancelMovementOfFindsAFarAwayTimerByOwner(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        helper.assertTrue(cast(caster, adept(), CHARGE, 0f), "setup: the dash must be accepted");
        List<FlameChargeConstruct> dashes = dashesOf(helper, caster);
        helper.assertTrue(dashes.size() == 1, "setup: one dash timer");
        FlameChargeConstruct dash = dashes.get(0);
        // Straight UP, never sideways: a sideways move can leave the loaded chunks (it depends on the grid layout) and the entity vanishes from level queries.
        dash.setPos(dash.getX(), dash.getY() + 40.0, dash.getZ()); // well beyond a 32 block search box
        helper.assertTrue(FireMovementConstruct.hasMovementRunning(caster), "the far timer is still the owner's");

        FireMovementConstruct.cancelMovementOf(caster);

        helper.assertTrue(dash.isRemoved(), "a timer 40 blocks from its owner must still be cancelled");
        helper.assertFalse(FireMovementConstruct.hasMovementRunning(caster), "and nothing is left running");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Looking steeply up must not launch the caster skyward: the lift is clamped to a hop.
    // Red if FlameChargeMath.dashVelocity loses its MAX_DASH_Y clamp (y would be ~1.48 at pitch -80).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flamecharge")
    public static void dashLiftIsClampedWhenLookingSteeplyUp(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, -80f);

        helper.assertTrue(cast(caster, adept(), CHARGE, 0f), "setup: the dash must be accepted");

        Vec3 v = caster.getDeltaMovement();
        helper.assertTrue(v.y <= FlameChargeMath.MAX_DASH_Y + 1e-9 && v.y > 0.0,
                "looking up gives a hop of at most " + FlameChargeMath.MAX_DASH_Y + ", got " + v.y);
        helper.assertTrue(speed(v) <= FlameChargeMath.MAX_SPEED + 1e-9, "and the speed stays capped, got " + speed(v));
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Looking straight down has no horizontal dash: nothing moves, nothing is spawned, and the
    // charge is handed back (chi restored, cooldown cleared).
    // Red if FlameCharge.execute stops refunding (chi stays spent / cooldown stays on) or no longer
    // checks for a dash with no horizontal part (a construct is spawned / the caster is pushed).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flamecharge")
    public static void lookingStraightDownGivesNoDashAndRefundsTheCast(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 90f);
        BenderState state = adept();
        float chiBefore = state.chi().get();

        helper.assertTrue(cast(caster, state, CHARGE, 0f), "the cast itself is accepted");

        helper.assertTrue(near(caster.getDeltaMovement().horizontalDistance(), 0.0),
                "no horizontal dash from a straight-down look, got " + caster.getDeltaMovement());
        helper.assertTrue(dashesOf(helper, caster).isEmpty(), "no dash timer is spawned");
        helper.assertTrue(near(state.chi().get(), chiBefore), "the chi is refunded");
        helper.assertTrue(state.cooldowns().remaining(CHARGE) == MovementRules.REFUND_COOLDOWN_TICKS,
                "and only the short refund floor cooldown is left (not the full one, not zero)");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // A caster gliding on an elytra is never launched (a velocity written over a glide is a free
    // speed exploit); the cast is refunded.
    // Red if MovementCast.movable stops checking isFallFlying (the caster is pushed, a dash spawns).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flamecharge")
    public static void aGlidingCasterIsNotLaunchedAndIsRefunded(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        caster.startFallFlying();
        helper.assertTrue(caster.isFallFlying(), "setup: the caster is gliding");
        BenderState state = adept();
        float chiBefore = state.chi().get();

        helper.assertTrue(cast(caster, state, CHARGE, 0f), "the cast itself is accepted");

        helper.assertTrue(caster.getDeltaMovement().equals(Vec3.ZERO),
                "a gliding caster is not pushed, got " + caster.getDeltaMovement());
        helper.assertTrue(dashesOf(helper, caster).isEmpty(), "no dash timer is spawned");
        helper.assertTrue(near(state.chi().get(), chiBefore)
                        && state.cooldowns().remaining(CHARGE) == MovementRules.REFUND_COOLDOWN_TICKS,
                "the cast is refunded (chi back, only the short floor cooldown left)");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // One movement effect at a time: casting again replaces the running dash, never stacks two
    // controllers on one velocity.
    // Red if FlameChargeConstruct.begin stops calling cancelMovementOf (two dash timers, the first
    // not removed).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flamecharge")
    public static void castingAgainReplacesTheRunningDash(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        BenderState state = adept();

        helper.assertTrue(cast(caster, state, CHARGE, 0f), "setup: the first dash");
        FlameChargeConstruct first = dashesOf(helper, caster).get(0);
        state.cooldowns().set(CHARGE, 0);
        helper.assertTrue(cast(caster, state, CHARGE, 0f), "setup: the second dash");

        List<FlameChargeConstruct> now = dashesOf(helper, caster);
        helper.assertTrue(now.size() == 1 && now.get(0) != first && first.isRemoved(),
                "the second dash must replace the first, got " + now.size() + " timers");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // The dash is sustained: each tick the construct rewrites the horizontal velocity along the line,
    // fading from full speed, and the dash ends by itself after its window.
    // Red if FlameChargeConstruct.constructTick stops pushing (the detached caster keeps the cast's
    // full 1.5, which differs from the faded expectation), the fade constant changes (mismatch with
    // FlameChargeMath.horizontalScale), or the construct never ends (it runs past DASH_TICKS, or the test times out).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flamecharge")
    public static void theDashKeepsPushingAlongTheLineFadingThenEnds(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        helper.assertTrue(cast(caster, adept(), CHARGE, 0f), "setup: the dash must be accepted");
        FlameChargeConstruct dash = dashesOf(helper, caster).get(0);

        // Keyed to the DASH'S OWN elapsed ticks, not the test's tick count: under server load a construct
        // in a fresh test plot can start ticking a tick or two late, and a fixed delay then saw
        // "elapsed 0" / "elapsed 1" (the flake on dev). Each check runs once, at the dash's own tick.
        final int[] lastAlive = {-1};
        final boolean[] midChecked = {false};
        helper.onEachTick(() -> {
            if (!dash.isRemoved()) {
                int elapsed = dash.elapsedTicks();
                lastAlive[0] = elapsed;
                helper.assertTrue(elapsed <= FlameChargeMath.DASH_TICKS,
                        "the dash must not run past its " + FlameChargeMath.DASH_TICKS + " ticks, elapsed " + elapsed);
                if (!midChecked[0] && elapsed >= 2) {
                    midChecked[0] = true;
                    double expected = FlameChargeMath.DASH_SPEED * FlameChargeMath.horizontalScale(elapsed);
                    Vec3 v = caster.getDeltaMovement();
                    helper.assertTrue(near(v.z, expected) && near(v.x, 0.0),
                            "at tick " + elapsed + " the dash must push at " + expected + " along +Z, got " + v);
                    helper.assertTrue(v.z < FlameChargeMath.DASH_SPEED, "and it fades");
                    helper.assertTrue(caster.hurtMarked, "every push is flagged for the client");
                }
                return;
            }
            helper.assertTrue(midChecked[0], "the dash ended before it was seen pushing mid-dash (last elapsed "
                    + lastAlive[0] + ")");
            helper.assertTrue(lastAlive[0] >= FlameChargeMath.DASH_TICKS - 1,
                    "the dash must run its whole window by itself, it ended at elapsed " + lastAlive[0]);
            helper.assertTrue(dashesOf(helper, caster).isEmpty(),
                    "the dash must end by itself after " + FlameChargeMath.DASH_TICKS + " ticks");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // The dash hurts the first creature it runs into, ONCE, with fire-bending damage credited to the
    // caster, ignites it, and ends there (the impact): the timer is gone. A husk 1 block ahead.
    // Red if FlameChargeConstruct.strike stops calling damageOnce (health), uses another damage type
    // (the type assert) or another causing entity, calls hurt twice (the count: the impact burst must
    // not re-hit), forgets the ignition (isOnFire), or the landed hit stops ending the dash (the
    // timer is still present).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flamecharge")
    public static void dashHurtsIgnitesAndEndsAtTheFirstCreatureItHits(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = husk(helper, 2, 3);
        float start = target.getHealth();
        AttackLog log = logAttacksOn(target);
        helper.assertTrue(cast(caster, adept(), CHARGE, 0f), "setup: the dash must be accepted");
        helper.assertTrue(log.sources.isEmpty(), "nothing is hurt in the tick of the cast");

        helper.runAfterDelay(OVER, () -> {
            log.close();
            helper.assertTrue(target.getHealth() < start, "the dash must hurt the creature it runs into");
            // Only the bending hits: the ignition's own burn damage (minecraft:on_fire) also reaches the log.
            List<DamageSource> bending = log.sources.stream().filter(s -> s.is(FireDamage.FIRE_BENDING)).toList();
            helper.assertTrue(bending.size() == 1, "hurt exactly once (the impact burst must not re-hit), got "
                    + bending.size());
            DamageSource source = bending.get(0);
            helper.assertTrue(source.is(FireDamage.FIRE_BENDING),
                    "the hit must be fire-bending damage (is_fire), not a generic attack: " + source);
            helper.assertTrue(source.getEntity() == caster, "the bender must be credited as the causing entity");
            helper.assertTrue(target.isOnFire(), "and the creature is set alight");
            helper.assertTrue(dashesOf(helper, caster).isEmpty(), "the landed hit is the impact: the dash is over");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // Milestone review M1: a creature that REFUSES the hit (a claim / PvP mod cancelling the attack)
    // is not set on fire, takes no damage, is attacked exactly once (the dedup counts a refused hit
    // as the one hit), and the dash carries on instead of ending in an impact.
    // Red if ignition is no longer guarded by damageOnce's result (isOnFire), or a refused hit ends
    // the dash (the timer is gone at tick 3).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flamecharge")
    public static void aRefusedHitDoesNotIgniteAndTheDashCarriesOn(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = husk(helper, 2, 3);
        float start = target.getHealth();
        AttackLog log = blockAttacksOn(target);
        helper.assertTrue(cast(caster, adept(), CHARGE, 0f), "setup: the dash must be accepted");

        helper.runAfterDelay(3, () -> {
            helper.assertTrue(log.sources.size() == 1, "attacked exactly once, got " + log.sources.size());
            helper.assertTrue(log.sources.get(0).is(FireDamage.FIRE_BENDING),
                    "the attack must be fire-bending damage: " + log.sources.get(0));
            helper.assertTrue(log.sources.get(0).getEntity() == caster, "crediting the caster");
            helper.assertFalse(target.isOnFire(), "a refused hit must not ignite");
            helper.assertTrue(target.getHealth() == start, "and deals no damage");
            helper.assertFalse(dashesOf(helper, caster).isEmpty(), "a refused hit is not an impact: the dash carries on");
        });
        helper.runAfterDelay(OVER, () -> {
            log.close();
            helper.assertTrue(log.sources.size() == 1, "even the final burst must not re-attack: " + log.sources.size());
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // The impact burst at the END of the run hurts a creature near the caster that the path sweep
    // never touched (2 blocks to the side: outside the path's 0.6 inflate, inside the 1.8 burst) and
    // spares one 5 blocks away. The caster does not move in this harness, so the run ends by expiry.
    // Red if the expiry stops producing the burst (onExpire), the burst radius collapses
    // (IMPACT_RADIUS), or it grows to hit the far one.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flamecharge")
    public static void theImpactBurstHurtsACreatureNearTheEndOfTheDashButNotAFarOne(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity near = husk(helper, 4, 2);   // 2 blocks to the side: only the burst reaches
        LivingEntity far = husk(helper, 7, 2);    // 5 blocks to the side: nothing reaches
        float nearStart = near.getHealth(), farStart = far.getHealth();

        helper.assertTrue(cast(caster, adept(), CHARGE, 0f), "setup: the dash must be accepted");

        helper.runAfterDelay(OVER + 2, () -> {
            helper.assertTrue(near.getHealth() < nearStart, "the burst at the end of the dash must hurt a creature nearby");
            helper.assertTrue(near.isOnFire(), "and set it alight");
            helper.assertTrue(far.getHealth() == farStart && !far.isOnFire(), "a creature 5 blocks off is untouched");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // Trail: a GROUNDED caster sets the block BEHIND them alight (through FireWorldEdit.ignite, fire against
    // the floor: face UP) and never the block they stand in (a fire in their own cell would ignite the
    // caster). Caster at (2.5, 2.5) dashing +Z: the cell behind is (2, 1); their own cell is (2, 2).
    // Red if the trail stops igniting (no fire), ignites with the wrong seed so nothing takes, or goes back
    // to lighting owner.blockPosition() (the feet cell is lit and the cell behind is not).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flamecharge")
    public static void trailLightsTheBlockBehindTheCasterWhileGrounded(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        caster.setOnGround(true);

        helper.assertTrue(cast(caster, adept(), CHARGE, 0f), "setup: the dash must be accepted");

        helper.runAfterDelay(5, () -> {
            helper.assertTrue(helper.getBlockState(new BlockPos(2, 1, 1)).is(Blocks.FIRE),
                    "the dash must light the block behind the caster while they are on the ground");
            helper.assertFalse(helper.getBlockState(new BlockPos(2, 1, 2)).is(Blocks.FIRE),
                    "but never the block the caster stands in (it would set the caster alight)");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // ...and not while airborne: a trail of fire needs a floor.
    // Red if constructTick drops its owner.onGround() condition (fire appears in the air).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flamecharge")
    public static void trailDoesNotLightWhileAirborne(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        caster.setOnGround(false);

        helper.assertTrue(cast(caster, adept(), CHARGE, 0f), "setup: the dash must be accepted");

        helper.runAfterDelay(OVER, () -> {
            helper.assertFalse(ProjectileGameTestSupport.anyFireInTestArea(helper),
                    "an airborne dash must not place fire");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // Wall impact, +X (the direction a BlockPos.containing(hitLocation) seed gets WRONG: the hit point
    // is ON the wall's west face, which floors into the wall block). The dash ends at the wall and
    // lights the air block in FRONT of it with the real hit face; the wall itself is not replaced.
    // The wall is 1.5 blocks from the caster, inside the first tick's probe reach (1.89).
    // Red if the wall seed becomes BlockPos.containing(hit.getLocation()) (no fire at (3,1,2)), the
    // wall probe is removed (the dash is still running at tick 3), or the impact stops ending the dash.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flamecharge")
    public static void dashEndsAtAWallAndLightsTheFaceItHitTowardPositiveX(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        wallX(helper, 4);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, -90f, 0f);   // yaw -90 = +X

        helper.assertTrue(cast(caster, adept(), CHARGE, 0f), "setup: the dash must be accepted");

        helper.runAfterDelay(3, () -> {
            helper.assertTrue(helper.getBlockState(new BlockPos(3, 1, 2)).is(Blocks.FIRE),
                    "the air block in front of the wall's -X face must be alight (real hit face)");
            helper.assertTrue(helper.getBlockState(new BlockPos(4, 1, 2)).is(Blocks.OAK_PLANKS),
                    "the wall itself is not replaced");
            helper.assertTrue(dashesOf(helper, caster).isEmpty(), "reaching the wall ends the dash");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // Wall impact, -X (the mirror direction), so a one-sided sign slip in the probe or seed shows.
    // Wall block at x = 11 (its +X face at 12), caster at x = 13 facing -X (yaw 90).
    // Red if the probe only looks along +X, or the seed is derived from the wrong side.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flamecharge")
    public static void dashEndsAtAWallAndLightsTheFaceItHitTowardNegativeX(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        wallX(helper, 11);
        ServerPlayer caster = spawnCaster(helper, 13, 1, 2, 90f, 0f);   // yaw 90 = -X

        helper.assertTrue(cast(caster, adept(), CHARGE, 0f), "setup: the dash must be accepted");

        helper.runAfterDelay(3, () -> {
            helper.assertTrue(helper.getBlockState(new BlockPos(12, 1, 2)).is(Blocks.FIRE),
                    "the air block in front of the wall's +X face must be alight");
            helper.assertTrue(dashesOf(helper, caster).isEmpty(), "reaching the wall ends the dash");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // A caster who disconnects (here: removed from the world) ends the dash at once: the timer goes
    // and no later tick hurts anything or rewrites a velocity.
    // Red if constructTick no longer ends on a missing owner (the husk is hurt / the velocity comes back).
    // (The line that turns it red is BendingConstruct.owner()'s null on a removed player, via
    // FireMovementConstruct.movableOwner; there is no ability-side line to break.)
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flamecharge")
    public static void dashEndsWhenTheCasterGoesOffline(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = husk(helper, 2, 3);
        float start = target.getHealth();
        helper.assertTrue(cast(caster, adept(), CHARGE, 0f), "setup: the dash must be accepted");
        FlameChargeConstruct dash = dashesOf(helper, caster).get(0);

        caster.setRemoved(Entity.RemovalReason.DISCARDED);
        caster.setDeltaMovement(Vec3.ZERO);

        helper.runAfterDelay(4, () -> {
            helper.assertTrue(dash.isRemoved(), "the dash of an offline caster must end");
            helper.assertTrue(caster.getDeltaMovement().equals(Vec3.ZERO), "and must not push them any more");
            helper.assertTrue(target.getHealth() == start, "and must not hurt anything on their behalf");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // R: the recoiling jet throws the caster backward (away from the aim) and up, with no damage and
    // no timer; its own chi (9) and ITS OWN cooldown, not the root's. Cast by the variant's id with
    // only the family root learned.
    // Red if FlameChargeRecoil.execute stops setting the velocity (zero), throws FORWARD (z sign), loses
    // hurtMarked, spawns a construct, or the variant stops being castable through the family.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flamecharge")
    public static void recoilThrowsTheCasterBackwardAndUpWithoutADashTimer(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 6, 0f, 0f);   // facing +Z
        BenderState state = adept();
        float chiBefore = state.chi().get();

        helper.assertTrue(cast(caster, state, RECOIL, 0f), "the recoil must be castable with only the family root learned");

        Vec3 v = caster.getDeltaMovement();
        helper.assertTrue(near(v.x, 0.0) && near(v.z, -FlameChargeMath.RECOIL_SPEED) && near(v.y, FlameChargeMath.RECOIL_LIFT),
                "facing +Z the recoil must be (0, " + FlameChargeMath.RECOIL_LIFT + ", -" + FlameChargeMath.RECOIL_SPEED
                        + "), got " + v);
        helper.assertTrue(caster.hurtMarked, "flagged for the client");
        helper.assertTrue(dashesOf(helper, caster).isEmpty(), "a recoil is one impulse: no timer");
        helper.assertTrue(Math.abs((chiBefore - state.chi().get()) - 9f) < 0.001f, "the recoil costs 9 chi");
        helper.assertFalse(state.cooldowns().isReady(RECOIL), "the variant has its own cooldown");
        helper.assertTrue(state.cooldowns().isReady(CHARGE), "and the root's is untouched");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // The recoil goes AWAY from where the caster faces, whatever the pitch, in two directions: facing
    // +X looking up, and facing -X looking down.
    // Red if recoilVelocity derives its direction from the full look vector (the pitched cases would
    // shrink / flip the horizontal part) or uses the wrong sign.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flamecharge")
    public static void recoilIsThrownAwayFromTheAimWhateverThePitch(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer east = spawnCaster(helper, 3, 1, 2, -90f, -60f);   // facing +X, looking up
        ServerPlayer west = spawnCaster(helper, 12, 1, 2, 90f, 60f);    // facing -X, looking down

        helper.assertTrue(cast(east, adept(), RECOIL, 0f), "setup: the first recoil");
        helper.assertTrue(cast(west, adept(), RECOIL, 0f), "setup: the second recoil");

        helper.assertTrue(near(east.getDeltaMovement().x, -FlameChargeMath.RECOIL_SPEED),
                "facing +X (looking up) the recoil goes -X at full speed, got " + east.getDeltaMovement());
        helper.assertTrue(near(west.getDeltaMovement().x, FlameChargeMath.RECOIL_SPEED),
                "facing -X (looking down) the recoil goes +X at full speed, got " + west.getDeltaMovement());
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Each cast emits exactly ONE cast-time effect from the player emitter (it is the cast start that
    // carries the release clip, R29), for the dash and for the variant alike.
    // Red if either execute drops its ctx.vfx().play, or plays two cast-time effects.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flamecharge")
    public static void eachCastEmitsExactlyOneCastTimeEffect(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer dasher = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        ServerPlayer recoiler = spawnCaster(helper, 8, 1, 6, 0f, 0f);
        int dashBefore = AnimationSync.vfxEmissions(dasher);
        int recoilBefore = AnimationSync.vfxEmissions(recoiler);

        helper.assertTrue(cast(dasher, adept(), CHARGE, 0f), "setup: the dash");
        helper.assertTrue(cast(recoiler, adept(), RECOIL, 0f), "setup: the recoil");

        helper.assertTrue(AnimationSync.vfxEmissions(dasher) == dashBefore + 1,
                "the dash must emit one cast-time effect, got " + (AnimationSync.vfxEmissions(dasher) - dashBefore));
        helper.assertTrue(AnimationSync.vfxEmissions(recoiler) == recoilBefore + 1,
                "the recoil must emit one cast-time effect, got " + (AnimationSync.vfxEmissions(recoiler) - recoilBefore));
        helper.succeed();
    }
}
