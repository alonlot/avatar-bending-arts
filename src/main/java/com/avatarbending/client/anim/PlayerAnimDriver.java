package com.avatarbending.client.anim;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.primitive.AirborneHoldTracker;
import com.avatarbending.primitive.AnimationChaining;
import com.avatarbending.primitive.AnimationPhase;
import com.avatarbending.primitive.ChargeTracker;
import com.avatarbending.primitive.ReleaseDedupe;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonConfiguration;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.api.layered.modifier.AbstractFadeModifier;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import net.minecraft.client.player.AbstractClientPlayer;
import org.jetbrains.annotations.Nullable;
import net.minecraft.resources.ResourceLocation;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Plays one clip on one player's bending ModifierLayer. Only classes under client/anim may import
 * dev.kosmx.playerAnim.* (Plan 1C Global Constraints); every call here must happen on the client
 * thread.
 *
 * <p>Easing note: {@code dev.kosmx.playerAnim.core.util.Ease} is written fully qualified so it
 * can never be confused with this mod's pure {@code com.avatarbending.primitive.Ease}.
 */
public final class PlayerAnimDriver {
    private static final int FADE_TICKS = 4;

    /** Who is mid-charge on this client, local or remote (Plan 1C Task 6). Client thread only. */
    private static final ChargeTracker CHARGING = new ChargeTracker();
    /** Which casters' release clips started a tick or two ago (final-review C1). Client thread only. */
    private static final ReleaseDedupe RELEASES = new ReleaseDedupe();
    /** Who is holding (or about to hold) an airborne pose after a flight release. Client thread only. */
    private static final AirborneHoldTracker AIRBORNE = new AirborneHoldTracker();

    private PlayerAnimDriver() {}

    @SuppressWarnings("unchecked")
    @Nullable
    static ModifierLayer<IAnimation> layerFor(AbstractClientPlayer player) {
        IAnimation stored = PlayerAnimationAccess.getPlayerAssociatedData(player).get(PlayerAnimSetup.LAYER_ID);
        return stored instanceof ModifierLayer<?> layer ? (ModifierLayer<IAnimation>) layer : null;
    }

    /**
     * Builds the player for {@code clip}. {@code armsOnly} selects master spec 7.3's first-person
     * arm-only variant: THIRD_PERSON_MODEL renders the third-person arm and item meshes in first
     * person instead of vanilla's own first-person arm, so the same clip drives both views.
     * Otherwise the clip is not rendered in first person at all (NONE).
     */
    static KeyframeAnimationPlayer newClipPlayer(KeyframeAnimation clip, boolean armsOnly) {
        KeyframeAnimationPlayer clipPlayer = new KeyframeAnimationPlayer(clip);
        if (armsOnly) {
            clipPlayer.setFirstPersonMode(FirstPersonMode.THIRD_PERSON_MODEL)
                    .setFirstPersonConfiguration(new FirstPersonConfiguration()
                            .setShowRightArm(true)
                            .setShowLeftArm(true)
                            .setShowRightItem(true)
                            .setShowLeftItem(true));
        } else {
            clipPlayer.setFirstPersonMode(FirstPersonMode.NONE);
        }
        return clipPlayer;
    }

    /**
     * Plays {@code clipId} on {@code player}, cross-fading from whatever is currently playing.
     *
     * @return the clip's length in ticks ({@code KeyframeAnimation.getLength()}, which returns
     *         {@code stopTick} = the last keyframe's tick + 3, i.e. including the fade-out tail),
     *         or {@code 0} if nothing played. Task 5B's {@code CastAnimations} uses it as the
     *         window inside which repeated specs from one cast must not restart the clip; existing
     *         callers ignore it.
     */
    public static int play(AbstractClientPlayer player, ResourceLocation clipId, boolean armsOnly) {
        ModifierLayer<IAnimation> layer = layerFor(player);
        if (layer == null) {
            AvatarBending.LOGGER.error("Player {} has no bending animation layer {}; was the factory registered?",
                    player.getName().getString(), PlayerAnimSetup.LAYER_ID);
            return 0;
        }

        KeyframeAnimation clip = PlayerAnimationRegistry.getAnimation(clipId);
        if (clip == null) {
            AvatarBending.LOGGER.error("No player animation registered for {}", clipId);
            return 0;
        }

        layer.replaceAnimationWithFade(
                AbstractFadeModifier.standardFadeIn(FADE_TICKS, dev.kosmx.playerAnim.core.util.Ease.LINEAR),
                newClipPlayer(clip, armsOnly));
        // A flight release arms its airborne hold; any other clip (except that hold) disarms it.
        AIRBORNE.clipStarted(player.getId(), clipId.toString(),
                Abilities.ANIMATIONS.airborneHoldFor(clipId.toString()).orElse(null));
        return clip.getLength();
    }

    /**
     * AnimationPhase.RECOVER has no clip (Task 1): fade from the current clip back to nothing.
     * A null target is allowed: the fade blends the old clip out against the incoming (vanilla)
     * pose, and an empty ModifierLayer passes every part through.
     */
    public static void recoverToNeutral(AbstractClientPlayer player) {
        AIRBORNE.stop(player.getId());
        ModifierLayer<IAnimation> layer = layerFor(player);
        if (layer == null) return;
        layer.replaceAnimationWithFade(
                AbstractFadeModifier.standardFadeIn(FADE_TICKS, dev.kosmx.playerAnim.core.util.Ease.LINEAR),
                null);
    }

    /** Null if nothing is playing or the current layer holds something other than a keyframe clip. */
    @Nullable
    static KeyframeAnimationPlayer currentClip(AbstractClientPlayer player) {
        ModifierLayer<IAnimation> layer = layerFor(player);
        if (layer == null) return null;
        return layer.getAnimation() instanceof KeyframeAnimationPlayer kfp ? kfp : null;
    }

    // --- charging state: driven by ClientAnimationHandler / ChargePrediction / CastAnimations,
    // --- read by PlayerAnimChainTicker once per client tick -------------------------------------

    /** WINDUP began for this player: from now until {@link #stopCharging} they are mid-charge. */
    public static void beginCharging(AbstractClientPlayer player, String abilityId) {
        // A new windup proves the previous cast is over: its release-dedupe entries must not
        // swallow the next cast's punch (final-review C1).
        RELEASES.windupBegan(player.getId());
        CHARGING.begin(player.getId(), abilityId);
    }

    /** RELEASE, RECOVER or a cancelled hold: the charge (and everything riding on it) is over. */
    public static void stopCharging(AbstractClientPlayer player) {
        CHARGING.stop(player.getId());
    }

    /** The player's charge, or null if they are not charging. Includes the ember cue's tick count. */
    @Nullable
    public static ChargeTracker.State chargeOf(AbstractClientPlayer player) {
        return CHARGING.get(player.getId());
    }

    /** Forget every charge (left the world). */
    public static void clearCharging() {
        CHARGING.clear();
        RELEASES.reset();
        AIRBORNE.clear();
    }

    /** The release-clip start dedupe used by {@link CastAnimations}. */
    static ReleaseDedupe releases() {
        return RELEASES;
    }

    /** True if {@code clipId} is the clip this player's layer is playing right now and it is still running. */
    static boolean isPlaying(AbstractClientPlayer player, ResourceLocation clipId) {
        KeyframeAnimationPlayer current = currentClip(player);
        if (current == null || !current.isActive()) return false;
        return current.getData() == PlayerAnimationRegistry.getAnimation(clipId);
    }

    /** Ticks {@code clipId} has run on this player's layer, or -1 when it is not the clip playing now. */
    public static int clipTick(AbstractClientPlayer player, ResourceLocation clipId) {
        KeyframeAnimationPlayer current = currentClip(player);
        if (current == null || !current.isActive()) return -1;
        if (current.getData() != PlayerAnimationRegistry.getAnimation(clipId)) return -1;
        return Math.max(0, current.getCurrentTick());
    }

    /** Ticks this player has been charging {@code abilityId}, or -1 when they are not. */
    public static int chargeTicks(AbstractClientPlayer player, String abilityId) {
        ChargeTracker.State state = CHARGING.get(player.getId());
        return state != null && state.abilityId().equals(abilityId) ? state.heldTicks() : -1;
    }

    /**
     * Called once per client tick for every currently loaded player ({@link PlayerAnimChainTicker}).
     * For each charging player whose windup has run to its hand-off tick, plays the ability's LOOP
     * clip exactly once ({@link AnimationChaining}); bystanders get it too, since every rendered
     * player is an AbstractClientPlayer here. Then drops the charge of any player no longer
     * loaded, so a player who unloads mid-charge cannot leave state behind.
     */
    public static void tickChaining(Iterable<AbstractClientPlayer> players) {
        Set<Integer> loaded = new HashSet<>();
        for (AbstractClientPlayer player : players) {
            loaded.add(player.getId());
            ChargeTracker.State state = CHARGING.get(player.getId());
            if (state == null) continue;
            state.tickHeld();
            if (state.loopStarted()) continue;

            KeyframeAnimationPlayer current = currentClip(player);
            boolean windupStillPlaying = current != null
                    && AnimationChaining.windupStillPlaying(current.isActive(),
                            current.getCurrentTick(), current.getData().endTick, FADE_TICKS);
            if (!AnimationChaining.shouldStartLoop(true, windupStillPlaying)) continue;

            // Marked even when there is no loop clip (or it fails to play), so this runs once and
            // a missing clip logs once instead of every tick.
            state.markLoopStarted();
            Optional<String> loop = Abilities.ANIMATIONS.clipFor(state.abilityId(), AnimationPhase.LOOP);
            loop.ifPresent(clip -> play(player, new ResourceLocation(clip), true));
        }
        CHARGING.prune(loaded);
        tickAirborneHolds(players);
        AIRBORNE.prune(loaded);
    }

    /**
     * The airborne hold ({@link com.avatarbending.primitive.AirborneHold}): once a flight release has
     * played to its hand-off tick with the caster still in the air, loop the flight pose; when they
     * touch down (or enter a liquid, or the hold's safety bound runs out), play the landing clip.
     * Every rendered player gets it, so bystanders see the same flight as the caster.
     */
    static void tickAirborneHolds(Iterable<AbstractClientPlayer> players) {
        for (AbstractClientPlayer player : players) {
            int id = player.getId();
            String expected = AIRBORNE.expectedClip(id);
            if (expected == null) continue;
            KeyframeAnimationPlayer current = currentClip(player);
            KeyframeAnimation expectedClip = PlayerAnimationRegistry.getAnimation(new ResourceLocation(expected));
            int clipTick = current != null && current.isActive() && expectedClip != null
                    && current.getData() == expectedClip ? Math.max(0, current.getCurrentTick()) : -1;
            var hold = AIRBORNE.holdOf(id);
            boolean airborne = hold != null && hold.ridden()
                    ? player.isPassenger()
                    : !player.onGround() && !player.isInWater() && !player.isInLava() && !player.isPassenger();
            switch (AIRBORNE.tick(id, clipTick, airborne)) {
                case START_HOLD -> play(player, new ResourceLocation(hold.holdClip()), true);
                case LAND -> play(player, new ResourceLocation(hold.landClip()), true);
                case NONE -> { }
            }
        }
    }
}
