package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.earth.BadgermoleTrialControllerBlockEntity;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.BadgermoleCavernGeometry;
import com.avatarbending.core.earth.JingMeter;
import com.avatarbending.core.earth.NeutralJingTrial;
import com.avatarbending.entity.creatures.BadgermoleLessonEvent;
import com.avatarbending.registry.EarthBlocks;
import com.avatarbending.world.earth.BadgermoleCavern;
import com.avatarbending.world.earth.EarthCastBus;
import com.avatarbending.world.earth.EarthPersistentFlags;
import com.avatarbending.world.earth.EarthPlayerTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * The badgermole trial against the REAL cavern: the test structure is the worldgen template
 * {@code earth/badgermole_cavern} itself, so the controller block entity, the den, the pads and maze
 * layout A are exactly what generates in the world. The controller is at structure-local (17, 1, 17);
 * a GameTest structure sits one block above its structure block, so helper-relative y is local y + 1.
 *
 * <p>Detached players (not in the level's player list, so nothing ticks them): each loop step
 * below is one server tick, calling the production entry points in the order the server does --
 * {@link EarthPlayerTracker#tickPlayer} (the Jing meter) and the controller's
 * {@link BadgermoleTrialControllerBlockEntity#tickWith} (what its ticker runs with the level's
 * players). Every test is synchronous, so the controller's own ticker never runs in between.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class BadgermoleTrialGameTests {
    private static final String CAVERN = "earth/badgermole_cavern";
    private static final String BATCH = "earth_world_trial";
    private static final BlockPos CTRL = new BlockPos(17, 2, 17);
    /** A den floor spot, off the pads and the controller: (dx 2, dz 1). */
    private static final Vec3 IN_DEN = new Vec3(19.5, 3, 18.5);
    /** The threshold line (dx 17): dark zone, outside the den and the maze. */
    private static final Vec3 THRESHOLD = new Vec3(34.5, 3, 15.5);
    /** The maze entry cell (dx 14, dz -2): in the corridors. */
    private static final Vec3 MAZE_ENTRY = new Vec3(31.5, 3, 15.5);
    /** The carved gallery, east of the threshold: outside the dark zone. */
    private static final Vec3 GALLERY = new Vec3(40.5, 3, 15.5);

    private BadgermoleTrialGameTests() {}

    // ---- support ---------------------------------------------------------------------------

    private static BadgermoleTrialControllerBlockEntity controller(GameTestHelper h) {
        helperAssertBlock(h);
        BlockEntity be = h.getBlockEntity(CTRL);
        if (!(be instanceof BadgermoleTrialControllerBlockEntity c)) {
            throw new GameTestAssertException("no trial controller block entity at " + CTRL + ": " + be);
        }
        return c;
    }

    private static void helperAssertBlock(GameTestHelper h) {
        h.assertBlockPresent(EarthBlocks.BADGERMOLE_TRIAL_CONTROLLER.get(), CTRL);
    }

    private static ServerPlayer player(GameTestHelper h, Element element, Vec3 rel) {
        ServerPlayer p = EarthWorldTestSupport.player(h, element);
        moveTo(h, p, rel);
        return p;
    }

    private static void moveTo(GameTestHelper h, ServerPlayer p, Vec3 rel) {
        Vec3 abs = h.absoluteVec(rel);
        p.moveTo(abs.x, abs.y, abs.z, 0.0F, 0.0F);
        p.setOnGround(true);
    }

    private static Vec3 padSpot(int pad) {
        int[] d = BadgermoleCavernGeometry.PADS[pad];
        return new Vec3(CTRL.getX() + d[0] + 0.5, CTRL.getY() + 1, CTRL.getZ() + d[1] + 0.5);
    }

    /** One server tick for {@code p} at time {@code t}. */
    private static void tick(GameTestHelper h, BadgermoleTrialControllerBlockEntity c, ServerPlayer p, long t) {
        EarthPlayerTracker.tickPlayer(p);
        c.tickWith(h.getLevel(), t, List.of(p));
    }

    /** Stands still in the den until beat 3 begins; returns the number of ticks it took. */
    private static int listen(GameTestHelper h, BadgermoleTrialControllerBlockEntity c, ServerPlayer p, long t0) {
        int limit = JingMeter.TICKS_TO_FULL + NeutralJingTrial.LISTEN_FULL_TICKS + 50;
        for (int i = 0; i < limit; i++) {
            tick(h, c, p, t0 + i);
            if (c.phaseOf(p) == NeutralJingTrial.Phase.COPY) return i;
            if (c.phaseOf(p) != NeutralJingTrial.Phase.LISTENING) {
                throw new GameTestAssertException("left LISTENING at tick " + i + ": " + c.phaseOf(p));
            }
        }
        throw new GameTestAssertException("still listening after " + limit + " ticks");
    }

    /** Ticks (standing still) until the whole beat-3 order has been shown; returns the next time. */
    private static long watchShow(GameTestHelper h, BadgermoleTrialControllerBlockEntity c, ServerPlayer p, long t) {
        NeutralJingTrial trial = c.trialOf(p);
        for (int i = 0; i < 400 && trial.pulsesShown() < NeutralJingTrial.SEQUENCE_LENGTH; i++) tick(h, c, p, t++);
        h.assertTrue(trial.pulsesShown() == NeutralJingTrial.SEQUENCE_LENGTH, "the show never finished");
        return t;
    }

    private static Map<BlockPos, BlockState> snapshot(GameTestHelper h, boolean maze) {
        Map<BlockPos, BlockState> out = new HashMap<>();
        for (int dx = -16; dx <= 17; dx++) {
            for (int dz = -16; dz <= 16; dz++) {
                for (int dy = 0; dy <= BadgermoleCavernGeometry.CHAMBER_TOP; dy++) {
                    boolean inMaze = BadgermoleCavernGeometry.inMaze(dx, dy, dz);
                    boolean den = BadgermoleCavernGeometry.inChamber(dx, dy, dz)
                            || (dy == 0 && Math.max(Math.abs(dx), Math.abs(dz)) <= BadgermoleCavernGeometry.CHAMBER_HALF);
                    if (maze ? inMaze : den) {
                        BlockPos rel = CTRL.offset(dx, dy, dz);
                        out.put(rel, h.getBlockState(rel));
                    }
                }
            }
        }
        return out;
    }

    private static int differences(GameTestHelper h, Map<BlockPos, BlockState> before) {
        int n = 0;
        for (Map.Entry<BlockPos, BlockState> e : before.entrySet()) {
            if (!h.getBlockState(e.getKey()).equals(e.getValue())) n++;
        }
        return n;
    }

    // ---- beat 2 ------------------------------------------------------------------------------

    @GameTest(template = CAVERN, batch = BATCH)
    public static void standingStillInTheDenPassesBeatTwoOnlyAfterTheHeldJing(GameTestHelper h) {
        BadgermoleTrialControllerBlockEntity c = controller(h);
        ServerPlayer p = player(h, Element.EARTH, IN_DEN);
        long t0 = h.getLevel().getGameTime();
        int took = listen(h, c, p, t0);
        // tick 0 records the position, ticks 1..100 fill the meter (full on tick 100), then the hold
        int expected = JingMeter.TICKS_TO_FULL + NeutralJingTrial.LISTEN_FULL_TICKS - 1;
        h.assertTrue(took == expected, "beat 2 must end exactly when the meter has been held full "
                + NeutralJingTrial.LISTEN_FULL_TICKS + " ticks (expected tick " + expected + ", got " + took + ")");
        h.assertTrue(c.trialOf(p).sequence().length == NeutralJingTrial.SEQUENCE_LENGTH, "beat 3 drew an order of four pads");
        h.succeed();
    }

    @GameTest(template = CAVERN, batch = BATCH)
    public static void anAttackFailsTheTrialAndRequestsANewLayout(GameTestHelper h) {
        BadgermoleTrialControllerBlockEntity c = controller(h);
        ServerPlayer p = player(h, Element.EARTH, IN_DEN);
        Pig pig = h.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(21, 3, 18));
        long t = h.getLevel().getGameTime();
        for (int i = 0; i < 300; i++) tick(h, c, p, t++);
        h.assertTrue(c.phaseOf(p) == NeutralJingTrial.Phase.LISTENING, "listening, got " + c.phaseOf(p));
        h.assertFalse(c.restampPending(), "no re-stamp before a failure");
        MinecraftForge.EVENT_BUS.post(new AttackEntityEvent(p, pig));      // the real bus -> BadgermoleTrials
        h.assertTrue(c.phaseOf(p) == NeutralJingTrial.Phase.IDLE, "an attack resets the trial, got " + c.phaseOf(p));
        h.assertTrue(c.restampPending(), "a failure requests a layout re-stamp");
        h.succeed();
    }

    @GameTest(template = CAVERN, batch = BATCH)
    public static void bendingFailsTheTrialEvenInBeatThree(GameTestHelper h) {
        BadgermoleTrialControllerBlockEntity c = controller(h);
        ServerPlayer p = player(h, Element.EARTH, IN_DEN);
        long t = h.getLevel().getGameTime();
        t += listen(h, c, p, t) + 1;
        h.assertTrue(c.phaseOf(p) == NeutralJingTrial.Phase.COPY, "in beat 3");
        EarthCastBus.fire(p, "avatarbending:earth_fists");                  // the real cast hook
        h.assertTrue(c.phaseOf(p) == NeutralJingTrial.Phase.IDLE, "a cast fails the whole trial, got " + c.phaseOf(p));
        h.assertTrue(c.restampPending(), "a failure requests a layout re-stamp");
        h.succeed();
    }

    @GameTest(template = CAVERN, batch = BATCH)
    public static void leavingTheDenFailsTheTrial(GameTestHelper h) {
        BadgermoleTrialControllerBlockEntity c = controller(h);
        ServerPlayer p = player(h, Element.EARTH, IN_DEN);
        long t = h.getLevel().getGameTime();
        for (int i = 0; i < 200; i++) tick(h, c, p, t++);
        h.assertTrue(c.phaseOf(p) == NeutralJingTrial.Phase.LISTENING, "listening");
        moveTo(h, p, THRESHOLD);
        tick(h, c, p, t++);
        h.assertTrue(c.phaseOf(p) == NeutralJingTrial.Phase.IDLE, "leaving the den resets, got " + c.phaseOf(p));
        h.assertTrue(c.layout() == 1, "the failure re-stamped the maze at once (the threshold is not the maze), layout "
                + c.layout());
        h.succeed();
    }

    // ---- beat 3 ------------------------------------------------------------------------------

    @GameTest(template = CAVERN, batch = BATCH)
    public static void aWrongPadRestartsBeatThreeOnly(GameTestHelper h) {
        BadgermoleTrialControllerBlockEntity c = controller(h);
        ServerPlayer p = player(h, Element.EARTH, IN_DEN);
        long t = h.getLevel().getGameTime();
        t += listen(h, c, p, t) + 1;
        t = watchShow(h, c, p, t);
        int[] order = c.trialOf(p).sequence();
        moveTo(h, p, padSpot(order[0]));
        tick(h, c, p, t++);
        h.assertTrue(c.trialOf(p).matched() == 1, "the first pad matched");
        int wrong = -1;
        for (int i = 0; i < BadgermoleCavernGeometry.PADS.length; i++) {
            if (i != order[0] && i != order[1]) {
                wrong = i;
                break;
            }
        }
        moveTo(h, p, padSpot(wrong));
        tick(h, c, p, t++);
        NeutralJingTrial trial = c.trialOf(p);
        h.assertTrue(trial != null && trial.phase() == NeutralJingTrial.Phase.COPY,
                "a wrong pad keeps the student in beat 3, got " + (trial == null ? "no trial" : trial.phase()));
        h.assertTrue(trial.matched() == 0 && trial.pulsesShown() == 0, "beat 3 starts over and is shown again");
        h.assertFalse(c.restampPending(), "a wrong pad is not a failure of the trial");
        h.succeed();
    }

    @GameTest(template = CAVERN, batch = BATCH)
    public static void theRightOrderPassesPostsTheLessonOnceAndMakesAMaster(GameTestHelper h) {
        BadgermoleTrialControllerBlockEntity c = controller(h);
        ServerPlayer p = player(h, Element.EARTH, IN_DEN);
        EarthWorldTestSupport.data(p).state().setTier(MasteryTier.ADEPT);
        AtomicInteger lessons = new AtomicInteger();
        List<BlockPos> where = new ArrayList<>();
        Consumer<BadgermoleLessonEvent> listener = e -> {
            if (e.getPlayer() == p) {
                lessons.incrementAndGet();
                where.add(e.getController());
            }
        };
        EarthTestSupport.withListener(BadgermoleLessonEvent.class, listener, () -> {
            long t = h.getLevel().getGameTime();
            t += listen(h, c, p, t) + 1;
            t = watchShow(h, c, p, t);
            int[] order = c.trialOf(p).sequence();
            for (int pad : order) {
                moveTo(h, p, padSpot(pad));
                tick(h, c, p, t++);
            }
            // keep standing, walking the pads again and re-entering the den: no second lesson
            for (int pad : order) {
                moveTo(h, p, padSpot(pad));
                tick(h, c, p, t++);
            }
            moveTo(h, p, THRESHOLD);
            tick(h, c, p, t++);
            moveTo(h, p, IN_DEN);
            for (int i = 0; i < 200; i++) tick(h, c, p, t++);
        });
        h.assertTrue(lessons.get() == 1, "BadgermoleLessonEvent must be posted exactly once, got " + lessons.get());
        h.assertTrue(h.absolutePos(CTRL).equals(where.get(0)), "the event names this controller");
        h.assertTrue(EarthWorldTestSupport.data(p).state().getTier() == MasteryTier.MASTER, "passing makes a Master");
        h.assertTrue(EarthPersistentFlags.blindBandit(p), "the Blind Bandit flag is set");
        h.assertTrue(c.phaseOf(p) == NeutralJingTrial.Phase.IDLE, "a graduate is never a student again");
        h.succeed();
    }

    // ---- beat 1 ------------------------------------------------------------------------------

    @GameTest(template = CAVERN, batch = BATCH)
    public static void theDarkStripsNightVisionAndPutsOutPlacedLight(GameTestHelper h) {
        BadgermoleTrialControllerBlockEntity c = controller(h);
        ServerPlayer inside = player(h, Element.NONE, MAZE_ENTRY);
        ServerPlayer outside = player(h, Element.NONE, GALLERY);
        inside.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 1200));
        outside.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 1200));
        BlockPos torch = new BlockPos(19, 3, 19);
        h.setBlock(torch, Blocks.TORCH);
        long t = h.getLevel().getGameTime();
        t += 20 - Math.floorMod(t, 20L);                                     // a sweep tick
        c.tickWith(h.getLevel(), t, List.of(inside, outside));
        h.assertFalse(inside.hasEffect(MobEffects.NIGHT_VISION), "no night vision in the badgermoles' dark");
        h.assertTrue(outside.hasEffect(MobEffects.NIGHT_VISION), "the gallery is outside the dark zone");
        h.assertBlockNotPresent(Blocks.TORCH, torch);
        h.assertItemEntityPresent(Items.TORCH, torch, 2.0D);
        // The snuffed torch is a real drop: it would sit in the shared world for minutes and trip other
        // suites' "no drops" checks near this plot (an air test failed once on it), so take it away.
        h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                new net.minecraft.world.phys.AABB(h.absolutePos(torch)).inflate(3.0D)).forEach(net.minecraft.world.entity.Entity::discard);
        h.succeed();
    }

    // ---- layout re-stamp (P-8) ---------------------------------------------------------------

    @GameTest(template = CAVERN, batch = BATCH)
    public static void aRestampSwapsTheMazeAndNeverTouchesTheDen(GameTestHelper h) {
        BadgermoleTrialControllerBlockEntity c = controller(h);
        ServerLevel level = h.getLevel();
        Map<BlockPos, BlockState> maze = snapshot(h, true);
        Map<BlockPos, BlockState> den = snapshot(h, false);
        long t = level.getGameTime();
        c.tickWith(level, t, List.of());
        h.assertTrue(c.layout() == 0 && differences(h, maze) == 0, "nothing due: no re-stamp");
        c.requestRestamp();
        c.tickWith(level, t + 1, List.of());
        h.assertTrue(c.layout() == 1 && !c.restampPending(), "the requested re-stamp ran: layout " + c.layout());
        int changed = differences(h, maze);
        h.assertTrue(changed >= 100, "layout B differs from A in the maze, only " + changed + " blocks changed");
        h.assertTrue(differences(h, den) == 0, "a re-stamp never touches the den, its floor or the controller");
        helperAssertBlock(h);
        // and on the three-day clock, with nothing requested
        c.tickWith(level, c.lastStamp() + BadgermoleCavernGeometry.RESTAMP_INTERVAL_TICKS - 1, List.of());
        h.assertTrue(c.layout() == 1, "not before three days");
        c.tickWith(level, c.lastStamp() + BadgermoleCavernGeometry.RESTAMP_INTERVAL_TICKS, List.of());
        h.assertTrue(c.layout() == 2, "every three in-game days, layout " + c.layout());
        h.assertTrue(differences(h, den) == 0, "the den is still untouched");
        h.succeed();
    }

    @GameTest(template = CAVERN, batch = BATCH)
    public static void aRestampWaitsWhileAnyoneIsInTheMaze(GameTestHelper h) {
        BadgermoleTrialControllerBlockEntity c = controller(h);
        ServerLevel level = h.getLevel();
        Map<BlockPos, BlockState> maze = snapshot(h, true);
        ServerPlayer walker = player(h, Element.NONE, MAZE_ENTRY);
        h.assertTrue(BadgermoleCavern.inMaze(h.absolutePos(CTRL), walker), "the walker is in the corridors");
        long t = level.getGameTime();
        c.requestRestamp();
        for (int i = 0; i < 40; i++) c.tickWith(level, t++, List.of(walker));
        h.assertTrue(c.restampPending() && c.layout() == 0, "deferred while someone is in the maze");
        h.assertTrue(differences(h, maze) == 0, "not one maze block moved under the walker");
        moveTo(h, walker, IN_DEN);
        c.tickWith(level, t++, List.of(walker));
        h.assertTrue(!c.restampPending() && c.layout() == 1, "a player in the den does not hold it back");
        h.succeed();
    }
}
