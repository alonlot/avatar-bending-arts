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
    private static final ResourceLocation AURA = new ResourceLocation(AvatarBending.MODID, "textures/entity/npc/avatar_aura.png");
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

    /**
     * Eye and tattoo glow through the VFX toolkit (true bloom): hot cores in the GLOW style (seen even
     * without bloom) and halos into the bloom buffer only, at the eyes, the head and, for an airbending
     * Avatar, the arrow tips on the hands.
     */
    static void bloom(net.minecraftforge.client.event.RenderLivingEvent.Post<?, ?> event) {
        if (!(event.getEntity() instanceof net.minecraft.world.entity.player.Player player)) return;
        Boolean tattoos = GLOWING.get(player.getId());
        if (tattoos == null) return;
        float partial = event.getPartialTick();
        var pos = player.getPosition(partial);
        float pulse = 0.85f + 0.15f * (float) Math.sin((player.tickCount + partial) * 0.3f);
        double eyeY = pos.y + player.getEyeHeight() - 0.02;
        float yaw = (float) Math.toRadians(net.minecraft.util.Mth.rotLerp(partial, player.yHeadRotO, player.yHeadRot));
        float pitch = (float) Math.toRadians(net.minecraft.util.Mth.lerp(partial, player.xRotO, player.getXRot()));
        double fx = -Math.sin(yaw) * Math.cos(pitch), fy = -Math.sin(pitch), fz = Math.cos(yaw) * Math.cos(pitch);
        double rx = Math.cos(yaw), rz = Math.sin(yaw);
        var view = com.avatarbending.client.vfx.VfxDrawQueue.view();
        var core = com.avatarbending.client.vfx.VfxDrawQueue.sink(com.avatarbending.client.vfx.VfxTextures.GLOW,
                com.avatarbending.client.vfx.VfxDrawQueue.Style.GLOW);
        for (int side : new int[]{-1, 1}) {
            double x = pos.x + fx * 0.27 + rx * 0.075 * side;
            double y = eyeY + fy * 0.27;
            double z = pos.z + fz * 0.27 + rz * 0.075 * side;
            com.avatarbending.primitive.vfx.Billboards.quad(core, view, x, y, z, 0.12, 0, 0f, 0f, 1f, 1f, 1f, 1f, 1f, 1f);
            com.avatarbending.client.vfx.VfxDrawQueue.glowSprite(x, y, z, 0.45, 0.9f, 0.95f, 1f, pulse);
        }
        com.avatarbending.client.vfx.VfxDrawQueue.glowSprite(pos.x, eyeY, pos.z, 0.9, 0.7f, 0.85f, 1f, 0.55f * pulse);
        com.avatarbending.client.vfx.VfxDrawQueue.glowSprite(pos.x, pos.y + 1.0, pos.z, 1.5, 0.55f, 0.7f, 1f, 0.35f * pulse);
        if (tattoos) {
            float body = (float) Math.toRadians(net.minecraft.util.Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot));
            double bx = Math.cos(body), bz = Math.sin(body);
            for (int side : new int[]{-1, 1}) {
                com.avatarbending.client.vfx.VfxDrawQueue.glowSprite(pos.x + bx * 0.37 * side, pos.y + 0.75,
                        pos.z + bz * 0.37 * side, 0.3, 0.7f, 0.9f, 1f, 0.8f * pulse);
            }
            com.avatarbending.client.vfx.VfxDrawQueue.glowSprite(pos.x, pos.y + player.getBbHeight() + 0.05, pos.z,
                    0.35, 0.7f, 0.9f, 1f, 0.7f * pulse);
        }
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        MinecraftForge.EVENT_BUS.addListener(AvatarGlowClient::bloom);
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
                // Light accents only: the Avatar State's main look is the VFX-toolkit meshes and bloom, so these
                // vanilla particles stay sparse (one spiral mote per tick, a wind puff every 3rd, a ground mote every 2nd).
                long time = mc.level.getGameTime();
                double t = time * 0.45;
                // A rising spiral of light around the body.
                double sa = t;
                double sh = ((time * 0.08) % 1.0) * 2.2;
                // At the edge (radius 1.1, every 4th tick) so they never veil the torso or face.
                if (time % 4 == 0) mc.level.addParticle(ParticleTypes.END_ROD, entity.getX() + Math.cos(sa) * 1.1,
                        entity.getY() + sh, entity.getZ() + Math.sin(sa) * 1.1,
                        -Math.sin(sa) * 0.04, 0.04, Math.cos(sa) * 0.04);
                // Wind: a puff of air swirling around the feet and lifting.
                if (time % 3 == 0) {
                    double a = -t * 1.3 + mc.level.random.nextDouble() * 0.4;
                    mc.level.addParticle(ParticleTypes.CLOUD, entity.getX() + Math.cos(a) * 1.5,
                            entity.getY() + 0.15 + mc.level.random.nextDouble() * 0.3, entity.getZ() + Math.sin(a) * 1.5,
                            Math.sin(a) * 0.12, 0.01, -Math.cos(a) * 0.12);
                }
                // Motes drawn up off the ground.
                if (time % 4 == 0) {
                    mc.level.addParticle(ParticleTypes.GLOW, entity.getX() + (mc.level.random.nextDouble() - 0.5) * 2.4,
                            entity.getY() + 0.1, entity.getZ() + (mc.level.random.nextDouble() - 0.5) * 2.4, 0, 0.12, 0);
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
            ResourceLocation tex = tattoos ? FULL : EYES;
            // Rendered as translucent full-bright layers in the normal entity pass: with the VFX
            // engine's glow pipeline active, RenderType.eyes batches no longer reached the screen
            // (finding F-14). The bloom itself comes from the toolkit sprites in bloom().
            // Core: the marks themselves, full-bright.
            getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(tex)), 0xF000F0,
                    OverlayTexture.NO_OVERLAY, 1f, 1f, 1f, 1f);
            // Aura: the whole silhouette, enlarged and additive, pulsing - the body itself seems to shine.
            float breath = 0.75f + 0.25f * (float) Math.sin(ageInTicks * 0.2f);
            for (float scale : new float[]{1.06f, 1.12f}) {
                pose.pushPose();
                pose.scale(scale, scale, scale);
                pose.translate(0, 0.75f / scale - 0.75f, 0); // scale about the waist, not the neck
                float a = (scale < 1.09f ? 0.30f : 0.15f) * breath;
                getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(AURA)), 0xF000F0,
                        OverlayTexture.NO_OVERLAY, 0.85f, 0.93f, 1f, a);
                pose.popPose();
            }
            // Halo: two slightly larger, dimmer, blue-tinted passes read as light spilling off the marks.
            float pulse = 0.75f + 0.25f * (float) Math.sin(ageInTicks * 0.35f);
            for (float scale : new float[]{1.04f, 1.09f}) {
                pose.pushPose();
                pose.scale(scale, scale, scale);
                pose.translate(0, 0.75f / scale - 0.75f, 0);
                float a = (scale < 1.05f ? 0.55f : 0.3f) * pulse;
                getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(tex)), 0xF000F0,
                        OverlayTexture.NO_OVERLAY, 0.8f, 0.92f, 1f, a);
                pose.popPose();
            }
        }
    }
}
