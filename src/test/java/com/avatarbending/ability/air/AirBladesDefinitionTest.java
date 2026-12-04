package com.avatarbending.ability.air;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.entity.air.AirProjectileConstruct;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Plan 4B Task 22: Air Blades (spec ability 14) - the family, the blade's numbers, its cues and its looks. */
class AirBladesDefinitionTest {
    private static final Vec3 NORTH = new Vec3(0, 0, -1);

    @Test
    void airBladesIsABladeAndTheStaffCrescent() {
        AirFamilyAssert.assertFamily(AirBlades.ID, AirBlades.STAFF, null);
        assertEquals(MasteryTier.ADEPT, AirTuning.of(AirBlades.ID).tier(), "R-BRACKET-TIER: master bracket, ADEPT");
        assertEquals(MasteryTier.ADEPT, AirTuning.of(AirBlades.STAFF).tier());
        assertTrue(AirTuning.of(AirBlades.ID).charged() && AirTuning.of(AirBlades.STAFF).charged(), "hold: cuts through");
    }

    @Test
    void aTapCutsOneBlockAndAFullHoldCutsThroughFive() {
        assertEquals(1, AirBlades.cutsThrough(0f));
        assertEquals(3, AirBlades.cutsThrough(0.5f));
        assertEquals(5, AirBlades.cutsThrough(1f));
        assertEquals(1, AirBlades.cutsThrough(Float.NaN), "a broken charge is a tap");
        assertEquals(1, AirBlades.blade(NORTH, 0f, false, 1f, 1f).editBudget());
        assertEquals(5, AirBlades.blade(NORTH, 1f, false, 1f, 1f).editBudget());
    }

    @Test
    void theBladeIsAThinCuttingEdge() {
        AirProjectileConstruct.Params b = AirBlades.blade(NORTH, 0f, false, 1f, 1f);
        assertEquals(AirProjectileConstruct.Shape.BLADE, b.shape());
        assertTrue(b.cuts() && b.shears(), "cuts timber and soft stone, shears plants");
        assertTrue(b.halfWidth() < 0.5f && b.halfHeight() <= 0.1f, "a thin edge");
        assertFalse(b.pierce(), "spent on the first creature it strikes");
        assertFalse(b.deflects() || b.gusts(), "a blade cuts; it does not gust");
        assertTrue(AirBlades.blade(NORTH, 1f, false, 1f, 1f).damage() > b.damage(), "a hold cuts harder");
    }

    @Test
    void theStaffCrescentIsLongerSharperAndThreeWide() {
        AirProjectileConstruct.Params hand = AirBlades.blade(NORTH, 0f, false, 1f, 1f);
        AirProjectileConstruct.Params staff = AirBlades.blade(NORTH, 0f, true, 1f, 1f);
        assertEquals(1, Math.round(staff.halfWidth()), "one neighbour each side: a three-wide row");
        assertTrue(staff.halfWidth() >= 1f, "wide enough for passThrough to cut the neighbours");
        assertTrue(staff.pierce(), "it reaps through everyone in its arc");
        assertTrue(staff.range() > hand.range() && staff.damage() > hand.damage(), "longer and sharper");
        assertEquals(3, staff.editBudget(), "one full row on a tap");
        assertEquals(15, AirBlades.blade(NORTH, 1f, true, 1f, 1f).editBudget(), "five rows at a full hold");
        AirProjectileConstruct.Params focused = AirBlades.blade(NORTH, 0f, true, 1.3f, 1.2f);
        assertEquals(staff.range() * 1.3, focused.range(), 1e-4);
        assertEquals(staff.damage() * 1.2f, focused.damage(), 1e-4f);
    }

    @Test
    void everyBeatHasItsOwnCue() {
        assertEquals("air_windup_gather", AirLinks.cueFor(AirBlades.ID, AirBlades.ID, AirLinks.Phase.WINDUP).name());
        assertEquals("air_blades_release", AirLinks.cueFor(AirBlades.ID, AirBlades.ID, AirLinks.Phase.RELEASE).name());
        assertEquals("air_blades_impact", AirLinks.cueFor(AirBlades.ID, AirBlades.ID, AirLinks.Phase.IMPACT).name());
        assertEquals("air_blades_release", AirLinks.cueFor(AirBlades.STAFF, AirBlades.ID, AirLinks.Phase.RELEASE).name());
        assertEquals("air_blades_impact", AirLinks.cueFor(AirBlades.STAFF, AirBlades.ID, AirLinks.Phase.IMPACT).name());
    }

    // ------------------------------------------------------------------ looks

    private static void assertAir(VfxSpec spec) {
        assertTrue(spec.heatSources().isEmpty(), "no heat");
        assertTrue(spec.emitters().stream().noneMatch(e -> VfxSpec.FLAME_EMBER.equals(e.sprite())), "air is never fire");
    }

    @Test
    void theKnifeHandLeavesADiagonalSlash() {
        VfxSpec r = AirVfx.bladeRelease(new Vec3(0, 1.3, -0.5), NORTH, 0.35f, 0f, false);
        assertAir(r);
        List<Vec3> slash = r.ribbons().get(0).points();
        Vec3 top = slash.get(0), bottom = slash.get(slash.size() - 1);
        assertTrue(top.y - bottom.y > 0.8, "it drops");
        assertTrue(Math.abs(top.x - bottom.x) > 0.6, "on a diagonal");
        assertTrue(r.ribbons().get(0).width() <= 0.15f, "a thin razor edge");
        assertTrue(r.emitters().stream().anyMatch(e -> AirVfx.CRIT.equals(e.sprite())), "sparks along the cut");
        assertTrue(r.emitters().stream().noneMatch(e -> AirVfx.DUST.equals(e.sprite())), "the cut is made by stopping");
    }

    @Test
    void theStaffLeavesALongFlatReapingCrescent() {
        VfxSpec r = AirVfx.bladeRelease(new Vec3(0, 1.3, -0.5), NORTH, 1.2f, 0f, true);
        assertAir(r);
        List<Vec3> arc = r.ribbons().get(0).points();
        double span = arc.stream().mapToDouble(v -> v.x).max().orElse(0) - arc.stream().mapToDouble(v -> v.x).min().orElse(0);
        assertTrue(span >= 2.5, "a long crescent, " + span);
        assertTrue(r.ribbons().get(0).width() <= 0.2f, "still a razor, not a gust");
    }

    @Test
    void theFlyingBladeIsAThinRazorCrescent() {
        VfxSpec f = AirVfx.bladeFlight(0.35f, NORTH, 0.5f);
        assertAir(f);
        assertTrue(!f.hasAnchorTrail(), "fight feel 2.4: no trail behind the crescent");
        assertEquals(1, f.ribbons().size(), "ONE stroke: a single bright edge, no echoes or wake");
        assertTrue(f.meshes().isEmpty() && f.emitters().isEmpty(), "nothing else: the bold body is the entity's");
        assertTrue(f.ribbons().get(0).lifetimeTicks() >= 3 && f.ribbons().get(0).lifetimeTicks() <= 5, "lives 3-5 ticks");
        for (VfxSpec.Emitter e : f.emitters()) {
            assertTrue(e.baseCount() >= 1 && e.baseCount() <= 6, "sustained per-tick counts stay small");
        }
        VfxSpec wide = AirVfx.bladeFlight(1.2f, NORTH, 0.5f);
        List<Vec3> edge = wide.ribbons().stream().filter(rb -> !rb.isAnchorTrail()).findFirst().orElseThrow().points();
        assertEquals(2.4, Math.abs(edge.get(edge.size() - 1).x - edge.get(0).x), 1e-6, "the staff crescent spans its width (its hit width)");
    }

    @Test
    void aBladeImpactIsASharpCutNotTheSoftBurst() {
        VfxSpec i = AirVfx.bladeImpact(new Vec3(0, 1, -4), NORTH, 0.5f);
        assertAir(i);
        assertTrue(i.meshes().stream().anyMatch(m -> m.kind() == com.avatarbending.primitive.MeshKind.RING && m.length() <= 0.08f),
                "a thin bright ring");
        assertTrue(i.meshes().stream().noneMatch(m -> m.kind() == com.avatarbending.primitive.MeshKind.FLASH
                || m.kind() == com.avatarbending.primitive.MeshKind.SHOCKWAVE), "none of the soft generic burst");
        assertEquals(1, i.ribbons().size(), "ONE slash across the point");
        assertTrue(i.meshes().stream().anyMatch(m -> m.kind() == com.avatarbending.primitive.MeshKind.CRESCENT && m.lifetimeTicks() >= 3
                        && m.lifetimeTicks() <= 5 && m.ramp() == com.avatarbending.primitive.VfxRamp.AIR_STREAK && m.length() >= 0.4f),
                "a bold crescent stays where the blade spent itself for 3-5 ticks");
        assertTrue(i.emitters().stream().anyMatch(e -> AirVfx.CRIT.equals(e.sprite())), "sparks along the cut");
    }

    @Test
    void aCutShowsASlashAndChips() {
        VfxSpec c = AirVfx.bladeCut(new Vec3(0.5, 2.5, -4.5), NORTH);
        assertAir(c);
        assertFalse(c.ribbons().isEmpty(), "the slash across the cut");
        assertTrue(c.emitters().stream().anyMatch(e -> AirVfx.DUST.equals(e.sprite()) && e.ramp() == com.avatarbending.primitive.VfxRamp.AIR_BEIGE && e.axis().normalize().z < -0.9),
                "chips flung along the heading");
    }
}
