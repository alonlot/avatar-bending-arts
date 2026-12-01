package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.world.earth.EarthBindings;
import com.avatarbending.world.earth.EarthDamage;
import com.avatarbending.world.earth.EarthScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Plan 3B Task 3: the earth construct's landing, damage type, phantom/deletion rules, shield, bindings, scheduler. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthConstructGameTests {

    private EarthConstructGameTests() {}

    private static EarthBlockConstruct rock(GameTestHelper h, ServerPlayer owner, double x, double y, double z, int life) {
        return EarthBlockConstruct.create(h.getLevel(), EarthEntities.EARTH_BLOCK.get(), owner,
                h.absoluteVec(new Vec3(x, y, z)), Blocks.GRANITE.defaultBlockState(), "avatarbending:earth_fists", life);
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_construct", timeoutTicks = 100)
    public static void earthConstructLandsAsARealBlock(GameTestHelper h) {
        java.util.Set<java.util.UUID> items0 = EarthTestSupport.itemIds(h);
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer owner = EarthTestSupport.caster(h, 2.5, 5, 2.5, 0f, 0f);
        EarthBlockConstruct c = rock(h, owner, 8.5, 9, 8.5, 100);
        c.fall();
        h.runAtTickTime(60, () -> {
            h.assertTrue(c.isRemoved(), "the construct must be gone once it has landed");
            h.assertTrue(EarthTestSupport.at(h, 8, 5, 8).is(Blocks.GRANITE),
                    "the falling rock must resolve into a real granite block on the ground");
            h.assertTrue(EarthTestSupport.newItemsNear(h, items0, new BlockPos(8, 9, 8), new BlockPos(8, 5, 8), new BlockPos(2, 5, 2)) == 0, "landing must not drop anything");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_construct", timeoutTicks = 60)
    public static void earthConstructHitsWithEarthProjectileDamage(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer owner = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 10));
        float start = husk.getHealth();
        EarthBlockConstruct c = rock(h, owner, 8.5, 5.4, 4.5, 60);
        c.damage(4f, 0.5).fly(new Vec3(0, 0, 1.0));
        h.runAtTickTime(20, () -> {
            h.assertTrue(husk.getHealth() < start, "the flying rock must damage the husk in its path");
            DamageSource src = husk.getLastDamageSource();
            h.assertTrue(src != null && src.is(EarthDamage.EARTH_BENDING_PROJECTILE),
                    "a construct in flight deals earth_bending_projectile, got " + (src == null ? null : src.type().msgId()));
            h.assertTrue(src.is(DamageTypeTags.IS_PROJECTILE), "a thrown rock is a projectile");
            h.assertFalse(src.is(DamageTypeTags.IS_FIRE), "earth is not fire");
            h.assertTrue(src.getEntity() == owner, "the bender must be the causing entity");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_construct", timeoutTicks = 100)
    public static void earthConstructPhantomNeverBecomesABlock(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer owner = EarthTestSupport.caster(h, 2.5, 5, 2.5, 0f, 0f);
        EarthBlockConstruct c = rock(h, owner, 8.5, 9, 8.5, 100);
        c.phantom().fall();
        h.runAtTickTime(60, () -> {
            h.assertTrue(c.isRemoved(), "the phantom must crumble on landing");
            h.assertTrue(EarthTestSupport.count(h, Blocks.GRANITE, 5) == 0,
                    "a phantom (degraded) construct must never place a block");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_construct")
    public static void earthConstructPlayerHitDeletesIt(GameTestHelper h) {
        java.util.Set<java.util.UUID> items0 = EarthTestSupport.itemIds(h);
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer owner = EarthTestSupport.caster(h, 2.5, 5, 2.5, 0f, 0f);
        ServerPlayer other = EarthTestSupport.caster(h, 4.5, 5, 2.5, 0f, 0f);
        EarthBlockConstruct c = rock(h, owner, 8.5, 6, 8.5, 100);
        c.platform();
        h.assertTrue(c.isAttackable(), "a player's swing must be able to reach the rock");
        boolean hit = c.hurt(h.getLevel().damageSources().playerAttack(other), 1f);
        h.assertTrue(hit && c.isRemoved(), "a player's blow must delete the construct");
        h.runAtTickTime(5, () -> {
            h.assertTrue(EarthTestSupport.newItemsNear(h, items0, new BlockPos(8, 6, 8), new BlockPos(2, 5, 2), new BlockPos(4, 5, 2)) == 0, "a deleted construct drops nothing");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_construct", timeoutTicks = 60)
    public static void earthConstructExpiryResolvesInPlace(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer owner = EarthTestSupport.caster(h, 2.5, 5, 2.5, 0f, 0f);
        EarthBlockConstruct c = rock(h, owner, 8.5, 7, 8.5, 3);
        c.rise(100, 0);
        h.runAtTickTime(20, () -> {
            h.assertTrue(c.isRemoved(), "the construct must expire");
            h.assertTrue(EarthTestSupport.at(h, 8, 5, 8).is(Blocks.GRANITE),
                    "an expiring construct drops to the ground below it and becomes a block");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_construct", timeoutTicks = 40)
    public static void earthConstructShieldTracksLookAndStopsArrows(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer owner = EarthTestSupport.caster(h, 8.5, 5, 3.5, 0f, 0f);
        EarthBlockConstruct c = rock(h, owner, 8.5, 5, 5.5, 200);
        c.shield();
        h.runAtTickTime(3, () -> {
            Vec3 expected = owner.getEyePosition().add(owner.getLookAngle().scale(1.8));
            h.assertTrue(c.position().add(0, 0.49, 0).distanceTo(expected) < 0.2,
                    "the shield must hover 1.8 blocks along the owner's look, at " + c.position());
            ServerLevel level = h.getLevel();
            Arrow arrow = new Arrow(level, c.getX(), c.getY() + 0.5, c.getZ());
            level.addFreshEntity(arrow);
            h.runAtTickTime(6, () -> {
                h.assertTrue(arrow.isRemoved(), "a projectile entering the rock shield must be stopped");
                h.succeed();
            });
        });
    }

    /** A rising rock climbs ~0.25 blocks per tick of its rise, eased out (fast first, then caught). */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_construct", timeoutTicks = 40)
    public static void earthConstructRisesEasedOutAlongItsFace(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer owner = EarthTestSupport.caster(h, 2.5, 5, 2.5, 0f, 0f);
        EarthBlockConstruct c = rock(h, owner, 8.5, 5, 8.5, 100);
        double y0 = c.getY();
        c.rise(16, 0);
        double[] y = new double[4];
        h.runAtTickTime(3, () -> y[0] = c.getY());
        h.runAtTickTime(4, () -> y[1] = c.getY());
        h.runAtTickTime(12, () -> y[2] = c.getY());
        h.runAtTickTime(13, () -> {
            y[3] = c.getY();
            double early = y[1] - y[0];
            double late = y[3] - y[2];
            h.assertTrue(late > 0, "still rising at tick 13 of 16");
            h.assertTrue(early > 2 * late, "the lift must be fastest at the start (eased out): early step "
                    + early + ", late step " + late);
            h.assertTrue(y[3] - y0 > 2.5 && y[3] - y0 < 4.1, "16 rise ticks lift the rock up to 4 blocks, at tick 13: "
                    + (y[3] - y0));
            h.succeed();
        });
    }

    /** Compression chunks glide into their target and merge: never a block, never left behind. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_construct", timeoutTicks = 60)
    public static void earthConstructConvergingChunkMergesWithoutABlock(GameTestHelper h) {
        java.util.Set<java.util.UUID> items0 = EarthTestSupport.itemIds(h);
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer owner = EarthTestSupport.caster(h, 2.5, 5, 2.5, 0f, 0f);
        EarthBlockConstruct c = rock(h, owner, 4.5, 5, 4.5, 100);
        c.converge(h.absoluteVec(new Vec3(8.5, 7.5, 8.5)), 6, 0.4f);
        h.assertFalse(c.resolves(), "a compression chunk never becomes a block");
        h.assertTrue(Math.abs(c.renderScale() - 0.4f) < 1e-4, "a chunk is drawn small");
        h.runAtTickTime(4, () -> h.assertFalse(c.isRemoved(), "the chunk is still on its way"));
        h.runAtTickTime(20, () -> {
            h.assertTrue(c.isRemoved(), "the chunk must merge (vanish) once it arrives");
            h.assertTrue(EarthTestSupport.count(h, Blocks.GRANITE, 5) == 0
                    && EarthTestSupport.count(h, Blocks.GRANITE, 7) == 0, "merging places nothing");
            h.assertTrue(EarthTestSupport.newItemsNear(h, items0, new BlockPos(4, 5, 4), new BlockPos(8, 7, 8), new BlockPos(2, 5, 2)) == 0, "merging drops nothing");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_construct", timeoutTicks = 60)
    public static void earthBindingAnchorsAndExpires(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer owner = EarthTestSupport.caster(h, 2.5, 5, 2.5, 0f, 0f);
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 8));
        h.runAtTickTime(2, () -> {
            double ax = husk.getX();
            double az = husk.getZ();
            EarthBindings.bind(husk, EarthBindings.Kind.ROCK_CUFFS, 20, owner);
            MobEffectInstance slow = husk.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
            h.assertTrue(slow != null && slow.getAmplifier() >= 6, "a binding must immobilise (slowness >= 6)");
            husk.teleportTo(ax + 2.0, husk.getY(), az);
            h.runAtTickTime(5, () -> {
                h.assertTrue(Math.abs(husk.getX() - ax) < 0.4 && Math.abs(husk.getZ() - az) < 0.4,
                        "a bound entity must be snapped back to its anchor");
                h.runAtTickTime(30, () -> {
                    h.assertFalse(EarthBindings.isBound(husk), "the binding must expire");
                    h.assertFalse(husk.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "expiry removes the slowness");
                    h.succeed();
                });
            });
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_construct", timeoutTicks = 40)
    public static void earthSchedulerRunsTasksLater(GameTestHelper h) {
        boolean[] ran = {false};
        EarthScheduler.schedule(h.getLevel(), 10, () -> ran[0] = true);
        h.runAtTickTime(4, () -> h.assertFalse(ran[0], "a task must not run before its delay"));
        h.runAtTickTime(15, () -> {
            h.assertTrue(ran[0], "a scheduled task must run after its delay");
            h.succeed();
        });
    }
}
