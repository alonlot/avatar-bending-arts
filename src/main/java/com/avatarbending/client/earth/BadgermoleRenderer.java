package com.avatarbending.client.earth;

import com.avatarbending.entity.earth.BadgermoleEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** GeckoLib renderer of the badgermole; the model is authored at full size (1 px = 1/16 block). */
public class BadgermoleRenderer extends GeoEntityRenderer<BadgermoleEntity> {
    public BadgermoleRenderer(EntityRendererProvider.Context context) {
        super(context, new BadgermoleModel());
        this.shadowRadius = 1.2f;
    }
}
