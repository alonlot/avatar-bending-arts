package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Creature items: spawn eggs and the materials creatures drop or shed (creatures spec). The
 * "Creatures" creative tab lists every entry automatically. Registered once by
 * {@link CreatureRegistries}.
 */
public final class CreatureItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, AvatarBending.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, AvatarBending.MODID);

    // --- flying bison (spec 3.1)
    /** Naturally shed bison fur (air spec: "naturally shed bison wool woven" into carpets). */
    public static final RegistryObject<Item> BISON_FUR = ITEMS.register("bison_fur",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> FLYING_BISON_SPAWN_EGG = ITEMS.register("flying_bison_spawn_egg",
            () -> new ForgeSpawnEggItem(CreatureEntities.FLYING_BISON, 0xF2EDE4, 0x7B5233, new Item.Properties()));

    // --- badgermole (spec 3.3)
    /** A badgermole's digging claw: the claw pick's ingredient. */
    public static final RegistryObject<Item> BADGERMOLE_CLAW = ITEMS.register("badgermole_claw",
            () -> new Item(new Item.Properties()));
    /** A shovel-like tool that digs earth matter fast (iron tier). */
    public static final RegistryObject<Item> BADGERMOLE_CLAW_PICK = ITEMS.register("badgermole_claw_pick",
            () -> new com.avatarbending.item.creatures.BadgermoleClawPickItem(new Item.Properties()));
    public static final RegistryObject<Item> BADGERMOLE_SPAWN_EGG = ITEMS.register("badgermole_spawn_egg",
            () -> new ForgeSpawnEggItem(CreatureEntities.BADGERMOLE, 0x6E4A2C, 0xF0EADF, new Item.Properties()));

    public static final RegistryObject<CreativeModeTab> CREATURES_TAB = TABS.register("creatures",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.avatarbending.creatures"))
                    .icon(() -> new ItemStack(BISON_FUR.get()))
                    .displayItems((params, output) ->
                            ITEMS.getEntries().forEach(item -> output.accept(item.get())))
                    .build());

    private CreatureItems() {}
}
