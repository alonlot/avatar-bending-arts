package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.air.AgilityModel;
import com.avatarbending.core.air.AirCombat;
import com.avatarbending.core.air.AirCushion;
import com.avatarbending.core.air.AirData;
import com.avatarbending.core.air.AirPassivesHandler;
import com.avatarbending.core.air.Evasion;
import com.avatarbending.core.air.ReedInTheWind;
import com.avatarbending.core.fire.FireDamage;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.function.Consumer;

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

    /**
     * Review fix m11: the blows go through the real {@code hurt} path of a real player, so an
     * evaded blow must leave the airbender unhurt and a landed one must hurt (the old assertion,
     * on the attacker's health, could not fail). A player attacker keeps the damage free of
     * difficulty scaling; PvP is switched on for the test and restored.
     * Break-line: AirPassivesHandler.onAttacked {@code event.setCanceled(true)} on a whiff.
     */
    @GameTest(template = "empty")
    public static void reedInTheWindThroughTheRealEventIsNonLethal(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        var server = helper.getLevel().getServer();
        boolean pvpBefore = server.isPvpAllowed();
        server.setPvpAllowed(true);
        try {
            ServerPlayer bender = AirTestSupport.placedPlayer(helper, 2, 1, 2, 0f, 0f);
            ServerPlayer attacker = AirTestSupport.placedPlayer(helper, 3, 1, 2, 90f, 0f);
            AirTestSupport.makeAirBender(bender);
            AirTestSupport.makeNonBender(attacker);
            // ServerPlayer.spawnInvulnerableTime (SRG f_8921_) counts down only while the player ticks.
            ObfuscationReflectionHelper.setPrivateValue(ServerPlayer.class, bender, 0, "f_8921_");

            int whiffed = 0, landed = 0;
            for (int i = 0; i < 60; i++) {
                bender.setHealth(bender.getMaxHealth());
                bender.invulnerableTime = 0;
                boolean hurt = bender.hurt(bender.damageSources().playerAttack(attacker), 2f);
                if (hurt) {
                    landed++;
                    helper.assertTrue(bender.getHealth() < bender.getMaxHealth(), "a landed blow hurts");
                } else {
                    whiffed++;
                    helper.assertTrue(bender.getHealth() == bender.getMaxHealth(),
                            "an evaded blow leaves the airbender untouched");
                }
            }
            helper.assertTrue(whiffed > 0, "some swings are evaded through the real hurt path");
            helper.assertTrue(landed > 0, "never a perfect wall");
            helper.assertTrue(attacker.getHealth() == attacker.getMaxHealth(),
                    "non-lethal: evading never strikes back");
        } finally {
            server.setPvpAllowed(pvpBefore);
        }
        helper.succeed();
    }

    /**
     * Review fix M1: only a real melee swing is a blow a reed bends away from. Thorns, an
     * explosion, a sonic boom and fire bending all have the attacker as both direct and causing
     * entity, yet none of them may whiff or build the streak.
     * Break-line: AirPassivesHandler.isMelee's damage-type check.
     */
    @GameTest(template = "empty")
    public static void reedOnlyBendsAwayFromRealMelee(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeAirBender(bender);
        AirData data = AirTestSupport.airData(bender);
        LivingEntity zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 1, 3));
        long now = helper.getLevel().getGameTime();
        var sources = bender.damageSources();
        DamageSource[] notMelee = {
                sources.thorns(zombie),
                sources.explosion(zombie, zombie),
                sources.sonicBoom(zombie),
                FireDamage.source(helper.getLevel(), zombie, zombie),
        };
        for (DamageSource source : notMelee) {
            helper.assertFalse(AirPassivesHandler.isMelee(source), source.getMsgId() + " is not a swing");
            for (int i = 0; i < 30; i++) ForgeHooks.onPlayerAttack(bender, source, 2f);
            helper.assertTrue(data.reedStreak() == 0, source.getMsgId() + " must not build the reed streak");
            helper.assertTrue(AirPassivesHandler.evade(bender, data, AirPassivesHandler.isMelee(source), now, 0f, 0.99f)
                    != Evasion.Outcome.WHIFF, source.getMsgId() + " never whiffs, even on the best roll");
        }

        DamageSource swing = sources.mobAttack(zombie);
        helper.assertTrue(AirPassivesHandler.isMelee(swing), "control: a zombie's punch is melee");
        ForgeHooks.onPlayerAttack(bender, swing, 2f);
        helper.assertTrue(data.reedStreak() == 1, "control: the punch builds the streak (got " + data.reedStreak() + ")");
        helper.succeed();
    }

    /**
     * Review fix M2: an arrow (any damage the airbender causes) ends the passive state exactly
     * like a left-click, and the public cast hook does too.
     * Break-line: AirCombat.onDamageCaused -> markAttacked.
     */
    @GameTest(template = "empty")
    public static void shootingAnArrowEndsThePassiveState(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 2, 1, 2, 0f, 0f);
        AirTestSupport.makeAirBender(bender);
        AirData data = AirTestSupport.airData(bender);
        LivingEntity zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 8));
        long now = helper.getLevel().getGameTime();
        data.setReedStreak(3);
        helper.assertTrue(ReedInTheWind.isPassive(data.lastAttackGameTime(), now), "precondition: a passive reed");

        Arrow arrow = new Arrow(helper.getLevel(), bender);
        zombie.hurt(bender.damageSources().arrow(arrow, bender), 0f);
        helper.assertTrue(ReedInTheWind.isPassive(data.lastAttackGameTime(), now), "a zero-damage probe is no attack");

        zombie.hurt(bender.damageSources().arrow(arrow, bender), 2f);
        helper.assertFalse(ReedInTheWind.isPassive(data.lastAttackGameTime(), now), "an arrow hit is an attack");
        helper.assertTrue(data.reedStreak() == 0, "and resets the streak");
        helper.assertTrue(AirPassivesHandler.evade(bender, data, true, now, 0f, 0.99f) != Evasion.Outcome.WHIFF,
                "an archer is not a reed");

        ServerPlayer caster = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeAirBender(caster);
        AirData casterData = AirTestSupport.airData(caster);
        helper.assertTrue(ReedInTheWind.isPassive(casterData.lastAttackGameTime(), now), "precondition: passive");
        AirCombat.markAttacked(caster);
        helper.assertFalse(ReedInTheWind.isPassive(casterData.lastAttackGameTime(), now),
                "the cast hook for air abilities ends the passive state");
        arrow.discard();
        helper.succeed();
    }

    /**
     * Review fix m6: a landing that would deal no damage is not caught and costs no chi.
     * Break-line: tryCatch's AirCushion.wouldHurt guard.
     */
    @GameTest(template = "empty")
    public static void theCushionSpendsNoChiOnHarmlessLandings(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 2, 1, 2, 0f, 0f);
        BenderState state = AirTestSupport.makeAirBender(bender);
        LivingEntity near = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 1, 2));
        float chi = state.chi().get();

        helper.assertFalse(AirPassivesHandler.tryCatch(bender, near, 10f, 0f), "multiplier 0: nothing to cushion");
        helper.assertFalse(AirPassivesHandler.tryCatch(bender, near, 3f), "a 3-block drop deals 0");
        near.addEffect(new MobEffectInstance(MobEffects.JUMP, 200, 2)); // Jump Boost III absorbs 3 blocks
        helper.assertFalse(AirPassivesHandler.tryCatch(bender, near, 5.5f), "Jump Boost absorbs this drop");
        helper.assertTrue(state.chi().get() == chi, "no chi spent on harmless landings");
        helper.assertTrue(AirPassivesHandler.tryCatch(bender, near, 12f), "control: a real fall is caught");
        helper.succeed();
    }

    /**
     * Review fix m7: evasion runs at LOW priority and skips cancelled events, so a blow another
     * handler already vetoed never rolls an evasion or builds the streak.
     * Break-line: {@code priority = EventPriority.LOW} on AirPassivesHandler.onAttacked.
     */
    @GameTest(template = "empty")
    public static void aBlowVetoedEarlierIsNotCountedByTheReed(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeAirBender(bender);
        AirData data = AirTestSupport.airData(bender);
        LivingEntity zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 1, 3));
        Consumer<LivingAttackEvent> veto = e -> {
            if (e.getEntity() == bender) e.setCanceled(true);
        };
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, LivingAttackEvent.class, veto);
        try {
            for (int i = 0; i < 20; i++) ForgeHooks.onPlayerAttack(bender, bender.damageSources().mobAttack(zombie), 2f);
        } finally {
            MinecraftForge.EVENT_BUS.unregister(veto);
        }
        helper.assertTrue(data.reedStreak() == 0, "a vetoed blow is not counted (streak " + data.reedStreak() + ")");
        helper.assertTrue(data.combatStartGameTime() < 0, "nor does it start a fight");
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
