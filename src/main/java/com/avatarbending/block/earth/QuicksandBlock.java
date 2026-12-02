package com.avatarbending.block.earth;

import com.avatarbending.ability.earth.MireVfx;
import com.avatarbending.core.earth.QuicksandMath;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Earthbent quicksand (earth spec #7 Mire, canon <i>quicksand</i>): the ground has no floor any
 * more. Whatever stands on it sinks into it at a crawl and can barely move (a slow, sucking pull:
 * {@link #STUCK}); being inside it cancels a fall, which is Mire's soft landing ("also a soft
 * landing for yourself from a height"). Made only by earthbending (Mire), it has no item and drops
 * nothing. {@link #SANDY} keeps the look of what it was made from: quicksand churned out of sand
 * is pale and grainy, out of soil it is a brown slurry.
 */
public class QuicksandBlock extends Block {
    public static final BooleanProperty SANDY = BooleanProperty.create("sandy");
    /** Movement multiplier while inside: a crawl sideways, a quick sucking sink downward (waist deep in about two seconds). */
    static final Vec3 STUCK = new Vec3(QuicksandMath.STUCK_XZ, QuicksandMath.STUCK_Y, QuicksandMath.STUCK_XZ);

    public QuicksandBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(SANDY, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SANDY);
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return Shapes.empty();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        entity.resetFallDistance(); // the soft landing: sinking into it, not hitting it
        if (freed(entity)) return; // a bender who soft-landed in their own patch is not held by it
        entity.makeStuckInBlock(state, STUCK);
        if (level instanceof ServerLevel server && entity.tickCount % 3 == 0) {
            MireVfx.sinking(server, entity, state);
        }
    }

    /** True for the soft-landed caster (the marker effect is synced, so client and server agree). */
    public static boolean freed(Entity entity) {
        if (!(entity instanceof LivingEntity living)) return false;
        MobEffectInstance marker = living.getEffect(MobEffects.CONDUIT_POWER);
        return marker != null && marker.getAmplifier() == QuicksandMath.MARKER_AMPLIFIER;
    }

    /** The marker that lets {@code caster} go for {@link QuicksandMath#FREE_TICKS}: ambient, no icon, no particles. */
    public static MobEffectInstance freedMarker() {
        return new MobEffectInstance(MobEffects.CONDUIT_POWER, QuicksandMath.FREE_TICKS, QuicksandMath.MARKER_AMPLIFIER,
                true, false, false);
    }

    /** Surface life: small bubbles swell and pop on the wet top of the patch, with the odd wet clod flicked up. */
    @Override
    @OnlyIn(Dist.CLIENT)
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (level.getBlockState(pos.above()).is(this)) return; // only the exposed surface bubbles
        if (random.nextInt(3) != 0) return;
        double x = pos.getX() + 0.1 + random.nextDouble() * 0.8;
        double z = pos.getZ() + 0.1 + random.nextDouble() * 0.8;
        double y = pos.getY() + 1.02;
        level.addParticle(ParticleTypes.BUBBLE_POP, x, y, z, 0, 0.0, 0);
        if (random.nextInt(4) == 0) {
            level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, state), x, y + 0.05, z,
                    (random.nextDouble() - 0.5) * 0.06, 0.08 + random.nextDouble() * 0.06, (random.nextDouble() - 0.5) * 0.06);
        }
    }
}
