package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.air.AirChannels;
import com.avatarbending.ability.air.YangchenSuffocation;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.gametest.AbilityGameTestSupport;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.cast;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.caster;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.freshAirState;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.tickChannels;

/**
 * Plan 4B Task 25 (ruling R-SUFFOCATE): Yangchen's suffocation through the real AbilityCaster - a
 * MASTER-only STREAM channel that seizes on the strike keyframe, dazes, never harms (a one-heart
 * husk survives a full hold), costs heavy attachment, and lets go when sight or range is lost.
 * Casters are detached (yaw 0 faces +Z, feet y = 1, eye y = 2.62) and the channel is driven
 * tick by tick; every test names the production line that turns it red.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class YangchenSuffocationGameTests {
    private static final String BATCH = "YangchenSuffocationGameTests";
    private static final String ID = YangchenSuffocation.ID;

    private YangchenSuffocationGameTests() {}

    private static int strike() {
        Abilities.bootstrap();
        return Abilities.ANIMATIONS.strikeTicks(ID);
    }

    private static boolean holding(ServerPlayer p) { return AirChannels.isRunning(p, ID); }

    // Red if: YangchenSuffocation.daze gains a damage line (e.g. t.hurt(t.damageSources().magic(), 1f)), which
    // also turns YangchenSuffocationDefinitionTest.theSourceNeverHarms red; and red if HoldChannel.tick's
    // `if (held % PULSE_TICKS == 0) daze(t);` is deleted (no daze).
    @GameTest(template = "empty", batch = BATCH)
    public static void itDazesButNeverHarmsEvenAOneHeartTargetThroughAFullHold(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 5));
        husk.setHealth(1f);
        BenderState s = freshAirState(MasteryTier.MASTER, ID);
        float before = AirLinks.attachment(p);
        helper.assertTrue(cast(p, s, ID, 1f), "a master may use it");
        int full = strike() + YangchenSuffocation.holdTicks(1f);
        tickChannels(p, s, full - 3);
        helper.assertTrue(holding(p), "still held near the end of a full hold (no early chi-out)");
        helper.assertTrue(husk.hasEffect(MobEffects.CONFUSION) && husk.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)
                && husk.hasEffect(MobEffects.WEAKNESS), "dazed: nausea, slowness, weakness");
        tickChannels(p, s, 10);
        helper.assertFalse(holding(p), "the hold ran its full length and ended");
        helper.assertTrue(husk.isAlive() && husk.getHealth() == 1f,
                "R-SUFFOCATE: never kills, no damage at all; health " + husk.getHealth());
        helper.assertFalse(husk.hasEffect(MobEffects.POISON) || husk.hasEffect(MobEffects.WITHER)
                || husk.hasEffect(MobEffects.HARM), "no harmful effect");
        helper.assertTrue(husk.getAirSupply() == husk.getMaxAirSupply(), "the breath bar is untouched");
        helper.assertTrue(AirLinks.attachment(p) >= before + YangchenSuffocation.ATTACHMENT_COST - 1e-3f,
                "heavy attachment cost");
        helper.succeed();
    }

    // Red if: HoldChannel.tick's seize waits for nothing (the `if (age < strikeAge) return true;` line is deleted).
    @GameTest(template = "empty", batch = BATCH)
    public static void theTargetIsSeizedOnTheStrikeKeyframe(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 5));
        BenderState s = freshAirState(MasteryTier.MASTER, ID);
        int strike = strike();
        helper.assertTrue(strike >= 2, "the palm cups before it closes, strike " + strike);
        helper.assertTrue(cast(p, s, ID, 0f), "cast accepted");
        tickChannels(p, s, strike - 1);
        helper.assertFalse(husk.hasEffect(MobEffects.CONFUSION), "nothing seized during the anticipation");
        tickChannels(p, s, 1);
        helper.assertTrue(husk.hasEffect(MobEffects.CONFUSION), "seized and dazed on the strike");
        helper.succeed();
    }

    // Red if: HoldChannel.tick's `|| !p.hasLineOfSight(t)` is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void theHoldBreaksWhenSightIsLost(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 6));
        BenderState s = freshAirState(MasteryTier.MASTER, ID);
        helper.assertTrue(cast(p, s, ID, 1f), "cast accepted");
        tickChannels(p, s, strike() + 5);
        helper.assertTrue(holding(p), "held while in sight");
        for (int y = 1; y <= 3; y++) helper.setBlock(new BlockPos(3, y, 3), Blocks.STONE);
        tickChannels(p, s, 2);
        helper.assertFalse(holding(p), "a wall between them breaks the hold");
        helper.succeed();
    }

    // Red if: HoldChannel.tick's `|| t.distanceTo(p) > range + HOLD_SLACK` is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void theHoldBreaksWhenTheTargetIsOutOfRange(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 5));
        BenderState s = freshAirState(MasteryTier.MASTER, ID);
        helper.assertTrue(cast(p, s, ID, 1f), "cast accepted");
        tickChannels(p, s, strike() + 5);
        helper.assertTrue(holding(p), "held in range");
        Vec3 far = husk.position().add(0, 0, YangchenSuffocation.RANGE + YangchenSuffocation.HOLD_SLACK + 4);
        husk.teleportTo(far.x, far.y, far.z);
        tickChannels(p, s, 2);
        helper.assertFalse(holding(p), "out of range: the hold breaks");
        helper.succeed();
    }

    // Red if: YangchenSuffocation.stagger's `m.setTarget(null);` is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void aHeldMobCannotKeepATarget(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        Mob husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 5));
        BenderState s = freshAirState(MasteryTier.MASTER, ID);
        helper.assertTrue(cast(p, s, ID, 1f), "cast accepted");
        tickChannels(p, s, strike() + 3);
        husk.setTarget(p);
        tickChannels(p, s, 1);
        helper.assertTrue(husk.getTarget() == null, "a dazed mob loses its target every held tick");
        helper.succeed();
    }

    // Red if: YangchenSuffocation.daze's BLINDNESS line (what stops a sprint starting) or stagger's
    // `t.setSprinting(false)` is deleted; red on any damage line in daze.
    @GameTest(template = "empty", batch = BATCH)
    public static void aDazedPlayerCannotSprintAndIsNeverHarmed(GameTestHelper helper) {
        ServerPlayer victim = AbilityGameTestSupport.newNetworkedServerPlayer(helper); // onEffectAdded writes to the connection
        victim.setHealth(1f);
        victim.setSprinting(true);
        YangchenSuffocation.daze(victim);
        helper.assertFalse(victim.isSprinting(), "the sprint breaks");
        helper.assertTrue(victim.hasEffect(MobEffects.BLINDNESS), "vision dims; a sprint cannot start");
        helper.assertTrue(victim.hasEffect(MobEffects.CONFUSION) && victim.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)
                && victim.hasEffect(MobEffects.WEAKNESS), "dazed: nausea, slowness, weakness");
        helper.assertTrue(victim.isAlive() && victim.getHealth() == 1f, "never harmed; health " + victim.getHealth());
        helper.succeed();
    }

    // Red if: the yangchen_suffocation row in AirTuning.ROSTER is set to ADEPT.
    @GameTest(template = "empty", batch = BATCH)
    public static void onlyTheAnointedMayUseIt(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        helper.assertFalse(cast(p, freshAirState(MasteryTier.ADEPT, ID), ID, 0f), "MASTER only");
        helper.succeed();
    }

    // Red if: YangchenSuffocation.hold's AirLinks.addAttachment(...) line is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void aHoldOnNothingLetsGoButStillWeighsOnTheSpirit(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.MASTER, ID);
        float before = AirLinks.attachment(p);
        helper.assertTrue(cast(p, s, ID, 0f), "cast accepted");
        tickChannels(p, s, strike() + 1);
        helper.assertFalse(holding(p), "nothing in sight on the strike: the palm closes on nothing");
        helper.assertTrue(AirLinks.attachment(p) >= before + YangchenSuffocation.ATTACHMENT_COST - 1e-3f,
                "even the attempt costs attachment");
        helper.succeed();
    }
}
