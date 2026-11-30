package com.avatarbending.entity.creatures;

import com.avatarbending.AvatarBending;
import com.avatarbending.item.air.BisonWhistleItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The keyed bison whistle's call (creatures spec 3.1; air spec lines 387 and 416-418): only the
 * bison the whistle is keyed to answers, from any distance in the same dimension.
 *
 * <ul>
 *   <li>Loaded in the caller's level: it answers at once ({@link FlyingBisonEntity#answerCall}).</li>
 *   <li>Not loaded, last seen in the caller's dimension ({@link BisonBond}): its chunk is
 *       force-loaded for up to {@value #LOAD_TIMEOUT} ticks; when the bison appears it answers and
 *       the chunk is released. If it never appears the bond is stale and is released.</li>
 *   <li>Another dimension: refused with a hint (ruling C-5).</li>
 * </ul>
 */
public final class BisonCall {
    public static final int LOAD_TIMEOUT = 200;

    public enum Result { NOT_KEYED, CALLED, LOADING, OTHER_DIMENSION, LOST }

    private record Pending(UUID caller, ServerLevel level, ChunkPos chunk, long expires) {}

    private static final Map<UUID, Pending> PENDING = new ConcurrentHashMap<>();
    private static boolean listening;

    private BisonCall() {}

    /** Called by {@link BisonWhistleItem#use} after the whistle is blown. */
    public static Result answer(ServerPlayer caller, ItemStack whistle) {
        Optional<UUID> keyed = BisonWhistleItem.bondedBison(whistle);
        if (keyed.isEmpty()) return Result.NOT_KEYED;
        UUID bisonId = keyed.get();
        MinecraftServer server = caller.server;
        for (ServerLevel level : server.getAllLevels()) {
            Entity e = level.getEntity(bisonId);
            if (e instanceof FlyingBisonEntity bison && bison.isAlive()) {
                if (level != caller.serverLevel()) {
                    caller.displayClientMessage(Component.translatable("message.avatarbending.flying_bison.other_dimension"), true);
                    return Result.OTHER_DIMENSION;
                }
                bison.answerCall(caller);
                return Result.CALLED;
            }
        }
        Optional<BisonBond.Entry> entry = BisonBond.get(server).forBison(bisonId);
        if (entry.isEmpty()) {
            caller.displayClientMessage(Component.translatable("message.avatarbending.flying_bison.no_answer"), true);
            return Result.LOST;
        }
        if (!entry.get().dimension().equals(caller.serverLevel().dimension())) {
            caller.displayClientMessage(Component.translatable("message.avatarbending.flying_bison.other_dimension"), true);
            return Result.OTHER_DIMENSION;
        }
        ServerLevel level = caller.serverLevel();
        BlockPos pos = entry.get().lastPos();
        ChunkPos chunk = new ChunkPos(pos);
        level.setChunkForced(chunk.x, chunk.z, true);
        PENDING.put(bisonId, new Pending(caller.getUUID(), level, chunk, level.getGameTime() + LOAD_TIMEOUT));
        ensureListening();
        return Result.LOADING;
    }

    private static synchronized void ensureListening() {
        if (listening) return;
        listening = true;
        MinecraftForge.EVENT_BUS.addListener(BisonCall::onServerTick);
    }

    private static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || PENDING.isEmpty()) return;
        Iterator<Map.Entry<UUID, Pending>> it = PENDING.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Pending> e = it.next();
            Pending p = e.getValue();
            Entity found = p.level().getEntity(e.getKey());
            ServerPlayer caller = event.getServer().getPlayerList().getPlayer(p.caller());
            if (found instanceof FlyingBisonEntity bison && bison.isAlive()) {
                it.remove();
                if (caller != null && caller.serverLevel() == p.level()) bison.answerCall(caller);
                p.level().setChunkForced(p.chunk().x, p.chunk().z, false);
            } else if (p.level().getGameTime() > p.expires()) {
                it.remove();
                p.level().setChunkForced(p.chunk().x, p.chunk().z, false);
                BisonBond.get(event.getServer()).release(e.getKey());
                AvatarBending.LOGGER.info("Bonded bison {} did not answer; bond released", e.getKey());
                if (caller != null) {
                    caller.displayClientMessage(Component.translatable("message.avatarbending.flying_bison.no_answer"), true);
                }
            }
        }
    }

    /** True while a call to {@code bison} waits for its chunk to load (GameTests). */
    public static boolean isPending(UUID bison) {
        return PENDING.containsKey(bison);
    }
}
