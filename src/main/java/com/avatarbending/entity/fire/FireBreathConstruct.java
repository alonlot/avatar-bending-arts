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
import com.avatarbending.sound.FireCues;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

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
 * ({@link #damageOnce}: a hit refused by PvP-off or a claim still uses that creature's one hit,
 * but a creature still in the first half of its damage immunity frames is skipped until the hit can
 * land, {@link FireBreathCurve#canLandHit}). Only a hit that LANDED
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
 * it with them). The cloud is the visual (the spec says only "obscuring smoke"); the mechanics added
 * to it are small and real. Every {@link FireBreathCurve#SMOKE_SCAN_TICKS} ticks, for what the cloud's
 * centre can see inside it: a MOB that is after the caster loses that target (and a neutral mob stops
 * being angry at the caster, a mob last hurt by the caster forgets it) - no Blindness is applied to
 * mobs, vanilla mobs ignore it; a PLAYER the caster may harm is blinded once per cast
 * ({@link #mayBlind}: {@code canHarmPlayer}, not creative or invulnerable, not a spectator, and no
 * claim / PvP mod vetoes a zero-damage attack by the caster on them).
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
    /** Players this cloud has already blinded (once each per cast); not saved: a reloaded cloud forgets. */
    private final transient Set<UUID> blinded = new HashSet<>();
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
    public float power() { return power; }
    public VfxRamp ramp() { return ramp; }
    /** Whether the wall has lit its ground line already. */
    public boolean lineLit() { return lineLit; }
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
            FireCues.play(level, origin, "fire_breathing_wall.loop");
        }
        if (fx == null || mode == FireBreathMode.WALL || FireBreathCurve.redrawsOn(mode.followsHead(), age)) {
            send(FireBreathVfx.flame(mode, mouth.subtract(origin), axis, reach, length, endRadius, ramp, power, age));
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
            // In the first half of its damage immunity frames vanilla would swallow the one hit: wait
            // (the creature stays unmarked) so the hit is spent only when it can land. A refusal for any
            // other reason (PvP off, a claim) still consumes it.
            if (!FireBreathCurve.canLandHit(creature.invulnerableTime)) continue;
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

        // The front has arrived exactly when the reach equals the wall distance (reach is capped by it).
        if (hitWall && !budget.exhausted() && reach >= wallDistance - 1e-6) {
            Direction face = wall.getDirection();
            FireWorldEdit.affect(level, owner, wall.getBlockPos(), face, budget); // spec 5.4: ice, snow, foliage, candles
            // The wall of fire places no vanilla fire block (its fire is the construct-owned line below).
            if (mode != FireBreathMode.WALL) {
                FireWorldEdit.ignite(level, owner, wall.getBlockPos().relative(face), face, budget);
            }
        }
        if (mode == FireBreathMode.WALL && !lineLit && age >= FireBreathCurve.FRONT_TICKS) {
            lineLit = true;
            double end = hitWall ? Math.min(length, wallDistance) : length;
            for (double d : FireStreamCurve.igniteDistances(end, FireBreathCurve.WALL_FIRE_SPACING)) {
                Vec3 point = mouth.add(axis.scale(d));
                BlockPos spot = groundSpot(level, BlockPos.containing(point));
                if (spot == null) continue;
                if (!clear(level, owner, origin, Vec3.atCenterOf(spot))) continue; // behind cover
                BlazingRingFlamesConstruct.spawnFlame(owner, abilityId(), Vec3.atBottomCenterOf(spot),
                        damage * FireBreathCurve.WALL_FLAME_DAMAGE_FACTOR, ramp, FireBreathCurve.WALL_FLAME_LIFE_TICKS);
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

    /** Where the cloud last scanned (null before its first tick): what {@link #hides} measures against. */
    @Nullable private Vec3 smokeCentre;

    /**
     * Whether a live smokescreen of {@code target} (a player) hides them from {@code viewer}: the viewer stands
     * in that cloud and can be seen from its centre, the same rule the scan applies. {@code FireBreathingEvents}
     * cancels a target change that would hand such a viewer the caster, so a live target goal cannot take the
     * caster back between two scans.
     */
    public static boolean hides(Mob viewer, LivingEntity target) {
        if (!(target instanceof ServerPlayer caster) || !(viewer.level() instanceof ServerLevel level)) return false;
        double r = FireBreathCurve.SMOKE_RADIUS;
        AABB around = viewer.getBoundingBox().inflate(r + 1);
        for (FireBreathConstruct cloud : level.getEntitiesOfClass(FireBreathConstruct.class, around,
                c -> c.mode == FireBreathMode.SMOKE && !c.isRemoved() && c.smokeCentre != null
                        && caster.getUUID().equals(c.ownerId()))) {
            Vec3 centre = cloud.smokeCentre;
            AABB box = viewer.getBoundingBox();
            if (sharesVehicle(caster, viewer)) continue;
            if (!TargetingMath.boxInSphere(new TargetingMath.Vec(centre.x, centre.y, centre.z), r,
                    box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ)) continue;
            if (canSee(level, caster, centre, viewer)) return true;
        }
        return false;
    }

    private void smokeTick(ServerLevel level, ServerPlayer owner, Vec3 origin) {
        boolean scan = FireBreathCurve.smokeScans(age);
        // The drawn puff is short (the gameplay volume lives on): stop emitting, the last puffs fade out.
        if (age == FireBreathCurve.SMOKE_VISUAL_TICKS && fx != null) fx.stop();
        if (!scan && fx != null && !FireBreathCurve.redrawsOn(false, age)) return;
        Vec3 centre = cloudCentre(level, owner, origin);
        if (scan) smokeCentre = centre;
        if (scan) smokeEffects(level, owner, centre);
        if (fx == null || FireBreathCurve.redrawsOn(false, age)) {
            send(FireBreathVfx.cloud(visualCentre(level, owner, origin, centre).subtract(origin), FireBreathCurve.SMOKE_VISUAL_RADIUS));
        }
    }

    /**
     * Where the smoke is DRAWN: further ahead of the caster than the gameplay volume, towards the target, and
     * low (around the chest, over the ground) so the caster stays readable behind and above it. Never past
     * a wall: the gameplay centre is already pulled back from one, so it only moves on in open air.
     */
    private Vec3 visualCentre(ServerLevel level, ServerPlayer owner, Vec3 origin, Vec3 gameplayCentre) {
        Vec3 want = gameplayCentre.add(axis.scale(FireBreathCurve.SMOKE_VISUAL_AHEAD))
                .add(0, -FireBreathCurve.SMOKE_VISUAL_DROP, 0);
        BlockHitResult wall = level.clip(new ClipContext(gameplayCentre, want,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        return wall.getType() == HitResult.Type.BLOCK ? gameplayCentre : want;
    }

    /** The cloud's centre: ahead of the caster's eye, pulled back from a wall it is breathed against. */
    private Vec3 cloudCentre(ServerLevel level, ServerPlayer owner, Vec3 origin) {
        double probe = FireBreathCurve.SMOKE_FORWARD + FireBreathCurve.SMOKE_WALL_MARGIN + 0.2;
        BlockHitResult wall = level.clip(new ClipContext(origin, origin.add(axis.scale(probe)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        double distance = wall.getType() == HitResult.Type.BLOCK ? wall.getLocation().distanceTo(origin) : -1.0;
        return origin.add(axis.scale(FireBreathCurve.smokeOffset(distance)));
    }

    /**
     * What the cloud really does, to whatever is inside it (a sphere around {@code centre}) and visible
     * from its centre: a mob that is after the owner loses track of them; a player the owner may harm
     * is blinded (once per cast). Nothing else is touched, and no Blindness goes to a mob (vanilla mobs
     * never read it).
     */
    private void smokeEffects(ServerLevel level, ServerPlayer owner, Vec3 centre) {
        double r = FireBreathCurve.SMOKE_RADIUS;
        AABB area = new AABB(centre, centre).inflate(r);
        TargetingMath.Vec c = new TargetingMath.Vec(centre.x, centre.y, centre.z);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                e -> e.isAlive() && !e.isSpectator() && !isOwner(e) && !sharesVehicle(owner, e) && smokeConcerns(owner, e))) {
            AABB box = target.getBoundingBox();
            if (!TargetingMath.boxInSphere(c, r, box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ)) continue;
            if (!canSee(level, owner, centre, target)) continue; // smoke does not pass through walls
            if (target instanceof Mob mob) {
                loseTrackOf(mob, owner);
            } else if (target instanceof ServerPlayer player && !blinded.contains(player.getUUID())
                    && mayBlind(level, owner, player)) {
                blinded.add(player.getUUID());
                player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, FireBreathCurve.SMOKE_BLIND_TICKS, 0, false, false), owner);
            }
        }
    }

    /** The cheap pre-filter: a mob that is after the owner, angry at them or has them as its last attacker (the target veto keeps a hunted mob from holding the owner, but a hurt-by goal would still send it back), and players. */
    private static boolean smokeConcerns(ServerPlayer owner, LivingEntity e) {
        if (e instanceof Mob mob) return isAfter(mob, owner) || isAngryAt(mob, owner) || isSameAs(mob.getLastHurtByMob(), owner);
        return e instanceof ServerPlayer;
    }

    /**
     * Makes {@code mob} lose the owner: drops the target (so it must re-acquire), calms a neutral mob
     * that is angry at the owner (which also forgets who last hurt it), and otherwise forgets the owner
     * as its last attacker (a hurt-by-target goal would send it straight back).
     */
    private static void loseTrackOf(Mob mob, ServerPlayer owner) {
        if (isAfter(mob, owner)) mob.setTarget(null);
        if (mob instanceof NeutralMob angry && isAngryAt(mob, owner)) {
            angry.stopBeingAngry();
        } else if (isSameAs(mob.getLastHurtByMob(), owner)) {
            mob.setLastHurtByMob(null);
        }
    }

    /**
     * Whether the smokescreen may blind {@code other}: ALL of - the owner may harm them
     * ({@code canHarmPlayer}: the server's PvP flag and team friendly-fire rules), they are not in
     * creative mode, not flagged invulnerable (abilities), not a spectator, and no claim / PvP mod
     * vetoes an attack by the owner on them. The veto probe posts Forge's {@code LivingAttackEvent} for
     * a zero-damage {@code FireDamage} hit exactly as {@code Player.hurt} does:
     * {@code ForgeHooks.onPlayerAttack} (47.4.23) returns true when the event was NOT cancelled.
     * ({@code ForgeHooks.onLivingAttack} must not be used here: it returns true for any {@code Player}
     * without posting anything, so it could never see a veto.) The event only carries data; it has no
     * side effect beyond what a listener does.
     */
    private boolean mayBlind(ServerLevel level, ServerPlayer owner, ServerPlayer other) {
        if (other.isSpectator() || other.isCreative() || other.getAbilities().invulnerable) return false;
        if (!owner.canHarmPlayer(other)) return false;
        return ForgeHooks.onPlayerAttack(other, FireDamage.source(level, this, owner), 0f);
    }

    /** Whether {@code mob} is currently targeting {@code owner} (by identity, falling back to UUID). */
    private static boolean isAfter(Mob mob, ServerPlayer owner) {
        return isSameAs(mob.getTarget(), owner);
    }

    /** Whether a neutral mob's persistent anger is aimed at {@code owner}. */
    private static boolean isAngryAt(Mob mob, ServerPlayer owner) {
        return mob instanceof NeutralMob angry && owner.getUUID().equals(angry.getPersistentAngerTarget());
    }

    private static boolean isSameAs(@Nullable LivingEntity entity, ServerPlayer owner) {
        return entity != null && (entity == owner || entity.getUUID().equals(owner.getUUID()));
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
