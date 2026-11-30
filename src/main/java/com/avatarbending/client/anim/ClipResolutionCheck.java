package com.avatarbending.client.anim;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Permanent client-side guard (Plan 1C ruling P7): after every client resource reload, confirm
 * that every clip named in {@link Abilities#ANIMATIONS} (windup, loop, release and modifier of
 * every registered binding) resolves through {@link PlayerAnimationRegistry#getAnimation}. A
 * missing clip otherwise fails silently: the player just does not animate.
 *
 * <p>Each missing clip is logged at ERROR naming the ability and the clip; one INFO line gives
 * the count found. The check is requested by PlayerAnimSetup's reload listener and runs on the
 * first client tick after the loading overlay has closed, which is after the whole reload,
 * including playerAnimator's own listener that fills the registry, has completed.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClipResolutionCheck {

    /** Set from the reload listener's apply stage (main thread); volatile for safety anyway. */
    private static volatile boolean pending;

    private ClipResolutionCheck() {}

    static void requestCheck() {
        pending = true;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !pending) return;
        if (Minecraft.getInstance().getOverlay() != null) return; // reload still in progress
        pending = false;
        run();
    }

    /** Result of one pass: clips that resolved, and clips expected but missing. */
    public record Result(int found, int missing) {}

    public static Result run() {
        int[] found = {0};
        int[] missing = {0};
        int[] bindings = {0};
        Abilities.ANIMATIONS.forEach((abilityId, clips) -> {
            bindings[0]++;
            checkSlot(abilityId, "windup", clips.windup(), found, missing);
            checkSlot(abilityId, "loop", clips.loop(), found, missing);
            checkSlot(abilityId, "release", clips.release(), found, missing);
            checkSlot(abilityId, "modifier", clips.modifier(), found, missing);
        });
        Abilities.ANIMATIONS.forEachAirborneHold(hold -> {
            checkSlot(hold.releaseClip(), "airborne hold", hold.holdClip(), found, missing);
            checkSlot(hold.releaseClip(), "airborne landing", hold.landClip(), found, missing);
        });
        Abilities.ANIMATIONS.forEachChargedRelease((abilityId, clip) ->
                checkSlot(abilityId, "charged release", clip, found, missing));
        if (bindings[0] == 0) {
            AvatarBending.LOGGER.error("Animation clip check: no ability animation bindings are registered "
                    + "(Abilities.bootstrap has not run?); nothing to verify");
        }
        AvatarBending.LOGGER.info("Animation clip check: {} of {} clips resolved across {} abilities",
                found[0], found[0] + missing[0], bindings[0]);
        return new Result(found[0], missing[0]);
    }

    private static void checkSlot(String abilityId, String slot, String clip, int[] found, int[] missing) {
        if (clip == null) return; // optional slot (loop, modifier) left empty on purpose
        ResourceLocation id = ResourceLocation.tryParse(clip);
        if (id == null) {
            missing[0]++;
            AvatarBending.LOGGER.error("Animation clip check: ability {} {} clip '{}' is not a valid resource id",
                    abilityId, slot, clip);
            return;
        }
        if (PlayerAnimationRegistry.getAnimation(id) == null) {
            missing[0]++;
            AvatarBending.LOGGER.error("Animation clip check: ability {} {} clip {} is not loaded; "
                    + "its player_animation JSON is missing or its \"name\" differs", abilityId, slot, id);
        } else {
            found[0]++;
        }
    }
}
