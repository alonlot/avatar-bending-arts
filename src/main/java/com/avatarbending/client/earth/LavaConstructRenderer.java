package com.avatarbending.client.earth;

import com.avatarbending.client.ConstructVfxRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Entity;

/**
 * The lava constructs (disc, column, moat) draw the meshes of the anchored effect their server side holds:
 * the spinning molten disc, the molten column and the moat's pools. See {@code LavabendingVfx}.
 */
public class LavaConstructRenderer<T extends Entity> extends ConstructVfxRenderer<T> {
    public LavaConstructRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }
}
