package com.avatarbending.core.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.water.WaterProjectileVfx;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.ProjectileMath;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The crescent water blade (round-1 item 03): arc geometry, speed, soft-block budget, sweep hits, the flight look. */
class WaterCrescentRulesTest {
    private static double dist(double[] a, double[] b) {
        return Math.sqrt(Math.pow(a[0] - b[0], 2) + Math.pow(a[1] - b[1], 2) + Math.pow(a[2] - b[2], 2));
    }

    @Test
    void theBladeIsAnEightPointArcOfOneBlockRadiusAndOneTwentyDegrees() {
        assertEquals(8, WaterCrescentRules.POINTS);
        double[][] arc = WaterCrescentRules.arcPoints(0, 0, 1);
        assertEquals(8, arc.length);
        // every point lies on a circle of radius 1 whose centre is one block behind the tip
        double[] centre = {0, 0, -WaterCrescentRules.RADIUS};
        for (double[] p : arc) assertEquals(WaterCrescentRules.RADIUS, dist(p, centre), 1e-9, "on the unit circle");
        // the wing tips are 120 degrees apart as seen from the centre
        double[] a = {arc[0][0] - centre[0], arc[0][1] - centre[1], arc[0][2] - centre[2]};
        double[] b = {arc[7][0] - centre[0], arc[7][1] - centre[1], arc[7][2] - centre[2]};
        double cos = a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
        assertEquals(120.0, Math.toDegrees(Math.acos(cos)), 1e-6);
        assertEquals(2 * Math.sin(Math.toRadians(60)), dist(arc[0], arc[7]), 1e-9, "chord of a 120 degree arc");
        assertEquals(WaterCrescentRules.chord(), dist(arc[0], arc[7]), 1e-9);
    }

    @Test
    void theLeadingEdgeIsConvexAndTheWingsTrailBehind() {
        double[][] arc = WaterCrescentRules.arcPoints(0, 0, 1);
        double tip = Math.max(arc[3][2], arc[4][2]);
        assertTrue(tip > arc[0][2] && tip > arc[7][2], "the middle leads, the wings trail");
        assertEquals(WaterCrescentRules.sweepBack(), tip - arc[0][2], 0.02);
        assertEquals(0.5, WaterCrescentRules.sweepBack(), 1e-9);
    }

    @Test
    void theBladeIsRolledOffTheHorizontalSoItShowsFromBehind() {
        double[][] fr = WaterCrescentRules.frame(0, 0, 1, WaterCrescentRules.TILT_DEGREES);
        assertEquals(1.0, fr[0][2], 1e-9);
        double lift = Math.toDegrees(Math.asin(Math.abs(fr[1][1])));
        assertEquals(WaterCrescentRules.TILT_DEGREES, lift, 1e-6);
        // forward, wing and normal are mutually perpendicular unit vectors
        for (int i = 0; i < 3; i++) {
            double len = Math.sqrt(fr[i][0] * fr[i][0] + fr[i][1] * fr[i][1] + fr[i][2] * fr[i][2]);
            assertEquals(1.0, len, 1e-9);
            for (int j = i + 1; j < 3; j++) {
                assertEquals(0.0, fr[i][0] * fr[j][0] + fr[i][1] * fr[j][1] + fr[i][2] * fr[j][2], 1e-9);
            }
        }
    }

    @Test
    void aStraightUpHeadingAndAZeroHeadingStillGiveAFrame() {
        double[][] up = WaterCrescentRules.frame(0, 1, 0, 35);
        assertEquals(1.0, up[1][0] * up[1][0] + up[1][1] * up[1][1] + up[1][2] * up[1][2], 1e-9);
        double[][] zero = WaterCrescentRules.frame(0, 0, 0, 35);
        assertEquals(1.0, zero[0][2], 1e-9, "a zero heading flies +Z");
    }

    @Test
    void itFliesAtTwoBlocksATickWhichIsNotHitScan() {
        assertTrue(WaterCrescentRules.SPEED >= 1.5 && WaterCrescentRules.SPEED <= 3.0, "fight-feel speed band");
        assertTrue(WaterCrescentRules.flightTicks() >= 8, "a flight of several ticks, never one step");
        assertEquals(14, WaterCrescentRules.flightTicks());
        assertEquals(0.25, WaterCrescentRules.WIDTH, 1e-9);
    }

    @Test
    void aCreatureTheArcSweepsThroughIsHitAtTheRightFraction() {
        double[] tip = {0, 0, 0};
        double[] step = {0, 0, 2};
        double[][] arc = WaterCrescentRules.arcPoints(0, 0, 1);
        // a box straight ahead of the tip, 1 block away: reached half way along the step (the tip leads)
        double t = WaterCrescentRules.entryFraction(arc, tip, step, new double[]{-0.3, -0.9, 1.0}, new double[]{0.3, 0.9, 1.6});
        assertTrue(t > 0.4 && t < 0.55, "ahead, first touched by the leading edge, t=" + t);
        // a box off to the side at the wing's reach is also hit (the arc is a wide blade, not a point)
        double side = WaterCrescentRules.chord() * 0.5 - 0.1;
        double[][] fr = WaterCrescentRules.frame(0, 0, 1, WaterCrescentRules.TILT_DEGREES);
        double wx = fr[1][0] * side, wy = fr[1][1] * side;
        double wide = WaterCrescentRules.entryFraction(arc, tip, step,
                new double[]{wx - 0.2, wy - 0.2, 1.0}, new double[]{wx + 0.2, wy + 0.2, 1.6});
        assertTrue(wide >= 0, "a creature at the wing is cut too");
        // a box well outside the arc's width is missed
        double miss = WaterCrescentRules.entryFraction(arc, tip, step, new double[]{4, -0.5, 1.0}, new double[]{5, 0.5, 1.6});
        assertEquals(ProjectileMath.MISS, miss, 0.0);
        // a box behind the blade is missed
        double behind = WaterCrescentRules.entryFraction(arc, tip, step, new double[]{-0.3, -0.9, -3.0}, new double[]{0.3, 0.9, -2.0});
        assertEquals(ProjectileMath.MISS, behind, 0.0);
    }

    @Test
    void theEditBudgetCapsTheCuts() {
        assertEquals(12, WaterCrescentRules.EDIT_BUDGET);
        assertEquals(5, WaterCrescentRules.cutsAllowed(5, 12));
        assertEquals(3, WaterCrescentRules.cutsAllowed(5, 3));
        assertEquals(0, WaterCrescentRules.cutsAllowed(5, 0));
        assertEquals(0, WaterCrescentRules.cutsAllowed(5, -2));
    }

    @Test
    void theSoftBlockListMatchesTheDataTagAndNeverHoldsStoneOrMetal() throws Exception {
        List<String> tag = new ArrayList<>();
        try (InputStream in = getClass().getResourceAsStream("/data/avatarbending/tags/blocks/water_cuttable.json")) {
            assertNotNull(in, "the water_cuttable tag exists");
            JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonArray values = json.getAsJsonArray("values");
            for (JsonElement e : values) tag.add(e.getAsString());
        }
        assertEquals(WaterCrescentRules.SOFT_VALUES, tag, "the rules and the tag list the same blocks");
        for (String v : tag) {
            assertTrue(!v.contains("stone") && !v.contains("iron") && !v.contains("planks") && !v.contains("log"),
                    "soft blocks only: " + v);
        }
        assertTrue(tag.contains("#minecraft:leaves") && tag.contains("minecraft:vine") && tag.contains("#minecraft:wool")
                && tag.contains("minecraft:chain"), "leaves, vines, wool and chains");
    }

    @Test
    void theFlightLookIsAWhiteEdgeCrescentInTheBladesPlaneWithSpray() {
        VfxSpec spec = WaterProjectileVfx.crescentFlight(new Vec3(0, 0, 1));
        assertEquals(1, spec.meshes().size());
        VfxSpec.Mesh edge = spec.meshes().get(0);
        assertEquals(MeshKind.CRESCENT, edge.kind());
        assertEquals(120f, edge.arcDegrees(), 1e-6);
        assertEquals((float) WaterCrescentRules.RADIUS, edge.radius(), 1e-6);
        assertEquals((float) WaterCrescentRules.EDGE_WIDTH, edge.length(), 1e-6);
        assertTrue(edge.intensity() > 1.5f, "a bright leading edge");
        double[][] fr = WaterCrescentRules.frame(0, 0, 1, WaterCrescentRules.TILT_DEGREES);
        assertEquals(0.0, edge.axis().x * fr[1][0] + edge.axis().y * fr[1][1] + edge.axis().z * fr[1][2], 1e-6,
                "the mesh lies in the plane the wing spans");
        assertEquals(1.0, edge.side().z, 1e-6, "its middle points the way it flies");
        assertTrue(spec.emitters().isEmpty(), "no droplet clouds in flight (clean VFX)");
        assertTrue(!WaterProjectileVfx.crescentImpact(new Vec3(0, 1, 0), new Vec3(0, 1, 0)).emitters().isEmpty(), "a clean splash on impact");
    }
}
