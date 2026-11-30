package com.avatarbending.worldgen.water;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/**
 * Shared plumbing for the water trials and interaction blocks (ruling P-3 / D10: masters and
 * elders are blocks that speak in chat). Server-side only. Plan B's water cues are played through
 * {@code ability/water/WaterSoundCues} (looked up by id, vanilla fallback; AM-13).
 */
public final class WaterTrials {

    private WaterTrials() {}

    /** The player's bending state, or null if the capability is missing. */
    public static BenderState state(ServerPlayer player) {
        return BenderData.of(player).resolve().map(BenderData::state).orElse(null);
    }

    /** A chat line keyed {@code message.avatarbending.<key>}. */
    public static void say(ServerPlayer player, String key, Object... args) {
        player.displayClientMessage(Component.translatable("message.avatarbending." + key, args), false);
    }

    public static void play(ServerLevel level, BlockPos pos, SoundEvent sound, float pitch) {
        level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0f, pitch);
    }
}
