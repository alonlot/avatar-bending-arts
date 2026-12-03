package com.avatarbending.client.vfx;

import com.avatarbending.AvatarBending;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The one place the mod's VFX geometry is drawn each frame, right after vanilla's particles:
 * one-shot and player-anchored meshes, ribbons and decals join what the construct renderers and
 * particles already queued during the frame, and {@link VfxDrawQueue#flush} draws it all (main
 * target, then the glow buffer). Bloom and haze run later, at the end of the level render
 * ({@link AvatarPostChain}).
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class VfxFrame {

    private VfxFrame() {}

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        float pt = event.getPartialTick();
        try {
            MeshEffects.renderFree(pt);
            RibbonRenderer.render(pt);
            com.avatarbending.client.earth.MetalCableRenderer.render(pt);
            com.avatarbending.client.water.WaterSourceDrawClient.render(pt);
            DecalRenderer.render(pt);
        } catch (RuntimeException e) {
            AvatarBending.LOGGER.error("VFX frame build failed; skipping this frame's effects", e);
            VfxDrawQueue.clear();
            return;
        }
        VfxDrawQueue.flush(event.getPoseStack().last().pose());
    }
}
