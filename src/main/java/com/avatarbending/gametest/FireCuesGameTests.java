package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.sound.Beat;
import com.avatarbending.core.sound.FireCueTable;
import com.avatarbending.core.sound.SoundCue;
import com.avatarbending.core.sound.SoundLayer;
import com.avatarbending.network.CBeginChargePacket;
import com.avatarbending.registry.FireBlocks;
import com.avatarbending.registry.FireItems;
import com.avatarbending.sound.DelayedSounds;
import com.avatarbending.sound.FireCues;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static com.avatarbending.gametest.AbilityGameTestSupport.FIRE_FISTS_ID;
import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.AbilityGameTestSupport.cast;
import static com.avatarbending.gametest.AbilityGameTestSupport.freshFireState;
import static com.avatarbending.gametest.AbilityGameTestSupport.newNetworkedServerPlayer;
import static com.avatarbending.gametest.AbilityGameTestSupport.spawnCaster;

/**
 * Plan 1E Task 11 in-game checks of the fire cue table ({@code FireCueTable} / {@code FireCues}).
 * The unit tests prove the table is well-formed; only a running game has the REAL sound-event registry,
 * so this batch resolves every layer of every cue against it (a failure names the cue and the layer),
 * plays cues through a real {@code ServerLevel}, exercises the delayed-layer queue, and drives the
 * migrated production paths (awakening brazier, Eternal Flame, the charge hook, a Fire Fists cast) to prove
 * none of them hits an unknown cue or an unresolvable layer ({@code FireCues.failureCount()} stays put).
 *
 * <p>WRITTEN against the same harness as the other Fire GameTests; one batch ({@code firecues}) for the class.
 * Each test's comment says what turns it red.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class FireCuesGameTests {

    private static final String BATCH = "firecues";

    // Every layer of every cue names a sound event the real registry holds. Red when a layer id is
    // misspelled or names a custom avatarbending:fire.<name> event that was never registered.
    @GameTest(template = "empty", batch = BATCH)
    public static void everyLayerOfEveryCueResolvesInTheRealSoundRegistry(GameTestHelper helper) {
        helper.assertTrue(!FireCueTable.CUES.isEmpty(), "the cue table is empty");
        List<String> unresolved = new ArrayList<>();
        FireCueTable.CUES.forEach((name, cue) -> {
            for (int i = 0; i < cue.layers().size(); i++) {
                SoundLayer layer = cue.layers().get(i);
                if (FireCues.resolve(layer.soundId()).isEmpty()) {
                    unresolved.add("cue " + name + " layer " + i + " (" + layer.soundId() + ")");
                }
            }
        });
        helper.assertTrue(unresolved.isEmpty(), "layers that name no registered sound event: " + unresolved);
        helper.succeed();
    }

    // The resolver itself rejects what it should (so the test above can fail): a typo'd vanilla id, a
    // malformed id and a custom event that does not exist yet all come back empty.
    @GameTest(template = "empty", batch = BATCH)
    public static void theResolverRejectsTyposMalformedIdsAndUnregisteredCustomEvents(GameTestHelper helper) {
        helper.assertTrue(FireCues.resolve("minecraft:block.fire.ambient").isPresent(), "a real vanilla event must resolve");
        helper.assertTrue(FireCues.resolve("minecraft:block.fire.ambiant").isEmpty(), "a typo must not resolve");
        helper.assertTrue(FireCues.resolve("Not A Sound").isEmpty(), "a malformed id must not resolve");
        helper.assertTrue(FireCues.resolve("avatarbending:fire.not_generated_yet").isEmpty(),
                "a custom event that is not registered yet must not resolve");
        helper.succeed();
    }

    // Playing every cue of every ability at a real position never throws and never fails a lookup, and the
    // number of layers parked in the delay queue is exactly the number of delayed layers in the table.
    @GameTest(template = "empty", batch = BATCH)
    public static void everyCuePlaysWithoutAFailureAndDelayedLayersAreQueued(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 at = helper.absoluteVec(new Vec3(4.5, 1.0, 4.5));
        int failuresBefore = FireCues.failureCount();
        int pendingBefore = DelayedSounds.pendingCount();
        int delayedLayers = 0;
        for (SoundCue cue : FireCueTable.CUES.values()) {
            for (SoundLayer layer : cue.layers()) if (layer.delayTicks() > 0) delayedLayers++;
            FireCues.play(level, at, cue.name());
        }
        helper.assertTrue(delayedLayers > 0, "the table should use delayed layers somewhere (else this test proves nothing)");
        helper.assertTrue(FireCues.failureCount() == failuresBefore,
                "playing the whole table failed " + (FireCues.failureCount() - failuresBefore) + " lookups (see the ERROR log)");
        int queued = DelayedSounds.pendingCount() - pendingBefore;
        helper.assertTrue(queued == delayedLayers,
                "delayed layers queued: expected " + delayedLayers + ", got " + queued);
        helper.succeed();
    }

    // The queue holds a task until its tick and then runs it once, off the server tick; a delay is bounded.
    // Red if DelayedSounds stops draining (task never runs) or runs a task immediately (delay ignored).
    @GameTest(template = "empty", batch = BATCH)
    public static void aDelayedTaskWaitsForItsTickThenRunsOnce(GameTestHelper helper) {
        AtomicBoolean ran = new AtomicBoolean();
        int[] runs = {0};
        DelayedSounds.schedule(helper.getLevel(), 6, () -> {
            ran.set(true);
            runs[0]++;
        });
        helper.assertTrue(!ran.get(), "a delayed task must not run in the tick it was scheduled");
        helper.runAfterDelay(3, () -> helper.assertTrue(!ran.get(), "a 6-tick delay must not have run after 3 ticks"));
        helper.runAfterDelay(12, () -> {
            helper.assertTrue(ran.get(), "a 6-tick delay must have run by tick 12");
            helper.assertTrue(runs[0] == 1, "a delayed task runs exactly once, ran " + runs[0]);
            helper.succeed();
        });
    }

    // An unknown cue logs an ERROR (counted), plays nothing and never throws; a client level is refused too.
    @GameTest(template = "empty", batch = BATCH)
    public static void anUnknownCueIsCountedAndNeverThrows(GameTestHelper helper) {
        int before = FireCues.failureCount();
        FireCues.play(helper.getLevel(), helper.absoluteVec(new Vec3(2, 1, 2)), "no_such_ability.cast");
        helper.assertTrue(FireCues.failureCount() == before + 1,
                "an unknown cue must be counted as exactly one failure");
        helper.succeed();
    }

    // Beat lookup is silent for a beat the ability does not have (the charge hook asks every ability) and
    // plays a real one without failing. Red if beatCue stops returning empty for a missing beat.
    @GameTest(template = "empty", batch = BATCH)
    public static void aMissingBeatIsSilentAndARealBeatPlays(GameTestHelper helper) {
        ServerPlayer player = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        int before = FireCues.failureCount();
        helper.assertFalse(FireCues.playBeat(helper.getLevel(), player, "avatarbending:fire_blade", Beat.LOOP),
                "fire_blade has no loop: nothing should play");
        helper.assertFalse(FireCues.playBeat(helper.getLevel(), player, "avatarbending:water_whip", Beat.CHARGE),
                "a non-fire ability has no fire cue: nothing should play");
        helper.assertTrue(FireCues.playBeat(helper.getLevel(), player, "avatarbending:lightning", Beat.CHARGE),
                "lightning has a charge cue");
        helper.assertTrue(FireCues.failureCount() == before, "a missing beat must not count as a failure");
        helper.succeed();
    }

    // Every beat the table can resolve for every registered fire ability plays cleanly, variants included
    // (this is the generic path the projectile/shield/jet constructs use).
    @GameTest(template = "empty", batch = BATCH)
    public static void everyAbilityBeatResolvesToAPlayableCue(GameTestHelper helper) {
        Abilities.bootstrap();
        ServerPlayer player = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        int before = FireCues.failureCount();
        int played = 0;
        for (Ability a : Abilities.REGISTRY.all()) {
            if (a.element() != Element.FIRE) continue;
            for (Beat beat : Beat.values()) {
                if (FireCues.playBeat(helper.getLevel(), player, a.id(), beat)) played++;
            }
        }
        helper.assertTrue(played >= 60, "expected a cue for most beats of the roster, played " + played);
        helper.assertTrue(FireCues.failureCount() == before,
                "an ability beat resolved to a cue that failed to play (see the ERROR log)");
        helper.succeed();
    }

    // The migrated world moments: the awakening brazier, the Eternal Flame feed and the key-down charge
    // hook all play their cue through FireCues with no unknown cue and no unresolved layer.
    @GameTest(template = "empty", batch = BATCH)
    public static void theBrazierEternalFlameAndChargeHookPlayTheirCuesCleanly(GameTestHelper helper) {
        int before = FireCues.failureCount();

        // awakening brazier, driven through BlockState#use like a real click
        ServerPlayer newcomer = newNetworkedServerPlayer(helper);
        BenderData data = BenderData.of(newcomer).orElseThrow(IllegalStateException::new);
        data.state().forceElement(Element.NONE);
        BlockPos brazier = new BlockPos(2, 1, 2);
        helper.setBlock(brazier.below(), Blocks.STONE);
        helper.setBlock(brazier, FireBlocks.AWAKENING_BRAZIER.get().defaultBlockState());
        BlockPos abs = helper.absolutePos(brazier);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs).add(0.0, 0.5, 0.0), Direction.UP, abs, false);
        helper.getBlockState(brazier).use(helper.getLevel(), newcomer, InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(BenderData.of(newcomer).map(d -> d.state().getElement()).orElse(null) == Element.FIRE,
                "setup: the brazier must have awakened the newcomer");

        // Eternal Flame right-click
        ServerPlayer holder = newNetworkedServerPlayer(helper);
        holder.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(FireItems.ETERNAL_FLAME.get()));
        FireItems.ETERNAL_FLAME.get().use(helper.getLevel(), holder, InteractionHand.MAIN_HAND);

        // the key-down charge hook (fire fists is learned and equipped)
        ServerPlayer charger = newNetworkedServerPlayer(helper);
        BenderData cd = BenderData.of(charger).orElseThrow(IllegalStateException::new);
        cd.state().forceElement(Element.FIRE);
        cd.state().setTier(MasteryTier.MASTER);
        cd.state().learn(FIRE_FISTS_ID, Element.FIRE, MasteryTier.NOVICE);
        cd.state().equip(FIRE_FISTS_ID);
        helper.assertTrue(CBeginChargePacket.begin(charger, FIRE_FISTS_ID), "setup: the charge begin must be accepted");

        helper.assertTrue(FireCues.failureCount() == before,
                "a migrated sound site failed to play its cue (see the ERROR log): "
                        + (FireCues.failureCount() - before) + " failures");
        helper.succeed();
    }

    // A real Fire Fists cast (release cue) and the projectile it launches both go through the table.
    @GameTest(template = "empty", batch = BATCH)
    public static void aFireFistsCastPlaysItsReleaseCueCleanly(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer player = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        var state = freshFireState();
        int before = FireCues.failureCount();
        helper.assertTrue(cast(player, state, FIRE_FISTS_ID, 0.5f), "setup: the cast must be accepted");
        helper.assertTrue(FireCues.failureCount() == before, "the Fire Fists release cue failed to play");
        helper.succeed();
    }

    // BLOCKS-source plays (block events) work through the explicit-source overload.
    @GameTest(template = "empty", batch = BATCH)
    public static void aBlockSourcedCuePlaysThroughTheExplicitSourceOverload(GameTestHelper helper) {
        int before = FireCues.failureCount();
        FireCues.play(helper.getLevel(), helper.absolutePos(new BlockPos(2, 1, 2)), "dancing_dragon.complete",
                SoundSource.BLOCKS);
        helper.assertTrue(FireCues.failureCount() == before, "the block-sourced cue failed to play");
        helper.succeed();
    }
}
