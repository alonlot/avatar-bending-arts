package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.earth.MireCharge;
import com.avatarbending.block.earth.QuicksandBlock;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.registry.EarthBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Plan 3B Task 11: Mire (#7) through the real AbilityCaster. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class MireGameTests {

    private MireGameTests() {}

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

    private static int countIn(GameTestHelper h, Block b, int y0, int y1) {
        int n = 0;
        for (int y = y0; y <= y1; y++) n += EarthTestSupport.count(h, b, y);
        return n;
    }

    private static ServerPlayer mireBender(GameTestHelper h, double x, double y, double z, float yaw, float pitch) {
        ServerPlayer caster = EarthTestSupport.caster(h, x, y, z, yaw, pitch);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "mire");
        return caster;
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "mire", timeoutTicks = 60)
    public static void mireTurnsTheGroundToQuicksand(GameTestHelper h) {
        java.util.Set<java.util.UUID> items0 = EarthTestSupport.itemIds(h);
        EarthTestSupport.ground(h, Blocks.SAND, 4);
        isolate(h);
        ServerPlayer caster = mireBender(h, 8.5, 5, 4.5, 0f, 22f);

        h.assertTrue(EarthTestSupport.cast(caster, "mire", 0f), "the cast must be accepted");

        Block qs = EarthBlocks.QUICKSAND.get();
        h.assertTrue(countIn(h, qs, 3, 4) == 18, "a 3x3 patch two deep must become quicksand, got " + countIn(h, qs, 3, 4));
        h.assertTrue(EarthTestSupport.at(h, 8, 4, 8).is(qs), "centred on the aim");
        h.assertTrue(EarthTestSupport.at(h, 8, 4, 8).getValue(QuicksandBlock.SANDY), "quicksand made of sand keeps the sandy look");
        h.assertTrue(EarthTestSupport.at(h, 8, 2, 8).is(Blocks.SAND), "only two layers deep");
        h.runAtTickTime(40, () -> {
            h.assertTrue(countIn(h, qs, 3, 4) == 18, "the quicksand stays (permanent tier)");
            h.assertTrue(EarthTestSupport.newItemsNear(h, items0, new BlockPos(8, 4, 8), new BlockPos(8, 5, 4)) == 0, "nothing drops");
            h.succeed();
        });
    }

    /** Hold-L: a wider 5x5 patch. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "mire", timeoutTicks = 40)
    public static void mireHeldMakesAWiderPatch(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        isolate(h);
        ServerPlayer caster = mireBender(h, 8.5, 5, 4.5, 0f, 22f);

        EarthTestSupport.cast(caster, "mire", 1f);

        Block qs = EarthBlocks.QUICKSAND.get();
        h.assertTrue(countIn(h, qs, 3, 4) == 50, "a 5x5 patch two deep, got " + countIn(h, qs, 3, 4));
        h.assertFalse(EarthTestSupport.at(h, 8, 4, 8).getValue(QuicksandBlock.SANDY), "soil quicksand is a brown slurry");
        h.succeed();
    }

    /** LB-2: looking level at a creature, the quicksand opens under IT (no ground in the look ray). */
    @GameTest(template = EarthTestSupport.ARENA, batch = "mire", timeoutTicks = 40)
    public static void mireAimedLevelAtACreatureMiresTheGroundUnderIt(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.GRASS_BLOCK, 4);
        isolate(h);
        ServerPlayer caster = mireBender(h, 8.5, 5, 2.5, 0f, 0f);
        Mob husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 10));
        husk.setOnGround(true);

        EarthTestSupport.cast(caster, "mire", 0f);

        h.assertTrue(EarthTestSupport.at(h, 8, 4, 10).is(EarthBlocks.QUICKSAND.get()),
                "the ground under the husk must be quicksand, was " + EarthTestSupport.at(h, 8, 4, 10));
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "mire", timeoutTicks = 100)
    public static void mireQuicksandSwallowsWhoeverStandsOnIt(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.SAND, 4);
        isolate(h);
        ServerPlayer caster = mireBender(h, 8.5, 5, 4.5, 0f, 22f);
        EarthTestSupport.cast(caster, "mire", 0f);
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 8));
        h.runAtTickTime(80, () -> {
            double y = h.relativeVec(husk.position()).y;
            h.assertTrue(y < 4.0, "the husk must have sunk into the quicksand, relative y " + y);
            h.succeed();
        });
    }

    /** Quicksand swallows fast: a husk is waist deep (a block down from the surface) within about two seconds. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "mire", timeoutTicks = 100)
    public static void mireQuicksandSinksATargetToTheWaistInTwoSeconds(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        isolate(h);
        ServerPlayer caster = mireBender(h, 8.5, 5, 4.5, 0f, 22f);
        EarthTestSupport.cast(caster, "mire", 0f);
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 8));
        h.runAtTickTime(50, () -> {
            double y = h.relativeVec(husk.position()).y;
            // the surface is y = 5.0; waist deep is about a block down
            h.assertTrue(y <= 4.1, "within two and a half seconds the husk must be waist deep, relative y " + y);
            h.succeed();
        });
    }

    /** The caster who soft-lands in their own patch is not held by it: they are marked free and thrown out. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "mire", timeoutTicks = 60)
    public static void mireSoftLandingDoesNotTrapTheCaster(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        isolate(h);
        ServerPlayer caster = mireBender(h, 8.5, 11, 8.5, 0f, 0f);
        caster.setOnGround(false);
        caster.fallDistance = 10f;
        EarthTestSupport.cast(caster, "mire", 0f);
        h.assertTrue(QuicksandBlock.freed(caster), "the soft-landed caster is marked free of their own quicksand");
        LivingEntity other = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(12, 5, 12));
        h.assertFalse(QuicksandBlock.freed(other), "anyone else is still held");
        // the caster lands in the pool they made: the lift comes a moment after that
        caster.teleportTo(h.getLevel(), h.absolutePos(new BlockPos(8, 4, 8)).getX() + 0.5, h.absolutePos(new BlockPos(8, 4, 8)).getY(),
                h.absolutePos(new BlockPos(8, 4, 8)).getZ() + 0.5, 0f, 0f);
        h.runAtTickTime(com.avatarbending.core.earth.QuicksandMath.LIFT_DELAY_TICKS + 4, () -> {
            h.assertTrue(caster.getDeltaMovement().y > 0.2,
                    "the caster is thrown up out of the pool, motion " + caster.getDeltaMovement());
            h.assertTrue(EarthTestSupport.count(h, EarthBlocks.QUICKSAND.get(), 4) == 0,
                    "the pool sets firm as the caster leaves it: they cannot come down into their own mire");
            h.assertTrue(h.getLevel().getBlockState(h.absolutePos(new BlockPos(8, 4, 8))).is(Blocks.DIRT),
                    "each cell is the soil it was");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "mire")
    public static void mireSoftLandingForAFallingBender(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        isolate(h);
        ServerPlayer caster = mireBender(h, 8.5, 11, 8.5, 0f, 0f);
        caster.setOnGround(false);
        caster.fallDistance = 10f;

        EarthTestSupport.cast(caster, "mire", 0f);

        BlockPos landing = h.absolutePos(new BlockPos(8, 4, 8));
        h.assertTrue(h.getLevel().getBlockState(landing).is(EarthBlocks.QUICKSAND.get()),
                "falling, the bender turns the ground beneath them to quicksand");
        h.assertTrue(EarthTestSupport.count(h, EarthBlocks.QUICKSAND.get(), 4) == 9, "a 3x3 landing pool under the bender");
        h.assertTrue(EarthTestSupport.count(h, EarthBlocks.QUICKSAND.get(), 3) == 0,
                "one block deep: it catches the bender, it does not bury them");
        EarthBlocks.QUICKSAND.get().entityInside(h.getLevel().getBlockState(landing), h.getLevel(), landing, caster);
        h.assertTrue(caster.fallDistance == 0f, "landing in the quicksand cancels the fall");
        h.succeed();
    }

    /** The soft landing is real physics: a creature falling six blocks into quicksand is unhurt; onto dirt it is hurt. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "mire", timeoutTicks = 100)
    public static void mireQuicksandCatchesAFallThatDirtDoesNot(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        isolate(h);
        ServerPlayer caster = mireBender(h, 4.5, 5, 4.5, 0f, 22f);
        EarthTestSupport.cast(caster, "mire", 0f); // quicksand around (4, 4, 8)
        h.assertTrue(EarthTestSupport.at(h, 4, 4, 8).is(EarthBlocks.QUICKSAND.get()), "the pool exists");
        LivingEntity caught = h.spawn(EntityType.HUSK, new BlockPos(4, 11, 8));
        LivingEntity hurt = h.spawn(EntityType.HUSK, new BlockPos(12, 11, 8));
        h.runAtTickTime(80, () -> {
            h.assertTrue(hurt.getHealth() < hurt.getMaxHealth(), "a six-block fall onto dirt hurts (control)");
            h.assertTrue(caught.getHealth() == caught.getMaxHealth(),
                    "a fall into quicksand does not hurt, health " + caught.getHealth());
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "mire")
    public static void mireThickMudSlowsRatherThanSinks(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        isolate(h);
        ServerPlayer caster = mireBender(h, 8.5, 5, 4.5, 0f, 22f);

        EarthTestSupport.cast(caster, "mire_thick_mud", 0f);

        Block mud = EarthBlocks.THICK_MUD.get();
        h.assertTrue(EarthTestSupport.count(h, mud, 4) == 9, "a 3x3 of thick mud, got " + EarthTestSupport.count(h, mud, 4));
        h.assertTrue(EarthTestSupport.count(h, mud, 3) == 0, "thick mud is only the top layer");
        h.assertTrue(mud.getSpeedFactor() < 0.5f, "thick mud is sticky and slowing");
        h.assertTrue(mud.getJumpFactor() < 1f, "thick mud holds the feet down");
        h.assertFalse(EarthTestSupport.at(h, 8, 4, 8).getCollisionShape(h.getLevel(), h.absolutePos(new BlockPos(8, 4, 8))).isEmpty(),
                "thick mud does not swallow: it has a floor");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "mire", timeoutTicks = 60)
    public static void mireMudbendingBlindsAndSplatters(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        isolate(h);
        ServerPlayer caster = mireBender(h, 8.5, 5, 2.5, 0f, 0f);
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 9));

        EarthTestSupport.cast(caster, "mire_mudbending", 0f);

        h.assertTrue(EarthTestSupport.at(h, 8, 4, 3).isAir(), "the bolus is gathered from the ground");
        List<EarthBlockConstruct> bolus = EarthTestSupport.entities(h, EarthBlockConstruct.class);
        h.assertTrue(bolus.size() == 1 && bolus.get(0).carried().is(EarthBlocks.QUICKSAND.get()), "one bolus of churned slurry");
        h.runAtTickTime(40, () -> {
            h.assertTrue(husk.hasEffect(MobEffects.BLINDNESS), "the mud bolus blinds");
            h.assertTrue(husk.getEffect(MobEffects.BLINDNESS).isAmbient(), "mud blindness is the ambient kind the screen splatter looks for");
            h.assertTrue(husk.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "and slows");
            h.assertTrue(countIn(h, EarthBlocks.QUICKSAND.get(), 4, 7) == 0, "the bolus splatters: it never becomes a block");
            h.assertTrue(EarthTestSupport.entities(h, EarthBlockConstruct.class).isEmpty(), "the bolus is gone");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "mire")
    public static void mireMudbendingNeedsSoil(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        isolate(h);
        ServerPlayer caster = mireBender(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.cast(caster, "mire_mudbending", 0f);
        h.assertTrue(EarthTestSupport.at(h, 8, 4, 3).is(Blocks.STONE), "stone is not churned into mud");
        h.assertTrue(EarthTestSupport.entities(h, EarthBlockConstruct.class).isEmpty(), "no bolus from stone");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "mire")
    public static void mireLeavesStoneAlone(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        isolate(h);
        ServerPlayer caster = mireBender(h, 8.5, 5, 4.5, 0f, 22f);
        EarthTestSupport.cast(caster, "mire", 0f);
        EarthTestSupport.cast(caster, "mire_thick_mud", 0f);
        h.assertTrue(countIn(h, EarthBlocks.QUICKSAND.get(), 3, 4) == 0, "stone cannot be turned to quicksand");
        h.assertTrue(countIn(h, EarthBlocks.THICK_MUD.get(), 3, 4) == 0, "nor to thick mud");
        h.succeed();
    }

    /** LB-2: a hold shows feedback while charging - the churn is drawn on the aimed ground through the shared charge hook. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "mire")
    public static void mireHoldShowsTheChurnWhileCharging(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        isolate(h);
        ServerPlayer caster = mireBender(h, 8.5, 5, 4.5, 0f, 22f);
        h.assertFalse(MireCharge.tick(caster, 1), "a tap never shows the churn");
        h.assertTrue(MireCharge.tick(caster, 10), "ten ticks into the hold the aimed ground churns");
        caster.setOnGround(false);
        caster.fallDistance = 6f;
        h.assertFalse(MireCharge.tick(caster, 10), "falling, there is no patch to churn (the soft landing)");
        BenderState state = EarthTestSupport.state(caster);
        state.equip("avatarbending:mire");
        state.stampChargeStart("avatarbending:mire", caster.server.getTickCount() - 10);
        com.avatarbending.ability.earth.EarthChargeTicker.tick(caster); // the shared ticker reaches Mire's hook without error
        h.succeed();
    }

    // ------------------------------------------------------------------ mud surge (mudbending, Jing-full release)

    private static ServerPlayer fullJing(ServerPlayer caster) {
        for (int i = 0; i < com.avatarbending.core.earth.JingMeter.TICKS_TO_FULL; i++) {
            com.avatarbending.world.earth.EarthPlayerTracker.jing(caster).tick(true, false);
        }
        return caster;
    }

    private static List<EarthBlockConstruct> cubes(GameTestHelper h) {
        return EarthTestSupport.entities(h, EarthBlockConstruct.class);
    }

    /** The mud surge shoves a creature in its path along with it: the husk ends at least 4 blocks further on. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "mire", timeoutTicks = 140)
    public static void mireMudSurgeCarriesACreatureAtLeastFourBlocks(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        isolate(h);
        ServerPlayer caster = fullJing(mireBender(h, 8.5, 5, 1.5, 0f, 0f));
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 5));
        double z0 = husk.getZ();
        h.assertTrue(EarthTestSupport.cast(caster, "mire_mudbending", 0f), "the cast must be accepted");
        h.runAtTickTime(30, () -> {
            h.assertTrue(cubes(h).size() == 6, "the wall is six lumps of mud, got " + cubes(h).size());
            h.assertTrue(cubes(h).stream().allMatch(c -> !c.resolves()), "phantom lumps: the wall never lands as blocks");
        });
        h.runAtTickTime(110, () -> {
            double moved = husk.getZ() - z0;
            h.assertTrue(moved >= 4.0, "the mud carries the husk at least 4 blocks, moved " + moved);
            h.assertTrue(husk.isAlive(), "a shove is not a killing blow");
            h.assertTrue(cubes(h).isEmpty(), "the wall has slumped away");
            h.succeed();
        });
    }

    /** The surge stops at a wall (it never passes through) and leaves a patch of thick mud. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "mire", timeoutTicks = 150)
    public static void mireMudSurgeStopsAtAWall(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        isolate(h);
        for (int x = 5; x <= 11; x++) for (int y = 5; y <= 8; y++) h.setBlock(x, y, 8, Blocks.STONE);
        ServerPlayer caster = fullJing(mireBender(h, 8.5, 5, 1.5, 0f, 0f));
        double wallZ = h.absolutePos(new BlockPos(8, 5, 8)).getZ();
        double[] furthest = {-1e9};
        h.assertTrue(EarthTestSupport.cast(caster, "mire_mudbending", 0f), "the cast must be accepted");
        for (int t = 14; t < 100; t++) {
            h.runAtTickTime(t, () -> {
                for (EarthBlockConstruct c : cubes(h)) furthest[0] = Math.max(furthest[0], c.getZ() + 0.6);
            });
        }
        h.runAtTickTime(108, () -> {
            h.assertTrue(furthest[0] > -1e8, "the wall moved");
            h.assertTrue(furthest[0] <= wallZ + 0.05, "the mud never passes the stone: reached " + furthest[0] + ", wall at " + wallZ);
            h.assertTrue(cubes(h).isEmpty(), "the wall has slumped away at the stone");
            h.assertTrue(countIn(h, EarthBlocks.THICK_MUD.get(), 3, 5) > 0, "a short-lived patch of thick mud is left");
            h.assertTrue(EarthTestSupport.at(h, 8, 5, 8).is(Blocks.STONE), "the stone is untouched");
            h.succeed();
        });
    }

    /** Standing in the pool, the mud heaves up under the bender as a flat-topped two-block mesa, then slumps back. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "mire", timeoutTicks = 180)
    public static void mireMudSurgeRaisesAMesaUnderACasterInThePool(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 3);
        isolate(h);
        for (int x = 4; x <= 12; x++) for (int z = 0; z <= 6; z++) h.setBlock(x, 4, z, EarthBlocks.QUICKSAND.get());
        ServerPlayer caster = fullJing(mireBender(h, 8.5, 4, 3.5, 0f, 0f));
        double y0 = h.relativeVec(caster.position()).y;
        h.assertTrue(EarthTestSupport.cast(caster, "mire_mudbending", 0f), "the cast must be accepted");
        h.runAtTickTime(com.avatarbending.core.earth.MudSurge.PUSH_TICKS + com.avatarbending.core.earth.MudSurge.MESA_RISE_TICKS + 8, () -> {
            double y = h.relativeVec(caster.position()).y;
            h.assertTrue(countIn(h, Blocks.MUD, 5, 6) == 18, "a flat 3x3 mesa two blocks high, got " + countIn(h, Blocks.MUD, 5, 6)
                    + " (cubes " + cubes(h).size() + ", caster y " + y + ")");
            h.assertTrue(y - 5.0 >= 1.8 && y - 5.0 <= 2.3, "the caster stands about 2 blocks above the pool surface, y " + y + " (was " + y0 + ")");
            h.assertTrue(countIn(h, Blocks.MUD, 5, 6) == 18, "a flat 3x3 mesa two blocks high, got " + countIn(h, Blocks.MUD, 5, 6));
            h.assertTrue(EarthTestSupport.at(h, 8, 7, 3).isAir(), "flat-topped at 2 blocks, nothing above");
        });
        h.runAtTickTime(com.avatarbending.core.earth.MudSurge.PUSH_TICKS + com.avatarbending.core.earth.MudSurge.MESA_RISE_TICKS
                + com.avatarbending.core.earth.MudSurge.MESA_HOLD_TICKS + 10, () -> {
            h.assertTrue(countIn(h, Blocks.MUD, 5, 6) == 0, "the mesa has slumped back");
            h.succeed();
        });
    }

    /** No pool underfoot (dry soil): the surge still runs but nothing rises under the caster. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "mire", timeoutTicks = 60)
    public static void mireMudSurgeOnDrySoilRaisesNoMesa(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        isolate(h);
        ServerPlayer caster = fullJing(mireBender(h, 8.5, 5, 3.5, 0f, 0f));
        double y0 = h.relativeVec(caster.position()).y;
        h.assertTrue(EarthTestSupport.cast(caster, "mire_mudbending", 0f), "the cast must be accepted");
        h.runAtTickTime(30, () -> {
            h.assertTrue(Math.abs(h.relativeVec(caster.position()).y - y0) < 0.2, "the caster is not lifted");
            h.assertTrue(countIn(h, Blocks.MUD, 5, 6) == 0, "no mesa blocks on dry soil");
            h.succeed();
        });
    }

    /** The tap is unchanged: no Jing, no surge: one thrown bolus, nothing rises, and stone gives no surge either. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "mire", timeoutTicks = 60)
    public static void mireMudbendingTapStaysTheThrownBolusEvenInThePool(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        isolate(h);
        for (int x = 7; x <= 9; x++) for (int z = 0; z <= 1; z++) h.setBlock(x, 4, z, EarthBlocks.QUICKSAND.get());
        ServerPlayer caster = mireBender(h, 8.5, 5, 1.5, 0f, 0f);
        EarthTestSupport.cast(caster, "mire_mudbending", 0f);
        h.runAtTickTime(4, () -> {
            h.assertTrue(cubes(h).size() == 1, "the tap is one bolus, got " + cubes(h).size());
            h.assertTrue(countIn(h, Blocks.MUD, 5, 6) == 0, "the tap raises no mesa");
            h.succeed();
        });
    }
}
