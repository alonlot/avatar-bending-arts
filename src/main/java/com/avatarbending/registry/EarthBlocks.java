package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.earth.QuicksandBlock;
import com.avatarbending.block.earth.ThickMudBlock;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import com.avatarbending.block.earth.BadgermoleTrialControllerBlock;
import com.avatarbending.block.earth.ChuteLiftPadBlock;
import com.avatarbending.block.earth.EarthAwakeningStoneBlock;
import com.avatarbending.block.earth.EarthGlyphBlock;
import com.avatarbending.block.earth.EarthbentGateBlock;
import com.avatarbending.block.earth.JennamiteCrystalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Earth Kingdom blocks. Created as a stub by Plan 3B Task 1 (ruling P-29) and registered ONCE on
 * the mod bus in {@code AvatarBending}. Plan 3C (world) adds its blocks here; Plan 3B adds its own
 * (quicksand, thick mud, earth glyph) in place. Nobody adds a second {@code BLOCKS.register(modBus)}
 * line (ruling P-32). Their block items are in {@link EarthItems}.
 */
public final class EarthBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, AvatarBending.MODID);

    /** Plan 3B Mire (#7): earthbent quicksand - no floor, no item, drops nothing. */
    public static final RegistryObject<Block> QUICKSAND = BLOCKS.register("quicksand",
            () -> new QuicksandBlock(BlockBehaviour.Properties.copy(Blocks.MUD).noLootTable()
                    .isSuffocating((state, level, pos) -> false)
                    .isViewBlocking((state, level, pos) -> false)));

    /** Plan 3B Mire (#7): thick mud, sticky and slowing - no item, drops nothing. */
    public static final RegistryObject<Block> THICK_MUD = BLOCKS.register("thick_mud",
            () -> new ThickMudBlock(BlockBehaviour.Properties.copy(Blocks.MUD).speedFactor(0.35f)
                    .jumpFactor(0.5f).noLootTable()));
    // ---- Plan 3C (world) ----------------------------------------------------------------------

    /** Ba Sing Se / Omashu gates and the palace doors: opened by earthbending only (P-19). */
    public static final RegistryObject<EarthbentGateBlock> EARTHBENT_GATE = BLOCKS.register(
            "earthbent_gate", () -> new EarthbentGateBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .instrument(NoteBlockInstrument.BASEDRUM)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.STONE)
                    .noLootTable()
                    .pushReaction(PushReaction.BLOCK)));

    /** A loading point of the Omashu delivery chute (P-19). Breakable; drops itself. */
    public static final RegistryObject<ChuteLiftPadBlock> CHUTE_LIFT_PAD = BLOCKS.register(
            "chute_lift_pad", () -> new ChuteLiftPadBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .instrument(NoteBlockInstrument.BASEDRUM)
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.STONE)));

    /** The academy courtyard's awakening stone (P-20). */
    public static final RegistryObject<EarthAwakeningStoneBlock> EARTH_AWAKENING_STONE = BLOCKS.register(
            "earth_awakening_stone", () -> new EarthAwakeningStoneBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .instrument(NoteBlockInstrument.BASEDRUM)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.STONE)
                    .noLootTable()
                    .pushReaction(PushReaction.BLOCK)));

    /** The badgermole cavern's trial controller: the den's centre floor block (earth spec 3). */
    public static final RegistryObject<BadgermoleTrialControllerBlock> BADGERMOLE_TRIAL_CONTROLLER = BLOCKS.register(
            "badgermole_trial_controller", () -> new BadgermoleTrialControllerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .instrument(NoteBlockInstrument.BASEDRUM)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.STONE)
                    .noLootTable()
                    .pushReaction(PushReaction.BLOCK)));

    // ---- Plan 3B (abilities) ------------------------------------------------------------------

    /** Earth Gauntlet's armed trap glyph (#4 earth etching): made only by earthbending, no item, no loot. */
    public static final RegistryObject<Block> EARTH_GLYPH = BLOCKS.register("earth_glyph",
            () -> new EarthGlyphBlock(BlockBehaviour.Properties.copy(Blocks.CHISELED_STONE_BRICKS).noLootTable()));

    private EarthBlocks() {}

    // Plan 3D Task 6 — jennamite, the creeping crystal (earth spec 6): a trap and a building material
    public static final RegistryObject<Block> JENNAMITE_CRYSTAL = BLOCKS.register("jennamite_crystal",
            () -> new JennamiteCrystalBlock(Block.Properties.of().mapColor(MapColor.COLOR_LIGHT_GREEN)
                    .strength(1.5f, 3.0f).sound(SoundType.AMETHYST).randomTicks()));

    /** The Cave of Two Lovers' glowing green crystal: grows out of any rock face like an amethyst cluster
     *  (facing + waterlogged, vanilla cluster behaviour), light 7, drops itself. */
    public static final RegistryObject<Block> CAVE_CRYSTAL = BLOCKS.register("cave_crystal",
            () -> new AmethystClusterBlock(7, 3, caveCrystalProperties()));
    /** The larger shard of the same crystal (taller hitbox, bigger texture). */
    public static final RegistryObject<Block> CAVE_CRYSTAL_LARGE = BLOCKS.register("cave_crystal_large",
            () -> new AmethystClusterBlock(10, 2, caveCrystalProperties()));

    /** The same crystal without its glow: the den lies in the lightless trial zone, where every
     *  light-emitting block is snuffed (BadgermoleCavern.sweepLight), so its crystals do not shine. */
    public static final RegistryObject<Block> CAVE_CRYSTAL_DORMANT = BLOCKS.register("cave_crystal_dormant",
            () -> new AmethystClusterBlock(7, 3, caveCrystalProperties().lightLevel(state -> 0)));

    private static BlockBehaviour.Properties caveCrystalProperties() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GREEN).forceSolidOn().noOcclusion()
                .sound(SoundType.AMETHYST_CLUSTER).strength(1.5F).lightLevel(state -> 7)
                .pushReaction(PushReaction.DESTROY);
    }
}
