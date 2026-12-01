package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.DustCloudRules;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.entity.earth.DustCloudConstruct;
import com.avatarbending.entity.earth.DustStepConstruct;
import com.avatarbending.gametest.AbilityGameTestSupport;
import com.avatarbending.registry.EarthItems;
import com.avatarbending.world.earth.DustSteppingBehaviour;
import com.avatarbending.world.earth.EarthStatuses;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * Plan 3B Task 14: Dust Cloud (#10) through the real AbilityCaster. Status ticks are driven directly
 * ({@link EarthStatuses#tick}) and test players are moved by hand: they are never ticked.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class DustCloudGameTests {

    private DustCloudGameTests() {}

    private static List<DustCloudConstruct> clouds(GameTestHelper h) {
        return EarthTestSupport.entities(h, DustCloudConstruct.class);
    }

    private static List<DustStepConstruct> pillars(GameTestHelper h) {
        return EarthTestSupport.entities(h, DustStepConstruct.class);
    }

    /**
     * The floor up to {@code topY} AND clear air above it to the top of the arena: the plot sits under
     * natural terrain, and gravel, sand or water above an open cell would fall into the test volume.
     */
    private static void ground(GameTestHelper h, net.minecraft.world.level.block.Block block, int topY) {
        EarthTestSupport.ground(h, block, topY);
        for (int x = 0; x < EarthTestSupport.SIZE_X; x++) {
            for (int z = 0; z < EarthTestSupport.SIZE_Z; z++) {
                for (int y = topY + 1; y < EarthTestSupport.SIZE_Y; y++) h.setBlock(x, y, z, Blocks.AIR);
            }
        }
    }

    private static void ticks(ServerPlayer p, int n) {
        for (int i = 0; i < n; i++) EarthStatuses.tick(p);
    }

    // ------------------------------------------------------------------ dust cloud (L)

    @GameTest(template = EarthTestSupport.ARENA, batch = "dust_cloud", timeoutTicks = 90)
    public static void dustCloudBlindsTheSightedOnly(GameTestHelper h) {
        ground(h, Blocks.DIRT, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f); // facing +z
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "dust_cloud");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 6));
        LivingEntity goggled = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(10, 5, 5));
        goggled.setItemSlot(EquipmentSlot.HEAD, new ItemStack(EarthItems.SI_WONG_SANDBENDER_HELMET.get()));
        LivingEntity outside = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 14));
        // Test players are detached (not in the level's entity list): the player rules are checked
        // through the same predicate the cloud applies.
        ServerPlayer seer = EarthTestSupport.caster(h, 6.5, 5, 5.5, 0f, 0f);
        EarthStatuses.apply(seer, EarthStatus.SEISMIC_SENSE, EarthStatuses.INDEFINITE, 1f);
        ServerPlayer goggledPlayer = EarthTestSupport.caster(h, 10.5, 5, 5.5, 0f, 0f);
        goggledPlayer.setItemSlot(EquipmentSlot.HEAD, new ItemStack(EarthItems.SI_WONG_SANDBENDER_HELMET.get()));
        ServerPlayer sighted = EarthTestSupport.caster(h, 9.5, 5, 3.5, 0f, 0f);

        h.assertTrue(EarthTestSupport.cast(caster, "dust_cloud", 0f), "the cast must be accepted");

        // The cloud rolls up on the last stamp (tick 23) and billows out over CLOUD_GROW_TICKS.
        h.runAtTickTime(60, () -> {
            h.assertTrue(clouds(h).size() == 1, "one cloud is raised, got " + clouds(h).size());
            DustCloudConstruct cloud = clouds(h).get(0);
            h.assertTrue(husk.hasEffect(MobEffects.BLINDNESS), "a creature in the cloud is blinded");
            h.assertFalse(goggled.hasEffect(MobEffects.BLINDNESS), "Si Wong goggles keep the sand out");
            h.assertFalse(outside.hasEffect(MobEffects.BLINDNESS), "a creature outside the cloud sees");
            h.assertTrue(cloud.contains(sighted) && DustCloudConstruct.blinds(sighted, caster.getUUID()),
                    "a sighted player in the cloud is blinded");
            h.assertFalse(DustCloudConstruct.blinds(goggledPlayer, caster.getUUID()), "a player in goggles is not");
            h.assertFalse(DustCloudConstruct.blinds(seer, caster.getUUID()), "seismic sense sees through the dust");
            h.assertFalse(DustCloudConstruct.blinds(caster, caster.getUUID()), "the cloud never blinds its maker");
            h.assertTrue(EarthTestSupport.count(h, Blocks.DIRT, 4) == EarthTestSupport.SIZE_X * EarthTestSupport.SIZE_Z,
                    "raising dust takes no block from the ground");
            EarthStatuses.clearAll(seer);
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "dust_cloud", timeoutTicks = 60)
    public static void dustCloudStampsBeforeItRises(GameTestHelper h) {
        ground(h, Blocks.DIRT, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "dust_cloud");
        h.assertTrue(EarthTestSupport.cast(caster, "dust_cloud", 0f), "the cast must be accepted");
        int lastStamp = com.avatarbending.ability.earth.DustCloud.STAMP_TICKS[com.avatarbending.ability.earth.DustCloud.STAMP_TICKS.length - 1];
        h.runAtTickTime(lastStamp - 3, () -> h.assertTrue(clouds(h).isEmpty(),
                "the first stamps only kick dust at the foot: no cloud before the last stamp"));
        h.runAtTickTime(lastStamp + 4, () -> {
            h.assertTrue(clouds(h).size() == 1, "the cloud rolls up on the last stamp, got " + clouds(h).size());
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "dust_cloud", timeoutTicks = 60)
    public static void dustCloudHidesTheBenderFromCreatures(GameTestHelper h) {
        ground(h, Blocks.DIRT, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 4.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "dust_cloud");
        ServerPlayer other = EarthTestSupport.caster(h, 2.5, 5, 14.5, 0f, 0f); // far outside the cloud
        Mob zombie = (Mob) h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(8, 5, 13));
        zombie.setTarget(caster);
        h.assertTrue(zombie.getTarget() == caster, "setup: the zombie is hunting the bender");

        EarthTestSupport.cast(caster, "dust_cloud", 0f);

        h.runAtTickTime(40, () -> {
            h.assertFalse(zombie.hasEffect(MobEffects.BLINDNESS), "setup: the zombie stands outside the cloud");
            h.assertTrue(zombie.getTarget() == null, "the cloud hides the bender: the zombie loses its target");
            zombie.setTarget(caster);
            h.assertTrue(zombie.getTarget() == null, "and cannot pick a target hidden in the cloud");
            zombie.setTarget(other);
            h.assertTrue(zombie.getTarget() == other, "control: a target in the open can still be picked");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "dust_cloud", timeoutTicks = 40)
    public static void dustCloudNeedsEarthUnderfoot(GameTestHelper h) {
        ground(h, Blocks.OAK_PLANKS, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "dust_cloud");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 5));
        EarthTestSupport.cast(caster, "dust_cloud", 0f);
        h.runAtTickTime(30, () -> {
            h.assertTrue(clouds(h).isEmpty(), "wood is not earth: no dust cloud rises");
            h.assertFalse(husk.hasEffect(MobEffects.BLINDNESS), "and nobody is blinded");
            h.succeed();
        });
    }

    // ------------------------------------------------------------------ summon the storm (R)

    @GameTest(template = EarthTestSupport.ARENA, batch = "dust_cloud")
    public static void summonTheStormAbradesWhoeverClosesIn(GameTestHelper h) {
        ground(h, Blocks.SAND, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "dust_cloud");
        LivingEntity near = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 10));
        LivingEntity goggled = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(7, 5, 7));
        goggled.setItemSlot(EquipmentSlot.HEAD, new ItemStack(EarthItems.SI_WONG_SANDBENDER_HELMET.get()));
        LivingEntity far = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(14, 5, 14));
        float nearStart = near.getHealth();
        float goggledStart = goggled.getHealth();
        float farStart = far.getHealth();

        h.assertTrue(EarthTestSupport.cast(caster, "dust_cloud_summon_the_storm", 0f), "the cast must be accepted");
        h.assertTrue(EarthStatuses.has(caster, EarthStatus.SUMMON_THE_STORM), "the storm is up");
        ticks(caster, DustCloudRules.STORM_INTERVAL);

        h.assertTrue(near.getHealth() < nearStart, "grit abrades a creature beside the bender");
        h.assertTrue(near.hasEffect(MobEffects.BLINDNESS), "and flashes its eyes full of sand");
        h.assertTrue(goggled.getHealth() < goggledStart, "goggles do not stop the grit ...");
        h.assertFalse(goggled.hasEffect(MobEffects.BLINDNESS), "... but keep it out of the eyes");
        h.assertTrue(far.getHealth() == farStart, "the storm is close around the bender only");
        h.assertTrue(caster.getHealth() == caster.getMaxHealth(), "and never touches the bender");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "dust_cloud")
    public static void summonTheStormNeedsEarthUnderfoot(GameTestHelper h) {
        ground(h, Blocks.OAK_PLANKS, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "dust_cloud");
        EarthTestSupport.cast(caster, "dust_cloud_summon_the_storm", 0f);
        h.assertFalse(EarthStatuses.has(caster, EarthStatus.SUMMON_THE_STORM), "no grit to summon from wood");
        h.succeed();
    }

    // ------------------------------------------------------------------ dust-stepping (shift)

    @GameTest(template = EarthTestSupport.ARENA, batch = "dust_cloud", timeoutTicks = 100)
    public static void dustSteppingRaisesAThinPillarToTheFoot(GameTestHelper h) {
        ground(h, Blocks.SANDSTONE, 4);
        AbilityGameTestSupport.whenPlotHeld(h, () -> {
            var items0 = EarthTestSupport.itemIds(h); // neighbour plots' stray items are not ours
            ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 8, 4.5, 0f, 0f); // three blocks over the floor
            EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "dust_cloud");
            caster.setOnGround(false);
            h.assertTrue(EarthTestSupport.cast(caster, "dust_cloud_dust_stepping", 0f), "the cast must be accepted");
            h.assertTrue(DustSteppingBehaviour.climbing(caster), "the cast climbs into the air");

            ticks(caster, DustCloudRules.CLIMB_STRIDE_TICKS);

            h.assertTrue(caster.isNoGravity(), "earth holds the bender up");
            List<DustStepConstruct> steps = pillars(h);
            h.assertTrue(steps.size() == 1, "one pillar for the first stride, got " + steps.size());
            DustStepConstruct step = steps.get(0);
            double floorTop = h.absolutePos(new BlockPos(0, 5, 0)).getY();
            h.assertTrue(Math.abs(step.getY() - floorTop) < 0.01, "the pillar stands on the floor, base at " + step.getY());
            double top = step.getY() + step.height();
            h.assertTrue(top > caster.getY() - 0.01 && top < caster.getY() + 0.5,
                    "and reaches up to the foot: top " + top + ", feet " + caster.getY());
            h.assertTrue(step.carried().is(Blocks.SANDSTONE), "made of the ground's own block");
            for (int y = 5; y <= 9; y++) {
                h.assertTrue(EarthTestSupport.count(h, Blocks.SANDSTONE, y) == 0, "no real block is placed (y " + y + ")");
            }
            h.runAtTickTime(AbilityGameTestSupport.PLOT_HELD_SETTLE_TICKS + DustStepConstruct.LIFE + 5, () -> {
                h.assertTrue(step.isRemoved(), "the pillar sinks away");
                h.assertTrue(EarthTestSupport.newItemsNear(h, items0, new BlockPos(8, 5, 4), new BlockPos(8, 7, 4), new BlockPos(8, 8, 4)) == 0, "and leaves nothing behind");
                h.succeed();
            });
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "dust_cloud")
    public static void dustSteppingWalksOnAirAPillarPerStride(GameTestHelper h) {
        ground(h, Blocks.STONE, 4);
        AbilityGameTestSupport.whenPlotHeld(h, () -> {
            ServerPlayer caster = EarthTestSupport.caster(h, 3.5, 8, 8.5, -90f, 0f); // facing +x
            EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "dust_cloud");
            caster.setOnGround(false);
            EarthTestSupport.cast(caster, "dust_cloud_dust_stepping", 0f);
            ticks(caster, DustCloudRules.CLIMB_TICKS + 1);
            h.assertFalse(DustSteppingBehaviour.climbing(caster), "setup: the climb is over");
            int afterClimb = pillars(h).size();
            h.assertTrue(afterClimb == DustCloudRules.CLIMB_STRIDES, "a pillar under each climbing stride, got " + afterClimb);

            // Walk 0.2 blocks a tick along +x for 16 ticks (3.2 blocks): about four strides at the cadence.
            for (int i = 0; i < 16; i++) {
                caster.setPos(caster.getX() + 0.2, caster.getY(), caster.getZ());
                EarthStatuses.tick(caster);
            }
            int walked = pillars(h).size() - afterClimb;
            h.assertTrue(walked >= 2 && walked <= 3, "a pillar per stride at an unhurried cadence, got " + walked);
            h.assertTrue(caster.isNoGravity(), "the bender walks on air");

            caster.setShiftKeyDown(true);
            EarthStatuses.tick(caster);
            h.assertFalse(caster.isNoGravity(), "sneaking lets the bender sink");
            caster.setShiftKeyDown(false);
            EarthStatuses.tick(caster);
            h.assertTrue(caster.isNoGravity(), "letting go of sneak stands them on air again");

            EarthStatuses.clear(caster, EarthStatus.DUST_STEPPING);
            h.assertFalse(caster.isNoGravity(), "when dust-stepping ends gravity comes back");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "dust_cloud")
    public static void dustSteppingNeedsEarthBelow(GameTestHelper h) {
        ground(h, Blocks.STONE, 4);
        for (int x = 0; x < EarthTestSupport.SIZE_X; x++) {
            for (int z = 0; z < EarthTestSupport.SIZE_Z; z++) h.setBlock(x, 5, z, Blocks.OAK_PLANKS);
        }
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 6, 8.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "dust_cloud");
        EarthTestSupport.cast(caster, "dust_cloud_dust_stepping", 0f);
        h.assertFalse(EarthStatuses.has(caster, EarthStatus.DUST_STEPPING), "no pillar can rise out of wood");
        h.assertFalse(caster.isNoGravity(), "and nothing holds the bender up");

        // Walking off earth onto wood mid-step: the support is gone.
        ServerPlayer stepper = EarthTestSupport.caster(h, 8.5, 9, 8.5, 0f, 0f);
        EarthTestSupport.earthbender(stepper, MasteryTier.ADEPT, "dust_cloud");
        EarthStatuses.apply(stepper, EarthStatus.DUST_STEPPING, 100, 1f);
        EarthStatuses.tick(stepper);
        h.assertFalse(stepper.isNoGravity(), "over wood, dust-stepping holds nobody up");
        EarthStatuses.clearAll(stepper);
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "dust_cloud")
    public static void dustSteppingEndsRockShoes(GameTestHelper h) {
        ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "dust_cloud", "rock_gloves");
        EarthTestSupport.cast(caster, "rock_gloves_rock_shoes", 0f);
        h.assertTrue(EarthStatuses.has(caster, EarthStatus.ROCK_SHOES), "setup: rock shoes on");
        EarthTestSupport.cast(caster, "dust_cloud_dust_stepping", 0f);
        h.assertFalse(EarthStatuses.has(caster, EarthStatus.ROCK_SHOES), "dust-stepping replaces the shoes");
        h.assertTrue(EarthStatuses.has(caster, EarthStatus.DUST_STEPPING), "and is on");
        EarthTestSupport.cast(caster, "rock_gloves_magnetization", 0f);
        h.assertFalse(EarthStatuses.has(caster, EarthStatus.DUST_STEPPING), "magnetization replaces dust-stepping");
        EarthStatuses.clearAll(caster);
        h.succeed();
    }
}
