package com.avatarbending.npc;

import com.avatarbending.AvatarBending;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Re-attributes damage dealt through an NPC's caster proxy to the NPC itself (spec 1.2): mobs
 * retaliate against the NPC, kill credit and death messages name it. Damage an NPC's own cast
 * deals to that NPC is cancelled.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class NpcDamageRedirect {
    private NpcDamageRedirect() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttack(LivingAttackEvent event) {
        DamageSource source = event.getSource();
        NpcCasterProxy proxy = proxyOf(source);
        if (proxy == null) return;
        event.setCanceled(true);
        NpcBenderEntity npc = proxy.body();
        if (event.getEntity().getUUID().equals(npc.getUUID())) return; // never its own cast
        if (npc.isRemoved() || event.getEntity().level() != npc.level()) return;
        Entity direct = source.getDirectEntity() == proxy ? npc : source.getDirectEntity();
        DamageSource redirected = new DamageSource(source.typeHolder(), direct, npc);
        event.getEntity().hurt(redirected, event.getAmount());
    }

    private static NpcCasterProxy proxyOf(DamageSource source) {
        if (source.getEntity() instanceof NpcCasterProxy p) return p;
        if (source.getDirectEntity() instanceof NpcCasterProxy p) return p;
        return null;
    }
}
