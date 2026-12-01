package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.CastResult;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthEquipmentRules;
import com.avatarbending.entity.earth.MetalWarFanEntity;
import com.avatarbending.entity.earth.SurveyorsChainsEntity;
import com.avatarbending.registry.EarthItems;
import com.avatarbending.server.AbilityCaster;
import com.avatarbending.world.earth.EarthCastGate;
import com.avatarbending.world.earth.SurveyorsChains;
import com.avatarbending.world.earth.WristShieldFormation;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * Plan 3D Task 5: the thrown and defensive kit (earth spec 6), batch {@code earth_kit}. Everything
 * goes through the real paths: the items' {@code use}, the projectiles' own flight and hit
 * detection, the earth cast gate ({@code AbilityCaster.cast}), vanilla shield blocking, and the
 * formation's LivingHurtEvent handler. Players that must be FOUND in the level (a projectile's
 * target, the shield-wall members the handler queries) are networked players added with
 * {@code ServerLevel.addNewPlayer} and removed at the end (the BadgermoleGameTests pattern); the
 * fan throwers stay detached (they never take damage); the chains' thrower is networked because a
 * throw puts the chains on cooldown, which is sent to the client. Throws that do not need a target go up into the
 * open sky, so nothing crosses into a neighbouring test's structure.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthThrownKitGameTests {
    private static final String BATCH = "earth_kit";
    private static final String EARTH_FISTS = "avatarbending:earth_fists";

    private EarthThrownKitGameTests() {}

    // ------------------------------------------------------------------ helpers

    private static ServerPlayer inLevel(GameTestHelper helper, List<ServerPlayer> spawned, double x, double z, float yaw) {
        ServerPlayer player = EarthEquipmentTestSupport.networked(helper, x, 1, z, yaw, 0f);
        player.setYHeadRot(yaw);
        player.setOnGround(true);
        helper.getLevel().addNewPlayer(player);
        spawned.add(player);
        return player;
    }

    private static Runnable cleanup(GameTestHelper helper, List<ServerPlayer> spawned) {
        return () -> {
            for (ServerPlayer p : spawned) {
                if (!p.isRemoved()) helper.getLevel().removePlayerImmediately(p, Entity.RemovalReason.DISCARDED);
            }
        };
    }

    /**
     * Runs {@code body}; if it fails, removes the in-level players first. A failed GameTest stops
     * running its scheduled tasks, and a player left in the level would wander into later batches
     * (NPC tests target the nearest player).
     */
    private static Runnable guarded(Runnable cleanup, Runnable body) {
        return () -> {
            try {
                body.run();
            } catch (RuntimeException | Error e) {
                cleanup.run();
                throw e;
            }
        };
    }

    private static AABB area(GameTestHelper helper) {
        return new AABB(helper.absolutePos(BlockPos.ZERO), helper.absolutePos(new BlockPos(16, 24, 12))).inflate(2.0);
    }

    private static <T extends Entity> List<T> found(GameTestHelper helper, Class<T> type) {
        return helper.getLevel().getEntitiesOfClass(type, area(helper));
    }

    private static boolean droppedItem(GameTestHelper helper, Item item) {
        return found(helper, ItemEntity.class).stream().anyMatch(e -> e.getItem().is(item));
    }

    /** A projectile hit with no living shooter: no difficulty scaling, and it comes from {@code from}. */
    private static DamageSource arrowFrom(GameTestHelper helper, Vec3 from) {
        Arrow arrow = new Arrow(helper.getLevel(), from.x, from.y, from.z);
        return helper.getLevel().damageSources().arrow(arrow, null);
    }

    /** Health lost by {@code victim} to one hit, starting from full health and no hurt cooldown. */
    private static float damageTaken(LivingEntity victim, DamageSource source, float amount) {
        victim.setHealth(victim.getMaxHealth());
        victim.invulnerableTime = 0;
        victim.hurt(source, amount);
        return victim.getMaxHealth() - victim.getHealth();
    }

    /** Raises a wrist shield in the off hand through the item's own use. */
    private static void raise(GameTestHelper helper, ServerPlayer p) {
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(EarthItems.WRIST_SHIELD.get()));
        EarthItems.WRIST_SHIELD.get().use(helper.getLevel(), p, InteractionHand.OFF_HAND);
    }

    // ------------------------------------------------------------------ metal war fan

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void warFanStrikesAndReturnsToTheThrowersHand(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer thrower = EarthEquipmentTestSupport.detached(helper, 4.5, 1, 1.5, 0f, 0f);
        thrower.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(EarthItems.METAL_WAR_FAN.get()));
        Villager target = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(4, 1, 6));
        float health = target.getHealth();

        EarthItems.METAL_WAR_FAN.get().use(helper.getLevel(), thrower, InteractionHand.MAIN_HAND);
        helper.assertTrue(thrower.getMainHandItem().isEmpty(), "the fan leaves the hand when thrown");
        helper.assertTrue(found(helper, MetalWarFanEntity.class).size() == 1, "one fan is in flight");

        helper.succeedWhen(() -> {
            helper.assertTrue(Math.abs(health - target.getHealth() - MetalWarFanEntity.DAMAGE) < 0.01f,
                    "the fan must cut the villager for " + MetalWarFanEntity.DAMAGE + " (health " + target.getHealth() + ")");
            helper.assertTrue(found(helper, MetalWarFanEntity.class).isEmpty(), "the fan is no longer in flight");
            helper.assertTrue(thrower.getMainHandItem().is(EarthItems.METAL_WAR_FAN.get()),
                    "the fan must come back into the thrower's hand");
            helper.assertFalse(droppedItem(helper, EarthItems.METAL_WAR_FAN.get()), "caught, not dropped");
        });
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 120)
    public static void aMissedFanFliesOutTurnsAndIsCaught(GameTestHelper helper) {
        ServerPlayer thrower = EarthEquipmentTestSupport.detached(helper, 8.5, 1, 6.5, 0f, -75f);
        thrower.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(EarthItems.METAL_WAR_FAN.get()));
        EarthItems.METAL_WAR_FAN.get().use(helper.getLevel(), thrower, InteractionHand.MAIN_HAND);
        MetalWarFanEntity fan = found(helper, MetalWarFanEntity.class).get(0);
        double[] farthest = {0};
        boolean[] turned = {false};
        helper.onEachTick(() -> {
            if (fan.isRemoved()) return;
            farthest[0] = Math.max(farthest[0], fan.position().distanceTo(thrower.getEyePosition()));
            turned[0] |= fan.isReturning();
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(fan.isRemoved(), "the fan is caught");
            helper.assertTrue(turned[0], "it turned back");
            helper.assertTrue(farthest[0] > 12.0, "it really flew out before turning (" + farthest[0] + " blocks)");
            helper.assertTrue(thrower.getInventory().contains(new ItemStack(EarthItems.METAL_WAR_FAN.get())),
                    "and it is back in the thrower's inventory");
        });
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 40)
    public static void aFanWithNoThrowerLeftFallsAsAnItem(GameTestHelper helper) {
        ServerPlayer thrower = EarthEquipmentTestSupport.detached(helper, 8.5, 1, 6.5, 0f, -80f);
        MetalWarFanEntity fan = new MetalWarFanEntity(helper.getLevel(), thrower);
        fan.setItem(new ItemStack(EarthItems.METAL_WAR_FAN.get()));
        fan.shootFromRotation(thrower, -80f, 0f, 0f, 0.5f, 0f);
        helper.getLevel().addFreshEntity(fan);
        thrower.discard();
        helper.succeedWhen(() -> {
            helper.assertTrue(fan.isRemoved(), "a fan whose thrower is gone stops flying");
            helper.assertTrue(droppedItem(helper, EarthItems.METAL_WAR_FAN.get()), "and drops as an item");
        });
    }

    // ------------------------------------------------------------------ surveyors' chains

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 260)
    public static void thrownChainsBindAnEarthbenderWhoCannotBendUntilTheyWearOff(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        List<ServerPlayer> spawned = new ArrayList<>();
        Runnable cleanup = cleanup(helper, spawned);
        helper.runAtTickTime(255, cleanup);
        ServerPlayer daiLi = EarthEquipmentTestSupport.networked(helper, 4.5, 1, 1.5, 0f, 0f);
        daiLi.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(EarthItems.SURVEYORS_CHAINS.get(), 2));
        ServerPlayer bender = inLevel(helper, spawned, 4.5, 6.5, 180f);
        BenderState state = EarthTestSupport.earthbender(bender, MasteryTier.NOVICE, "earth_fists");
        guarded(cleanup, () -> {
            helper.assertFalse(SurveyorsChains.inhibited(bender), "not bound before the chains land");
            EarthItems.SURVEYORS_CHAINS.get().use(helper.getLevel(), daiLi, InteractionHand.MAIN_HAND);
            helper.assertTrue(daiLi.getMainHandItem().getCount() == 1, "one set of chains leaves the sleeve");
        }).run();

        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(SurveyorsChains.inhibited(bender), "the chains must strike and bind the bender"))
                .thenExecute(guarded(cleanup, () -> {
                    MobEffectInstance slow = bender.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
                    helper.assertTrue(slow != null && slow.getAmplifier() == 1, "bound: Slowness II");
                    helper.assertTrue(found(helper, SurveyorsChainsEntity.class).isEmpty(), "the chains stop flying");
                    helper.assertTrue(droppedItem(helper, EarthItems.SURVEYORS_CHAINS.get()), "and drop where they land");
                    state.equip(EARTH_FISTS);
                    float chi = state.chi().get();
                    CastResult cast = AbilityCaster.cast(bender, state, EARTH_FISTS, 0f);
                    helper.assertFalse(cast.fired(), "a bound earthbender cannot earthbend");
                    helper.assertTrue(EarthCastGate.INHIBITED_KEY.equals(cast.gateKey()), "the refusal names the chains");
                    helper.assertTrue(state.chi().get() == chi, "the refused cast spends nothing");
                }))
                .thenIdle(SurveyorsChains.INHIBIT_TICKS)
                .thenExecute(guarded(cleanup, () -> {
                    helper.assertFalse(SurveyorsChains.inhibited(bender), "the binding wears off after five seconds");
                    helper.assertTrue(SurveyorsChains.remainingTicks(bender) == 0, "nothing of it is left");
                    cleanup.run();
                }))
                .thenSucceed();
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void thrownChainsWrapAndSlowAMob(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer daiLi = EarthEquipmentTestSupport.networked(helper, 4.5, 1, 1.5, 0f, 0f);
        daiLi.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(EarthItems.SURVEYORS_CHAINS.get()));
        Villager target = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(4, 1, 5));
        float health = target.getHealth();
        EarthItems.SURVEYORS_CHAINS.get().use(helper.getLevel(), daiLi, InteractionHand.MAIN_HAND);
        helper.succeedWhen(() -> {
            MobEffectInstance slow = target.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
            helper.assertTrue(slow != null && slow.getAmplifier() == 1, "thrown chains must wrap the villager: Slowness II");
            helper.assertTrue(health - target.getHealth() > 0f, "with a light blow");
            helper.assertTrue(droppedItem(helper, EarthItems.SURVEYORS_CHAINS.get()), "the chains drop where they land");
        });
    }

    // ------------------------------------------------------------------ wrist shields

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 40)
    public static void aRaisedWristShieldBlocksAFrontalShot(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        List<ServerPlayer> spawned = new ArrayList<>();
        Runnable cleanup = cleanup(helper, spawned);
        try {
            ServerPlayer warrior = inLevel(helper, spawned, 4.5, 4.5, 0f);
            helper.assertTrue(new ItemStack(EarthItems.WRIST_SHIELD.get()).canPerformAction(ToolActions.SHIELD_BLOCK),
                    "a wrist shield blocks like a shield");
            raise(helper, warrior);
            helper.assertTrue(WristShieldFormation.shieldRaised(warrior), "using it raises it");
            for (int i = 0; i < 6; i++) warrior.doTick();                // vanilla's 5-tick raise
            helper.assertTrue(warrior.isBlocking(), "held up, it blocks");

            Vec3 front = warrior.position().add(0, 1.2, 3);
            Vec3 back = warrior.position().add(0, 1.2, -3);
            int wear = warrior.getOffhandItem().getDamageValue();
            helper.assertTrue(damageTaken(warrior, arrowFrom(helper, front), 4f) == 0f, "a shot from the front is blocked");
            helper.assertTrue(warrior.getOffhandItem().getDamageValue() > wear, "the shield takes the wear");
            helper.assertTrue(damageTaken(warrior, arrowFrom(helper, back), 4f) == 4f,
                    "a shot from behind is not (one shield is no wall)");
        } finally {
            cleanup.run();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 40)
    public static void twoRaisedWristShieldsHalveProjectilesForTheUnit(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        List<ServerPlayer> spawned = new ArrayList<>();
        Runnable cleanup = cleanup(helper, spawned);
        try {
            ServerPlayer left = inLevel(helper, spawned, 4.5, 6.5, 0f);
            ServerPlayer right = inLevel(helper, spawned, 5.5, 6.5, 0f);
            ServerPlayer behind = inLevel(helper, spawned, 5.0, 5.5, 0f);
            ServerPlayer far = inLevel(helper, spawned, 12.5, 2.5, 0f);
            raise(helper, left);
            raise(helper, right);
            // A shot from behind the unit (so no shield blocks it the vanilla way) at the man in the
            // middle: the wall covers the whole unit, not only its frontal arc.
            Vec3 rear = behind.position().add(0, 1.2, -4);

            float covered = damageTaken(behind, arrowFrom(helper, rear), 4f);
            helper.assertTrue(covered == 4f * EarthEquipmentRules.FORMATION_FACTOR,
                    "two raised shields halve a projectile for the man tucked behind them (took " + covered + ")");
            helper.assertTrue(damageTaken(left, arrowFrom(helper, left.position().add(0, 1.2, -4)), 4f) == 2f,
                    "the shield bearers themselves are covered too");
            helper.assertTrue(damageTaken(behind, helper.getLevel().damageSources().generic(), 4f) == 4f,
                    "the wall stops projectiles, not a blow");
            helper.assertTrue(damageTaken(far, arrowFrom(helper, far.position().add(0, 1.2, -4)), 4f) == 4f,
                    "a player away from the wall is not covered");

            right.stopUsingItem();
            helper.assertTrue(damageTaken(behind, arrowFrom(helper, rear), 4f) == 4f, "one raised shield is not a formation");
            helper.assertTrue(WristShieldFormation.formationFactor(behind, List.of(left, right, behind), true) == 1f,
                    "the production factor agrees");
        } finally {
            cleanup.run();
        }
        helper.succeed();
    }
}
