package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.combat.ReactionPhase;
import com.avatarbending.core.earth.SlabShacklesRules;
import com.avatarbending.server.combat.HitReactions;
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

    @GameTest(template = EarthTestSupport.ARENA, batch = "slab_shackles", timeoutTicks = 80)
    public static void slabShacklesRockCuffsRootTheTarget(GameTestHelper h) {
        arena(h);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "slab_shackles");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 9));
        EarthTestSupport.whenArenaHeld(h, () -> {
            long t0 = h.getTick();
            h.assertTrue(EarthTestSupport.cast(caster, "slab_shackles", 0f), "the cast must be accepted");
            h.assertTrue(EarthBindings.isBound(husk) && EarthBindings.kind(husk) == EarthBindings.Kind.ROCK_CUFFS,
                    "rock cuffs must bind the target");
            h.assertTrue(bindings(h, RockBindingConstruct.Shape.CUFFS).size() == 1,
                    "the cuffs are a visible rock construct round the feet");
            h.assertTrue(EarthTestSupport.at(h, 8, 4, 9).is(Blocks.STONE), "a tap takes nothing out of the ground");
            double x = husk.getX();
            husk.teleportTo(x + 2.0, husk.getY(), husk.getZ());
            h.runAtTickTime(t0 + 6, () -> {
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
        EarthTestSupport.whenArenaHeld(h, () -> {
            long t0 = h.getTick();
            EarthTestSupport.cast(caster, "slab_shackles", 0f);
            h.assertTrue(EarthBindings.isBound(husk), "a target 1 block off the line at 8.5 blocks must still be cuffed");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "slab_shackles", timeoutTicks = 190)
    public static void slabShacklesEarthSinkingForcesTheTargetDown(GameTestHelper h) {
        java.util.Set<java.util.UUID> before = EarthTestSupport.itemIds(h);
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "slab_shackles");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 9));
        EarthTestSupport.whenArenaHeld(h, () -> {
            long t0 = h.getTick();
            double y = husk.getY();
            double surface = h.absolutePos(new BlockPos(8, 5, 9)).getY();
            double x0 = husk.getX();
            double z0 = husk.getZ();
            EarthTestSupport.cast(caster, "slab_shackles", 1f);
            h.assertTrue(EarthTestSupport.at(h, 8, 4, 9).isAir() && EarthTestSupport.at(h, 8, 3, 9).isAir(),
                    "a full hold digs a real two-block pit under the target (it sinks about 1.5 blocks)");
            h.assertTrue(EarthTestSupport.at(h, 8, 2, 9).is(Blocks.STONE), "the pit stops there");
            h.assertTrue(EarthBindings.kind(husk) == EarthBindings.Kind.EARTH_SINKING, "and holds it");
            h.assertTrue(bindings(h, RockBindingConstruct.Shape.SINK_DEEP).size() == 1,
                    "a deep hold lays the flat ground ring round the neck");
            h.runAtTickTime(t0 + 12, () -> h.assertTrue(husk.getY() < y - 0.1 && husk.getY() > y - 1.4,
                    "the target is forced down progressively, not dropped at once: y " + y + " -> " + husk.getY()));
            h.runAtTickTime(t0 + 60, () -> {
                double sunk = y - husk.getY();
                h.assertTrue(Math.abs(sunk - 1.5) < 0.05, "sunk to its height minus 0.45 (about 1.5): " + sunk);
                double eye = husk.getEyeY();
                h.assertTrue(eye > surface, "the eyes stay above the surface block: eye " + eye + " surface " + surface);
                h.assertTrue(husk.getY() + husk.getBbHeight() > surface + 0.3, "the head is out");
                h.assertTrue(husk.isAlive() && husk.getHealth() >= husk.getMaxHealth() - 0.01, "no suffocation damage");
            });
            h.runAtTickTime(t0 + 110, () -> {
                h.assertTrue(EarthBindings.isBound(husk), "still held");
                // it cannot walk or climb out during the hold
                husk.setDeltaMovement(0.4, 0.5, 0.4);
                husk.hurtMarked = true;
            });
            h.runAtTickTime(t0 + 118, () -> {
                h.assertTrue(husk.getY() < surface - 1.0, "it cannot jump out: y " + husk.getY());
                h.assertTrue(Math.hypot(husk.getX() - x0, husk.getZ() - z0) < 0.4, "nor walk out");
                h.assertTrue(husk.getEyeY() > surface, "head still above the surface");
                h.assertTrue(EarthTestSupport.at(h, 8, 4, 9).isAir(), "the pit stays");
                h.assertTrue(EarthTestSupport.newItemsNear(h, before, new BlockPos(8, 3, 9), new BlockPos(8, 5, 9), new BlockPos(8, 4, 9)) == 0, "nothing drops");
                h.succeed();
            });
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "slab_shackles", timeoutTicks = 80)
    public static void slabShacklesAHalfHoldClosesOnlyToTheWaist(GameTestHelper h) {
        arena(h);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "slab_shackles");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 9));
        EarthTestSupport.whenArenaHeld(h, () -> {
            long t0 = h.getTick();
            EarthTestSupport.cast(caster, "slab_shackles", 0.5f);
            h.assertTrue(EarthTestSupport.at(h, 8, 4, 9).isAir(), "a half hold sinks too");
            h.assertTrue(bindings(h, RockBindingConstruct.Shape.SINK).size() == 1
                            && bindings(h, RockBindingConstruct.Shape.SINK_DEEP).isEmpty(),
                    "but the ground closes only to the waist");
            h.succeed();
        });
    }

    /** Ground that cannot be dug (here: a cobweb-free plank floor under the husk) still grips: the hold cuffs instead. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "slab_shackles", timeoutTicks = 70)
    public static void slabShacklesSinkingOnUndiggableGroundStillCuffs(GameTestHelper h) {
        arena(h);
        h.setBlock(8, 4, 9, Blocks.OAK_PLANKS);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "slab_shackles");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 9));
        EarthTestSupport.whenArenaHeld(h, () -> {
            long t0 = h.getTick();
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
        EarthTestSupport.whenArenaHeld(h, () -> {
            long t0 = h.getTick();
            EarthTestSupport.cast(caster, "slab_shackles_slab_shackles", 0f);
            h.assertFalse(EarthBindings.isBound(husk), "slab shackles only land on a rooted, downed or slowed target");
            h.assertTrue(EarthTestSupport.at(h, 7, 4, 9).is(Blocks.STONE) && EarthTestSupport.at(h, 9, 4, 9).is(Blocks.STONE),
                    "a refused shackle takes nothing from the ground");
            h.assertTrue(bindings(h, RockBindingConstruct.Shape.SHACKLES).isEmpty(), "no slabs clamp a free target");
            h.assertTrue(bindings(h, RockBindingConstruct.Shape.SHACKLES_FAIL).size() == 1,
                    "the refusal is visible: slabs rise beside the free target and fall short");
            h.runAtTickTime(t0 + SlabShacklesRules.SLAB_FAIL_TICKS + 4, () -> {
                h.assertTrue(bindings(h, RockBindingConstruct.Shape.SHACKLES_FAIL).isEmpty(), "and crumble away");
                h.assertFalse(EarthBindings.isBound(husk), "the free target was never held");
                h.succeed();
            });
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "slab_shackles", timeoutTicks = 100)
    public static void slabShacklesCloseOnACuffedTargetAndSettleBack(GameTestHelper h) {
        java.util.Set<java.util.UUID> before = EarthTestSupport.itemIds(h);
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "slab_shackles");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 9));
        // The two casts aim by an entity query: the husk must be in an entity-ticking chunk when they run, or the
        // query can miss it and neither cast binds (the old flake: "a cuffed target can be shackled").
        EarthTestSupport.whenArenaHeld(h, () -> {
            long t0 = h.getTick();
            EarthTestSupport.cast(caster, "slab_shackles", 0f);
            EarthTestSupport.cast(caster, "slab_shackles_slab_shackles", 0f);
            h.assertTrue(EarthBindings.kind(husk) == EarthBindings.Kind.SLAB_SHACKLES, "a cuffed target can be shackled");
            h.assertTrue(husk.hasEffect(MobEffects.WEAKNESS), "the slabs pin the arms");
            h.assertTrue(EarthTestSupport.at(h, 7, 4, 9).isAir() && EarthTestSupport.at(h, 9, 4, 9).isAir(),
                    "the two slabs are torn out of the real ground on either side of the target");
            h.assertTrue(bindings(h, RockBindingConstruct.Shape.SHACKLES).size() == 1, "the slabs are a visible construct");
            h.assertTrue(bindings(h, RockBindingConstruct.Shape.SHACKLES_FAIL).isEmpty(), "a landed cast shows no failing slabs");
            h.runAtTickTime(t0 + 9, () -> {
                var slabs = bindings(h, RockBindingConstruct.Shape.SHACKLES);
                h.assertTrue(slabs.size() == 1 && slabs.get(0).targetEntityId() == husk.getId()
                        && slabs.get(0).distanceTo(husk) < 0.5, "the slabs stay locked on the target while it is held");
            });
            h.runAtTickTime(t0 + 12, () -> EarthBindings.release(husk));
            h.runAtTickTime(t0 + 17, () -> {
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
        EarthTestSupport.whenArenaHeld(h, () -> {
            long t0 = h.getTick();
            EarthTestSupport.cast(caster, "slab_shackles_slab_shackles", 0f);
            h.assertTrue(EarthBindings.kind(husk) == EarthBindings.Kind.SLAB_SHACKLES, "a slowed target can be shackled");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "slab_shackles", timeoutTicks = 70)
    public static void slabShacklesConstructsBreakWhenTheBindingBreaks(GameTestHelper h) {
        arena(h);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "slab_shackles");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 9));
        EarthTestSupport.whenArenaHeld(h, () -> {
            long t0 = h.getTick();
            EarthTestSupport.cast(caster, "slab_shackles", 0f);
            h.assertTrue(bindings(h, RockBindingConstruct.Shape.CUFFS).size() == 1, "cuffs drawn");
            EarthBindings.release(husk);
            h.runAtTickTime(t0 + 6, () -> {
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

    // Red if a shackled or sunk target is not trapped while bound, or stays trapped once the binding ends or breaks.
    @GameTest(template = EarthTestSupport.ARENA, batch = "slab_shackles", timeoutTicks = 160)
    public static void aBindingTrapsTheTargetOnlyWhileItHolds(GameTestHelper h) {
        arena(h);
        ServerPlayer owner = EarthTestSupport.caster(h, 2.5, 5, 2.5, 0f, 0f);
        LivingEntity expiring = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 8));
        LivingEntity broken = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(12, 5, 8));
        LivingEntity sunk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(10, 5, 12));
        h.runAtTickTime(2, () -> {
            EarthBindings.bind(expiring, EarthBindings.Kind.SLAB_SHACKLES, 30, owner);
            EarthBindings.bind(broken, EarthBindings.Kind.ROCK_CUFFS, 100, owner);
            EarthBindings.bind(sunk, EarthBindings.Kind.EARTH_SINKING, 100, owner);
            h.assertTrue(HitReactions.isTrapped(expiring) && HitReactions.isTrapped(broken) && HitReactions.isTrapped(sunk),
                    "shackled, cuffed and sunk targets are trapped on bind");
        });
        h.runAtTickTime(20, () -> {
            h.assertTrue(HitReactions.isTrapped(expiring) && EarthBindings.isBound(expiring), "trapped while bound");
            EarthBindings.release(broken);
            h.assertFalse(HitReactions.isTrapped(broken), "a broken binding frees the trap at once");
            h.assertTrue(HitReactions.phase(broken) == ReactionPhase.BREAKOUT, "and the break-out burst plays");
            h.assertTrue(HitReactions.isTrapped(sunk), "the other bindings keep their trap");
        });
        h.runAtTickTime(40, () -> {
            h.assertFalse(EarthBindings.isBound(expiring), "the shackles ran out");
            h.assertFalse(HitReactions.isTrapped(expiring), "so the trap is gone");
            h.assertTrue(HitReactions.isTrapped(sunk) && EarthBindings.isBound(sunk), "control: the sinking still holds");
            EarthBindings.release(sunk);
            h.assertFalse(HitReactions.isTrapped(sunk), "released sinking frees the trap");
            h.succeed();
        });
    }
}
