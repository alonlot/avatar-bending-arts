package com.avatarbending.client.anim;

import com.avatarbending.AvatarBending;
import com.avatarbending.npc.NpcAnimations;
import com.avatarbending.npc.NpcBenderEntity;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.api.layered.modifier.AbstractFadeModifier;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.impl.animation.AnimationApplier;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Plays the element's playerAnimator clips on NPC benders (spec 1.4). playerAnimator only animates
 * players by itself; here each NPC gets its own fading layer and an {@link AnimationApplier} that
 * writes the clip's head, torso, arm and leg transforms onto the NPC's humanoid model after the
 * vanilla pose. Client thread only.
 */
public final class NpcAnimDriver {
    private static final int FADE_TICKS = 4;

    private record Track(ModifierLayer<IAnimation> layer, AnimationApplier applier) {}

    private static final Map<Integer, Track> TRACKS = new HashMap<>();

    private NpcAnimDriver() {}

    private static Track track(int entityId) {
        return TRACKS.computeIfAbsent(entityId, id -> {
            ModifierLayer<IAnimation> layer = new ModifierLayer<>();
            return new Track(layer, new AnimationApplier(layer));
        });
    }

    /** The NPC's animation layer, or null when it has no track yet (hit-stop holds it). */
    static ModifierLayer<IAnimation> layerOf(int entityId) {
        Track track = TRACKS.get(entityId);
        return track == null ? null : track.layer();
    }

    /** Starts {@code clipId} on the NPC (cross-fading); an empty or unknown id fades to neutral. */
    public static void play(int entityId, String clipId) {
        Track track = track(entityId);
        KeyframeAnimation clip = clipId.isEmpty() ? null : PlayerAnimationRegistry.getAnimation(new ResourceLocation(clipId));
        if (clip == null && !clipId.isEmpty()) AvatarBending.LOGGER.debug("NPC clip {} not registered", clipId);
        track.layer().replaceAnimationWithFade(
                AbstractFadeModifier.standardFadeIn(FADE_TICKS, dev.kosmx.playerAnim.core.util.Ease.INOUTSINE),
                clip == null ? null : new KeyframeAnimationPlayer(clip));
    }

    public static void tick() {
        var level = Minecraft.getInstance().level;
        if (level == null) {
            TRACKS.clear();
            return;
        }
        for (Iterator<Map.Entry<Integer, Track>> it = TRACKS.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            if (!(level.getEntity(e.getKey()) instanceof NpcBenderEntity npc)) {
                it.remove();
                continue;
            }
            Track track = e.getValue();
            track.layer().tick();
            // Combat idle: an aggressive NPC with nothing playing holds its nation's guard stance.
            if (!track.layer().isActive() && npc.isAggressive()) {
                KeyframeAnimation guard = PlayerAnimationRegistry.getAnimation(
                        new ResourceLocation(NpcAnimations.guardClip(npc.nation())));
                if (guard != null) track.layer().setAnimation(new KeyframeAnimationPlayer(guard));
            }
        }
        // NPCs that became aggressive with no track yet get one, so the guard stance starts.
        for (var entity : level.entitiesForRendering()) {
            if (entity instanceof NpcBenderEntity npc && npc.isAggressive() && !TRACKS.containsKey(npc.getId())) {
                track(npc.getId());
            }
        }
    }

    /** Applies the NPC's clip to {@code model}; returns whether anything was applied. */
    public static boolean apply(NpcBenderEntity npc, HumanoidModel<?> model, float partialTick) {
        Track track = TRACKS.get(npc.getId());
        if (track == null || !track.layer().isActive()) return false;
        AnimationApplier applier = track.applier();
        applier.setTickDelta(partialTick);
        applier.updatePart("head", model.head);
        applier.updatePart("torso", model.body);
        applier.updatePart("rightArm", model.rightArm);
        applier.updatePart("leftArm", model.leftArm);
        applier.updatePart("rightLeg", model.rightLeg);
        applier.updatePart("leftLeg", model.leftLeg);
        return true;
    }
}
