package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.sound.FireCueTable;
import com.avatarbending.core.sound.SoundCue;
import com.avatarbending.core.sound.SoundLayer;
import com.avatarbending.entity.fire.FireBladeDiscConstruct;
import com.avatarbending.entity.fire.FlameShieldConstruct;
import com.avatarbending.network.CBeginChargePacket;
import com.avatarbending.network.CCancelChargePacket;
import com.avatarbending.network.CUseAbilityPacket;
import com.avatarbending.sound.FireCues;
import com.avatarbending.sound.LoopingSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.PlayLevelSoundEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import static com.avatarbending.gametest.AbilityGameTestSupport.FIRE_FISTS_ID;
import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.AbilityGameTestSupport.cast;
import static com.avatarbending.gametest.AbilityGameTestSupport.freshFireState;
import static com.avatarbending.gametest.AbilityGameTestSupport.newNetworkedServerPlayer;
import static com.avatarbending.gametest.AbilityGameTestSupport.spawnCaster;

/**
 * Plan 1E Task 12 in-game checks of the sustained sound loops ({@code sound/LoopingSounds}): a server-sent
 * sound cannot loop, so the manager re-sends the clip just before it ends and must stop it, with a stop
 * packet, when the move ends. These drive the REAL manager on the REAL server tick: the re-emit count over
 * time, the stop on release / cancel / owner removal / hard cap, the bound on live loops, and the two real
 * constructs (flame shield, fire blade disc) that own a loop. Each test's comment says what turns it red.
 * Most tests share one batch ({@code fireloops}); the tests of a batch run side by side, so every test uses
 * its own owner and keys and asserts only about those (never about global counters it did not cause). A test
 * that must reason about a global counter, an exact replay count of a cue other tests also stop, or a full
 * table has a batch of its own ({@code fireloopsperiod}, {@code fireloopsstop}, {@code fireloopsbound}, ...).
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class FireLoopGameTests {

    private static final String BATCH = "fireloops";
    private static final String CHARGE_LOOP = "fire_fists.charge"; // a 60-tick clip: re-emits every 57 ticks

    // ------------------------------------------------------------------ the manager on the server tick

    // A loop plays at once, re-emits once per period (57 ticks for a 60-tick clip) and not before, and
    // stop() ends it and removes it (so nothing leaks). Red if the tick driver stops running (count stays 1),
    // re-emits every tick (count races ahead), or stop() leaves the entry behind.
    // Its own batch: it asserts EXACT replay counts of fire_fists.charge, and any other test that ends a loop of
    // the same cue (the charge-hold tests below) restarts every nearby loop of that cue, which would add a
    // replay to this one (review MINOR-D).
    @GameTest(template = "empty", batch = "fireloopsperiod", timeoutTicks = 260)
    public static void aLoopReEmitsOncePerPeriodAndStopEndsItWithoutALeak(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer owner = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        String key = LoopingSounds.key(owner, "test_period");
        int failuresBefore = FireCues.failureCount();
        helper.assertTrue(LoopingSounds.start(key, level, owner, owner.position(), CHARGE_LOOP, 400), "the loop must start");
        helper.assertTrue(LoopingSounds.isActive(key), "a started loop is active");
        helper.assertTrue(LoopingSounds.emitCount(key) == 1, "a loop plays once at the start, got " + LoopingSounds.emitCount(key));
        helper.runAfterDelay(40, () -> helper.assertTrue(LoopingSounds.emitCount(key) == 1,
                "no re-emit before one period (57 ticks), got " + LoopingSounds.emitCount(key) + " at tick 40"));
        helper.runAfterDelay(62, () -> helper.assertTrue(LoopingSounds.emitCount(key) == 2,
                "exactly one re-emit by tick 62, got " + LoopingSounds.emitCount(key)));
        helper.runAfterDelay(118, () -> {
            helper.assertTrue(LoopingSounds.emitCount(key) == 3,
                    "exactly two re-emits by tick 118, got " + LoopingSounds.emitCount(key));
            helper.assertTrue(LoopingSounds.isActive(key), "still active before the cap");
            int stoppedBefore = LoopingSounds.stoppedCount();
            LoopingSounds.stop(key);
            helper.assertFalse(LoopingSounds.isActive(key), "stop() must end the loop");
            helper.assertTrue(LoopingSounds.emitCount(key) == -1, "a stopped loop has no entry left (leak)");
            helper.assertTrue(LoopingSounds.stoppedCount() > stoppedBefore, "stop() must count the stop it sent");
            LoopingSounds.stop(key); // idempotent: stopping what is not running is a no-op
            helper.assertTrue(FireCues.failureCount() == failuresBefore, "the loop's cue failed to resolve or play");
            helper.succeed();
        });
    }

    // A loop that follows an entity ends within a tick of the entity being removed. Red if the owner check is
    // dropped (the loop would run to its cap, 20 s, after its move had ended).
    @GameTest(template = "empty", batch = BATCH)
    public static void aLoopEndsWhenItsOwnerEntityIsRemoved(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Entity owner = helper.spawn(EntityType.MARKER, new BlockPos(2, 1, 2));
        String key = LoopingSounds.key(owner, "test_owner");
        helper.assertTrue(LoopingSounds.start(key, level, owner, owner.position(), CHARGE_LOOP, 400), "the loop must start");
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(LoopingSounds.isActive(key), "a loop follows a live owner");
            owner.discard();
        });
        helper.runAfterDelay(8, () -> {
            helper.assertFalse(LoopingSounds.isActive(key), "a loop must end when its owner is removed");
            helper.succeed();
        });
    }

    // The hard cap ends a loop whose owner never does, and a stop is sent for it. Red if the cap is ignored.
    @GameTest(template = "empty", batch = BATCH)
    public static void aLoopEndsAtItsHardCap(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        String key = "test_cap/" + helper.getTick();
        Vec3 at = helper.absoluteVec(new Vec3(2, 1, 2));
        helper.assertTrue(LoopingSounds.start(key, level, null, at, CHARGE_LOOP, 8), "a position loop must start");
        int stoppedBefore = LoopingSounds.stoppedCount();
        helper.runAfterDelay(4, () -> helper.assertTrue(LoopingSounds.isActive(key), "alive before its cap"));
        helper.runAfterDelay(14, () -> {
            helper.assertFalse(LoopingSounds.isActive(key), "a loop must end at its hard cap");
            helper.assertTrue(LoopingSounds.stoppedCount() > stoppedBefore, "the cap's end must be a real stop");
            helper.succeed();
        });
    }

    // The number of live loops is bounded; the overflow is refused (and logged), never queued without limit.
    // Red if the bound is dropped. Its own batch: it fills the table for a few ticks, which would starve the
    // loops the other tests start at the same moment (tests of one batch run side by side).
    @GameTest(template = "empty", batch = "fireloopsbound")
    public static void theNumberOfLiveLoopsIsBounded(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 at = helper.absoluteVec(new Vec3(2, 1, 2));
        int refused = 0;
        for (int i = 0; i < LoopingSounds.MAX_ACTIVE + 6; i++) {
            if (!LoopingSounds.start("test_bound/" + helper.getTick() + "/" + i, level, null, at, CHARGE_LOOP, 4)) refused++;
        }
        helper.assertTrue(refused >= 6, "at least the 6 loops past the bound must be refused, refused " + refused);
        // Review MINOR-C: a caller that retries the SAME start (a flame shield) every tick must not log every time.
        int refusedBefore = LoopingSounds.refusedCount();
        int logsBefore = LoopingSounds.refusalLogCount();
        String retried = "test_bound_retry/" + helper.getTick();
        for (int i = 0; i < 30; i++) LoopingSounds.start(retried, level, null, at, CHARGE_LOOP, 4);
        helper.assertTrue(LoopingSounds.refusedCount() - refusedBefore == 30, "every refusal is counted");
        helper.assertTrue(LoopingSounds.refusalLogCount() - logsBefore == 1,
                "30 refusals of one (cue, owner) must be logged once, logged " + (LoopingSounds.refusalLogCount() - logsBefore));
        helper.assertTrue(LoopingSounds.activeCount() <= LoopingSounds.MAX_ACTIVE, "live loops exceed the bound");
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(LoopingSounds.activeCount() <= LoopingSounds.MAX_ACTIVE, "live loops exceed the bound");
            helper.succeed();
        });
    }

    // A cue that is not a loop cue, an unknown cue, and a restart of the same key all behave: no entry for a
    // one-shot, an error (counted) for an unknown name, and one entry (the old one stopped) for a re-start.
    @GameTest(template = "empty", batch = BATCH)
    public static void onlyLoopCuesLoopAndARestartReplacesTheOldLoop(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 at = helper.absoluteVec(new Vec3(2, 1, 2));
        String oneShot = "test_oneshot/" + helper.getTick();
        helper.assertFalse(LoopingSounds.start(oneShot, level, null, at, "fire_fists.cast", 40),
                "a one-shot cue is not a loop and must not register one");
        helper.assertFalse(LoopingSounds.isActive(oneShot), "a refused start leaves nothing behind");
        int before = FireCues.failureCount();
        helper.assertFalse(LoopingSounds.start("test_unknown/" + helper.getTick(), level, null, at, "no_such.cue", 40),
                "an unknown cue must be refused");
        helper.assertTrue(FireCues.failureCount() > before, "an unknown loop cue must be counted as a failure");
        String key = "test_restart/" + helper.getTick();
        helper.assertTrue(LoopingSounds.start(key, level, null, at, CHARGE_LOOP, 40), "first start");
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(LoopingSounds.start(key, level, null, at, CHARGE_LOOP, 40), "second start of the same key");
            helper.assertTrue(LoopingSounds.emitCount(key) == 1, "the restart is a fresh loop (count 1), got " + LoopingSounds.emitCount(key));
            LoopingSounds.stop(key);
            helper.assertFalse(LoopingSounds.isActive(key), "stop ends the replaced loop");
            helper.succeed();
        });
    }

    // Every loop cue in the table resolves to a registered, loopable event and its clip length gives a sane period.
    @GameTest(template = "empty", batch = BATCH)
    public static void everyLoopCueResolvesAndHasASanePeriod(GameTestHelper helper) {
        helper.assertTrue(FireCueTable.LOOP_CLIP_TICKS.size() == 7, "seven loop cues, got " + FireCueTable.LOOP_CLIP_TICKS.size());
        FireCueTable.LOOP_CLIP_TICKS.forEach((cue, ticks) -> {
            helper.assertTrue(ticks >= 20 && ticks <= 100, cue + ": clip length " + ticks + " ticks");
            SoundCue c = FireCueTable.CUES.get(cue);
            for (SoundLayer layer : c.layers()) {
                helper.assertTrue(FireCues.resolve(layer.soundId()).isPresent(), cue + ": layer " + layer.soundId() + " is not registered");
            }
        });
        helper.succeed();
    }

    // ------------------------------------------------------------------ entity-attached emission (review MAJOR-1)

    private static final String DISC_LOOP = "fire_blade_disc.loop"; // a 60-tick clip nothing else here uses
    private static final Map<Integer, AtomicInteger> ATTACHED_PLAYS = new ConcurrentHashMap<>();
    private static boolean recorderInstalled;

    /**
     * Counts every sound the server plays AT {@code entity} (Forge fires PlayLevelSoundEvent.AtEntity from
     * ServerLevel#playSeededSound(Player, Entity, ...), the call that sends ClientboundSoundEntityPacket, so the
     * client moves the sound with the entity). One permanent listener; it records only watched entity ids.
     */
    private static synchronized AtomicInteger watchEntitySounds(Entity entity) {
        if (!recorderInstalled) {
            recorderInstalled = true;
            MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, PlayLevelSoundEvent.AtEntity.class, event -> {
                AtomicInteger count = ATTACHED_PLAYS.get(event.getEntity().getId());
                if (count != null) count.incrementAndGet();
            });
        }
        AtomicInteger count = new AtomicInteger();
        ATTACHED_PLAYS.put(entity.getId(), count);
        return count;
    }

    // A loop whose owner is an entity is played AT that entity (so the client moves it as the owner moves), on
    // the start and on every replay; the owner is moved away between plays to show the sound is not tied to
    // the launch point. Red if the emission goes back to a fixed point (no entity plays are recorded: this is
    // the review's MAJOR-1: jet / disc / track / walking-charge loops stayed where they started).
    @GameTest(template = "empty", batch = "fireloopsattached", timeoutTicks = 200)
    public static void aLoopOnAnEntityOwnerIsPlayedAttachedToItOnTheStartAndEveryReplay(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Entity owner = helper.spawn(EntityType.MARKER, new BlockPos(2, 1, 2));
        AtomicInteger attached = watchEntitySounds(owner);
        int layers = FireCueTable.CUES.get(DISC_LOOP).layers().size();
        String key = LoopingSounds.key(owner, "test_attached");
        helper.assertTrue(LoopingSounds.start(key, level, owner, owner.position(), DISC_LOOP, 400), "the loop must start");
        helper.assertTrue(attached.get() == layers, "the start must play every layer at the owner entity: expected "
                + layers + " entity-attached plays, got " + attached.get());
        helper.assertTrue(LoopingSounds.attachedEmitCount(key) == 1,
                "the manager must count the start as an attached emit, got " + LoopingSounds.attachedEmitCount(key));
        helper.runAfterDelay(20, () -> owner.setPos(owner.getX() + 30, owner.getY(), owner.getZ()));
        helper.runAfterDelay(62, () -> {
            helper.assertTrue(LoopingSounds.emitCount(key) == 2, "setup: one replay by tick 62, got " + LoopingSounds.emitCount(key));
            helper.assertTrue(attached.get() == 2 * layers, "the replay must also be entity-attached: expected "
                    + 2 * layers + " plays, got " + attached.get());
            helper.assertTrue(LoopingSounds.attachedEmitCount(key) == 2,
                    "every emit of an entity-owned loop is attached, got " + LoopingSounds.attachedEmitCount(key));
            LoopingSounds.stop(key);
            ATTACHED_PLAYS.remove(owner.getId());
            helper.succeed();
        });
    }

    // A loop with no owner entity (a position loop) stays positional: nothing is attached, and the cue is
    // still played (the emit count moves). Red if every loop were forced entity-attached (or none played).
    @GameTest(template = "empty", batch = "fireloopsattached")
    public static void aLoopWithNoOwnerEntityStaysPositional(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        String key = "test_positional/" + helper.getTick();
        Vec3 at = helper.absoluteVec(new Vec3(2, 1, 2));
        helper.assertTrue(LoopingSounds.start(key, level, null, at, "jet_propulsion.loop", 40), "a position loop must start");
        helper.assertTrue(LoopingSounds.emitCount(key) == 1, "the cue is played once at the start");
        helper.assertTrue(LoopingSounds.attachedEmitCount(key) == 0, "a loop with no owner entity must not be attached");
        LoopingSounds.stop(key);
        helper.succeed();
    }

    // FireCues.playAttached plays the undelayed layers at once and the delayed ones later, all attached, and skips
    // a delayed layer whose entity has been removed meanwhile. "eternal_flame.feed" has two layers now and one at
    // +3 ("awakening", the old fixture, became a single generated cue in lane-fire).
    // Red if delayed layers are dropped or played positionally (attached count short), or played at a dead entity.
    @GameTest(template = "empty", batch = "fireloopsattached", timeoutTicks = 60)
    public static void aDelayedLayerIsAttachedTooUnlessItsEntityIsGoneByThen(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Entity alive = helper.spawn(EntityType.MARKER, new BlockPos(2, 1, 2));
        Entity doomed = helper.spawn(EntityType.MARKER, new BlockPos(4, 1, 2));
        AtomicInteger aliveCount = watchEntitySounds(alive);
        AtomicInteger doomedCount = watchEntitySounds(doomed);
        FireCues.playAttached(level, alive, "eternal_flame.feed");
        FireCues.playAttached(level, doomed, "eternal_flame.feed");
        helper.assertTrue(aliveCount.get() == 2 && doomedCount.get() == 2,
                "only the undelayed layer sounds at once, got " + aliveCount.get() + " / " + doomedCount.get());
        doomed.discard();
        helper.runAfterDelay(14, () -> {
            helper.assertTrue(aliveCount.get() == 3, "the delayed layer must reach the live entity: expected 3, got " + aliveCount.get());
            helper.assertTrue(doomedCount.get() == 2,
                    "a delayed layer must not be played at an entity that is gone: expected 2, got " + doomedCount.get());
            ATTACHED_PLAYS.remove(alive.getId());
            ATTACHED_PLAYS.remove(doomed.getId());
            helper.succeed();
        });
    }

    // Stop semantics (review MAJOR-1): a loop that ends while its owner entity lives still goes the stop-packet
    // route (release / cancel / cap), and one that ends because its entity was removed sends nothing (the client
    // ends the attached sound itself, and a stop packet would silence other nearby loops of the cue). Its own
    // batch: it reasons about the global stop counter.
    @GameTest(template = "empty", batch = "fireloopsstop")
    public static void aLoopEndsByStopPacketWhileItsOwnerLivesAndByRemovalWithoutOne(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Entity living = helper.spawn(EntityType.MARKER, new BlockPos(2, 1, 2));
        Entity doomed = helper.spawn(EntityType.MARKER, new BlockPos(4, 1, 2));
        String liveKey = LoopingSounds.key(living, "test_stop");
        String doomedKey = LoopingSounds.key(doomed, "test_stop");
        helper.assertTrue(LoopingSounds.start(liveKey, level, living, living.position(), DISC_LOOP, 400), "setup: live loop");
        helper.assertTrue(LoopingSounds.start(doomedKey, level, doomed, doomed.position(), "jet_propulsion.loop", 400), "setup: doomed loop");
        int broadcasts = LoopingSounds.stopBroadcastCount();
        LoopingSounds.stop(liveKey);
        helper.assertFalse(LoopingSounds.isActive(liveKey), "stop() ends the loop");
        helper.assertTrue(LoopingSounds.stopBroadcastCount() == broadcasts + 1,
                "a loop ended while its owner lives must send the stop packet");
        doomed.discard();
        helper.runAfterDelay(4, () -> {
            helper.assertFalse(LoopingSounds.isActive(doomedKey), "a loop whose owner entity is removed ends");
            helper.assertTrue(LoopingSounds.stopBroadcastCount() == broadcasts + 1,
                    "an owner's removal must not send a stop packet (the client ends the attached sound)");
            helper.succeed();
        });
    }

    // One owner entity cannot fill the table: the loops past MAX_PER_OWNER are refused, the owner's others keep going.
    @GameTest(template = "empty", batch = "fireloopsowner")
    public static void oneOwnerCannotHoldMoreThanItsShareOfTheLoopTable(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Entity owner = helper.spawn(EntityType.MARKER, new BlockPos(2, 1, 2));
        int refusedBefore = LoopingSounds.refusedCount();
        int started = 0;
        for (int i = 0; i < LoopingSounds.MAX_PER_OWNER + 3; i++) {
            if (LoopingSounds.start(LoopingSounds.key(owner, "slot" + i), level, owner, owner.position(), "jet_propulsion.loop", 40)) started++;
        }
        helper.assertTrue(started == LoopingSounds.MAX_PER_OWNER, "one owner may hold " + LoopingSounds.MAX_PER_OWNER + " loops, started " + started);
        helper.assertTrue(LoopingSounds.refusedCount() - refusedBefore == 3, "the 3 loops past the share are refused and counted");
        for (int i = 0; i < LoopingSounds.MAX_PER_OWNER + 3; i++) LoopingSounds.stop(LoopingSounds.key(owner, "slot" + i));
        helper.succeed();
    }

    // Review MINOR-A: Forge fires LevelEvent.Unload for the CLIENT level on the client thread; the handler must
    // ignore it without touching the (server-thread) loop list, and still sweep a server level's loops.
    // Red if the ServerLevel check is dropped (the client event would be counted as a sweep).
    @GameTest(template = "empty", batch = "fireloopsunload")
    public static void aClientLevelUnloadIsIgnoredAndAServerLevelUnloadSweepsItsLoops(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        String key = "test_unload/" + helper.getTick();
        helper.assertTrue(LoopingSounds.start(key, level, null, helper.absoluteVec(new Vec3(2, 1, 2)), CHARGE_LOOP, 400), "setup");
        LevelAccessor notAServerLevel = (LevelAccessor) Proxy.newProxyInstance(LevelAccessor.class.getClassLoader(),
                new Class<?>[] {LevelAccessor.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "hashCode" -> 0;
                    case "equals" -> proxy == args[0];
                    case "toString" -> "not-a-server-level";
                    default -> null;
                });
        int sweeps = LoopingSounds.unloadSweepCount();
        LoopingSounds.onLevelUnload(new LevelEvent.Unload(notAServerLevel));
        helper.assertTrue(LoopingSounds.unloadSweepCount() == sweeps, "a non-server level's unload must be ignored");
        helper.assertTrue(LoopingSounds.isActive(key), "and must leave the loops alone");
        LoopingSounds.onLevelUnload(new LevelEvent.Unload(level));
        helper.assertTrue(LoopingSounds.unloadSweepCount() == sweeps + 1, "a server level's unload is handled");
        helper.assertFalse(LoopingSounds.isActive(key), "and drops that level's loops");
        helper.succeed();
    }

    // ------------------------------------------------------------------ the key-down charge loops

    private static ServerPlayer chargerWith(GameTestHelper helper, String abilityId) {
        ServerPlayer charger = newNetworkedServerPlayer(helper);
        BenderData data = BenderData.of(charger).orElseThrow(IllegalStateException::new);
        data.state().forceElement(Element.FIRE);
        data.state().setTier(MasteryTier.MASTER);
        data.state().learn(abilityId, Element.FIRE, MasteryTier.NOVICE);
        data.state().equip(abilityId);
        return charger;
    }

    // Holding Fire Fists loops the charge hum from key-down; the release ends it. Red if CBeginChargePacket stops
    // starting the loop (not active) or CUseAbilityPacket.release stops stopping it (a leak: still active).
    @GameTest(template = "empty", batch = BATCH)
    public static void holdingFireFistsLoopsTheChargeHumAndReleaseStopsIt(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer charger = chargerWith(helper, FIRE_FISTS_ID);
        helper.assertTrue(CBeginChargePacket.begin(charger, FIRE_FISTS_ID), "setup: the charge begin must be accepted");
        helper.assertTrue(LoopingSounds.isActive(charger, "charge"), "key-down must start the charge loop");
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(LoopingSounds.isActive(charger, "charge"), "the loop keeps running while the key is held");
            CUseAbilityPacket.release(charger, FIRE_FISTS_ID, 0f);
            helper.assertFalse(LoopingSounds.isActive(charger, "charge"), "the release must stop the charge loop");
            helper.succeed();
        });
    }

    // The cancel path (a screen opened mid-hold) stops it too, and a replacing begin does not stack a second loop.
    // Red if CCancelChargePacket stops calling LoopingSounds.stop, or begin forgets to clear the previous loop.
    @GameTest(template = "empty", batch = BATCH)
    public static void cancelStopsTheChargeLoopAndABeginForSomethingInvalidClearsIt(GameTestHelper helper) {
        ServerPlayer charger = chargerWith(helper, FIRE_FISTS_ID);
        helper.assertTrue(CBeginChargePacket.begin(charger, FIRE_FISTS_ID), "setup: begin");
        helper.assertTrue(LoopingSounds.isActive(charger, "charge"), "loop active after begin");
        helper.assertTrue(CCancelChargePacket.cancel(charger, FIRE_FISTS_ID), "setup: the cancel must be accepted");
        helper.assertFalse(LoopingSounds.isActive(charger, "charge"), "cancel must stop the charge loop");

        helper.assertTrue(CBeginChargePacket.begin(charger, FIRE_FISTS_ID), "setup: begin again");
        helper.assertTrue(LoopingSounds.isActive(charger, "charge"), "loop active after the second begin");
        helper.assertFalse(CBeginChargePacket.begin(charger, "avatarbending:not_an_ability"), "an invalid begin is refused");
        helper.assertFalse(LoopingSounds.isActive(charger, "charge"),
                "an invalid begin clears the charge start, so it must clear the loop too");
        helper.succeed();
    }

    // Lightning's charge is the second key-down loop (lightning_charge).
    @GameTest(template = "empty", batch = BATCH)
    public static void holdingLightningLoopsItsChargeCrackleToo(GameTestHelper helper) {
        String lightning = "avatarbending:lightning";
        ServerPlayer charger = chargerWith(helper, lightning);
        helper.assertTrue(CBeginChargePacket.begin(charger, lightning), "setup: the charge begin must be accepted");
        helper.assertTrue(LoopingSounds.isActive(charger, "charge"), "lightning's key-down must start its charge loop");
        helper.assertTrue(CCancelChargePacket.cancel(charger, lightning), "setup: the cancel must be accepted");
        helper.assertFalse(LoopingSounds.isActive(charger, "charge"), "cancel must stop it");
        helper.succeed();
    }

    // ------------------------------------------------------------------ constructs that own a loop

    private static <T extends Entity> List<T> near(GameTestHelper helper, Class<T> type, ServerPlayer around) {
        return helper.getLevel().getEntitiesOfClass(type, new AABB(around.blockPosition()).inflate(16));
    }

    // A held Flame Shield hums with its crackle loop for as long as the shield stands and stops with it.
    // Red if FlameShieldConstruct stops starting the loop, or the loop outlives the construct.
    @GameTest(template = "empty", batch = BATCH)
    public static void aFlameShieldLoopsItsCrackleUntilTheShieldIsGone(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 4, 1, 2, 0f, 0f);
        String shieldId = "avatarbending:flame_shield";
        helper.assertTrue(cast(caster, freshFireState(MasteryTier.ADEPT, shieldId), shieldId, 0f), "setup: the shield must be accepted");
        helper.runAfterDelay(3, () -> {
            List<FlameShieldConstruct> shields = near(helper, FlameShieldConstruct.class, caster);
            helper.assertTrue(shields.size() == 1, "setup: exactly one shield, got " + shields.size());
            FlameShieldConstruct shield = shields.get(0);
            helper.assertTrue(LoopingSounds.isActive(shield, "loop"), "a standing shield must be looping its crackle");
            shield.discard();
            helper.runAfterDelay(6, () -> {
                helper.assertTrue(near(helper, FlameShieldConstruct.class, caster).isEmpty(), "setup: the shield is gone");
                helper.assertFalse(LoopingSounds.isActive(shield, "loop"), "the crackle loop must end with the shield (leak)");
                helper.succeed();
            });
        });
    }

    // A thrown Fire Blade disc hums in flight and stops when the disc is gone.
    @GameTest(template = "empty", batch = BATCH)
    public static void aThrownDiscHumsInFlightAndStopsWhenItIsGone(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 4, 1, 2, 0f, 0f);
        String blade = "avatarbending:fire_blade";
        String disc = "avatarbending:fire_blade_disc";
        helper.assertTrue(cast(caster, freshFireState(MasteryTier.ADEPT, blade), disc, 0f), "setup: the disc throw must be accepted");
        List<FireBladeDiscConstruct> discs = near(helper, FireBladeDiscConstruct.class, caster);
        helper.assertTrue(discs.size() == 1, "setup: exactly one disc, got " + discs.size());
        FireBladeDiscConstruct thrown = discs.get(0);
        helper.assertTrue(LoopingSounds.isActive(thrown, "loop"), "a disc in flight must be humming from the throw");
        helper.runAfterDelay(2, () -> thrown.discard());
        helper.runAfterDelay(8, () -> {
            helper.assertFalse(LoopingSounds.isActive(thrown, "loop"), "the hum must stop when the disc is gone");
            helper.succeed();
        });
    }
}
