package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.core.fire.FirePassives;
import com.avatarbending.entity.fire.FireProjectileConstruct;
import com.avatarbending.primitive.HomingMath;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.server.DelayedCasts;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.core.sound.Beat;
import com.avatarbending.sound.FireCues;
import com.avatarbending.sound.LoopingSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The R (MODIFIER) variant of {@link FireStream}. Canon: "fire missiles" / "streams that track the
 * target" (Fire spec, ability 2). Its family is {@code avatarbending:fire_stream}, so learning
 * Fire Stream teaches it, the equip list and wheel show only the root, and the cooldown and the
 * tier check are per variant id.
 *
 * <p><b>Ruling R-PROJ:</b> built on {@link FireProjectileConstruct}, the shared travelling
 * projectile - NOT the plan's synchronous homing arc resolved inside one {@code execute()}. The
 * missile is a real entity that flies for several ticks, curving toward its target at
 * {@link FireStreamCurve#TRACK_TURN_DEGREES_PER_TICK} degrees per tick (the homing lives in
 * {@code FireProjectileConstruct.stepVelocity}, the pure steering in {@link HomingMath}). It still
 * collides with the first creature or wall in its way: a pillar between the missile and its target
 * stops it.
 *
 * <p><b>Locking.</b> At the cast the nearest-to-the-crosshair living creature within
 * {@link FireStreamCurve#LOCK_RANGE} blocks and
 * {@link FireStreamCurve#LOCK_HALF_ANGLE_DEGREES} degrees of the look vector, that the caster can
 * see ({@link Targeting#cone}), is locked, so a target standing off-centre is tracked. With none in
 * the cone the missile simply flies straight along the look vector.
 *
 * <p>Labelled deviations from the spec: one missile per cast ("streams" is plural in the spec; a
 * volley would land inside one invulnerability window and not stack); damage {@link
 * FireStreamCurve#TRACK_DAMAGE} through {@code FireDamage.scale}, fire damage source, ignition only
 * on a landed hit and a 3-block impact budget, all inherited from the fireball. No charge scaling:
 * the variant is a fixed missile (the plan gave it none).
 *
 * <p>No player-emitter VFX is emitted here (the missile's own effects come from the construct's
 * emitter), so the server's fallback RELEASE phase plays the ROOT's release clip - this variant
 * needs no clip registration of its own.
 */
public class FireStreamTrack implements ServerAbility {
    public static final String ID = "avatarbending:fire_stream_track";

    @Override public String id() { return ID; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.NOVICE; }
    @Override public float chiCost() { return 10f; }
    @Override public int cooldownTicks() { return FireTimings.cooldown(id()); }
    @Override public String family() { return FireStream.ID; }
    @Override public AbilityVariant variant() { return AbilityVariant.MODIFIER; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        // The missile leaves the extended fist on the root's strike beat (same release clip).
        DelayedCasts.schedule(player.server, FireStream.STRIKE_TICKS, player, () -> {
            if (player.isRemoved() || !player.isAlive()) return;
            launch(ctx, player);
        });
    }

    private void launch(AbilityContext ctx, ServerPlayer player) {
        VfxRamp ramp = FirePassives.rampFor(ctx.state());
        LivingEntity target = lockTarget(player);

        var params = new FireProjectileConstruct.Params(
                player.getLookAngle(),
                FireStreamCurve.TRACK_SPEED,
                FireStreamCurve.TRACK_RANGE,
                FireStreamCurve.TRACK_HIT_RADIUS,
                FireDamage.scale(player, ctx.state(), FireStreamCurve.TRACK_DAMAGE),
                FireStreamCurve.TRACK_IGNITE_SECONDS,
                0,
                FireStreamCurve.TRACK_BLOCK_BUDGET,
                ramp,
                FireStreamCurve.TRACK_POWER);
        FireProjectileConstruct stream = FireProjectileConstruct.launchHoming(player, ctx.abilityId(), params,
                FireStreamCurve.trackLifeTicks(), target, FireStreamCurve.TRACK_TURN_DEGREES_PER_TICK);

        FireCues.play(player.serverLevel(), player, "fire_stream_track.cast");
        // The roar follows the travelling stream and ends when it does (impact, fizzle or expiry).
        LoopingSounds.startBeat(stream, "loop", ctx.abilityId().toString(), Beat.LOOP, FireStreamCurve.trackLifeTicks() + 2);
    }

    /**
     * The creature to track: of everything in the lock cone, the one nearest the crosshair (smallest
     * angle off the look vector; ties go to the nearer one, which {@code cone} already sorts
     * first), or null if the cone is empty.
     */
    @Nullable
    static LivingEntity lockTarget(ServerPlayer player) {
        List<LivingEntity> inCone = Targeting.cone(player, FireStreamCurve.LOCK_RANGE,
                FireStreamCurve.LOCK_HALF_ANGLE_DEGREES);
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        double[] axis = {look.x, look.y, look.z};
        LivingEntity best = null;
        double bestAngle = Double.MAX_VALUE;
        for (LivingEntity e : inCone) {
            if (e.isInvisibleTo(player)) continue; // never lock what the caster cannot see
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double angle = HomingMath.angleBetween(axis, new double[] {to.x, to.y, to.z});
            if (angle < bestAngle) {
                bestAngle = angle;
                best = e;
            }
        }
        return best;
    }
}
