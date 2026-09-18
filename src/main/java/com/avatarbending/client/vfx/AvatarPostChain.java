package com.avatarbending.client.vfx;

import com.avatarbending.AvatarBending;
import com.mojang.blaze3d.shaders.AbstractUniform;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EffectInstance;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.IOException;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * Loads and drives the bloom/heat-haze {@link PostChain} (master spec section 6, Layer 3).
 * Auto-disables when a shaderpack loader is present ({@link VfxConfig#isShaderModPresent()}) so
 * Iris/Oculus users are not broken, and when quality is below High
 * ({@link VfxConfig#postChainShouldRun()} combines both checks).
 *
 * <p><b>Reflection note:</b> the plan's own API-verification pass confirmed {@code PostChain} has
 * no {@code setUniform} method and pointed at {@code postChain.passes} instead - but checked
 * against the real 1.20.1 official-mapped Forge 47.4.23 jar, {@code passes} is declared
 * {@code private final List<PostPass>} with no getter, and Forge does not access-transform it.
 * Mappings are "official" (see {@code gradle.properties}), so field names are identical between
 * the dev and production runtime - a one-time reflective {@code setAccessible} lookup of that
 * exact field is stable across both environments, and is the only way to reach each pass's
 * {@link EffectInstance} to drive the {@code HazeStrength}/{@code GameTime} uniforms per frame.</p>
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class AvatarPostChain {

    private static final ResourceLocation CHAIN_LOCATION =
            new ResourceLocation(AvatarBending.MODID, "shaders/post/avatar_bloom_haze.json");

    private static final Field PASSES_FIELD = resolvePassesField();

    private static Field resolvePassesField() {
        try {
            Field f = PostChain.class.getDeclaredField("passes");
            f.setAccessible(true);
            return f;
        } catch (ReflectiveOperationException e) {
            AvatarBending.LOGGER.warn(
                    "Could not reflect PostChain.passes; avatar_bloom_haze uniforms will not update", e);
            return null;
        }
    }

    private static PostChain chain;
    private static boolean loadFailed = false;
    private static int chainWidth = -1;
    private static int chainHeight = -1;

    /** Heat sources accumulate strength each frame and decay; fed by abilities (e.g. Fire Fists
     *  via the packet seam Task 9 builds), consumed here to drive the HazeStrength uniform. */
    private static final List<Float> activeStrengths = new ArrayList<>();
    private static float currentStrength = 0f;

    private AvatarPostChain() {}

    public static void markHeatSource(Vec3 ignoredPosition, float strength) {
        activeStrengths.add(strength);
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;

        if (!VfxConfig.postChainShouldRun()) {
            closeChain();
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        int width = mc.getWindow().getWidth();
        int height = mc.getWindow().getHeight();

        if (chain == null && !loadFailed) {
            try {
                chain = new PostChain(mc.getTextureManager(), mc.getResourceManager(),
                        mc.getMainRenderTarget(), CHAIN_LOCATION);
                chain.resize(width, height);
                chainWidth = width;
                chainHeight = height;
            } catch (IOException e) {
                // Loud on purpose (C-1): this used to log at warn and degrade to total silence -
                // the entire bloom/heat-haze layer would disable itself forever with nothing in
                // the log a player or developer would notice. A load failure here means the
                // mod's headline "fire doesn't look like vanilla fire" effect is not running.
                AvatarBending.LOGGER.error("Failed to load avatar_bloom_haze post chain, disabling it", e);
                loadFailed = true;
                return;
            }
        }
        if (chain == null) return;

        if (width != chainWidth || height != chainHeight) {
            chain.resize(width, height);
            chainWidth = width;
            chainHeight = height;
        }

        currentStrength = Math.max(0f, currentStrength * 0.9f); // decay
        for (float s : activeStrengths) currentStrength = Math.min(1.5f, currentStrength + s);
        activeStrengths.clear();

        setUniform("HazeStrength", currentStrength);
        setUniform("GameTime", (mc.level == null ? 0 : mc.level.getGameTime()) / 20.0f);
        chain.process(event.getPartialTick());

        // C-2: PostPass.process() ends with outTarget.unbindWrite(), which binds GL framebuffer
        // 0 - not Minecraft's main render target. This runs at AFTER_LEVEL, immediately before
        // vanilla clears and draws the first-person hand/item into what it assumes is still the
        // main target; left unbound, that clear hits the window's default framebuffer instead and
        // the hand/item render gets lost. Vanilla's own post-effect call sites always restore this
        // state themselves - mirror that here.
        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
        mc.getMainRenderTarget().bindWrite(true);
    }

    private static void closeChain() {
        if (chain != null) {
            chain.close();
            chain = null;
            chainWidth = -1;
            chainHeight = -1;
        }
        activeStrengths.clear();
        currentStrength = 0f;
    }

    private static void setUniform(String name, float value) {
        if (PASSES_FIELD == null || chain == null) return;
        try {
            @SuppressWarnings("unchecked")
            List<PostPass> passes = (List<PostPass>) PASSES_FIELD.get(chain);
            for (PostPass pass : passes) {
                EffectInstance effect = pass.getEffect();
                AbstractUniform uniform = effect.safeGetUniform(name);
                if (uniform != null) uniform.set(value);
            }
        } catch (ReflectiveOperationException | ClassCastException e) {
            AvatarBending.LOGGER.warn("Failed to set avatar_bloom_haze uniform {}", name, e);
        }
    }
}
