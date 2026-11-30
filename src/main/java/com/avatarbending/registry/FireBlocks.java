package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.DragonStepPlateBlock;
import com.avatarbending.block.RisingPedestalBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Fire Nation blocks (the plan's {@code ModBlocks}, renamed per Ruling R12). */
public final class FireBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, AvatarBending.MODID);

    // TRIAL_BLOCK_NOTE: both Dancing Dragon trial blocks use bedrock-style strength
    // (-1 hardness = unbreakable by players, 3,600,000 blast resistance = immune to
    // explosions). They have no loot table, so breaking one would permanently soft-lock the
    // sunstone chamber's trial.

    /** Dancing Dragon pressure foot-pad (Fire spec section 3). */
    public static final RegistryObject<Block> DRAGON_STEP_PLATE = BLOCKS.register(
            "dragon_step_plate",
            () -> new DragonStepPlateBlock(Block.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(-1.0f, 3600000.0f) // unbreakable: see TRIAL_BLOCK_NOTE
                    .sound(SoundType.STONE)
                    .noOcclusion()));

    /** The sunstone chamber's rising pedestal (Fire spec section 3). */
    public static final RegistryObject<Block> RISING_PEDESTAL = BLOCKS.register(
            "rising_pedestal",
            () -> new RisingPedestalBlock(Block.Properties.of()
                    .mapColor(MapColor.SAND)
                    .strength(-1.0f, 3600000.0f) // unbreakable: see TRIAL_BLOCK_NOTE
                    .sound(SoundType.STONE)
                    .noOcclusion()));

    /**
     * Caldera Town firebending academy's awakening brazier (Fire spec section 3). Unbreakable
     * like the trial blocks (Ruling R13 extended): it sits in a generated structure with no
     * loot table, so breaking it would soft-lock the settlement's awakening.
     */
    public static final RegistryObject<Block> AWAKENING_BRAZIER = BLOCKS.register(
            "awakening_brazier",
            () -> new com.avatarbending.block.AwakeningBrazierBlock(Block.Properties.of()
                    .mapColor(MapColor.FIRE)
                    .strength(-1.0f, 3600000.0f) // unbreakable: see TRIAL_BLOCK_NOTE
                    .lightLevel(state -> 12)
                    .sound(SoundType.NETHERITE_BLOCK)));

    // lane-fire: the Ran and Shaw rite's altar on the Sun-Blessed Peak bridge (unbreakable like the
    // other trial blocks, see TRIAL_BLOCK_NOTE).
    public static final RegistryObject<Block> DRAGON_OFFERING_ALTAR = BLOCKS.register(
            "dragon_offering_altar",
            () -> new com.avatarbending.block.DragonOfferingAltarBlock(Block.Properties.of()
                    .mapColor(MapColor.COLOR_RED)
                    .strength(-1.0f, 3600000.0f)
                    .lightLevel(state -> 10)
                    .sound(SoundType.NETHERITE_BLOCK)));

    private FireBlocks() {}
}
