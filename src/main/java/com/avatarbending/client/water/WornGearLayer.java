package com.avatarbending.client.water;

import com.avatarbending.core.water.WornGear;
import com.avatarbending.registry.WaterItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * The Water Tribe gear a player visibly wears (rules in {@link WornGear}, state told by the server):
 * <ul>
 *   <li>water skin: a small copy of the 3D pouch on a leather belt at the right front hip, in the body
 *       part's frame (so it follows the torso through every pose and sneak). Not drawn while a skin is
 *       held in the main hand.</li>
 *   <li>betrothal necklace: a thin blue band round the base of the neck with a small round carved stone at
 *       the throat (pale blue-grey, a darker wave cut into it).</li>
 *   <li>betrothal armband: a thin blue band round the left upper arm.</li>
 * </ul>
 * Everything is flat-coloured boxes just outside the body, jacket/sleeve layer or chest armour (a few
 * hundredths of a pixel never share a plane with another layer), so nothing floats and nothing z-fights.
 */
public class WornGearLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation WHITE = new ResourceLocation("textures/misc/white.png");
    private static final float PX = 1f / 16f;
    private static final int[] BAND = {58, 116, 206};
    private static final int[] BAND_EDGE = {30, 62, 140};
    private static final int[] STONE = {170, 194, 208};
    private static final int[] STONE_EDGE = {88, 116, 140};
    private static final int[] WAVE = {52, 82, 116};
    private static final int[] BELT = {92, 60, 34};
    private static final int[] BUCKLE = {196, 160, 104};
    /** The skin model is a 16 px block; this scale makes the pouch about 4.5 px wide at the hip. */
    private static final float SKIN_SCALE = 0.55f;

    public WornGearLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (player.isInvisible() || player.isSpectator()) return;
        int mask = WornGearClient.get(player.getId());
        if (mask == 0) return;
        boolean chest = !player.getItemBySlot(EquipmentSlot.CHEST).isEmpty();
        boolean legs = !player.getItemBySlot(EquipmentSlot.LEGS).isEmpty();
        // how far outside the bare body a flat layer must sit: past the jacket/sleeve layer (0.25 px),
        // or past the chest armour's inflated shell (1 px) / the leggings' (0.5 px)
        float shell = chest ? 1.3f : 0.5f;
        PlayerModel<AbstractClientPlayer> model = getParentModel();

        boolean slim = "slim".equals(player.getModelName());
        if (WornGear.showHipSkin(mask, player.getMainHandItem().is(WaterItems.WATER_SKIN.get()))) {
            pose.pushPose();
            model.body.translateAndRotate(pose);
            float belt = Math.max(shell, legs ? 0.8f : 0.5f);
            hipSkin(pose, buffers, light, player, mask, belt);
            pose.popPose();
        }
        if (WornGear.showNecklace(mask)) {
            pose.pushPose();
            model.body.translateAndRotate(pose);
            necklace(pose, buffers.getBuffer(flat()), light, shell);
            pose.popPose();
        }
        if (WornGear.showArmband(mask)) {
            pose.pushPose();
            model.leftArm.translateAndRotate(pose);
            armband(pose, buffers.getBuffer(flat()), light, shell, slim ? 3f : 4f);
            pose.popPose();
        }
    }

    private static RenderType flat() {
        return RenderType.entityCutoutNoCull(WHITE);
    }

    private void hipSkin(PoseStack pose, MultiBufferSource buffers, int light,
                         AbstractClientPlayer player, int mask, float shell) {
        // (a buffer is fetched per part: drawing the item model in between ends an earlier one)
        VertexConsumer vc = buffers.getBuffer(flat());
        // the belt: a thin leather band round the waist (body spans x -4..4, z -2..2, y 0..12 in px)
        band(pose, vc, light, -4f - shell, 9.6f, -2f - shell, 4f + shell, 10.9f, 2f + shell, BELT);
        // a small buckle plate on the front, so the belt reads as one
        box(pose, vc, light, -1.2f, 9.5f, -2f - shell - 0.35f, 1.2f, 11.0f, -2f - shell, BUCKLE);
        // the pouch hangs from the belt at the right front hip, nested against the body (0.3 px)
        boolean full = (mask & WornGear.SKIN_FULL) != 0;
        pose.pushPose();
        pose.translate(-(3.6f + 2.0f) * PX, 14.2f * PX, -(2f + shell + 1.4f) * PX);
        pose.scale(SKIN_SCALE, -SKIN_SCALE, -SKIN_SCALE); // the part frame is flipped (y down, z back)
        ItemStack stack = new ItemStack(WaterItems.WATER_SKIN.get());
        if (full) stack.getOrCreateTag().putInt("Charges", 8);
        Minecraft.getInstance().getItemRenderer().renderStatic(player, stack, ItemDisplayContext.NONE, false,
                pose, buffers, player.level(), light, OverlayTexture.NO_OVERLAY, player.getId());
        pose.popPose();
    }

    private void necklace(PoseStack pose, VertexConsumer vc, int light, float shell) {
        float x = 4f + shell * 0.9f;
        float z = 2f + shell * 0.9f;
        // a thin band round the base of the neck (just under the chin: body y 0.2..1.4)
        band(pose, vc, light, -x, 0.2f, -z, x, 1.4f, z, BAND);
        // the cord drop to the pendant, then the round carved stone at the throat
        float front = -z - 0.1f;
        box(pose, vc, light, -0.35f, 1.4f, front - 0.25f, 0.35f, 2.4f, front, BAND_EDGE);
        box(pose, vc, light, -2.2f, 2.7f, front - 0.5f, 2.2f, 5.5f, front, STONE_EDGE);   // rounded: a wide
        box(pose, vc, light, -1.6f, 2.2f, front - 0.5f, 1.6f, 6.0f, front, STONE_EDGE);   // and a tall box
        box(pose, vc, light, -1.9f, 2.9f, front - 0.7f, 1.9f, 5.3f, front - 0.5f, STONE);   // pale face
        box(pose, vc, light, -1.3f, 2.5f, front - 0.7f, 1.3f, 5.7f, front - 0.5f, STONE);
        // the carved wave: a dark curl cut into the face
        box(pose, vc, light, -1.5f, 4.3f, front - 0.9f, -0.5f, 4.9f, front - 0.7f, WAVE);
        box(pose, vc, light, -0.5f, 3.8f, front - 0.9f, 0.5f, 4.3f, front - 0.7f, WAVE);
        box(pose, vc, light, 0.5f, 3.3f, front - 0.9f, 1.5f, 3.8f, front - 0.7f, WAVE);
        box(pose, vc, light, 0.5f, 4.1f, front - 0.9f, 1.2f, 4.6f, front - 0.7f, WAVE);
    }

    private void armband(PoseStack pose, VertexConsumer vc, int light, float shell, float width) {
        // the arm part's cube spans x -1..width-1, y -2..10, z -2..2 (left arm); the band sits on the upper arm
        float o = shell * 0.9f;
        band(pose, vc, light, -1f - o, 0.6f, -2f - o, width - 1f + o, 2.2f, 2f + o, BAND);
        // a darker edge line at the lower rim so it reads as a woven strap
        band(pose, vc, light, -1f - o - 0.05f, 2.0f, -2f - o - 0.05f, width - 1f + o + 0.05f, 2.3f, 2f + o + 0.05f, BAND_EDGE);
    }

    /** A four-sided ring (open top and bottom ends are covered too, it is only a thin strip). */
    private static void band(PoseStack pose, VertexConsumer vc, int light,
                             float x0, float y0, float z0, float x1, float y1, float z1, int[] c) {
        box(pose, vc, light, x0, y0, z0, x1, y1, z1, c);
    }

    /** A solid box, corners in model pixels, flat colour, six lit faces. */
    private static void box(PoseStack pose, VertexConsumer vc, int light,
                            float x0, float y0, float z0, float x1, float y1, float z1, int[] c) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        x0 *= PX; x1 *= PX; y0 *= PX; y1 *= PX; z0 *= PX; z1 *= PX;
        face(vc, m, n, light, c, 0, 0, -1, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0);
        face(vc, m, n, light, c, 0, 0, 1, x1, y0, z1, x0, y0, z1, x0, y1, z1, x1, y1, z1);
        face(vc, m, n, light, c, -1, 0, 0, x0, y0, z1, x0, y0, z0, x0, y1, z0, x0, y1, z1);
        face(vc, m, n, light, c, 1, 0, 0, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0);
        face(vc, m, n, light, c, 0, -1, 0, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0);
        face(vc, m, n, light, c, 0, 1, 0, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1);
    }

    private static void face(VertexConsumer vc, Matrix4f m, Matrix3f n, int light, int[] c,
                             float nx, float ny, float nz, float... p) {
        for (int i = 0; i < 4; i++) {
            vc.vertex(m, p[i * 3], p[i * 3 + 1], p[i * 3 + 2]).color(c[0], c[1], c[2], 255)
                    .uv(i == 1 || i == 2 ? 1f : 0f, i >= 2 ? 1f : 0f).overlayCoords(OverlayTexture.NO_OVERLAY)
                    .uv2(light).normal(n, nx, ny, nz).endVertex();
        }
    }
}
