package com.avatarbending.showcase.client;

import net.minecraft.client.Minecraft;

/**
 * Water lane scenes (client side): the structure views need more than the recorder's default render
 * distance (6 chunks) to show a whole 112 x 92 x 112 build. Sets the option for the scene's take and
 * puts the default back for the next take; the integrated server follows the client's render distance.
 */
final class WaterSceneClient {
    private static int saved = -1;

    private WaterSceneClient() {}

    /** {@code wanted} chunks, or 0 for the recorder's own setting. */
    static void renderDistance(int wanted) {
        Minecraft mc = Minecraft.getInstance();
        if (wanted > 0 && saved < 0) saved = mc.options.renderDistance().get();
        int target = wanted > 0 ? wanted : saved;
        if (target > 0 && mc.options.renderDistance().get() != target) mc.options.renderDistance().set(target);
        if (wanted == 0) saved = -1;
    }
}
