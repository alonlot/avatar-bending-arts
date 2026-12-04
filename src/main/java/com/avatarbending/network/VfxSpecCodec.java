package com.avatarbending.network;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.DecalKind;
import com.avatarbending.primitive.EmitterShape;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The ONE wire codec for every {@link VfxSpec} (Plan 1D task F3, ruling R-VFX). There is no
 * per-effect type tag: a spec is always three length-prefixed lists, so a new ability's look
 * never touches this class.
 *
 * <pre>
 * spec     := varint n, emitter*n,  varint n, ribbon*n,  varint n, heat*n
 * emitter  := varint shapeId, vec3 origin, vec3 axis, f32 radius, f32 halfAngleDeg,
 *             resloc sprite, varint baseCount, varint lifetimeTicks, f32 scale, f32 speed,
 *             f32 turbulence, varint rampId, f32 emissive
 * ribbon   := varint n, vec3*n points, f32 width, varint lifetimeTicks, varint rampId, f32 brightness,
 *             varint anchorTrailTicks   (F4; 0 = ordinary ribbon, clamped to MAX_TRAIL_TICKS)
 * heat     := vec3 position, f32 intensity
 * vec3     := f64 x, f64 y, f64 z
 * </pre>
 *
 * <p><b>Decoding is bounded</b> (CONTROLLER_RULES packets rule): every list length is checked
 * against {@link VfxSpec}'s caps BEFORE anything is allocated, negative lengths are rejected,
 * NaN/infinite floats are rejected, unknown shape/ramp ids are rejected, and particle counts and
 * lifetimes are clamped to the caps. Every rejection is a {@link DecoderException}, which Netty
 * turns into a clean disconnect rather than an OOM or a half-built effect.
 */
public final class VfxSpecCodec {

    private VfxSpecCodec() {}

    public static void write(FriendlyByteBuf buf, VfxSpec spec) {
        buf.writeVarInt(spec.emitters().size());
        for (VfxSpec.Emitter e : spec.emitters()) {
            buf.writeVarInt(e.shape().wireId());
            writeVec3(buf, e.origin());
            writeVec3(buf, e.axis());
            buf.writeFloat(e.radius());
            buf.writeFloat(e.halfAngleDegrees());
            buf.writeResourceLocation(e.sprite());
            buf.writeVarInt(e.baseCount());
            buf.writeVarInt(e.lifetimeTicks());
            buf.writeFloat(e.scale());
            buf.writeFloat(e.speed());
            buf.writeFloat(e.turbulence());
            buf.writeVarInt(e.ramp().wireId());
            buf.writeFloat(e.emissive());
        }
        buf.writeVarInt(spec.ribbons().size());
        for (VfxSpec.Ribbon r : spec.ribbons()) {
            buf.writeVarInt(r.points().size());
            for (Vec3 p : r.points()) writeVec3(buf, p);
            buf.writeFloat(r.width());
            buf.writeVarInt(r.lifetimeTicks());
            buf.writeVarInt(r.ramp().wireId());
            buf.writeFloat(r.brightness());
            buf.writeVarInt(r.anchorTrailTicks());
        }
        buf.writeVarInt(spec.heatSources().size());
        for (VfxSpec.HeatSource h : spec.heatSources()) {
            writeVec3(buf, h.position());
            buf.writeFloat(h.intensity());
        }
        buf.writeVarInt(spec.meshes().size());
        for (VfxSpec.Mesh m : spec.meshes()) {
            buf.writeVarInt(m.kind().wireId());
            writeVec3(buf, m.origin());
            writeVec3(buf, m.axis());
            writeVec3(buf, m.side());
            buf.writeFloat(m.radius());
            buf.writeFloat(m.length());
            buf.writeFloat(m.arcDegrees());
            buf.writeFloat(m.spin());
            buf.writeVarInt(m.lifetimeTicks());
            buf.writeVarInt(m.ramp().wireId());
            buf.writeFloat(m.intensity());
        }
        buf.writeVarInt(spec.shakes().size());
        for (VfxSpec.Shake k : spec.shakes()) {
            writeVec3(buf, k.position());
            buf.writeFloat(k.strength());
            buf.writeFloat(k.radius());
            buf.writeByte(k.kind().ordinal());
        }
        buf.writeVarInt(spec.decals().size());
        for (VfxSpec.Decal d : spec.decals()) {
            writeVec3(buf, d.position());
            writeVec3(buf, d.normal());
            buf.writeFloat(d.halfSize());
            buf.writeVarInt(d.kind().wireId());
            buf.writeVarInt(d.lifetimeTicks());
        }
    }

    public static VfxSpec read(FriendlyByteBuf buf) {
        try {
            int emitterCount = readCount(buf, VfxSpec.MAX_EMITTERS, "emitter");
            List<VfxSpec.Emitter> emitters = new ArrayList<>(emitterCount);
            for (int i = 0; i < emitterCount; i++) {
                EmitterShape shape = EmitterShape.byWireId(buf.readVarInt());
                if (shape == null) throw new DecoderException("unknown emitter shape id");
                Vec3 origin = readVec3(buf);
                Vec3 axis = readVec3(buf);
                float radius = readFinite(buf);
                float halfAngle = readFinite(buf);
                ResourceLocation sprite = buf.readResourceLocation();
                int baseCount = clamp(buf.readVarInt(), 0, VfxSpec.MAX_BASE_COUNT);
                int lifetime = clamp(buf.readVarInt(), 1, VfxSpec.MAX_LIFETIME_TICKS);
                float scale = readFinite(buf);
                float speed = readFinite(buf);
                float turbulence = readFinite(buf);
                VfxRamp ramp = readRamp(buf);
                float emissive = readFinite(buf);
                emitters.add(new VfxSpec.Emitter(shape, origin, axis, radius, halfAngle, sprite,
                        baseCount, lifetime, scale, speed, turbulence, ramp, emissive));
            }

            int ribbonCount = readCount(buf, VfxSpec.MAX_RIBBONS, "ribbon");
            List<VfxSpec.Ribbon> ribbons = new ArrayList<>(ribbonCount);
            for (int i = 0; i < ribbonCount; i++) {
                int pointCount = readCount(buf, VfxSpec.MAX_RIBBON_POINTS, "ribbon point");
                List<Vec3> points = new ArrayList<>(pointCount);
                for (int k = 0; k < pointCount; k++) points.add(readVec3(buf));
                float width = readFinite(buf);
                int lifetime = clamp(buf.readVarInt(), 1, VfxSpec.MAX_LIFETIME_TICKS);
                VfxRamp ramp = readRamp(buf);
                float brightness = readFinite(buf);
                int trailTicks = clamp(buf.readVarInt(), 0, VfxSpec.MAX_TRAIL_TICKS);
                ribbons.add(new VfxSpec.Ribbon(points, width, lifetime, ramp, brightness, trailTicks));
            }

            int heatCount = readCount(buf, VfxSpec.MAX_HEAT_SOURCES, "heat source");
            List<VfxSpec.HeatSource> heat = new ArrayList<>(heatCount);
            for (int i = 0; i < heatCount; i++) {
                heat.add(new VfxSpec.HeatSource(readVec3(buf), readFinite(buf)));
            }

            // VFX engine parts. A buffer that ends after the heat sources (an older writer) simply has none.
            if (!buf.isReadable()) return new VfxSpec(emitters, ribbons, heat);
            int meshCount = readCount(buf, VfxSpec.MAX_MESHES, "mesh");
            List<VfxSpec.Mesh> meshes = new ArrayList<>(meshCount);
            for (int i = 0; i < meshCount; i++) {
                MeshKind kind = MeshKind.byWireId(buf.readVarInt());
                if (kind == null) throw new DecoderException("unknown mesh kind id");
                Vec3 origin = readVec3(buf);
                Vec3 axis = readVec3(buf);
                Vec3 side = readVec3(buf);
                float radius = readFinite(buf);
                float length = readFinite(buf);
                float arc = readFinite(buf);
                float spin = readFinite(buf);
                int lifetime = clamp(buf.readVarInt(), 1, VfxSpec.MAX_LIFETIME_TICKS);
                VfxRamp ramp = readRamp(buf);
                float intensity = readFinite(buf);
                meshes.add(new VfxSpec.Mesh(kind, origin, axis, side, radius, length, arc, spin, lifetime,
                        ramp, intensity));
            }

            int shakeCount = readCount(buf, VfxSpec.MAX_SHAKES, "shake");
            List<VfxSpec.Shake> shakes = new ArrayList<>(shakeCount);
            for (int i = 0; i < shakeCount; i++) {
                shakes.add(new VfxSpec.Shake(readVec3(buf), readFinite(buf), readFinite(buf), readShakeKind(buf)));
            }

            int decalCount = readCount(buf, VfxSpec.MAX_DECALS, "decal");
            List<VfxSpec.Decal> decals = new ArrayList<>(decalCount);
            for (int i = 0; i < decalCount; i++) {
                Vec3 position = readVec3(buf);
                Vec3 normal = readVec3(buf);
                float halfSize = readFinite(buf);
                DecalKind kind = DecalKind.byWireId(buf.readVarInt());
                if (kind == null) throw new DecoderException("unknown decal kind id");
                int lifetime = clamp(buf.readVarInt(), 1, VfxSpec.MAX_DECAL_TICKS);
                decals.add(new VfxSpec.Decal(position, normal, halfSize, kind, lifetime));
            }
            return new VfxSpec(emitters, ribbons, heat, meshes, shakes, decals);
        } catch (IllegalArgumentException e) {
            // A value the part constructors reject (out-of-range radius, < 2 ribbon points ...).
            throw new DecoderException("malformed VfxSpec: " + e.getMessage(), e);
        }
    }

    private static int readCount(FriendlyByteBuf buf, int max, String what) {
        int n = buf.readVarInt();
        if (n < 0 || n > max) {
            throw new DecoderException(what + " count " + n + " exceeds the cap of " + max);
        }
        return n;
    }

    /** An unknown kind id reads as {@link VfxSpec.ShakeKind#HIT}, which the client filters out. */
    private static VfxSpec.ShakeKind readShakeKind(FriendlyByteBuf buf) {
        int id = buf.readUnsignedByte();
        VfxSpec.ShakeKind[] kinds = VfxSpec.ShakeKind.values();
        return id < kinds.length ? kinds[id] : VfxSpec.ShakeKind.HIT;
    }

    private static VfxRamp readRamp(FriendlyByteBuf buf) {
        VfxRamp ramp = VfxRamp.byWireId(buf.readVarInt());
        if (ramp == null) throw new DecoderException("unknown colour ramp id");
        return ramp;
    }

    private static float readFinite(FriendlyByteBuf buf) {
        float f = buf.readFloat();
        if (!Float.isFinite(f)) throw new DecoderException("non-finite float in VfxSpec");
        return f;
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    private static void writeVec3(FriendlyByteBuf buf, Vec3 v) {
        buf.writeDouble(v.x);
        buf.writeDouble(v.y);
        buf.writeDouble(v.z);
    }

    private static Vec3 readVec3(FriendlyByteBuf buf) {
        double x = buf.readDouble(), y = buf.readDouble(), z = buf.readDouble();
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) {
            throw new DecoderException("non-finite vector in VfxSpec");
        }
        return new Vec3(x, y, z);
    }
}
