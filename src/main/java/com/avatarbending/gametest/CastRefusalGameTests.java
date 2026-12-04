package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.CastResult;
import com.avatarbending.ability.CastRules;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireSunClock;
import com.avatarbending.core.fire.SolarEclipseSchedule;
import com.avatarbending.network.CBeginChargePacket;
import com.avatarbending.network.CUseAbilityPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.AbilityGameTestSupport.FIRE_FISTS_ID;
import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.AbilityGameTestSupport.cast;
import static com.avatarbending.gametest.AbilityGameTestSupport.castResult;
import static com.avatarbending.gametest.AbilityGameTestSupport.freshFireState;
import static com.avatarbending.gametest.AbilityGameTestSupport.newNetworkedServerPlayer;
import static com.avatarbending.gametest.ProjectileGameTestSupport.projectilesOf;

/**
 * Review fix 1D-5: a dead or dying player and a spectator can neither cast nor begin a charge.
 * Driven through the real entry points: {@code AbilityCaster.tryCast} (via {@link
 * AbilityGameTestSupport#cast}), {@code CBeginChargePacket.begin} and {@code
 * CUseAbilityPacket.release}, with a networked test player (a channel-less connection, see
 * {@link AbilityGameTestSupport#newNetworkedServerPlayer}). "Dead" is health 0 without running the
 * death sequence, which is all {@code isDeadOrDying()} and {@code isAlive()} read; "spectator" is
 * the real game mode.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class CastRefusalGameTests {

    private CastRefusalGameTests() {}

    private static ServerPlayer caster(GameTestHelper helper) {
        ServerPlayer player = newNetworkedServerPlayer(helper);
        BlockPos abs = helper.absolutePos(new BlockPos(2, 1, 2));
        player.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, 0f, 0f);
        BenderState state = BenderData.of(player).resolve().orElseThrow().state();
        state.forceElement(Element.FIRE);
        state.setTier(MasteryTier.NOVICE);
        state.learn(FIRE_FISTS_ID, Element.FIRE, MasteryTier.NOVICE);
        return player;
    }

    private static BenderState stateOf(ServerPlayer player) {
        return BenderData.of(player).resolve().orElseThrow().state();
    }

    // ------------------------------------------------------------------
    // A spectator's cast is refused with nothing spent, no cooldown and no projectile; back in
    // Survival the very same cast is accepted (so it is the game mode that refused it).
    // Red if AbilityCaster.canAct drops its isSpectator clause (the spectator cast fires).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "castrefusal")
    public static void aSpectatorCannotCast(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer player = caster(helper);
        BenderState state = freshFireState();
        float chi = state.chi().get();

        player.gameMode.changeGameModeForPlayer(GameType.SPECTATOR);
        helper.assertTrue(player.isSpectator(), "setup: the player must be a spectator");
        helper.assertFalse(cast(player, state, FIRE_FISTS_ID, 0f), "a spectator's cast must be refused");
        helper.assertTrue(state.chi().get() == chi, "a refused cast must spend no chi");
        helper.assertTrue(state.cooldowns().isReady(FIRE_FISTS_ID), "a refused cast must start no cooldown");
        helper.assertTrue(projectilesOf(helper, player).isEmpty(), "a refused cast must launch nothing");

        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        helper.assertTrue(cast(player, state, FIRE_FISTS_ID, 0f), "control: the same cast works in Survival");
        projectilesOf(helper, player).forEach(p -> p.discard());
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // A dead (health 0) caster's cast is refused with nothing spent; the control is the same
    // player at full health.
    // Red if AbilityCaster.canAct drops its isAlive / isDeadOrDying clauses.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "castrefusal")
    public static void aDeadCasterCannotCast(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer player = caster(helper);
        BenderState state = freshFireState();
        float chi = state.chi().get();

        player.setHealth(0f);
        helper.assertTrue(player.isDeadOrDying(), "setup: the player must be dead or dying");
        helper.assertFalse(cast(player, state, FIRE_FISTS_ID, 0f), "a dead caster's cast must be refused");
        helper.assertTrue(state.chi().get() == chi, "a refused cast must spend no chi");
        helper.assertTrue(state.cooldowns().isReady(FIRE_FISTS_ID), "a refused cast must start no cooldown");
        helper.assertTrue(projectilesOf(helper, player).isEmpty(), "a refused cast must launch nothing");

        player.setHealth(player.getMaxHealth());
        helper.assertTrue(cast(player, state, FIRE_FISTS_ID, 0f), "control: the same cast works when alive");
        projectilesOf(helper, player).forEach(p -> p.discard());
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Fight-feel 1.3: a bender held by an EARTH binding can cast only earth (earth cancels earth). A bound
    // firebender's cast and charge are refused with nothing spent while the trap lasts; once it ends the same
    // cast works.
    // Red if canAct(player, element) lets a bound non-earth bender cast or charge, or never frees it.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "castrefusal", timeoutTicks = 200)
    public static void aFirebenderHeldByAnEarthBindingCannotCastUntilItEnds(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer player = caster(helper);
        BenderState state = freshFireState();
        BenderState own = stateOf(player);
        own.equip(FIRE_FISTS_ID);
        float chi = state.chi().get();

        com.avatarbending.world.earth.EarthBindings.bind(player,
                com.avatarbending.world.earth.EarthBindings.Kind.ROCK_CUFFS, 40, null);
        helper.assertTrue(com.avatarbending.world.earth.EarthBindings.isBound(player), "setup: the bender is bound");
        helper.assertTrue(castResult(player, state, FIRE_FISTS_ID, 0f).refusal() == CastRules.Refusal.CANNOT_ACT,
                "a bound firebender's cast is refused with CANNOT_ACT");
        helper.assertTrue(state.chi().get() == chi, "a refused cast must spend no chi");
        helper.assertTrue(state.cooldowns().isReady(FIRE_FISTS_ID), "a refused cast must start no cooldown");
        helper.assertTrue(projectilesOf(helper, player).isEmpty(), "a refused cast must launch nothing");
        helper.assertFalse(CBeginChargePacket.begin(player, FIRE_FISTS_ID), "a bound firebender cannot start a charge");
        helper.assertTrue(own.chargeStart() == null, "and no charge start is stamped");

        helper.onEachTick(() -> {
            if (com.avatarbending.world.earth.EarthBindings.isBound(player)
                    || com.avatarbending.server.combat.HitReactions.isIncapacitated(player)) {
                helper.assertTrue(castResult(player, state, FIRE_FISTS_ID, 0f).refusal() == CastRules.Refusal.CANNOT_ACT,
                        "still refused while the binding holds");
                return;
            }
            helper.assertTrue(cast(player, state, FIRE_FISTS_ID, 0f), "the cast works once the binding ended");
            projectilesOf(helper, player).forEach(p -> p.discard());
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // Beginning a charge is refused for a spectator and for a dead player (and leaves no start
    // stamped, so a later release has charge 0 and, being refused too, fires nothing); a living
    // player's begin is accepted.
    // Red if CBeginChargePacket.begin drops its AbilityCaster.canAct check: it stamps a start.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "castrefusal")
    public static void aSpectatorOrDeadPlayerCannotBeginACharge(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer player = caster(helper);

        player.gameMode.changeGameModeForPlayer(GameType.SPECTATOR);
        helper.assertFalse(CBeginChargePacket.begin(player, FIRE_FISTS_ID), "a spectator must not begin a charge");
        helper.assertTrue(stateOf(player).chargeStart() == null, "no charge start may be stamped for a spectator");
        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);

        player.setHealth(0f);
        helper.assertFalse(CBeginChargePacket.begin(player, FIRE_FISTS_ID), "a dead player must not begin a charge");
        helper.assertTrue(stateOf(player).chargeStart() == null, "no charge start may be stamped for a dead player");
        helper.assertFalse(CUseAbilityPacket.release(player, FIRE_FISTS_ID, 1f).fired(),
                "and the release of a dead player fires nothing");

        player.setHealth(player.getMaxHealth());
        helper.assertTrue(CBeginChargePacket.begin(player, FIRE_FISTS_ID), "control: a living player may begin");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // A solar eclipse negates fire casts: the real overworld is moved to noon of the scheduled eclipse
    // day (SolarEclipseSchedule via the real FireChiSampler.isEclipseNow, synchronous, time restored in
    // a finally), and a Fire Fists cast is refused with nothing spent, no cooldown and no projectile;
    // on the day after, the same cast is accepted (control: the eclipse refused it, not the setup).
    // Red if AbilityCaster.tryCast drops the eclipse argument of CastRules.check (the cast fires), or
    // CastRules.check stops answering ECLIPSE for a Fire ability.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "castrefusal")
    public static void aSolarEclipseRefusesAFireCastWithNothingSpent(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer player = caster(helper);
        BenderState state = freshFireState();
        float chi = state.chi().get();
        long saved = helper.getLevel().getDayTime();
        try {
            long eclipseNoon = SolarEclipseSchedule.ECLIPSE_DAY_OFFSET * FireSunClock.TICKS_PER_DAY + 6000L;
            helper.getLevel().setDayTime(eclipseNoon);
            helper.assertTrue(com.avatarbending.core.fire.FireChiSampler.isEclipseNow(helper.getLevel()),
                    "setup: the level must be in a solar eclipse");
            helper.assertFalse(cast(player, state, FIRE_FISTS_ID, 0f), "a fire cast during an eclipse must be refused");
            helper.assertTrue(state.chi().get() == chi, "a refused cast must spend no chi");
            helper.assertTrue(state.cooldowns().isReady(FIRE_FISTS_ID), "a refused cast must start no cooldown");
            helper.assertTrue(projectilesOf(helper, player).isEmpty(), "a refused cast must launch nothing");

            helper.getLevel().setDayTime(eclipseNoon + FireSunClock.TICKS_PER_DAY);
            helper.assertTrue(cast(player, state, FIRE_FISTS_ID, 0f), "control: the day after the eclipse the cast works");
            projectilesOf(helper, player).forEach(p -> p.discard());
        } finally {
            helper.getLevel().setDayTime(saved);
        }
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Too little chi: Fire Fists (6 chi) with 3 chi through the real cast path is refused with the
    // reason NOT_ENOUGH_CHI carrying the numbers the message shows (need 6, have 3); nothing is spent,
    // no cooldown starts, nothing launches. The real release handler (the CUseAbilityPacket path)
    // reports the same reason AND sends the throttled action-bar message (the throttle records it).
    // Control: with chi back the same cast fires.
    // Red if AbilityCaster.cast stops reporting NOT_ENOUGH_CHI (a bare refusal), spends chi before
    // refusing, or CUseAbilityPacket.release stops notifying the player.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "castrefusal")
    public static void tooLittleChiIsRefusedWithTheReasonAndNothingSpent(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer player = caster(helper);
        BenderState state = stateOf(player);
        var fists = Abilities.REGISTRY.get(FIRE_FISTS_ID).orElseThrow();
        float cost = fists.chiCost();
        state.chi().spend(state.chi().get() - 3f);
        helper.assertTrue(state.chi().get() == 3f && 3f < cost, "setup: 3 chi against a cost of " + cost);

        CastResult result = castResult(player, state, FIRE_FISTS_ID, 0f);
        helper.assertFalse(result.fired(), "a cast without the chi must not fire");
        helper.assertTrue(result.refusal() == CastRules.Refusal.NOT_ENOUGH_CHI,
                "the reason must be NOT_ENOUGH_CHI, was " + result.refusal());
        helper.assertTrue(result.chiNeeded() == cost && result.chiHave() == 3f,
                "the refusal must carry need " + cost + " / have 3, was " + result.chiNeeded() + " / " + result.chiHave());
        helper.assertTrue(state.chi().get() == 3f, "a refused cast must spend no chi");
        helper.assertTrue(state.cooldowns().isReady(FIRE_FISTS_ID), "a refused cast must start no cooldown");
        helper.assertTrue(projectilesOf(helper, player).isEmpty(), "a refused cast must launch nothing");

        helper.assertFalse(state.refusalThrottle().hasAcquired(), "setup: no message sent yet (AbilityCaster.cast is silent)");
        CUseAbilityPacket.Release released = CUseAbilityPacket.release(player, FIRE_FISTS_ID, 0f);
        helper.assertFalse(released.fired(), "the release handler must refuse too");
        helper.assertTrue(released.result().refusal() == CastRules.Refusal.NOT_ENOUGH_CHI,
                "the release handler must report NOT_ENOUGH_CHI, was " + released.result().refusal());
        helper.assertTrue(state.chi().get() == 3f, "the refused release must spend no chi");
        helper.assertTrue(state.refusalThrottle().hasAcquired(), "the refused release must tell the player (action bar)");

        state.chi().refund(50f);
        helper.assertTrue(castResult(player, state, FIRE_FISTS_ID, 0f).fired(), "control: with the chi the cast fires");
        projectilesOf(helper, player).forEach(p -> p.discard());
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // A second cast inside the cooldown is refused with ON_COOLDOWN and the ticks that remain (8 right
    // after the cast, 5 after three ticks pass); the refused cast spends no chi and launches nothing.
    // Red if AbilityCaster.cast stops reporting ON_COOLDOWN, or reports the full cooldown instead of
    // the remaining ticks.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "castrefusal")
    public static void aSecondCastInsideTheCooldownReportsTheTicksLeft(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer player = caster(helper);
        BenderState state = stateOf(player);
        var fists = Abilities.REGISTRY.get(FIRE_FISTS_ID).orElseThrow();

        helper.assertTrue(castResult(player, state, FIRE_FISTS_ID, 0f).fired(), "setup: the first cast fires");
        projectilesOf(helper, player).forEach(p -> p.discard());
        float chiAfterFirst = state.chi().get();

        CastResult second = castResult(player, state, FIRE_FISTS_ID, 0f);
        helper.assertFalse(second.fired(), "a second cast inside the cooldown must be refused");
        helper.assertTrue(second.refusal() == CastRules.Refusal.ON_COOLDOWN,
                "the reason must be ON_COOLDOWN, was " + second.refusal());
        helper.assertTrue(second.cooldownTicks() == fists.cooldownTicks() && second.cooldownTicks() > 0,
                "right after the cast the whole cooldown remains (" + fists.cooldownTicks() + "), was " + second.cooldownTicks());
        helper.assertTrue(state.chi().get() == chiAfterFirst, "the refused cast must spend no chi");
        helper.assertTrue(projectilesOf(helper, player).isEmpty(), "the refused cast must launch nothing");

        for (int i = 0; i < 3; i++) state.cooldowns().tick();
        CastResult later = castResult(player, state, FIRE_FISTS_ID, 0f);
        helper.assertTrue(later.refusal() == CastRules.Refusal.ON_COOLDOWN
                        && later.cooldownTicks() == fists.cooldownTicks() - 3,
                "after 3 ticks " + (fists.cooldownTicks() - 3) + " remain, was " + later.refusal() + "/" + later.cooldownTicks());

        state.cooldowns().clear();
        helper.assertTrue(castResult(player, state, FIRE_FISTS_ID, 0f).fired(), "control: off cooldown the cast fires");
        projectilesOf(helper, player).forEach(p -> p.discard());
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // User rule: in creative mode bending costs no chi and has no cooldown. A creative caster with 3
    // chi (below the cost) casts Fire Fists twice back to back: both fire, chi stays at 3, and no
    // cooldown is recorded. Control: the same player back in survival is refused for chi again.
    // Red if AbilityCaster.cast spends chi or starts the cooldown for a creative player, or if
    // CastRules still applies the cooldown check to them.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "castrefusal")
    public static void creativeCastsCostNoChiAndHaveNoCooldown(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer player = caster(helper);
        BenderState state = stateOf(player);
        player.gameMode.changeGameModeForPlayer(GameType.CREATIVE);
        state.chi().spend(state.chi().get() - 3f);

        helper.assertTrue(castResult(player, state, FIRE_FISTS_ID, 0f).fired(), "creative: the first cast fires with 3 chi");
        helper.assertTrue(castResult(player, state, FIRE_FISTS_ID, 0f).fired(), "creative: a second cast at once also fires");
        helper.assertTrue(state.chi().get() == 3f, "creative casts must spend no chi, chi is " + state.chi().get());
        helper.assertTrue(state.cooldowns().isReady(FIRE_FISTS_ID), "creative casts must start no cooldown");
        projectilesOf(helper, player).forEach(p -> p.discard());

        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        CastResult survival = castResult(player, state, FIRE_FISTS_ID, 0f);
        helper.assertTrue(survival.refusal() == CastRules.Refusal.NOT_ENOUGH_CHI,
                "control: in survival the same cast is refused for chi, was " + survival.refusal());
        helper.succeed();
    }
}
