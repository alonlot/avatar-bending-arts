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
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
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
 *   <li><b>Fist origin: not applicable on this branch.</b> 1C moved a {@code FlameTrail}'s start to
 *       the animated fist. Plan 1D's generic {@link VfxSpec} (F3) has no such record, and Fire Fists
 *       is now a travelling projectile: its fireball spawns server-side at the caster's eye when the
 *       cast is released and everything it draws is anchored to that entity. {@link FistAnchor} is
 *       still used by the charge-loop ember cue ({@link #armPose}).</li>
 * </ol>
 *
 * <p><b>Only a CAST START reaches {@link #onCast} (ruling R29).</b> {@code ClientVfxHandler} routes
 * a spec here only when the packet's {@code castStart} flag is set, which the casting player's
 * emitter sets and the construct emitter never does ({@code CastAnimationRules.routeVfx}). A
 * projectile's late impact/fizzle specs bypass this class entirely, so they cannot restart the
 * release clip, stop the next charge or sit out the strike delay.
 *
 * <p><b>Fire Fists and the strike delay (decision).</b> Fire Fists' {@code execute} emits no spec
 * from the player emitter, so {@code onCast} is never reached for it: its release clip comes from
 * the server's fallback RELEASE phase ({@code ClientAnimationHandler}; CHARGED_RELEASE for a full
 * charge, which plays the double-palm thrust clip) and plays at once. The client strike delay is
 * deliberately NOT applied: the projectile is a real server entity whose position is
 * authoritative, so holding its visuals back would desynchronise them from where it actually is
 * (and from the damage). Instead the SERVER waits: it spawns the fireball
 * {@code FireFists.LAUNCH_DELAY_TICKS} (= the clip's 2-tick strike) after broadcasting the phase,
 * so the fireball appears as the fist reaches full extension. The delay machinery here stays for
 * any bound ability that does emit a cast-time spec.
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

    private record Pending(int dueTick, int casterId, ResourceLocation abilityId, VfxSpec spec,
                           Consumer<VfxSpec> sink) {}

    private static final List<Pending> PENDING = new ArrayList<>();

    /** Our own 20 Hz counter (never a render frame count); may wrap - compare by subtraction. */
    private static int clientTicks;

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

    /**
     * The whole hook. Always ends with {@code sink} receiving a spec exactly once - immediately
     * for anything this class cannot improve on, or {@code strikeTicks} ticks later.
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
            sink.accept(spec);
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
            pending.sink().accept(pending.spec());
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
