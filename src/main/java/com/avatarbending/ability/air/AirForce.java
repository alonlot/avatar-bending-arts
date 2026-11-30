package com.avatarbending.ability.air;

import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.core.air.bending.PushMath;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.avatarbending.entity.fire.FireProjectileConstruct;
import com.avatarbending.primitive.TargetingMath;
import com.avatarbending.primitive.TargetingMath.Vec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Air moves things (master spec 5.4: "pushes entities, items and projectiles"). Every push goes
 * through here so the temple hooks (4C), "people unused to fighting air" (4A) and knockback
 * resistance are applied the same way everywhere. Server side only.
 */
public final class AirForce {
    private AirForce() {}

    public static Vec3 along(Vec3 dir, double strength, double lift) { return v3(PushMath.along(v(dir), strength, lift)); }

    public static Vec3 radial(Vec3 centre, Vec3 target, double strength, double lift) {
        return v3(PushMath.radial(v(centre), v(target), strength, lift));
    }

    /**
     * Adds {@code impulse} to {@code target}'s motion. A temple mechanism that consumes the hit (the
     * 4C airball) takes it instead. Living targets resist by their knockback resistance and are
     * reported to 4A's encounter hook. @return whether anything moved or a mechanism took the hit.
     */
    public static boolean push(@Nullable ServerPlayer bender, Entity target, Vec3 impulse, AirLinks.Hit kind) {
        if (target == bender || !target.isAlive() || target.isSpectator()) return false;
        if (bender != null && AirLinks.templeEntity(target, impulse, bender)) return true;
        Vec3 v = impulse;
        if (target instanceof LivingEntity living) {
            double resist = living.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
            v = v.scale(Math.max(0.0, 1.0 - resist));
            if (bender != null) AirLinks.onHitLiving(bender, living);
        }
        if (v.lengthSqr() < 1e-8) return false;
        setVelocity(target, target.getDeltaMovement().add(v));
        return true;
    }

    /** Loose things (items, projectiles, falling blocks, the 4C airball - not living, not constructs) inside a cone from the eye. */
    public static List<Entity> looseInCone(ServerPlayer p, double range, double halfAngle) {
        Vec apex = v(p.getEyePosition());
        Vec axis = v(p.getLookAngle());
        return p.level().getEntities(p, new AABB(p.getEyePosition(), p.getEyePosition()).inflate(range),
                e -> isLoose(e) && TargetingMath.inCone(apex, axis, v(e.getBoundingBox().getCenter()), range, halfAngle));
    }

    /** Loose things within {@code radius} of {@code centre}. */
    public static List<Entity> looseNear(ServerLevel level, Vec3 centre, double radius, @Nullable Entity exclude) {
        return level.getEntities(exclude, new AABB(centre, centre).inflate(radius),
                e -> isLoose(e) && e.getBoundingBox().getCenter().distanceToSqr(centre) <= radius * radius);
    }

    /** Projectiles and other benders' constructs within {@code radius} of {@code centre} (shield, cocoon, vortex). */
    public static List<Entity> incomingNear(ServerLevel level, Vec3 centre, double radius, ServerPlayer bender) {
        return level.getEntities(bender, new AABB(centre, centre).inflate(radius),
                e -> e.isAlive() && (e instanceof Projectile || e instanceof BendingConstruct) && !isOwnedBy(e, bender)
                        && e.getBoundingBox().getCenter().distanceToSqr(centre) <= radius * radius);
    }

    private static boolean isLoose(Entity e) {
        return e.isAlive() && !e.isSpectator() && !(e instanceof LivingEntity) && !(e instanceof BendingConstruct);
    }

    /** True if {@code e} was thrown or cast by {@code player}. */
    public static boolean isOwnedBy(Entity e, ServerPlayer player) {
        if (e instanceof Projectile p) return p.getOwner() == player;
        if (e instanceof BendingConstruct c) return player.getUUID().equals(c.ownerId());
        return false;
    }

    /**
     * Air Shield / cocoon / vortex (ruling R4B-DEFLECT): a vanilla projectile approaching
     * {@code centre} is turned aside; another bender's air current is sent away; a fireball is
     * swallowed ({@link FireProjectileConstruct#absorb()}, which also stops its flight effect). Every
     * other element's construct (walls, rings, water masses, earth) is left alone: an air shield
     * never deletes a wall (4B drift E21). The bender's own things are never touched.
     */
    public static boolean deflect(@Nullable ServerPlayer bender, Entity e, Vec3 centre) {
        if (bender != null && isOwnedBy(e, bender)) return false;
        Vec3 away = e.position().subtract(centre);
        if (e instanceof AirProjectileConstruct air) {
            air.redirect(away.lengthSqr() < 1e-6 ? new Vec3(0, 1, 0) : away, bender);
            return true;
        }
        if (e instanceof FireProjectileConstruct fire) {
            fire.absorb();
            return true;
        }
        if (!(e instanceof Projectile)) return false;
        Vec before = v(e.getDeltaMovement());
        Vec after = PushMath.deflect(before, v(away));
        if (after.equals(before)) return false;
        setVelocity(e, v3(after));
        return true;
    }

    /** Air Swipe's crescent: a crossing projectile is sent along {@code direction} at its own speed, now the bender's. */
    public static boolean redirectAlong(@Nullable ServerPlayer bender, Entity e, Vec3 direction) {
        if (bender != null && isOwnedBy(e, bender)) return false;
        if (e instanceof AirProjectileConstruct air) {
            air.redirect(direction, bender);
            return true;
        }
        if (e instanceof FireProjectileConstruct fire) {
            fire.absorb();
            return true;
        }
        if (!(e instanceof Projectile p)) return false;
        double speed = Math.max(0.6, e.getDeltaMovement().length());
        setVelocity(e, direction.normalize().scale(speed));
        if (bender != null) p.setOwner(bender);
        return true;
    }

    /**
     * Air Swipe's R, returning wind, aircupressure's catch: sends a projectile back at whoever threw
     * it (or straight back), owned by the bender from now on.
     */
    public static boolean returnToSender(ServerPlayer bender, Entity e) {
        if (isOwnedBy(e, bender)) return false;
        Entity sender = null;
        if (e instanceof Projectile p) sender = p.getOwner();
        else if (e instanceof BendingConstruct c && c.ownerId() != null && e.level() instanceof ServerLevel sl) sender = sl.getEntity(c.ownerId());
        Vec3 heading = sender != null && sender.isAlive() && sender.distanceToSqr(e) < 48 * 48
                ? sender.getBoundingBox().getCenter().subtract(e.position())
                : e.getDeltaMovement().scale(-1);
        if (heading.lengthSqr() < 1e-8) heading = bender.getLookAngle();
        if (e instanceof AirProjectileConstruct air) {
            air.redirect(heading, bender);
            return true;
        }
        if (e instanceof FireProjectileConstruct fire) {
            fire.absorb();
            return true;
        }
        if (!(e instanceof Projectile p)) return false;
        double speed = Math.max(0.6, e.getDeltaMovement().length());
        setVelocity(e, heading.normalize().scale(speed));
        p.setOwner(bender);
        return true;
    }

    /** Sets motion so it reaches clients (hurtMarked) and so fireballs keep their new heading (power). */
    private static void setVelocity(Entity e, Vec3 v) {
        e.setDeltaMovement(v);
        if (e instanceof AbstractHurtingProjectile hp) {
            Vec3 n = v.lengthSqr() > 1e-12 ? v.normalize() : Vec3.ZERO;
            hp.xPower = n.x * 0.1;
            hp.yPower = n.y * 0.1;
            hp.zPower = n.z * 0.1;
        }
        e.hasImpulse = true;
        e.hurtMarked = true;
    }

    static Vec v(Vec3 v) { return new Vec(v.x, v.y, v.z); }

    static Vec3 v3(Vec v) { return new Vec3(v.x(), v.y(), v.z()); }
}
