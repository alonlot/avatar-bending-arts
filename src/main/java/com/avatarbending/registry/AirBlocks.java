package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.air.AirAmbienceBlock;
import com.avatarbending.block.air.AirNomadBannerBlock;
import com.avatarbending.block.air.IncenseBurnerBlock;
import com.avatarbending.block.air.PresidingMasterBlock;
import com.avatarbending.block.air.SandPaintingBlock;
import com.avatarbending.block.air.WindChimesBlock;
import com.avatarbending.block.air.AirDoorBellowsBlock;
import com.avatarbending.block.air.AirDoorBlock;
import com.avatarbending.block.air.AirDoorLockBlock;
import com.avatarbending.block.air.AirballGoalBlock;
import com.avatarbending.block.air.BaguaCentreBlock;
import com.avatarbending.block.air.GatePanelBlock;
import com.avatarbending.block.air.MasterSeatBlock;
import com.avatarbending.block.air.MeditationMatBlock;
import com.avatarbending.block.air.StrawBundleBlock;
import com.avatarbending.block.air.StrawBurnerBlock;
import com.avatarbending.block.air.MoonPeachCropBlock;
import com.avatarbending.block.air.TrialCheckpointBlock;
import com.avatarbending.block.air.TrialHazardBlock;
import com.avatarbending.block.air.TrialMatBlock;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Supplier;

/** Air-only blocks (R-REGISTRIES). Plan 4C appends its temple blocks here. */
public final class AirBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, AvatarBending.MODID);

    public static final RegistryObject<Block> MOON_PEACH_CROP = BLOCKS.register("moon_peach_crop",
            () -> new MoonPeachCropBlock(BlockBehaviour.Properties.copy(Blocks.WHEAT)));

    private AirBlocks() {}

    // ==== Plan 4C: temple blocks (append-only; every block also gets a BlockItem) ==========
    private static RegistryObject<Block> templeBlock(String name, Supplier<Block> factory) {
        RegistryObject<Block> block = BLOCKS.register(name, factory);
        AirItems.ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    public static final RegistryObject<Block> TRIAL_MAT = templeBlock("trial_mat",
            () -> new TrialMatBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW)
                    .strength(0.8f).sound(SoundType.WOOL).noOcclusion()));
    public static final RegistryObject<Block> TRIAL_HAZARD = templeBlock("trial_hazard",
            () -> new TrialHazardBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SAND)
                    .strength(0.8f).sound(SoundType.WOOL).noOcclusion()));
    public static final RegistryObject<Block> TRIAL_CHECKPOINT = templeBlock("trial_checkpoint",
            () -> new TrialCheckpointBlock(BlockBehaviour.Properties.of().mapColor(MapColor.PLANT)
                    .strength(1.0f).sound(SoundType.BAMBOO_WOOD).noOcclusion()));
    public static final RegistryObject<Block> AIR_AMBIENCE = templeBlock("air_ambience",
            () -> new AirAmbienceBlock(BlockBehaviour.Properties.of().mapColor(MapColor.NONE)
                    .strength(-1.0f, 3600000.0f).noCollission().noOcclusion().noLootTable()));
    public static final RegistryObject<Block> MEDITATION_MAT = templeBlock("meditation_mat",
            () -> new MeditationMatBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE)
                    .strength(0.8f).sound(SoundType.WOOL).noOcclusion()));
    public static final RegistryObject<Block> BAGUA_CENTRE = templeBlock("bagua_centre",
            () -> new BaguaCentreBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                    .strength(2.0f, 6.0f).sound(SoundType.STONE)));
    public static final RegistryObject<Block> STRAW_BURNER = templeBlock("straw_burner",
            () -> new StrawBurnerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                    .strength(2.0f, 6.0f).sound(SoundType.STONE)
                    .lightLevel(s -> s.getValue(StrawBurnerBlock.LIT) ? 12 : 0)));
    public static final RegistryObject<Block> STRAW_BUNDLE = templeBlock("straw_bundle",
            () -> new StrawBundleBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW)
                    .strength(0.5f).sound(SoundType.GRASS).noOcclusion()
                    .lightLevel(s -> s.getValue(StrawBundleBlock.BURNING) ? 10 : 0)));
    public static final RegistryObject<Block> GATE_PANEL = templeBlock("gate_panel",
            () -> new GatePanelBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
                    .strength(2.0f, 6.0f).sound(SoundType.WOOD).noOcclusion()));
    public static final RegistryObject<Block> AIRBALL_GOAL = templeBlock("airball_goal",
            () -> new AirballGoalBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
                    .strength(2.0f, 6.0f).sound(SoundType.WOOD).noOcclusion()));
    public static final RegistryObject<Block> AIR_DOOR = templeBlock("air_door",
            () -> new AirDoorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
                    .strength(-1.0f, 3600000.0f).sound(SoundType.WOOD).noLootTable()
                    .noOcclusion())); // an open (invisible) cell must not cull its neighbours' faces
    public static final RegistryObject<Block> AIR_DOOR_LOCK = templeBlock("air_door_lock",
            () -> new AirDoorLockBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
                    .strength(-1.0f, 3600000.0f).sound(SoundType.WOOD).noLootTable()));
    public static final RegistryObject<Block> AIR_DOOR_BELLOWS = templeBlock("air_door_bellows",
            () -> new AirDoorBellowsBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN)
                    .strength(-1.0f, 3600000.0f).sound(SoundType.WOOL).noLootTable()));
    public static final RegistryObject<Block> MASTER_SEAT = templeBlock("master_seat",
            () -> new MasterSeatBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE)
                    .strength(-1.0f, 3600000.0f).sound(SoundType.WOOL).noOcclusion().noLootTable()));
    public static final RegistryObject<Block> INCENSE_BURNER = templeBlock("incense_burner",
            () -> new IncenseBurnerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN)
                    .strength(1.5f, 6.0f).sound(SoundType.METAL).noOcclusion()
                    .lightLevel(s -> s.getValue(IncenseBurnerBlock.LIT) ? 6 : 0)));
    public static final RegistryObject<Block> WIND_CHIMES = templeBlock("wind_chimes",
            () -> new WindChimesBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW)
                    .strength(0.5f).sound(SoundType.AMETHYST).noCollission().noOcclusion()));
    public static final RegistryObject<Block> AIR_NOMAD_BANNER = templeBlock("air_nomad_banner",
            () -> new AirNomadBannerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW)
                    .strength(1.0f).sound(SoundType.WOOL).noOcclusion()));
    public static final RegistryObject<Block> PRESIDING_MASTER = templeBlock("presiding_master",
            () -> new PresidingMasterBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE)
                    .strength(-1.0f, 3600000.0f).sound(SoundType.WOOD).noOcclusion().noLootTable()));
    public static final RegistryObject<Block> SAND_PAINTING = templeBlock("sand_painting",
            () -> new SandPaintingBlock(BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ)
                    .strength(2.0f, 6.0f).sound(SoundType.STONE)));
    public static final RegistryObject<Block> AIR_INSIGNIA = templeBlock("air_insignia",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ)
                    .strength(1.5f, 6.0f).sound(SoundType.CALCITE)));
}
