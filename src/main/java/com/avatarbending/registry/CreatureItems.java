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

    // --- the nation mounts (spec 3.4, 3.5, 3.7)
    public static final RegistryObject<Item> OSTRICH_HORSE_SPAWN_EGG = ITEMS.register("ostrich_horse_spawn_egg",
            () -> new ForgeSpawnEggItem(CreatureEntities.OSTRICH_HORSE, 0xCAA06A, 0x2C221E, new Item.Properties()));
    public static final RegistryObject<Item> POLAR_BEAR_DOG_SPAWN_EGG = ITEMS.register("polar_bear_dog_spawn_egg",
            () -> new ForgeSpawnEggItem(CreatureEntities.POLAR_BEAR_DOG, 0xF6F6F1, 0x2F5A8C, new Item.Properties()));
    public static final RegistryObject<Item> KOMODO_RHINO_SPAWN_EGG = ITEMS.register("komodo_rhino_spawn_egg",
            () -> new ForgeSpawnEggItem(CreatureEntities.KOMODO_RHINO, 0x5F4744, 0xA8281F, new Item.Properties()));
    /** A thick white pelt (crafts to white wool and leather). */
    public static final RegistryObject<Item> POLAR_BEAR_DOG_PELT = ITEMS.register("polar_bear_dog_pelt",
            () -> new Item(new Item.Properties()));
    /** A komodo rhino's ivory horn (a Fire Nation weapon ingredient). */
    public static final RegistryObject<Item> RHINO_HORN = ITEMS.register("rhino_horn",
            () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> EEL_HOUND_SPAWN_EGG = ITEMS.register("eel_hound_spawn_egg",
            () -> new ForgeSpawnEggItem(CreatureEntities.EEL_HOUND, 0x2A476A, 0x3D8F9C, new Item.Properties()));

    // --- ambient fauna (spec 3.9, 3.10)
    public static final RegistryObject<Item> TURTLE_DUCK_SPAWN_EGG = ITEMS.register("turtle_duck_spawn_egg",
            () -> new ForgeSpawnEggItem(CreatureEntities.TURTLE_DUCK, 0x5C6E36, 0xEE9A2C, new Item.Properties()));
    public static final RegistryObject<Item> KOI_SPAWN_EGG = ITEMS.register("koi_spawn_egg",
            () -> new ForgeSpawnEggItem(CreatureEntities.KOI, 0xF6F2EA, 0xD8401E, new Item.Properties()));
    /** A koi in a bucket (its pattern is kept). */
    public static final RegistryObject<Item> KOI_BUCKET = ITEMS.register("koi_bucket",
            () -> new net.minecraft.world.item.MobBucketItem(CreatureEntities.KOI, () -> net.minecraft.world.level.material.Fluids.WATER,
                    () -> net.minecraft.sounds.SoundEvents.BUCKET_EMPTY_FISH, new Item.Properties().stacksTo(1)));
    // --- badgermole (spec 3.3)
    /** A badgermole's digging claw: the claw pick's ingredient. */
    public static final RegistryObject<Item> BADGERMOLE_CLAW = ITEMS.register("badgermole_claw",
            () -> new Item(new Item.Properties()));
    /** A shovel-like tool that digs earth matter fast (iron tier). */
    public static final RegistryObject<Item> BADGERMOLE_CLAW_PICK = ITEMS.register("badgermole_claw_pick",
            () -> new com.avatarbending.item.creatures.BadgermoleClawPickItem(new Item.Properties()));
    public static final RegistryObject<Item> BADGERMOLE_SPAWN_EGG = ITEMS.register("badgermole_spawn_egg",
            () -> new ForgeSpawnEggItem(CreatureEntities.BADGERMOLE, 0x6E4A2C, 0xF0EADF, new Item.Properties()));

    // --- wild creatures (spec 3.8, 3.11)
    /** An armadillo lion's armour plate (crafts to a plated hide armor trim). */
    public static final RegistryObject<Item> ARMADILLO_LION_PLATE = ITEMS.register("armadillo_lion_plate",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ARMADILLO_LION_SPAWN_EGG = ITEMS.register("armadillo_lion_spawn_egg",
            () -> new ForgeSpawnEggItem(CreatureEntities.ARMADILLO_LION, 0xD6B077, 0x847667, new Item.Properties()));
    public static final RegistryObject<Item> CAT_OWL_SPAWN_EGG = ITEMS.register("cat_owl_spawn_egg",
            () -> new ForgeSpawnEggItem(CreatureEntities.CAT_OWL, 0x8A7B68, 0xF6CC2C, new Item.Properties()));

    public static final RegistryObject<CreativeModeTab> CREATURES_TAB = TABS.register("creatures",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.avatarbending.creatures"))
                    .icon(() -> new ItemStack(BISON_FUR.get()))
                    .displayItems((params, output) ->
                            ITEMS.getEntries().forEach(item -> output.accept(item.get())))
                    .build());

    private CreatureItems() {}
}
