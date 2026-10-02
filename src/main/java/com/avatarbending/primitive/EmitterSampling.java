package com.avatarbending.primitive;

import java.util.function.DoubleSupplier;

/**
 * Pure distribution maths for {@link EmitterShape}: where particle {@code index} of {@code count}
 * spawns and with what initial velocity. Shared by the client's generic VFX interpreter and unit
 * tests; no Minecraft types (vectors are {@code double[3]}), randomness injected as a uniform
 * [0,1) supplier so tests are deterministic.
 */
public final class EmitterSampling {

    /** One spawn: world-space position and initial velocity (blocks/tick). */
    public record Sample(double[] pos, double[] vel) {}

    private EmitterSampling() {}

    /**
     * @param halfAngleRadians only used by {@link EmitterShape#CONE}.
     * @param rnd              uniform [0,1) source.
     */
    public static Sample sample(EmitterShape shape, int index, int count, double[] origin,
                                double[] axis, double radius, double halfAngleRadians,
                                double speed, DoubleSupplier rnd) {
        double[] pos = new double[3], vel = new double[3];
        sampleInto(shape, index, count, origin, axis, radius, halfAngleRadians, speed, rnd, 0, 0, 0, pos, vel);
        return new Sample(pos, vel);
    }

    /**
     * Allocation-free form of {@link #sample} (Plan 1D task F4: sustained emitters run every
     * client tick, and the old form allocated ~6 arrays per particle). Writes into
     * {@code outPos}/{@code outVel}; {@code (offX, offY, offZ)} is added to the origin - an
     * anchored emitter's origin is an offset from its anchor entity's position. Consumes the
     * random source in exactly the same order as {@link #sample}.
     */
    public static void sampleInto(EmitterShape shape, int index, int count, double[] origin,
                                  double[] axis, double radius, double halfAngleRadians,
                                  double speed, DoubleSupplier rnd,
                                  double offX, double offY, double offZ,
                                  double[] outPos, double[] outVel) {
        double ox = origin[0] + offX, oy = origin[1] + offY, oz = origin[2] + offZ;
        // normalized axis, or world up for a zero axis
        double alen = Math.sqrt(axis[0] * axis[0] + axis[1] * axis[1] + axis[2] * axis[2]);
        double nx, ny, nz;
        if (alen > 1e-9) { nx = axis[0] / alen; ny = axis[1] / alen; nz = axis[2] / alen; }
        else { nx = 0; ny = 1; nz = 0; }

        switch (shape) {
            case POINT -> {
                jitterInto(ox, oy, oz, radius, rnd, outPos);
                randomUnitInto(rnd, outVel);
                scaleInPlace(outVel, speed);
            }
            case LINE -> {
                double frac = (index + 1) / (double) Math.max(1, count);
                jitterInto(ox + axis[0] * frac, oy + axis[1] * frac, oz + axis[2] * frac, radius, rnd, outPos);
                set(outVel, nx * speed, ny * speed, nz * speed);
            }
            case CONE -> {
                double cosMax = Math.cos(Math.max(0, Math.min(Math.PI, halfAngleRadians)));
                double cos = 1 - rnd.getAsDouble() * (1 - cosMax); // uniform over the spherical cap
                double sin = Math.sqrt(Math.max(0, 1 - cos * cos));
                double phi = rnd.getAsDouble() * 2 * Math.PI;
                // perpendicular basis u, v of n
                double hx, hy, hz;
                if (Math.abs(ny) < 0.9) { hx = 0; hy = 1; hz = 0; } else { hx = 1; hy = 0; hz = 0; }
                double ux = ny * hz - nz * hy, uy = nz * hx - nx * hz, uz = nx * hy - ny * hx;
                double ul = Math.sqrt(ux * ux + uy * uy + uz * uz);
                if (ul > 1e-9) { ux /= ul; uy /= ul; uz /= ul; } else { ux = 0; uy = 1; uz = 0; }
                double vx = ny * uz - nz * uy, vy = nz * ux - nx * uz, vz = nx * uy - ny * ux;
                double c = Math.cos(phi), sn = Math.sin(phi);
                set(outVel,
                        (nx * cos + (ux * c + vx * sn) * sin) * speed,
                        (ny * cos + (uy * c + vy * sn) * sin) * speed,
                        (nz * cos + (uz * c + vz * sn) * sin) * speed);
                jitterInto(ox, oy, oz, radius, rnd, outPos);
            }
            case SPHERE -> {
                randomUnitInto(rnd, outVel); // the unit direction, scaled to speed below
                double r = radius * Math.cbrt(rnd.getAsDouble()); // uniform in volume
                set(outPos, ox + outVel[0] * r, oy + outVel[1] * r, oz + outVel[2] * r);
                scaleInPlace(outVel, speed);
            }
            case RING -> {
                double hx, hy, hz;
                if (Math.abs(ny) < 0.9) { hx = 0; hy = 1; hz = 0; } else { hx = 1; hy = 0; hz = 0; }
                double ux = ny * hz - nz * hy, uy = nz * hx - nx * hz, uz = nx * hy - ny * hx;
                double ul = Math.sqrt(ux * ux + uy * uy + uz * uz);
                if (ul > 1e-9) { ux /= ul; uy /= ul; uz /= ul; } else { ux = 0; uy = 1; uz = 0; }
                double vx = ny * uz - nz * uy, vy = nz * ux - nx * uz, vz = nx * uy - ny * ux;
                double angle = 2 * Math.PI * (index + rnd.getAsDouble()) / Math.max(1, count);
                double c = Math.cos(angle), sn = Math.sin(angle);
                double rx = ux * c + vx * sn, ry = uy * c + vy * sn, rz = uz * c + vz * sn;
                set(outPos, ox + rx * radius, oy + ry * radius, oz + rz * radius);
                set(outVel, rx * speed, ry * speed, rz * speed);
            }
        }
    }

    private static void jitterInto(double x, double y, double z, double radius, DoubleSupplier rnd, double[] out) {
        if (radius <= 0) {
            set(out, x, y, z);
            return;
        }
        double jx = (rnd.getAsDouble() * 2 - 1) * radius;
        double jy = (rnd.getAsDouble() * 2 - 1) * radius;
        double jz = (rnd.getAsDouble() * 2 - 1) * radius;
        set(out, x + jx, y + jy, z + jz);
    }

    /** Uniform direction on the unit sphere. */
    private static void randomUnitInto(DoubleSupplier rnd, double[] out) {
        double z = rnd.getAsDouble() * 2 - 1;
        double phi = rnd.getAsDouble() * 2 * Math.PI;
        double s = Math.sqrt(Math.max(0, 1 - z * z));
        set(out, s * Math.cos(phi), z, s * Math.sin(phi));
    }

    private static void scaleInPlace(double[] v, double s) {
        v[0] *= s;
        v[1] *= s;
        v[2] *= s;
    }

    private static void set(double[] out, double x, double y, double z) {
        out[0] = x;
        out[1] = y;
        out[2] = z;
    }
}
