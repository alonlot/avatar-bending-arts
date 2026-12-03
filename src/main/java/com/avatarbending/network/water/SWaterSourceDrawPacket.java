package com.avatarbending.network.water;

import com.avatarbending.core.water.SourceDrawRules;
import com.avatarbending.core.water.WaterSourceRules.SourceKind;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Server to client: a waterbender (entity {@code entityId}) takes water from a source. The client draws
 * the water travelling from {@code pos} (of {@code kind}) to the bender's hands: it starts
 * {@code delayTicks} from now and takes {@code travelTicks}. {@code extra} are further source points
 * (the plants of a drain). Decode is bounded: finite coordinates, 1..40 ticks, at most
 * {@link SourceDrawRules#MAX_EXTRA_POINTS} extra points. Pinned PLAY_TO_CLIENT in Net.
 */
public record SWaterSourceDrawPacket(int entityId, SourceKind kind, Vec3 pos, int travelTicks, int delayTicks,
                                     List<Vec3> extra) {
    public static final int MAX_TICKS = 40;

    public static void encode(SWaterSourceDrawPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId());
        buf.writeByte(msg.kind().ordinal());
        writeVec(buf, msg.pos());
        buf.writeVarInt(msg.travelTicks());
        buf.writeVarInt(msg.delayTicks());
        int n = Math.min(msg.extra().size(), SourceDrawRules.MAX_EXTRA_POINTS);
        buf.writeByte(n);
        for (int i = 0; i < n; i++) writeVec(buf, msg.extra().get(i));
    }

    public static SWaterSourceDrawPacket decode(FriendlyByteBuf buf) {
        int id = buf.readVarInt();
        SourceKind[] kinds = SourceKind.values();
        int k = buf.readByte();
        SourceKind kind = k >= 0 && k < kinds.length ? kinds[k] : SourceKind.WATER_SOURCE;
        Vec3 pos = readVec(buf);
        int travel = Math.max(1, Math.min(buf.readVarInt(), MAX_TICKS));
        int delay = Math.max(0, Math.min(buf.readVarInt(), MAX_TICKS));
        int n = Math.max(0, Math.min(buf.readByte(), SourceDrawRules.MAX_EXTRA_POINTS));
        List<Vec3> extra = new ArrayList<>();
        for (int i = 0; i < n; i++) extra.add(readVec(buf));
        return new SWaterSourceDrawPacket(id, kind, pos, travel, delay, extra);
    }

    private static void writeVec(FriendlyByteBuf buf, Vec3 v) {
        buf.writeDouble(v.x);
        buf.writeDouble(v.y);
        buf.writeDouble(v.z);
    }

    private static Vec3 readVec(FriendlyByteBuf buf) {
        double x = buf.readDouble(), y = buf.readDouble(), z = buf.readDouble();
        return Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z) ? new Vec3(x, y, z) : Vec3.ZERO;
    }

    public static void handle(SWaterSourceDrawPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.avatarbending.client.water.WaterSourceDrawClient.accept(msg)));
        ctx.get().setPacketHandled(true);
    }
}
