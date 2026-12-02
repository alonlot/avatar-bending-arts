package com.avatarbending.client.earth;

/**
 * One axis-aligned box in arm-local model pixels (the arm cube is x -3..1 for the right arm, y -2..10,
 * z -2..2; y grows down, -z is the front), given by its minimum corner and size. Pure data.
 */
record ArmBox(float x, float y, float z, float sx, float sy, float sz) {
    float centreZ() { return z + sz / 2f; }

    float volume() { return sx * sy * sz; }

    /** The same box on the left arm: mirrored about the body's mid-plane (x = 0 in arm space). */
    ArmBox mirrored() {
        return new ArmBox(-(x + sx), y, z, sx, sy, sz);
    }

    /** This box scaled about the point (px, py, pz). */
    ArmBox scaledAbout(float k, float px, float py, float pz) {
        return new ArmBox(px + (x - px) * k, py + (y - py) * k, pz + (z - pz) * k, sx * k, sy * k, sz * k);
    }
}
