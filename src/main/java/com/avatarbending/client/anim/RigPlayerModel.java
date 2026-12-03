package com.avatarbending.client.anim;

import com.avatarbending.AvatarBending;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

/**
 * Player model that re-attaches head and limbs to the torso (see {@link RigAttachment}) while the
 * bending animation layer is playing. The mod has no mixins, so the vanilla renderer's model is
 * replaced by this subclass once at {@code AddLayers}.
 */
public class RigPlayerModel extends PlayerModel<AbstractClientPlayer> {

    public RigPlayerModel(ModelPart root, boolean slim) {
        super(root, slim);
    }

    @Override
    public void setupAnim(AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        super.setupAnim(player, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        ModifierLayer<IAnimation> layer = PlayerAnimDriver.layerFor(player);
        if (layer == null || !layer.isActive()) {
            return;
        }
        RigAttachmentModel.apply(this);
        hat.copyFrom(head);
        jacket.copyFrom(body);
        leftSleeve.copyFrom(leftArm);
        rightSleeve.copyFrom(rightArm);
        leftPants.copyFrom(leftLeg);
        rightPants.copyFrom(rightLeg);
    }

    /** Swaps the model of both player renderers (default and slim). HIGHEST so later layer hooks see it. */
    @Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Install {
        /** SRG name of LivingEntityRenderer.model. */
        private static final String MODEL_FIELD = "f_115290_";

        private Install() {}

        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
            for (String skin : event.getSkins()) {
                try {
                    PlayerRenderer renderer = event.getSkin(skin);
                    if (renderer == null) continue;
                    boolean slim = "slim".equals(skin);
                    RigPlayerModel model = new RigPlayerModel(
                            event.getContext().bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER), slim);
                    ObfuscationReflectionHelper.setPrivateValue(LivingEntityRenderer.class, renderer, model, MODEL_FIELD);
                } catch (Throwable t) {
                    AvatarBending.LOGGER.warn("Rig attachment: could not install the player model for skin '{}'; "
                            + "heads and limbs will not be re-attached to the torso", skin, t);
                }
            }
        }
    }
}
