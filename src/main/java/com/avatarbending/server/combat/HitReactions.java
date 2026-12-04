package com.avatarbending.server.combat;

import com.avatarbending.AvatarBending;
import com.avatarbending.config.CombatConfig;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.ChargeClock;
import com.avatarbending.core.Element;
import com.avatarbending.core.combat.HitReaction;
import com.avatarbending.core.combat.ImpactFlash;
import com.avatarbending.core.combat.ReactionClassifier;
import com.avatarbending.core.combat.ReactionMotion;
import com.avatarbending.core.combat.ReactionPhase;
import com.avatarbending.core.combat.ReactionPolicy;
import com.avatarbending.core.combat.ReactionTimeline;
import com.avatarbending.network.CCancelChargePacket;
import com.avatarbending.network.Net;
import com.avatarbending.network.combat.SHitFlashPacket;
import com.avatarbending.network.combat.SImpactFlashPacket;
import com.avatarbending.network.combat.SReactionPacket;
import com.avatarbending.npc.NpcBenderEntity;
import com.avatarbending.sound.LoopingSounds;
import com.avatarbending.world.earth.EarthSoundCues;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Hit reactions of players and mobs (fight-feel SPEC 1.3): flinch, skid, knockdown and trap.
 *
 * <p>Two ways in. A damage handler for the six bending damage types classifies the hit from its
 * damage ({@link ReactionClassifier}) unless an ability {@linkplain #markNext marked} the reaction
 * of its next hit; the reaction is applied at the end of the same server tick, after the ability
 * gave its own knockback, so a flinch or a skid only tops that push up to the minimum distance and
 * never doubles it (a knockdown replaces the velocity, see {@link ReactionMotion}); a body with full
 * knockback resistance is not moved at all. Abilities can
 * also call {@link #apply} and {@link #trap} directly.
 *
 * <p>State is a server-side map keyed by entity id, ticked at the end of each server tick and
 * cleaned on death, unload and server stop. While a body is down or trapped,
 * {@link #isIncapacitated} is true (casting is refused: {@code AbilityCaster.canAct}, the NPC
 * caster), its movement speed carries a transient modifier removed at get-up, and a mob's move,
 * look and jump goals are switched off. Every phase change is sent to the clients tracking the
 * body ({@link SReactionPacket}).
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class HitReactions {
    private static final UUID SLOW_ID = UUID.fromString("5d3f2b1e-7a64-4c0e-9b7a-3f1a9c2e6d41");
    /** Name of the transient movement-speed modifier a down or trapped body carries. */
    public static final String SLOW_MODIFIER_NAME = "avatarbending_reaction_slow";
    /** Speed multiplier lost while lying (down) and while held (trap: no walking at all). */
    private static final double DOWN_SLOW = -0.9;
    private static final double TRAP_SLOW = -1.0;
    /** A trapped player further than this from the anchor is put back (blocks). */
    private static final double TRAP_PLAYER_SLACK = 0.35;
    /** A marked reaction not used within this many ticks is dropped. */
    private static final int MARK_LIFETIME = 20;
    /** At most one body flash per this many ticks per entity, so a stream does not strobe. */
    private static final int FLASH_GAP = 4;

    private static final class State {
        final LivingEntity entity;
        ReactionTimeline timeline;
        Vec3 anchor;
        boolean slowed;
        boolean paused;

        State(LivingEntity entity, ReactionTimeline timeline) {
            this.entity = entity;
            this.timeline = timeline;
            this.anchor = entity.position();
        }
    }

    private record Mark(HitReaction kind, long expires) {}

    private record Pending(LivingEntity target, HitReaction kind, @Nullable Vec3 from, Element element, int trapTicks) {}

    private static final Map<Integer, State> STATES = new HashMap<>();
    private static final Map<Integer, Mark> MARKS = new HashMap<>();
    private static final Map<Integer, Long> RECOVERED = new HashMap<>();
    private static final Map<Integer, Long> LAST_FLASH = new HashMap<>();
    private static final List<Pending> PENDING = new ArrayList<>();

    private HitReactions() {}

    // ------------------------------------------------------------------------------------ API

    /**
     * Starts a reaction now. Flinch and skid top the body's current velocity up to their minimum
     * push; a knockdown replaces it. Refused (false) while a reaction that cannot be replaced runs,
     * and for a dead body.
     *
     * @param from where the hit came from (null = push opposite to where the body looks)
     */
    public static boolean apply(LivingEntity target, HitReaction kind, @Nullable Vec3 from, Element element) {
        return start(target, kind, from, element, ReactionTimeline.TRAP_MIN);
    }

    /** Holds {@code target} in place for {@code ticks} (clamped to 60-120), then a 12-tick break-out burst. */
    public static boolean trap(LivingEntity target, int ticks) {
        return start(target, HitReaction.TRAP, null, Element.NONE, ticks);
    }

    /**
     * Ends a trap held by {@link #trap} now (the binding broke or ran out): the body is released and the
     * 12-tick break-out burst plays. No effect when {@code target} is not trapped.
     */
    public static boolean untrap(LivingEntity target) {
        if (target.level().isClientSide) return false;
        State s = STATES.get(target.getId());
        if (s == null || s.entity != target || !s.timeline.endTrap()) return false;
        enterPhase(s);
        return true;
    }

    /** Forces the reaction of the next bending hit {@code target} takes (within one second). */
    public static void markNext(LivingEntity target, HitReaction kind) {
        if (target.level().isClientSide) return;
        MARKS.put(target.getId(), new Mark(kind, target.level().getGameTime() + MARK_LIFETIME));
    }

    /**
     * Changes the reaction already queued this tick for {@code target} (an ability that applies its own
     * motion right after the hit, where {@link #markNext} would come too late). No effect when nothing
     * is queued for it.
     */
    public static void overrideQueued(LivingEntity target, HitReaction kind) {
        if (target.level().isClientSide) return;
        for (int i = 0; i < PENDING.size(); i++) {
            Pending p = PENDING.get(i);
            if (p.target() == target) PENDING.set(i, new Pending(p.target(), kind, p.from(), p.element(), p.trapTicks()));
        }
    }

    /** True while the body is thrown, sliding, lying or getting up. */
    public static boolean isDown(Entity entity) {
        ReactionPhase p = phase(entity);
        return p == ReactionPhase.AIRBORNE || p == ReactionPhase.SLIDE || p == ReactionPhase.DOWN || p == ReactionPhase.GETUP;
    }

    public static boolean isTrapped(Entity entity) { return phase(entity) == ReactionPhase.TRAPPED; }

    /** Down or trapped: no casting, slowed. */
    public static boolean isIncapacitated(Entity entity) { return phase(entity).incapacitated(); }

    public static ReactionPhase phase(Entity entity) {
        State s = STATES.get(entity.getId());
        return s == null || s.entity != entity ? ReactionPhase.NONE : s.timeline.phase();
    }

    /** Test and shutdown hook: drops every state and restores every body. */
    public static void clearAll() {
        for (State s : new ArrayList<>(STATES.values())) release(s);
        STATES.clear();
        MARKS.clear();
        RECOVERED.clear();
        LAST_FLASH.clear();
        PENDING.clear();
    }

    // ------------------------------------------------------------------------------- internals

    private static boolean start(LivingEntity target, HitReaction requested, @Nullable Vec3 from,
                                 Element element, int trapTicks) {
        if (target.level().isClientSide || !target.isAlive() || target.isRemoved()) return false;
        if (target instanceof ServerPlayer sp && sp.isSpectator()) return false;
        long now = target.level().getGameTime();
        State current = STATES.get(target.getId());
        ReactionPhase phase = current == null ? ReactionPhase.NONE : current.timeline.phase();
        Long recovered = RECOVERED.get(target.getId());
        int since = recovered == null ? -1 : (int) Math.min(Integer.MAX_VALUE, now - recovered);
        HitReaction kind = ReactionPolicy.soften(requested, target instanceof Player,
                CombatConfig.playerKnockdowns(), since);
        if (!ReactionPolicy.canStart(phase, current == null ? null : current.timeline.kind(), kind)) return false;
        // Knockback resistance: a body that takes no knockback is not pushed, skidded or thrown at
        // all; a partly resistant one gets a proportionally smaller push (a trap holds regardless).
        double resistance = kind == HitReaction.TRAP ? 0.0
                : Math.max(0.0, Math.min(1.0, target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)));
        if (resistance >= 1.0) return false;
        if (current != null) release(current);

        interruptWindup(target);

        Vec3 v = target.getDeltaMovement();
        Vec3 away = from != null ? target.position().subtract(from)
                : target.getLookAngle().scale(-1);
        if (kind == HitReaction.TRAP) {
            target.setDeltaMovement(0, Math.min(0, v.y), 0);
        } else {
            ReactionMotion.Push p = ReactionMotion.resolve(kind, element, v.x, v.y, v.z, away.x, away.z);
            double keep = 1.0 - resistance;
            target.setDeltaMovement(v.x + (p.x() - v.x) * keep, v.y + (p.y() - v.y) * keep, v.z + (p.z() - v.z) * keep);
            if (kind == HitReaction.KNOCKDOWN) target.setOnGround(false);
        }
        target.hurtMarked = true;

        State s = new State(target, ReactionTimeline.start(kind, CombatConfig.downTicks(), trapTicks));
        STATES.put(target.getId(), s);
        RECOVERED.remove(target.getId());
        CombatTrace.log("reaction t={} {} {} (asked {}) phase={}", now, target.getName().getString(), kind, requested,
                s.timeline.phase());
        enterPhase(s);
        return true;
    }

    /** Cancels a windup in progress: a flinch interrupts the cast (players: charge start and loop; NPCs: the pending cast). */
    private static void interruptWindup(LivingEntity target) {
        if (target instanceof ServerPlayer player) {
            LoopingSounds.stop(player, "charge");
            BenderData.of(player).resolve().ifPresent(data -> {
                ChargeClock.Start start = data.state().chargeStart();
                if (start != null) CCancelChargePacket.cancel(player, start.abilityId());
            });
        } else if (target instanceof NpcBenderEntity npc) {
            npc.interruptCast();
        }
    }

    /** Applies the side effects of the timeline's current phase and tells the clients. */
    private static void enterPhase(State s) {
        ReactionPhase phase = s.timeline.phase();
        LivingEntity e = s.entity;
        if (phase.incapacitated()) {
            slow(s, phase == ReactionPhase.TRAPPED ? TRAP_SLOW : DOWN_SLOW);
            pauseAi(s);
            if (phase == ReactionPhase.TRAPPED) s.anchor = e.position();
            if (phase == ReactionPhase.DOWN) e.setDeltaMovement(0, Math.min(0, e.getDeltaMovement().y), 0);
            if (phase == ReactionPhase.SLIDE && e.level() instanceof ServerLevel level) {
                // The landing thud: the existing earth cue, short and high.
                EarthSoundCues.hero(level, e.position(), "earthquake_thud", 0.5f, 1.4f);
            }
        } else {
            unslow(s);
            resumeAi(s);
        }
        send(e, new SReactionPacket(e.getId(), s.timeline.kind(), phase, s.timeline.phaseLength()));
    }

    private static void slow(State s, double amount) {
        AttributeInstance speed = s.entity.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        speed.removeModifier(SLOW_ID);
        speed.addTransientModifier(new AttributeModifier(SLOW_ID, SLOW_MODIFIER_NAME, amount, AttributeModifier.Operation.MULTIPLY_TOTAL));
        s.slowed = true;
    }

    private static void unslow(State s) {
        if (!s.slowed) return;
        AttributeInstance speed = s.entity.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(SLOW_ID);
        s.slowed = false;
    }

    private static void pauseAi(State s) {
        if (!(s.entity instanceof Mob mob)) return;
        mob.goalSelector.disableControlFlag(Goal.Flag.MOVE);
        mob.goalSelector.disableControlFlag(Goal.Flag.LOOK);
        mob.goalSelector.disableControlFlag(Goal.Flag.JUMP);
        mob.getNavigation().stop();
        s.paused = true;
    }

    private static void resumeAi(State s) {
        if (!s.paused || !(s.entity instanceof Mob mob)) return;
        mob.goalSelector.enableControlFlag(Goal.Flag.LOOK);
        // a mob still held after a dodge gets MOVE and JUMP back when that hold ends (Dodges.release)
        if (!Dodges.isHeld(mob)) {
            mob.goalSelector.enableControlFlag(Goal.Flag.MOVE);
            mob.goalSelector.enableControlFlag(Goal.Flag.JUMP);
        }
        s.paused = false;
    }

    /** Restores the body: speed, AI. */
    private static void release(State s) {
        unslow(s);
        resumeAi(s);
    }

    private static void send(LivingEntity entity, Object packet) {
        if (entity.level().isClientSide) return;
        if (entity instanceof ServerPlayer sp) {
            if (sp.connection == null) return; // a GameTest player with no connection has nobody to tell
            Net.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity), packet);
        } else {
            Net.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> entity), packet);
        }
    }

    // -------------------------------------------------------------------------------- events

    /** Classifies every bending hit and flashes the body; the reaction itself is applied at the end of the tick. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide) return;
        DamageSource source = event.getSource();
        Element element = BendingDamage.elementOf(source);
        if (element == Element.NONE) return;
        float damage = event.getAmount();
        if (damage <= 0f) return;

        long now = target.level().getGameTime();
        Mark mark = MARKS.remove(target.getId());
        HitReaction kind;
        if (mark != null && mark.expires() >= now) kind = mark.kind();
        else kind = ReactionClassifier.classify(damage, false, target.isBlocking(), element);
        boolean heavy = kind == HitReaction.KNOCKDOWN || ReactionClassifier.isHeavy(damage, false, element);
        CombatTrace.log("hit t={} {} takes {} {} damage -> {}", now, target.getName().getString(), damage, element, kind);

        Entity attacker = source.getEntity();
        Vec3 from = source.getSourcePosition();
        if (from == null && attacker != null) from = attacker.position();
        PENDING.add(new Pending(target, kind, from, element, ReactionTimeline.TRAP_MIN));

        Long last = LAST_FLASH.get(target.getId());
        if (last == null || now - last >= FLASH_GAP) {
            LAST_FLASH.put(target.getId(), now);
            send(target, new SImpactFlashPacket(target.getId(), ImpactFlash.TARGET_FLASH_TICKS, heavy,
                    attacker == null ? -1 : attacker.getId()));
        }
        if (heavy || damage >= ImpactFlash.HARD_HIT_DAMAGE) screenFlashes(target, element, damage, heavy);
    }

    /** Players within this many blocks get the screen-flash candidate; their client decides by the camera. */
    private static final double SCREEN_FLASH_CANDIDATE_RANGE = 32.0;

    private static void screenFlashes(LivingEntity target, Element element, float damage, boolean heavy) {
        if (!(target.level() instanceof ServerLevel level)) return;
        int rgb = ImpactFlash.colorFor(element);
        int ticks = ImpactFlash.screenTicks(damage);
        Vec3 at = target.position().add(0, target.getBbHeight() * 0.5, 0);
        double r2 = SCREEN_FLASH_CANDIDATE_RANGE * SCREEN_FLASH_CANDIDATE_RANGE;
        for (ServerPlayer viewer : level.players()) {
            if (viewer.connection == null) continue;
            if (viewer != target && viewer.distanceToSqr(at) > r2) continue;
            Net.sendToClient(viewer, new SHitFlashPacket(at.x, at.y, at.z, rgb, ticks, heavy, damage, viewer == target));
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!PENDING.isEmpty()) {
            List<Pending> batch = new ArrayList<>(PENDING);
            PENDING.clear();
            for (Pending p : batch) start(p.target(), p.kind(), p.from(), p.element(), p.trapTicks());
        }
        if (STATES.isEmpty() && MARKS.isEmpty() && RECOVERED.isEmpty() && LAST_FLASH.isEmpty()) return;
        for (Iterator<State> it = STATES.values().iterator(); it.hasNext(); ) {
            State s = it.next();
            LivingEntity e = s.entity;
            if (!e.isAlive() || e.isRemoved()) {
                release(s);
                it.remove();
                continue;
            }
            tickState(s);
            if (s.timeline.finished()) {
                RECOVERED.put(e.getId(), e.level().getGameTime());
                release(s);
                it.remove();
            }
        }
        if (event.getServer().getTickCount() % 100 == 0) prune(event.getServer().overworld().getGameTime());
    }

    private static void tickState(State s) {
        LivingEntity e = s.entity;
        ReactionPhase before = s.timeline.phase();
        if (s.paused && e instanceof Mob mob) mob.getNavigation().stop();
        if (before == ReactionPhase.TRAPPED) hold(s);
        boolean changed = s.timeline.tick(e.onGround());
        if (!changed) return;
        enterPhase(s); // a finished timeline reports NONE
    }

    /** A trapped body stays where it was caught. */
    private static void hold(State s) {
        LivingEntity e = s.entity;
        Vec3 pos = e.position();
        double dx = pos.x - s.anchor.x, dz = pos.z - s.anchor.z;
        e.setDeltaMovement(0, Math.min(0, e.getDeltaMovement().y), 0);
        if (e instanceof ServerPlayer player) {
            if (Math.hypot(dx, dz) > TRAP_PLAYER_SLACK) {
                if (player.connection != null) player.connection.teleport(s.anchor.x, pos.y, s.anchor.z, player.getYRot(), player.getXRot());
                else player.teleportTo(s.anchor.x, pos.y, s.anchor.z);
            }
        } else if (Math.hypot(dx, dz) > 0.02) {
            e.setPos(s.anchor.x, pos.y, s.anchor.z);
        }
        e.hurtMarked = true;
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) { forget(event.getEntity()); }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof LivingEntity living) forget(living);
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) { clearAll(); }

    private static void forget(LivingEntity entity) {
        if (entity.level().isClientSide) return;
        int id = entity.getId();
        State s = STATES.get(id);
        if (s != null && s.entity == entity) {
            release(s);
            STATES.remove(id);
            send(entity, new SReactionPacket(id, s.timeline.kind(), ReactionPhase.NONE, 0));
        }
        MARKS.remove(id);
        RECOVERED.remove(id);
        LAST_FLASH.remove(id);
        PENDING.removeIf(p -> p.target() == entity);
    }

    private static void prune(long now) {
        MARKS.values().removeIf(m -> m.expires() < now);
        RECOVERED.values().removeIf(t -> now - t > ReactionPolicy.RECOVERY_GRACE_TICKS * 4L);
        LAST_FLASH.values().removeIf(t -> now - t > 40);
    }
}
