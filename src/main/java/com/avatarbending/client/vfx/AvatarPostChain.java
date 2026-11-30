package com.avatarbending.client.vfx;

import com.avatarbending.AvatarBending;
import com.avatarbending.primitive.HeatHazeGate;
import com.avatarbending.vfx.VfxConfig;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

/**
 * The heat bookkeeping behind the heat-haze distortion, and the once-per-frame trigger of the
 * {@link GlowPipeline} (bloom + haze) at the end of the level render (master spec section 6,
 * Layer 3).
 *
 * <p>VFX engine upgrade: this used to load a vanilla {@code PostChain} that wobbled the WHOLE
 * screen with a sine wave and brightened every bright pixel (including the sky). The chain is now
 * {@link GlowPipeline}: real bloom built only from the mod's own emissive effects, and a haze that
 * distorts only where those effects are. What stayed here is the strength of the haze: heat
 * sources marked by effects, weighted by {@link HeatHazeGate} (distance and view cone, so a cast
 * behind you or across the map does nothing), accumulated per frame and decayed per client tick.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class AvatarPostChain {

    /** Heat contributions marked since the last frame, already distance/frustum-weighted. */
    private static float pendingStrength = 0f;
    private static boolean pending = false;
    private static float currentStrength = 0f;

    /** Extra vertical FOV allowed for sprint/speed FOV effects (up to ~15% above the option). */
    private static final double DYNAMIC_FOV_MARGIN = 1.2;

    private static final double[] CAMERA = new double[3];
    private static final double[] FORWARD = new double[3];
    private static final double[] SOURCE = new double[3];

    private AvatarPostChain() {}

    /** A one-shot heat pulse at {@code position}, weighted by {@link HeatHazeGate#weight}. */
    public static void markHeatSource(Vec3 position, float strength) {
        add(position, strength);
    }

    /**
     * One client tick's worth of a HELD heat source (a sustained effect re-marks every tick), at
     * {@link HeatHazeGate#sustainedPerTick} so the haze settles at {@code intensity}.
     */
    public static void holdHeatSource(Vec3 position, float intensity) {
        add(position, HeatHazeGate.sustainedPerTick(intensity));
    }

    private static void add(Vec3 position, float strength) {
        if (!(strength > 0f) || !VfxConfig.glowShouldRun() || !VfxConfig.get().heatHaze()) return;
        float weight = gateWeight(position);
        if (weight <= 0f) return;
        pendingStrength += strength * weight;
        pending = true;
    }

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

    /** Decays the haze on the 20 Hz client tick (never per frame: frame-rate independent). */
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        currentStrength = Math.max(0f, currentStrength * HeatHazeGate.DECAY_PER_TICK);
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        currentStrength = Math.min(1.5f, currentStrength + pendingStrength);
        pendingStrength = 0f;
        pending = false;
        Minecraft mc = Minecraft.getInstance();
        float time = mc.level == null ? 0f : (mc.level.getGameTime() % 24000L + event.getPartialTick()) / 20f;
        GlowPipeline.process(currentStrength < 0.01f ? 0f : currentStrength, time);
    }
}
