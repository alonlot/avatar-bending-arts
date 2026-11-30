package com.avatarbending.client.creatures;

import com.avatarbending.client.creatures.model.WingedLemurModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

/**
 * Draws a winged lemur riding a player's shoulder (creatures spec 3.2). Vanilla's shoulder
 * mechanism stores the lemur in the player's shoulder NBT, but vanilla only draws parrots there;
 * this layer, added to both player skins, draws a lemur whose stored id is
 * {@value #LEMUR_ID}.
 */
public class LemurOnShoulderLayer<T extends Player> extends RenderLayer<T, PlayerModel<T>> {
    public static final String LEMUR_ID = "avatarbending:winged_lemur";
    private final WingedLemurModel model;

    public LemurOnShoulderLayer(RenderLayerParent<T, PlayerModel<T>> parent, EntityModelSet models) {
        super(parent);
        this.model = new WingedLemurModel(models.bakeLayer(CreatureClient.WINGED_LEMUR));
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T player, float limbSwing,
                       float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        renderOne(pose, buffers, light, player, ageInTicks, netHeadYaw, true);
        renderOne(pose, buffers, light, player, ageInTicks, netHeadYaw, false);
    }

    private void renderOne(PoseStack pose, MultiBufferSource buffers, int light, T player, float ageInTicks,
                           float netHeadYaw, boolean left) {
        CompoundTag tag = left ? player.getShoulderEntityLeft() : player.getShoulderEntityRight();
        if (!LEMUR_ID.equals(tag.getString("id"))) return;
        pose.pushPose();
        // the shoulder top in the player model's space (as vanilla's parrot layer places it)
        pose.translate(left ? 0.36f : -0.36f, player.isCrouching() ? 0.2f : 0.0f, 0.06f);
        float s = WingedLemurRenderer.MODEL_SCALE * 0.9f;
        pose.scale(s, s, s);
        pose.translate(0.0f, -1.501f, 0.0f); // the model's ground (y = 24 units) onto the shoulder
        model.setupShoulder(ageInTicks + (left ? 0f : 37f), netHeadYaw);
        VertexConsumer vc = buffers.getBuffer(model.renderType(WingedLemurRenderer.TEXTURE));
        model.renderToBuffer(pose, vc, light, OverlayTexture.NO_OVERLAY, 1f, 1f, 1f, 1f);
        pose.popPose();
    }
}
