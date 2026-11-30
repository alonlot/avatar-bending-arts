package com.avatarbending.npc;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.CastResult;
import com.avatarbending.server.AbilityCaster;
import net.minecraft.world.phys.Vec3;

/**
 * An NPC's single entry into the cast path (principle 1): equips the family exactly as a player's
 * wheel would, then calls {@link AbilityCaster#cast} with the caster proxy and the NPC's own state.
 * Instant self-effects of the cast (ignition, knockback on the body standing where the proxy
 * stands) are undone; damage to itself is already cancelled by {@link NpcDamageRedirect}.
 */
public final class NpcCaster {
    private NpcCaster() {}

    public static CastResult cast(NpcBenderEntity npc, String abilityId, float charge) {
        Ability ability = Abilities.REGISTRY.get(abilityId).orElse(null);
        if (ability != null && npc.state().hasLearned(ability.family())) npc.state().equip(ability.family());

        int fireBefore = npc.getRemainingFireTicks();
        Vec3 motionBefore = npc.getDeltaMovement();
        CastResult result = AbilityCaster.cast(npc.proxy(), npc.state(), abilityId, charge);
        if (npc.getRemainingFireTicks() > fireBefore) npc.setRemainingFireTicks(fireBefore);
        npc.setDeltaMovement(motionBefore);

        npc.castLog().add(new NpcCastLog.Entry(npc.level().getGameTime(), abilityId, result.fired(),
                result.refusal().name()));
        return result;
    }
}
