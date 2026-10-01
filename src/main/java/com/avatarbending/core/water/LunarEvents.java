package com.avatarbending.core.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.config.WaterConfig;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Announces the lunar events of water spec 2.1 / 7 to water benders: the full moon rising (Tui,
 * the moon spirit, at her zenith — the ambient full-moon cue) and a lunar eclipse starting and
 * ending (D8). Once per transition per level: the tick handler samples every 20 game ticks and
 * LunarWatch reports only changes. Fixed-time dimensions (Nether, End) have no moon and are skipped.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class LunarEvents {
    public static final ResourceLocation FULL_MOON_SOUND_ID =
            new ResourceLocation(AvatarBending.MODID, "water.full_moon");

    private static final Map<ResourceKey<Level>, LunarWatch.Phase> LAST = new ConcurrentHashMap<>();

    private LunarEvents() {}

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side != LogicalSide.SERVER) return;
        if (!(event.level instanceof ServerLevel level)) return;
        if (level.dimensionType().hasFixedTime()) return;
        if (level.getGameTime() % 20L != 0L) return;

        LunarWatch.Phase now = LunarWatch.Phase.at(
                WaterChiSampler.lunarDayTime(level), WaterConfig.eclipsePeriod());
        for (LunarWatch.Event e : observe(level.dimension(), now)) {
            announce(level.players(), e);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        LAST.clear();
    }

    /**
     * Records {@code now} as the level's remembered phase and returns the events since the previous
     * observation. The first observation of a level after start returns nothing.
     */
    public static List<LunarWatch.Event> observe(ResourceKey<Level> dimension, LunarWatch.Phase now) {
        LunarWatch.Phase before = LAST.put(dimension, now);
        return LunarWatch.between(before, now);
    }

    /** Drops a level's remembered phase (tests; the stop handler clears every level). */
    public static void forget(ResourceKey<Level> dimension) {
        LAST.remove(dimension);
    }

    /** @return how many players were notified (water benders only). */
    public static int announce(List<ServerPlayer> players, LunarWatch.Event event) {
        int notified = 0;
        for (ServerPlayer player : players) {
            if (!isWaterBender(player)) continue;
            switch (event) {
                case FULL_MOON_RISE -> {
                    player.playNotifySound(fullMoonSound(), SoundSource.AMBIENT, 1.0f, 1.0f);
                    player.displayClientMessage(
                            Component.translatable("message.avatarbending.water.full_moon"), true);
                }
                case ECLIPSE_START -> player.sendSystemMessage(
                        Component.translatable("message.avatarbending.water.eclipse_start"));
                case ECLIPSE_END -> player.sendSystemMessage(
                        Component.translatable("message.avatarbending.water.eclipse_end"));
            }
            notified++;
        }
        return notified;
    }

    /** Plan B's avatarbending:water.full_moon once registered, else a vanilla chime. */
    public static SoundEvent fullMoonSound() {
        if (ForgeRegistries.SOUND_EVENTS.containsKey(FULL_MOON_SOUND_ID)) {
            SoundEvent registered = ForgeRegistries.SOUND_EVENTS.getValue(FULL_MOON_SOUND_ID);
            if (registered != null) return registered;
        }
        return SoundEvents.AMETHYST_BLOCK_CHIME;
    }

    public static boolean isWaterBender(ServerPlayer player) {
        return BenderData.of(player).map(d -> d.state().getElement() == Element.WATER).orElse(false);
    }
}
