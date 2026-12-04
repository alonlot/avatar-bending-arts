package com.avatarbending.client.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.air.AirTuning;
import com.avatarbending.client.anim.PlayerAnimDriver;
import com.avatarbending.core.ChargeClock;
import com.avatarbending.primitive.ChargeTracker;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.VfxConfig;
import com.avatarbending.vfx.air.AirParticleOptions;
import com.avatarbending.vfx.air.AirSprite;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashSet;
import java.util.Set;

/**
 * The airbender's windup (charge) look, the air counterpart of the fire fist-ember cue: while an air
 * technique is being held, air is GATHERED between the hands - curls and thin wind lines drawn in
 * from round the bender, a vortex arc circling the hands that tightens as the charge builds, and
 * at a strong charge grit stirring at the feet. Client-only; it owns no state: it reads the
 * charge the animation driver already tracks, so it starts and ends exactly with the hold.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class AirChargeCue {
    private static final Set<String> AIR_IDS = new HashSet<>();

    static {
        for (AirTuning.Entry e : AirTuning.ROSTER) AIR_IDS.add(e.id());
    }

    private AirChargeCue() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.isPaused()) return;
        for (AbstractClientPlayer player : level.players()) {
            ChargeTracker.State charge = PlayerAnimDriver.chargeOf(player);
            if (charge != null && AIR_IDS.contains(charge.abilityId())) emit(level, player, charge.heldTicks(), charge.abilityId());
        }
    }

    private static void emit(ClientLevel level, AbstractClientPlayer player, int held, String abilityId) {
        float k = Mth.clamp(held / (float) ChargeClock.MAX_CHARGE_TICKS, 0f, 1f);
        RandomSource rnd = level.random;
        double yaw = Math.toRadians(player.yBodyRot);
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        double cx = player.getX() + fx * 0.5, cy = player.getY() + 1.2, cz = player.getZ() + fz * 0.5;
        VfxConfigScaler q = n -> VfxConfig.get().scaleParticles(n);

        if (com.avatarbending.ability.air.AirShield.ID.equals(abilityId)) shieldDome(level, player, k);
        if (com.avatarbending.ability.air.AirBall.ID.equals(abilityId) || com.avatarbending.ability.air.AirBall.LEVITATE.equals(abilityId)) {
            heldBall(level, cx, cy - 0.1, cz, k);
        }
        // the vortex arc circling the hands, tightening as the charge builds
        double r = 0.6 - 0.25 * k;
        for (int i = q.n(2 + Math.round(k * 2)); i > 0; i--) {
            double a = rnd.nextDouble() * Mth.TWO_PI;
            double ox = Math.cos(a), oz = Math.sin(a);
            float s = AirSprite.orbitSpeed(r);
            level.addParticle(AirParticleOptions.of(AirSprite.SWIRL, VfxRamp.AIR, 0.7f + 0.3f * k, 12),
                    cx + ox * r, cy + (rnd.nextDouble() - 0.5) * 0.4, cz + oz * r, ox * s, 0.0, oz * s);
        }
        // curls drawn in from round the bender
        for (int i = q.n(2 + Math.round(k * 2)); i > 0; i--) {
            double[] p = around(rnd, 1.0 + 0.4 * rnd.nextDouble());
            level.addParticle(AirParticleOptions.of(AirSprite.WISP, VfxRamp.AIR, 0.45f + 0.2f * k, 14),
                    cx + p[0], cy + p[1] * 0.6, cz + p[2], -p[0] * 0.09, -p[1] * 0.05, -p[2] * 0.09);
        }
        // thin wind lines converging on the hands
        for (int i = q.n(1 + Math.round(k)); i > 0; i--) {
            double[] p = around(rnd, 1.1);
            level.addParticle(AirParticleOptions.of(AirSprite.STREAK, VfxRamp.AIR_STREAK, 0.8f, 7),
                    cx + p[0], cy + p[1] * 0.6, cz + p[2], -p[0] * 0.14, -p[1] * 0.08, -p[2] * 0.14);
        }
        // a strong charge stirs grit at the feet
        if (k > 0.5f && rnd.nextFloat() < k) {
            double a = rnd.nextDouble() * Mth.TWO_PI;
            level.addParticle(AirParticleOptions.of(AirSprite.DUST, VfxRamp.AIR_DUST, 1.0f, 14),
                    player.getX() + Math.cos(a) * 0.5, player.getY() + 0.1, player.getZ() + Math.sin(a) * 0.5,
                    Math.cos(a) * 0.06, 0.0, Math.sin(a) * 0.06);
        }
    }

    /**
     * Air Ball's hold: the ball itself spins in the cupped palms (the show: a small cyan ball, about 0.45 block, in the
     * hands before the throw). A cluster of soft cyan-grey puffs fills a sphere that grows from {@link #BALL_R0} to
     * {@link #BALL_R1} blocks with the charge, wrapped by two swirl curls turning round it. Every tick, so it stays solid.
     */
    private static void heldBall(ClientLevel level, double cx, double cy, double cz, float k) {
        RandomSource rnd = level.random;
        double r = BALL_R0 + (BALL_R1 - BALL_R0) * k;
        for (int i = VfxConfig.get().scaleParticles(14); i > 0; i--) {
            double[] p = around(rnd, r * (0.3 + 0.7 * rnd.nextDouble()));
            level.addParticle(AirParticleOptions.of(AirSprite.CLOUD, VfxRamp.AIR_TEAL, (float) (1.4 * r + 0.3), 5),
                    cx + p[0], cy + p[1], cz + p[2], 0.0, 0.0, 0.0);
        }
        for (int i = VfxConfig.get().scaleParticles(2); i > 0; i--) {
            double a = rnd.nextDouble() * Mth.TWO_PI;
            double ox = Math.cos(a), oz = Math.sin(a);
            float s = AirSprite.orbitSpeed((float) (r + 0.06));
            level.addParticle(AirParticleOptions.of(AirSprite.SWIRL, VfxRamp.AIR_STREAK, (float) (r * 2.2 + 0.3), 6),
                    cx + ox * (r + 0.06), cy + (rnd.nextDouble() - 0.5) * r, cz + oz * (r + 0.06), ox * s, 0.0, oz * s);
        }
    }

    /** CONSTANTS: the held air ball's radius (blocks) at the start of the hold and at a full charge (0.45 block wide, then bigger). */
    private static final double BALL_R0 = 0.2, BALL_R1 = 0.4;

    /**
     * Air Shield's hold: the dome is up while the key is down. Swirling bands of wind stand round the bender at four
     * heights (a hemisphere of 2.2 blocks that thickens with the charge), the same look the released shield keeps.
     */
    private static void shieldDome(ClientLevel level, AbstractClientPlayer player, float k) {
        RandomSource rnd = level.random;
        double radius = 2.2;
        for (double s : new double[]{0.08, 0.45, 0.75, 0.95}) {
            double ringR = Math.max(0.35, radius * Math.sqrt(1.0 - s * s));
            float speed = AirSprite.orbitSpeed((float) ringR);
            int n = VfxConfig.get().scaleParticles(4 + Math.round(4 * k));
            for (int i = 0; i < n; i++) {
                double a = rnd.nextDouble() * Mth.TWO_PI;
                double ox = Math.cos(a), oz = Math.sin(a);
                level.addParticle(AirParticleOptions.of(AirSprite.SWIRL, VfxRamp.AIR, (float) Math.max(0.9, ringR * 1.1), 14),
                        player.getX() + ox * ringR, player.getY() + 0.1 + radius * s, player.getZ() + oz * ringR,
                        ox * speed, 0.0, oz * speed);
            }
        }
        level.addParticle(AirParticleOptions.of(AirSprite.WISP, VfxRamp.AIR, 0.9f, 14),
                player.getX() + (rnd.nextDouble() - 0.5) * 4, player.getY() + rnd.nextDouble() * 2.2, player.getZ() + (rnd.nextDouble() - 0.5) * 4, 0, 0.02, 0);
    }

    private static double[] around(RandomSource rnd, double radius) {
        double a = rnd.nextDouble() * Mth.TWO_PI;
        double y = rnd.nextDouble() * 2 - 1;
        double h = Math.sqrt(1 - y * y);
        return new double[]{Math.cos(a) * h * radius, y * radius, Math.sin(a) * h * radius};
    }

    @FunctionalInterface
    private interface VfxConfigScaler { int n(int base); }
}
