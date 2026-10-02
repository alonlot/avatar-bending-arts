package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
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
}
