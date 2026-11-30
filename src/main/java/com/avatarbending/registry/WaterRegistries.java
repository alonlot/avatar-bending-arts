package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import net.minecraftforge.eventbus.api.IEventBus;

/**
 * The one Phase 2 hook in AvatarBending's constructor: registers every Water DeferredRegister.
 * Plans B/C/D add entries to the Water* classes, never lines here or in AvatarBending.
 */
public final class WaterRegistries {
    private WaterRegistries() {}

    public static void register(IEventBus modBus) {
        WaterWorldRegistries.bootstrap();
        WaterBlocks.BLOCKS.register(modBus);
        WaterBlockEntities.BLOCK_ENTITIES.register(modBus);
        WaterItems.ITEMS.register(modBus);
        WaterEntities.ENTITIES.register(modBus);
        WaterSounds.SOUNDS.register(modBus);
        WaterParticles.PARTICLES.register(modBus);
        WaterCreativeTab.TABS.register(modBus);
        AvatarBending.LOGGER.info("Water registries registered: blocks={}, block_entities={}, items={}, "
                        + "entities={}, sounds={}, tabs={}",
                WaterBlocks.BLOCKS.getEntries().size(),
                WaterBlockEntities.BLOCK_ENTITIES.getEntries().size(),
                WaterItems.ITEMS.getEntries().size(),
                WaterEntities.ENTITIES.getEntries().size(),
                WaterSounds.SOUNDS.getEntries().size(),
                WaterCreativeTab.TABS.getEntries().size());
    }
}
