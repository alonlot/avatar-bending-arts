package com.avatarbending.core.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.network.Net;
import com.avatarbending.network.air.SAirCuePacket;
import com.avatarbending.entity.BendingConstruct;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Server-side Hypersensitivity (Air spec line 98): every {@link Hypersensitivity#SCAN_INTERVAL_TICKS}
 * ticks each airbender is scanned for unseen threats (a mob hunting them, or a projectile or someone
 * else's bending construct flying at them, outside the view cone and inside the sensing range); the nearest one becomes one small cue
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
        // Projectiles and other people's bending constructs both read as "something flying at me".
        List<Entity> flying = new ArrayList<>(level.getEntitiesOfClass(Projectile.class, box,
                p -> p.isAlive() && p.getOwner() != player && !restingArrow(p)));
        flying.addAll(level.getEntitiesOfClass(BendingConstruct.class, box,
                c -> c.isAlive() && !player.getUUID().equals(c.ownerId())));
        for (Entity e : flying) {
            Vec3 v = motionOf(e);
            Vec3 to = me.subtract(e.position());
            if (!Hypersensitivity.incoming(v.x, v.y, v.z, to.x, to.y, to.z)) continue;
            double d = to.length();
            if (d >= range || d >= bestDistance) continue;
            float rel = Hypersensitivity.relativeYawDegrees(viewYaw, e.getX() - me.x, e.getZ() - me.z);
            if (!Hypersensitivity.outsideView(rel)) continue;
            best = new Cue(rel, Hypersensitivity.intensity(strength, d, range), true);
            bestDistance = d;
        }
        return Optional.ofNullable(best);
    }

    /**
     * Velocity if the entity keeps one, else how far it really moved last tick (constructs that
     * move themselves with setPos leave their delta movement at zero).
     */
    private static Vec3 motionOf(Entity e) {
        Vec3 v = e.getDeltaMovement();
        if (v.lengthSqr() >= Hypersensitivity.MIN_THREAT_SPEED * Hypersensitivity.MIN_THREAT_SPEED) return v;
        return new Vec3(e.getX() - e.xo, e.getY() - e.yo, e.getZ() - e.zo);
    }

    /**
     * An arrow or trident stuck in a block keeps the residual delta movement of its last step, so
     * its velocity alone would cue forever. AbstractArrow.inGround (SRG f_36703_) is protected
     * and unsynced; read it reflectively, and if that fails fall back to the "never picked up and
     * not moving last tick" test.
     */
    public static boolean restingArrow(Projectile p) {
        if (!(p instanceof AbstractArrow arrow)) return false;
        Field field = InGroundField.FIELD;
        if (field != null) {
            try {
                return field.getBoolean(arrow);
            } catch (IllegalAccessException | RuntimeException ignored) {
                // fall through
            }
        }
        return arrow.getX() == arrow.xo && arrow.getY() == arrow.yo && arrow.getZ() == arrow.zo;
    }

    private static final class InGroundField {
        static final Field FIELD = find();

        private static Field find() {
            try {
                return ObfuscationReflectionHelper.findField(AbstractArrow.class, "f_36703_");
            } catch (RuntimeException e) {
                return null;
            }
        }
    }
}
