package com.avatarbending.client.combat;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.combat.ReactionPose;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The two render-time effects of the combat core, both done in {@link RenderLivingEvent} without a
 * mixin, for players (playerAnimator rig) and mobs alike:
 * <ul>
 *   <li>Reaction pose (SPEC 1.3): the body tilts back on a flinch, falls and lies flat while down
 *       and rises during the get-up, by rotating the pose stack about the feet across the facing.</li>
 *   <li>White flash (SPEC 1.4): while {@link ClientImpact#isFlashing} the vanilla render is cancelled
 *       and the SAME renderer draws the body again with a {@link WhiteVertexConsumer.Source}, which
 *       forces the white overlay and full light. A re-entrancy flag lets the nested render through.</li>
 * </ul>
 * Client thread only.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class ReactionRenderer {
    /** True while the white re-render runs: its Pre must not start another one. */
    private static boolean whitePass;
    /** Whether Pre pushed the pose stack for the render in progress (Post pops it). */
    private static boolean pushed;

    private ReactionRenderer() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void onPre(RenderLivingEvent.Pre event) {
        pushed = false;
        if (event.isCanceled()) return; // nobody cancels after LOWEST, so Post will follow for a render that goes on
        LivingEntity entity = event.getEntity();
        if (!whitePass && ClientImpact.isFlashing(entity)) {
            event.setCanceled(true);
            if (ClientImpact.firstRender(entity)) AvatarBending.LOGGER.info("[combat] white flash render {}", entity.getId());
            whitePass = true;
            try {
                float yaw = Mth.lerp(event.getPartialTick(), entity.yRotO, entity.getYRot());
                event.getRenderer().render(entity, yaw, event.getPartialTick(), event.getPoseStack(),
                        new WhiteVertexConsumer.Source(event.getMultiBufferSource()), event.getPackedLight());
            } finally {
                whitePass = false;
            }
            return;
        }
        applyPose(event.getPoseStack(), entity, event.getPartialTick());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPost(RenderLivingEvent.Post event) {
        if (pushed) {
            event.getPoseStack().popPose();
            pushed = false;
        }
    }

    private static void applyPose(PoseStack stack, LivingEntity entity, float partial) {
        ClientReactions.Entry entry = ClientReactions.get(entity.getId());
        if (entry == null) return;
        float t = (entity.level().getGameTime() - entry.startTick()) + partial;
        ReactionPose.Pose pose = ReactionPose.of(entry.phase(), t, entry.length());
        if (pose.tiltDegrees() == 0f && pose.lift() == 0f) return;
        float body = Mth.rotLerp(partial, entity.yBodyRotO, entity.yBodyRot);
        stack.pushPose();
        pushed = true;
        // Tilt about the horizontal axis across the facing: turn the facing onto +Z, lean, turn back.
        stack.translate(0.0, pose.lift(), 0.0);
        stack.mulPose(Axis.YP.rotationDegrees(-body));
        stack.mulPose(Axis.XP.rotationDegrees(pose.tiltDegrees()));
        stack.mulPose(Axis.YP.rotationDegrees(body));
    }
}
