package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.network.VfxSpecCodec;
import com.avatarbending.primitive.VfxRamp;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The look of Lightning as data (Fire spec ability 13). Everything is the blue-white LIGHTNING ramp
 * (Master tier is the only tier that can cast it); the flight and the stance are ANCHORED effects
 * (offsets from the entity), the cast, impact, fizzle and absorb are one-shot world-space plays.
 */
class LightningVfxTest {

    private static final Vec3 AT = new Vec3(10.5, 65.0, -3.5);
    private static final Vec3 LOOK = new Vec3(0, 0, 1);

    private static List<VfxSpec> everySpec() {
        return List.of(
                LightningVfx.cast(AT, LOOK, 0.5f), LightningVfx.flight(0.5f), LightningVfx.impact(AT, 0.5f),
                LightningVfx.fizzle(AT, 0.5f), LightningVfx.stance(), LightningVfx.stanceCast(AT),
                LightningVfx.absorb(AT, 0f, LOOK, LOOK));
    }

    @Test
    void everyPartOfEveryEffectUsesTheLightningRamp() {
        for (VfxSpec spec : everySpec()) {
            assertFalse(spec.emitters().isEmpty() && spec.ribbons().isEmpty());
            FireVfxAssert.followsRamp(spec, VfxRamp.LIGHTNING);
            spec.ribbons().forEach(r -> assertEquals(VfxRamp.LIGHTNING, r.ramp()));
        }
    }

    @Test
    void flightIsAnAnchoredEffectWithATrailRibbonAndEverythingRelativeToTheBolt() {
        VfxSpec spec = LightningVfx.flight(0.5f);
        assertTrue(spec.hasAnchorTrail(), "the trail follows the bolt's real path");
        assertEquals(1, spec.ribbons().size());
        spec.emitters().forEach(e -> assertEquals(Vec3.ZERO, e.origin(), "anchor-relative"));
        assertEquals(Vec3.ZERO, spec.heatSources().get(0).position());
        for (VfxSpec.Emitter e : spec.emitters()) {
            assertTrue(e.baseCount() >= 1 && e.baseCount() <= 8, "per-client-tick base count " + e.baseCount());
        }
    }

    @Test
    void theOneShotEffectsHaveNoAnchorTrailBecauseAOneShotHasNoAnchor() {
        for (VfxSpec spec : List.of(LightningVfx.cast(AT, LOOK, 1f), LightningVfx.impact(AT, 1f),
                LightningVfx.fizzle(AT, 1f), LightningVfx.stanceCast(AT), LightningVfx.absorb(AT, 0f, LOOK, LOOK))) {
            assertFalse(spec.hasAnchorTrail());
        }
    }

    @Test
    void theImpactStrokeFallsFromTheSkyAndLandsExactlyOnTheStrikePoint() {
        VfxSpec spec = LightningVfx.impact(AT, 0.5f);
        List<Vec3> main = spec.ribbons().get(0).points();
        assertEquals(AT, main.get(main.size() - 1), "the stroke must end exactly on the strike point");
        assertTrue(main.get(0).y >= AT.y + LightningVfx.SKY_HEIGHT - 1e-9, "and start high in the sky");
        assertTrue(main.size() <= VfxSpec.MAX_RIBBON_POINTS);
        assertEquals(3, spec.ribbons().size(), "the main stroke and two forks");
        assertTrue(spec.ribbons().get(0).width() > spec.ribbons().get(1).width(), "forks are thinner");
        assertFalse(spec.heatSources().isEmpty(), "a flash of heat/bloom");
        assertEquals(AT, spec.heatSources().get(0).position());
    }

    @Test
    void theImpactAtTheEndOfAChannelHasNoStrokeFromTheSky() {
        VfxSpec spec = LightningVfx.impactAtEnd(AT, 0.5f);
        assertTrue(spec.ribbons().isEmpty(), "no sky stroke or forks");
        assertTrue(spec.meshes().stream().noneMatch(m -> m.kind() == com.avatarbending.primitive.MeshKind.BOLT));
        assertFalse(spec.heatSources().isEmpty());
        VfxSpec ch = LightningVfx.channel(AT, AT.add(0, 0, 20), 0.5f);
        assertEquals(20f, ch.meshes().get(0).length(), 1e-4);
        assertTrue(ch.meshes().get(0).lifetimeTicks() >= 24);
    }

    @Test
    void theSameStrikeAlwaysDrawsTheSameBoltSoEveryViewerSeesOneShape() {
        assertEquals(LightningVfx.impact(AT, 0.7f).ribbons().get(0).points(),
                LightningVfx.impact(AT, 0.7f).ribbons().get(0).points());
        assertNotEquals(LightningVfx.impact(AT, 0.7f).ribbons().get(0).points(),
                LightningVfx.impact(AT.add(1, 0, 0), 0.7f).ribbons().get(0).points());
    }

    @Test
    void aStrongerBoltIsWiderAndBrighter() {
        VfxSpec tap = LightningVfx.impact(AT, 0f), full = LightningVfx.impact(AT, 1f);
        assertTrue(full.ribbons().get(0).width() > tap.ribbons().get(0).width());
        assertTrue(full.heatSources().get(0).intensity() > tap.heatSources().get(0).intensity());
        assertTrue(LightningVfx.flight(1f).ribbons().get(0).width() > LightningVfx.flight(0f).ribbons().get(0).width());
    }

    @Test
    void powerIsClampedAndNaNIsATap() {
        assertEquals(LightningVfx.impact(AT, 1f).ribbons().get(0).width(), LightningVfx.impact(AT, 9f).ribbons().get(0).width());
        assertEquals(LightningVfx.impact(AT, 0f).ribbons().get(0).width(),
                LightningVfx.impact(AT, Float.NaN).ribbons().get(0).width());
        assertDoesNotThrow(() -> LightningVfx.cast(AT, Vec3.ZERO, Float.NaN), "a zero look is tolerated");
    }

    @Test
    void theStanceIsAnAnchoredRingAroundTheTorsoNotAWorldPosition() {
        VfxSpec spec = LightningVfx.stance();
        assertFalse(spec.hasAnchorTrail(), "an anchored effect may have a trail but the stance needs none");
        spec.emitters().forEach(e -> assertTrue(Math.abs(e.origin().x) < 1e-9 && Math.abs(e.origin().z) < 1e-9
                && e.origin().y > 0.5 && e.origin().y < 1.6, "offset " + e.origin() + " is at the torso"));
    }

    @Test
    void everySpecSurvivesTheWireCodec() {
        for (VfxSpec spec : everySpec()) {
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            VfxSpecCodec.write(buf, spec);
            VfxSpec decoded = VfxSpecCodec.read(buf);
            assertEquals(0, buf.readableBytes());
            assertEquals(spec.emitters().size(), decoded.emitters().size());
            assertEquals(spec.ribbons().size(), decoded.ribbons().size());
            assertEquals(spec.heatSources(), decoded.heatSources());
        }
    }

    @Test
    void theAbsorbDrawsTheIncomingAndOutgoingStrokesAtTheFingertipsAndStaysSmall() {
        Vec3 feet = new Vec3(4.5, 65.0, 2.5);
        VfxSpec spec = LightningVfx.absorb(feet, 0f, new Vec3(-1, 0, -1), new Vec3(0, 0, 1));
        double[][] body = LightningCurve.bodyPath();
        assertEquals(2, spec.ribbons().size(), "incoming stroke and outgoing stroke only (the arc is arcHead's)");
        double[] in = LightningCurve.toWorld(body[0], feet.x, feet.y, feet.z, 0f);
        Vec3 tipIn = new Vec3(in[0], in[1], in[2]);
        VfxSpec.Ribbon incoming = spec.ribbons().get(0);
        assertEquals(0.0, incoming.points().get(incoming.points().size() - 1).distanceTo(tipIn), 1e-6);
        assertTrue(incoming.points().get(0).distanceTo(tipIn) > 5.0, "the incoming stroke is long enough to see");
        assertTrue(incoming.points().get(0).x > tipIn.x && incoming.points().get(0).z > tipIn.z,
                "it comes from where the bolt came from (behind its direction of travel)");
        double[] o = LightningCurve.toWorld(body[body.length - 1], feet.x, feet.y, feet.z, 0f);
        VfxSpec.Ribbon outgoing = spec.ribbons().get(1);
        assertEquals(0.0, outgoing.points().get(0).distanceTo(new Vec3(o[0], o[1], o[2])), 1e-6);
        assertTrue(outgoing.points().get(outgoing.points().size() - 1).z > o[2] + 4.0, "and leaves forward");
    }

    @Test
    void theArcHeadTravelsFromTheInFingertipsThroughTheStomachToTheOutFingertips() {
        Vec3 feet = new Vec3(4.5, 65.0, 2.5);
        double[][] body = LightningCurve.bodyPath();
        Vec3 first = null, last = null;
        double lowest = Double.MAX_VALUE;
        int n = LightningCurve.ARC_TICKS;
        for (int k = 0; k < n; k++) {
            VfxSpec s = LightningVfx.arcHead(feet, 0f, (k + 1) / (double) n, k);
            assertEquals(1, s.ribbons().size(), "one short trail, never the whole torso");
            assertTrue(s.ribbons().get(0).width() <= 0.1f, "thin");
            List<Vec3> pts = s.ribbons().get(0).points();
            Vec3 head = pts.get(pts.size() - 1);
            if (first == null) first = head;
            last = head;
            lowest = Math.min(lowest, head.y);
        }
        double[] o = LightningCurve.toWorld(body[body.length - 1], feet.x, feet.y, feet.z, 0f);
        double[] i0 = LightningCurve.toWorld(body[0], feet.x, feet.y, feet.z, 0f);
        assertEquals(0.0, last.distanceTo(new Vec3(o[0], o[1], o[2])), 1e-6, "ends at the out-hand's fingertips");
        assertTrue(first.distanceTo(new Vec3(i0[0], i0[1], i0[2])) < 1.0, "starts near the in-hand's fingertips");
        assertTrue(lowest < feet.y + 1.1, "passes through the stomach");
    }

    @Test
    void pathPointWalksTheBodyPathByArcLength() {
        double[][] body = LightningCurve.bodyPath();
        assertArrayEquals(body[0], LightningCurve.pathPoint(body, 0.0), 1e-9);
        assertArrayEquals(body[body.length - 1], LightningCurve.pathPoint(body, 1.0), 1e-9);
        double[] mid = LightningCurve.pathPoint(body, 0.5);
        assertTrue(Math.abs(mid[0]) < 0.05, "half way along a symmetric path is on the centre line");
    }
}
