package com.avatarbending.entity.earth;

import com.avatarbending.core.earth.DustCloudLookMath;
import com.avatarbending.core.earth.DustCloudRules;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.registry.EarthItems;
import com.avatarbending.world.earth.DustCloudVfx;
import com.avatarbending.world.earth.EarthArmorEffects;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthStatuses;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * A raised dust cloud (earth spec #10, canon <i>dust cloud</i>): a standing cylinder of the shaken
 * ground's own dust ({@link DustCloudRules#CLOUD_HEIGHT} tall) that billows out to its radius and
 * hangs for its life. It is cover: everyone inside it whom it {@linkplain #blinds blinds} is blinded
 * (re-applied every {@link DustCloudRules#BLIND_INTERVAL} ticks), a creature inside it loses its
 * target, and a creature outside cannot pick (or keep) a target hidden inside it
 * ({@link #conceals}; {@code DustCloudEvents} cancels such target changes). Its look is entirely
 * {@link DustCloudVfx}; the entity itself draws nothing. It never touches the world.
 */
public class DustCloudConstruct extends BendingConstruct {
    private static final EntityDataAccessor<BlockState> DATA_STATE =
            SynchedEntityData.defineId(DustCloudConstruct.class, EntityDataSerializers.BLOCK_STATE);

    private double radius = DustCloudRules.CLOUD_RADIUS;
    private int age;
    /** Creatures inside the cloud (not its maker): the drawn dust thins round them so they stay readable. */
    private List<Vec3> readable = List.of();

    public DustCloudConstruct(EntityType<? extends DustCloudConstruct> type, Level level) {
        super(type, level);
    }

    /** Raises a cloud of {@code dust} standing on {@code foot} (the ground's top surface). */
    public static DustCloudConstruct raise(ServerLevel level, EntityType<DustCloudConstruct> type, ServerPlayer owner,
                                           String abilityId, Vec3 foot, BlockState dust, double radius, int life) {
        return BendingConstruct.spawn(level, type, owner, new ResourceLocation(abilityId), foot, life, c -> {
            c.radius = clampRadius(radius);
            c.entityData.set(DATA_STATE, dust);
        });
    }

    private static double clampRadius(double r) {
        return Double.isFinite(r) ? Math.max(1.0, Math.min(r, DustCloudRules.MAX_CLOUD_RADIUS)) : DustCloudRules.CLOUD_RADIUS;
    }

    public BlockState carried() {
        return this.entityData.get(DATA_STATE);
    }

    /** The full radius the cloud billows out to. */
    public double radius() {
        return radius;
    }

    /** The radius right now (it grows over {@link DustCloudRules#CLOUD_GROW_TICKS}). */
    public double currentRadius() {
        return DustCloudRules.grownRadius(radius, age);
    }

    /** True if {@code point} is inside the cloud now. */
    public boolean contains(Vec3 point) {
        Vec3 d = point.subtract(position());
        return DustCloudRules.inside(d.x, d.y, d.z, currentRadius());
    }

    /** True if any part of {@code e}'s body (feet, middle, eyes) is inside the cloud now. */
    public boolean contains(Entity e) {
        return contains(e.position()) || contains(e.position().add(0, e.getBbHeight() * 0.5, 0))
                || contains(e.getEyePosition());
    }

    /**
     * Whether a dust cloud blinds {@code e} (ruling: the spec's "blinds non-seismic viewers"): not
     * the bender who raised it, not anyone feeling the world through seismic sense, not anyone in
     * Si Wong sandbender goggles (earth spec 5: a player through {@link EarthArmorEffects#immuneToDustBlind};
     * ruling: a creature wearing the same helmet is protected the same way, the goggles are the reason).
     */
    public static boolean blinds(LivingEntity e, @Nullable UUID maker) {
        boolean isMaker = maker != null && maker.equals(e.getUUID());
        boolean seismic = EarthStatuses.has(e, EarthStatus.SEISMIC_SENSE);
        boolean goggles = e instanceof Player p ? EarthArmorEffects.immuneToDustBlind(p)
                : e.getItemBySlot(EquipmentSlot.HEAD).is(EarthItems.SI_WONG_SANDBENDER_HELMET.get());
        return DustCloudRules.blinds(isMaker, seismic, goggles);
    }

    /**
     * True if a dust cloud hides {@code target} from {@code viewer}: the viewer is blinded by a cloud
     * it stands in, or the target stands in a cloud that would blind the viewer.
     */
    public static boolean conceals(LivingEntity viewer, LivingEntity target) {
        if (!(viewer.level() instanceof ServerLevel level)) return false;
        AABB around = viewer.getBoundingBox().minmax(target.getBoundingBox()).inflate(DustCloudRules.MAX_CLOUD_RADIUS + 1);
        List<DustCloudConstruct> clouds = level.getEntitiesOfClass(DustCloudConstruct.class, around, c -> !c.isRemoved());
        for (DustCloudConstruct c : clouds) {
            if (!blinds(viewer, c.ownerId())) continue;
            if (c.contains(viewer) || c.contains(target)) return true;
        }
        return false;
    }

    @Override
    protected void constructTick() {
        ServerLevel level = (ServerLevel) level();
        double r = currentRadius();
        float fade = DustCloudLookMath.fade(life);
        Player maker = ownerId() == null ? null : level.getPlayerByUUID(ownerId());
        DustCloudVfx.cloud(level, position(), carried(), r, age, fade, maker == null ? null : maker.position(), readable);
        if (age % 50 == 25) EarthSoundCues.play(level, position(), "dust_cloud", "loop", 0.5f, 0.8f);
        if (age % DustCloudRules.BLIND_INTERVAL == 0) blindInside(level);
        age++;
    }

    /** Blinds everyone inside it may blind; a blinded creature loses sight of its target. */
    private void blindInside(ServerLevel level) {
        UUID maker = ownerId();
        List<Vec3> seen = new java.util.ArrayList<>();
        AABB box = new AABB(position(), position()).inflate(radius + 1, 0, radius + 1)
                .expandTowards(0, DustCloudRules.CLOUD_HEIGHT + 1, 0).expandTowards(0, -1, 0);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, LivingEntity::isAlive)) {
            if (contains(e) && !e.getUUID().equals(maker)) seen.add(e.position().add(0, e.getBbHeight() * 0.5, 0));
            if (!contains(e) || !blinds(e, maker)) continue;
            e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, DustCloudRules.BLIND_TICKS, 0, false, true));
        }
        readable = seen;
        // Creatures near the cloud lose a target it hides from them (inside: blind; outside: cannot see in).
        for (Mob mob : level.getEntitiesOfClass(Mob.class, box.inflate(16), Mob::isAlive)) {
            LivingEntity t = mob.getTarget();
            if (t != null && conceals(mob, t)) {
                mob.setTarget(null);
                mob.getNavigation().stop();
            }
        }
    }

    @Override
    protected void onExpire() {
        if (level() instanceof ServerLevel level) DustCloudVfx.settle(level, position(), carried(), radius);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_STATE, Blocks.DIRT.defaultBlockState());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        radius = clampRadius(tag.getDouble("Radius"));
        age = Math.max(0, tag.getInt("Age"));
        if (tag.contains("Dust")) {
            this.entityData.set(DATA_STATE, NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(),
                    tag.getCompound("Dust")));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putDouble("Radius", radius);
        tag.putInt("Age", age);
        tag.put("Dust", NbtUtils.writeBlockState(carried()));
    }

    /** Never drawn by a model (the cloud IS its dust); never pushed, never hit. */
    @Override
    public boolean isPickable() {
        return false;
    }
}
