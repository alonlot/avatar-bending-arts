package com.avatarbending.showcase.client;

import com.avatarbending.AvatarBending;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Locale;

/**
 * The recorder's locked cinematic camera. The local player stays the camera entity in third
 * person (so its own input, physics and model render exactly as in play); this overrides the
 * camera's position, angles and field of view every frame from the caster's staged position:
 * a fixed 3/4 front view from the caster's right side, framing the caster and the dummies.
 *
 * <p>Mid-air and dashing abilities: once the caster has moved more than {@link #DEADZONE} blocks
 * from where it was staged, the camera and its aim follow the caster's displacement (smoothly
 * ramped, computed from the interpolated position at each frame's partial tick, so it is
 * deterministic and never jitters). Below that it does not move at all.
 *
 * <p>Geometry is in the caster's frame: right (the caster's right hand), up, forward. Defaults may
 * be overridden with {@code -Davatarbending.showcase.camera=rx,uy,fz,lookRx,lookUy,lookFz,fov}.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class ShowcaseCamera {
    private static final double DEADZONE = 1.5;
    private static final double FULL_FOLLOW = 4.0;

    /** Camera offset and aim point from the caster's feet, in (right, up, forward), and the vertical FOV. */
    private static double[] eye = {6.5, 2.5, 1.5};
    private static double[] look = {-0.7, 1.1, 4.0};
    private static double fov = 56.0;

    /** Whether the follow also tracks the caster's height (off for a tall rise that must be seen from the ground). */
    private static boolean followVertical = true;
    /** Set by {@link #frameFixed}: the camera keeps its place and the caster moves through the frame. */
    private static boolean fixedFrame;
    private static boolean active;
    private static Vec3 anchor = Vec3.ZERO;
    private static float anchorYaw;
    private static Method setPosition;
    private static Method setRotation;
    /** The camera of the last rendered frame (render thread), for projecting the caster's box. */
    private static Vec3 lastEye = Vec3.ZERO;
    private static float lastYaw, lastPitch;

    static {
        String spec = System.getProperty("avatarbending.showcase.camera", "").trim();
        if (!spec.isEmpty()) {
            String[] p = spec.split(",");
            if (p.length == 7) {
                double[] v = new double[7];
                for (int i = 0; i < 7; i++) v[i] = Double.parseDouble(p[i].trim());
                eye = new double[]{v[0], v[1], v[2]};
                look = new double[]{v[3], v[4], v[5]};
                fov = v[6];
            } else {
                AvatarBending.LOGGER.warn("Ignoring avatarbending.showcase.camera={} (want 7 numbers)", spec);
            }
        }
    }

    private ShowcaseCamera() {}

    /** Lock the camera on a caster staged at {@code feet}, facing {@code yaw}. */
    public static void lock(Vec3 feet, float yaw) {
        duelTrack = false;
        anchor = feet;
        anchorYaw = yaw;
        active = true;
    }

    public static void unlock() { active = false; }

    // ---- duel tracking (NPC duels where the fighters are thrown apart) -----------------------
    private static boolean duelTrack;
    private static double trackStamp = Double.NaN, trackShift, trackDist;

    /**
     * The ordinary framing, but the camera slides along the fighters' line to their midpoint and
     * dollies back when they are far apart ({@link DuelFraming}), smoothed to 0.25 blocks a tick.
     */
    public static void trackFighters() {
        duelTrack = true;
        trackStamp = Double.NaN;
    }

    /** Shifts the base eye and aim to keep both NPC fighters in frame. */
    private static Vec3[] duelAdjust(Vec3 baseEye, Vec3 baseLook, float partial) {
        Minecraft mc = Minecraft.getInstance();
        double hx = baseLook.x - baseEye.x, hz = baseLook.z - baseEye.z;
        double base = Math.sqrt(hx * hx + hz * hz);
        if (mc.level == null || base < 1.0E-3) return new Vec3[]{baseEye, baseLook};
        double fx = hx / base, fz = hz / base;
        double px = -fz, pz = fx; // along the fighters' line
        double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE;
        int n = 0;
        net.minecraft.world.phys.AABB box = new net.minecraft.world.phys.AABB(baseLook, baseLook).inflate(30, 10, 30);
        for (com.avatarbending.npc.NpcBenderEntity npc : mc.level.getEntitiesOfClass(com.avatarbending.npc.NpcBenderEntity.class, box)) {
            Vec3 p = npc.getPosition(partial);
            double l = (p.x - baseLook.x) * px + (p.z - baseLook.z) * pz;
            lo = Math.min(lo, l);
            hi = Math.max(hi, l);
            n++;
        }
        double wantShift = n >= 2 ? (lo + hi) / 2 : 0.0;
        double wantDist = n >= 2 ? DuelFraming.distance(base, hi - lo) : base;
        double now = mc.level.getGameTime() + partial;
        if (Double.isNaN(trackStamp) || now < trackStamp) {
            trackShift = wantShift;
            trackDist = wantDist;
        } else {
            double dt = now - trackStamp;
            trackShift = DuelFraming.approach(trackShift, wantShift, dt);
            trackDist = DuelFraming.approach(trackDist, wantDist, dt);
        }
        trackStamp = now;
        Vec3 aim = new Vec3(baseLook.x + px * trackShift, baseLook.y, baseLook.z + pz * trackShift);
        Vec3 eyeNow = new Vec3(aim.x - fx * trackDist, baseEye.y, aim.z - fz * trackDist);
        return new Vec3[]{eyeNow, aim};
    }

    public static boolean isActive() { return active; }

    public static String describe() {
        return String.format(Locale.ROOT, "eye(r,u,f)=%.2f,%.2f,%.2f look=%.2f,%.2f,%.2f vfov=%.1f",
                eye[0], eye[1], eye[2], look[0], look[1], look[2], fov);
    }

    /** Caster-frame (right, up, forward) to a world offset, for a caster facing {@code yaw}. */
    private static Vec3 toWorld(double[] ruf, float yaw) {
        double rad = Math.toRadians(yaw);
        // Minecraft: yaw 0 faces +Z; forward = (-sin, 0, cos); the right hand is forward x up = (-cos, 0, -sin).
        double fx = -Math.sin(rad), fz = Math.cos(rad);
        double rx = -fz, rz = fx;
        return new Vec3(rx * ruf[0] + fx * ruf[2], ruf[1], rz * ruf[0] + fz * ruf[2]);
    }

    // ---- creature takes (creatures lane, append-only) ------------------------------------
    private static final double[] DEFAULT_EYE = eye.clone(), DEFAULT_LOOK = look.clone();
    private static final double DEFAULT_FOV = fov;
    /** When set, the camera follows and frames this entity instead of the local player. */
    private static net.minecraft.world.entity.Entity subject;

    /** Frames a creature take: camera offset, aim and FOV in the subject's staged frame. */
    public static void frame(double[] spec) {
        eye = new double[]{spec[0], spec[1], spec[2]};
        look = new double[]{spec[3], spec[4], spec[5]};
        fov = spec[6];
    }

    /** A framing that stays where it is: the camera does not follow the caster (a run that must be seen crossing the stage). */
    /** A chase framing: the offsets turn with the subject's body yaw and move with it (a mount or flier that travels far). */
    public static void frameChase(double[] spec) {
        frame(spec);
        chase = true;
    }

    /** A rigid framing: the camera is attached to the subject (offset in its body frame, no floor clamp) and looks at it. */
    public static void frameRigid(double[] spec, double orbitDeg, int orbitTicks) {
        frame(spec);
        rigidOrbit = orbitDeg;
        rigidTicks = Math.max(1, orbitTicks);
        rigidStart = Double.NaN;
        chase = true;
        rigid = true;
    }

    /** Set by {@link #frameChase}. */
    private static boolean chase;
    private static double rigidOrbit, rigidStart;
    private static int rigidTicks = 1;
    /** Set by {@link #frameRigid}: no floor clamp. */
    private static boolean rigid;
    /** A chase camera never goes lower than this above the staged floor (keeps it above a pool's surface). */
    private static final double CHASE_MIN_UP = 1.3;

    private static Vec3[] chaseView(float partial) {
        net.minecraft.world.entity.Entity s = followed();
        Vec3 pos = s.getPosition(partial);
        float yaw = s instanceof net.minecraft.world.entity.LivingEntity le ? Mth.rotLerp(partial, le.yBodyRotO, le.yBodyRot) : s.getYRot();
        double[] off = eye;
        if (rigid && rigidOrbit != 0.0) {
            double now = s.tickCount + partial;
            if (Double.isNaN(rigidStart)) rigidStart = now;
            double a = Math.toRadians(rigidOrbit * Math.max(0.0, Math.min(1.0, (now - rigidStart) / rigidTicks)));
            off = new double[]{eye[0] * Math.cos(a) + eye[2] * Math.sin(a), eye[1], -eye[0] * Math.sin(a) + eye[2] * Math.cos(a)};
        }
        Vec3 e = pos.add(toWorld(off, yaw));
        if (!rigid && e.y < anchor.y + CHASE_MIN_UP) e = new Vec3(e.x, anchor.y + CHASE_MIN_UP, e.z);
        return new Vec3[]{e, pos.add(toWorld(look, yaw))};
    }

    public static void frameFixed(double[] spec) {
        frame(spec);
        fixedFrame = true;
    }

    /** Back to the ability framing (defaults or the -D override). */
    public static void defaultFraming() {
        fixedFrame = false;
        chase = false;
        rigid = false;
        fighters = false;
        fightTarget = null;
        followVertical = true;
        eye = DEFAULT_EYE.clone();
        look = DEFAULT_LOOK.clone();
        fov = DEFAULT_FOV;
        subject = null;
    }

    /** Frames a caster who rises high above the staged spot: the follow keeps to the ground plane. */
    public static void frameTallRise(double[] spec) {
        frame(spec);
        followVertical = false;
    }

    // ---- fighter framing (NPC fight scenes) -------------------------------------------------
    /** The pinned opponent the orbit camera keeps in frame with the subject; null = ordinary framing. */
    private static net.minecraft.world.entity.Entity fightTarget;
    private static boolean fighters;
    /** Profile mode: the camera stands at 90 degrees to the subject-opponent line, on the subject's right. */
    private static boolean profile;
    /** Side-of-line mode: the camera stands {@code gap} blocks out from the midpoint of the subject-opponent line, perpendicular to it. */
    private static boolean sideOfLine;
    /** Where the camera aims, as a fraction of the way from the subject to the opponent (0.5 = the midpoint). */
    private static double aimFraction = 0.5;
    private static Vec3 orbitEye = Vec3.ZERO;
    private static double fightDist = 4.8, fightEye = 2.4, fightLook = 1.1;
    private static double orbitAngle;      // radians, 0 = the target's back (stage -forward) side
    private static Vec3 orbitAim = Vec3.ZERO;
    private static double orbitStamp = Double.NaN;
    private static final double MAX_ORBIT = Math.PI;
    private static final double ORBIT_TAU_TICKS = 7.0;

    /**
     * Frames a fight: the camera stands {@code distFromTarget} blocks behind the subject (as seen from the opponent), on the side the subject
     * is on (so it orbits with the subject, outside its ring, subject large and opponent behind it), at
     * {@code eyeHeight} above the feet, aimed at the point between the two. The angle is limited to
     * +-105 degrees round the stage's -forward axis (the arena wall is behind the opponent) and low-pass
     * filtered in game time, so it does not jitter.
     */
    public static void frameFighters(double distFromTarget, double eyeHeight, double lookHeight, double vfov) {
        frameFighters(distFromTarget, eyeHeight, lookHeight, vfov, false);
    }

    /**
     * {@code gap} is how far behind the subject (seen from the opponent) the camera stands; with {@code profileView}
     * the camera instead stands {@code gap} blocks to the subject's right of the line through the two fighters,
     * at its midpoint, so the subject is seen exactly in profile (limbs sweeping across the frame).
     */
    public static void frameFighters(double gap, double eyeHeight, double lookHeight, double vfov, boolean profileView) {
        frameFighters(gap, eyeHeight, lookHeight, vfov, profileView, 0.5);
    }

    /** As above, aiming {@code aimAt} (0..1) of the way from the subject to the opponent. In profile the line is the subject's facing. */
    public static void frameFighters(double gap, double eyeHeight, double lookHeight, double vfov, boolean profileView, double aimAt) {
        aimFraction = aimAt;
        fightDist = gap; fightEye = eyeHeight; fightLook = lookHeight; fov = vfov;
        profile = profileView;
        sideOfLine = false;
        fighters = true;
        orbitStamp = Double.NaN;
    }

    /** Framing modes of {@link #frameFighters(double, double, double, double, int, double)}. */
    public static final int MODE_ORBIT = 0, MODE_PROFILE = 1, MODE_SIDE_OF_LINE = 2;

    /** As above with a mode: 0 orbit, 1 profile, 2 side of the subject-opponent line (the camera at the midpoint, {@code gap} out, square to the line). */
    public static void frameFighters(double gap, double eyeHeight, double lookHeight, double vfov, int mode, double aimAt) {
        frameFighters(gap, eyeHeight, lookHeight, vfov, mode == MODE_PROFILE, aimAt);
        sideOfLine = mode == MODE_SIDE_OF_LINE;
    }

    private static float headYaw(net.minecraft.world.entity.Entity e, float partial) {
        return e instanceof net.minecraft.world.entity.LivingEntity le ? Mth.rotLerp(partial, le.yHeadRotO, le.yHeadRot) : e.getViewYRot(partial);
    }

    public static void setFightTarget(net.minecraft.world.entity.Entity e) { fightTarget = e; orbitStamp = Double.NaN; }

    private static boolean fightersReady() {
        return fighters && fightTarget != null && fightTarget.isAlive() && subject != null && subject.isAlive();
    }

    /** Eye and aim for the fighter framing at this frame, advancing the filter by the game time since the last frame. */
    private static Vec3[] fightersView(float partial) {
        Vec3 m = subject.getPosition(partial), t = fightTarget.getPosition(partial);
        double now = subject.tickCount + partial;
        double dx = m.x - t.x, dz = m.z - t.z;
        double rad = Math.toRadians(anchorYaw);
        double bx = Math.sin(rad), bz = -Math.cos(rad); // stage -forward, the target's back
        double raw = Math.atan2(bx * dz - bz * dx, bx * dx + bz * dz); // signed angle from -forward to the subject
        raw = Mth.clamp(raw, -MAX_ORBIT, MAX_ORBIT);
        double fwdX = -Math.sin(Math.toRadians(headYaw(subject, partial))), fwdZ = Math.cos(Math.toRadians(headYaw(subject, partial)));
        double reachLine = Math.max(Math.sqrt(dx * dx + dz * dz), 3.0);
        Vec3 aim = profile
                ? new Vec3(m.x + fwdX * reachLine * aimFraction, m.y + fightLook, m.z + fwdZ * reachLine * aimFraction)
                : new Vec3(m.x + (t.x - m.x) * aimFraction, Math.min(m.y, t.y) + fightLook, m.z + (t.z - m.z) * aimFraction);
        boolean fresh = Double.isNaN(orbitStamp) || now < orbitStamp;
        double a = fresh ? 1.0 : 1 - Math.exp(-(now - orbitStamp) / ORBIT_TAU_TICKS);
        orbitStamp = now;
        orbitAngle += Mth.wrapDegrees((float) Math.toDegrees(raw - orbitAngle)) * Math.PI / 180.0 * a;
        orbitAim = fresh ? aim : orbitAim.add(aim.subtract(orbitAim).scale(a));
        double horiz = Math.max(Math.sqrt(dx * dx + dz * dz), 1.0E-3);
        double y = Math.min(m.y, t.y) + fightEye;
        Vec3 eyeNow;
        if (sideOfLine) {
            double c = Math.cos(orbitAngle), sn = Math.sin(orbitAngle);
            double ux = bx * c - bz * sn, uz = bx * sn + bz * c; // from the target toward the subject
            eyeNow = new Vec3((m.x + t.x) / 2 - uz * fightDist, y, (m.z + t.z) / 2 + ux * fightDist);
        } else if (profile) {
            double fx = fwdX, fz = fwdZ; // the subject's facing: it always squares up to its opponent
            eyeNow = new Vec3(orbitAim.x - fz * fightDist, y, orbitAim.z + fx * fightDist);
        } else {
            double c = Math.cos(orbitAngle), sn = Math.sin(orbitAngle), reach = horiz + fightDist;
            eyeNow = new Vec3(t.x + (bx * c - bz * sn) * reach, y, t.z + (bx * sn + bz * c) * reach);
        }
        orbitEye = fresh ? eyeNow : orbitEye.add(eyeNow.subtract(orbitEye).scale(a));
        return new Vec3[]{orbitEye, orbitAim};
    }

    public static void setSubject(net.minecraft.world.entity.Entity e) { subject = e; }

    private static net.minecraft.world.entity.Entity followed() {
        if (subject != null && subject.isAlive()) return subject;
        return Minecraft.getInstance().player;
    }

    /** How far the camera has followed the caster this frame. */
    private static Vec3 follow(float partial) {
        net.minecraft.world.entity.Entity p = followed();
        if (p == null || fixedFrame) return Vec3.ZERO;
        Vec3 pos = p.getPosition(partial);
        Vec3 d = pos.subtract(anchor);
        if (!followVertical) d = new Vec3(d.x, 0, d.z);
        double len = d.length();
        if (len <= DEADZONE) return Vec3.ZERO;
        double t = Mth.clamp((len - DEADZONE) / (FULL_FOLLOW - DEADZONE), 0.0, 1.0);
        double s = t * t * (3 - 2 * t);
        // Ramp in the follow so a dash starts it gently, then track the full displacement.
        return d.scale(s);
    }

    /**
     * The keyframed path for the current take (env AVATARBENDING_SHOWCASE_CAMPATH), or null. It replaces the static
     * eye/look/fov and every special framing (fighters, chase); the displacement follow still applies on top (a
     * dash or flight moves the whole path with the caster, in the ground plane unless the take follows vertically).
     */
    private static CameraPaths.View pathView(float partial) {
        var take = com.avatarbending.showcase.client.ShowcaseDirector.currentTake();
        if (take == null) return null;
        String key = take.familyDir() + "/" + take.variantDir();
        if (!CameraPaths.has(key)) return null;
        double s = ShowcaseDirector.cameraSeconds(partial);
        return Double.isNaN(s) ? null : CameraPaths.at(key, s);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (!active) return;
        float partial = (float) event.getPartialTick();
        Vec3 eyePos, target;
        if (pathView(partial) == null && fightersReady()) {
            Vec3[] v = fightersView(partial);
            eyePos = v[0];
            target = v[1];
        } else if (pathView(partial) != null) {
            CameraPaths.View pv = pathView(partial);
            Vec3 shift = follow(partial);
            eyePos = anchor.add(toWorld(pv.eye(), anchorYaw)).add(shift);
            target = anchor.add(toWorld(pv.look(), anchorYaw)).add(shift);
        } else if (chase && followed() != Minecraft.getInstance().player) {
            Vec3[] v = chaseView(partial);
            eyePos = v[0];
            target = v[1];
        } else {
            Vec3 shift = follow(partial);
            eyePos = anchor.add(toWorld(eye, anchorYaw)).add(shift);
            target = anchor.add(toWorld(look, anchorYaw)).add(shift);
            if (duelTrack) {
                Vec3[] v = duelAdjust(eyePos, target, partial);
                eyePos = v[0];
                target = v[1];
            }
        }
        Vec3 d = target.subtract(eyePos);
        double horiz = Math.sqrt(d.x * d.x + d.z * d.z);
        float yaw = (float) (Math.toDegrees(Math.atan2(d.z, d.x)) - 90.0);
        float pitch = (float) (-Math.toDegrees(Math.atan2(d.y, horiz)));
        setCameraPosition(event.getCamera(), eyePos);
        setCameraRotation(event.getCamera(), yaw, pitch);
        lastEye = eyePos;
        lastYaw = yaw;
        lastPitch = pitch;
        event.setYaw(yaw);
        event.setPitch(pitch);
        event.setRoll(0f);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onFov(ViewportEvent.ComputeFov event) {
        if (!active) return;
        CameraPaths.View pv = pathView((float) event.getPartialTick());
        event.setFOV(pv != null ? pv.fov() : fov);
    }

    /**
     * The caster's box (hitbox at this partial tick, widened for arms) projected with the last
     * frame's camera: {x0, y0, x1, y1} in pixels, y down; null if any corner is behind the camera.
     * make_media.py uses it to cut a steady close-up of the caster from every frame.
     */
    public static int[] casterBox(float partial, int width, int height) {
        net.minecraft.world.entity.Entity p = followed();
        if (!active || p == null) return null;
        Vec3 pos = p.getPosition(partial);
        double hw = p.getBbWidth() / 2 + 0.35;
        double top = p.getBbHeight() + 0.25;
        double yr = Math.toRadians(lastYaw), xr = Math.toRadians(lastPitch);
        Vec3 f = new Vec3(-Math.sin(yr) * Math.cos(xr), -Math.sin(xr), Math.cos(yr) * Math.cos(xr));
        Vec3 right = new Vec3(-f.z, 0, f.x).normalize();
        Vec3 up = right.cross(f);
        double t = Math.tan(Math.toRadians(fov) / 2);
        double x0 = Double.MAX_VALUE, y0 = Double.MAX_VALUE, x1 = -Double.MAX_VALUE, y1 = -Double.MAX_VALUE;
        for (int i = 0; i < 8; i++) {
            Vec3 c = pos.add((i & 1) == 0 ? -hw : hw, (i & 2) == 0 ? 0 : top, (i & 4) == 0 ? -hw : hw);
            Vec3 d = c.subtract(lastEye);
            double z = d.dot(f);
            if (z <= 0.05) return null;
            double sx = width / 2.0 + d.dot(right) / z / t * height / 2.0;
            double sy = height / 2.0 - d.dot(up) / z / t * height / 2.0;
            x0 = Math.min(x0, sx); x1 = Math.max(x1, sx);
            y0 = Math.min(y0, sy); y1 = Math.max(y1, sy);
        }
        return new int[]{(int) Math.round(x0), (int) Math.round(y0), (int) Math.round(x1), (int) Math.round(y1)};
    }

    /** {@code Camera.setPosition(Vec3)} is protected: found once by signature (mapping-independent). */
    private static void setCameraPosition(Camera camera, Vec3 pos) {
        try {
            if (setPosition == null) {
                for (Method m : Camera.class.getDeclaredMethods()) {
                    Class<?>[] params = m.getParameterTypes();
                    if (m.getReturnType() == void.class && params.length == 1 && params[0] == Vec3.class) {
                        m.setAccessible(true);
                        setPosition = m;
                        break;
                    }
                }
                if (setPosition == null) throw new IllegalStateException("Camera has no setPosition(Vec3)");
            }
            setPosition.invoke(camera, pos);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not move the showcase camera", e);
        }
    }

    /**
     * {@code Camera.setRotation(float, float)} is protected: found once by signature (the only
     * protected void (float, float) method). Forge applies the event's yaw/pitch with
     * {@code setAnglesInternal}, which sets only the angle fields, not the rotation quaternion nor
     * the left/up/forward vectors - so without this every particle billboard (and anything else
     * reading {@code camera.rotation()}) faces the PLAYER's view, not the recording camera's, and
     * is seen edge-on or skewed in the recording.
     */
    private static void setCameraRotation(Camera camera, float yaw, float pitch) {
        try {
            if (setRotation == null) {
                for (Method m : Camera.class.getDeclaredMethods()) {
                    Class<?>[] params = m.getParameterTypes();
                    if (m.getReturnType() == void.class && params.length == 2 && params[0] == float.class
                            && params[1] == float.class && Modifier.isProtected(m.getModifiers())) {
                        m.setAccessible(true);
                        setRotation = m;
                        break;
                    }
                }
                if (setRotation == null) throw new IllegalStateException("Camera has no setRotation(float, float)");
            }
            setRotation.invoke(camera, yaw, pitch);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not turn the showcase camera", e);
        }
    }
}
