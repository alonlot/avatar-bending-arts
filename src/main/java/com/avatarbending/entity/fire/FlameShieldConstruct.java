package com.avatarbending.entity.fire;

import com.avatarbending.ability.VfxHandle;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.fire.BlazingRingMath;
import com.avatarbending.ability.fire.FireRedirectMath;
import com.avatarbending.ability.fire.FlameShieldMath;
import com.avatarbending.core.fire.FireRedirect;
import com.avatarbending.ability.fire.FlameShieldVfx;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.core.sound.Beat;
import com.avatarbending.core.sound.FireCueTable;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.registry.FireEntities;
import com.avatarbending.sound.FireCues;
import com.avatarbending.sound.LoopingSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Flame Shield's one entity (Fire spec ability 8; canon "flame shield / wall of flames /
 * disappearing fire", Jeong Jeong). A single {@link BendingConstruct} covers the three shapes of
 * the family through a {@link Mode}, because they are the same hazard positioned and tracked
 * differently: {@link Mode#DEFLECT} (the family root's held disc), {@link Mode#WALL} (the modifier
 * variant's placed slab) and {@link Mode#SPHERE} (the Master shift variant's ball round the
 * caster). The shape's numbers and geometry are in {@link FlameShieldMath} (pure, unit tested).
 *
 * <h2>What a shield does every tick</h2>
 * <ol>
 *   <li><b>Follows</b> (DEFLECT and SPHERE only): moves to the caster - the disc to
 *       {@link FlameShieldMath#DEFLECT_DISTANCE} blocks along their look vector from the eye, the
 *       sphere to their middle. If the caster is gone (offline, dead, another world) the shield
 *       ends. A WALL never moves, but it too ends when its owner is offline: damage with no causing
 *       player would sail past PvP-off, teams and claim protections, so an ownerless shield of any
 *       shape fizzles out instead of going on as an anonymous hazard (as the Blazing Ring does).</li>
 *   <li><b>Intercepts projectiles</b> (see below).</li>
 *   <li><b>Burns what touches it</b>: every living creature whose box touches the shape is hurt
 *       ONCE over the shield's whole life ({@code damageOnce}) with {@code FireDamage.source(level,
 *       shield, owner)}; only if the hit LANDED (milestone review M1) is it thrown outward (DEFLECT,
 *       SPHERE: "a circular parry outward") and set alight (WALL, SPHERE). The owner and what the
 *       owner is riding are never hurt. Damage is scaled once at cast time and saved with the
 *       shield.</li>
 * </ol>
 *
 * <h2>Projectile interaction (decision, labelled: the plan's "full projectile-intercept system"
 * is built here, server-side and bounded)</h2>
 * Each tick the shield looks at projectiles near it and tests each one's NEXT STEP (the segment
 * from its position along its velocity; swept, so a fast fireball cannot jump over the slab - see
 * {@link FlameShieldMath#segmentHitsDisc}). Testing the next step rather than the previous one makes
 * the result independent of whether the shield or the projectile ticks first in a given tick (a
 * projectile that is about to cross the shield is stopped one tick before it does). A one-sided
 * shape (disc, sphere) only stops a projectile flying INTO it ({@link
 * FlameShieldMath#approachesOutward}); the wall stops both sides. What happens depends on what it is:
 * <ul>
 *   <li><b>Absorbed</b> (swallowed by the flame, no explosion, no damage): every fire-bending
 *       projectile of ANOTHER bender ({@link FireProjectileConstruct}: Fire Fists' fireball, Fireball
 *       Barrage, Fire Stream's tracking missile, Fire Blade's disc) and every vanilla
 *       {@link AbstractHurtingProjectile} (ghast and blaze fireballs, wither skulls, dragon
 *       fireballs) and {@link ShulkerBullet}. Fire into fire: the shield eats it. The ONE exception
 *       is {@link LightningBoltConstruct} (Lightning, the Master ultimate): the bolt passes through a
 *       shield untouched - see {@link #absorbsConstruct}. A swallowed fireball is NOT sent
 *       back at the attacker - that "catch incoming fire and send it back" is the Master gate's
 *       flame redirection, which is another feature and is deliberately not reproduced here.</li>
 *   <li><b>Deflected</b> (knocked away): every other vanilla {@link Projectile} - arrows, tridents,
 *       snowballs, potions, llama spit, fireworks. Its velocity is mirrored about the shield's face
 *       and scaled by {@link FlameShieldMath#REFLECT_SPEED_KEEP}; its owner is left alone (no kill
 *       credit changes hands) and a deflected projectile is flying away so it is not deflected twice.</li>
 *   <li><b>Never touched</b>: the shield owner's OWN projectiles (a bender fires out through their
 *       own shield), fishing hooks, and anything resting (an arrow in a wall).</li>
 * </ul>
 * At most {@link FlameShieldMath#MAX_INTERCEPTS_PER_TICK} projectiles are handled per shield per
 * tick. A fire-bending projectile of another bender is absorbed regardless of teams (no friendly
 * fire logic exists in this mod).
 *
 * <h2>Visuals</h2>
 * Through the VfxSpec seam only: one anchored sustained effect started on the first tick (the
 * disc's is re-sent when the caster turns far enough to matter) and stopped when the shield ends,
 * plus a one-shot flare at every interception. The entity renderer is a no-op.
 *
 * <p>Spawn through {@link #spawnShield}. Deviations from the plan's draft (labelled): the plan
 * ticked a particle ring through {@code level.sendParticles}, damaged without a damage source,
 * ignited blindly and had no projectile interaction; the plan's wall was three overlapping
 * entities, here it is one oriented slab with an exact box test.
 */
public class FlameShieldConstruct extends BendingConstruct {

    public enum Mode { DEFLECT, WALL, SPHERE }

    /** The disc's axis is re-sent to viewers once it has turned by more than this (cosine). */
    private static final double RESEND_COS = Math.cos(Math.toRadians(8.0));

    private Mode mode = Mode.WALL;
    /** Damage per hit, already scaled; negative = never configured (a corrupt save): ends itself. */
    private float damage = -1f;
    private VfxRamp ramp = VfxRamp.FIRE;
    /** The wall's horizontal unit normal (the way the caster faced); unused by the other shapes. */
    private double normalX, normalZ = 1.0;
    /** The disc's current axis (outward unit vector); recomputed every tick, never saved. */
    private Vec3 axis = new Vec3(0, 0, 1);
    @Nullable private Vec3 sentAxis;
    @Nullable private VfxHandle effect;
    /** True once the sustained loop sound was started (transient: a reloaded shield starts it again). */
    private boolean loopStarted;
    /** Ticks to wait before retrying a refused loop start (table full): retries are 20 ticks apart, not every tick. */
    private int loopRetryCooldown;
    private static final int LOOP_RETRY_TICKS = 20;

    public FlameShieldConstruct(EntityType<? extends FlameShieldConstruct> type, Level level) {
        super(type, level);
    }

    /**
     * Spawns a shield for {@code owner}.
     *
     * @param pos the DEFLECT disc's centre / the WALL's foot (middle of its bottom edge) / the
     *            SPHERE's centre
     * @param wallNormalX {@code (x, z)} the WALL's horizontal unit normal; ignored by the others
     */
    public static FlameShieldConstruct spawnShield(ServerPlayer owner, ResourceLocation abilityId, Mode mode,
                                                   Vec3 pos, int lifeTicks, float scaledDamage, VfxRamp ramp,
                                                   double wallNormalX, double wallNormalZ) {
        if (!(scaledDamage >= 0f) || !Float.isFinite(scaledDamage)) {
            throw new IllegalArgumentException("damage " + scaledDamage);
        }
        return BendingConstruct.spawn(owner.serverLevel(), FireEntities.FLAME_SHIELD_CONSTRUCT.get(), owner,
                abilityId, pos, lifeTicks, e -> {
                    e.mode = mode;
                    e.damage = scaledDamage;
                    e.ramp = ramp;
                    double len = Math.sqrt(wallNormalX * wallNormalX + wallNormalZ * wallNormalZ);
                    if (len > 1e-6 && Double.isFinite(len)) {
                        e.normalX = wallNormalX / len;
                        e.normalZ = wallNormalZ / len;
                    }
                });
    }

    public Mode mode() { return mode; }

    /** The damage each creature touching the shield takes, once. */
    public float damage() { return damage; }

    public VfxRamp ramp() { return ramp; }

    // ------------------------------------------------------------------------------------------

    @Override
    protected void constructTick() {
        if (damage < 0f || !(level() instanceof ServerLevel level)) {
            discard();
            return;
        }
        ServerPlayer owner = owner();
        if (owner == null) {
            end(); // no attacker, no hazard: every shape (a wall included) ends with its owner offline
            return;
        }
        if (mode != Mode.WALL) {
            if (!owner.isAlive() || owner.level() != level) {
                end(); // a held shield means nothing without the caster holding it
                return;
            }
            follow(owner);
        }
        updateEffect();
        sustainSound(level);
        intercept(level, owner);
        burn(level, owner);
    }

    /**
     * The shield's sustained sound: a loop cue (the generated crackle of the held shield and the sphere) is
     * started once, on the first tick, and follows this construct until it is gone; a variant whose sustain is
     * a plain vanilla cue (the wall of fire) is pulsed every 20 ticks as before.
     */
    private void sustainSound(ServerLevel level) {
        String id = abilityId().toString();
        boolean loops = FireCueTable.beatCue(id, Beat.LOOP).filter(FireCueTable::isLoopCue).isPresent();
        if (loops) {
            if (!loopStarted) {
                if (loopRetryCooldown > 0) {
                    loopRetryCooldown--;
                } else {
                    loopStarted = LoopingSounds.startBeat(this, "loop", id, Beat.LOOP, lifeTicks() + 2);
                    if (!loopStarted) loopRetryCooldown = LOOP_RETRY_TICKS; // refused (table full): not every tick
                }
            }
        } else if (lifeTicks() % 20 == 0) {
            FireCues.playBeat(level, position(), id, Beat.LOOP);
        }
    }

    /** Where the held disc hangs: in front of the caster's hands at chest height, along their aim. */
    public static Vec3 deflectCentre(ServerPlayer owner) {
        return owner.getEyePosition().add(owner.getLookAngle().scale(FlameShieldMath.DEFLECT_DISTANCE))
                .subtract(0, FlameShieldMath.DEFLECT_DROP, 0);
    }

    /** Moves a DEFLECT / SPHERE shield to its place on the caster and refreshes the disc's axis. */
    private void follow(ServerPlayer owner) {
        if (mode == Mode.DEFLECT) {
            Vec3 look = owner.getLookAngle();
            axis = look;
            Vec3 c = deflectCentre(owner);
            setPos(c.x, c.y, c.z);
        } else {
            setPos(owner.getX(), owner.getY() + owner.getBbHeight() * 0.5, owner.getZ());
        }
    }

    private VfxSpec spec() {
        return switch (mode) {
            case DEFLECT -> FlameShieldVfx.deflect(axis, ramp);
            case WALL -> FlameShieldVfx.wall(normalX, normalZ, ramp, lifeTicks());
            case SPHERE -> FlameShieldVfx.sphere(ramp);
        };
    }

    /** Starts the sustained effect on the first tick; re-sends the disc when its axis has turned. */
    private void updateEffect() {
        if (effect == null) {
            effect = vfx().startAnchored(spec());
            sentAxis = mode == Mode.DEFLECT ? axis : null;
        } else if (mode == Mode.WALL && lifeTicks() <= FlameShieldVfx.WALL_GROW_TICKS && lifeTicks() % 2 == 0) {
            effect.update(spec()); // the visible sheet grows from the floor; the hit volume is full from the start
        } else if (mode == Mode.DEFLECT && sentAxis != null && axis.dot(sentAxis) < RESEND_COS) {
            effect.update(spec());
            sentAxis = axis;
        }
    }

    // ---- projectiles -------------------------------------------------------------------------

    private double extent() {
        return switch (mode) {
            case DEFLECT -> FlameShieldMath.DEFLECT_RADIUS;
            case SPHERE -> FlameShieldMath.SPHERE_RADIUS;
            case WALL -> Math.max(FlameShieldMath.WALL_HALF_WIDTH, FlameShieldMath.WALL_HEIGHT);
        };
    }

    private AABB searchBox(double margin) {
        double r = extent() + margin;
        return new AABB(getX() - r, getY() - r, getZ() - r, getX() + r, getY() + r, getZ() + r);
    }

    /** Whether this shield has already parried a projectile (one catch per shield; not saved). */
    private boolean parried;

    private void intercept(ServerLevel level, @Nullable ServerPlayer owner) {
        AABB box = searchBox(FlameShieldMath.SEARCH_MARGIN);
        int budget = FlameShieldMath.MAX_INTERCEPTS_PER_TICK;

        // Another bender's fire-bending projectiles (the construct kind): absorbed.
        for (FireProjectileConstruct fire : level.getEntitiesOfClass(FireProjectileConstruct.class, box,
                p -> p.isAlive() && !sameOwner(p.ownerId()) && absorbsConstruct(p))) {
            if (budget <= 0) return;
            FireProjectileConstruct.Params params = fire.params();
            if (params == null) continue;
            Vec3 dir = fire.heading() != null ? fire.heading() : params.direction();
            Vec3 v = dir.scale(params.speed());
            Vec3 normal = faceNormal(fire.position(), v);
            if (normal == null) continue;
            budget--;
            // The parry (flame redirection, Iroh): a shield that has only just been raised CATCHES the fireball
            // with the open palm and sends it back bigger instead of swallowing it. One catch per shield.
            if (owner != null && !parried && mode == Mode.DEFLECT && FireRedirectMath.inParryWindow(tickCount)
                    && FireRedirect.parryable(fire)) {
                parried = true;
                FireRedirect.parry(owner, fire);
                continue;
            }
            vfx().play(FlameShieldVfx.flare(fire.position(), normal, ramp));
            splitAround(fire.position(), normal);
            FireCues.playBeat(level, fire.position(), abilityId().toString(), Beat.ABSORB);
            fire.absorb();
        }

        // Vanilla projectiles: solid ones are deflected, fiery ones absorbed.
        for (Projectile projectile : level.getEntitiesOfClass(Projectile.class, box, this::interceptable)) {
            if (budget <= 0) return;
            Vec3 v = projectile.getDeltaMovement();
            if (v.lengthSqr() < FlameShieldMath.MIN_PROJECTILE_SPEED * FlameShieldMath.MIN_PROJECTILE_SPEED) continue;
            Vec3 normal = faceNormal(projectile.position(), v);
            if (normal == null) continue;
            budget--;
            vfx().play(FlameShieldVfx.flare(projectile.position(), normal, ramp));
            if (absorbs(projectile)) splitAround(projectile.position(), normal);
            if (absorbs(projectile)) {
                FireCues.playBeat(level, projectile.position(), abilityId().toString(), Beat.ABSORB);
                projectile.discard();
            } else {
                double[] r = FlameShieldMath.reflect(v.x, v.y, v.z, normal.x, normal.y, normal.z,
                        FlameShieldMath.REFLECT_SPEED_KEEP);
                projectile.setDeltaMovement(r[0], r[1], r[2]);
                projectile.hasImpulse = true;   // sync the new velocity to viewers
                projectile.hurtMarked = true;
                FireCues.playBeat(level, projectile.position(), abilityId().toString(), Beat.REFLECT);
            }
        }
    }

    /** A vanilla projectile the shield may touch: alive, not the owner's own, not a fishing hook. */
    private boolean interceptable(Projectile p) {
        if (!p.isAlive() || p instanceof FishingHook) return false;
        Entity thrower = p.getOwner();
        return thrower == null || !isOwner(thrower);
    }

    /**
     * Whether another bender's fire-bending construct is swallowed by a shield. Everything is
     * except {@link LightningBoltConstruct}: the Master ultimate (Fire spec ability 13) must not be
     * stopped by an Adept's shield (labelled ruling, final review: a tier-3 ability must not be
     * countered by a tier-2 one). The bolt flies through and hits whatever is behind; the Master's
     * redirection stance is the intended answer to it.
     */
    static boolean absorbsConstruct(FireProjectileConstruct p) {
        return !(p instanceof LightningBoltConstruct);
    }

    /** A blocked fire attack parts round the caster: two flame ribbons from the impact round each shoulder. */
    private void splitAround(Vec3 impact, Vec3 normal) {
        if (mode != Mode.DEFLECT) return;
        vfx().play(FlameShieldVfx.split(impact, position(), normal, ramp));
    }

    /** Fire and energy projectiles are swallowed; everything else is knocked away. */
    private static boolean absorbs(Projectile p) {
        return p instanceof AbstractHurtingProjectile || p instanceof ShulkerBullet;
    }

    private boolean sameOwner(@Nullable java.util.UUID other) {
        return other != null && other.equals(ownerId());
    }

    /**
     * The outward-facing unit normal of the shield face a projectile at {@code at} flying with
     * velocity {@code v} would hit on its next step, or null if it misses (or is leaving).
     */
    @Nullable
    private Vec3 faceNormal(Vec3 at, Vec3 v) {
        Vec3 c = position();
        switch (mode) {
            case DEFLECT -> {
                Vec3 n = axis;
                if (!FlameShieldMath.approachesOutward(v.dot(n))) return null;
                return FlameShieldMath.segmentHitsDisc(at.x, at.y, at.z, v.x, v.y, v.z, c.x, c.y, c.z,
                        n.x, n.y, n.z, FlameShieldMath.DEFLECT_RADIUS, FlameShieldMath.DEFLECT_HALF_THICKNESS)
                        ? n : null;
            }
            case SPHERE -> {
                Vec3 radial = at.subtract(c);
                double len = radial.length();
                if (len < 1e-6) return null;
                Vec3 n = radial.scale(1.0 / len);
                if (!FlameShieldMath.approachesOutward(v.dot(n))) return null;
                return FlameShieldMath.segmentHitsSphere(at.x, at.y, at.z, v.x, v.y, v.z, c.x, c.y, c.z,
                        FlameShieldMath.SPHERE_RADIUS) ? n : null;
            }
            default -> {
                double side = (at.x - c.x) * normalX + (at.z - c.z) * normalZ;
                double vDotN = v.x * normalX + v.z * normalZ;
                if (!FlameShieldMath.approachesPlane(vDotN, side)) return null;
                if (!FlameShieldMath.segmentHitsWall(at.x, at.y, at.z, v.x, v.y, v.z, c.x, c.y, c.z,
                        normalX, normalZ, FlameShieldMath.WALL_HALF_WIDTH, FlameShieldMath.WALL_HEIGHT,
                        FlameShieldMath.WALL_HALF_THICKNESS)) {
                    return null;
                }
                // The face the projectile is on: toward its side of the plane.
                return side >= 0.0 ? new Vec3(normalX, 0, normalZ) : new Vec3(-normalX, 0, -normalZ);
            }
        }
    }

    // ---- creatures ---------------------------------------------------------------------------

    private boolean touches(AABB b) {
        Vec3 c = position();
        return switch (mode) {
            case DEFLECT -> FlameShieldMath.boxTouchesSphere(c.x, c.y, c.z, FlameShieldMath.DEFLECT_CONTACT_RADIUS,
                    b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ);
            case SPHERE -> FlameShieldMath.boxTouchesSphere(c.x, c.y, c.z, FlameShieldMath.SPHERE_RADIUS,
                    b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ);
            case WALL -> FlameShieldMath.boxTouchesWall(c.x, c.y, c.z, normalX, normalZ,
                    FlameShieldMath.WALL_HALF_WIDTH, FlameShieldMath.WALL_HEIGHT,
                    FlameShieldMath.WALL_HALF_THICKNESS, b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ);
        };
    }

    private void burn(ServerLevel level, @Nullable ServerPlayer owner) {
        if (owner == null) return; // never damage with a null causing entity (PvP-off / claims key on it)
        DamageSource source = FireDamage.source(level, this, owner);
        // Two single-pass steps on purpose (see BendingConstruct.hitOnce): the candidate query, then
        // the exact shape test and the once-only dedup inside damageOnce.
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, searchBox(1.0),
                e -> e.isAlive() && !e.isSpectator() && !isOwner(e) && !isOwnersVehicle(owner, e))) {
            if (!touches(target.getBoundingBox())) continue;
            if (!damageOnce(target, damage, source)) continue; // refused or already hit: nothing more
            switch (mode) {
                case DEFLECT -> parry(target, owner, FlameShieldMath.DEFLECT_KNOCKBACK, FlameShieldMath.DEFLECT_LIFT);
                case SPHERE -> {
                    parry(target, owner, FlameShieldMath.SPHERE_KNOCKBACK, FlameShieldMath.SPHERE_LIFT);
                    target.setSecondsOnFire(FlameShieldMath.SPHERE_IGNITE_SECONDS);
                }
                case WALL -> target.setSecondsOnFire(FlameShieldMath.WALL_IGNITE_SECONDS);
            }
        }
    }

    /** "A circular parry outward": throws the creature away from the caster. */
    private void parry(LivingEntity target, @Nullable ServerPlayer owner, double horizontal, double lift) {
        Vec3 from = owner != null ? owner.position() : position();
        double resistance = target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        double[] push = BlazingRingMath.knockback(target.getX() - from.x, target.getZ() - from.z,
                horizontal, lift, resistance);
        target.setDeltaMovement(target.getDeltaMovement().add(push[0], push[1], push[2]));
        target.hurtMarked = true; // a player target only receives velocity if it is flagged
    }

    /** A rider's own mount (or what it shares a vehicle with) is never burned by its rider's shield. */
    private static boolean isOwnersVehicle(@Nullable ServerPlayer owner, Entity other) {
        return owner != null && (other == owner.getRootVehicle() || owner.isPassengerOfSameVehicle(other));
    }

    // ---- life --------------------------------------------------------------------------------

    /** Ends the shield early, stopping its sustained effect first (it still has viewers). */
    private void end() {
        if (effect != null) effect.stop();
        discard();
    }

    @Override
    protected void onExpire() {
        if (damage < 0f) return; // never configured: nothing was drawn
        if (effect != null) effect.stop();
        vfx().play(FlameShieldVfx.flare(position(), axis, ramp));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (damage < 0f) return;
        tag.putFloat("Damage", damage);
        tag.putString("Ramp", ramp.name());
        tag.putString("Mode", mode.name());
        tag.putDouble("NormalX", normalX);
        tag.putDouble("NormalZ", normalZ);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.effect = null; // a reloaded shield restarts its sustained effect on its next tick
        this.sentAxis = null;
        this.damage = -1f;
        this.ramp = VfxRamp.FIRE;
        this.mode = Mode.WALL;
        this.normalX = 0.0;
        this.normalZ = 1.0;
        if (!tag.contains("Damage", 99)) return;
        float saved = tag.getFloat("Damage");
        if (saved >= 0f && Float.isFinite(saved)) this.damage = saved;
        try {
            this.ramp = VfxRamp.valueOf(tag.getString("Ramp"));
        } catch (IllegalArgumentException e) {
            this.ramp = VfxRamp.FIRE;
        }
        try {
            this.mode = Mode.valueOf(tag.getString("Mode"));
        } catch (IllegalArgumentException e) {
            this.damage = -1f; // an unknown shape is a corrupt save: the shield ends itself
        }
        double nx = tag.getDouble("NormalX"), nz = tag.getDouble("NormalZ");
        double len = Math.sqrt(nx * nx + nz * nz);
        if (len > 1e-6 && Double.isFinite(len)) {
            this.normalX = nx / len;
            this.normalZ = nz / len;
        }
    }

    /** Wall facing, for tests and the ability. */
    public double normalX() { return normalX; }
    public double normalZ() { return normalZ; }
}
