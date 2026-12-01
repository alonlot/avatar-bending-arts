package com.avatarbending.world.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.temple.TierLadder;
import com.avatarbending.core.air.temple.TrialAttempt;
import com.avatarbending.core.air.temple.TrialAttempt.Outcome;
import com.avatarbending.core.air.temple.TrialKind;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The server-side trial tracker for the thirty-six tiers (spec 4; ruling R-TIERS). Blocks
 * report events here; this class owns each player's one running {@link TrialAttempt}, records a
 * passed tier in 4A's AirState, promotes to Adept (R-ADEPT), and awakens a non-bender who passes
 * the gates (spec 4 stage 1, master spec 8). In-flight attempts are deliberately transient: a
 * restart or logout abandons them, which costs the player one retry and nothing else.
 *
 * Spec 8: a temple-barred player cannot start (or continue) a ladder trial -- "the tier ladder
 * pauses" -- but may still meditate, because meditation is canon's road back.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class AirTrialTracker {
    public enum BeginResult { STARTED, PRACTICE, BUSY, BARRED, NOT_AN_AIRBENDER, ALL_CLEARED }

    private record Active(TrialAttempt attempt, ResourceKey<Level> dimension, BlockPos anchor,
                          boolean practice, float relief) {}

    private static final Map<UUID, Active> ACTIVE = new ConcurrentHashMap<>();
    private static final Map<UUID, Outcome> LAST = new ConcurrentHashMap<>();
    private static final double MAX_DISTANCE_SQR = 64.0 * 64.0;
    private static final double MEDITATION_DRIFT = 0.8;
    public static final int RELIEF_INTERVAL = 100;
    /** Attachment removed per 100 still ticks (4A's units; Zephyr Yard mats double it). */
    public static final float RELIEF_PER_INTERVAL = 1.0f;

    private AirTrialTracker() {}

    public static BeginResult begin(ServerPlayer player, TrialKind kind, BlockPos anchor) {
        return begin(player, kind, anchor, 1f);
    }

    public static BeginResult begin(ServerPlayer player, TrialKind kind, BlockPos anchor, float relief) {
        UUID id = player.getUUID();
        if (ACTIVE.containsKey(id)) {
            say(player, "busy");
            return BeginResult.BUSY;
        }
        Element element = AirAccess.element(player);
        boolean practice = false;
        int level;
        if (element == Element.NONE) {
            if (kind != TrialKind.GATES) {
                say(player, "not_airbender");
                return BeginResult.NOT_AN_AIRBENDER;
            }
            level = 0; // the awakening run
        } else if (element != Element.AIR) {
            say(player, "not_airbender");
            return BeginResult.NOT_AN_AIRBENDER;
        } else {
            level = TierLadder.nextLevel(kind, i -> AirAccess.isTierCleared(player, i));
            boolean barred = AirAccess.isBarred(player);
            if (barred || level < 0) {
                if (kind != TrialKind.MEDITATION) {
                    say(player, barred ? "barred" : "all_cleared");
                    return barred ? BeginResult.BARRED : BeginResult.ALL_CLEARED;
                }
                practice = true;
                if (level < 0) level = TierLadder.LEVELS - 1;
            }
        }
        TrialAttempt attempt = new TrialAttempt(kind, level, player.level().getGameTime());
        ACTIVE.put(id, new Active(attempt, player.level().dimension(), anchor.immutable(), practice, relief));
        LAST.remove(id);
        player.displayClientMessage(Component.translatable(
                practice ? "message.avatarbending.air_trial.practice" : "message.avatarbending.air_trial.begin",
                Component.translatable("trial.avatarbending." + kind.serializedName()), level + 1,
                TierLadder.index(kind, level) + 1), true);
        TempleSfx.play(player.level(), anchor, TempleSfx.Moment.TRIAL_BEGUN);
        return practice ? BeginResult.PRACTICE : BeginResult.STARTED;
    }

    public static void onContact(ServerPlayer p, TrialKind kind) {
        Active a = matching(p, kind);
        if (a != null) settle(p, a, a.attempt().contact());
    }

    public static void onCheckpoint(ServerPlayer p, TrialKind kind, int index) {
        Active a = matching(p, kind);
        if (a == null) return;
        if (kind == TrialKind.WIND_HALLWAY_GLIDE && !AirAccess.isGliding(p)) {
            say(p, "not_gliding");
            settle(p, a, a.attempt().contact());
            return;
        }
        int before = a.attempt().progress();
        Outcome o = a.attempt().checkpoint(index);
        if (o == Outcome.RUNNING && a.attempt().progress() > before) progress(p, a);
        settle(p, a, o);
    }

    public static void onFinish(ServerPlayer p, TrialKind kind) {
        Active a = matching(p, kind);
        if (a == null) return;
        Outcome o = a.attempt().finish(p.level().getGameTime());
        if (o == Outcome.RUNNING) say(p, "missed_checkpoints");
        settle(p, a, o);
    }

    /** An airball goal or an extinguished straw fire. */
    public static void onPoint(ServerPlayer p, TrialKind kind) {
        Active a = matching(p, kind);
        if (a == null) return;
        Outcome o = a.attempt().point();
        if (o == Outcome.RUNNING) progress(p, a);
        settle(p, a, o);
    }

    public static void onIgnited(ServerPlayer p) {
        Active a = matching(p, TrialKind.STRAW_BUNDLE);
        if (a != null) settle(p, a, a.attempt().ignited());
    }

    /** Called every server tick per player; GameTests call it directly for detached players. */
    public static void tick(ServerPlayer p) {
        Active a = ACTIVE.get(p.getUUID());
        if (a == null) return;
        TrialAttempt t = a.attempt();
        long now = p.level().getGameTime();
        if (p.level().dimension() != a.dimension()
                || p.distanceToSqr(Vec3.atCenterOf(a.anchor())) > MAX_DISTANCE_SQR) {
            settle(p, a, t.abandon());
            return;
        }
        if (!a.practice() && AirAccess.isBarred(p)) {
            say(p, "paused");
            settle(p, a, t.abandon());
            return;
        }
        double dx = p.getX() - (a.anchor().getX() + 0.5);
        double dz = p.getZ() - (a.anchor().getZ() + 0.5);
        switch (t.kind()) {
            case BAGUA_CIRCLE -> {
                int before = t.progress();
                Outcome o = t.circle(Math.sqrt(dx * dx + dz * dz), Math.atan2(dz, dx));
                if (o == Outcome.RUNNING && t.progress() > before) progress(p, a);
                if (o.terminal()) {
                    settle(p, a, o);
                    return;
                }
            }
            case MEDITATION -> {
                double dy = p.getY() - a.anchor().getY();
                if (Math.sqrt(dx * dx + dz * dz) > MEDITATION_DRIFT || Math.abs(dy) > 0.6) {
                    settle(p, a, t.moved());
                    return;
                }
                long elapsed = now - t.startTick();
                if (elapsed > 0 && elapsed % RELIEF_INTERVAL == 0) {
                    AirAccess.reduceAttachment(p, RELIEF_PER_INTERVAL * a.relief()); // spec 2: cleared by meditating
                }
            }
            default -> { }
        }
        settle(p, a, t.tick(now));
    }

    public static Optional<TrialAttempt> active(ServerPlayer p) {
        Active a = ACTIVE.get(p.getUUID());
        return a == null ? Optional.empty() : Optional.of(a.attempt());
    }

    public static Optional<Outcome> lastOutcome(ServerPlayer p) {
        return Optional.ofNullable(LAST.get(p.getUUID()));
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer sp) tick(sp);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ACTIVE.remove(event.getEntity().getUUID());
    }

    // ------------------------------------------------------------------------------------------

    private static Active matching(ServerPlayer p, TrialKind kind) {
        Active a = ACTIVE.get(p.getUUID());
        return a != null && a.attempt().kind() == kind ? a : null;
    }

    private static void settle(ServerPlayer p, Active a, Outcome o) {
        if (!o.terminal()) return;
        if (!ACTIVE.remove(p.getUUID(), a)) return;
        LAST.put(p.getUUID(), o);
        if (o == Outcome.PASSED) {
            if (a.practice()) {
                say(p, "practice_done");
                TempleSfx.play(p.level(), p.blockPosition(), TempleSfx.Moment.TIER_CLEARED);
            } else {
                recordPass(p, a.attempt());
            }
            return;
        }
        say(p, o.name().toLowerCase(Locale.ROOT));
        TempleSfx.play(p.level(), p.blockPosition(), TempleSfx.Moment.TRIAL_FAILED);
    }

    private static void recordPass(ServerPlayer p, TrialAttempt attempt) {
        Optional<BenderState> maybe = AirAccess.bender(p);
        if (maybe.isEmpty()) return;
        BenderState state = maybe.get();
        boolean awakened = false;
        if (state.getElement() == Element.NONE && attempt.kind() == TrialKind.GATES) {
            // Master spec 8: completing the awakening trial awakens one element, permanently.
            awakened = state.awaken(Element.AIR);
            state.setTier(MasteryTier.NOVICE);
        }
        if (state.getElement() != Element.AIR) return;
        int index = TierLadder.index(attempt.kind(), attempt.level());
        AirAccess.clearTier(p, index);                     // R-AWAKENTIER: the awakening run counts
        MasteryTier before = state.getTier();
        state.setTier(TierLadder.rankAfter(AirAccess.clearedTierCount(p), before));
        BenderCapability.sync(p);
        AirAccess.sync(p);
        if (awakened) {
            p.displayClientMessage(Component.translatable("message.avatarbending.air_trial.awakened"), false);
            TempleSfx.play(p.level(), p.blockPosition(), TempleSfx.Moment.AWAKENING);
        } else {
            TempleSfx.play(p.level(), p.blockPosition(), TempleSfx.Moment.TIER_CLEARED);
        }
        p.displayClientMessage(Component.translatable("message.avatarbending.air_trial.tier_cleared",
                index + 1, AirAccess.clearedTierCount(p)), false);
        if (before == MasteryTier.NOVICE && state.getTier() == MasteryTier.ADEPT) {
            p.displayClientMessage(Component.translatable("message.avatarbending.air_trial.adept"), false);
        }
    }

    private static void progress(ServerPlayer p, Active a) {
        p.displayClientMessage(Component.translatable("message.avatarbending.air_trial.progress",
                a.attempt().progress(), a.attempt().params().required()), true);
    }

    private static void say(ServerPlayer p, String key) {
        p.displayClientMessage(Component.translatable("message.avatarbending.air_trial." + key), true);
    }
}
