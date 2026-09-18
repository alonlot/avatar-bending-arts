package com.avatarbending.network;

import com.avatarbending.AvatarBending;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public final class Net {
    private static final String PROTOCOL = "1";
    private static int id = 0;

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(AvatarBending.MODID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private Net() {}

    public static void register() {
        // Direction is pinned explicitly: without it, Forge accepts this packet from either
        // side, and a modified client could send it to a dedicated server, where `handle`
        // would touch client-only classes (see SSyncBenderPacket/ClientSyncHandler).
        CHANNEL.registerMessage(id++, SSyncBenderPacket.class,
                SSyncBenderPacket::encode, SSyncBenderPacket::decode, SSyncBenderPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        // Pinned client-to-server: without this, a modified client could send this packet as
        // if it came from the server, and `handle` would run ability execution against
        // whatever ServerPlayer the malicious payload names.
        CHANNEL.registerMessage(id++, CUseAbilityPacket.class,
                CUseAbilityPacket::encode, CUseAbilityPacket::decode, CUseAbilityPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));

        // Pinned client-to-server: without this, a modified client could send this packet as
        // if it came from the server, and `handle` would run BenderState.equip() against
        // whatever ServerPlayer the malicious payload names.
        CHANNEL.registerMessage(id++, CEquipAbilityPacket.class,
                CEquipAbilityPacket::encode, CEquipAbilityPacket::decode, CEquipAbilityPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));

        // Pinned server-to-client: RibbonRenderer is client-only rendering code and must never
        // be reachable from a dedicated server, matching the SSyncBenderPacket pattern above.
        CHANNEL.registerMessage(id++, SSpawnRibbonPacket.class,
                SSpawnRibbonPacket::encode, SSpawnRibbonPacket::decode, SSpawnRibbonPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        // Pinned server-to-client: this is the VfxSpec seam's whole wire crossing (Plan 1B
        // Amendment 1). ClientVfxHandler is client-only rendering code and must never be
        // reachable from a dedicated server - same pattern as SSyncBenderPacket and
        // SSpawnRibbonPacket above.
        CHANNEL.registerMessage(id++, SPlayVfxPacket.class,
                SPlayVfxPacket::encode, SPlayVfxPacket::decode, SPlayVfxPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void sendToClient(ServerPlayer player, Object msg) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), msg);
    }

    public static void sendToServer(Object msg) {
        CHANNEL.sendToServer(msg);
    }
}
