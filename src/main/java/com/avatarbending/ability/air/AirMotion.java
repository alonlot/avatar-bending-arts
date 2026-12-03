package com.avatarbending.ability.air;

import com.avatarbending.core.air.bending.FloatGrants;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;

import java.util.UUID;

/**
 * Moving the bender's own body (Plan 4B). Everything here is TRANSIENT (attribute modifiers are never
 * saved; mayfly is reverted on end/logout) so a crash cannot leave a player floating.
 * <ul>
 *   <li>Hover/rise: {@code forge:entity_gravity} x factor (synced, read by LivingEntity.travel - verified).</li>
 *   <li>Speed / stride: movement-speed and {@code forge:step_height_addition} modifiers.</li>
 *   <li>Float exemption: {@link FloatGrants} (ruling R4B-FLOAT).</li>
 *   <li>Velocity: set and {@code hurtMarked} so the owning client applies it.</li>
 * </ul>
 * The modifier UUIDs are this class's own (drift E35): never the clothing's, the body passives'
 * ({@code AirPassivesHandler}) nor the glider's, so ending a channel cannot strip theirs.
 */
public final class AirMotion {
    public static final UUID GRAVITY_ID = UUID.fromString("5b8f6a0e-3f0e-4a8e-9d4c-4b4241495201");
    public static final UUID SPEED_ID = UUID.fromString("5b8f6a0e-3f0e-4a8e-9d4c-4b4241495202");
    public static final UUID STEP_ID = UUID.fromString("5b8f6a0e-3f0e-4a8e-9d4c-4b4241495203");

    private static final FloatGrants GRANTS = new FloatGrants();

    private AirMotion() {}

    /** factor 1 = normal gravity, 0 = weightless, negative = rises. */
    public static void gravity(LivingEntity e, double factor) {
        set(e, ForgeMod.ENTITY_GRAVITY.get(), GRAVITY_ID, "Airbending lift", factor - 1.0,
                AttributeModifier.Operation.MULTIPLY_TOTAL, factor == 1.0);
    }

    public static void clearGravity(LivingEntity e) { gravity(e, 1.0); }

    /** +{@code bonus} x movement speed (MULTIPLY_TOTAL), e.g. 1.0 = double speed. */
    public static void speed(LivingEntity e, double bonus) {
        set(e, Attributes.MOVEMENT_SPEED, SPEED_ID, "Airbending speed", bonus, AttributeModifier.Operation.MULTIPLY_TOTAL, bonus == 0.0);
    }

    /** +{@code blocks} of step height ("smooth stride"). */
    public static void step(LivingEntity e, double blocks) {
        set(e, ForgeMod.STEP_HEIGHT_ADDITION.get(), STEP_ID, "Airbending stride", blocks, AttributeModifier.Operation.ADDITION, blocks == 0.0);
    }

    public static void clearSpeedAndStep(LivingEntity e) {
        speed(e, 0.0);
        step(e, 0.0);
    }

    /** The modifier's amount for GameTests (0 when absent). */
    public static double modifierAmount(LivingEntity e, Attribute attribute, UUID id) {
        AttributeInstance a = e.getAttribute(attribute);
        AttributeModifier m = a == null ? null : a.getModifier(id);
        return m == null ? 0.0 : m.getAmount();
    }

    /**
     * Y of the first collision or liquid surface under {@code e}'s feet within {@code maxDrop}
     * blocks (a spout stands on water too), or the feet's own y when there is none.
     */
    public static double groundBelow(Entity e, double maxDrop) {
        Vec3 feet = e.position();
        BlockHitResult hit = e.level().clip(new ClipContext(feet.add(0, 0.01, 0), feet.add(0, -maxDrop, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, e));
        return hit.getType() == HitResult.Type.MISS ? feet.y : hit.getLocation().y;
    }

    /**
     * True when a solid wall stands right in front of {@code e} along {@code heading} (its box,
     * nudged {@code reach} blocks that way, would collide). The server cannot rely on
     * {@code horizontalCollision} for a player: once the client is pressed against a wall it sends
     * no further movement into it, so the server never sees the collision.
     */
    public static boolean wallAhead(Entity e, Vec3 heading, double reach) {
        Vec3 h = new Vec3(heading.x, 0, heading.z);
        if (h.lengthSqr() < 1e-8) return false;
        net.minecraft.world.phys.AABB box = e.getBoundingBox().deflate(0.02, 0.05, 0.02).move(h.normalize().scale(reach));
        return !e.level().noCollision(e, box);
    }

    /**
     * How far the body can move along the horizontal {@code heading} before it touches a solid block
     * (scanned in 0.1 steps up to {@code maxReach}), or NaN when nothing stands within {@code maxReach}.
     */
    public static double wallDistance(Entity e, Vec3 heading, double maxReach) {
        Vec3 h = new Vec3(heading.x, 0, heading.z);
        if (h.lengthSqr() < 1e-8) return Double.NaN;
        h = h.normalize();
        net.minecraft.world.phys.AABB box = e.getBoundingBox().deflate(0.02, 0.05, 0.02);
        for (double d = 0.1; d <= maxReach + 1e-9; d += 0.1) {
            if (!e.level().noCollision(e, box.move(h.scale(d)))) return Math.max(0.0, d - 0.1);
        }
        return Double.NaN;
    }

    /** The unit horizontal part of {@code v} (+Z when it has none). */
    public static Vec3 flatDir(Vec3 v) {
        Vec3 h = new Vec3(v.x, 0, v.z);
        return h.lengthSqr() < 1e-8 ? new Vec3(0, 0, 1) : h.normalize();
    }

    public static void velocity(Entity e, Vec3 v) {
        e.setDeltaMovement(v);
        e.hasImpulse = true;
        e.hurtMarked = true;
    }

    public static void grantFloat(ServerPlayer p, FloatGrants.Reason reason) {
        if (p.isCreative() || p.isSpectator()) return;
        if (GRANTS.grant(p.getUUID(), reason, p.getAbilities().mayfly)) {
            p.getAbilities().mayfly = true;
            p.onUpdateAbilities();
        }
    }

    public static void revokeFloat(ServerPlayer p, FloatGrants.Reason reason) {
        if (GRANTS.revoke(p.getUUID(), reason)) turnOff(p);
    }

    public static boolean hasFloat(ServerPlayer p, FloatGrants.Reason reason) { return GRANTS.has(p.getUUID(), reason); }

    public static boolean hasAnyFloat(ServerPlayer p) { return GRANTS.any(p.getUUID()); }

    /** Logout / death / element change: every air motion effect off. */
    public static void forget(ServerPlayer p) {
        if (GRANTS.clear(p.getUUID())) turnOff(p);
        clearGravity(p);
        clearSpeedAndStep(p);
    }

    /** A stopping server: no grant outlives it (review m6). */
    public static void forgetAll() { GRANTS.clearAll(); }

    private static void turnOff(ServerPlayer p) {
        if (p.isCreative() || p.isSpectator()) return;
        p.getAbilities().mayfly = false;
        p.getAbilities().flying = false;
        p.onUpdateAbilities();
    }

    private static void set(LivingEntity e, Attribute attribute, UUID id, String name, double amount,
                            AttributeModifier.Operation op, boolean remove) {
        AttributeInstance a = e.getAttribute(attribute);
        if (a == null) return;
        a.removeModifier(id);
        if (!remove) a.addTransientModifier(new AttributeModifier(id, name, amount, op));
    }
}
