package com.avatarbending.client.earth;

import com.avatarbending.network.earth.SSeismicSensePacket;

/** Isolated so the packet class never touches client-only types on a dedicated server. */
public final class ClientSeismicHandler {
    private ClientSeismicHandler() {}

    public static void apply(SSeismicSensePacket msg) {
        ClientSeismicState.apply(msg.active(), msg.fidelity(), msg.heartBpm(), msg.lifeTicks(), msg.markers());
    }
}
