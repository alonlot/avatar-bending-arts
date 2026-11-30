package com.avatarbending.entity.earth;

import com.avatarbending.core.earth.CoinLessonModel;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.registry.EarthItems;
import com.avatarbending.world.earth.CoinLesson;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * One Earth Kingdom coin of the metalbending lesson (earth spec 3). It sheds a faint dust of the
 * unpurified earth inside it — the seismic overlay's stand-in until Plan 3B's seismic sense exists.
 */
public class LessonCoinEntity extends Entity implements ItemSupplier {
    public static final int TRACE_INTERVAL = 10;
    public static final int ABANDON_TICKS = 12000;

    @Nullable private UUID owner;
    private int heldTicks;
    private boolean held;
    private int age;

    public LessonCoinEntity(EntityType<? extends LessonCoinEntity> type, Level level) {
        super(type, level);
    }

    public static LessonCoinEntity spawn(ServerLevel level, Player owner, Vec3 at) {
        LessonCoinEntity coin = new LessonCoinEntity(EarthEntities.LESSON_COIN.get(), level);
        coin.owner = owner.getUUID();
        coin.moveTo(at.x, at.y, at.z, 0f, 0f);
        level.addFreshEntity(coin);
        return coin;
    }

    @Override
    protected void defineSynchedData() {}

    public boolean isOwnedBy(Player player) {
        return owner != null && owner.equals(player.getUUID());
    }

    public int heldTicks() { return heldTicks; }

    public boolean isHeld() { return held; }

    public void grab() {
        held = true;
        setNoGravity(true);
    }

    public void release() {
        held = false;
        heldTicks = 0;
        setNoGravity(false);
    }

    public int advanceHold() {
        return ++heldTicks;
    }

    public void pullToward(Vec3 target) {
        Vec3 d = target.subtract(position());
        double len = d.length();
        Vec3 step = len > CoinLessonModel.PULL_SPEED ? d.scale(CoinLessonModel.PULL_SPEED / len) : d;
        setDeltaMovement(step);
        move(MoverType.SELF, step);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        age++;
        if (!held) {
            setDeltaMovement(getDeltaMovement().add(0, -0.04, 0).multiply(0.9, 0.98, 0.9));
            move(MoverType.SELF, getDeltaMovement());
            if (onGround()) setDeltaMovement(getDeltaMovement().multiply(0.5, 0.0, 0.5));
        }
        if (age % TRACE_INTERVAL == 0 && level() instanceof ServerLevel level) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.DIRT.defaultBlockState()),
                    getX(), getY() + 0.1, getZ(), 1, 0.05, 0.02, 0.05, 0.0);
        }
        if (age > ABANDON_TICKS && !held) discard();
    }

    /** Never by direct contact: striking your own lesson coin counts as touching it. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && source.getEntity() instanceof Player player && isOwnedBy(player)) {
            CoinLesson.touched(player, this);
        }
        return false;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public ItemStack getItem() {
        return new ItemStack(EarthItems.EARTH_KINGDOM_COIN.get());
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (owner != null) tag.putUUID("Owner", owner);
        tag.putInt("Age", age);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        age = tag.getInt("Age");
    }
}
