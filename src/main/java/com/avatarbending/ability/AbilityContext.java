package com.avatarbending.ability;

import com.avatarbending.core.BenderState;
import com.avatarbending.network.ServerVfxEmitter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * @param charge    0.0 for a tap, up to 1.0 for a fully held charge.
 * @param abilityId the id of the ability currently executing (e.g. {@code avatarbending:fire_fists}),
 *                  as registered in {@code Abilities.REGISTRY}. Carried here (R-1 review finding)
 *                  so {@link #vfx()} can hand it to {@link ServerVfxEmitter}, which stamps every
 *                  outgoing {@code SPlayVfxPacket} with it alongside the caster's entity id -
 *                  neither of which the previous, anonymous packet carried, so a receiving client
 *                  had no way to know who cast an effect or which ability it belonged to. Plan 1C
 *                  needs exactly this to trigger a remote player's animation clip.
 */
public record AbilityContext(ServerPlayer player, BenderState state, float charge,
                              ResourceLocation abilityId) {

    /**
     * The VfxSpec seam (master spec 5.2): an ability declares *what* effect it wants via
     * {@link VfxEmitter#play}, never *how* it is drawn. {@link ServerVfxEmitter} only ever
     * serialises the spec into a packet - it never touches {@code VfxConfig},
     * {@code AvatarPostChain}, {@code ModParticles} or any renderer, which is what keeps this
     * safe to call from {@code ServerAbility.execute} on a dedicated server (Plan 1B's
     * Amendment 1: the previous draft called those client-only classes directly here).
     *
     * <p>Deliberately a derived method rather than a stored field of its own: it is a stateless
     * wrapper around {@code player} and {@code abilityId}, built fresh on each call.
     */
    public VfxEmitter vfx() {
        return new ServerVfxEmitter(player, abilityId);
    }
}
