package com.avatarbending.ability.water;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Body-space points for the master-tier water visuals (Healing, Plantbending, Bloodbending): where
 * a body's hands, shoulders, chest and feet are, from its body yaw and bounding box. The server has
 * no bone positions, so these are the rest-pose points the clips start from; close enough for
 * water to reach the palms and for strings to hang from the limbs.
 */
public final class MasterBody {
    private MasterBody() {}

    /** Unit vector the body faces (yaw 0 faces +Z). */
    public static Vec3 forward(LivingEntity body) {
        double yaw = Math.toRadians(body.yBodyRot);
        return new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
    }

    /** Unit vector to the body's own left (yaw 0: +X). */
    public static Vec3 left(LivingEntity body) {
        double yaw = Math.toRadians(body.yBodyRot);
        return new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
    }

    /** A point in the body's frame: {@code side} to its left, {@code up} as a fraction of its height, {@code ahead} forward. */
    public static Vec3 at(LivingEntity body, double side, double upFraction, double ahead) {
        return body.position().add(left(body).scale(side)).add(0, body.getBbHeight() * upFraction, 0)
                .add(forward(body).scale(ahead));
    }

    /** Both palms held in front of the chest: {left, right}. */
    public static Vec3[] hands(LivingEntity body) {
        double w = body.getBbWidth();
        return new Vec3[] {at(body, w * 0.55, 0.62, w * 0.75), at(body, -w * 0.55, 0.62, w * 0.75)};
    }

    /** Both clawed hands raised high in front (the bloodbender's grip pose): {left, right}. */
    public static Vec3[] raisedHands(LivingEntity body) {
        double w = body.getBbWidth();
        return new Vec3[] {at(body, w * 0.6, 0.86, w * 1.0), at(body, -w * 0.6, 0.86, w * 1.0)};
    }

    public static Vec3 between(Vec3[] hands) {
        return hands[0].add(hands[1]).scale(0.5);
    }

    public static Vec3 chest(LivingEntity body) { return at(body, 0, 0.7, 0); }

    public static Vec3 head(LivingEntity body) { return at(body, 0, 0.95, 0); }

    /** The marionette's anchor points on a body: head, both shoulders, both hips. */
    public static Vec3[] limbs(LivingEntity body) {
        double w = body.getBbWidth();
        return new Vec3[] {
                head(body),
                at(body, w * 0.6, 0.75, 0), at(body, -w * 0.6, 0.75, 0),
                at(body, w * 0.3, 0.4, 0), at(body, -w * 0.3, 0.4, 0)};
    }
}
