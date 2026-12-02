package com.avatarbending.registry;

import com.avatarbending.block.water.ChiPathMannequinBlock;
import com.avatarbending.block.water.ChiPathNodeBlock;
import com.avatarbending.block.water.IceSpearAnchorBlock;
import com.avatarbending.block.water.MastersLecternBlock;
import com.avatarbending.block.water.CanalLockStoneBlock;
import com.avatarbending.block.water.MoonGateArcBlock;
import com.avatarbending.block.water.MoonGateThresholdBlock;
import com.avatarbending.block.water.SwampElderSeatBlock;
import com.avatarbending.block.water.TotemPoleBlock;
import com.avatarbending.block.water.TrainingTargetBlock;
import com.avatarbending.block.water.WaterFacingBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.RegistryObject;

import static com.avatarbending.registry.WaterBlocks.BLOCKS;

/**
 * Plan C's (the water world's) blocks, registered on {@link WaterBlocks#BLOCKS} so the one
 * DeferredRegister is still registered once (P-32) while Plan B appends to {@code WaterBlocks}
 * in its own lane (ruling WW-2). Loaded by {@link WaterWorldRegistries#bootstrap()}.
 */
public final class WaterWorldBlocks {

    private WaterWorldBlocks() {}

    /** Touching this loads the class, which adds every entry below to the DeferredRegister. */
    static void bootstrap() {}

    // ---- Plan C, Task 2: the decorative family (water spec section 3) ----
    private static BlockBehaviour.Properties carvedIce() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.ICE).strength(0.5f).friction(0.98f)
                .sound(SoundType.GLASS);
    }

    /** Structure fixtures (ruling C-9): unbreakable, no drops, immovable -- a broken trial block
     *  would soft-lock its trial. Creative mode still removes them. */
    public static BlockBehaviour.Properties fixture(MapColor color, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(-1.0f, 3600000.0f).noLootTable()
                .pushReaction(PushReaction.BLOCK).sound(sound);
    }

    public static final RegistryObject<Block> CARVED_ICE_WAVE =
            BLOCKS.register("carved_ice_wave", () -> new WaterFacingBlock(carvedIce()));
    public static final RegistryObject<Block> CARVED_ICE_MOON =
            BLOCKS.register("carved_ice_moon", () -> new WaterFacingBlock(carvedIce()));
    public static final RegistryObject<Block> CARVED_ICE_ANCESTOR =
            BLOCKS.register("carved_ice_ancestor", () -> new WaterFacingBlock(carvedIce()));
    /** The Ice Spear anchor's planted shaft (no item: the ability places it, and it melts like bent ice). */
    public static final RegistryObject<Block> ICE_SPEAR_ANCHOR = BLOCKS.register("ice_spear_anchor",
            () -> new IceSpearAnchorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.ICE).strength(0.5f)
                    .friction(0.98f).sound(SoundType.GLASS).noOcclusion().noLootTable()));
    public static final RegistryObject<Block> TOTEM_POLE = BLOCKS.register("totem_pole",
            () -> new TotemPoleBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0f)
                    .sound(SoundType.WOOD)));
    public static final RegistryObject<Block> MOON_GATE_ARC = BLOCKS.register("moon_gate_arc",
            () -> new MoonGateArcBlock(BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(1.5f)
                    .noOcclusion().sound(SoundType.STONE)));

    // ---- Plan C, Task 3: Pakku's school (ruling C-9: trial blocks are fixtures) ----
    public static final RegistryObject<Block> TRAINING_TARGET = BLOCKS.register("training_target",
            () -> new TrainingTargetBlock(fixture(MapColor.WOOD, SoundType.WOOD)
                    .lightLevel(s -> s.getValue(TrainingTargetBlock.LIT) ? 7 : 0)));
    public static final RegistryObject<Block> MASTERS_LECTERN = BLOCKS.register("masters_lectern",
            () -> new MastersLecternBlock(fixture(MapColor.WOOD, SoundType.WOOD)));

    // ---- Plan C, Task 4: the healing huts ----
    public static final RegistryObject<Block> CHI_PATH_MANNEQUIN = BLOCKS.register("chi_path_mannequin",
            () -> new ChiPathMannequinBlock(fixture(MapColor.SNOW, SoundType.BONE_BLOCK)));
    public static final RegistryObject<Block> CHI_PATH_NODE = BLOCKS.register("chi_path_node",
            () -> new ChiPathNodeBlock(fixture(MapColor.SNOW, SoundType.BONE_BLOCK)
                    .lightLevel(s -> s.getValue(ChiPathNodeBlock.LIT) ? 10 : 3)));

    // ---- Plan C, Task 5: the Spirit Oasis ----
    public static final RegistryObject<Block> MOON_GATE_THRESHOLD = BLOCKS.register("moon_gate_threshold",
            () -> new MoonGateThresholdBlock(fixture(MapColor.QUARTZ, SoundType.STONE).noOcclusion()));

    // ---- Plan C, Task 6: the canal lock (ruling C-16; fixtures, C-9) ----
    public static final RegistryObject<Block> CANAL_LOCK_STONE = BLOCKS.register("canal_lock_stone",
            () -> new CanalLockStoneBlock(fixture(MapColor.ICE, SoundType.GLASS)));
    public static final RegistryObject<Block> CANAL_LOCK_GATE = BLOCKS.register("canal_lock_gate",
            () -> new Block(fixture(MapColor.ICE, SoundType.GLASS)));

    // ---- Plan C, Task 14: the Foggy Swamp elder (D4, D10, D11; fixture, C-9) ----
    public static final RegistryObject<Block> SWAMP_ELDER_SEAT = BLOCKS.register("swamp_elder_seat",
            () -> new SwampElderSeatBlock(fixture(MapColor.PLANT, SoundType.ROOTS)));
}
