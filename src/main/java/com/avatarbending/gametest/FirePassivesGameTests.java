package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.avatarbending.core.fire.BreathOfFireHandler;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.AbilityGameTestSupport.newDetachedServerPlayer;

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
}
