package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.earth.ChuteLiftPadBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Carries a cart launched by a {@link ChuteLiftPadBlock} "up a segment" (earth spec 4) and no
 * further: the first time a launched cart is over any chute pad at least {@link #MIN_AGE_TICKS}
 * after its launch, it is stopped there and forgotten. That is the next loading point on the way
 * up -- or, if the pulse was too weak and the cart rolled back, the one it started from, which is
 * also safe. Carts never launched (gravity riders going down) are never touched. Entries expire
 * after {@link #MAX_AGE_TICKS} or when the cart is gone. Server-side only; nothing persists.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class ChuteLiftTracker {
    public static final int MIN_AGE_TICKS = 4;
    public static final int MAX_AGE_TICKS = 600;

    private record Launch(ResourceKey<Level> dimension, long launchTick) {}

    private static final Map<UUID, Launch> LAUNCHES = new HashMap<>();

    private ChuteLiftTracker() {}

    public static void track(ServerLevel level, AbstractMinecart cart) {
        LAUNCHES.put(cart.getUUID(), new Launch(level.dimension(), level.getGameTime()));
    }

    public static boolean isTracked(AbstractMinecart cart) {
        return LAUNCHES.containsKey(cart.getUUID());
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || LAUNCHES.isEmpty()) return;
        if (event.level instanceof ServerLevel level) tick(level);
    }

    static void tick(ServerLevel level) {
        Iterator<Map.Entry<UUID, Launch>> it = LAUNCHES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Launch> entry = it.next();
            Launch launch = entry.getValue();
            if (!launch.dimension().equals(level.dimension())) continue;
            long age = level.getGameTime() - launch.launchTick();
            Entity entity = level.getEntity(entry.getKey());
            if (!(entity instanceof AbstractMinecart cart) || !cart.isAlive() || age > MAX_AGE_TICKS) {
                it.remove();
                continue;
            }
            if (age < MIN_AGE_TICKS) continue;
            BlockPos rail = cart.getCurrentRailPosition();
            if (BaseRailBlock.isRail(level.getBlockState(rail))
                    && level.getBlockState(rail.below()).getBlock() instanceof ChuteLiftPadBlock) {
                cart.setDeltaMovement(Vec3.ZERO);
                cart.setPos(rail.getX() + 0.5D, cart.getY(), rail.getZ() + 0.5D);
                it.remove();
            }
        }
    }
}
