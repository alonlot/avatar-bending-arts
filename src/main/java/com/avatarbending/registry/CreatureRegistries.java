package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import net.minecraftforge.eventbus.api.IEventBus;

/**
 * The one creatures-lane hook in {@code AvatarBending}'s constructor: registers every creature
 * DeferredRegister exactly once (ruling P-32). Later species add entries to the Creature* classes,
 * never lines here or in AvatarBending.
 */
public final class CreatureRegistries {
    private CreatureRegistries() {}

    public static void register(IEventBus modBus) {
        CreatureEntities.ENTITIES.register(modBus);
        CreatureItems.ITEMS.register(modBus);
        CreatureItems.TABS.register(modBus);
        CreatureSounds.SOUNDS.register(modBus);
        modBus.addListener(com.avatarbending.entity.creatures.CreatureSetup::attributes);
        modBus.addListener(com.avatarbending.entity.creatures.CreatureSetup::spawnPlacements);
        AvatarBending.LOGGER.info("Creature registries registered: entities={}, items={}, sounds={}",
                CreatureEntities.ENTITIES.getEntries().size(), CreatureItems.ITEMS.getEntries().size(),
                CreatureSounds.SOUNDS.getEntries().size());
    }
}
