package com.avatarbending.client.earth;

import com.avatarbending.core.earth.CuffRingMath;
import com.avatarbending.core.earth.SlabShacklesRules;
import com.avatarbending.entity.earth.RockBindingConstruct;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Draws an earth binding (P-15: the carried block's own baked model, never a sprite) round the
 * bound creature, following its interpolated position and body yaw:
 * <ul>
 *   <li>{@code CUFFS} - four jagged rock plates snap up out of the ground round the ankles (with an
 *       overshoot), with broken rubble half-sunk around them;</li>
 *   <li>{@code SINK} / {@code SINK_DEEP} - the ground closing in at the surface round the sinking body
 *       (waist / chest high), growing over the sinking, and a wider ring of heaved-up rubble;</li>
 *   <li>{@code SHACKLES} - two stepped triangular slabs that rise beside the creature lying outward,
 *       then swing in and clap together over its arms like an A-frame (canon: "two triangular slabs
 *       clap over the arms"), with a small rebound on the clap.</li>
 * </ul>
 * Timing matches the server: the cuffs snap in three ticks, the slabs clap on tick 11.
 */
public class RockBindingRenderer extends EntityRenderer<RockBindingConstruct> {
    private final BlockRenderDispatcher blocks;

    public RockBindingRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.blocks = ctx.getBlockRenderDispatcher();
        this.shadowRadius = 0f;
    }

    @Override
    public boolean shouldRender(RockBindingConstruct entity, Frustum frustum, double x, double y, double z) {
        return frustum.isVisible(entity.getBoundingBox().inflate(2.0, 3.0, 2.0));
    }

    @Override
    public void render(RockBindingConstruct entity, float yaw, float pt, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        BlockState state = entity.carried();
        if (state.getRenderShape() != RenderShape.MODEL) return;
        Entity raw = entity.level().getEntity(entity.targetEntityId());
        double width = 0.6;
        double height = 1.9;
        float bodyYaw = 0f;
        double ox = 0, oy = 0, oz = 0;
        RockBindingConstruct.Shape shape = entity.shape();
        if (raw instanceof LivingEntity target) {
            width = target.getBbWidth();
            height = target.getBbHeight();
            bodyYaw = Mth.rotLerp(pt, target.yBodyRotO, target.yBodyRot);
            ox = Mth.lerp(pt, target.xo, target.getX()) - Mth.lerp(pt, entity.xo, entity.getX());
            oz = Mth.lerp(pt, target.zo, target.getZ()) - Mth.lerp(pt, entity.zo, entity.getZ());
            if (!shape.atSurface()) {
                oy = Mth.lerp(pt, target.yo, target.getY()) - Mth.lerp(pt, entity.yo, entity.getY());
            }
        }
        float age = entity.tickCount + pt;
        int seed = entity.getId() * 7919;
        pose.pushPose();
        pose.translate(ox, oy, oz);
        pose.mulPose(Axis.YP.rotationDegrees(-bodyYaw));
        switch (shape) {
            case CUFFS -> ankleCuffs(pose, buffers, light, state, width, age, seed);
            case SINK, SINK_DEEP -> {
                double h = shape == RockBindingConstruct.Shape.SINK_DEEP
                        ? SlabShacklesRules.DEEP_CLOSE_HEIGHT : SlabShacklesRules.CLOSE_HEIGHT;
                groundRing(pose, buffers, light, state, width + 0.1, age, h);
            }
            case SHACKLES -> slabs(pose, buffers, light, state, width, height, age, false);
            case SHACKLES_FAIL -> slabs(pose, buffers, light, state, width, height, age, true);
            case GAUNTLET, GAUNTLETS -> { } // drawn on the arms by EarthGauntletLayer
        }
        pose.popPose();
        super.render(entity, yaw, pt, pose, buffers, light);
    }

    /**
     * One ring of grey rock with a dark edge round each ankle, 1.5x the first pass
     * (it must read against any ground): the ring rises out of the ground standing open, then snaps shut on the
     * server's snap tick, with a ring of crumbs half-sunk round both feet.
     */
    private void ankleCuffs(PoseStack pose, MultiBufferSource buffers, int light, BlockState rock, double width,
                            float age, int seed) {
        // near-black blackstone bands with a deepslate lip, whatever the ground: they must stand out on brown earth
        BlockState ring = net.minecraft.world.level.block.Blocks.BLACKSTONE.defaultBlockState();
        BlockState edge = net.minecraft.world.level.block.Blocks.DEEPSLATE_TILES.defaultBlockState();
        rock = ring;
        double rise = CuffRingMath.rise(age);
        double k = easeOutBack(rise);
        double open = CuffRingMath.openness(age, SlabShacklesRules.CUFF_SNAP_TICK);
        double radius = CuffRingMath.RING_RADIUS * open;
        double h = CuffRingMath.RING_HEIGHT;
        double y = 0.12 + (k - 1.0) * (h + 0.1);
        double len = CuffRingMath.segmentLength(radius, CuffRingMath.SEGMENTS);
        double off = CuffRingMath.ankleOffset(width);
        for (int side = -1; side <= 1; side += 2) {
            double ax = side * off;
            for (int i = 0; i < CuffRingMath.SEGMENTS; i++) {
                double theta = CuffRingMath.angle(i, CuffRingMath.SEGMENTS);
                double hh = h * (0.85 + 0.3 * hash(seed + 29 * i + side * 5));
                pose.pushPose();
                pose.translate(ax + Math.cos(theta) * radius, y, Math.sin(theta) * radius);
                pose.mulPose(Axis.YP.rotationDegrees((float) -(Math.toDegrees(theta) + 90.0)));
                box(pose, buffers, light, ring, -len / 2, 0, -CuffRingMath.RING_THICK / 2, len, hh, CuffRingMath.RING_THICK);
                // dark edge: a thin darker lip round the rim and the foot of the ring, so it reads on brown ground
                double t = CuffRingMath.RING_THICK;
                box(pose, buffers, light, edge, -len / 2 - 0.01, hh - 0.07, -t / 2 - 0.03, len + 0.02, 0.07, t + 0.06);
                box(pose, buffers, light, edge, -len / 2 - 0.01, 0, -t / 2 - 0.03, len + 0.02, 0.06, t + 0.06);
                pose.popPose();
            }
        }
        rubble(pose, buffers, light, rock, off + CuffRingMath.RING_RADIUS + 0.35, 8, 0.2 * CuffRingMath.SCALE,
                -0.1, age, CuffRingMath.RISE_TICKS, seed);
    }

    /** A flat ring of the ground's own block laid round the neck of the sunken body: no teeth, no rubble. */
    private void groundRing(PoseStack pose, MultiBufferSource buffers, int light, BlockState state, double width,
                            float age, double height) {
        double k = Math.min(1.0, age / 8.0);
        double h = height * k;
        double a = width / 2.0;
        double t = 0.3;
        box(pose, buffers, light, state, -a - t, -0.02, a, 2 * (a + t), h, t);
        box(pose, buffers, light, state, -a - t, -0.02, -a - t, 2 * (a + t), h, t);
        box(pose, buffers, light, state, a, -0.02, -a, t, h, 2 * a);
        box(pose, buffers, light, state, -a - t, -0.02, -a, t, h, 2 * a);
    }

    /** Four rock plates round the feet rising out of the ground (overshoot), jagged teeth on top, rubble round them. */
    private void collar(PoseStack pose, MultiBufferSource buffers, int light, BlockState state, double width,
                        float age, int seed, double plateHeight, double baseY, float snapTicks, double rubbleSize) {
        double k = easeOutBack(Math.min(1.0, age / snapTicks));
        double rise = (k - 1.0) * (plateHeight + 0.1);
        double a = width / 2.0 + 0.03;
        double t = 0.26;
        double y = baseY + rise;
        // front, back, left, right plates (local +Z is the creature's front)
        box(pose, buffers, light, state, -a - t, y, a, 2 * (a + t), plateHeight, t);
        box(pose, buffers, light, state, -a - t, y, -a - t, 2 * (a + t), plateHeight * 0.9, t);
        box(pose, buffers, light, state, a, y, -a, t, plateHeight * 0.95, 2 * a);
        box(pose, buffers, light, state, -a - t, y, -a, t, plateHeight, 2 * a);
        // jagged teeth on the rims so the cuffs read as broken rock, not a tidy box
        for (int i = 0; i < 6; i++) {
            double ang = (i / 6.0) * Math.PI * 2 + (hash(seed + i) * 0.5);
            double r = a + t / 2.0;
            double tooth = 0.12 + 0.12 * hash(seed + 17 * i);
            double tx = Math.cos(ang) * r;
            double tz = Math.sin(ang) * r;
            box(pose, buffers, light, state, tx - 0.08, y + plateHeight * 0.85, tz - 0.08, 0.16, tooth, 0.16);
        }
        rubble(pose, buffers, light, state, a + t + 0.22, 6, rubbleSize, baseY - 0.12, age, snapTicks, seed);
    }

    /** Broken chunks half-sunk in a ring, heaved up out of the ground. */
    private void rubble(PoseStack pose, MultiBufferSource buffers, int light, BlockState state, double radius,
                        int count, double size, double y, float age, float snapTicks, int seed) {
        double k = Math.min(1.0, age / snapTicks);
        for (int i = 0; i < count; i++) {
            double ang = (i / (double) count) * Math.PI * 2 + hash(seed + 31 * i) * 0.6;
            double s = size * (0.7 + 0.6 * hash(seed + 53 * i));
            double r = radius + 0.15 * hash(seed + 71 * i);
            pose.pushPose();
            pose.translate(Math.cos(ang) * r, y - (1.0 - k) * s, Math.sin(ang) * r);
            pose.mulPose(Axis.YP.rotationDegrees((float) (hash(seed + 97 * i) * 90.0)));
            pose.mulPose(Axis.XP.rotationDegrees((float) (hash(seed + 13 * i) * 40.0 - 20.0)));
            box(pose, buffers, light, state, -s / 2, 0, -s / 2, s, s, s);
            pose.popPose();
        }
    }

    /**
     * The two triangular arm slabs. Each is a tall stepped wedge (wide at the base, narrow at the top,
     * about as tall as the creature) whose inner face is flush with the body. They rise out of the
     * ground leaning outward, swing in and clap shut over the arms (tick 11) with a small rebound, and
     * then stay locked against the body. A failing cast ({@code fail}) rises the same way, leans in but
     * stops short and sinks back before it ever touches.
     */
    private void slabs(PoseStack pose, MultiBufferSource buffers, int light, BlockState state,
                       double width, double height, float age, boolean fail) {
        double thick = 0.42;
        double a = width / 2.0 + thick / 2.0 + 0.02;
        double slabH = Math.max(1.6, height * 0.95);
        final double open = 50.0;
        final double shut = 6.0;
        double tilt;
        double py = 0;
        if (age < 6f) {
            double k = easeOutCubic(age / 6.0);
            py = -slabH + slabH * k;
            tilt = open;
        } else if (fail) {
            if (age < 10f) {
                double k = (age - 6.0) / 4.0;
                tilt = open + (22.0 - open) * k;
            } else {
                double k = Math.min(1.0, (age - 10.0) / 6.0);
                tilt = 22.0 + (open + 20.0 - 22.0) * k;
                py = -slabH * 0.85 * k * k;
            }
        } else if (age < 11f) {
            double k = (age - 6.0) / 5.0;
            tilt = open + (-shut - open) * (k * k * k);
        } else {
            double k = Math.min(1.0, (age - 11.0) / 4.0);
            tilt = -shut + 9.0 * Math.sin(k * Math.PI) * (1.0 - k * 0.5);
        }
        double[] lengths = {1.6, 1.3, 1.0, 0.7, 0.4};
        double seg = slabH / lengths.length;
        for (int side = -1; side <= 1; side += 2) {
            pose.pushPose();
            pose.translate(side * a, py, 0);
            // positive Z-rotation moves the top toward -X: the right-hand slab (+X) leans in with +angle
            pose.mulPose(Axis.ZP.rotationDegrees((float) (-side * tilt)));
            for (int i = 0; i < lengths.length; i++) {
                double l = lengths[i];
                box(pose, buffers, light, state, -thick / 2, i * seg, -l / 2, thick, seg + 0.01, l);
            }
            pose.popPose();
        }
    }

    /** The carried block's model stretched to the box (x, y, z) .. (+sx, +sy, +sz) in the current frame. */
    private void box(PoseStack pose, MultiBufferSource buffers, int light, BlockState state,
                     double x, double y, double z, double sx, double sy, double sz) {
        pose.pushPose();
        pose.translate(x, y, z);
        pose.scale((float) sx, (float) sy, (float) sz);
        blocks.renderSingleBlock(state, pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    private static double hash(int n) {
        int h = n * 0x9E3779B1;
        h ^= h >>> 15;
        h *= 0x85EBCA77;
        h ^= h >>> 13;
        return (h & 0xFFFF) / 65535.0;
    }

    private static double easeOutBack(double t) {
        double c1 = 1.70158;
        double c3 = c1 + 1;
        double u = t - 1;
        return 1 + c3 * u * u * u + c1 * u * u;
    }

    private static double easeOutCubic(double t) {
        double u = 1 - Math.max(0, Math.min(1, t));
        return 1 - u * u * u;
    }

    @Override
    public ResourceLocation getTextureLocation(RockBindingConstruct entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
