package com.avatarbending.registry;

import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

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
        // Plan C's own DeferredRegister (Task 7). Registered here, on the same mod bus AvatarBending
        // hands WaterRegistries.register (we run inside that call, during mod construction), so
        // WaterRegistries stays untouched; bootstrap() runs once, so it is registered once (P-32).
        WaterLootConditions.CONDITIONS.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
