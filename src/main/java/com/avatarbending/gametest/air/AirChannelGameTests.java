package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.ability.VfxHandle;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.air.AirChannel;
import com.avatarbending.ability.air.AirChannels;
import com.avatarbending.ability.air.AirMotion;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.bending.ChannelLoop;
import com.avatarbending.core.air.bending.ChannelRules;
import com.avatarbending.core.air.bending.FloatGrants;
import com.avatarbending.core.sound.AirCueTable;
import com.avatarbending.gametest.AbilityGameTestSupport;
import com.avatarbending.server.CastGates;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.tickChannels;

/**
 * Plan 4B Task 6: channel lifecycle, release guard (cooldown and the AIR cast gate, drift E7),
 * creative-free channels (drift E8), sneak dismount, equip switch, the LOOP cue, float grants,
 * gravity, laps. Detached players are never ticked by the level, so these tests drive
 * {@link AirChannels#tickPlayer} themselves (plan deviation 16). No air family is registered yet,
 * so a probe channel and a probe ability of a made-up AIR family stand in.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirChannelGameTests {
    static final String BATCH = "air_channels";
    private static final String FAMILY = "avatarbending:test_channel_family";
    private static final String OTHER = "avatarbending:test_other_family";

    private AirChannelGameTests() {}

    /** A probe channel: counts ticks and records its end reasons. */
    static final class Probe implements AirChannel {
        final Slot slot;
        final boolean endsOnRepress;
        int ticks;
        final List<ChannelRules.EndReason> ends = new ArrayList<>();
        final ProbeVfx vfx = new ProbeVfx();
        Probe(Slot slot) { this(slot, true); }
        Probe(Slot slot, boolean endsOnRepress) { this.slot = slot; this.endsOnRepress = endsOnRepress; }
        @Override public Slot slot() { return slot; }
        @Override public boolean endsOnRepress() { return endsOnRepress; }
        @Override public boolean tick(ServerPlayer player, int age) { ticks++; return true; }
        @Override public void end(ServerPlayer player, ChannelRules.EndReason why) { ends.add(why); }
        @Override public VfxHandle sustained() { return vfx; }
    }

    /** Stands in for a running AirVfx effect: records the stop. */
    static final class ProbeVfx implements VfxHandle {
        boolean stopped;
        @Override public int id() { return -1; }
        @Override public void update(VfxSpec spec) {}
        @Override public void stop() { stopped = true; }
        @Override public boolean isStopped() { return stopped; }
    }

    /** An AIR ability of the probe family, for the real AIR cast gate. Never registered. */
    static final ServerAbility PROBE_ABILITY = new ServerAbility() {
        @Override public String id() { return FAMILY; }
        @Override public Element element() { return Element.AIR; }
        @Override public MasteryTier requiredTier() { return MasteryTier.NOVICE; }
        @Override public float chiCost() { return 1f; }
        @Override public int cooldownTicks() { return 10; }
        @Override public void execute(AbilityContext ctx) {}
    };

    /** An air bender who has learned and equipped the probe family. */
    static BenderState airState() {
        BenderState s = new BenderState();
        s.forceElement(Element.AIR);
        s.setTier(MasteryTier.ADEPT);
        s.learn(FAMILY, Element.AIR, MasteryTier.NOVICE);
        s.equip(FAMILY);
        return s;
    }

    static ServerPlayer caster(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        return AbilityGameTestSupport.spawnCaster(helper, 2, 1, 2, 0f, 0f);
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aChannelDrainsChiAndExpiresOnce(GameTestHelper helper) {
        ServerPlayer p = caster(helper);
        BenderState s = airState();
        float chi = s.chi().get();
        Probe probe = new Probe(AirChannel.Slot.STREAM);
        AirChannels.start(p, s, FAMILY, probe, 5, 1f);
        tickChannels(p, s, 8);
        helper.assertTrue(probe.ticks == 5, "ran exactly its 5 ticks, ran " + probe.ticks);
        helper.assertTrue(probe.ends.equals(List.of(ChannelRules.EndReason.EXPIRED)), "ended once, EXPIRED: " + probe.ends);
        helper.assertTrue(Math.abs((chi - s.chi().get()) - 5f) < 1e-3f, "drained 1 chi per tick");
        helper.assertTrue(probe.vfx.stopped, "its sustained effect is stopped with it");
        helper.assertFalse(AirChannels.isRunning(p, AirChannel.Slot.STREAM), "gone");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aChannelEndsWhenItsChiRunsOut(GameTestHelper helper) {
        ServerPlayer p = caster(helper);
        BenderState s = airState();
        s.chi().setAbsolute(2.5f);
        Probe probe = new Probe(AirChannel.Slot.STREAM);
        AirChannels.start(p, s, FAMILY, probe, 100, 1f);
        tickChannels(p, s, 5);
        helper.assertTrue(probe.ticks == 2, "paid two ticks, ran " + probe.ticks);
        helper.assertTrue(probe.ends.equals(List.of(ChannelRules.EndReason.CHI_OUT)), "CHI_OUT: " + probe.ends);
        helper.succeed();
    }

    /** Drift E8: creative bends for free - no drain, and so no chi-out end. */
    @GameTest(template = "empty", batch = BATCH)
    public static void aCreativeChannelNeitherDrainsNorRunsOutOfChi(GameTestHelper helper) {
        ServerPlayer p = caster(helper);
        p.getAbilities().instabuild = true;
        BenderState s = airState();
        s.chi().setAbsolute(0f);
        Probe probe = new Probe(AirChannel.Slot.STREAM);
        AirChannels.start(p, s, FAMILY, probe, 10, 5f);
        tickChannels(p, s, 12);
        helper.assertTrue(probe.ticks == 10, "ran its whole length on an empty pool, ran " + probe.ticks);
        helper.assertTrue(probe.ends.equals(List.of(ChannelRules.EndReason.EXPIRED)), "EXPIRED, not CHI_OUT: " + probe.ends);
        helper.assertTrue(s.chi().get() == 0f, "nothing spent");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aRepressEndsTheChannelAndGuardsItsRelease(GameTestHelper helper) {
        ServerPlayer p = caster(helper);
        BenderState s = airState();
        Probe probe = new Probe(AirChannel.Slot.STREAM);
        AirChannels.start(p, s, FAMILY, probe, 100, 0f);
        tickChannels(p, s, 2);
        s.stampChargeStart(FAMILY, p.server.getTickCount() + 1); // a new BEND press of the same family
        tickChannels(p, s, 1);
        helper.assertTrue(probe.ends.equals(List.of(ChannelRules.EndReason.REPRESSED)), "re-press ends it: " + probe.ends);
        helper.assertTrue(s.cooldowns().remaining(FAMILY) >= AirChannels.RELEASE_GUARD_TICKS - 1,
                "the press's own release must not recast (R4B-CHANNEL)");
        helper.assertTrue(AirChannels.releaseGuarded(p, FAMILY), "the gate's guard is up");
        helper.assertFalse(AirChannels.releaseGuarded(p, OTHER), "only for that family");
        helper.succeed();
    }

    /** Drift E7: creative skips cooldowns, so the AIR cast gate alone refuses the re-press's release - silently, once. */
    @GameTest(template = "empty", batch = BATCH)
    public static void inCreativeTheGateRefusesTheRepressReleaseSilentlyOnce(GameTestHelper helper) {
        ServerPlayer p = caster(helper);
        p.getAbilities().instabuild = true;
        BenderState s = airState();
        Probe probe = new Probe(AirChannel.Slot.STREAM);
        AirChannels.start(p, s, FAMILY, probe, 100, 0f);
        tickChannels(p, s, 1);
        s.stampChargeStart(FAMILY, p.server.getTickCount() + 1);
        tickChannels(p, s, 1);
        helper.assertTrue(probe.ends.equals(List.of(ChannelRules.EndReason.REPRESSED)), "re-press ends it: " + probe.ends);
        helper.assertTrue(s.cooldowns().remaining(FAMILY) == 0, "creative: no cooldown, not even the guard");
        s.clearChargeStart(); // the release consumes the start, as CUseAbilityPacket.release does
        CastGates.Verdict release = CastGates.check(p, s, PROBE_ABILITY, 0f);
        helper.assertFalse(release.allowed(), "the release of the ending press must not restart the channel");
        helper.assertTrue(release.denyKey() == null, "silently: no refusal message");
        helper.assertTrue(CastGates.check(p, s, PROBE_ABILITY, 0f).allowed(), "the guard is spent: the next press casts");
        helper.succeed();
    }

    /** The press and its release reach the server in one tick, before the tick rule saw the press: the gate ends the channel itself. */
    @GameTest(template = "empty", batch = BATCH)
    public static void aPressAndReleaseInOneTickEndTheChannelAtTheGate(GameTestHelper helper) {
        ServerPlayer p = caster(helper);
        BenderState s = airState();
        Probe probe = new Probe(AirChannel.Slot.STREAM);
        AirChannels.start(p, s, FAMILY, probe, 100, 0f);
        tickChannels(p, s, 1);
        CastGates.Verdict release = CastGates.check(p, s, PROBE_ABILITY, 0f);
        helper.assertFalse(release.allowed(), "refused");
        helper.assertTrue(release.denyKey() == null, "silently");
        helper.assertTrue(probe.ends.equals(List.of(ChannelRules.EndReason.REPRESSED)), "ended as a re-press: " + probe.ends);
        helper.assertTrue(CastGates.check(p, s, PROBE_ABILITY, 0f).allowed(), "one refusal only");

        Probe run = new Probe(AirChannel.Slot.MOVEMENT, false); // Wind Run: the recast is the cannonball
        AirChannels.start(p, s, FAMILY, run, 100, 0f);
        helper.assertTrue(CastGates.check(p, s, PROBE_ABILITY, 0f).allowed(), "a channel that keeps running on a re-press lets it cast");
        helper.assertTrue(run.ends.isEmpty(), "and is not ended by the gate");
        AirChannels.stopAll(p, s, ChannelRules.EndReason.FINISHED);
        helper.succeed();
    }

    /** Holding the press that ended the channel far longer than the guard still cannot recast on its release. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 300)
    public static void aLongHeldRepressStillCannotRecastAndTheGuardLapsesAfterIt(GameTestHelper helper) {
        ServerPlayer p = caster(helper);
        BenderState s = airState();
        Probe probe = new Probe(AirChannel.Slot.STREAM);
        AirChannels.start(p, s, FAMILY, probe, 1000, 0f);
        s.stampChargeStart(FAMILY, p.server.getTickCount() + 1);
        tickChannels(p, s, 1);
        helper.assertTrue(probe.ends.equals(List.of(ChannelRules.EndReason.REPRESSED)), "ended: " + probe.ends);
        int hold = AirChannels.RELEASE_GUARD_TICKS * 2;
        for (int t = 1; t <= hold; t++) helper.runAfterDelay(t, () -> AirChannels.tickPlayer(p, s));
        helper.runAfterDelay(hold + 1, () -> {
            helper.assertTrue(AirChannels.releaseGuarded(p, FAMILY), "still held a tick ago: still guarded");
            s.clearChargeStart(); // the key comes up; this release attempt is the one refused
        });
        int after = hold + 2 + AirChannels.RELEASE_GUARD_TICKS;
        for (int t = hold + 2; t <= after; t++) helper.runAfterDelay(t, () -> AirChannels.tickPlayer(p, s));
        helper.runAfterDelay(after + 1, () -> {
            helper.assertFalse(AirChannels.releaseGuarded(p, FAMILY), "an unused guard lapses once the press is up");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aFreshSneakDismountsAMovementChannelButNotTheSneakItWasCastWith(GameTestHelper helper) {
        ServerPlayer p = caster(helper);
        BenderState s = airState();
        p.setShiftKeyDown(true); // a SHIFT variant is cast with sneak held
        Probe probe = new Probe(AirChannel.Slot.MOVEMENT);
        AirChannels.start(p, s, FAMILY, probe, 100, 0f);
        tickChannels(p, s, 3);
        helper.assertTrue(probe.ends.isEmpty(), "the sneak held at the cast does not dismount");
        p.setShiftKeyDown(false);
        tickChannels(p, s, 1);
        p.setShiftKeyDown(true);
        tickChannels(p, s, 1);
        helper.assertTrue(probe.ends.equals(List.of(ChannelRules.EndReason.SNEAK)), "a fresh sneak dismounts: " + probe.ends);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void switchingTheEquippedAbilityEndsTheChannel(GameTestHelper helper) {
        ServerPlayer p = caster(helper);
        BenderState s = airState();
        s.learn(OTHER, Element.AIR, MasteryTier.NOVICE);
        Probe probe = new Probe(AirChannel.Slot.GUARD);
        AirChannels.start(p, s, FAMILY, probe, 100, 0f);
        tickChannels(p, s, 2);
        helper.assertTrue(probe.ends.isEmpty(), "running while its ability stays equipped");
        s.equip(OTHER);
        tickChannels(p, s, 1);
        helper.assertTrue(probe.ends.equals(List.of(ChannelRules.EndReason.UNEQUIPPED)), "switched away: " + probe.ends);
        helper.assertFalse(AirChannels.releaseGuarded(p, FAMILY), "no guard: nothing was pressed");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void leavingTheAirElementOrDyingEndsEveryChannel(GameTestHelper helper) {
        ServerPlayer p = caster(helper);
        BenderState s = airState();
        Probe a = new Probe(AirChannel.Slot.STREAM);
        Probe b = new Probe(AirChannel.Slot.GUARD);
        AirChannels.start(p, s, FAMILY, a, 100, 0f);
        AirChannels.start(p, s, FAMILY, b, 100, 0f);
        s.forceElement(Element.FIRE);
        tickChannels(p, s, 1);
        helper.assertTrue(a.ends.equals(List.of(ChannelRules.EndReason.NOT_AIR)) && b.ends.equals(List.of(ChannelRules.EndReason.NOT_AIR)),
                "both end NOT_AIR: " + a.ends + " " + b.ends);

        s.forceElement(Element.AIR);
        Probe c = new Probe(AirChannel.Slot.STREAM);
        AirChannels.start(p, s, FAMILY, c, 100, 0f);
        p.setHealth(0f);
        tickChannels(p, s, 1);
        helper.assertTrue(c.ends.equals(List.of(ChannelRules.EndReason.DEAD)), "a dead bender's channel ends: " + c.ends);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void startingInAnOccupiedSlotReplacesTheChannel(GameTestHelper helper) {
        ServerPlayer p = caster(helper);
        BenderState s = airState();
        Probe first = new Probe(AirChannel.Slot.MOVEMENT);
        Probe second = new Probe(AirChannel.Slot.MOVEMENT);
        AirChannels.start(p, s, FAMILY, first, 100, 0f);
        AirChannels.start(p, s, FAMILY, second, 100, 0f);
        helper.assertTrue(first.ends.equals(List.of(ChannelRules.EndReason.REPLACED)), "REPLACED: " + first.ends);
        helper.assertTrue(AirChannels.find(p, Probe.class).orElse(null) == second, "the new one runs");
        AirChannels.stopAll(p, s, ChannelRules.EndReason.FINISHED);
        helper.assertTrue(second.ends.equals(List.of(ChannelRules.EndReason.FINISHED)), "stopAll ends it once: " + second.ends);
        helper.succeed();
    }

    /** The LOOP cue plays at the start, again every period, and is stopped when the channel ends. */
    @GameTest(template = "empty", batch = BATCH)
    public static void aChannelPlaysItsLoopCueUntilItEnds(GameTestHelper helper) {
        ServerPlayer p = caster(helper);
        BenderState s = airState();
        int period = ChannelLoop.period(AirCueTable.fallback(AirCueTable.Beat.LOOP).name());
        int played = AirChannels.loopsPlayed();
        int stopped = AirChannels.loopsStopped();
        Probe probe = new Probe(AirChannel.Slot.STREAM);
        AirChannels.start(p, s, FAMILY, probe, 1000, 0f);
        helper.assertTrue(AirChannels.loopsPlayed() == played + 1, "played at the start");
        tickChannels(p, s, period - 1);
        helper.assertTrue(AirChannels.loopsPlayed() == played + 1, "not again before its period");
        tickChannels(p, s, 1);
        helper.assertTrue(AirChannels.loopsPlayed() == played + 2, "played again after one period");
        helper.assertTrue(AirChannels.loopsStopped() == stopped, "still sounding");
        AirChannels.stop(p, s, AirChannel.Slot.STREAM, ChannelRules.EndReason.FINISHED);
        helper.assertTrue(AirChannels.loopsStopped() == stopped + 1, "stopped with the channel");
        tickChannels(p, s, period * 2);
        helper.assertTrue(AirChannels.loopsPlayed() == played + 2, "never played after the end");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void floatGrantsAreRefCountedAndNeverTouchCreative(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = AbilityGameTestSupport.newNetworkedServerPlayer(helper);
        AirMotion.grantFloat(p, FloatGrants.Reason.SPOUT);
        AirMotion.grantFloat(p, FloatGrants.Reason.FLIGHT);
        helper.assertTrue(p.getAbilities().mayfly, "granted");
        AirMotion.revokeFloat(p, FloatGrants.Reason.SPOUT);
        helper.assertTrue(p.getAbilities().mayfly, "FLIGHT still holds it");
        AirMotion.revokeFloat(p, FloatGrants.Reason.FLIGHT);
        helper.assertFalse(p.getAbilities().mayfly, "last reason gone");

        ServerPlayer creative = AbilityGameTestSupport.newNetworkedServerPlayer(helper);
        creative.setGameMode(GameType.CREATIVE);
        AirMotion.grantFloat(creative, FloatGrants.Reason.SPOUT);
        AirMotion.revokeFloat(creative, FloatGrants.Reason.SPOUT);
        helper.assertTrue(creative.getAbilities().mayfly, "a creative player's flight is never revoked");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void gravityIsATransientModifierThatClears(GameTestHelper helper) {
        ServerPlayer p = caster(helper);
        AirMotion.gravity(p, 0.0);
        helper.assertTrue(Math.abs(p.getAttributeValue(ForgeMod.ENTITY_GRAVITY.get())) < 1e-9, "weightless");
        AirMotion.clearGravity(p);
        helper.assertTrue(Math.abs(p.getAttributeValue(ForgeMod.ENTITY_GRAVITY.get()) - 0.08) < 1e-9, "back to vanilla 0.08");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void circlingDuringTheWakeHoldCountsLaps(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = AirTestSupport.placedPlayer(helper, 7, 1, 6, 0f, 0f); // networked: tickPlayer may reset the position through the connection
        BenderState s = airState();
        s.stampChargeStart(AirChannels.LAP_FAMILY, p.server.getTickCount());
        double cx = p.getX(), cz = p.getZ();
        for (int i = 0; i <= 100; i++) { // 2.5 circles of radius 3, 40 steps a lap
            double a = 2 * Math.PI * i / 40.0;
            p.moveTo(cx + 3 * Math.cos(a), p.getY(), cz + 3 * Math.sin(a));
            AirChannels.tickPlayer(p, s);
        }
        helper.assertTrue(AirChannels.consumeLaps(p) == 2, "two full laps walked");
        helper.assertTrue(AirChannels.consumeLaps(p) == 0, "consumed");
        helper.succeed();
    }
}
