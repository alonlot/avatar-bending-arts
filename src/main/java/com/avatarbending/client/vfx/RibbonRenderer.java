package com.avatarbending.client.vfx;

import com.avatarbending.AvatarBending;
import com.avatarbending.primitive.Spline;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Renders active fire-whip/water-arc/air-current ribbons as tapered triangle strips following a
 * {@link Spline} (master spec section 6, Layer 2 - "the single largest contributor to looks like
 * the show"). Additive, non-culled, no-depth-write, matching how {@code FLAME_ADDITIVE} blends
 * particles so ribbons and particles read as one continuous effect rather than two layers.
 *
 * <p>The custom {@link RenderType.CompositeState} below is built from freshly constructed
 * {@code RenderStateShard} instances rather than vanilla's own {@code RenderStateShard.NO_CULL} /
 * {@code .COLOR_WRITE} / {@code .POSITION_COLOR_SHADER} constants: those fields are declared
 * {@code protected} on {@code RenderStateShard} in the real 1.20.1 official mappings and are not
 * widened by Forge's access transformer, so an unrelated class in {@code com.avatarbending}
 * cannot read them directly. The shard classes themselves (and their constructors) are public,
 * so building equivalent instances here compiles and behaves identically.</p>
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class RibbonRenderer {

    private static final RenderType RIBBON_ADDITIVE = RenderType.create(
            "avatarbending_ribbon_additive",
            DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.TRIANGLE_STRIP,
            256,
            false,  // affectsCrumbling: irrelevant to a non-block effect
            true,   // sortOnUpload: additive translucents still sort like the "translucent" layer
            RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getPositionColorShader))
                    .setTransparencyState(new RenderStateShard.TransparencyStateShard(
                            "additive_transparency",
                            () -> {
                                RenderSystem.enableBlend();
                                RenderSystem.blendFunc(
                                        GlStateManager.SourceFactor.SRC_ALPHA,
                                        GlStateManager.DestFactor.ONE);
                            },
                            () -> {
                                RenderSystem.disableBlend();
                                RenderSystem.defaultBlendFunc();
                            }))
                    .setWriteMaskState(new RenderStateShard.WriteMaskStateShard(true, false)) // colour yes, depth no - matches particles
                    .setCullState(new RenderStateShard.CullStateShard(false)) // a ribbon is thin and viewed from both sides
                    .createCompositeState(false));

    private static final List<RibbonTrail> ACTIVE = new CopyOnWriteArrayList<>();
    private static final int SEGMENTS_BASE = 24;

    private RibbonRenderer() {}

    /**
     * Spawns a ribbon directly from a client-side effect description - called by
     * {@code ClientVfxHandler}, which is already running client-side and reaches this directly
     * rather than through a dedicated packet (the old {@code SSpawnRibbonPacket} this replaced
     * was dead code - nothing sent it - and was removed as part of the I-4 review fix).
     */
    public static void spawn(List<Vec3> points, int lifeTicks, float r, float g, float b) {
        if (points.size() < 2) {
            AvatarBending.LOGGER.warn("Dropping ribbon spawn with fewer than 2 points");
            return;
        }
        ACTIVE.add(new RibbonTrail(points, lifeTicks, r, g, b));
    }

    /**
     * Ages ribbons on the 20 Hz client tick, not on render (I-1 review finding): the render event
     * this class listens to fires once per frame, so incrementing {@code age} there made
     * {@code RIBBON_LIFE_TICKS} mean "frames", not ticks - 8 frames is 133 ms at 60 fps but
     * 267 ms at 30 fps, against an intended 400 ms (8 real ticks). Rendering still takes
     * {@code partialTick} for smooth sub-tick interpolation of the fade curve; only the age
     * itself moves to a fixed-rate clock.
     */
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (ACTIVE.isEmpty()) return;
        for (RibbonTrail trail : ACTIVE) trail.age++;
        ACTIVE.removeIf(RibbonTrail::isDead);
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        if (ACTIVE.isEmpty()) return;

        Minecraft mc = Minecraft.getInstance();
        PoseStack poseStack = event.getPoseStack();
        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();

        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer consumer = buffers.getBuffer(RIBBON_ADDITIVE);

        poseStack.pushPose();
        poseStack.translate(-cam.x, -cam.y, -cam.z);

        int segments = VfxConfig.get().scaleRibbonSegments(SEGMENTS_BASE);

        for (RibbonTrail trail : ACTIVE) {
            renderOne(consumer, poseStack, trail, segments, event.getPartialTick());
        }

        buffers.endBatch(RIBBON_ADDITIVE);
        poseStack.popPose();
    }

    private static void renderOne(VertexConsumer consumer, PoseStack poseStack, RibbonTrail trail,
                                   int segments, float partialTick) {
        Spline spline = trail.spline;

        float lifeFraction = trail.lifeFraction(partialTick);
        float fadeAlpha = (float) Math.sin(Math.PI * (1.0 - lifeFraction) + 1e-4); // fades in, then out
        Matrix4f pose = poseStack.last().pose();

        double maxWidth = 0.35;
        double[] prevLeft = null, prevRight = null;

        for (int i = 0; i <= segments; i++) {
            float t = i / (float) segments;
            double[] center = spline.pointAt(t);
            double[] ahead = spline.pointAt(Math.min(1f, t + 0.01f));
            double dx = ahead[0] - center[0], dy = ahead[1] - center[1], dz = ahead[2] - center[2];
            double len = Math.max(1e-6, Math.sqrt(dx * dx + dy * dy + dz * dz));
            // A perpendicular in the horizontal plane - good enough for whips/arcs that travel
            // roughly forward; a fully camera-facing ribbon is a documented future refinement.
            double px = -dz / len, pz = dx / len;

            double halfWidth = spline.widthAt(t, maxWidth) * 0.5;
            double[] left = {center[0] + px * halfWidth, center[1], center[2] + pz * halfWidth};
            double[] right = {center[0] - px * halfWidth, center[1], center[2] - pz * halfWidth};

            float alpha = fadeAlpha * (float) Math.sin(Math.PI * t + 1e-4);

            if (prevLeft != null) {
                emit(consumer, pose, prevLeft, trail, alpha);
                emit(consumer, pose, prevRight, trail, alpha);
                emit(consumer, pose, left, trail, alpha);
                emit(consumer, pose, right, trail, alpha);
            }
            prevLeft = left; prevRight = right;
        }
    }

    private static void emit(VertexConsumer consumer, Matrix4f pose, double[] p,
                              RibbonTrail trail, float alpha) {
        consumer.vertex(pose, (float) p[0], (float) p[1], (float) p[2])
                .color(trail.r, trail.g, trail.b, alpha)
                .endVertex();
    }
}
