package com.avatarbending.entity.water;

import com.avatarbending.item.water.GearSounds;
import com.avatarbending.registry.WaterEntities;
import com.avatarbending.registry.WaterItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

/**
 * Misu's flower throwing stars (water spec 5): blossoms with the water inside frozen rigid and
 * sharp. Fragile: they shatter on a hard block or on a target, and survive a soft landing.
 */
public class FlowerStarEntity extends ThrowableItemProjectile {
    /** Stone's destroy speed. Anything at least this hard (or unbreakable) shatters a star. */
    public static final float HARD_BLOCK_DESTROY_SPEED = 1.5f;
    public static final float DAMAGE = 4.0f;

    public FlowerStarEntity(EntityType<? extends FlowerStarEntity> type, Level level) {
        super(type, level);
    }

    public FlowerStarEntity(Level level, LivingEntity owner) {
        super(WaterEntities.FLOWER_STAR.get(), owner, level);
    }

    @Override
    protected Item getDefaultItem() {
        return WaterItems.FLOWER_STAR.get();
    }

    public static boolean shattersOn(BlockState state, Level level, BlockPos pos) {
        float speed = state.getDestroySpeed(level, pos);
        return speed < 0.0f || speed >= HARD_BLOCK_DESTROY_SPEED;
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (level().isClientSide) return;
        hit.getEntity().hurt(damageSources().thrown(this, getOwner()), DAMAGE);
        shatter();
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (level().isClientSide || isRemoved()) return;
        BlockPos pos = hit.getBlockPos();
        if (shattersOn(level().getBlockState(pos), level(), pos)) {
            shatter();
        } else {
            spawnAtLocation(getItem().copyWithCount(1));
            discard();
        }
    }

    /** An icy burst: ice shards, frozen petal fragments and a puff of frost, then gone. */
    private void shatter() {
        if (isRemoved()) return;
        if (level() instanceof ServerLevel server) {
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()),
                    getX(), getY(), getZ(), 18, 0.12, 0.12, 0.12, 0.15);
            server.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, getItem()),
                    getX(), getY(), getZ(), 10, 0.08, 0.08, 0.08, 0.12);
            server.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY(), getZ(), 8, 0.15, 0.15, 0.15, 0.04);
        }
        GearSounds.play(this, GearSounds.FLOWER_STAR_SHATTER);
        discard();
    }
}
