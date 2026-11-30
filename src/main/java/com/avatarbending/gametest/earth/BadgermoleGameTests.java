package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.VibrationSense;
import com.avatarbending.entity.earth.BadgermoleEntity;
import com.avatarbending.gametest.ProjectileGameTestSupport.AttackLog;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.registry.EarthItems;
import com.avatarbending.world.earth.BadgermoleMusic;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.InstrumentTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.item.InstrumentItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

import static com.avatarbending.gametest.ProjectileGameTestSupport.logAttacksOn;

/**
 * Plan 3D Task 8: the badgermole (earth spec 3, 6, 7; ruling P-7). Blind: it hunts by the
 * vibration of footsteps, never by sight; music calms it for five minutes.
 *
 * <p>Two kinds of test. The direct ones call {@link BadgermoleEntity#updateVibrationTarget} with a
 * detached player (no AI runs: spawnWithNoFreeWill). The LIVE ones run the real thing: a mole with
 * its AI, real {@code ServerPlayer}s added to the level ({@code ServerLevel.addNewPlayer}, the
 * pattern of FireBreathingGameTests), the real target goal sampling them and the real melee goal
 * attacking; the music tests drive a real note block, jukebox and goat horn, whose vanilla code
 * posts the game event that Forge turns into the {@code VanillaGameEvent} BadgermoleMusic hears.
 * Moles stand in the middle of the 16 x 12 structure, so a player of a neighbouring test is never
 * within the six-block range.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class BadgermoleGameTests {
    private static final String BATCH = "earth_badgermole";
    /**
     * Every test that makes music (or calls BadgermoleMusic.pacifyNear) runs ALONE in its own batch:
     * music calms every badgermole within 16 blocks, which reaches the moles of neighbouring plots of
     * the same batch and made calmWearsOff (and any "still wild" assertion) depend on plot layout.
     * Batches run one after another, so a single-test batch has no neighbours.
     */
    private static final String MUSIC_NOTE = "earth_badgermole_music_note";
    private static final String MUSIC_JUKEBOX = "earth_badgermole_music_jukebox";
    private static final String MUSIC_HORN = "earth_badgermole_music_horn";
    private static final String MUSIC_RANGE = "earth_badgermole_music_range";
    private static final BlockPos MOLE = new BlockPos(8, 1, 6);

    private BadgermoleGameTests() {}

    /** A mole with no AI (the direct tests drive its senses by hand). */
    private static BadgermoleEntity still(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        return helper.spawnWithNoFreeWill(EarthEntities.BADGERMOLE.get(), MOLE);
    }

    /** A mole with its AI running. */
    private static BadgermoleEntity live(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        return helper.spawn(EarthEntities.BADGERMOLE.get(), MOLE);
    }

    /** A real survival player added to the level at the structure-relative point. */
    private static ServerPlayer inLevel(GameTestHelper helper, List<ServerPlayer> spawned, double x, double z) {
        ServerPlayer player = EarthEquipmentTestSupport.networked(helper, x, 1, z, 0f, 0f);
        helper.getLevel().addNewPlayer(player);
        spawned.add(player);
        return player;
    }

    private static Runnable cleanup(GameTestHelper helper, List<ServerPlayer> spawned, AttackLog... logs) {
        return () -> {
            for (AttackLog log : logs) log.close();
            for (ServerPlayer p : spawned) {
                if (!p.isRemoved()) helper.getLevel().removePlayerImmediately(p, Entity.RemovalReason.DISCARDED);
            }
        };
    }

    /** Two samples: the second after the player moved by (dx, dz). */
    private static void hear(GameTestHelper helper, BadgermoleEntity mole, ServerPlayer p, double dx, double dz) {
        long t = helper.getLevel().getGameTime();
        mole.updateVibrationTarget(List.of(p), t);
        p.moveTo(p.getX() + dx, p.getY(), p.getZ() + dz, p.getYRot(), p.getXRot());
        mole.updateVibrationTarget(List.of(p), t + VibrationSense.SAMPLE_TICKS);
    }

    /**
     * Footsteps: from now on the player walks a small circle (0.8 blocks radius) round the spot
     * where it stands, a few tenths of a block per tick, so every sample finds it has moved.
     */
    private static void pace(GameTestHelper helper, ServerPlayer player) {
        double cx = player.getX();
        double cz = player.getZ();
        helper.onEachTick(() -> {
            if (player.isRemoved()) return;
            double a = helper.getTick() * 0.3;
            player.moveTo(cx + 0.8 * Math.cos(a), player.getY(), cz + 0.8 * Math.sin(a), 0f, 0f);
        });
    }

    private static boolean attackedBy(AttackLog log, Entity attacker) {
        return log.sources.stream().anyMatch(s -> s.getEntity() == attacker);
    }

    // ------------------------------------------------------------------ the blind hunt (direct)

    @GameTest(template = "empty", batch = BATCH)
    public static void aWalkingPlayerNearbyBecomesTheTarget(GameTestHelper helper) {
        BadgermoleEntity mole = still(helper);
        ServerPlayer walker = EarthEquipmentTestSupport.detached(helper, 12.5, 1, 6.5, 0f, 0f);
        hear(helper, mole, walker, 0, 1.0);
        helper.assertTrue(mole.getTarget() == walker, "a moving player four blocks away is felt and targeted");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aStillOrSneakingPlayerIsNotFelt(GameTestHelper helper) {
        BadgermoleEntity mole = still(helper);
        ServerPlayer still = EarthEquipmentTestSupport.detached(helper, 12.5, 1, 6.5, 0f, 0f);
        hear(helper, mole, still, 0, 0);
        helper.assertTrue(mole.getTarget() == null, "standing still makes no vibration");

        ServerPlayer sneaker = EarthEquipmentTestSupport.detached(helper, 12.5, 1, 4.5, 0f, 0f);
        sneaker.setShiftKeyDown(true);
        hear(helper, mole, sneaker, 0, 1.0);
        helper.assertTrue(mole.getTarget() == null, "sneaking steps make no vibration");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void blindnessMeansWallsDoNotHideYou(GameTestHelper helper) {
        BadgermoleEntity mole = still(helper);
        for (int y = 1; y <= 4; y++) for (int z = 2; z <= 10; z++) helper.setBlock(10, y, z, Blocks.STONE);
        ServerPlayer walker = EarthEquipmentTestSupport.detached(helper, 12.5, 1, 6.5, 0f, 0f);
        helper.assertFalse(mole.hasLineOfSight(walker), "setup: the wall hides the walker");
        hear(helper, mole, walker, 0, 1.0);
        helper.assertTrue(mole.getTarget() == walker, "it hunts by vibration, not by sight");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aPlayerBeyondSixBlocksIsIgnored(GameTestHelper helper) {
        BadgermoleEntity mole = still(helper);
        ServerPlayer far = EarthEquipmentTestSupport.detached(helper, 15.5, 1, 1.5, 0f, 0f);
        helper.assertTrue(mole.distanceTo(far) > VibrationSense.HOSTILE_RANGE, "setup: beyond six blocks");
        hear(helper, mole, far, 0, 1.0);
        helper.assertTrue(mole.getTarget() == null, "P-7: hostile only within six blocks");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aTargetThatFallsSilentIsForgotten(GameTestHelper helper) {
        BadgermoleEntity mole = still(helper);
        ServerPlayer walker = EarthEquipmentTestSupport.detached(helper, 12.5, 1, 6.5, 0f, 0f);
        hear(helper, mole, walker, 0, 1.0);
        long t = helper.getLevel().getGameTime() + VibrationSense.SAMPLE_TICKS;
        mole.updateVibrationTarget(List.of(walker), t + VibrationSense.FORGET_TICKS);
        helper.assertTrue(mole.getTarget() == walker, "still remembered right at the forget limit");
        mole.updateVibrationTarget(List.of(walker), t + VibrationSense.FORGET_TICKS + 1);
        helper.assertTrue(mole.getTarget() == null, "a player who keeps still is forgotten");
        helper.succeed();
    }

    // ------------------------------------------------------------------ the live hunt

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void liveAnApproachingPlayerWhoMovesIsAttacked(GameTestHelper helper) {
        BadgermoleEntity mole = live(helper);
        List<ServerPlayer> spawned = new ArrayList<>();
        ServerPlayer walker = inLevel(helper, spawned, 13.5, 6.5);
        AttackLog log = logAttacksOn(walker);
        Runnable cleanup = cleanup(helper, spawned, log);
        helper.runAtTickTime(195, cleanup);
        pace(helper, walker);
        helper.succeedWhen(() -> {
            helper.assertTrue(mole.getTarget() == walker, "the moving player is the mole's target");
            helper.assertTrue(attackedBy(log, mole), "and the mole attacks it");
            cleanup.run();
        });
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 120)
    public static void liveASneakingPlayerAndAStillOneAreLeftAlone(GameTestHelper helper) {
        BadgermoleEntity mole = live(helper);
        List<ServerPlayer> spawned = new ArrayList<>();
        ServerPlayer sneaker = inLevel(helper, spawned, 12.5, 8.5);
        sneaker.setShiftKeyDown(true);
        ServerPlayer statue = inLevel(helper, spawned, 4.5, 4.5);
        AttackLog sneakLog = logAttacksOn(sneaker);
        AttackLog statueLog = logAttacksOn(statue);
        Runnable cleanup = cleanup(helper, spawned, sneakLog, statueLog);
        pace(helper, sneaker);
        helper.runAtTickTime(100, () -> {
            try {
                helper.assertTrue(mole.getTarget() == null, "neither a creeping nor a motionless player is felt");
                helper.assertFalse(attackedBy(sneakLog, mole) || attackedBy(statueLog, mole), "nobody is attacked");
            } finally {
                cleanup.run();
            }
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------ music

    @GameTest(template = "empty", batch = MUSIC_NOTE, timeoutTicks = 60)
    public static void aNoteBlockPlayedNearbyCalmsIt(GameTestHelper helper) {
        BadgermoleEntity mole = still(helper);
        helper.setBlock(new BlockPos(2, 1, 6), Blocks.NOTE_BLOCK);
        helper.assertFalse(mole.isPacified(helper.getLevel().getGameTime()), "setup: not calm yet");
        // Powering it plays it: NoteBlock#neighborChanged -> playNote -> ServerLevel#gameEvent
        // (NOTE_BLOCK_PLAY) -> Forge VanillaGameEvent -> BadgermoleMusic.
        helper.setBlock(new BlockPos(1, 1, 6), Blocks.REDSTONE_BLOCK);
        helper.succeedWhen(() -> {
            long now = helper.getLevel().getGameTime();
            helper.assertTrue(mole.isPacified(now), "music puts it in a tranquil state");
            helper.assertTrue(mole.isPacified(now + VibrationSense.PACIFY_TICKS - 20), "for five minutes");
            helper.assertTrue(mole.isCalm(), "the calm is synced for the calm animation");
            ServerPlayer walker = EarthEquipmentTestSupport.detached(helper, 12.5, 1, 6.5, 0f, 0f);
            hear(helper, mole, walker, 0, 1.0);
            helper.assertTrue(mole.getTarget() == null, "a calmed badgermole ignores footsteps");
        });
    }

    @GameTest(template = "empty", batch = MUSIC_JUKEBOX, timeoutTicks = 80)
    public static void aJukeboxPlayingADiscCalmsIt(GameTestHelper helper) {
        BadgermoleEntity mole = still(helper);
        BlockPos at = new BlockPos(2, 1, 9);
        helper.setBlock(at, Blocks.JUKEBOX);
        JukeboxBlockEntity jukebox = (JukeboxBlockEntity) helper.getBlockEntity(at);
        helper.assertTrue(jukebox != null, "setup: the jukebox has its block entity");
        // A playing jukebox posts JUKEBOX_PLAY from its own block-entity tick, once a second.
        jukebox.setItem(0, new ItemStack(Items.MUSIC_DISC_CAT));
        helper.succeedWhen(() -> helper.assertTrue(mole.isPacified(helper.getLevel().getGameTime()),
                "a disc playing seven blocks away calms it"));
    }

    @GameTest(template = "empty", batch = MUSIC_HORN)
    public static void aGoatHornSoundedNearbyCalmsIt(GameTestHelper helper) {
        BadgermoleEntity mole = still(helper);
        ServerPlayer herder = EarthEquipmentTestSupport.networked(helper, 1.5, 1, 1.5, 0f, 0f);
        ItemStack horn = new ItemStack(Items.GOAT_HORN);
        InstrumentItem.setRandom(horn, InstrumentTags.GOAT_HORNS, RandomSource.create(7L));
        herder.setItemInHand(InteractionHand.MAIN_HAND, horn);
        // The real item use: InstrumentItem#use posts INSTRUMENT_PLAY at the player.
        horn.use(helper.getLevel(), herder, InteractionHand.MAIN_HAND);
        helper.assertTrue(mole.isPacified(helper.getLevel().getGameTime()), "the goat horn calms it");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = MUSIC_RANGE)
    public static void onlyMusicWithinSixteenBlocksCalms(GameTestHelper helper) {
        BadgermoleEntity mole = still(helper);
        long now = helper.getLevel().getGameTime();
        Vec3 molePos = mole.position();
        helper.getLevel().gameEvent(null, GameEvent.STEP, molePos.add(2, 0, 0));
        helper.getLevel().gameEvent(null, GameEvent.BLOCK_PLACE, molePos.add(2, 0, 0));
        helper.assertFalse(mole.isPacified(now), "footsteps and building are not music");
        helper.assertTrue(BadgermoleMusic.pacifyNear(helper.getLevel(), molePos.add(16.5, 0, 0)) == 0,
                "a note 16.5 blocks away is out of earshot");
        helper.assertFalse(mole.isPacified(now), "so the mole is still wild");
        helper.assertTrue(BadgermoleMusic.pacifyNear(helper.getLevel(), molePos.add(15.5, 0, 0)) == 1,
                "a note 15.5 blocks away reaches it");
        helper.assertTrue(mole.isPacified(now), "and calms it");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 140)
    public static void liveACalmedBadgermoleNeverAttacks(GameTestHelper helper) {
        BadgermoleEntity mole = live(helper);
        mole.pacify(helper.getLevel().getGameTime() + VibrationSense.PACIFY_TICKS);
        List<ServerPlayer> spawned = new ArrayList<>();
        ServerPlayer walker = inLevel(helper, spawned, 11.5, 6.5);
        AttackLog log = logAttacksOn(walker);
        Runnable cleanup = cleanup(helper, spawned, log);
        pace(helper, walker);
        helper.runAtTickTime(120, () -> {
            try {
                helper.assertTrue(mole.isCalm(), "still calm");
                helper.assertTrue(mole.getTarget() == null, "a pacified mole takes no target");
                helper.assertFalse(attackedBy(log, mole), "and attacks nobody, however much they walk");
            } finally {
                cleanup.run();
            }
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 40)
    public static void calmWearsOff(GameTestHelper helper) {
        BadgermoleEntity mole = still(helper);
        mole.pacify(helper.getLevel().getGameTime() + 5);
        helper.runAtTickTime(10, () -> {
            helper.assertFalse(mole.isPacified(helper.getLevel().getGameTime()), "pacification is timed");
            helper.assertFalse(mole.isCalm(), "and the synced calm follows");
            ServerPlayer walker = EarthEquipmentTestSupport.detached(helper, 12.5, 1, 6.5, 0f, 0f);
            hear(helper, mole, walker, 0, 1.0);
            helper.assertTrue(mole.getTarget() == walker, "without music it hunts again");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------ the creature itself

    @GameTest(template = "empty", batch = BATCH)
    public static void attributesAreRegisteredAndItIsEnormous(GameTestHelper helper) {
        helper.assertTrue(DefaultAttributes.hasSupplier(EarthEntities.BADGERMOLE.get()), "attributes are registered");
        BadgermoleEntity mole = still(helper);
        helper.assertTrue(mole.getMaxHealth() >= 80f, "enormous: 80 health");
        helper.assertTrue(mole.getAttributeValue(Attributes.ATTACK_DAMAGE) >= 7.0, "the claws hit hard");
        helper.assertTrue(mole.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 0.9, "and it does not budge");
        helper.assertTrue(mole.getBbWidth() >= 2.0f && mole.getBbHeight() >= 1.5f, "a body two blocks wide, 1.5 tall");
        helper.assertFalse(mole.removeWhenFarAway(1000.0), "the cavern's residents never despawn");
        helper.assertTrue(((SpawnEggItem) EarthItems.BADGERMOLE_SPAWN_EGG.get()).getType(null) == EarthEntities.BADGERMOLE.get(),
                "the spawn egg hatches a badgermole");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void itIsNoMountAndNeverSpawnsNaturally(GameTestHelper helper) {
        BadgermoleEntity mole = still(helper);
        ServerPlayer rider = EarthEquipmentTestSupport.networked(helper, 8.5, 1, 4.5, 0f, 0f);
        helper.assertFalse(rider.startRiding(mole, false), "P-7: not a mount (Phase 5)");
        helper.assertTrue(mole.getPassengers().isEmpty(), "nobody sits on it");
        for (Biome biome : helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME)) {
            for (MobCategory category : MobCategory.values()) {
                helper.assertFalse(biome.getMobSettings().getMobs(category).unwrap().stream()
                                .anyMatch(d -> d.type == EarthEntities.BADGERMOLE.get()),
                        "no biome spawns badgermoles (the cavern keeps its two)");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void theCalmSurvivesASave(GameTestHelper helper) {
        BadgermoleEntity mole = still(helper);
        long until = helper.getLevel().getGameTime() + 1234;
        mole.pacify(until);
        mole.setHome(helper.absolutePos(MOLE));
        CompoundTag tag = mole.saveWithoutId(new CompoundTag());
        BadgermoleEntity copy = EarthEntities.BADGERMOLE.get().create(helper.getLevel());
        helper.assertTrue(copy != null, "setup: a fresh mole");
        copy.load(tag);
        helper.assertTrue(copy.isPacified(until - 1) && !copy.isPacified(until), "the calm lasts exactly as long after a reload");
        helper.assertTrue(helper.absolutePos(MOLE).equals(copy.getHome()), "and it remembers its home");
        helper.succeed();
    }

    // ------------------------------------------------------------------ the trial actor (lane-earth-world)

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 600)
    public static void aCalmLeadWalksItsRouteAndStampsEachPadInOrder(GameTestHelper helper) {
        BadgermoleEntity mole = live(helper);
        mole.pacify(helper.getLevel().getGameTime() + VibrationSense.PACIFY_TICKS);
        helper.assertTrue(((com.avatarbending.entity.creatures.BadgermoleTrialActor) mole).isPacified(),
                "music-calm reads as willing to lead");
        List<BlockPos> route = List.of(helper.absolutePos(new BlockPos(3, 0, 2)),
                helper.absolutePos(new BlockPos(12, 0, 2)), helper.absolutePos(new BlockPos(12, 0, 9)));
        mole.leadRoute(route);
        helper.assertTrue(mole.getLeadPad() != null && mole.getLeadPad().equals(route.get(0)), "it heads for the first pad");
        helper.succeedWhen(() -> {
            helper.assertTrue(mole.stampedPads().size() == route.size(),
                    "stamped " + mole.stampedPads().size() + " of " + route.size() + " (mole at "
                            + helper.relativeVec(mole.position()) + ", pad " + mole.getLeadPad() + " rel "
                            + (mole.getLeadPad() == null ? null : helper.relativePos(mole.getLeadPad()))
                            + ", path done " + mole.getNavigation().isDone() + ", calm " + mole.isCalm() + ")");
            helper.assertTrue(mole.stampedPads().equals(route), "the pads are stamped in route order");
            helper.assertTrue(mole.getLeadPad() == null, "and the route is finished");
        });
    }
}
