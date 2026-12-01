package com.avatarbending.culture.water;

import com.avatarbending.core.water.IceDodgingScoring;
import com.avatarbending.core.water.WaterProfiles;
import com.avatarbending.network.Net;
import com.avatarbending.network.water.SIceDodgingMarkPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.network.PacketDistributor;

import java.util.UUID;

/**
 * The painted marks' small stat riders (water spec 5, ruling B-6): Brave +0.5 attack damage, Wise
 * +1 luck, Trusted +0.1 knockback resistance. Transient modifiers, so they are re-applied on
 * login, respawn and dimension change ({@link IceDodgingEvents}). Also syncs the mark to clients
 * for the forehead layer (Task 12).
 */
public final class IceDodgingMarks {
    public static final UUID RIDER_ID = UUID.fromString("8f8d2a6e-4c1b-4f3a-9d7e-2b6c1a0e5f11");

    private IceDodgingMarks() {}

    /** A mark was just painted: apply its rider and show it to everyone who can see the player. */
    public static void onGranted(ServerPlayer player) {
        applyRider(player);
        sync(player);
    }

    /** Sends the player's mark to the player and to every client tracking them. */
    public static void sync(ServerPlayer player) {
        Net.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), packetFor(player));
    }

    /** Sends {@code target}'s mark to one {@code viewer} (on StartTracking). */
    public static void sendTo(ServerPlayer target, ServerPlayer viewer) {
        Net.sendToClient(viewer, packetFor(target));
    }

    public static SIceDodgingMarkPacket packetFor(ServerPlayer player) {
        String mark = IceDodgingScoring.sanitizeMarkId(WaterProfiles.get(player).getIceDodgingMark());
        return new SIceDodgingMarkPacket(player.getId(), mark);
    }

    public static void applyRider(ServerPlayer player) {
        clear(player, Attributes.ATTACK_DAMAGE);
        clear(player, Attributes.LUCK);
        clear(player, Attributes.KNOCKBACK_RESISTANCE);
        IceDodgingScoring.Mark mark = IceDodgingScoring.Mark.byId(WaterProfiles.get(player).getIceDodgingMark());
        if (mark == null) return;
        switch (mark) {
            case BRAVE -> add(player, Attributes.ATTACK_DAMAGE, 0.5, "Mark of the Brave");
            case WISE -> add(player, Attributes.LUCK, 1.0, "Mark of the Wise");
            case TRUSTED -> add(player, Attributes.KNOCKBACK_RESISTANCE, 0.1, "Mark of the Trusted");
        }
    }

    private static void clear(ServerPlayer player, Attribute attribute) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) instance.removeModifier(RIDER_ID);
    }

    private static void add(ServerPlayer player, Attribute attribute, double amount, String name) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) {
            instance.addTransientModifier(new AttributeModifier(RIDER_ID, name, amount, AttributeModifier.Operation.ADDITION));
        }
    }
}
