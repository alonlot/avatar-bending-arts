package com.avatarbending.vfx.air;

import com.avatarbending.AvatarBending;
import net.minecraft.resources.ResourceLocation;

/**
 * Air's own particle sprites (Plan 4B Task 4), each a registered particle type with its own frames
 * ({@code build_scripts/air/gen_air_sprites.py}) and its own motion. An {@code AirVfx} emitter names
 * one by {@link #id()}; the ramp ({@code AirRamps}) tints the greyscale frames. Ids are prefixed
 * {@code air_} so they never collide with the element-neutral sheets of the vfx-engine lane.
 *
 * <p>The motion maths lives here (pure, testable) and the client particle only calls it:
 * <ul>
 *   <li>{@link #WISP} - a soft curled wisp of moving air: drifts, curls gently (random hand), grows, fades.</li>
 *   <li>{@link #STREAK} - a long thin wind line rolled to lie along its own velocity.</li>
 *   <li>{@link #SWIRL} - a vortex arc. Spawned on a horizontal ring with a radial velocity of
 *       {@link #orbitSpeed(double) orbitSpeed(r)}, it turns that into a counter-clockwise (from above,
 *       the Air Nomad spiral) ORBIT of radius r around the ring's centre, and rises slowly.</li>
 *   <li>{@link #DUST} - grit kicked up at the feet: spirals outward counter-clockwise and settles.</li>
 *   <li>{@link #CLOUD} - a soft, lumpy, nearly opaque billow puff (the show's cel-shaded gust body): drifts, grows, rises a little.</li>
 * </ul>
 */
public enum AirSprite {
    //     path      frames turn/tick startTurn  randomHand aligned friction gravity growth size
    WISP("air_wisp", 8, 0.07f, 0.0, true, false, 0.90f, -0.05f, 0.9f, 0.40f),
    STREAK("air_streak", 6, 0.0f, 0.0, false, true, 0.95f, 0.0f, 0.3f, 0.70f),
    SWIRL("air_swirl", 6, AirSprite.SWIRL_TURN, Math.PI / 2 + AirSprite.SWIRL_TURN / 2.0, false, true, 1.0f, -0.06f, 0.2f, 0.55f),
    DUST("air_dust", 4, 0.06f, Math.toRadians(50), false, false, 0.92f, -0.03f, 0.5f, 0.16f),
    CLOUD("air_cloud", 4, 0.03f, 0.0, true, false, 0.90f, -0.015f, 0.55f, 0.50f);

    /** The swirl's turn per client tick (radians): one revolution in about 1.4 s. */
    public static final float SWIRL_TURN = 0.22f;

    private final String path;
    private final int frames;
    private final float turnPerTick;
    private final double startTurn;
    private final boolean randomHand;
    private final boolean alignedToVelocity;
    private final float friction;
    private final float gravity;
    private final float growth;
    private final float baseSize;
    private final ResourceLocation id;

    AirSprite(String path, int frames, float turnPerTick, double startTurn, boolean randomHand,
              boolean alignedToVelocity, float friction, float gravity, float growth, float baseSize) {
        this.path = path;
        this.frames = frames;
        this.turnPerTick = turnPerTick;
        this.startTurn = startTurn;
        this.randomHand = randomHand;
        this.alignedToVelocity = alignedToVelocity;
        this.friction = friction;
        this.gravity = gravity;
        this.growth = growth;
        this.baseSize = baseSize;
        this.id = new ResourceLocation(AvatarBending.MODID, path);
    }

    public ResourceLocation id() { return id; }
    public String path() { return path; }
    /** Frame count; matches the textures listed in {@code particles/<path>.json}. */
    public int frames() { return frames; }
    /** True if the quad is rolled so the texture's horizontal axis follows the velocity. */
    public boolean alignedToVelocity() { return alignedToVelocity; }
    /** Vanilla {@code Particle.friction} (velocity kept per tick). */
    public float friction() { return friction; }
    /** Vanilla {@code Particle.gravity} (negative rises). */
    public float gravity() { return gravity; }
    /** Size grows from 1x to (1 + growth)x over life. */
    public float growth() { return growth; }
    /** Quad half-size in blocks at scale 1. */
    public float baseSize() { return baseSize; }

    /**
     * The radial ring speed that makes a {@link #SWIRL} orbit a ring of {@code radius}: the particle
     * moves one chord per tick and turns {@link #SWIRL_TURN}, so it traces a polygon whose
     * circumradius is {@code speed / (2 sin(turn/2))}.
     */
    public static float orbitSpeed(double radius) {
        return (float) (Math.max(0.0, radius) * 2.0 * Math.sin(SWIRL_TURN / 2.0));
    }

    /** -1 or +1: the hand this particle curls with ({@code coin} in 0..1). Fixed CCW (+1) unless random. */
    public int hand(double coin) { return randomHand && coin < 0.5 ? -1 : 1; }

    /** At spawn: turns the horizontal part of {@code vel} (x, y, z) by the start angle, counter-clockwise from above. */
    public void startInto(double[] vel, int hand) { rotate(vel, startTurn * hand); }

    /** Each tick: turns the horizontal part of {@code vel} by this sprite's turn rate, counter-clockwise from above. */
    public void turnInto(double[] vel, int hand) { rotate(vel, turnPerTick * hand); }

    /** Counter-clockwise seen from +Y (the PushMath convention: at +X the tangent is -Z). */
    static void rotate(double[] vel, double angle) {
        if (angle == 0.0) return;
        double c = Math.cos(angle), s = Math.sin(angle);
        double x = vel[0], z = vel[2];
        vel[0] = x * c + z * s;
        vel[2] = -x * s + z * c;
    }

    public static AirSprite byId(ResourceLocation id) {
        for (AirSprite s : values()) if (s.id.equals(id)) return s;
        return null;
    }
}
