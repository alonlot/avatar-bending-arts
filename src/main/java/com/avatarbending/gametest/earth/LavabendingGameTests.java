package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.earth.LavabendingAbility;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.LavabendingRules;
import com.avatarbending.entity.earth.LavaColumnConstruct;
import com.avatarbending.entity.earth.LavaDiscConstruct;
import com.avatarbending.entity.earth.LavaMoatConstruct;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.world.earth.EarthBindings;
import com.avatarbending.world.earth.EarthConfig;
import com.avatarbending.world.earth.EarthEditJournal;
import com.avatarbending.world.earth.EarthScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Lavabending (earth spec #14) through the real AbilityCaster: the lava disc, the lava column, the
 * lava moat, cool to stone and the third gate (ruling L-2). Every test builds its own enclosed
 * arena (stone floor, cleared interior, barrier shell) so it does not depend on where its plot
 * lands; config and gamerule changes are in-memory or restored by the scheduler, never {@code set()}
 * on a config spec value.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class LavabendingGameTests {
    private static final String BATCH = "lavabending";
    /** Alone in its batch: the moat reads a global config override, and tests of one batch run side by side. */
    private static final String BATCH_REAL_LAVA = "lavabending_real_lava";
    /** Alone in its batch: the mobGriefing gamerule is global, and tests of one batch run side by side. */
    private static final String BATCH_GRIEFING = "lavabending_mobgriefing";
    private static final int STRIKE = LavabendingRules.DISC_STRIKE_TICKS;

    private LavabendingGameTests() {}

    // ---------------------------------------------------------------- harness

    /** A sealed arena: stone floor (surface y = 5), cleared air above, barrier walls and roof, no strays. */
    private static void arena(GameTestHelper h, Block ground) {
        h.getLevel().getEntitiesOfClass(Entity.class, EarthTestSupport.arena(h), e -> !(e instanceof Player))
                .forEach(Entity::discard);
        EarthTestSupport.ground(h, ground, 4);
        int top = EarthTestSupport.SIZE_Y - 1;
        for (int x = 0; x < EarthTestSupport.SIZE_X; x++) {
            for (int z = 0; z < EarthTestSupport.SIZE_Z; z++) {
                boolean side = x == 0 || z == 0 || x == EarthTestSupport.SIZE_X - 1 || z == EarthTestSupport.SIZE_Z - 1;
                for (int y = 5; y <= top; y++) {
                    h.setBlock(x, y, z, side || y == top ? Blocks.BARRIER : Blocks.AIR);
                }
            }
        }
    }

    private static void arena(GameTestHelper h) {
        arena(h, Blocks.STONE);
    }

    /** A lavabender: master tier, all three gate families learned. */
    private static ServerPlayer lavabender(GameTestHelper h, double x, double y, double z, float yaw, float pitch) {
        ServerPlayer p = EarthTestSupport.caster(h, x, y, z, yaw, pitch);
        EarthTestSupport.earthbender(p, MasteryTier.MASTER, "seismic_sense", "metalbending", "lavabending");
        return p;
    }

    private static Mob pig(GameTestHelper h, int x, int y, int z) {
        return h.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(x, y, z));
    }

    /** A pig that survives a moat's burning for the whole test. */
    private static Mob sturdyPig(GameTestHelper h, int x, int y, int z) {
        Mob pig = pig(h, x, y, z);
        pig.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200.0);
        pig.setHealth(200f);
        return pig;
    }

    private static int count(GameTestHelper h, Block block) {
        int n = 0;
        for (int y = 0; y < EarthTestSupport.SIZE_Y - 1; y++) n += EarthTestSupport.count(h, block, y);
        return n;
    }

    private static int lavaBlocks(GameTestHelper h) {
        int n = 0;
        for (int y = 0; y < EarthTestSupport.SIZE_Y - 1; y++) {
            for (int x = 0; x < EarthTestSupport.SIZE_X; x++) {
                for (int z = 0; z < EarthTestSupport.SIZE_Z; z++) {
                    if (EarthTestSupport.at(h, x, y, z).getBlock() instanceof LiquidBlock
                            && EarthTestSupport.at(h, x, y, z).is(Blocks.LAVA)) n++;
                }
            }
        }
        return n;
    }

    private static void wall(GameTestHelper h, Block block, int z, int y0, int y1) {
        for (int x = 6; x <= 10; x++) for (int y = y0; y <= y1; y++) h.setBlock(x, y, z, block);
    }

    // ---------------------------------------------------------------- lava disc

    // Red if: the glob flies a straight line (no fall), or never leaves its launch line.
    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 60)
    public static void lavaGlobArcsUnderGravity(GameTestHelper h) {
        arena(h);
        ServerPlayer caster = lavabender(h, 8.5, 5, 1.5, 0f, 0f);
        net.minecraft.world.phys.Vec3 from = h.absoluteVec(new net.minecraft.world.phys.Vec3(8.5, 6.1, 2.3));
        LavaDiscConstruct glob = LavaDiscConstruct.fling(h.getLevel(), EarthEntities.LAVA_DISC.get(), caster,
                "avatarbending:lavabending", from, new net.minecraft.world.phys.Vec3(0, 0, 1), 1f);
        final double[] y = new double[3];
        h.runAtTickTime(2, () -> y[0] = glob.getY());
        h.runAtTickTime(5, () -> y[1] = glob.getY());
        h.runAtTickTime(9, () -> {
            y[2] = glob.getY();
            h.assertTrue(y[0] < from.y - 0.01, "it is pulled down from the start, y " + (y[0] - from.y));
            h.assertTrue(y[1] < y[0] - 0.05, "and keeps falling: " + y[0] + " then " + y[1]);
            h.assertTrue((y[2] - y[1]) < (y[1] - y[0]) * 1.5 - 0.0 && y[2] < y[1] - 0.2,
                    "faster and faster: " + y[0] + ", " + y[1] + ", " + y[2]);
            h.assertTrue(Math.abs(y[1] - from.y - LavabendingRules.globRise(5)) < 0.1,
                    "the path follows the rules' arc, rise " + (y[1] - from.y) + " expected " + LavabendingRules.globRise(5));
            glob.discard();
            h.succeed();
        });
    }

    // Red if: the disc stops at the first plank, leaves the pig behind unhurt or unlit, or its edits are not journalled and undoable.
    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 80)
    public static void lavaDiscBurnsThroughTwoPlanksAndHurtsAndIgnitesThePigBehind(GameTestHelper h) {
        arena(h);
        Set<UUID> items0 = EarthTestSupport.itemIds(h);
        ServerPlayer caster = lavabender(h, 8.5, 5, 4.5, 0f, 0f);
        wall(h, Blocks.OAK_PLANKS, 8, 5, 7);
        wall(h, Blocks.OAK_PLANKS, 9, 5, 7);
        Mob pig = pig(h, 8, 5, 11);

        h.assertTrue(EarthTestSupport.cast(caster, "lavabending", 0f), "the tap cast must be accepted");

        h.runAtTickTime(STRIKE - 2, () ->
                h.assertTrue(EarthTestSupport.entities(h, LavaDiscConstruct.class).isEmpty(), "the disc leaves on the flick, not before"));
        h.runAtTickTime(STRIKE + 14, () -> {
            h.assertTrue(EarthTestSupport.at(h, 8, 6, 8).isAir() && EarthTestSupport.at(h, 8, 6, 9).isAir(),
                    "both planks in the disc's line are burned away");
            h.assertTrue(EarthTestSupport.at(h, 6, 6, 8).is(Blocks.OAK_PLANKS), "only the disc's line burns");
            h.assertTrue(EarthTestSupport.at(h, 7, 6, 8).isAir() && EarthTestSupport.at(h, 9, 6, 8).isAir()
                            && EarthTestSupport.at(h, 8, 5, 8).isAir() && EarthTestSupport.at(h, 8, 7, 8).isAir(),
                    "the hole is as wide as the disc: the planks beside the line burn too");
            h.assertTrue(EarthTestSupport.at(h, 10, 6, 8).is(Blocks.OAK_PLANKS) && EarthTestSupport.at(h, 7, 7, 8).is(Blocks.OAK_PLANKS),
                    "but no further than one block off the line");
            h.assertTrue(pig.getHealth() < pig.getMaxHealth(), "the pig behind the wall is hurt, health " + pig.getHealth());
            h.assertTrue(pig.isOnFire(), "and set alight");
            h.assertTrue(EarthTestSupport.entities(h, LavaDiscConstruct.class).isEmpty(), "the disc splashes on the pig and is gone");
            h.assertTrue(EarthTestSupport.newItemsNear(h, items0, new BlockPos(8, 6, 8), new BlockPos(8, 6, 9)) == 0, "never drops items");
            EarthEditJournal journal = EarthEditJournal.get(h.getLevel());
            h.assertTrue(journal.entries(caster.getUUID()) >= 2, "the burned planks are journalled");
            journal.undo(h.getLevel(), caster.getUUID(), 10);
            h.assertTrue(EarthTestSupport.at(h, 8, 6, 8).is(Blocks.OAK_PLANKS) && EarthTestSupport.at(h, 8, 6, 9).is(Blocks.OAK_PLANKS),
                    "undo puts the planks back");
            h.succeed();
        });
    }

    // The showcase staging (a 3-wide, 2-high, 2-thick plank wall three blocks ahead of a caster looking 3 degrees down)
    // as a test. Red if: the middle of the wall is not burned through both layers, the near end of the wall (what a
    // camera at the caster's side sees) shows no gap, or the top row beside the line goes too.
    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 80)
    public static void lavaDiscOpensAHoleInTheShowcaseWallThatShowsFromTheSide(GameTestHelper h) {
        arena(h);
        ServerPlayer caster = lavabender(h, 8.5, 5, 4.5, 0f, 3f);
        for (int z = 7; z <= 8; z++) for (int x = 7; x <= 9; x++) for (int y = 5; y <= 6; y++) h.setBlock(x, y, z, Blocks.OAK_PLANKS);
        Mob pig = pig(h, 8, 5, 11);

        h.assertTrue(EarthTestSupport.cast(caster, "lavabending", 0f), "the tap cast must be accepted");

        h.runAtTickTime(STRIKE + 14, () -> {
            for (int z = 7; z <= 8; z++) {
                h.assertTrue(EarthTestSupport.at(h, 8, 5, z).isAir() && EarthTestSupport.at(h, 8, 6, z).isAir(),
                        "the middle of the wall is open in both rows at z " + z);
                h.assertTrue(EarthTestSupport.at(h, 7, 5, z).isAir() && EarthTestSupport.at(h, 9, 5, z).isAir(),
                        "the bottom row is open across the whole wall at z " + z + ": the wall's end shows a gap");
                h.assertTrue(EarthTestSupport.at(h, 7, 6, z).is(Blocks.OAK_PLANKS) && EarthTestSupport.at(h, 9, 6, z).is(Blocks.OAK_PLANKS),
                        "the top row at the wall's ends stays, as the disc's blade is a plus");
            }
            h.assertTrue(pig.getHealth() < pig.getMaxHealth(), "the pig behind is hurt");
            h.succeed();
        });
    }

    // Red if: the disc's hole eats a block that is not burnable (stone beside the line), or leaves the planks beside the line standing.
    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 80)
    public static void lavaDiscHoleStopsAtStoneBesideTheLine(GameTestHelper h) {
        arena(h);
        ServerPlayer caster = lavabender(h, 8.5, 5, 4.5, 0f, 0f);
        wall(h, Blocks.OAK_PLANKS, 8, 5, 7);
        h.setBlock(9, 6, 8, Blocks.STONE);
        h.assertTrue(EarthTestSupport.cast(caster, "lavabending", 0f), "cast");
        h.runAtTickTime(STRIKE + 10, () -> {
            h.assertTrue(EarthTestSupport.at(h, 8, 6, 8).isAir(), "the line burns at the flight height");
            h.assertTrue(EarthTestSupport.at(h, 7, 6, 8).isAir(), "a plank beside the line burns");
            h.assertTrue(EarthTestSupport.at(h, 9, 6, 8).is(Blocks.STONE), "stone beside the line stands");
            h.succeed();
        });
    }

    // Red if: the disc burns stone, or does not stop and splash at it, or the pig behind a stone wall is touched.
    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 80)
    public static void lavaDiscBurnsPlanksButStopsAtStone(GameTestHelper h) {
        arena(h);
        ServerPlayer caster = lavabender(h, 8.5, 5, 4.5, 0f, 0f);
        wall(h, Blocks.OAK_PLANKS, 8, 5, 7);
        wall(h, Blocks.STONE, 9, 5, 7);
        Mob pig = pig(h, 8, 5, 11);

        h.assertTrue(EarthTestSupport.cast(caster, "lavabending", 0f), "cast");

        h.runAtTickTime(STRIKE + 14, () -> {
            h.assertTrue(EarthTestSupport.at(h, 8, 6, 8).isAir(), "the plank burns");
            h.assertTrue(EarthTestSupport.at(h, 8, 6, 9).is(Blocks.STONE), "stone is not burnable: the wall behind stands");
            h.assertTrue(pig.getHealth() == pig.getMaxHealth() && !pig.isOnFire(), "the disc never reached the pig");
            h.assertTrue(EarthTestSupport.entities(h, LavaDiscConstruct.class).isEmpty(), "the disc splashed and is gone");
            h.succeed();
        });
    }

    // Red if: netherite ever burns (it is never in the burnable tag and the disc must stop even when it is), or the pig behind is hurt.
    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 80)
    public static void lavaDiscNeverBurnsNetherite(GameTestHelper h) {
        arena(h);
        ServerPlayer caster = lavabender(h, 8.5, 5, 4.5, 0f, 0f);
        wall(h, Blocks.NETHERITE_BLOCK, 8, 5, 7);
        Mob pig = pig(h, 8, 5, 11);

        h.assertTrue(EarthTestSupport.cast(caster, "lavabending", 0f), "cast");

        h.runAtTickTime(STRIKE + 14, () -> {
            h.assertTrue(EarthTestSupport.at(h, 8, 6, 8).is(Blocks.NETHERITE_BLOCK), "netherite stands");
            h.assertTrue(pig.getHealth() == pig.getMaxHealth(), "the pig behind is untouched");
            h.assertTrue(EarthTestSupport.entities(h, LavaDiscConstruct.class).isEmpty(), "the disc is spent");
            h.succeed();
        });
    }

    // Red if: the pierce limit (3) is lost: a fourth plank burns, or the pig behind four planks is reached.
    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 80)
    public static void lavaDiscBurnsThroughAtMostThreeBlocks(GameTestHelper h) {
        arena(h);
        ServerPlayer caster = lavabender(h, 8.5, 5, 4.5, 0f, 0f);
        for (int z = 7; z <= 10; z++) wall(h, Blocks.OAK_PLANKS, z, 5, 7);
        Mob pig = pig(h, 8, 5, 12);

        h.assertTrue(EarthTestSupport.cast(caster, "lavabending", 0f), "cast");

        h.runAtTickTime(STRIKE + 14, () -> {
            for (int z = 7; z <= 9; z++) h.assertTrue(EarthTestSupport.at(h, 8, 6, z).isAir(), "plank " + z + " burned");
            h.assertTrue(EarthTestSupport.at(h, 8, 6, 10).is(Blocks.OAK_PLANKS), "the fourth plank stops the spent disc");
            h.assertTrue(pig.getHealth() == pig.getMaxHealth(), "the pig behind four planks is untouched");
            h.succeed();
        });
    }

    // Red if: the disc burns blocks while mobGriefing is off (the planks must survive and the disc must stop at them).
    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH_GRIEFING, timeoutTicks = 80)
    public static void lavaDiscLeavesTheWorldAloneWithMobGriefingOff(GameTestHelper h) {
        arena(h);
        ServerLevel level = h.getLevel();
        ServerPlayer caster = lavabender(h, 8.5, 5, 4.5, 0f, 0f);
        wall(h, Blocks.OAK_PLANKS, 8, 5, 7);
        Mob pig = pig(h, 8, 5, 11);
        GameRules.BooleanValue rule = level.getGameRules().getRule(GameRules.RULE_MOBGRIEFING);
        boolean before = rule.get();
        rule.set(false, level.getServer());
        EarthScheduler.schedule(level, STRIKE + 8, () -> rule.set(before, level.getServer())); // restored even if the test fails
        boolean cast = EarthTestSupport.cast(caster, "lavabending", 0f);
        h.assertTrue(cast, "cast");

        h.runAtTickTime(STRIKE + 14, () -> {
            h.assertTrue(EarthTestSupport.at(h, 8, 6, 8).is(Blocks.OAK_PLANKS), "the planks survive: mobGriefing is off");
            h.assertTrue(pig.getHealth() == pig.getMaxHealth(), "the disc stopped at the wall");
            h.assertTrue(EarthTestSupport.entities(h, LavaDiscConstruct.class).isEmpty(), "and splashed");
            h.succeed();
        });
    }

    // ---------------------------------------------------------------- lava column

    // Red if: the column does not lift the pig (+0.6 y), does not burn it, is not 5 tall at full charge, or writes a block.
    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 100)
    public static void lavaColumnLiftsAndBurnsAPig(GameTestHelper h) {
        arena(h);
        ServerPlayer caster = lavabender(h, 8.5, 5, 4.5, 0f, 22f);
        Mob pig = pig(h, 8, 5, 8);
        double[] peak = {0};
        for (int t = 8; t <= 20; t++) {
            h.runAtTickTime(t, () -> peak[0] = Math.max(peak[0], h.relativeVec(pig.position()).y - 5.0));
        }

        h.assertTrue(EarthTestSupport.cast(caster, "lavabending", 1f), "the held cast must be accepted");

        h.runAtTickTime(LavabendingRules.COLUMN_STRIKE_TICKS - 2, () ->
                h.assertTrue(EarthTestSupport.entities(h, LavaColumnConstruct.class).isEmpty(), "nothing erupts before the strike beat"));
        h.runAtTickTime(LavabendingRules.COLUMN_STRIKE_TICKS + 12, () -> {
            List<LavaColumnConstruct> columns = EarthTestSupport.entities(h, LavaColumnConstruct.class);
            h.assertTrue(columns.size() == 1, "one column, found " + columns.size());
            h.assertTrue(Math.abs(columns.get(0).height() - 5.0) < 1e-4, "full charge: 5 blocks, was " + columns.get(0).height());
            h.assertTrue(peak[0] > 0.3, "the pig was lifted, peak " + peak[0]);
            h.assertTrue(pig.getHealth() < pig.getMaxHealth(), "the pig is burned, health " + pig.getHealth());
            h.assertTrue(pig.isOnFire(), "and alight");
            h.assertTrue(EarthTestSupport.count(h, Blocks.STONE, 4) == 256 && EarthTestSupport.count(h, Blocks.AIR, 5) > 100,
                    "a column never writes blocks");
            h.succeed();
        });
    }

    // Red if: a tap-length hold erupts a column other than 2 blocks tall, or the column outlives its 60 + 20 ticks, or it burns while cooling.
    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 140)
    public static void lavaColumnCoolsByItselfAndGoes(GameTestHelper h) {
        arena(h);
        ServerPlayer caster = lavabender(h, 8.5, 5, 4.5, 0f, 22f);

        h.assertTrue(EarthTestSupport.cast(caster, "lavabending", 0.35f), "a minimal hold is a column");

        int born = LavabendingRules.COLUMN_STRIKE_TICKS + 2;
        h.runAtTickTime(born, () -> {
            List<LavaColumnConstruct> columns = EarthTestSupport.entities(h, LavaColumnConstruct.class);
            h.assertTrue(columns.size() == 1 && !columns.get(0).cooling(), "an erupting column");
            h.assertTrue(Math.abs(columns.get(0).height() - (2.0 + 3.0 * 0.35)) < 1e-4, "2 + 3 * charge, was " + columns.get(0).height());
        });
        h.runAtTickTime(born + LavabendingRules.COLUMN_LIFE_TICKS + 4, () -> {
            List<LavaColumnConstruct> columns = EarthTestSupport.entities(h, LavaColumnConstruct.class);
            h.assertTrue(columns.size() == 1 && columns.get(0).cooling(), "after 60 ticks it is cooling");
        });
        h.runAtTickTime(born + LavabendingRules.COLUMN_LIFE_TICKS + LavabendingRules.COLUMN_COOLING_TICKS + 6, () -> {
            h.assertTrue(EarthTestSupport.entities(h, LavaColumnConstruct.class).isEmpty(), "and then it is gone");
            h.succeed();
        });
    }

    // ---------------------------------------------------------------- lava moat

    /** Run {@code body} now and put the two moat overrides back after {@code ticks}, whatever the test does. */
    private static void moatOverrides(GameTestHelper h, Integer life, Boolean realLava, int resetAfter) {
        EarthConfig.overrideMoatLife(life);
        EarthConfig.overrideWritesRealLava(realLava);
        EarthScheduler.schedule(h.getLevel(), resetAfter, () -> {
            EarthConfig.overrideMoatLife(null);
            EarthConfig.overrideWritesRealLava(null);
        });
    }

    // Red if: the ring is not dug, the pig in it is not slowed and burned, the cells are not stone at expiry, lava remains, or undo loses the original ground.
    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 140)
    public static void lavaMoatDigsTheRingBurnsAndSlowsThenSetsToStone(GameTestHelper h) {
        arena(h, Blocks.DIRT);
        moatOverrides(h, 50, false, STRIKE + 30);
        ServerPlayer caster = lavabender(h, 8.5, 5, 8.5, 0f, 0f);
        List<int[]> ring = LavabendingRules.ringCells(h.absoluteVec(new net.minecraft.world.phys.Vec3(8.5, 5, 8.5)).x,
                h.absoluteVec(new net.minecraft.world.phys.Vec3(8.5, 5, 8.5)).z);
        BlockPos origin = h.absolutePos(BlockPos.ZERO);
        Mob pig = sturdyPig(h, 11, 5, 8); // a ring cell: centre 3.0 blocks east of the caster

        h.assertTrue(EarthTestSupport.cast(caster, "lavabending_lava_moat", 0f), "the moat cast must be accepted");

        h.runAtTickTime(LavabendingRules.MOAT_STRIKE_TICKS - 2, () ->
                h.assertTrue(EarthTestSupport.entities(h, LavaMoatConstruct.class).isEmpty(), "the ground melts on the strike beat, not before"));
        h.runAtTickTime(LavabendingRules.MOAT_STRIKE_TICKS + 24, () -> {
            List<LavaMoatConstruct> moats = EarthTestSupport.entities(h, LavaMoatConstruct.class);
            h.assertTrue(moats.size() == 1, "one moat entity owns the cells, found " + moats.size());
            h.assertTrue(moats.get(0).dugCells().size() == ring.size(), "every ring cell is dug: " + moats.get(0).dugCells().size() + " of " + ring.size());
            for (int[] c : ring) {
                BlockPos rel = new BlockPos(c[0] - origin.getX(), 4, c[1] - origin.getZ());
                h.assertTrue(h.getBlockState(rel).isAir(), "ring cell " + rel + " is dug out, was " + h.getBlockState(rel));
            }
            h.assertTrue(h.getBlockState(new BlockPos(8, 4, 8)).is(Blocks.DIRT), "the caster's own ground stays");
            h.assertTrue(pig.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "the pig in the moat is slowed");
            h.assertTrue(pig.getHealth() < pig.getMaxHealth() && pig.isOnFire(), "and burned, health " + pig.getHealth());
            h.assertTrue(caster.getHealth() == caster.getMaxHealth(), "the caster is never hurt by their own moat");
        });
        h.runAtTickTime(LavabendingRules.MOAT_STRIKE_TICKS + 50 + 12, () -> {
            h.assertTrue(EarthTestSupport.entities(h, LavaMoatConstruct.class).isEmpty(), "the moat has expired");
            for (int[] c : ring) {
                BlockPos rel = new BlockPos(c[0] - origin.getX(), 4, c[1] - origin.getZ());
                h.assertTrue(h.getBlockState(rel).is(Blocks.STONE), "ring cell " + rel + " is stone, was " + h.getBlockState(rel));
            }
            h.assertTrue(lavaBlocks(h) == 0, "no lava block exists in the arena");
            EarthEditJournal.get(h.getLevel()).undo(h.getLevel(), caster.getUUID(), 99);
            for (int[] c : ring) {
                BlockPos rel = new BlockPos(c[0] - origin.getX(), 4, c[1] - origin.getZ());
                h.assertTrue(h.getBlockState(rel).is(Blocks.DIRT), "the journal restores the original ground at " + rel);
            }
            h.succeed();
        });
    }

    // Red if: with writesRealLava the dug cells do not hold lava sources while the moat lasts, or any lava is left after it.
    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH_REAL_LAVA, timeoutTicks = 140)
    public static void lavaMoatHoldsRealLavaWhenAskedAndAlwaysEndsAsStone(GameTestHelper h) {
        arena(h);
        moatOverrides(h, 50, true, STRIKE + 30);
        ServerPlayer caster = lavabender(h, 8.5, 5, 8.5, 0f, 0f);
        List<int[]> ring = LavabendingRules.ringCells(h.absoluteVec(new net.minecraft.world.phys.Vec3(8.5, 5, 8.5)).x,
                h.absoluteVec(new net.minecraft.world.phys.Vec3(8.5, 5, 8.5)).z);
        BlockPos origin = h.absolutePos(BlockPos.ZERO);

        h.assertTrue(EarthTestSupport.cast(caster, "lavabending_lava_moat", 0f), "cast");

        h.runAtTickTime(LavabendingRules.MOAT_STRIKE_TICKS + 20, () -> {
            h.assertTrue(lavaBlocks(h) == ring.size(), "every dug cell holds lava, " + lavaBlocks(h) + " of " + ring.size());
            for (int[] c : ring) {
                BlockPos rel = new BlockPos(c[0] - origin.getX(), 4, c[1] - origin.getZ());
                h.assertTrue(h.getBlockState(rel).is(Blocks.LAVA) && h.getBlockState(rel).getFluidState().isSource(),
                        "ring cell " + rel + " is a lava source, was " + h.getBlockState(rel));
            }
        });
        h.runAtTickTime(LavabendingRules.MOAT_STRIKE_TICKS + 50 + 12, () -> {
            h.assertTrue(lavaBlocks(h) == 0, "no lava remains once the moat is over, " + lavaBlocks(h));
            for (int[] c : ring) {
                BlockPos rel = new BlockPos(c[0] - origin.getX(), 4, c[1] - origin.getZ());
                h.assertTrue(h.getBlockState(rel).is(Blocks.STONE), "ring cell " + rel + " ends as stone, was " + h.getBlockState(rel));
            }
            h.succeed();
        });
    }

    // ---------------------------------------------------------------- cool to stone

    // Red if: cool to stone leaves a moat cell molten, does not lock a creature standing in it, or ignores a moat of another owner.
    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 140)
    public static void coolToStoneSetsAnotherBendersMoatAtOnceAndLocksWhoIsInIt(GameTestHelper h) {
        arena(h);
        moatOverrides(h, 50, false, STRIKE + 30);
        ServerPlayer ghazan = lavabender(h, 8.5, 5, 8.5, 0f, 0f);
        ServerPlayer bolin = lavabender(h, 8.5, 5, 13.5, 0f, 0f);
        List<int[]> ring = LavabendingRules.ringCells(h.absoluteVec(new net.minecraft.world.phys.Vec3(8.5, 5, 8.5)).x,
                h.absoluteVec(new net.minecraft.world.phys.Vec3(8.5, 5, 8.5)).z);
        BlockPos origin = h.absolutePos(BlockPos.ZERO);
        Mob pig = sturdyPig(h, 11, 5, 8);

        h.assertTrue(EarthTestSupport.cast(ghazan, "lavabending_lava_moat", 0f), "the moat is cast");
        int coolAt = LavabendingRules.MOAT_STRIKE_TICKS + 14;
        h.runAtTickTime(coolAt, () -> {
            h.assertTrue(EarthTestSupport.entities(h, LavaMoatConstruct.class).size() == 1, "the moat is molten");
            h.assertTrue(EarthTestSupport.cast(bolin, "lavabending_cool_to_stone", 0f), "another bender cools it");
        });
        h.runAtTickTime(coolAt + LavabendingRules.COOL_STRIKE_TICKS - 3, () ->
                h.assertTrue(EarthTestSupport.entities(h, LavaMoatConstruct.class).size() == 1, "it cools on the strike beat, not before"));
        h.runAtTickTime(coolAt + LavabendingRules.COOL_STRIKE_TICKS + 4, () -> {
            h.assertTrue(EarthTestSupport.entities(h, LavaMoatConstruct.class).isEmpty(), "the moat is over");
            for (int[] c : ring) {
                BlockPos rel = new BlockPos(c[0] - origin.getX(), 4, c[1] - origin.getZ());
                h.assertTrue(h.getBlockState(rel).is(Blocks.STONE), "ring cell " + rel + " is stone, was " + h.getBlockState(rel));
            }
            h.assertTrue(EarthBindings.isBound(pig), "the pig standing in the moat is stone-locked");
            h.succeed();
        });
    }

    // Red if: cool to stone ignores a column made by another bender, or the crust lasts longer than 10 ticks.
    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 140)
    public static void coolToStoneCrustsAnotherBendersColumn(GameTestHelper h) {
        arena(h);
        ServerPlayer ghazan = lavabender(h, 8.5, 5, 4.5, 0f, 22f);
        ServerPlayer bolin = lavabender(h, 8.5, 5, 12.5, 180f, 0f);

        h.assertTrue(EarthTestSupport.cast(ghazan, "lavabending", 1f), "the column is cast");
        int coolAt = LavabendingRules.COLUMN_STRIKE_TICKS + 4;
        h.runAtTickTime(coolAt, () -> {
            List<LavaColumnConstruct> columns = EarthTestSupport.entities(h, LavaColumnConstruct.class);
            h.assertTrue(columns.size() == 1 && !columns.get(0).cooling(), "the column erupts");
            h.assertTrue(EarthTestSupport.cast(bolin, "lavabending_cool_to_stone", 0f), "another bender cools it");
        });
        h.runAtTickTime(coolAt + LavabendingRules.COOL_STRIKE_TICKS + 2, () -> {
            List<LavaColumnConstruct> columns = EarthTestSupport.entities(h, LavaColumnConstruct.class);
            h.assertTrue(columns.size() == 1 && columns.get(0).cooling(), "the column is crusting over");
        });
        h.runAtTickTime(coolAt + LavabendingRules.COOL_STRIKE_TICKS + LavabendingRules.COLUMN_CRUST_TICKS + 4, () -> {
            h.assertTrue(EarthTestSupport.entities(h, LavaColumnConstruct.class).isEmpty(), "and then it is gone");
            h.succeed();
        });
    }

    // Red if: a lava source within 6 blocks does not become stone, flowing lava does not become cobblestone, or lava beyond 6 blocks is touched.
    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 100)
    public static void coolToStoneTurnsNearbyLavaToStoneAndCobblestone(GameTestHelper h) {
        arena(h);
        ServerPlayer bolin = lavabender(h, 8.5, 5, 5.5, 0f, 0f);
        h.setBlock(8, 4, 8, Blocks.LAVA);
        h.setBlock(10, 4, 8, Blocks.LAVA.defaultBlockState().setValue(LiquidBlock.LEVEL, 3));
        h.setBlock(1, 4, 1, Blocks.LAVA); // beyond 6 blocks

        h.assertTrue(EarthTestSupport.cast(bolin, "lavabending_cool_to_stone", 0f), "there is lava to cool");

        h.runAtTickTime(LavabendingRules.COOL_STRIKE_TICKS + 4, () -> {
            h.assertTrue(EarthTestSupport.at(h, 8, 4, 8).is(Blocks.STONE), "a lava source cools to stone, was " + EarthTestSupport.at(h, 8, 4, 8));
            h.assertTrue(EarthTestSupport.at(h, 10, 4, 8).is(Blocks.COBBLESTONE), "flowing lava cools to cobblestone, was " + EarthTestSupport.at(h, 10, 4, 8));
            h.assertTrue(EarthTestSupport.at(h, 1, 4, 1).is(Blocks.LAVA), "lava out of reach is left alone");
            h.assertTrue(EarthEditJournal.get(h.getLevel()).entries(bolin.getUUID()) >= 2, "the edits are journalled");
            h.succeed();
        });
    }

    // Red if: cool to stone is accepted (and costs chi) when there is nothing lava to cool.
    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH)
    public static void coolToStoneWithNothingToCoolIsRefusedAndCostsNothing(GameTestHelper h) {
        arena(h);
        ServerPlayer bolin = lavabender(h, 8.5, 5, 8.5, 0f, 0f);
        float chi = EarthTestSupport.state(bolin).chi().get();

        boolean accepted = EarthTestSupport.cast(bolin, "lavabending_cool_to_stone", 0f);

        h.assertFalse(accepted, "nothing to cool: the cast is refused");
        h.assertTrue(EarthTestSupport.state(bolin).chi().get() == chi, "no chi spent");
        h.succeed();
    }

    // ---------------------------------------------------------------- the third gate (L-2)

    // Red if: a caster without metalbending (or without seismic sense) can cast any lavabending id, or the refusal does not carry the lava_gate message.
    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 60)
    public static void castingLavabendingWithoutTheGateFamiliesIsRefused(GameTestHelper h) {
        arena(h);
        ServerPlayer noMetal = EarthTestSupport.caster(h, 8.5, 5, 4.5, 0f, 0f);
        EarthTestSupport.earthbender(noMetal, MasteryTier.MASTER, "seismic_sense", "lavabending");
        ServerPlayer noSense = EarthTestSupport.caster(h, 4.5, 5, 4.5, 0f, 0f);
        EarthTestSupport.earthbender(noSense, MasteryTier.MASTER, "metalbending", "lavabending");
        ServerPlayer both = lavabender(h, 12.5, 5, 4.5, 0f, 0f);

        for (String id : List.of("lavabending", "lavabending_lava_moat", "lavabending_cool_to_stone")) {
            for (ServerPlayer p : List.of(noMetal, noSense)) {
                h.assertFalse(LavabendingAbility.unlocked(p), "the gate is closed");
                LavabendingAbility ability = (LavabendingAbility) Abilities.REGISTRY.get("avatarbending:" + id).orElseThrow();
                h.assertTrue(LavabendingAbility.GATE_KEY.equals(ability.precondition(p)), id + " refuses with the lava_gate message");
                float chi = EarthTestSupport.state(p).chi().get();
                h.assertFalse(EarthTestSupport.cast(p, id, 0f), id + " is refused without both families");
                h.assertTrue(EarthTestSupport.state(p).chi().get() == chi, "a refused cast spends nothing");
            }
        }
        h.assertTrue(LavabendingAbility.unlocked(both), "seismic sense and metalbending open the gate");
        h.assertTrue(EarthTestSupport.cast(both, "lavabending", 0f), "the control caster is accepted");
        h.runAtTickTime(STRIKE + 2, () -> {
            h.assertTrue(EarthTestSupport.entities(h, LavaDiscConstruct.class).size() == 1
                    && EarthTestSupport.entities(h, LavaColumnConstruct.class).isEmpty(),
                    "only the caster who passed the gate made a disc, found " + EarthTestSupport.entities(h, LavaDiscConstruct.class).size());
            h.succeed();
        });
    }
}
