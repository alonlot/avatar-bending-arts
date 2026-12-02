package com.avatarbending.world.earth;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.earth.LavabendingRules;
import com.avatarbending.primitive.DecalKind;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.VfxSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;

/**
 * Every visual of Lavabending in ONE place (disc, column, moat, cool to stone), built on the VFX toolkit
 * from the shared beats of {@link LavaLook}: emissive EMBER and SPARK particles, LAVA ribbons for the
 * streams and the bloom pass, because molten rock is a light source and a fluid, not a block. The
 * builders are pure data (they return a {@link VfxSpec}); the {@code play...} methods send one-shots
 * to everyone near, and the constructs hold the anchored specs ({@link #discFlight}, {@link #column},
 * {@link #moatPools}, {@link #moatAmbient}) through their own emitter. Nothing here changes gameplay.
 *
 * <p>Timing: nothing here is sent from inside the cast itself (that would put the spec behind the
 * client's cast-start delay of the DISC strike, 18 ticks). The windup, the release and the column's
 * aim glow are scheduled by the ability, and the eruption and the moat are played by the constructs
 * the moment the server strikes, so the column shows at its own 10 tick strike.
 */
public final class LavabendingVfx {
    /** How far the flying disc's spin axis leans from vertical, so it reads as a whirling blade from behind. */
    public static final double DISC_TILT_DEGREES = 50.0;
    /** How bright a molten moat cell is drawn (the pre-staged bright squares were the target). */
    public static final float MOAT_POOL_INTENSITY = 1.0f;
    /** Moat cells drawn per held pool effect (the mesh cap per spec is 16). */
    public static final int POOL_CHUNK = 12;
    /** Ticks before a moat ends in which its crust spreads. */
    public static final int MOAT_COOLING_TICKS = 60;
    /**
     * Height of a molten cell's surface above the bottom of its hole (the hole is one block deep): just
     * under the surrounding blocks' tops. Lower than this the neighbours hide most of it from a low camera
     * and the ring shows as thin slits.
     */
    static final double POOL_SURFACE = 0.98;

    private static final Vec3 UP = LavaLook.UP;

    private LavabendingVfx() {}

    private static void play(ServerLevel level, Vec3 at, VfxSpec spec) {
        EarthLook.play(level, at, spec);
    }

    /** A unit horizontal vector to the right of {@code look} (the casting hand's side), never zero. */
    static Vec3 rightOf(Vec3 look) {
        Vec3 h = new Vec3(look.x, 0, look.z);
        if (h.lengthSqr() < 1e-9) return new Vec3(1, 0, 0);
        h = h.normalize();
        return new Vec3(-h.z, 0, h.x);
    }

    /** The flat palm in front of the chest, a little to the casting side. */
    public static Vec3 palmOf(ServerPlayer player) {
        Vec3 look = player.getLookAngle();
        Vec3 h = new Vec3(look.x, 0, look.z);
        h = h.lengthSqr() < 1e-9 ? new Vec3(0, 0, 1) : h.normalize();
        return player.position().add(0, 1.0, 0).add(h.scale(0.55)).add(rightOf(look).scale(0.2));
    }

    // ---------------------------------------------------------------- disc

    /** Chips rise from the ground to the palm and melt into a spinning disc (tick 0 .. spin-up). */
    public static void windup(ServerPlayer player, ServerLevel level, int tick, int spinUpTicks) {
        Vec3 palm = palmOf(player);
        play(level, palm, LavaLook.gather(VfxSpec.builder(), player.position(), palm, tick, spinUpTicks,
                rightOf(player.getLookAngle())).build());
    }

    /** The sidearm flick: the disc leaves the palm with a flash and sparks along the swing. */
    public static void release(ServerLevel level, Vec3 from, Vec3 dir) {
        Vec3 side = rightOf(dir);
        play(level, from, LavaLook.release(VfxSpec.builder(), from, dir, side).build());
    }

    /**
     * The flying disc as an ANCHORED effect (offsets from the disc): a flat spinning molten shuriken
     * (two counter-turning crescents and a glowing hub, tilted toward its travel so it never reads as a
     * line from behind), an anchored LAVA ribbon trail, dripping SPARKs and EMBERs and held heat.
     */
    public static VfxSpec discFlight(Vec3 travel) {
        Vec3 t = new Vec3(travel.x, 0, travel.z);
        Vec3 side = t.lengthSqr() < 1e-9 ? new Vec3(1, 0, 0) : new Vec3(-t.z, 0, t.x).normalize();
        double tilt = Math.toRadians(DISC_TILT_DEGREES);
        Vec3 spinAxis = new Vec3(0, Math.cos(tilt), 0).add(side.scale(Math.sin(tilt)));
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.CRESCENT, Vec3.ZERO).axis(spinAxis).side(side)
                        .radius(0.85f).length(0.6f).arc(320f).spin(3.0f).lifetime(4).ramp(VfxRamp.LAVA).intensity(1.3f))
                .mesh(VfxSpec.Mesh.of(MeshKind.CRESCENT, Vec3.ZERO).axis(spinAxis).side(side)
                        .radius(0.5f).length(0.35f).arc(300f).spin(-2.2f).lifetime(4).ramp(VfxRamp.LAVA).intensity(1.5f))
                .mesh(VfxSpec.Mesh.of(MeshKind.ORB, Vec3.ZERO).radius(0.3f).lifetime(4).ramp(VfxRamp.LAVA).intensity(1.1f))
                .emitter(VfxSpec.Emitter.ring(Vec3.ZERO, spinAxis, 0.7f).sprite(VfxSprite.EMBER.id()).count(2).speed(0.03f)
                        .scale(0.9f).lifetime(8).ramp(VfxRamp.LAVA))
                .emitter(VfxSpec.Emitter.point(Vec3.ZERO).radius(0.2f).sprite(VfxSprite.SPARK.id()).count(2).speed(0.05f)
                        .scale(1f).lifetime(14).ramp(VfxRamp.LAVA))
                .emitter(VfxSpec.Emitter.point(Vec3.ZERO).radius(0.15f).sprite(VfxSprite.EMBER.id()).count(2).speed(0f)
                        .scale(1f).lifetime(16).ramp(VfxRamp.LAVA))
                .ribbon(VfxSpec.Ribbon.anchorTrail(12, 0.45f, 12, VfxRamp.LAVA, 1.3f))
                .heat(Vec3.ZERO, 0.5f)
                .build();
    }

    /** The disc splashes against a creature (no face, {@code normal} null) or a block face. */
    public static void discImpact(ServerLevel level, Vec3 at, Vec3 normal) {
        play(level, at, LavaLook.splatter(VfxSpec.builder(), at, normal, normal == null ? 0.3f : 0.6f).build());
    }

    /** A block melts away under the disc: a glowing hole, embers and sizzling smoke. */
    public static void burn(ServerLevel level, BlockPos pos) {
        burn(level, pos, new Vec3(0, 0, 1), List.of());
    }

    /**
     * A block melted away under the disc flying along {@code travel}: a hole whose solid faces
     * ({@code solidFaces}: the directions from the hole into a block that is still there) glow, with
     * embers and smoke.
     */
    public static void burn(ServerLevel level, BlockPos pos, Vec3 travel, List<Direction> solidFaces) {
        Vec3 c = Vec3.atCenterOf(pos);
        play(level, c, LavaLook.burnHole(VfxSpec.builder(), c, travel, solidFaces).build());
    }

    /** Where a ray {@code from} along {@code dir} first meets the block at {@code cell}, and the face's normal. */
    public record Face(Vec3 point, Vec3 normal) {}

    public static Face faceHit(Vec3 from, Vec3 dir, BlockPos cell) {
        double[] o = {from.x, from.y, from.z};
        double[] d = {dir.x, dir.y, dir.z};
        double[] min = {cell.getX(), cell.getY(), cell.getZ()};
        double tEnter = Double.NEGATIVE_INFINITY, tExit = Double.POSITIVE_INFINITY;
        int axis = -1;
        for (int i = 0; i < 3; i++) {
            if (Math.abs(d[i]) < 1e-9) {
                if (o[i] < min[i] || o[i] > min[i] + 1) return fallbackFace(from, dir);
                continue;
            }
            double t1 = (min[i] - o[i]) / d[i], t2 = (min[i] + 1 - o[i]) / d[i];
            double near = Math.min(t1, t2), far = Math.max(t1, t2);
            if (near > tEnter) {
                tEnter = near;
                axis = i;
            }
            tExit = Math.min(tExit, far);
        }
        if (axis < 0 || tEnter > tExit) return fallbackFace(from, dir);
        double t = Math.max(0, tEnter);
        Vec3 point = from.add(dir.scale(t));
        double[] n = new double[3];
        n[axis] = d[axis] > 0 ? -1 : 1;
        return new Face(point, new Vec3(n[0], n[1], n[2]));
    }

    private static Face fallbackFace(Vec3 from, Vec3 dir) {
        double ax = Math.abs(dir.x), ay = Math.abs(dir.y), az = Math.abs(dir.z);
        Vec3 n = ax >= ay && ax >= az ? new Vec3(-Math.signum(dir.x), 0, 0)
                : ay >= az ? new Vec3(0, -Math.signum(dir.y), 0) : new Vec3(0, 0, -Math.signum(dir.z));
        if (n.lengthSqr() < 1e-9) n = UP;
        return new Face(from, n);
    }

    // ---------------------------------------------------------------- column

    /** While the hold builds, the aimed ground glows: a molten patch, rising embers, heat and cracks. */
    public static void aim(ServerPlayer player, ServerLevel level, BlockPos ground, int held) {
        Vec3 top = new Vec3(ground.getX() + 0.5, ground.getY() + 1.0, ground.getZ() + 0.5);
        play(level, top, LavaLook.groundGlow(VfxSpec.builder(), top, held).build());
    }

    /** The eruption burst at the foot of the column: flash, a ring racing out, sparks, spatter at the top, a shake. */
    public static void erupt(ServerLevel level, Vec3 foot, double height) {
        play(level, foot, eruption(foot, height));
    }

    public static VfxSpec eruption(Vec3 foot, double height) {
        Vec3 top = foot.add(0, height, 0);
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, foot.add(0, 0.5, 0)).radius(1.8f).lifetime(5).ramp(VfxRamp.LAVA))
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, foot.add(0, 0.08, 0)).axis(UP).radius(3.2f).length(0.8f)
                        .lifetime(9).ramp(VfxRamp.LAVA).intensity(1.2f))
                .emitter(VfxSpec.Emitter.cone(foot.add(0, 0.2, 0), UP, 35f).sprite(VfxSprite.SPARK.id()).count(22)
                        .speed(0.5f).scale(1f).lifetime(16).ramp(VfxRamp.LAVA))
                .emitter(VfxSpec.Emitter.sphere(top, 0.4f).sprite(VfxSprite.SPARK.id()).count(12).speed(0.3f).scale(1.1f)
                        .lifetime(16).ramp(VfxRamp.LAVA))
                .emitter(VfxSpec.Emitter.sphere(top, 0.5f).sprite(VfxSprite.EMBER.id()).count(10).speed(0.1f).scale(1f)
                        .lifetime(28).ramp(VfxRamp.LAVA))
                .emitter(VfxSpec.Emitter.ring(foot.add(0, 0.1, 0), UP, 1.0f).sprite(VfxSprite.DEBRIS.id()).count(8)
                        .speed(0.22f).scale(1f).lifetime(16).ramp(VfxRamp.EARTH_DARK).emissive(0f))
                .emitter(VfxSpec.Emitter.ring(foot.add(0, 0.1, 0), UP, 1.0f).sprite(VfxSprite.DUST.id()).count(8)
                        .speed(0.12f).scale(1f).lifetime(20).ramp(VfxRamp.EARTH_STONE).emissive(0f))
                .heat(foot.add(0, height * 0.5, 0), 0.9f)
                .heat(top, 0.7f)
                .shake(foot, 0.15f, 20f)
                .decal(foot.add(0, 0.012, 0), UP, 1.4f, DecalKind.SCORCH, LavaLook.SCORCH_TICKS)
                .decal(foot.add(0, 0.02, 0), UP, 1.3f, DecalKind.CRACK, 300)
                .build();
    }

    /**
     * The standing column as an ANCHORED effect (offsets from its foot): viscous molten rock, not a fire
     * pillar. A thick body of radius ~0.9 over the full {@code height} (drawn deep orange-red with a thin
     * hot core and dark crust blotches creeping up it, see the painter), a small dim lump at the top
     * throwing spatter, two thin LAVA ribbons spiralling up it, SPARKs and EMBERs dripping off its sides,
     * a pool at its foot and a little heat. {@code grow} (0..1) is how much of the height has erupted so
     * far; {@code crust} (0..1) is how much of it has cooled from the bottom up: that part is a LAVA_CRUST
     * body and the ribbons shorten to the molten part above it. The drawn height is exactly
     * {@code height * grow}: the construct's own height.
     */
    public static VfxSpec column(double height, float grow, float crust) {
        float g = Math.max(0.05f, Math.min(1f, grow));
        float c = Math.max(0f, Math.min(1f, crust));
        double h = Math.max(0.5, height * g);
        double cut = h * c;
        VfxSpec.Builder b = VfxSpec.builder();
        if (c < 0.999f) {
            b.mesh(VfxSpec.Mesh.of(MeshKind.RING, new Vec3(0, cut, 0)).axis(UP).radius(COLUMN_BODY_RADIUS)
                    .length((float) (h - cut)).lifetime(4).ramp(VfxRamp.LAVA).intensity(COLUMN_INTENSITY));
            b.mesh(VfxSpec.Mesh.of(MeshKind.ORB, new Vec3(0, h, 0)).radius(0.5f).lifetime(4).ramp(VfxRamp.LAVA)
                    .intensity(COLUMN_TOP_INTENSITY));
        }
        if (c > 0.001f) {
            b.mesh(VfxSpec.Mesh.of(MeshKind.RING, Vec3.ZERO).axis(UP).radius(0.92f).length((float) Math.max(0.1, cut))
                    .lifetime(4).ramp(VfxRamp.LAVA_CRUST));
        }
        b.mesh(VfxSpec.Mesh.of(MeshKind.POOL, new Vec3(0, 0.03, 0)).radius(1.4f).lifetime(4)
                .ramp(c > 0.6f ? VfxRamp.LAVA_CRUST : VfxRamp.LAVA).intensity(0.9f));
        if (h - cut > 0.6) {
            for (int k = 0; k < COLUMN_RIBBONS; k++) {
                b.ribbon(new VfxSpec.Ribbon(spiral(cut + 0.1, h, 0.95, k * Math.PI, 1.4, 12), 0.2f, 6,
                        VfxRamp.LAVA, 0.75f));
            }
            Vec3 top = new Vec3(0, h + 0.15, 0);
            // Spatter at the top.
            b.emitter(VfxSpec.Emitter.cone(top, UP, 40f).sprite(VfxSprite.EMBER.id()).count(3)
                    .speed(0.06f).scale(1f).lifetime(22).ramp(VfxRamp.LAVA));
            b.emitter(VfxSpec.Emitter.cone(top, UP, 55f).sprite(VfxSprite.SPARK.id()).count(2)
                    .speed(0.22f).scale(1f).lifetime(14).ramp(VfxRamp.LAVA));
            // Drips running off its sides: sparks and embers leave the skin and fall.
            b.emitter(VfxSpec.Emitter.ring(new Vec3(0, cut + (h - cut) * 0.8, 0), UP, 0.95f).sprite(VfxSprite.SPARK.id())
                    .count(1).speed(0.012f).scale(1f).lifetime(20).ramp(VfxRamp.LAVA));
            b.emitter(VfxSpec.Emitter.ring(new Vec3(0, cut + (h - cut) * 0.5, 0), UP, 0.95f).sprite(VfxSprite.EMBER.id())
                    .count(1).speed(0.01f).scale(1.1f).lifetime(24).ramp(VfxRamp.LAVA));
            b.emitter(VfxSpec.Emitter.ring(new Vec3(0, cut + (h - cut) * 0.3, 0), UP, 0.95f).sprite(VfxSprite.SPARK.id())
                    .count(1).speed(0.01f).scale(0.9f).lifetime(18).ramp(VfxRamp.LAVA));
        }
        if (c < 0.6f) {
            b.emitter(VfxSpec.Emitter.ring(new Vec3(0, 0.1, 0), UP, 1.1f).sprite(VfxSprite.EMBER.id()).count(2).speed(0.02f)
                    .scale(0.9f).lifetime(16).ramp(VfxRamp.LAVA));
        }
        if (c > 0.001f) {
            b.emitter(VfxSpec.Emitter.sphere(new Vec3(0, Math.max(0.3, cut), 0), 0.6f).sprite(VfxSprite.MIST.id()).count(3)
                    .speed(0.04f).scale(1.3f).lifetime(30).ramp(VfxRamp.VAPOR).emissive(0f));
        }
        b.heat(new Vec3(0, h * 0.6, 0), c < 0.999f ? 0.45f - 0.3f * c : 0.15f);
        return b.build();
    }

    /** The molten body's radius, brightness (low: viscous rock, not a fire pillar), top lump brightness and ribbon count. */
    public static final float COLUMN_BODY_RADIUS = 0.88f;
    public static final float COLUMN_INTENSITY = 0.9f;
    public static final float COLUMN_TOP_INTENSITY = 0.6f;
    public static final int COLUMN_RIBBONS = 2;

    /** {@code points} points on a helix round the Y axis from {@code fromY} to {@code toY}, {@code turns} turns. */
    public static List<Vec3> spiral(double fromY, double toY, double radius, double phase, double turns, int points) {
        List<Vec3> out = new ArrayList<>(points);
        for (int i = 0; i < points; i++) {
            double f = i / (double) (points - 1);
            double ang = phase + turns * 2.0 * Math.PI * f;
            out.add(new Vec3(Math.cos(ang) * radius, fromY + (toY - fromY) * f, Math.sin(ang) * radius));
        }
        return out;
    }

    /** The cooled column crumbles: grit and dust falling off its whole height, steam and a grey ring on the ground. */
    public static void crumble(ServerLevel level, Vec3 foot, double height) {
        play(level, foot, crumbling(foot, height));
    }

    public static VfxSpec crumbling(Vec3 foot, double height) {
        Vec3 top = foot.add(0, height, 0);
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.line(foot.add(0, 0.2, 0), top).radius(0.75f).sprite(VfxSprite.DEBRIS.id()).count(20)
                        .speed(0.05f).scale(1f).lifetime(22).ramp(VfxRamp.EARTH_STONE).emissive(0f))
                .emitter(VfxSpec.Emitter.line(foot.add(0, 0.2, 0), top).radius(0.8f).sprite(VfxSprite.DUST.id()).count(12)
                        .speed(0.04f).scale(1.2f).lifetime(26).ramp(VfxRamp.EARTH_STONE).emissive(0f))
                .emitter(VfxSpec.Emitter.sphere(foot.add(0, 0.2, 0), 0.9f).sprite(VfxSprite.DUST.id()).count(6)
                        .speed(0.1f).scale(1.3f).lifetime(24).ramp(VfxRamp.EARTH_STONE).emissive(0f))
                .emitter(VfxSpec.Emitter.line(foot.add(0, 0.3, 0), top).radius(0.6f).sprite(VfxSprite.MIST.id()).count(5)
                        .speed(0.04f).scale(1.3f).lifetime(30).ramp(VfxRamp.VAPOR).emissive(0f))
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, foot.add(0, 0.08, 0)).axis(UP).radius(2.4f).length(0.6f)
                        .lifetime(8).ramp(VfxRamp.LAVA_CRUST))
                .build();
    }

    // ---------------------------------------------------------------- moat

    /** The kneel strike: a ring shockwave racing out across the ground to the moat's edge, with grit and embers. */
    public static void moatStrike(ServerLevel level, Vec3 centre) {
        play(level, centre, moatStrikeSpec(centre));
    }

    /** Radius the release shockwave races out to: past the ring's outer edge. */
    public static final float STRIKE_RADIUS = 4.6f;

    public static VfxSpec moatStrikeSpec(Vec3 centre) {
        return VfxSpec.builder()
                // A low molten wall racing out across the ground (seen edge-on from a low camera, a flat ring is not).
                .mesh(VfxSpec.Mesh.of(MeshKind.RING, centre.add(0, 0.02, 0)).axis(UP).radius(STRIKE_RADIUS).length(0.6f)
                        .lifetime(12).ramp(VfxRamp.LAVA).intensity(1.4f))
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, centre.add(0, 0.06, 0)).axis(UP).radius(STRIKE_RADIUS + 0.2f)
                        .length(1.4f).lifetime(12).ramp(VfxRamp.LAVA).intensity(1.6f))
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, centre.add(0, 0.4, 0)).radius(1.8f).lifetime(5).ramp(VfxRamp.LAVA))
                .emitter(VfxSpec.Emitter.ring(centre.add(0, 0.1, 0), UP, 1.4f).sprite(VfxSprite.DUST.id()).count(14)
                        .speed(0.26f).scale(1.2f).lifetime(20).ramp(VfxRamp.EARTH_STONE).emissive(0f))
                .emitter(VfxSpec.Emitter.ring(centre.add(0, 0.1, 0), UP, 3.0f).sprite(VfxSprite.EMBER.id()).count(20)
                        .speed(0.05f).scale(1.1f).lifetime(24).ramp(VfxRamp.LAVA))
                .emitter(VfxSpec.Emitter.ring(centre.add(0, 0.1, 0), UP, 2.0f).sprite(VfxSprite.SPARK.id()).count(16)
                        .speed(0.34f).scale(1f).lifetime(14).ramp(VfxRamp.LAVA))
                .heat(centre.add(0, 0.3, 0), 0.8f)
                .shake(centre, 0.15f, 16f)
                .build();
    }

    /** Cells that just melted: a flash, embers and sparks at each, in groups that stay under the spec caps. */
    public static void moatMelt(ServerLevel level, List<BlockPos> cells) {
        for (int i = 0; i < cells.size(); i += 8) {
            List<BlockPos> group = cells.subList(i, Math.min(cells.size(), i + 8));
            VfxSpec.Builder b = VfxSpec.builder();
            for (BlockPos cell : group) {
                Vec3 c = poolCentre(cell);
                b.mesh(VfxSpec.Mesh.of(MeshKind.FLASH, c.add(0, 0.2, 0)).radius(0.8f).lifetime(4).ramp(VfxRamp.LAVA))
                        .emitter(VfxSpec.Emitter.sphere(c.add(0, 0.2, 0), 0.35f).sprite(VfxSprite.EMBER.id()).count(5)
                                .speed(0.07f).scale(1f).lifetime(20).ramp(VfxRamp.LAVA))
                        .emitter(VfxSpec.Emitter.point(c.add(0, 0.2, 0)).radius(0.2f).sprite(VfxSprite.SPARK.id()).count(4)
                                .speed(0.22f).scale(1f).lifetime(11).ramp(VfxRamp.LAVA));
            }
            play(level, poolCentre(group.get(0)), b.build());
        }
    }

    /** The middle of a molten cell's surface, in world space. */
    public static Vec3 poolCentre(BlockPos cell) {
        return new Vec3(cell.getX() + 0.5, cell.getY() + POOL_SURFACE, cell.getZ() + 0.5);
    }

    /**
     * Cells {@code first}.. of the moat as molten surfaces (an ANCHORED chunk, offsets from the moat's
     * centre): each a flat glowing pool. Cells with an index below {@code crustFront} have cooled to a
     * crust. {@code cells} are world positions of the cells' holes.
     */
    public static VfxSpec moatPools(Vec3 centre, List<BlockPos> cells, int first, int crustFront) {
        VfxSpec.Builder b = VfxSpec.builder();
        int end = Math.min(cells.size(), first + POOL_CHUNK);
        for (int i = first; i < end; i++) {
            boolean crust = i < crustFront;
            b.mesh(VfxSpec.Mesh.of(MeshKind.POOL, poolCentre(cells.get(i)).subtract(centre)).radius(0.52f).lifetime(4)
                    .ramp(crust ? VfxRamp.LAVA_CRUST : VfxRamp.LAVA).intensity(crust ? 1.1f : MOAT_POOL_INTENSITY));
        }
        return b.build();
    }

    /**
     * What hangs over the whole moat (ANCHORED, offsets from its centre): slow bubbling embers along the
     * ring and a low heat haze at four points of it; while cooling ({@code cooling} 0..1) the embers
     * fade and steam rises instead.
     */
    public static VfxSpec moatAmbient(float cooling) {
        float k = Math.max(0f, Math.min(1f, cooling));
        VfxSpec.Builder b = VfxSpec.builder();
        if (k < 0.85f) {
            b.emitter(VfxSpec.Emitter.ring(new Vec3(0, 0.2, 0), UP, 3.0f).sprite(VfxSprite.EMBER.id())
                    .count(k < 0.4f ? 6 : 2).speed(0.012f).scale(1.0f).lifetime(26).ramp(VfxRamp.LAVA));
            if (k < 0.4f) {
                b.emitter(VfxSpec.Emitter.ring(new Vec3(0, 0.25, 0), UP, 3.0f).sprite(VfxSprite.SPARK.id())
                        .count(1).speed(0.04f).scale(0.9f).lifetime(10).ramp(VfxRamp.LAVA));
            }
        }
        if (k > 0f) {
            b.emitter(VfxSpec.Emitter.ring(new Vec3(0, 0.3, 0), UP, 3.0f).sprite(VfxSprite.MIST.id()).count(1 + Math.round(2 * k))
                    .speed(0.035f).scale(1.4f).lifetime(34).ramp(VfxRamp.VAPOR).emissive(0f));
        }
        // A heat haze band over the whole ring: eight sources round it.
        float heat = HAZE * (1f - 0.8f * k);
        for (int i = 0; i < HAZE_POINTS; i++) {
            double ang = i * 2 * Math.PI / HAZE_POINTS + 0.4;
            b.heat(new Vec3(Math.cos(ang) * 3.0, 0.5, Math.sin(ang) * 3.0), heat);
        }
        return b.build();
    }

    /** Heat sources round the ring, and how strong each is. */
    public static final int HAZE_POINTS = 8;
    public static final float HAZE = 0.6f;

    /**
     * The moat sets: over {@link LavaLook#COOL_TOTAL_TICKS} ticks every cell goes bright orange, dark red,
     * charcoal crust and grey, rippling from the caster outward, with a steam burst on each (the stone is
     * already there, the crust is drawn just above it). {@code stoneTops} are the stone blocks' positions.
     * Tick 0 plays now, the rest are scheduled (owned by {@code owner}, if any).
     */
    public static void moatCooling(ServerLevel level, Vec3 centre, List<BlockPos> stoneTops, @Nullable UUID owner) {
        List<BlockPos> cells = List.copyOf(stoneTops);
        for (int t = 0; t < LavaLook.COOL_TOTAL_TICKS; t++) {
            final int tick = t;
            if (t == 0) {
                playCool(level, centre, cells, 0);
            } else {
                com.avatarbending.world.earth.EarthScheduler.schedule(level, t, owner,
                        () -> playCool(level, centre, cells, tick));
            }
        }
    }

    private static void playCool(ServerLevel level, Vec3 centre, List<BlockPos> cells, int tick) {
        for (VfxSpec spec : moatCoolStep(centre, cells, tick)) {
            play(level, new Vec3(spec.meshes().get(0).origin().x, spec.meshes().get(0).origin().y,
                    spec.meshes().get(0).origin().z), spec);
        }
    }

    /** The specs (chunks under the mesh cap) of one tick of the setting: every cell that is mid change on {@code tick}. */
    public static List<VfxSpec> moatCoolStep(Vec3 centre, List<BlockPos> cells, int tick) {
        List<VfxSpec> out = new ArrayList<>();
        VfxSpec.Builder b = VfxSpec.builder();
        int in = 0;
        for (BlockPos cell : cells) {
            double dist = Math.hypot(cell.getX() + 0.5 - centre.x, cell.getZ() + 0.5 - centre.z);
            int since = tick - LavaLook.coolStart(dist, LavabendingRules.RING_INNER, LavabendingRules.RING_OUTER);
            if (since < 0 || since >= LavaLook.COOL_TICKS) continue;
            LavaLook.coolCell(b, new Vec3(cell.getX() + 0.5, cell.getY() + 1.0, cell.getZ() + 0.5), since);
            if (++in == 8) {
                out.add(b.build());
                b = VfxSpec.builder();
                in = 0;
            }
        }
        if (in > 0) out.add(b.build());
        return out;
    }

    // ---------------------------------------------------------------- cool / fizzle

    /** Something turned to stone here (a disc, a column, a block of lava): a crust flash and a burst of steam. */
    public static void cool(ServerLevel level, Vec3 at) {
        play(level, at, LavaLook.steam(LavaLook.crustFlash(VfxSpec.builder(), at, 0.9f), at, 0.6f, 8).build());
    }

    /** Both palms press down: a grey shockwave races out across the ground, with grit and a ring of steam. */
    public static void coolShock(ServerLevel level, Vec3 at) {
        play(level, at, coolShockSpec(at));
    }

    public static VfxSpec coolShockSpec(Vec3 at) {
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, at.add(0, 0.1, 0)).axis(UP).radius(7.5f).length(1.2f)
                        .lifetime(12).ramp(VfxRamp.LAVA_CRUST).intensity(1.1f))
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, at.add(0, 0.12, 0)).axis(UP).radius(5.0f).length(0.8f)
                        .lifetime(9).ramp(VfxRamp.EARTH_STONE))
                .emitter(VfxSpec.Emitter.ring(at.add(0, 0.1, 0), UP, 1.0f).sprite(VfxSprite.DUST.id()).count(10).speed(0.2f)
                        .scale(1.1f).lifetime(18).ramp(VfxRamp.EARTH_STONE).emissive(0f))
                .emitter(VfxSpec.Emitter.ring(at.add(0, 0.2, 0), UP, 2.0f).sprite(VfxSprite.MIST.id()).count(12).speed(0.04f)
                        .scale(1.4f).lifetime(36).ramp(VfxRamp.VAPOR).emissive(0f))
                .emitter(VfxSpec.Emitter.ring(at.add(0, 0.1, 0), UP, 1.2f).sprite(VfxSprite.DEBRIS.id()).count(6).speed(0.15f)
                        .scale(0.9f).lifetime(14).ramp(VfxRamp.EARTH_STONE).emissive(0f))
                .build();
    }

    public static void fizzle(ServerLevel level, Vec3 at) {
        play(level, at, VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(at, 0.25f).sprite(VfxSprite.SMOKE.id()).count(4).speed(0.02f).scale(0.9f)
                        .lifetime(28).ramp(VfxRamp.SMOKE).emissive(0f))
                .emitter(VfxSpec.Emitter.sphere(at, 0.2f).sprite(VfxSprite.EMBER.id()).count(3).speed(0.04f).scale(0.8f)
                        .lifetime(14).ramp(VfxRamp.LAVA))
                .build());
    }
}
