package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.air.AirTechnique;
import com.avatarbending.ability.air.AirTuning;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.air.SpiritualAwareness;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Plan 4B Task 2: the AirTechnique cast wrapper on a real server player - creative never gets the
 * stretched cooldown (drift E5), offensive casts end the passive state (4A AirCombat) and calm ones
 * do not, and a charged cast under heavy attachment misfires without running its body (R-SPIRIT).
 * Techniques are executed directly (no family is registered before Task 9).
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirTechniqueGameTests {
    private AirTechniqueGameTests() {}

    private static void run(ServerPlayer player, BenderState state, String id, float charge, AtomicBoolean ran) {
        AirTechnique t = new AirTechnique(AirTuning.of(id), c -> ran.set(true));
        t.execute(new AbilityContext(player, state, charge, new ResourceLocation(id)));
    }

    // Break-line: AirTechnique.execute `if (!player.getAbilities().instabuild)` guard removed.
    @GameTest(template = "empty", batch = "AirTechniqueGameTests")
    public static void creativeCastsSetNoCooldownAndSurvivalCastsDo(GameTestHelper helper) {
        ServerPlayer creative = AirTestSupport.networkedPlayer(helper);
        ServerPlayer survival = AirTestSupport.networkedPlayer(helper);
        BenderState cs = AirTestSupport.makeAirBender(creative);
        BenderState ss = AirTestSupport.makeAirBender(survival);
        creative.getAbilities().instabuild = true;
        String id = "avatarbending:air_bomb";
        AtomicBoolean ran = new AtomicBoolean();
        run(creative, cs, id, 0f, ran);
        helper.assertTrue(ran.get(), "the body ran");
        helper.assertTrue(cs.cooldowns().isReady(id), "creative: no cooldown");
        run(survival, ss, id, 0f, new AtomicBoolean());
        helper.assertTrue(ss.cooldowns().remaining(id) >= AirTuning.of(id).cooldown(),
                "survival: at least the base cooldown");
        helper.succeed();
    }

    // Break-line: AirTechnique.execute `if (offensive()) AirLinks.markAttacked(player);` removed.
    @GameTest(template = "empty", batch = "AirTechniqueGameTests")
    public static void offensiveCastsEndThePassiveStateAndCalmOnesDoNot(GameTestHelper helper) {
        ServerPlayer striker = AirTestSupport.networkedPlayer(helper);
        ServerPlayer runner = AirTestSupport.networkedPlayer(helper);
        BenderState a = AirTestSupport.makeAirBender(striker);
        BenderState b = AirTestSupport.makeAirBender(runner);
        long now = helper.getLevel().getGameTime();
        run(striker, a, "avatarbending:air_blast", 0f, new AtomicBoolean());
        run(runner, b, "avatarbending:wind_run", 0f, new AtomicBoolean());
        helper.assertTrue(AirTestSupport.airData(striker).lastAttackGameTime() == now, "an air blast is an attack");
        helper.assertTrue(AirTestSupport.airData(runner).lastAttackGameTime() < now, "wind run is not");
        helper.succeed();
    }

    // Break-line: AirTechnique.execute `if (AirCastGate.misfires(...))` branch body skipped (body always runs).
    @GameTest(template = "empty", batch = "AirTechniqueGameTests")
    public static void aChargedCastUnderHeavyAttachmentMisfiresAndATapNever(GameTestHelper helper) {
        ServerPlayer player = AirTestSupport.networkedPlayer(helper);
        BenderState state = AirTestSupport.makeAirBender(player);
        AirTestSupport.airData(player).state().setAttachment(100f);
        String id = "avatarbending:air_blast";
        AtomicBoolean charged = new AtomicBoolean();
        AtomicBoolean tap = new AtomicBoolean();
        AirTechnique.withFixedRoll(0f, () -> {
            run(player, state, id, 1f, charged);
            run(player, state, id, 0f, tap);
            return true;
        });
        helper.assertTrue(SpiritualAwareness.misfires(100f, 1f, 0f), "precondition: the band misfires at roll 0");
        helper.assertFalse(charged.get(), "a full charge at worst attachment misfires");
        helper.assertTrue(tap.get(), "only charged casts misfire");
        helper.assertTrue(!state.cooldowns().isReady(id), "a misfire keeps the cooldown spent");
        helper.succeed();
    }
}
