package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.air.AirBlast;
import com.avatarbending.ability.air.AirTechnique;
import com.avatarbending.ability.air.AirTuning;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.avatarbending.gametest.AbilityGameTestSupport;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.cast;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.caster;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.constructsOf;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.freshAirState;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.tickChannels;

/**
 * Plan 4B Task 9: Air Blast through the real AbilityCaster - the packet lands on the release clip's
 * strike keyframe (R-AIR-STRIKE), the hold is the thundering gust, the kick leaves the foot, the
 * R-SPIRIT misfire, and the sustained push channel. Casters are detached (yaw 0 faces +Z, feet y = 1,
 * eye y = 2.62); every test names the production line that turns it red.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirBlastGameTests {
    private static final String BATCH = "AirBlastGameTests";

    private AirBlastGameTests() {}

    private static int strike(String id) {
        Abilities.bootstrap();
        return Abilities.ANIMATIONS.strikeTicks(id);
    }

    private static List<AirProjectileConstruct> packets(GameTestHelper helper, ServerPlayer p) {
        return constructsOf(helper, p, AirProjectileConstruct.class);
    }

    // Red if: AirBlast.blast's AirProjectileConstruct.launch(...) statement is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void airBlastLaunchesAPacketThatKnocksBack(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 2, 1, 1, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 8));
        double z0 = husk.getZ();
        BenderState s = freshAirState(MasteryTier.NOVICE, AirBlast.ID);
        helper.assertTrue(cast(p, s, AirBlast.ID, 0f), "a tap with full chi is accepted");
        helper.succeedWhen(() -> helper.assertTrue(husk.getZ() > z0 + 0.3, "the husk is blown back, z " + husk.getZ()));
    }

    // Red if: AirCast.atStrike runs the strike at once (AirStrikes.schedule(player(), 0, strike)).
    @GameTest(template = "empty", batch = BATCH)
    public static void thePacketLeavesOnTheStrikeKeyframeNotOnTheKeyUp(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 2, 1, 1, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.NOVICE, AirBlast.ID);
        int strike = strike(AirBlast.ID);
        helper.assertTrue(strike >= 2, "the release clip strikes after the key-up (fight feel 2.4: 2-4 ticks), was " + strike);
        helper.assertTrue(cast(p, s, AirBlast.ID, 0f), "cast accepted");
        helper.assertTrue(packets(helper, p).isEmpty(), "nothing leaves the fist on the key-up");
        helper.runAfterDelay(strike - 2, () ->
                helper.assertTrue(packets(helper, p).isEmpty(), "still the anticipation just before the strike"));
        helper.runAfterDelay(strike + 2, () -> {
            helper.assertTrue(packets(helper, p).size() == 1, "the packet is in flight right after the strike");
            helper.succeed();
        });
    }

    // Red if: AirBlast.HEAVY_AT is raised above 1 (every hold stays a tap packet).
    @GameTest(template = "empty", batch = BATCH)
    public static void aHeldBlastIsTheThunderingGust(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer tap = caster(helper, 2, 1, 1, 0f, 0f);
        ServerPlayer held = caster(helper, 10, 1, 1, 0f, 0f);
        cast(tap, freshAirState(MasteryTier.NOVICE, AirBlast.ID), AirBlast.ID, 0f);
        cast(held, freshAirState(MasteryTier.NOVICE, AirBlast.ID), AirBlast.ID, 1f);
        helper.succeedWhen(() -> {
            helper.assertTrue(packets(helper, tap).size() == 1 && packets(helper, held).size() == 1, "both in flight");
            var a = packets(helper, tap).get(0).params();
            var b = packets(helper, held).get(0).params();
            helper.assertTrue(a.shape() == AirProjectileConstruct.Shape.PACKET, "a tap is the compressed packet");
            helper.assertTrue(b.shape() == AirProjectileConstruct.Shape.BALL, "a hold is the thundering gust");
            helper.assertTrue(b.damage() > a.damage() && b.knockback() > a.knockback() && b.speed() < a.speed(),
                    "heavier and slower");
        });
    }

    // Red if: AirBlast.kick launches from c.fist() instead of c.foot().
    @GameTest(template = "empty", batch = BATCH)
    public static void theKickLeavesFromTheFoot(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 2, 1, 1, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.NOVICE, AirBlast.ID);
        helper.assertTrue(cast(p, s, AirBlast.KICK, 0f), "the kick is the modifier variant");
        helper.succeedWhen(() -> {
            helper.assertTrue(packets(helper, p).size() == 1, "the kick's packet is in flight");
            AirProjectileConstruct c = packets(helper, p).get(0);
            helper.assertTrue(c.getY() < p.getEyeY() - 0.6, "launched at knee height, not from the fist: y " + c.getY());
        });
    }

    // Red if: AirStrikes.present(...) always returns true (a strike outlives its bender).
    @GameTest(template = "empty", batch = BATCH)
    public static void aBenderWhoIsGoneBeforeTheStrikeThrowsNothing(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 2, 1, 1, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.NOVICE, AirBlast.ID);
        helper.assertTrue(cast(p, s, AirBlast.ID, 0f), "cast accepted");
        p.discard(); // logged out mid-punch
        helper.runAfterDelay(strike(AirBlast.ID) + 3, () -> {
            helper.assertTrue(packets(helper, p).isEmpty(), "no packet from a bender who is gone");
            helper.succeed();
        });
    }

    // Red if: AirTechnique.execute's misfire branch is deleted (the body always runs).
    @GameTest(template = "empty", batch = BATCH)
    public static void anAttachedBendersChargedBlastCanMisfireWithChiSpent(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 2, 1, 1, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.NOVICE, AirBlast.ID);
        AirLinks.addAttachment(p, 100f);
        float chi = s.chi().get();
        boolean cast = AirTechnique.withFixedRoll(0f, () -> AbilityGameTestSupport.cast(p, s, AirBlast.ID, 1f));
        helper.assertTrue(cast, "the cast itself is accepted - R-SPIRIT is never a hard block");
        helper.assertTrue(s.chi().get() < chi, "chi stays spent (weakened and unreliable)");
        int base = AirTuning.of(AirBlast.ID).cooldown();
        helper.assertTrue(s.cooldowns().remaining(AirBlast.ID) >= Math.round(base * 1.2f),
                "and the cooldown is stretched, was " + s.cooldowns().remaining(AirBlast.ID));
        helper.runAfterDelay(strike(AirBlast.ID) + 3, () -> {
            helper.assertTrue(packets(helper, p).isEmpty(), "it misfired: no packet, even after the strike");
            helper.succeed();
        });
    }

    // Red if: AirTechnique.execute sets the cooldown to cooldownTicks() * 2.
    @GameTest(template = "empty", batch = BATCH)
    public static void aCalmBenderNeverMisfiresAndKeepsTheBaseCooldown(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 2, 1, 1, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.NOVICE, AirBlast.ID);
        AirTechnique.withFixedRoll(0f, () -> AbilityGameTestSupport.cast(p, s, AirBlast.ID, 1f));
        int base = AirTuning.of(AirBlast.ID).cooldown();
        helper.assertTrue(s.cooldowns().remaining(AirBlast.ID) == base,
                "base cooldown " + base + ", was " + s.cooldowns().remaining(AirBlast.ID));
        helper.succeedWhen(() -> helper.assertTrue(packets(helper, p).size() == 1, "no attachment, no misfire"));
    }

    // Red if: PushChannel.tick's living-entity loop (Targeting.cone ... AirForce.push) is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void theSustainedPushHoldsAHuskBackAndDrainsChi(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 2, 1, 1, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 4));
        double z0 = husk.getZ();
        BenderState s = freshAirState(MasteryTier.NOVICE, AirBlast.ID);
        helper.assertTrue(cast(p, s, AirBlast.PUSH, 0f), "shift variant");
        float chiAfterCast = s.chi().get();
        helper.onEachTick(() -> tickChannels(p, s, 1));
        helper.succeedWhen(() -> {
            helper.assertTrue(husk.getZ() > z0 + 1.0, "held back and driven away, z " + husk.getZ());
            helper.assertTrue(s.chi().get() < chiAfterCast, "the channel drains chi per tick");
        });
    }

    // Red if: PushChannel.tick's AirWorldEdit.extinguish(...) lines are deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void theSustainedPushBlowsOutTheCampfireAhead(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 40f);
        helper.setBlock(new BlockPos(3, 1, 3), Blocks.CAMPFIRE);
        BenderState s = freshAirState(MasteryTier.NOVICE, AirBlast.ID);
        helper.assertTrue(cast(p, s, AirBlast.PUSH, 0f), "shift variant");
        helper.onEachTick(() -> tickChannels(p, s, 1));
        helper.succeedWhen(() -> helper.assertFalse(helper.getBlockState(new BlockPos(3, 1, 3))
                .getValue(BlockStateProperties.LIT), "the campfire is blown out"));
    }
}
