package com.avatarbending.entity.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.water.ArmBinding;
import com.avatarbending.ability.water.PlantbendingVfx;
import com.avatarbending.ability.water.WaterSoundCues;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * #15 Plantbending seize (L): the vines, leaves, kelp and roots around a target have it. While it
 * lives, the target is rooted (no horizontal movement, it cannot jump), slowed by the bind's
 * amplifier and arm-bound ({@link ArmBinding}: a bound waterbender cannot bend, spec 2.1). The
 * vines are drawn from the seized plants' real positions ({@link PlantbendingVfx#bind}).
 */
public class VineBindConstruct extends WaterConstruct {
    public static final int MAX_PLANTS = 8;
    public static final double BREAK_DISTANCE = 32;

    @Nullable private UUID targetId;
    @Nullable private LivingEntity targetRef;
    private final List<BlockPos> plants = new ArrayList<>();
    private int amplifier;
    private int age;
    /** Visuals wait for the release clip's strike: the vines leap out on the punch. */
    private int dormant;

    public VineBindConstruct(EntityType<? extends VineBindConstruct> type, Level level) {
        super(type, level);
    }

    public void setup(LivingEntity target, List<BlockPos> seized, int amplifier) {
        this.targetRef = target;
        this.targetId = target.getUUID();
        this.amplifier = Math.max(0, Math.min(5, amplifier));
        plants.clear();
        for (BlockPos p : seized) {
            if (plants.size() >= MAX_PLANTS) break;
            plants.add(p.immutable());
        }
        grip(target);
    }

    public void setDormant(int ticks) { this.dormant = Math.max(0, ticks); }

    public List<BlockPos> plants() { return List.copyOf(plants); }

    @Nullable
    public LivingEntity target() {
        if (targetRef != null && targetRef.isAlive()) return targetRef;
        if (targetId == null || !(level() instanceof ServerLevel server)) return null;
        Entity e = server.getEntity(targetId);
        return e instanceof LivingEntity living && living.isAlive() ? (targetRef = living) : null;
    }

    private void grip(LivingEntity target) {
        int left = Math.max(2, life + 1);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Math.min(left, 20), amplifier, false, false));
        ArmBinding.bind(target, Math.min(left, 20));
    }

    @Override public boolean rendersAsBlock() { return false; }

    @Override
    protected void waterTick(@Nullable ServerPlayer owner) {
        LivingEntity target = target();
        if (target == null || (owner != null && target.distanceToSqr(owner) > BREAK_DISTANCE * BREAK_DISTANCE)) {
            discard();
            return;
        }
        age++;
        setPos(target.getX(), target.getY(), target.getZ());
        Vec3 v = target.getDeltaMovement();
        target.setDeltaMovement(0, Math.min(v.y, 0), 0);
        target.hurtMarked = true;
        if (age % 10 == 0) grip(target);
        ServerLevel level = (ServerLevel) level();
        if (age % 5 == 0) PlantbendingVfx.debris(level, target.position().add(0, 0.3, 0),
                plants.isEmpty() ? net.minecraft.world.level.block.Blocks.OAK_LEAVES.defaultBlockState()
                        : level.getBlockState(plants.get(age / 5 % plants.size())), 4, 0.25);
        if (age % 40 == 0) WaterSoundCues.playFamily(level, position(), "plantbending", "loop", 0.5f);
    }

    @Override
    protected void onExpire() {
        LivingEntity target = target();
        if (target == null || !(level() instanceof ServerLevel server)) return;
        PlantbendingVfx.debris(server, target.position().add(0, 0.6, 0),
                net.minecraft.world.level.block.Blocks.OAK_LEAVES.defaultBlockState(), 24, 0.4);
        WaterSoundCues.play(server, target.position(), WaterSoundCues.Cue.PLANT, 0.7f);
        WaterSoundCues.playFamily(server, target.position(), "plantbending", "impact", 0.7f);
    }

    @Override
    protected VfxSpec vfxSpec() {
        LivingEntity target = target();
        if (target == null || age < dormant) return VfxSpec.builder().build();
        List<Vec3> from = new ArrayList<>(plants.size());
        for (BlockPos p : plants) from.add(Vec3.atCenterOf(p));
        return PlantbendingVfx.bind(from, target, age - dormant);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Target")) targetId = tag.getUUID("Target");
        amplifier = Math.max(0, Math.min(5, tag.getInt("Amplifier")));
        plants.clear();
        for (long l : tag.getLongArray("Plants")) {
            if (plants.size() >= MAX_PLANTS) break;
            plants.add(BlockPos.of(l));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (targetId != null) tag.putUUID("Target", targetId);
        tag.putInt("Amplifier", amplifier);
        tag.putLongArray("Plants", plants.stream().mapToLong(BlockPos::asLong).toArray());
    }
}
