package com.avatarbending.client.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.client.vfx.VfxDrawQueue;
import com.avatarbending.client.vfx.VfxTextures;
import com.avatarbending.core.earth.CableSag;
import com.avatarbending.primitive.vfx.StripMesh;
import com.avatarbending.primitive.vfx.View;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The metalbending grapple cable (earth spec #13): a thin dark-metal ribbon with a slight sag from the
 * caster's hand to the anchor for as long as the grapple is attached and while it zips (the server sends
 * {@code SMetalCablePacket} when the cable pulls). Queued into the mod's strip-mesh draw queue by
 * {@code VfxFrame} each frame; it slackens as the bender nears the anchor and ends on arrival.
 * Client thread only.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class MetalCableRenderer {
    private static final int SEGMENTS = 14;
    /** The cable ends this close to its anchor. */
    private static final double ARRIVED = 1.6;
    /** Cable width on screen, pixels. */
    private static final double PIXELS = 8.0;
    private static final float[] DARK = {0.1f, 0.11f, 0.14f};
    private static final float[] EDGE = {0.85f, 0.88f, 0.92f};

    private static final class Cable {
        final double x, y, z;
        int left;

        Cable(double x, double y, double z, int left) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.left = left;
        }
    }

    private static final Map<Integer, Cable> CABLES = new ConcurrentHashMap<>();

    private MetalCableRenderer() {}

    public static void accept(int entityId, double x, double y, double z, int ticks) {
        CABLES.put(entityId, new Cable(x, y, z, ticks));
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || CABLES.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        for (Iterator<Map.Entry<Integer, Cable>> it = CABLES.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Integer, Cable> e = it.next();
            Cable c = e.getValue();
            Entity who = mc.level == null ? null : mc.level.getEntity(e.getKey());
            boolean arrived = who != null
                    && who.position().add(0, 1.0, 0).distanceToSqr(c.x, c.y, c.z) < ARRIVED * ARRIVED;
            if (who == null || who.isRemoved() || arrived || --c.left <= 0) it.remove();
        }
    }

    /** Queues every live cable for this frame (called by {@code VfxFrame}). */
    public static void render(float partialTick) {
        if (CABLES.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        View view = VfxDrawQueue.view();
        double fov = mc.options.fov().get();
        double screenH = mc.getWindow().getHeight();
        for (Map.Entry<Integer, Cable> e : CABLES.entrySet()) {
            Entity who = mc.level.getEntity(e.getKey());
            if (who == null) continue;
            Cable c = e.getValue();
            Vec3 hand = handOf(who, partialTick);
            double len = hand.distanceTo(new Vec3(c.x, c.y, c.z));
            // Slackens as the bender closes on the anchor (full sag far away, near taut when close).
            double[] pts = CableSag.points(new double[] {hand.x, hand.y, hand.z}, new double[] {c.x, c.y, c.z},
                    SEGMENTS + 1, CableSag.sag(len, Math.min(1.0, len / 8.0)));
            int n = SEGMENTS + 1;
            double[] hw = new double[n];
            double[] hwEdge = new double[n];
            float[] alpha = new float[n];
            for (int i = 0; i < n; i++) {
                double dx = pts[i * 3] - view.x, dy = pts[i * 3 + 1] - view.y, dz = pts[i * 3 + 2] - view.z;
                hw[i] = CableSag.halfWidth(PIXELS, Math.sqrt(dx * dx + dy * dy + dz * dz), fov, screenH, 0.012);
                hwEdge[i] = hw[i] * 0.28;
                alpha[i] = 1f;
            }
            StripMesh.build(VfxDrawQueue.sink(VfxTextures.STRIP_WATER, VfxDrawQueue.Style.LIQUID), view, pts, hw,
                    alpha, n, 0f, 1.5f, DARK[0], DARK[1], DARK[2], 1f);
            StripMesh.build(VfxDrawQueue.sink(VfxTextures.STRIP_WATER, VfxDrawQueue.Style.LIQUID), view, pts, hwEdge,
                    alpha, n, 0.3f, 1.5f, EDGE[0], EDGE[1], EDGE[2], 0.9f);
        }
    }

    /** Where the cable leaves the bender: in front of the chest, a little to the right, as the server's hands. */
    static Vec3 handOf(Entity who, float partialTick) {
        Vec3 p = who.getPosition(partialTick);
        double yaw = Math.toRadians(who.getViewYRot(partialTick));
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        return p.add(fx * 0.55 - fz * 0.25, who.getBbHeight() * 0.62, fz * 0.55 + fx * 0.25);
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        CABLES.clear();
    }
}
