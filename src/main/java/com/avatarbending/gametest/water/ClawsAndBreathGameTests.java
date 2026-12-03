package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.water.ArmBinding;
import com.avatarbending.ability.water.WaterDefenseHandler;
import com.avatarbending.ability.water.WaterPlanHooks;
import com.avatarbending.ability.water.WaterStrikes;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.CondensationRules;
import com.avatarbending.core.water.WaterAbilityIds;
import com.avatarbending.core.water.IceMeltData;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.IceGauntletConstruct;
import com.avatarbending.entity.water.VaporCloudConstruct;
import com.avatarbending.entity.water.WaterMassConstruct;
import com.avatarbending.entity.water.WaterProjectileConstruct;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/**
 * #5 Ice Claws and #10 Ice Breath (Plan D Task 10), every cast through {@code AbilityCaster.tryCast}:
 * condensation (both work with no source at all, Stream does not), the rake, the darts, the
 * parrying gauntlet (cut, shove, crack after three), the freezing cone on creatures and on real
 * water, the held breath's mist, the steam screen boiling real water, condensation into the skin or
 * the hand, and arm binding (the breath works bound, the claws do not). Own batch with its own
 * restore (R-INT-6).
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class ClawsAndBreathGameTests {
    public static final String BATCH_CONDENSATION = "water_claws_breath";
    /**
     * Dry-ground tests (no source anywhere): their own batch with no pools in it, because tests of one
     * batch stand side by side and a neighbour's pool can fall inside the 8-block source scan.
     */
    public static final String BATCH_DRY = "water_s2_dry";

    private ClawsAndBreathGameTests() {}

    @AfterBatch(batch = BATCH_DRY)
    public static void afterDryBatch(ServerLevel level) { afterBatch(level); }

    @AfterBatch(batch = BATCH_CONDENSATION)
    public static void afterBatch(ServerLevel level) {
        level.setDayTime(ordinaryDayTime());
        level.setWeatherParameters(6000, 0, false, false);
        level.setRainLevel(0f);
        level.setThunderLevel(0f);
        IceMeltData.get(level).clear();
    }

    // ------------------------------------------------------------------ #5 Ice Claws

    @GameTest(template = TEMPLATE, batch = BATCH_DRY)
    public static void iceClawsWorkOffCondensationAlone(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);   // no water, ice, snow or skin anywhere
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "ice_claws", "stream_the_water");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 4));
        float before = zombie.getHealth();
        h.assertFalse(cast(caster, state, "stream_the_water", 0f), "control: no source, so Stream is refused");
        h.assertTrue(cast(caster, state, "ice_claws", 0f), "Ice Claws uses very little water: condensation suffices");
        // The claws land on the release clip's strike beat, not on the press.
        h.runAfterDelay(WaterStrikes.strikeTicks(WaterAbilityIds.id("ice_claws")) + 2, () -> {
            h.assertTrue(zombie.getHealth() < before, "the claws must strike, health " + zombie.getHealth());
            h.assertTrue(zombie.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "the cut is cold: a brief slow");
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_CONDENSATION)
    public static void theRakeIsCloseWork(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "ice_claws");
        Zombie far = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 8));
        float before = far.getHealth();
        h.assertTrue(cast(caster, state, "ice_claws", 0f), "the rake is accepted even when it whiffs");
        h.runAfterDelay(WaterStrikes.strikeTicks(WaterAbilityIds.id("ice_claws")) + 2, () -> {
            h.assertTrue(far.getHealth() == before, "a creature six blocks off is out of the claws' reach");
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_CONDENSATION)
    public static void iceDartsFlyAndHit(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "ice_claws");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 8));
        float before = zombie.getHealth();
        h.assertTrue(cast(caster, state, "ice_claws_darts", 0f), "R must be accepted");
        int strike = WaterStrikes.strikeTicks(WaterAbilityIds.id("ice_claws_darts"));
        h.assertTrue(strike > 1, "the darts have a strike beat to wait for");
        h.runAfterDelay(strike - 1, () -> h.assertTrue(inTest(h, WaterProjectileConstruct.class).isEmpty(),
                "no dart may fly before the strike beat"));
        h.runAfterDelay(strike + 2, () -> {
            List<WaterProjectileConstruct> all = inTest(h, WaterProjectileConstruct.class);
            List<WaterProjectileConstruct> darts = all.stream().filter(d -> !d.isVisualOnly()).toList();
            h.assertTrue(all.size() - darts.size() == CondensationRules.SHARD_COUNT,
                    "the swarm's visual daggers must hang with them, got " + (all.size() - darts.size()));
            h.assertTrue(darts.size() == CondensationRules.DART_COUNT, "three darts must fly, got " + darts.size());
            for (WaterProjectileConstruct d : darts) {
                h.assertTrue(d.kind() == WaterProjectileConstruct.Kind.ICE_DART && d.phase() == WaterPhase.ICE,
                        "each is an ice dart");
            }
            h.succeedWhen(() -> h.assertTrue(zombie.getHealth() < before, "the darts must reach the zombie"));
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_CONDENSATION)
    public static void iceGauntletParriesMeleeAndCracksAfterThree(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "ice_claws");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 3));
        h.assertTrue(cast(caster, state, "ice_claws_gauntlet", 0f), "shift must be accepted");
        h.runAfterDelay(WaterStrikes.strikeTicks(WaterAbilityIds.id("ice_claws_gauntlet")) + 2, () -> gauntletParries(h, caster, zombie));
    }

    private static void gauntletParries(GameTestHelper h, ServerPlayer caster, Zombie zombie) {
        h.assertTrue(WaterDefenseHandler.gauntletActive(caster), "the gauntlet is sheathed");
        List<IceGauntletConstruct> sheath = inTest(h, IceGauntletConstruct.class);
        h.assertTrue(sheath.size() == 1 && sheath.get(0).phase() == WaterPhase.ICE, "an ice sheath rides the hand");

        LivingHurtEvent magic = new LivingHurtEvent(caster, h.getLevel().damageSources().magic(), 10f);
        MinecraftForge.EVENT_BUS.post(magic);
        h.assertTrue(magic.getAmount() == 10f, "only a melee blow is parried, magic got " + magic.getAmount());

        for (int i = 0; i < CondensationRules.GAUNTLET_PARRIES; i++) {
            LivingHurtEvent blow = new LivingHurtEvent(caster, h.getLevel().damageSources().mobAttack(zombie), 10f);
            MinecraftForge.EVENT_BUS.post(blow);
            h.assertTrue(Math.abs(blow.getAmount() - 10f * WaterDefenseHandler.PARRY_FACTOR) < 1e-4f,
                    "a melee blow must be parried down to " + (10f * WaterDefenseHandler.PARRY_FACTOR) + ", got " + blow.getAmount());
        }
        h.assertFalse(WaterDefenseHandler.gauntletActive(caster), "the sheath cracks after three parries");
        h.assertTrue(inTest(h, IceGauntletConstruct.class).isEmpty(), "the ice sheath is gone");
        LivingHurtEvent after = new LivingHurtEvent(caster, h.getLevel().damageSources().mobAttack(zombie), 10f);
        MinecraftForge.EVENT_BUS.post(after);
        h.assertTrue(after.getAmount() == 10f, "a cracked sheath parries nothing");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_CONDENSATION)
    public static void armsBoundTheClawsFailButTheBreathWorks(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_claws", "ice_breath");
        ArmBinding.bind(caster, 200);
        h.assertFalse(cast(caster, state, "ice_claws", 0f), "claws need arms: refused while bound");
        h.assertTrue(cast(caster, state, "ice_breath", 0f), "ice breath has zero arm motion: allowed while bound");
        h.succeed();
    }

    // ------------------------------------------------------------------ #10 Ice Breath

    @GameTest(template = TEMPLATE, batch = BATCH_CONDENSATION)
    public static void iceBreathFreezesAWaterSurfaceAndChills(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 1, 4, 3, 6);
        ServerPlayer caster = caster(h, 2, 1, 1, 0f, 35f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_breath");
        h.assertTrue(cast(caster, state, "ice_breath", 0f), "the breath must be accepted");
        int ice = countBlocks(h, Blocks.ICE, new BlockPos(1, 1, 4), new BlockPos(3, 1, 6));
        h.assertTrue(ice >= 1, "the freezing cone must turn real water to ice, froze " + ice);
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_CONDENSATION)
    public static void iceBreathChillsAndSlowsACreature(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 1, 0f, 10f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_breath");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 4));
        h.assertTrue(cast(caster, state, "ice_breath", 0f), "the breath must be accepted");
        h.assertTrue(zombie.getTicksFrozen() >= CondensationRules.BREATH_CHILL, "the breath must chill the creature in it, at "
                + zombie.getTicksFrozen());
        h.assertTrue(zombie.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "and slow it");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_CONDENSATION)
    public static void theBreathDoesNotFreezeThroughAWall(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 1, 5, 3, 6);
        for (int x = 0; x <= 4; x++) for (int y = 1; y <= 4; y++) h.setBlock(x, y, 3, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 1, 0f, 30f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_breath");
        h.assertTrue(cast(caster, state, "ice_breath", 0f), "the breath must be accepted");
        int ice = countBlocks(h, Blocks.ICE, new BlockPos(1, 1, 5), new BlockPos(3, 1, 6));
        h.assertTrue(ice == 0, "a wall stops the breath, froze " + ice);
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_CONDENSATION)
    public static void heldBreathLeavesAFreezingMist(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 30f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_breath");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 5));
        h.assertTrue(cast(caster, state, "ice_breath", 1f), "a held breath must be accepted");
        List<VaporCloudConstruct> clouds = inTest(h, VaporCloudConstruct.class);
        h.assertTrue(clouds.size() == 1 && clouds.get(0).kind() == VaporCloudConstruct.Kind.FREEZING_MIST,
                "hold L must leave a cloud of freezing mist");
        h.succeedWhen(() -> h.assertTrue(zombie.getTicksFrozen() >= zombie.getTicksRequiredToFreeze(),
                "the mist must freeze whoever stands in it solid, at " + zombie.getTicksFrozen()));
    }

    @GameTest(template = TEMPLATE, batch = BATCH_CONDENSATION)
    public static void steamScreenBoilsASourceAndBlindsInside(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 2, 4, 3, 5);
        ServerPlayer caster = caster(h, 2, 1, 1, 0f, 35f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_breath");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 7));
        h.assertTrue(cast(caster, state, "ice_breath_steam", 0f), "R must be accepted");
        int left = countBlocks(h, Blocks.WATER, new BlockPos(2, 1, 4), new BlockPos(3, 1, 5));
        h.assertTrue(left == 4 - CondensationRules.STEAM_MAX_BOIL,
                "the steam screen boils real water away, " + left + " of 4 left");
        List<VaporCloudConstruct> clouds = inTest(h, VaporCloudConstruct.class);
        h.assertTrue(clouds.size() == 1 && clouds.get(0).kind() == VaporCloudConstruct.Kind.STEAM, "a steam cloud stands");
        h.assertTrue(clouds.get(0).radius() > CondensationRules.steamRadius(0, 1f), "boiled water makes a full screen");
        h.succeedWhen(() -> h.assertTrue(zombie.hasEffect(MobEffects.BLINDNESS), "the fog must blind those inside"));
    }

    @GameTest(template = TEMPLATE, batch = BATCH_DRY)
    public static void steamWithNothingToBoilIsOnlyAWisp(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 1, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_breath");
        h.assertTrue(cast(caster, state, "ice_breath_steam", 0f), "R works off condensation");
        List<VaporCloudConstruct> clouds = inTest(h, VaporCloudConstruct.class);
        h.assertTrue(clouds.size() == 1 && clouds.get(0).radius() == CondensationRules.steamRadius(0, 1f),
                "condensation alone makes only a thin wisp");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_DRY)
    public static void condensationRefillsTheWaterSkin(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_breath");
        WaterPlanHooks.NbtSkin skins = new WaterPlanHooks.NbtSkin(s -> s.is(Items.LEATHER),
                WaterPlanHooks.DEFAULT_MAX_SKIN_CHARGES);
        WaterPlanHooks.Skin previous = WaterPlanHooks.setSkin(skins);
        try {
            ItemStack skin = new ItemStack(Items.LEATHER);
            skin.getOrCreateTag().putInt(WaterPlanHooks.CHARGES_TAG, 0);
            caster.getInventory().setItem(0, skin);
            h.assertTrue(cast(caster, state, "ice_breath_condense", 0f), "shift must be accepted with no source");
            int after = skins.charges(caster.getInventory().getItem(0));
            h.assertTrue(after == CondensationRules.CONDENSE_CHARGES, "condensing vapour must refill the skin, has " + after);
            h.assertTrue(inTest(h, WaterMassConstruct.class).isEmpty(), "the water went into the skin, not the hand");
        } finally {
            WaterPlanHooks.setSkin(previous);
        }
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_DRY)
    public static void condensationWithNoSkinGathersInTheHand(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_breath");
        h.assertTrue(cast(caster, state, "ice_breath_condense", 0f), "shift must be accepted with no source");
        List<WaterMassConstruct> masses = inTest(h, WaterMassConstruct.class);
        h.assertTrue(masses.size() == 1 && masses.get(0).phase() == WaterPhase.LIQUID,
                "with no skin the condensed water is held in the hand");
        h.succeed();
    }
}
