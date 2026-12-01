package com.avatarbending.ability.air;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.bending.AirLinks;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Plan 4B Task 25 (ruling R-SUFFOCATE): Yangchen's suffocation - master only, never lethal, its cues and looks. */
class YangchenSuffocationDefinitionTest {
    private static final Path SOURCE = Paths.get("src", "main", "java", "com", "avatarbending", "ability", "air",
            "YangchenSuffocation.java");

    @Test
    void itIsASingleMasterOnlyTechnique() {
        AirFamilyAssert.assertFamily(YangchenSuffocation.ID, null, null);
        assertEquals(MasteryTier.MASTER, AirTuning.of(YangchenSuffocation.ID).tier());
        assertTrue(AirTuning.of(YangchenSuffocation.ID).charged(), "the hold lengthens the channel");
        assertTrue(AirTuning.of(YangchenSuffocation.ID).drainPerTick() > 0f, "a channel that drains chi");
        assertTrue(AirTuning.offensive(YangchenSuffocation.ID), "it hinders a creature: the bender is not passive");
    }

    @Test
    void theSourceNeverHarms() throws IOException {
        String src = Files.readString(SOURCE, StandardCharsets.UTF_8);
        for (String forbidden : new String[] {"hurt(", "setAirSupply", "kill(", "setHealth", "damageSources", "POISON",
                "WITHER", "HARM", "DamageSource"}) {
            assertFalse(src.contains(forbidden), "R-SUFFOCATE: never lethal, the source mentions " + forbidden);
        }
    }

    @Test
    void theCostIsHeavyAndTheHoldIsBounded() {
        assertEquals(15f, YangchenSuffocation.ATTACHMENT_COST, "heavy attachment cost");
        assertEquals(YangchenSuffocation.BASE_TICKS, YangchenSuffocation.holdTicks(0f));
        assertEquals(YangchenSuffocation.BASE_TICKS + YangchenSuffocation.HELD_TICKS, YangchenSuffocation.holdTicks(1f));
        assertEquals(YangchenSuffocation.BASE_TICKS, YangchenSuffocation.holdTicks(Float.NaN), "a broken charge is a tap");
        assertEquals(YangchenSuffocation.BASE_TICKS + YangchenSuffocation.HELD_TICKS, YangchenSuffocation.holdTicks(5f));
    }

    @Test
    void itsBeatsHaveTheirCues() {
        assertEquals("yangchen_suffocation_release",
                AirLinks.cueFor(YangchenSuffocation.ID, YangchenSuffocation.ID, AirLinks.Phase.RELEASE).name());
        assertEquals("air_channel_loop",
                AirLinks.cueFor(YangchenSuffocation.ID, YangchenSuffocation.ID, AirLinks.Phase.LOOP).name());
    }

    // ------------------------------------------------------------------ looks

    private static void assertAir(VfxSpec spec) {
        assertTrue(spec.heatSources().isEmpty(), "no heat");
        assertTrue(spec.emitters().stream().noneMatch(e -> VfxSpec.FLAME_EMBER.equals(e.sprite())), "air is never fire");
        assertTrue(spec.emitters().stream().noneMatch(e -> AirVfx.DUST.equals(e.sprite())), "a quiet technique, no dust");
    }

    @Test
    void theClosingPalmDrawsAirIn() {
        VfxSpec r = AirVfx.suffocationRelease(new Vec3(0, 1.3, -0.9), new Vec3(0, 0, -1), 1f);
        assertAir(r);
        assertTrue(r.emitters().stream().anyMatch(e -> AirVfx.WISP.equals(e.sprite()) && e.speed() < 0f),
                "wisps drawn into the palm");
        assertTrue(r.emitters().stream().anyMatch(e -> AirVfx.SWIRL.equals(e.sprite())), "the closing twist");
    }

    @Test
    void theHeldSphereStreamsAirOutOfTheHeadToThePalm() {
        Vec3 head = new Vec3(0, 1.7, 0);
        Vec3 toPalm = new Vec3(0, -0.4, -5);
        VfxSpec h = AirVfx.suffocationHold(head, toPalm, 0.55f);
        assertAir(h);
        assertFalse(h.hasAnchorTrail());
        for (VfxSpec.Emitter e : h.emitters()) {
            assertTrue(e.baseCount() >= 1 && e.baseCount() <= 6, "sustained per-tick counts stay small");
        }
        long rings = h.emitters().stream().filter(e -> AirVfx.SWIRL.equals(e.sprite())).count();
        assertEquals(2, rings, "two narrow rings trace the sphere round the head");
        assertTrue(h.emitters().stream().filter(e -> AirVfx.SWIRL.equals(e.sprite()))
                .allMatch(e -> Math.abs(e.origin().y - head.y) < 0.5), "the sphere sits on the head");
        Vec3 dir = toPalm.normalize();
        assertTrue(h.emitters().stream().anyMatch(e -> AirVfx.STREAK.equals(e.sprite()) && e.speed() > 0f
                && e.axis().normalize().dot(dir) > 0.99), "air streams OUT of the head toward the palm");
        // Ribbons flow first point -> last (AirLook): the thread starts at the head and ENDS in the hand.
        List<Vec3> thread = h.ribbons().get(0).points();
        assertEquals(0.0, thread.get(thread.size() - 1).distanceTo(head.add(toPalm)), 1e-6, "the thread ends in the bender's hand");
        assertTrue(thread.get(0).distanceTo(head) < 0.7, "and starts at the head");
        assertTrue(h.ribbons().get(0).width() <= 0.05f, "a faint thread, not a gust");
    }

    @Test
    void thePalmReceivesTheDrawnAir() {
        Vec3 palm = new Vec3(0, 1.3, -0.6);
        VfxSpec p = AirVfx.suffocationPalm(palm, new Vec3(0, 0, -5));
        assertAir(p);
        assertTrue(p.emitters().stream().anyMatch(e -> AirVfx.WISP.equals(e.sprite()) && e.axis().z > 0.9),
                "wisps run back toward the palm");
        for (VfxSpec.Emitter e : p.emitters()) {
            assertTrue(e.baseCount() >= 1 && e.baseCount() <= 6, "sustained per-tick counts stay small");
        }
    }
}
