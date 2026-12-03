package com.avatarbending.network;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.DecalKind;
import com.avatarbending.primitive.EmitterShape;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class VfxSpecCodecTest {

    private static final ResourceLocation LARGE_SMOKE = new ResourceLocation("minecraft", "large_smoke");

    /** A spec touching every emitter shape, every field with a distinct value, a 6-point
     *  non-collinear ribbon and two heat sources. */
    private static VfxSpec everything() {
        List<Vec3> whip = List.of(
                new Vec3(0, 64, 0), new Vec3(1.5, 65.25, 0.5), new Vec3(3, 65.5, 2),
                new Vec3(4.25, 64.75, 3.5), new Vec3(5, 63.5, 5.75), new Vec3(5.5, 62, 8));
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.point(new Vec3(1, 2, 3)).radius(0.25f).speed(0.07f)
                        .sprite(LARGE_SMOKE).count(3).lifetime(11).scale(0.9f).turbulence(0f)
                        .ramp(VfxRamp.SMOKE).emissive(0f))
                .emitter(VfxSpec.Emitter.line(new Vec3(0, 65.62, 0), new Vec3(10, 64, -4)).radius(0.015f)
                        .count(12).lifetime(20).scale(1.2f).speed(0.02f).turbulence(0.045f)
                        .ramp(VfxRamp.FIRE).emissive(1f))
                .emitter(VfxSpec.Emitter.cone(new Vec3(-2, 70, 9), new Vec3(0, 0, 1), 25f)
                        .count(40).lifetime(14).scale(1.5f).speed(0.4f).turbulence(0.08f)
                        .ramp(VfxRamp.BLUE_FIRE).emissive(0.75f))
                .emitter(VfxSpec.Emitter.sphere(new Vec3(3, 3, 3), 0.1f)
                        .count(8).lifetime(25).scale(1.8f).speed(0.02f).turbulence(0.03f)
                        .ramp(VfxRamp.FIRE).emissive(1f))
                .emitter(VfxSpec.Emitter.ring(new Vec3(-7, 63, -7), new Vec3(0, 1, 0), 2.5f)
                        .sprite(new ResourceLocation("minecraft", "electric_spark"))
                        .count(24).lifetime(6).scale(0.6f).speed(0.3f).turbulence(0.01f)
                        .ramp(VfxRamp.LIGHTNING).emissive(0.5f))
                .ribbon(new VfxSpec.Ribbon(whip, 0.4f, 12, VfxRamp.BLUE_FIRE, 1.3f))
                .heat(new Vec3(5.5, 62, 8), 0.7f)
                .heat(new Vec3(-1, 0, 1), 0.25f)
                .mesh(VfxSpec.Mesh.of(MeshKind.CRESCENT, new Vec3(1, 2, 3)).axis(new Vec3(0, 1, 0))
                        .side(new Vec3(1, 0, 0)).radius(1.5f).length(0.4f).arc(140f).spin(-2.5f).lifetime(17)
                        .ramp(VfxRamp.BLUE_FIRE).intensity(1.75f))
                .mesh(VfxSpec.Mesh.of(MeshKind.BOLT, new Vec3(-4, 70, 2)).axis(new Vec3(0, -1, 0.2)).length(16f)
                        .radius(0.3f).ramp(VfxRamp.LIGHTNING))
                .shake(new Vec3(5, 64, 5), 0.4f, 12f)
                .decal(new Vec3(5, 63, 5), new Vec3(0, 1, 0), 0.75f, DecalKind.SCORCH, 900)
                .decal(new Vec3(6, 64, 5), new Vec3(-1, 0, 0), 0.3f, DecalKind.FROST, 40)
                .build();
    }

    private static FriendlyByteBuf encode(VfxSpec spec) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        VfxSpecCodec.write(buf, spec);
        return buf;
    }

    @Test
    void shakeKindSurvivesTheWireAndDefaultsToHit() {
        VfxSpec spec = VfxSpec.builder()
                .shake(new Vec3(1, 2, 3), 0.4f, 12f)
                .shake(new Vec3(1, 2, 3), 0.5f, 20f, VfxSpec.ShakeKind.EARTHQUAKE)
                .shake(new Vec3(1, 2, 3), 0.6f, 14f, VfxSpec.ShakeKind.LANDING)
                .shake(new Vec3(1, 2, 3), 0.7f, 24f, VfxSpec.ShakeKind.EXPLOSION)
                .build();
        VfxSpec back = VfxSpecCodec.read(encode(spec));
        assertEquals(spec.shakes(), back.shakes());
        assertEquals(VfxSpec.ShakeKind.HIT, back.shakes().get(0).kind());
        assertEquals(VfxSpec.ShakeKind.EXPLOSION, back.shakes().get(3).kind());
    }

    @Test
    void roundTripPreservesEveryFieldOfEveryPart() {
        VfxSpec original = everything();
        FriendlyByteBuf buf = encode(original);
        VfxSpec decoded = VfxSpecCodec.read(buf);

        assertEquals(0, buf.readableBytes(), "decoder consumed exactly what the encoder wrote");
        assertEquals(original.emitters().size(), decoded.emitters().size());
        for (int i = 0; i < original.emitters().size(); i++) {
            VfxSpec.Emitter a = original.emitters().get(i), b = decoded.emitters().get(i);
            assertEquals(a.shape(), b.shape(), "emitter " + i + " shape");
            assertEquals(a.origin(), b.origin(), "emitter " + i + " origin");
            assertEquals(a.axis(), b.axis(), "emitter " + i + " axis");
            assertEquals(a.radius(), b.radius(), "emitter " + i + " radius");
            assertEquals(a.halfAngleDegrees(), b.halfAngleDegrees(), "emitter " + i + " halfAngle");
            assertEquals(a.sprite(), b.sprite(), "emitter " + i + " sprite");
            assertEquals(a.baseCount(), b.baseCount(), "emitter " + i + " baseCount");
            assertEquals(a.lifetimeTicks(), b.lifetimeTicks(), "emitter " + i + " lifetime");
            assertEquals(a.scale(), b.scale(), "emitter " + i + " scale");
            assertEquals(a.speed(), b.speed(), "emitter " + i + " speed");
            assertEquals(a.turbulence(), b.turbulence(), "emitter " + i + " turbulence");
            assertEquals(a.ramp(), b.ramp(), "emitter " + i + " ramp");
            assertEquals(a.emissive(), b.emissive(), "emitter " + i + " emissive");
        }
        VfxSpec.Ribbon ra = original.ribbons().get(0), rb = decoded.ribbons().get(0);
        assertEquals(ra.points(), rb.points(), "ribbon points");
        assertEquals(ra.width(), rb.width(), "ribbon width");
        assertEquals(ra.lifetimeTicks(), rb.lifetimeTicks(), "ribbon lifetime");
        assertEquals(ra.ramp(), rb.ramp(), "ribbon ramp");
        assertEquals(ra.brightness(), rb.brightness(), "ribbon brightness");
        assertEquals(original.heatSources(), decoded.heatSources(), "heat sources");
        assertEquals(original.meshes(), decoded.meshes(), "meshes");
        assertEquals(original.shakes(), decoded.shakes(), "shakes");
        assertEquals(original.decals(), decoded.decals(), "decals");
        assertEquals(original, decoded, "whole-record equality");
    }

    @Test
    void fixtureReallyCoversEveryShapeAndACurvedRibbon() {
        VfxSpec spec = everything();
        for (EmitterShape shape : EmitterShape.values()) {
            assertTrue(spec.emitters().stream().anyMatch(e -> e.shape() == shape), "missing " + shape);
        }
        List<Vec3> p = spec.ribbons().get(0).points();
        assertTrue(p.size() >= 5);
        Vec3 chord = p.get(p.size() - 1).subtract(p.get(0));
        assertTrue(p.get(2).subtract(p.get(0)).cross(chord).length() > 0.1, "ribbon is not collinear");
    }

    @Test
    void emptySpecRoundTrips() {
        VfxSpec empty = VfxSpec.builder().build();
        assertEquals(empty, VfxSpecCodec.read(encode(empty)));
    }

    @Test
    void decodeRejectsAnOversizedEmitterCountBeforeReadingIt() {
        // One past the cap, no payload behind it. (Not Integer.MAX_VALUE: without the cap that
        // becomes an OutOfMemoryError, which JUnit treats as unrecoverable and aborts the whole
        // test JVM instead of reporting one clean red test - seen during F3's break-to-red run.)
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeVarInt(VfxSpec.MAX_EMITTERS + 1);
        DecoderException e = assertThrows(DecoderException.class, () -> VfxSpecCodec.read(buf));
        assertTrue(e.getMessage().contains("emitter"), e.getMessage());
    }

    @Test
    void decodeRejectsOversizedRibbonPointList() {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeVarInt(0); // emitters
        buf.writeVarInt(1); // ribbons
        buf.writeVarInt(VfxSpec.MAX_RIBBON_POINTS + 1);
        DecoderException e = assertThrows(DecoderException.class, () -> VfxSpecCodec.read(buf));
        assertTrue(e.getMessage().contains("ribbon point"), e.getMessage());
    }

    @Test
    void decodeRejectsAnOversizedMeshCountAndUnknownKinds() {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeVarInt(0); // emitters
        buf.writeVarInt(0); // ribbons
        buf.writeVarInt(0); // heat
        buf.writeVarInt(VfxSpec.MAX_MESHES + 1);
        DecoderException e = assertThrows(DecoderException.class, () -> VfxSpecCodec.read(buf));
        assertTrue(e.getMessage().contains("mesh"), e.getMessage());

        FriendlyByteBuf bad = new FriendlyByteBuf(Unpooled.buffer());
        bad.writeVarInt(0);
        bad.writeVarInt(0);
        bad.writeVarInt(0);
        bad.writeVarInt(1);
        bad.writeVarInt(999); // no such mesh kind
        assertThrows(DecoderException.class, () -> VfxSpecCodec.read(bad));
    }

    @Test
    void theOldThreePartConstructorMeansNoMeshesShakesOrDecals() {
        VfxSpec spec = new VfxSpec(List.of(), List.of(), List.of());
        assertTrue(spec.meshes().isEmpty() && spec.shakes().isEmpty() && spec.decals().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> VfxSpec.builder()
                .decal(new Vec3(0, 0, 0), new Vec3(0, 1, 0), 0.5f, DecalKind.SCORCH, VfxSpec.MAX_DECAL_TICKS + 1));
        assertThrows(IllegalArgumentException.class, () -> VfxSpec.builder().shake(new Vec3(0, 0, 0), 2f, 8f));
    }

    @Test
    void decodeRejectsNegativeListCount() {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeVarInt(-5);
        assertThrows(DecoderException.class, () -> VfxSpecCodec.read(buf));
    }

    @Test
    void decodeRejectsNonFiniteFloats() {
        VfxSpec spec = VfxSpec.builder().heat(new Vec3(1, 2, 3), 0.5f).build();
        FriendlyByteBuf buf = encode(spec);
        // Heat intensity is the last float written: overwrite it with NaN.
        buf.setFloat(buf.writerIndex() - 4, Float.NaN);
        assertThrows(DecoderException.class, () -> VfxSpecCodec.read(buf));
    }

    @Test
    void decodeClampsAbsurdParticleCountsAndLifetimes() {
        FriendlyByteBuf buf = encode(VfxSpec.builder()
                .emitter(VfxSpec.Emitter.point(Vec3.ZERO).count(VfxSpec.MAX_BASE_COUNT)
                        .lifetime(VfxSpec.MAX_LIFETIME_TICKS).scale(1f).speed(0f).turbulence(0f)
                        .ramp(VfxRamp.FIRE).emissive(1f))
                .build());
        // Re-encode by hand with values past the caps to simulate a buggy sender.
        FriendlyByteBuf raw = new FriendlyByteBuf(Unpooled.buffer());
        raw.writeVarInt(1);
        raw.writeVarInt(EmitterShape.POINT.wireId());
        for (int i = 0; i < 6; i++) raw.writeDouble(0);
        raw.writeFloat(0f); raw.writeFloat(0f);
        raw.writeResourceLocation(VfxSpec.FLAME_EMBER);
        raw.writeVarInt(1_000_000);      // baseCount
        raw.writeVarInt(1_000_000);      // lifetime
        raw.writeFloat(1f); raw.writeFloat(0f); raw.writeFloat(0f);
        raw.writeVarInt(VfxRamp.FIRE.wireId());
        raw.writeFloat(1f);
        raw.writeVarInt(0); raw.writeVarInt(0);
        VfxSpec decoded = VfxSpecCodec.read(raw);
        assertEquals(VfxSpec.MAX_BASE_COUNT, decoded.emitters().get(0).baseCount());
        assertEquals(VfxSpec.MAX_LIFETIME_TICKS, decoded.emitters().get(0).lifetimeTicks());
        assertEquals(VfxSpecCodec.read(buf), decoded, "hand encoding matches the real wire layout");
    }

    @Test
    void decodeRejectsUnknownShapeAndRampIds() {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeVarInt(1);
        buf.writeVarInt(99); // no such shape
        assertThrows(DecoderException.class, () -> VfxSpecCodec.read(buf));
    }

    @Test
    void specConstructorRejectsTooManyParts() {
        List<VfxSpec.HeatSource> heat = new ArrayList<>();
        for (int i = 0; i <= VfxSpec.MAX_HEAT_SOURCES; i++) heat.add(new VfxSpec.HeatSource(Vec3.ZERO, 0.1f));
        assertThrows(IllegalArgumentException.class, () -> new VfxSpec(List.of(), List.of(), heat));
    }

    // ---- F4: anchor-trail ribbons ------------------------------------------------------------

    @Test
    void anchorTrailRibbonRoundTrips() {
        VfxSpec spec = VfxSpec.builder()
                .ribbon(VfxSpec.Ribbon.anchorTrail(12, 0.3f, 10, VfxRamp.FIRE, 1.1f))
                .ribbon(new VfxSpec.Ribbon(List.of(Vec3.ZERO, new Vec3(1, 0, 0)), 0.2f, 5, VfxRamp.FIRE, 1f))
                .build();
        FriendlyByteBuf buf = encode(spec);
        VfxSpec decoded = VfxSpecCodec.read(buf);
        assertEquals(0, buf.readableBytes());
        assertEquals(spec, decoded);
        assertEquals(12, decoded.ribbons().get(0).anchorTrailTicks());
        assertTrue(decoded.ribbons().get(0).isAnchorTrail());
        assertFalse(decoded.ribbons().get(1).isAnchorTrail());
        assertTrue(decoded.hasAnchorTrail());
        assertFalse(everything().hasAnchorTrail());
    }

    @Test
    void anchorTrailRibbonsCarryNoPointsAndBoundedHistory() {
        assertThrows(IllegalArgumentException.class, () -> new VfxSpec.Ribbon(
                List.of(Vec3.ZERO, Vec3.ZERO), 0.3f, 10, VfxRamp.FIRE, 1f, 5), "a trail's points come from the anchor");
        assertThrows(IllegalArgumentException.class, () ->
                VfxSpec.Ribbon.anchorTrail(VfxSpec.MAX_TRAIL_TICKS + 1, 0.3f, 10, VfxRamp.FIRE, 1f));
        assertThrows(IllegalArgumentException.class, () -> new VfxSpec.Ribbon(
                List.of(), 0.3f, 10, VfxRamp.FIRE, 1f, 0), "an ordinary ribbon still needs 2 points");
    }

    @Test
    void decodeClampsAnAbsurdTrailLength() {
        FriendlyByteBuf raw = new FriendlyByteBuf(Unpooled.buffer());
        raw.writeVarInt(0);                  // emitters
        raw.writeVarInt(1);                  // ribbons
        raw.writeVarInt(0);                  // no points: a trail
        raw.writeFloat(0.3f);
        raw.writeVarInt(10);
        raw.writeVarInt(VfxRamp.FIRE.wireId());
        raw.writeFloat(1f);
        raw.writeVarInt(1_000_000);          // anchorTrailTicks
        raw.writeVarInt(0);                  // heat
        VfxSpec decoded = VfxSpecCodec.read(raw);
        assertEquals(VfxSpec.MAX_TRAIL_TICKS, decoded.ribbons().get(0).anchorTrailTicks());
    }
}
