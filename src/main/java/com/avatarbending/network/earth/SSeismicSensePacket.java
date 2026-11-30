package com.avatarbending.network.earth;

import com.avatarbending.core.earth.HeartRead;
import com.avatarbending.core.earth.SeismicFidelity;
import com.avatarbending.core.earth.SeismicMarker;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Server to client (Plan 3B Task 16): what the bender's seismic sense feels - whether the sense is
 * on, the fidelity it reads with (the rings' reach and colour), the heart rate of a truth-seeing
 * subject (0: none) and the markers. Registered PLAY_TO_CLIENT. Bounded both ways: at most
 * {@link SeismicMarker#MAX_MARKERS} markers, a lifetime in [1, {@link SeismicMarker#MAX_LIFE_TICKS}],
 * a known fidelity, a heart rate in [0, {@link HeartRead#MAX_BPM}], only known kinds, only finite
 * coordinates and sane sizes - anything else is a {@link DecoderException} (Forge disconnects),
 * never an allocation the sender chose.
 */
public record SSeismicSensePacket(boolean active, int lifeTicks, SeismicFidelity fidelity, int heartBpm,
                                  List<SeismicMarker> markers) {

    public SSeismicSensePacket(boolean active, int lifeTicks, List<SeismicMarker> markers) {
        this(active, lifeTicks, SeismicFidelity.FULL, 0, markers);
    }

    public static void encode(SSeismicSensePacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.active());
        buf.writeVarInt(Math.max(1, Math.min(msg.lifeTicks(), SeismicMarker.MAX_LIFE_TICKS)));
        buf.writeByte((msg.fidelity() == null ? SeismicFidelity.NONE : msg.fidelity()).ordinal());
        buf.writeVarInt(Math.max(0, Math.min(msg.heartBpm(), HeartRead.MAX_BPM)));
        int n = Math.min(msg.markers().size(), SeismicMarker.MAX_MARKERS);
        buf.writeVarInt(n);
        for (int i = 0; i < n; i++) {
            SeismicMarker m = msg.markers().get(i);
            buf.writeByte(m.kind());
            buf.writeFloat(m.x());
            buf.writeFloat(m.y());
            buf.writeFloat(m.z());
            buf.writeFloat(m.width());
            buf.writeFloat(m.height());
            buf.writeVarInt(m.entityId() + 1);
        }
    }

    public static SSeismicSensePacket decode(FriendlyByteBuf buf) {
        boolean active = buf.readBoolean();
        int life = buf.readVarInt();
        if (life < 1 || life > SeismicMarker.MAX_LIFE_TICKS) throw new DecoderException("seismic lifetime out of range: " + life);
        int fid = buf.readByte();
        if (fid < 0 || fid >= SeismicFidelity.values().length) throw new DecoderException("unknown seismic fidelity: " + fid);
        int bpm = buf.readVarInt();
        if (bpm < 0 || bpm > HeartRead.MAX_BPM) throw new DecoderException("heart rate out of range: " + bpm);
        int n = buf.readVarInt();
        if (n < 0 || n > SeismicMarker.MAX_MARKERS) throw new DecoderException("too many seismic markers: " + n);
        List<SeismicMarker> markers = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            byte kind = buf.readByte();
            if (!SeismicMarker.validKind(kind)) throw new DecoderException("unknown seismic marker kind: " + kind);
            SeismicMarker m = new SeismicMarker(kind, buf.readFloat(), buf.readFloat(), buf.readFloat(),
                    buf.readFloat(), buf.readFloat(), buf.readVarInt() - 1);
            if (!m.finite()) throw new DecoderException("malformed seismic marker: " + m);
            markers.add(m);
        }
        return new SSeismicSensePacket(active, life, SeismicFidelity.values()[fid], bpm, List.copyOf(markers));
    }

    public static void handle(SSeismicSensePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.avatarbending.client.earth.ClientSeismicHandler.apply(msg)));
        ctx.get().setPacketHandled(true);
    }
}
