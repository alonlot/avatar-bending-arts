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

    private static final double[] UP = {0, 1, 0};

    private EmitterSampling() {}

    /**
     * @param halfAngleRadians only used by {@link EmitterShape#CONE}.
     * @param rnd              uniform [0,1) source.
     */
    public static Sample sample(EmitterShape shape, int index, int count, double[] origin,
                                double[] axis, double radius, double halfAngleRadians,
                                double speed, DoubleSupplier rnd) {
        double[] dir = normalizedOrUp(axis);
        return switch (shape) {
            case POINT -> new Sample(jitter(origin, radius, rnd), scale(randomUnit(rnd), speed));
            case LINE -> {
                double frac = (index + 1) / (double) Math.max(1, count);
                double[] p = {origin[0] + axis[0] * frac, origin[1] + axis[1] * frac,
                        origin[2] + axis[2] * frac};
                yield new Sample(jitter(p, radius, rnd), scale(dir, speed));
            }
            case CONE -> {
                double cosMax = Math.cos(Math.max(0, Math.min(Math.PI, halfAngleRadians)));
                double cos = 1 - rnd.getAsDouble() * (1 - cosMax); // uniform over the spherical cap
                double sin = Math.sqrt(Math.max(0, 1 - cos * cos));
                double phi = rnd.getAsDouble() * 2 * Math.PI;
                double[][] basis = perpendicularBasis(dir);
                double[] v = new double[3];
                for (int k = 0; k < 3; k++) {
                    v[k] = dir[k] * cos + (basis[0][k] * Math.cos(phi) + basis[1][k] * Math.sin(phi)) * sin;
                }
                yield new Sample(jitter(origin, radius, rnd), scale(v, speed));
            }
            case SPHERE -> {
                double[] unit = randomUnit(rnd);
                double r = radius * Math.cbrt(rnd.getAsDouble()); // uniform in volume
                double[] p = {origin[0] + unit[0] * r, origin[1] + unit[1] * r, origin[2] + unit[2] * r};
                yield new Sample(p, scale(unit, speed));
            }
            case RING -> {
                double[][] basis = perpendicularBasis(dir);
                double angle = 2 * Math.PI * (index + rnd.getAsDouble()) / Math.max(1, count);
                double[] radial = new double[3];
                for (int k = 0; k < 3; k++) {
                    radial[k] = basis[0][k] * Math.cos(angle) + basis[1][k] * Math.sin(angle);
                }
                double[] p = {origin[0] + radial[0] * radius, origin[1] + radial[1] * radius,
                        origin[2] + radial[2] * radius};
                yield new Sample(p, scale(radial, speed));
            }
        };
    }

    private static double[] jitter(double[] p, double radius, DoubleSupplier rnd) {
        if (radius <= 0) return p.clone();
        return new double[] {
                p[0] + (rnd.getAsDouble() * 2 - 1) * radius,
                p[1] + (rnd.getAsDouble() * 2 - 1) * radius,
                p[2] + (rnd.getAsDouble() * 2 - 1) * radius};
    }

    /** Uniform direction on the unit sphere. */
    private static double[] randomUnit(DoubleSupplier rnd) {
        double z = rnd.getAsDouble() * 2 - 1;
        double phi = rnd.getAsDouble() * 2 * Math.PI;
        double s = Math.sqrt(Math.max(0, 1 - z * z));
        return new double[] {s * Math.cos(phi), z, s * Math.sin(phi)};
    }

    private static double[] normalizedOrUp(double[] v) {
        double len = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        if (!(len > 1e-9)) return UP.clone();
        return new double[] {v[0] / len, v[1] / len, v[2] / len};
    }

    /** Two unit vectors perpendicular to unit {@code n} and to each other. */
    private static double[][] perpendicularBasis(double[] n) {
        double[] helper = Math.abs(n[1]) < 0.9 ? UP : new double[] {1, 0, 0};
        double[] u = normalizedOrUp(cross(n, helper));
        double[] v = cross(n, u);
        return new double[][] {u, v};
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[] {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    private static double[] scale(double[] v, double s) {
        return new double[] {v[0] * s, v[1] * s, v[2] * s};
    }
}
