package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.air.AgilityModel;
import com.avatarbending.core.air.AirCushion;
import com.avatarbending.core.air.AirData;
import com.avatarbending.core.air.AirPassivesHandler;
import com.avatarbending.core.air.Evasion;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Task 8 (Air spec section 2 passives): air cushion, heat regulation, enhanced agility, reed in
 * the wind. Headless players are never added to the level, so the cushion's catcher search is
 * driven through the public {@code tryCatch} seam; everything else goes through the real events.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirPassivesGameTests {

    private AirPassivesGameTests() {}

    @GameTest(template = "empty")
    public static void anAirbenderNeverTakesFallDamage(GameTestHelper helper) {
        ServerPlayer bender = AirTestSupport.networkedPlayer(helper);
        ServerPlayer plain = AirTestSupport.networkedPlayer(helper);
        BenderState state = AirTestSupport.makeAirBender(bender);
        AirTestSupport.makeNonBender(plain);
        state.chi().spend(state.chi().get()); // "at any chi" - even empty

        helper.assertTrue(ForgeHooks.onLivingFall(bender, 40f, 1f) == null,
                "the real LivingFallEvent is cancelled for an airbender with zero chi");
        helper.assertTrue(ForgeHooks.onLivingFall(plain, 40f, 1f) != null, "a non-bender still falls");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theCushionCatchesANearbyFallerOnlyIfChiAllows(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 2, 1, 2, 0f, 0f);
        BenderState state = AirTestSupport.makeAirBender(bender);
        LivingEntity near = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 1, 2));
        LivingEntity far = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(14, 1, 10));
        float chi = state.chi().get();

        helper.assertTrue(AirPassivesHandler.tryCatch(bender, near, 10f), "a nearby fall is caught");
        helper.assertTrue(Math.abs(chi - AirCushion.CATCH_CHI_COST - state.chi().get()) < 1e-4f, "and costs chi");
        helper.assertFalse(AirPassivesHandler.tryCatch(bender, far, 10f), "beyond CATCH_RADIUS nobody is caught");
        helper.assertFalse(AirPassivesHandler.tryCatch(bender, near, 1f), "hops are not falls");

        state.chi().spend(state.chi().get());
        helper.assertFalse(AirPassivesHandler.tryCatch(bender, near, 10f), "no chi, no catch");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void heatRegulationThawsAndBlocksFreezing(GameTestHelper helper) {
        ServerPlayer bender = AirTestSupport.networkedPlayer(helper);
        ServerPlayer plain = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeAirBender(bender);
        AirTestSupport.makeNonBender(plain);
        bender.setTicksFrozen(200);

        AirPassivesHandler.heatTick(bender);

        helper.assertTrue(bender.getTicksFrozen() == 0, "an airbender does not freeze");
        helper.assertFalse(ForgeHooks.onPlayerAttack(bender, bender.damageSources().freeze(), 1f),
                "freezing damage is cancelled for an airbender");
        helper.assertTrue(ForgeHooks.onPlayerAttack(plain, plain.damageSources().freeze(), 1f),
                "and not for anyone else");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void agilityModifiersForAirbendersOnly(GameTestHelper helper) {
        ServerPlayer bender = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeAirBender(bender);
        float vanillaStep = bender.getStepHeight();

        AirPassivesHandler.refreshAgility(bender, true);
        helper.assertTrue(Math.abs(bender.getStepHeight() - vanillaStep - AgilityModel.STEP_HEIGHT_BONUS) < 1e-4,
                "step height +0.5 through Forge's attribute");
        helper.assertTrue(bender.getAttribute(Attributes.MOVEMENT_SPEED)
                .getModifier(AirPassivesHandler.SPEED_MODIFIER_ID) != null, "speed bonus present");

        AirPassivesHandler.refreshAgility(bender, false);
        helper.assertTrue(bender.getAttribute(ForgeMod.STEP_HEIGHT_ADDITION.get())
                .getModifier(AirPassivesHandler.STEP_MODIFIER_ID) == null, "removed when no longer an airbender");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void airbendersJumpHigher(GameTestHelper helper) {
        ServerPlayer bender = AirTestSupport.networkedPlayer(helper);
        ServerPlayer plain = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeAirBender(bender);
        AirTestSupport.makeNonBender(plain);

        MinecraftForge.EVENT_BUS.post(new LivingEvent.LivingJumpEvent(bender));
        MinecraftForge.EVENT_BUS.post(new LivingEvent.LivingJumpEvent(plain));

        double extra = bender.getDeltaMovement().y - plain.getDeltaMovement().y;
        helper.assertTrue(Math.abs(extra - AgilityModel.JUMP_BOOST) < 1e-6, "jump +0.1 (got " + extra + ")");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void reedInTheWindEscalatesAndResetsWhenTheAirbenderAttacks(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeAirBender(bender);
        AirData data = AirTestSupport.airData(bender);
        LivingEntity zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 1, 3));
        long now = helper.getLevel().getGameTime();

        helper.assertTrue(AirPassivesHandler.evade(bender, data, true, now, 0.25f, 0.99f) == Evasion.Outcome.HIT,
                "first swing: 20% whiff, roll 0.25 hits");
        helper.assertTrue(AirPassivesHandler.evade(bender, data, true, now, 0.25f, 0.99f) == Evasion.Outcome.WHIFF,
                "second swing: the same roll now whiffs (35%)");

        MinecraftForge.EVENT_BUS.post(new AttackEntityEvent(bender, zombie));
        helper.assertTrue(data.reedStreak() == 0, "attacking resets the streak");
        helper.assertTrue(AirPassivesHandler.evade(bender, data, true, now, 0.0f, 0.99f) == Evasion.Outcome.HIT,
                "an airbender who just attacked is not a reed");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void reedInTheWindThroughTheRealEventIsNonLethal(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeAirBender(bender);
        LivingEntity zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 1, 3));
        float zombieHealth = zombie.getHealth();

        int whiffed = 0, landed = 0;
        for (int i = 0; i < 60; i++) {
            if (ForgeHooks.onPlayerAttack(bender, bender.damageSources().mobAttack(zombie), 2f)) landed++;
            else whiffed++;
        }

        helper.assertTrue(whiffed > 0, "some swings whiff through the real LivingAttackEvent");
        helper.assertTrue(landed > 0, "never a perfect wall");
        helper.assertTrue(zombie.getHealth() == zombieHealth, "a whiff harms no one (non-lethal)");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aZeroDamageVetoProbeIsNotABlow(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeAirBender(bender);
        AirData data = AirTestSupport.airData(bender);
        LivingEntity zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 1, 3));

        for (int i = 0; i < 40; i++) {
            helper.assertTrue(ForgeHooks.onPlayerAttack(bender, bender.damageSources().mobAttack(zombie), 0f),
                    "a zero-damage probe (fire breath's veto check) is never evaded");
        }
        helper.assertTrue(data.reedStreak() == 0, "probes do not build the reed streak");
        helper.assertTrue(data.combatStartGameTime() < 0, "probes do not start a fight");
        helper.succeed();
    }
}
