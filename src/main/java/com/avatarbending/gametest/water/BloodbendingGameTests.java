package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.water.ArmBinding;
import com.avatarbending.ability.water.Bloodbending;
import com.avatarbending.config.WaterConfig;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.BloodbendingRules;
import com.avatarbending.entity.water.BloodHoldConstruct;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/** #16 Bloodbending under its three gates: full moon, the server flag, master resistance (Plan 2D Task 16). */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class BloodbendingGameTests {
    /**
     * Own full-moon batch: adding tests to the shared water_full_moon batch shifts the GameTest plots
     * of every later batch, and two tests elsewhere are plot-position sensitive (see
     * docs/superpowers/sdd/water-s3/progress.md, finding F4).
     */
    public static final String BATCH_BLOOD_MOON = "water_blood_moon";

    private BloodbendingGameTests() {}

    @net.minecraft.gametest.framework.AfterBatch(batch = BATCH_BLOOD_MOON)
    public static void afterBloodMoon(net.minecraft.server.level.ServerLevel level) {
        HealingAndPlantGameTests.afterMaster(level);
    }

    /**
     * Grips move bodies (the marionette walks its puppet out of the plot), and GameTest cleanup only
     * removes entities inside a plot: every test removes its grips and the mobs it moved.
     */
    private static void cleanUp(GameTestHelper h, net.minecraft.world.entity.Entity... mobs) {
        inTest(h, BloodHoldConstruct.class).forEach(c -> c.discard());
        for (var m : mobs) if (m != null) m.discard();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_BLOOD_MOON)
    public static void bloodbendingSeizesLiftsAndDragsATargetUnderTheFullMoon(GameTestHelper h) {
        fullMoonNight(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "bloodbending");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 8));
        double startY = zombie.getY();
        double startZ = zombie.getZ();
        h.assertTrue(cast(caster, state, "bloodbending", 1f), "at a full moon the hold must be accepted");
        List<BloodHoldConstruct> holds = inTest(h, BloodHoldConstruct.class);
        h.assertTrue(holds.size() == 1 && holds.get(0).kind() == BloodHoldConstruct.Kind.HOLD, "a hold is established");
        h.assertTrue(ArmBinding.isBound(zombie), "the victim's arms are bound at once (puppet)");
        h.succeedWhen(() -> {
            h.assertTrue(zombie.getY() > startY + 0.3, "the victim is lifted off the ground");
            h.assertTrue(zombie.getZ() < startZ - 1.0, "and dragged toward the point the bender holds it at");
            cleanUp(h, zombie);
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_BLOOD_MOON, timeoutTicks = 100)
    public static void theHeldBodyHangsAtTheGripAndDoesNotKeepRising(GameTestHelper h) {
        fullMoonNight(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "bloodbending");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 8));
        h.assertTrue(cast(caster, state, "bloodbending", 1f), "the hold must be accepted");
        h.runAfterDelay(60, () -> {
            double anchorFeet = caster.getEyeY() + BloodbendingRules.LIFT - zombie.getBbHeight() * 0.5;
            h.assertTrue(Math.abs(zombie.getY() - anchorFeet) < 0.6,
                    "after three seconds the body still hangs at the grip (feet y " + zombie.getY()
                            + ", grip " + anchorFeet + "), it does not drift up or fall");
            cleanUp(h, zombie);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_BLOOD_MOON, timeoutTicks = 200)
    public static void marionetteForcesThePuppetToStrike(GameTestHelper h) {
        fullMoonNight(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "bloodbending");
        Zombie puppet = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 5));
        Zombie victim = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 1, 6));
        float before = victim.getHealth();
        h.assertTrue(cast(caster, state, "bloodbending_marionette", 0f), "R must be accepted");
        BloodHoldConstruct hold = inTest(h, BloodHoldConstruct.class).get(0);
        h.assertTrue(hold.kind() == BloodHoldConstruct.Kind.MARIONETTE, "the marionette grip");
        h.succeedWhen(() -> {
            h.assertTrue(victim.getHealth() < before, "the puppet must be forced to strike its neighbour");
            h.assertTrue(hold.strikeCount() > 0, "a forced strike is counted");
            cleanUp(h, puppet, victim);
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_BLOOD_MOON, timeoutTicks = 100)
    public static void marionetteWalksThePuppetWhereTheBenderLooks(GameTestHelper h) {
        fullMoonNight(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "bloodbending");
        Zombie puppet = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 5));
        double startZ = puppet.getZ();
        h.assertTrue(cast(caster, state, "bloodbending_marionette", 0f), "R must be accepted");
        h.succeedWhen(() -> {
            h.assertTrue(puppet.getZ() > startZ + 1.0, "the puppet is walked along the bender's gaze");
            cleanUp(h, puppet);
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_BLOOD_MOON)
    public static void masterWaterbendersResistTheHold(GameTestHelper h) {
        fullMoonNight(h);
        floor(h, Blocks.STONE);
        ServerPlayer master = caster(h, 2, 1, 6, 0f, 0f);
        ServerPlayer adept = caster(h, 6, 1, 6, 0f, 0f);
        BenderData.of(master).resolve().orElseThrow().state().forceElement(Element.WATER);
        BenderData.of(master).resolve().orElseThrow().state().setTier(MasteryTier.MASTER);
        BenderData.of(adept).resolve().orElseThrow().state().forceElement(Element.WATER);
        BenderData.of(adept).resolve().orElseThrow().state().setTier(MasteryTier.ADEPT);
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(10, 1, 6));
        h.assertTrue(Bloodbending.holdTicksFor(master, 1f) == BloodbendingRules.RESIST_WINDOW_TICKS,
                "a master waterbender breaks free after the window");
        h.assertTrue(Bloodbending.holdTicksFor(adept, 1f) > BloodbendingRules.RESIST_WINDOW_TICKS, "an adept does not");
        h.assertTrue(Bloodbending.holdTicksFor(zombie, 1f) > BloodbendingRules.RESIST_WINDOW_TICKS, "a mob does not");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_BLOOD_MOON, timeoutTicks = 60)
    public static void aMasterWaterbenderBreaksTheGripAfterTheWindow(GameTestHelper h) {
        fullMoonNight(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        water(caster, MasteryTier.MASTER, "bloodbending");
        // Players in these tests are detached from the level (the raycast cannot see them), so the
        // grip is built the way Bloodbending.run builds it, with the hold time it computes.
        ServerPlayer master = caster(h, 2, 1, 6, 180f, 0f);
        BenderData.of(master).resolve().orElseThrow().state().forceElement(Element.WATER);
        BenderData.of(master).resolve().orElseThrow().state().setTier(MasteryTier.MASTER);
        int ticks = Bloodbending.holdTicksFor(master, 1f);
        BloodHoldConstruct hold = com.avatarbending.entity.water.WaterConstruct.spawnFor(h.getLevel(),
                com.avatarbending.registry.WaterEntities.BLOOD_HOLD.get(), caster,
                new net.minecraft.resources.ResourceLocation(com.avatarbending.core.water.WaterAbilityIds.id("bloodbending")),
                master.position(), ticks, com.avatarbending.core.water.WaterPhase.LIQUID, 0.5f);
        hold.setup(BloodHoldConstruct.Kind.HOLD, master);
        h.runAfterDelay(BloodbendingRules.RESIST_WINDOW_TICKS + 3, () -> {
            h.assertFalse(hold.isAlive(), "the master breaks free after the struggle-free window");
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_BLOOD_MOON)
    public static void aNewGripLetsGoOfTheLastBody(GameTestHelper h) {
        fullMoonNight(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "bloodbending");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 6));
        h.assertTrue(cast(caster, state, "bloodbending", 0f), "first grip");
        state.cooldowns().clear();
        h.assertTrue(cast(caster, state, "bloodbending_marionette", 0f), "second grip");
        List<BloodHoldConstruct> holds = inTest(h, BloodHoldConstruct.class);
        h.assertTrue(holds.size() == 1 && holds.get(0).kind() == BloodHoldConstruct.Kind.MARIONETTE,
                "one bloodbender holds one body at a time");
        cleanUp(h, zombie);
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = HealingAndPlantGameTests.BATCH_MASTER)
    public static void bloodbendingIsRefusedOutsideTheFullMoon(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "bloodbending");
        h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 6));
        h.assertFalse(cast(caster, state, "bloodbending", 1f), "no full moon, no bloodbending (spec 2.3)");
        h.assertFalse(cast(caster, state, "bloodbending_marionette", 1f), "for either variant");
        h.assertTrue(inTest(h, BloodHoldConstruct.class).isEmpty(), "nothing was seized");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_BLOOD_OFF)
    public static void bloodbendingIsRefusedWhenTheServerDisablesIt(GameTestHelper h) {
        fullMoonNight(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "bloodbending");
        h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 6));
        // In-memory override only (never the config file, which a reload could race); always restored.
        Boolean previous = WaterConfig.overrideBloodbendingEnabled(false);
        boolean accepted;
        try {
            accepted = cast(caster, state, "bloodbending", 1f);
        } finally {
            WaterConfig.overrideBloodbendingEnabled(previous);
        }
        h.assertFalse(accepted, "bloodbending.enabled=false must refuse it even at a full moon (P-7)");
        h.assertTrue(inTest(h, BloodHoldConstruct.class).isEmpty(), "nothing was seized");
        h.succeed();
    }
}
