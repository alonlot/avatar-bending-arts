package com.avatarbending.block.water;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

import java.util.Locale;

/**
 * One rounded corner of a moon gate's circular aperture (water spec section 3: "Custom moon gate
 * (a circular aperture block set)"). The four corners fill the corners of a 3x3 opening in a wall
 * and round it into a circle three blocks across; the block models are quarter circles built from
 * 1-pixel columns (generate_water_world_assets.py ARC_BOXES). Left/right are as seen by someone
 * standing in front of the face {@link #FACING} points to. Collision stays a full cube (the corners
 * are never walked through); only the model is rounded.
 */
public class MoonGateArcBlock extends WaterFacingBlock {

    public enum Corner implements StringRepresentable {
        UPPER_LEFT, UPPER_RIGHT, LOWER_LEFT, LOWER_RIGHT;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final EnumProperty<Corner> CORNER = EnumProperty.create("corner", Corner.class);

    public MoonGateArcBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(CORNER, Corner.UPPER_LEFT));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(CORNER);
    }
}
