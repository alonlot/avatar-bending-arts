package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.water.ArmBinding;
import com.avatarbending.ability.water.Healing;
import com.avatarbending.ability.water.WaterPlanHooks;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.water.HealingConstruct;
import com.avatarbending.entity.water.HuuVineGolem;
import com.avatarbending.entity.water.VineBindConstruct;
import com.avatarbending.entity.water.WaterMassConstruct;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/**
 * #14 Healing and #15 Plantbending through the real cast path (Plan 2D Task 15). Own batch: the
 * shared "water" batch is at its size limit; the batch restores an ordinary clear day when done.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class HealingAndPlantGameTests {
    public static final String BATCH_MASTER = "water_master";
    /** Longer than the slowest strike used here (the drain's 0.9 s), so a strike-timed change has landed. */
    static final int STRIKE_WAIT = 24;

    private HealingAndPlantGameTests() {}

    @AfterBatch(batch = BATCH_MASTER)
    public static void afterMaster(ServerLevel level) {
        level.setDayTime(ordinaryDayTime());
        level.setWeatherParameters(6000, 0, false, false);
        level.setRainLevel(0f);
        level.setThunderLevel(0f);
    }

    private static WaterPlanHooks.Skin leatherSkins() {
        return new WaterPlanHooks.NbtSkin(s -> s.is(Items.LEATHER), 8);
    }

    // ------------------------------------------------------------------------------- Healing

    @GameTest(template = TEMPLATE, batch = BATCH_MASTER)
    public static void healingGloveHealsTheBender(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 6, 1, 7, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "healing");
        caster.setHealth(8f);
        caster.setTicksFrozen(100);
        h.assertTrue(cast(caster, state, "healing", 0f), "the watery glove must be accepted");
        h.assertTrue(caster.getHealth() > 8f, "the first pulse heals at once, health " + caster.getHealth());
        h.assertTrue(caster.getTicksFrozen() == 0, "the glove warms a freezing body (body temperature control)");
        List<HealingConstruct> glow = inTest(h, HealingConstruct.class);
        h.assertTrue(glow.size() == 1 && glow.get(0).kind() == HealingConstruct.Kind.GLOVE,
                "the watery glove clings to the bender while it heals");
        glow.get(0).discard();
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_MASTER, timeoutTicks = 160)
    public static void aFullHoldChannelsAndHealsFourTimesATap(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 6, 1, 7, 2);
        ServerPlayer tapper = caster(h, 2, 1, 2, 0f, 0f);
        ServerPlayer holder = caster(h, 10, 1, 2, 0f, 0f);
        BenderState s1 = water(tapper, MasteryTier.MASTER, "healing");
        BenderState s2 = water(holder, MasteryTier.MASTER, "healing");
        tapper.setHealth(2f);
        holder.setHealth(2f);
        h.assertTrue(cast(tapper, s1, "healing", 0f), "tap accepted");
        h.assertTrue(cast(holder, s2, "healing", 1f), "full hold accepted");
        float firstPulse = holder.getHealth();
        h.assertTrue(firstPulse < 6f, "a hold heals over a channel, not in one jump (" + firstPulse + ")");
        h.succeedWhen(() -> {
            h.assertTrue(inTest(h, HealingConstruct.class).isEmpty(), "both channels have finished");
            float tap = tapper.getHealth() - 2f;
            float hold = holder.getHealth() - 2f;
            h.assertTrue(hold >= 3.5f * tap, "a full hold heals about four times a tap (" + hold + " vs " + tap + ")");
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_MASTER)
    public static void healingWithTheHandsInWaterHealsMore(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 9, 1, 11, 3);
        ServerPlayer dry = caster(h, 2, 1, 2, 0f, 0f);
        ServerPlayer wet = caster(h, 10, 1, 2, 0f, 0f);
        BenderState s1 = water(dry, MasteryTier.MASTER, "healing");
        BenderState s2 = water(wet, MasteryTier.MASTER, "healing");
        h.assertTrue(Healing.handsInWater(wet) && !Healing.handsInWater(dry), "setup: one healer stands in the pool");
        dry.setHealth(2f);
        wet.setHealth(2f);
        cast(dry, s1, "healing", 0f);
        cast(wet, s2, "healing", 0f);
        h.assertTrue(wet.getHealth() > dry.getHealth(), "both hands submerged heal more ("
                + wet.getHealth() + " vs " + dry.getHealth() + ")");
        inTest(h, HealingConstruct.class).forEach(c -> c.discard());
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_MASTER)
    public static void healingHealsAnAllyButNeverAHostile(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 6, 1, 7, 2);
        ServerPlayer healer = caster(h, 2, 1, 2, 0f, 0f);
        ServerPlayer other = caster(h, 10, 1, 2, 0f, 0f);
        BenderState s1 = water(healer, MasteryTier.MASTER, "healing");
        BenderState s2 = water(other, MasteryTier.MASTER, "healing");
        Villager ally = h.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(2, 1, 5));
        Zombie foe = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(10, 1, 5));
        ally.setHealth(10f);
        foe.setHealth(10f);
        h.assertTrue(cast(healer, s1, "healing_ally", 1f), "R on an ally must be accepted");
        h.assertTrue(ally.getHealth() > 10f, "the villager ally must be healed (D5)");
        List<HealingConstruct> glow = inTest(h, HealingConstruct.class);
        h.assertTrue(glow.size() == 1 && glow.get(0).kind() == HealingConstruct.Kind.ALLY && glow.get(0).target() == ally,
                "the healing water flows over the ally");
        cast(other, s2, "healing_ally", 1f);
        h.assertTrue(foe.getHealth() == 10f, "a hostile is never healed");
        h.assertTrue(inTest(h, HealingConstruct.class).size() == 1, "and no water settles on it");
        inTest(h, HealingConstruct.class).forEach(c -> c.discard());
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_MASTER)
    public static void cleanseRemovesPoisonWitherAndConfusionOnly(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 6, 1, 7, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "healing");
        Villager ally = h.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(2, 1, 5));
        ally.addEffect(new MobEffectInstance(MobEffects.POISON, 400));
        ally.addEffect(new MobEffectInstance(MobEffects.WITHER, 400));
        ally.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 400));
        ally.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400));
        caster.addEffect(new MobEffectInstance(MobEffects.POISON, 400));
        h.assertTrue(cast(caster, state, "healing_cleanse", 0f), "shift must be accepted");
        h.assertFalse(ally.hasEffect(MobEffects.POISON), "poison cleansed");
        h.assertFalse(ally.hasEffect(MobEffects.WITHER), "wither cleansed");
        h.assertFalse(ally.hasEffect(MobEffects.CONFUSION), "confusion (brainwashing) cleansed");
        h.assertTrue(ally.hasEffect(MobEffects.MOVEMENT_SPEED), "healing does not repair everything: other effects stay");
        h.assertTrue(caster.hasEffect(MobEffects.POISON), "the ally looked at is cleansed, not the healer");
        inTest(h, HealingConstruct.class).forEach(c -> c.discard());
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_MASTER)
    public static void cleanseWithNoAllyInSightCleansesTheHealer(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 6, 1, 7, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 180f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "healing");
        caster.addEffect(new MobEffectInstance(MobEffects.POISON, 400));
        h.assertTrue(cast(caster, state, "healing_cleanse", 0f), "shift must be accepted");
        h.assertFalse(caster.hasEffect(MobEffects.POISON), "with no ally in sight the healer cleanses themself");
        inTest(h, HealingConstruct.class).forEach(c -> c.discard());
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_MASTER)
    public static void spiritWaterIsPouredIntoTheGloveAndTriplesIt(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 6, 1, 7, 2);
        ServerPlayer plain = caster(h, 2, 1, 2, 0f, 0f);
        ServerPlayer spirit = caster(h, 10, 1, 2, 0f, 0f);
        BenderState s1 = water(plain, MasteryTier.MASTER, "healing");
        BenderState s2 = water(spirit, MasteryTier.MASTER, "healing");
        var previous = Healing.setSpiritWaterCheck(s -> s.is(Items.GHAST_TEAR));
        try {
            spirit.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.GHAST_TEAR));
            spirit.addEffect(new MobEffectInstance(MobEffects.POISON, 400));
            plain.setHealth(2f);
            spirit.setHealth(2f);
            cast(plain, s1, "healing", 1f);
            h.assertTrue(cast(spirit, s2, "healing", 1f), "the glove must be accepted with spirit water in hand");
        } finally {
            Healing.setSpiritWaterCheck(previous);
        }
        h.assertTrue(spirit.getOffhandItem().is(Items.GLASS_BOTTLE), "the vial is poured out (one use)");
        h.assertFalse(spirit.hasEffect(MobEffects.POISON), "spirit water also cleanses");
        float p = plain.getHealth() - 2f, s = spirit.getHealth() - 2f;
        h.assertTrue(s >= 2.9f * p, "spirit water triples the healing (" + s + " vs " + p + ")");
        h.assertTrue(inTest(h, HealingConstruct.class).stream().anyMatch(HealingConstruct::spirit), "and the glow shows it");
        inTest(h, HealingConstruct.class).forEach(c -> c.discard());
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_MASTER)
    public static void healingIsRefusedWithNoWaterAndWithBoundArms(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE); // no water anywhere
        ServerPlayer dry = caster(h, 2, 1, 2, 0f, 0f);
        BenderState s1 = water(dry, MasteryTier.MASTER, "healing");
        dry.setHealth(8f);
        h.assertFalse(cast(dry, s1, "healing", 1f), "no water source in range: no healing");
        h.assertTrue(dry.getHealth() == 8f, "and nothing healed");
        pool(h, 10, 6, 11, 7);
        ServerPlayer bound = caster(h, 10, 1, 4, 0f, 0f);
        BenderState s2 = water(bound, MasteryTier.MASTER, "healing");
        ArmBinding.bind(bound, 100);
        h.assertFalse(cast(bound, s2, "healing", 1f), "healing needs the arms (spec 2.1 arm dependence)");
        h.assertTrue(inTest(h, HealingConstruct.class).isEmpty(), "nothing was cast");
        h.succeed();
    }

    // -------------------------------------------------------------------------- Plantbending

    @GameTest(template = TEMPLATE, batch = BATCH_MASTER)
    public static void seizeBindsATargetAmongThePlants(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 8, 1, 9, 2);
        h.setBlock(1, 1, 6, Blocks.OAK_LEAVES);
        h.setBlock(3, 1, 6, Blocks.OAK_LEAVES);
        h.setBlock(2, 1, 8, Blocks.OAK_LEAVES);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "plantbending");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 6));
        float before = zombie.getHealth();
        h.assertTrue(cast(caster, state, "plantbending", 0f), "L must be accepted");
        h.assertTrue(zombie.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && ArmBinding.isBound(zombie),
                "the vines and leaves around the target must bind it");
        h.assertTrue(zombie.getHealth() == before, "the squeeze waits for the vines to arrive (the strike beat)");
        List<VineBindConstruct> binds = inTest(h, VineBindConstruct.class);
        h.assertTrue(binds.size() == 1 && binds.get(0).plants().size() == 3,
                "one vine from each of the three plants (" + (binds.isEmpty() ? 0 : binds.get(0).plants().size()) + ")");
        Zombie control = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(12, 1, 9));
        // Toward the caster: the leaves stand at the zombie's sides and behind it.
        zombie.setDeltaMovement(new Vec3(0, 0, -0.8));
        control.setDeltaMovement(new Vec3(0, 0, -0.8));
        h.runAfterDelay(2, () -> {
            double bound = Math.abs(zombie.getDeltaMovement().z);
            double free = Math.abs(control.getDeltaMovement().z);
            h.assertTrue(bound < 0.05 && bound < free * 0.25,
                    "a bound target is rooted in place (" + bound + " vs unbound " + free + ")");
        });
        h.runAfterDelay(WhipAndShieldGameTests.strike("plantbending") + 2, () -> {
            h.assertTrue(zombie.getHealth() < before, "the seize squeezes once the vines have arrived");
            inTest(h, VineBindConstruct.class).forEach(c -> c.discard());
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_MASTER)
    public static void seizeGrowsTheCropsAroundTheTarget(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.DIRT);
        pool(h, 8, 1, 9, 2);
        for (int x = 1; x <= 3; x++) {
            h.setBlock(x, 0, 7, Blocks.FARMLAND);
            h.setBlock(x, 1, 7, Blocks.WHEAT);
        }
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "plantbending");
        h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 6));
        h.assertTrue(cast(caster, state, "plantbending", 0f), "L must be accepted");
        int grown = 0;
        for (int x = 1; x <= 3; x++) {
            var s = h.getBlockState(new BlockPos(x, 1, 7));
            if (s.getBlock() instanceof CropBlock && s.getValue(CropBlock.AGE) > 0) grown++;
        }
        h.assertTrue(grown >= 1, "water moving through the crops makes them grow (" + grown + ")");
        inTest(h, VineBindConstruct.class).forEach(c -> c.discard());
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_MASTER)
    public static void seizeWithNoPlantsAroundTheTargetBindsNothing(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 8, 1, 9, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "plantbending");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 6));
        cast(caster, state, "plantbending", 0f);
        h.assertFalse(ArmBinding.isBound(zombie), "bare stone: there is nothing to seize the target with");
        h.assertTrue(inTest(h, VineBindConstruct.class).isEmpty(), "no vines");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_MASTER)
    public static void drainWithersPlantsAndRefillsTheSkin(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.GRASS_BLOCK);
        for (int x = 1; x <= 3; x++) for (int z = 3; z <= 4; z++) h.setBlock(x, 1, z, Blocks.GRASS);
        ServerPlayer caster = caster(h, 2, 1, 1, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "plantbending");
        WaterPlanHooks.Skin previous = WaterPlanHooks.setSkin(leatherSkins());
        try {
            ItemStack skin = new ItemStack(Items.LEATHER);
            caster.getInventory().setItem(0, skin);
            h.setBlock(5, 1, 5, Blocks.OAK_LEAVES); // the plant source the cast gate needs
            h.assertTrue(cast(caster, state, "plantbending_drain", 0f), "R must be accepted (plants are a source)");
        } catch (RuntimeException e) {
            WaterPlanHooks.setSkin(previous);
            throw e;
        }
        h.assertTrue(countBlocks(h, Blocks.GRASS, new BlockPos(1, 1, 3), new BlockPos(3, 1, 4)) == 6,
                "nothing withers before the drain's strike");
        h.runAfterDelay(STRIKE_WAIT, () -> {
            try {
                int dead = countBlocks(h, Blocks.DEAD_BUSH, new BlockPos(1, 1, 3), new BlockPos(3, 1, 4));
                h.assertTrue(dead >= 3, "draining must leave real plants withered (" + dead + " dead bushes)");
                h.assertTrue(WaterPlanHooks.skin().charges(caster.getInventory().getItem(0)) > 0, "and refill the water skin");
                h.assertTrue(inTest(h, WaterMassConstruct.class).isEmpty(), "the water went into the skin, not the air");
            } finally {
                WaterPlanHooks.setSkin(previous);
            }
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_MASTER)
    public static void drainWithoutASkinGathersAHeldMass(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.GRASS_BLOCK);
        for (int x = 1; x <= 3; x++) h.setBlock(x, 1, 4, Blocks.OAK_LEAVES);
        ServerPlayer caster = caster(h, 2, 1, 1, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "plantbending");
        h.assertTrue(cast(caster, state, "plantbending_drain", 0f), "R must be accepted");
        h.runAfterDelay(STRIKE_WAIT, () -> {
            h.assertTrue(countBlocks(h, Blocks.OAK_LEAVES, new BlockPos(1, 1, 4), new BlockPos(3, 1, 4)) == 0,
                    "the drained leaves are gone");
            List<WaterMassConstruct> mass = inTest(h, WaterMassConstruct.class);
            h.assertTrue(mass.size() == 1 && mass.get(0).isOwnedBy(caster), "their water is held in front of the palms");
            mass.forEach(m -> m.discard());
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_MASTER)
    public static void huuVineConstructRisesForItsBender(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.GRASS_BLOCK);
        pool(h, 12, 1, 13, 2);
        ServerPlayer caster = caster(h, 4, 1, 2, 0f, 30f);
        BenderState state = water(caster, MasteryTier.MASTER, "plantbending");
        h.assertTrue(cast(caster, state, "plantbending", 1f), "hold L must be accepted");
        h.assertTrue(inTest(h, HuuVineGolem.class).isEmpty(), "it heaves up on the punch, not before");
        h.runAfterDelay(STRIKE_WAIT, () -> {
            List<HuuVineGolem> vines = inTest(h, HuuVineGolem.class);
            h.assertTrue(vines.size() == 1 && vines.get(0).isOwnedBy(caster), "Huu's vine construct must rise, owned by the bender");
            HuuVineGolem vine = vines.get(0);
            h.assertTrue(vine.isPlayerCreated(), "it is a bender's construct, never hostile to players by default");
            h.assertFalse(vine.canAttack(caster), "it never turns on its bender");
            h.assertTrue(vine.distanceTo(caster) >= 2f, "it heaves up in front of the bender, not inside them");
            h.assertTrue(vine.lifeLeft() <= com.avatarbending.core.water.PlantbendingRules.vineLifeTicks(1f)
                    && vine.lifeLeft() > com.avatarbending.core.water.PlantbendingRules.vineLifeTicks(0.5f), "it lasts for a duration");
            h.assertTrue(inTest(h, VineBindConstruct.class).isEmpty(), "a hold raises the construct instead of seizing");
            vine.discard();
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_MASTER, timeoutTicks = 240)
    public static void huuVineConstructFightsAHostile(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.GRASS_BLOCK);
        pool(h, 12, 1, 13, 2);
        ServerPlayer caster = caster(h, 4, 1, 2, 0f, 30f);
        BenderState state = water(caster, MasteryTier.MASTER, "plantbending");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 1, 8));
        float before = zombie.getHealth();
        h.assertTrue(cast(caster, state, "plantbending", 1f), "hold L must be accepted");
        h.succeedWhen(() -> {
            h.assertTrue(zombie.getHealth() < before || !zombie.isAlive(), "the vine construct must fight the hostile");
            // The golem flings what it hits, possibly out of the plot: remove both explicitly.
            h.getLevel().getEntitiesOfClass(HuuVineGolem.class, caster.getBoundingBox().inflate(48),
                    v -> v.isOwnedBy(caster)).forEach(v -> v.discard());
            zombie.discard();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_MASTER)
    public static void huuVineConstructWithersAwayAndDropsNothing(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.GRASS_BLOCK);
        pool(h, 12, 1, 13, 2);
        ServerPlayer caster = caster(h, 4, 1, 2, 0f, 30f);
        BenderState state = water(caster, MasteryTier.MASTER, "plantbending");
        cast(caster, state, "plantbending", 1f);
        h.runAfterDelay(STRIKE_WAIT, () -> {
            HuuVineGolem vine = inTest(h, HuuVineGolem.class).get(0);
            vine.bind(caster, 3);
            h.runAfterDelay(6, () -> {
                h.assertFalse(vine.isAlive(), "it withers back into the ground when its time is up");
                h.assertTrue(inTest(h, net.minecraft.world.entity.item.ItemEntity.class).isEmpty(), "no loot (master 5.4)");
                h.succeed();
            });
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_MASTER)
    public static void bendingLiquidsTurnsAPotionIntoHeldWater(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);   // no water anywhere: the potion is the only source
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "plantbending");
        h.assertFalse(cast(caster, state, "plantbending_liquids", 0f), "nothing in hand: refused");
        caster.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.POTION));
        h.assertTrue(cast(caster, state, "plantbending_liquids", 0f), "shift must be accepted with a potion in hand");
        h.assertTrue(caster.getMainHandItem().is(Items.GLASS_BOTTLE), "the potion's water is bent out of the bottle");
        h.assertTrue(inTest(h, WaterMassConstruct.class).size() == 1, "and held as a mass");
        inTest(h, WaterMassConstruct.class).forEach(m -> m.discard());
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_MASTER)
    public static void bendingLiquidsTakesTheWaterOutOfAStew(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "plantbending");
        caster.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MUSHROOM_STEW));
        h.assertTrue(cast(caster, state, "plantbending_liquids", 0f), "a stew is a water-bearing liquid");
        h.assertTrue(caster.getMainHandItem().is(Items.BOWL), "the bowl is left empty");
        inTest(h, WaterMassConstruct.class).forEach(m -> m.discard());
        h.succeed();
    }
}
