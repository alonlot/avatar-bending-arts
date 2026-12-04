package com.avatarbending.ability.earth;

import com.avatarbending.core.combat.HitReaction;
import com.avatarbending.server.combat.HitReactions;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * An earth hit with a named reaction (fight-feel SPEC 1.3 / 2.3): the damage is dealt as usual (the central rule
 * flashes the body and queues a reaction from the damage), then the queued reaction is replaced by the one the move
 * names. No raw knockback or velocity is applied; the reaction moves the body.
 */
final class EarthHits {
    private EarthHits() {}

    /** Hurts {@code target} and gives it {@code kind}; false when the hit did not land (invulnerable frames). */
    static boolean hurt(LivingEntity target, DamageSource source, float damage, HitReaction kind) {
        boolean landed = target.hurt(source, damage);
        if (landed) HitReactions.overrideQueued(target, kind);
        return landed;
    }
}
