package com.avatarbending.core.fire;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.VfxHandle;
import com.avatarbending.ability.fire.LightningCurve;
import com.avatarbending.ability.fire.LightningVfx;
import com.avatarbending.ability.fire.WristGrabMath;
import com.avatarbending.sound.FireCues;
import com.avatarbending.entity.fire.FireProjectileConstruct;
import net.minecraft.server.level.ServerLevel;
import com.avatarbending.entity.fire.LightningBoltConstruct;
import com.avatarbending.network.AnimationSync;
import com.avatarbending.network.ServerVfxEmitter;
import com.avatarbending.primitive.AnimationPhase;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityStruckByLightningEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Lightning's redirection stance - canon "lightning redirection", Iroh's stated path: in through
 * one arm, guided through the stomach, out the other (Fire spec, ability 13, the spec's "R"). While
 * a bender is in the stance, a bolt that would strike them is turned away outright (no damage, no
 * ignition) and a new bolt is sent back out along their look. The rules - which bolts, how many,
 * for how long - are the pure {@link LightningRedirectLedger}; this class is the Forge-event layer.
 *
 * <p><b>Which lightning can be redirected</b> (see the ledger for the contract): (1) any real
 * vanilla {@code LightningBolt} that would strike the player - {@code LightningBolt.tick} posts
 * {@link EntityStruckByLightningEvent} (through {@code ForgeEventFactory.onEntityStruckByLightning})
 * for each entity in reach, BEFORE it calls {@code Entity.thunderHit}, so cancelling the event means
 * {@code thunderHit} (the damage and the ignition) never runs (natural thunderstorms, Channeling
 * tridents, {@code /summon}, other mods' bolts); (2) this mod's own cast bolts, which never raise that event
 * and ask {@link #redirect} directly from {@code LightningBoltConstruct}. NOT redirectable: a bolt
 * that was itself redirected (so two benders cannot ping-pong), and everything that is not
 * lightning. The fire a vanilla bolt sets on the BLOCKS around its strike point is vanilla's and is
 * not undone: the stance protects the bender, not the landscape.
 *
 * <p><b>Flow.</b> The caught charge is held in the body for {@link LightningCurve#REDIRECT_DELAY_TICKS} ticks:
 * a bright arc runs from the catching hand through the stomach to the out-hand ({@code LightningVfx.arcHead}),
 * then the new bolt leaves the out-hand along the bender's look at that moment.
 *
 * <p><b>Bounds.</b> Server-authoritative, a fixed number of ticks and a fixed number of absorbed
 * strikes (both set by the ability from {@code LightningCurve}); the stance ends on expiry, on
 * its last absorb (after a short grace that swallows the same bolt's repeat strikes), on death, on
 * logout, on a dimension change and when the server stops. A vanilla bolt strikes an entity on several
 * flashes over ~30 ticks, so once a stance is over (by time, or spent) the ledger still remembers the
 * bolts it absorbed for {@link LightningRedirectLedger#SEEN_LINGER_TICKS} ticks and swallows their
 * later flashes (no damage, no second reflection); any other bolt lands. The stance's sustained effect is
 * stopped on every one of those paths (and a client drops it anyway after its 10 s lease).
 * Game-tick time is the level's {@code getGameTime()}, so it does not depend on the player ticking.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class LightningRedirectHandler {

    private static final LightningRedirectLedger LEDGER = new LightningRedirectLedger();
    /** The running sustained effect of each stance, stopped whenever the stance ends. */
    private static final Map<UUID, VfxHandle> EFFECTS = new HashMap<>();
    /**
     * A caught charge on its way through the body: the new bolt leaves the out-hand
     * {@link LightningCurve#REDIRECT_DELAY_TICKS} ticks after the catch. Kept apart from the stance (a bolt
     * caught on the stance's last tick still goes out) and ticked by the SERVER tick, so it does not depend
     * on the player's own tick.
     */
    private record Release(ServerPlayer player, long caughtAt, float damage, int generation) {}
    private static final List<Release> RELEASES = new ArrayList<>();
    /** Stamped on the effects the stance emits (it is the redirect variant's id). */
    private static final ResourceLocation REDIRECT_ID =
            new ResourceLocation(AvatarBending.MODID, "lightning_redirect");

    /** Stances that have already used their wrist grab (cleared when the stance starts or ends). */
    private static final java.util.Set<UUID> GRABBED = new java.util.HashSet<>();

    private LightningRedirectHandler() {}

    /**
     * The wrist grab (Iroh vs Azula, show part4_2 8:17-8:21): called as {@code caster} starts a bolt with
     * {@code params}. If a bender in the redirection stance within {@link WristGrabMath#REACH} blocks is the
     * one it is aimed at, they seize the caster's wrist and force the arm up: the bolt leaves
     * {@link WristGrabMath#DEFLECT_DEGREES} degrees upward instead of at them (no damage to the stance user,
     * no redirect bolt: it is a melee counter). Once per stance. Returns the params the bolt must use.
     */
    public static Grab wristGrab(ServerPlayer caster, FireProjectileConstruct.Params params) {
        if (!(caster.level() instanceof ServerLevel level) || !caster.isAlive()) return new Grab(params, null);
        Vec3 eye = caster.getEyePosition();
        double[] dir = {params.direction().x, params.direction().y, params.direction().z};
        for (ServerPlayer user : level.players()) {
            if (user == caster || !user.isAlive() || user.isSpectator()) continue;
            if (user.distanceToSqr(caster) > WristGrabMath.REACH * WristGrabMath.REACH) continue;
            if (!isActive(user) || GRABBED.contains(user.getUUID())) continue;
            Vec3 chest = user.position().add(0, user.getBbHeight() * 0.6, 0);
            if (!WristGrabMath.aimedAt(dir, new double[] {eye.x, eye.y, eye.z}, new double[] {chest.x, chest.y, chest.z})) continue;
            GRABBED.add(user.getUUID());
            double[] up = WristGrabMath.raise(dir, WristGrabMath.DEFLECT_DEGREES);
            Vec3 newDir = new Vec3(up[0], up[1], up[2]);
            Vec3 wrist = eye.add(params.direction().scale(0.5)).add(0, -0.3, 0);
            new ServerVfxEmitter(user, REDIRECT_ID).play(LightningVfx.wristGrab(wrist, newDir));
            AnimationSync.broadcastPhase(user, REDIRECT_ID.toString(), AnimationPhase.MODIFIER);
            FireCues.play(level, wrist, "lightning_redirect.cast");
            return new Grab(new FireProjectileConstruct.Params(newDir, params.speed(), params.range(), params.hitRadius(),
                    params.damage(), params.igniteSeconds(), params.blockIgniteRadius(), params.blockBudget(),
                    params.ramp(), params.power()), user.getUUID());
        }
        return new Grab(params, null);
    }

    /** The outcome of {@link #wristGrab}: the params the bolt must use and, if grabbed, the stance user the bolt must never touch. */
    public record Grab(FireProjectileConstruct.Params params, @Nullable UUID grabber) {}

    /** Caught charges still running through {@code player}'s body (for GameTests). */
    public static int pendingReleases(ServerPlayer player) {
        return (int) RELEASES.stream().filter(r -> r.player() == player).count();
    }

    /** Whether the stance's wrist grab has been used (for GameTests). */
    public static boolean grabUsed(ServerPlayer player) { return GRABBED.contains(player.getUUID()); }

    /**
     * Puts {@code player} into the stance (replacing any running one).
     *
     * @param scaledDamage the reflected bolt's damage, already through {@code FireDamage.scale}
     * @param effect       the stance's running sustained effect (anchored on the player), stopped
     *                     whenever the stance ends; may be null
     */
    public static void activate(ServerPlayer player, int durationTicks, int absorbs, float scaledDamage,
                                @Nullable VfxHandle effect) {
        endStance(player.getUUID()); // replaces a running stance and stops its effect
        GRABBED.remove(player.getUUID());
        LEDGER.activate(player.getUUID(), gameTime(player), durationTicks, absorbs, scaledDamage);
        if (effect != null) EFFECTS.put(player.getUUID(), effect);
    }

    /** Whether {@code player} is in a stance that can still turn a strike away. */
    public static boolean isActive(ServerPlayer player) {
        return LEDGER.isActive(player.getUUID(), gameTime(player));
    }

    /** Whether the stance's sustained effect is running (for GameTests). */
    public static boolean effectRunning(ServerPlayer player) {
        VfxHandle fx = EFFECTS.get(player.getUUID());
        return fx != null && !fx.isStopped();
    }

    /**
     * A strike by {@code boltId} (of the given generation) on {@code defender}: whether the stance
     * turns it away. When it does, the caller must deal no damage and apply no ignition; for a NEW
     * bolt this also sends the return bolt out along the defender's look. Dead and spectating
     * players are not in a stance.
     */
    public static boolean redirect(ServerPlayer defender, UUID boltId, int generation) {
        return redirect(defender, boltId, generation, null);
    }

    /**
     * {@link #redirect(ServerPlayer, UUID, int)} knowing the direction the strike travelled (null:
     * it came from straight ahead of the bender), which the body arc's incoming stroke follows.
     */
    public static boolean redirect(ServerPlayer defender, UUID boltId, int generation, @Nullable Vec3 incoming) {
        if (!defender.isAlive() || defender.isSpectator()) return false;
        UUID id = defender.getUUID();
        long now = gameTime(defender);
        LightningRedirectLedger.Outcome outcome = LEDGER.absorb(id, boltId, generation, now);
        switch (outcome.verdict()) {
            case NOT_ACTIVE, NOT_REDIRECTABLE -> {
                return false;
            }
            case ABSORBED_REPEAT -> {
                return true;
            }
            case ABSORBED_NEW -> {
                Vec3 look = defender.getLookAngle();
                Vec3 in = incoming != null && incoming.lengthSqr() > 1e-9 ? incoming : look.scale(-1.0);
                new ServerVfxEmitter(defender, REDIRECT_ID)
                        .play(LightningVfx.absorb(defender.position(), defender.getYRot(), in));
                // The caught charge runs through the body; the new bolt leaves the out-hand after the delay.
                RELEASES.add(new Release(defender, now, outcome.damage(), generation));
                AnimationSync.broadcastPhase(defender, REDIRECT_ID.toString(), AnimationPhase.MODIFIER);
                if (!LEDGER.isActive(id, now)) stopEffect(id); // spent: the glow ends now, the grace only swallows repeats
                return true;
            }
        }
        return false;
    }

    // ---- Forge events ------------------------------------------------------------------------

    /**
     * A real vanilla bolt (or another mod's) strikes a player: if they are in the stance, cancel
     * it (so {@code LightningBolt.tick} never calls {@code Entity.thunderHit}: no damage, no fire)
     * and send a bolt back.
     * HIGH priority so the stance decides before other listeners; a bolt another listener already
     * cancelled is left alone (receiveCanceled is false).
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onStruck(EntityStruckByLightningEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        // A vanilla bolt is generation 0 by definition.
        if (redirect(player, event.getLightning().getUUID(), 0)) event.setCanceled(true);
    }

    /** Ends a stance that has run out (or been spent and is past its grace): stops its effect. */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        UUID id = player.getUUID();
        if (LEDGER.isOver(id, gameTime(player))) {
            LEDGER.expire(id); // stops protecting; keeps the absorbed bolts' ids for their later flashes
            stopEffect(id);
        }
    }

    /**
     * Runs every caught charge: draws its arc through the body each tick and, on the delay's last tick,
     * sends the new bolt out of the out-hand along the bender's look at that moment. A bender who died,
     * left or is gone by then sends nothing.
     */
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || RELEASES.isEmpty()) return;
        RELEASES.removeIf(r -> {
            ServerPlayer p = r.player();
            if (!p.isAlive() || p.isRemoved() || p.isSpectator()) return true;
            int elapsed = (int) (gameTime(p) - r.caughtAt());
            if (elapsed >= LightningCurve.REDIRECT_DELAY_TICKS) {
                LightningBoltConstruct.reflect(p, REDIRECT_ID, r.damage(), r.generation());
                new ServerVfxEmitter(p, REDIRECT_ID).play(LightningVfx.release(
                        LightningVfx.outTip(p.position(), p.getYRot()), p.getLookAngle()));
                return true;
            }
            if (elapsed >= 0) {
                new ServerVfxEmitter(p, REDIRECT_ID).play(LightningVfx.arcHead(p.position(), p.getYRot(), elapsed));
            }
            return false;
        });
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            endStance(player.getUUID());
            RELEASES.removeIf(r -> r.player() == player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            endStance(player.getUUID());
            RELEASES.removeIf(r -> r.player() == player);
        }
    }

    @SubscribeEvent
    public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            endStance(player.getUUID());
            RELEASES.removeIf(r -> r.player() == player);
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (VfxHandle fx : EFFECTS.values()) fx.stop();
        EFFECTS.clear();
        RELEASES.clear();
        LEDGER.clear();
        GRABBED.clear();
    }

    // ---- internals ---------------------------------------------------------------------------

    private static void endStance(UUID player) {
        GRABBED.remove(player);
        LEDGER.end(player);
        stopEffect(player);
    }

    private static void stopEffect(UUID player) {
        VfxHandle fx = EFFECTS.remove(player);
        if (fx != null) fx.stop();
    }

    private static long gameTime(ServerPlayer player) {
        return player.serverLevel().getGameTime();
    }
}
