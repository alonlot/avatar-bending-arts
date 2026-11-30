package com.avatarbending.client.vfx;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.network.SSustainedVfxPacket;
import com.avatarbending.primitive.EmissionCarry;
import com.avatarbending.primitive.PositionHistory;
import com.avatarbending.primitive.SustainedEffects;
import com.avatarbending.primitive.VfxQuality;
import com.avatarbending.vfx.VfxConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * Client lifecycle of sustained effects (Plan 1B amendment F, built in Plan 1D task F4). Reached
 * only through {@code SSustainedVfxPacket.handle}'s {@code Dist.CLIENT} gate and this class's own
 * client-side event subscriptions.
 *
 * <ul>
 *   <li><b>START / UPDATE</b> are upserts: a new id creates a live effect, a known id is
 *       reconfigured in place (keeping its trail history, emission carry and ribbon fade state)
 *       and its lease renewed.</li>
 *   <li><b>STOP</b> ends it: held ribbons fade out, emission stops.</li>
 *   <li><b>Every client tick</b> (never per frame): the pure {@link SustainedEffects} drops
 *       effects whose 10 s lease expired or whose anchor entity is gone; each live effect records
 *       its anchor's position into a bounded {@link PositionHistory}, spawns its emitters' per-tick
 *       particles (quality-scaled over time by {@link EmissionCarry}), and holds its heat sources.
 *       Its ribbons live in {@link RibbonRenderer} and follow the anchor every frame.</li>
 *   <li><b>Paused</b> (singleplayer menu): nothing ticks, so leases do not run out while the
 *       integrated server - the only thing that could renew them - is paused too.</li>
 *   <li><b>Level change / logout</b>: everything is dropped at once, ribbons included.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class ClientSustainedVfx {

    private static final SustainedEffects<Active> EFFECTS = new SustainedEffects<>();
    private static ClientLevel lastLevel;
    private static boolean reportedCap;

    private ClientSustainedVfx() {}

    public static void handle(SSustainedVfxPacket msg) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        syncLevel(level);

        if (msg.op() == SSustainedVfxPacket.Op.STOP) {
            Active stopped = EFFECTS.remove(msg.handleId());
            if (stopped != null) stopped.release();
            return;
        }

        Active live = EFFECTS.get(msg.handleId());
        if (live != null && live.anchorId == msg.anchorId()) {
            EFFECTS.touch(msg.handleId(), msg.anchorId());
            live.configure(msg.spec());
            return;
        }
        if (live != null) {
            // Re-anchored: its ribbons were built around the old anchor; start clean.
            EFFECTS.remove(msg.handleId());
            live.discard();
        }
        Active created = new Active(msg.anchorId());
        created.configure(msg.spec());
        if (!EFFECTS.put(msg.handleId(), msg.anchorId(), created)) {
            created.discard();
            if (!reportedCap) {
                reportedCap = true;
                AvatarBending.LOGGER.error("More than {} sustained VFX effects live at once; ignoring new ones "
                        + "(last from {}). A server is starting effects without stopping them.",
                        SustainedEffects.MAX_ACTIVE, msg.abilityId());
            }
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            if (lastLevel != null) clearAll();
            return;
        }
        syncLevel(level);
        if (EFFECTS.isEmpty() || mc.isPaused()) return;

        EFFECTS.tick(id -> level.getEntity(id) != null, Active::release);
        VfxQuality quality = VfxConfig.get();
        EFFECTS.forEach(a -> a.tick(level, quality));
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        clearAll();
    }

    private static void syncLevel(ClientLevel level) {
        if (level != lastLevel) {
            if (lastLevel != null) clearAll();
            lastLevel = level;
        }
    }

    private static void clearAll() {
        EFFECTS.clear(Active::discard);
        RibbonRenderer.clearAll();
        MeshEffects.clearAll();
        DecalRenderer.clearAll();
        VfxDrawQueue.clear();
        lastLevel = null;
    }

    /** One live sustained effect on this client. */
    private static final class Active {
        final int anchorId;
        private VfxSpec spec;
        private final PositionHistory history = new PositionHistory(VfxSpec.MAX_TRAIL_TICKS + 1);
        private final List<EmissionCarry> carries = new ArrayList<>();
        private final List<RibbonTrail> ribbons = new ArrayList<>();
        private final List<MeshEffects.Instance> meshes = new ArrayList<>();
        private final RibbonTrail.AnchorSource anchorSource;
        private double prevX, prevY, prevZ;
        private boolean hasPrev;

        Active(int anchorId) {
            this.anchorId = anchorId;
            this.anchorSource = anchorId == SustainedEffects.NO_ANCHOR ? null : (partialTick, out) -> {
                ClientLevel level = Minecraft.getInstance().level;
                Entity e = level == null ? null : level.getEntity(anchorId);
                if (e == null) return false;
                Vec3 p = e.getPosition(partialTick);
                out[0] = p.x;
                out[1] = p.y;
                out[2] = p.z;
                return true;
            };
        }

        /** Applies a (new) spec, reusing ribbons and emission carries index by index. */
        void configure(VfxSpec next) {
            this.spec = next;
            while (carries.size() < next.emitters().size()) carries.add(new EmissionCarry());
            while (carries.size() > next.emitters().size()) carries.remove(carries.size() - 1);

            List<VfxSpec.Ribbon> specs = next.ribbons();
            for (int i = 0; i < specs.size(); i++) {
                if (i < ribbons.size()) {
                    ribbons.get(i).reconfigure(specs.get(i));
                } else {
                    RibbonTrail trail = RibbonTrail.sustained(specs.get(i), anchorSource, history);
                    ribbons.add(trail);
                    RibbonRenderer.add(trail);
                }
            }
            while (ribbons.size() > specs.size()) ribbons.remove(ribbons.size() - 1).release();

            // Held meshes (VFX engine upgrade): reconfigured in place index by index, like ribbons.
            List<VfxSpec.Mesh> meshSpecs = next.meshes();
            for (int i = 0; i < meshSpecs.size(); i++) {
                if (i < meshes.size()) {
                    meshes.get(i).reconfigure(meshSpecs.get(i));
                } else {
                    MeshEffects.Instance held = MeshEffects.hold(meshSpecs.get(i), anchorId);
                    if (held == null) break;
                    meshes.add(held);
                }
            }
            while (meshes.size() > meshSpecs.size()) meshes.remove(meshes.size() - 1).release();
        }

        void tick(ClientLevel level, VfxQuality quality) {
            double ax = 0, ay = 0, az = 0, sx = 0, sy = 0, sz = 0;
            if (anchorId != SustainedEffects.NO_ANCHOR) {
                Entity anchor = level.getEntity(anchorId);
                if (anchor == null) return; // grace period: its spawn packet has not arrived yet
                Vec3 p = anchor.position();
                ax = p.x;
                ay = p.y;
                az = p.z;
                history.push(ax, ay, az);
                if (hasPrev) {
                    sx = prevX - ax;
                    sy = prevY - ay;
                    sz = prevZ - az;
                }
                prevX = ax;
                prevY = ay;
                prevZ = az;
                hasPrev = true;
            }

            float factor = quality.particleFactor();
            List<VfxSpec.Emitter> emitters = spec.emitters();
            for (int i = 0; i < emitters.size(); i++) {
                VfxSpec.Emitter e = emitters.get(i);
                int n = carries.get(i).take(e.baseCount(), factor);
                ClientVfxHandler.emit(level, e, n, ax, ay, az, sx, sy, sz);
            }
            for (VfxSpec.HeatSource heat : spec.heatSources()) {
                Vec3 pos = anchorId == SustainedEffects.NO_ANCHOR ? heat.position() : heat.position().add(ax, ay, az);
                AvatarPostChain.holdHeatSource(pos, heat.intensity());
            }
        }

        /** Stopped, expired or anchor gone: held ribbons fade out on their own. */
        void release() {
            for (RibbonTrail trail : ribbons) trail.release();
            ribbons.clear();
            for (MeshEffects.Instance mesh : meshes) mesh.release();
            meshes.clear();
        }

        /** Level change / logout / replaced: remove its ribbons immediately. */
        void discard() {
            for (RibbonTrail trail : ribbons) RibbonRenderer.discard(trail);
            ribbons.clear();
            for (MeshEffects.Instance mesh : meshes) MeshEffects.discard(mesh);
            meshes.clear();
        }
    }
}
