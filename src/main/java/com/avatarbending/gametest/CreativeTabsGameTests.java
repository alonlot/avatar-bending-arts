package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.registry.ModCreativeTabs;
import com.avatarbending.registry.ModCreativeTabs.Tab;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Guard: every avatarbending item is in exactly one of the six mod creative tabs. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class CreativeTabsGameTests {
    private CreativeTabsGameTests() {}

    @GameTest(template = "empty")
    public static void everyModItemIsInExactlyOneModTab(GameTestHelper helper) {
        Map<Tab, List<Item>> tabs = ModCreativeTabs.allTabs();
        List<String> problems = new ArrayList<>();
        int total = 0;
        for (var e : ForgeRegistries.ITEMS.getEntries()) {
            ResourceLocation id = e.getKey().location();
            if (!AvatarBending.MODID.equals(id.getNamespace())) continue;
            if (ModCreativeTabs.HIDDEN.containsKey(id.getPath())) continue;
            total++;
            int n = 0;
            for (List<Item> items : tabs.values()) if (items.contains(e.getValue())) n++;
            if (n != 1) problems.add(id + " is in " + n + " mod tabs");
        }
        helper.assertTrue(problems.isEmpty(), "items not in exactly one tab: " + problems);
        int listed = tabs.values().stream().mapToInt(List::size).sum();
        helper.assertTrue(listed == total, "tab entries " + listed + " != items " + total);
        for (Tab t : Tab.values()) helper.assertTrue(!tabs.get(t).isEmpty(), t + " tab is empty");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theSixTabsAreRegisteredWithTheirIds(GameTestHelper helper) {
        String[] ids = {"fire_nation", "water_tribes", "earth_kingdom", "air_nomads", "creatures", "avatar_world"};
        for (String id : ids) {
            CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.get(new ResourceLocation(AvatarBending.MODID, id));
            helper.assertTrue(tab != null, "creative tab avatarbending:" + id + " is registered");
        }
        long mine = BuiltInRegistries.CREATIVE_MODE_TAB.keySet().stream()
                .filter(k -> AvatarBending.MODID.equals(k.getNamespace())).count();
        helper.assertTrue(mine == 6, "exactly six mod tabs, got " + mine);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theSpawnEggsKeepTheirPlacements(GameTestHelper helper) {
        helper.assertTrue(ModCreativeTabs.itemsOf(Tab.WORLD).stream().anyMatch(i -> i instanceof SpawnEggItem),
                "the NPC spawn eggs are in Avatar & World");
        helper.assertTrue(ModCreativeTabs.itemsOf(Tab.CREATURES).stream().anyMatch(i -> i instanceof SpawnEggItem),
                "the creature spawn eggs are in Spirits & Creatures");
        helper.succeed();
    }
}
