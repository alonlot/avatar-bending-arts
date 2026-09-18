package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * The single "Water Tribes" creative tab. It lists every entry of {@link WaterItems#ITEMS}
 * automatically, so Plans B and C never edit this file to show an item. While the tab is empty
 * vanilla hides it ({@code CreativeModeTab.shouldDisplay()} returns {@code hasAnyItems()}).
 * Icon is a vanilla water bucket until Plan B swaps in the water skin.
 */
public final class WaterCreativeTab {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, AvatarBending.MODID);

    public static final RegistryObject<CreativeModeTab> WATER_TRIBES = TABS.register("water_tribes",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.avatarbending.water_tribes"))
                    .icon(() -> new ItemStack(Items.WATER_BUCKET))
                    .displayItems((params, output) ->
                            WaterItems.ITEMS.getEntries().forEach(item -> output.accept(item.get())))
                    .build());

    private WaterCreativeTab() {}
}
