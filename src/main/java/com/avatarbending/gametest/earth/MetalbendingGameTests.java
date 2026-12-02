package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.earth.Metalbending;
import com.avatarbending.ability.earth.MetalbendingCloud;
import com.avatarbending.core.earth.ShardFan;
import com.avatarbending.ability.earth.MetalbendingCreepingMetal;
import com.avatarbending.ability.earth.MetalbendingMetalArmor;
import com.avatarbending.core.ChargeClock;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.registry.EarthItems;
import com.avatarbending.world.earth.EarthBindings;
import com.avatarbending.world.earth.EarthStatuses;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * Plan 3B Task 18: Metalbending (#13) through the real AbilityCaster. Test players are never ticked,
 * so status ticks are driven directly; the squeeze/lift/shove timings are the real scheduler's.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class MetalbendingGameTests {
    /** One tick after the metal has been lifted (squeeze over). */
    private static final int LIFTED = Metalbending.SQUEEZE_TICKS + 2;
    /** One tick after the shove. */
    private static final int SHOVED = Metalbending.STRIKE_TICKS + 2;

    private MetalbendingGameTests() {}

    /** The shards of one bender (tests of this batch run side by side, so other benders' fans may fly through the arena). */
    private static List<EarthBlockConstruct> shards(GameTestHelper h, ServerPlayer owner) {
        return EarthTestSupport.entities(h, EarthBlockConstruct.class).stream()
                .filter(c -> c.getType() == EarthEntities.EARTH_SHARD.get() && c.owner() == owner).toList();
    }

    private static List<EarthBlockConstruct> blocks(GameTestHelper h) {
        return EarthTestSupport.entities(h, EarthBlockConstruct.class).stream()
                .filter(c -> c.getType() == EarthEntities.EARTH_BLOCK.get()).toList();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "metalbending", timeoutTicks = 60)
    public static void metalbendingHurlsIronOnlyForMetalbenders(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        h.setBlock(8, 4, 4, Blocks.IRON_BLOCK);
        ServerPlayer plain = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(plain, MasteryTier.MASTER, "earth_fists");
        h.assertFalse(EarthTestSupport.cast(plain, "metalbending", 0f), "a master who never learned metalbending cannot cast it");
        h.assertTrue(EarthTestSupport.at(h, 8, 4, 4).is(Blocks.IRON_BLOCK), "and the iron does not move");

        ServerPlayer metal = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(metal, MasteryTier.MASTER, "metalbending");
        h.assertTrue(EarthTestSupport.cast(metal, "metalbending", 0f), "a metalbender casts");
        // The signature beat: the hands squeeze first and NOTHING moves until the squeeze is over.
        h.runAtTickTime(Metalbending.SQUEEZE_TICKS - 2, () -> {
            h.assertTrue(EarthTestSupport.at(h, 8, 4, 4).is(Blocks.IRON_BLOCK), "during the squeeze the iron has not moved");
            h.assertTrue(blocks(h).isEmpty(), "and no construct exists yet");
        });
        h.runAtTickTime(LIFTED, () -> {
            h.assertTrue(EarthTestSupport.at(h, 8, 4, 4).isAir(), "after the squeeze the iron block is lifted out of the ground");
            List<EarthBlockConstruct> held = blocks(h);
            h.assertTrue(held.size() == 1 && held.get(0).carried().is(Blocks.IRON_BLOCK) && held.get(0).resolves(),
                    "it flies as real iron that will land as a block");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "metalbending", timeoutTicks = 60)
    public static void metalbendingNeverBendsNetherite(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        h.setBlock(8, 4, 4, Blocks.NETHERITE_BLOCK);
        // Looking straight at the block (45 degrees down), so a bender that COULD bend it would aim at it.
        ServerPlayer metal = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 45f);
        EarthTestSupport.earthbender(metal, MasteryTier.MASTER, "metalbending");
        EarthTestSupport.cast(metal, "metalbending", 0f);
        h.runAtTickTime(LIFTED, () -> {
            h.assertTrue(EarthTestSupport.at(h, 8, 4, 4).is(Blocks.NETHERITE_BLOCK), "platinum never bends");
            h.assertTrue(EarthTestSupport.entities(h, EarthBlockConstruct.class).isEmpty(), "and nothing is lifted");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "metalbending", timeoutTicks = 60)
    public static void ironshardCloudFansShardsFromCarriedIron(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer metal = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(metal, MasteryTier.MASTER, "metalbending");
        metal.getInventory().add(new ItemStack(Items.IRON_NUGGET, ShardFan.CLOUD));

        EarthTestSupport.cast(metal, "metalbending", 1f);

        List<EarthBlockConstruct> s = shards(h, metal);
        h.assertTrue(s.size() == ShardFan.CLOUD, "the whole cloud fans out, got " + s.size());
        h.assertTrue(s.stream().noneMatch(EarthBlockConstruct::resolves), "shards never become blocks");
        h.assertTrue(metal.getInventory().countItem(Items.IRON_NUGGET) == 0, "the nuggets became the shards");
        h.runAtTickTime(SHOVED, () -> {
            h.assertTrue(shards(h, metal).stream().allMatch(c -> c.mode() == EarthBlockConstruct.Mode.FLY),
                    "on the shove the whole fan flies");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "metalbending", timeoutTicks = 60)
    public static void ironshardCloudShattersAimedMetalWhenEmptyHanded(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        h.setBlock(8, 6, 5, Blocks.IRON_BLOCK);
        ServerPlayer metal = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(metal, MasteryTier.MASTER, "metalbending");

        EarthTestSupport.cast(metal, "metalbending", 1f);

        h.assertTrue(EarthTestSupport.at(h, 8, 6, 5).isAir(), "the aimed iron block shatters");
        h.assertTrue(shards(h, metal).size() == ShardFan.CLOUD, "into a full cloud of shards");
        h.assertTrue(shards(h, metal).stream().allMatch(c -> c.carried().is(Blocks.IRON_BLOCK)), "drawn as the real metal");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "metalbending", timeoutTicks = 200)
    public static void theHeldCloudGathersShardsWithoutSpendingTheIron(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer metal = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(metal, MasteryTier.MASTER, "metalbending");
        ServerPlayer bare = EarthTestSupport.caster(h, 4.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(bare, MasteryTier.MASTER, "metalbending");
        metal.getInventory().add(new ItemStack(Items.IRON_INGOT, 1));
        int from = Metalbending.GATHER_FROM;
        int full = ChargeClock.MAX_CHARGE_TICKS;
        for (int k = 0; k <= full - from; k++) {
            final int held = from + k;
            h.runAtTickTime(1 + k, () -> {
                MetalbendingCloud.charging(metal, held);
                MetalbendingCloud.charging(bare, held);
            });
        }
        h.runAtTickTime(3, () -> h.assertTrue(shards(h, metal).size() == 1, "the first shard comes loose when the hold begins, got " + shards(h, metal).size()));
        h.runAtTickTime(full - from + 2, () -> {
            List<EarthBlockConstruct> cloud = shards(h, metal);
            h.assertTrue(cloud.size() == ShardFan.CLOUD, "a full hold has gathered the whole cloud (none for the bender with no metal), got " + cloud.size());
            h.assertTrue(cloud.stream().allMatch(c -> c.mode() == EarthBlockConstruct.Mode.HELD), "hanging in front of the bender");
            h.assertTrue(metal.getInventory().countItem(Items.IRON_INGOT) == 1, "nothing is spent while the key is held");
            EarthTestSupport.cast(metal, "metalbending", 1f);
            h.assertTrue(shards(h, metal).size() == ShardFan.CLOUD, "the release takes over the gathered shards instead of making new ones");
            h.assertTrue(metal.getInventory().countItem(Items.IRON_INGOT) == 0, "the cast takes the iron");
        });
        h.runAtTickTime(full - from + 2 + Metalbending.STRIKE_TICKS + 2, () -> {
            h.assertTrue(shards(h, metal).stream().allMatch(c -> c.mode() == EarthBlockConstruct.Mode.FLY), "and fans them out on the shove");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "metalbending", timeoutTicks = 60)
    public static void cableGrapplePullsTheBenderToTheWall(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        for (int x = 4; x <= 12; x++) {
            for (int y = 5; y <= 9; y++) h.setBlock(x, y, 13, Blocks.STONE);
        }
        ServerPlayer withSpool = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(withSpool, MasteryTier.MASTER, "metalbending");
        withSpool.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(EarthItems.METAL_CABLE_SPOOL.get()));
        EarthTestSupport.cast(withSpool, "metalbending", 0f);

        ServerPlayer without = EarthTestSupport.caster(h, 4.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(without, MasteryTier.MASTER, "metalbending");
        EarthTestSupport.cast(without, "metalbending", 0f);
        h.runAtTickTime(SHOVED, () -> {
            h.assertTrue(withSpool.getDeltaMovement().z > 0.5, "the cable pulls the bender toward the wall, dz=" + withSpool.getDeltaMovement().z);
            h.assertTrue(without.getDeltaMovement().z < 0.1, "without a spool there is no grapple");
            h.succeed();
        });
    }

    private static void ironLine(GameTestHelper h, int gapZ) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        for (int z = 2; z <= 11; z++) if (z != gapZ) h.setBlock(8, 4, z, Blocks.IRON_BLOCK);
    }

    private static final int RACED = MetalbendingCreepingMetal.SQUEEZE_TICKS + 30;

    @GameTest(template = EarthTestSupport.ARENA, batch = "metalbending", timeoutTicks = 100)
    public static void creepingMetalRacesAlongIronToTheTarget(GameTestHelper h) {
        ironLine(h, -1);
        ServerPlayer metal = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 8f);
        EarthTestSupport.earthbender(metal, MasteryTier.MASTER, "metalbending");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 10));
        h.runAtTickTime(2, () -> EarthTestSupport.cast(metal, "metalbending_creeping_metal", 0f));
        h.runAtTickTime(2 + MetalbendingCreepingMetal.SQUEEZE_TICKS - 3, () ->
                h.assertTrue(husk.getHealth() == husk.getMaxHealth() && !EarthBindings.isBound(husk), "the ripple has not started during the squeeze"));
        h.runAtTickTime(RACED, () -> {
            h.assertTrue(husk.getHealth() < husk.getMaxHealth(), "the ripple strikes the target at the end of the metal");
            h.assertTrue(EarthBindings.isBound(husk), "and the metal snaps around its feet");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "metalbending", timeoutTicks = 100)
    public static void creepingMetalNeedsAnUnbrokenPath(GameTestHelper h) {
        ironLine(h, 6);
        ServerPlayer metal = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 8f);
        EarthTestSupport.earthbender(metal, MasteryTier.MASTER, "metalbending");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 10));
        h.runAtTickTime(2, () -> EarthTestSupport.cast(metal, "metalbending_creeping_metal", 0f));
        h.runAtTickTime(RACED, () -> {
            h.assertTrue(husk.getHealth() == husk.getMaxHealth(), "a gap in the metal stops the ripple");
            h.assertFalse(EarthBindings.isBound(husk), "nothing binds the target");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "metalbending", timeoutTicks = 80)
    public static void metalArmorCountsMeteoriteDoubleAndEndsWithoutMetal(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer metal = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 0f);
        EarthTestSupport.earthbender(metal, MasteryTier.MASTER, "metalbending");
        double base = metal.getAttributeValue(Attributes.ARMOR);
        metal.getInventory().add(new ItemStack(Items.IRON_INGOT, 2));
        metal.getInventory().add(new ItemStack(EarthItems.METEORITE_INGOT.get(), 1));

        EarthTestSupport.cast(metal, "metalbending_metal_armor", 0f);
        h.runAtTickTime(MetalbendingMetalArmor.SQUEEZE_TICKS - 2, () ->
                h.assertTrue(Math.abs(metal.getAttributeValue(Attributes.ARMOR) - base) < 1e-6, "the plates close only after the squeeze"));
        h.runAtTickTime(MetalbendingMetalArmor.SQUEEZE_TICKS + 2, () -> {
            h.assertTrue(Math.abs(metal.getAttributeValue(Attributes.ARMOR) - (base + 8)) < 1e-6,
                    "two iron + one meteorite ingot = 8 armor points, got " + (metal.getAttributeValue(Attributes.ARMOR) - base));
            h.assertTrue(metal.getInventory().countItem(Items.IRON_INGOT) == 2, "the armor does not consume its ingots (P-24)");

            metal.getInventory().clearContent();
            EarthStatuses.tick(metal);
            h.assertFalse(EarthStatuses.has(metal, EarthStatus.METAL_ARMOR), "with no metal carried the armor falls away");
            h.assertTrue(Math.abs(metal.getAttributeValue(Attributes.ARMOR) - base) < 1e-6, "and the armor bonus is gone");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "metalbending", timeoutTicks = 60)
    public static void metalArmorNeedsCarriedMetal(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer metal = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 0f);
        EarthTestSupport.earthbender(metal, MasteryTier.MASTER, "metalbending");
        EarthTestSupport.cast(metal, "metalbending_metal_armor", 0f);
        h.runAtTickTime(MetalbendingMetalArmor.SQUEEZE_TICKS + 2, () -> {
            h.assertFalse(EarthStatuses.has(metal, EarthStatus.METAL_ARMOR), "no metal on the bender, no armor");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "metalbending", timeoutTicks = 80)
    public static void lineSkatingRidesAChain(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        for (int z = 1; z <= 14; z++) h.setBlock(8, 8, z, Blocks.CHAIN);
        ServerPlayer metal = EarthTestSupport.caster(h, 8.5, 9.0, 3.5, 0f, 0f);
        EarthTestSupport.earthbender(metal, MasteryTier.MASTER, "metalbending");
        metal.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(EarthItems.METAL_CABLE_SPOOL.get()));
        EarthTestSupport.cast(metal, "metalbending_metal_armor", 0f);
        h.runAtTickTime(MetalbendingMetalArmor.SQUEEZE_TICKS + 2, () -> {
            h.assertTrue(EarthStatuses.has(metal, EarthStatus.LINE_SKATING), "with a spool, shift is line skating");
            metal.setOnGround(false);

            EarthStatuses.tick(metal);
            h.assertTrue(metal.isNoGravity() && metal.getDeltaMovement().z > 0.5, "the bender rides the chain along the look");

            metal.setShiftKeyDown(true);
            EarthStatuses.tick(metal);
            h.assertFalse(metal.isNoGravity(), "sneaking lets go of the line");
            h.succeed();
        });
    }

    // ---- review fixes: metal-only aiming, caster gating, consumption, creeping-metal end, spool, armor ----

    @GameTest(template = EarthTestSupport.ARENA, batch = "metalbending", timeoutTicks = 60)
    public static void ironshardCloudDoesNotShatterAimedStone(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        h.setBlock(8, 6, 5, Blocks.STONE);
        ServerPlayer metal = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(metal, MasteryTier.MASTER, "metalbending");

        EarthTestSupport.cast(metal, "metalbending", 1f);

        h.assertTrue(EarthTestSupport.at(h, 8, 6, 5).is(Blocks.STONE), "an aimed stone block is not metal: it stays");
        h.assertTrue(shards(h, metal).isEmpty(), "and no shards come of it");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "metalbending", timeoutTicks = 60)
    public static void hurlDoesNotSqueezeNonMetal(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        h.setBlock(8, 6, 5, Blocks.STONE);
        ServerPlayer metal = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(metal, MasteryTier.MASTER, "metalbending");
        EarthTestSupport.cast(metal, "metalbending", 0f);
        h.runAtTickTime(LIFTED, () -> {
            h.assertTrue(EarthTestSupport.at(h, 8, 6, 5).is(Blocks.STONE), "stone is not metal: the squeeze finds nothing");
            h.assertTrue(blocks(h).isEmpty(), "and nothing is lifted");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "metalbending", timeoutTicks = 60)
    public static void ironshardCloudFizzlesForANonMetalbender(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        h.setBlock(8, 6, 5, Blocks.IRON_BLOCK);
        ServerPlayer plain = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(plain, MasteryTier.MASTER, "earth_fists");
        plain.getInventory().add(new ItemStack(Items.IRON_INGOT, 2));
        plain.getInventory().add(new ItemStack(Items.IRON_NUGGET, 6));

        h.assertFalse(EarthTestSupport.cast(plain, "metalbending", 1f), "a bender who never learned metalbending cannot loose the cloud");
        h.assertTrue(plain.getInventory().countItem(Items.IRON_INGOT) == 2
                && plain.getInventory().countItem(Items.IRON_NUGGET) == 6, "none of the carried iron is spent");
        h.assertTrue(EarthTestSupport.at(h, 8, 6, 5).is(Blocks.IRON_BLOCK), "the aimed iron stays");
        h.assertTrue(shards(h, plain).isEmpty(), "and no shard exists");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "metalbending", timeoutTicks = 60)
    public static void ironshardCloudConsumesOneIngotAndKeepsTheNuggets(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer metal = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(metal, MasteryTier.MASTER, "metalbending");
        metal.getInventory().add(new ItemStack(Items.IRON_INGOT, 2));
        metal.getInventory().add(new ItemStack(Items.IRON_NUGGET, 4));
        EarthTestSupport.cast(metal, "metalbending", 1f);
        h.assertTrue(metal.getInventory().countItem(Items.IRON_INGOT) == 1, "one ingot is spent on the cloud");
        h.assertTrue(metal.getInventory().countItem(Items.IRON_NUGGET) == 4, "ingots come first: the nuggets are kept");
        h.assertTrue(shards(h, metal).size() == ShardFan.CLOUD, "and a full cloud of shards is loosed");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "metalbending", timeoutTicks = 100)
    public static void creepingMetalMissesATargetThatLeftTheRippleEnd(GameTestHelper h) {
        ironLine(h, -1);
        ServerPlayer metal = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 8f);
        EarthTestSupport.earthbender(metal, MasteryTier.MASTER, "metalbending");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 10));
        h.runAtTickTime(2, () -> EarthTestSupport.cast(metal, "metalbending_creeping_metal", 0f));
        // The ripple runs to where the target stood; it steps two blocks aside before the metal arrives.
        h.runAtTickTime(2 + MetalbendingCreepingMetal.SQUEEZE_TICKS - 2, () -> {
            Vec3 at = h.absoluteVec(new Vec3(10.5, 5, 10.5));
            husk.teleportTo(at.x, at.y, at.z);
        });
        h.runAtTickTime(RACED, () -> {
            h.assertTrue(husk.getHealth() == husk.getMaxHealth(), "the ripple end is two blocks from the target: no strike");
            h.assertFalse(EarthBindings.isBound(husk), "and nothing binds it");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "metalbending", timeoutTicks = 100)
    public static void creepingMetalNeedsMetalToRunOn(GameTestHelper h) {
        // Plain stone floor, no iron anywhere: the ripple has nothing to travel along (no hard-wired cells).
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer metal = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 8f);
        EarthTestSupport.earthbender(metal, MasteryTier.MASTER, "metalbending");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 10));
        h.runAtTickTime(2, () -> EarthTestSupport.cast(metal, "metalbending_creeping_metal", 0f));
        h.runAtTickTime(RACED, () -> {
            h.assertTrue(husk.getHealth() == husk.getMaxHealth() && !EarthBindings.isBound(husk), "no metal, no ripple");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "metalbending", timeoutTicks = 60)
    public static void cableGrappleLetsGoWhenTheSpoolIsPutAway(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        for (int x = 4; x <= 12; x++) {
            for (int y = 5; y <= 9; y++) h.setBlock(x, y, 13, Blocks.STONE);
        }
        ServerPlayer metal = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(metal, MasteryTier.MASTER, "metalbending");
        metal.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(EarthItems.METAL_CABLE_SPOOL.get()));
        EarthTestSupport.cast(metal, "metalbending", 0f);
        h.runAtTickTime(2, () -> metal.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY));
        h.runAtTickTime(SHOVED, () -> {
            h.assertTrue(metal.getDeltaMovement().z < 0.1, "the spool left the hand during the squeeze: no pull");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "metalbending", timeoutTicks = 80)
    public static void metalArmorCapsAtFourIngotEquivalentsAndLeavesWithTheBender(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer metal = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 0f);
        EarthTestSupport.earthbender(metal, MasteryTier.MASTER, "metalbending");
        double base = metal.getAttributeValue(Attributes.ARMOR);
        double baseKb = metal.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        metal.getInventory().add(new ItemStack(Items.IRON_INGOT, 30));
        EarthTestSupport.cast(metal, "metalbending_metal_armor", 0f);
        h.runAtTickTime(MetalbendingMetalArmor.SQUEEZE_TICKS + 2, () -> {
            h.assertTrue(Math.abs(metal.getAttributeValue(Attributes.ARMOR) - (base + 8)) < 1e-6,
                    "thirty ingots still give only 8 armor points (four equivalents), got "
                            + (metal.getAttributeValue(Attributes.ARMOR) - base));
            // Death, logout and a dimension change all end every earth status for the player.
            EarthStatuses.clearAll(metal);
            h.assertTrue(Math.abs(metal.getAttributeValue(Attributes.ARMOR) - base) < 1e-6, "the armor modifier is removed");
            h.assertTrue(Math.abs(metal.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) - baseKb) < 1e-6,
                    "and so is the knockback resistance");
            h.succeed();
        });
    }
}
