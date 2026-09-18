package com.avatarbending.client.vfx;

import com.avatarbending.AvatarBending;
import com.avatarbending.primitive.HeatHazeGate;
import com.avatarbending.vfx.VfxConfig;
import com.mojang.blaze3d.shaders.AbstractUniform;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EffectInstance;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

import org.joml.Vector3f;

import java.io.IOException;
import java.lang.reflect.Field;
import java.util.List;

/**
 * Loads and drives the bloom/heat-haze {@link PostChain} (master spec section 6, Layer 3).
 * Auto-disables when a shaderpack loader is present ({@link VfxConfig#isShaderModPresent()}) so
 * Iris/Oculus users are not broken, and when quality is below High
 * ({@link VfxConfig#postChainShouldRun()} combines both checks).
 *
 * <p><b>Reflection note (C-1 fix):</b> the previous version of this class resolved
 * {@code PostChain.passes} with a bare {@code PostChain.class.getDeclaredField("passes")},
 * reasoning that {@code mapping_channel=official} (see {@code gradle.properties}) makes the field
 * name identical in dev and production. <b>That reasoning was wrong</b>: the mapping channel only
 * names the dev environment. A shipped jar runs under {@code reobfJar} (see {@code build.gradle}),
 * which rewrites bytecode field/method *references* to SRG names but never touches a string
 * literal handed to reflection - confirmed directly against this project's own
 * {@code build/createMcpToSrg/output.tsrg}, which maps {@code passes -> f_110009_}. So in any real
 * jar, {@code getDeclaredField("passes")} threw {@code NoSuchFieldException}, the field resolved
 * to {@code null}, {@link #setUniform} returned early every frame, {@code HazeStrength}/
 * {@code GameTime} stayed at {@code heat_haze.json}'s {@code 0.0} defaults, and at
 * {@code HazeStrength == 0} the fragment shader is a no-op copy of the frame - the whole
 * bloom/heat-haze layer silently never worked for a real user, while still paying for two
 * fullscreen passes a frame.
 *
 * <p>Fixed by resolving the field through {@link ObfuscationReflectionHelper#findField}, passed
 * the field's <b>SRG</b> name ({@code f_110009_}), not its dev/official name. That helper always
 * expects an SRG name and runs it through FML's runtime naming service before the actual
 * {@code getDeclaredField} call: in a dev environment the naming service remaps SRG to the
 * current (official) run's field name using the dev mapping data Forge loads at startup; in a
 * production/reobfuscated jar the class file's field is already literally named {@code f_110009_},
 * so the naming service is a no-op and the same call resolves it directly. Either way this one
 * lookup is correct in both environments - unlike the field it replaces, which was only ever
 * correct in dev.</p>
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class AvatarPostChain {

    private static final ResourceLocation CHAIN_LOCATION =
            new ResourceLocation(AvatarBending.MODID, "shaders/post/avatar_bloom_haze.json");

    /** SRG name of {@code PostChain.passes}, per {@code build/createMcpToSrg/output.tsrg:44706}. */
    private static final String PASSES_FIELD_SRG_NAME = "f_110009_";

    private static final Field PASSES_FIELD = resolvePassesField();

    private static Field resolvePassesField() {
        try {
            return ObfuscationReflectionHelper.findField(PostChain.class, PASSES_FIELD_SRG_NAME);
        } catch (ObfuscationReflectionHelper.UnableToFindFieldException e) {
            // C-1: this must be loud. A null handle here means setUniform() below silently
            // no-ops forever and the mod's headline "fire doesn't look like vanilla fire" bloom/
            // heat-haze layer renders as a pixel-identical no-op with nothing in the log a player
            // or developer would notice unless they look at error level. Previously this logged
            // at warn - the same class of silent failure this file already shipped once.
            AvatarBending.LOGGER.error(
                    "Could not resolve PostChain's passes field (SRG name {}) in this runtime; "
                            + "avatar_bloom_haze uniforms will NEVER update and Layer 3 "
                            + "(bloom/heat-haze) will render as a silent no-op every frame. "
                            + "This indicates the SRG name has drifted from a Forge/MCP update "
                            + "and must be re-verified against a fresh output.tsrg.",
                    PASSES_FIELD_SRG_NAME, e);
            return null;
        }
    }

    private static PostChain chain;
    private static boolean loadFailed = false;
    private static int chainWidth = -1;
    private static int chainHeight = -1;

    /** Heat contributions marked since the last frame, already distance/frustum-weighted; folded
     *  into {@link #currentStrength} per frame. A float accumulator, not a boxed list: sustained
     *  effects mark every tick (F4). */
    private static float pendingStrength = 0f;
    private static boolean pending = false;
    private static float currentStrength = 0f;

    /** Extra vertical FOV allowed for sprint/speed FOV effects, which raise the rendered FOV above
     *  the option by up to ~15%; widening the gate never drops an on-screen source. */
    private static final double DYNAMIC_FOV_MARGIN = 1.2;

    private static final double[] CAMERA = new double[3];
    private static final double[] FORWARD = new double[3];
    private static final double[] SOURCE = new double[3];

    private AvatarPostChain() {}

    /**
     * A one-shot heat pulse at {@code position} (Plan 1B amendment G, fixed in Plan 1D task F4):
     * the position is no longer discarded. The pulse is weighted by {@link HeatHazeGate#weight} -
     * ignored beyond {@value HeatHazeGate#MAX_DISTANCE} blocks from the camera or outside the
     * camera's view cone, and attenuated with distance - so a cast behind you or across the map no
     * longer wobbles your whole screen.
     */
    public static void markHeatSource(Vec3 position, float strength) {
        add(position, strength);
    }

    /**
     * One client tick's worth of a HELD heat source (a sustained effect re-marks every tick). Its
     * contribution is {@link HeatHazeGate#sustainedPerTick}, so the haze settles at
     * {@code intensity} instead of ratcheting up to the cap. Gated exactly like
     * {@link #markHeatSource}, re-evaluated every tick, so turning away removes it.
     */
    public static void holdHeatSource(Vec3 position, float intensity) {
        add(position, HeatHazeGate.sustainedPerTick(intensity));
    }

    private static void add(Vec3 position, float strength) {
        if (!(strength > 0f) || !VfxConfig.postChainShouldRun()) return;
        float weight = gateWeight(position);
        if (weight <= 0f) return;
        pendingStrength += strength * weight;
        pending = true;
    }

    /**
     * The Minecraft-aware half of the gate: reads the camera position, its look vector, the FOV
     * option and the window aspect, then defers to the pure {@link HeatHazeGate}. Uses a
     * camera-forward cone circumscribing the frustum rather than the level renderer's culling
     * frustum; see {@link HeatHazeGate}'s javadoc for why.
     */
    private static float gateWeight(Vec3 position) {
        Minecraft mc = Minecraft.getInstance();
        Camera camera = mc.gameRenderer.getMainCamera();
        if (!camera.isInitialized()) return 0f;
        Vec3 cam = camera.getPosition();
        Vector3f look = camera.getLookVector();
        CAMERA[0] = cam.x; CAMERA[1] = cam.y; CAMERA[2] = cam.z;
        FORWARD[0] = look.x(); FORWARD[1] = look.y(); FORWARD[2] = look.z();
        SOURCE[0] = position.x; SOURCE[1] = position.y; SOURCE[2] = position.z;
        int w = mc.getWindow().getWidth(), h = mc.getWindow().getHeight();
        double aspect = h > 0 ? w / (double) h : 1.0;
        double half = HeatHazeGate.coneHalfAngle(mc.options.fov().get() * DYNAMIC_FOV_MARGIN, aspect);
        return HeatHazeGate.weight(CAMERA, FORWARD, SOURCE, half);
    }

    /**
     * Decays the heat-haze strength on the 20 Hz client tick, not on render (I-1 review finding -
     * identical bug class to the ribbon-aging bug already fixed in {@link RibbonRenderer}). The
     * render event this class also listens to fires once per frame, so multiplying
     * {@code currentStrength} there made the decay rate mean "per frame", not "per tick": at
     * {@code 0.9} per frame, haze lingers roughly 5x longer at 30 fps than at 144 fps. New heat is
     * still folded in per-frame in {@link #onRenderLevelStage} for immediate responsiveness when
     * an ability fires; only the decay itself moves to this fixed-rate clock.
     */
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        currentStrength = Math.max(0f, currentStrength * HeatHazeGate.DECAY_PER_TICK);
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

        // I-3: with nothing burning and no residual haze, running two fullscreen passes plus a
        // clear every frame forever (at High/Ultra) is pure waste. Skip the actual chain work in
        // that case - but the rebind below still always runs, regardless of which branch we took,
        // so this early-out can never depend on chain.process() having run to leave render-target
        // state correct for what follows.
        boolean idle = currentStrength < 0.01f && !pending;

        if (!idle) {
            currentStrength = Math.min(1.5f, currentStrength + pendingStrength);
            pendingStrength = 0f;
            pending = false;

            setUniform("HazeStrength", currentStrength);
            setUniform("GameTime", (mc.level == null ? 0 : mc.level.getGameTime()) / 20.0f);
            chain.process(event.getPartialTick());

            // C-2: PostPass.process() ends with outTarget.unbindWrite(), which binds GL
            // framebuffer 0 - not Minecraft's main render target. This runs at AFTER_LEVEL,
            // immediately before vanilla clears and draws the first-person hand/item into what it
            // assumes is still the main target; left unbound, that clear hits the window's
            // default framebuffer instead and the hand/item render gets lost. Vanilla's own
            // post-effect call sites always restore this state themselves - mirror that here.
            RenderSystem.disableBlend();
            RenderSystem.disableDepthTest();
        }
        // Rebind unconditionally (I-3): whether we ran the chain this frame or skipped it, vanilla
        // rendering right after AFTER_LEVEL assumes the main render target is bound for writing.
        mc.getMainRenderTarget().bindWrite(true);
    }

    private static void closeChain() {
        if (chain != null) {
            chain.close();
            chain = null;
            chainWidth = -1;
            chainHeight = -1;
        }
        pendingStrength = 0f;
        pending = false;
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
