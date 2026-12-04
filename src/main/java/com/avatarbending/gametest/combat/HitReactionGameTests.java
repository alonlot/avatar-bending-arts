package com.avatarbending.gametest.combat;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.CastRules;
import com.avatarbending.config.CombatConfig;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.bending.AirDamage;
import com.avatarbending.core.combat.HitReaction;
import com.avatarbending.core.combat.ReactionPhase;
import com.avatarbending.core.water.WaterDamage;
import com.avatarbending.server.combat.HitReactions;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.AbilityGameTestSupport.FIRE_FISTS_ID;
import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.AbilityGameTestSupport.castResult;
import static com.avatarbending.gametest.AbilityGameTestSupport.newNetworkedServerPlayer;

/**
 * Fight-feel hit reactions (SPEC 1.3), driven through the real damage handler and the public
 * {@link HitReactions} API. Zombies get no free will (so nothing wanders) but keep their physics.
 * Config changes go through the in-memory overrides only and are restored after the batch.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class HitReactionGameTests {
    private static final String BATCH = "HitReactionGameTests";
    /** The in-memory downTicks every test of this batch uses (the override is global and the tests run together). */
    private static final int DOWN = 24;

    private HitReactionGameTests() {}

    @AfterBatch(batch = BATCH)
    public static void restore(ServerLevel level) {
        CombatConfig.overrideDownTicks(null);
        CombatConfig.overridePlayerKnockdowns(null);
        HitReactions.clearAll();
    }

    private static Zombie zombie(GameTestHelper helper, double x, double z) {
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(x, 1.0, z));
        zombie.setPersistenceRequired();
        return zombie;
    }

    private static DamageSource water(GameTestHelper helper) {
        return WaterDamage.source(helper.getLevel(), null, null);
    }

    private static boolean slowed(LivingEntity entity) {
        return entity.getAttribute(Attributes.MOVEMENT_SPEED).getModifiers().stream()
                .anyMatch(m -> HitReactions.SLOW_MODIFIER_NAME.equals(m.getName()));
    }

    private static double horizontal(Vec3 a, Vec3 b) { return Math.hypot(a.x - b.x, a.z - b.z); }

    private static ServerPlayer firePlayer(GameTestHelper helper) {
        ServerPlayer player = newNetworkedServerPlayer(helper);
        BlockPos abs = helper.absolutePos(new BlockPos(2, 1, 2));
        player.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, 0f, 0f);
        BenderState state = BenderData.of(player).resolve().orElseThrow().state();
        state.forceElement(Element.FIRE);
        state.setTier(MasteryTier.NOVICE);
        state.learn(FIRE_FISTS_ID, Element.FIRE, MasteryTier.NOVICE);
        return player;
    }

    // Red if the damage handler stops classifying light bending hits as a flinch, or a flinch
    // wrongly makes the body incapacitated.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 80)
    public static void aLightBendingHitFlinchesAZombieAndNothingElse(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        Zombie z = zombie(helper, 4.5, 6.5);
        helper.assertTrue(z.hurt(water(helper), 3f), "setup: the zombie takes the hit");
        boolean[] sawFlinch = {false};
        helper.onEachTick(() -> {
            ReactionPhase p = HitReactions.phase(z);
            if (p == ReactionPhase.FLINCH) sawFlinch[0] = true;
            helper.assertFalse(HitReactions.isDown(z), "a light hit never knocks down");
            helper.assertFalse(HitReactions.isIncapacitated(z), "a flinch leaves the body able to act");
            helper.assertFalse(slowed(z), "a flinch does not slow the body");
            if (helper.getTick() > 3 && !sawFlinch[0]) helper.fail("the light hit must start a flinch");
            if (sawFlinch[0] && p == ReactionPhase.NONE) helper.succeed();
        });
    }

    // Red if a heavy bending hit stops knocking a zombie down, if it does not stay down for the
    // configured downTicks, or if it never gets up (the slow modifier must be gone afterwards).
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 220)
    public static void aHeavyHitKnocksAZombieDownForDownTicksAndItGetsUp(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        CombatConfig.overrideDownTicks(DOWN); // one value for the whole batch: tests run side by side
        Zombie z = zombie(helper, 2.5, 6.5);
        helper.assertTrue(z.hurt(water(helper), 10f), "setup: the zombie takes the hit");
        long[] downAt = {-1}, getUpAt = {-1};
        boolean[] slowedWhileDown = {false};
        helper.onEachTick(() -> {
            ReactionPhase p = HitReactions.phase(z);
            long t = helper.getTick();
            if (p == ReactionPhase.DOWN) {
                if (downAt[0] < 0) downAt[0] = t;
                slowedWhileDown[0] = slowed(z);
                helper.assertTrue(HitReactions.isDown(z), "isDown while lying");
                helper.assertTrue(HitReactions.isIncapacitated(z), "down is incapacitated");
            }
            if (p == ReactionPhase.GETUP && getUpAt[0] < 0) getUpAt[0] = t;
            if (t > 3 && downAt[0] < 0 && p == ReactionPhase.NONE) helper.fail("a heavy hit must knock the zombie down");
            if (p == ReactionPhase.NONE && getUpAt[0] > 0) {
                helper.assertTrue(slowedWhileDown[0], "the body is slowed while it lies");
                helper.assertFalse(slowed(z), "the slow is removed at get-up");
                long lay = getUpAt[0] - downAt[0];
                helper.assertTrue(lay >= DOWN - 1 && lay <= DOWN + 1, "stays down for downTicks (" + DOWN + "), was " + lay);
                helper.assertFalse(HitReactions.isDown(z), "up again");
                helper.succeed();
            }
        });
    }

    // Red if an air heavy hit does not throw farther than a fire/water heavy hit (SPEC 1.3).
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void anAirKnockdownThrowsFartherThanAWaterOne(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        CombatConfig.overrideDownTicks(DOWN);
        Zombie wet = zombie(helper, 1.5, 3.5);
        Zombie airy = zombie(helper, 1.5, 8.5);
        Vec3 wetStart = wet.position(), airStart = airy.position();
        Vec3 wetFrom = wetStart.subtract(1, 0, 0), airFrom = airStart.subtract(1, 0, 0);
        helper.assertTrue(HitReactions.apply(wet, HitReaction.KNOCKDOWN, wetFrom, Element.WATER), "water knockdown");
        helper.assertTrue(HitReactions.apply(airy, HitReaction.KNOCKDOWN, airFrom, Element.AIR), "air knockdown");
        helper.onEachTick(() -> {
            if (HitReactions.phase(wet) == ReactionPhase.DOWN && HitReactions.phase(airy) == ReactionPhase.DOWN) {
                double dw = horizontal(wet.position(), wetStart), da = horizontal(airy.position(), airStart);
                helper.assertTrue(dw >= 3.0, "a knockdown throws at least 3 blocks, was " + dw);
                helper.assertTrue(da > dw + 1.0, "air throws farther: air " + da + " vs water " + dw);
                helper.assertTrue(wet.getX() > wetStart.x && airy.getX() > airStart.x, "thrown away from the hit");
                helper.succeed();
            }
        });
    }

    // Red if AbilityCaster.canAct stops refusing a knocked-down player, or if the cast stays
    // refused after the get-up.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 260)
    public static void aDownedPlayerCannotCastAndCastsAfterGettingUp(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        CombatConfig.overrideDownTicks(DOWN);
        CombatConfig.overridePlayerKnockdowns(true);
        ServerPlayer player = firePlayer(helper);
        BenderState state = BenderData.of(player).resolve().orElseThrow().state();
        helper.assertTrue(HitReactions.apply(player, HitReaction.KNOCKDOWN, player.position().subtract(0, 0, 1), Element.FIRE),
                "setup: the player is knocked down");
        helper.assertTrue(HitReactions.isDown(player), "isDown right after the hit");
        helper.assertTrue(castResult(player, state, FIRE_FISTS_ID, 0f).refusal() == CastRules.Refusal.CANNOT_ACT,
                "a downed player's cast is refused with CANNOT_ACT");
        helper.onEachTick(() -> {
            if (HitReactions.isIncapacitated(player)) {
                helper.assertTrue(castResult(player, state, FIRE_FISTS_ID, 0f).refusal() == CastRules.Refusal.CANNOT_ACT,
                        "still refused while down or getting up: " + HitReactions.phase(player));
                return;
            }
            helper.assertTrue(castResult(player, state, FIRE_FISTS_ID, 0f).fired(), "the cast works after the get-up");
            helper.succeed();
        });
    }

    // Red if playerKnockdowns=false stops softening a heavy hit on a player to a skid.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void withPlayerKnockdownsOffAHeavyHitOnlySkidsAPlayer(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        CombatConfig.overridePlayerKnockdowns(false);
        ServerPlayer player = firePlayer(helper);
        helper.assertTrue(HitReactions.apply(player, HitReaction.KNOCKDOWN, null, Element.FIRE), "applied");
        helper.assertTrue(HitReactions.phase(player) == ReactionPhase.SKID, "a player only skids, was " + HitReactions.phase(player));
        helper.assertFalse(HitReactions.isIncapacitated(player), "and can still act");
        Zombie z = zombie(helper, 6.5, 6.5);
        helper.assertTrue(HitReactions.apply(z, HitReaction.KNOCKDOWN, null, Element.FIRE), "mobs still fall");
        helper.assertTrue(HitReactions.isDown(z), "the zombie is down");
        helper.succeed();
    }

    // Red if a flinch stops clearing the charge start (the windup would survive the hit).
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void aFlinchClearsAPlayersChargeStart(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer player = firePlayer(helper);
        BenderState state = BenderData.of(player).resolve().orElseThrow().state();
        state.stampChargeStart(FIRE_FISTS_ID, player.server.getTickCount());
        helper.assertTrue(state.chargeStart() != null, "setup: a charge is running");
        helper.assertTrue(HitReactions.apply(player, HitReaction.FLINCH, null, Element.FIRE), "flinch applied");
        helper.assertTrue(state.chargeStart() == null, "the flinch interrupted the windup");
        helper.succeed();
    }

    // Red if a trap lets the body walk, if it ends before its ticks, or if it never breaks out.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void aTrapHoldsTheTargetInPlaceForItsTicks(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        Zombie z = zombie(helper, 6.5, 6.5);
        Vec3 anchor = z.position();
        helper.assertTrue(HitReactions.trap(z, 60), "trap applied");
        long[] endedAt = {-1};
        helper.onEachTick(() -> {
            long t = helper.getTick();
            boolean trapped = HitReactions.isTrapped(z);
            if (trapped) {
                z.setDeltaMovement(0.3, z.getDeltaMovement().y, 0.2); // it tries to run
                helper.assertTrue(HitReactions.isIncapacitated(z), "trapped is incapacitated");
            }
            helper.assertTrue(horizontal(z.position(), anchor) < 0.5, "held in place, moved " + horizontal(z.position(), anchor));
            if (!trapped && endedAt[0] < 0) {
                endedAt[0] = t;
                helper.assertTrue(t >= 59 && t <= 62, "the trap lasts its 60 ticks, ended at " + t);
                helper.assertTrue(HitReactions.phase(z) == ReactionPhase.BREAKOUT, "then the break-out burst");
                helper.assertFalse(HitReactions.isIncapacitated(z), "free during the burst");
                helper.assertFalse(slowed(z), "no slow after the trap");
            }
            if (endedAt[0] > 0 && HitReactions.phase(z) == ReactionPhase.NONE) {
                long burst = t - endedAt[0];
                helper.assertTrue(burst >= 11 && burst <= 13, "the burst lasts 12 ticks, was " + burst);
                helper.succeed();
            }
        });
    }

    // Red if a flinch or skid stacks its push on an ability's own knockback: a zombie given a push
    // by an "ability" must travel as far as one given the same push by a non-bending hit.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 80)
    public static void reactionsDoNotDoubleAnAbilitysKnockback(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        Zombie bent = zombie(helper, 2.5, 3.5);
        Zombie control = zombie(helper, 2.5, 8.5);
        Vec3 bentStart = bent.position(), controlStart = control.position();
        bent.hurt(water(helper), 2f);
        control.hurt(helper.getLevel().damageSources().magic(), 2f);
        // what an ability does right after its hit: gives the body its own push
        bent.setDeltaMovement(0.6, 0.0, 0.0);
        control.setDeltaMovement(0.6, 0.0, 0.0);
        helper.runAfterDelay(30, () -> {
            double db = horizontal(bent.position(), bentStart), dc = horizontal(control.position(), controlStart);
            helper.assertTrue(dc > 0.8, "control: the push moved the body, was " + dc);
            helper.assertTrue(Math.abs(db - dc) <= 0.15 * dc + 0.05,
                    "the reaction must not add to the ability's push: bent " + db + " vs control " + dc);
            helper.succeed();
        });
    }

    // Red if a flinch with no ability push stops moving the body 0.5-1 block back.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 80)
    public static void aFlinchOnItsOwnPushesTheBodyAboutAThirdOfAStep(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        Zombie z = zombie(helper, 6.5, 6.5);
        // let the zombie settle onto the floor first: a body still falling slides farther
        helper.runAfterDelay(4, () -> {
            Vec3 start = z.position();
            helper.assertTrue(z.onGround(), "setup: the zombie stands on the floor");
            helper.assertTrue(HitReactions.apply(z, HitReaction.FLINCH, start.subtract(1, 0, 0), Element.FIRE), "flinch applied");
            helper.runAfterDelay(30, () -> {
                double d = horizontal(z.position(), start);
                helper.assertTrue(d >= 0.5 && d <= 1.0, "flinch pushes 0.5-1 block, was " + d);
                helper.assertTrue(z.getX() > start.x, "pushed away from the hit");
                helper.succeed();
            });
        });
    }

    // Red if a body that takes no knockback is pushed, skidded or thrown by a reaction.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 80)
    public static void aKnockbackImmuneBodyIsNotMovedByReactions(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        Zombie z = zombie(helper, 6.5, 6.5);
        z.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0);
        Vec3 start = z.position();
        helper.assertFalse(HitReactions.apply(z, HitReaction.KNOCKDOWN, start.subtract(1, 0, 0), Element.EARTH),
                "no reaction starts on an immune body");
        z.hurt(water(helper), 3f);
        z.hurt(water(helper), 12f);
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(horizontal(z.position(), start) < 0.2, "not moved, was " + horizontal(z.position(), start));
            helper.assertFalse(HitReactions.isDown(z), "not knocked down");
            helper.succeed();
        });
    }

    // Red if markNext stops forcing the reaction of the next bending hit.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void markNextForcesTheReactionOfTheNextHit(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        Zombie z = zombie(helper, 6.5, 6.5);
        HitReactions.markNext(z, HitReaction.KNOCKDOWN);
        z.hurt(AirDamage.source(helper.getLevel(), null, null), 1f); // alone this is a flinch
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(HitReactions.isDown(z), "the marked knockdown happened, phase " + HitReactions.phase(z));
            helper.succeed();
        });
    }

    // Red if a body that dies while down keeps its state (the map would leak and the slow stay).
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void aBodyThatDiesWhileDownIsForgotten(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        Zombie z = zombie(helper, 6.5, 6.5);
        helper.assertTrue(HitReactions.apply(z, HitReaction.KNOCKDOWN, null, Element.EARTH), "down");
        helper.assertTrue(HitReactions.isDown(z), "is down");
        z.kill();
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(HitReactions.phase(z) == ReactionPhase.NONE, "forgotten after death");
            helper.assertFalse(slowed(z), "the slow is gone");
            helper.succeed();
        });
    }
}
