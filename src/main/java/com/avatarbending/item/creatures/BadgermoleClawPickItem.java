package com.avatarbending.item.creatures;

import com.avatarbending.AvatarBending;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The badgermole claw pick (creatures spec 3.3): a shovel-like digger at iron tier, made from
 * badgermole claws, that digs earth matter (stone, deepslate, dirt, gravel, sand, clay, tuff,
 * terracotta, sandstone; tag {@code avatarbending:mineable/badgermole_claw}) faster than an iron
 * pickaxe or shovel. Ores are not in the tag: like the badgermole, it leaves them standing.
 */
public class BadgermoleClawPickItem extends DiggerItem {
    public static final TagKey<Block> MINEABLE = TagKey.create(Registries.BLOCK,
            new ResourceLocation(AvatarBending.MODID, "mineable/badgermole_claw"));
    /** Dig speed multiplier over the iron tier's 6.0 on its own blocks. */
    public static final float EARTH_SPEED_BONUS = 1.5f;

    public BadgermoleClawPickItem(Properties properties) {
        super(2.0f, -2.9f, Tiers.IRON, MINEABLE, properties.durability(420));
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        float base = super.getDestroySpeed(stack, state);
        return state.is(MINEABLE) ? base * EARTH_SPEED_BONUS : base;
    }
}
