package com.avatarbending.client.earth;

import com.avatarbending.block.earth.QuicksandBlock;
import com.avatarbending.core.earth.CompactBallShape;
import com.avatarbending.core.earth.MetalCrumple;
import com.avatarbending.core.earth.MudBlobShape;
import com.avatarbending.core.earth.RockShapes;
import com.avatarbending.registry.EarthBlocks;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

/**
 * P-15: a construct is drawn with its carried block's own baked model, scaled to the entity's
 * box (times its synced draw scale), so a granite rock thrown from a granite hillside keeps
 * granite's texture and light (earth spec 2). A rock in flight or a gathering chunk tumbles
 * slowly about its centre, which reads as mass rather than a sliding cube. A dust-stepping
 * platform additionally draws a thin pillar beneath it.
 */
public class EarthBlockConstructRenderer extends EntityRenderer<EarthBlockConstruct> {
    /** Degrees per tick a thrown rock turns over. Slow: heavy things tumble slowly. */
    private static final float TUMBLE_DEG_PER_TICK = 9f;

    /** A cut slab is tipped this far about its heading axis and rocks +-20 degrees at this rate (radians per tick). */
    private static final float SLAB_TIP_DEG = 50f, SLAB_ROCK_RATE = 0.25f;

    private final BlockRenderDispatcher blocks;

    public EarthBlockConstructRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.blocks = ctx.getBlockRenderDispatcher();
        this.shadowRadius = 0.4f;
    }

    @Override
    public void render(EarthBlockConstruct entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int lightAtEye) {
        // A block lifted out of the ground sits in a pit the light engine has not refilled: take the brighter
        // of its own cell and the cell above, so loose ground is never drawn black.
        int above = net.minecraft.client.renderer.LevelRenderer.getLightColor(entity.level(), entity.blockPosition().above());
        int light = LightTexture.pack(Math.max(LightTexture.block(lightAtEye), LightTexture.block(above)),
                Math.max(LightTexture.sky(lightAtEye), LightTexture.sky(above)));
        BlockState state = entity.carried();
        if (entity.isHand() && state.getRenderShape() == RenderShape.MODEL) {
            renderHand(entity, partialTick, pose, buffers, light, state);
            super.render(entity, yaw, partialTick, pose, buffers, light);
            return;
        }
        if (entity.isShard() && state.getRenderShape() == RenderShape.MODEL) {
            renderShard(entity, partialTick, pose, buffers, light, state);
            super.render(entity, yaw, partialTick, pose, buffers, light);
            return;
        }
        if (state.getRenderShape() == RenderShape.MODEL) {
            float w = entity.getBbWidth();
            float h = entity.getBbHeight();
            float s = w * entity.renderScale();
            EarthBlockConstruct.Mode mode = entity.mode();
            pose.pushPose();
            pose.translate(0.0, h / 2.0, 0.0);
            boolean slab = entity.slabThickness() > 0f;
            boolean wetBlob = state.is(EarthBlocks.QUICKSAND.get());
            boolean plate = entity.isPlate();
            RockShapes.Look look = entity.look();
            if (slab) {
                // a cut slice: thin along the cut normal (local Z after the yaw)
                pose.mulPose(Axis.YP.rotationDegrees(-Mth.lerp(partialTick, entity.yRotO, entity.getYRot())));
                // Tipped about the heading axis (local X) and rocking slowly, so a viewer looking along the cut normal
                // sees the slice's thickness instead of a bare square face; a slow swing keeps it from blurring in frames.
                float side = (entity.getId() & 1) == 0 ? 1f : -1f;
                float rock = Mth.sin((entity.tickCount + partialTick) * SLAB_ROCK_RATE + entity.getId()) * 20f;
                pose.mulPose(Axis.XP.rotationDegrees(side * (SLAB_TIP_DEG + rock)));
            } else if (plate) {
                // A slab holds its face to where it travels: no tumble, turned about the vertical only.
                pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot())));
            } else if (!wetBlob && (mode == EarthBlockConstruct.Mode.FLY || mode == EarthBlockConstruct.Mode.CONVERGE)) {
                float turn = (entity.tickCount + partialTick) * TUMBLE_DEG_PER_TICK;
                // A per-entity phase so two rocks thrown together do not turn in lockstep.
                float phase = (entity.getId() * 37) % 360;
                if (look == RockShapes.Look.ROUGH) {
                    // A faceted rock rocks to and fro so its tall pointed outline stays readable.
                    pose.mulPose(Axis.XP.rotationDegrees(Mth.sin((turn + phase) * Mth.DEG_TO_RAD * 0.8f) * 24f));
                    pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin((turn + phase) * Mth.DEG_TO_RAD * 0.6f + 1f) * 14f));
                } else if (look == RockShapes.Look.BOULDER) {
                    // A boulder rolls end over end along its flight.
                    pose.mulPose(Axis.YP.rotationDegrees(entity.getId() * 53 % 360));
                    pose.mulPose(Axis.XP.rotationDegrees(turn * 1.6f + phase));
                } else {
                    pose.mulPose(Axis.XP.rotationDegrees(turn + phase));
                    pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin((turn + phase) * Mth.DEG_TO_RAD) * 20f));
                }
            } else if (!wetBlob && mode == EarthBlockConstruct.Mode.HELD) {
                // Ground between two palms: a slow grinding twist with a fine tremor.
                float t = entity.tickCount + partialTick;
                pose.mulPose(Axis.YP.rotationDegrees(Mth.sin(t * 0.21f) * 14f));
                pose.mulPose(Axis.XP.rotationDegrees(Mth.sin(t * 1.9f) * 2.5f));
            }
            if (!wetBlob && mode == EarthBlockConstruct.Mode.RISE && entity.getXRot() != 0f) {
                // A leaning column: the cube turns toward its heading (yaw = atan2(x, z)) and tips over.
                pose.mulPose(Axis.YP.rotationDegrees(entity.getYRot()));
                pose.mulPose(Axis.XP.rotationDegrees(entity.getXRot()));
            }
            float bend = entity.bend();
            if (slab) {
                float t = w * entity.slabThickness();
                pose.translate(-s / 2.0, -s / 2.0, -t / 2.0);
                pose.scale(s, s, t);
                blocks.renderSingleBlock(state, pose, buffers, light, OverlayTexture.NO_OVERLAY);
            } else if (wetBlob) {
                renderMudBlob(entity, state, s, partialTick, pose, buffers, light);
            } else if (entity.isBall()) {
                renderBall(state, s, pose, buffers, light);
            } else if (look != RockShapes.Look.CUBE && !plate) {
                if (look == RockShapes.Look.ROUGH && mode != EarthBlockConstruct.Mode.FLY
                        && mode != EarthBlockConstruct.Mode.CONVERGE) {
                    pose.mulPose(Axis.YP.rotationDegrees(entity.getId() * 71 % 360));
                }
                if (look == RockShapes.Look.DISC && mode != EarthBlockConstruct.Mode.FLY) {
                    pose.mulPose(Axis.YP.rotationDegrees(50f)); // held: turned so the broad face shows from the side
                }
                for (double[] b : RockShapes.boxes(look)) {
                    rockBox(pose, buffers, light, state, s, b);
                }
            } else if (bend >= MetalCrumple.CLEAN_BELOW) {
                renderCrumpled(entity, state, bend, s, pose, buffers, light);
            } else {
                org.joml.Vector3f st = entity.stretch();
                float sx = s * st.x, sy = s * st.y, sz = s * st.z;
                pose.translate(-sx / 2.0, -sy / 2.0, -sz / 2.0);
                pose.scale(sx, sy, sz);
                blocks.renderSingleBlock(state, pose, buffers, light, OverlayTexture.NO_OVERLAY);
            }
            pose.popPose();
            if (mode == EarthBlockConstruct.Mode.PLATFORM) {
                float pw = w * 0.4f;
                pose.pushPose();
                pose.translate(-pw / 2.0, -2.0, -pw / 2.0);
                pose.scale(pw, 2.0f, pw);
                blocks.renderSingleBlock(state, pose, buffers, light, OverlayTexture.NO_OVERLAY);
                pose.popPose();
            }
        }
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    /** Blade size in blocks: long, narrow, thin. */
    private static final double SHARD_LENGTH = 1.1, SHARD_WIDTH = 0.14, SHARD_THICKNESS = 0.05;

    /**
     * One shard of the ironshard cloud: a thin long blade of the carried metal pointing along the
     * entity's rotation (set to its flight direction), with a bright full-light edge along one side.
     */
    private void renderShard(EarthBlockConstruct entity, float partialTick, PoseStack pose,
                             MultiBufferSource buffers, int light, BlockState state) {
        pose.pushPose();
        pose.translate(0.0, entity.getBbHeight() / 2.0, 0.0);
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.lerp(partialTick, entity.yRotO, entity.getYRot())));
        pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partialTick, entity.xRotO, entity.getXRot())));
        pose.mulPose(Axis.ZP.rotationDegrees((entity.getId() * 37) % 60 - 30));
        shardBox(pose, buffers, light, state, 0, 0, SHARD_WIDTH, SHARD_THICKNESS);
        shardBox(pose, buffers, LightTexture.FULL_BRIGHT, Blocks.QUARTZ_BLOCK.defaultBlockState(),
                SHARD_WIDTH / 2.0, 0, 0.035, SHARD_THICKNESS * 1.6);
        pose.popPose();
    }

    /** A box along the local +Z axis, {@code SHARD_LENGTH} long, centred at x offset {@code cx}. */
    private void shardBox(PoseStack pose, MultiBufferSource buffers, int light, BlockState state,
                          double cx, double cy, double width, double thickness) {
        pose.pushPose();
        pose.translate(cx - width / 2.0, cy - thickness / 2.0, -SHARD_LENGTH / 2.0);
        pose.scale((float) width, (float) thickness, (float) SHARD_LENGTH);
        blocks.renderSingleBlock(state, pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    /**
     * Mire's thrown mud (the carried block is quicksand): a round wet blob, not a cube. Stacked boxes
     * of the animated wet mud texture make a rounded silhouette that quivers as it flies, with a few
     * small boxes of pale grain on its upper front as a glossy highlight ({@link MudBlobShape}).
     * It does not tumble: a wet blob holds its shape, the highlight stays toward the camera side.
     */
    private void renderMudBlob(EarthBlockConstruct entity, BlockState state, float s, float partialTick,
                               PoseStack pose, MultiBufferSource buffers, int light) {
        float t = entity.tickCount + partialTick;
        pose.pushPose();
        // quiver: the axes breathe against each other so the volume stays roughly the same
        float wx = (float) MudBlobShape.wobble(t, 0), wy = (float) MudBlobShape.wobble(t, 1), wz = (float) MudBlobShape.wobble(t, 2);
        pose.scale(wx, wy, wz);
        for (double[] b : MudBlobShape.body()) {
            blobBox(pose, buffers, light, state, s, b);
        }
        BlockState gloss = state.setValue(QuicksandBlock.SANDY, true);
        for (double[] b : MudBlobShape.gloss()) {
            blobBox(pose, buffers, 0xF000F0, gloss, s, b);
        }
        pose.popPose();
    }

    /** Sand Spout's compacted sand: a small round ball of stacked boxes in a darker sandstone than the sand it was. */
    private void renderBall(BlockState state, float s, PoseStack pose, MultiBufferSource buffers, int light) {
        ResourceLocation id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock());
        net.minecraft.world.level.block.Block dark = net.minecraft.core.registries.BuiltInRegistries.BLOCK
                .get(new ResourceLocation("minecraft", CompactBallShape.darkPath(id.getPath())));
        BlockState shown = dark == Blocks.AIR ? state : dark.defaultBlockState();
        for (double[] b : CompactBallShape.body()) {
            blobBox(pose, buffers, light, shown, s, b);
        }
    }

    /** One box of a rough rock or boulder: centred, turned about the vertical then tilted, in draw-size units. */
    private void rockBox(PoseStack pose, MultiBufferSource buffers, int light, BlockState state, float s, double[] b) {
        pose.pushPose();
        pose.translate(b[0] * s, b[1] * s, b[2] * s);
        pose.mulPose(Axis.YP.rotationDegrees((float) b[6]));
        pose.mulPose(Axis.ZP.rotationDegrees((float) b[7]));
        pose.translate(-b[3] * s / 2.0, -b[4] * s / 2.0, -b[5] * s / 2.0);
        pose.scale((float) (b[3] * s), (float) (b[4] * s), (float) (b[5] * s));
        blocks.renderSingleBlock(state, pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    private void blobBox(PoseStack pose, MultiBufferSource buffers, int light, BlockState state, float s, double[] b) {
        pose.pushPose();
        pose.translate((b[0] - b[3] / 2.0) * s, (b[1] - b[4] / 2.0) * s, (b[2] - b[5] / 2.0) * s);
        pose.scale((float) (b[3] * s), (float) (b[4] * s), (float) (b[5] * s));
        blocks.renderSingleBlock(state, pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    /** Bent metal: a squashed core and jagged folded plates, each the carried block's own model. */
    private void renderCrumpled(EarthBlockConstruct entity, BlockState state, float bend, float s,
                                PoseStack pose, MultiBufferSource buffers, int light) {
        int seed = entity.getId();
        s *= MetalCrumple.overallScale(bend);
        for (int i = 0; i < MetalCrumple.PIECES; i++) {
            float[] p = MetalCrumple.piece(i, bend, seed);
            pose.pushPose();
            pose.translate(p[0] * s, p[1] * s, p[2] * s);
            pose.mulPose(Axis.YP.rotationDegrees(p[4]));
            pose.mulPose(Axis.XP.rotationDegrees(p[3]));
            pose.mulPose(Axis.ZP.rotationDegrees(p[5]));
            pose.translate(-p[6] * s / 2.0, -p[7] * s / 2.0, -p[8] * s / 2.0);
            pose.scale(p[6] * s, p[7] * s, p[8] * s);
            blocks.renderSingleBlock(state, pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }

    /**
     * A stone hand built of the carried block's own model so it reads as a hand and stays rock
     * (P-15): wrist, palm slab, four fingers of different length and a thumb splayed to the side.
     * Fingers lead the way the hand travels (rising: up; flying: at the target); when it is still
     * (gripping) they follow the entity's yaw. Dimensions are in units of the construct's draw size.
     */
    private void renderHand(EarthBlockConstruct entity, float partialTick, PoseStack pose,
                            MultiBufferSource buffers, int light, BlockState state) {
        boolean gripping = entity.mode() == EarthBlockConstruct.Mode.ATTACHED;
        // a gripping hand is bigger and a grey stone, so it reads against a brown mob
        if (gripping) state = Blocks.ANDESITE.defaultBlockState();
        float u = entity.getBbWidth() * entity.renderScale() * HAND_SIZE * (gripping ? RockHandGeometry.GRIP_SCALE : 1f);
        double fx = entity.getX() - entity.xo, fy = entity.getY() - entity.yo, fz = entity.getZ() - entity.zo;
        double flen = Math.sqrt(fx * fx + fy * fy + fz * fz);
        float yawDeg = Mth.lerp(partialTick, entity.yRotO, entity.getYRot());
        float pitchDeg = 0f;
        if (flen > 0.03) {
            yawDeg = (float) Math.toDegrees(Math.atan2(fx, fz));
            pitchDeg = (float) Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, fy / flen))));
        }
        pose.pushPose();
        pose.translate(0.0, entity.getBbHeight() / 2.0, 0.0);
        pose.mulPose(Axis.YP.rotationDegrees(yawDeg));
        pose.mulPose(Axis.XP.rotationDegrees(-pitchDeg));
        // Open in flight (a faint flutter), closing over the target once it has grabbed.
        float t = entity.tickCount + partialTick;
        float close = RockHandGeometry.closeFraction(ticksSinceGrab(entity, t));
        float flutter = 1.5f * Mth.sin(t * 0.3f) * (1f - close);
        float prox = RockHandGeometry.proximalCurlDeg(close) + flutter;
        float dist = RockHandGeometry.distalCurlDeg(close);
        float spread = RockHandGeometry.spreadDeg(close);
        box(pose, buffers, light, state, u, 0, 0, -0.42, 0.26, 0.2, 0.3);          // wrist
        box(pose, buffers, light, state, u, 0, 0, -0.14, 0.62, 0.22, 0.36);        // palm
        double[] fxs = {-0.235, -0.078, 0.078, 0.235};
        double[] fl = RockHandGeometry.FINGER_LENGTH_D;
        for (int i = 0; i < 4; i++) {
            float fan = (i - 1.5f) * spread / 1.5f;
            double first = fl[i] * 0.55, second = fl[i] * 0.45;
            pose.pushPose();
            pose.translate(fxs[i] * u, 0.0, 0.04 * u);
            pose.mulPose(Axis.YP.rotationDegrees(fan));
            pose.mulPose(Axis.XP.rotationDegrees(prox));
            box(pose, buffers, light, state, u, 0, 0, first / 2.0, 0.13, 0.13, first);
            pose.translate(0.0, 0.0, first * u);
            pose.mulPose(Axis.XP.rotationDegrees(dist));
            box(pose, buffers, light, state, u, 0, 0, second / 2.0, 0.12, 0.12, second);
            pose.popPose();
        }
        pose.pushPose();
        pose.translate(0.34 * u, 0.0, -0.2 * u);
        pose.mulPose(Axis.YP.rotationDegrees(38f));
        box(pose, buffers, light, state, u, 0, 0, 0.13, 0.14, 0.14, 0.3);          // thumb
        pose.popPose();
        pose.popPose();
    }

    /** One box of the hand, centred on (cx, cy, cz) with size (sx, sy, sz), all in units of {@code u}. */
    private void box(PoseStack pose, MultiBufferSource buffers, int light, BlockState state, float u,
                     double cx, double cy, double cz, double sx, double sy, double sz) {
        pose.pushPose();
        pose.translate((cx - sx / 2.0) * u, (cy - sy / 2.0) * u, (cz - sz / 2.0) * u);
        pose.scale((float) (sx * u), (float) (sy * u), (float) (sz * u));
        blocks.renderSingleBlock(state, pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    /** The hand's overall size relative to the construct's draw size: a hand wants to be bigger than the cube it replaces. */
    private static final float HAND_SIZE = 3.15f;

    /** Client age at which each gripping hand was first seen attached, so its fingers close from there. */
    private static final java.util.Map<Integer, Float> GRAB_SINCE = new java.util.HashMap<>();

    private static float ticksSinceGrab(EarthBlockConstruct entity, float age) {
        if (entity.mode() != EarthBlockConstruct.Mode.ATTACHED) {
            GRAB_SINCE.remove(entity.getId());
            return 0f;
        }
        if (GRAB_SINCE.size() > 64) GRAB_SINCE.clear();
        return age - GRAB_SINCE.computeIfAbsent(entity.getId(), id -> age);
    }

    @Override
    public ResourceLocation getTextureLocation(EarthBlockConstruct entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
