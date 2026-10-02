package com.avatarbending.core.fire;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.VfxHandle;
import com.avatarbending.ability.fire.LightningVfx;
import com.avatarbending.entity.fire.LightningBoltConstruct;
import com.avatarbending.network.ServerVfxEmitter;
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

import java.util.HashMap;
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
 * vanilla {@code LightningBolt} that would strike the player - Forge posts
 * {@link EntityStruckByLightningEvent} from {@code Entity.thunderHit} BEFORE any damage or
 * ignition, and cancelling it prevents both (natural thunderstorms, Channeling tridents,
 * {@code /summon}, other mods' bolts); (2) this mod's own cast bolts, which never raise that event
 * and ask {@link #redirect} directly from {@code LightningBoltConstruct}. NOT redirectable: a bolt
 * that was itself redirected (so two benders cannot ping-pong), and everything that is not
 * lightning. The fire a vanilla bolt sets on the BLOCKS around its strike point is vanilla's and is
 * not undone: the stance protects the bender, not the landscape.
 *
 * <p><b>Bounds.</b> Server-authoritative, a fixed number of ticks and a fixed number of absorbed
 * strikes (both set by the ability from {@code LightningCurve}); the stance ends on expiry, on
 * its last absorb (after a short grace that swallows the same bolt's repeat strikes), on death, on
 * logout, on a dimension change and when the server stops. The stance's sustained effect is
 * stopped on every one of those paths (and a client drops it anyway after its 10 s lease).
 * Game-tick time is the level's {@code getGameTime()}, so it does not depend on the player ticking.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class LightningRedirectHandler {

    private static final LightningRedirectLedger LEDGER = new LightningRedirectLedger();
    /** The running sustained effect of each stance, stopped whenever the stance ends. */
    private static final Map<UUID, VfxHandle> EFFECTS = new HashMap<>();
    /** Stamped on the effects the stance emits (it is the redirect variant's id). */
    private static final ResourceLocation REDIRECT_ID =
            new ResourceLocation(AvatarBending.MODID, "lightning_redirect");

    private LightningRedirectHandler() {}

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
                LightningBoltConstruct.reflect(defender, REDIRECT_ID, outcome.damage(), generation);
                Vec3 chest = defender.position().add(0.0, defender.getBbHeight() * 0.6, 0.0);
                new ServerVfxEmitter(defender, REDIRECT_ID).play(LightningVfx.absorb(chest));
                if (!LEDGER.isActive(id, now)) stopEffect(id); // spent: the glow ends now, the grace only swallows repeats
                return true;
            }
        }
        return false;
    }

    // ---- Forge events ------------------------------------------------------------------------

    /**
     * A real vanilla bolt (or another mod's) strikes a player: if they are in the stance, cancel
     * it (so {@code Entity.thunderHit} does no damage and sets no fire) and send a bolt back.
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
        if (LEDGER.isOver(player.getUUID(), gameTime(player))) endStance(player.getUUID());
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) endStance(player.getUUID());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) endStance(player.getUUID());
    }

    @SubscribeEvent
    public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) endStance(player.getUUID());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (VfxHandle fx : EFFECTS.values()) fx.stop();
        EFFECTS.clear();
        LEDGER.clear();
    }

    // ---- internals ---------------------------------------------------------------------------

    private static void endStance(UUID player) {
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
