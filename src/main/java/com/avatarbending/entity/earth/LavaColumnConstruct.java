package com.avatarbending.entity.earth;

import com.avatarbending.ability.VfxHandle;
import com.avatarbending.core.earth.LavabendingRules;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.world.earth.EarthDamage;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.LavabendingVfx;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The lava column (earth spec #14, canon Ghazan's eruption): a molten pillar that erupts from the
 * aimed ground, lifts whoever stands in its footprint and burns them every
 * {@link LavabendingRules#COLUMN_DAMAGE_INTERVAL} ticks for {@link LavabendingRules#COLUMN_LIFE_TICKS}
 * ticks, then cools for {@link LavabendingRules#COLUMN_COOLING_TICKS} harmless ticks and goes. Cool
 * to Stone gives it a short crust instead. It is a construct only: it never writes a block.
 */
public class LavaColumnConstruct extends BendingConstruct implements LavaConstruct {
    private static final EntityDataAccessor<Float> DATA_HEIGHT =
            SynchedEntityData.defineId(LavaColumnConstruct.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_COOLING =
            SynchedEntityData.defineId(LavaColumnConstruct.class, EntityDataSerializers.BOOLEAN);

    private int age;
    /** The anchored look (molten body, spiralling ribbons, spatter, foot pool); stopped on any removal. */
    private VfxHandle body;
    /** Life left when the cooling began: the crust creeps up over this many ticks. */
    private int coolTotal;
    private float damage = LavabendingRules.COLUMN_DAMAGE;

    public LavaColumnConstruct(EntityType<? extends LavaColumnConstruct> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** Erupts a column of {@code height} blocks standing on {@code foot} (the ground's top surface). */
    public static LavaColumnConstruct erupt(ServerLevel level, EntityType<LavaColumnConstruct> type, ServerPlayer owner,
                                            String abilityId, Vec3 foot, double height, float damage) {
        return BendingConstruct.spawn(level, type, owner, new ResourceLocation(abilityId), foot,
                LavabendingRules.COLUMN_LIFE_TICKS + LavabendingRules.COLUMN_COOLING_TICKS, c -> {
                    c.entityData.set(DATA_HEIGHT, (float) Math.max(LavabendingRules.COLUMN_MIN_HEIGHT,
                            Math.min(LavabendingRules.COLUMN_MAX_HEIGHT, height)));
                    c.damage = damage;
                });
    }

    public double height() { return this.entityData.get(DATA_HEIGHT); }

    /** True while it is cooling (no damage): by itself after its life, or at once through Cool to Stone. */
    public boolean cooling() { return this.entityData.get(DATA_COOLING); }

    private AABB footprint() {
        double r = LavabendingRules.COLUMN_RADIUS;
        return new AABB(getX() - r, getY(), getZ() - r, getX() + r, getY() + height(), getZ() + r);
    }

    @Override
    protected void constructTick() {
        ServerLevel level = (ServerLevel) level();
        if (!cooling() && age >= LavabendingRules.COLUMN_LIFE_TICKS) setCooling(false);
        boolean cooling = cooling();
        if (!cooling && age == 0) {
            for (LivingEntity e : inside(level)) {
                Vec3 v = e.getDeltaMovement();
                e.setDeltaMovement(v.x, v.y + LavabendingRules.COLUMN_LAUNCH, v.z);
                e.hurtMarked = true;
                e.resetFallDistance();
            }
            LavabendingVfx.erupt(level, position(), height());
            body = vfx().startAnchored(LavabendingVfx.column(height(), ERUPT_GROWTH[0], 0f));
            EarthSoundCues.play(level, position(), "lavabending", "impact", 1.0f, 0.8f);
        }
        if (!cooling && age % LavabendingRules.COLUMN_DAMAGE_INTERVAL == 0) {
            for (LivingEntity e : inside(level)) {
                if (e.hurt(EarthDamage.source(level, this, owner()), damage)) {
                    e.setSecondsOnFire(LavabendingRules.COLUMN_FIRE_SECONDS);
                }
            }
        }
        if (age % 40 == 20 && !cooling) EarthSoundCues.play(level, position(), "lavabending", "loop", 0.5f, 1.0f);
        look(cooling);
        age++;
    }

    /** The erupt growth of the visible body over its first ticks: it shoots up to its full height. */
    private static final float[] ERUPT_GROWTH = {0.4f, 0.75f, 1.0f};

    /** Keeps the held look in step: shoots up at first, then the crust creeps up from the bottom while it cools. */
    private void look(boolean cooling) {
        if (body == null) return;
        if (!cooling) {
            if (age > 0 && age <= 2 * (ERUPT_GROWTH.length - 1) && age % 2 == 0) {
                body.update(LavabendingVfx.column(height(), ERUPT_GROWTH[age / 2], 0f));
            }
            return;
        }
        if (coolTotal == 0) coolTotal = Math.max(1, this.life);
        if (age % 2 == 0) {
            float crust = Math.max(0f, Math.min(1f, 1f - this.life / (float) coolTotal));
            body.update(LavabendingVfx.column(height(), 1f, Math.max(0.05f, crust)));
        }
    }

    @Override
    protected void onExpire() {
        if (level() instanceof ServerLevel level) LavabendingVfx.crumble(level, position(), height());
    }

    @Override
    public void remove(RemovalReason reason) {
        if (body != null) body.stop();
        super.remove(reason);
    }

    private java.util.List<LivingEntity> inside(ServerLevel level) {
        return level.getEntitiesOfClass(LivingEntity.class, footprint().expandTowards(0, 1.0, 0),
                e -> e.isAlive() && !e.isSpectator() && !isOwner(e));
    }

    /** Switches to the harmless cooling phase (idempotent); {@code crust} true shortens the rest of the life. */
    private void setCooling(boolean crust) {
        if (cooling()) return;
        this.entityData.set(DATA_COOLING, true);
        this.life = Math.min(this.life, crust ? LavabendingRules.COLUMN_CRUST_TICKS : LavabendingRules.COLUMN_COOLING_TICKS);
    }

    @Override
    public void coolNow(ServerPlayer cooler) {
        if (isRemoved()) return;
        if (level() instanceof ServerLevel level) LavabendingVfx.cool(level, position().add(0, height() * 0.5, 0));
        if (cooling()) {
            this.life = Math.min(this.life, LavabendingRules.COLUMN_CRUST_TICKS);
        } else {
            setCooling(true);
        }
    }

    @Override
    public double distanceTo(Vec3 point) {
        double y = Math.max(getY(), Math.min(point.y, getY() + height()));
        return point.distanceTo(new Vec3(getX(), y, getZ()));
    }

    @Override
    public boolean shouldBeSaved() { return false; }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_HEIGHT, (float) LavabendingRules.COLUMN_MIN_HEIGHT);
        this.entityData.define(DATA_COOLING, false);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
    }
}
