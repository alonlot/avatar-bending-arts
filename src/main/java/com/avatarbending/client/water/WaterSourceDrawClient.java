package com.avatarbending.client.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.water.WaterLook;
import com.avatarbending.client.vfx.ClientVfxHandler;
import com.avatarbending.client.vfx.VfxDrawQueue;
import com.avatarbending.client.vfx.VfxDrawQueue.Style;
import com.avatarbending.client.vfx.VfxTextures;
import com.avatarbending.core.water.SourceDrawRules;
import com.avatarbending.core.water.WaterSourceRules.SourceKind;
import com.avatarbending.network.water.SWaterSourceDrawPacket;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.primitive.vfx.MeshSink;
import com.avatarbending.primitive.vfx.StripMesh;
import com.avatarbending.primitive.vfx.View;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The source draw (see {@code WaterSourceDraw}): where a waterbender took their water from, drawn as
 * water travelling to the hands. One look per {@link SourceKind}:
 * <ul>
 *   <li>water, flowing water, cauldron: the surface swells, then a thick translucent ribbon
 *       (0.3-0.5 block) lifts off and snakes to the hands;</li>
 *   <li>ice, snow: the surface melts (chips and cold mist, the ribbon white at the source and blue
 *       from there), then the same ribbon;</li>
 *   <li>water skin: the pouch at the hip opens and the ribbon pours out of it up to the hands (in
 *       first person a pouch is shown low at the right edge of the view);</li>
 *   <li>plant: leaves crumble, many thin droplet streaks are pulled out of the plants and merge into
 *       the ribbon;</li>
 *   <li>rain: drops falling round the bender bend toward the hands and merge;</li>
 *   <li>condensation: a faint mist gathers from the air into a small ball at the hands.</li>
 * </ul>
 * The ribbon's far end is re-read from the caster every frame, so it stays joined to the hands while
 * the caster moves. Client thread only.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class WaterSourceDrawClient {
    private static final ResourceLocation ABILITY = new ResourceLocation(AvatarBending.MODID, "water_source_draw");
    private static final int POINTS = 16;
    private static final int RAIN_STREAKS = 7;
    private static final float[] BODY = {0.34f, 0.60f, 0.98f};
    private static final float[] CORE = {0.80f, 0.92f, 1.0f};
    private static final float[] FOAM = {0.95f, 0.98f, 1.0f};
    private static final float[] FROST = {0.93f, 0.98f, 1.0f};
    private static final float[] LEAF = {0.52f, 0.84f, 0.38f};

    private static final class Draw {
        final int entityId;
        final SourceKind kind;
        final Vec3 pos;
        final List<Vec3> extra;
        final int travel;
        int age;
        final long seed;

        Draw(SWaterSourceDrawPacket m) {
            entityId = m.entityId();
            kind = m.kind();
            pos = m.pos();
            extra = m.extra();
            travel = m.travelTicks();
            age = -m.delayTicks();
            seed = (long) (m.pos().x * 31 + m.pos().z * 17 + m.entityId() * 131) ^ System.nanoTime();
        }
    }

    private static final List<Draw> DRAWS = new CopyOnWriteArrayList<>();

    private WaterSourceDrawClient() {}

    public static void accept(SWaterSourceDrawPacket msg) {
        if (DRAWS.size() >= 32) DRAWS.remove(0);
        DRAWS.add(new Draw(msg));
    }

    /** Test seam: how many draws are alive. */
    public static int active() { return DRAWS.size(); }

    // ------------------------------------------------------------------ tick: particles

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || DRAWS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            DRAWS.clear();
            return;
        }
        for (Iterator<Draw> it = DRAWS.iterator(); it.hasNext(); ) {
            Draw d = it.next();
            Entity who = level.getEntity(d.entityId);
            if (who == null || who.isRemoved() || SourceDrawRules.finished(d.age, d.travel)) {
                DRAWS.remove(d);
                continue;
            }
            d.age++;
            if (d.age >= 0) particles(level, who, d);
        }
    }

    private static void particles(ClientLevel level, Entity who, Draw d) {
        Vec3 hand = hands(who, 1f);
        if (d.kind == SourceKind.PLANT && d.age < d.travel) {
            for (int i = 0; i < d.extra.size(); i++) {
                if ((d.age + i) % 3 != 0) continue;
                Vec3 p = d.extra.get(i);
                BlockState st = level.getBlockState(BlockPos.containing(p));
                if (!st.isAir()) {
                    level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, st), p.x, p.y, p.z, 0, 0.02, 0);
                }
            }
        }
        VfxSpec spec = drawSpec(d.kind, d.age, d.travel, surface(d), pouch(who, 1f), hand, who.position(), d.extra, d.seed);
        if (!spec.emitters().isEmpty() || !spec.meshes().isEmpty()) ClientVfxHandler.play(d.entityId, ABILITY, spec, false);
    }

    /** Most blobs one tick of a draw may emit: a few bold ones, never a cloud. */
    public static final int MAX_BLOBS_PER_TICK = 6;

    /**
     * What a draw throws at tick {@code a} (clean rule, fight-feel spec 1.7): a few big short-lived blobs
     * ({@link WaterLook#blob}) every second or third tick, no spray, no mist, nothing on the floor. The ribbons that
     * carry the draw to the hands are drawn per frame and are not part of this. Pure: no level access.
     */
    public static VfxSpec drawSpec(SourceKind kind, int a, int travel, Vec3 surface, Vec3 mouth, Vec3 hand, Vec3 body,
                                   List<Vec3> extra, long seed) {
        VfxSpec.Builder b = VfxSpec.builder();
        Vec3 up = new Vec3(0, 1, 0);
        switch (kind) {
            case WATER_SOURCE, FLOWING_WATER, CAULDRON -> {
                if (a < SourceDrawRules.PRELUDE_TICKS + 2 && (a & 1) == 0) {
                    b.emitter(WaterLook.blob(VfxSpec.Emitter.cone(surface, up, 30f), 3.2f).count(2).speed(0.2f));
                }
                if (a == 0) {
                    b.mesh(VfxSpec.Mesh.of(MeshKind.ORB, surface.add(0, 0.08, 0)).radius(0.42f).lifetime(SourceDrawRules.PRELUDE_TICKS + 3).ramp(VfxRamp.WATER))
                            .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, surface.add(0, 0.04, 0)).axis(up)
                                    .radius(0.9f).length(0.4f).lifetime(9).ramp(VfxRamp.WATER));
                }
            }
            case ICE, SNOW -> {
                if (a < SourceDrawRules.PRELUDE_TICKS + 3 && (a & 1) == 0) {
                    b.emitter(WaterLook.chips(VfxSpec.Emitter.sphere(surface, 0.45f), WaterLook.CHIP_SCALE * 0.9f).count(2).speed(0.08f).lifetime(10))
                            .emitter(WaterLook.blob(VfxSpec.Emitter.cone(surface, up, 35f), 3.0f).count(2).speed(0.18f));
                }
                if (a == 0) {
                    b.mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, surface.add(0, 0.04, 0)).axis(up)
                            .radius(0.8f).length(0.35f).lifetime(10).ramp(VfxRamp.ICE));
                }
            }
            case WATER_SKIN -> {
                if (a < travel && a % 3 == 0) {
                    b.emitter(WaterLook.blob(VfxSpec.Emitter.cone(mouth, up, 25f), 2.8f).count(2).speed(0.12f));
                }
                if (a == 0) {
                    b.mesh(VfxSpec.Mesh.of(MeshKind.ORB, mouth).radius(0.14f).lifetime(SourceDrawRules.PRELUDE_TICKS + 4).ramp(VfxRamp.WATER));
                }
            }
            case PLANT -> {
                if (a < travel / 2) { // the blobs at the plants stop halfway, so none linger after the stream has left
                    for (int i = 0; i < extra.size(); i++) {
                        if ((a + i) % 4 != 0) continue;
                        b.emitter(WaterLook.blob(VfxSpec.Emitter.sphere(extra.get(i), 0.3f), 2.6f).count(1).speed(0.06f));
                    }
                }
            }
            case RAIN -> {
                if (a < travel && (a & 1) == 0) {
                    Random r = new Random(seed + a);
                    for (int j = 0; j < 2; j++) {
                        double ang = r.nextDouble() * Math.PI * 2, rad = 0.6 + r.nextDouble() * 1.4;
                        Vec3 p = body.add(Math.cos(ang) * rad, 1.2 + r.nextDouble() * 1.8, Math.sin(ang) * rad);
                        b.emitter(WaterLook.blob(VfxSpec.Emitter.point(p), 2.8f).count(1).speed(0.28f)
                                .axis(hand.subtract(p).normalize()).lifetime(7));
                    }
                }
            }
            case CONDENSATION -> {
                float grow = Math.min(1f, (a + 1f) / travel);
                if (a < travel && (a & 1) == 0) {
                    b.emitter(WaterLook.blob(VfxSpec.Emitter.sphere(hand, 1.3f - 0.8f * grow), 2.6f).count(2).speed(-0.06f));
                }
                if (a == 0) {
                    b.mesh(VfxSpec.Mesh.of(MeshKind.ORB, hand).radius(0.2f).lifetime(travel + 2).ramp(VfxRamp.VAPOR));
                }
            }
        }
        if (kind != SourceKind.CONDENSATION && a == travel) {
            // The water reaches the hands: it gathers into the palms.
            b.emitter(WaterLook.blob(VfxSpec.Emitter.sphere(hand, 0.45f), 3.0f).count(4).speed(-0.05f).lifetime(8));
        }
        return b.build();
    }

    // ------------------------------------------------------------------ frame: ribbons

    /** Queues every live draw for this frame (called by {@code VfxFrame}). */
    public static void render(float partialTick) {
        if (DRAWS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        View view = VfxDrawQueue.view();
        for (Draw d : DRAWS) {
            if (d.age < 0) continue;
            Entity who = mc.level.getEntity(d.entityId);
            if (who == null) continue;
            double age = d.age + partialTick;
            double fade = SourceDrawRules.fade(age, d.travel);
            if (fade <= 0) continue;
            Vec3 hand = hands(who, partialTick);
            double head = SourceDrawRules.headFraction(age, d.travel);
            double tail = SourceDrawRules.tailFraction(age, d.travel);
            double time = (mc.level.getGameTime() + partialTick) * 0.05;
            switch (d.kind) {
                case WATER_SOURCE, FLOWING_WATER, CAULDRON -> main(view, surface(d), hand, tail, head, fade, time, d, null);
                case ICE, SNOW -> main(view, surface(d), hand, tail, head, fade, time, d, FROST);
                case WATER_SKIN -> pour(view, who, pouch(who, partialTick), hand, tail, head, fade, time, d, partialTick);
                case PLANT -> plants(view, d, hand, age, fade * (1 - tail), time);
                case RAIN -> rain(view, who, d, hand, age, fade * (1 - tail), time);
                case CONDENSATION -> ball(hand, age, d.travel, fade * (1 - tail));
            }
        }
    }

    private static void main(View view, Vec3 from, Vec3 hand, double tail, double head, double fade, double time, Draw d, float[] tint) {
        double dist = from.distanceTo(hand);
        double lo = Math.min(tail, head - 0.02);
        double[] pts = wobble(SourceDrawRules.path(arr(from), arr(hand), lo, Math.max(0.001, head), POINTS), POINTS, time, 0.07);
        double thick = SourceDrawRules.thickness(dist, d.travel);
        stream(view, pts, POINTS, thick, (float) fade, BODY, CORE, (float) (-time * 1.7 + (d.seed & 255) / 64.0), 1.0, tint);
    }

    /** The pour: out of the pouch mouth, swinging out to the side and up in a loop before it comes in to the hands. */
    private static void pour(View view, Entity who, Vec3 from, Vec3 hand, double tail, double head, double fade, double time, Draw d, float pt) {
        double lo = Math.min(tail, head - 0.02);
        double[] pts = SourceDrawRules.path(arr(from), arr(hand), lo, Math.max(0.001, head), POINTS);
        double yaw = Math.toRadians(bodyYaw(who, pt));
        Minecraft mc = Minecraft.getInstance();
        boolean first = who == mc.player && mc.options.getCameraType().isFirstPerson();
        double rx = first ? 0.0 : -Math.cos(yaw), rz = first ? 0.0 : -Math.sin(yaw); // the body's right
        for (int i = 0; i < POINTS; i++) {
            double t = lo + (Math.max(0.001, head) - lo) * i / (double) (POINTS - 1);
            double swing = Math.sin(Math.PI * Math.min(1.0, t));
            pts[i * 3] += rx * 0.6 * swing;
            pts[i * 3 + 1] += 0.35 * swing;
            pts[i * 3 + 2] += rz * 0.6 * swing;
        }
        wobble(pts, POINTS, time, 0.05);
        stream(view, pts, POINTS, 0.4, (float) fade, BODY, CORE, (float) (-time * 1.7 + (d.seed & 255) / 64.0), 1.0, null);
    }

    private static void plants(View view, Draw d, Vec3 hand, double age, double fade, double time) {
        if (d.extra.isEmpty()) return;
        boolean bold = SourceDrawRules.isHeldDraw(d.travel);
        Vec3 centroid = Vec3.ZERO;
        for (Vec3 p : d.extra) centroid = centroid.add(p);
        centroid = centroid.scale(1.0 / d.extra.size());
        Vec3 merge = hand.add(centroid.subtract(hand).scale(0.22)).add(0, 0.22, 0);
        for (int i = 0; i < d.extra.size(); i++) {
            double head = SourceDrawRules.headFraction(age - (i % 3) * 0.6, d.travel);
            if (head <= 0) continue;
            double[] pts = wobble(SourceDrawRules.path(arr(d.extra.get(i)), arr(merge), 0, head, 10), 10, time + i, 0.05);
            stream(view, pts, 10, bold ? 0.2 : 0.07, (float) fade, BODY, CORE, (float) (-time * 2.1 + i * 0.37), 0.75, LEAF, bold ? 0.85 : 0.5);
        }
        double head = SourceDrawRules.headFraction(age - 1.0, d.travel);
        if (head > 0) {
            double[] pts = wobble(SourceDrawRules.path(arr(merge), arr(hand), 0, head, 8), 8, time, 0.03);
            stream(view, pts, 8, bold ? 0.5 : 0.32, (float) fade, BODY, CORE, (float) (-time * 1.7), 1.0, bold ? LEAF : null, 0.35);
        }
    }

    private static void rain(View view, Entity who, Draw d, Vec3 hand, double age, double fade, double time) {
        Vec3 merge = hand.add(0, 0.28, 0);
        for (int j = 0; j < RAIN_STREAKS; j++) {
            Random r = new Random(d.seed * 31 + j);
            double ang = r.nextDouble() * Math.PI * 2, rad = 0.7 + r.nextDouble() * 1.3;
            Vec3 top = who.position().add(Math.cos(ang) * rad, 3.0 + r.nextDouble() * 0.8, Math.sin(ang) * rad);
            double head = SourceDrawRules.headFraction(age - (j % 4) * 0.5, d.travel);
            if (head <= 0) continue;
            double[] pts = wobble(SourceDrawRules.path(arr(top), arr(merge), 0, head, 10), 10, time + j, 0.04);
            stream(view, pts, 10, 0.05, (float) fade, BODY, CORE, (float) (-time * 3.0 + j), 0.7, null);
        }
        double head = SourceDrawRules.headFraction(age - 1.5, d.travel);
        if (head > 0) {
            double[] pts = SourceDrawRules.path(arr(merge), arr(hand), 0, head, 4);
            stream(view, pts, 4, 0.26, (float) fade, BODY, CORE, (float) (-time * 1.7), 1.0, null);
        }
    }

    /** The condensation ball: a faint mist sphere that grows in the hands. */
    private static void ball(Vec3 hand, double age, int travel, double fade) {
        double k = Math.min(1.0, age / Math.max(1, travel));
        float a = (float) (0.35 * fade * (0.4 + 0.6 * k));
        VfxDrawQueue.glowSprite(hand.x, hand.y, hand.z, 0.12 + 0.22 * k, 0.85f, 0.93f, 1f, a);
    }

    /**
     * One stream: a lacy foam edge, the body in blue and a bright core, scrolled along its length.
     * {@code tint} fades from the source end (ice white, leaf green) into the water blue.
     */
    private static void stream(View view, double[] pts, int n, double thickness, float alpha, float[] body, float[] core,
                               float scroll, double bright, float[] tint) {
        stream(view, pts, n, thickness, alpha, body, core, scroll, bright, tint, 0.5);
    }

    private static void stream(View view, double[] pts, int n, double thickness, float alpha, float[] body, float[] core,
                               float scroll, double bright, float[] tint, double tintSpan) {
        double[] hw = new double[n];
        float[] a = new float[n];
        for (int i = 0; i < n; i++) {
            double t = i / (double) (n - 1);
            double base = 0.5 + 0.5 * Math.min(1.0, Math.min(t, 1 - t) * 6.0 + 0.0);
            double swell = 1.0 + 0.8 * Math.max(0.0, 1.0 - t * 5.0);
            hw[i] = thickness * 0.5 * Math.max(0.35, base) * swell;
            a[i] = alpha;
        }
        float k = (float) Math.min(1.0, bright);
        float al = Math.min(1f, alpha * (0.78f + 0.2f * k));
        MeshSink foam = VfxDrawQueue.sink(VfxTextures.STRIP_FOAM, Style.LIQUID);
        MeshSink water = VfxDrawQueue.sink(VfxTextures.STRIP_WATER, Style.LIQUID);
        StripMesh.build(foam, view, pts, scaled(hw, 1.18), a, n, scroll * 1.5f + 0.2f, 0.7f, FOAM[0], FOAM[1], FOAM[2], 0.7f * al);
        StripMesh.build(water, view, pts, hw, a, n, scroll, 0.5f, body[0], body[1], body[2], al);
        if (tint != null) {
            float[] ta = new float[n];
            for (int i = 0; i < n; i++) ta[i] = alpha * (float) Math.max(0.0, 1.0 - (i / (double) (n - 1)) / tintSpan);
            StripMesh.build(water, view, pts, scaled(hw, 1.02), ta, n, scroll, 0.5f, tint[0], tint[1], tint[2], 0.95f);
        }
        StripMesh.build(water, view, pts, scaled(hw, 0.42), a, n, scroll * 1.7f + 0.37f, 0.8f, core[0], core[1], core[2], Math.min(1f, al * 0.95f));
    }

    private static double[] scaled(double[] hw, double k) {
        double[] out = new double[hw.length];
        for (int i = 0; i < hw.length; i++) out[i] = hw[i] * k;
        return out;
    }

    /** Snakes the points sideways and up and down (not at the two ends, which stay on the source and the hands). */
    private static double[] wobble(double[] p, int n, double time, double amp) {
        for (int i = 1; i < n - 1; i++) {
            double t = i / (double) (n - 1);
            double env = Math.sin(Math.PI * t) * amp;
            p[i * 3] += Math.sin(t * 9.0 - time * 14.0) * env;
            p[i * 3 + 1] += Math.cos(t * 7.0 - time * 12.0) * env;
            p[i * 3 + 2] += Math.sin(t * 8.0 + 1.3 - time * 13.0) * env;
        }
        return p;
    }

    private static double[] arr(Vec3 v) { return new double[] {v.x, v.y, v.z}; }

    // ------------------------------------------------------------------ where things are

    /** The top of the source block: the water surface, the ice or snow face. */
    private static Vec3 surface(Draw d) {
        double up = switch (d.kind) {
            case ICE, SNOW -> 0.5;
            case CAULDRON -> 0.1;
            default -> 0.4;
        };
        return d.pos.add(0, up, 0);
    }

    /** The bender's hands: both palms in front of the chest (first person: low in front of the camera). */
    private static Vec3 hands(Entity who, float pt) {
        Minecraft mc = Minecraft.getInstance();
        if (who == mc.player && mc.options.getCameraType().isFirstPerson()) {
            Vec3 look = who.getViewVector(pt).normalize();
            Vec3 right = look.cross(new Vec3(0, 1, 0));
            right = right.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : right.normalize();
            Vec3 down = right.cross(look).scale(-1);
            return who.getEyePosition(pt).add(look.scale(0.75)).add(down.scale(0.38));
        }
        Vec3 p = who.getPosition(pt);
        double yaw = Math.toRadians(bodyYaw(who, pt));
        double w = who.getBbWidth();
        return p.add(-Math.sin(yaw) * w * 0.45, who.getBbHeight() * 0.62, Math.cos(yaw) * w * 0.45);
    }

    /** The pouch mouth at the right hip (first person: low at the right of the view). */
    private static Vec3 pouch(Entity who, float pt) {
        Minecraft mc = Minecraft.getInstance();
        if (who == mc.player && mc.options.getCameraType().isFirstPerson()) {
            Vec3 look = who.getViewVector(pt).normalize();
            Vec3 right = look.cross(new Vec3(0, 1, 0));
            right = right.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : right.normalize();
            return who.getEyePosition(pt).add(look.scale(0.55)).add(right.scale(0.34)).add(0, -0.62, 0);
        }
        Vec3 p = who.getPosition(pt);
        double yaw = Math.toRadians(bodyYaw(who, pt));
        // The body's own right is -left; left = (cos, 0, sin).
        double lx = Math.cos(yaw), lz = Math.sin(yaw);
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        return p.add(-lx * 0.3 + fx * 0.05, who.getBbHeight() * 0.45, -lz * 0.3 + fz * 0.05);
    }

    private static double bodyYaw(Entity who, float pt) {
        if (who instanceof net.minecraft.world.entity.LivingEntity le) return Mth.rotLerp(pt, le.yBodyRotO, le.yBodyRot);
        return who.getViewYRot(pt);
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        DRAWS.clear();
    }
}
