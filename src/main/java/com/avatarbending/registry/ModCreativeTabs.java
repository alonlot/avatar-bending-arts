package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.item.ScrollItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Every creative tab of the mod, registered in ONE place: one tab per nation and two shared tabs,
 * in the order Fire Nation, Water Tribes, Earth Kingdom, Air Nomads, Spirits and Creatures,
 * Avatar and World. {@link #tabOf} puts every item of the mod in exactly one tab, by the item
 * registry it was registered in plus a few explicit overrides; a new item therefore never needs a
 * line here. Inside a tab the items are grouped: armour, weapons, tools and gear, blocks, food,
 * materials and the rest, spawn eggs last. Spawn eggs also appear in the vanilla Spawn Eggs tab.
 */
public final class ModCreativeTabs {
    private ModCreativeTabs() {}

    public enum Tab { FIRE, WATER, EARTH, AIR, CREATURES, WORLD }

    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, AvatarBending.MODID);

    private static ResourceKey<CreativeModeTab> key(String id) {
        return ResourceKey.create(Registries.CREATIVE_MODE_TAB, new ResourceLocation(AvatarBending.MODID, id));
    }

    private static final ResourceKey<CreativeModeTab> FIRE_KEY = key("fire_nation");
    private static final ResourceKey<CreativeModeTab> WATER_KEY = key("water_tribes");
    private static final ResourceKey<CreativeModeTab> EARTH_KEY = key("earth_kingdom");
    private static final ResourceKey<CreativeModeTab> AIR_KEY = key("air_nomads");
    private static final ResourceKey<CreativeModeTab> CREATURES_KEY = key("creatures");
    private static final ResourceKey<CreativeModeTab> WORLD_KEY = key("avatar_world");

    public static final RegistryObject<CreativeModeTab> FIRE_NATION = TABS.register("fire_nation",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.avatarbending.fire_nation"))
                    .withTabsBefore(net.minecraft.world.item.CreativeModeTabs.SPAWN_EGGS)
                    .withTabsAfter(WATER_KEY)
                    .icon(() -> new ItemStack(ForgeRegistries.ITEMS.getValue(
                            new ResourceLocation(AvatarBending.MODID, "imperial_firebender_chestplate"))))
                    .displayItems((params, output) -> fill(Tab.FIRE, output::accept))
                    .build());

    public static final RegistryObject<CreativeModeTab> WATER_TRIBES = TABS.register("water_tribes",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.avatarbending.water_tribes"))
                    .withTabsBefore(FIRE_KEY)
                    .withTabsAfter(EARTH_KEY)
                    .icon(() -> com.avatarbending.item.water.WaterSkinItem.full())
                    .displayItems((params, output) -> fill(Tab.WATER, output::accept))
                    .build());

    public static final RegistryObject<CreativeModeTab> EARTH_KINGDOM = TABS.register("earth_kingdom",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.avatarbending.earth_kingdom"))
                    .withTabsBefore(WATER_KEY)
                    .withTabsAfter(AIR_KEY)
                    .icon(() -> new ItemStack(ForgeRegistries.ITEMS.getValue(
                            new ResourceLocation(AvatarBending.MODID, "earth_officer_chestplate"))))
                    .displayItems((params, output) -> fill(Tab.EARTH, output::accept))
                    .build());

    public static final RegistryObject<CreativeModeTab> AIR_NOMADS = TABS.register("air_nomads",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.avatarbending.air_nomads"))
                    .withTabsBefore(EARTH_KEY)
                    .withTabsAfter(CREATURES_KEY)
                    .icon(() -> new ItemStack(AirItems.AIRBENDER_STAFF.get()))
                    .displayItems((params, output) -> fill(Tab.AIR, output::accept))
                    .build());

    public static final RegistryObject<CreativeModeTab> CREATURES = TABS.register("creatures",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.avatarbending.creatures"))
                    .withTabsBefore(AIR_KEY)
                    .withTabsAfter(WORLD_KEY)
                    .icon(() -> new ItemStack(CreatureItems.BISON_FUR.get()))
                    .displayItems((params, output) -> fill(Tab.CREATURES, output::accept))
                    .build());

    public static final RegistryObject<CreativeModeTab> AVATAR_WORLD = TABS.register("avatar_world",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.avatarbending.avatar_world"))
                    .withTabsBefore(CREATURES_KEY)
                    .icon(() -> new ItemStack(AvatarItems.AVATAR_RELIC.get()))
                    .displayItems((params, output) -> fill(Tab.WORLD, output::accept))
                    .build());

    /**
     * Items that are deliberately in no tab, with the reason. Empty today: every item of the mod
     * is shown. {@code ModCreativeTabsTest} / the GameTest fail on any other unlisted item.
     */
    public static final Map<String, String> HIDDEN = Map.of();

    /** Festival and Pai Sho goods of any nation: they belong to the shared Avatar and World tab. */
    private static final Set<String> WORLD_OVERRIDES = Set.of(
            "kabuki_mask", "paper_dragon", "fire_flakes", "chili", "pai_sho_tile_set", "pai_sho_rock_tile");

    /** The tab of the mod item with this id, or {@code null} when the id belongs to no mod registry. */
    public static Tab tabOf(ResourceLocation id, Item item) {
        String path = id.getPath();
        if (item instanceof ScrollItem || path.startsWith("scroll_")) return Tab.WORLD;
        if (WORLD_OVERRIDES.contains(path)) return Tab.WORLD;
        if (item instanceof SpawnEggItem && inRegistry(NpcEntities.ITEMS, id)) return Tab.WORLD;
        if (inRegistry(FireItems.ITEMS, id)) return Tab.FIRE;
        if (inRegistry(WaterItems.ITEMS, id)) return Tab.WATER;
        if (inRegistry(EarthItems.ITEMS, id)) return item instanceof SpawnEggItem ? Tab.CREATURES : Tab.EARTH;
        if (inRegistry(AirItems.ITEMS, id)) return Tab.AIR;
        if (inRegistry(CreatureItems.ITEMS, id)) return Tab.CREATURES;
        if (inRegistry(ModItems.ITEMS, id) || inRegistry(ElementScrolls.ITEMS, id)
                || inRegistry(AvatarItems.ITEMS, id) || inRegistry(NpcEntities.ITEMS, id)) return Tab.WORLD;
        return null;
    }

    private static boolean inRegistry(DeferredRegister<Item> reg, ResourceLocation id) {
        for (RegistryObject<Item> e : reg.getEntries()) if (e.getId().equals(id)) return true;
        return false;
    }

    /** Sort rank inside a tab: armour, weapons, gear, blocks, food, other, spawn eggs. */
    static int group(Item item) {
        if (item instanceof SpawnEggItem) return 6;
        if (item instanceof ArmorItem) return 0;
        if (item instanceof ShieldItem || item instanceof ProjectileWeaponItem || isMelee(item)) return 1;
        if (item instanceof BlockItem) return 3;
        if (item.isEdible()) return 4;
        if (item instanceof ScrollItem) return 5;
        return 2;
    }

    private static boolean isMelee(Item item) {
        return item.getDefaultAttributeModifiers(EquipmentSlot.MAINHAND).get(Attributes.ATTACK_DAMAGE).size() > 0;
    }

    /** All items of a tab, grouped (stable inside a group: registration order). */
    public static List<Item> itemsOf(Tab tab) {
        List<Item> out = new ArrayList<>();
        for (Map.Entry<ResourceKey<Item>, Item> e : ForgeRegistries.ITEMS.getEntries()) {
            ResourceLocation id = e.getKey().location();
            if (!AvatarBending.MODID.equals(id.getNamespace()) || HIDDEN.containsKey(id.getPath())) continue;
            if (tabOf(id, e.getValue()) == tab) out.add(e.getValue());
        }
        out.sort(Comparator.comparingInt(ModCreativeTabs::group));
        return out;
    }

    private static void fill(Tab tab, java.util.function.Consumer<Item> output) {
        for (Item item : itemsOf(tab)) output.accept(item);
    }

    /** Which of the six tabs list the item, by running the real tab contents (used by the guard test). */
    public static Map<Tab, List<Item>> allTabs() {
        Map<Tab, List<Item>> m = new EnumMap<>(Tab.class);
        for (Tab t : Tab.values()) m.put(t, itemsOf(t));
        return m;
    }

    public static void register(IEventBus modBus) {
        TABS.register(modBus);
        modBus.addListener(ModCreativeTabs::onBuildContents);
    }

    /** Spawn eggs stay in the vanilla Spawn Eggs tab as well as in their own tab. */
    private static void onBuildContents(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.SPAWN_EGGS) return;
        for (Tab t : Tab.values()) {
            for (Item item : itemsOf(t)) if (item instanceof SpawnEggItem) event.accept(item);
        }
    }
}
