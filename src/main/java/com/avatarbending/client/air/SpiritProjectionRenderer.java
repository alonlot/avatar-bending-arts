package com.avatarbending.client.air;

import com.avatarbending.entity.air.SpiritProjectionConstruct;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

import java.util.UUID;

/**
 * Draws a projected spirit as its owner seen through water: the owner's own skin on a translucent,
 * pale-blue, softly glowing body (Jinora's projection), arms loose at the sides and the legs trailing,
 * bobbing as it drifts - it floats, it never walks. Full-bright: a spirit carries its own light.
 * Original styling (no assets copied): the vanilla player model with a tint and alpha.
 */
public final class SpiritProjectionRenderer extends EntityRenderer<SpiritProjectionConstruct> {
    /**
     * CONSTANT: the faint see-through body under the glow. Kept low on purpose: in the recorder a
     * stronger translucent pass rendered as a dark, near-opaque figure; the additive glow pass is the
     * spirit's real body (verified in the recorder at these values).
     */
    private static final float R = 0.55f, G = 0.78f, B = 1.0f, ALPHA = 0.92f;
    private final PlayerModel<Player> wide;
    private final PlayerModel<Player> slim;

    public SpiritProjectionRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.wide = new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false);
        this.slim = new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        this.shadowRadius = 0f;
    }

    private static ResourceLocation silhouette;

    /** A 64x64 plain white texture (made once): the figure's shape without the skin's dark pixels. */
    private static ResourceLocation silhouette() {
        if (silhouette == null) {
            com.mojang.blaze3d.platform.NativeImage img = new com.mojang.blaze3d.platform.NativeImage(64, 64, false);
            img.fillRect(0, 0, 64, 64, 0xFFB4CEEC);
            silhouette = Minecraft.getInstance().getTextureManager().register("avatarbending_spirit_silhouette",
                    new net.minecraft.client.renderer.texture.DynamicTexture(img));
        }
        return silhouette;
    }

    @Override
    public ResourceLocation getTextureLocation(SpiritProjectionConstruct spirit) {
        UUID id = spirit.projectionOwner().orElse(null);
        if (id != null && Minecraft.getInstance().level != null
                && Minecraft.getInstance().level.getPlayerByUUID(id) instanceof AbstractClientPlayer p) {
            return p.getSkinTextureLocation();
        }
        return id != null ? DefaultPlayerSkin.getDefaultSkin(id) : DefaultPlayerSkin.getDefaultSkin();
    }

    private boolean slim(SpiritProjectionConstruct spirit) {
        UUID id = spirit.projectionOwner().orElse(null);
        if (id != null && Minecraft.getInstance().level != null
                && Minecraft.getInstance().level.getPlayerByUUID(id) instanceof AbstractClientPlayer p) {
            return "slim".equals(p.getModelName());
        }
        return false;
    }

    @Override
    public void render(SpiritProjectionConstruct spirit, float yaw, float partial, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        // The owner looking through their own spirit does not see its back filling the screen.
        Minecraft mc = Minecraft.getInstance();
        if (mc.getCameraEntity() == spirit && mc.options.getCameraType().isFirstPerson()) return;
        PlayerModel<Player> model = slim(spirit) ? slim : wide;
        float t = spirit.tickCount + partial;
        pose.pushPose();
        pose.translate(0, 0.15 + 0.08 * Mth.sin(t * 0.12f), 0); // floating, a slow bob
        pose.mulPose(Axis.YP.rotationDegrees(180f - Mth.rotLerp(partial, spirit.yRotO, spirit.getYRot())));
        pose.scale(-1f, -1f, 1f); // the model at 1:1: a full-size copy of the owner (never smaller than the body it left)
        pose.translate(0, -1.501, 0);
        pose(model, t);
        // A silhouette of the owner's figure: the skin would multiply the tint to near-black (and vanish
        // when added), so the body is drawn from a plain white texture: a player-shaped pale-blue
        // translucent figure, then additive glow shells for a soft outline.
        ResourceLocation tex = silhouette();
        var vc = buffers.getBuffer(RenderType.entityTranslucentCull(tex));
        model.renderToBuffer(pose, vc, 0xF000F0, OverlayTexture.NO_OVERLAY, R, G, B, ALPHA);
        // The owner's own skin added lightly on top: face, clothes and limbs keep their shapes.
        var skin = buffers.getBuffer(RenderType.eyes(getTextureLocation(spirit)));
        model.renderToBuffer(pose, skin, 0xF000F0, OverlayTexture.NO_OVERLAY, 0.30f, 0.42f, 0.55f, 1f);
        // Soft outline: a slightly larger pale shell, translucent (it shows on a pale floor, unlike light added to it).
        pose.scale(1.12f, 1.06f, 1.12f);
        pose.translate(0, -0.03, 0);
        model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucentCull(tex)), 0xF000F0,
                OverlayTexture.NO_OVERLAY, 0.85f, 0.96f, 1.0f, 0.6f);
        // A soft bright halo: a larger, faint pale shell so the figure stands out from stone.
        pose.scale(1.14f, 1.06f, 1.14f);
        model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucentCull(tex)), 0xF000F0,
                OverlayTexture.NO_OVERLAY, 0.9f, 0.98f, 1.0f, 0.22f);
        pose.popPose();
        super.render(spirit, yaw, partial, pose, buffers, light);
    }

    /** Drifting, not walking: arms loose and a little out, legs trailing back, the head level. */
    private static void pose(PlayerModel<Player> m, float t) {
        float sway = 0.06f * Mth.sin(t * 0.09f);
        m.setAllVisible(true);
        m.hat.visible = m.jacket.visible = m.leftSleeve.visible = m.rightSleeve.visible = false;
        m.leftPants.visible = m.rightPants.visible = false;
        m.head.xRot = 0.05f;
        m.head.yRot = 0f;
        m.rightArm.xRot = 0.15f + sway;
        m.leftArm.xRot = 0.15f - sway;
        m.rightArm.zRot = 0.18f;
        m.leftArm.zRot = -0.18f;
        m.rightLeg.xRot = 0.12f + sway * 0.5f;
        m.leftLeg.xRot = 0.06f - sway * 0.5f;
        m.rightLeg.zRot = 0.03f;
        m.leftLeg.zRot = -0.03f;
        m.body.xRot = 0.08f;
    }
}
