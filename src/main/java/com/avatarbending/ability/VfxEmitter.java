package com.avatarbending.ability;

/**
 * The effect sink an ability calls into instead of touching any rendering class directly
 * (master spec 5.2's VfxSpec seam). {@link AbilityContext#vfx()} hands out the server
 * implementation, which only ever serialises the {@link VfxSpec} into a packet and sends it -
 * nothing under {@code com.avatarbending.ability} imports a GL/rendering type because of this
 * seam.
 */
public interface VfxEmitter {
    void play(VfxSpec spec);
}
