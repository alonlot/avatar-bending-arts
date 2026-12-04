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

        // I-4 review fix: SSpawnRibbonPacket used to be registered here, but nothing has sent it
        // since ClientVfxHandler started calling RibbonRenderer.spawn(List, ...) directly - it was
        // dead code kept alive only by this registration, with an unbounded
        // `new ArrayList<>(buf.readVarInt())` decoder a hostile/corrupt server could have used to
        // force a multi-gigabyte allocation before validating a single byte. Deleted rather than
        // bounds-checked, since nothing uses it. Removing it shifts every id registered after it
        // (Net assigns ids by increment order below), which is safe only because client and
        // server always run the same mod jar and therefore agree on the new numbering - checked
        // against every registration in this method before deleting.

        // Pinned server-to-client: this is the VfxSpec seam's whole wire crossing (Plan 1B
        // Amendment 1). ClientVfxHandler is client-only rendering code and must never be
        // reachable from a dedicated server - same pattern as SSyncBenderPacket above.
        CHANNEL.registerMessage(id++, SPlayVfxPacket.class,
                SPlayVfxPacket::encode, SPlayVfxPacket::decode, SPlayVfxPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        // Plan 1D task F4: sustained-effect START/UPDATE/STOP. Pinned server-to-client for the
        // same reason as SPlayVfxPacket (its handler reaches client-only rendering code).
        CHANNEL.registerMessage(id++, SSustainedVfxPacket.class,
                SSustainedVfxPacket::encode, SSustainedVfxPacket::decode, SSustainedVfxPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        // Plan 1C Task 5. Client-to-server: stamps the server-side charge start (the charge is
        // never taken from the client) and broadcasts WINDUP.
        CHANNEL.registerMessage(id++, CBeginChargePacket.class,
                CBeginChargePacket::encode, CBeginChargePacket::decode, CBeginChargePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));

        // Plan 1C Task 5. Server-to-client: ClientAnimationHandler touches playerAnimator, which
        // must never load on a dedicated server - same pattern as SPlayVfxPacket above.
        CHANNEL.registerMessage(id++, SPlayAnimationPacket.class,
                SPlayAnimationPacket::encode, SPlayAnimationPacket::decode, SPlayAnimationPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        // Plan 1C Task 6 (ruling P19). Client-to-server: an abandoned hold clears the server's
        // charge start and broadcasts RECOVER; it can never cast or spend anything.
        CHANNEL.registerMessage(id++, CCancelChargePacket.class,
                CCancelChargePacket::encode, CCancelChargePacket::decode, CCancelChargePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));

        // Plan 4A (air) - appended block, keep contiguous for merges. Pinned PLAY_TO_CLIENT:
        // the handler reaches client-only classes (see SSyncBenderPacket).
        CHANNEL.registerMessage(id++, com.avatarbending.network.air.SSyncAirPacket.class,
                com.avatarbending.network.air.SSyncAirPacket::encode,
                com.avatarbending.network.air.SSyncAirPacket::decode,
                com.avatarbending.network.air.SSyncAirPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.avatarbending.network.air.SAirCuePacket.class,
                com.avatarbending.network.air.SAirCuePacket::encode,
                com.avatarbending.network.air.SAirCuePacket::decode,
                com.avatarbending.network.air.SAirCuePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        // NPC / Avatar lane - appended block, keep contiguous for merges.
        CHANNEL.registerMessage(id++, com.avatarbending.npc.SNpcAnimPacket.class,
                com.avatarbending.npc.SNpcAnimPacket::encode,
                com.avatarbending.npc.SNpcAnimPacket::decode,
                com.avatarbending.npc.SNpcAnimPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.avatarbending.avatar.SAvatarGlowPacket.class,
                com.avatarbending.avatar.SAvatarGlowPacket::encode,
                com.avatarbending.avatar.SAvatarGlowPacket::decode,
                com.avatarbending.avatar.SAvatarGlowPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.avatarbending.avatar.CAvatarActionPacket.class,
                com.avatarbending.avatar.CAvatarActionPacket::encode,
                com.avatarbending.avatar.CAvatarActionPacket::decode,
                com.avatarbending.avatar.CAvatarActionPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        // Plan 3B Task 13 (earth) - appended. Pinned PLAY_TO_CLIENT: the handler reaches the
        // client-only earth status poses.
        CHANNEL.registerMessage(id++, com.avatarbending.network.earth.SEarthStatusPacket.class,
                com.avatarbending.network.earth.SEarthStatusPacket::encode,
                com.avatarbending.network.earth.SEarthStatusPacket::decode,
                com.avatarbending.network.earth.SEarthStatusPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        // Plan 3B Task 16 (earth) - appended. Seismic sense overlay, server to client only;
        // bounded decoder (marker count, lifetime, kinds, finite coordinates).
        CHANNEL.registerMessage(id++, com.avatarbending.network.earth.SSeismicSensePacket.class,
                com.avatarbending.network.earth.SSeismicSensePacket::encode,
                com.avatarbending.network.earth.SSeismicSensePacket::decode,
                com.avatarbending.network.earth.SSeismicSensePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        // VFX polish - appended: a player's public fire look (blue fire) for observers.
        CHANNEL.registerMessage(id++, SFireLookPacket.class,
                SFireLookPacket::encode, SFireLookPacket::decode, SFireLookPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        // Plan 2B (water gear) - appended block, keep contiguous for merges. Pinned PLAY_TO_CLIENT:
        // the handler reaches client-only classes (IceDodgingMarkClient).
        CHANNEL.registerMessage(id++, com.avatarbending.network.water.SIceDodgingMarkPacket.class,
                com.avatarbending.network.water.SIceDodgingMarkPacket::encode,
                com.avatarbending.network.water.SIceDodgingMarkPacket::decode,
                com.avatarbending.network.water.SIceDodgingMarkPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        // Water gear final polish: which gear a player visibly wears (skin at the hip, betrothal pendants).
        CHANNEL.registerMessage(id++, com.avatarbending.network.water.SWornGearPacket.class,
                com.avatarbending.network.water.SWornGearPacket::encode,
                com.avatarbending.network.water.SWornGearPacket::decode,
                com.avatarbending.network.water.SWornGearPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        // NPC / Avatar lane - appended: the energybending stance.
        CHANNEL.registerMessage(id++, com.avatarbending.avatar.SEnergyPosePacket.class,
                com.avatarbending.avatar.SEnergyPosePacket::encode,
                com.avatarbending.avatar.SEnergyPosePacket::decode,
                com.avatarbending.avatar.SEnergyPosePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        // Earth lane (metalbending grapple cable) - appended last. Pinned PLAY_TO_CLIENT: the handler reaches
        // the client-only cable renderer.
        CHANNEL.registerMessage(id++, com.avatarbending.network.earth.SMetalCablePacket.class,
                com.avatarbending.network.earth.SMetalCablePacket::encode,
                com.avatarbending.network.earth.SMetalCablePacket::decode,
                com.avatarbending.network.earth.SMetalCablePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        // Ability bar lane - appended last: slot select / assign / bar element (client to server only).
        CHANNEL.registerMessage(id++, CSelectSlotPacket.class,
                CSelectSlotPacket::encode, CSelectSlotPacket::decode, CSelectSlotPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, CAssignSlotPacket.class,
                CAssignSlotPacket::encode, CAssignSlotPacket::decode, CAssignSlotPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, CSetBarElementPacket.class,
                CSetBarElementPacket::encode, CSetBarElementPacket::decode, CSetBarElementPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        // Fight feel 2.5 - appended: the clip a big move plays on its caster and target.
        CHANNEL.registerMessage(id++, com.avatarbending.avatar.SAvatarMovePosePacket.class,
                com.avatarbending.avatar.SAvatarMovePosePacket::encode,
                com.avatarbending.avatar.SAvatarMovePosePacket::decode,
                com.avatarbending.avatar.SAvatarMovePosePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        // Water source draw - appended last. Pinned PLAY_TO_CLIENT: the handler reaches the client-only draw renderer.
        CHANNEL.registerMessage(id++, com.avatarbending.network.water.SWaterSourceDrawPacket.class,
                com.avatarbending.network.water.SWaterSourceDrawPacket::encode,
                com.avatarbending.network.water.SWaterSourceDrawPacket::decode,
                com.avatarbending.network.water.SWaterSourceDrawPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        // Fight feel (combat core, hit reactions and flashes) - appended last. All pinned PLAY_TO_CLIENT:
        // the handlers reach client-only classes.
        CHANNEL.registerMessage(id++, com.avatarbending.network.combat.SReactionPacket.class,
                com.avatarbending.network.combat.SReactionPacket::encode,
                com.avatarbending.network.combat.SReactionPacket::decode,
                com.avatarbending.network.combat.SReactionPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.avatarbending.network.combat.SImpactFlashPacket.class,
                com.avatarbending.network.combat.SImpactFlashPacket::encode,
                com.avatarbending.network.combat.SImpactFlashPacket::decode,
                com.avatarbending.network.combat.SImpactFlashPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.avatarbending.network.combat.SScreenFlashPacket.class,
                com.avatarbending.network.combat.SScreenFlashPacket::encode,
                com.avatarbending.network.combat.SScreenFlashPacket::decode,
                com.avatarbending.network.combat.SScreenFlashPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        // Fight feel, visible dodges (SPEC 1.6): the request goes to the server, the clip and puffs to the trackers.
        CHANNEL.registerMessage(id++, com.avatarbending.network.combat.CDodgePacket.class,
                com.avatarbending.network.combat.CDodgePacket::encode,
                com.avatarbending.network.combat.CDodgePacket::decode,
                com.avatarbending.network.combat.CDodgePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, com.avatarbending.network.combat.SDodgePacket.class,
                com.avatarbending.network.combat.SDodgePacket::encode,
                com.avatarbending.network.combat.SDodgePacket::decode,
                com.avatarbending.network.combat.SDodgePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        // Fight feel, screen flash candidate decided on the client with the camera position (SPEC 1.4).
        CHANNEL.registerMessage(id++, com.avatarbending.network.combat.SHitFlashPacket.class,
                com.avatarbending.network.combat.SHitFlashPacket::encode,
                com.avatarbending.network.combat.SHitFlashPacket::decode,
                com.avatarbending.network.combat.SHitFlashPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void sendToClient(ServerPlayer player, Object msg) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), msg);
    }

    public static void sendToServer(Object msg) {
        CHANNEL.sendToServer(msg);
    }
}
