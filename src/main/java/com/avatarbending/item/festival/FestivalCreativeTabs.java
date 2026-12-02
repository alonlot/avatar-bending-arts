package com.avatarbending.item.festival;

import com.avatarbending.AvatarBending;
import com.avatarbending.registry.AirItems;
import com.avatarbending.registry.FireItems;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.fml.common.Mod;

/** Lists the festival goods, knives, chili and the Pai Sho set in the vanilla creative tabs. */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class FestivalCreativeTabs {
    private FestivalCreativeTabs() {}

    @SubscribeEvent
    public static void onBuildTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(FireItems.POISON_KNIFE);
            event.accept(FireItems.PEARL_HANDLED_DAGGER);
        } else if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) {
            event.accept(FireItems.FIRE_FLAKES);
            event.accept(FireItems.CHILI);
        } else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(FireItems.KABUKI_MASK);
            event.accept(FireItems.PAPER_DRAGON);
            event.accept(AirItems.PAI_SHO_TILE_SET);
        }
    }
}
