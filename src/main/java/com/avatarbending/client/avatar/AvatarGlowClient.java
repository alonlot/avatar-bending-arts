package com.avatarbending.client.avatar;

import com.avatarbending.AvatarBending;
import com.avatarbending.avatar.CAvatarActionPacket;
import com.avatarbending.network.Net;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;

/**
 * Avatar State visuals (spec 3.2) and the Avatar keys: glowing eyes (and arrow tattoos for an
 * airbending Avatar) drawn full-bright over the player skin, a pale aura of light motes, and the
 * Avatar State / energybending key bindings.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class AvatarGlowClient {
    private static final ResourceLocation EYES = new ResourceLocation(AvatarBending.MODID, "textures/entity/npc/avatar_glow_eyes.png");
    private static final ResourceLocation FULL = new ResourceLocation(AvatarBending.MODID, "textures/entity/npc/avatar_glow.png");

    public static final KeyMapping AVATAR_STATE = new KeyMapping("key.avatarbending.avatar_state",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, "key.categories.avatarbending");
    public static final KeyMapping ENERGYBEND = new KeyMapping("key.avatarbending.energybend",
            InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), "key.categories.avatarbending");

    /** entity id -> tattoos (true) or eyes only (false), for every glowing Avatar. */
    private static final Map<Integer, Boolean> GLOWING = new HashMap<>();

    private AvatarGlowClient() {}

    public static void set(int entityId, boolean active, boolean tattoos) {
        if (active) GLOWING.put(entityId, tattoos);
        else GLOWING.remove(entityId);
    }

    public static boolean isGlowing(int entityId) { return GLOWING.containsKey(entityId); }

    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent event) {
        event.register(AVATAR_STATE);
        event.register(ENERGYBEND);
    }

    @SubscribeEvent
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void layers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            PlayerRenderer renderer = event.getSkin(skin);
            if (renderer != null) renderer.addLayer(new GlowLayer(renderer));
        }
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
            if (e.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) {
                GLOWING.clear();
                return;
            }
            while (AVATAR_STATE.consumeClick()) Net.sendToServer(new CAvatarActionPacket(0));
            while (ENERGYBEND.consumeClick()) Net.sendToServer(new CAvatarActionPacket(1));
            for (int id : GLOWING.keySet()) {
                var entity = mc.level.getEntity(id);
                if (entity == null) continue;
                for (int i = 0; i < 3; i++) {
                    mc.level.addParticle(ParticleTypes.END_ROD,
                            entity.getX() + (mc.level.random.nextDouble() - 0.5) * 1.2,
                            entity.getY() + mc.level.random.nextDouble() * 2.0,
                            entity.getZ() + (mc.level.random.nextDouble() - 0.5) * 1.2, 0, 0.03, 0);
                }
            }
        });
    }

    /** Draws the glow texture full-bright and translucent over the player model. */
    static final class GlowLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        GlowLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) { super(parent); }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                           float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                           float netHeadYaw, float headPitch) {
            Boolean tattoos = GLOWING.get(player.getId());
            if (tattoos == null) return;
            var consumer = buffers.getBuffer(RenderType.eyes(tattoos ? FULL : EYES));
            getParentModel().renderToBuffer(pose, consumer, 0xF000F0, OverlayTexture.NO_OVERLAY, 1f, 1f, 1f, 1f);
        }
    }
}
