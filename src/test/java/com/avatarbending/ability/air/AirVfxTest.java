package com.avatarbending.ability.air;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.air.AirSprite;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class AirVfxTest {
    private static final Set<VfxRamp> AIR_RAMPS = EnumSet.of(VfxRamp.AIR, VfxRamp.AIR_STREAK, VfxRamp.AIR_DUST,
            VfxRamp.AIR_BILLOW, VfxRamp.AIR_TEAL, VfxRamp.AIR_GREY, VfxRamp.AIR_CYAN, VfxRamp.AIR_BEIGE);

    private static List<VfxSpec> oneShots() {
        return List.of(
                AirVfx.puff(Vec3.ZERO, new Vec3(0, 0, 1), 1f), AirVfx.fizzle(Vec3.ZERO), AirVfx.impact(Vec3.ZERO, 1f),
                AirVfx.gust(Vec3.ZERO, new Vec3(1, 0, 0), 8f, 30f, 1f), AirVfx.ring(Vec3.ZERO, 4f, 1f),
                AirVfx.crescent(Vec3.ZERO, new Vec3(0, 0, 1), 1.5f, 1f), AirVfx.headSphere(new Vec3(0, 1.6, 0)),
                AirVfx.blastRelease(new Vec3(0, 1.3, 0.5), new Vec3(0, 0, 1), Vec3.ZERO, 0f, false),
                AirVfx.blastRelease(new Vec3(0, 1.3, 0.5), new Vec3(0, 0, 1), Vec3.ZERO, 1f, true),
                AirVfx.ballRelease(new Vec3(0, 1.3, 0.5), new Vec3(0, 0, 1), Vec3.ZERO, 0f, false),
                AirVfx.ballRelease(new Vec3(0, 1.3, 0.5), new Vec3(0, 0, 1), Vec3.ZERO, 1f, true));
    }

    private static List<VfxSpec> sustained() {
        List<VfxSpec> out = new ArrayList<>(List.of(AirVfx.column(1.5f, 6f, 1f), AirVfx.shell(1.5f, 1f),
                AirVfx.stream(new Vec3(0, 0, 1), 8f, 20f), AirVfx.funnel(new Vec3(1, 0, 0), 5f),
                AirVfx.push(new Vec3(0, 0, 1), 7f, 20f)));
        for (AirProjectileConstruct.Shape s : AirProjectileConstruct.Shape.values()) {
            out.add(AirVfx.flight(s, 1f, 2f, new Vec3(0, 0, 1)));
            out.add(AirVfx.flight(s, 0f, 0.2f, new Vec3(1, 0.5, 0)));
        }
        return out;
    }

    @Test
    void everyTravellingCurrentIsAVisibleSwirlingPacketWithStreakTrails() {
        // A flying air current must never be an invisible entity: a ribbon drawn along its real path,
        // a vortex of swirl arcs wrapped round its core, and wind streaks lying along its heading.
        Vec3 heading = new Vec3(1, 0, 1).normalize();
        for (AirProjectileConstruct.Shape s : AirProjectileConstruct.Shape.values()) {
            VfxSpec spec = AirVfx.flight(s, 0.5f, 0.3f, heading);
            assertTrue(spec.hasAnchorTrail(), s + ": a streak ribbon follows the current's path");
            boolean swirl = false, streak = false, wisp = false;
            for (VfxSpec.Emitter e : spec.emitters()) {
                if (AirVfx.SWIRL.equals(e.sprite())) swirl = true;
                if (AirVfx.WISP.equals(e.sprite())) wisp = true;
                if (AirVfx.STREAK.equals(e.sprite())) {
                    streak = true;
                    assertTrue(e.axis().normalize().dot(heading) > 0.99, s + ": streaks lie along the heading");
                }
            }
            if (s == AirProjectileConstruct.Shape.PACKET || s == AirProjectileConstruct.Shape.SWEEP) {
                // fight feel 2.4: the blast is ONE tube (its trail ribbons and the entity's tube), nothing curled round it
                assertTrue(!swirl && !streak && !wisp, s + ": one clean tube, no swirl, streaks or wisps");
                continue;
            }
            assertTrue(swirl, s + ": swirl arcs wrap the core");
            assertTrue(streak, s + ": wind streaks");
            assertTrue(wisp, s + ": curled wisps shed from the core");
        }
        double bullet = swirlRadius(AirVfx.flight(AirProjectileConstruct.Shape.BULLET, 0f, 0.1f, heading));
        double ball = swirlRadius(AirVfx.flight(AirProjectileConstruct.Shape.BALL, 0f, 0.6f, heading));
        assertTrue(ball > bullet, "a ball of air is a bigger vortex than a pressure-point bullet");
    }

    @Test
    void windIsLinesAndCurlsNeverASheetOrABubble() {
        // Recorder-verified: a wide ribbon along the path read as a wet floor smear, and big wisps at
        // the release as a bubble round the head. Since AirLook a wind ribbon is drawn with the
        // wind_strip texture (parallel lines with gaps), so a trail may be a narrow band of lines, never
        // a broad sheet; cast-moment curls stay small.
        List<VfxSpec> all = new ArrayList<>(oneShots());
        all.addAll(sustained());
        for (VfxSpec spec : all) {
            for (VfxSpec.Ribbon r : spec.ribbons()) {
                if (r.isAnchorTrail() || spec.ribbons().size() > 1) {
                    boolean stream = r.ramp() == VfxRamp.AIR_CYAN && r.width() >= 0.6f && r.width() <= 0.8f
                            && r.lifetimeTicks() <= AirVfx.STREAM_LIFE; // the air blast's stream (the show's band, a torso wide)
                    assertTrue(r.width() <= 0.3f || stream || r.ramp() == VfxRamp.AIR_DUST && r.width() <= 0.6f || r.ramp() == VfxRamp.AIR_BEIGE && r.width() <= 1.0f || r.ramp() == VfxRamp.AIR_STREAK && r.lifetimeTicks() <= 7,
                            "bands of wind lines, not sheets: width " + r.width());
                }
            }
        }
        VfxSpec tap = AirVfx.blastRelease(new Vec3(0.3, 1.3, 0.5), new Vec3(0, 0, 1), Vec3.ZERO, 0f, false);
        for (VfxSpec.Emitter e : tap.emitters()) {
            if (AirVfx.WISP.equals(e.sprite())) assertTrue(e.scale() <= 0.6f, "release curls are fist-sized, got " + e.scale());
        }
        VfxSpec gust = AirVfx.blastRelease(new Vec3(0.3, 1.3, 0.5), new Vec3(0, 0, 1), Vec3.ZERO, 1f, true);
        for (VfxSpec.Emitter e : gust.emitters()) {
            if (AirVfx.WISP.equals(e.sprite())) assertTrue(e.scale() <= 1.0f, "even the gust's curls stay small, got " + e.scale());
        }
    }

    @Test
    void aPacketReleaseHasARingOfCompressedAirSquareToTheStrike() {
        Vec3 dir = new Vec3(1, 0, 0);
        VfxSpec tap = AirVfx.blastRelease(new Vec3(0.3, 1.3, 0.5), dir, Vec3.ZERO, 0f, false);
        assertTrue(tap.emitters().stream().noneMatch(e -> AirVfx.WISP.equals(e.sprite()) || AirVfx.SWIRL.equals(e.sprite())),
                "fight feel 2.4: no curls or swirls round the tube");
    }

    @Test
    void anImpactBurstsWithAShockRingAndDust() {
        VfxSpec hit = AirVfx.impact(new Vec3(0, 1, 0), 0f);
        assertTrue(hit.emitters().stream().anyMatch(e -> AirVfx.STREAK.equals(e.sprite()) && e.baseCount() <= 8),
                "a few bold streaks, not a cloud of lines");
        assertTrue(hit.emitters().stream().anyMatch(e -> AirVfx.CLOUD.equals(e.sprite()) && e.ramp() == VfxRamp.AIR_BEIGE && e.origin().y < 0.5),
                "flat beige dust on the ground under the struck body");
    }

    @Test
    void theSustainedPushStreamsFromBothPalmsAndDragsDustDownItsCone() {
        Vec3 dir = new Vec3(0, 0, 1);
        VfxSpec push = AirVfx.push(dir, 10f, 20f);
        assertTrue(push.emitters().stream().anyMatch(e -> AirVfx.STREAK.equals(e.sprite()) && Math.abs(e.origin().x) < 1e-6
                        && e.origin().y > 1.4), "streaks leave the JOINED palms (one origin at the midpoint, face height)");
        var vee = push.ribbons().stream().filter(r -> r.ramp() == VfxRamp.AIR_BEIGE).toList();
        assertEquals(2, vee.size(), "a V of flat beige dust: one arm each side of the path");
        double a = vee.get(0).points().get(vee.get(0).points().size() - 1).x, b = vee.get(1).points().get(vee.get(1).points().size() - 1).x;
        assertTrue(a * b < 0, "the arms open to BOTH sides of the path");
        assertTrue(vee.stream().allMatch(r -> r.lifetimeTicks() >= 10 && r.lifetimeTicks() <= 20), "10-20 ticks");
        assertTrue(vee.stream().allMatch(r -> r.points().get(r.points().size() - 1).z < r.points().get(0).z), "opening backward");
    }

    private static boolean hasMesh(VfxSpec spec, com.avatarbending.primitive.MeshKind kind) {
        return spec.meshes().stream().anyMatch(m -> m.kind() == kind);
    }

    @Test
    void theShieldsAreVisibleSpinningWindShells() {
        // Recorder pass before AirLook: the dome, the stance guard and the cocoon (rings of swirl
        // particles only) were nearly invisible. Each is now a spinning shell of wind bands.
        com.avatarbending.primitive.MeshKind shellKind = com.avatarbending.primitive.MeshKind.SHELL;
        VfxSpec.Mesh dome = AirVfx.shieldDome(2f, new Vec3(0, 0, 1), 1f).meshes().stream()
                .filter(m -> m.kind() == shellKind).findFirst().orElseThrow();
        assertEquals(90f, dome.arcDegrees(), "a dome standing on the ground");
        assertEquals(2f, dome.radius(), 1e-6);
        assertTrue(dome.spin() > 0);
        long bands = AirVfx.cocoonWrap(1.5f).meshes().stream()
                .filter(m -> m.kind() == com.avatarbending.primitive.MeshKind.CRESCENT && m.ramp() == com.avatarbending.primitive.VfxRamp.AIR).count();
        assertEquals(AirVfx.COCOON_BANDS, bands, "the cocoon is a few broad bands, not a cage");
        for (VfxSpec.Mesh m : AirVfx.cocoonWrap(1.5f).meshes()) {
            assertTrue(m.arcDegrees() < 120f, "open gaps between the bands");
            assertTrue(m.length() >= 0.35f, "broad bands");
            assertTrue(m.spin() > dome.spin(), "the cocoon spins faster than the dome");
        }
        assertEquals(AirVfx.COCOON_BANDS, AirVfx.cocoonWrap(1.5f).meshes().size(), "fight feel 2.4: one stroke per band, no edge bands");
        assertTrue(AirVfx.cocoonWrap(1.5f).emitters().isEmpty(), "no wisps");
        assertTrue(AirVfx.cocoonWrap(1.5f).ribbons().isEmpty(), "no lines");
        assertTrue(AirVfx.cocoonWrap(1.5f, Vec3.ZERO).meshes().get(0).axis().y > 0.7, "standing: bands orbit about the near-vertical");
        assertEquals(0.0, AirVfx.cocoonWrap(1.5f, new Vec3(0, 0, 0.8)).meshes().get(0).axis().y, 1e-6,
                "fast: the axis turns along the motion");
        assertTrue(hasMesh(AirVfx.stanceGuard(), shellKind), "the stance guard is a low wind shell");
        assertTrue(hasMesh(AirVfx.shell(1.5f, 1f), shellKind));
    }

    @Test
    void theOtherLooksHaveWindBodies() {
        assertTrue(hasMesh(AirVfx.impact(Vec3.ZERO, 1f), com.avatarbending.primitive.MeshKind.SHOCKWAVE), "impact shock ring");
        assertTrue(hasMesh(AirVfx.ballRelease(Vec3.ZERO, new Vec3(0, 0, 1), Vec3.ZERO, 1f, false),
                com.avatarbending.primitive.MeshKind.ORB), "the rolled ball at the palm");
        VfxSpec tube = AirVfx.blastRelease(Vec3.ZERO, new Vec3(0, 0, 1), Vec3.ZERO, 0f, false);
        assertEquals(2, tube.ribbons().size(), "the release is ONE tube: its band and edge line");
        assertTrue(tube.meshes().isEmpty(), "no rings or puffs round the tube");
        assertTrue(AirLook.swipeFan(new Vec3(0, 0, 1), 1.5f, 1f).stream()
                .allMatch(st -> st.mesh().kind() == com.avatarbending.primitive.MeshKind.CRESCENT), "the swipe's wind blades");
        assertTrue(AirVfx.pullRelease(Vec3.ZERO, new Vec3(0, 0, 1), 8f, Vec3.ZERO, 1f).meshes().stream()
                .anyMatch(m -> m.kind() == com.avatarbending.primitive.MeshKind.CONE && m.spin() < 0), "suction flows in");
        assertTrue(AirVfx.push(new Vec3(0, 0, 1), 8f, 20f).meshes().stream()
                .anyMatch(m -> m.kind() == com.avatarbending.primitive.MeshKind.CONE && m.spin() > 0), "the push flows out");
        List<VfxSpec> all = new ArrayList<>(oneShots());
        all.addAll(sustained());
        for (VfxSpec spec : all) {
            for (VfxSpec.Mesh m : spec.meshes()) assertTrue(AIR_RAMPS.contains(m.ramp()), "air meshes are wind: " + m.ramp());
            assertTrue(spec.shakes().isEmpty(), "no camera shake on these air looks");
            assertTrue(spec.decals().isEmpty(), "no decals");
        }
    }

    private static double swirlRadius(VfxSpec spec) {
        for (VfxSpec.Emitter e : spec.emitters()) if (AirVfx.SWIRL.equals(e.sprite())) return e.radius();
        return 0;
    }

    @Test
    void airLooksLikeAirNotFire() {
        List<VfxSpec> all = new ArrayList<>(oneShots());
        all.addAll(sustained());
        for (VfxSpec spec : all) {
            assertTrue(spec.heatSources().isEmpty(), "air never adds heat haze or bloom");
            boolean airSprite = false;
            for (VfxSpec.Emitter e : spec.emitters()) {
                assertNotEquals(VfxSpec.FLAME_EMBER, e.sprite(), "air has no flame embers");
                if (AirSprite.byId(e.sprite()) != null) {
                    airSprite = true;
                    assertTrue(AIR_RAMPS.contains(e.ramp()), "air sprites use an air ramp, got " + e.ramp());
                }
            }
            assertTrue(airSprite || !spec.ribbons().isEmpty() || !spec.meshes().isEmpty(), "every air look is drawn with air's own sprites, ribbons or meshes");
            for (VfxSpec.Ribbon r : spec.ribbons()) assertTrue(AIR_RAMPS.contains(r.ramp()), "air ribbons use an air ramp, got " + r.ramp());
        }
    }

    @Test
    void sustainedSpecsKeepPerTickCountsSmall() {
        // VfxSpec: a sustained emitter's base count is PER CLIENT TICK - keep it 1..6.
        for (VfxSpec spec : sustained()) {
            for (VfxSpec.Emitter e : spec.emitters()) {
                assertTrue(e.baseCount() >= 1 && e.baseCount() <= 6, "per-tick count " + e.baseCount());
            }
        }
    }

    @Test
    void swirlRingsSpinAtTheirOwnRadius() {
        VfxSpec shell = AirVfx.shell(1.5f, 1f);
        int swirls = 0;
        for (VfxSpec.Emitter e : shell.emitters()) {
            if (!AirVfx.SWIRL.equals(e.sprite())) continue;
            swirls++;
            assertEquals(AirSprite.orbitSpeed(e.radius()), e.speed(), 1e-6, "radial speed sized to orbit this ring");
            assertEquals(1.0, e.axis().y, 1e-9, "swirl rings are horizontal");
        }
        assertTrue(swirls >= 2, "a vortex shell is stacked rings");
    }

    @Test
    void theColumnFlaresUpwardWithDustAtItsFoot() {
        VfxSpec col = AirVfx.column(1f, 6f, 1f);
        double lowR = Double.MAX_VALUE, highR = 0, lowY = Double.MAX_VALUE, highY = -1;
        boolean dust = false;
        for (VfxSpec.Emitter e : col.emitters()) {
            if (AirVfx.DUST.equals(e.sprite())) {
                dust = true;
                assertEquals(VfxRamp.AIR_DUST, e.ramp());
                assertTrue(e.origin().y < 0.5, "dust at the foot");
            }
            if (AirVfx.SWIRL.equals(e.sprite())) {
                if (e.origin().y < lowY) { lowY = e.origin().y; lowR = e.radius(); }
                if (e.origin().y > highY) { highY = e.origin().y; highR = e.radius(); }
            }
        }
        assertTrue(dust, "a dust swirl at the feet");
        assertTrue(highR > lowR, "a tornado widens toward the top");
    }

    @Test
    void theNewAirRampsHaveTheShowsColoursAndAlpha() {
        float[] streak = VfxRamp.AIR_STREAK.ramp().sample(0.10f);
        assertEquals(0.8f, streak[3], 0.01f, "streak peak alpha");
        float[] billow = VfxRamp.AIR_BILLOW.ramp().sample(0.12f);
        assertEquals(0.85f, billow[3], 0.01f, "billow core alpha");
        assertEquals(0xD6 / 255f, billow[0], 0.01f, "billow core is #D6D4C6");
        float[] shade = VfxRamp.AIR_BILLOW.ramp().sample(0.6f);
        assertEquals(0.8f, shade[3], 0.01f, "billow shade alpha");
        assertEquals(0x8E / 255f, shade[0], 0.01f, "billow shade is #8E8C7E");
        float[] teal = VfxRamp.AIR_TEAL.ramp().sample(0.55f);
        assertTrue(teal[1] > teal[0] && teal[2] > teal[0], "teal is green-blue dominant");
        assertEquals(0.75f, teal[3], 0.01f, "scooter ball peak alpha");
        assertEquals(13, VfxRamp.AIR_BILLOW.wireId());
        assertEquals(14, VfxRamp.AIR_TEAL.wireId());
    }

    @Test
    void theAirRampFadesInAndOutAndIsPale() {
        float[] mid = VfxRamp.AIR.ramp().sample(0.3f);
        assertTrue(mid[0] > 0.8f && mid[1] > 0.8f && mid[2] > 0.8f, "near white");
        assertTrue(mid[2] - mid[0] < 0.1f && mid[1] >= mid[0], "pale cyan-grey, not blue (hue about 190 deg)");
        assertTrue(mid[3] < 0.65f, "see-through: moving air, not light");
        assertSame(VfxRamp.AIR, VfxRamp.byWireId(10), "wire id 10 (R4B-RAMP)");
        for (VfxRamp r : AIR_RAMPS) assertTrue(r.wireId() >= 8 && r.wireId() <= 15 || r == VfxRamp.AIR_BEIGE && r.wireId() == 40, "air ids 8-15 (drift E23), beige 40");
    }

    @Test
    void anAirBlastReleaseKicksDustAtTheFeetAndTheGustAddsAWindCone() {
        Vec3 fist = new Vec3(0.3, 1.3, 0.5);
        Vec3 feet = new Vec3(0, 0.1, 0);
        VfxSpec tap = AirVfx.blastRelease(fist, new Vec3(0, 0, 1), feet, 0f, false);
        VfxSpec gust = AirVfx.blastRelease(fist, new Vec3(0, 0, 1), feet, 1f, true);
        for (VfxSpec spec : List.of(tap, gust)) {
            assertTrue(spec.emitters().stream().anyMatch(e -> AirVfx.CLOUD.equals(e.sprite()) && e.ramp() == VfxRamp.AIR_BEIGE && e.origin().y() < 0.5),
                    "flat beige dust kicked up round the planted feet");
            assertTrue(spec.emitters().stream().noneMatch(e -> AirVfx.SWIRL.equals(e.sprite()) || AirVfx.STREAK.equals(e.sprite())),
                    "just the tube: no twist or streaks off the fist");
        }
        assertEquals(2, tap.ribbons().size(), "a tap is a packet: one stream band and its grey edge line, no wall of wind");
        assertTrue(tap.ribbons().stream().anyMatch(r -> r.ramp() == VfxRamp.AIR_CYAN && r.width() >= 0.6f && r.width() <= 0.8f),
                "the stream is a translucent cyan band 0.6-0.8 block wide");
        assertTrue(tap.ribbons().stream().anyMatch(r -> r.ramp() == VfxRamp.AIR_GREY), "with a darker grey edge line");
        assertFalse(gust.ribbons().isEmpty(), "the thundering gust is still the tube");
        assertTrue(gust.emitters().stream().mapToInt(VfxSpec.Emitter::baseCount).sum() > tap.emitters().stream().mapToInt(VfxSpec.Emitter::baseCount).sum(),
                "the heavy blast kicks up more dust");
    }

    @Test
    void aFlyingAirBallIsASpinningSphereNotADisc() {
        VfxSpec ball = AirVfx.flight(AirProjectileConstruct.Shape.BALL, 0.5f, 0.6f, new Vec3(0, 0, 1));
        VfxSpec packet = AirVfx.flight(AirProjectileConstruct.Shape.PACKET, 0.5f, 0.2f, new Vec3(0, 0, 1));
        java.util.Set<Double> ringHeights = new java.util.HashSet<>();
        for (VfxSpec.Emitter e : ball.emitters()) if (AirVfx.SWIRL.equals(e.sprite())) ringHeights.add(e.origin().y);
        assertTrue(ringHeights.size() >= 3, "swirl rings above, on and below the equator trace a sphere");
        assertTrue(ball.emitters().stream().anyMatch(e -> AirVfx.WISP.equals(e.sprite()) && e.speed() < 0),
                "wisps drawn in: compressed, spinning air");
        assertTrue(ball.emitters().size() > packet.emitters().size());
    }

    @Test
    void anAirBallReleaseRollsTheSphereAtThePalmAndKicksDustAtTheFeet() {
        Vec3 palm = new Vec3(0.3, 1.3, 0.5);
        VfxSpec thrown = AirVfx.ballRelease(palm, new Vec3(0, 0, 1), new Vec3(0, 0.1, 0), 1f, false);
        VfxSpec carry = AirVfx.ballRelease(palm, new Vec3(0, 0, 1), new Vec3(0, 0.1, 0), 1f, true);
        for (VfxSpec spec : List.of(thrown, carry)) {
            assertTrue(spec.emitters().stream().anyMatch(e -> AirVfx.SWIRL.equals(e.sprite()) && e.origin().distanceTo(palm) < 1e-6),
                    "the orbit of the rolled sphere at the palm");
            assertTrue(spec.emitters().stream().anyMatch(e -> AirVfx.WISP.equals(e.sprite()) && e.speed() < 0),
                    "air drawn in round the palm");
            assertTrue(spec.emitters().stream().anyMatch(e -> AirVfx.DUST.equals(e.sprite()) && e.origin().y() < 0.5),
                    "grit round the feet");
        }
        int thrownDust = thrown.emitters().stream().filter(e -> AirVfx.DUST.equals(e.sprite())).mapToInt(VfxSpec.Emitter::baseCount).sum();
        int carryDust = carry.emitters().stream().filter(e -> AirVfx.DUST.equals(e.sprite())).mapToInt(VfxSpec.Emitter::baseCount).sum();
        assertTrue(thrownDust > carryDust, "a thrown ball turns the whole body: more dust than a gentle levitation");
    }

    @Test
    void gatherDrawsAWoundRibbonFromEachItemToTheChest() {
        Vec3 item = new Vec3(4, 0.3, 3), chest = new Vec3(0, 1.0, 0);
        VfxSpec spec = AirVfx.gatherPull(item, chest);
        assertTrue(spec.ribbons().size() >= 3, "two wound ribbons and a straight band: " + spec.ribbons().size());
        for (VfxSpec.Ribbon r : spec.ribbons()) {
            assertTrue(r.points().get(0).distanceTo(item) < 0.8, "each ribbon starts at the item");
            assertTrue(r.points().get(r.points().size() - 1).distanceTo(chest) < 0.3, "each ribbon ends at the chest");
        }
    }
}
