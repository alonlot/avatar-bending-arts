package com.avatarbending.client.earth;

import java.util.ArrayList;
import java.util.List;

/**
 * Box layout of the Earth Gauntlet's stone fist (pure, unit-testable; drawn by {@link EarthGauntletLayer}).
 * Right-arm pixels, see {@link ArmBox}. The outline is a thin sleeve that tapers to the wrist and a much
 * bigger knuckle block built from stacked boxes of changing width (so the silhouette is round, not a slab),
 * with a row of knuckle studs on the front and a thumb nub on the inner side. The whole fist sits forward
 * of the wrist and is tilted forward about the wrist, so the chambered fist reads in front of the hip.
 */
final class FistGeometry {
    private FistGeometry() {}

    /** Wrist pivot of the fist (arm px). */
    static final float WRIST_Y = 9.0f;
    /** Forward (-z) shift of the knuckle block against the forearm axis. */
    static final float FIST_FORWARD = 4.0f;
    /** The fist is pitched this many degrees about the wrist (negative = knuckles forward and up). */
    static final float FIST_PITCH_DEG = -48f;
    private static final float AX = -1f; // right arm centre x

    /** Forearm sleeve, elbow end to wrist: stepped taper. */
    static List<ArmBox> sleeve(boolean right) {
        List<ArmBox> out = new ArrayList<>();
        out.add(centred(6.6f, 3.0f, 5.6f, 2.6f, 0f));
        out.add(centred(5.6f, 5.6f, 5.0f, 2.0f, 0f));
        out.add(centred(4.6f, 7.6f, 4.2f, 1.6f, 0f));
        return orient(out, right);
    }

    /** Knuckle block, studs and thumb nub, drawn in the pitched frame (after {@link #FIST_PITCH_DEG}). */
    static List<ArmBox> fist(boolean right) {
        List<ArmBox> out = new ArrayList<>();
        float z = -FIST_FORWARD;
        // stacked, widest at mid height: 7 / 9 / 10.5 / 9 / 7 wide gives the rounded outline
        out.add(centred(7.0f, 8.4f, 6.2f, 1.0f, z));
        out.add(centred(9.0f, 9.4f, 7.6f, 1.2f, z));
        out.add(centred(10.5f, 10.6f, 8.2f, 2.0f, z));
        out.add(centred(9.0f, 12.6f, 7.6f, 1.2f, z));
        out.add(centred(7.0f, 13.8f, 6.2f, 1.0f, z));
        // knuckle studs across the front of the fist
        float[] lift = {1.0f, 1.5f, 1.3f, 0.9f};
        float studW = 2.0f;
        float front = z - 8.2f / 2f;
        for (int i = 0; i < 4; i++) {
            float x = AX - 4f + studW * i + 0.1f;
            out.add(new ArmBox(x, 10.4f, front - lift[i], studW - 0.2f, 2.2f, lift[i] + 0.6f));
        }
        // thumb nub: on the inner side, pointing forward
        out.add(new ArmBox(AX + 4.6f, 10.2f, z - 3.4f, 2.4f, 2.4f, 4.2f));
        return orient(out, right);
    }

    /** Boxes of {@link #fist} drawn in a lighter stone over the rock texture (caps, studs, thumb) so the fist has contrast. */
    static boolean accent(int index) {
        return index == 0 || index == 4 || index >= 5;
    }

    private static List<ArmBox> orient(List<ArmBox> boxes, boolean right) {
        if (right) return boxes;
        List<ArmBox> out = new ArrayList<>(boxes.size());
        for (ArmBox b : boxes) out.add(b.mirrored());
        return out;
    }

    /** Widest box of the list (x extent). */
    static float maxWidth(List<ArmBox> boxes) {
        float w = 0f;
        for (ArmBox b : boxes) w = Math.max(w, b.sx());
        return w;
    }

    /** Volume-weighted centre z of the boxes (negative = forward). */
    static float centreOfMassZ(List<ArmBox> boxes) {
        double v = 0, m = 0;
        for (ArmBox b : boxes) { v += b.volume(); m += b.volume() * b.centreZ(); }
        return v == 0 ? 0f : (float) (m / v);
    }

    /** Growth of the fist over the first ticks: eased 0..1. */
    static float grow(float ageTicks, float growTicks) {
        float t = Math.max(0f, Math.min(1f, ageTicks / growTicks));
        return 1f - (1f - t) * (1f - t);
    }

    private static ArmBox centred(float width, float y, float depth, float height, float zCentre) {
        return new ArmBox(AX - width / 2f, y, zCentre - depth / 2f, width, height, depth);
    }
}
