package com.avatarbending.client.water;

import com.avatarbending.entity.water.IceGauntletConstruct;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * The ice gauntlet (#5 shift): a sheath of ice drawn ON the bender's right arm, in the arm part's own frame
 * (the part already carries the animation pose), so it follows the fist and forearm through every clip. A
 * faceted fist of ice, a thick sleeve of ice over the forearm, knuckle spikes and two spikes up the forearm.
 * Arm-local units: blocks, +y runs from the shoulder down to the hand (the hand ends at 12 px), -z is forward.
 */
public class IceGauntletLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final WaterMeshes.Mesh FIST = WaterMeshes.chunk(7, 0);
    private static final WaterMeshes.Mesh SLEEVE = WaterMeshes.crystal(31, 6, 0.3f, 0.7f, 0.5f, 0.5f);
    private static final WaterMeshes.Mesh KNUCKLE = WaterMeshes.crystal(41, 4, 1.0f, 0.1f, 0.14f, 0.14f);
    private static final WaterMeshes.Mesh FOREARM_SPIKE = WaterMeshes.crystal(53, 4, 1.0f, 0.1f, 0.12f, 0.12f);
    private static final float PX = 1f / 16f;
    private static final float GROW_TICKS = 5f;

    public IceGauntletLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        IceGauntletConstruct g = gauntletOn(player);
        if (g == null) return;
        ModelPart arm = getParentModel().rightArm;
        if (!arm.visible) return;
        float time = g.tickCount + partialTick;
        float grow = Math.min(1f, time / GROW_TICKS);
        float pulse = 1f + 0.03f * (float) Math.sin(time * 0.3);
        float s = grow * pulse;
        Vec3 cam = new Vec3(0, 0, -3); // arm-local view hint for the facet fresnel
        pose.pushPose();
        arm.translateAndRotate(pose);
        float x = -1f * PX; // the arm's centre line
        Vec3 down = new Vec3(0, 1, 0);
        // forearm sleeve, elbow to wrist (about 9 px long, 8 px wide)
        WaterBodyRenderer.ice(pose, buffers, light, new Vec3(x, 8.2f * PX, 0), SLEEVE, 0.7f * s, down, 0.4f, cam);
        // the fist, bigger than the hand, centred on it
        WaterBodyRenderer.ice(pose, buffers, light, new Vec3(x, 11.2f * PX, -0.5f * PX), FIST, 0.26f * s,
                down, 0.4f, cam);
        // knuckle spikes pointing forward and a little down
        for (int k = -1; k <= 1; k++) {
            Vec3 dir = new Vec3(0.18 * k, 0.25, -1).normalize();
            Vec3 at = new Vec3(x + 2.2f * k * PX, 11.4f * PX, -3.2f * PX);
            WaterBodyRenderer.ice(pose, buffers, light, at, KNUCKLE, 0.22f * s, dir, 0f, cam);
        }
        // two spikes up the forearm, swept back toward the elbow
        for (int k = -1; k <= 1; k += 2) {
            Vec3 dir = new Vec3(0.55 * k, -0.7, 0.2).normalize();
            Vec3 at = new Vec3(x + 3.0f * k * PX, 6.5f * PX, 0.5f * PX);
            WaterBodyRenderer.ice(pose, buffers, light, at, FOREARM_SPIKE, 0.12f * s, dir, 0f, cam);
        }
        pose.popPose();
    }

    private static IceGauntletConstruct gauntletOn(AbstractClientPlayer player) {
        if (Minecraft.getInstance().level == null) return null;
        for (Entity e : Minecraft.getInstance().level.entitiesForRendering()) {
            if (e instanceof IceGauntletConstruct g && !g.isClaws() && !g.isRemoved() && g.ownerEntityId() == player.getId()) return g;
        }
        return null;
    }
}
