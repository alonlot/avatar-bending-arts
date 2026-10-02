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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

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
 * One batch ({@code fireloops}); the tests run side by side, so every test uses its own owner and keys and
 * asserts only about those (never about global counters it did not cause).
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
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 260)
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
