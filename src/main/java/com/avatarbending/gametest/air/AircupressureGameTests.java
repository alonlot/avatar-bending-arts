package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.air.Aircupressure;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.air.AirProjectileConstruct;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.cast;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.caster;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.constructsOf;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.freshAirState;

/**
 * Plan 4B Task 18: Aircupressure through the real AbilityCaster - a tap's burst of three bullets
 * strikes three pressure points on one husk in a row and locks it briefly while doing only a little
 * damage, the first bullet leaves on the strike keyframe (R-AIR-STRIKE), and the catch swallows a
 * rival's bullet and pays chi for it while leaving the bender's own currents and a rival's air ball
 * alone. Casters are detached (yaw 0 faces +Z, feet y = 1, eye y = 2.62); every test names the
 * production line that turns it red.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AircupressureGameTests {
    private static final String BATCH = "AircupressureGameTests";
    private static final ResourceLocation ACU = new ResourceLocation(AvatarBending.MODID, "aircupressure");

    private AircupressureGameTests() {}

    private static int strike(String id) {
        Abilities.bootstrap();
        return Abilities.ANIMATIONS.strikeTicks(id);
    }

    private static boolean locked(LivingEntity e) {
        MobEffectInstance slow = e.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        return slow != null && slow.getAmplifier() >= 6;
    }

    // Red if: in AirProjectileConstruct.strike, the BULLET branch `AirDamage.bulletSource(...)` (damage type tagged
    // minecraft:bypasses_cooldown) becomes AirDamage.source(...) (the 2nd and 3rd bullets bounce off the hurt
    // cooldown: no third point, no lock).
    @GameTest(template = "empty", batch = BATCH)
    public static void aTapsBurstOfThreeLocksTheBodyBriefly(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 1, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(7, 1, 6));
        float before = husk.getHealth();
        helper.assertTrue(cast(p, freshAirState(MasteryTier.ADEPT, Aircupressure.ID), Aircupressure.ID, 0f), "a tap is accepted");
        helper.succeedWhen(() -> {
            helper.assertTrue(locked(husk), "three pressure points in a row lock the body");
            helper.assertTrue(husk.hasEffect(MobEffects.WEAKNESS), "and weaken the arm");
            helper.assertTrue(husk.isAlive() && husk.getHealth() >= before - 4.6f, "never more than its small damage");
        });
    }

    // Red if: in Aircupressure.burst, `c.strikeTicks() + k * BURST_GAP` becomes `k * BURST_GAP` (the first flick leaves at once).
    @GameTest(template = "empty", batch = BATCH)
    public static void theFirstBulletLeavesOnTheStrikeKeyframe(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 1, 0f, 0f);
        int strike = strike(Aircupressure.ID);
        helper.assertTrue(strike >= 3, "the twirl has an anticipation to see, " + strike);
        cast(p, freshAirState(MasteryTier.ADEPT, Aircupressure.ID), Aircupressure.ID, 0f);
        helper.runAfterDelay(strike - 1, () ->
                helper.assertTrue(constructsOf(helper, p, AirProjectileConstruct.class).isEmpty(), "nothing before the strike"));
        helper.runAfterDelay(strike + 1, () -> {
            var out = constructsOf(helper, p, AirProjectileConstruct.class);
            helper.assertTrue(!out.isEmpty() && out.get(0).params().shape() == AirProjectileConstruct.Shape.BULLET,
                    "a bullet in flight after it");
            helper.succeed();
        });
    }

    // Red if: in Aircupressure.catchBullets, `c.state().chi().refund(CATCH_REFUND * caught);` is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void theCatchSwallowsARivalsBulletAndRefundsChi(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 1, 0f, 0f);
        ServerPlayer rival = caster(helper, 7, 1, 10, 180f, 0f);
        AirProjectileConstruct incoming = AirProjectileConstruct.launch(rival, ACU, p.getEyePosition().add(0, 0, 2.5),
                AirProjectileConstruct.Params.builder(new Vec3(0, 0, -1)).speed(0.05).range(8)
                        .shape(AirProjectileConstruct.Shape.BULLET).build());
        BenderState s = freshAirState(MasteryTier.ADEPT, Aircupressure.ID);
        float before = s.chi().get();
        helper.assertTrue(cast(p, s, Aircupressure.CATCH, 0f), "modifier variant");
        helper.succeedWhen(() -> {
            helper.assertFalse(incoming.isAlive(), "caught");
            helper.assertTrue(s.chi().get() > before - 3f, "the caught air pays more than the catch cost (3 spent, 4 back)");
        });
    }

    // Red if: Aircupressure.catchNow's filter drops `&& catchable(b.params().shape())` (the palm swallows a whole air ball).
    @GameTest(template = "empty", batch = BATCH)
    public static void theCatchLeavesItsOwnBulletAndARivalsBallAlone(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 1, 0f, 0f);
        ServerPlayer rival = caster(helper, 7, 1, 10, 180f, 0f);
        AirProjectileConstruct ball = AirProjectileConstruct.launch(rival, ACU, p.getEyePosition().add(0.5, 0, 2.5),
                AirProjectileConstruct.Params.builder(new Vec3(0, 0, -1)).speed(0.02).range(8)
                        .shape(AirProjectileConstruct.Shape.BALL).build());
        AirProjectileConstruct own = AirProjectileConstruct.launch(p, ACU, p.getEyePosition().add(-0.5, 0, 2.5),
                AirProjectileConstruct.Params.builder(new Vec3(0, 0, 1)).speed(0.02).range(8)
                        .shape(AirProjectileConstruct.Shape.BULLET).build());
        int strike = strike(Aircupressure.CATCH);
        cast(p, freshAirState(MasteryTier.ADEPT, Aircupressure.ID), Aircupressure.CATCH, 0f);
        helper.runAfterDelay(strike + 7, () -> {
            helper.assertTrue(ball.isAlive(), "a palm does not swallow an air ball");
            helper.assertTrue(own.isAlive(), "nor the bender's own bullet");
            helper.succeed();
        });
    }
}
