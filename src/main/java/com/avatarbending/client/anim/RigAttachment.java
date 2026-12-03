package com.avatarbending.client.anim;

/**
 * Re-attaches the head, arms and legs to the torso after an animation clip has posed the model.
 *
 * <p>playerAnimator writes every vanilla ModelPart independently (the parts are flat siblings), and
 * the torso part rotates about the NECK (its pivot), so a torso rotation neither carries the head,
 * the shoulders nor the hips, and the head (look direction plus the clip's head offset) can end up
 * tilted far from the torso it sits on. This pass keeps the authored rotations but pulls every
 * pivot back onto the torso's rotated sockets and limits how far the head may turn on the neck.
 *
 * <p>Pure math, no Minecraft imports, so unit tests can call it. Units match ModelPart: pixels and
 * radians, model space with Y pointing DOWN. A part's matrix is {@code Rz(zRot) * Ry(yRot) * Rx(xRot)}
 * (what {@code ModelPart.translateAndRotate} builds with {@code Quaternionf.rotationZYX}).
 */
public final class RigAttachment {

    /** Mutable pose of one part: pivot in pixels, rotation in radians (ModelPart field semantics). */
    public static final class Part {
        public float x, y, z, xRot, yRot, zRot;

        public Part() {}

        public Part(float x, float y, float z, float xRot, float yRot, float zRot) {
            this.x = x; this.y = y; this.z = z;
            this.xRot = xRot; this.yRot = yRot; this.zRot = zRot;
        }
    }

    /** A limb pivot may sit this far (px) from its torso socket; anything further is pulled to this distance. */
    public static final double LIMB_TOLERANCE_PX = 1.0;
    /** Head twist about the torso's Y axis, each way. */
    public static final double NECK_TWIST_DEG = 60.0;
    /** Chin-up limit (head pitch relative to the torso, negative xRot). */
    public static final double NECK_CHIN_UP_DEG = 25.0;
    /** Chin-down limit (positive xRot). */
    public static final double NECK_CHIN_DOWN_DEG = 40.0;
    /** Side tilt (roll) limit, each way. */
    public static final double NECK_TILT_DEG = 15.0;

    /** Rest offsets (px) of the sockets relative to the torso pivot (the neck). */
    public static final double[] NECK = {0, 0, 0};
    public static final double[] RIGHT_SHOULDER = {-5, 2, 0};
    public static final double[] LEFT_SHOULDER = {5, 2, 0};
    public static final double[] RIGHT_HIP = {-1.9, 12, 0.1};
    public static final double[] LEFT_HIP = {1.9, 12, 0.1};
    /** Length of a leg: sole offset in the leg's local frame. */
    public static final double[] SOLE = {0, 12, 0};

    private RigAttachment() {}

    public static void attach(Part head, Part torso, Part rightArm, Part leftArm, Part rightLeg, Part leftLeg) {
        double[][] m = matrix(torso);
        double soleBefore = lowestSole(rightLeg, leftLeg);

        pullToSocket(rightArm, torso, m, RIGHT_SHOULDER);
        pullToSocket(leftArm, torso, m, LEFT_SHOULDER);
        pullToSocket(rightLeg, torso, m, RIGHT_HIP);
        pullToSocket(leftLeg, torso, m, LEFT_HIP);

        float delta = (float) (soleBefore - lowestSole(rightLeg, leftLeg));
        head.y += delta;
        torso.y += delta;
        rightArm.y += delta;
        leftArm.y += delta;
        rightLeg.y += delta;
        leftLeg.y += delta;

        double[] neck = socket(torso, m, NECK);
        head.x = (float) neck[0];
        head.y = (float) neck[1];
        head.z = (float) neck[2];

        clampHead(head, m);
    }

    // ---- limbs ----------------------------------------------------------------------------------

    private static void pullToSocket(Part limb, Part torso, double[][] m, double[] rest) {
        double[] s = socket(torso, m, rest);
        double dx = limb.x - s[0], dy = limb.y - s[1], dz = limb.z - s[2];
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len > LIMB_TOLERANCE_PX) {
            double k = LIMB_TOLERANCE_PX / len;
            dx *= k; dy *= k; dz *= k;
        }
        limb.x = (float) (s[0] + dx);
        limb.y = (float) (s[1] + dy);
        limb.z = (float) (s[2] + dz);
    }

    /** Pivot of the torso's socket {@code rest} (px offset from the torso pivot), in model space. */
    public static double[] socket(Part torso, double[][] torsoMatrix, double[] rest) {
        double[] r = transform(torsoMatrix, rest);
        return new double[] {torso.x + r[0], torso.y + r[1], torso.z + r[2]};
    }

    /** Model-space y of the lowest sole of the two legs (largest y; Y points down). */
    public static double lowestSole(Part rightLeg, Part leftLeg) {
        return Math.max(soleY(rightLeg), soleY(leftLeg));
    }

    public static double soleY(Part leg) {
        return leg.y + transform(matrix(leg), SOLE)[1];
    }

    // ---- head -----------------------------------------------------------------------------------

    private static void clampHead(Part head, double[][] torsoMatrix) {
        double[] a = relativeAnglesDeg(torsoMatrix, matrix(head));
        double twist = clamp(a[0], -NECK_TWIST_DEG, NECK_TWIST_DEG);
        double pitch = clamp(a[1], -NECK_CHIN_UP_DEG, NECK_CHIN_DOWN_DEG);
        double tilt = clamp(a[2], -NECK_TILT_DEG, NECK_TILT_DEG);
        if (twist == a[0] && pitch == a[1] && tilt == a[2]) {
            return; // already inside the neck's range: keep the authored rotation bit for bit
        }
        double[] swing = fromRotationVector(Math.toRadians(pitch), 0, Math.toRadians(tilt));
        double[] twistQ = fromRotationVector(0, Math.toRadians(twist), 0);
        double[] rel = qmul(swing, twistQ);
        double[][] h = mmul(torsoMatrix, toMatrix(rel));
        double[] e = eulerFromMatrix(h);
        head.xRot = (float) e[0];
        head.yRot = (float) e[1];
        head.zRot = (float) e[2];
    }

    /**
     * Head orientation relative to the torso as {twist about the torso's Y, swing about X (pitch,
     * + = chin down), swing about Z (side tilt)} in degrees. Swing-twist: rel = swing * twist.
     */
    public static double[] relativeAnglesDeg(Part torso, Part head) {
        return relativeAnglesDeg(matrix(torso), matrix(head));
    }

    public static double[] relativeAnglesDeg(double[][] torsoMatrix, double[][] headMatrix) {
        double[][] rel = mmul(transpose(torsoMatrix), headMatrix);
        double[] q = fromMatrix(rel);
        if (q[0] < 0) {
            q = new double[] {-q[0], -q[1], -q[2], -q[3]};
        }
        // twist = component of q about Y
        double tn = Math.hypot(q[0], q[2]);
        double[] twist = tn < 1e-12 ? new double[] {1, 0, 0, 0} : new double[] {q[0] / tn, 0, q[2] / tn, 0};
        double twistAngle = 2 * Math.atan2(twist[2], twist[0]);
        double[] swing = qmul(q, conj(twist));
        if (swing[0] < 0) {
            swing = new double[] {-swing[0], -swing[1], -swing[2], -swing[3]};
        }
        double vn = Math.sqrt(swing[1] * swing[1] + swing[2] * swing[2] + swing[3] * swing[3]);
        double sx = 0, sz = 0;
        if (vn > 1e-12) {
            double angle = 2 * Math.atan2(vn, swing[0]);
            sx = swing[1] / vn * angle;
            sz = swing[3] / vn * angle;
        }
        return new double[] {Math.toDegrees(twistAngle), Math.toDegrees(sx), Math.toDegrees(sz)};
    }

    // ---- matrices and euler ---------------------------------------------------------------------

    public static double[][] matrix(Part p) {
        return matrixFromEuler(p.xRot, p.yRot, p.zRot);
    }

    /** {@code Rz(z) * Ry(y) * Rx(x)}, radians. */
    public static double[][] matrixFromEuler(double x, double y, double z) {
        double sx = Math.sin(x), cx = Math.cos(x);
        double sy = Math.sin(y), cy = Math.cos(y);
        double sz = Math.sin(z), cz = Math.cos(z);
        return new double[][] {
                {cz * cy, cz * sy * sx - sz * cx, cz * sy * cx + sz * sx},
                {sz * cy, sz * sy * sx + cz * cx, sz * sy * cx - cz * sx},
                {-sy, cy * sx, cy * cx}};
    }

    /** Inverse of {@link #matrixFromEuler}: {xRot, yRot, zRot} radians. */
    public static double[] eulerFromMatrix(double[][] r) {
        double sinY = clamp(-r[2][0], -1, 1);
        double y = Math.asin(sinY);
        if (Math.abs(sinY) > 1 - 1e-9) {
            // gimbal: x and z rotate about the same axis; put it all in x
            return new double[] {Math.atan2(-r[1][2], r[1][1]), y, 0};
        }
        return new double[] {Math.atan2(r[2][1], r[2][2]), y, Math.atan2(r[1][0], r[0][0])};
    }

    public static double[] transform(double[][] m, double[] v) {
        return new double[] {
                m[0][0] * v[0] + m[0][1] * v[1] + m[0][2] * v[2],
                m[1][0] * v[0] + m[1][1] * v[1] + m[1][2] * v[2],
                m[2][0] * v[0] + m[2][1] * v[1] + m[2][2] * v[2]};
    }

    public static double[][] mmul(double[][] a, double[][] b) {
        double[][] r = new double[3][3];
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                r[i][j] = a[i][0] * b[0][j] + a[i][1] * b[1][j] + a[i][2] * b[2][j];
            }
        }
        return r;
    }

    public static double[][] transpose(double[][] m) {
        double[][] r = new double[3][3];
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                r[i][j] = m[j][i];
            }
        }
        return r;
    }

    // ---- quaternions {w, x, y, z} ----------------------------------------------------------------

    private static double[] qmul(double[] a, double[] b) {
        return new double[] {
                a[0] * b[0] - a[1] * b[1] - a[2] * b[2] - a[3] * b[3],
                a[0] * b[1] + a[1] * b[0] + a[2] * b[3] - a[3] * b[2],
                a[0] * b[2] - a[1] * b[3] + a[2] * b[0] + a[3] * b[1],
                a[0] * b[3] + a[1] * b[2] - a[2] * b[1] + a[3] * b[0]};
    }

    private static double[] conj(double[] q) {
        return new double[] {q[0], -q[1], -q[2], -q[3]};
    }

    /** Quaternion of the rotation whose axis*angle vector is (x, y, z) radians. */
    private static double[] fromRotationVector(double x, double y, double z) {
        double angle = Math.sqrt(x * x + y * y + z * z);
        if (angle < 1e-12) {
            return new double[] {1, 0, 0, 0};
        }
        double s = Math.sin(angle / 2) / angle;
        return new double[] {Math.cos(angle / 2), x * s, y * s, z * s};
    }

    private static double[] fromMatrix(double[][] m) {
        double tr = m[0][0] + m[1][1] + m[2][2];
        double w, x, y, z;
        if (tr > 0) {
            double s = Math.sqrt(tr + 1) * 2;
            w = 0.25 * s;
            x = (m[2][1] - m[1][2]) / s;
            y = (m[0][2] - m[2][0]) / s;
            z = (m[1][0] - m[0][1]) / s;
        } else if (m[0][0] > m[1][1] && m[0][0] > m[2][2]) {
            double s = Math.sqrt(1 + m[0][0] - m[1][1] - m[2][2]) * 2;
            w = (m[2][1] - m[1][2]) / s;
            x = 0.25 * s;
            y = (m[0][1] + m[1][0]) / s;
            z = (m[0][2] + m[2][0]) / s;
        } else if (m[1][1] > m[2][2]) {
            double s = Math.sqrt(1 + m[1][1] - m[0][0] - m[2][2]) * 2;
            w = (m[0][2] - m[2][0]) / s;
            x = (m[0][1] + m[1][0]) / s;
            y = 0.25 * s;
            z = (m[1][2] + m[2][1]) / s;
        } else {
            double s = Math.sqrt(1 + m[2][2] - m[0][0] - m[1][1]) * 2;
            w = (m[1][0] - m[0][1]) / s;
            x = (m[0][2] + m[2][0]) / s;
            y = (m[1][2] + m[2][1]) / s;
            z = 0.25 * s;
        }
        double n = Math.sqrt(w * w + x * x + y * y + z * z);
        return new double[] {w / n, x / n, y / n, z / n};
    }

    private static double[][] toMatrix(double[] q) {
        double w = q[0], x = q[1], y = q[2], z = q[3];
        return new double[][] {
                {1 - 2 * (y * y + z * z), 2 * (x * y - w * z), 2 * (x * z + w * y)},
                {2 * (x * y + w * z), 1 - 2 * (x * x + z * z), 2 * (y * z - w * x)},
                {2 * (x * z - w * y), 2 * (y * z + w * x), 1 - 2 * (x * x + y * y)}};
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
