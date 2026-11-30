package com.avatarbending.primitive.vfx;

/**
 * The viewer, in the same space as the geometry: the camera position and its screen-right and
 * screen-up unit vectors (for billboards). The client builds one per frame from the Minecraft
 * camera; tests build them by hand. Pure, no Minecraft types.
 */
public final class View {

    public final double x, y, z;
    public final double rightX, rightY, rightZ;
    public final double upX, upY, upZ;

    public View(double x, double y, double z,
                double rightX, double rightY, double rightZ,
                double upX, double upY, double upZ) {
        this.x = x; this.y = y; this.z = z;
        this.rightX = rightX; this.rightY = rightY; this.rightZ = rightZ;
        this.upX = upX; this.upY = upY; this.upZ = upZ;
    }

    /** A viewer at {@code (x, y, z)} looking down -Z with +X right and +Y up. */
    public static View at(double x, double y, double z) {
        return new View(x, y, z, 1, 0, 0, 0, 1, 0);
    }

    /**
     * How squarely a surface with unit normal {@code (nx, ny, nz)} at {@code (px, py, pz)} faces
     * this viewer: 1 when it faces it head on, 0 at the silhouette. Two-sided (absolute value).
     */
    public double facing(double px, double py, double pz, double nx, double ny, double nz) {
        double dx = x - px, dy = y - py, dz = z - pz;
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-9) return 1.0;
        return Math.abs((dx * nx + dy * ny + dz * nz) / len);
    }
}
