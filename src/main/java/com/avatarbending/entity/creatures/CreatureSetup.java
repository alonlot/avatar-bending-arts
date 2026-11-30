package com.avatarbending.entity.creatures;

import com.avatarbending.registry.CreatureEntities;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;

/** Mod-bus setup of every creature: attributes and spawn placements (listeners added by CreatureRegistries). */
public final class CreatureSetup {
    private CreatureSetup() {}

    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(CreatureEntities.FLYING_BISON.get(), FlyingBisonEntity.createAttributes().build());
        event.put(CreatureEntities.WINGED_LEMUR.get(), WingedLemurEntity.createAttributes().build());
    }

    public static void spawnPlacements(SpawnPlacementRegisterEvent event) {
        event.register(CreatureEntities.FLYING_BISON.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, FlyingBisonEntity::checkSpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        // MOTION_BLOCKING includes leaves: lemurs also appear on the tree tops
        event.register(CreatureEntities.WINGED_LEMUR.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING, WingedLemurEntity::checkSpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
    }
}
