package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.item.earth.CoinPurseItem;
import com.avatarbending.item.earth.EarthKitItem;
import com.avatarbending.item.earth.MeteoriteBraceletItem;
import com.avatarbending.item.earth.MeteoriteIngotItem;
import com.avatarbending.registry.EarthItems;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Lists Plan 3D's Earth Kingdom equipment in the vanilla creative tabs (plan Task 13). Items are
 * sorted by kind, not by a hand-kept list, so a new piece of gear can never be left out:
 * armor and weapons go to Combat, tools and the lesson/trial kit to Tools and Utilities, coins and
 * metals to Ingredients, earth blocks to Building Blocks. Scrolls (lane-npc-avatar's ElementScrolls)
 * and the spawn egg (EarthEntityAttributes) are listed by their own owners.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class EarthCreativeTabs {
    private EarthCreativeTabs() {}

    public enum Tab { COMBAT, TOOLS, INGREDIENTS, BUILDING, NONE }

    /** The tab an earth item belongs in. */
    public static Tab tabOf(Item item) {
        var key = ForgeRegistries.ITEMS.getKey(item);
        String id = key == null ? "" : key.getPath();
        if (item instanceof SpawnEggItem || id.startsWith("scroll_")) return Tab.NONE;
        if (item instanceof BlockItem) return Tab.BUILDING;
        if (item instanceof HoeItem || item instanceof CoinPurseItem || item instanceof MeteoriteBraceletItem
                || id.equals("metal_cable_spool") || id.equals("rock_gloves") || id.equals("rock_shoes")
                || id.equals("earth_rumble_belt")) return Tab.TOOLS;
        if (item instanceof MeteoriteIngotItem || id.equals("earth_kingdom_coin") || id.equals("pai_sho_rock_tile")) {
            return Tab.INGREDIENTS;
        }
        if (item instanceof EarthKitItem) return Tab.TOOLS;
        return Tab.COMBAT;   // armor, melee and thrown weapons, shields, the large coin
    }

    @SubscribeEvent
    public static void onBuildTabs(BuildCreativeModeTabContentsEvent event) {
        ResourceKey<CreativeModeTab> key = event.getTabKey();
        Tab tab = key == CreativeModeTabs.COMBAT ? Tab.COMBAT
                : key == CreativeModeTabs.TOOLS_AND_UTILITIES ? Tab.TOOLS
                : key == CreativeModeTabs.INGREDIENTS ? Tab.INGREDIENTS
                : key == CreativeModeTabs.BUILDING_BLOCKS ? Tab.BUILDING
                : Tab.NONE;
        if (tab == Tab.NONE) return;
        for (RegistryObject<Item> entry : EarthItems.ITEMS.getEntries()) {
            if (tabOf(entry.get()) == tab) event.accept(entry);
        }
    }
}
