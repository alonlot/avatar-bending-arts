package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.earth.BadgermoleEntity;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.registry.EarthItems;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Attribute suppliers for earth mobs, and their spawn eggs in the vanilla tab (mod bus). */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class EarthEntityAttributes {
    private EarthEntityAttributes() {}

    @SubscribeEvent
    public static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(EarthEntities.BADGERMOLE.get(), BadgermoleEntity.createAttributes().build());
    }

    @SubscribeEvent
    public static void onCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) event.accept(EarthItems.BADGERMOLE_SPAWN_EGG);
    }
}
