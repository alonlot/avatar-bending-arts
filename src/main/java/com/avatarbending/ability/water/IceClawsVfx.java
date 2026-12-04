package com.avatarbending.ability.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.water.CondensationRules;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The whole look of #5 Ice Claws in ONE place (re-skinnable by the VFX engine lane), on
 * {@link WaterVfx#SPRITE} with the ICE / VAPOR / WATER ramps.
 * <ul>
 *   <li>{@link #form}: condensation - a cold haze pulled in from the air around each hand, water
 *       spiralling round the fingers, then a bright crystal snap.</li>
 *   <li>{@link #rake}: three parallel ice-white claw arcs slashing across the target, with shards
 *       and frost spray off the cut.</li>
 *   <li>{@link #gauntletFrost}: anchored frost sparkle and cold mist around the sheathed hand;
 *       {@link #parry}: a shard burst where a blow is turned; {@link #gauntletCrack}: the sheath
 *       breaking apart.</li>
 * </ul>
 */
public final class IceClawsVfx {
    private IceClawsVfx() {}

    /**
     * Condensation forming claws at both hands: haze drawn in out of the air, water spiralling, then
     * three bright curved ice talons standing off each hand ({@code forward}: where the hands point).
     */
    public static VfxSpec form(Vec3 leftHand, Vec3 rightHand, Vec3 forward) {
        Vec3 f = unit(forward, new Vec3(0, 0, 1));
        Vec3 side = new Vec3(-f.z, 0, f.x).lengthSqr() < 1e-8 ? new Vec3(1, 0, 0) : new Vec3(-f.z, 0, f.x).normalize();
        VfxSpec.Builder b = VfxSpec.builder();
        for (Vec3 hand : new Vec3[] {leftHand, rightHand}) {
            b.emitter(drop(VfxSpec.Emitter.sphere(hand, 0.9f), VfxRamp.VAPOR)
                    .count(24).speed(-0.06f).scale(2.5f).lifetime(12).turbulence(0.04f));
            b.emitter(drop(VfxSpec.Emitter.ring(hand, f, 0.25f), VfxRamp.WATER)
                    .count(18).speed(0.03f).scale(1.2f).lifetime(10));
            b.emitter(drop(VfxSpec.Emitter.sphere(hand, 0.15f), VfxRamp.ICE)
                    .count(16).speed(0.09f).scale(0.8f).lifetime(10).emissive(0.6f));
            for (int k = -1; k <= 1; k++) {
                Vec3 root = hand.add(side.scale(0.09 * k)).add(0, 0.05 * k, 0);
                Vec3 tip = root.add(f.scale(0.55)).add(side.scale(0.08 * k)).add(0, -0.12, 0);
                b.ribbon(new VfxSpec.Ribbon(arc(root, tip, new Vec3(0, 0.12, 0), 4), 0.07f, 16, VfxRamp.ICE, 2.2f));
            }
        }
        return b.build();
    }

    /**
     * Three raking claw marks across {@code at}, slashed diagonally along {@code across} (the bender's
     * right vector: a sideways arc down from a high guard), thick and bright, with shards and frost
     * spray off the cut.
     */
    public static VfxSpec rake(Vec3 at, Vec3 across, Vec3 toward) {
        Vec3 side = unit(across, new Vec3(1, 0, 0));
        Vec3 fwd = unit(toward, new Vec3(0, 0, 1));
        VfxSpec.Builder b = VfxSpec.builder();
        for (int i = -1; i <= 1; i++) {
            Vec3 offset = new Vec3(0, 0.3 * i, 0);
            Vec3 from = at.add(offset).add(side.scale(-1.5)).add(0, 0.9, 0).subtract(fwd.scale(0.5));
            Vec3 to = at.add(offset).add(side.scale(1.5)).add(0, -0.8, 0).subtract(fwd.scale(0.5));
            b.ribbon(new VfxSpec.Ribbon(arc(from, to, fwd.scale(-0.4), 10), 0.2f, 16, VfxRamp.ICE, 3.4f));
        }
        b.emitter(drop(VfxSpec.Emitter.cone(at, fwd, 50f), VfxRamp.ICE)
                .count(30).speed(0.28f).scale(0.8f).lifetime(14).emissive(0.5f));
        b.emitter(drop(VfxSpec.Emitter.sphere(at, 0.4f), VfxRamp.VAPOR)
                .count(14).speed(0.03f).scale(3f).lifetime(20).turbulence(0.05f));
        return b.build();
    }

    /** A whiff: the same bold marks slashing the air in front of the bender. */
    public static VfxSpec whiff(Vec3 at, Vec3 across, Vec3 toward) {
        Vec3 side = unit(across, new Vec3(1, 0, 0));
        Vec3 fwd = unit(toward, new Vec3(0, 0, 1));
        VfxSpec.Builder b = VfxSpec.builder();
        for (int i = -1; i <= 1; i++) {
            Vec3 offset = new Vec3(0, 0.28 * i, 0);
            Vec3 from = at.add(offset).add(side.scale(-1.4)).add(0, 0.8, 0);
            Vec3 to = at.add(offset).add(side.scale(1.4)).add(0, -0.7, 0);
            b.ribbon(new VfxSpec.Ribbon(arc(from, to, fwd.scale(0.3), 10), 0.18f, 14, VfxRamp.ICE, 3.2f));
        }
        b.emitter(drop(VfxSpec.Emitter.sphere(at, 0.6f), VfxRamp.ICE).count(16).speed(0.05f).scale(1.40f)
                .lifetime(12).emissive(0.5f));
        b.emitter(drop(VfxSpec.Emitter.sphere(at, 0.5f), VfxRamp.VAPOR).count(8).speed(0.02f).scale(2.5f).lifetime(16));
        return b.build();
    }

    /** The darts leaving: a crystallising flash at the hands (see {@link #darts(Vec3, Vec3, Vec3)}). */
    public static VfxSpec darts(Vec3 hands, Vec3 aim) {
        return darts(hands, aim, hands.add(unit(aim, new Vec3(0, 0, 1)).scale(CondensationRules.CLOUD_AHEAD)));
    }

    /**
     * The swarm forming: a crystallising flash at the hands, then a cold haze and frost glints filling the
     * cloud ({@code cloud}: its centre) while the daggers (constructs) hang in it.
     */
    public static VfxSpec darts(Vec3 hands, Vec3 aim, Vec3 cloud) {
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.sphere(hands, 0.3f), VfxRamp.ICE)
                        .count(16).speed(-0.04f).scale(0.80f).lifetime(8).emissive(0.45f))
                .emitter(drop(VfxSpec.Emitter.sphere(hands, 0.35f), VfxRamp.VAPOR)
                        .count(6).speed(0.02f).scale(2.7f).lifetime(14))
                .emitter(drop(VfxSpec.Emitter.sphere(cloud, (float) CondensationRules.CLOUD_RADIUS), VfxRamp.VAPOR)
                        .count(10).speed(0.01f).scale(2.2f).lifetime(18).turbulence(0.03f))
                .emitter(drop(VfxSpec.Emitter.sphere(cloud, (float) CondensationRules.CLOUD_RADIUS), VfxRamp.ICE)
                        .count(14).speed(0.012f).scale(0.35f).lifetime(18).emissive(0.8f))
                .build();
    }

    /** A small burst of ice chips where one dagger of the swarm lands. */
    public static VfxSpec shardBurst(Vec3 at, Vec3 away) {
        Vec3 d = unit(away, new Vec3(0, 1, 0));
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.cone(at, d, 55f), VfxRamp.ICE)
                        .count(5).speed(0.12f).scale(0.55f).lifetime(10).emissive(0.5f))
                .emitter(drop(VfxSpec.Emitter.sphere(at, 0.05f), VfxRamp.ICE)
                        .count(2).speed(0.02f).scale(0.9f).lifetime(5).emissive(0.9f))
                .build();
    }

    /** Anchored around the sheathed hand: frost sparkle and a thin cold mist rolling off it. */
    public static VfxSpec gauntletFrost(float size) {
        float s = Float.isFinite(size) ? Math.max(0.2f, Math.min(1f, size)) : 0.35f;
        Vec3 centre = new Vec3(0, s * 0.5, 0);
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.sphere(centre, 0.3f * s + 0.1f), VfxRamp.ICE)
                        .count(2).speed(0.01f).scale(0.60f).lifetime(12).emissive(0.5f))
                .emitter(drop(VfxSpec.Emitter.cone(centre, new Vec3(0, -1, 0), 40f), VfxRamp.VAPOR)
                        .count(1).speed(0.02f).scale(2.4f).lifetime(18).turbulence(0.05f))
                .build();
    }

    /** A blow turned by the sheath: shards and spray thrown back toward the attacker. */
    public static VfxSpec parry(Vec3 at, Vec3 towardAttacker) {
        Vec3 d = unit(towardAttacker, new Vec3(0, 0, 1));
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.cone(at, d, 45f), VfxRamp.ICE)
                        .count(24).speed(0.3f).scale(0.80f).lifetime(14).emissive(0.4f))
                .emitter(drop(VfxSpec.Emitter.ring(at, d, 0.35f), VfxRamp.ICE)
                        .count(16).speed(0.12f).scale(0.70f).lifetime(10).emissive(0.5f))
                .emitter(drop(VfxSpec.Emitter.sphere(at, 0.3f), VfxRamp.VAPOR)
                        .count(8).speed(0.03f).scale(3.0f).lifetime(18))
                .build();
    }

    public static VfxSpec gauntletCrack(Vec3 at) {
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.sphere(at, 0.15f), VfxRamp.ICE)
                        .count(28).speed(0.2f).scale(0.80f).lifetime(16).emissive(0.35f))
                .emitter(drop(VfxSpec.Emitter.sphere(at, 0.2f), VfxRamp.WATER)
                        .count(12).speed(0.08f).scale(0.80f).lifetime(18))
                .build();
    }

    /** {@code n} points from {@code from} to {@code to}, bowed by {@code bow} at the middle. */
    private static List<Vec3> arc(Vec3 from, Vec3 to, Vec3 bow, int n) {
        List<Vec3> out = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            double t = i / (double) (n - 1);
            double lift = 4 * t * (1 - t);
            out.add(from.lerp(to, t).add(bow.scale(lift)));
        }
        return out;
    }

    private static VfxSpec.Emitter.Builder drop(VfxSpec.Emitter.Builder b, VfxRamp ramp) {
        return b.sprite(WaterVfx.SPRITE).ramp(ramp).emissive(0f).turbulence(0.02f);
    }

    private static Vec3 unit(Vec3 v, Vec3 fallback) {
        if (v == null || !Double.isFinite(v.lengthSqr()) || v.lengthSqr() < 1e-12) return fallback;
        return v.normalize();
    }
}
