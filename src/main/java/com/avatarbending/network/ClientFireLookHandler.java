package com.avatarbending.network;

import com.avatarbending.client.vfx.RemoteFireLook;

/** Isolated so {@link SFireLookPacket} never touches client-only types on a dedicated server. */
public final class ClientFireLookHandler {
    private ClientFireLookHandler() {}

    public static void apply(int entityId, boolean blueFire) {
        RemoteFireLook.set(entityId, blueFire);
    }
}
