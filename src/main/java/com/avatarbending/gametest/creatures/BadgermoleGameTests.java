package com.avatarbending.gametest.creatures;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.creatures.BadgermoleLesson;
import com.avatarbending.core.creatures.BadgermoleRules.Mood;
import com.avatarbending.entity.creatures.BadgermoleEntity;
import com.avatarbending.entity.creatures.BadgermoleLessonEvent;
import com.avatarbending.entity.creatures.BadgermoleVibrations;
import com.avatarbending.gametest.AbilityGameTestSupport;
import com.avatarbending.gametest.air.AirTestSupport;
import com.avatarbending.registry.CreatureEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.NoteBlockEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Behaviour of the badgermole (creatures spec 3.3): hearing, music, taming, tunnelling, debris, the lesson. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class BadgermoleGameTests {
    private static final String BATCH = "creatures_badgermole";
    /** Music carries 16 blocks, into neighbouring plots: the music tests run in a batch of their own. */
    private static final String MUSIC_BATCH = "creatures_badgermole_music";

    /** Lessons completed, by player, as the earth lane would hear them. */
    private static final Map<UUID, Integer> LESSONS = new ConcurrentHashMap<>();
    private static volatile boolean listening;

    private BadgermoleGameTests() {}

    private static void listen() {
        if (listening) return;
        synchronized (LESSONS) {
            if (listening) return;
            MinecraftForge.EVENT_BUS.addListener((BadgermoleLessonEvent e) -> LESSONS.merge(e.getPlayer().getUUID(), 1, Integer::sum));
            listening = true;
        }
    }

    private static BadgermoleEntity mole(GameTestHelper helper, int x, int y, int z, float yaw) {
        BadgermoleEntity m = helper.spawnWithNoFreeWill(CreatureEntities.BADGERMOLE.get(), new BlockPos(x, y, z));
        m.setYRot(yaw);
        m.setYBodyRot(yaw);
        return m;
    }

    private static void step(ServerPlayer p, double dx, double dz) {
        p.moveTo(p.getX() + dx, p.getY(), p.getZ() + dz, p.getYRot(), p.getXRot());
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void aStillOrCrouchingPlayerIsNotHeardButAWalkingOneIs(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        BadgermoleEntity m = mole(helper, 8, 1, 6, 0f);
        ServerPlayer still = AirTestSupport.placedPlayer(helper, 4, 1, 6, 0f, 0f);
        ServerPlayer sneaker = AirTestSupport.placedPlayer(helper, 12, 1, 3, 0f, 0f);
        ServerPlayer walker = AirTestSupport.placedPlayer(helper, 12, 1, 9, 0f, 0f);
        sneaker.setShiftKeyDown(true);
        int[] t = {0};
        helper.onEachTick(() -> {
            double dir = (t[0]++ % 20) < 10 ? 0.15 : -0.15;
            step(sneaker, 0, dir);
            step(walker, 0, dir);
            BadgermoleVibrations.observe(still);
            BadgermoleVibrations.observe(sneaker);
            BadgermoleVibrations.observe(walker);
        });
        helper.runAfterDelay(30, () -> {
            helper.assertFalse(m.hears(still), "a still player is not heard");
            helper.assertFalse(m.hears(sneaker), "a crouching walker is not heard");
            helper.assertTrue(m.hears(walker), "a walking player is heard");
            BadgermoleVibrations.noteJump(still);
            helper.assertTrue(m.hears(still), "a jump shakes the ground");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void aHeardTrespasserIsWarnedThenCharged(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        BadgermoleEntity m = mole(helper, 8, 1, 6, 0f);
        ServerPlayer walker = AirTestSupport.placedPlayer(helper, 12, 1, 6, 0f, 0f);
        int[] t = {0};
        helper.onEachTick(() -> {
            step(walker, 0, (t[0]++ % 16) < 8 ? 0.15 : -0.15);
            BadgermoleVibrations.observe(walker);
        });
        helper.runAfterDelay(5, () -> helper.assertTrue(m.mood() == Mood.WARNING, "it rears up and growls first (" + m.mood() + ")"));
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(m.mood() == Mood.HOSTILE && m.getTarget() == walker, "then it charges (" + m.mood() + ")");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = MUSIC_BATCH)
    public static void aNoteBlockPacifiesEveryBadgermoleWithinSixteenBlocks(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        BadgermoleEntity near = mole(helper, 8, 1, 6, 0f);
        BadgermoleEntity far = mole(helper, 8, 1, 6, 0f);
        far.setNoGravity(true);
        far.moveTo(far.getX(), far.getY() + 20, far.getZ());
        near.warn(null);
        helper.assertTrue(near.mood() == Mood.WARNING, "staged angry");
        helper.setBlock(new BlockPos(3, 1, 3), Blocks.NOTE_BLOCK);
        BlockPos abs = helper.absolutePos(new BlockPos(3, 1, 3));
        // what the vanilla note block does when played: post the Forge event
        MinecraftForge.EVENT_BUS.post(new NoteBlockEvent.Play(helper.getLevel(), abs,
                helper.getLevel().getBlockState(abs), 12, NoteBlockInstrument.HARP));
        helper.assertTrue(near.isTranquil() && near.mood() == Mood.TRANQUIL, "the music pacifies it");
        helper.assertTrue(near.tranquilTicks() == 5 * 60 * 20, "for five minutes");
        helper.assertTrue(near.getTarget() == null, "no aggression");
        helper.assertFalse(far.isTranquil(), "a badgermole 20 blocks away does not hear it");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = MUSIC_BATCH, timeoutTicks = 120)
    public static void aPlayingJukeboxKeepsBadgermolesTranquil(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        BadgermoleEntity m = mole(helper, 8, 1, 6, 0f);
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.JUKEBOX);
        JukeboxBlockEntity jb = (JukeboxBlockEntity) helper.getBlockEntity(new BlockPos(2, 1, 2));
        jb.setItem(0, new ItemStack(Items.MUSIC_DISC_CAT)); // as a player inserting a disc: it starts playing
        helper.succeedWhen(() -> {
            helper.assertTrue(m.isTranquil(), "a jukebox playing pacifies it");
            helper.setBlock(new BlockPos(2, 1, 2), Blocks.AIR); // stop the music for whatever runs here next
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void rootVegetablesTameOnlyATranquilBadgermole(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        BadgermoleEntity m = mole(helper, 8, 1, 6, 0f);
        ServerPlayer player = AirTestSupport.placedPlayer(helper, 3, 1, 6, 0f, 0f);
        ItemStack carrots = new ItemStack(Items.CARROT, 64);
        for (int i = 0; i < 40; i++) m.feed(player, carrots);
        helper.assertFalse(m.isTame(), "a restless badgermole is never tamed");
        helper.assertTrue(carrots.getCount() == 64, "and does not eat");
        m.pacify();
        boolean tamed = false;
        for (int i = 0; i < 60 && !tamed; i++) tamed = m.feed(player, carrots);
        helper.assertTrue(tamed && m.isTame() && m.isOwnedBy(player), "a tranquil one is tamed by roots (1 in 4)");
        helper.assertTrue(carrots.getCount() < 64, "it ate");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void aRiddenBadgermoleTunnelsStoneButLeavesOresAndObeysMobGriefing(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer rider = AirTestSupport.placedPlayer(helper, 4, 1, 2, 0f, 0f);
        BadgermoleEntity m = mole(helper, 8, 1, 3, 0f); // facing +z
        m.tame(rider);
        m.setSaddled(true);
        helper.assertTrue(rider.startRiding(m, true), "the owner mounts");
        // a 3 x 3 face of earth two blocks ahead, an iron ore in its middle
        for (int x = 7; x <= 9; x++) for (int y = 1; y <= 3; y++) helper.setBlock(new BlockPos(x, y, 5), Blocks.STONE);
        helper.setBlock(new BlockPos(8, 2, 5), Blocks.IRON_ORE);
        helper.setBlock(new BlockPos(7, 1, 5), Blocks.DIRT);
        GameRules.BooleanValue griefing = helper.getLevel().getGameRules().getRule(GameRules.RULE_MOBGRIEFING);
        boolean before = griefing.get();
        griefing.set(false, helper.getLevel().getServer());
        int removed = m.tunnelStep();
        griefing.set(before, helper.getLevel().getServer());
        helper.assertTrue(removed == 0, "mobGriefing off: nothing is bent");
        helper.assertBlockPresent(Blocks.STONE, new BlockPos(9, 3, 5));
        griefing.set(true, helper.getLevel().getServer());
        rider.zza = 1f; // the rider presses forward
        helper.runAfterDelay(3, () -> {
            griefing.set(before, helper.getLevel().getServer());
            for (int x = 7; x <= 9; x++) {
                for (int y = 1; y <= 3; y++) {
                    if (x == 8 && y == 2) continue;
                    helper.assertBlockPresent(Blocks.AIR, new BlockPos(x, y, 5));
                }
            }
            helper.assertBlockPresent(Blocks.IRON_ORE, new BlockPos(8, 2, 5));
            helper.assertTrue(m.isDigging(), "it digs");
            long drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, m.getBoundingBox().inflate(6)).size();
            helper.assertTrue(drops == 0, "no drops (" + drops + ")");
            rider.zza = 0f;
            m.ejectPassengers();
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void tunnellingNeverTakesObsidianBedrockOrBlockEntities(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        BadgermoleEntity m = mole(helper, 8, 1, 3, 0f);
        helper.setBlock(new BlockPos(7, 1, 5), Blocks.OBSIDIAN);
        helper.setBlock(new BlockPos(8, 1, 5), Blocks.BEDROCK);
        helper.setBlock(new BlockPos(9, 1, 5), Blocks.CHEST);
        helper.setBlock(new BlockPos(8, 2, 5), Blocks.DEEPSLATE);
        helper.setBlock(new BlockPos(9, 2, 5), Blocks.OAK_PLANKS);
        int removed = m.tunnelStep();
        helper.assertTrue(removed == 1, "only the deepslate goes (" + removed + ")");
        helper.assertBlockPresent(Blocks.OBSIDIAN, new BlockPos(7, 1, 5));
        helper.assertBlockPresent(Blocks.BEDROCK, new BlockPos(8, 1, 5));
        helper.assertBlockPresent(Blocks.CHEST, new BlockPos(9, 1, 5));
        helper.assertBlockPresent(Blocks.OAK_PLANKS, new BlockPos(9, 2, 5));
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aWildBadgermoleDigsANewPassageAndRefillsTheOld(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        for (int x = 1; x <= 15; x++) for (int y = 1; y <= 4; y++) for (int z = 0; z <= 11; z++) {
            boolean pocket = x >= 6 && x <= 10 && z >= 4 && z <= 7 && y <= 3;
            helper.setBlock(new BlockPos(x, y, z), pocket ? Blocks.AIR : Blocks.STONE);
        }
        BadgermoleEntity m = mole(helper, 8, 1, 5, 0f);
        int dug = m.digWildPassage(Direction.SOUTH); // toward +z
        helper.assertTrue(dug >= 9, "a new passage is dug (" + dug + ")");
        helper.assertBlockPresent(Blocks.AIR, new BlockPos(8, 2, 8));
        helper.assertBlockPresent(Blocks.AIR, new BlockPos(8, 2, 9));
        int again = m.digWildPassage(Direction.NORTH);
        helper.assertTrue(again >= 9, "another passage the other way (" + again + ")");
        helper.assertBlockPresent(Blocks.STONE, new BlockPos(8, 2, 9));
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aTameBadgermoleClearsStoneDebris(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer owner = AirTestSupport.placedPlayer(helper, 2, 1, 2, 0f, 0f);
        BadgermoleEntity m = mole(helper, 8, 1, 6, 0f);
        m.tame(owner);
        BlockPos at = helper.absolutePos(new BlockPos(11, 1, 6));
        ItemEntity cobble = new ItemEntity(helper.getLevel(), at.getX() + 0.5, at.getY() + 0.2, at.getZ() + 0.5,
                new ItemStack(Items.COBBLESTONE, 12));
        ItemEntity apple = new ItemEntity(helper.getLevel(), at.getX() + 0.5, at.getY() + 0.2, at.getZ() - 1.5,
                new ItemStack(Items.APPLE));
        helper.getLevel().addFreshEntity(cobble);
        helper.getLevel().addFreshEntity(apple);
        int cleared = m.clearDebris();
        helper.assertTrue(cleared == 1 && cobble.isRemoved(), "the cobblestone pile is pushed into the ground");
        helper.assertFalse(apple.isRemoved(), "other items are left alone");
        apple.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 120)
    public static void sixtySecondsOfStillnessBesideASniffingBadgermoleFireTheLesson(GameTestHelper helper) {
        listen();
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        BadgermoleEntity m = mole(helper, 8, 1, 6, 0f);
        ServerPlayer player = AirTestSupport.placedPlayer(helper, 8, 1, 3, 0f, 0f);
        LESSONS.remove(player.getUUID());
        helper.onEachTick(() -> BadgermoleVibrations.observe(player));
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(m.isSniffing(), "the badgermole sniffs the still player");
            BadgermoleLesson lesson = BadgermoleVibrations.lesson(player);
            helper.assertTrue(lesson.stillTicks() > 0, "stillness counts");
            helper.assertTrue(LESSONS.get(player.getUUID()) == null, "not yet");
            lesson.setStillTicks(BadgermoleLesson.LESSON_TICKS - 20); // fast-forward to 59 s
        });
        helper.runAfterDelay(50, () -> {
            helper.assertTrue(Integer.valueOf(1).equals(LESSONS.get(player.getUUID())),
                    "the lesson event fires once at 60 s (" + LESSONS.get(player.getUUID()) + ")");
            helper.assertFalse(m.isTame(), "nothing is granted by this lane");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void movingResetsTheLessonAndAttackingFailsIt(GameTestHelper helper) {
        listen();
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        BadgermoleEntity m = mole(helper, 8, 1, 6, 0f);
        m.pacify(); // so the test attack below does not start a fight that matters
        ServerPlayer player = AirTestSupport.placedPlayer(helper, 8, 1, 3, 0f, 0f);
        helper.onEachTick(() -> BadgermoleVibrations.observe(player));
        helper.runAfterDelay(25, () -> {
            BadgermoleLesson lesson = BadgermoleVibrations.lesson(player);
            helper.assertTrue(lesson.stillTicks() >= 10, "a streak builds (" + lesson.stillTicks() + ")");
            step(player, 0.6, 0);
            BadgermoleVibrations.observe(player);
            helper.assertTrue(lesson.stillTicks() == 0, "a step resets the streak");
        });
        helper.runAfterDelay(60, () -> {
            BadgermoleLesson lesson = BadgermoleVibrations.lesson(player);
            helper.assertTrue(lesson.stillTicks() > 0, "standing still again restarts it");
            m.hurt(helper.getLevel().damageSources().playerAttack(player), 1f);
            helper.assertTrue(lesson.stillTicks() == 0 && lesson.failed(helper.getLevel().getGameTime()),
                    "attacking a badgermole fails the lesson");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void wildBadgermolesSpawnOnlyDeepUnderground(GameTestHelper helper) {
        int y = AbilityGameTestSupport.relYAboveSurface(helper, 8, 6, 1);
        BlockPos surface = helper.absolutePos(new BlockPos(8, y, 6));
        helper.assertFalse(BadgermoleEntity.checkSpawnRules(CreatureEntities.BADGERMOLE.get(), helper.getLevel(),
                MobSpawnType.NATURAL, surface, helper.getLevel().getRandom()), "not under the open sky");
        helper.assertTrue(BadgermoleEntity.checkSpawnRules(CreatureEntities.BADGERMOLE.get(), helper.getLevel(),
                MobSpawnType.SPAWN_EGG, surface, helper.getLevel().getRandom()), "eggs always work");
        helper.assertTrue(CreatureEntities.BADGERMOLE.get().getWidth() == 2.4f
                && CreatureEntities.BADGERMOLE.get().getHeight() == 1.8f, "2.4 x 1.8");
        BadgermoleEntity m = helper.spawnWithNoFreeWill(CreatureEntities.BADGERMOLE.get(), new BlockPos(8, 1, 6));
        helper.assertTrue(m.getMaxHealth() == 60f && m.getArmorValue() == 6, "60 health, armor 6");
        helper.assertTrue(EntityType.getKey(m.getType()).getPath().equals("badgermole"), "id");
        helper.succeed();
    }
}
