package com.avatarbending.entity.creatures;

import com.avatarbending.registry.CreatureEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The ostrich horse (creatures spec 3.4): the Earth Kingdom's mount, a tall flightless bird with a
 * horse's head and neck. The fastest land mount and a high jumper; tamed by riding like a horse.
 */
public class OstrichHorseEntity extends CreatureMount {
    public static final double MIN_SPEED = 0.30, MAX_SPEED = 0.36;
    public static final double MIN_JUMP = 0.8, MAX_JUMP = 1.0;

    public OstrichHorseEntity(EntityType<? extends OstrichHorseEntity> type, Level level) {
        super(type, level, "ostrich_horse");
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createBaseHorseAttributes()
                .add(Attributes.MAX_HEALTH, 25.0)
                .add(Attributes.MOVEMENT_SPEED, 0.33);
    }

    @Override
    protected void randomizeAttributes(RandomSource random) {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(22 + random.nextInt(7));
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(MIN_SPEED + random.nextDouble() * (MAX_SPEED - MIN_SPEED));
        getAttribute(Attributes.JUMP_STRENGTH).setBaseValue(MIN_JUMP + random.nextDouble() * (MAX_JUMP - MIN_JUMP));
    }

    @Override
    protected CreatureMount createChild(ServerLevel level) {
        return CreatureEntities.OSTRICH_HORSE.get().create(level);
    }

    @Override
    protected double seatHeight() {
        return 1.55;
    }

    public static boolean checkSpawnRules(EntityType<OstrichHorseEntity> type, LevelAccessor level, MobSpawnType reason,
                                          BlockPos pos, RandomSource random) {
        return level.getBlockState(pos.below()).is(Blocks.GRASS_BLOCK) && level.getRawBrightness(pos, 0) > 8;
    }

    /** The species' own trot cue replaces the vanilla horse hooves (spec 3.4). */
    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        if (state.liquid()) return;
        playSound(cue("footfalls"), 0.5F, 0.95F + random.nextFloat() * 0.1F);
    }
}
