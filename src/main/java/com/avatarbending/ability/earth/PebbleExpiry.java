package com.avatarbending.ability.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.PebbleLifetime;
import com.avatarbending.world.earth.EarthScheduler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Makes earth writing pebbles self-cleaning. Every piece carries an entity tag and the game time it
 * expires at (saved with the entity). The scheduled crumble normally removes it; if the server stops
 * first, the piece is discarded when it next joins a level once its time has passed, or has its
 * removal re-scheduled for the time that is left.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class PebbleExpiry {
    public static final String TAG = "avatarbending_pebble";
    public static final String EXPIRY_KEY = "avatarbending_pebble_expiry";

    private PebbleExpiry() {}

    static void mark(Entity piece, long expiresAt) {
        piece.addTag(TAG);
        piece.getPersistentData().putLong(EXPIRY_KEY, expiresAt);
    }

    /** The expiry game time of a pebble piece, or -1 when {@code e} is not one. */
    public static long expiryOf(Entity e) {
        if (!(e instanceof Display.BlockDisplay) || !e.getTags().contains(TAG)) return -1L;
        return e.getPersistentData().contains(EXPIRY_KEY) ? e.getPersistentData().getLong(EXPIRY_KEY) : 0L;
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !event.loadedFromDisk()) return;
        Entity e = event.getEntity();
        long expiry = expiryOf(e);
        if (expiry < 0) return;
        long remaining = PebbleLifetime.remaining(expiry, level.getGameTime());
        if (remaining <= 0) {
            event.setCanceled(true);
            return;
        }
        EarthScheduler.schedule(level, (int) remaining, () -> {
            if (!e.isRemoved()) e.discard();
        });
    }
}
