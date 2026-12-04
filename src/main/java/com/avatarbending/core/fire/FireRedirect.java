package com.avatarbending.core.fire;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.fire.FireRedirectMath;
import com.avatarbending.ability.fire.FireRedirectVfx;
import com.avatarbending.ability.fire.FlameShield;
import com.avatarbending.entity.fire.FireProjectileConstruct;
import com.avatarbending.entity.fire.FireRedirectBlast;
import com.avatarbending.network.AnimationSync;
import com.avatarbending.network.ServerVfxEmitter;
import com.avatarbending.primitive.AnimationPhase;
import com.avatarbending.primitive.ProjectileMath;
import com.avatarbending.core.sound.Beat;
import com.avatarbending.sound.FireCues;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * Iroh-style fire redirection: the flame shield's PARRY. A fire projectile of another bender that meets a
 * deflection shield during the shield's first {@link FireRedirectMath#PARRY_WINDOW_TICKS} ticks is not
 * swallowed: the open palm catches it, a fire ribbon swings it round the body for
 * {@link FireRedirectMath#SWING_TICKS} ticks, and a punch sends it back along the caster's look as a blast
 * {@link FireRedirectMath#SIZE_MULT} times the size and damage, owned by the redirector.
 *
 * <p><b>Design choice (labelled).</b> The flame_shield family has all three variant keys taken (L hold = deflection
 * shield, R = wall, shift = sphere), so a new variant would need a new input. A timed parry on the L shield
 * fits the existing scheme: raise the shield just as the attack arrives (the canon timing of a catch), and a
 * shield that is already up simply absorbs as before. Bounds: one catch per shield, the redirected blast
 * is not catchable again (so two parrying benders cannot ping-pong), lightning is never caught (Master gate),
 * and the swing is a fixed number of ticks. A redirector who dies, leaves or changes dimension sends nothing.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class FireRedirect {

    /** Stamped on the effects and on the returned blast; also the pseudo id of the catch-swing-throw clip. */
    public static final ResourceLocation PARRY_ID = new ResourceLocation(AvatarBending.MODID, "flame_shield_parry");

    private record Swing(ServerPlayer player, long caughtAt, FireProjectileConstruct.Params caught) {}
    private static final List<Swing> SWINGS = new ArrayList<>();

    private FireRedirect() {}

    /** Whether {@code fire} may be parried: a projectile that is itself a returned blast is not (no ping-pong). */
    public static boolean parryable(FireProjectileConstruct fire) {
        return !(fire instanceof FireRedirectBlast) && fire.params() != null;
    }

    /**
     * Catches {@code fire} for {@code redirector}: the original is removed (no damage, no ignition) and the
     * swing starts. The caller has checked the window and {@link #parryable}.
     */
    public static void parry(ServerPlayer redirector, FireProjectileConstruct fire) {
        FireProjectileConstruct.Params params = fire.params();
        if (params == null) return;
        ServerLevel level = redirector.serverLevel();
        Vec3 palm = world(redirector, FireRedirectMath.arcPoint(0.0));
        new ServerVfxEmitter(redirector, PARRY_ID).play(FireRedirectVfx.catchFlash(palm, params.ramp()));
        FireCues.playBeat(level, palm, FlameShield.ID, Beat.ABSORB);
        AnimationSync.broadcastPhase(redirector, PARRY_ID.toString(), AnimationPhase.RELEASE);
        fire.discard(); // caught in the palm: no fizzle, the ribbon carries the fire on
        SWINGS.add(new Swing(redirector, level.getGameTime(), params));
    }

    /** Swings in progress (for GameTests). */
    public static int swingCount() { return SWINGS.size(); }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || SWINGS.isEmpty()) return;
        SWINGS.removeIf(s -> {
            ServerPlayer p = s.player();
            if (!p.isAlive() || p.isRemoved() || p.isSpectator()) return true;
            int elapsed = (int) (p.serverLevel().getGameTime() - s.caughtAt());
            if (elapsed >= FireRedirectMath.SWING_TICKS) {
                throwBack(p, s.caught());
                return true;
            }
            if (elapsed >= 0) {
                new ServerVfxEmitter(p, PARRY_ID).play(FireRedirectVfx.swing(elapsed, s.caught().ramp(),
                        local -> world(p, local)));
            }
            return false;
        });
    }

    /** The punch: the blast leaves along the caster's look as it is now. */
    static void throwBack(ServerPlayer p, FireProjectileConstruct.Params caught) {
        ServerLevel level = p.serverLevel();
        Vec3 look = p.getLookAngle();
        double speed = FireRedirectMath.BLAST_SPEED;
        double range = FireRedirectMath.BLAST_RANGE;
        var params = new FireProjectileConstruct.Params(look, speed, range,
                FireRedirectMath.blastHitRadius(caught.hitRadius()), FireRedirectMath.blastDamage(caught.damage()),
                Math.max(caught.igniteSeconds(), 3), caught.blockIgniteRadius(), caught.blockBudget(), caught.ramp(),
                FireRedirectMath.blastPower(caught.power()));
        FireRedirectBlast.launchBlast(p, PARRY_ID, params, ProjectileMath.lifeTicksFor(range, speed, 10));
        Vec3 fist = p.getEyePosition().add(look.scale(FireProjectileConstruct.MUZZLE_OFFSET));
        new ServerVfxEmitter(p, PARRY_ID).play(FireRedirectVfx.throwFlash(fist, look, caught.ramp()));
        FireCues.play(level, p, "flame_shield.cast");
    }

    /** Body-local {right, up, forward} to world space for {@code p} (feet origin, look yaw). */
    static Vec3 world(ServerPlayer p, double[] local) {
        double yaw = Math.toRadians(p.getYRot());
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        double rx = -Math.cos(yaw), rz = -Math.sin(yaw);
        return new Vec3(p.getX() + rx * local[0] + fx * local[2], p.getY() + local[1],
                p.getZ() + rz * local[0] + fz * local[2]);
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) SWINGS.removeIf(s -> s.player() == player);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) SWINGS.removeIf(s -> s.player() == player);
    }

    @SubscribeEvent
    public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) SWINGS.removeIf(s -> s.player() == player);
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) { SWINGS.clear(); }
}
