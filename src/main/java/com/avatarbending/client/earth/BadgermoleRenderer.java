package com.avatarbending.client.earth;

import com.avatarbending.entity.earth.BadgermoleEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** GeckoLib renderer of the badgermole. The model is authored at 1 px = 1/16 block and drawn at
 *  {@link #SCALE}: canon badgermoles are enormous, far bigger than a person (ruling G-11). */
public class BadgermoleRenderer extends GeoEntityRenderer<BadgermoleEntity> {
    /** Must match the hitbox scale in EarthEntities.BADGERMOLE (2.0 x 1.5 authored -> 3.2 x 2.4). */
    public static final float SCALE = 1.6f;

    public BadgermoleRenderer(EntityRendererProvider.Context context) {
        super(context, new BadgermoleModel());
        withScale(SCALE);
        this.shadowRadius = 1.9f;
    }
}
