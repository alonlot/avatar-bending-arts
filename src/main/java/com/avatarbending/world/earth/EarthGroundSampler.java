package com.avatarbending.world.earth;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.avatarbending.core.earth.EarthGround;
import com.avatarbending.core.earth.EarthMatter;
import com.avatarbending.core.earth.GroundKind;
import com.avatarbending.core.earth.SpringCalendar;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.Tags;

/**
 * Reads an earthbender's footing from the world (earth spec 1 chi conditions; passives Ground
 * contact, Bare feet, Metal enclosure). Pure decisions live in core.earth; this class only asks
 * the world questions.
 */
public final class EarthGroundSampler {
    private EarthGroundSampler() {}

    public static EarthGround sample(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        boolean metalbender = isMetalbender(player);
        BlockPos groundPos = player.getOnPos();
        BlockState ground = level.getBlockState(groundPos);

        // Never trust the client's onGround alone: a floating player over air is airborne.
        boolean grounded = player.onGround() && !ground.isAir();
        // Glass is bendable matter (D17) but standing on it is weak (earth spec 1): keep it out of
        // the bendable-ground flag so it classifies as GLASS. Netherite (platinum) is not metal
        // ground for anyone: it falls through to a plain non-bendable surface.
        boolean glassFloor = ground.is(Tags.Blocks.GLASS);
        boolean bendableGround = !glassFloor
                && EarthBlockTags.of(level, groundPos, ground) == EarthMatter.Bendability.BENDABLE;
        boolean metalGround = ground.is(EarthBlockTags.METAL) && !ground.is(EarthBlockTags.PLATINUM);

        GroundKind kind = GroundKind.classify(
                player.isInWater(),
                grounded,
                ground.is(BlockTags.SAND),
                bendableGround,
                metalGround,
                ground.is(BlockTags.ICE),
                isWood(ground),
                ground.is(BlockTags.WOOL) || ground.is(BlockTags.WOOL_CARPETS),
                glassFloor || ground.is(Tags.Blocks.GLASS_PANES));

        boolean bootsEmpty = player.getItemBySlot(EquipmentSlot.FEET).isEmpty();
        boolean earthUnderfoot = kind == GroundKind.NATURAL || kind == GroundKind.SAND
                || (kind == GroundKind.METAL && metalbender);
        // Canon crouch-and-palm: boots on, crouched, palm on the earth.
        boolean palmContact = !bootsEmpty && player.isShiftKeyDown() && earthUnderfoot;

        BlockPos feet = player.blockPosition();
        boolean underground = !level.canSeeSky(feet.above()) && feet.getY() < level.getSeaLevel();
        boolean spring = SpringCalendar.isSpring(level.getDayTime(), EarthConfig.springDays(), EarthConfig.yearDays());

        int metal = 0;
        int platinum = 0;
        for (BlockPos p : shell(feet)) {
            BlockState s = level.getBlockState(p);
            if (s.is(EarthBlockTags.PLATINUM)) {
                platinum++;
                metal++;
            } else if (s.is(EarthBlockTags.METAL)) {
                metal++;
            }
        }
        boolean enclosedInMetal = metal == SHELL_SIZE;
        boolean enclosedInPlatinum = platinum == SHELL_SIZE;

        return new EarthGround(kind, bootsEmpty, underground, stoneBiome(level.getBiome(feet)), spring,
                enclosedInMetal, enclosedInPlatinum, metalbender, palmContact);
    }

    public static boolean isEarthbender(Player player) {
        return BenderData.of(player).map(d -> d.state().getElement() == Element.EARTH).orElse(false);
    }

    public static boolean isMetalbender(Player player) {
        return BenderData.of(player)
                .map(d -> d.state().getElement() == Element.EARTH
                        && d.state().hasLearned(EarthMatter.METALBENDING_FAMILY))
                .orElse(false);
    }

    static final int SHELL_SIZE = 10;

    /** The ten blocks bounding a standing 1x2 body. */
    static BlockPos[] shell(BlockPos feet) {
        BlockPos head = feet.above();
        return new BlockPos[]{
                feet.below(), head.above(),
                feet.north(), feet.south(), feet.east(), feet.west(),
                head.north(), head.south(), head.east(), head.west()
        };
    }

    private static boolean isWood(BlockState s) {
        return s.is(BlockTags.PLANKS) || s.is(BlockTags.LOGS) || s.is(BlockTags.WOODEN_SLABS)
                || s.is(BlockTags.WOODEN_STAIRS) || s.is(BlockTags.WOODEN_TRAPDOORS)
                || s.is(BlockTags.WOODEN_FENCES) || s.is(BlockTags.WOODEN_DOORS)
                || s.is(BlockTags.BAMBOO_BLOCKS);
    }

    private static boolean stoneBiome(Holder<Biome> biome) {
        return biome.is(BiomeTags.IS_MOUNTAIN) || biome.is(BiomeTags.IS_BADLANDS) || biome.is(BiomeTags.IS_HILL)
                || biome.is(Biomes.STONY_SHORE) || biome.is(Biomes.DRIPSTONE_CAVES);
    }
}
