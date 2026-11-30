package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.VibrationSense;
import com.avatarbending.entity.earth.BadgermoleEntity;
import com.avatarbending.registry.EarthSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.VanillaGameEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Badgermoles and music (earth spec 7): canon shows nomads pacifying them with song. A note block
 * played, a jukebox playing a disc or a goat horn sounded within 16 blocks pacifies every
 * badgermole in range for 5 minutes (P-7). ServerLevel#gameEvent posts Forge's
 * {@link VanillaGameEvent} for every vanilla game event; this listens for the three musical ones
 * (a playing jukebox repeats JUKEBOX_PLAY every second, so the calm lasts as long as the disc).
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class BadgermoleMusic {
    private BadgermoleMusic() {}

    public static boolean isMusic(GameEvent e) {
        return e == GameEvent.NOTE_BLOCK_PLAY || e == GameEvent.JUKEBOX_PLAY || e == GameEvent.INSTRUMENT_PLAY;
    }

    @SubscribeEvent
    public static void onVanillaGameEvent(VanillaGameEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (!isMusic(event.getVanillaEvent())) return;
        pacifyNear(level, event.getEventPosition());
    }

    /** Pacifies every badgermole within MUSIC_RADIUS of {@code at}; returns how many. */
    public static int pacifyNear(ServerLevel level, Vec3 at) {
        double r = VibrationSense.MUSIC_RADIUS;
        long now = level.getGameTime();
        int count = 0;
        for (BadgermoleEntity mole : level.getEntitiesOfClass(BadgermoleEntity.class, AABB.ofSize(at, 2 * r, 2 * r, 2 * r))) {
            if (!VibrationSense.hearsMusic(Math.sqrt(mole.distanceToSqr(at)))) continue;
            boolean wasCalm = mole.isPacified(now);
            mole.pacify(now + VibrationSense.PACIFY_TICKS);
            count++;
            if (!wasCalm) {
                level.playSound(null, mole.getX(), mole.getY(), mole.getZ(),
                        EarthSounds.BADGERMOLE_PACIFIED.get(), SoundSource.NEUTRAL, 1.0f, 1.0f);
            }
        }
        return count;
    }
}
