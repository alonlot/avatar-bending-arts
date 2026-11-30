package com.avatarbending.block.air;

import com.avatarbending.registry.AirItems;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.CropBlock;

/** Air spec line 397: special temple breeds of fruit, "a canon justification for unique temple-only crop blocks". */
public class MoonPeachCropBlock extends CropBlock {
    public MoonPeachCropBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return AirItems.MOON_PEACH_PIT.get();
    }
}
