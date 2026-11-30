package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.earth.JennamiteCrystalBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Earth Kingdom blocks. STUB created by Plan 3B Task 1 (ruling P-29), registered on the mod bus
 * in {@code AvatarBending}. Plan 3C appends its world blocks (earthbent gate, chute lift pad, ...)
 * and Plan 3B its own (quicksand, thick mud, earth glyph); neither adds a second
 * {@code BLOCKS.register(modBus)} line.
 */
public final class EarthBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, AvatarBending.MODID);

    private EarthBlocks() {}

    // Plan 3D Task 6 — jennamite, the creeping crystal (earth spec 6): a trap and a building material
    public static final RegistryObject<Block> JENNAMITE_CRYSTAL = BLOCKS.register("jennamite_crystal",
            () -> new JennamiteCrystalBlock(Block.Properties.of().mapColor(MapColor.COLOR_LIGHT_GREEN)
                    .strength(1.5f, 3.0f).sound(SoundType.AMETHYST).randomTicks()));
}
