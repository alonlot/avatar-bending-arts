package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.ChargeClock;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.network.AnimationSync;
import com.avatarbending.network.CBeginChargePacket;
import com.avatarbending.network.CCancelChargePacket;
import com.avatarbending.network.CUseAbilityPacket;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/**
 * Server-authoritative charge (Plan 1C Task 5, amendment C / ruling P12), driven through the REAL
 * handler logic: {@link CBeginChargePacket#begin} and {@link CUseAbilityPacket#release} are the
 * exact methods the packet handlers call, taking a real {@link ServerPlayer}. Only the packet
 * decode/dispatch is skipped (see {@code FireFistsGameTests}' javadoc for why GameTests cannot
 * send packets).
 *
 * <p>Players get a channel-less {@link Connection} exactly like {@code ScrollAndEquipGameTests}:
 * {@code release} calls {@code BenderCapability.sync}, which writes to the player's connection.
 * They are never added to the level, so nothing ticks their cooldowns or chi: every chi delta
 * measured here is exactly what one release spent.
 *
 * <p>Fire Fists: chi cost 6 x (1 + charge); damage 3 (charge 0) to 9 (charge 1).
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class ChargeAuthorityGameTests {

    private static final int WIDTH = 16;
    private static final int DEPTH = 12;
    private static final String FIRE_FISTS_ID = "avatarbending:fire_fists";
    private static final String OTHER_ID = "avatarbending:some_other_ability";
    private static final float BASE_CHI = 6f;
    /** Enough server ticks after a begin for a full charge, with margin. */
    private static final int FULL_HOLD_TICKS = ChargeClock.MAX_CHARGE_TICKS + 2;

    private ChargeAuthorityGameTests() {}

    // (a) A cheat client claims charge 1.0 with no begin: base damage, base chi.
    @GameTest(template = "empty", batch = "chargeauthority")
    public static void cheatReleaseWithoutBeginDealsBaseDamageAndCostsBaseChi(GameTestHelper helper) {
        floor(helper);
        ServerPlayer cheat = caster(helper, 2);
        ServerPlayer tap = caster(helper, 10);

        float cheatDamage = damageOf(helper, cheat, () -> {
            var r = CUseAbilityPacket.release(cheat, FIRE_FISTS_ID, 1.0f);
            helper.assertTrue(r.fired(), "the cheat release is still a legal tap and must fire");
            helper.assertTrue(r.charge() == 0f, "no begin -> server charge 0, got " + r.charge());
        });
        float tapDamage = damageOf(helper, tap, () -> CUseAbilityPacket.release(tap, FIRE_FISTS_ID, 0f));

        helper.assertTrue(chiSpent(cheat) == BASE_CHI,
                "a claimed charge of 1.0 must cost base chi (6), spent " + chiSpent(cheat));
        helper.assertTrue(cheatDamage > 0f, "the cheat release must still hit");
        helper.assertTrue(Math.abs(cheatDamage - tapDamage) < 1e-4f,
                "a claimed charge of 1.0 must deal exactly a tap's damage (cheat=" + cheatDamage
                        + ", tap=" + tapDamage + ")");
        helper.succeed();
    }

    // (b) An honest hold: begin, wait >= MAX_CHARGE_TICKS server ticks, release claiming 0.
    @GameTest(template = "empty", batch = "chargeauthority")
    public static void honestHoldDealsChargedDamageAndCostsDoubleChi(GameTestHelper helper) {
        floor(helper);
        ServerPlayer holder = caster(helper, 2);
        ServerPlayer tap = caster(helper, 10);
        helper.assertTrue(CBeginChargePacket.begin(holder, FIRE_FISTS_ID), "the begin must be accepted");

        helper.runAfterDelay(FULL_HOLD_TICKS, () -> {
            float holdDamage = damageOf(helper, holder, () -> {
                var r = CUseAbilityPacket.release(holder, FIRE_FISTS_ID, 0f);
                helper.assertTrue(r.fired(), "the held release must fire");
                helper.assertTrue(r.charge() == 1f, "a full server-timed hold must be charge 1, got " + r.charge());
            });
            float tapDamage = damageOf(helper, tap, () -> CUseAbilityPacket.release(tap, FIRE_FISTS_ID, 0f));

            helper.assertTrue(chiSpent(holder) == 2 * BASE_CHI,
                    "a full charge must cost double chi (12), spent " + chiSpent(holder));
            helper.assertTrue(holdDamage > tapDamage,
                    "a full server-timed hold must out-damage a tap even though the client claimed 0 "
                            + "(hold=" + holdDamage + ", tap=" + tapDamage + ")");
            helper.succeed();
        });
    }

    // (c) A start for ability A never charges a release of ability B.
    @GameTest(template = "empty", batch = "chargeauthority")
    public static void beginForOneAbilityDoesNotChargeAnother(GameTestHelper helper) {
        floor(helper);
        ServerPlayer realBegin = caster(helper, 2);
        ServerPlayer otherStart = caster(helper, 10);
        helper.assertTrue(CBeginChargePacket.begin(realBegin, FIRE_FISTS_ID), "the begin must be accepted");

        helper.runAfterDelay(FULL_HOLD_TICKS, () -> {
            // Real begin of fire_fists, fully held, then a release naming another id.
            var r1 = CUseAbilityPacket.release(realBegin, OTHER_ID, 1.0f);
            helper.assertTrue(r1.charge() == 0f,
                    "a fire_fists start must not charge a release of another id, got " + r1.charge());

            // Only fire_fists exists today, so a start for another ability (what a begin of a
            // Plan 1D ability will stamp) is set directly; the real release must then charge 0.
            state(otherStart).stampChargeStart(OTHER_ID,
                    otherStart.server.getTickCount() - FULL_HOLD_TICKS);
            var r2 = CUseAbilityPacket.release(otherStart, FIRE_FISTS_ID, 1.0f);
            helper.assertTrue(r2.fired(), "the fire_fists release must fire");
            helper.assertTrue(r2.charge() == 0f,
                    "a start for another ability must not charge fire_fists, got " + r2.charge());
            helper.assertTrue(chiSpent(otherStart) == BASE_CHI,
                    "the mismatched release must cost base chi, spent " + chiSpent(otherStart));
            helper.succeed();
        });
    }

    // (d) After a release, a second release without a new begin has charge 0.
    @GameTest(template = "empty", batch = "chargeauthority")
    public static void secondReleaseWithoutNewBeginHasZeroCharge(GameTestHelper helper) {
        floor(helper);
        ServerPlayer player = caster(helper, 2);
        helper.assertTrue(CBeginChargePacket.begin(player, FIRE_FISTS_ID), "the begin must be accepted");

        helper.runAfterDelay(FULL_HOLD_TICKS, () -> {
            var first = CUseAbilityPacket.release(player, FIRE_FISTS_ID, 1.0f);
            helper.assertTrue(first.fired() && first.charge() == 1f,
                    "the held release must fire fully charged, got " + first);
            clearCooldown(player);
            // The player cast lock (spec 1.1) holds a light cast for 5 ticks: the second release waits it out.
            helper.runAfterDelay(6, () -> {
                float chiBeforeSecond = state(player).chi().get();

                var second = CUseAbilityPacket.release(player, FIRE_FISTS_ID, 1.0f);
                helper.assertTrue(second.fired(), "the second release must fire (cooldown was cleared)");
                helper.assertTrue(second.charge() == 0f,
                        "a release must consume the start; the next one charges 0, got " + second.charge());
                float spent = chiBeforeSecond - state(player).chi().get();
                helper.assertTrue(spent == BASE_CHI, "the second release must cost base chi, spent " + spent);
                helper.succeed();
            });
        });
    }

    // A REFUSED release consumes the start too (ruling P12: "after every release attempt").
    @GameTest(template = "empty", batch = "chargeauthority")
    public static void refusedReleaseAlsoConsumesTheStart(GameTestHelper helper) {
        floor(helper);
        ServerPlayer player = caster(helper, 2);
        helper.assertTrue(CBeginChargePacket.begin(player, FIRE_FISTS_ID), "the begin must be accepted");
        state(player).cooldowns().set(FIRE_FISTS_ID, 1000);

        helper.runAfterDelay(FULL_HOLD_TICKS, () -> {
            var refused = CUseAbilityPacket.release(player, FIRE_FISTS_ID, 1.0f);
            helper.assertFalse(refused.fired(), "a release on cooldown must be refused");
            helper.assertTrue(state(player).chargeStart() == null,
                    "a refused release must still clear the charge start");
            clearCooldown(player);
            var next = CUseAbilityPacket.release(player, FIRE_FISTS_ID, 1.0f);
            helper.assertTrue(next.fired() && next.charge() == 0f,
                    "the release after a refused one must charge 0, got " + next);
            helper.succeed();
        });
    }

    // Begin validation: an unusable ability is refused AND wipes any earlier start.
    @GameTest(template = "empty", batch = "chargeauthority")
    public static void refusedBeginStampsNothingAndClearsAStaleStart(GameTestHelper helper) {
        floor(helper);
        ServerPlayer player = caster(helper, 2);
        helper.assertTrue(CBeginChargePacket.begin(player, FIRE_FISTS_ID), "the valid begin must be accepted");
        helper.assertTrue(state(player).chargeStart() != null
                        && FIRE_FISTS_ID.equals(state(player).chargeStart().abilityId()),
                "a valid begin must stamp a start for that ability");

        helper.assertFalse(CBeginChargePacket.begin(player, OTHER_ID),
                "a begin for an unlearned/unregistered ability must be refused");
        helper.assertTrue(state(player).chargeStart() == null,
                "a refused begin must clear the earlier start, not leave it for a later tap");
        helper.succeed();
    }

    // m7: a begin (and the cast it leads to) only works for the EQUIPPED family. Goes red if
    // CBeginChargePacket.begin drops its equipped check: a learned but unequipped fire_fists then
    // stamps a charge start. Equipping it (what the radial wheel does) makes the same begin work.
    @GameTest(template = "empty", batch = "chargeauthority")
    public static void beginIsRefusedForALearnedButUnequippedFamily(GameTestHelper helper) {
        floor(helper);
        ServerPlayer player = caster(helper, 2);
        state(player).restoreEquipped(""); // learned, but not the technique on the wheel
        helper.assertFalse(CBeginChargePacket.begin(player, FIRE_FISTS_ID),
                "a begin for a learned family that is not equipped must be refused");
        helper.assertTrue(state(player).chargeStart() == null, "a refused begin must stamp nothing");
        var release = CUseAbilityPacket.release(player, FIRE_FISTS_ID, 1f);
        helper.assertFalse(release.fired(), "the cast of an unequipped family must be refused too");

        helper.assertTrue(state(player).equip(FIRE_FISTS_ID), "setup: equipping a learned family must work");
        helper.assertTrue(CBeginChargePacket.begin(player, FIRE_FISTS_ID),
                "once equipped the same begin must be accepted");
        helper.succeed();
    }

    // P13 fallback plumbing: only the PLAYER emitter counts toward the "did this cast emit an
    // effect" decision. Fire Fists is a projectile (Plan 1D): its launch emits nothing from the
    // player, and the fireball's own effects go through the construct emitter, so a Fire Fists
    // cast is counted as "no effect" and the server's fallback RELEASE plays the punch clip.
    @GameTest(template = "empty", batch = "chargeauthority")
    public static void releaseCountsVfxEmissionsForTheFallbackDecision(GameTestHelper helper) {
        floor(helper);
        ServerPlayer player = caster(helper, 2);
        int before = AnimationSync.vfxEmissions(player);
        var fired = CUseAbilityPacket.release(player, FIRE_FISTS_ID, 0f);
        helper.assertTrue(fired.fired(), "the cast must fire");
        helper.assertTrue(AnimationSync.vfxEmissions(player) == before,
                "Fire Fists launches a projectile and emits nothing from the player emitter "
                        + "(its effects come from the construct emitter, which is not counted)");

        // The player emitter DOES count, which is what drives the no-fallback decision.
        var spec = com.avatarbending.ability.VfxSpec.builder()
                .emitter(com.avatarbending.ability.VfxSpec.Emitter.point(net.minecraft.world.phys.Vec3.ZERO)
                        .sprite(com.avatarbending.ability.VfxSpec.FLAME_EMBER).count(1))
                .build();
        new com.avatarbending.network.ServerVfxEmitter(player,
                new net.minecraft.resources.ResourceLocation(FIRE_FISTS_ID)).play(spec);
        helper.assertTrue(AnimationSync.vfxEmissions(player) == before + 1,
                "a player-emitter spec must be counted");

        int afterCast = AnimationSync.vfxEmissions(player);
        var refused = CUseAbilityPacket.release(player, FIRE_FISTS_ID, 0f); // on cooldown
        helper.assertFalse(refused.fired(), "the immediate second cast must be refused");
        helper.assertTrue(AnimationSync.vfxEmissions(player) == afterCast,
                "a refused cast emits nothing");
        helper.succeed();
    }

    // Plan 1C Task 6 / ruling P19: a hold abandoned without a release (screen opened mid-hold).
    // Held for a FULL charge first, so a start that survived the cancel would show up as charge 1.
    @GameTest(template = "empty", batch = "chargeauthority")
    public static void cancelClearsTheStartSoALaterTapChargesZero(GameTestHelper helper) {
        floor(helper);
        ServerPlayer player = caster(helper, 2);
        helper.assertTrue(CBeginChargePacket.begin(player, FIRE_FISTS_ID), "the begin must be accepted");
        helper.assertTrue(state(player).chargeStart() != null, "the begin must stamp a start");

        helper.runAfterDelay(FULL_HOLD_TICKS, () -> {
            helper.assertTrue(CCancelChargePacket.cancel(player, FIRE_FISTS_ID),
                    "cancelling a live hold must report that it cleared something");
            helper.assertTrue(state(player).chargeStart() == null,
                    "a cancelled hold must clear the server's charge start");
            float chiBefore = state(player).chi().get();
            helper.assertTrue(chiBefore == BenderState.DEFAULT_MAX_CHI,
                    "a cancel must not spend chi, chi was " + chiBefore);

            var tap = CUseAbilityPacket.release(player, FIRE_FISTS_ID, 1.0f);
            helper.assertTrue(tap.fired(), "a later tap is still a legal cast");
            helper.assertTrue(tap.charge() == 0f,
                    "a tap after a cancelled hold must charge 0, got " + tap.charge());
            helper.assertTrue(chiSpent(player) == BASE_CHI,
                    "a tap after a cancelled hold must cost base chi, spent " + chiSpent(player));
            helper.succeed();
        });
    }

    // A cancel only ever acts on a start the server really holds for that ability.
    @GameTest(template = "empty", batch = "chargeauthority")
    public static void cancelWithoutAMatchingStartIsANoOp(GameTestHelper helper) {
        floor(helper);
        ServerPlayer player = caster(helper, 2);
        helper.assertFalse(CCancelChargePacket.cancel(player, FIRE_FISTS_ID),
                "a cancel with no start must be a no-op");

        helper.assertTrue(CBeginChargePacket.begin(player, FIRE_FISTS_ID), "the begin must be accepted");
        helper.assertFalse(CCancelChargePacket.cancel(player, OTHER_ID),
                "a cancel naming another ability must not touch this start");
        helper.assertTrue(state(player).chargeStart() != null
                        && FIRE_FISTS_ID.equals(state(player).chargeStart().abilityId()),
                "the fire_fists start must survive a cancel for another ability");

        helper.assertTrue(CCancelChargePacket.cancel(player, FIRE_FISTS_ID), "the real cancel must work");
        helper.assertFalse(CCancelChargePacket.cancel(player, FIRE_FISTS_ID),
                "a second cancel finds nothing and must not report (or rebroadcast) anything");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Helpers.
    // ------------------------------------------------------------------

    private static void floor(GameTestHelper helper) {
        Abilities.bootstrap();
        for (int x = 0; x < WIDTH; x++) {
            for (int z = 0; z < DEPTH; z++) {
                helper.setBlock(x, 0, z, Blocks.STONE);
            }
        }
    }

    /** A networked fire bender with fire_fists learned, at (laneX, 1, 2) facing +Z. */
    private static ServerPlayer caster(GameTestHelper helper, int laneX) {
        var level = helper.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level,
                new GameProfile(UUID.randomUUID(), "avatarbending-test"));
        new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), player);
        BlockPos abs = helper.absolutePos(new BlockPos(laneX, 1, 2));
        player.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, 0f, 0f);
        AbilityGameTestSupport.containProjectilesOf(helper, player); // stray fireballs must not reach the next test

        BenderState state = state(player);
        state.forceElement(Element.FIRE);
        state.setTier(MasteryTier.NOVICE);
        state.learn(FIRE_FISTS_ID, Element.FIRE, MasteryTier.NOVICE);
        return player;
    }

    /**
     * The damage the cast's fireball is configured to deal. Fire Fists is a travelling projectile
     * (Plan 1D), so no health is lost in the casting tick: the charge the server computed shows up
     * as the {@code damage} of the {@code FireProjectileConstruct} the cast launched (read from the
     * real construct, which the real hit later applies unchanged). Zero if no fireball was launched.
     */
    private static float damageOf(GameTestHelper helper, ServerPlayer caster, Runnable cast) {
        cast.run();
        // the fireball leaves on the release clip's strike beat; skip to it (FireFistsGameTests pins WHEN)
        com.avatarbending.server.DelayedCasts.runAllPendingNow(caster);
        var shots = ProjectileGameTestSupport.projectilesOf(helper, caster);
        return shots.size() == 1 ? shots.get(0).params().damage() : 0f;
    }

    private static BenderState state(ServerPlayer player) {
        return BenderData.of(player).resolve()
                .orElseThrow(() -> new IllegalStateException("BenderData not attached")).state();
    }

    private static float chiSpent(ServerPlayer player) {
        return BenderState.DEFAULT_MAX_CHI - state(player).chi().get();
    }

    /** Ticks the cooldown down to ready, as BenderCapability#tickPlayer would. */
    private static void clearCooldown(ServerPlayer player) {
        var cooldowns = state(player).cooldowns();
        for (int i = 0; i < 10_000 && !cooldowns.isReady(FIRE_FISTS_ID); i++) cooldowns.tick();
    }
}
