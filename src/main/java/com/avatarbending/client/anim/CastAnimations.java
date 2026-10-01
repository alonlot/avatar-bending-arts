package com.avatarbending.client.anim;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.fire.FireFistsAnimation;
import com.avatarbending.primitive.AnimationPhase;
import com.avatarbending.client.KeyBinds;
import com.avatarbending.primitive.FistAnchor;
import com.avatarbending.primitive.ReleaseDedupe;
import com.avatarbending.primitive.StaleOutcomeGuard;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * The one class that knows about BOTH the animation clips and the VFX seam (Plan 1C Task 5B,
 * plan amendments A and B). Client-only ({@code Dist.CLIENT}); every method runs on the client
 * thread. {@code ClientVfxHandler.play} calls {@link #onCast} instead of rendering directly, and
 * hands it the old body as a {@code Consumer<VfxSpec>} - so the VFX side keeps owning "how to draw
 * a spec" and this class owns only "when, and from where".
 *
 * <p>Three things happen per cast packet:
 * <ol>
 *   <li><b>Release clip.</b> The caster's RELEASE clip starts here rather than off a second packet
 *       (ruling P13). One cast can emit several specs; they are <b>deduped</b> per caster and
 *       ability by {@link ReleaseDedupe} (a ~2-tick window, cleared by the caster's next windup,
 *       and only while that clip is still playing), so the punch plays once but a genuine second
 *       cast inside the clip's length still punches (final-review C1, supersedes ruling P26).
 *       For the local player, while their BEND hold is charging again, the release start and its
 *       stopCharging are skipped as stale (final-review M1); the VFX still plays.
 *       {@code ClientAnimationHandler} still plays RELEASE for the server's no-VFX fallback, which
 *       by construction never coincides with a spec ({@code CastAnimationRules}).</li>
 *   <li><b>Strike beat.</b> The effect is queued {@code AnimationBinding.strikeTicks(abilityId)}
 *       client ticks later, counted on {@code TickEvent.ClientTickEvent} END at 20 Hz - never per
 *       render frame (CONTROLLER_RULES: frame-counted lifetimes vary 5x with framerate). Damage is
 *       unaffected: the server already resolved it (ruling P14).</li>
 *   <li><b>Fist origin.</b> When the effect finally plays, a {@link VfxSpec.FlameTrail}'s
 *       {@code start} is replaced with the caster's right fist, computed by the pure
 *       {@link FistAnchor} from the caster's CURRENT position and body yaw plus the ability's
 *       registered pose at its strike beat. {@code end} and {@code impactPoint} are left exactly
 *       as the server sent them, so the trail still points where the server said it hit -
 *       {@code VfxSpec} itself is not edited (it is Plan 1D's file).</li>
 * </ol>
 *
 * <p>Anything unknown degrades to today's behaviour: a caster that is not a loaded
 * {@code AbstractClientPlayer} (out of render distance, or a non-player emitter), an ability with
 * no animation binding, a zero strike time, or an ability with no registered strike pose all play
 * the effect immediately and unchanged.
 *
 * <p><b>Charge state.</b> Starting the release clip through {@link PlayerAnimDriver#play} cross-
 * fades over whatever the windup/charge-loop left playing, and {@link PlayerAnimDriver#stopCharging}
 * ends the caster's client charge state, so the loop hand-off and the ember cue stop with the cast.
 * {@link ChargePrediction}'s windup-echo queue is deliberately NOT cleared here: dropping a
 * prediction whose server echo is still in flight would let that echo restart the windup clip
 * after the release had begun. Task 6's charge-loop effects are stoppable by construction (ruling
 * P14) because they live inside the client charge state itself.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class CastAnimations {

    /** Upper bound on queued effects, so a packet flood cannot grow this without limit. */
    private static final int MAX_PENDING = 64;

    /**
     * Ability id -> the right-arm pose at that ability's strike beat. One functional registration
     * per animated ability; Plan 1D's abilities call {@link #registerStrikePose} from their own
     * client setup rather than editing this class.
     */
    private static final Map<ResourceLocation, FistAnchor.ArmPose> STRIKE_POSES = new HashMap<>();

    private record Pending(int dueTick, int casterId, ResourceLocation abilityId, VfxSpec spec,
                           Consumer<VfxSpec> sink) {}

    private static final List<Pending> PENDING = new ArrayList<>();

    /** Our own 20 Hz counter (never a render frame count); may wrap - compare by subtraction. */
    private static int clientTicks;

    static {
        registerStrikePose(new ResourceLocation(Abilities.FIRE_FISTS.id()),
                armPose(FireFistsAnimation.releasePoseAt(FireFistsAnimation.STRIKE_SECONDS)));
    }

    private CastAnimations() {}

    /** The right-arm channels {@link FistAnchor} needs, read off a Fire-Fists-shaped pose. */
    public static FistAnchor.ArmPose armPose(FireFistsAnimation.Pose pose) {
        return new FistAnchor.ArmPose(
                pose.rightArmPitch(),
                0f,                       // arm yaw is never keyed (ruling P21)
                pose.rightArmRoll(),
                pose.rightShoulderX(),
                pose.rightShoulderZ(),
                pose.bodyHeight());
    }

    /** Declares where {@code abilityId}'s right fist is on its strike beat. */
    public static void registerStrikePose(ResourceLocation abilityId, FistAnchor.ArmPose pose) {
        STRIKE_POSES.put(abilityId, pose);
    }

    /**
     * The whole hook. Always ends with {@code sink} receiving a spec exactly once - immediately
     * for anything this class cannot improve on, or {@code strikeTicks} ticks later with the
     * fist-anchored start.
     */
    public static void onCast(int casterId, ResourceLocation abilityId, VfxSpec spec,
                              Consumer<VfxSpec> sink) {
        AbstractClientPlayer caster = casterPlayer(casterId);
        Optional<String> releaseClip =
                Abilities.ANIMATIONS.clipFor(abilityId.toString(), AnimationPhase.RELEASE);
        if (caster == null || releaseClip.isEmpty()) {
            sink.accept(spec);
            return;
        }

        startReleaseOnce(caster, casterId, abilityId, releaseClip.get());

        int delay = Abilities.ANIMATIONS.strikeTicks(abilityId.toString());
        if (delay <= 0) {
            sink.accept(anchored(casterId, abilityId, spec));
            return;
        }
        if (PENDING.size() >= MAX_PENDING) PENDING.remove(0);
        PENDING.add(new Pending(clientTicks + delay, casterId, abilityId, spec, sink));
    }

    /**
     * Starts the release clip unless this spec is another spec of a cast whose clip just started
     * (see {@link ReleaseDedupe}: a couple of ticks, cleared by the caster's next windup, and only
     * while that clip is really still playing).
     */
    private static void startReleaseOnce(AbstractClientPlayer caster, int casterId,
                                         ResourceLocation abilityId, String clip) {
        // The local player has already begun a NEW charge: this is the previous cast's late
        // outcome. Leave their predicted charge and clip alone (final-review M1); the VFX still plays.
        if (StaleOutcomeGuard.ignoreOutcome(caster == Minecraft.getInstance().player,
                KeyBinds.isLocalHoldCharging())) {
            AvatarBending.LOGGER.debug("Release of {} arrived while the local hold is charging "
                    + "again; not touching the new charge", abilityId);
            return;
        }
        String id = abilityId.toString();
        ResourceLocation clipId = new ResourceLocation(clip);
        // The cast ends this caster's charge for every viewer (bystanders included): the loop
        // hand-off and ember cue must not outlive it, whether or not this spec starts the clip.
        PlayerAnimDriver.stopCharging(caster);
        if (!PlayerAnimDriver.releases().shouldStart(casterId, id, clientTicks,
                PlayerAnimDriver.isPlaying(caster, clipId))) {
            AvatarBending.LOGGER.debug("Release clip for {} already playing on entity {}; "
                    + "not restarting it for a second spec of the same cast", id, casterId);
            return;
        }
        PlayerAnimDriver.play(caster, clipId, true);
    }

    /**
     * A new spec with {@code start} moved to the caster's right fist, or the original spec when
     * anything needed is missing. Never edits {@link VfxSpec} itself (Plan 1D owns that file).
     */
    private static VfxSpec anchored(int casterId, ResourceLocation abilityId, VfxSpec spec) {
        if (!(spec instanceof VfxSpec.FlameTrail trail)) return spec;
        FistAnchor.ArmPose pose = STRIKE_POSES.get(abilityId);
        if (pose == null) return spec;
        AbstractClientPlayer caster = casterPlayer(casterId);
        if (caster == null) return spec;

        double[] fist = FistAnchor.rightFist(caster.getX(), caster.getY(), caster.getZ(),
                caster.yBodyRot, pose);
        if (!Double.isFinite(fist[0]) || !Double.isFinite(fist[1]) || !Double.isFinite(fist[2])) {
            AvatarBending.LOGGER.error("Fist anchor for {} was not finite ({}, {}, {}); "
                    + "falling back to the server's origin", abilityId, fist[0], fist[1], fist[2]);
            return spec;
        }
        return new VfxSpec.FlameTrail(new Vec3(fist[0], fist[1], fist[2]), trail.end(),
                trail.charge(), trail.hitTarget(), trail.impactPoint(), trail.ribbonLifeTicks());
    }

    private static AbstractClientPlayer casterPlayer(int casterId) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return null;
        return level.getEntity(casterId) instanceof AbstractClientPlayer player ? player : null;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        clientTicks++;
        if (PENDING.isEmpty()) return;
        // Strike times differ per ability, so the queue is not ordered by due tick: sweep it.
        for (Iterator<Pending> it = PENDING.iterator(); it.hasNext(); ) {
            Pending pending = it.next();
            if (clientTicks - pending.dueTick() < 0) continue;
            it.remove();
            pending.sink().accept(
                    anchored(pending.casterId(), pending.abilityId(), pending.spec()));
        }
    }

    /** Entity ids and the level itself are gone: never fire a queued effect into the next world. */
    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        reset();
    }

    /** Dimension change: same reasoning as logging out. */
    @SubscribeEvent
    public static void onRespawnOrDimensionChange(ClientPlayerNetworkEvent.Clone event) {
        reset();
    }

    private static void reset() {
        PENDING.clear();
    }
}
