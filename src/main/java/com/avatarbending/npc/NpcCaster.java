package com.avatarbending.npc;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.CastResult;
import com.avatarbending.server.AbilityCaster;

/**
 * An NPC's single entry into the cast path (principle 1): equips the family exactly as a player's
 * wheel would, then calls {@link AbilityCaster#cast} with the caster proxy and the NPC's own state.
 * Ignition of the body by its own cast is undone; damage to itself is cancelled by
 * {@link NpcDamageRedirect}; motion the cast gives the proxy is pushed into the body.
 */
public final class NpcCaster {
    private NpcCaster() {}

    public static CastResult cast(NpcBenderEntity npc, String abilityId, float charge) {
        // A knocked-down or trapped NPC cannot bend (fight-feel hit reactions).
        if (com.avatarbending.server.combat.HitReactions.isIncapacitated(npc)) {
            return CastResult.refused(com.avatarbending.ability.CastRules.Refusal.CANNOT_ACT, "");
        }
        Ability ability = Abilities.REGISTRY.get(abilityId).orElse(null);
        if (ability != null && npc.state().hasLearned(ability.family())) npc.state().equip(ability.family());

        int fireBefore = npc.getRemainingFireTicks();
        NpcCasterProxy proxy = npc.proxy();
        CastResult result = AbilityCaster.cast(proxy, npc.state(), abilityId, charge);
        if (npc.getRemainingFireTicks() > fireBefore) npc.setRemainingFireTicks(fireBefore);
        proxy.pushOffhandIntoBody();
        proxy.pushIntoBody(); // a movement cast moves the NPC, not the proxy (ruling N-2, revised)
        proxy.syncFromBody();

        npc.castLog().add(new NpcCastLog.Entry(npc.level().getGameTime(), abilityId, result.fired(),
                result.refusal().name()));
        return result;
    }
}
