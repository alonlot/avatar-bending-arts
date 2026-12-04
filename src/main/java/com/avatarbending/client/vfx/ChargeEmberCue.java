package com.avatarbending.client.vfx;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.fire.FireFistsAnimation;
import com.avatarbending.client.anim.CastAnimations;
import com.avatarbending.core.ChargeClock;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.ChargeEmberRamp;
import com.avatarbending.primitive.FistAnchor;
import com.avatarbending.primitive.VfxQuality;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.FlameParticleOptions;
import com.avatarbending.vfx.VfxConfig;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;

import java.util.HashMap;
import java.util.Map;
import java.util.function.IntFunction;

/**
 * The charge-loop fist-ember cue (Plan 1C Task 6, ruling P18): a few embers drifting off the
 * right fist while a bending key is held, so a build-up reads at a glance. Client-only; every
 * method runs on the client thread.
 *
 * <p>It owns no state and no handle. {@code PlayerAnimChainTicker} calls {@link #emit} once per
 * client tick for each player that currently has a charge in {@code PlayerAnimDriver}, so the cue
 * exists exactly as long as that charge state does: it starts on WINDUP and ends on RELEASE,
 * RECOVER, a cancelled hold, or the player unloading (ruling P14's "stoppable by construction").
 * Reuses the existing flame particle and the viewer's own {@link VfxQuality}; no new assets.
 *
 * <p>Where the fist is comes from the pure {@link FistAnchor} and a per-ability hold pose
 * registered here, an ability
 * with no registered hold pose simply has no cue.
 */
public final class ChargeEmberCue {
    private static final double JITTER = 0.04;
    /** Same lifetime a default {@code VfxSpec} emitter gives its embers. */
    private static final int EMBER_LIFETIME_TICKS = 20;

    /** Ability id -> the right-arm pose {@code heldTicks} client ticks into a hold. */
    private static final Map<ResourceLocation, IntFunction<FistAnchor.ArmPose>> HOLD_POSES = new HashMap<>();

    static {
        // Fire Fists: the windup clip's chamber, then the charge loop's breathing stance.
        int windupTicks = Math.round(FireFistsAnimation.WINDUP_SECONDS * AnimationBinding.TICKS_PER_SECOND);
        registerHoldPose(new ResourceLocation(Abilities.FIRE_FISTS.id()), held -> held < windupTicks
                ? CastAnimations.armPose(FireFistsAnimation.windupPoseAt(held / (float) AnimationBinding.TICKS_PER_SECOND))
                : CastAnimations.armPose(FireFistsAnimation.chargeLoopPoseAt(
                        (held - windupTicks) / (float) AnimationBinding.TICKS_PER_SECOND)));
    }

    /** VFX engine: the windup meshes per charging player (an orb; lightning adds arcs), released when the charge ends. */
    private static final Map<Integer, java.util.List<MeshEffects.Instance>> GLOWS = new HashMap<>();
    private static final java.util.Set<Integer> SEEN = new java.util.HashSet<>();

    private ChargeEmberCue() {}

    /**
     * The gathering at the hands while a fire ability charges, growing with the charge: an orb of
     * fire at the leading hand (blue for a blue-fire Master, see {@link RemoteFireLook}). Lightning
     * gathers differently - canon's slow circular motion with tension: a crackling arc between the
     * two hands, a second arc swinging round the body, white-blue orbs at both hands and sparks
     * spitting off them. Only fire abilities; other elements bring their own.
     */
    private static void glow(ClientLevel level, AbstractClientPlayer player, String abilityId, int heldTicks,
                             double[] right, double[] left) {
        var ability = Abilities.REGISTRY.get(abilityId);
        if (ability.isEmpty() || ability.get().element() != com.avatarbending.core.Element.FIRE) return;
        float f = Math.min(1f, heldTicks / (float) ChargeClock.MAX_CHARGE_TICKS);
        boolean lightning = abilityId.contains("lightning");
        java.util.List<com.avatarbending.ability.VfxSpec.Mesh> want = new java.util.ArrayList<>();
        if (isBreathing(abilityId)) {
            // Fire Breathing: zero arm motion, so no hand orb. A soft warm glow swells at the mouth and
            // the chest while the caster leans back and inhales (positions are body-relative, see emit).
            VfxRamp ramp = fireRampOf(player);
            want.add(orb(mouth(player), 0.07f + 0.12f * f, ramp, 0.7f + 0.9f * f));
            want.add(orb(chest(player), 0.12f + 0.2f * f, ramp, 0.4f + 0.6f * f));
        } else if (!lightning) {
            boolean stream = abilityId.equals(com.avatarbending.ability.fire.FireStream.ID);
            want.add(orb(right, stream ? 0.12f + 0.36f * f : fistsOrbRadius(f), fireRampOf(player), 0.8f + 0.6f * f));
        } else {
            want.add(orb(right, 0.07f + 0.1f * f, VfxRamp.LIGHTNING, 1f + f));
            want.add(orb(left, 0.07f + 0.1f * f, VfxRamp.LIGHTNING, 1f + f));
            net.minecraft.world.phys.Vec3 r = new net.minecraft.world.phys.Vec3(right[0], right[1], right[2]);
            net.minecraft.world.phys.Vec3 l = new net.minecraft.world.phys.Vec3(left[0], left[1], left[2]);
            want.add(arc(r, l, 0.03f + 0.05f * f));
            // The swinging arc: from the right hand round the body, its far end circling with time.
            double a = (player.tickCount % 40) / 40.0 * Math.PI * 2;
            net.minecraft.world.phys.Vec3 swing = new net.minecraft.world.phys.Vec3(player.getX() + Math.cos(a) * 0.9,
                    player.getY() + 0.9 + 0.4 * Math.sin(a * 2), player.getZ() + Math.sin(a) * 0.9);
            want.add(arc(r, swing, 0.025f + 0.04f * f));
            // Crackling arcs along both arms (shoulder to hand, with a kink at the elbow) and a few hopping
            // around the body; re-aimed every 2 ticks so they flicker. The windup circles the arms, so the
            // arcs are anchored to the body, not to the fixed hand points.
            net.minecraft.world.phys.Vec3 shR = bodyVec(player, 0.0, 1.42, -0.3), shL = bodyVec(player, 0.0, 1.42, 0.3);
            java.util.Random rnd = new java.util.Random(player.getId() * 7919L + player.tickCount / 2);
            float w = 0.035f + 0.03f * f;
            net.minecraft.world.phys.Vec3 elbowR = shR.add(r.subtract(shR).scale(0.5)).add(jitter(rnd, 0.14));
            net.minecraft.world.phys.Vec3 elbowL = shL.add(l.subtract(shL).scale(0.5)).add(jitter(rnd, 0.14));
            want.add(arc(shR, elbowR, w));
            want.add(arc(elbowR, r, w));
            want.add(arc(shL, elbowL, w));
            want.add(arc(elbowL, l, w));
            // Crackling arcs leaping around the WHOLE body, 1-2 body sizes out (the show's 4-6 thick white arcs
            // that change shape every frame): from points on the torso and arms to points 0.9-2.6 blocks away.
            int leaps = 3 + Math.round(f);
            for (int k = 0; k < leaps; k++) {
                double a0 = rnd.nextDouble() * Math.PI * 2;
                double y0 = 0.3 + rnd.nextDouble() * 0.9;
                net.minecraft.world.phys.Vec3 from = ringPoint(player, a0, y0, 0.55);
                double reach = 0.9 + rnd.nextDouble() * 1.7;
                double a1 = a0 + (rnd.nextDouble() - 0.5) * 1.6;
                net.minecraft.world.phys.Vec3 to = ringPoint(player, a1, Math.min(1.3, Math.max(0.1, y0 + (rnd.nextDouble() - 0.4) * 1.4)), reach);
                net.minecraft.world.phys.Vec3 mid = from.add(to.subtract(from).scale(0.5)).add(jitter(rnd, 0.25));
                float lw = 0.045f + 0.035f * f;
                want.add(arc(from, mid, lw, 0.6f));
                want.add(arc(mid, to, lw * 0.8f, 1.3f));
            }
            // The fingertip-drawn ring: the leading hand sweeps a full circle in the plane across the body (about
            // 2.2 blocks wide, framing the caster) over the first 26 ticks and the ring then stays lit for about a second.
            if (heldTicks < RING_DRAW_TICKS + RING_HOLD_TICKS) {
                double sweep = Math.min(1.0, heldTicks / (double) RING_DRAW_TICKS);
                int segs = Math.max(1, (int) Math.round(sweep * RING_SEGMENTS));
                float rw = heldTicks < RING_DRAW_TICKS ? 0.03f : 0.03f * Math.max(0.3f,
                        1f - (heldTicks - RING_DRAW_TICKS) / (float) RING_HOLD_TICKS);
                for (int k = 0; k < segs; k++) {
                    double t0 = Math.PI * 2 * k / RING_SEGMENTS - Math.PI / 2, t1 = Math.PI * 2 * (k + 1) / RING_SEGMENTS - Math.PI / 2;
                    want.add(arc(ringInBodyPlane(player, t0, rnd), ringInBodyPlane(player, t1, rnd), rw, 0.7f));
                }
            }
            if (f > 0.15f && level.random.nextFloat() < 0.5f + f) {
                double[] from = level.random.nextBoolean() ? right : left;
                level.addParticle(new com.avatarbending.vfx.VfxParticleOptions(com.avatarbending.vfx.VfxSprite.SPARK,
                                VfxRamp.LIGHTNING, 1f, 6, 0f, 1f), from[0], from[1], from[2],
                        (level.random.nextDouble() - 0.5) * 0.3, level.random.nextDouble() * 0.15,
                        (level.random.nextDouble() - 0.5) * 0.3);
            }
        }
        java.util.List<MeshEffects.Instance> held = GLOWS.computeIfAbsent(player.getId(), k -> new java.util.ArrayList<>());
        for (int i = 0; i < want.size(); i++) {
            if (i < held.size()) {
                held.get(i).reconfigure(want.get(i));
            } else {
                MeshEffects.Instance inst = MeshEffects.hold(want.get(i), com.avatarbending.primitive.SustainedEffects.NO_ANCHOR);
                if (inst == null) break;
                held.add(inst);
            }
        }
        SEEN.add(player.getId());
    }

    /** Fire Fists' charge orb radius in blocks: small at the first tick, about head-sized when drawn (the mesh paints at roughly 0.85 of its radius) at a full charge. */
    public static float fistsOrbRadius(float charge) {
        float f = Math.max(0f, Math.min(1f, charge));
        return 0.1f + 0.7f * f;
    }

    /** Where the {@code i}-th of {@code n} ring embers sits around the orb: a spiral that turns with time and tightens as it climbs. */
    public static double[] ringOffset(double orbRadius, int i, int n, int tick) {
        double a = tick * 0.9 + i * (Math.PI * 2 / Math.max(1, n));
        double r = orbRadius * (1.25 + 0.25 * Math.sin(tick * 0.35 + i));
        return new double[] {Math.cos(a) * r, Math.sin(a * 0.5 + i) * r * 0.55, Math.sin(a) * r};
    }

    /** Fire Breathing (and its wall / smoke variants) charge without a hand: the breath gathers at mouth and chest. */
    private static boolean isBreathing(String abilityId) {
        return abilityId.startsWith("avatarbending:fire_breathing");
    }

    /** The spiral of embers circling the charge orb (a ring that grows with the charge). */
    private static void ringEmbers(ClientLevel level, AbstractClientPlayer player, int heldTicks, double[] c) {
        float f = Math.min(1f, heldTicks / (float) ChargeClock.MAX_CHARGE_TICKS);
        if (f < 0.1f) return;
        int n = VfxConfig.get().scaleParticles(2 + Math.round(f * 4f));
        double r = fistsOrbRadius(f) * 0.55;
        for (int i = 0; i < n; i++) {
            double[] o = ringOffset(r, i, n, player.tickCount);
            level.addParticle(new com.avatarbending.vfx.VfxParticleOptions(com.avatarbending.vfx.VfxSprite.EMBER,
                            fireRampOf(player), 0.55f + 0.3f * f, 6, 0f, 1f),
                    c[0] + o[0], c[1] + o[1], c[2] + o[2], -o[2] * 0.12, 0.0, o[0] * 0.12);
        }
    }

    private static double[] mouth(AbstractClientPlayer player) {
        return bodyPoint(player, 0.22, 1.5);
    }

    private static double[] chest(AbstractClientPlayer player) {
        return bodyPoint(player, 0.3, 1.1);
    }

    /** A point relative to the body: {@code ahead} along its facing, {@code up}, {@code side} to its left. */
    private static net.minecraft.world.phys.Vec3 bodyVec(AbstractClientPlayer player, double ahead, double up, double side) {
        double yaw = Math.toRadians(player.yBodyRot);
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        return new net.minecraft.world.phys.Vec3(player.getX() + fx * ahead - fz * side, player.getY() + up,
                player.getZ() + fz * ahead + fx * side);
    }

    /** Ring length, in segments, and how long it takes to be drawn and how long it then stays lit (client ticks). */
    private static final int RING_SEGMENTS = 16, RING_DRAW_TICKS = 26, RING_HOLD_TICKS = 24;
    private static final double RING_RADIUS = 0.55, RING_TILT = Math.toRadians(40);

    /** A point of the fingertip ring: a circle round the torso in the plane across the body, a little ahead of it. */
    private static net.minecraft.world.phys.Vec3 ringInBodyPlane(AbstractClientPlayer player, double angle,
                                                                 java.util.Random rnd) {
        double r = RING_RADIUS + (rnd.nextDouble() - 0.5) * 0.06;
        // Centred in front of the hands, below the head, in a plane tilted 40 degrees from the facing plane so
        // that a side or front view both see an ellipse, never an edge-on bar.
        double u = Math.cos(angle) * r;
        return bodyVec(player, 0.85 + Math.sin(RING_TILT) * u, 0.95 + Math.sin(angle) * r, Math.cos(RING_TILT) * u);
    }

    private static net.minecraft.world.phys.Vec3 ringPoint(AbstractClientPlayer player, double angle, double up, double radius) {
        return new net.minecraft.world.phys.Vec3(player.getX() + Math.cos(angle) * radius, player.getY() + up,
                player.getZ() + Math.sin(angle) * radius);
    }

    private static net.minecraft.world.phys.Vec3 jitter(java.util.Random rnd, double amount) {
        return new net.minecraft.world.phys.Vec3((rnd.nextDouble() - 0.5) * 2 * amount,
                (rnd.nextDouble() - 0.5) * 2 * amount, (rnd.nextDouble() - 0.5) * 2 * amount);
    }

    private static double[] bodyPoint(AbstractClientPlayer player, double ahead, double up) {
        double yaw = Math.toRadians(player.yBodyRot);
        return new double[]{player.getX() - Math.sin(yaw) * ahead, player.getY() + up, player.getZ() + Math.cos(yaw) * ahead};
    }

    private static com.avatarbending.ability.VfxSpec.Mesh orb(double[] at, float radius, VfxRamp ramp, float intensity) {
        return com.avatarbending.ability.VfxSpec.Mesh.of(com.avatarbending.primitive.MeshKind.ORB,
                        new net.minecraft.world.phys.Vec3(at[0], at[1], at[2]))
                .radius(radius).lifetime(4).ramp(ramp).intensity(Math.min(4f, intensity)).build();
    }

    private static com.avatarbending.ability.VfxSpec.Mesh arc(net.minecraft.world.phys.Vec3 from,
                                                             net.minecraft.world.phys.Vec3 to, float width) {
        return arc(from, to, width, 1.5f);
    }

    private static com.avatarbending.ability.VfxSpec.Mesh arc(net.minecraft.world.phys.Vec3 from,
                                                             net.minecraft.world.phys.Vec3 to, float width, float intensity) {
        net.minecraft.world.phys.Vec3 d = to.subtract(from);
        return com.avatarbending.ability.VfxSpec.Mesh.of(com.avatarbending.primitive.MeshKind.BOLT, from)
                .axis(d.lengthSqr() < 1e-6 ? new net.minecraft.world.phys.Vec3(1, 0, 0) : d)
                .length((float) Math.max(0.05, d.length())).radius(width).lifetime(3).ramp(VfxRamp.LIGHTNING)
                .intensity(intensity).build();
    }

    /** The fire colour {@code player} burns with, as far as this client knows ({@link RemoteFireLook}). */
    private static VfxRamp fireRampOf(AbstractClientPlayer player) {
        return RemoteFireLook.rampOf(player);
    }

    /** End of a client tick: gatherings whose charge ended this tick fade out. */
    public static void endTick() {
        if (GLOWS.isEmpty()) return;
        GLOWS.entrySet().removeIf(e -> {
            if (SEEN.contains(e.getKey())) return false;
            for (MeshEffects.Instance i : e.getValue()) i.release();
            return true;
        });
        SEEN.clear();
    }

    /** Declares where {@code abilityId}'s right fist is while it is being held. */
    public static void registerHoldPose(ResourceLocation abilityId, IntFunction<FistAnchor.ArmPose> poseAtHeldTick) {
        HOLD_POSES.put(abilityId, poseAtHeldTick);
    }

    /** The last charge a player held, kept so the gather glow carries through the release's cock-back to the strike tick. */
    private record Tail(String abilityId, int heldTicks, int remaining) {}
    private static final Map<Integer, Tail> TAILS = new HashMap<>();

    /**
     * Ticks the glow outlives the charge: the ability's strike beat (the release clip's full-extension
     * key, where the fire or bolt appears) plus one, so no tick between the pose and the fire shows nothing.
     */
    public static int afterglowTicks(String abilityId) {
        return Abilities.ANIMATIONS.strikeTicks(abilityId) + 1;
    }

    /** One client tick for a player who is NOT charging: keeps the last gathering lit until its strike beat. */
    public static void emitAfterglow(ClientLevel level, AbstractClientPlayer player) {
        Tail t = TAILS.get(player.getId());
        if (t == null) return;
        if (t.remaining() <= 0) {
            TAILS.remove(player.getId());
            return;
        }
        TAILS.put(player.getId(), new Tail(t.abilityId(), t.heldTicks(), t.remaining() - 1));
        emitNow(level, player, t.abilityId(), t.heldTicks());
    }

    /** One client tick of the cue for {@code player}, who has been charging for {@code heldTicks}. */
    public static void emit(ClientLevel level, AbstractClientPlayer player, String abilityId, int heldTicks) {
        TAILS.put(player.getId(), new Tail(abilityId, heldTicks, afterglowTicks(abilityId)));
        emitNow(level, player, abilityId, heldTicks);
    }

    private static void emitNow(ClientLevel level, AbstractClientPlayer player, String abilityId, int heldTicks) {
        // Combustion gathers at the forehead (CombustionVfx.charge, sent by the server): no hand or chest glow.
        if (abilityId.startsWith("avatarbending:combustion")) return;
        IntFunction<FistAnchor.ArmPose> pose = HOLD_POSES.get(new ResourceLocation(abilityId));
        // The gathering sits at the right hand held in front of the body (a fixed body-relative
        // point: robust for every hold pose). Recorder evidence showed the pose-derived fist landing
        // on the floor ahead of the caster, so that anchor is no longer used for the cue.
        double yaw = Math.toRadians(player.yBodyRot);
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        double rx = -fz, rz = fx;
        double[] fist = {player.getX() + fx * 0.5 + rx * 0.28, player.getY() + 1.1,
                player.getZ() + fz * 0.5 + rz * 0.28};
        double[] left = {player.getX() + fx * 0.45 - rx * 0.3, player.getY() + 1.05,
                player.getZ() + fz * 0.45 - rz * 0.3};
        if (abilityId.equals(com.avatarbending.ability.fire.FireStream.ID)) {
            // Fire Stream's hold has the lead palm out at shoulder height: the glow gathers on it (and
            // the jet will leave from it), not at the hip.
            fist = new double[] {player.getX() + fx * 0.85 + rx * 0.2, player.getY() + 1.3,
                    player.getZ() + fz * 0.85 + rz * 0.2};
        }
        if (!Double.isFinite(fist[0]) || !Double.isFinite(fist[1]) || !Double.isFinite(fist[2])) return;
        if (abilityId.equals(Abilities.FIRE_FISTS.id())) fist[1] -= 0.1; // the stance sits lower now
        glow(level, player, abilityId, heldTicks, fist, left);
        if (abilityId.equals(Abilities.FIRE_FISTS.id())) ringEmbers(level, player, heldTicks, fist);
        if (isBreathing(abilityId)) return; // no fist embers either: the hands stay down
        int count = ChargeEmberRamp.count(heldTicks, ChargeClock.MAX_CHARGE_TICKS);
        if (count == 0 || pose == null) return;

        int embers = VfxConfig.get().scaleParticles(count);
        float scale = ChargeEmberRamp.scale(heldTicks, ChargeClock.MAX_CHARGE_TICKS);
        RandomSource random = level.random;
        for (int i = 0; i < embers; i++) {
            // Embers (tiny glowing flecks), not flame tongues: at this size a tongue reads as a line.
            level.addParticle(new com.avatarbending.vfx.VfxParticleOptions(com.avatarbending.vfx.VfxSprite.EMBER,
                    VfxRamp.FIRE, 0.8f + scale, EMBER_LIFETIME_TICKS, FlameParticleOptions.DEFAULT_TURBULENCE, 1f),
                    fist[0] + (random.nextDouble() - 0.5) * JITTER,
                    fist[1] + (random.nextDouble() - 0.5) * JITTER,
                    fist[2] + (random.nextDouble() - 0.5) * JITTER,
                    0.0, 0.02, 0.0);
        }
    }
}
