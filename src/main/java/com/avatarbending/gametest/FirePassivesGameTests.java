package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.avatarbending.core.fire.BreathOfFireHandler;
import com.avatarbending.core.fire.FireChiSampler;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.AbilityGameTestSupport.newDetachedServerPlayer;
import static com.avatarbending.gametest.AbilityGameTestSupport.spawnCaster;

/**
 * Plan 1D Tasks 3-5: headless checks of the fire passives that need a level - Breath of Fire,
 * the chi regeneration wiring, FireDamage.scale and Fan the Flame. Players are the harness's
 * detached ServerPlayers; each handler is driven through its REAL production entry point (the
 * same method the Forge bus calls), with a hand-built {@link TickEvent.PlayerTickEvent}.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class FirePassivesGameTests {

    private FirePassivesGameTests() {}

    private static ServerPlayer playerWithElement(GameTestHelper helper, Element element) {
        ServerPlayer player = newDetachedServerPlayer(helper);
        BenderData.of(player).resolve().orElseThrow().state().forceElement(element);
        return player;
    }

    private static TickEvent.PlayerTickEvent endTick(ServerPlayer player) {
        return new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player);
    }

    // ------------------------------------------------------------------
    // Task 3: Breath of Fire
    // ------------------------------------------------------------------

    /** Goes red if resistFreezing does not clear the freeze counter for a firebender. */
    @GameTest(template = "empty")
    public static void breathOfFireClearsFreezingForAFirebender(GameTestHelper helper) {
        ServerPlayer firebender = playerWithElement(helper, Element.FIRE);
        firebender.setTicksFrozen(120);

        helper.assertTrue(BreathOfFireHandler.isActive(firebender),
                "an awakened firebender has Breath of Fire");
        BreathOfFireHandler.resistFreezing(endTick(firebender));

        helper.assertTrue(firebender.getTicksFrozen() == 0,
                "a firebender's freeze ticks must be cleared (was 120, now "
                        + firebender.getTicksFrozen() + ")");
        helper.succeed();
    }

    /** Goes red if the passive is applied to everyone, not only firebenders. */
    @GameTest(template = "empty")
    public static void breathOfFireDoesNotProtectOtherElementsOrNonBenders(GameTestHelper helper) {
        ServerPlayer water = playerWithElement(helper, Element.WATER);
        ServerPlayer plain = playerWithElement(helper, Element.NONE);
        water.setTicksFrozen(120);
        plain.setTicksFrozen(120);

        helper.assertFalse(BreathOfFireHandler.isActive(water), "a waterbender is not warmed");
        helper.assertFalse(BreathOfFireHandler.isActive(plain), "a non-bender is not warmed");
        BreathOfFireHandler.resistFreezing(endTick(water));
        BreathOfFireHandler.resistFreezing(endTick(plain));

        helper.assertTrue(water.getTicksFrozen() == 120, "a waterbender still freezes");
        helper.assertTrue(plain.getTicksFrozen() == 120, "a non-bender still freezes");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Task 4: fire chi conditions wired into BenderCapability.tickPlayer
    // ------------------------------------------------------------------

    /**
     * A firebender regenerates ten ticks' worth of chi, scaled by FireChiSampler's multiplier, on a
     * sample tick - and nothing on the ticks in between. Goes red if tickPlayer still applies the
     * flat {@code tick(0.25, 1.0)} to fire, or if the 10-tick throttle is lost. (tickCount stays off
     * multiples of 20 so BenderCapability's periodic client sync, which needs a connection, is
     * not triggered.)
     */
    @GameTest(template = "empty")
    public static void firebenderChiRegeneratesThroughTheFireConditionsOnSampleTicks(GameTestHelper helper) {
        ServerPlayer player = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        var state = BenderData.of(player).resolve().orElseThrow().state();
        state.forceElement(Element.FIRE);

        state.chi().setAbsolute(10f);
        player.tickCount = 11; // not a sample tick
        BenderCapability.tickPlayer(endTick(player));
        helper.assertTrue(state.chi().get() == 10f,
                "no chi may regenerate between samples (got " + state.chi().get() + ")");

        float multiplier = FireChiSampler.multiplierFor(player);
        helper.assertTrue(multiplier > 0f,
                "setup: the test world must not be in a solar eclipse (multiplier " + multiplier + ")");
        player.tickCount = 10; // a sample tick
        BenderCapability.tickPlayer(endTick(player));
        float expected = 10f + FireChiSampler.BASE_REGEN_PER_TICK * 10 * multiplier;
        helper.assertTrue(Math.abs(state.chi().get() - expected) < 0.01f,
                "a sample tick must regenerate 10 ticks of base regen x the fire multiplier (expected "
                        + expected + ", got " + state.chi().get() + ")");
        helper.succeed();
    }

    /** Other elements keep the flat per-tick rate - Task 4 must not change them. */
    @GameTest(template = "empty")
    public static void otherElementsKeepTheFlatPerTickChiRegeneration(GameTestHelper helper) {
        ServerPlayer player = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        var state = BenderData.of(player).resolve().orElseThrow().state();
        state.forceElement(Element.WATER);
        state.chi().setAbsolute(10f);
        player.tickCount = 11;
        BenderCapability.tickPlayer(endTick(player));
        helper.assertTrue(Math.abs(state.chi().get() - 10.25f) < 0.001f,
                "a non-fire bender regenerates 0.25 chi on every tick (got " + state.chi().get() + ")");
        helper.succeed();
    }
}
