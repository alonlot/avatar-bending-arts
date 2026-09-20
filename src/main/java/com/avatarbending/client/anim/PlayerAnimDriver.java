package com.avatarbending.client.anim;

import com.avatarbending.AvatarBending;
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
        return clip.getLength();
    }

    /**
     * AnimationPhase.RECOVER has no clip (Task 1): fade from the current clip back to nothing.
     * A null target is allowed: the fade blends the old clip out against the incoming (vanilla)
     * pose, and an empty ModifierLayer passes every part through.
     */
    public static void recoverToNeutral(AbstractClientPlayer player) {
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
}
