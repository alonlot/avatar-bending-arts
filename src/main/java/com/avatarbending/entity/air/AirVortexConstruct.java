package com.avatarbending.entity.air;

import com.avatarbending.ability.VfxHandle;
import com.avatarbending.ability.air.AirAreaVfx;
import com.avatarbending.ability.air.AirForce;
import com.avatarbending.ability.air.AirVfx;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.core.air.bending.PushMath;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.primitive.AirWorldEdit;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.TargetingMath;
import com.avatarbending.registry.AirAbilityEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Tornado (air spec ability 13): a server-side column of spinning air whose foot is this entity.
 * TRAVELLING - the ranged tornado peeling off a mid-air kick, gliding along the ground (climbs one
 * block, follows the ground down, stops at a wall), lifting and spinning what it meets. STATIC - the
 * held air vortex: traps what is inside on a ring, disorients the living, throws projectiles
 * outward. A vortex SETS motion (half the old plus the swirl), so nothing is accelerated without
 * bound. DEVIATION (R4B-VORTEX-SOUNDPROOF): the canon vortex also soundproofs its interior; not
 * implemented. The base puts out fires and scatters snow (R-WORLD). Its look is
 * {@link AirAreaVfx#vortex}, anchored to it.
 */
public class AirVortexConstruct extends BendingConstruct {
    public enum Mode { TRAVELLING, STATIC }

    /** CONSTANT: block edits per vortex, the radius/height clamps and the loop cue's period. */
    static final int EDIT_BUDGET = 24;
    public static final float MAX_RADIUS = 8f;
    public static final float MAX_HEIGHT = 16f;
    static final int LOOP_PERIOD = 30;

    private Mode mode = Mode.TRAVELLING;
    private Vec3 heading = Vec3.ZERO;
    private double speed;
    private float radius = 1.6f;
    private float height = 4f;
    private float power;
    @Nullable private VfxHandle vfx;
    private boolean born;
    /** A funnel taken into another (the tornado merge): it drifts to that funnel and is gone on arrival (not saved). */
    @Nullable private java.util.UUID mergeInto;
    private int mergeLeft;
    private final BlockEditBudget edits = AirWorldEdit.budget(EDIT_BUDGET);

    public AirVortexConstruct(EntityType<? extends AirVortexConstruct> type, Level level) { super(type, level); }

    public static AirVortexConstruct spawn(ServerPlayer owner, ResourceLocation abilityId, Vec3 base, Mode mode, Vec3 heading,
                                           double speed, float radius, float height, int lifeTicks, float power) {
        return BendingConstruct.spawn(owner.serverLevel(), AirAbilityEntities.AIR_VORTEX.get(), owner, abilityId, base, lifeTicks, e -> {
            e.mode = mode;
            e.heading = heading.lengthSqr() > 1e-6 ? new Vec3(heading.x, 0, heading.z).normalize() : Vec3.ZERO;
            e.speed = Math.max(0, Math.min(1.5, speed));
            e.radius = Math.max(0.5f, Math.min(MAX_RADIUS, radius));
            e.height = Math.max(1f, Math.min(MAX_HEIGHT, height));
            e.power = power;
        });
    }

    /** CONSTANT: blocks per tick a funnel drifts at into the one it joins, and the longest the drift takes. */
    static final double DRIFT_SPEED = 0.6;
    public static final int DRIFT_TICKS = 40;

    /** Takes this funnel into {@code target}: it stops acting, drifts to it and is removed when it arrives. */
    public void driftInto(AirVortexConstruct target) {
        mergeInto = target.getUUID();
        mergeLeft = DRIFT_TICKS;
    }

    public boolean isDrifting() { return mergeInto != null; }

    public Mode mode() { return mode; }
    public float radius() { return radius; }
    public float height() { return height; }

    private com.avatarbending.ability.VfxSpec look() { return AirAreaVfx.vortex(radius, height, power); }

    @Override
    protected void constructTick() {
        if (!(level() instanceof ServerLevel level)) return;
        if (vfx == null) {
            vfx = vfx().startAnchored(look());
            if (!born) { // once per vortex: tickCount restarts at 0 on a reload, so the flag is saved
                born = true;
                vfx().play(AirAreaVfx.vortexBirth(position(), radius, power));
            }
        }
        if (mergeInto != null) {
            Entity target = level.getEntity(mergeInto);
            Vec3 to = target == null ? null : target.position().subtract(position());
            if (to == null || !target.isAlive() || --mergeLeft <= 0 || to.length() <= DRIFT_SPEED + 0.3) {
                discard();
                return;
            }
            setPos(position().add(to.scale(DRIFT_SPEED / to.length())));
            AirVfx.keepAlive(vfx, look(), tickCount);
            return;
        }
        if (mode == Mode.TRAVELLING && speed > 0) travel(level);
        ServerPlayer owner = owner();
        Vec3 base = position();
        AABB box = new AABB(base.x - radius, base.y - 0.5, base.z - radius, base.x + radius, base.y + height, base.z + radius);
        for (Entity e : level.getEntities(this, box,
                e -> e.isAlive() && !e.isSpectator() && !(e instanceof BendingConstruct) && !isOwner(e))) {
            Vec3 at = e.position();
            if (Math.hypot(at.x - base.x, at.z - base.z) > radius) continue;
            if (e instanceof Projectile) {
                AirForce.deflect(owner, e, new Vec3(base.x, at.y, base.z)); // thrown outward
                continue;
            }
            double lift = mode == Mode.STATIC ? (at.y < base.y + height * 0.6 ? 0.08 : -0.02) : (at.y < base.y + height ? 0.12 : 0.0);
            TargetingMath.Vec swirl = PushMath.swirl(new TargetingMath.Vec(base.x, base.y, base.z), new TargetingMath.Vec(at.x, at.y, at.z),
                    mode == Mode.STATIC ? 0.25 : 0.35, radius * 0.6, mode == Mode.STATIC ? 0.12 : 0.05, lift);
            Vec3 target = e.getDeltaMovement().scale(0.5).add(swirl.x(), swirl.y(), swirl.z());
            AirForce.push(owner, e, target.subtract(e.getDeltaMovement()), AirLinks.Hit.SPIRAL);
            if (mode == Mode.STATIC && e instanceof LivingEntity l && tickCount % 20 == 0 && AirForce.mayAffect(owner, l)) {
                l.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 60, 0)); // traps and disorients (spec)
            }
        }
        if (owner != null && tickCount % 10 == 0 && !edits.exhausted()) {
            BlockPos foot = BlockPos.containing(base.x, base.y + 0.01, base.z); // the column's foot (area, not a ray seed)
            for (BlockPos q : BlockPos.betweenClosed(foot.offset(-1, 0, -1), foot.offset(1, 0, 1))) {
                AirWorldEdit.extinguish(level, owner, q.immutable(), Direction.UP, edits);
                AirWorldEdit.scatterSnow(level, owner, q.immutable(), Direction.UP, edits);
            }
        }
        if (tickCount % LOOP_PERIOD == 1) {
            ResourceLocation id = abilityId();
            if (id != null) AirLinks.playCue(level, base, id.toString(), AirLinks.familyOf(id.toString()), AirLinks.Phase.LOOP);
        }
        AirVfx.keepAlive(vfx, look(), tickCount);
    }

    /** Glide along the ground: climb one block, follow the ground down, stop at a wall. */
    private void travel(ServerLevel level) {
        Vec3 next = position().add(heading.scale(speed));
        BlockPos feet = BlockPos.containing(next.x, next.y + 0.01, next.z);
        if (!level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()) {
            BlockPos up = feet.above();
            if (!level.getBlockState(up).getCollisionShape(level, up).isEmpty()) return;
            next = next.add(0, 1, 0);
        } else {
            BlockPos below = feet.below();
            if (level.getBlockState(below).getCollisionShape(level, below).isEmpty()) next = next.add(0, -0.5, 0);
        }
        setPos(next);
    }

    @Override
    protected void onExpire() {
        if (vfx != null) vfx.stop();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (vfx != null) vfx.stop();
        super.remove(reason);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Mode", mode.name());
        tag.putDouble("HX", heading.x);
        tag.putDouble("HZ", heading.z);
        tag.putDouble("Speed", speed);
        tag.putFloat("Radius", radius);
        tag.putFloat("Height", height);
        tag.putFloat("Power", power);
        tag.putBoolean("Born", born);
        tag.putInt("Edits", edits.spent()); // a chunk reload must not refill the budget
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        try {
            mode = Mode.valueOf(tag.getString("Mode"));
        } catch (IllegalArgumentException e) {
            mode = Mode.STATIC;
        }
        Vec3 h = new Vec3(tag.getDouble("HX"), 0, tag.getDouble("HZ"));
        heading = Double.isFinite(h.lengthSqr()) && h.lengthSqr() > 1e-6 ? h.normalize() : Vec3.ZERO;
        speed = Math.max(0, Math.min(1.5, tag.getDouble("Speed")));
        radius = Math.max(0.5f, Math.min(MAX_RADIUS, tag.getFloat("Radius")));
        height = Math.max(1f, Math.min(MAX_HEIGHT, tag.getFloat("Height")));
        power = Float.isFinite(tag.getFloat("Power")) ? tag.getFloat("Power") : 0f;
        born = tag.getBoolean("Born");
        for (int i = Math.min(tag.getInt("Edits"), EDIT_BUDGET); i > 0; i--) edits.take();
        vfx = null;
    }
}
