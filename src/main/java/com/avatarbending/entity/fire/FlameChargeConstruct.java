package com.avatarbending.entity.fire;

import com.avatarbending.ability.fire.FlameChargeMath;
import com.avatarbending.ability.fire.FlameChargeVfx;
import com.avatarbending.ability.fire.MovementRules;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.FireWorldEdit;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.registry.FireEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;

/**
 * The timer of a Flame Charge (canon "flame charge / fire dash", Fire spec ability 10: "rocket at
 * the target with trail and impact"). The cast itself gives the caster the dash impulse; this
 * invisible construct then keeps them rocketing along that line for
 * {@link FlameChargeMath#DASH_TICKS} ticks (the horizontal speed fades), and each tick:
 * <ul>
 *   <li><b>trail</b>: while the caster is on the ground, every {@link FlameChargeMath#TRAIL_EVERY_TICKS}
 *       ticks sets fire to the block they are standing in, through {@link FireWorldEdit#ignite}
 *       (vetoable, never a block entity, at most {@link FlameChargeMath#TRAIL_BLOCK_CAP} attempts per
 *       dash; the fire sits against the floor below, so the face is UP);</li>
 *   <li><b>hit</b>: every living creature touching the caster's box (grown by
 *       {@link FlameChargeMath#PATH_INFLATE}) is hurt ONCE over the whole dash ({@code damageOnce}).
 *       Only if the hit LANDED (milestone review M1) is it set alight and shoved along the dash; a
 *       refused hit (PvP off, a claim mod, Fire Resistance, a fire-immune mob) does nothing more
 *       and the dash carries on. The first landed hit is the IMPACT: the dash ends;</li>
 *   <li><b>wall</b>: a block probe ahead of the caster (the SERVER decides, not the client's
 *       collision flag) ends the dash at a wall and tries to light the face it hit, seeded with
 *       {@code hit.getBlockPos().relative(hit.getDirection())} and the real face (rulings R-D/R-FWE);
 *       only flammable surfaces actually take fire.</li>
 * </ul>
 * Every end (impact, wall, the run running out) is an IMPACT BURST: the caster brakes to
 * {@link FlameChargeMath#BRAKE_FRACTION} of their speed and anything within
 * {@link FlameChargeMath#IMPACT_RADIUS} not yet hit is hurt ("anything standing near the impact
 * point is hit and ignited"). The effect also ends at once, with no burst, if the caster dies,
 * disconnects, changes dimension or can no longer be moved ({@link FireMovementConstruct}).
 *
 * <p>Damage is {@code FireDamage.source(level, this, owner)}, scaled ONCE at cast time by the
 * caster's {@code FireDamage.scale} and stored here. It deals no damage to the caster.
 * Deviation from the plan's draft (labelled): the plan damaged whatever stood within 1.5 of the
 * point 8 blocks along the aim whether or not the caster ever got there, used
 * {@code playerAttack} and ignited unconditionally; this hurts what the caster actually runs into.
 */
public class FlameChargeConstruct extends FireMovementConstruct {

    private boolean configured;
    private double dirX, dirZ, speed;
    private float damage;
    private VfxRamp ramp = VfxRamp.FIRE;
    private int elapsed;
    @Nullable private Vec3 lastPos;
    private final BlockEditBudget budget = new BlockEditBudget(FlameChargeMath.TRAIL_BLOCK_CAP);

    public FlameChargeConstruct(EntityType<? extends FlameChargeConstruct> type, Level level) {
        super(type, level);
    }

    /**
     * Starts the dash timer for {@code owner}, who has just been given {@code velocity} (the
     * horizontal part of it fixes the line and the starting speed). Cancels any other movement
     * effect of the owner first. Returns null (nothing spawned) if the dash has no horizontal part.
     */
    @Nullable
    public static FlameChargeConstruct begin(ServerPlayer owner, ResourceLocation abilityId, double[] velocity,
                                             float scaledDamage, VfxRamp ramp) {
        double[] dir = MovementRules.horizontalDir(velocity[0], velocity[2]);
        double speed = Math.hypot(velocity[0], velocity[2]);
        if (speed < 1e-3 || !(scaledDamage >= 0f) || !Float.isFinite(scaledDamage)) return null;
        cancelMovementOf(owner);
        return spawn(owner.serverLevel(), FireEntities.FLAME_CHARGE_CONSTRUCT.get(), owner, abilityId,
                owner.position(), FlameChargeMath.DASH_TICKS, c -> {
                    c.configured = true;
                    c.dirX = dir[0];
                    c.dirZ = dir[1];
                    c.speed = speed;
                    c.damage = scaledDamage;
                    c.ramp = ramp;
                    c.lastPos = owner.position();
                });
    }

    /** Ticks this dash has run. */
    public int elapsedTicks() { return elapsed; }

    @Override
    protected void constructTick() {
        ServerPlayer owner = configured ? movableOwner() : null;
        if (owner == null || !(level() instanceof ServerLevel level)) {
            discard(); // caster gone, dead, changed dimension or cannot be moved: end quietly
            return;
        }
        elapsed++;
        setPos(owner.position()); // stay with the caster so the effects below reach their viewers

        // Keep the rocket going: the horizontal velocity along the dash line, fading; vertical is the game's.
        double h = speed * FlameChargeMath.horizontalScale(elapsed);
        owner.setDeltaMovement(dirX * h, owner.getDeltaMovement().y, dirZ * h);
        owner.hurtMarked = true;

        Vec3 now = owner.position();
        Vec3 from = lastPos != null ? lastPos : now;
        lastPos = now;
        vfx().play(FlameChargeVfx.trail(from, now, ramp));

        if (owner.onGround() && FlameChargeMath.trailDue(elapsed) && !budget.exhausted()) {
            // The fire sits in the first cell BEHIND the caster that their own box does not overlap (a fire
            // in a cell they stand in would set the caster alight), against the floor below: face UP.
            int[] cell = FlameChargeMath.trailCell(owner.getX(), owner.getZ(), dirX, dirZ, owner.getBbWidth() * 0.5);
            if (cell != null) {
                FireWorldEdit.ignite(level, owner, new BlockPos(cell[0], owner.blockPosition().getY(), cell[1]),
                        Direction.UP, budget);
            }
        }

        if (strike(level, owner, owner.getBoundingBox().inflate(FlameChargeMath.PATH_INFLATE, 0.3,
                FlameChargeMath.PATH_INFLATE))) {
            impact(level, owner, owner.position().add(0, 0.9, 0));
            return;
        }
        BlockHitResult wall = wallAhead(level, owner, h);
        if (wall != null) {
            // The real hit face seeds the fire (R-D / R-FWE): the air block in FRONT of the wall.
            FireWorldEdit.ignite(level, owner, wall.getBlockPos().relative(wall.getDirection()),
                    wall.getDirection(), budget);
            impact(level, owner, wall.getLocation());
        }
    }

    /** The run ran out: it ends in a burst where the caster stopped. */
    @Override
    protected void onExpire() {
        ServerPlayer owner = configured ? movableOwner() : null;
        if (owner != null && level() instanceof ServerLevel level) {
            impact(level, owner, owner.position().add(0, 0.9, 0));
        }
    }

    /**
     * Hurts, once each over the dash, every living creature in {@code box} (not the caster, not what
     * they ride, not the dead or spectators), nearest first; a landed hit sets it alight and shoves
     * it along the dash.
     *
     * @return whether at least one hit LANDED
     */
    private boolean strike(ServerLevel level, ServerPlayer owner, AABB box) {
        DamageSource source = FireDamage.source(level, this, owner);
        List<LivingEntity> targets = new java.util.ArrayList<>(level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && !e.isSpectator() && !isOwner(e) && !isOwnersVehicle(owner, e)));
        targets.sort(Comparator.comparingDouble(e -> e.distanceToSqr(owner)));
        boolean landed = false;
        for (LivingEntity target : targets) {
            if (!damageOnce(target, damage, source)) continue; // refused or already hit: nothing more
            target.setSecondsOnFire(FlameChargeMath.IGNITE_SECONDS);
            double[] push = FlameChargeMath.targetPush(dirX, dirZ,
                    target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
            target.setDeltaMovement(target.getDeltaMovement().add(push[0], push[1], push[2]));
            target.hurtMarked = true; // a player target only receives velocity if it is flagged
            landed = true;
        }
        return landed;
    }

    /** The impact burst at {@code at}: brake the caster, hurt what is near, show it, and end. */
    private void impact(ServerLevel level, ServerPlayer owner, Vec3 at) {
        double brake = speed * FlameChargeMath.horizontalScale(elapsed) * FlameChargeMath.BRAKE_FRACTION;
        owner.setDeltaMovement(dirX * brake, owner.getDeltaMovement().y, dirZ * brake);
        owner.hurtMarked = true;
        Vec3 c = owner.position().add(0, 0.9, 0);
        strike(level, owner, new AABB(c, c).inflate(FlameChargeMath.IMPACT_RADIUS));
        vfx().play(FlameChargeVfx.impact(at, ramp));
        level.playSound(null, owner.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0f, 0.8f);
        level.playSound(null, owner.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.35f, 1.6f);
        discard();
    }

    /** The first block (at knee or chest height) in the way of the dash, or null. */
    @Nullable
    private BlockHitResult wallAhead(ServerLevel level, ServerPlayer owner, double currentSpeed) {
        double reach = FlameChargeMath.wallProbeLength(currentSpeed);
        for (double height : new double[] {0.4, 1.2}) {
            Vec3 start = owner.position().add(0, height, 0);
            BlockHitResult hit = level.clip(new ClipContext(start, start.add(dirX * reach, 0, dirZ * reach),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
            if (hit.getType() == HitResult.Type.BLOCK) return hit;
        }
        return null;
    }

    /** A rider's own mount (or what it shares a vehicle with) is never burned by its rider's charge. */
    private static boolean isOwnersVehicle(ServerPlayer owner, Entity other) {
        return other == owner.getRootVehicle() || owner.isPassengerOfSameVehicle(other);
    }

    // Not saved (see FireMovementConstruct): nothing to add to or read from NBT.
}
