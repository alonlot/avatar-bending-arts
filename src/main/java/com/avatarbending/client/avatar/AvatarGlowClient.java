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
    private static final ResourceLocation BLOOM = new ResourceLocation(AvatarBending.MODID, "textures/entity/npc/avatar_bloom.png");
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
     * Fake bloom (vanilla has none): camera-facing additive soft-glow sprites drawn after the player
     * - a large body bloom, a brighter head bloom, and two hot flares just in front of the eyes, so
     * the eyes read as blazing white even at a distance.
     */
    static void bloom(net.minecraftforge.client.event.RenderLivingEvent.Post<?, ?> event) {
        if (!(event.getEntity() instanceof net.minecraft.world.entity.player.Player player)) return;
        if (!GLOWING.containsKey(player.getId())) return;
        PoseStack pose = event.getPoseStack();
        float partial = event.getPartialTick();
        var cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        toCamera = cam.subtract(player.getPosition(partial));
        float age = player.tickCount + partial;
        float pulse = 0.85f + 0.15f * (float) Math.sin(age * 0.3f);
        var buffer = event.getMultiBufferSource().getBuffer(RenderType.eyes(BLOOM));
        float eyeY = player.getEyeHeight();
        sprite(pose, buffer, 0, 1.0f, 0, 3.0f, 0.55f * pulse, 0.65f * pulse, 0.85f * pulse, 0.7f);
        sprite(pose, buffer, 0, eyeY, 0, 1.2f, 0.7f * pulse, 0.8f * pulse, 1f * pulse, 0.6f);
        float yaw = (float) Math.toRadians(net.minecraft.util.Mth.rotLerp(partial, player.yHeadRotO, player.yHeadRot));
        float pitch = (float) Math.toRadians(net.minecraft.util.Mth.lerp(partial, player.xRotO, player.getXRot()));
        double fx = -Math.sin(yaw) * Math.cos(pitch), fy = -Math.sin(pitch), fz = Math.cos(yaw) * Math.cos(pitch);
        double rx = Math.cos(yaw), rz = Math.sin(yaw);
        for (int side : new int[]{-1, 1}) {
            float x = (float) (fx * 0.27 + rx * 0.075 * side);
            float y = (float) (eyeY - 0.02 + fy * 0.27);
            float z = (float) (fz * 0.27 + rz * 0.075 * side);
            sprite(pose, buffer, x, y, z, 0.42f, 1f, 1f, 1f, 0.05f);
            sprite(pose, buffer, x, y, z, 0.2f, 1f, 1f, 1f, 0.05f);
        }
    }

    /** The camera position relative to the entity being drawn (the PoseStack origin in the Post event). */
    private static net.minecraft.world.phys.Vec3 toCamera = new net.minecraft.world.phys.Vec3(0, 0, 1);

    private static void sprite(PoseStack pose, com.mojang.blaze3d.vertex.VertexConsumer buffer,
                               float x, float y, float z, float size, float r, float g, float b, float towardCamera) {
        // A quad perpendicular to the line from this point to the camera, built by hand (robust to
        // whatever camera the recorder or the player uses), nudged toward the camera so the body
        // does not hide it.
        var p = new net.minecraft.world.phys.Vec3(x, y, z);
        var view = toCamera.subtract(p).normalize();
        var up0 = Math.abs(view.y) > 0.95 ? new net.minecraft.world.phys.Vec3(1, 0, 0) : new net.minecraft.world.phys.Vec3(0, 1, 0);
        var right = up0.cross(view).normalize();
        var up = view.cross(right).normalize();
        var c = p.add(view.scale(towardCamera));
        float h = size / 2;
        var m = pose.last().pose();
        var n = pose.last().normal();
        double[][] k = {{-1, -1, 0, 1}, {1, -1, 1, 1}, {1, 1, 1, 0}, {-1, 1, 0, 0}};
        for (double[] q : k) {
            var v = c.add(right.scale(q[0] * h)).add(up.scale(q[1] * h));
            buffer.vertex(m, (float) v.x, (float) v.y, (float) v.z).color(r, g, b, 1f).uv((float) q[2], (float) q[3])
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(n, (float) view.x, (float) view.y, (float) view.z).endVertex();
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
                // A rising spiral of light around the body, plus motes drawn up off the ground.
                double t = mc.level.getGameTime() * 0.45;
                for (int i = 0; i < 3; i++) {
                    double a = t + i * (Math.PI * 2 / 3);
                    double h = ((mc.level.getGameTime() * 0.08 + i * 0.33) % 1.0) * 2.2;
                    mc.level.addParticle(ParticleTypes.END_ROD, entity.getX() + Math.cos(a) * 0.85,
                            entity.getY() + h, entity.getZ() + Math.sin(a) * 0.85,
                            -Math.sin(a) * 0.04, 0.04, Math.cos(a) * 0.04);
                }
                // Wind: a ring of air swirling around the feet and lifting.
                for (int i = 0; i < 2; i++) {
                    double a = -t * 1.3 + i * Math.PI + mc.level.random.nextDouble() * 0.4;
                    mc.level.addParticle(ParticleTypes.CLOUD, entity.getX() + Math.cos(a) * 1.5,
                            entity.getY() + 0.15 + mc.level.random.nextDouble() * 0.3, entity.getZ() + Math.sin(a) * 1.5,
                            Math.sin(a) * 0.12, 0.03, -Math.cos(a) * 0.12);
                }
                for (int i = 0; i < 2; i++) {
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
            // Core: the marks themselves, full-bright and additive.
            getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(tex)), 0xF000F0,
                    OverlayTexture.NO_OVERLAY, 1f, 1f, 1f, 1f);
            // Aura: the whole silhouette, enlarged and additive, pulsing - the body itself seems to shine.
            float breath = 0.75f + 0.25f * (float) Math.sin(ageInTicks * 0.2f);
            for (float scale : new float[]{1.06f, 1.12f}) {
                pose.pushPose();
                pose.scale(scale, scale, scale);
                pose.translate(0, 0.75f / scale - 0.75f, 0); // scale about the waist, not the neck
                float k = (scale < 1.09f ? 0.24f : 0.12f) * breath;
                getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(AURA)), 0xF000F0,
                        OverlayTexture.NO_OVERLAY, 0.75f * k, 0.88f * k, k, 1f);
                pose.popPose();
            }
            // Halo: two slightly larger, dimmer, blue-tinted passes read as light spilling off the marks.
            float pulse = 0.75f + 0.25f * (float) Math.sin(ageInTicks * 0.35f);
            for (float scale : new float[]{1.04f, 1.09f}) {
                pose.pushPose();
                pose.scale(scale, scale, scale);
                pose.translate(0, 0.75f / scale - 0.75f, 0);
                float k = (scale < 1.05f ? 0.55f : 0.3f) * pulse;
                getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(tex)), 0xF000F0,
                        OverlayTexture.NO_OVERLAY, 0.7f * k, 0.85f * k, k, 1f);
                pose.popPose();
            }
        }
    }
}
