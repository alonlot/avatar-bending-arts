package com.avatarbending.client.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.air.GlideDynamics;
import com.avatarbending.core.air.GliderController;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Third-person look of a held open glider (Air spec line 131: "grasps the two leading spars of
 * the lift wings").
 * <ul>
 *   <li>Arm pose: whoever holds an open glider holds it overhead with both hands, arms straight
 *       up and slightly spread ({@link #GLIDER_HOLD}). The open model's third-person display
 *       transform (gen_air_staff.py) is derived for exactly this arm angle, so the glider lies
 *       flat above the head with the lift wings over the fists. While gliding, the
 *       air_glider_glide clip (client/anim) takes the whole body into the hanging pose.</li>
 *   <li>Banking: a gliding player rolls into a turn, in proportion to the turn rate
 *       ({@link GlideDynamics#bankTarget}), eased per tick and interpolated per frame.</li>
 * </ul>
 * The arm pose is set in RenderPlayerEvent.Pre, after PlayerRenderer#setModelProperties chose the
 * vanilla poses and before setupAnim reads them. Client main thread only.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class GliderPoseRenderer {
    /** Arm roll outward, radians. The display transform in gen_air_staff.py assumes this value. */
    public static final float ARM_ROLL = 0.2f;

    public static final HumanoidModel.ArmPose GLIDER_HOLD = HumanoidModel.ArmPose.create(
            "AVATARBENDING_GLIDER_HOLD", true, (model, entity, arm) -> {
                if (arm == HumanoidArm.RIGHT) {
                    model.rightArm.xRot = (float) Math.PI;
                    model.rightArm.yRot = 0f;
                    model.rightArm.zRot = ARM_ROLL;
                } else {
                    model.leftArm.xRot = (float) Math.PI;
                    model.leftArm.yRot = 0f;
                    model.leftArm.zRot = -ARM_ROLL;
                }
            });

    /** Entity id -> {previous tick bank, current bank} in degrees. */
    private static final Map<Integer, float[]> BANK = new HashMap<>();
    /** Whether the Pre handler pushed the pose stack for the render in progress. */
    private static boolean pushed;

    private GliderPoseRenderer() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderPre(RenderPlayerEvent.Pre event) {
        pushed = false;
        if (event.isCanceled()) return;     // LOWEST: nobody cancels after us, so Post will follow
        Player player = event.getEntity();
        if (GliderController.heldOpenGlider(player).isPresent()
                || GliderFoldHold.holding(player.getId(), player.level().getGameTime())) {
            PlayerModel<AbstractClientPlayer> model = event.getRenderer().getModel();
            model.rightArmPose = GLIDER_HOLD;
            model.leftArmPose = GLIDER_HOLD;
        }
        float[] bank = BANK.get(player.getId());
        if (bank == null) return;
        float degrees = Mth.lerp(event.getPartialTick(), bank[0], bank[1]);
        if (Math.abs(degrees) < 0.05f) return;
        float yaw = Mth.rotLerp(event.getPartialTick(), player.yBodyRotO, player.yBodyRot) * Mth.DEG_TO_RAD;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pushed = true;
        double pivot = player.getBbHeight() * 0.75;
        pose.translate(0.0, pivot, 0.0);
        // Positive degrees roll about the forward axis so the right wing dips: banking right.
        pose.mulPose(new Quaternionf().rotateAxis(degrees * Mth.DEG_TO_RAD, -Mth.sin(yaw), 0f, Mth.cos(yaw)));
        pose.translate(0.0, -pivot, 0.0);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderPost(RenderPlayerEvent.Post event) {
        if (pushed) {
            event.getPoseStack().popPose();
            pushed = false;
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            BANK.clear();
            return;
        }
        Map<Integer, Boolean> seen = new HashMap<>();
        for (AbstractClientPlayer player : level.players()) {
            boolean gliding = AirAppearanceCache.get(player.getId()).gliding() && !player.onGround();
            float[] bank = BANK.get(player.getId());
            if (!gliding && bank == null) continue;
            if (bank == null) {
                bank = new float[2];
                BANK.put(player.getId(), bank);
            }
            float turn = Mth.wrapDegrees(player.getYRot() - player.yRotO);
            float target = gliding ? GlideDynamics.bankTarget(turn) : 0f;
            bank[0] = bank[1];
            bank[1] = GlideDynamics.easeBank(bank[1], target);
            seen.put(player.getId(), Boolean.TRUE);
        }
        for (Iterator<Map.Entry<Integer, float[]>> it = BANK.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Integer, float[]> e = it.next();
            boolean settled = Math.abs(e.getValue()[0]) < 0.05f && Math.abs(e.getValue()[1]) < 0.05f;
            if (!seen.containsKey(e.getKey()) || settled) it.remove();
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        BANK.clear();
        pushed = false;
    }
}
