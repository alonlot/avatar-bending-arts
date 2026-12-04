package com.avatarbending.server.combat;

import com.avatarbending.AvatarBending;
import com.avatarbending.config.CombatConfig;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.ChargeClock;
import com.avatarbending.core.Element;
import com.avatarbending.core.combat.dodge.DodgeKind;
import com.avatarbending.core.combat.dodge.DodgeMotion;
import com.avatarbending.core.combat.dodge.DodgeRules;
import com.avatarbending.network.CCancelChargePacket;
import com.avatarbending.network.Net;
import com.avatarbending.network.combat.SDodgePacket;
import com.avatarbending.npc.NpcBenderEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Visible dodges (fight-feel SPEC 1.6): sidestep, back-step, air back-flip and air leap, for players,
 * NPC benders and any other living body ({@link #perform}), plus the airbender passive's automatic
 * sidestep ({@link #autoSidestep}).
 *
 * <p>The server owns the motion. A body that is in the world (a connected player, a mob, an NPC) is given
 * its velocity every tick for the length of the burst ({@link DodgeMotion}), and a player's velocity is
 * pushed to its client with the vanilla motion packet ({@code hurtMarked}); the launch speed of a leap or
 * flip is set once and gravity does the rest. A body outside the world (a GameTest player with no client)
 * has nothing that would integrate its velocity, so the server moves it step by step instead. Either way
 * the first step is taken in the tick of the request. The rules (cooldown, down or trapped, air moves only
 * for air benders) are {@link DodgeRules}; the clip and the dust or air stroke go to every tracker as one
 * {@link SDodgePacket}. A dodge cancels the charge the dodger was holding.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class Dodges {
    private static final class Active {
        final LivingEntity entity;
        final DodgeKind kind;
        final Vec3 dir;
        final boolean manual;
        final long startTime;
        int tick;

        Active(LivingEntity entity, DodgeKind kind, Vec3 dir, boolean manual, long startTime) {
            this.entity = entity;
            this.kind = kind;
            this.dir = dir;
            this.manual = manual;
            this.startTime = startTime;
        }
    }

    private static final Map<UUID, Active> ACTIVE = new HashMap<>();
    /** A mob with AI that is held still after a dodge: its entity and the game time its AI may walk again. */
    private record Held(Mob mob, long until) {}

    private static final Map<UUID, Held> HELD = new HashMap<>();
    /**
     * Ticks from the start of a ground dodge in which a mob's own AI may not walk it (see
     * {@link #onLivingTick}): the burst, and the settling after it, about as long as the sidestep cooldown.
     */
    public static final int RECOVERY_TICKS = 12;
    private static final Map<UUID, Long> READY_AT = new HashMap<>();
    private static final Map<UUID, Long> AUTO_READY_AT = new HashMap<>();
    private static final Map<UUID, Long> LAST_GROUND = new HashMap<>();
    /** Free room an automatic sidestep checks for on its side before it picks that side (blocks). */
    private static final double AUTO_ROOM = 0.9;

    private Dodges() {}

    // ------------------------------------------------------------------------------------ API

    /**
     * Makes {@code entity} dodge now, relative to the way it faces. Works for players, NPC benders and
     * other living bodies (the duel scenes call it for their fighters).
     *
     * @return whether the dodge started; false when the rules refuse it
     */
    public static boolean perform(LivingEntity entity, DodgeKind kind) {
        return start(entity, kind, directionOf(entity, kind), false);
    }

    /** The airbender passive: sidestep away from {@code attacker}, or return false (nothing moved). */
    public static boolean autoSidestep(LivingEntity entity, LivingEntity attacker) {
        if (entity.level().isClientSide) return false;
        Vec3 left = leftOf(entity);
        Vec3 away = entity.position().subtract(attacker.position());
        Vec3 flat = new Vec3(away.x, 0, away.z);
        if (flat.lengthSqr() < 1.0E-6) flat = forwardOf(entity).scale(-1);
        flat = flat.normalize();
        Vec3 side = new Vec3(-flat.z, 0, flat.x);
        // prefer the side the body already leans to; take the other when that one is walled in
        Vec3 first = side.dot(left) >= 0 ? side : side.scale(-1);
        Vec3 second = first.scale(-1);
        Vec3 pick = roomFor(entity, first) ? first : roomFor(entity, second) ? second : null;
        if (pick == null) return false;
        DodgeKind kind = pick.dot(left) >= 0 ? DodgeKind.SIDESTEP_LEFT : DodgeKind.SIDESTEP_RIGHT;
        return start(entity, kind, pick, true);
    }

    /** True while a mob is held still after a ground dodge (its MOVE and JUMP goals are off). */
    public static boolean isHeld(Entity entity) {
        return !HELD.isEmpty() && HELD.containsKey(entity.getUUID());
    }

    public static boolean isDodging(Entity entity) {
        Active a = ACTIVE.get(entity.getUUID());
        return a != null && a.entity == entity;
    }

    /** Game time from which {@code entity} may dodge on request again (0 when it never dodged). */
    public static long readyAt(Entity entity) { return READY_AT.getOrDefault(entity.getUUID(), 0L); }

    /** Game time from which the airbender passive may sidestep again (0 when it never did). */
    public static long autoReadyAt(Entity entity) { return AUTO_READY_AT.getOrDefault(entity.getUUID(), 0L); }

    /** Test and shutdown hook. */
    public static void clearAll() {
        ACTIVE.clear();
        for (Held h : HELD.values()) release(h.mob());
        HELD.clear();
        READY_AT.clear();
        AUTO_READY_AT.clear();
        LAST_GROUND.clear();
    }

    // ------------------------------------------------------------------------------- internals

    private static boolean start(LivingEntity entity, DodgeKind kind, Vec3 dir, boolean auto) {
        if (entity.level().isClientSide || !entity.isAlive() || entity.isRemoved()) return false;
        if (entity.isPassenger() || entity.isInWater() || entity.isInLava() || entity.isFallFlying()) return false;
        if (entity instanceof ServerPlayer sp && (sp.isSpectator() || sp.getAbilities().flying)) return false;
        long now = entity.level().getGameTime();
        UUID id = entity.getUUID();
        boolean dodging = isDodging(entity);
        boolean incapacitated = HitReactions.isIncapacitated(entity);
        int sinceGround = ticksSinceGround(entity, now);
        DodgeRules.Refusal refusal = auto
                ? DodgeRules.checkAuto(now, AUTO_READY_AT.getOrDefault(id, 0L), incapacitated, dodging, sinceGround)
                : DodgeRules.check(kind, isBender(entity), bendsAir(entity), now, READY_AT.getOrDefault(id, 0L),
                        incapacitated, dodging, sinceGround);
        if (refusal != DodgeRules.Refusal.NONE) return false;

        if (auto) {
            AUTO_READY_AT.put(id, now + CombatConfig.autoDodgeCooldown());
            READY_AT.put(id, Math.max(READY_AT.getOrDefault(id, 0L), now + DodgeRules.cooldown(kind)));
        } else {
            READY_AT.put(id, now + DodgeRules.cooldown(kind));
        }
        interruptCharge(entity);
        Active a = new Active(entity, kind, dir, !entity.isAddedToWorld(), now);
        ACTIVE.put(id, a);
        if (entity instanceof Mob mob && entity.isAddedToWorld() && DodgeMotion.burstTicks(kind) > 0) {
            HELD.put(id, new Held(mob, now + RECOVERY_TICKS));
            quiet(mob);
        }
        step(a);
        CombatTrace.log("dodge t={} {} {}", now, entity.getName().getString(), kind);
        send(entity, new SDodgePacket(entity.getId(), kind, (float) dir.x, (float) dir.z));
        return true;
    }

    /** A dodge ends the hold of a charge (players: charge start and loop; NPCs: the pending cast). */
    private static void interruptCharge(LivingEntity entity) {
        if (entity instanceof ServerPlayer player) {
            BenderData.of(player).resolve().ifPresent(data -> {
                ChargeClock.Start start = data.state().chargeStart();
                if (start != null) CCancelChargePacket.cancel(player, start.abilityId());
            });
        } else if (entity instanceof NpcBenderEntity npc) {
            npc.interruptCast();
        }
    }

    /** Applies the tick {@code a.tick} of its motion, then advances. */
    private static void step(Active a) {
        LivingEntity e = a.entity;
        int i = a.tick++;
        double h = DodgeMotion.horizontal(a.kind, i);
        double launch = DodgeMotion.launchSpeed(a.kind);
        int burst = DodgeMotion.burstTicks(a.kind);
        if (a.manual) {
            double dy = i < DodgeMotion.airTicks(a.kind) ? DodgeMotion.vertical(a.kind, i) : 0.0;
            boolean wasOnGround = e.onGround();
            e.move(MoverType.SELF, new Vec3(a.dir.x * h, dy, a.dir.z * h));
            // a body with no gravity of its own gets no floor contact from a level move: keep it on the ground,
            // and let a flight end back on it
            if (dy == 0.0) e.setOnGround(wasOnGround);
            if (i == DodgeMotion.driveTicks(a.kind) - 1) e.move(MoverType.SELF, new Vec3(0, -1.0, 0));
            if (launch > 0) e.resetFallDistance();
            return;
        }
        Vec3 v = e.getDeltaMovement();
        double y = i == 0 && launch > 0 ? launch : v.y;
        if (i < burst) {
            e.setDeltaMovement(a.dir.x * h, y, a.dir.z * h);
        } else if (i == burst && burst > 0) {
            e.setDeltaMovement(0, y, 0);          // kill the tail of the burst
        } else if (y != v.y) {
            e.setDeltaMovement(v.x, y, v.z);      // the leap: launch only, the air steering stays the pilot's
        }
        if (launch > 0) e.resetFallDistance();
        if (e instanceof ServerPlayer) e.hurtMarked = true;
    }

    private static int lastTickOf(Active a) {
        // in-world: the tail stop is the last drive tick; the flight itself needs no more input
        int burst = DodgeMotion.burstTicks(a.kind);
        return a.manual ? DodgeMotion.driveTicks(a.kind) : Math.max(burst + 1, 1);
    }

    private static Vec3 forwardOf(Entity e) {
        double yaw = Math.toRadians(e.getYRot());
        return new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
    }

    private static Vec3 leftOf(Entity e) {
        double yaw = Math.toRadians(e.getYRot());
        return new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
    }

    private static Vec3 directionOf(Entity e, DodgeKind kind) {
        return switch (kind) {
            case SIDESTEP_LEFT -> leftOf(e);
            case SIDESTEP_RIGHT -> leftOf(e).scale(-1);
            case BACKSTEP, AIR_BACKFLIP -> forwardOf(e).scale(-1);
            case AIR_LEAP -> Vec3.ZERO;
        };
    }

    private static boolean roomFor(LivingEntity e, Vec3 dir) {
        return e.level().noCollision(e, e.getBoundingBox().move(dir.scale(AUTO_ROOM)));
    }

    private static int ticksSinceGround(LivingEntity e, long now) {
        if (e.onGround()) return 0;
        Long last = LAST_GROUND.get(e.getUUID());
        return last == null ? Integer.MAX_VALUE : (int) Math.min(Integer.MAX_VALUE, now - last);
    }

    /** Players need an element; NPC benders and other bodies may always dodge. */
    private static boolean isBender(LivingEntity e) {
        BenderState state = stateOf(e);
        return state == null ? !(e instanceof net.minecraft.world.entity.player.Player) : state.getElement().isBender();
    }

    private static boolean bendsAir(LivingEntity e) {
        BenderState state = stateOf(e);
        return state != null && state.bends(Element.AIR);
    }

    @Nullable
    private static BenderState stateOf(LivingEntity e) {
        if (e instanceof NpcBenderEntity npc) return npc.state();
        if (e instanceof net.minecraft.world.entity.player.Player p) {
            return BenderData.of(p).resolve().map(BenderData::state).orElse(null);
        }
        return null;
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

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var server = event.getServer();
        long now = server.overworld().getGameTime();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.onGround()) LAST_GROUND.put(p.getUUID(), p.level().getGameTime());
        }
        if (!ACTIVE.isEmpty()) {
            for (Iterator<Active> it = new ArrayList<>(ACTIVE.values()).iterator(); it.hasNext(); ) {
                Active a = it.next();
                if (!a.entity.isAlive() || a.entity.isRemoved() || HitReactions.isIncapacitated(a.entity)) {
                    ACTIVE.remove(a.entity.getUUID());
                    continue;
                }
                if (a.startTime == a.entity.level().getGameTime()) continue; // its first step was taken by the request
                if (a.tick < lastTickOf(a)) step(a);
                if (a.tick >= lastTickOf(a)) ACTIVE.remove(a.entity.getUUID());
            }
        }
        if (!HELD.isEmpty()) {
            for (Iterator<Held> it = HELD.values().iterator(); it.hasNext(); ) {
                Held h = it.next();
                if (now >= h.until() || !h.mob().isAlive() || h.mob().isRemoved()) {
                    release(h.mob());
                    it.remove();
                }
            }
        }
        READY_AT.values().removeIf(t -> t < now - 200);
        AUTO_READY_AT.values().removeIf(t -> t < now - 200);
        LAST_GROUND.values().removeIf(t -> t < now - 200);
    }

    /**
     * A mob with AI adds its own walk input in the ticks after the burst (its stroll, flee or chase
     * goals), so the distance a dodge covers would depend on what the AI happened to do. For
     * {@link #RECOVERY_TICKS} ticks after a ground dodge starts, before the mob's AI step, its goals that
     * need movement or jumping are switched off and its navigation and walk input are cleared: the
     * burst alone moves it. Players are not mobs; their input is the player's own.
     */
    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        if (HELD.isEmpty() || !(event.getEntity() instanceof Mob mob) || mob.level().isClientSide) return;
        Held h = HELD.get(mob.getUUID());
        if (h != null && h.mob() == mob) quiet(mob);
    }

    private static void quiet(Mob mob) {
        mob.goalSelector.disableControlFlag(Goal.Flag.MOVE);
        mob.goalSelector.disableControlFlag(Goal.Flag.JUMP);
        mob.getNavigation().stop();
        mob.setSpeed(0f);   // also clears the forward input
        mob.setXxa(0f);
        mob.setYya(0f);
        mob.setJumping(false);
    }

    /** Gives a mob its movement goals back. */
    private static void release(Mob mob) {
        // a mob knocked down or trapped meanwhile stays paused: HitReactions gives its AI back at the get-up
        if (HitReactions.isIncapacitated(mob)) return;
        mob.goalSelector.enableControlFlag(Goal.Flag.MOVE);
        mob.goalSelector.enableControlFlag(Goal.Flag.JUMP);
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
        UUID id = entity.getUUID();
        ACTIVE.remove(id);
        HELD.remove(id);
        READY_AT.remove(id);
        AUTO_READY_AT.remove(id);
        LAST_GROUND.remove(id);
    }
}
