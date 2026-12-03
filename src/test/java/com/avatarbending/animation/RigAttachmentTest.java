package com.avatarbending.animation;

import com.avatarbending.client.anim.RigAttachment;
import com.avatarbending.client.anim.RigAttachment.Part;
import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.data.gson.AnimationSerializing;
import dev.kosmx.playerAnim.core.util.Vec3f;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The rig post-pass ({@link RigAttachment}) on pure math, and on every shipped clip sampled with
 * playerAnimator's own KeyframeAnimationPlayer. Library conventions verified here: rotations come
 * back in RADIANS (JSON degrees), positions in PIXELS, non-body positions = (x, -y, z) + part default.
 */
class RigAttachmentTest {

    private static final Path CLIPS = Paths.get("src/main/resources/assets/avatarbending/player_animation");
    /** Looks (pitch, yaw) in degrees. */
    private static final double[][] LOOKS = {{0, 0}, {35, 0}, {-35, 0}, {0, 45}, {0, -45}};
    private static final double EPS_DEG = 0.01;

    private static Part rest(float x, float y, float z) {
        return new Part(x, y, z, 0, 0, 0);
    }

    private static Part[] restRig() {
        return new Part[] {rest(0, 0, 0), rest(0, 0, 0), rest(-5, 2, 0), rest(5, 2, 0), rest(-1.9f, 12, 0.1f), rest(1.9f, 12, 0.1f)};
    }

    private static void attach(Part[] p) {
        RigAttachment.attach(p[0], p[1], p[2], p[3], p[4], p[5]);
    }

    @Test
    void eulerRoundTrips() {
        double[][] angles = {{0.3, -0.7, 1.1}, {-1.2, 0.4, -0.5}, {2.5, 1.2, -2.9}, {0, 0, 0}, {0.1, 0, 0}, {0, 0, -0.9}};
        for (double[] a : angles) {
            double[] e = RigAttachment.eulerFromMatrix(RigAttachment.matrixFromEuler(a[0], a[1], a[2]));
            double[][] m1 = RigAttachment.matrixFromEuler(a[0], a[1], a[2]);
            double[][] m2 = RigAttachment.matrixFromEuler(e[0], e[1], e[2]);
            for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) assertEquals(m1[i][j], m2[i][j], 1e-9);
        }
        // gimbal (yaw = 90 deg): the matrix must still round trip
        double[][] g = RigAttachment.matrixFromEuler(0.4, Math.PI / 2, 0.3);
        double[] e = RigAttachment.eulerFromMatrix(g);
        double[][] g2 = RigAttachment.matrixFromEuler(e[0], e[1], e[2]);
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) assertEquals(g[i][j], g2[i][j], 1e-6);
    }

    @Test
    void restPoseIsUnchanged() {
        Part[] p = restRig();
        attach(p);
        Part[] r = restRig();
        for (int i = 0; i < 6; i++) {
            assertEquals(r[i].x, p[i].x, 1e-5); assertEquals(r[i].y, p[i].y, 1e-5); assertEquals(r[i].z, p[i].z, 1e-5);
            assertEquals(0, p[i].xRot, 1e-6); assertEquals(0, p[i].yRot, 1e-6); assertEquals(0, p[i].zRot, 1e-6);
        }
    }

    @Test
    void headWithinLimitsIsUnchanged() {
        Part[] p = restRig();
        p[1].yRot = (float) Math.toRadians(30);
        p[0].xRot = (float) Math.toRadians(20);
        p[0].yRot = (float) Math.toRadians(50);   // 20 deg of twist relative to the torso
        p[0].zRot = (float) Math.toRadians(5);
        float x = p[0].xRot, y = p[0].yRot, z = p[0].zRot;
        attach(p);
        assertEquals(x, p[0].xRot, 1e-5); assertEquals(y, p[0].yRot, 1e-5); assertEquals(z, p[0].zRot, 1e-5);
    }

    @Test
    void headBeyondLimitsIsClampedOntoTheLimits() {
        Part[] p = restRig();
        p[0].xRot = (float) Math.toRadians(-80);
        p[0].yRot = (float) Math.toRadians(100);
        attach(p);
        double[] a = RigAttachment.relativeAnglesDeg(p[1], p[0]);
        assertEquals(RigAttachment.NECK_TWIST_DEG, a[0], EPS_DEG);
        assertTrue(a[1] >= -RigAttachment.NECK_CHIN_UP_DEG - EPS_DEG, "pitch " + a[1]);
    }

    @Test
    void limbExtrasWithinOnePixelAreKeptAndLargerOnesPulledOntoTheSocket() {
        Part[] p = restRig();
        p[4].x -= 0.6f;                 // earth-style hip spread, kept
        p[2].x -= 4f;                   // far shoulder, pulled to 1 px
        attach(p);
        assertEquals(-1.9f - 0.6f, p[4].x, 1e-4);
        assertEquals(RigAttachment.LIMB_TOLERANCE_PX, Math.abs(p[2].x - (-5f)), 1e-4);
    }

    // ---- clips ----------------------------------------------------------------------------------

    private record Sample(Part[] parts, double soleY) {}

    private static List<Path> clipFiles() throws IOException {
        try (Stream<Path> s = Files.list(CLIPS)) {
            return s.filter(f -> f.toString().endsWith(".json")).sorted().toList();
        }
    }

    private static KeyframeAnimation load(Path f) throws IOException {
        try (InputStream in = Files.newInputStream(f)) {
            List<KeyframeAnimation> anims = AnimationSerializing.deserializeAnimation(in);
            assertFalse(anims.isEmpty(), f + " has no animation");
            return anims.get(0);
        }
    }

    private static Part part(KeyframeAnimationPlayer pl, String name, float x, float y, float z) {
        Vec3f pos = pl.get3DTransform(name, TransformType.POSITION, 0f, new Vec3f(x, y, z));
        Vec3f rot = pl.get3DTransform(name, TransformType.ROTATION, 0f, Vec3f.ZERO);
        return new Part(pos.getX().floatValue(), pos.getY().floatValue(), pos.getZ().floatValue(),
                rot.getX().floatValue(), rot.getY().floatValue(), rot.getZ().floatValue());
    }

    /** The pose the library hands the model: vanilla rest values, head = look + clip offset (AdditiveHeadModifier). */
    private static Part[] rawPose(KeyframeAnimationPlayer pl, double pitchDeg, double yawDeg) {
        Part head = new Part(), torso;
        Vec3f hp = pl.get3DTransform("head", TransformType.POSITION, 0f, Vec3f.ZERO);
        Vec3f hr = pl.get3DTransform("head", TransformType.ROTATION, 0f, Vec3f.ZERO);
        head.x = hp.getX().floatValue(); head.y = hp.getY().floatValue(); head.z = hp.getZ().floatValue();
        head.xRot = hr.getX().floatValue() + (float) Math.toRadians(pitchDeg);
        head.yRot = hr.getY().floatValue() + (float) Math.toRadians(yawDeg);
        head.zRot = hr.getZ().floatValue();
        torso = part(pl, "torso", 0, 0, 0);
        return new Part[] {head, torso, part(pl, "rightArm", -5, 2, 0), part(pl, "leftArm", 5, 2, 0),
                part(pl, "rightLeg", -1.9f, 12, 0.1f), part(pl, "leftLeg", 1.9f, 12, 0.1f)};
    }

    private static Part[] copy(Part[] p) {
        Part[] c = new Part[p.length];
        for (int i = 0; i < p.length; i++) c[i] = new Part(p[i].x, p[i].y, p[i].z, p[i].xRot, p[i].yRot, p[i].zRot);
        return c;
    }

    private static final double[][] NECK = {RigAttachment.NECK};

    /** Distance (px) from a part's pivot to its torso socket. */
    private static double socketGap(Part[] p, int idx, double[] rest) {
        double[] s = RigAttachment.socket(p[1], RigAttachment.matrix(p[1]), rest);
        return Math.sqrt(Math.pow(p[idx].x - s[0], 2) + Math.pow(p[idx].y - s[1], 2) + Math.pow(p[idx].z - s[2], 2));
    }

    private static double[] gaps(Part[] p) {
        return new double[] {socketGap(p, 0, RigAttachment.NECK), socketGap(p, 2, RigAttachment.RIGHT_SHOULDER),
                socketGap(p, 3, RigAttachment.LEFT_SHOULDER), socketGap(p, 4, RigAttachment.RIGHT_HIP),
                socketGap(p, 5, RigAttachment.LEFT_HIP)};
    }

    private static boolean outsideNeck(double[] a, double eps) {
        return Math.abs(a[0]) > RigAttachment.NECK_TWIST_DEG + eps || a[1] > RigAttachment.NECK_CHIN_DOWN_DEG + eps
                || a[1] < -RigAttachment.NECK_CHIN_UP_DEG - eps || Math.abs(a[2]) > RigAttachment.NECK_TILT_DEG + eps;
    }

    @Test
    void libraryReportsRadiansAndPixels() throws IOException {
        KeyframeAnimation anim = load(CLIPS.resolve("blazing_ring_release.json"));
        KeyframeAnimationPlayer pl = new KeyframeAnimationPlayer(anim);
        pl.setupAnim(0f);
        Vec3f rot = pl.get3DTransform("torso", TransformType.ROTATION, 0f, Vec3f.ZERO);
        System.out.println("blazing_ring_release t=0 torso rotation (library) = "
                + Math.toDegrees(rot.getX()) + ", " + Math.toDegrees(rot.getY()) + ", " + Math.toDegrees(rot.getZ()) + " deg");
        assertEquals(20.0, Math.toDegrees(rot.getX()), 0.05, "torso pitch at t=0 (radians from the library)");
        assertEquals(48.0, Math.toDegrees(rot.getY()), 0.05, "torso yaw at t=0");
    }

    @Test
    void everyClipKeepsHeadAndLimbsAttached() throws IOException {
        List<String> failures = new ArrayList<>();
        int clips = 0, headFix = 0, armFix = 0, legFix = 0, neckFix = 0;
        for (Path f : clipFiles()) {
            KeyframeAnimation anim = load(f);
            String name = f.getFileName().toString().replace(".json", "");
            clips++;
            boolean cHead = false, cArm = false, cLeg = false, cNeck = false;
            for (double[] look : LOOKS) {
                KeyframeAnimationPlayer pl = new KeyframeAnimationPlayer(anim);
                int end = Math.max(anim.endTick, 0);
                for (int tick = 0; tick <= end; tick += 2) {
                    pl.setupAnim(0f);
                    Part[] raw = rawPose(pl, look[0], look[1]);
                    double soleRaw = RigAttachment.lowestSole(raw[4], raw[5]);
                    double[] rawGaps = gaps(raw);
                    cHead |= rawGaps[0] > 1.0;
                    cArm |= rawGaps[1] > 1.0 || rawGaps[2] > 1.0;
                    cLeg |= rawGaps[3] > 1.0 || rawGaps[4] > 1.0;
                    cNeck |= look[0] == 0 && look[1] == 0 && outsideNeck(RigAttachment.relativeAnglesDeg(raw[1], raw[0]), EPS_DEG);

                    Part[] p = copy(raw);
                    RigAttachment.attach(p[0], p[1], p[2], p[3], p[4], p[5]);
                    String at = name + " tick " + tick + " look(" + look[0] + "," + look[1] + ") ";
                    double[] g = gaps(p);
                    String[] labels = {"head-neck", "rightArm-shoulder", "leftArm-shoulder", "rightLeg-hip", "leftLeg-hip"};
                    for (int i = 0; i < 5; i++) {
                        double limit = i == 0 ? 1e-3 : 1.0 + 1e-3;
                        if (g[i] > limit) failures.add(at + labels[i] + " gap " + g[i] + " px");
                    }
                    double[] a = RigAttachment.relativeAnglesDeg(p[1], p[0]);
                    if (Math.abs(a[0]) > RigAttachment.NECK_TWIST_DEG + EPS_DEG) failures.add(at + "twist " + a[0]);
                    if (-a[1] > RigAttachment.NECK_CHIN_UP_DEG + EPS_DEG) failures.add(at + "chin-up " + -a[1]);
                    if (a[1] > RigAttachment.NECK_CHIN_DOWN_DEG + EPS_DEG) failures.add(at + "chin-down " + a[1]);
                    if (Math.abs(a[2]) > RigAttachment.NECK_TILT_DEG + EPS_DEG) failures.add(at + "tilt " + a[2]);
                    double soleNow = RigAttachment.lowestSole(p[4], p[5]);
                    if (Math.abs(soleNow - soleRaw) > 1e-3) failures.add(at + "lowest sole moved " + (soleNow - soleRaw));
                    pl.tick();
                    pl.tick();
                }
            }
            if (cHead) headFix++;
            if (cArm) armFix++;
            if (cLeg) legFix++;
            if (cNeck) neckFix++;
        }
        System.out.println("RIG SUMMARY: " + clips + " clips; raw pose needed a head-pivot fix >1px in " + headFix
                + ", an arm fix >1px in " + armFix + ", a leg fix >1px in " + legFix
                + ", and exceeded the neck limits (look 0,0) in " + neckFix);
        assertTrue(failures.isEmpty(), failures.size() + " violations:\n"
                + String.join("\n", failures.subList(0, Math.min(failures.size(), 60))));
    }

    @Test
    void rawLibraryPoseDetachesTheOwnersClips() throws IOException {
        for (String name : new String[] {"blazing_ring_release", "jet_propulsion_flight_hold"}) {
            KeyframeAnimation anim = load(CLIPS.resolve(name + ".json"));
            KeyframeAnimationPlayer pl = new KeyframeAnimationPlayer(anim);
            double maxTwist = 0, maxUp = 0, maxDown = 0, maxTilt = 0;
            boolean violated = false;
            for (int tick = 0; tick <= anim.endTick; tick += 2) {
                pl.setupAnim(0f);
                Part[] raw = rawPose(pl, 0, 0);
                double[] a = RigAttachment.relativeAnglesDeg(raw[1], raw[0]);
                maxTwist = Math.max(maxTwist, Math.abs(a[0]));
                maxUp = Math.max(maxUp, -a[1]);
                maxDown = Math.max(maxDown, a[1]);
                maxTilt = Math.max(maxTilt, Math.abs(a[2]));
                violated |= outsideNeck(a, EPS_DEG);
                pl.tick();
                pl.tick();
            }
            assertTrue(violated, name + " raw pose should violate the neck limits; measured max twist " + maxTwist
                    + " chin-up " + maxUp + " chin-down " + maxDown + " tilt " + maxTilt);
            System.out.println(name + " raw max twist/up/down/tilt = " + maxTwist + "/" + maxUp + "/" + maxDown + "/" + maxTilt);
        }
    }
}
