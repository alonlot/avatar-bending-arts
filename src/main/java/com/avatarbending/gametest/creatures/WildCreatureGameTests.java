package com.avatarbending.gametest.creatures;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.creatures.ArmadilloLionRules;
import com.avatarbending.core.creatures.ArmadilloLionRules.Phase;
import com.avatarbending.entity.creatures.ArmadilloLionEntity;
import com.avatarbending.entity.creatures.CatOwlEntity;
import com.avatarbending.gametest.AbilityGameTestSupport;
import com.avatarbending.registry.CreatureEntities;
import com.avatarbending.registry.CreatureItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * The wild creatures: the armadillo lion (spec 3.8) and the cat owl (spec 3.11).
 *
 * <p>Each test that sets the day time (it is level-wide) or puts a player into the level (the lion
 * notices players in neighbouring plots) runs in a batch of its own, and puts the time back.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WildCreatureGameTests {
    private static final String BATCH = "creatures_wild";
    private static final String LION_ROLL_BATCH = "creatures_wild_lion_roll";
    private static final String LION_SNEAK_BATCH = "creatures_wild_lion_sneak";
    private static final String OWL_CYCLE_BATCH = "creatures_wild_owl_cycle";
    private static final String OWL_HUNT_BATCH = "creatures_wild_owl_hunt";
    private static final long DAY = 6000L;
    private static final long NIGHT = 18000L;

    private WildCreatureGameTests() {}

    /**
     * Falling gravel from outside this plot (stray earth-test debris, seen as FallingBlockEntity gravel dropping
     * into the plot about 40 ticks in) landed as a 4-high column at (8,1..4,5), in the rolling lion's path. A roll
     * that runs into a wall ends early, so the lion then bit the pig for 6 instead of rolling for 7. A barrier
     * ceiling just over the plot keeps anything from above out.
     */
    private static void capPlot(GameTestHelper helper) {
        for (int x = 0; x < AbilityGameTestSupport.WIDTH; x++) {
            for (int z = 0; z < AbilityGameTestSupport.DEPTH; z++) {
                helper.setBlock(x, 8, z, Blocks.BARRIER);
            }
        }
    }

    private static void floor(GameTestHelper helper) {
        AbilityGameTestSupport.buildFloor(helper, Blocks.SANDSTONE);
    }

    // ------------------------------------------------------------------ armadillo lion

    /**
     * The full attack on a pig: roar, curl (armor 4 -> 20 while curled), roll, a 7-damage hit with a
     * knockback along the roll, then it uncurls and the armour bonus is gone.
     */
    @GameTest(template = "empty", batch = LION_ROLL_BATCH, timeoutTicks = 200)
    public static void theCurledLionIsArmouredAndItsRollHitsForSevenWithKnockback(GameTestHelper helper) {
        helper.getLevel().setDayTime(DAY);
        floor(helper);
        ArmadilloLionEntity lion = helper.spawn(CreatureEntities.ARMADILLO_LION.get(), new BlockPos(2, 1, 6));
        lion.goalSelector.removeAllGoals(g -> true);
        lion.setYRot(-90f);
        Pig pig = helper.spawn(EntityType.PIG, new BlockPos(11, 1, 6));
        pig.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
        pig.goalSelector.removeAllGoals(g -> true);
        double armorBefore = lion.getArmorValue();
        capPlot(helper);
        lion.hunt(pig);
        double startX = pig.getX();
        float[] healthAtHit = {-1f};
        double[] maxDx = {0};
        int[] hitTick = {-1};
        double[] curledArmor = {0};
        boolean[] sawRoar = {false}, sawCurl = {false};
        int[] t = {0};
        helper.onEachTick(() -> {
            t[0]++;
            if (lion.phase() == Phase.ROAR) sawRoar[0] = true;
            if (lion.phase() == Phase.CURL) sawCurl[0] = true;
            if (lion.isCurled()) curledArmor[0] = Math.max(curledArmor[0], lion.getArmorValue());
            if (hitTick[0] < 0 && pig.getHealth() < pig.getMaxHealth()) {
                hitTick[0] = t[0];
                healthAtHit[0] = pig.getHealth();
            }
            maxDx[0] = Math.max(maxDx[0], pig.getX() - startX);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(hitTick[0] > 0 && t[0] >= hitTick[0] + 12, "waiting for the roll to hit");
            helper.assertTrue(sawRoar[0] && sawCurl[0], "it roars and curls up first");
            helper.assertTrue(armorBefore == ArmadilloLionRules.BASE_ARMOR, "armor " + armorBefore + " before");
            helper.assertTrue(curledArmor[0] >= ArmadilloLionRules.BASE_ARMOR + ArmadilloLionRules.CURLED_ARMOR_BONUS,
                    "curled armor " + curledArmor[0]);
            helper.assertTrue(Math.abs(healthAtHit[0] - (10f - ArmadilloLionRules.ROLL_DAMAGE)) < 0.01f,
                    "the roll hits for 7 (pig at " + healthAtHit[0] + ")");
            helper.assertTrue(maxDx[0] > 1.0, "knocked back along the roll (" + maxDx[0] + ")");
            helper.assertFalse(lion.isCurled(), "uncurled after the roll");
            helper.assertTrue(lion.getArmorValue() == ArmadilloLionRules.BASE_ARMOR, "the armour bonus is gone");
        });
    }

    /**
     * A crouching player 10 blocks off is not stalked (beyond the 6-block notice range); the same
     * player standing up is. The player is a real in-level body (the lion searches the level).
     */
    @GameTest(template = "empty", batch = LION_SNEAK_BATCH, timeoutTicks = 120)
    public static void theLionDoesNotStalkACrouchingPlayerBeyondSixBlocks(GameTestHelper helper) {
        helper.getLevel().setDayTime(DAY);
        floor(helper);
        ArmadilloLionEntity lion = helper.spawn(CreatureEntities.ARMADILLO_LION.get(), new BlockPos(2, 1, 6));
        lion.goalSelector.removeAllGoals(g -> true);
        ServerPlayer player = AbilityGameTestSupport.newNetworkedServerPlayer(helper);
        BlockPos abs = helper.absolutePos(new BlockPos(12, 1, 6));
        player.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, 90f, 0f);
        player.setShiftKeyDown(true);
        helper.getLevel().addNewPlayer(player);
        Runnable cleanup = () -> {
            if (!player.isRemoved()) helper.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
        };
        helper.runAfterDelay(40, () -> {
            try {
                helper.assertTrue(lion.prey() == null && lion.phase() == Phase.NONE,
                        "a crouching player 10 blocks off goes unseen (prey " + lion.prey() + ", " + lion.phase() + ")");
            } catch (RuntimeException e) {
                cleanup.run();
                throw e;
            }
            player.setShiftKeyDown(false);
        });
        helper.runAfterDelay(80, () -> {
            LivingEntity prey = lion.prey();
            boolean stalked = prey != null && prey.getUUID().equals(player.getUUID());
            cleanup.run();
            helper.assertTrue(stalked, "standing up, the same player is stalked (prey " + prey + ")");
            helper.succeed();
        });
    }

    /**
     * The owl's night flight picks a random air cell up to 6 blocks above it (capped by the terrain
     * surface above its column), which must be air. buildFloor clears only 8 rows, so a plot that lands
     * under natural terrain leaves that cell solid and the owl never takes off: clear two more rows.
     */
    private static void openSkyForOwl(GameTestHelper helper) {
        // A stone roof at rel y 10 first, so gravel or sand above the cavity cannot fall into the plot. The
        // heightmap top is then rel 11, so the owl's target y = min(11 + 2 + n, owlY + 6) stays at about rel 8.
        for (int x = 0; x < AbilityGameTestSupport.WIDTH; x++) {
            for (int z = 0; z < AbilityGameTestSupport.DEPTH; z++) {
                helper.getLevel().setBlock(helper.absolutePos(new BlockPos(x, 10, z)), Blocks.STONE.defaultBlockState(),
                        net.minecraft.world.level.block.Block.UPDATE_CLIENTS | net.minecraft.world.level.block.Block.UPDATE_KNOWN_SHAPE);
            }
        }
        for (int x = 0; x < AbilityGameTestSupport.WIDTH; x++) {
            for (int y = 8; y < 10; y++) {
                for (int z = 0; z < AbilityGameTestSupport.DEPTH; z++) {
                    helper.getLevel().setBlock(helper.absolutePos(new BlockPos(x, y, z)), Blocks.AIR.defaultBlockState(),
                            net.minecraft.world.level.block.Block.UPDATE_CLIENTS
                                    | net.minecraft.world.level.block.Block.UPDATE_KNOWN_SHAPE
                                    | net.minecraft.world.level.block.Block.UPDATE_SUPPRESS_DROPS);
                }
            }
        }
    }

    // ------------------------------------------------------------------ cat owl

    /** By day on a log post it sleeps; set night and it wakes and takes off. */
    @GameTest(template = "empty", batch = OWL_CYCLE_BATCH, timeoutTicks = 400)
    public static void theCatOwlSleepsOnItsPerchByDayAndFliesAtNight(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        level.setDayTime(DAY);
        AbilityGameTestSupport.buildFloor(helper, Blocks.GRASS_BLOCK);
        openSkyForOwl(helper);
        helper.setBlock(new BlockPos(8, 1, 6), Blocks.OAK_LOG);
        CatOwlEntity owl = helper.spawn(CreatureEntities.CAT_OWL.get(), new BlockPos(8, 2, 6));
        double startY = owl.getY();
        boolean[] slept = {false}, woke = {false}, flew = {false};
        int[] t = {0};
        helper.onEachTick(() -> {
            t[0]++;
            if (t[0] == 40) {
                slept[0] = owl.isOwlSleeping();
                level.setDayTime(NIGHT);
            }
            if (t[0] == 60) woke[0] = !owl.isOwlSleeping();
            if (t[0] > 40 && owl.getY() > startY + 0.6) flew[0] = true;
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(t[0] > 60, "waiting");
            if (!slept[0] || !woke[0]) {
                level.setDayTime(DAY);
                helper.fail("by day it sleeps on the log (" + slept[0] + "), at night it wakes (" + woke[0] + ")");
            }
            helper.assertTrue(flew[0], "at night it takes off");
            level.setDayTime(DAY);
        });
    }

    /** A rabbit by the owl survives the day; at night the owl hunts it down. */
    @GameTest(template = "empty", batch = OWL_HUNT_BATCH, timeoutTicks = 500)
    public static void theCatOwlHuntsARabbitOnlyAtNight(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        level.setDayTime(DAY);
        AbilityGameTestSupport.buildFloor(helper, Blocks.GRASS_BLOCK);
        openSkyForOwl(helper);
        CatOwlEntity owl = helper.spawn(CreatureEntities.CAT_OWL.get(), new BlockPos(4, 1, 6));
        Rabbit rabbit = helper.spawn(EntityType.RABBIT, new BlockPos(10, 1, 6));
        rabbit.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
        rabbit.goalSelector.removeAllGoals(g -> true);
        boolean[] dayHunt = {false};
        boolean[] aliveAtDusk = {false};
        int[] t = {0};
        helper.onEachTick(() -> {
            t[0]++;
            if (t[0] < 80 && owl.prey() != null) dayHunt[0] = true;
            if (t[0] == 80) {
                aliveAtDusk[0] = rabbit.isAlive();
                level.setDayTime(NIGHT);
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(t[0] > 80, "waiting");
            if (dayHunt[0] || !aliveAtDusk[0]) {
                level.setDayTime(DAY);
                helper.fail("by day it does not hunt (hunted " + dayHunt[0] + ", rabbit alive " + aliveAtDusk[0] + ")");
            }
            helper.assertFalse(rabbit.isAlive(), "at night it hunts the rabbit down");
            level.setDayTime(DAY);
        });
    }

    /** The loot tables load and roll: a cat owl 0-2 feathers (never anything else), a lion 1-2 plates. */
    @GameTest(template = "empty", batch = BATCH)
    public static void catOwlsDropFeathersAndLionsTheirPlates(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CatOwlEntity owl = helper.spawnWithNoFreeWill(CreatureEntities.CAT_OWL.get(), new BlockPos(4, 1, 6));
        ArmadilloLionEntity lion = helper.spawnWithNoFreeWill(CreatureEntities.ARMADILLO_LION.get(), new BlockPos(10, 1, 6));
        int feathers = 0;
        for (int i = 0; i < 40; i++) {
            int n = 0;
            for (ItemStack s : roll(level, owl)) {
                if (s.isEmpty()) continue; // a roll of zero feathers
                helper.assertTrue(s.is(Items.FEATHER), "a cat owl drops only feathers, got " + s);
                n += s.getCount();
            }
            helper.assertTrue(n <= 2, "at most two feathers (" + n + ")");
            feathers += n;
        }
        helper.assertTrue(feathers > 0, "feathers do drop");
        for (int i = 0; i < 20; i++) {
            int plates = 0;
            for (ItemStack s : roll(level, lion)) {
                if (s.isEmpty()) continue;
                if (s.is(CreatureItems.ARMADILLO_LION_PLATE.get())) plates += s.getCount();
                else helper.assertTrue(s.is(Items.LEATHER), "plates and leather only, got " + s);
            }
            helper.assertTrue(plates >= 1 && plates <= 2, "1-2 plates (" + plates + ")");
        }
        helper.succeed();
    }

    private static java.util.List<ItemStack> roll(ServerLevel level, LivingEntity e) {
        var table = level.getServer().getLootData().getLootTable(e.getLootTable());
        return table.getRandomItems(new LootParams.Builder(level)
                .withParameter(LootContextParams.THIS_ENTITY, e)
                .withParameter(LootContextParams.ORIGIN, e.position())
                .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().generic())
                .create(LootContextParamSets.ENTITY));
    }
}
