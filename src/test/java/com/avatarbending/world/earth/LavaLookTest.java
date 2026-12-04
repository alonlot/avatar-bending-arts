package com.avatarbending.world.earth;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.network.VfxSpecCodec;
import com.avatarbending.primitive.DecalKind;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.VfxSprite;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Lavabending's look on the VFX toolkit, checked as data: the ramps, the beats, the anchored looks and the caps. */
class LavaLookTest {
    private static final Vec3 FEET = new Vec3(0, 64, 0);
    private static final Vec3 PALM = new Vec3(0, 65, 0.55);
    private static final Vec3 AT = new Vec3(3, 64, -2);
    private static final Set<VfxRamp> ALLOWED = EnumSet.of(VfxRamp.LAVA, VfxRamp.LAVA_CRUST, VfxRamp.SMOKE,
            VfxRamp.VAPOR, VfxRamp.EARTH_STONE, VfxRamp.EARTH_DARK);

    /** Every part of a lava spec is lava, its crust, smoke, steam or earth grit: nothing leaks into fire's orange. */
    private static void staysInTheLavaPalette(VfxSpec spec) {
        spec.emitters().forEach(e -> assertTrue(ALLOWED.contains(e.ramp()), "emitter " + e.sprite() + " " + e.ramp()));
        spec.meshes().forEach(m -> assertTrue(ALLOWED.contains(m.ramp()), "mesh " + m.kind() + " " + m.ramp()));
        spec.ribbons().forEach(r -> assertTrue(ALLOWED.contains(r.ramp()), "ribbon " + r.ramp()));
    }

    private static boolean hasSprite(VfxSpec spec, VfxSprite s) {
        return spec.emitters().stream().anyMatch(e -> e.sprite().equals(s.id()));
    }

    /** Held (anchored) emitters count per client tick: they stay small. */
    private static void heldEmittersAreSmall(VfxSpec spec) {
        spec.emitters().forEach(e -> assertTrue(e.baseCount() >= 1 && e.baseCount() <= 6, "held count " + e.baseCount()));
    }

    // ---------------------------------------------------------------- ramps

    @Test
    void lavaRampsHaveNewWireIdsAfterTheHighestOldOne() {
        assertEquals(28, VfxRamp.LAVA.wireId());
        assertEquals(29, VfxRamp.LAVA_CRUST.wireId());
        for (VfxRamp r : VfxRamp.values()) {
            // ids 30+ are exceptions: water fog and sheet (30, 31), energy orange (32, 33), air sand, lens, beige, combustion
            if (r != VfxRamp.LAVA && r != VfxRamp.LAVA_CRUST && r != VfxRamp.VAPOR_FOG && r != VfxRamp.WATER_SHEET && r != VfxRamp.ENERGY_ORANGE_BODY && r != VfxRamp.ENERGY_ORANGE_CORE && r != VfxRamp.AIR_SAND && r != VfxRamp.AIR_LENS && r != VfxRamp.AIR_BEIGE && r != VfxRamp.COMBUSTION_BLAST && r != VfxRamp.COMBUSTION_CORE) assertTrue(r.wireId() < 28, r + " id " + r.wireId());
        }
        assertSame(VfxRamp.LAVA, VfxRamp.byWireId(28));
        assertSame(VfxRamp.LAVA_CRUST, VfxRamp.byWireId(29));
    }

    @Test
    void lavaIsAYellowWhiteHeartDeepOrangeBodyAndDarkRedRim() {
        float[] heart = VfxRamp.LAVA.ramp().sample(0.12f);
        assertTrue(heart[0] > 0.95f && heart[1] > 0.85f && heart[2] > 0.4f, "yellow-white heart");
        float[] body = VfxRamp.LAVA.ramp().sample(0.5f);
        assertTrue(body[0] > 0.9f && body[1] > 0.25f && body[1] < 0.5f && body[2] < 0.1f, "deep orange body");
        float[] rim = VfxRamp.LAVA.ramp().sample(0.8f);
        assertTrue(rim[0] > 0.4f && rim[0] < 0.75f && rim[1] < 0.15f && rim[2] < 0.1f, "dark red rim");
    }

    @Test
    void theCrustGoesFromDullRedThroughCharcoalToStoneGrey() {
        float[] glow = VfxRamp.LAVA_CRUST.ramp().sample(0.12f);
        assertTrue(glow[0] > 0.5f && glow[1] < 0.25f && glow[2] < 0.15f, "dull red glow");
        float[] charcoal = VfxRamp.LAVA_CRUST.ramp().sample(0.5f);
        assertTrue(charcoal[0] < 0.3f && charcoal[1] < 0.3f && charcoal[2] < 0.3f, "charcoal");
        float[] grey = VfxRamp.LAVA_CRUST.ramp().sample(0.8f);
        assertTrue(Math.abs(grey[0] - grey[1]) < 0.05f && grey[0] > 0.35f, "stone grey");
    }

    @Test
    void theNewMeshKindRoundTripsOnTheWire() {
        assertEquals(9, MeshKind.POOL.wireId());
        assertSame(MeshKind.POOL, MeshKind.byWireId(9));
        VfxSpec spec = LavabendingVfx.moatPools(FEET, List.of(new BlockPos(1, 63, 1)), 0, 0);
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        VfxSpecCodec.write(buf, spec);
        assertEquals(spec.meshes(), VfxSpecCodec.read(buf).meshes());
    }

    // ---------------------------------------------------------------- disc

    private static final int TOTAL = 18;

    private static List<VfxSpec.Mesh> orbs(VfxSpec spec) {
        return spec.meshes().stream().filter(m -> m.kind() == MeshKind.ORB).toList();
    }

    private static VfxSpec.Mesh palmDisc(VfxSpec spec) {
        return spec.meshes().stream().filter(m -> m.kind() == MeshKind.CRESCENT).findFirst().orElseThrow();
    }

    private static List<VfxSpec.Mesh> chips(VfxSpec spec) {
        return spec.meshes().stream().filter(m -> m.kind() == MeshKind.SHELL).toList();
    }

    @Test
    void theWindupLiftsThreeDarkRockChipsFromTheGroundToThePalmAndTheyGlowAsTheyArrive() {
        VfxSpec first = LavaLook.gather(VfxSpec.builder(), FEET, PALM, 0, TOTAL).build();
        VfxSpec last = LavaLook.gather(VfxSpec.builder(), FEET, PALM, LavaLook.CHIP_TICKS - 1, TOTAL).build();
        List<VfxSpec.Mesh> chips0 = chips(first), chipsN = chips(last);
        assertEquals(LavaLook.CHIPS, chips0.size(), "three chips");
        assertEquals(LavaLook.CHIPS, chipsN.size());
        assertTrue(LavaLook.CHIP_TICKS >= 6 && LavaLook.CHIP_TICKS <= 8, "they rise over 6-8 ticks");
        for (int i = 0; i < LavaLook.CHIPS; i++) {
            VfxSpec.Mesh a = chips0.get(i), z = chipsN.get(i);
            assertEquals(0.28f, a.radius(), 0.03f, "a chip is a ~0.28 rock: readable at 8 blocks");
            assertTrue(z.origin().distanceTo(PALM) < a.origin().distanceTo(PALM), "chip " + i + " rises");
            assertTrue(a.origin().y < PALM.y - 0.5, "it starts on the ground at the feet");
            assertEquals(VfxRamp.LAVA_CRUST, a.ramp(), "drawn as a dark rock (the client's rock chip)");
            assertTrue(a.length() < 0.2f, "dark at first: heat " + a.length());
            assertEquals(1f, z.length(), 0.01f, "molten as it arrives");
        }
        assertTrue(hasSprite(first, VfxSprite.DEBRIS) && hasSprite(first, VfxSprite.DUST), "grit kicked up");
        assertTrue(first.meshes().stream().noneMatch(m -> m.kind() == MeshKind.CRESCENT || m.kind() == MeshKind.FLASH),
                "no disc and no flash while the chips climb");
        staysInTheLavaPalette(first);
        staysInTheLavaPalette(last);
    }

    @Test
    void theChipsShrinkAndMergeOnThePalmWhileTheDiscGrowsFromThem() {
        int t0 = LavaLook.CHIP_TICKS, t1 = LavaLook.CHIP_TICKS + LavaLook.MERGE_TICKS - 1;
        VfxSpec early = LavaLook.gather(VfxSpec.builder(), FEET, PALM, t0, TOTAL).build();
        VfxSpec late = LavaLook.gather(VfxSpec.builder(), FEET, PALM, t1, TOTAL).build();
        assertEquals(LavaLook.CHIPS, chips(early).size());
        assertTrue(chips(late).get(0).radius() < chips(early).get(0).radius() * 0.7f, "the chips shrink");
        assertTrue(chips(late).get(0).origin().distanceTo(PALM) < chips(early).get(0).origin().distanceTo(PALM), "and close in");
        assertTrue(palmDisc(late).radius() > palmDisc(early).radius(), "the disc grows out of them");
        staysInTheLavaPalette(early);
        staysInTheLavaPalette(late);
    }

    @Test
    void thenAMoltenDiscOnThePalmSitsThereAtLeastSixTicksAndSpinsFasterToTheFlick() {
        int meltFrom = LavaLook.CHIP_TICKS + LavaLook.MERGE_TICKS;
        assertTrue(TOTAL - meltFrom >= 6, "the full disc is on the palm for at least 6 ticks before the flick");
        VfxSpec early = LavaLook.gather(VfxSpec.builder(), FEET, PALM, meltFrom, TOTAL).build();
        VfxSpec late = LavaLook.gather(VfxSpec.builder(), FEET, PALM, TOTAL - 1, TOTAL).build();
        assertTrue(chips(early).isEmpty(), "the chips are gone into the disc");
        VfxSpec.Mesh a = palmDisc(early), z = palmDisc(late);
        assertTrue(a.radius() >= 0.35f && z.radius() >= 0.35f && z.radius() <= 0.45f, "a disc of radius 0.35-0.45 on the palm: " + a.radius());
        assertEquals(LavaLook.UP, z.axis());
        assertTrue(z.origin().distanceTo(PALM) < 0.2, "ON the palm");
        assertTrue(z.spin() > a.spin() && z.spin() > 4f, "spins up: " + a.spin() + " -> " + z.spin());
        assertTrue(z.intensity() <= 1.0f, "orange-red, not blown out: " + z.intensity());
        assertTrue(z.arcDegrees() >= 358f, "a whole disc (the client draws it filled)");
        assertTrue(late.meshes().stream().noneMatch(m -> m.kind() == MeshKind.FLASH), "no white flash before the flick");
        assertEquals(VfxRamp.LAVA, z.ramp());
        staysInTheLavaPalette(early);
        staysInTheLavaPalette(late);
    }

    @Test
    void theWindupTipsThePalmDiscTowardTheCameraSideSoItsFaceShows() {
        Vec3 side = new Vec3(-1, 0, 0);
        VfxSpec.Mesh tipped = palmDisc(LavaLook.gather(VfxSpec.builder(), FEET, PALM, TOTAL - 1, TOTAL, side).build());
        assertTrue(tipped.axis().y > 0.5 && tipped.axis().x < -0.3, "tilted toward the side: " + tipped.axis());
        assertEquals(1.0, tipped.axis().length(), 1e-6);
    }

    @Test
    void embersSwirlRoundThePalmFromTheCirclingOtherHand() {
        VfxSpec mid = LavaLook.gather(VfxSpec.builder(), FEET, PALM, 8, TOTAL).build();
        List<VfxSpec.Emitter> embers = mid.emitters().stream().filter(e -> e.sprite().equals(VfxSprite.EMBER.id())
                && e.origin().distanceTo(PALM) > 0.4 && e.origin().distanceTo(PALM) < 0.8).toList();
        assertTrue(embers.size() >= 2, "an orbiting emitter or two");
        assertNotEquals(LavaLook.swirlAt(PALM, 8, 0), LavaLook.swirlAt(PALM, 9, 0), "it moves round the palm");
        assertEquals(LavaLook.swirlAt(PALM, 8, 0).distanceTo(PALM), LavaLook.swirlAt(PALM, 12, 0).distanceTo(PALM), 0.1);
        assertFalse(mid.heatSources().isEmpty());
        assertTrue(LavaLook.gather(VfxSpec.builder(), FEET, PALM, 17, TOTAL).build().heatSources().get(0).intensity()
                > LavaLook.gather(VfxSpec.builder(), FEET, PALM, 0, TOTAL).build().heatSources().get(0).intensity());
    }

    @Test
    void everyTickOfTheWindupFitsTheSpecCaps() {
        for (int t = 0; t < TOTAL; t++) {
            VfxSpec spec = LavaLook.gather(VfxSpec.builder(), FEET, PALM, t, TOTAL).build();
            assertTrue(spec.meshes().size() <= VfxSpec.MAX_MESHES && spec.emitters().size() <= VfxSpec.MAX_EMITTERS, "tick " + t);
        }
    }

    @Test
    void theReleaseFlashesAndSendsSparksAlongTheFlick() {
        Vec3 dir = new Vec3(0, 0, 1);
        VfxSpec spec = LavaLook.release(VfxSpec.builder(), PALM, dir, new Vec3(1, 0, 0)).build();
        assertEquals(MeshKind.FLASH, spec.meshes().get(0).kind());
        assertTrue(spec.emitters().stream().filter(e -> e.sprite().equals(VfxSprite.SPARK.id())).count() >= 2);
        assertTrue(spec.emitters().stream().anyMatch(e -> e.shape() == com.avatarbending.primitive.EmitterShape.LINE),
                "sparks along the swing");
        staysInTheLavaPalette(spec);
    }

    @Test
    void theFlyingDiscIsABigSpinningCrescentWithAWideLavaTrailAndDrips() {
        VfxSpec spec = LavabendingVfx.discFlight(new Vec3(0, 0, 1));
        VfxSpec.Mesh disc = spec.meshes().get(0);
        assertEquals(MeshKind.CRESCENT, disc.kind());
        assertTrue(disc.radius() * 2 >= 0.7f, "reads at 8 blocks: " + disc.radius() * 2 + " wide");
        assertTrue(Math.abs(disc.spin()) > 1f, "spinning");
        assertTrue(disc.axis().y < 0.9 && disc.axis().y > 0.3, "tilted toward its travel so it is never a line from behind");
        VfxSpec.Ribbon trail = spec.ribbons().get(0);
        assertTrue(trail.isAnchorTrail());
        assertEquals(VfxRamp.LAVA, trail.ramp());
        assertTrue(trail.width() >= 0.3f);
        assertTrue(hasSprite(spec, VfxSprite.EMBER) && hasSprite(spec, VfxSprite.SPARK));
        heldEmittersAreSmall(spec);
        staysInTheLavaPalette(spec);
    }

    @Test
    void aSplashHasSparksEmbersSizzleAndOnABlockAScorch() {
        Vec3 wall = new Vec3(0, 0, -1);
        VfxSpec onWall = LavaLook.splatter(VfxSpec.builder(), AT, wall, 0.6f).build();
        for (VfxSprite s : new VfxSprite[] {VfxSprite.SPARK, VfxSprite.EMBER, VfxSprite.SMOKE}) {
            assertTrue(hasSprite(onWall, s), "missing " + s);
        }
        assertTrue(onWall.decals().stream().anyMatch(d -> d.kind() == DecalKind.SCORCH));
        assertTrue(onWall.meshes().stream().anyMatch(m -> m.kind() == MeshKind.SHOCKWAVE && m.axis().equals(wall)));
        VfxSpec onCreature = LavaLook.splatter(VfxSpec.builder(), AT, null, 0.3f).build();
        assertTrue(onCreature.decals().isEmpty(), "no scorch on a creature");
        assertTrue(hasSprite(onCreature, VfxSprite.SMOKE));
        staysInTheLavaPalette(onWall);
        staysInTheLavaPalette(onCreature);
    }

    @Test
    void aBurnedBlockGlowsAsAHoleWithEmbersAndSmoke() {
        VfxSpec spec = LavaLook.burnHole(VfxSpec.builder(), AT).build();
        assertTrue(spec.meshes().stream().anyMatch(m -> m.kind() == MeshKind.FLASH));
        assertTrue(hasSprite(spec, VfxSprite.EMBER) && hasSprite(spec, VfxSprite.SMOKE));
        staysInTheLavaPalette(spec);
    }

    @Test
    void theHoleGlowsOnEveryFaceThatIsStillSolid() {
        List<net.minecraft.core.Direction> solid = List.of(net.minecraft.core.Direction.UP, net.minecraft.core.Direction.DOWN,
                net.minecraft.core.Direction.EAST, net.minecraft.core.Direction.WEST);
        VfxSpec spec = LavaLook.burnHole(VfxSpec.builder(), AT, new Vec3(0, 0, 1), solid).build();
        assertEquals(4, spec.decals().stream().filter(d -> d.kind() == DecalKind.HEAT).count(), "a glow on each face");
        assertEquals(4, spec.decals().stream().filter(d -> d.kind() == DecalKind.SCORCH).count(), "and a lasting scorch");
        spec.decals().stream().filter(d -> d.kind() == DecalKind.HEAT).forEach(d -> {
            assertTrue(d.lifetimeTicks() <= 100, "the glow is short lived");
            assertEquals(0.5, d.position().distanceTo(AT), 0.05, "on the face of the hole");
        });
        VfxSpec.Mesh floor = spec.meshes().stream().filter(m -> m.kind() == MeshKind.POOL).findFirst().orElseThrow();
        assertEquals(VfxRamp.LAVA, floor.ramp());
        assertTrue(floor.origin().y < AT.y - 0.4 && floor.origin().y > AT.y - 0.5, "a glowing patch on the floor of the hole");
        assertTrue(spec.emitters().stream().anyMatch(e -> e.shape() == com.avatarbending.primitive.EmitterShape.RING
                && e.sprite().equals(VfxSprite.EMBER.id())), "embers cling to the rim");
        assertTrue(hasSprite(spec, VfxSprite.SMOKE) && hasSprite(spec, VfxSprite.SPARK));
        assertTrue(spec.decals().size() <= VfxSpec.MAX_DECALS);
        staysInTheLavaPalette(spec);
        assertTrue(LavaLook.burnHole(VfxSpec.builder(), AT, new Vec3(0, 0, 1), List.of()).build().decals().isEmpty(),
                "no solid face, no decal");
    }

    @Test
    void theRayFindsTheFaceItEntersAndItsNormal() {
        LavabendingVfx.Face face = LavabendingVfx.faceHit(new Vec3(0.5, 64.5, -3.0), new Vec3(0, 0, 1), new BlockPos(0, 64, 0));
        assertEquals(0.0, face.point().z, 1e-9);
        assertEquals(new Vec3(0, 0, -1), face.normal());
        LavabendingVfx.Face top = LavabendingVfx.faceHit(new Vec3(0.5, 66.0, 0.5), new Vec3(0, -1, 0), new BlockPos(0, 64, 0));
        assertEquals(new Vec3(0, 1, 0), top.normal());
        assertEquals(65.0, top.point().y, 1e-9);
    }

    // ---------------------------------------------------------------- column

    @Test
    void theColumnIsAThickViscousBodyNotAFirePillar() {
        VfxSpec spec = LavabendingVfx.column(4.0, 1f, 0f);
        VfxSpec.Mesh body = spec.meshes().stream().filter(m -> m.kind() == MeshKind.RING).findFirst().orElseThrow();
        assertEquals(VfxRamp.LAVA, body.ramp());
        assertTrue(body.radius() >= 0.85f && body.radius() <= 1.0f, "radius about 0.9");
        assertEquals(4.0f, body.length(), 1e-3, "the full height");
        assertEquals(LavaLook.UP, body.axis());
        assertTrue(body.intensity() <= 1.0f, "not boosted: much less bloom, " + body.intensity());
        VfxSpec.Mesh lump = spec.meshes().stream().filter(m -> m.kind() == MeshKind.ORB).findFirst().orElseThrow();
        assertTrue(lump.intensity() <= 0.7f && lump.radius() <= 0.55f, "a small dim lump at the top, no halo");
        assertEquals(4.0, lump.origin().y, 1e-6);
        assertEquals(LavabendingVfx.COLUMN_RIBBONS, spec.ribbons().size());
        spec.ribbons().forEach(r -> {
            assertEquals(VfxRamp.LAVA, r.ramp());
            assertTrue(r.width() <= 0.3f && r.brightness() <= 1.0f, "thin and not blazing");
            assertTrue(r.points().get(r.points().size() - 1).y > r.points().get(0).y + 3, "rising");
        });
        assertTrue(spec.meshes().stream().anyMatch(m -> m.kind() == MeshKind.POOL), "pool at the foot");
        assertTrue(hasSprite(spec, VfxSprite.EMBER) && hasSprite(spec, VfxSprite.SPARK), "spatter at the top");
        // Drips: sparks and embers leaving the skin round the column's body, below the top.
        assertTrue(spec.emitters().stream().anyMatch(e -> e.shape() == com.avatarbending.primitive.EmitterShape.RING
                && e.sprite().equals(VfxSprite.SPARK.id()) && e.origin().y > 1 && e.origin().y < 4 && e.radius() > 0.8f),
                "sparks drip off the sides");
        assertTrue(spec.emitters().stream().anyMatch(e -> e.shape() == com.avatarbending.primitive.EmitterShape.RING
                && e.sprite().equals(VfxSprite.EMBER.id()) && e.origin().y > 1 && e.origin().y < 4), "embers drip off the sides");
        assertFalse(spec.heatSources().isEmpty());
        assertTrue(spec.heatSources().stream().allMatch(h -> h.intensity() <= 0.5f), "little haze");
        heldEmittersAreSmall(spec);
        staysInTheLavaPalette(spec);
    }

    @Test
    void theDrawnColumnIsExactlyAsTallAsTheConstruct() {
        for (float charge : new float[] {0f, 0.35f, 0.5f, 0.8f, 1f}) {
            double height = com.avatarbending.core.earth.LavabendingRules.columnHeight(charge);
            assertTrue(height >= 2.0 && height <= 5.0);
            VfxSpec spec = LavabendingVfx.column(height, 1f, 0f);
            VfxSpec.Mesh body = spec.meshes().stream().filter(m -> m.kind() == MeshKind.RING).findFirst().orElseThrow();
            assertEquals(height, body.length(), 1e-3, "charge " + charge);
            assertEquals(0.0, body.origin().y, 1e-9);
            assertEquals(height, spec.meshes().stream().filter(m -> m.kind() == MeshKind.ORB).findFirst().orElseThrow().origin().y, 1e-6);
        }
        assertEquals(5.0, com.avatarbending.core.earth.LavabendingRules.columnHeight(1f), 1e-9, "max 5");
        assertEquals(2.0, com.avatarbending.core.earth.LavabendingRules.columnHeight(0f), 1e-9, "min 2");
    }

    @Test
    void theCrustCreepsUpFromTheBottomAndTheColumnEndsGrey() {
        VfxSpec half = LavabendingVfx.column(4.0, 1f, 0.5f);
        VfxSpec.Mesh crust = half.meshes().stream().filter(m -> m.ramp() == VfxRamp.LAVA_CRUST && m.kind() == MeshKind.RING)
                .findFirst().orElseThrow();
        VfxSpec.Mesh lava = half.meshes().stream().filter(m -> m.ramp() == VfxRamp.LAVA && m.kind() == MeshKind.RING)
                .findFirst().orElseThrow();
        assertEquals(2.0f, crust.length(), 1e-3);
        assertEquals(2.0, lava.origin().y, 1e-6, "the molten part starts where the crust ends");
        assertEquals(2.0f, lava.length(), 1e-3);
        VfxSpec done = LavabendingVfx.column(4.0, 1f, 1f);
        assertTrue(done.ribbons().isEmpty());
        assertTrue(done.meshes().stream().noneMatch(m -> m.ramp() == VfxRamp.LAVA));
        heldEmittersAreSmall(half);
        heldEmittersAreSmall(done);
        staysInTheLavaPalette(half);
        staysInTheLavaPalette(done);
    }

    @Test
    void theEruptionShakesGentlyAndTheCrumbleIsDebrisAndDust() {
        VfxSpec erupt = LavabendingVfx.eruption(FEET, 4.0);
        assertEquals(1, erupt.shakes().size());
        assertEquals(0.15f, erupt.shakes().get(0).strength(), 1e-6);
        assertTrue(erupt.meshes().stream().anyMatch(m -> m.kind() == MeshKind.SHOCKWAVE));
        VfxSpec crumble = LavabendingVfx.crumbling(FEET, 4.0);
        assertTrue(hasSprite(crumble, VfxSprite.DEBRIS) && hasSprite(crumble, VfxSprite.DUST));
        staysInTheLavaPalette(erupt);
        staysInTheLavaPalette(crumble);
    }

    @Test
    void aSpiralTurnsAndRises() {
        List<Vec3> pts = LavabendingVfx.spiral(1, 5, 0.9, 0, 1.5, 12);
        assertEquals(12, pts.size());
        assertEquals(1.0, pts.get(0).y, 1e-9);
        assertEquals(5.0, pts.get(11).y, 1e-9);
        pts.forEach(p -> assertEquals(0.9, Math.hypot(p.x, p.z), 1e-9));
    }

    // ---------------------------------------------------------------- moat

    @Test
    void theKneelStrikeRacesAMoltenWaveOutToTheRingAtGroundLevel() {
        VfxSpec spec = LavabendingVfx.moatStrikeSpec(FEET);
        VfxSpec.Mesh wave = spec.meshes().stream().filter(m -> m.kind() == MeshKind.SHOCKWAVE).findFirst().orElseThrow();
        assertTrue(wave.radius() >= RING_OUTER, "reaches past the ring");
        assertEquals(LavaLook.UP, wave.axis(), "at ground level");
        assertTrue(wave.origin().y - FEET.y < 0.2, "on the ground");
        assertTrue(wave.length() >= 1.0f && wave.intensity() >= 1.3f, "wide and bright");
        VfxSpec.Mesh wall = spec.meshes().stream().filter(m -> m.kind() == MeshKind.RING).findFirst().orElseThrow();
        assertEquals(VfxRamp.LAVA, wall.ramp());
        assertTrue(wall.radius() >= RING_OUTER && wall.length() >= 0.4f && wall.length() <= 1.0f,
                "a low molten wall that a low camera sees");
        assertEquals(1, spec.shakes().size());
        staysInTheLavaPalette(spec);
    }

    private static final double RING_OUTER = com.avatarbending.core.earth.LavabendingRules.RING_OUTER;

    @Test
    void everyMeltedCellIsAFlatPoolAndTheCrustSpreadsInOrder() {
        List<BlockPos> cells = new ArrayList<>();
        for (int i = 0; i < 30; i++) cells.add(new BlockPos(i, 63, 3));
        VfxSpec chunk = LavabendingVfx.moatPools(FEET, cells, LavabendingVfx.POOL_CHUNK, 15);
        assertEquals(LavabendingVfx.POOL_CHUNK, chunk.meshes().size());
        for (int i = 0; i < chunk.meshes().size(); i++) {
            VfxSpec.Mesh m = chunk.meshes().get(i);
            assertEquals(MeshKind.POOL, m.kind());
            assertEquals(i + LavabendingVfx.POOL_CHUNK < 15 ? VfxRamp.LAVA_CRUST : VfxRamp.LAVA, m.ramp(), "cell " + i);
        }
        VfxSpec tail = LavabendingVfx.moatPools(FEET, cells, 24, 0);
        assertEquals(6, tail.meshes().size(), "the last chunk holds the rest");
        staysInTheLavaPalette(chunk);
    }

    @Test
    void aMoltenCellSitsJustBelowTheGroundNotDeepInTheHole() {
        BlockPos cell = new BlockPos(5, 63, 5);
        VfxSpec spec = LavabendingVfx.moatPools(FEET, List.of(cell), 0, 0);
        VfxSpec.Mesh pool = spec.meshes().get(0);
        double surface = FEET.y + pool.origin().y;
        double groundTop = cell.getY() + 1.0;
        assertTrue(surface <= groundTop - 0.01 && surface >= groundTop - 0.15, "ground level - 0.15 or closer: " + (groundTop - surface));
        assertTrue(pool.radius() >= 0.5f, "fills its cell");
        assertTrue(pool.intensity() <= 1.1f, "opaque orange rock, not boosted toward white: " + pool.intensity());
        assertEquals(surface, LavabendingVfx.poolCentre(cell).y, 1e-9);
    }

    @Test
    void theRingBubblesWithSlowEmbersAndAHazeBandThenSteams() {
        VfxSpec hot = LavabendingVfx.moatAmbient(0f);
        assertTrue(hasSprite(hot, VfxSprite.EMBER));
        assertEquals(LavabendingVfx.HAZE_POINTS, hot.heatSources().size());
        assertTrue(hot.heatSources().size() >= 8, "a band all round the ring");
        hot.heatSources().forEach(h -> {
            assertTrue(h.intensity() >= 0.5f && h.intensity() <= 0.8f, "a visible but low haze " + h.intensity());
            assertEquals(3.0, Math.hypot(h.position().x, h.position().z), 1e-6, "on the ring");
        });
        assertTrue(hot.emitters().stream().filter(e -> e.sprite().equals(VfxSprite.EMBER.id())).allMatch(e -> e.speed() <= 0.02f),
                "bubbling slowly");
        VfxSpec cooling = LavabendingVfx.moatAmbient(0.8f);
        assertTrue(hasSprite(cooling, VfxSprite.MIST), "steam");
        heldEmittersAreSmall(hot);
        heldEmittersAreSmall(cooling);
        staysInTheLavaPalette(hot);
        staysInTheLavaPalette(cooling);
    }

    // ---------------------------------------------------------------- cool

    @Test
    void coolingPressesADownwardGreyShockwaveWithSteam() {
        VfxSpec spec = LavabendingVfx.coolShockSpec(FEET);
        assertTrue(spec.meshes().stream().allMatch(m -> m.kind() == MeshKind.SHOCKWAVE
                && (m.ramp() == VfxRamp.LAVA_CRUST || m.ramp() == VfxRamp.EARTH_STONE)), "grey");
        assertTrue(spec.meshes().get(0).radius() >= 7f, "covers the 8 block cool radius");
        assertTrue(hasSprite(spec, VfxSprite.MIST));
        staysInTheLavaPalette(spec);
    }

    @Test
    void whatCooledFlashesCrustAndSteams() {
        VfxSpec spec = LavaLook.crustFlash(VfxSpec.builder(), AT, 0.9f).build();
        assertTrue(spec.meshes().stream().anyMatch(m -> m.kind() == MeshKind.FLASH && m.ramp() == VfxRamp.LAVA_CRUST));
        assertTrue(hasSprite(spec, VfxSprite.MIST));
        staysInTheLavaPalette(spec);
    }

    @Test
    void eachCellSetsOverTenTicksFromOrangeThroughRedAndCharcoalToGrey() {
        Vec3 top = new Vec3(3.5, 64, 0.5);
        float last = -1f;
        for (int since = 0; since < LavaLook.COOL_TICKS; since++) {
            VfxSpec spec = LavaLook.coolCell(VfxSpec.builder(), top, since).build();
            VfxSpec.Mesh pool = spec.meshes().get(0);
            assertEquals(MeshKind.POOL, pool.kind());
            assertEquals(VfxRamp.LAVA, pool.ramp(), "the painter takes the colour from the phase");
            assertTrue(pool.length() > last || since == 0, "progress only goes one way");
            last = pool.length();
            assertTrue(pool.origin().y > top.y, "drawn above the stone's top face");
            staysInTheLavaPalette(spec);
        }
        assertEquals(1f, last, 1e-6, "grey at the end");
        assertEquals(0f, LavaLook.coolCell(VfxSpec.builder(), top, 0).build().meshes().get(0).length(), 1e-6, "molten at the start");
        assertTrue(LavaLook.coolCell(VfxSpec.builder(), top, 3).build().emitters().stream()
                .anyMatch(e -> e.sprite().equals(VfxSprite.MIST.id())), "the steam burst");
        assertTrue(LavaLook.COOL_TICKS >= 8 && LavaLook.COOL_TICKS <= 14, "about 10 ticks");
    }

    @Test
    void theSettingRipplesFromTheCasterOutward() {
        double in = com.avatarbending.core.earth.LavabendingRules.RING_INNER, out = com.avatarbending.core.earth.LavabendingRules.RING_OUTER;
        assertEquals(0, LavaLook.coolStart(in, in, out));
        assertEquals(LavaLook.COOL_RIPPLE_TICKS - 1, LavaLook.coolStart(out, in, out));
        assertTrue(LavaLook.coolStart(3.0, in, out) > LavaLook.coolStart(2.6, in, out));
        // Through the whole moat: the inner cell starts before the outer one, and every cell is done in time.
        Vec3 centre = new Vec3(0.5, 64, 0.5);
        List<BlockPos> cells = List.of(new BlockPos(3, 63, 0), new BlockPos(0, 63, -3), new BlockPos(2, 63, 2));
        int firstInner = -1, firstOuter = -1;
        for (int t = 0; t < LavaLook.COOL_TOTAL_TICKS; t++) {
            List<VfxSpec> inner = LavabendingVfx.moatCoolStep(centre, List.of(cells.get(2)), t); // 2.8 from the centre
            List<VfxSpec> outer = LavabendingVfx.moatCoolStep(centre, List.of(new BlockPos(4, 63, 0)), t); // 4.0 from the centre
            if (firstInner < 0 && !inner.isEmpty()) firstInner = t;
            if (firstOuter < 0 && !outer.isEmpty()) firstOuter = t;
        }
        assertTrue(firstInner >= 0 && firstOuter > firstInner, "inner " + firstInner + " outer " + firstOuter);
        assertTrue(LavabendingVfx.moatCoolStep(centre, cells, LavaLook.COOL_TOTAL_TICKS).isEmpty(), "nothing left after the last tick");
    }

    @Test
    void theSettingFitsTheSpecCapsForAFullRing() {
        Vec3 centre = new Vec3(0.5, 64, 0.5);
        List<BlockPos> cells = new ArrayList<>();
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
            double d = Math.hypot(x, z);
            if (d >= 2.5 && d <= 3.5) cells.add(new BlockPos(x, 63, z));
        }
        for (int t = 0; t < LavaLook.COOL_TOTAL_TICKS; t++) {
            for (VfxSpec spec : LavabendingVfx.moatCoolStep(centre, cells, t)) {
                assertTrue(spec.meshes().size() <= VfxSpec.MAX_MESHES && spec.emitters().size() <= VfxSpec.MAX_EMITTERS, "tick " + t);
                FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
                VfxSpecCodec.write(buf, spec);
                assertEquals(spec.meshes(), VfxSpecCodec.read(buf).meshes());
            }
        }
    }

    @Test
    void theAimedGroundGlowsBrighterTheLongerItIsHeld() {
        VfxSpec early = LavaLook.groundGlow(VfxSpec.builder(), AT, 4).build();
        VfxSpec late = LavaLook.groundGlow(VfxSpec.builder(), AT, 32).build();
        VfxSpec.Mesh a = early.meshes().get(0), b = late.meshes().get(0);
        assertEquals(MeshKind.POOL, a.kind());
        assertTrue(b.intensity() > a.intensity() && b.radius() > a.radius());
        assertTrue(hasSprite(late, VfxSprite.EMBER));
        assertTrue(late.decals().stream().anyMatch(d -> d.kind() == DecalKind.CRACK), "cracks (held 32)");
        assertTrue(early.decals().isEmpty(), "none at held 4");
        staysInTheLavaPalette(late);
    }
}
