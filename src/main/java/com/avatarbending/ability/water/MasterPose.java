package com.avatarbending.ability.water;

import com.avatarbending.core.BenderData;
import com.avatarbending.network.AnimationSync;
import com.avatarbending.primitive.AnimationPhase;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * Keeps a bender in the family's held pose while a channel lasts longer than the release clip:
 * the healer's slow circular passes (healing charge loop) or the bloodbender's claws (bloodbending
 * charge loop) stay on the body until the construct ends, then the body relaxes. Uses only the
 * existing clips and the server's animation broadcast (LOOP plays the catalog's loop clip, RECOVER
 * fades to neutral).
 */
public final class MasterPose {
    private MasterPose() {}

    /** Start holding the loop pose of {@code abilityId}'s family. */
    public static void hold(@Nullable ServerPlayer owner, @Nullable ResourceLocation abilityId) {
        if (owner == null || abilityId == null || charging(owner)) return;
        AnimationSync.broadcastPhase(owner, abilityId.toString(), AnimationPhase.LOOP);
    }

    /** Let go of the held pose; skipped when the bender is already charging something new. */
    public static void relax(@Nullable ServerPlayer owner, @Nullable ResourceLocation abilityId) {
        if (owner == null || abilityId == null || charging(owner)) return;
        AnimationSync.broadcastPhase(owner, abilityId.toString(), AnimationPhase.RECOVER);
    }

    private static boolean charging(ServerPlayer owner) {
        return BenderData.of(owner).resolve().map(d -> d.state().chargeStart() != null).orElse(false);
    }
}
