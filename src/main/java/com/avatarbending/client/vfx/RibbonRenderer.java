package com.avatarbending.client.vfx;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.RibbonMath;
import com.avatarbending.primitive.Spline;
import com.avatarbending.vfx.VfxConfig;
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
 *
 * <p><b>Plan 1B amendment E (fixed in Plan 1D task F3): no bridging between ribbons.</b> This
 * used to draw every active ribbon into ONE {@code TRIANGLE_STRIP} batch. A strip connects each
 * new vertex to the previous two, so the last vertices of ribbon A and the first of ribbon B
 * formed real, non-degenerate triangles spanning the world between them - stray polygons as soon
 * as two ribbons are alive. Now (a) the mode is {@code TRIANGLES}: every triangle is three
 * vertices of its own and each ribbon emits whole triangles only (6 vertices per segment), so no
 * triangle can ever take vertices from two ribbons - bridging is structurally impossible, not
 * merely avoided; and (b) the batch is additionally ended after each ribbon, per the rulebook's
 * "one draw batch per ribbon". Sorting on upload is off: additive blending (SRC_ALPHA, ONE)
 * commutes, so draw order cannot change the result (same reasoning as {@code FLAME_ADDITIVE}).</p>
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class RibbonRenderer {

    private static final RenderType RIBBON_ADDITIVE = RenderType.create(
            "avatarbending_ribbon_additive",
            DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.TRIANGLES, // independent triangles: cannot bridge ribbons (amendment E)
            256,
            false,  // affectsCrumbling: irrelevant to a non-block effect
            false,  // sortOnUpload: additive blending commutes, order is irrelevant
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

    // Per-vertex scratch, reused every frame (render thread only) - F4: no per-vertex garbage.
    private static final double[] TANGENT = new double[3];
    private static final double[] TO_CAM = new double[3];
    private static final double[] PERP = new double[3];

    private RibbonRenderer() {}

    /**
     * Spawns a one-shot ribbon from its spec - called by {@code ClientVfxHandler}, which is
     * already running client-side (the old {@code SSpawnRibbonPacket} this replaced was dead code
     * and was removed as part of the I-4 review fix).
     */
    public static void spawn(VfxSpec.Ribbon ribbon) {
        ACTIVE.add(new RibbonTrail(ribbon));
    }

    /** Adds a sustained effect's held ribbon (Plan 1D task F4); the effect releases it later. */
    public static void add(RibbonTrail trail) {
        ACTIVE.add(trail);
    }

    /** Removes a ribbon at once, without a fade (level change / logout). */
    public static void discard(RibbonTrail trail) {
        ACTIVE.remove(trail);
    }

    /** Drops every ribbon (level change / logout). */
    public static void clearAll() {
        ACTIVE.clear();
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
        for (RibbonTrail trail : ACTIVE) trail.tick();
        ACTIVE.removeIf(RibbonTrail::isDead);
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        if (ACTIVE.isEmpty()) return;

        Minecraft mc = Minecraft.getInstance();
        PoseStack poseStack = event.getPoseStack();
        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        float partialTick = event.getPartialTick();

        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();

        poseStack.pushPose();
        poseStack.translate(-cam.x, -cam.y, -cam.z);

        int segments = VfxConfig.get().scaleRibbonSegments(SEGMENTS_BASE);

        for (RibbonTrail trail : ACTIVE) {
            if (!trail.prepare(segments, partialTick)) continue;
            // One draw batch per ribbon (amendment E; see the class javadoc).
            VertexConsumer consumer = buffers.getBuffer(RIBBON_ADDITIVE);
            renderOne(consumer, poseStack, trail, segments, partialTick, cam);
            buffers.endBatch(RIBBON_ADDITIVE);
        }

        poseStack.popPose();
    }

    /**
     * Emits the prepared ribbon as camera-facing triangles. Geometry (spline points, tangents,
     * half-widths) and rgba come precomputed from {@link RibbonTrail#prepare}; only the
     * camera-facing offset is computed here, into reused scratch arrays.
     */
    private static void renderOne(VertexConsumer consumer, PoseStack poseStack, RibbonTrail trail,
                                   int segments, float partialTick, Vec3 cam) {
        double[] centers = trail.centers();
        double[] tangents = trail.tangents();
        double[] halfWidths = trail.halfWidths();
        float[] colors = trail.colors();

        float lifeFraction = trail.lifeFraction(partialTick);
        float fadeAlpha = (float) Math.sin(Math.PI * (1.0 - lifeFraction) + 1e-4); // fades in, then out
        Matrix4f pose = poseStack.last().pose();

        float plx = 0, ply = 0, plz = 0, prx = 0, pry = 0, prz = 0; // previous row's left/right
        float pr = 0, pg = 0, pb = 0, pa = 0;

        for (int i = 0; i <= segments; i++) {
            float t = i / (float) segments;
            double cx = centers[i * 3], cy = centers[i * 3 + 1], cz = centers[i * 3 + 2];
            TANGENT[0] = tangents[i * 3];
            TANGENT[1] = tangents[i * 3 + 1];
            TANGENT[2] = tangents[i * 3 + 2];
            TO_CAM[0] = cam.x - cx;
            TO_CAM[1] = cam.y - cy;
            TO_CAM[2] = cam.z - cz;
            // Camera-facing perpendicular (I-2 review finding): the old horizontal-plane-only
            // perpendicular collapsed to a ~1px line when viewed roughly level (camera sits
            // inside that plane) and to literal zero width when the spline ran straight up/down.
            // tangent x toCam always faces the viewer, with a fallback for the degenerate case
            // where the two are (near) parallel.
            RibbonMath.ribbonPerpendicularInto(TANGENT, TO_CAM, PERP);

            double hw = halfWidths[i];
            float lx = (float) (cx + PERP[0] * hw), ly = (float) (cy + PERP[1] * hw), lz = (float) (cz + PERP[2] * hw);
            float rx = (float) (cx - PERP[0] * hw), ry = (float) (cy - PERP[1] * hw), rz = (float) (cz - PERP[2] * hw);

            // Ramp alpha (F4: RibbonShading now includes it) x the ribbon's taper x its life fade.
            float r = colors[i * 4], g = colors[i * 4 + 1], b = colors[i * 4 + 2];
            float a = fadeAlpha * (float) Math.sin(Math.PI * t + 1e-4) * colors[i * 4 + 3];

            if (i > 0) {
                // Two whole triangles per segment (TRIANGLES mode): prevL-prevR-L and prevR-R-L.
                emit(consumer, pose, plx, ply, plz, pr, pg, pb, pa);
                emit(consumer, pose, prx, pry, prz, pr, pg, pb, pa);
                emit(consumer, pose, lx, ly, lz, r, g, b, a);

                emit(consumer, pose, prx, pry, prz, pr, pg, pb, pa);
                emit(consumer, pose, rx, ry, rz, r, g, b, a);
                emit(consumer, pose, lx, ly, lz, r, g, b, a);
            }
            plx = lx; ply = ly; plz = lz;
            prx = rx; pry = ry; prz = rz;
            pr = r; pg = g; pb = b; pa = a;
        }
    }

    private static void emit(VertexConsumer consumer, Matrix4f pose, float x, float y, float z,
                              float r, float g, float b, float a) {
        consumer.vertex(pose, x, y, z).color(r, g, b, a).endVertex();
    }
}
