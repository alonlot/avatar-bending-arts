package com.avatarbending.ability.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.ChargeClock;
import com.avatarbending.core.earth.ShardFan;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthWorldEdit;
import com.avatarbending.world.earth.Metal;
import com.avatarbending.world.earth.MetalbendingVfx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The ironshard cloud made visible WHILE the key is held (earth spec #13: Kuvira's shard cloud):
 * from the first tick that counts as a hold, shards come loose one after another and hang in a
 * fan in front of the bender's chest, tight at first and opening as the hold grows
 * ({@link ShardFan#gatherSpread}). Nothing is spent during the hold (the cast takes the iron); a
 * hold with no metal to feed it gathers nothing. The release {@linkplain #claim claims} the gathered
 * shards and fans them out on the shove; a hold that ends any other way stops refreshing them, so
 * they drop and crumble (shards are phantom: never blocks).
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class MetalbendingCloud {
    static final float SHARD_SCALE = 1.7f;
    static final double RADIUS = 1.5;
    static final int GATHER_EVERY = 3;
    private static final String ID = "avatarbending:metalbending";

    private static final Map<UUID, Hold> HOLDS = new HashMap<>();

    private MetalbendingCloud() {}

    private static final class Hold {
        final List<EarthBlockConstruct> shards = new ArrayList<>();
        BlockState state = Metal.ironShard();
        boolean refused;
        int lastHeld = -1;
        int lastServerTick;
    }

    /** What a release takes over from the hold. */
    public static final class Gathered {
        private final List<EarthBlockConstruct> shards;

        Gathered(List<EarthBlockConstruct> shards) {
            this.shards = shards;
        }

        /** Up to {@code max} gathered shards (the rest are dropped). */
        List<EarthBlockConstruct> take(int max) {
            List<EarthBlockConstruct> keep = new ArrayList<>();
            for (EarthBlockConstruct s : shards) {
                if (s.isRemoved()) continue;
                if (keep.size() < max) keep.add(s); else s.crumble();
            }
            return keep;
        }

        void drop() {
            for (EarthBlockConstruct s : shards) if (!s.isRemoved()) s.fall();
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Hold h = HOLDS.remove(event.getEntity().getUUID());
        if (h != null) drop(h);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        HOLDS.clear();
    }

    /** One tick of an active hold ({@link Metalbending#chargingTick}); public so GameTests can drive it. */
    public static void charging(ServerPlayer player, int ticksHeld) {
        UUID id = player.getUUID();
        int now = player.server.getTickCount();
        Hold hold = HOLDS.get(id);
        if (hold != null && (ticksHeld <= hold.lastHeld || now - hold.lastServerTick > 1)) {
            HOLDS.remove(id);
            drop(hold);
            hold = null;
        }
        if (ticksHeld < Metalbending.GATHER_FROM) return;
        if (hold == null) {
            hold = open(player);
            HOLDS.put(id, hold);
        }
        hold.lastHeld = ticksHeld;
        hold.lastServerTick = now;
        if (hold.refused) return;
        ServerLevel level = player.serverLevel();
        float t = (ticksHeld - Metalbending.GATHER_FROM)
                / (float) Math.max(1, ChargeClock.MAX_CHARGE_TICKS - Metalbending.GATHER_FROM);
        int want = ShardFan.gathered(t, ShardFan.CLOUD);
        hold.shards.removeIf(EarthBlockConstruct::isRemoved);
        while (hold.shards.size() < want) {
            hold.shards.add(spawn(player, level, hold.state, ID));
        }
        arrange(player, hold.shards, hold.shards.size(), ShardFan.gatherSpread(t, Metalbending.SHARD_SPREAD), ticksHeld);
        if (ticksHeld % GATHER_EVERY == 0) {
            MetalbendingVfx.cloudGather(player, centre(player, 0, 1, 0f, 0), hold.shards.size());
        }
    }

    /** The hold the release ends: null when nothing was gathered (a release with no hold). */
    static Gathered claim(ServerPlayer player) {
        Hold h = HOLDS.remove(player.getUUID());
        if (h == null) return null;
        if (player.server.getTickCount() - h.lastServerTick > 2) {
            drop(h);
            return null;
        }
        h.shards.removeIf(EarthBlockConstruct::isRemoved);
        return h.shards.isEmpty() ? null : new Gathered(h.shards);
    }

    private static Hold open(ServerPlayer player) {
        Hold h = new Hold();
        BenderState state = BenderData.of(player).resolve().map(BenderData::state).orElse(null);
        if (state == null || !state.hasLearned(ID)) {
            h.refused = true;
            return h;
        }
        if (Metal.carriesShardIron(player)) return h;
        try (EarthEditSession s = EarthWorldEdit.beginMetal(player.serverLevel(), player, ID, 1)) {
            net.minecraft.core.BlockPos aimed = Metal.aimed(player, s, Metalbending.REACH);
            if (aimed == null) {
                h.refused = true;
            } else {
                h.state = player.level().getBlockState(aimed);
            }
        }
        return h;
    }

    static EarthBlockConstruct spawn(ServerPlayer player, ServerLevel level, BlockState state, String abilityId) {
        Vec3 c = centre(player, 0, 1, 0f, 0);
        return EarthBlockConstruct.create(level, EarthEntities.EARTH_SHARD.get(), player,
                        c.subtract(0, 0.2, 0), state, abilityId, 20 * 30)
                .phantom().shard().hold(c.subtract(0, 0.2, 0), SHARD_SCALE);
    }

    /** Hangs {@code shards} in the fan in front of the bender (called every tick until they are loosed). */
    static void arrange(ServerPlayer player, List<EarthBlockConstruct> shards, int total, float spread, int tick) {
        int n = Math.max(1, total);
        List<double[]> fan = ShardFan.directions(player.getYRot(), player.getXRot(), Math.max(n, 2), spread, ShardFan.TILT);
        for (int i = 0; i < shards.size() && i < fan.size(); i++) {
            EarthBlockConstruct s = shards.get(i);
            if (s.isRemoved()) continue;
            Vec3 c = centre(player, i, n, spread, tick, fan.get(i));
            s.hold(c.subtract(0, 0.2, 0), SHARD_SCALE);
            s.aim(new Vec3(fan.get(i)[0], fan.get(i)[1], fan.get(i)[2]));
        }
    }

    private static Vec3 centre(ServerPlayer p, int i, int n, float spread, int tick) {
        return centre(p, i, n, spread, tick, p.getLookAngle().equals(Vec3.ZERO) ? new double[]{0, 0, 1}
                : new double[]{p.getLookAngle().x, p.getLookAngle().y, p.getLookAngle().z});
    }

    private static Vec3 centre(ServerPlayer p, int i, int n, float spread, int tick, double[] dir) {
        double bob = Math.sin(tick * 0.35 + i * 1.7) * 0.15;
        return p.getEyePosition().add(dir[0] * RADIUS, dir[1] * RADIUS - 0.35 + bob, dir[2] * RADIUS);
    }

    private static void drop(Hold h) {
        for (EarthBlockConstruct s : h.shards) if (!s.isRemoved() && s.heldUnreleased()) s.fall();
    }
}
