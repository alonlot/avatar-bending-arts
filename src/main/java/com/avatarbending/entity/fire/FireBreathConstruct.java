package com.avatarbending.entity.fire;

import com.avatarbending.ability.VfxHandle;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.fire.FireBreathCurve;
import com.avatarbending.ability.fire.FireBreathGeometry;
import com.avatarbending.ability.fire.FireBreathMode;
import com.avatarbending.ability.fire.FireBreathVfx;
import com.avatarbending.ability.fire.FireStreamCurve;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.FireWorldEdit;
import com.avatarbending.primitive.TargetingMath;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.registry.FireEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Fire Breathing's flame, wall and smoke - canon "fire breathing / wall of fiery breath /
 * smokescreen" (Fire spec, ability 11, Master tier): deep inhale, held beat, explosive exhale with
 * the head driving forward, zero arm motion. One {@link BendingConstruct} with a
 * {@link FireBreathMode}; it lives only a few ticks and sits at the caster's EYE (the flame's apex
 * is the mouth a little ahead of and below it, {@link FireBreathGeometry#mouth}).
 *
 * <p><b>CONE</b> ({@code FireBreathing}, L): follows the caster's head for
 * {@link FireBreathCurve#CONE_LIFE_TICKS} ticks. The flame front advances over
 * {@link FireBreathCurve#FRONT_TICKS} ticks to the full length and stops at the first solid block on
 * the axis ({@link FireBreathCurve#reach}). Every tick, every creature whose box touches the cone
 * ({@link FireBreathGeometry#touchesCone}) AND that the caster's eye can see (a collider clip, so
 * cover stops the flame for that creature) is hurt ONCE over the breath's whole life
 * ({@link #damageOnce}: a refused hit still uses that creature's one hit). Only a hit that LANDED
 * sets the creature alight ({@link FireBreathCurve#IGNITE_SECONDS}) - PvP-off, a claim mod, Fire
 * Resistance or a fire-immune mob refuse it and nothing more happens. The owner, what the owner
 * rides, spectators, the dead and other constructs are never touched.
 *
 * <p><b>WALL</b> ({@code FireBreathingWall}, R): the same flame, wider, longer and held
 * {@link FireBreathCurve#WALL_LIFE_TICKS} ticks, but FIXED where it was breathed (labelled
 * deviation: the plan's wall kept following the head; a wall is something you breathe and then
 * stand behind). It also lights a line of fire on the ground along its length once its front has
 * arrived.
 *
 * <p><b>SMOKE</b> ({@code FireBreathingSmoke}, shift): no damage, no fire. A cloud
 * {@link FireBreathCurve#SMOKE_RADIUS} blocks wide, {@link FireBreathCurve#SMOKE_FORWARD} ahead of
 * the caster and fixed there (labelled deviation: the plan centred it on the caster's eye and moved
 * it with them), blinds the HOSTILE creatures in it that the cloud's centre can see - monsters
 * ({@link Enemy}), a mob that is currently after the caster, and a player the caster is allowed to
 * fight ({@code canHarmPlayer}: PvP and team rules) - and makes a mob that was targeting the caster
 * lose that target. Applied on the first tick and every {@link FireBreathCurve#SMOKE_REFRESH_TICKS}
 * ticks while they stay.
 *
 * <p><b>Blocks.</b> Only through {@link FireWorldEdit#ignite} (vetoable, never a block entity, no
 * drops, spawn protection and the border respected) under one {@link BlockEditBudget} per breath
 * ({@link FireBreathMode#blockCap}): where the flame ends on a block it lights the spot in front of
 * the hit face ({@code hit.getBlockPos().relative(hit.getDirection())}, the REAL face, never
 * {@code BlockPos.containing}); the wall's ground fires report the face they actually rest on and
 * are skipped when the caster's eye cannot see them (cover). The budget is not saved: a breath
 * reloaded from a chunk gets a fresh one.
 *
 * <p><b>Rules followed.</b> Damage is {@code FireDamage.source(level, this, owner)}, its amount
 * fixed at cast through {@code FireDamage.scale}. If the owner is gone (offline, dead, a spectator,
 * another dimension) the breath does nothing and ends: damage with no causing entity would sail past
 * PvP-off and claim protection.
 *
 * <p><b>Visuals</b> go through the construct emitter only (R-C): one ANCHORED sustained effect
 * started on the first tick and re-sent while the breath follows the head or its front is still
 * advancing ({@link FireBreathCurve#redrawsOn}); stopped on EVERY way out ({@link #remove}: expiry,
 * owner gone, a kill command, a discard) so a stuck effect can never outlive its breath.
 */
public class FireBreathConstruct extends BendingConstruct {

    /** Largest cone radius a save may carry (a decoder-style bound). */
    private static final double MAX_RADIUS = 4.0;

    /** null = never configured, or a corrupt save: the breath discards itself on its first tick. */
    @Nullable private FireBreathMode mode;
    private double endRadius = FireBreathCurve.CONE_BASE_RADIUS;
    private float damage;
    private VfxRamp ramp = VfxRamp.FIRE;
    private float power;
    private Vec3 axis = new Vec3(0, 0, 1);
    private int age;
    private boolean lineLit;
    @Nullable private transient BlockEditBudget budget;
    @Nullable private VfxHandle fx;

    public FireBreathConstruct(EntityType<? extends FireBreathConstruct> type, Level level) {
        super(type, level);
    }

    /**
     * Spawns a breath at the owner's eye, aimed along their look.
     *
     * @param charge       0-1 held charge (widens the CONE; ignored by the other modes)
     * @param scaledDamage fire damage per creature, already through {@code FireDamage.scale}
     *                     (ignored by SMOKE, which never hurts)
     */
    public static FireBreathConstruct breathe(ServerPlayer owner, ResourceLocation abilityId, FireBreathMode mode,
                                              float charge, float scaledDamage, VfxRamp ramp) {
        if (!(scaledDamage >= 0f) || !Float.isFinite(scaledDamage)) {
            throw new IllegalArgumentException("damage " + scaledDamage);
        }
        float c = Float.isNaN(charge) ? 0f : Math.max(0f, Math.min(1f, charge));
        Vec3 look = owner.getLookAngle().normalize();
        return BendingConstruct.spawn(owner.serverLevel(), FireEntities.FIRE_BREATH.get(), owner, abilityId,
                owner.getEyePosition(), mode.lifeTicks(), e -> {
                    e.mode = mode;
                    e.endRadius = switch (mode) {
                        case CONE -> FireBreathCurve.coneRadius(c);
                        case WALL -> FireBreathCurve.WALL_RADIUS;
                        case SMOKE -> 0.0;
                    };
                    e.damage = mode.damages() ? scaledDamage : 0f;
                    e.ramp = ramp;
                    e.power = c;
                    e.axis = look;
                });
    }

    // ---- read-only state for GameTests -------------------------------------------------------

    @Nullable public FireBreathMode mode() { return mode; }
    public int age() { return age; }
    public float damage() { return damage; }
    public double endRadius() { return endRadius; }
    public Vec3 axis() { return axis; }
    /** Whether the sustained effect has been started and not yet stopped. */
    public boolean effectRunning() { return fx != null && !fx.isStopped(); }
    /** Whether the effect was ever started (it is stopped on removal, so this outlives it). */
    public boolean effectStarted() { return fx != null; }

    // ---- the tick ------------------------------------------------------------------------------

    @Override
    protected void constructTick() {
        if (mode == null || !(level() instanceof ServerLevel level)) {
            discard();
            return;
        }
        ServerPlayer owner = owner();
        if (owner == null || !owner.isAlive() || owner.isSpectator() || owner.level() != level) {
            // No attacker, no breath: damage with no causing entity would bypass PvP-off and claim
            // protection (and a dead or spectating caster cannot breathe anyway).
            discard(); // remove() stops the effect
            return;
        }
        age++;
        if (mode.followsHead()) {
            setPos(owner.getEyePosition());
            axis = owner.getLookAngle().normalize();
        }
        Vec3 origin = position();

        if (mode == FireBreathMode.SMOKE) {
            smokeTick(level, owner, origin);
            return;
        }

        // The flame is measured from the MOUTH (a little ahead of the eye), the cover ray starts at the
        // EYE like every aim in this mod: a wall nearer than the mouth leaves no flame at all.
        double length = mode.length();
        Vec3 mouth = mouthOf(origin);
        double mouthAhead = mouth.subtract(origin).dot(axis);
        BlockHitResult wall = level.clip(new ClipContext(origin, mouth.add(axis.scale(length)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        boolean hitWall = wall.getType() == HitResult.Type.BLOCK;
        double wallDistance = hitWall ? Math.max(0.0, wall.getLocation().distanceTo(origin) - mouthAhead) : -1.0;
        double reach = FireBreathCurve.reach(length, age, wallDistance);

        strike(level, owner, origin, mouth, reach, length);
        igniteBlocks(level, owner, origin, mouth, wall, hitWall, wallDistance, reach, length);

        if (mode == FireBreathMode.WALL && lifeTicks() % 10 == 0) {
            level.playSound(null, origin.x, origin.y, origin.z, SoundEvents.FIRE_AMBIENT, SoundSource.PLAYERS, 0.8f, 0.9f);
        }
        if (fx == null || FireBreathCurve.redrawsOn(mode.followsHead(), age)) {
            send(FireBreathVfx.flame(mode, mouth.subtract(origin), axis, reach, length, endRadius, ramp, power));
        }
    }

    private Vec3 mouthOf(Vec3 origin) {
        double[] m = FireBreathGeometry.mouth(new double[] {origin.x, origin.y, origin.z},
                new double[] {axis.x, axis.y, axis.z});
        return new Vec3(m[0], m[1], m[2]);
    }

    /** Starts the anchored effect on the first call, updates it after: the one place a spec leaves. */
    private void send(VfxSpec spec) {
        if (fx == null) fx = vfx().startAnchored(spec);
        else fx.update(spec);
    }

    // ---- the flame's hits ------------------------------------------------------------------------

    private void strike(ServerLevel level, ServerPlayer owner, Vec3 origin, Vec3 mouth, double reach, double length) {
        if (!(reach > 0.0)) return;
        double[] apex = {mouth.x, mouth.y, mouth.z};
        double[] dir = {axis.x, axis.y, axis.z};
        AABB search = new AABB(mouth, mouth.add(axis.scale(reach))).inflate(endRadius + 0.5);

        Map<Entity, Entity> found = new LinkedHashMap<>(); // creature -> the part of it that is in the flame
        for (Entity candidate : level.getEntities(this, search, this::canHit)) {
            AABB box = candidate.getBoundingBox();
            if (!FireBreathGeometry.touchesCone(apex, dir, reach, length, FireBreathCurve.MOUTH_RADIUS, endRadius,
                    box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ)) {
                continue;
            }
            Entity root = resolve(candidate);
            if (!canSee(level, owner, origin, root)) continue; // cover stops the flame
            found.putIfAbsent(root, candidate);
        }
        if (found.isEmpty()) return;

        List<Map.Entry<Entity, Entity>> ordered = new ArrayList<>(found.entrySet());
        ordered.sort(Comparator.comparingDouble(e -> e.getKey().getBoundingBox().getCenter().distanceToSqr(mouth)));
        DamageSource source = FireDamage.source(level, this, owner);
        for (Map.Entry<Entity, Entity> hit : ordered) {
            LivingEntity creature = (LivingEntity) hit.getKey();
            // Only a hit that LANDED ignites: a refused hit (PvP off, a claim mod, Fire Resistance, a
            // fire-immune mob), or a creature already hit by this breath, gets nothing more.
            if (damageOnce(creature, hit.getValue(), damage, source)) {
                creature.setSecondsOnFire(FireBreathCurve.IGNITE_SECONDS);
            }
        }
    }

    /** The creature a candidate belongs to: itself, or for a multi-part creature's part the whole creature. */
    private static Entity resolve(Entity candidate) {
        return candidate instanceof PartEntity<?> part ? part.getParent() : candidate;
    }

    /**
     * Whether the flame may touch {@code candidate}: a living creature (judged, for an Ender Dragon
     * part, by the creature it belongs to) that is alive, not a spectator, not the owner, not
     * something the owner rides or shares a vehicle with, not another construct, and pickable.
     */
    private boolean canHit(Entity candidate) {
        Entity root = resolve(candidate);
        if (!(root instanceof LivingEntity) || root instanceof BendingConstruct) return false;
        if (!root.isAlive() || root.isSpectator() || isOwner(root)) return false;
        if (!(candidate instanceof PartEntity<?>) && !candidate.isPickable()) return false;
        ServerPlayer owner = owner();
        return owner == null || !sharesVehicle(owner, root);
    }

    private static boolean sharesVehicle(ServerPlayer owner, Entity other) {
        return other == owner.getRootVehicle() || owner.isPassengerOfSameVehicle(other);
    }

    /** Whether {@code from} can see the creature: a collider clip to its centre or to its own eyes. */
    private static boolean canSee(ServerLevel level, ServerPlayer owner, Vec3 from, Entity target) {
        return clear(level, owner, from, target.getBoundingBox().getCenter())
                || (target instanceof LivingEntity living && clear(level, owner, from, living.getEyePosition()));
    }

    private static boolean clear(ServerLevel level, ServerPlayer owner, Vec3 from, Vec3 to) {
        BlockHitResult hit = level.clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        return hit.getType() == HitResult.Type.MISS;
    }

    // ---- the flame's fire --------------------------------------------------------------------------

    /**
     * Lights the spot the flame ends on (once its front has arrived at the wall) and, for the wall,
     * a line of fire on the ground along its length. Everything goes through {@link FireWorldEdit}
     * under the breath's one budget; a position that cannot burn costs nothing.
     */
    private void igniteBlocks(ServerLevel level, ServerPlayer owner, Vec3 origin, Vec3 mouth, BlockHitResult wall,
                              boolean hitWall, double wallDistance, double reach, double length) {
        if (mode == null || mode.blockCap() <= 0) return;
        if (budget == null) budget = new BlockEditBudget(mode.blockCap());
        if (budget.exhausted()) return;

        // The front has arrived exactly when the reach equals the wall distance (reach is capped by it).
        if (hitWall && reach >= wallDistance - 1e-6) {
            Direction face = wall.getDirection();
            FireWorldEdit.ignite(level, owner, wall.getBlockPos().relative(face), face, budget);
        }
        if (mode == FireBreathMode.WALL && !lineLit && age >= FireBreathCurve.FRONT_TICKS) {
            lineLit = true;
            double end = hitWall ? Math.min(length, wallDistance) : length;
            for (double d : FireStreamCurve.igniteDistances(end, FireBreathCurve.WALL_FIRE_SPACING)) {
                if (budget.exhausted()) return;
                Vec3 point = mouth.add(axis.scale(d));
                BlockPos spot = groundSpot(level, BlockPos.containing(point));
                if (spot == null) continue;
                if (!clear(level, owner, origin, Vec3.atCenterOf(spot))) continue; // behind cover
                FireWorldEdit.ignite(level, owner, spot, FireProjectileConstruct.supportFace(level, spot, Direction.UP), budget);
            }
        }
    }

    /**
     * The air block resting on the ground at or below {@code at} (up to four blocks down): null if
     * {@code at} is not air (a block in the way) or there is no ground within reach. These positions
     * are points ON the axis, not derived from a hit, so {@code BlockPos.containing} is correct.
     */
    @Nullable
    private static BlockPos groundSpot(ServerLevel level, BlockPos at) {
        BlockPos pos = at;
        for (int i = 0; i <= 4; i++) {
            if (!level.hasChunkAt(pos) || level.isOutsideBuildHeight(pos)) return null;
            if (!level.getBlockState(pos).isAir()) return null;
            if (!level.getBlockState(pos.below()).isAir()) return pos;
            pos = pos.below();
        }
        return null;
    }

    // ---- the smokescreen ----------------------------------------------------------------------------

    private void smokeTick(ServerLevel level, ServerPlayer owner, Vec3 origin) {
        boolean refresh = FireBreathCurve.smokeRefreshes(age);
        if (!refresh && fx != null && !FireBreathCurve.redrawsOn(false, age)) return;
        Vec3 centre = cloudCentre(level, owner, origin);
        if (refresh) blind(level, owner, centre);
        if (fx == null || FireBreathCurve.redrawsOn(false, age)) {
            send(FireBreathVfx.cloud(centre.subtract(origin), FireBreathCurve.SMOKE_RADIUS));
        }
    }

    /** The cloud's centre: ahead of the caster's eye, pulled back from a wall it is breathed against. */
    private Vec3 cloudCentre(ServerLevel level, ServerPlayer owner, Vec3 origin) {
        double probe = FireBreathCurve.SMOKE_FORWARD + FireBreathCurve.SMOKE_WALL_MARGIN + 0.2;
        BlockHitResult wall = level.clip(new ClipContext(origin, origin.add(axis.scale(probe)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        double distance = wall.getType() == HitResult.Type.BLOCK ? wall.getLocation().distanceTo(origin) : -1.0;
        return origin.add(axis.scale(FireBreathCurve.smokeOffset(distance)));
    }

    private void blind(ServerLevel level, ServerPlayer owner, Vec3 centre) {
        double r = FireBreathCurve.SMOKE_RADIUS;
        AABB area = new AABB(centre, centre).inflate(r);
        TargetingMath.Vec c = new TargetingMath.Vec(centre.x, centre.y, centre.z);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                e -> e.isAlive() && !e.isSpectator() && !isOwner(e) && !sharesVehicle(owner, e) && isHostile(owner, e))) {
            AABB box = target.getBoundingBox();
            if (!TargetingMath.boxInSphere(c, r, box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ)) continue;
            if (!canSee(level, owner, centre, target)) continue; // smoke does not pass through walls
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, FireBreathCurve.SMOKE_BLIND_TICKS, 0, false, false), owner);
            if (target instanceof Mob mob && isAfter(mob, owner)) mob.setTarget(null);
        }
    }

    /**
     * "Hostile" to {@code owner}: a monster ({@link Enemy}), any mob that is currently after the
     * caster, or a player the caster may fight (PvP and team rules, {@code canHarmPlayer}). A cow, a
     * villager or a friendly player is not blinded: the smokescreen hides a retreat, it does not grief.
     */
    /** Whether {@code mob} is currently targeting {@code owner} (by identity, falling back to UUID). */
    private static boolean isAfter(Mob mob, ServerPlayer owner) {
        LivingEntity t = mob.getTarget();
        return t != null && (t == owner || t.getUUID().equals(owner.getUUID()));
    }

    private static boolean isHostile(ServerPlayer owner, LivingEntity target) {
        if (target instanceof Enemy) return true;
        if (target instanceof Mob mob) return isAfter(mob, owner);
        if (target instanceof ServerPlayer other) return owner.canHarmPlayer(other);
        return false;
    }

    // ---- ending ------------------------------------------------------------------------------------

    /** Stops the drawn effect while this entity still has viewers; idempotent. */
    private void stopEffect() {
        if (fx != null) fx.stop();
    }

    @Override
    protected void onExpire() {
        stopEffect();
    }

    /**
     * Every way out of the world - expiry, owner gone, an unconfigured breath, {@code /kill}, a
     * discard - ends the sustained effect first (the entity must still have viewers for the STOP to
     * reach them). Without this a breath removed by anything other than its own expiry would leave
     * its flame running on every client until the client's 10 second lease ran out.
     */
    @Override
    public void remove(RemovalReason reason) {
        stopEffect();
        super.remove(reason);
    }

    // ---- save / load ---------------------------------------------------------------------------------

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (mode == null) return;
        tag.putString("Mode", mode.name());
        tag.putDouble("EndRadius", endRadius);
        tag.putFloat("Damage", damage);
        tag.putString("Ramp", ramp.name());
        tag.putFloat("Power", power);
        tag.putInt("Age", age);
        tag.putBoolean("LineLit", lineLit);
        tag.putDouble("AxisX", axis.x);
        tag.putDouble("AxisY", axis.y);
        tag.putDouble("AxisZ", axis.z);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.fx = null;      // a reloaded breath restarts its effect on its next tick
        this.budget = null;  // and gets a fresh block budget
        this.mode = null;    // until every field below has read cleanly
        FireBreathMode read = FireBreathMode.byName(tag.getString("Mode"));
        if (read == null) return;
        double radius = tag.getDouble("EndRadius");
        float d = tag.getFloat("Damage");
        Vec3 aim = new Vec3(tag.getDouble("AxisX"), tag.getDouble("AxisY"), tag.getDouble("AxisZ"));
        if (!(radius >= 0.0 && radius <= MAX_RADIUS) || !(d >= 0f && Float.isFinite(d))) return;
        if (!Double.isFinite(aim.x) || !Double.isFinite(aim.y) || !Double.isFinite(aim.z) || aim.lengthSqr() < 1e-9) return;
        try {
            this.ramp = VfxRamp.valueOf(tag.getString("Ramp"));
        } catch (IllegalArgumentException e) {
            this.ramp = VfxRamp.FIRE;
        }
        float p = tag.getFloat("Power");
        this.power = Float.isNaN(p) ? 0f : Math.max(0f, Math.min(1f, p));
        this.endRadius = radius;
        this.damage = d;
        this.axis = aim.normalize();
        this.age = Math.max(0, tag.getInt("Age"));
        this.lineLit = tag.getBoolean("LineLit");
        this.mode = read;
    }
}
