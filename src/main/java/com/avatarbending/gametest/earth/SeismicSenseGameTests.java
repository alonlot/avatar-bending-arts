package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.gametest.AbilityGameTestSupport;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.core.earth.HeartRead;
import com.avatarbending.core.earth.SeismicFidelity;
import com.avatarbending.core.earth.SeismicMarker;
import com.avatarbending.world.earth.EarthChiSampler;
import com.avatarbending.world.earth.EarthStatuses;
import com.avatarbending.world.earth.SeismicScanner;
import com.avatarbending.world.earth.SeismicSense;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * Plan 3B Task 16: Seismic Sense (#12), server side, through the real AbilityCaster and scanner.
 * Fidelity comes from 3A's rules ({@code SeismicFidelity}). Test players are never ticked, so
 * status ticks are driven by hand ({@link EarthStatuses#tick}).
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class SeismicSenseGameTests {

    private SeismicSenseGameTests() {}

    /**
     * A closed, position-independent test cell: stone under the floor (sand cannot fall away), the
     * volume the test flies or builds in cleared to air, a stone roof under any terrain above, and
     * the floor of {@code ground} up to y=4.
     */
    private static void arena(GameTestHelper h, net.minecraft.world.level.block.Block ground) {
        for (int x = 0; x < EarthTestSupport.SIZE_X; x++) {
            for (int z = 0; z < EarthTestSupport.SIZE_Z; z++) {
                h.setBlock(x, -1, z, Blocks.STONE);
                for (int y = 5; y < EarthTestSupport.SIZE_Y - 1; y++) h.setBlock(x, y, z, Blocks.AIR);
                h.setBlock(x, EarthTestSupport.SIZE_Y - 1, z, Blocks.STONE);
            }
        }
        EarthTestSupport.ground(h, ground, 4);
    }

    private static boolean sees(List<SeismicMarker> markers, LivingEntity e, byte kind) {
        for (SeismicMarker m : markers) {
            if (m.kind() == kind && Math.abs(m.x() - e.getX()) < 0.6 && Math.abs(m.z() - e.getZ()) < 0.6) return true;
        }
        return false;
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "seismic_sense", timeoutTicks = 40)
    public static void seismicSenseToggles(GameTestHelper h) {
        arena(h, Blocks.STONE);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.MASTER, "seismic_sense");
        h.assertTrue(EarthTestSupport.cast(caster, "seismic_sense", 0f), "L casts seismic sense");
        h.assertTrue(EarthStatuses.has(caster, EarthStatus.SEISMIC_SENSE), "L turns seismic sense on");
        for (int i = 0; i < 25; i++) EarthStatuses.tick(caster);
        h.assertTrue(EarthStatuses.has(caster, EarthStatus.SEISMIC_SENSE), "the sense stays on until let go");
        h.runAtTickTime(12, () -> {
            EarthTestSupport.state(caster).cooldowns().clear(); // test players are never ticked
            h.assertTrue(EarthTestSupport.cast(caster, "seismic_sense", 0f), "L again casts");
            h.assertFalse(EarthStatuses.has(caster, EarthStatus.SEISMIC_SENSE), "L again turns it off");
            EarthStatuses.clearAll(caster);
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "seismic_sense", timeoutTicks = 40)
    public static void seismicSenseFeelsThroughWalls(GameTestHelper h) {
        arena(h, Blocks.STONE);
        AbilityGameTestSupport.whenPlotHeld(h, () -> {
            for (int x = 0; x < 16; x++) {
                for (int y = 5; y <= 9; y++) h.setBlock(x, y, 6, Blocks.STONE);
            }
            ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
            LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 9));
            h.runAtTickTime(AbilityGameTestSupport.PLOT_HELD_SETTLE_TICKS + 4, () -> {
                SeismicFidelity f = EarthChiSampler.seismic(caster);
                h.assertTrue(f == SeismicFidelity.FULL && f.radius() >= 7,
                        "setup: barefoot on stone must be FULL fidelity reaching 7 blocks (3A), got " + f + " r=" + f.radius());
                List<SeismicMarker> markers = SeismicScanner.scan(caster, f);
                h.assertTrue(sees(markers, husk, SeismicMarker.HOSTILE),
                        "seismic sense must feel a hostile creature behind a solid wall");
                h.assertTrue(markers.stream().anyMatch(m -> m.entityId() == husk.getId()),
                        "with entity detail the marker names the creature, so the client can draw its body");
                h.succeed();
            });
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "seismic_sense", timeoutTicks = 40)
    public static void seismicSenseIgnoresWhatDoesNotTouchTheGround(GameTestHelper h) {
        arena(h, Blocks.STONE);
        AbilityGameTestSupport.whenPlotHeld(h, () -> {
            ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
            Mob floating = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 10, 8));
            floating.setNoGravity(true);
            LivingEntity standing = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(4, 5, 8));
            h.runAtTickTime(AbilityGameTestSupport.PLOT_HELD_SETTLE_TICKS + 4, () -> {
                List<SeismicMarker> markers = SeismicScanner.scan(caster, EarthChiSampler.seismic(caster));
                h.assertTrue(sees(markers, standing, SeismicMarker.HOSTILE), "a creature on the ground is felt");
                h.assertFalse(sees(markers, floating, SeismicMarker.HOSTILE), "a creature in the air makes no vibration");
                h.succeed();
            });
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "seismic_sense", timeoutTicks = 40)
    public static void seismicSenseBootsShortenTheRange(GameTestHelper h) {
        arena(h, Blocks.STONE);
        AbilityGameTestSupport.whenPlotHeld(h, () -> {
            ServerPlayer barefoot = EarthTestSupport.caster(h, 1.5, 5, 1.5, 0f, 0f);
            ServerPlayer booted = EarthTestSupport.caster(h, 1.5, 5, 1.5, 0f, 0f);
            booted.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
            int degraded = SeismicFidelity.DEGRADED.radius();
            int d = Math.min(SeismicFidelity.FULL.radius() - 1, 13);
            LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(1, 5, 1 + d));
            h.runAtTickTime(AbilityGameTestSupport.PLOT_HELD_SETTLE_TICKS + 4, () -> {
                SeismicFidelity fb = EarthChiSampler.seismic(booted);
                h.assertTrue(fb == SeismicFidelity.DEGRADED, "setup: boots degrade seismic sense (3A), got " + fb);
                boolean bareSees = sees(SeismicScanner.scan(barefoot, EarthChiSampler.seismic(barefoot)), husk, SeismicMarker.HOSTILE);
                boolean bootSees = sees(SeismicScanner.scan(booted, fb), husk, SeismicMarker.HOSTILE);
                h.assertTrue(bareSees, "barefoot, a creature " + d + " blocks away is felt");
                h.assertTrue(bootSees == (d <= degraded), "with boots only within " + degraded + " blocks (d=" + d + ")");
                h.succeed();
            });
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "seismic_sense", timeoutTicks = 40)
    public static void seismicSenseSandIsFuzzyAndHidesHearts(GameTestHelper h) {
        arena(h, Blocks.SAND);
        AbilityGameTestSupport.whenPlotHeld(h, () -> {
            ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
            EarthTestSupport.earthbender(caster, MasteryTier.MASTER, "seismic_sense");
            LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 6));
            h.runAtTickTime(AbilityGameTestSupport.PLOT_HELD_SETTLE_TICKS + 4, () -> {
                SeismicFidelity f = EarthChiSampler.seismic(caster);
                List<SeismicMarker> markers = SeismicScanner.scan(caster, f);
                h.assertTrue(markers.stream().anyMatch(m -> m.kind() == SeismicMarker.FUZZY), "on sand the creature is felt, fuzzily");
                h.assertTrue(markers.stream().noneMatch(m -> m.kind() == SeismicMarker.HOSTILE), "with no entity detail");
                h.assertTrue(markers.stream().allMatch(m -> m.entityId() == SeismicMarker.NO_ENTITY),
                        "a sand blob carries no identity");
                h.assertTrue(SeismicSense.readHeart(husk, f).isEmpty(), "lie detection is impossible on sand");
                EarthTestSupport.cast(caster, "seismic_sense_truth_seeing", 0f);
                h.assertTrue(SeismicSense.lastReading(caster).isEmpty(), "truth-seeing on sand records no reading");
                h.succeed();
            });
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "seismic_sense", timeoutTicks = 40)
    public static void truthSeeingReadsAStressedHeart(GameTestHelper h) {
        arena(h, Blocks.STONE);
        AbilityGameTestSupport.whenPlotHeld(h, () -> {
            ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
            EarthTestSupport.earthbender(caster, MasteryTier.MASTER, "seismic_sense");
            LivingEntity stressed = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 6));
            LivingEntity calm = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(14, 5, 14));
            h.runAtTickTime(AbilityGameTestSupport.PLOT_HELD_SETTLE_TICKS + 3, () -> {
                stressed.hurt(h.getLevel().damageSources().generic(), 1f);
                h.assertTrue(EarthTestSupport.cast(caster, "seismic_sense_truth_seeing", 0f), "R casts truth-seeing");
                HeartRead.Reading r = SeismicSense.lastReading(caster).orElseThrow();
                h.assertTrue(r.lying() && r.bpm() >= 100, "a freshly hurt heart races and reads as a lie: " + r);
                HeartRead.Reading c = SeismicSense.readHeart(calm, SeismicFidelity.FULL).orElseThrow();
                h.assertFalse(c.lying(), "a calm heart reads steady: " + c);
                h.succeed();
            });
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "seismic_sense", timeoutTicks = 20)
    public static void seismicSenseMarksHollowsAndMetalBelow(GameTestHelper h) {
        arena(h, Blocks.STONE);
        h.setBlock(10, 2, 8, Blocks.AIR);
        h.setBlock(6, 4, 8, Blocks.IRON_BLOCK);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 0f);
        h.runAtTickTime(2, () -> {
            List<SeismicMarker> markers = SeismicScanner.scan(caster, EarthChiSampler.seismic(caster));
            BlockPos hollow = h.absolutePos(new BlockPos(10, 2, 8));
            BlockPos metal = h.absolutePos(new BlockPos(6, 4, 8));
            h.assertTrue(markers.stream().anyMatch(m -> m.kind() == SeismicMarker.CAVITY
                    && (int) Math.floor(m.x()) == hollow.getX() && (int) m.y() == hollow.getY()
                    && (int) Math.floor(m.z()) == hollow.getZ()), "the hollow under the floor is marked");
            h.assertTrue(markers.stream().anyMatch(m -> m.kind() == SeismicMarker.METAL
                    && (int) Math.floor(m.x()) == metal.getX() && (int) Math.floor(m.z()) == metal.getZ()),
                    "the metal in the floor is marked");
            h.assertTrue(markers.stream().filter(m -> m.kind() == SeismicMarker.CAVITY).count() == 1,
                    "solid stone is not hollow");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "seismic_sense")
    public static void cavityProbeFindsTheHollowBelow(GameTestHelper h) {
        arena(h, Blocks.STONE);
        h.setBlock(8, 1, 8, Blocks.AIR);
        h.setBlock(8, 2, 8, Blocks.AIR);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.MASTER, "seismic_sense");

        h.assertTrue(EarthTestSupport.cast(caster, "seismic_sense_cavity_probe", 0f), "shift casts the probe");

        h.assertTrue(SeismicSense.lastProbeDepth(caster).orElse(-99) == 3,
                "the hollow's top is 3 blocks below the feet, got " + SeismicSense.lastProbeDepth(caster));
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "seismic_sense")
    public static void cavityProbeReadsSolidGroundAsSolid(GameTestHelper h) {
        arena(h, Blocks.STONE);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.MASTER, "seismic_sense");

        EarthTestSupport.cast(caster, "seismic_sense_cavity_probe", 0f);

        h.assertTrue(SeismicSense.lastProbeDepth(caster).orElse(-99) == -1,
                "no hollow in the arena's solid floor, got " + SeismicSense.lastProbeDepth(caster));
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "seismic_sense", timeoutTicks = 60)
    public static void theStompEffectsLandAfterTheWindupWithoutDisturbingTheRules(GameTestHelper h) {
        arena(h, Blocks.STONE);
        AbilityGameTestSupport.whenPlotHeld(h, () -> {
            h.setBlock(8, 2, 10, Blocks.AIR);
            ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 0f);
            EarthTestSupport.earthbender(caster, MasteryTier.MASTER, "seismic_sense");
            LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 13));

            h.assertTrue(EarthTestSupport.cast(caster, "seismic_sense", 0f), "L casts");
            h.assertTrue(EarthStatuses.has(caster, EarthStatus.SEISMIC_SENSE), "the rules do not wait for the stomp");
            EarthTestSupport.state(caster).cooldowns().clear();
            h.assertTrue(EarthTestSupport.cast(caster, "seismic_sense_cavity_probe", 0f), "shift casts the probe");
            h.assertTrue(SeismicSense.lastProbeDepth(caster).orElse(-99) == 3, "the probe's answer is immediate too");
            EarthTestSupport.state(caster).cooldowns().clear();
            h.assertTrue(EarthTestSupport.cast(caster, "seismic_sense_truth_seeing", 0f), "R casts truth-seeing");
            h.assertTrue(SeismicSense.lastReading(caster).isPresent(), "the read is taken at once");
            h.runAtTickTime(AbilityGameTestSupport.PLOT_HELD_SETTLE_TICKS + 20, () -> {
                h.assertTrue(EarthStatuses.has(caster, EarthStatus.SEISMIC_SENSE), "the sense is still on after the stomps landed");
                h.assertTrue(husk.isAlive(), "stomp effects hurt nobody");
                EarthStatuses.clearAll(caster);
                h.succeed();
            });
        });
    }
}
