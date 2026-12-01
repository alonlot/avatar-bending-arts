package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.water.WaterPlanHooks;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.WaterAbilityIds;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.WaterMassConstruct;
import com.avatarbending.entity.water.WaterProjectileConstruct;
import com.avatarbending.entity.water.WaterWardConstruct;
import com.avatarbending.worldgen.water.SpiritOasisRite;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/**
 * #13 Phase Change: instant re-phase of everything the bender owns (liquid, ice, vapor, liquid),
 * counter-phase theft (the seized construct is carried once round the bender, changes state and is
 * sent back), ice tunneling, the pinwheel and the Spirit Oasis rite finish. Every cast goes through
 * {@code AbilityCaster.tryCast}; every effect lands on its clip's strike beat. Each test builds its
 * own volume (stone floor, stone lid, cleared air) so no plot terrain can leak in.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class PhaseChangeGameTests {
    public static final String BATCH_PHASE = "water_phase_change";

    private PhaseChangeGameTests() {}

    @AfterBatch(batch = BATCH_PHASE)
    public static void afterBatch(ServerLevel level) {
        level.setDayTime(ordinaryDayTime());
        level.setWeatherParameters(6000, 0, false, false);
    }

    private static int strike(String name) { return WhipAndShieldGameTests.strike(name); }

    /** Stone floor and lid, air between: nothing from the plot's natural terrain can fall in. */
    private static void arena(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        for (int x = 0; x < WIDTH; x++) {
            for (int z = 0; z < DEPTH; z++) {
                for (int y = 1; y <= 5; y++) h.setBlock(x, y, z, Blocks.AIR);
                h.setBlock(x, 6, z, Blocks.STONE);
            }
        }
    }

    // ------------------------------------------------------------------ L: re-phase

    /** The caster's raised shield: an owned, non-held construct that L re-phases in place. */
    private static WaterWardConstruct ward(GameTestHelper h) {
        List<WaterWardConstruct> wards = inTest(h, WaterWardConstruct.class);
        h.assertTrue(wards.size() == 1, "setup: one raised ward, found " + wards.size());
        return wards.get(0);
    }

    @GameTest(template = TEMPLATE, batch = BATCH_PHASE)
    public static void phaseChangeRephasesOwnedConstructsInstantly(GameTestHelper h) {
        arena(h);
        pool(h, 6, 4, 7, 5);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "water_shield", "phase_change");
        h.assertTrue(cast(caster, state, "water_shield", 1f), "raise a shield first");
        h.startSequence().thenExecuteAfter(strike("water_shield"), () -> {
            h.assertTrue(ward(h).phase() == WaterPhase.LIQUID, "setup: liquid");
            h.assertTrue(cast(caster, state, "phase_change", 0f), "L must be accepted");
        }).thenExecuteAfter(strike("phase_change"), () -> {
            WaterWardConstruct ward = ward(h);
            h.assertTrue(ward.phase() == WaterPhase.ICE, "Phase Change re-phases instantly: no set time, no re-cast (D1)");
            h.assertFalse(ward.isSetting(), "and nothing is left setting");
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_PHASE)
    public static void repeatedPhaseChangeCyclesLiquidIceVaporLiquid(GameTestHelper h) {
        arena(h);
        pool(h, 6, 4, 7, 5);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "water_shield", "phase_change");
        h.assertTrue(cast(caster, state, "water_shield", 1f), "raise a shield first");
        WaterPhase[] seen = new WaterPhase[3];
        var seq = h.startSequence().thenExecuteAfter(strike("water_shield"), () -> { });
        for (int i = 0; i < 3; i++) {
            final int n = i;
            seq.thenExecute(() -> {
                state.cooldowns().set(WaterAbilityIds.id("phase_change"), 0);
                h.assertTrue(cast(caster, state, "phase_change", 0f), "L cast " + n);
            }).thenExecuteAfter(strike("phase_change"), () -> seen[n] = ward(h).phase());
        }
        seq.thenExecute(() -> {
            h.assertTrue(seen[0] == WaterPhase.ICE && seen[1] == WaterPhase.VAPOR && seen[2] == WaterPhase.LIQUID,
                    "the cycle is liquid, ice, vapor, liquid: " + seen[0] + " " + seen[1] + " " + seen[2]);
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_PHASE)
    public static void phaseChangeLeavesOtherBendersConstructsAlone(GameTestHelper h) {
        arena(h);
        pool(h, 6, 4, 7, 5);
        pool(h, 6, 8, 7, 9);
        ServerPlayer master = caster(h, 2, 1, 2, 0f, 0f);
        ServerPlayer other = caster(h, 10, 1, 2, 0f, 0f);
        BenderState m = water(master, MasteryTier.MASTER, "water_shield", "phase_change");
        BenderState o = water(other, MasteryTier.NOVICE, "stream_the_water");
        h.assertTrue(cast(master, m, "water_shield", 1f), "master ward");
        h.assertTrue(cast(other, o, "stream_the_water", 0f), "other mass");
        h.startSequence().thenExecuteAfter(strike("stream_the_water"), () -> {
            h.assertTrue(inTest(h, WaterMassConstruct.class).size() == 1, "setup: the other bender's mass");
            h.assertTrue(cast(master, m, "phase_change", 0f), "L");
        }).thenExecuteAfter(strike("phase_change"), () -> {
            h.assertTrue(ward(h).phase() == WaterPhase.ICE, "the caster's own construct changes");
            List<WaterMassConstruct> masses = inTest(h, WaterMassConstruct.class);
            h.assertTrue(masses.size() == 1 && masses.get(0).phase() == WaterPhase.LIQUID
                    && masses.get(0).isOwnedBy(other), "the other bender's mass is untouched and still held");
            h.assertTrue(inTest(h, WaterProjectileConstruct.class).isEmpty(), "nothing of theirs is pushed out");
        }).thenSucceed();
    }

    /**
     * A mass the caster holds that changes phase is spent into a projectile of its new phase,
     * pushed out along the look: it does not hover on as an ice cluster with nothing to do.
     */
    @GameTest(template = TEMPLATE, batch = BATCH_PHASE)
    public static void aHeldMassThatFreezesIsPushedOutAsAnIceSlug(GameTestHelper h) {
        arena(h);
        pool(h, 6, 4, 7, 5);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "stream_the_water", "phase_change");
        h.assertTrue(cast(caster, state, "stream_the_water", 0f), "draw a mass first");
        double[] first = {0};
        h.startSequence().thenExecuteAfter(strike("stream_the_water"), () -> {
            h.assertTrue(inTest(h, WaterMassConstruct.class).size() == 1, "setup: one held mass");
            h.assertTrue(cast(caster, state, "phase_change", 0f), "L must be accepted");
        }).thenExecuteAfter(strike("phase_change"), () -> {
            h.assertTrue(inTest(h, WaterMassConstruct.class).isEmpty(), "no held mass remains: it was spent");
            List<WaterProjectileConstruct> shots = inTest(h, WaterProjectileConstruct.class);
            h.assertTrue(shots.size() == 1, "one projectile, found " + shots.size());
            WaterProjectileConstruct p = shots.get(0);
            h.assertTrue(p.isOwnedBy(caster), "owned by the caster");
            h.assertTrue(p.phase() == WaterPhase.ICE, "an ice slug: " + p.phase());
            h.assertTrue(p.velocity().dot(caster.getLookAngle()) > 0, "moving along the look: " + p.velocity());
            first[0] = p.distanceTo(caster);
        }).thenExecuteAfter(1, () -> {
            List<WaterProjectileConstruct> shots = inTest(h, WaterProjectileConstruct.class);
            h.assertTrue(shots.size() == 1, "still flying");
            h.assertTrue(shots.get(0).distanceTo(caster) > first[0] + 0.5, "it keeps moving away from the caster");
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_PHASE)
    public static void aHeldVaporMassThatCondensesIsPushedOutAsAWaterBullet(GameTestHelper h) {
        arena(h);
        pool(h, 6, 4, 7, 5);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "stream_the_water", "phase_change");
        h.assertTrue(cast(caster, state, "stream_the_water", 0f), "draw a mass first");
        h.startSequence().thenExecuteAfter(strike("stream_the_water"), () -> {
            WaterMassConstruct mass = inTest(h, WaterMassConstruct.class).get(0);
            mass.setPhaseNow(WaterPhase.VAPOR);
            h.assertTrue(cast(caster, state, "phase_change", 0f), "L must be accepted");
        }).thenExecuteAfter(strike("phase_change"), () -> {
            h.assertTrue(inTest(h, WaterMassConstruct.class).isEmpty(), "no held mass remains");
            List<WaterProjectileConstruct> shots = inTest(h, WaterProjectileConstruct.class);
            h.assertTrue(shots.size() == 1, "one projectile, found " + shots.size());
            h.assertTrue(shots.get(0).phase() == WaterPhase.LIQUID, "a water bullet: " + shots.get(0).phase());
            h.assertTrue(shots.get(0).velocity().dot(caster.getLookAngle()) > 0, "moving along the look");
        }).thenSucceed();
    }

    // ------------------------------------------------------------------ R: counter-phase

    /** The enemy's bullet flies at the master from seven blocks; returns it once it exists. */
    private static WaterProjectileConstruct incoming(GameTestHelper h, ServerPlayer attacker) {
        List<WaterProjectileConstruct> shots = inTest(h, WaterProjectileConstruct.class);
        h.assertTrue(shots.size() == 1, "setup: one incoming bullet, found " + shots.size());
        WaterProjectileConstruct shot = shots.get(0);
        h.assertTrue(shot.isOwnedBy(attacker) && shot.velocity().z < 0, "setup: flying at the master");
        return shot;
    }

    @GameTest(template = TEMPLATE, batch = BATCH_PHASE)
    public static void counterPhaseStealsAnIncomingEnemyConstruct(GameTestHelper h) {
        arena(h);
        pool(h, 12, 3, 13, 5);
        pool(h, 12, 8, 13, 10);
        ServerPlayer attacker = caster(h, 8, 1, 11, 180f, 0f);
        ServerPlayer master = caster(h, 8, 1, 4, 0f, 0f);
        BenderState a = water(attacker, MasteryTier.NOVICE, "water_bullet");
        BenderState m = water(master, MasteryTier.MASTER, "phase_change");
        h.assertTrue(cast(attacker, a, "water_bullet", 0f), "the attack must be accepted");
        WaterProjectileConstruct[] shot = new WaterProjectileConstruct[1];
        h.startSequence().thenExecuteAfter(strike("water_bullet"), () -> {
            shot[0] = incoming(h, attacker);
            h.assertTrue(cast(master, m, "phase_change_counter", 0f), "R must be accepted");
            h.assertTrue(shot[0].isOwnedBy(master), "the counter seizes the enemy construct at once");
            h.assertTrue(shot[0].isHeld() && shot[0].velocity().lengthSqr() < 1e-6,
                    "and holds it, carried round the bender, not flying on");
        }).thenExecuteAfter(strike("phase_change_counter"), () -> {
            h.assertTrue(shot[0].isOwnedBy(master), "still the master's");
            h.assertTrue(shot[0].phase() == WaterPhase.ICE, "the palm changes its state on the strike beat");
            h.assertFalse(shot[0].isHeld(), "and lets it go");
            h.assertTrue(shot[0].velocity().z > 0, "sent back the way the master looks: " + shot[0].velocity());
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_PHASE)
    public static void counterPhaseSendsASeizedHeldMassBackAsAProjectile(GameTestHelper h) {
        arena(h);
        pool(h, 12, 8, 13, 10);
        ServerPlayer attacker = caster(h, 8, 1, 11, 180f, 0f);
        ServerPlayer master = caster(h, 8, 1, 4, 0f, 0f);
        BenderState a = water(attacker, MasteryTier.NOVICE, "stream_the_water");
        BenderState m = water(master, MasteryTier.MASTER, "phase_change");
        h.assertTrue(cast(attacker, a, "stream_the_water", 0f), "the enemy draws a mass");
        double[] first = {0};
        h.startSequence().thenExecuteAfter(strike("stream_the_water"), () -> {
            h.assertTrue(inTest(h, WaterMassConstruct.class).size() == 1, "setup: one enemy mass");
            h.assertTrue(cast(master, m, "phase_change_counter", 0f), "R must be accepted");
            h.assertTrue(inTest(h, WaterMassConstruct.class).get(0).isOwnedBy(master), "the mass is seized at once");
        }).thenExecuteAfter(strike("phase_change_counter"), () -> {
            h.assertTrue(inTest(h, WaterMassConstruct.class).isEmpty(), "the mass is spent into the launch");
            List<WaterProjectileConstruct> shots = inTest(h, WaterProjectileConstruct.class);
            h.assertTrue(shots.size() == 1, "one projectile, found " + shots.size());
            WaterProjectileConstruct p = shots.get(0);
            h.assertTrue(p.isOwnedBy(master), "owned by the counter-caster");
            h.assertTrue(p.phase() == WaterPhase.ICE, "in the new phase");
            h.assertTrue(p.velocity().dot(master.getLookAngle()) > 0, "flying along the look: " + p.velocity());
            first[0] = p.distanceTo(master);
        }).thenExecuteAfter(1, () -> {
            List<WaterProjectileConstruct> shots = inTest(h, WaterProjectileConstruct.class);
            h.assertTrue(shots.size() == 1, "still flying ");
            h.assertTrue(shots.get(0).distanceTo(master) > first[0] + 1, "it keeps moving away from the master");
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_PHASE)
    public static void aHeldConstructCirclesTheBender(GameTestHelper h) {
        arena(h);
        pool(h, 12, 3, 13, 5);
        pool(h, 12, 8, 13, 10);
        ServerPlayer attacker = caster(h, 8, 1, 11, 180f, 0f);
        ServerPlayer master = caster(h, 8, 1, 4, 0f, 0f);
        BenderState a = water(attacker, MasteryTier.NOVICE, "water_bullet");
        BenderState m = water(master, MasteryTier.MASTER, "phase_change");
        h.assertTrue(cast(attacker, a, "water_bullet", 0f), "the attack must be accepted");
        WaterProjectileConstruct[] shot = new WaterProjectileConstruct[1];
        double[] closest = {99};
        boolean[] wentBehind = {false};
        h.onEachTick(() -> {
            if (shot[0] == null || !shot[0].isAlive() || !shot[0].isHeld()) return;
            double dz = shot[0].getZ() - master.getZ();
            closest[0] = Math.min(closest[0], Math.hypot(shot[0].getX() - master.getX(), dz));
            if (dz < -0.5) wentBehind[0] = true;
        });
        h.startSequence().thenExecuteAfter(strike("water_bullet"), () -> {
            shot[0] = incoming(h, attacker);
            h.assertTrue(cast(master, m, "phase_change_counter", 0f), "R must be accepted");
        }).thenExecuteAfter(strike("phase_change_counter"), () -> {
            h.assertTrue(wentBehind[0], "carried round behind the bender: a full turn, not a straight stop");
            h.assertTrue(closest[0] < 2.2, "drawn in close to the bender: " + closest[0]);
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_PHASE)
    public static void counterNeverTakesWhatIsBehindOrOwn(GameTestHelper h) {
        arena(h);
        pool(h, 3, 4, 4, 5);
        ServerPlayer master = caster(h, 8, 1, 6, 0f, 0f);
        ServerPlayer other = caster(h, 8, 1, 0, 0f, 0f);   // six blocks BEHIND the master (it faces +z)
        BenderState m = water(master, MasteryTier.MASTER, "stream_the_water", "phase_change");
        BenderState o = water(other, MasteryTier.NOVICE, "stream_the_water");
        h.assertTrue(cast(master, m, "stream_the_water", 0f), "the master's own mass");
        h.assertTrue(cast(other, o, "stream_the_water", 0f), "the mass behind the master");
        h.startSequence().thenExecuteAfter(strike("stream_the_water"), () -> {
            h.assertTrue(inTest(h, WaterMassConstruct.class).size() == 2, "setup: two masses");
            h.assertTrue(cast(master, m, "phase_change_counter", 0f), "R is accepted even with nothing to take");
        }).thenExecuteAfter(strike("phase_change_counter"), () -> {
            for (WaterMassConstruct c : inTest(h, WaterMassConstruct.class)) {
                h.assertTrue(c.phase() == WaterPhase.LIQUID, "nothing was counter-phased");
                h.assertTrue(c.isOwnedBy(master) || c.isOwnedBy(other), "owned by someone");
            }
            h.assertTrue(inTest(h, WaterMassConstruct.class).stream().filter(c -> c.isOwnedBy(other)).count() == 1,
                    "the construct behind the bender stays with its bender");
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_PHASE)
    public static void aRiteCounterSeizesButDoesNotChangeState(GameTestHelper h) {
        arena(h);
        pool(h, 12, 3, 13, 5);
        pool(h, 12, 8, 13, 10);
        ServerPlayer attacker = caster(h, 8, 1, 11, 180f, 0f);
        ServerPlayer novice = caster(h, 8, 1, 4, 0f, 0f);
        BenderState a = water(attacker, MasteryTier.NOVICE, "water_bullet");
        BenderState n = water(novice, MasteryTier.MASTER, "healing");
        h.assertFalse(n.hasLearned(WaterAbilityIds.id("phase_change")), "setup: not learned");
        h.assertTrue(cast(attacker, a, "water_bullet", 0f), "the attack must be accepted");
        WaterPlanHooks.Rite previous = WaterPlanHooks.rite();
        WaterPlanHooks.setRite(new WaterPlanHooks.Rite() {
            @Override public boolean isRiteArmed(ServerLevel l, ServerPlayer p) { return p == novice || previous.isRiteArmed(l, p); }
            @Override public void completeCounter(ServerLevel l, ServerPlayer p) { if (p != novice) previous.completeCounter(l, p); }
        });
        WaterProjectileConstruct[] shot = new WaterProjectileConstruct[1];
        h.startSequence().thenExecuteAfter(strike("water_bullet"), () -> {
            shot[0] = incoming(h, attacker);
            h.assertTrue(cast(novice, n, "phase_change_counter", 0f), "the armed rite admits the unlearned counter");
        }).thenExecuteAfter(strike("phase_change_counter"), () -> {
            h.assertTrue(shot[0].isOwnedBy(novice), "it still seizes");
            h.assertTrue(shot[0].phase() == WaterPhase.LIQUID, "but changing the state is the mastery: unlearned, it stays liquid");
            h.assertTrue(shot[0].velocity().z > 0, "and still sends it back");
        }).thenExecute(() -> WaterPlanHooks.setRite(previous)).thenSucceed();
    }

    // ------------------------------------------------------------------ shift: tunnel and pinwheel

    @GameTest(template = TEMPLATE, batch = BATCH_PHASE)
    public static void iceTunnelingVaporisesAnOpenWalkablePassage(GameTestHelper h) {
        arena(h);
        for (int x = 1; x <= 3; x++) for (int y = 1; y <= 3; y++) for (int z = 4; z <= 11; z++) h.setBlock(x, y, z, Blocks.ICE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "phase_change");
        h.assertTrue(cast(caster, state, "phase_change_tunnel", 0f), "shift must be accepted");
        // the melt advances one block deep every com.avatarbending.ability.water.PhaseChange.TUNNEL_STEP_TICKS from the strike beat
        h.startSequence().thenExecuteAfter(strike("phase_change_tunnel") + 6 * com.avatarbending.ability.water.PhaseChange.TUNNEL_STEP_TICKS, () -> {
            for (int z = 4; z <= 9; z++) {
                h.assertTrue(h.getBlockState(new BlockPos(2, 2, z)).isAir()
                        && h.getBlockState(new BlockPos(2, 1, z)).isAir(),
                        "a two-high open air passage at z=" + z + " (no water in the bore)");
            }
            h.assertTrue(h.getBlockState(new BlockPos(1, 2, 5)).is(Blocks.ICE), "only the passage is vaporised");
            h.assertTrue(h.getBlockState(new BlockPos(2, 3, 5)).is(Blocks.ICE), "and only two high");
            h.assertTrue(h.getBlockState(new BlockPos(2, 2, 10)).is(Blocks.ICE), "the passage is six deep, no more");
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_PHASE)
    public static void tunnelingThroughPlainStoneDoesNothing(GameTestHelper h) {
        arena(h);
        for (int x = 1; x <= 3; x++) for (int y = 1; y <= 3; y++) for (int z = 4; z <= 6; z++) h.setBlock(x, y, z, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "phase_change");
        h.assertTrue(cast(caster, state, "phase_change_tunnel", 0f), "shift is accepted");
        h.startSequence().thenExecuteAfter(strike("phase_change_tunnel"), () -> {
            h.assertTrue(h.getBlockState(new BlockPos(2, 2, 4)).is(Blocks.STONE), "stone is not ice: nothing melts");
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_PHASE)
    public static void pinwheelSpinsARaisedShield(GameTestHelper h) {
        arena(h);
        pool(h, 8, 1, 9, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "water_shield", "phase_change");
        h.assertTrue(cast(caster, state, "water_shield", 1f), "shield up");
        h.startSequence().thenExecuteAfter(strike("water_shield"), () -> {
            h.assertTrue(cast(caster, state, "phase_change_tunnel", 0f), "shift while blocking");
        }).thenExecuteAfter(strike("phase_change_tunnel"), () -> {
            List<WaterWardConstruct> wards = inTest(h, WaterWardConstruct.class);
            h.assertTrue(wards.size() == 1 && wards.get(0).isPinwheel(), "while blocking, shift is the water pinwheel");
        }).thenSucceed();
    }

    // ------------------------------------------------------------------ the rite

    @GameTest(template = TEMPLATE, batch = BATCH_PHASE)
    public static void counterIsRefusedUnlearnedWithoutTheRite(GameTestHelper h) {
        arena(h);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "healing");
        h.assertFalse(WaterPlanHooks.rite().isRiteArmed(h.getLevel(), caster), "setup: no rite armed");
        h.assertFalse(cast(caster, state, "phase_change_counter", 0f),
                "R-D2 is a rite allowance, not a blanket bypass: unlearned Phase Change is refused");
        h.succeed();
    }

    /** P-6 / spec 2.2 with a stub rite: the counter completes it on the strike beat. */
    @GameTest(template = TEMPLATE, batch = BATCH_FULL_MOON)
    public static void counterCompletesAnArmedRite(GameTestHelper h) {
        fullMoonNight(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "healing");
        int[] completed = {0};
        WaterPlanHooks.Rite previous = WaterPlanHooks.rite();
        WaterPlanHooks.setRite(new WaterPlanHooks.Rite() {
            @Override public boolean isRiteArmed(ServerLevel l, ServerPlayer p) {
                return p == caster ? completed[0] == 0 : previous.isRiteArmed(l, p);
            }
            @Override public void completeCounter(ServerLevel l, ServerPlayer p) {
                if (p == caster) completed[0]++; else previous.completeCounter(l, p);
            }
        });
        try {
            h.assertTrue(cast(caster, state, "phase_change_counter", 0f),
                    "the armed rite lets the counter be performed before it is learned (R-D2)");
        } catch (RuntimeException e) {
            WaterPlanHooks.setRite(previous);
            throw e;
        }
        h.startSequence().thenExecuteAfter(strike("phase_change_counter"), () -> {
            WaterPlanHooks.setRite(previous);
            h.assertTrue(completed[0] == 1, "the counter completes the armed rite exactly once, got " + completed[0]);
        }).thenSucceed();
    }

    /** The same through the real rite: arming teaches Phase Change; the counter spends the rite. */
    @GameTest(template = TEMPLATE, batch = BATCH_FULL_MOON)
    public static void counterSpendsTheRealRite(GameTestHelper h) {
        fullMoonNight(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "healing");
        h.assertTrue(SpiritOasisRite.arm(h.getLevel(), caster), "setup: the rite arms for a healer on a full-moon night");
        h.assertTrue(SpiritOasisRite.isRiteArmed(h.getLevel(), caster), "setup: armed");
        h.assertTrue(cast(caster, state, "phase_change_counter", 0f), "the counter is accepted");
        h.startSequence().thenExecuteAfter(strike("phase_change_counter"), () -> {
            h.assertFalse(SpiritOasisRite.isRiteArmed(h.getLevel(), caster), "the counter spends the rite");
            h.assertTrue(state.hasLearned(WaterAbilityIds.id("phase_change")), "and Phase Change is learned");
        }).thenSucceed();
    }
}
