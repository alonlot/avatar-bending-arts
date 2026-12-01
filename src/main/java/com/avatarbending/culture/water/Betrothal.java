package com.avatarbending.culture.water;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.water.BetrothalRules;
import com.avatarbending.core.water.WaterProfile;
import com.avatarbending.core.water.WaterProfiles;
import com.avatarbending.item.water.BetrothalItem;
import com.avatarbending.item.water.GearSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

/** Betrothal (water spec 6): the bond itself, the linked chi buff and the death marker. */
public final class Betrothal {
    public enum BondResult { BONDED, SELF, GIVER_ALREADY_BETROTHED, RECIPIENT_ALREADY_BETROTHED }

    private Betrothal() {}

    public static BondResult bond(ServerPlayer giver, ServerPlayer recipient, ItemStack pendant) {
        if (giver.getUUID().equals(recipient.getUUID())) return BondResult.SELF;
        WaterProfile giverProfile = WaterProfiles.get(giver);
        WaterProfile recipientProfile = WaterProfiles.get(recipient);
        if (giverProfile.getBetrothedTo() != null) return BondResult.GIVER_ALREADY_BETROTHED;
        if (recipientProfile.getBetrothedTo() != null) return BondResult.RECIPIENT_ALREADY_BETROTHED;

        giverProfile.setBetrothedTo(recipient.getUUID());
        recipientProfile.setBetrothedTo(giver.getUUID());
        WaterProfiles.save(giver, giverProfile);
        WaterProfiles.save(recipient, recipientProfile);

        ItemStack gift = pendant.copyWithCount(1);
        BetrothalItem.stampBond(gift, giver.getGameProfile().getName(), recipient.getGameProfile().getName());
        pendant.shrink(1);
        if (!recipient.getInventory().add(gift)) recipient.drop(gift, false);

        GearSounds.play(recipient, GearSounds.BETROTHAL_BOND);
        bondParticles(giver, recipient);
        giver.displayClientMessage(Component.translatable("message.avatarbending.betrothal.bonded",
                recipient.getGameProfile().getName()), false);
        recipient.displayClientMessage(Component.translatable("message.avatarbending.betrothal.bonded",
                giver.getGameProfile().getName()), false);
        return BondResult.BONDED;
    }

    /** The bond moment: a thread of snow-light drawn from the giver's hands to the recipient, hearts over both. */
    static void bondParticles(ServerPlayer giver, ServerPlayer recipient) {
        if (!(giver.level() instanceof ServerLevel level)) return;
        var from = giver.position().add(0, giver.getBbHeight() * 0.6, 0);
        var to = recipient.position().add(0, recipient.getBbHeight() * 0.6, 0);
        int steps = 14;
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            level.sendParticles(i % 2 == 0 ? ParticleTypes.END_ROD : ParticleTypes.SNOWFLAKE,
                    from.x + (to.x - from.x) * t, from.y + (to.y - from.y) * t + Math.sin(t * Math.PI) * 0.25,
                    from.z + (to.z - from.z) * t, 1, 0.02, 0.02, 0.02, 0.0);
        }
        for (ServerPlayer p : new ServerPlayer[] {giver, recipient}) {
            level.sendParticles(ParticleTypes.HEART, p.getX(), p.getY() + p.getBbHeight() + 0.3, p.getZ(), 4, 0.3, 0.2, 0.3, 0.0);
        }
    }

    /** Called once per second per player: a nearby partner adds a little chi regeneration. */
    public static boolean shareChi(ServerPlayer player) {
        UUID partnerId = WaterProfiles.get(player).getBetrothedTo();
        if (partnerId == null) return false;
        return shareChi(player, player.server.getPlayerList().getPlayer(partnerId));
    }

    /** The share itself, given the resolved partner (null when offline); true if chi was granted. */
    public static boolean shareChi(ServerPlayer player, ServerPlayer partner) {
        UUID partnerId = WaterProfiles.get(player).getBetrothedTo();
        if (partnerId == null || partner == null || !partnerId.equals(partner.getUUID())) return false;
        boolean sameDimension = partner.level().dimension().equals(player.level().dimension());
        if (!BetrothalRules.sharesChi(sameDimension, partner.distanceToSqr(player))) return false;
        return BenderData.of(player).map(data -> {
            if (!data.state().getElement().isBender()) return false;
            data.state().chi().refund(BetrothalRules.SHARED_REGEN_PER_SECOND);
            return true;
        }).orElse(false);
    }

    /** Leaves a death marker for the dead player's partner and tells them if they are online. */
    public static void recordDeath(ServerPlayer dead) {
        UUID partnerId = WaterProfiles.get(dead).getBetrothedTo();
        if (partnerId == null) return;
        BetrothalData data = BetrothalData.get(dead.server);
        data.setMarker(partnerId, new BetrothalData.Marker(dead.getGameProfile().getName(),
                dead.getBlockX(), dead.getBlockY(), dead.getBlockZ(),
                dead.level().dimension().location().toString(), dead.level().getGameTime()));
        ServerPlayer partner = dead.server.getPlayerList().getPlayer(partnerId);
        if (partner != null) deliver(partner);
    }

    /** Shows the partner their pending marker; returns whether there was one. */
    public static boolean deliver(ServerPlayer partner) {
        BetrothalData data = BetrothalData.get(partner.server);
        if (!data.takeUndelivered(partner.getUUID())) return false;
        data.markerFor(partner.getUUID()).ifPresent(marker -> {
            partner.displayClientMessage(markerMessage(marker), false);
            GearSounds.play(partner, GearSounds.BETROTHAL_PARTNER_FELL);
        });
        return true;
    }

    public static Component markerMessage(BetrothalData.Marker marker) {
        return Component.translatable("message.avatarbending.betrothal.partner_fell",
                marker.fallenName(), marker.x(), marker.y(), marker.z(), marker.dimension());
    }
}
