package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.avatar.LionTurtleEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Items of the Avatar path (spec 3): the Avatar relic. Registered once (ruling P-32). */
public final class AvatarItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, AvatarBending.MODID);

    public static final RegistryObject<Item> AVATAR_RELIC = ITEMS.register("avatar_relic", () ->
            new Item(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)) {
                @Override
                public boolean isFoil(ItemStack stack) { return true; }

                @Override
                public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
                    lines.add(Component.translatable("item.avatarbending.avatar_relic.tooltip"));
                }
            });

    public static final DeferredRegister<net.minecraft.world.entity.EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, AvatarBending.MODID);

    public static final RegistryObject<net.minecraft.world.entity.EntityType<LionTurtleEntity>> LION_TURTLE =
            ENTITIES.register("lion_turtle", () -> net.minecraft.world.entity.EntityType.Builder
                    .<LionTurtleEntity>of(LionTurtleEntity::new, net.minecraft.world.entity.MobCategory.WATER_CREATURE)
                    .sized(32f, 36f).clientTrackingRange(32).build("lion_turtle"));

    public static final RegistryObject<Item> LION_TURTLE_SPAWN_EGG = ITEMS.register("lion_turtle_spawn_egg", () ->
            new net.minecraftforge.common.ForgeSpawnEggItem(LION_TURTLE, 0x5d6b4a, 0xd9c48a, new Item.Properties()));

    private AvatarItems() {}

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        modBus.addListener((net.minecraftforge.event.entity.EntityAttributeCreationEvent e) ->
                e.put(LION_TURTLE.get(), LionTurtleEntity.createAttributes().build()));
    }
}
