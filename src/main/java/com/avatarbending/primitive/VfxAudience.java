package com.avatarbending.primitive;

/**
 * Pure part of the construct emitter's audience rule (Plan 1D task F4): effects of a
 * {@code BendingConstruct} go to every player tracking the construct entity, plus its owner if the
 * owner is NOT tracking it. Vanilla keeps the tracked-player set private
 * ({@code ChunkMap.TrackedEntity#seenBy}), so the owner test mirrors vanilla's own range rule in
 * {@code TrackedEntity#updatePlayer}: horizontal distance within the smaller of the entity's
 * (server-scaled) tracking range and the server view distance. Pure: no Minecraft types.
 */
public final class VfxAudience {

    private VfxAudience() {}

    /**
     * @param dx                 owner x minus entity x (blocks)
     * @param dz                 owner z minus entity z (blocks)
     * @param entityRangeBlocks  the entity type's client tracking range in blocks, already scaled
     *                           by the server's entity-broadcast-range setting
     * @param viewDistanceChunks the server view distance in chunks
     */
    public static boolean withinTrackingRange(double dx, double dz, int entityRangeBlocks, int viewDistanceChunks) {
        double range = Math.min(entityRangeBlocks, viewDistanceChunks * 16.0);
        return dx * dx + dz * dz <= range * range;
    }
}
