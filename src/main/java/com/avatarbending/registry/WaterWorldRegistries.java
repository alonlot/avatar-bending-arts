package com.avatarbending.registry;

/**
 * Loads Plan C's (the water world's) holder classes so their entries reach the existing Water
 * DeferredRegisters before those are registered (ruling WW-2, AM-5). Called once, as the first
 * statement of {@link WaterRegistries#register}. Later tasks add one line per new holder here.
 */
public final class WaterWorldRegistries {

    private WaterWorldRegistries() {}

    public static void bootstrap() {
        WaterWorldBlocks.bootstrap();
        WaterWorldItems.bootstrap();
        WaterWorldEntities.bootstrap();
    }
}
