package com.avatarbending.block.air;

import com.avatarbending.world.air.TempleSfx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Locale;

/**
 * An invisible marker the structure scripts place where spec 9's ambience lives: the Zephyr
 * Yard's "constant droning low-pitched hum" and the wind hallways. Client-side only effects.
 */
public class AirAmbienceBlock extends Block {
    public enum Ambience implements StringRepresentable {
        ZEPHYR_HUM, WIND_HALLWAY;

        @Override
        public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    public static final EnumProperty<Ambience> AMBIENCE = EnumProperty.create("ambience", Ambience.class);

    public AirAmbienceBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AMBIENCE, Ambience.WIND_HALLWAY));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AMBIENCE);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return Shapes.empty();
    }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        Ambience kind = state.getValue(AMBIENCE);
        TempleSfx.ambient(level, pos, kind, random);
        if (kind == Ambience.WIND_HALLWAY && random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.WHITE_ASH, pos.getX() + random.nextDouble(),
                    pos.getY() + random.nextDouble() * 3, pos.getZ() + random.nextDouble(),
                    (random.nextDouble() - 0.5) * 0.2, 0.0, (random.nextDouble() - 0.5) * 0.2);
        }
    }
}
