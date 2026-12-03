package com.avatarbending.client.air;

import com.avatarbending.AvatarBending;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * The Air Nomad arrow tattoos (Air spec lines 219-224, R-TATTOO), drawn over the player's own
 * skin. Ruling R-HEAD: this layer never paints a skin colour (no scalp overlay); the only thing it
 * draws is the light-blue arrows, the head's included. Hair removal for a shaved head is
 * {@link AirHeadStyleHooks}' job (it hides the skin's hat layer). Reads only AirAppearanceCache,
 * which the server fills for the local player and for every player it tracks.
 */
public class AirAppearanceLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final ResourceLocation TATTOO_WIDE = tex("arrow_tattoo_wide");
    public static final ResourceLocation TATTOO_SLIM = tex("arrow_tattoo_slim");
    /** The same arrows in #F5F7F4: drawn full-bright while the Avatar State glows. */
    public static final ResourceLocation TATTOO_WIDE_GLOW = tex("arrow_tattoo_wide_glow");
    public static final ResourceLocation TATTOO_SLIM_GLOW = tex("arrow_tattoo_slim_glow");
    /** Just outside the skin so it never z-fights it; armour (far more inflated) still covers it. */
    private static final float TATTOO_INFLATE = 0.02f;

    private final boolean slim;
    private final PlayerModel<AbstractClientPlayer> tattooModel;

    public AirAppearanceLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent,
                              boolean slim) {
        super(parent);
        this.slim = slim;
        this.tattooModel = new PlayerModel<>(LayerDefinition.create(
                PlayerModel.createMesh(new CubeDeformation(TATTOO_INFLATE), slim), 64, 64).bakeRoot(), slim);
    }

    private static ResourceLocation tex(String name) {
        return new ResourceLocation(AvatarBending.MODID, "textures/entity/air/" + name + ".png");
    }

    /** Pure: tattoos show on a tattooed, visible player and nothing else ever paints (R-HEAD). */
    static boolean drawsTattoo(AirAppearanceCache.Appearance look, boolean invisible) {
        return look.tattooed() && !invisible;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (!drawsTattoo(AirAppearanceCache.get(player.getId()), player.isInvisible())) return;
        PlayerModel<AbstractClientPlayer> parent = getParentModel();
        // Pose (and, with the animation library, its limb bends) follows the parent every frame.
        parent.copyPropertiesTo(tattooModel);
        // Ink only where the skin's own base part is drawn (a spectator shows just a head); the
        // outer layers would put ink on the hat/jacket/sleeve/pants UV, which carries none.
        tattooModel.head.visible = parent.head.visible;
        tattooModel.body.visible = parent.body.visible;
        tattooModel.rightArm.visible = parent.rightArm.visible;
        tattooModel.leftArm.visible = parent.leftArm.visible;
        tattooModel.rightLeg.visible = parent.rightLeg.visible;
        tattooModel.leftLeg.visible = parent.leftLeg.visible;
        tattooModel.hat.visible = false;
        tattooModel.jacket.visible = false;
        tattooModel.leftSleeve.visible = false;
        tattooModel.rightSleeve.visible = false;
        tattooModel.leftPants.visible = false;
        tattooModel.rightPants.visible = false;
        if (com.avatarbending.client.avatar.AvatarGlowClient.isGlowing(player.getId())) {
            tattooModel.renderToBuffer(pose,
                    buffers.getBuffer(RenderType.entityTranslucentEmissive(slim ? TATTOO_SLIM_GLOW : TATTOO_WIDE_GLOW)),
                    0xF000F0, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, 1f, 1f, 1f, 1f);
            return;
        }
        tattooModel.renderToBuffer(pose,
                buffers.getBuffer(RenderType.entityCutoutNoCull(slim ? TATTOO_SLIM : TATTOO_WIDE)),
                light, LivingEntityRenderer.getOverlayCoords(player, 0f), 1f, 1f, 1f, 1f);
    }

    /** Logs a missing overlay at error level (called once per renderer reload). */
    public static void verifyTextures() {
        var resources = Minecraft.getInstance().getResourceManager();
        for (ResourceLocation id : List.of(TATTOO_WIDE, TATTOO_SLIM)) {
            if (resources.getResource(id).isEmpty()) {
                AvatarBending.LOGGER.error("Air appearance texture missing: {} - arrow tattoos will render wrong", id);
            }
        }
    }
}
