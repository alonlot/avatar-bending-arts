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
                LightningVfx.absorb(AT, 0f, LOOK));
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
                LightningVfx.fizzle(AT, 1f), LightningVfx.stanceCast(AT), LightningVfx.absorb(AT, 0f, LOOK))) {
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
    void theAbsorbDrawsOnlyTheIncomingStrokeAtTheCatchingFingertipsAndStaysSmall() {
        Vec3 feet = new Vec3(4.5, 65.0, 2.5);
        VfxSpec spec = LightningVfx.absorb(feet, 0f, new Vec3(-1, 0, -1));
        assertEquals(1, spec.ribbons().size(), "only the incoming stroke: the out-bolt leaves later");
        double[] in = LightningCurve.toWorld(LightningCurve.redirectPath(0)[0], feet.x, feet.y, feet.z, 0f);
        Vec3 tipIn = new Vec3(in[0], in[1], in[2]);
        VfxSpec.Ribbon incoming = spec.ribbons().get(0);
        assertEquals(0.0, incoming.points().get(incoming.points().size() - 1).distanceTo(tipIn), 1e-6);
        assertEquals(0.0, LightningVfx.catchTip(feet, 0f).distanceTo(tipIn), 1e-9);
        assertTrue(incoming.points().get(0).distanceTo(tipIn) > 5.0, "the incoming stroke is long enough to see");
        assertTrue(incoming.points().get(0).x > tipIn.x && incoming.points().get(0).z > tipIn.z,
                "it comes from where the bolt came from (behind its direction of travel)");
        assertTrue(tipIn.x < feet.x - 0.8, "the catch arm is out to the caster's right side (x < feet at yaw 0)");
    }

    @Test
    void theArcRunsFromTheCatchFingertipsThroughTheStomachToTheOutFingertipsAndIsThick() {
        Vec3 feet = new Vec3(4.5, 65.0, 2.5);
        Vec3 head = null;
        double lowest = Double.MAX_VALUE;
        for (int k = 0; k < LightningCurve.ARC_TICKS; k++) {
            VfxSpec s = LightningVfx.arcHead(feet, 0f, k);
            assertEquals(2, s.ribbons().size(), "a bright core and a wider glow");
            assertTrue(s.ribbons().get(0).width() >= 0.15f, "thick enough to read at recorder distance");
            List<Vec3> pts = s.ribbons().get(0).points();
            assertEquals(0.0, pts.get(0).distanceTo(world(LightningCurve.redirectPath(k)[0], feet)), 1e-6,
                    "the arc always starts at the catching fingertips as the arm moves");
            head = pts.get(pts.size() - 1);
            for (Vec3 p : pts) lowest = Math.min(lowest, p.y);
        }
        Vec3 outTip = world(LightningCurve.redirectPath(LightningCurve.ARC_TICKS - 1)[8], feet);
        assertEquals(0.0, head.distanceTo(outTip), 1e-6, "by the last tick the whole path is lit to the out-hand's fingertips");
        assertTrue(lowest < feet.y + 1.0, "it passes through the stomach");
    }

    @Test
    void theOutBoltLeavesFromTheOutHandsFingertipsOnTheLungePose() {
        Vec3 feet = new Vec3(0, 64, 0);
        Vec3 tip = LightningVfx.outTip(feet, 0f);
        assertTrue(tip.x > 0.2 && tip.z > 0.6, "left of centre, reaching out in front: " + tip);
        assertEquals(1.38, tip.y - feet.y, 0.15, "at shoulder height");
        assertFalse(LightningVfx.release(tip, LOOK).meshes().isEmpty(), "a flash at the fingers");
    }

    private static Vec3 world(double[] local, Vec3 feet) {
        double[] w = LightningCurve.toWorld(local, feet.x, feet.y, feet.z, 0f);
        return new Vec3(w[0], w[1], w[2]);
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
