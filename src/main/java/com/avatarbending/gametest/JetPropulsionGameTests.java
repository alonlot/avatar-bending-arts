package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.fire.JetPropulsion;
import com.avatarbending.ability.fire.JetPropulsionMath;
import com.avatarbending.ability.fire.MovementRules;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.fire.JetPropulsionConstruct;
import com.avatarbending.network.AnimationSync;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.AbilityGameTestSupport.cast;
import static com.avatarbending.gametest.AbilityGameTestSupport.freshFireState;

/**
 * GameTests of Jet Propulsion (Plan 1D task 14; canon "jet propulsion / jet flight; jet-stepping;
 * wall run", Fire spec ability 12, MASTER tier): the primary flight, the Air Walk (MODIFIER) and the
 * Wall Run (SHIFT) variants, driven through the real cast path ({@code AbilityCaster.tryCast}) with a
 * caster that has learned ONLY the family root (so every variant cast also proves the family model).
 * WRITTEN, NOT RUN by the task implementer (the controller runs GameTests once per batch merge); each
 * test's comment names the production line that turns it red.
 *
 * <p><b>Networked casters.</b> A jet applies Slow Falling, and {@code ServerPlayer.onEffectAdded}
 * writes to {@code connection} unguarded, so a detached harness caster (null connection) would NPE.
 * These tests therefore build their casters with {@code newNetworkedServerPlayer} (a channel-less
 * connection that queues and drops packets), placed like {@code spawnCaster} places a detached one.
 * They are still not in the level and never tick, so they never actually MOVE: what the tests observe
 * is what the production code WRITES (the velocity each cast and each construct tick sets, the
 * {@code hurtMarked} flag, the effects, the fuel record) and the construct's lifetime. Unverified here
 * (needs a real, ticking player): the client-side feel of the velocity, the caster's real landing
 * ({@code onGround} is set by hand), liquid and dimension-change ends.
 *
 * <p>Geometry: casters at relative (x,1,z) on a stone floor, yaw 0 = +Z, -90 = +X, 90 = -X, 180 = -Z.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class JetPropulsionGameTests {

    private static final String JET = "avatarbending:jet_propulsion";
    private static final String AIR_WALK = "avatarbending:jet_propulsion_air_walk";
    private static final String WALL_RUN = "avatarbending:jet_propulsion_wall_run";

    private JetPropulsionGameTests() {}

    private static BenderState master() {
        return freshFireState(MasteryTier.MASTER, JET);
    }

    /** A networked caster standing at relative (x, y, z) (see the class javadoc for why networked). */
    private static ServerPlayer caster(GameTestHelper helper, int x, int y, int z, float yaw, float pitch) {
        Abilities.bootstrap();
        ServerPlayer player = AbilityGameTestSupport.newNetworkedServerPlayer(helper);
        BlockPos abs = helper.absolutePos(new BlockPos(x, y, z));
        player.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, yaw, pitch);
        return player;
    }

    private static List<JetPropulsionConstruct> jetsOf(GameTestHelper helper, ServerPlayer caster) {
        AABB wide = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(64.0);
        return helper.getLevel().getEntitiesOfClass(JetPropulsionConstruct.class, wide,
                c -> caster.getUUID().equals(c.ownerId()));
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < 1e-6;
    }

    private static double speed(Vec3 v) {
        return Math.sqrt(v.x * v.x + v.y * v.y + v.z * v.z);
    }

    private static int slowFallTicks(ServerPlayer p) {
        MobEffectInstance e = p.getEffect(MobEffects.SLOW_FALLING);
        return e == null ? 0 : e.getDuration();
    }

    /** Test ticks after which a flight of {@code ticks} thrust ticks is certainly over. */
    private static int over(int ticks) {
        return ticks + 5;
    }

    // ------------------------------------------------------------------
    // Launch: a tap and a full charge both launch along the aim with a lift, bounded, flagged for the
    // client, a fuel record, a Slow Falling cushion and ONE FLIGHT timer; the full charge launches
    // harder, flies longer, and costs double (chi * (1 + charge)).
    // Red if JetPropulsion.execute ignores ctx.charge() (the full launch is not stronger / not
    // longer), loses hurtMarked, the slow fall (no effect), the construct (no timer) or the fuel
    // record; or boostVelocity loses its MAX_BOOST_SPEED clamp (the speed assert).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "jetpropulsion")
    public static void aChargedLaunchIsStrongerAndLongerThanATapAndBothAreBounded(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer tap = caster(helper, 2, 1, 2, 0f, 0f);
        ServerPlayer full = caster(helper, 10, 1, 2, 0f, 0f);
        BenderState tapState = master(), fullState = master();
        float tapChi = tapState.chi().get(), fullChi = fullState.chi().get();

        helper.assertTrue(cast(tap, tapState, JET, 0f), "setup: the tap launch");
        helper.assertTrue(cast(full, fullState, JET, 1f), "setup: the full launch");

        Vec3 vt = tap.getDeltaMovement(), vf = full.getDeltaMovement();
        helper.assertTrue(vt.y > 0 && vt.z > 0, "a tap launches forward and up, got " + vt);
        helper.assertTrue(vf.y > vt.y && vf.z > vt.z, "a full charge launches harder: " + vf + " vs " + vt);
        helper.assertTrue(speed(vt) <= JetPropulsionMath.MAX_BOOST_SPEED + 1e-9
                        && speed(vf) <= JetPropulsionMath.MAX_BOOST_SPEED + 1e-9, "both launches are capped");
        helper.assertTrue(tap.hurtMarked && full.hurtMarked, "flagged so the client receives the velocity");

        helper.assertTrue(JetPropulsion.fuelUsed(tap) == JetPropulsionMath.FLIGHT_MIN_TICKS
                        && JetPropulsion.fuelUsed(full) == JetPropulsionMath.FLIGHT_MAX_TICKS,
                "the fuel recorded is the thrust ticks granted: " + JetPropulsion.fuelUsed(tap) + " / "
                        + JetPropulsion.fuelUsed(full));
        helper.assertTrue(slowFallTicks(tap) >= JetPropulsionMath.FLIGHT_MIN_TICKS
                        && slowFallTicks(full) > slowFallTicks(tap),
                "a Slow Fall cushion, longer for the longer flight: " + slowFallTicks(tap) + " / " + slowFallTicks(full));
        helper.assertTrue(slowFallTicks(full) <= JetPropulsionMath.MAX_SLOW_FALL_TICKS, "and bounded");
        List<JetPropulsionConstruct> tapJets = jetsOf(helper, tap), fullJets = jetsOf(helper, full);
        helper.assertTrue(tapJets.size() == 1 && tapJets.get(0).mode() == JetPropulsionConstruct.Mode.FLIGHT
                        && fullJets.size() == 1, "one FLIGHT timer per cast");
        helper.assertTrue(Math.abs((tapChi - tapState.chi().get()) - 14f) < 0.001f, "a tap costs 14 chi");
        helper.assertTrue(Math.abs((fullChi - fullState.chi().get()) - 28f) < 0.001f, "a full charge costs double");
        helper.assertFalse(tapState.cooldowns().isReady(JET), "the cast starts the cooldown");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Flight is steered by the look and bounded every tick; it lasts exactly its granted ticks.
    // Aim +Z at the cast, then turn to +X: by the end the velocity has swung toward +X. Every tick the
    // speed stays under the boost cap and the horizontal speed under the flight cap once underway.
    // Red if flightTick stops reading the look (vx never grows), loses the speed caps (flightStep), or
    // the timer outlives its ticks (still present after over(10)).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "jetpropulsion")
    public static void flightIsSteeredByTheLookBoundedEveryTickAndEndsOnSchedule(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = caster(helper, 2, 1, 2, 0f, 0f);
        helper.assertTrue(cast(caster, master(), JET, 0f), "setup: the launch");
        JetPropulsionConstruct jet = jetsOf(helper, caster).get(0);

        helper.onEachTick(() -> {
            Vec3 v = caster.getDeltaMovement();
            helper.assertTrue(speed(v) <= JetPropulsionMath.MAX_BOOST_SPEED + 1e-9,
                    "the speed must stay capped every tick, got " + speed(v));
        });
        helper.runAfterDelay(2, () -> {
            caster.setYRot(-90f); // turn to face +X
            caster.setYHeadRot(-90f);
        });
        helper.runAfterDelay(8, () -> {
            Vec3 v = caster.getDeltaMovement();
            helper.assertTrue(v.x > 0.25, "after turning to +X the flight must steer that way, got " + v);
            helper.assertTrue(Math.hypot(v.x, v.z) <= JetPropulsionMath.MAX_FLIGHT_HORIZONTAL + 1e-9,
                    "the horizontal speed is capped once underway");
        });
        helper.runAfterDelay(over(JetPropulsionMath.FLIGHT_MIN_TICKS), () -> {
            helper.assertTrue(jet.isRemoved(), "a tap flight ends after its " + JetPropulsionMath.FLIGHT_MIN_TICKS + " ticks");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // No infinite flight: airborne casts draw on ONE tank. Two full-charge casts in mid-air burn
    // 40 + 30 of the 70; a third is refused (no velocity change, no new timer, chi and cooldown handed
    // back) - and a cast from the ground refills it.
    // Red if grantFuel stops limiting (the second grants 40 / the third flies), if fuel is not recorded
    // (used stays 0), or if an empty-tank cast stops refunding (chi / cooldown differ).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "jetpropulsion")
    public static void airborneCastsShareOneTankAndRunDry(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = caster(helper, 2, 1, 2, 0f, 0f);
        caster.setOnGround(false);
        BenderState state = master();

        helper.assertTrue(cast(caster, state, JET, 1f), "setup: first cast");
        helper.assertTrue(JetPropulsion.fuelUsed(caster) == 40, "the first burns 40, used " + JetPropulsion.fuelUsed(caster));
        state.cooldowns().set(JET, 0);
        helper.assertTrue(cast(caster, state, JET, 1f), "setup: second cast");
        helper.assertTrue(JetPropulsion.fuelUsed(caster) == JetPropulsionMath.AIR_BUDGET_TICKS,
                "the second is cut to what is left: used " + JetPropulsion.fuelUsed(caster));

        state.cooldowns().set(JET, 0);
        float chiBefore = state.chi().get();
        Vec3 velocityBefore = caster.getDeltaMovement();
        JetPropulsionConstruct running = jetsOf(helper, caster).get(0);
        helper.assertTrue(cast(caster, state, JET, 1f), "the third cast is accepted but has nothing to burn");

        helper.assertTrue(caster.getDeltaMovement().equals(velocityBefore), "no new thrust from an empty tank");
        helper.assertTrue(near(state.chi().get(), chiBefore)
                        && state.cooldowns().remaining(JET) == MovementRules.REFUND_COOLDOWN_TICKS,
                "the empty-tank cast is refunded (chi back, only the short floor cooldown left)");
        helper.assertTrue(JetPropulsion.fuelUsed(caster) == JetPropulsionMath.AIR_BUDGET_TICKS, "the tank stays empty");
        helper.assertTrue(!running.isRemoved() && jetsOf(helper, caster).size() == 1,
                "and the running jet is not disturbed");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // A cast made from solid ground refills the tank.
    // Red if fuelUsedAtCast stops looking at the ground (the cast is refused with the tank 'empty').
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "jetpropulsion")
    public static void aCastFromTheGroundRefillsTheTank(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = caster(helper, 2, 1, 2, 0f, 0f);
        JetPropulsion.setFuelUsed(caster, JetPropulsionMath.AIR_BUDGET_TICKS);
        caster.setOnGround(true);

        helper.assertTrue(cast(caster, master(), JET, 0f), "setup: the cast");

        helper.assertTrue(JetPropulsion.fuelUsed(caster) == JetPropulsionMath.FLIGHT_MIN_TICKS,
                "the tank was refilled and then this tap burned " + JetPropulsionMath.FLIGHT_MIN_TICKS
                        + ", used " + JetPropulsion.fuelUsed(caster));
        helper.assertTrue(caster.getDeltaMovement().y > 0, "and the launch happened");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // The refill does not trust the client's onGround: a caster 4 blocks above the floor who REPORTS
    // onGround=true (a modified client) gets no refill - the stored 30 stays and the tap adds 10.
    // Red if JetPropulsion.grantFuel passes player.onGround() straight to fuelUsedAtCast (the tank is
    // refilled: used == 10, not 40), i.e. if the serverSeesSupport probe is dropped.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "jetpropulsion")
    public static void aSpoofedOnGroundFlagWithNothingBelowDoesNotRefillTheTank(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = caster(helper, 2, 4, 2, 0f, 0f);
        JetPropulsion.setFuelUsed(caster, 30);
        caster.setOnGround(true); // the client's claim; the server sees only air under the feet

        helper.assertTrue(cast(caster, master(), JET, 0f), "setup: the cast");

        helper.assertTrue(JetPropulsion.fuelUsed(caster) == 30 + JetPropulsionMath.FLIGHT_MIN_TICKS,
                "no refill from a spoofed onGround: expected 40 used, got " + JetPropulsion.fuelUsed(caster));
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // MASTER tier is required, and ADEPT is refused (checked per variant: the family is learned).
    // Red if JetPropulsion.requiredTier drops to ADEPT (the cast is accepted).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "jetpropulsion")
    public static void anAdeptCannotCastJetPropulsion(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = caster(helper, 2, 1, 2, 0f, 0f);
        BenderState adept = freshFireState(MasteryTier.ADEPT, JET);
        float chiBefore = adept.chi().get();

        helper.assertFalse(cast(caster, adept, JET, 0f), "an Adept must not be able to cast the Master jet");
        helper.assertFalse(cast(caster, adept, AIR_WALK, 0f), "nor its air-walk variant");
        helper.assertFalse(cast(caster, adept, WALL_RUN, 0f), "nor its wall-run variant");

        helper.assertTrue(caster.getDeltaMovement().equals(Vec3.ZERO), "nothing moved");
        helper.assertTrue(near(adept.chi().get(), chiBefore), "no chi was spent");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // A gliding caster is never moved by a jet (all three casts), and each is refunded.
    // Red if MovementCast.movable stops checking isFallFlying (the caster is launched / a timer spawns).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "jetpropulsion")
    public static void aGlidingCasterIsNeverMovedByAJet(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        helper.setBlock(2, 1, 3, Blocks.STONE); // a wall in front, so the wall run has no excuse
        ServerPlayer caster = caster(helper, 2, 1, 2, 0f, 0f);
        caster.startFallFlying();
        BenderState state = master();
        float chiBefore = state.chi().get();

        for (String id : new String[] {JET, AIR_WALK, WALL_RUN}) {
            helper.assertTrue(cast(caster, state, id, 0f), id + ": the cast itself is accepted");
            helper.assertTrue(caster.getDeltaMovement().equals(Vec3.ZERO), id + ": a glider is not pushed");
            helper.assertTrue(jetsOf(helper, caster).isEmpty(), id + ": no jet timer");
            helper.assertTrue(near(state.chi().get(), chiBefore)
                    && state.cooldowns().remaining(id) == MovementRules.REFUND_COOLDOWN_TICKS, id + ": refunded");
        }
        helper.assertTrue(JetPropulsion.fuelUsed(caster) == 0, "and no fuel was burned");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Casting another jet variant replaces the running one: never two controllers on one velocity.
    // Red if JetPropulsionConstruct.begin stops calling cancelMovementOf (two timers; the first stays).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "jetpropulsion")
    public static void aNewJetReplacesTheRunningOne(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = caster(helper, 2, 1, 2, 0f, 0f);
        BenderState state = master();

        helper.assertTrue(cast(caster, state, JET, 0f), "setup: the flight");
        JetPropulsionConstruct flight = jetsOf(helper, caster).get(0);
        helper.assertTrue(cast(caster, state, AIR_WALK, 0f), "setup: then the air walk");

        List<JetPropulsionConstruct> now = jetsOf(helper, caster);
        helper.assertTrue(now.size() == 1 && now.get(0).mode() == JetPropulsionConstruct.Mode.AIR_WALK && flight.isRemoved(),
                "the air walk must replace the flight, got " + now.size() + " timers");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // AIR WALK (R, MODIFIER): the cast gives the first jet-step velocity (a walking pace along the look
    // and the lift-off), Slow Falling, a timer in AIR_WALK mode and its own cooldown; each tick the
    // construct writes exactly the pure airWalkVelocity of its tick, which holds the height.
    // Red if the variant stops setting the step velocity / timer / slow fall, if constructTick stops
    // driving the walk (the per-tick velocity differs), or if the steps stop following the look.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "jetpropulsion")
    public static void theAirWalkWritesTheStepVelocityEveryTick(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = caster(helper, 2, 1, 2, 0f, 0f);
        BenderState state = master();

        helper.assertTrue(cast(caster, state, AIR_WALK, 0f), "the air walk must be castable with only the family root learned");

        double[] first = JetPropulsionMath.airWalkVelocity(0, 0, 1);
        Vec3 v0 = caster.getDeltaMovement();
        helper.assertTrue(near(v0.x, first[0]) && near(v0.y, first[1]) && near(v0.z, first[2]),
                "the cast writes the first step, got " + v0);
        helper.assertTrue(caster.hurtMarked, "flagged for the client");
        helper.assertTrue(slowFallTicks(caster) > JetPropulsionMath.AIR_WALK_TICKS, "Slow Falling afterwards");
        helper.assertFalse(state.cooldowns().isReady(AIR_WALK), "its own cooldown");
        helper.assertTrue(state.cooldowns().isReady(JET), "the root's is untouched");
        JetPropulsionConstruct walk = jetsOf(helper, caster).get(0);
        helper.assertTrue(walk.mode() == JetPropulsionConstruct.Mode.AIR_WALK, "an AIR_WALK timer");

        helper.runAfterDelay(9, () -> {
            int elapsed = walk.elapsedTicks();
            helper.assertTrue(elapsed >= 4, "the walk is running, elapsed " + elapsed);
            double[] expected = JetPropulsionMath.airWalkVelocity(elapsed - 1, 0, 1);
            Vec3 v = caster.getDeltaMovement();
            helper.assertTrue(near(v.x, expected[0]) && near(v.y, expected[1]) && near(v.z, expected[2]),
                    "tick " + (elapsed - 1) + " must write " + java.util.Arrays.toString(expected) + ", got " + v);
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // The air walk ends when the caster comes back down (after the first step), instead of running its
    // whole time on the ground.
    // Red if airWalkTick loses its landing rule (the timer is still present after the landing).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "jetpropulsion")
    public static void theAirWalkEndsWhenTheCasterLands(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = caster(helper, 2, 1, 2, 0f, 0f);
        helper.assertTrue(cast(caster, master(), AIR_WALK, 0f), "setup: the air walk");
        JetPropulsionConstruct walk = jetsOf(helper, caster).get(0);

        helper.runAfterDelay(JetPropulsionMath.STEP_PERIOD + 2, () -> {
            helper.assertFalse(walk.isRemoved(), "still walking while airborne");
            caster.setOnGround(true);
        });
        helper.runAfterDelay(JetPropulsionMath.STEP_PERIOD + 6, () -> {
            helper.assertTrue(walk.isRemoved(), "landing must end the air walk");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // WALL RUN (shift, SHIFT): facing a wall one block ahead, the cast starts climbing (up at the climb
    // speed, a little into the wall), takes jet fuel and starts a WALL_RUN timer; when the wall ends the
    // runner hops over the top and the timer ends.
    // Red if the variant stops writing the climb (velocity), the timer re-probe is removed (the run
    // never ends), or the vault is removed (no hop when the wall ends).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "jetpropulsion")
    public static void aWallRunClimbsAFacedWallAndHopsOverTheTop(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        for (int x = 1; x <= 3; x++) for (int y = 1; y <= 4; y++) helper.setBlock(x, y, 3, Blocks.STONE);
        ServerPlayer caster = caster(helper, 2, 1, 2, 0f, 0f);   // facing +Z, a wall right ahead
        BenderState state = master();

        helper.assertTrue(cast(caster, state, WALL_RUN, 0f), "the wall run must be castable with only the family root learned");

        Vec3 v = caster.getDeltaMovement();
        helper.assertTrue(near(v.y, JetPropulsionMath.CLIMB_SPEED) && near(v.z, JetPropulsionMath.WALL_PRESS) && near(v.x, 0.0),
                "the cast must start the climb into the +Z wall, got " + v);
        helper.assertTrue(caster.hurtMarked, "flagged for the client");
        JetPropulsionConstruct run = jetsOf(helper, caster).get(0);
        helper.assertTrue(run.mode() == JetPropulsionConstruct.Mode.WALL_RUN, "a WALL_RUN timer");
        helper.assertTrue(JetPropulsion.fuelUsed(caster) == JetPropulsionMath.WALL_RUN_TICKS, "the run is paid in fuel");
        helper.assertFalse(state.cooldowns().isReady(WALL_RUN), "its own cooldown");

        helper.runAfterDelay(3, () -> {
            helper.assertFalse(run.isRemoved(), "still climbing while the wall lasts");
            helper.assertTrue(near(caster.getDeltaMovement().y, JetPropulsionMath.CLIMB_SPEED), "at the climb speed");
            // The wall ends (the top of the cliff): remove it.
            for (int x = 1; x <= 3; x++) for (int y = 1; y <= 4; y++) helper.setBlock(x, y, 3, Blocks.AIR);
        });
        helper.runAfterDelay(7, () -> {
            helper.assertTrue(run.descending() && !run.isRemoved(),
                    "the climb ends when the wall does and the runner comes down on braking pulses");
            Vec3 hop = caster.getDeltaMovement();
            helper.assertTrue(near(hop.y, JetPropulsionMath.VAULT_UP) && near(hop.z, JetPropulsionMath.VAULT_FORWARD),
                    "with a hop over the top (up and onto the ledge), got " + hop);
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // Facing open air, the wall run does nothing and is refunded ("facing open air, nothing happens").
    // Red if findWall stops requiring a block hit (the caster climbs air), or the refund is lost.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "jetpropulsion")
    public static void aWallRunInOpenAirDoesNothingAndIsRefunded(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = caster(helper, 2, 1, 2, 0f, 0f);
        BenderState state = master();
        float chiBefore = state.chi().get();

        helper.assertTrue(cast(caster, state, WALL_RUN, 0f), "the cast itself is accepted");

        helper.assertTrue(caster.getDeltaMovement().equals(Vec3.ZERO), "no climb in open air, got " + caster.getDeltaMovement());
        helper.assertTrue(jetsOf(helper, caster).isEmpty(), "no timer");
        helper.assertTrue(near(state.chi().get(), chiBefore)
                && state.cooldowns().remaining(WALL_RUN) == MovementRules.REFUND_COOLDOWN_TICKS, "refunded");
        helper.assertTrue(JetPropulsion.fuelUsed(caster) == 0, "and no fuel burned");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // The wall is found on every side, from the hit FACE (R-D): a one-block wall adjacent to the caster
    // in each of the four directions gives a press INTO that wall. Face regression: a
    // BlockPos.containing / look-vector probe gets the negative directions or the pitched case wrong.
    // Red if findWall / the inward direction (-hit.getDirection()) loses a sign (the press points the
    // wrong way or the wall is missed).
    // ------------------------------------------------------------------
    private static void wallRunFaces(GameTestHelper helper, int wallDx, int wallDz, float yaw, float pitch) {
        buildFloor(helper, Blocks.STONE);
        helper.setBlock(2 + wallDx, 1, 2 + wallDz, Blocks.STONE);   // one block tall: a pitched ray would clear it
        ServerPlayer caster = caster(helper, 2, 1, 2, yaw, pitch);

        helper.assertTrue(cast(caster, master(), WALL_RUN, 0f), "the wall run must find the wall at (" + wallDx + "," + wallDz + ")");

        Vec3 v = caster.getDeltaMovement();
        helper.assertTrue(near(v.y, JetPropulsionMath.CLIMB_SPEED), "it climbs, got " + v);
        helper.assertTrue(near(v.x, wallDx * JetPropulsionMath.WALL_PRESS) && near(v.z, wallDz * JetPropulsionMath.WALL_PRESS),
                "and presses INTO the wall at (" + wallDx + "," + wallDz + "), got " + v);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "jetpropulsion")
    public static void wallRunFindsAWallToThePositiveX(GameTestHelper helper) { wallRunFaces(helper, 1, 0, -90f, 0f); }

    @GameTest(template = "empty", batch = "jetpropulsion")
    public static void wallRunFindsAWallToTheNegativeX(GameTestHelper helper) { wallRunFaces(helper, -1, 0, 90f, 0f); }

    @GameTest(template = "empty", batch = "jetpropulsion")
    public static void wallRunFindsAWallToTheNegativeZ(GameTestHelper helper) { wallRunFaces(helper, 0, -1, 180f, 0f); }

    /** Looking steeply UP at a one-block wall still finds it: the probe is along the horizontal facing. */
    @GameTest(template = "empty", batch = "jetpropulsion")
    public static void wallRunFindsAWallWhileLookingUp(GameTestHelper helper) { wallRunFaces(helper, 0, 1, 0f, -50f); }

    // ------------------------------------------------------------------
    // Each cast emits exactly ONE cast-time effect from the player emitter (the cast start that carries
    // the release clip, R29), for all three variants - and for a fizzled cast too (it resolves the
    // client's windup pose).
    // Red if any execute drops its ctx.vfx().play (or its fizzle drops it), or plays two.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "jetpropulsion")
    public static void eachCastEmitsExactlyOneCastTimeEffectEvenWhenItFizzles(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        helper.setBlock(9, 1, 7, Blocks.STONE);
        ServerPlayer a = caster(helper, 2, 1, 2, 0f, 0f);
        ServerPlayer b = caster(helper, 5, 1, 2, 0f, 0f);
        ServerPlayer c = caster(helper, 9, 1, 6, 0f, 0f);   // wall right ahead at (9,1,7)
        ServerPlayer d = caster(helper, 12, 1, 2, 0f, 0f);  // open air: the wall run fizzles
        int[] before = {AnimationSync.vfxEmissions(a), AnimationSync.vfxEmissions(b),
                AnimationSync.vfxEmissions(c), AnimationSync.vfxEmissions(d)};

        helper.assertTrue(cast(a, master(), JET, 0f), "setup: flight");
        helper.assertTrue(cast(b, master(), AIR_WALK, 0f), "setup: air walk");
        helper.assertTrue(cast(c, master(), WALL_RUN, 0f), "setup: wall run");
        helper.assertTrue(cast(d, master(), WALL_RUN, 0f), "setup: fizzled wall run");

        ServerPlayer[] players = {a, b, c, d};
        String[] names = {"flight", "air walk", "wall run", "fizzled wall run"};
        for (int i = 0; i < players.length; i++) {
            int emitted = AnimationSync.vfxEmissions(players[i]) - before[i];
            helper.assertTrue(emitted == 1, names[i] + " must emit exactly one cast-time effect, got " + emitted);
        }
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // A caster who disconnects (here: removed from the world) ends the jet at once and is never pushed
    // again.
    // Red if constructTick no longer ends on a missing owner (the velocity is rewritten).
    // (The line that turns it red is BendingConstruct.owner()'s null on a removed player, via
    // FireMovementConstruct.movableOwner; there is no ability-side line to break.)
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "jetpropulsion")
    public static void aJetEndsWhenTheCasterGoesOffline(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = caster(helper, 2, 1, 2, 0f, 0f);
        helper.assertTrue(cast(caster, master(), JET, 1f), "setup: a full-charge flight");
        JetPropulsionConstruct jet = jetsOf(helper, caster).get(0);

        caster.setRemoved(Entity.RemovalReason.DISCARDED);
        caster.setDeltaMovement(Vec3.ZERO);

        helper.runAfterDelay(4, () -> {
            helper.assertTrue(jet.isRemoved(), "the jet of an offline caster must end");
            helper.assertTrue(caster.getDeltaMovement().equals(Vec3.ZERO), "and must not push them any more");
            helper.succeed();
        });
    }
}
