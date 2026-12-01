package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.SlabShacklesRules;
import com.avatarbending.entity.earth.RockBindingConstruct;
import com.avatarbending.world.earth.EarthBindings;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Plan 3B Task 10: Slab Shackles (#6) through the real AbilityCaster. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class SlabShacklesGameTests {

    private SlabShacklesGameTests() {}

    /**
     * Position independence (LANE_RULES "Process"): the test builds and seals its own volume - a
     * solid stone floor (y 0 - 4), stone walls round the plot's edge (y 5 - 12) and a stone roof
     * (y 13) - so no pit, hole or pebble this test makes is open to whatever terrain (sand, gravel,
     * water) the plot happens to sit beside or under. Everything the test uses is inside x/z 1 - 14.
     */
    private static void arena(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        int maxX = EarthTestSupport.SIZE_X - 1;
        int maxZ = EarthTestSupport.SIZE_Z - 1;
        int roof = EarthTestSupport.SIZE_Y - 1;
        for (int x = 0; x <= maxX; x++) {
            for (int z = 0; z <= maxZ; z++) {
                h.setBlock(x, roof, z, Blocks.STONE);
                if (x == 0 || z == 0 || x == maxX || z == maxZ) {
                    for (int y = 5; y < roof; y++) h.setBlock(x, y, z, Blocks.STONE);
                }
            }
        }
    }


    private static List<RockBindingConstruct> bindings(GameTestHelper h, RockBindingConstruct.Shape shape) {
        return EarthTestSupport.entities(h, RockBindingConstruct.class).stream()
                .filter(c -> c.shape() == shape).toList();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "slab_shackles", timeoutTicks = 40)
    public static void slabShacklesRockCuffsRootTheTarget(GameTestHelper h) {
        arena(h);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "slab_shackles");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 9));
        h.runAtTickTime(3, () -> {
            h.assertTrue(EarthTestSupport.cast(caster, "slab_shackles", 0f), "the cast must be accepted");
            h.assertTrue(EarthBindings.isBound(husk) && EarthBindings.kind(husk) == EarthBindings.Kind.ROCK_CUFFS,
                    "rock cuffs must bind the target");
            h.assertTrue(bindings(h, RockBindingConstruct.Shape.CUFFS).size() == 1,
                    "the cuffs are a visible rock construct round the feet");
            h.assertTrue(EarthTestSupport.at(h, 8, 4, 9).is(Blocks.STONE), "a tap takes nothing out of the ground");
            double x = husk.getX();
            husk.teleportTo(x + 2.0, husk.getY(), husk.getZ());
            h.runAtTickTime(6, () -> {
                h.assertTrue(Math.abs(husk.getX() - x) < 0.4, "a cuffed target stays rooted to the spot");
                h.succeed();
            });
        });
    }

    /** Earth is the forgiving art: a target a little off the crosshair is still found. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "slab_shackles")
    public static void slabShacklesAimIsForgiving(GameTestHelper h) {
        arena(h);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "slab_shackles");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(9, 5, 11));
        h.runAtTickTime(3, () -> {
            EarthTestSupport.cast(caster, "slab_shackles", 0f);
            h.assertTrue(EarthBindings.isBound(husk), "a target 1 block off the line at 8.5 blocks must still be cuffed");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "slab_shackles", timeoutTicks = 80)
    public static void slabShacklesEarthSinkingForcesTheTargetDown(GameTestHelper h) {
        java.util.Set<java.util.UUID> before = EarthTestSupport.itemIds(h);
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "slab_shackles");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 9));
        h.runAtTickTime(3, () -> {
            double y = husk.getY();
            EarthTestSupport.cast(caster, "slab_shackles", 1f);
            h.assertTrue(EarthTestSupport.at(h, 8, 4, 9).isAir(), "a full hold digs a real pit under the target");
            h.assertTrue(EarthTestSupport.at(h, 8, 3, 9).is(Blocks.STONE),
                    "one block deep: the head stays above ground (Fong sinks Katara to the neck)");
            h.assertTrue(EarthBindings.kind(husk) == EarthBindings.Kind.EARTH_SINKING, "and holds it");
            h.assertTrue(bindings(h, RockBindingConstruct.Shape.SINK_DEEP).size() == 1,
                    "a deep hold closes the ground up round the chest");
            h.runAtTickTime(8, () -> h.assertTrue(husk.getY() < y - 0.1 && husk.getY() > y - 0.9,
                    "the target is forced down progressively, not dropped at once: y " + y + " -> " + husk.getY()));
            h.runAtTickTime(20, () -> h.assertTrue(Math.abs(husk.getY() - (y - 1.0)) < 0.05,
                    "the target is forced down into the ground, y " + y + " -> " + husk.getY()));
            h.runAtTickTime(40, () -> {
                h.assertTrue(EarthTestSupport.at(h, 8, 4, 9).isAir(), "the pit stays");
                h.assertTrue(EarthBindings.isBound(husk), "still held");
                h.assertTrue(EarthTestSupport.newItemsNear(h, before, new BlockPos(8, 3, 9), new BlockPos(8, 5, 9), new BlockPos(8, 4, 9)) == 0, "nothing drops");
                h.succeed();
            });
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "slab_shackles", timeoutTicks = 40)
    public static void slabShacklesAHalfHoldClosesOnlyToTheWaist(GameTestHelper h) {
        arena(h);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "slab_shackles");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 9));
        h.runAtTickTime(3, () -> {
            EarthTestSupport.cast(caster, "slab_shackles", 0.5f);
            h.assertTrue(EarthTestSupport.at(h, 8, 4, 9).isAir(), "a half hold sinks too");
            h.assertTrue(bindings(h, RockBindingConstruct.Shape.SINK).size() == 1
                            && bindings(h, RockBindingConstruct.Shape.SINK_DEEP).isEmpty(),
                    "but the ground closes only to the waist");
            h.succeed();
        });
    }

    /** Ground that cannot be dug (here: a cobweb-free plank floor under the husk) still grips: the hold cuffs instead. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "slab_shackles", timeoutTicks = 30)
    public static void slabShacklesSinkingOnUndiggableGroundStillCuffs(GameTestHelper h) {
        arena(h);
        h.setBlock(8, 4, 9, Blocks.OAK_PLANKS);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "slab_shackles");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 9));
        h.runAtTickTime(3, () -> {
            EarthTestSupport.cast(caster, "slab_shackles", 1f);
            h.assertTrue(EarthTestSupport.at(h, 8, 4, 9).is(Blocks.OAK_PLANKS), "planks are not earth: no pit");
            h.assertTrue(EarthBindings.kind(husk) == EarthBindings.Kind.ROCK_CUFFS,
                    "the stone beside the planks still cuffs the target");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "slab_shackles")
    public static void slabShacklesRefusedOnAFreeTarget(GameTestHelper h) {
        arena(h);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "slab_shackles");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 9));
        h.runAtTickTime(3, () -> {
            EarthTestSupport.cast(caster, "slab_shackles_slab_shackles", 0f);
            h.assertFalse(EarthBindings.isBound(husk), "slab shackles only land on a rooted, downed or slowed target");
            h.assertTrue(EarthTestSupport.at(h, 7, 4, 9).is(Blocks.STONE) && EarthTestSupport.at(h, 9, 4, 9).is(Blocks.STONE),
                    "a refused shackle takes nothing from the ground");
            h.assertTrue(bindings(h, RockBindingConstruct.Shape.SHACKLES).isEmpty(), "no slabs clamp a free target");
            h.assertTrue(bindings(h, RockBindingConstruct.Shape.SHACKLES_FAIL).size() == 1,
                    "the refusal is visible: slabs rise beside the free target and fall short");
            h.runAtTickTime(3 + SlabShacklesRules.SLAB_FAIL_TICKS + 4, () -> {
                h.assertTrue(bindings(h, RockBindingConstruct.Shape.SHACKLES_FAIL).isEmpty(), "and crumble away");
                h.assertFalse(EarthBindings.isBound(husk), "the free target was never held");
                h.succeed();
            });
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "slab_shackles", timeoutTicks = 40)
    public static void slabShacklesCloseOnACuffedTargetAndSettleBack(GameTestHelper h) {
        java.util.Set<java.util.UUID> before = EarthTestSupport.itemIds(h);
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "slab_shackles");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 9));
        h.runAtTickTime(3, () -> {
            EarthTestSupport.cast(caster, "slab_shackles", 0f);
            EarthTestSupport.cast(caster, "slab_shackles_slab_shackles", 0f);
            h.assertTrue(EarthBindings.kind(husk) == EarthBindings.Kind.SLAB_SHACKLES, "a cuffed target can be shackled");
            h.assertTrue(husk.hasEffect(MobEffects.WEAKNESS), "the slabs pin the arms");
            h.assertTrue(EarthTestSupport.at(h, 7, 4, 9).isAir() && EarthTestSupport.at(h, 9, 4, 9).isAir(),
                    "the two slabs are torn out of the real ground on either side of the target");
            h.assertTrue(bindings(h, RockBindingConstruct.Shape.SHACKLES).size() == 1, "the slabs are a visible construct");
            h.assertTrue(bindings(h, RockBindingConstruct.Shape.SHACKLES_FAIL).isEmpty(), "a landed cast shows no failing slabs");
            h.runAtTickTime(12, () -> {
                var slabs = bindings(h, RockBindingConstruct.Shape.SHACKLES);
                h.assertTrue(slabs.size() == 1 && slabs.get(0).targetEntityId() == husk.getId()
                        && slabs.get(0).distanceTo(husk) < 0.5, "the slabs stay locked on the target while it is held");
            });
            h.runAtTickTime(15, () -> EarthBindings.release(husk));
            h.runAtTickTime(20, () -> {
                h.assertTrue(bindings(h, RockBindingConstruct.Shape.SHACKLES).isEmpty(), "released: the slabs let go");
                h.assertTrue(EarthTestSupport.at(h, 7, 4, 9).is(Blocks.STONE) && EarthTestSupport.at(h, 9, 4, 9).is(Blocks.STONE),
                        "and settle back into their holes");
                h.assertTrue(EarthTestSupport.newItemsNear(h, before, new BlockPos(7, 4, 9), new BlockPos(9, 4, 9), new BlockPos(8, 5, 9)) == 0, "nothing drops");
                h.succeed();
            });
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "slab_shackles")
    public static void slabShacklesCloseOnASlowedTarget(GameTestHelper h) {
        arena(h);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "slab_shackles");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 9));
        husk.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 1));
        h.runAtTickTime(3, () -> {
            EarthTestSupport.cast(caster, "slab_shackles_slab_shackles", 0f);
            h.assertTrue(EarthBindings.kind(husk) == EarthBindings.Kind.SLAB_SHACKLES, "a slowed target can be shackled");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "slab_shackles", timeoutTicks = 30)
    public static void slabShacklesConstructsBreakWhenTheBindingBreaks(GameTestHelper h) {
        arena(h);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "slab_shackles");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 9));
        h.runAtTickTime(3, () -> {
            EarthTestSupport.cast(caster, "slab_shackles", 0f);
            h.assertTrue(bindings(h, RockBindingConstruct.Shape.CUFFS).size() == 1, "cuffs drawn");
            EarthBindings.release(husk);
            h.runAtTickTime(6, () -> {
                h.assertTrue(bindings(h, RockBindingConstruct.Shape.CUFFS).isEmpty(),
                        "earth smash (or expiry) breaking the binding breaks the rock with it");
                h.succeed();
            });
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "slab_shackles")
    public static void slabShacklesCancelTheWearersAttacks(GameTestHelper h) {
        arena(h);
        ServerPlayer caster = EarthTestSupport.caster(h, 2.5, 5, 2.5, 0f, 0f);
        LivingEntity shackled = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 8));
        LivingEntity free = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(12, 5, 8));
        LivingEntity victim = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(10, 5, 10));
        EarthBindings.bind(shackled, EarthBindings.Kind.SLAB_SHACKLES, 100, caster);

        LivingAttackEvent fromShackled = new LivingAttackEvent(victim, h.getLevel().damageSources().mobAttack(shackled), 3f);
        LivingAttackEvent fromFree = new LivingAttackEvent(victim, h.getLevel().damageSources().mobAttack(free), 3f);
        MinecraftForge.EVENT_BUS.post(fromShackled);
        MinecraftForge.EVENT_BUS.post(fromFree);

        h.assertTrue(fromShackled.isCanceled(), "a shackled creature's attack must be cancelled");
        h.assertFalse(fromFree.isCanceled(), "control: a free creature's attack goes through");
        h.succeed();
    }
}
