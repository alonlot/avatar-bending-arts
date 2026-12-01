package com.avatarbending.block.air.entity;

import net.minecraft.resources.ResourceLocation;

/** A block entity whose flat board turns about the block's vertical axis (gate panels, the
 *  airball goal). Read by the client renderer; no client types here. */
public interface SpinningBoard {
    /** Radians, board direction (cos a, sin a) in world x/z, interpolated for rendering. */
    float renderAngle(float partialTick);

    float boardHalfWidth();

    float boardHeight();

    /** Height of the board's bottom edge above the block's origin. */
    float boardBaseY();

    ResourceLocation boardTexture();
}
