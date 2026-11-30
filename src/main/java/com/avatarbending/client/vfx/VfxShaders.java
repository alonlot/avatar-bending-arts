package com.avatarbending.client.vfx;

import com.avatarbending.AvatarBending;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.function.Consumer;

/**
 * The mod's own core shaders (VFX engine upgrade). Every one is optional: a shader that fails to
 * compile or load (software GL quirks, a resource pack, a driver without GLSL 150) is logged once
 * and stays null, and every caller falls back - meshes and particles to vanilla shaders with
 * additive blending, the bloom/haze chain to off. Nothing here may throw into the resource reload.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class VfxShaders {

    private static ShaderInstance mesh;
    private static ShaderInstance particle;
    private static ShaderInstance bloomPrefilter;
    private static ShaderInstance bloomBlur;
    private static ShaderInstance heatHaze;
    private static ShaderInstance bloomCopy;

    private VfxShaders() {}

    public static ShaderInstance mesh() { return mesh; }
    public static ShaderInstance particle() { return particle; }
    public static ShaderInstance bloomPrefilter() { return bloomPrefilter; }
    public static ShaderInstance bloomBlur() { return bloomBlur; }
    public static ShaderInstance heatHaze() { return heatHaze; }
    public static ShaderInstance bloomCopy() { return bloomCopy; }

    /** True when every post-processing shader loaded, so the glow chain may run. */
    public static boolean postReady() {
        return bloomPrefilter != null && bloomBlur != null && bloomCopy != null && heatHaze != null;
    }

    @SubscribeEvent
    public static void register(RegisterShadersEvent event) {
        mesh = null;
        particle = null;
        bloomPrefilter = null;
        bloomBlur = null;
        heatHaze = null;
        bloomCopy = null;
        if (System.getenv("AVATARBENDING_VFX_NO_SHADERS") != null) {
            // Test switch: behave like a driver that loads none of the mod's shaders (fallback path).
            AvatarBending.LOGGER.warn("AVATARBENDING_VFX_NO_SHADERS set: VFX shaders not loaded, using fallbacks");
            GlowPipeline.invalidate();
            return;
        }
        load(event, "vfx_mesh", DefaultVertexFormat.POSITION_COLOR_TEX, s -> mesh = s);
        load(event, "vfx_particle", DefaultVertexFormat.PARTICLE, s -> particle = s);
        load(event, "bloom_prefilter", DefaultVertexFormat.POSITION, s -> bloomPrefilter = s);
        load(event, "bloom_blur", DefaultVertexFormat.POSITION, s -> bloomBlur = s);
        load(event, "heat_haze", DefaultVertexFormat.POSITION, s -> heatHaze = s);
        load(event, "bloom_copy", DefaultVertexFormat.POSITION, s -> bloomCopy = s);
        // The glow buffers belong to the old shaders' GL context state; rebuild lazily.
        GlowPipeline.invalidate();
    }

    private static void load(RegisterShadersEvent event, String name, VertexFormat format,
                             Consumer<ShaderInstance> sink) {
        try {
            ShaderInstance shader = new ShaderInstance(event.getResourceProvider(),
                    new ResourceLocation(AvatarBending.MODID, name), format);
            event.registerShader(shader, sink);
        } catch (Throwable t) {
            // Loud once, then fall back: the effect degrades, the game keeps running.
            AvatarBending.LOGGER.error("VFX shader {} failed to load; falling back without it", name, t);
        }
    }
}
