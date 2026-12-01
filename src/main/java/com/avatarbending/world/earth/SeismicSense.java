package com.avatarbending.world.earth;

import com.avatarbending.core.earth.HeartRead;
import com.avatarbending.core.earth.SeismicFidelity;
import com.avatarbending.core.earth.SeismicMarker;
import com.avatarbending.network.Net;
import com.avatarbending.network.earth.SSeismicSensePacket;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Seismic sense's server services (earth spec #12): the heartbeat read (truth-seeing), the cavity
 * probe, and the overlay packet to the bender's own client. Server thread only.
 */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = com.avatarbending.AvatarBending.MODID)
public final class SeismicSense {
    /** The probe searches the 5 x 5 columns under the feet. */
    public static final int PROBE_HALF_WIDTH = 2;

    private static final Map<UUID, HeartRead.Reading> LAST_READING = new HashMap<>();
    private static final Map<UUID, Integer> LAST_PROBE = new HashMap<>();

    public record Cavity(int depth, int cells, List<SeismicMarker> markers) {}

    private SeismicSense() {}

    /** Heartbeat and breathing of {@code target}; empty when the fidelity allows no heartbeat (sand, air, wood). */
    public static Optional<HeartRead.Reading> readHeart(LivingEntity target, SeismicFidelity fidelity) {
        if (!fidelity.heartbeat()) return Optional.empty();
        boolean hurt = target.getLastDamageSource() != null || target.hurtTime > 0;
        float health = target.getHealth() / Math.max(1f, target.getMaxHealth());
        return Optional.of(HeartRead.of(hurt, target.isSprinting(), health));
    }

    /**
     * The hollow under {@code feet}: the shallowest air cell of the 5 x 5 columns below, 2..maxDepth
     * blocks down (depth counted from the feet block), and every air cell of the same pocket found
     * in that range (its size).
     */
    public static Optional<Cavity> probe(ServerLevel level, BlockPos feet, int maxDepth) {
        int first = -1;
        int cells = 0;
        List<SeismicMarker> markers = new ArrayList<>();
        int depthCap = Math.max(2, Math.min(maxDepth, 48));
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int d = 2; d <= depthCap; d++) {
            for (int dx = -PROBE_HALF_WIDTH; dx <= PROBE_HALF_WIDTH; dx++) {
                for (int dz = -PROBE_HALF_WIDTH; dz <= PROBE_HALF_WIDTH; dz++) {
                    pos.set(feet.getX() + dx, feet.getY() - d, feet.getZ() + dz);
                    if (!level.isInWorldBounds(pos) || !level.isLoaded(pos) || !level.getBlockState(pos).isAir()) continue;
                    if (first < 0) first = d;
                    cells++;
                    if (markers.size() < SeismicMarker.MAX_MARKERS) {
                        markers.add(new SeismicMarker(SeismicMarker.CAVITY, pos.getX() + 0.5f, pos.getY(), pos.getZ() + 0.5f, 1f, 1f));
                    }
                }
            }
        }
        return first < 0 ? Optional.empty() : Optional.of(new Cavity(first, cells, markers));
    }

    public static void rememberReading(ServerPlayer caster, HeartRead.Reading reading) {
        LAST_READING.put(caster.getUUID(), reading);
    }

    public static Optional<HeartRead.Reading> lastReading(ServerPlayer caster) {
        return Optional.ofNullable(LAST_READING.get(caster.getUUID()));
    }

    public static void rememberProbe(ServerPlayer caster, int depth) {
        LAST_PROBE.put(caster.getUUID(), depth);
    }

    /** Depth of the last probe's cavity, -1 for solid ground, empty if never probed. */
    public static Optional<Integer> lastProbeDepth(ServerPlayer caster) {
        return Optional.ofNullable(LAST_PROBE.get(caster.getUUID()));
    }

    /** Forgets a player's reads when they leave. */
    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void onLogout(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
        LAST_READING.remove(event.getEntity().getUUID());
        LAST_PROBE.remove(event.getEntity().getUUID());
    }

    public static void send(ServerPlayer player, boolean active, int lifeTicks, List<SeismicMarker> markers) {
        send(player, active, EarthChiSampler.seismic(player), 0, lifeTicks, markers);
    }

    /** Sends the bender's own client an overlay update (only the bender feels their own sense). */
    public static void send(ServerPlayer player, boolean active, SeismicFidelity fidelity, int heartBpm,
                            int lifeTicks, List<SeismicMarker> markers) {
        if (player.connection == null) return;
        Net.sendToClient(player, new SSeismicSensePacket(active, lifeTicks, fidelity, heartBpm, markers));
    }
}
