package com.avatarbending.ability;

import net.minecraft.world.phys.Vec3;

/**
 * What an ability wants drawn - never how. Master spec 5.2 names this primitive precisely so
 * that "abilities never touch GL": a {@link ServerAbility} builds one of these and hands it to
 * {@link AbilityContext#vfx()}, and only the client-side packet handler
 * ({@code com.avatarbending.client.vfx.ClientVfxHandler}) ever turns it into particles, a ribbon
 * mesh, or a post-chain uniform.
 *
 * <p>This interface (and its record implementations) is deliberately free of any
 * {@code net.minecraft.client.*} or {@code net.minecraftforge.client.*} type - only
 * {@link Vec3}, which is a common (both-sides) Minecraft type, not a client-only one. That is
 * what lets {@code ServerAbility} implementations construct a spec and hand it to
 * {@code ServerVfxEmitter} without ever loading a class that does not exist in the dedicated
 * server distribution (see Plan 1B's Amendment 1: the previous draft of {@code FireFists} called
 * {@code AvatarPostChain}/{@code VfxConfig} directly from server code, a guaranteed
 * {@code NoClassDefFoundError} on a dedicated server).
 *
 * <p>Plan 1D adds a dozen more abilities on top of this seam; new effect shapes should be added
 * as sibling records here (e.g. a water-arc spec, an air-burst spec) rather than by widening
 * {@link FlameTrail} to mean things it does not.
 */
public sealed interface VfxSpec {

    /**
     * A straight flame trail from {@code start} to {@code end} - Fire Fists' jab/punch - with an
     * optional impact burst and a heat-source contribution to the bloom/heat-haze post chain.
     *
     * @param start           the emission origin (the caster's eye position).
     * @param end             the far end of the trail (the look-ray's impact point); also where
     *                        the post-chain heat source is marked, regardless of whether a
     *                        living target was hit.
     * @param charge          0.0 for a tap, up to 1.0 for a full charge - drives particle count,
     *                        ribbon brightness and impact scale on the client.
     * @param hitTarget       whether a living entity was hit, so the client knows whether to draw
     *                        the impact burst at {@code impactPoint} at all.
     * @param impactPoint     where the impact burst is drawn; only meaningful when
     *                        {@code hitTarget} is true.
     * @param ribbonLifeTicks how many ticks the ribbon trail persists on the client.
     */
    record FlameTrail(Vec3 start, Vec3 end, float charge, boolean hitTarget, Vec3 impactPoint,
                       int ribbonLifeTicks) implements VfxSpec {}
}
