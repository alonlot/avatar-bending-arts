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
        event.put(CreatureEntities.OSTRICH_HORSE.get(), OstrichHorseEntity.createAttributes().build());
        event.put(CreatureEntities.POLAR_BEAR_DOG.get(), PolarBearDogEntity.createAttributes().build());
        event.put(CreatureEntities.KOMODO_RHINO.get(), KomodoRhinoEntity.createAttributes().build());
        event.put(CreatureEntities.EEL_HOUND.get(), EelHoundEntity.createAttributes().build());
        event.put(CreatureEntities.TURTLE_DUCK.get(), TurtleDuckEntity.createAttributes().build());
        event.put(CreatureEntities.KOI.get(), KoiEntity.createAttributes().build());
        event.put(CreatureEntities.WINGED_LEMUR.get(), WingedLemurEntity.createAttributes().build());
        event.put(CreatureEntities.ARMADILLO_LION.get(), ArmadilloLionEntity.createAttributes().build());
        event.put(CreatureEntities.CAT_OWL.get(), CatOwlEntity.createAttributes().build());
        event.put(CreatureEntities.HOG_MONKEY.get(), HogMonkeyEntity.createAttributes().build());
    }

    public static void spawnPlacements(SpawnPlacementRegisterEvent event) {
        event.register(CreatureEntities.FLYING_BISON.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, FlyingBisonEntity::checkSpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(CreatureEntities.OSTRICH_HORSE.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, OstrichHorseEntity::checkSpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(CreatureEntities.POLAR_BEAR_DOG.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, PolarBearDogEntity::checkSpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(CreatureEntities.EEL_HOUND.get(), SpawnPlacements.Type.IN_WATER,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, EelHoundEntity::checkSpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(CreatureEntities.TURTLE_DUCK.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, TurtleDuckEntity::checkSpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(CreatureEntities.KOI.get(), SpawnPlacements.Type.IN_WATER,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, net.minecraft.world.entity.animal.WaterAnimal::checkSurfaceWaterAnimalSpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(CreatureEntities.KOMODO_RHINO.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, KomodoRhinoEntity::checkSpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        // MOTION_BLOCKING includes leaves: lemurs also appear on the tree tops
        event.register(CreatureEntities.WINGED_LEMUR.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING, WingedLemurEntity::checkSpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(CreatureEntities.ARMADILLO_LION.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ArmadilloLionEntity::checkSpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(CreatureEntities.HOG_MONKEY.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, HogMonkeyEntity::checkSpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        // on the tree tops: MOTION_BLOCKING counts leaves
        event.register(CreatureEntities.CAT_OWL.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING, CatOwlEntity::checkSpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
    }
}
