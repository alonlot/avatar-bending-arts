package com.avatarbending.gametest.earth;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.server.AbilityCaster;
import com.avatarbending.world.earth.EarthConfig;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Shared harness for every Plan 3B earth GameTest.
 *
 * <p>Casters are real {@link ServerPlayer}s built outside {@code PlayerList#placeNewPlayer} with a
 * channel-less {@link Connection} (the {@code ScrollAndEquipGameTests} technique): packets sent to
 * them (bender sync, messages, teleports, riding) are queued and dropped instead of NPEing, and
 * the join sequence that crashes headlessly never runs. They are not added to the level, so
 * nothing ticks them: tests that need a player's per-tick behaviour call the production tick
 * entry point (e.g. {@code EarthStatuses.tick}) directly.
 *
 * <p>Every cast goes through the real {@link AbilityCaster#tryCast} — the same validation,
 * chi spend, cooldown and cast hooks a {@code CUseAbilityPacket} runs (ruling R-CAST).
 */
public final class EarthTestSupport {
    public static final String ARENA = "earth/gametest_arena";
    public static final int SIZE_X = 16;
    public static final int SIZE_Y = 14;
    public static final int SIZE_Z = 16;
    private static final String NS = "avatarbending:";

    private EarthTestSupport() {}

    /** Fills every column of the arena from y=0 up to and including {@code topY}. */
    public static void ground(GameTestHelper h, Block block, int topY) {
        for (int x = 0; x < SIZE_X; x++) {
            for (int z = 0; z < SIZE_Z; z++) {
                for (int y = 0; y <= topY; y++) h.setBlock(x, y, z, block);
            }
        }
    }

    /** Ticks {@link #whenArenaHeld} waits for the held chunks' tickets to promote before it runs its body. */
    public static final int ARENA_HELD_SETTLE_TICKS = 5;

    /** Short-lived ticket: the chunks it names are held entity-ticking for a few ticks, then released by themselves. */
    private static final net.minecraft.server.level.TicketType<BlockPos> ARENA_HELD =
            net.minecraft.server.level.TicketType.create("avatarbending_test_earth_arena_held",
                    java.util.Comparator.comparingLong(BlockPos::asLong), 40);

    /**
     * Holds every chunk the arena touches entity-ticking (a plot can straddle chunk borders wherever it lands, and
     * nothing but the structure placement keeps them alive: an entity added to a chunk that is not yet entity-ticking
     * is not ticked, so a ridden construct would not have carried its rider yet), waits
     * {@link #ARENA_HELD_SETTLE_TICKS} ticks for the tickets to promote, then runs {@code body}. Runs from a test
     * sequence (never from a timed callback), so the body may register timed callbacks; times in the body are
     * relative to {@code h.getTick()} at that moment.
     */
    public static void whenArenaHeld(GameTestHelper h, Runnable body) {
        BlockPos a = h.absolutePos(BlockPos.ZERO);
        BlockPos b = h.absolutePos(new BlockPos(SIZE_X, SIZE_Y, SIZE_Z));
        for (int cx = Math.min(a.getX(), b.getX()) >> 4; cx <= Math.max(a.getX(), b.getX()) >> 4; cx++) {
            for (int cz = Math.min(a.getZ(), b.getZ()) >> 4; cz <= Math.max(a.getZ(), b.getZ()) >> 4; cz++) {
                h.getLevel().getChunkSource().addRegionTicket(ARENA_HELD, new net.minecraft.world.level.ChunkPos(cx, cz), 3, a);
            }
        }
        h.startSequence().thenExecuteAfter(ARENA_HELD_SETTLE_TICKS, () -> {}).thenWaitUntil(() -> {
            // Promotion of a held chunk is asynchronous and can take longer than the settle ticks when the server is
            // busy (a full run): wait until every arena chunk really is entity-ticking, or the aim query can miss.
            for (int cx = Math.min(a.getX(), b.getX()) >> 4; cx <= Math.max(a.getX(), b.getX()) >> 4; cx++) {
                for (int cz = Math.min(a.getZ(), b.getZ()) >> 4; cz <= Math.max(a.getZ(), b.getZ()) >> 4; cz++) {
                    h.assertTrue(h.getLevel().isPositionEntityTicking(new BlockPos(cx << 4, a.getY(), cz << 4)),
                            "the arena chunk " + cx + "," + cz + " is not entity-ticking yet");
                }
            }
        }).thenExecute(() -> {
            try {
                body.run();
            } catch (net.minecraft.gametest.framework.GameTestAssertException e) {
                throw e;
            } catch (RuntimeException e) {
                e.printStackTrace();
                h.fail("test body threw " + e);
            }
        });
    }

    /** A networked (channel-less) ServerPlayer standing at a relative position (use x.5/z.5 for a block centre). */
    public static ServerPlayer caster(GameTestHelper h, double x, double y, double z, float yaw, float pitch) {
        Abilities.bootstrap();
        ServerLevel level = h.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level,
                new GameProfile(UUID.randomUUID(), "earth-test"));
        new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), player);
        Vec3 abs = h.absoluteVec(new Vec3(x, y, z));
        player.moveTo(abs.x, abs.y, abs.z, yaw, pitch);
        // Never ticked, so vanilla never computes it: every caster starts grounded. Tests that
        // need an airborne bender call setOnGround(false) themselves.
        player.setOnGround(true);
        return player;
    }

    public static BenderState state(ServerPlayer p) {
        return BenderData.of(p).resolve()
                .orElseThrow(() -> new IllegalStateException("BenderData not attached")).state();
    }

    /** Earthbender at {@code tier} who learned the given family roots (paths without namespace), full chi. */
    public static BenderState earthbender(ServerPlayer p, MasteryTier tier, String... familyPaths) {
        Abilities.bootstrap();
        BenderState s = state(p);
        s.forceElement(Element.EARTH);
        s.setTier(tier);
        for (String path : familyPaths) {
            Ability a = Abilities.REGISTRY.get(NS + path)
                    .orElseThrow(() -> new IllegalStateException("not registered: " + path));
            BenderState.LearnResult r = s.learn(a.id(), Element.EARTH, a.requiredTier());
            if (r != BenderState.LearnResult.LEARNED && r != BenderState.LearnResult.ALREADY_KNOWN) {
                throw new IllegalStateException("could not learn " + path + ": " + r);
            }
        }
        s.chi().setAbsolute(s.chi().getMax());
        return s;
    }

    /** Learns raw ids without the registry (for families registered by a later task). */
    public static BenderState learnRaw(ServerPlayer p, MasteryTier tier, String... fullIds) {
        BenderState s = state(p);
        s.forceElement(Element.EARTH);
        s.setTier(tier);
        for (String id : fullIds) s.learn(id, Element.EARTH, MasteryTier.NOVICE);
        return s;
    }

    /**
     * Casts {@code avatarbending:<idPath>} through the real server caster. The server only casts
     * the EQUIPPED family (merged {@code CastRules} refusal {@code NOT_EQUIPPED}; 3B-T1 row D5), so
     * the id's family is equipped first, as a player picks it on the wheel. {@code equip} refuses
     * an unlearned family, so refusal tests are unaffected.
     */
    public static boolean cast(ServerPlayer p, String idPath, float charge) {
        BenderState s = state(p);
        String id = NS + idPath;
        Abilities.REGISTRY.get(id).ifPresent(a -> s.equip(a.family()));
        return AbilityCaster.tryCast(p, s, id, charge);
    }

    /** Item entities inside this test's own plot volume only (no margin that could reach a neighbour plot). */
    public static int itemsInsidePlot(GameTestHelper h) {
        BlockPos a = h.absolutePos(BlockPos.ZERO);
        BlockPos b = h.absolutePos(new BlockPos(SIZE_X, SIZE_Y, SIZE_Z));
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(a, b)).size();
    }

    public static AABB arena(GameTestHelper h) {
        BlockPos a = h.absolutePos(BlockPos.ZERO);
        BlockPos b = h.absolutePos(new BlockPos(SIZE_X, SIZE_Y, SIZE_Z));
        return new AABB(a, b).inflate(1.0);
    }

    /**
     * Item entities inside this test's own plot volume. Never the 1-block margin of {@link #arena}: that
     * reaches into the neighbouring plot, whose own drops (seen: a stray rail 0.125 blocks past the plot
     * edge, spawned at the start of the test) fail a "nothing dropped" assertion depending on where the
     * plot lands.
     */
    public static int itemEntities(GameTestHelper h) {
        return itemsInsidePlot(h);
    }

    /** Ids of every item entity in the arena now; pass to {@link #newItemsNear} to ignore them. */
    public static java.util.Set<UUID> itemIds(GameTestHelper h) {
        java.util.Set<UUID> ids = new java.util.HashSet<>();
        for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, arena(h))) ids.add(e.getUUID());
        return ids;
    }

    /**
     * Item entities NOT in {@code before} within 2 blocks of any of the relative {@code cells}: exactly the
     * items this test's own edits could have dropped. Arena-wide counts also saw strays from neighbouring
     * GameTest plots and from setup (flaky "found 1"); this keeps the zero-drop assertion just as strict for
     * the edited cells and their dependents.
     */
    public static int newItemsNear(GameTestHelper h, java.util.Set<UUID> before, BlockPos... cells) {
        int n = 0;
        for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, arena(h))) {
            if (before.contains(e.getUUID())) continue;
            for (BlockPos rel : cells) {
                if (new AABB(h.absolutePos(rel)).inflate(2.0).contains(e.position())) { n++; break; }
            }
        }
        return n;
    }

    public static <T extends Entity> List<T> entities(GameTestHelper h, Class<T> type) {
        return h.getLevel().getEntitiesOfClass(type, arena(h));
    }

    public static BlockState at(GameTestHelper h, int x, int y, int z) {
        return h.getBlockState(new BlockPos(x, y, z));
    }

    /** How many blocks of {@code block} are in the arena layer {@code y}. */
    public static int count(GameTestHelper h, Block block, int y) {
        int n = 0;
        for (int x = 0; x < SIZE_X; x++) {
            for (int z = 0; z < SIZE_Z; z++) {
                if (at(h, x, y, z).is(block)) n++;
            }
        }
        return n;
    }

    /** Registers a global Forge listener for the duration of {@code body} (filter on your own positions). */
    public static <E extends Event> void withListener(Class<E> type, Consumer<E> listener, Runnable body) {
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, type, listener);
        try {
            body.run();
        } finally {
            MinecraftForge.EVENT_BUS.unregister(listener);
        }
    }

    /** Runs {@code body} synchronously with the journal cap overridden, then removes the override. */
    public static void withJournalCap(int cap, Runnable body) {
        EarthConfig.overrideJournalCap(cap);
        try {
            body.run();
        } finally {
            EarthConfig.overrideJournalCap(null);
        }
    }

    /** Runs {@code body} synchronously under another world_edits mode, restoring the old one. */
    public static void withWorldEdits(EarthConfig.WorldEditMode mode, Runnable body) {
        EarthConfig.overrideWorldEdits(mode); // never set() the spec: see EarthConfig's override note
        try {
            body.run();
        } finally {
            EarthConfig.overrideWorldEdits(null);
        }
    }

    /** A damage source caused by {@code attacker} that passes a fresh player's spawn invulnerability. */
    public static DamageSource attackBy(ServerLevel level, LivingEntity attacker) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(DamageTypes.GENERIC_KILL), attacker, attacker);
    }
}
