package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.earth.SandSpoutCharge;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.entity.earth.SandSpoutConstruct;
import com.avatarbending.registry.EarthItems;
import com.avatarbending.world.earth.EarthDamage;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Plan 3B Task 15: Sand Spout (#11) through the real AbilityCaster. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class SandSpoutGameTests {

    private SandSpoutGameTests() {}

    /**
     * LANE_RULES "position-independent GameTests": plots sit under natural terrain wherever the batch
     * lands, so every test walls its arena in (barrier walls on the four sides above the ground and a
     * barrier roof at the top of the template, so falling sand/gravel and water from the terrain cannot
     * enter) and removes any stray mob that wandered in, before it builds anything.
     */
    private static void isolate(GameTestHelper h) {
        h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.Entity.class, EarthTestSupport.arena(h),
                e -> !(e instanceof net.minecraft.world.entity.player.Player)).forEach(net.minecraft.world.entity.Entity::discard);
        int top = EarthTestSupport.SIZE_Y - 1;
        for (int x = 0; x < EarthTestSupport.SIZE_X; x++) {
            for (int z = 0; z < EarthTestSupport.SIZE_Z; z++) {
                boolean side = x == 0 || z == 0 || x == EarthTestSupport.SIZE_X - 1 || z == EarthTestSupport.SIZE_Z - 1;
                for (int y = 5; y <= top; y++) {
                    if (side || y == top) h.setBlock(x, y, z, Blocks.BARRIER);
                }
            }
        }
    }

    private static ServerPlayer sandbender(GameTestHelper h, double x, double y, double z, float yaw, float pitch) {
        ServerPlayer caster = EarthTestSupport.caster(h, x, y, z, yaw, pitch);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "sand_spout");
        return caster;
    }

    private static List<SandSpoutConstruct> spouts(GameTestHelper h) {
        return EarthTestSupport.entities(h, SandSpoutConstruct.class);
    }

    /** L, looking level at a creature on sand: the spout rises under it, throws it up and disorients it. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "sand_spout", timeoutTicks = 40)
    public static void sandSpoutLiftsAndDisorients(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.SAND, 4);
        isolate(h);
        ServerPlayer caster = sandbender(h, 8.5, 5, 2.5, 0f, 0f);
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 8));
        h.runAtTickTime(2, () -> {
            h.assertTrue(EarthTestSupport.cast(caster, "sand_spout", 0f), "the cast must be accepted");
            List<SandSpoutConstruct> made = spouts(h);
            h.assertTrue(made.size() == 1 && !made.get(0).ridden(), "one unridden spout");
            h.assertTrue(made.get(0).distanceTo(husk) < 1.0, "the spout rises under the husk");
            h.runAtTickTime(12, () -> {
                h.assertTrue(h.relativeVec(husk.position()).y > 5.5,
                        "the sand spout must lift the target, y=" + h.relativeVec(husk.position()).y);
                h.assertTrue(husk.hasEffect(MobEffects.CONFUSION), "and disorient it");
                h.assertTrue(EarthTestSupport.count(h, Blocks.SAND, 4) == 256, "a spout is not a world edit");
                h.succeed();
            });
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "sand_spout")
    public static void sandSpoutNeedsSand(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        isolate(h);
        ServerPlayer caster = sandbender(h, 8.5, 5, 2.5, 0f, 0f);
        h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 8));
        EarthTestSupport.cast(caster, "sand_spout", 0f);
        EarthTestSupport.state(caster).cooldowns().clear();
        EarthTestSupport.cast(caster, "sand_spout", 1f);
        h.assertTrue(spouts(h).isEmpty(), "no sand, no spout");
        h.assertTrue(caster.getVehicle() == null, "nothing to ride");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "sand_spout", timeoutTicks = 60)
    public static void sandSpoutIsRiddenOverSand(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.SAND, 4);
        isolate(h);
        ServerPlayer caster = sandbender(h, 8.5, 5, 2.5, 0f, 0f);

        EarthTestSupport.cast(caster, "sand_spout", 1f); // a full hold: 7 blocks, the ride stays under the sealed roof

        h.assertTrue(caster.getVehicle() instanceof SandSpoutConstruct, "a held Sand Spout is ridden");
        SandSpoutConstruct spout = (SandSpoutConstruct) caster.getVehicle();
        h.runAtTickTime(25, () -> {
            h.assertTrue(spout.height() >= 5f, "a full hold is a clearly tall spout (>= 5 blocks), height " + spout.height());
            h.assertTrue(h.relativeVec(caster.position()).y > 9.0,
                    "the spout carries its bender up, y=" + h.relativeVec(caster.position()).y);
            h.succeed();
        });
    }

    /** The ridden spout carries its bender along their look and slumps the moment it leaves sand. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "sand_spout", timeoutTicks = 120)
    public static void sandSpoutCollapsesOffSand(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        isolate(h);
        for (int x = 0; x < EarthTestSupport.SIZE_X; x++) {
            for (int z = 0; z <= 7; z++) h.setBlock(x, 4, z, Blocks.SAND);
        }
        ServerPlayer caster = sandbender(h, 8.5, 5, 2.5, 0f, 0f);
        double startZ = caster.getZ();

        EarthTestSupport.cast(caster, "sand_spout", 0.4f);

        h.assertTrue(caster.getVehicle() instanceof SandSpoutConstruct, "ridden");
        SandSpoutConstruct spout = (SandSpoutConstruct) caster.getVehicle();
        h.runAtTickTime(100, () -> {
            h.assertTrue(spout.isRemoved(), "off the sand the spout is gone");
            h.assertTrue(caster.getVehicle() == null, "and its bender set down");
            h.assertTrue(spout.getZ() - startZ > 4.0, "it travelled along the look first, " + (spout.getZ() - startZ));
            h.assertTrue(h.relativeVec(spout.position()).z < 9.5, "it never travelled far past the sand's edge");
            h.succeed();
        });
    }

    /** A short hold is still a spout worth riding: at least four blocks, grown in under a second. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "sand_spout", timeoutTicks = 40)
    public static void sandSpoutShortHoldStillStandsFourBlocks(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.SAND, 4);
        isolate(h);
        ServerPlayer caster = sandbender(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.cast(caster, "sand_spout", 0.36f);
        SandSpoutConstruct spout = (SandSpoutConstruct) caster.getVehicle();
        h.assertTrue(spout != null, "ridden");
        h.runAtTickTime(25, () -> {
            h.assertTrue(spout.height() >= 4f, "height " + spout.height());
            h.succeed();
        });
    }

    /** The ride carries its bender forward along their level look, over sand, at a pace a viewer notices. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "sand_spout", timeoutTicks = 80)
    public static void sandSpoutCarriesTheRiderAlongTheLook(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.SAND, 4);
        isolate(h);
        ServerPlayer caster = sandbender(h, 8.5, 5, 1.5, 0f, 0f);
        double startZ = caster.getZ();
        double startX = caster.getX();
        EarthTestSupport.cast(caster, "sand_spout", 1f);
        SandSpoutConstruct spout = (SandSpoutConstruct) caster.getVehicle();
        h.assertTrue(spout != null, "ridden");
        h.runAtTickTime(30, () -> {
            double sec = (30 - 1) / 20.0;
            double ahead = caster.getZ() - startZ;
            h.assertTrue(ahead >= 2.5 * sec, "carried forward at a pace a viewer notices: " + ahead + " blocks in " + sec + " s");
            h.assertTrue(Math.abs(caster.getX() - startX) < 0.01, "straight along the look, dx=" + (caster.getX() - startX));
            h.assertTrue(Math.abs(caster.getZ() - spout.getZ()) < 0.01 && caster.getVehicle() == spout, "rider and column move as one");
            h.assertTrue(!spout.slumping(), "over sand it keeps going");
            h.succeed();
        });
    }

    /**
     * Leaving sand starts a slump: the column sinks with the rider standing on it the whole way,
     * the rider is set down on the ground unhurt, and is never above the spout without a spout.
     */
    @GameTest(template = EarthTestSupport.ARENA, batch = "sand_spout", timeoutTicks = 160)
    public static void sandSpoutSlumpSetsTheRiderDownSafely(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        isolate(h);
        for (int x = 0; x < EarthTestSupport.SIZE_X; x++) {
            for (int z = 0; z <= 7; z++) h.setBlock(x, 4, z, Blocks.SAND);
        }
        ServerPlayer caster = sandbender(h, 8.5, 5, 2.5, 0f, 0f);
        float health = caster.getHealth();
        EarthTestSupport.cast(caster, "sand_spout", 1f);
        SandSpoutConstruct spout = (SandSpoutConstruct) caster.getVehicle();
        h.assertTrue(spout != null, "ridden");
        float[] tallest = {0f};
        int[] slumpTicks = {0};
        boolean[] lowered = {false};
        float[] last = {-1f};
        for (int t = 2; t <= 150; t++) {
            h.runAtTickTime(t, () -> {
                double feet = h.relativeVec(caster.position()).y;
                if (!spout.isRemoved()) {
                    tallest[0] = Math.max(tallest[0], spout.height());
                    h.assertTrue(caster.getVehicle() == spout, "the rider stays on the column until it has sunk (tick " + h.getTick() + ")");
                    h.assertTrue(feet <= h.relativeVec(spout.position()).y + spout.height() + 0.5,
                            "never above the spout's top, feet " + feet + " top " + (h.relativeVec(spout.position()).y + spout.height()));
                    if (spout.slumping()) {
                        slumpTicks[0]++;
                        if (last[0] >= 0f && spout.height() < last[0]) lowered[0] = true;
                        last[0] = spout.height();
                        h.assertTrue(caster.fallDistance == 0f, "no fall accrues on the sinking column");
                    }
                } else {
                    h.assertTrue(caster.getVehicle() == null, "set down");
                    h.assertTrue(feet <= 5.4, "set down on the ground, not in the air: feet " + feet);
                    h.assertTrue(caster.fallDistance == 0f, "fallDistance " + caster.fallDistance);
                    h.assertTrue(caster.getHealth() == health, "no damage");
                }
            });
        }
        h.runAtTickTime(150, () -> {
            h.assertTrue(spout.isRemoved(), "the spout is gone");
            h.assertTrue(tallest[0] >= 5f, "it stood tall first: " + tallest[0]);
            h.assertTrue(slumpTicks[0] >= 8 && lowered[0], "it visibly sank with the rider on it: " + slumpTicks[0] + " ticks");
            h.succeed();
        });
    }

    /** Stepping off a tall spout mid-air: the column sinks away and the bender floats down unhurt. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "sand_spout", timeoutTicks = 60)
    public static void sandSpoutDismountMidAirIsSoft(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.SAND, 4);
        isolate(h);
        ServerPlayer caster = sandbender(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.cast(caster, "sand_spout", 1f);
        SandSpoutConstruct spout = (SandSpoutConstruct) caster.getVehicle();
        h.assertTrue(spout != null, "ridden");
        h.runAtTickTime(20, () -> {
            h.assertTrue(spout.height() >= 5f, "tall");
            caster.stopRiding();
            h.assertTrue(spout.slumping(), "the column sinks when its rider steps off");
            h.assertTrue(caster.hasEffect(MobEffects.SLOW_FALLING), "and the bender floats down");
            h.assertTrue(caster.fallDistance == 0f, "with no fall counted");
            h.succeed();
        });
    }

    /** Si Wong sandbender goggles keep the sand out of a player's eyes (earth spec 5): lifted, not disoriented. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "sand_spout", timeoutTicks = 20)
    public static void sandSpoutGogglesKeepTheSandOut(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.SAND, 4);
        isolate(h);
        ServerPlayer caster = sandbender(h, 8.5, 5, 2.5, 0f, 0f);
        h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 8));
        EarthTestSupport.cast(caster, "sand_spout", 0f);
        SandSpoutConstruct spout = spouts(h).get(0);
        ServerPlayer bare = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 0f);
        ServerPlayer goggled = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 0f);
        goggled.setItemSlot(EquipmentSlot.HEAD, new ItemStack(EarthItems.SI_WONG_SANDBENDER_HELMET.get()));

        spout.catchCreature(h.getLevel(), bare);
        spout.catchCreature(h.getLevel(), goggled);

        h.assertTrue(bare.hasEffect(MobEffects.CONFUSION), "sand in the eyes disorients");
        h.assertFalse(goggled.hasEffect(MobEffects.CONFUSION), "the Si Wong head wrap and goggles keep it out");
        h.assertTrue(goggled.getDeltaMovement().y > 0.3, "the goggled player is still lifted");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "sand_spout")
    public static void sandCompactionFirmsTheFooting(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.SAND, 4);
        isolate(h);
        ServerPlayer caster = sandbender(h, 8.5, 5, 8.5, 0f, 90f);

        EarthTestSupport.cast(caster, "sand_spout_compaction", 0f);

        h.assertTrue(EarthTestSupport.count(h, Blocks.SANDSTONE, 4) == 9, "the 3x3 underfoot compacts into sandstone");
        h.assertTrue(EarthTestSupport.count(h, Blocks.SANDSTONE, 3) == 0, "only the top layer");
        h.assertTrue(EarthTestSupport.entities(h, EarthBlockConstruct.class).isEmpty(), "footing throws nothing");
        h.succeed();
    }

    /**
     * LB-2: looking level at a creature, compaction pulls the sand in front of the feet and hurls it hard.
     * Position-independent: the plot's chunks are held loaded (the cast waits for them to settle), every
     * step runs off one tick counter, and the item count looks only inside this test's own volume.
     */
    @GameTest(template = EarthTestSupport.ARENA, batch = "sand_spout", timeoutTicks = 90)
    public static void sandCompactionThrowsAHardenedProjectile(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.SAND, 4);
        isolate(h);
        com.avatarbending.gametest.AbilityGameTestSupport.holdPlotChunksLoaded(h);
        int settle = com.avatarbending.gametest.AbilityGameTestSupport.PLOT_HELD_SETTLE_TICKS;
        int[] n = {0};
        Object[] st = new Object[3]; // caster, husk, rock
        float[] start = {0f};
        h.onEachTick(() -> {
            int t = ++n[0];
            if (t == settle) {
                ServerPlayer caster = sandbender(h, 8.5, 5, 2.5, 0f, 0f);
                LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 10));
                st[0] = caster;
                st[1] = husk;
                start[0] = husk.getHealth();
                EarthTestSupport.cast(caster, "sand_spout_compaction", 0f);
                h.assertTrue(EarthTestSupport.at(h, 8, 4, 3).isAir(), "the sand in front of the feet is pulled out");
                List<EarthBlockConstruct> rocks = EarthTestSupport.entities(h, EarthBlockConstruct.class);
                h.assertTrue(rocks.size() == 1 && rocks.get(0).carried().is(Blocks.SAND), "the loose sand is held and squeezed");
                st[2] = rocks.get(0);
            } else if (t == settle + 13) {
                EarthBlockConstruct rock = (EarthBlockConstruct) st[2];
                h.assertTrue(rock.carried().is(Blocks.SANDSTONE),
                        "on the push beat it has been compacted into sandstone, is " + rock.carried());
            } else if (t == settle + 40) {
                LivingEntity husk = (LivingEntity) st[1];
                h.assertTrue(husk.getHealth() < start[0], "the compacted sand hits hard");
                h.assertTrue(husk.getLastDamageSource() != null
                        && husk.getLastDamageSource().is(EarthDamage.EARTH_BENDING_PROJECTILE), "earth projectile damage");
                h.assertTrue(EarthTestSupport.itemsInsidePlot(h) == 0, "nothing drops");
                h.succeed();
            }
        });
    }

    /** The plan's case: the aimed sand of a wall is pulled out of the wall face. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "sand_spout", timeoutTicks = 20)
    public static void sandCompactionPullsTheAimedSand(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        isolate(h);
        for (int x = 6; x <= 10; x++) {
            for (int y = 5; y <= 8; y++) h.setBlock(x, y, 6, Blocks.SAND);
        }
        ServerPlayer caster = sandbender(h, 8.5, 5, 3.5, 0f, 0f);
        EarthTestSupport.cast(caster, "sand_spout_compaction", 0f);
        h.assertTrue(EarthTestSupport.at(h, 8, 6, 6).isAir(), "the aimed sand is pulled out of the wall");
        h.assertTrue(EarthTestSupport.entities(h, EarthBlockConstruct.class).size() == 1, "one compacted stone");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "sand_spout")
    public static void sandCompactionNeedsSand(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        isolate(h);
        ServerPlayer caster = sandbender(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.cast(caster, "sand_spout_compaction", 0f);
        h.assertTrue(EarthTestSupport.at(h, 8, 4, 3).is(Blocks.DIRT), "dirt is not sand");
        h.assertTrue(EarthTestSupport.entities(h, EarthBlockConstruct.class).isEmpty(), "nothing thrown");
        h.succeed();
    }

    /** LB-2: the hold shows the sand whirling up round the feet while it charges (shared charge hook) - only on sand. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "sand_spout")
    public static void sandSpoutHoldWhirlsTheSandWhileCharging(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.SAND, 4);
        isolate(h);
        ServerPlayer caster = sandbender(h, 8.5, 5, 4.5, 0f, 0f);
        h.assertFalse(SandSpoutCharge.tick(caster, 1), "a tap shows no whirl");
        h.assertTrue(SandSpoutCharge.tick(caster, 10), "ten ticks into the hold the sand whirls");
        h.setBlock(8, 4, 4, Blocks.STONE);
        h.assertFalse(SandSpoutCharge.tick(caster, 10), "on stone there is no sand to whirl");
        BenderState state = EarthTestSupport.state(caster);
        state.equip("avatarbending:sand_spout");
        state.stampChargeStart("avatarbending:sand_spout", caster.server.getTickCount() - 10);
        com.avatarbending.ability.earth.EarthChargeTicker.tick(caster); // the shared ticker reaches the hook without error
        h.succeed();
    }

    // ---- sand sailing (shift): carried along the look over sand ----

    /** What a client would do for the staged caster: apply the status tick's velocity to the position (horizontally). */
    private static void sailStep(ServerPlayer caster) {
        com.avatarbending.world.earth.EarthStatuses.tick(caster);
        net.minecraft.world.phys.Vec3 v = caster.getDeltaMovement();
        caster.setPos(caster.getX() + v.x, caster.getY(), caster.getZ() + v.z);
    }

    /** On sand the bender is carried along the look at about 8 blocks a second, ramping up, ground-hugging. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "sand_spout", timeoutTicks = 60)
    public static void sandSailingMovesAboutEightBlocksASecond(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.SAND, 4);
        isolate(h);
        ServerPlayer caster = sandbender(h, 8.5, 5, 1.5, 0f, 0f);
        h.assertTrue(EarthTestSupport.cast(caster, "sand_spout_sail", 0f), "the cast must be accepted");
        h.assertTrue(com.avatarbending.world.earth.EarthStatuses.has(caster, com.avatarbending.core.earth.EarthStatus.SAND_SAILING),
                "standing on sand starts the sail");
        double startZ = caster.getZ();
        double[] zAt = new double[40];
        int[] tick = {0};
        h.onEachTick(() -> {
            int t = tick[0]++;
            if (t >= 30) return;
            sailStep(caster);
            zAt[t] = caster.getZ();
            if (t == 3) {
                h.assertTrue(com.avatarbending.world.earth.SandSailingBehaviour.speed(caster) < 0.3, "ramping up, not a jolt");
            }
            if (t == 29) {
                double perTick = (zAt[29] - zAt[19]) / 10.0;
                h.assertTrue(perTick > 0.37 && perTick < 0.43, "about 0.4 blocks a tick once up to speed, " + perTick);
                h.assertTrue(caster.getZ() - startZ > 7.0, "it carried the bender along the look, " + (caster.getZ() - startZ));
                h.assertTrue(Math.abs(caster.getX() - h.absoluteVec(new net.minecraft.world.phys.Vec3(8.5, 5, 1.5)).x) < 0.01,
                        "straight along a level look");
                h.assertTrue(caster.getDeltaMovement().y <= 0.0, "ground-hugging: never lifted");
                h.succeed();
            }
        });
    }

    /** Off sand it does nothing: no status, no push. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "sand_spout", timeoutTicks = 40)
    public static void sandSailingDoesNotPushOffSand(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        isolate(h);
        ServerPlayer caster = sandbender(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.cast(caster, "sand_spout_sail", 0f);
        h.assertFalse(com.avatarbending.world.earth.EarthStatuses.has(caster, com.avatarbending.core.earth.EarthStatus.SAND_SAILING),
                "stone is not sand: no sail");
        double z = caster.getZ();
        sailStep(caster);
        h.assertTrue(caster.getZ() == z && caster.getDeltaMovement().horizontalDistanceSqr() < 1.0E-9, "and no push");
        h.succeed();
    }

    /** Past the sand's edge it coasts a moment, then the sail ends. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "sand_spout", timeoutTicks = 80)
    public static void sandSailingStopsWhenTheSandRunsOut(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        isolate(h);
        for (int x = 0; x < EarthTestSupport.SIZE_X; x++) {
            for (int z = 0; z <= 6; z++) h.setBlock(x, 4, z, Blocks.SAND);
        }
        ServerPlayer caster = sandbender(h, 8.5, 5, 1.5, 0f, 0f);
        EarthTestSupport.cast(caster, "sand_spout_sail", 0f);
        int[] tick = {0};
        double[] leftAt = {Double.NaN};
        h.onEachTick(() -> {
            int t = tick[0]++;
            if (t >= 50) return;
            sailStep(caster);
            double relZ = h.relativeVec(caster.position()).z;
            if (relZ > 7.0 && Double.isNaN(leftAt[0])) leftAt[0] = relZ;
            if (t == 49) {
                h.assertFalse(com.avatarbending.world.earth.EarthStatuses.has(caster, com.avatarbending.core.earth.EarthStatus.SAND_SAILING),
                        "the sail ends off the sand");
                h.assertTrue(!Double.isNaN(leftAt[0]) && relZ - leftAt[0] < 3.0, "after a short coast only, " + (relZ - leftAt[0]));
                h.succeed();
            }
        });
    }

    /** Sneaking (after the grace of the input that cast it) lets go; so does a second cast. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "sand_spout", timeoutTicks = 60)
    public static void sandSailingStopsOnRelease(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.SAND, 4);
        isolate(h);
        ServerPlayer caster = sandbender(h, 8.5, 5, 1.5, 0f, 0f);
        EarthTestSupport.cast(caster, "sand_spout_sail", 0f);
        com.avatarbending.core.earth.EarthStatus st = com.avatarbending.core.earth.EarthStatus.SAND_SAILING;
        caster.setShiftKeyDown(true);
        for (int i = 0; i < 4; i++) sailStep(caster);
        h.assertTrue(com.avatarbending.world.earth.EarthStatuses.has(caster, st), "the sneak that chose the variant does not end it");
        for (int i = 0; i < com.avatarbending.core.earth.SandSailRules.SNEAK_GRACE + 2; i++) sailStep(caster);
        h.assertFalse(com.avatarbending.world.earth.EarthStatuses.has(caster, st), "a held sneak lets go");
        caster.setShiftKeyDown(false);
        h.succeed();
    }

    /** Steering: turning the look turns the carry, at a limited rate. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "sand_spout", timeoutTicks = 60)
    public static void sandSailingSteersWithTheLook(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.SAND, 4);
        isolate(h);
        ServerPlayer caster = sandbender(h, 8.5, 5, 8.5, 0f, 0f);
        EarthTestSupport.cast(caster, "sand_spout_sail", 0f);
        for (int i = 0; i < 12; i++) sailStep(caster);
        caster.setYRot(-90f); // look toward +x
        caster.setYHeadRot(-90f);
        sailStep(caster);
        double heading = Math.atan2(caster.getDeltaMovement().x, caster.getDeltaMovement().z);
        h.assertTrue(heading > 0.05 && heading < Math.toRadians(10), "one tick turns it a little toward the look, " + heading);
        for (int i = 0; i < 20; i++) sailStep(caster);
        h.assertTrue(caster.getDeltaMovement().x > 0.39, "and a few ticks on it runs along the new look, vx " + caster.getDeltaMovement().x);
        h.succeed();
    }

    /** The variant is registered in the family: shift resolves to it, and a bender who learned the root can cast it. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "sand_spout")
    public static void sandSailingIsRegisteredInTheFamily(GameTestHelper h) {
        h.assertTrue(com.avatarbending.ability.Abilities.REGISTRY.get("avatarbending:sand_spout_sail").isPresent(), "registered");
        h.assertTrue("avatarbending:sand_spout_sail".equals(com.avatarbending.ability.Abilities.REGISTRY
                .resolve("avatarbending:sand_spout", com.avatarbending.ability.AbilityVariant.SHIFT)), "shift resolves to it");
        h.succeed();
    }
}
