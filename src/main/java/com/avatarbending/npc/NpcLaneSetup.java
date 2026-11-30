package com.avatarbending.npc;

import com.avatarbending.registry.NpcEntities;

import com.avatarbending.AvatarBending;
import com.avatarbending.avatar.AvatarInteractions;
import com.avatarbending.registry.AvatarItems;
import com.avatarbending.avatar.LionTurtleEntity;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

/** Common setup for the NPC / Avatar lane: interaction handlers and spawn placements. */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class NpcLaneSetup {
    private NpcLaneSetup() {}

    @SubscribeEvent
    public static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            NpcInteractions.addHandler(AvatarInteractions::handle); // relic, opening, promotion first
            NpcInteractions.addHandler(NpcTeaching::handle);
        });
    }

    @SubscribeEvent
    public static void placements(SpawnPlacementRegisterEvent event) {
        for (var type : NpcEntities.TYPES.values()) {
            event.register(type.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    Mob::checkMobSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        }
        event.register(AvatarItems.LION_TURTLE.get(), SpawnPlacements.Type.IN_WATER, Heightmap.Types.OCEAN_FLOOR,
                (type, level, reason, pos, random) -> level.getFluidState(pos).is(net.minecraft.tags.FluidTags.WATER)
                        && level.getEntitiesOfClass(LionTurtleEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(512)).isEmpty(),
                SpawnPlacementRegisterEvent.Operation.REPLACE);
    }
}
