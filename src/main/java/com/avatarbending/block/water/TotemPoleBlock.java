package com.avatarbending.block.water;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

import java.util.Locale;

/**
 * A carved spruce totem-pole section (water spec section 3: the palace's grand staircase is
 * "flanked by totem poles of animal spirits"). Base = wolf, middle = whale, top = owl. Stacking
 * a section on another totem makes it a middle; the structures place tops explicitly.
 */
public class TotemPoleBlock extends WaterFacingBlock {

    public enum Section implements StringRepresentable {
        BASE, MIDDLE, TOP;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final EnumProperty<Section> SECTION = EnumProperty.create("section", Section.class);

    public TotemPoleBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(SECTION, Section.BASE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(SECTION);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        boolean onTotem = context.getLevel().getBlockState(context.getClickedPos().below()).is(this);
        return super.getStateForPlacement(context).setValue(SECTION, onTotem ? Section.MIDDLE : Section.BASE);
    }
}
