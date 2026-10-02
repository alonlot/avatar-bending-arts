package com.avatarbending.network.air;

import com.avatarbending.core.air.AirState;
import com.avatarbending.core.air.HeadStyle;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server to client. {@code self == true}: the owner's own air state (appearance plus tier mask,
 * strict vow, temple bar). {@code self == false}: appearance only, for tracking players (R-TATTOO).
 * Attachment is never sent: Air spec line 97 calls it a hidden score.
 * Direction is pinned PLAY_TO_CLIENT in Net; the Dist.CLIENT gate in handle is the second guard.
 */
public record SSyncAirPacket(int entityId, boolean self, boolean tattooed, HeadStyle headStyle,
                             boolean gliding, long tierMask, boolean strictVow, boolean templeBarred) {

    public static SSyncAirPacket self(int entityId, AirState s) {
        return new SSyncAirPacket(entityId, true, s.isTattooed(), s.getHeadStyle(), s.isGliding(),
                s.tierMask(), s.isStrictVow(), s.isTempleBarred());
    }

    public static SSyncAirPacket appearance(int entityId, AirState s) {
        return new SSyncAirPacket(entityId, false, s.isTattooed(), s.getHeadStyle(), s.isGliding(),
                0L, false, false);
    }

    public static void encode(SSyncAirPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId());
        buf.writeBoolean(msg.self());
        buf.writeBoolean(msg.tattooed());
        buf.writeByte(msg.headStyle().ordinal());
        buf.writeBoolean(msg.gliding());
        if (msg.self()) {
            buf.writeLong(msg.tierMask());
            buf.writeBoolean(msg.strictVow());
            buf.writeBoolean(msg.templeBarred());
        }
    }

    /** Bounded: head style ordinal clamped to NONE, tier mask cut to 36 bits. Fixed size. */
    public static SSyncAirPacket decode(FriendlyByteBuf buf) {
        int entityId = buf.readVarInt();
        boolean self = buf.readBoolean();
        boolean tattooed = buf.readBoolean();
        HeadStyle head = HeadStyle.byOrdinal(buf.readByte());
        boolean gliding = buf.readBoolean();
        long mask = 0L;
        boolean vow = false;
        boolean barred = false;
        if (self) {
            mask = buf.readLong() & AirState.ALL_TIERS_MASK;
            vow = buf.readBoolean();
            barred = buf.readBoolean();
        }
        return new SSyncAirPacket(entityId, self, tattooed, head, gliding, mask, vow, barred);
    }

    public static void handle(SSyncAirPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.avatarbending.client.air.AirClientHandler.applySync(msg)));
        ctx.get().setPacketHandled(true);
    }
}
