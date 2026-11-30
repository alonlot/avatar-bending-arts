package com.avatarbending.entity.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.registry.WaterEntities;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Attribute sets for water's living constructs (Huu's vine: iron-golem stats, ruling P-8). */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class WaterEntityAttributes {
    private WaterEntityAttributes() {}

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(WaterEntities.HUU_VINE.get(), IronGolem.createAttributes().build());
    }
}
