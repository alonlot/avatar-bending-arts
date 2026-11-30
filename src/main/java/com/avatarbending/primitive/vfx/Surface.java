package com.avatarbending.primitive.vfx;

/**
 * How a surface mesh is shaded: base colour, a view-dependent alpha (squarely facing the viewer vs
 * at the silhouette, the "fresnel" term that makes a shell read as a volume instead of a flat
 * disc), and texture placement (repeats and scroll offsets). A plain mutable holder so a renderer
 * can reuse one per frame; every builder reads it and never keeps it. Pure.
 */
public final class Surface {

    public float r = 1f, g = 1f, b = 1f, a = 1f;
    /** Alpha multiplier where the surface faces the viewer head on. */
    public float alphaFacing = 1f;
    /** Alpha multiplier at the silhouette. Above {@link #alphaFacing} gives a glowing rim (a shield); below, a soft edge (a fireball). */
    public float alphaRim = 1f;
    /** Exponent applied to the facing term; higher keeps the facing alpha closer to the rim. */
    public float facingPower = 1f;
    public float uRepeat = 1f, vRepeat = 1f, uOffset = 0f, vOffset = 0f;

    public Surface color(float r, float g, float b, float a) {
        this.r = r; this.g = g; this.b = b; this.a = a;
        return this;
    }

    public Surface fresnel(float facing, float rim, float power) {
        this.alphaFacing = facing;
        this.alphaRim = rim;
        this.facingPower = power;
        return this;
    }

    public Surface uv(float uRepeat, float vRepeat, float uOffset, float vOffset) {
        this.uRepeat = uRepeat; this.vRepeat = vRepeat; this.uOffset = uOffset; this.vOffset = vOffset;
        return this;
    }

    /** Alpha for a vertex whose facing term (0 silhouette .. 1 head on) is {@code facing}. */
    public float alphaFor(double facing) {
        double f = Math.pow(Math.max(0.0, Math.min(1.0, facing)), facingPower);
        return a * (float) (alphaRim + (alphaFacing - alphaRim) * f);
    }
}
