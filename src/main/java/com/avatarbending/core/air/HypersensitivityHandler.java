package com.avatarbending.core.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.network.Net;
import com.avatarbending.network.air.SAirCuePacket;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Optional;

/**
 * Server-side Hypersensitivity (Air spec line 98): every {@link Hypersensitivity#SCAN_INTERVAL_TICKS}
 * ticks each airbender is scanned for unseen threats (a mob hunting them, or a projectile flying at
 * them, outside the view cone and inside the sensing range); the nearest one becomes one small cue
 * packet, at most once per {@link Hypersensitivity#CUE_COOLDOWN_TICKS}. The geometry is the pure
 * {@link Hypersensitivity}; this class only reads the world.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class HypersensitivityHandler {
    public record Cue(float relativeYaw, float intensity, boolean projectile) {}

    private HypersensitivityHandler() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % Hypersensitivity.SCAN_INTERVAL_TICKS != 0) return;
        if (player.connection == null || player.isSpectator() || !AirBenders.isAirBender(player)) return;
        AirData.of(player).ifPresent(data -> {
            long now = player.level().getGameTime();
            if (now - data.lastCueGameTime() < Hypersensitivity.CUE_COOLDOWN_TICKS) return;
            detect(player).ifPresent(cue -> {
                data.setLastCueGameTime(now);
                Net.sendToClient(player, new SAirCuePacket(cue.relativeYaw(), cue.intensity(), cue.projectile()));
            });
        });
    }

    /** The nearest unseen approaching threat, if any. Public seam for GameTests. */
    public static Optional<Cue> detect(ServerPlayer player) {
        Level level = player.level();
        HeadStyle head = AirData.of(player).map(d -> d.state().getHeadStyle()).orElse(HeadStyle.NONE);
        boolean indoors = !level.canSeeSky(BlockPos.containing(player.getEyePosition()));
        float strength = Hypersensitivity.strength(head, indoors);
        double range = Hypersensitivity.range(strength);
        AABB box = player.getBoundingBox().inflate(range);
        Vec3 me = player.position();
        float viewYaw = player.getYHeadRot();

        Cue best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Mob mob : level.getEntitiesOfClass(Mob.class, box, m -> m.isAlive() && m.getTarget() == player)) {
            double d = mob.position().distanceTo(me);
            if (d >= range || d >= bestDistance) continue;
            float rel = Hypersensitivity.relativeYawDegrees(viewYaw, mob.getX() - me.x, mob.getZ() - me.z);
            if (!Hypersensitivity.outsideView(rel)) continue;
            best = new Cue(rel, Hypersensitivity.intensity(strength, d, range), false);
            bestDistance = d;
        }
        for (Projectile p : level.getEntitiesOfClass(Projectile.class, box,
                p -> p.isAlive() && p.getOwner() != player)) {
            Vec3 v = p.getDeltaMovement();
            Vec3 to = me.subtract(p.position());
            if (!Hypersensitivity.approaching(v.x, v.y, v.z, to.x, to.y, to.z)) continue;
            double d = to.length();
            if (d >= range || d >= bestDistance) continue;
            float rel = Hypersensitivity.relativeYawDegrees(viewYaw, p.getX() - me.x, p.getZ() - me.z);
            if (!Hypersensitivity.outsideView(rel)) continue;
            best = new Cue(rel, Hypersensitivity.intensity(strength, d, range), true);
            bestDistance = d;
        }
        return Optional.ofNullable(best);
    }
}
