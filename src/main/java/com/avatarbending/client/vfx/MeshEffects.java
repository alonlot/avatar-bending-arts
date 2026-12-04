package com.avatarbending.client.vfx;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.SustainedEffects;
import com.avatarbending.primitive.VfxQuality;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.primitive.vfx.View;
import com.avatarbending.vfx.VfxConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The live {@link VfxSpec.Mesh}es on this client: one-shots (an impact flash, a slash crescent)
 * and the held meshes of sustained effects (a fireball's body, a shield, a breath cone). A mesh
 * anchored to a {@link BendingConstruct} is drawn by that construct's entity renderer
 * ({@code client.ConstructVfxRenderer}) at its interpolated position, so it is frustum-culled with
 * the entity; every other mesh is drawn by {@link #renderFree} once per frame. Ages on the client
 * tick, draws per frame. Client thread only.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class MeshEffects {

    /** Most meshes alive at once; beyond it new one-shots are dropped (a misbehaving server). */
    public static final int MAX_LIVE = 256;
    private static final int SUSTAINED_FADE_IN = 3;

    /** One live mesh. */
    public static final class Instance {
        private VfxSpec.Mesh mesh;
        private final int anchorId;
        private final boolean sustained;
        private final long seed = ThreadLocalRandom.current().nextLong(1L << 40);
        private int age;
        private int releasedAt = -1;
        /** Where an anchored BOLT's anchor was first drawn: the bolt reaches back toward it. */
        private double[] boltStart;

        private Instance(VfxSpec.Mesh mesh, int anchorId, boolean sustained) {
            this.mesh = mesh;
            this.anchorId = anchorId;
            this.sustained = sustained;
        }

        private int fadeTicks() {
            return Math.max(2, Math.min(10, mesh.lifetimeTicks()));
        }

        boolean dead() {
            if (!sustained) return age >= mesh.lifetimeTicks();
            return releasedAt >= 0 && age - releasedAt >= fadeTicks();
        }

        /** 0..1 through a one-shot's life (sustained: always 0.5, mid-life). */
        float life(float pt) {
            if (!sustained) return Math.min(1f, (age + pt) / mesh.lifetimeTicks());
            return 0.5f;
        }

        float fade(float pt) {
            float t = age + pt;
            if (!sustained) {
                MeshKind k = mesh.kind();
                if (k == MeshKind.FLASH || k == MeshKind.SHOCKWAVE) return 1f; // shaped by the painter
                float life = t / mesh.lifetimeTicks();
                float in = Math.min(1f, t / 2f);
                float out = life < 0.6f ? 1f : Math.max(0f, (1f - life) / 0.4f);
                return Math.min(in, out);
            }
            float in = Math.min(1f, t / SUSTAINED_FADE_IN);
            if (releasedAt < 0) return in;
            return Math.max(0f, Math.min(in, 1f - (t - releasedAt) / fadeTicks()));
        }

        public void reconfigure(VfxSpec.Mesh next) {
            this.mesh = next;
        }

        public void release() {
            if (releasedAt < 0) releasedAt = age;
        }
    }

    private static final List<Instance> LIVE = new ArrayList<>();
    private static final Map<Integer, List<Instance>> BY_ANCHOR = new HashMap<>();
    private static long ticks;
    private static boolean reportedCap;

    private MeshEffects() {}

    /** A one-shot mesh at its world origin. */
    public static void spawn(VfxSpec.Mesh mesh) {
        add(new Instance(mesh, SustainedEffects.NO_ANCHOR, false));
    }

    /** A held mesh of a sustained effect; anchored when {@code anchorId != NO_ANCHOR}. */
    public static Instance hold(VfxSpec.Mesh mesh, int anchorId) {
        Instance i = new Instance(mesh, anchorId, true);
        return add(i) ? i : null;
    }

    /** Removes a held mesh at once, without its fade (level change, replaced effect). */
    public static void discard(Instance i) {
        if (i == null) return;
        LIVE.remove(i);
        unindex(i);
    }

    private static boolean add(Instance i) {
        if (LIVE.size() >= MAX_LIVE) {
            if (!reportedCap) {
                reportedCap = true;
                AvatarBending.LOGGER.warn("More than {} VFX meshes alive; dropping new ones", MAX_LIVE);
            }
            return false;
        }
        LIVE.add(i);
        if (i.anchorId != SustainedEffects.NO_ANCHOR) {
            BY_ANCHOR.computeIfAbsent(i.anchorId, k -> new ArrayList<>()).add(i);
        }
        return true;
    }

    private static void unindex(Instance i) {
        List<Instance> list = BY_ANCHOR.get(i.anchorId);
        if (list != null) {
            list.remove(i);
            if (list.isEmpty()) BY_ANCHOR.remove(i.anchorId);
        }
    }

    public static void clearAll() {
        LIVE.clear();
        BY_ANCHOR.clear();
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            if (!LIVE.isEmpty()) clearAll();
            return;
        }
        if (mc.isPaused()) return;
        ticks++;
        for (int n = LIVE.size() - 1; n >= 0; n--) {
            Instance i = LIVE.get(n);
            i.age++;
            if (i.dead()) {
                LIVE.remove(n);
                unindex(i);
            }
        }
        if (DynamicLights.enabled()) {
            for (Instance i : LIVE) offerLight(mc.level, i);
        }
        DynamicLights.apply(mc.level);
    }

    /** Fire and lightning meshes light their surroundings (see {@link DynamicLights}). */
    private static void offerLight(ClientLevel level, Instance i) {
        VfxSpec.Mesh m = i.mesh;
        if (m.ramp() != VfxRamp.FIRE && m.ramp() != VfxRamp.BLUE_FIRE && m.ramp() != VfxRamp.BLUE_GLOW && m.ramp() != VfxRamp.FIRE_GLOW && m.ramp() != VfxRamp.LIGHTNING
                && m.ramp() != VfxRamp.LAVA) return;
        int lvl = com.avatarbending.primitive.vfx.LightPicker.levelFor(m.kind(), m.radius(), m.intensity());
        if (lvl <= 0 || i.fade(0f) < 0.3f) return;
        double x = m.origin().x, y = m.origin().y, z = m.origin().z;
        if (i.anchorId != SustainedEffects.NO_ANCHOR) {
            Entity e = level.getEntity(i.anchorId);
            if (e == null) return;
            x += e.getX();
            y += e.getY();
            z += e.getZ();
        }
        if (m.kind() == MeshKind.CONE && m.axis().lengthSqr() > 1e-9) {
            Vec3 mid = m.axis().normalize().scale(m.length() * 0.5);
            x += mid.x;
            y += mid.y;
            z += mid.z;
        }
        DynamicLights.offer(x, y, z, lvl);
    }

    /** Smooth effect time in seconds. */
    static double time(float partialTick) {
        return (ticks + partialTick) / 20.0;
    }

    /** Whether anything is anchored to this entity (its renderer has something to draw). */
    public static boolean hasAnchored(int entityId) {
        return BY_ANCHOR.containsKey(entityId);
    }

    /** The largest extent of the meshes anchored to an entity (for its renderer's cull box). */
    public static double anchoredExtent(int entityId) {
        List<Instance> list = BY_ANCHOR.get(entityId);
        if (list == null) return 0;
        double max = 0;
        for (Instance i : list) {
            Vec3 o = i.mesh.origin();
            max = Math.max(max, MeshPainter.extent(i.mesh) + Math.abs(o.x) + Math.abs(o.y) + Math.abs(o.z));
        }
        return max;
    }

    /** Called by a construct's entity renderer with the entity's interpolated position. */
    public static void renderAnchored(int entityId, double x, double y, double z, float partialTick) {
        List<Instance> list = BY_ANCHOR.get(entityId);
        if (list == null) return;
        View view = VfxDrawQueue.view();
        VfxQuality q = VfxConfig.get();
        double time = time(partialTick);
        for (Instance i : list) paint(i, x, y, z, time, partialTick, view, q);
    }

    /** Draws one-shot meshes and meshes anchored to anything that is not a construct (a player). */
    static void renderFree(float partialTick) {
        if (LIVE.isEmpty()) return;
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        View view = VfxDrawQueue.view();
        VfxQuality q = VfxConfig.get();
        double time = time(partialTick);
        for (Instance i : LIVE) {
            if (i.anchorId == SustainedEffects.NO_ANCHOR) {
                paint(i, 0, 0, 0, time, partialTick, view, q);
                continue;
            }
            Entity e = level.getEntity(i.anchorId);
            if (e == null || e instanceof BendingConstruct) continue; // constructs draw their own
            Vec3 p = e.getPosition(partialTick);
            paint(i, p.x, p.y, p.z, time, partialTick, view, q);
        }
    }

    private static void paint(Instance i, double ax, double ay, double az, double time, float pt, View view,
                              VfxQuality q) {
        Vec3 o = i.mesh.origin();
        VfxSpec.Mesh mesh = i.mesh;
        if (mesh.kind() == MeshKind.BOLT && i.anchorId != SustainedEffects.NO_ANCHOR) {
            // An anchored bolt (a flying lightning strike) reaches from its tip back along the path
            // it has flown, at most its length: the channel from the hand to the tip.
            double x = ax + o.x, y = ay + o.y, z = az + o.z;
            if (i.boltStart == null) i.boltStart = new double[] {x, y, z};
            Vec3 back = new Vec3(i.boltStart[0] - x, i.boltStart[1] - y, i.boltStart[2] - z);
            double d = back.length();
            if (d < 0.05) return;
            mesh = new VfxSpec.Mesh(mesh.kind(), mesh.origin(), back, mesh.side(), mesh.radius(),
                    (float) Math.min(mesh.length(), d), mesh.arcDegrees(), mesh.spin(), mesh.lifetimeTicks(),
                    mesh.ramp(), mesh.intensity());
        }
        MeshPainter.paint(mesh, ax + o.x, ay + o.y, az + o.z, time, i.life(pt), i.fade(pt), i.seed, view, q,
                !i.sustained);
    }
}
