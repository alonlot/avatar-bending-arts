package com.avatarbending.ability;

import com.avatarbending.core.BenderState;
import com.avatarbending.network.ServerVfxEmitter;
import net.minecraft.server.level.ServerPlayer;

/**
 * @param charge 0.0 for a tap, up to 1.0 for a fully held charge.
 */
public record AbilityContext(ServerPlayer player, BenderState state, float charge) {

    /**
     * The VfxSpec seam (master spec 5.2): an ability declares *what* effect it wants via
     * {@link VfxEmitter#play}, never *how* it is drawn. {@link ServerVfxEmitter} only ever
     * serialises the spec into a packet - it never touches {@code VfxConfig},
     * {@code AvatarPostChain}, {@code ModParticles} or any renderer, which is what keeps this
     * safe to call from {@code ServerAbility.execute} on a dedicated server (Plan 1B's
     * Amendment 1: the previous draft called those client-only classes directly here).
     *
     * <p>Deliberately a derived method rather than a fourth record component: it is a stateless
     * wrapper around {@code player}, built fresh on each call, so every existing
     * {@code new AbilityContext(player, state, charge)} call site
     * ({@code CUseAbilityPacket.handle}, {@code FireFistsGameTests}) keeps compiling unchanged.
     */
    public VfxEmitter vfx() {
        return new ServerVfxEmitter(player);
    }
}
