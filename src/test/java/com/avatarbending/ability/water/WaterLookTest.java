package com.avatarbending.ability.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.core.water.WaterSplashRules;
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

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Water's shared look on the VFX engine: what every water family's impact, stream and held mass is made of. */
class WaterLookTest {

    private static final Vec3 AT = new Vec3(3, 64, -2);
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private static VfxSpec roundTrip(VfxSpec spec) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        VfxSpecCodec.write(buf, spec);
        return VfxSpecCodec.read(buf);
    }

    private static boolean has(VfxSpec spec, VfxSprite sprite) {
        return spec.emitters().stream().anyMatch(e -> e.sprite().equals(sprite.id()));
    }

    @Test
    void aSplashHasACrownARingMistAndAWetMark() {
        VfxSpec spec = WaterLook.splash(VfxSpec.builder(), AT, UP, 0.5f, false).build();
        assertTrue(has(spec, VfxSprite.SPRAY), "a crown and burst of spray");
        assertTrue(has(spec, VfxSprite.MIST), "and a puff of mist");
        VfxSpec.Mesh ring = spec.meshes().stream().filter(m -> m.kind() == MeshKind.SHOCKWAVE).findFirst().orElseThrow();
        assertEquals(VfxRamp.WATER, ring.ramp());
        assertEquals(UP, ring.axis(), "the ring lies on the struck surface");
        assertEquals(DecalKind.WET, spec.decals().get(0).kind());
        assertTrue(spec.shakes().isEmpty(), "a light splash does not shake the camera");
    }

    @Test
    void aShatterHasChipsGlintsAFrostPuffAFlashAndAFrostMark() {
        VfxSpec spec = WaterLook.shatter(VfxSpec.builder(), AT, new Vec3(0, 0, -1), 0.5f, false).build();
        for (VfxSprite s : new VfxSprite[] {VfxSprite.DEBRIS, VfxSprite.SPARK, VfxSprite.MIST}) {
            assertTrue(has(spec, s), "missing " + s);
        }
        assertTrue(spec.meshes().stream().anyMatch(m -> m.kind() == MeshKind.FLASH && m.ramp() == VfxRamp.ICE));
        assertTrue(spec.meshes().stream().anyMatch(m -> m.kind() == MeshKind.SHOCKWAVE && m.ramp() == VfxRamp.ICE));
        assertEquals(DecalKind.FROST, spec.decals().get(0).kind());
        assertEquals(new Vec3(0, 0, -1), spec.decals().get(0).normal());
    }

    @Test
    void heavyImpactsShakeHarderTheMoreTheirPower() {
        for (WaterPhase phase : new WaterPhase[] {WaterPhase.LIQUID, WaterPhase.ICE}) {
            VfxSpec soft = WaterLook.impact(VfxSpec.builder(), AT, UP, phase, 0f, true).build();
            VfxSpec hard = WaterLook.impact(VfxSpec.builder(), AT, UP, phase, 1f, true).build();
            assertEquals(1, hard.shakes().size(), phase + " heavy shakes");
            assertTrue(hard.shakes().get(0).strength() > soft.shakes().get(0).strength());
            assertTrue(hard.shakes().get(0).radius() > soft.shakes().get(0).radius());
            assertTrue(WaterLook.impact(VfxSpec.builder(), AT, UP, phase, 1f, false).build().shakes().isEmpty());
        }
    }

    @Test
    void waterNeverGlowsButIceGlintsDo() {
        VfxSpec[] liquid = {
                WaterLook.splash(VfxSpec.builder(), AT, UP, 1f, true).build(),
                WaterLook.shed(VfxSpec.builder(), AT, 0.4f, WaterPhase.LIQUID, 1f, 3).build(),
                WaterLook.flight(VfxSpec.builder(), WaterPhase.LIQUID, 1f).build(),
                WaterLook.crack(VfxSpec.builder(), AT, UP, WaterPhase.LIQUID, 0.5f).build(),
        };
        for (VfxSpec s : liquid) {
            for (VfxSpec.Emitter e : s.emitters()) assertEquals(0f, e.emissive(), "water is lit by the world");
            for (VfxSpec.Mesh m : s.meshes()) assertEquals(VfxRamp.WATER, m.ramp(), "liquid meshes use the water ramp");
        }
        VfxSpec ice = WaterLook.shatter(VfxSpec.builder(), AT, UP, 1f, true).build();
        assertTrue(ice.emitters().stream().anyMatch(e -> e.sprite().equals(VfxSprite.SPARK.id()) && e.emissive() == 1f),
                "ice sparks bloom");
    }

    @Test
    void sprayIsBigEnoughToReadAtDistance() {
        VfxSpec spec = WaterLook.splash(VfxSpec.builder(), AT, UP, 0.5f, false).build();
        for (VfxSpec.Emitter e : spec.emitters()) {
            if (!e.sprite().equals(VfxSprite.SPRAY.id())) continue;
            // VfxParticle: a spray quad is 0.14 x scale blocks; a third of a block reads at 8 blocks.
            assertTrue(0.14f * e.scale() >= 0.3f, "spray scale " + e.scale() + " is too small to see");
        }
    }

    @Test
    void everyBeatRoundTripsThroughTheCodecAndStaysInTheCaps() {
        VfxSpec.Builder b = VfxSpec.builder();
        WaterLook.splash(b, AT, UP, 1f, true);
        WaterLook.shatter(b, AT, UP, 1f, true);
        WaterLook.crack(b, AT, UP, WaterPhase.ICE, 1f);
        WaterLook.frost(b, AT, UP, 1f);
        VfxSpec spec = b.build();
        assertEquals(spec, roundTrip(spec));
        assertTrue(spec.emitters().size() <= VfxSpec.MAX_EMITTERS && spec.meshes().size() <= VfxSpec.MAX_MESHES);
        for (VfxSpec.Emitter e : spec.emitters()) assertTrue(e.baseCount() <= WaterVfx.MAX_BASE_COUNT);
        // Nonsense input is clamped, never thrown.
        assertDoesNotThrow(() -> WaterLook.splash(VfxSpec.builder(), AT, Vec3.ZERO, Float.NaN, true).build());
        assertDoesNotThrow(() -> WaterLook.shatter(VfxSpec.builder(), AT, Vec3.ZERO, 99f, true).build());
    }

    // ------------------------------------------------------------------ the families on it

    @Test
    void theStreamIsAThickWaterRibbonWithASplashAtTheSource() {
        VfxSpec spec = StreamTheWaterVfx.draw(new Vec3(0, 64, 5), new Vec3(0.5, 65.2, 0.5), 1f);
        assertFalse(spec.ribbons().isEmpty());
        for (VfxSpec.Ribbon r : spec.ribbons()) {
            assertEquals(VfxRamp.WATER, r.ramp());
            assertTrue(r.width() >= 0.15f, "thick enough to see: " + r.width());
        }
        assertTrue(spec.ribbons().get(0).width() >= 0.3f);
        assertTrue(spec.meshes().stream().anyMatch(m -> m.kind() == MeshKind.SHOCKWAVE), "a ring on the pool surface");
        assertTrue(has(spec, VfxSprite.SPRAY) && has(spec, VfxSprite.MIST));
        assertEquals(spec, roundTrip(spec));
    }

    @Test
    void theHeldMassShedsAFewBoldBlobsAndIceGlints() {
        // Fight-feel 1.7 (CF3): a few bold blobs, never a spray; one blob every fourth tick, each short-lived.
        VfxSpec liquid = StreamTheWaterVfx.heldMass(AT, 1f, WaterPhase.LIQUID, 8);
        assertTrue(has(liquid, VfxSprite.BLOB) && !has(liquid, VfxSprite.SPRAY));
        assertTrue(liquid.emitters().stream().mapToInt(VfxSpec.Emitter::baseCount).sum() <= 1);
        assertTrue(StreamTheWaterVfx.heldMass(AT, 1f, WaterPhase.LIQUID, 6).emitters().isEmpty(), "none on the off beats");
        for (VfxSpec.Emitter e : liquid.emitters()) assertTrue(e.lifetimeTicks() <= WaterLook.HELD_BLOB_LIFE_TICKS);
        VfxSpec ice = StreamTheWaterVfx.heldMass(AT, 1f, WaterPhase.ICE, 7);
        assertTrue(has(ice, VfxSprite.SPARK) && !has(ice, VfxSprite.SPRAY));
    }

    @Test
    void aLiquidBulletsFlightAndMuzzleLeaveNothingOnTheFloor() {
        // CF1: a few big blobs that fade in the air inside 14 ticks; no spray, no mist, no decals.
        VfxSpec[] specs = {WaterProjectileVfx.bulletFlight(WaterPhase.LIQUID, 1f),
                WaterProjectileVfx.muzzle(AT, UP, WaterPhase.LIQUID, 1f)};
        for (VfxSpec spec : specs) {
            assertFalse(has(spec, VfxSprite.SPRAY) || has(spec, VfxSprite.MIST));
            assertTrue(spec.decals().isEmpty());
            int total = 0;
            for (VfxSpec.Emitter e : spec.emitters()) {
                assertEquals(VfxSprite.BLOB.id(), e.sprite());
                assertTrue(e.lifetimeTicks() <= WaterSplashRules.MAX_LIFE_TICKS);
                total += e.baseCount();
            }
            assertTrue(total <= 10, "few drops: " + total);
        }
    }

    @Test
    void aBulletSplashesAndAnIceSlugShattersAndBothHeavyOnesShake() {
        VfxSpec splash = WaterProjectileVfx.impact(AT, UP, WaterPhase.LIQUID, 1f, true);
        // Fight-feel 1.7 replaces the old wet decal: a clean splash leaves nothing on the floor.
        assertTrue(splash.decals().isEmpty() && !splash.shakes().isEmpty());
        VfxSpec shatter = WaterProjectileVfx.impact(AT, UP, WaterPhase.ICE, 1f, true);
        assertTrue(shatter.decals().get(0).kind() == DecalKind.FROST && !shatter.shakes().isEmpty());
        assertTrue(WaterProjectileVfx.impact(AT, UP, WaterPhase.LIQUID, 1f).shakes().isEmpty(), "a bullet does not shake");
        VfxSpec flight = WaterProjectileVfx.flight(WaterPhase.LIQUID, 1f);
        assertTrue(flight.ribbons().get(0).isAnchorTrail());
        assertTrue(flight.ribbons().get(0).width() >= 0.25f, "a thick tail of water");
        assertEquals(VfxRamp.ICE, WaterProjectileVfx.flight(WaterPhase.ICE, 1f).ribbons().get(0).ramp());
    }

    @Test
    void theWhipIsAThickTaperedRopeWithASnapAndTheIceEndIsIce() {
        List<Vec3> path = WaterWhipVfx.path(new Vec3(0, 65, 0), new Vec3(0, 65, 7), new Vec3(1, 0, 0));
        VfxSpec water = WaterWhipVfx.lash(path, false, 1f, true);
        assertEquals(VfxRamp.WATER, water.ribbons().get(0).ramp());
        var rope = water.ribbons();
        assertTrue(rope.size() >= 3, "a rope in tapering pieces");
        assertTrue(rope.get(0).width() >= 0.2f && rope.get(0).width() <= 0.4f, "a thick rope: " + rope.get(0).width());
        assertTrue(rope.get(0).width() > rope.get(2).width(), "thinner toward the tip");
        assertTrue(rope.size() >= 4, "the snap curl past the tip");
        assertTrue(water.meshes().stream().anyMatch(m -> m.kind() == MeshKind.FLASH), "the bright snap at the tip");
        assertTrue(water.meshes().stream().anyMatch(m -> m.kind() == MeshKind.SHOCKWAVE), "the crack ring");
        VfxSpec ice = WaterWhipVfx.lash(path, true, 1f, true);
        assertTrue(ice.ribbons().stream().anyMatch(r -> r.ramp() == VfxRamp.ICE));
        assertTrue(ice.meshes().stream().anyMatch(m -> m.kind() == MeshKind.FLASH && m.ramp() == VfxRamp.ICE));
        VfxSpec heavy = WaterWhipVfx.lash(path, false, 2f, true);
        assertTrue(heavy.ribbons().size() > water.ribbons().size(), "a heavy whip has a second strand");
        assertTrue(heavy.ribbons().get(0).width() > water.ribbons().get(0).width(), "and is thicker");
        VfxSpec follow = WaterWhipVfx.lash(path, true, 1f, false, true);
        assertTrue(follow.meshes().isEmpty(), "the haul redraw has no crack");
        assertTrue(follow.ribbons().stream().anyMatch(r -> r.ramp() == VfxRamp.ICE));
        assertEquals(water, roundTrip(water));
        assertEquals(ice, roundTrip(ice));
    }

    @Test
    void theLashGrowsOutOfTheHandWithAHookedTip() {
        Vec3 palm = new Vec3(0, 65, 0), tip = new Vec3(0, 65, 7), side = new Vec3(1, 0, 0);
        List<Vec3> half = WaterWhipVfx.path(palm, tip, side, true, 0.5);
        List<Vec3> full = WaterWhipVfx.path(palm, tip, side, true);
        assertEquals(full.size(), half.size());
        assertEquals(palm, half.get(0));
        assertTrue(half.get(half.size() - 1).distanceTo(palm) < 0.7 * full.get(full.size() - 1).distanceTo(palm),
                "a partial rope, tip leading");
        assertTrue(full.stream().mapToDouble(v -> v.y).max().getAsDouble() > 65 + 2.0, "rises over the head");
        VfxSpec grow = WaterWhipVfx.lash(half, false, 1f, false, true);
        assertTrue(grow.ribbons().stream().anyMatch(r -> r.ramp() == VfxRamp.ICE && r.lifetimeTicks() <= 3),
                "a short-lived bright hook edge on the travelling tip");
        assertTrue(grow.ribbons().stream().anyMatch(r -> r.width() >= 0.15f && r.lifetimeTicks() <= 3), "a thick hook");
    }

    @Test
    void theIceWallFrostsTheFloorAndItsFaceAndShakesAsItSets() {
        List<BlockPos> wall = List.of(new BlockPos(0, 64, 5), new BlockPos(0, 65, 5), new BlockPos(0, 66, 5),
                new BlockPos(1, 64, 5), new BlockPos(1, 65, 5), new BlockPos(1, 66, 5));
        VfxSpec spec = WaterWardVfx.iceWall(wall, new Vec3(0, 0, -1));
        assertTrue(spec.decals().size() >= 3);
        assertTrue(spec.decals().stream().allMatch(d -> d.kind() == DecalKind.FROST));
        assertTrue(spec.decals().stream().anyMatch(d -> d.normal().equals(UP)), "frost on the floor in front");
        assertEquals(1, spec.shakes().size());
        assertTrue(spec.emitters().stream().anyMatch(e -> e.sprite().equals(VfxSprite.DEBRIS.id())), "chips fly off the face");
        assertEquals(spec, roundTrip(spec));
        assertDoesNotThrow(() -> WaterWardVfx.iceWall(List.of(), new Vec3(0, 0, -1)));
    }

    @Test
    void aTapBulletTrailsLongerAndSplashesInBigBlobsButTheBlastIsUnchanged() {
        int plain = WaterProjectileVfx.flight(WaterPhase.LIQUID, 1f).ribbons().get(0).anchorTrailTicks();
        int bullet = WaterProjectileVfx.bulletFlight(WaterPhase.LIQUID, 1f).ribbons().get(0).anchorTrailTicks();
        assertTrue(bullet >= plain * 1.5, "bullet streak " + bullet + " vs " + plain);
        assertEquals(plain, WaterProjectileVfx.bulletFlight(WaterPhase.ICE, 1f).ribbons().get(0).anchorTrailTicks());
        VfxSpec hit = WaterProjectileVfx.bulletImpact(AT, UP, WaterPhase.LIQUID, 1f);
        assertTrue(hit.ribbons().isEmpty(), "fight-feel 1.7: no spike ribbons, big blobs instead");
        assertDoesNotThrow(() -> roundTrip(hit));
        assertTrue(WaterProjectileVfx.bulletImpact(AT, UP, WaterPhase.ICE, 1f).ribbons().isEmpty(), "ice still shatters");
    }

    @Test
    void everyLiquidImpactIsFiveToTenBigBlobsGoneInFourteenTicksWithNothingOnTheFloor() {
        VfxSpec[] hits = {
                WaterProjectileVfx.bulletImpact(AT, UP, WaterPhase.LIQUID, 0.4f),
                WaterProjectileVfx.bulletImpact(AT, UP, WaterPhase.LIQUID, 2.8f),
                WaterProjectileVfx.impact(AT, UP, WaterPhase.LIQUID, 1f, true),
                WaterProjectileVfx.torrentImpact(AT, UP, 2f),
                WaterProjectileVfx.groundWaveBreak(AT, new Vec3(0, 0, 1), 2.5f),
                WaterProjectileVfx.groundWaveBreak(AT, new Vec3(0, 0, 1), 6f),
        };
        for (VfxSpec hit : hits) {
            int blobs = 0;
            for (VfxSpec.Emitter e : hit.emitters()) {
                assertEquals(VfxSprite.BLOB.id(), e.sprite(), "only big blobs: no spray, mist or droplet cloud");
                assertTrue(WaterSplashRules.maxLife(e.lifetimeTicks()) <= WaterSplashRules.MAX_LIFE_TICKS, "blob life " + e.lifetimeTicks());
                assertTrue(WaterSplashRules.blobBlocks(0.2f, e.scale()) >= WaterSplashRules.MIN_BLOB_BLOCKS, "big: " + e.scale());
                blobs += e.baseCount();
            }
            assertTrue(blobs >= WaterSplashRules.MIN_BLOBS && blobs <= WaterSplashRules.MAX_BLOBS, "blobs " + blobs);
            assertTrue(hit.decals().isEmpty(), "nothing left on the floor");
            assertTrue(hit.ribbons().isEmpty());
            for (VfxSpec.Mesh m : hit.meshes()) assertTrue(m.lifetimeTicks() <= WaterSplashRules.MAX_LIFE_TICKS);
        }
    }

    @Test
    void theLiquidWhipThrowsOnlyBigShortBlobsAndItsHitIsACleanSplash() {
        Vec3 palm = new Vec3(0, 65, 0), tip = new Vec3(0, 65, 7), side = new Vec3(1, 0, 0);
        List<Vec3> path = WaterWhipVfx.path(palm, tip, side);
        VfxSpec[] liquid = {
                WaterWhipVfx.lash(path, false, 1f, false), WaterWhipVfx.lash(path, false, 2f, true),
                WaterWhipVfx.lash(WaterWhipVfx.path(palm, tip, side, true, 0.5), false, 1f, false, true),
                WaterWhipVfx.hookSpray(tip, tip.add(1, 0, 0), 1.5f),
                WaterWhipVfx.kick(palm, tip, tip.add(0, 0, 4), 1f),
        };
        for (VfxSpec spec : liquid) {
            int blobs = 0;
            for (VfxSpec.Emitter e : spec.emitters()) {
                if (e.sprite() == VfxSprite.SPARK.id()) continue; // the bright crack glints, not droplets
                assertEquals(VfxSprite.BLOB.id(), e.sprite(), "no spray or mist cloud");
                assertTrue(WaterSplashRules.maxLife(e.lifetimeTicks()) <= WaterSplashRules.MAX_LIFE_TICKS, "life " + e.lifetimeTicks());
                assertTrue(WaterSplashRules.blobBlocks(0.2f, e.scale()) >= WaterSplashRules.MIN_BLOB_BLOCKS, "big: " + e.scale());
                blobs += e.baseCount();
            }
            assertTrue(blobs <= 2 * WaterSplashRules.MAX_BLOBS + 6, "a handful, not a cloud: " + blobs);
            assertTrue(spec.decals().isEmpty(), "nothing on the floor");
        }
        int hitBlobs = 0;
        for (VfxSpec.Emitter e : WaterWhipVfx.lash(path, false, 1f, true).emitters()) if (e.sprite() == VfxSprite.BLOB.id()) hitBlobs += e.baseCount();
        assertTrue(hitBlobs >= WaterSplashRules.MIN_BLOBS, "the hit throws the splash blobs: " + hitBlobs);
    }
}
