package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;

/**
 * When the journal restores (earth spec 2.2): Borrowed edits on expiry, chunk unload, dimension
 * unload and server shutdown; on boot, incomplete operations roll back.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class EarthJournalEvents {
    private EarthJournalEvents() {}

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side != LogicalSide.SERVER) return;
        if (!(event.level instanceof ServerLevel level)) return;
        if (level.getGameTime() % EarthEditJournal.EXPIRY_CHECK_PERIOD != 0) return;
        EarthEditJournal.get(level).restoreExpired(level);
    }

    @SubscribeEvent
    public static void onChunkUnload(ChunkEvent.Unload event) {
        if (!(event.getChunk() instanceof LevelChunk chunk)) return;
        if (!(chunk.getLevel() instanceof ServerLevel level)) return;
        EarthEditJournal.get(level).restoreUnloadingChunk(chunk);
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            EarthEditJournal.get(level).restoreLoadedReverting(level);
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (ServerLevel level : event.getServer().getAllLevels()) {
            EarthEditJournal.get(level).restoreLoadedReverting(level);
        }
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        for (ServerLevel level : event.getServer().getAllLevels()) {
            // A failure in one dimension (or a poison entry) must never abort boot or the other levels.
            try {
                int restored = EarthEditJournal.get(level).recoverOnLoad(level);
                if (restored > 0) {
                    AvatarBending.LOGGER.info("Earth journal: rolled back {} block(s) left by an interrupted"
                            + " or borrowed edit in {}", restored, level.dimension().location());
                }
            } catch (Exception ex) {
                AvatarBending.LOGGER.error("Earth journal: boot recovery failed in {}; continuing",
                        level.dimension().location(), ex);
            }
        }
    }
}
