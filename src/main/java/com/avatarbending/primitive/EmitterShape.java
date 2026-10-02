package com.avatarbending.primitive;

/**
 * Where an emitter's particles appear and which way they move (master spec 5.2 "emitter shape").
 * Geometry per shape - all positions world-space; {@code axis} and {@code radius} come from the
 * emitter; {@code speed} is the initial speed in blocks/tick. See {@link EmitterSampling}.
 *
 * <ul>
 *   <li>{@link #POINT}: at {@code origin}, jittered within +-radius per axis; moves in a random
 *       direction (omnidirectional puff). {@code axis} unused.</li>
 *   <li>{@link #LINE}: evenly from {@code origin} to {@code origin + axis} (sample i of n sits at
 *       fraction (i+1)/n), jittered +-radius; moves along {@code axis}.</li>
 *   <li>{@link #CONE}: at {@code origin} (jittered +-radius); moves in a random direction within
 *       the half-angle of {@code axis} (a jet / breath / spray).</li>
 *   <li>{@link #SPHERE}: uniformly inside the ball of {@code radius}; moves radially outward
 *       (an impact burst / explosion). {@code axis} unused.</li>
 *   <li>{@link #RING}: evenly spaced on the circle of {@code radius} in the plane normal to
 *       {@code axis}; moves radially outward in that plane (a shockwave / fire ring).</li>
 * </ul>
 * A zero-length {@code axis} falls back to world up. Wire ids are explicit and must never be
 * reused.
 */
public enum EmitterShape {
    POINT(0), LINE(1), CONE(2), SPHERE(3), RING(4);

    private final int wireId;

    EmitterShape(int wireId) { this.wireId = wireId; }

    public int wireId() { return wireId; }

    /** @return the shape with this wire id, or {@code null} if none (the decoder rejects it). */
    public static EmitterShape byWireId(int id) {
        for (EmitterShape s : values()) if (s.wireId == id) return s;
        return null;
    }
}
