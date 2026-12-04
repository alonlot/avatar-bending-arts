package com.avatarbending.avatar;

import com.avatarbending.AvatarBending;
import com.avatarbending.avatar.AvatarBigMoves.Move;
import com.avatarbending.avatar.AvatarBigMoves.Phase;
import com.avatarbending.avatar.AvatarBigMoves.Refusal;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.network.Net;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The world side of the Avatar State's big moves (fight feel 2.5; rules in {@link AvatarBigMoves}, effects in
 * {@link AvatarBigMoveVfx}). One session per casting Avatar: a windup, then control of the target (carry, pin or dome),
 * then release. Every exit path (timeout, the Avatar State ending, the caster dying or logging out, the target dying
 * or leaving the level, a server stop) goes through {@link #end} and gives the target back its gravity, its AI and its
 * movement exactly as it was.
 *
 * <p>Control by target kind: mobs and NPC benders get {@code noAi} for the duration (no goal can walk them out of a
 * pin or attack through it); a player target is held by slowness and by being put back on its spot every tick (the
 * client cannot steer a carry: the server teleports it along the path).
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class AvatarBigMoveControl {
    private static final String CLIP = AvatarBending.MODID + ":avatar_move_";
    /** Slowness amplifier of the hold on a player (level 10: no walking at all). */
    private static final int HOLD_SLOWNESS = 9;

    /** One running move. */
    private static final class Session {
        final ServerPlayer caster;
        final ServerLevel level;
        final UUID target;
        final Move move;
        int age;
        boolean grabbed;
        boolean prevNoGravity;
        boolean prevNoAi;
        Vec3 anchor = Vec3.ZERO;
        Vec3 dir = Vec3.ZERO;

        Session(ServerPlayer caster, LivingEntity target, Move move) {
            this.caster = caster;
            this.level = caster.serverLevel();
            this.target = target.getUUID();
            this.move = move;
        }
    }

    private static final Map<UUID, Session> SESSIONS = new LinkedHashMap<>();
    private static final Map<UUID, UUID> CONTROLLED = new HashMap<>();
    private static final Map<UUID, Long> READY_AT = new HashMap<>();

    private AvatarBigMoveControl() {}

    // ------------------------------------------------------------------ starting

    /** The element whose move the caster's key casts: the ability bar's element (the Avatar switches it with no menu). */
    public static Element elementOf(BenderState s) { return s.effectiveBarElement(); }

    /** The key: the bar element's move on the look target, with the reason on the action bar when it cannot start. */
    public static void startOnLookTarget(ServerPlayer caster) {
        BenderState s = BenderData.of(caster).map(BenderData::state).orElse(null);
        if (s == null) return;
        Element element = elementOf(s);
        long now = caster.level().getGameTime();
        Refusal r = AvatarBigMoves.canStart(s.avatar().inAvatarState(), element, SESSIONS.containsKey(caster.getUUID()),
                now, READY_AT.getOrDefault(caster.getUUID(), 0L));
        LivingEntity target = null;
        if (r == Refusal.OK) {
            target = Energybending.lookTarget(caster, AvatarBigMoves.RANGE);
            if (target == null || !canSee(caster, target)) r = Refusal.NO_TARGET;
        }
        if (r == Refusal.OK) r = start(caster, target, element);
        if (r != Refusal.OK) caster.displayClientMessage(Component.translatable(AvatarBigMoves.refusalKey(r)), true);
    }

    private static boolean canSee(ServerPlayer caster, LivingEntity target) {
        Vec3 eye = caster.getEyePosition();
        Vec3 to = target.getBoundingBox().getCenter();
        var hit = caster.level().clip(new ClipContext(eye, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        return hit.getType() == HitResult.Type.MISS;
    }

    /** Starts the move of {@code element} on {@code target}; {@link Refusal#OK} when it started. */
    public static Refusal start(ServerPlayer caster, LivingEntity target, Element element) {
        BenderState s = BenderData.of(caster).map(BenderData::state).orElse(null);
        if (s == null) return Refusal.NOT_IN_STATE;
        long now = caster.level().getGameTime();
        Refusal r = AvatarBigMoves.canStart(s.avatar().inAvatarState(), element, SESSIONS.containsKey(caster.getUUID()),
                now, READY_AT.getOrDefault(caster.getUUID(), 0L));
        if (r != Refusal.OK) return r;
        if (target == caster || !target.isAlive() || CONTROLLED.containsKey(target.getUUID())) return Refusal.TARGET_BUSY;
        if (caster.distanceTo(target) > AvatarBigMoves.RANGE + 0.5) return Refusal.NO_TARGET;
        Move move = AvatarBigMoves.forElement(element);
        Session session = new Session(caster, target, move);
        SESSIONS.put(caster.getUUID(), session);
        CONTROLLED.put(target.getUUID(), caster.getUUID());
        READY_AT.put(caster.getUUID(), AvatarBigMoves.readyAt(now, move));
        caster.displayClientMessage(Component.translatable(move.langKey()), true);
        pose(caster, CLIP + move.id().substring(0, move.id().indexOf('_')) + "_windup");
        cue(caster.level(), caster.position(), move, "windup");
        AvatarStateVfx.bigMove(caster, true);
        return Refusal.OK;
    }

    // ------------------------------------------------------------------ queries

    public static boolean isActive(ServerPlayer caster) { return SESSIONS.containsKey(caster.getUUID()); }

    /** Whether {@code target} is held by a big move right now (GameTests). */
    public static boolean isControlled(LivingEntity target) { return CONTROLLED.containsKey(target.getUUID()); }

    /** Where the running move holds or took its target (GameTests), or null. */
    public static Vec3 anchorOf(ServerPlayer caster) {
        Session s = SESSIONS.get(caster.getUUID());
        return s == null || !s.grabbed ? null : s.anchor;
    }

    // ------------------------------------------------------------------ the tick

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || SESSIONS.isEmpty()) return;
        for (Session s : new ArrayList<>(SESSIONS.values())) {
            if (!tickSession(s)) end(s);
        }
    }

    /** One tick of one session; false ends it (done or cancelled). */
    private static boolean tickSession(Session s) {
        ServerPlayer caster = s.caster;
        if (caster.isRemoved() || !caster.isAlive() || !s.level.getServer().isRunning()) return false;
        BenderState st = BenderData.of(caster).map(BenderData::state).orElse(null);
        if (st == null || !st.avatar().inAvatarState()) return false;
        if (!(s.level.getEntity(s.target) instanceof LivingEntity target) || !target.isAlive()) return false;
        switch (AvatarBigMoves.phaseAt(s.move, s.age)) {
            case WINDUP -> {
                if (caster.distanceTo(target) > AvatarBigMoves.WHIFF_RANGE) return false;
                AvatarBigMoveVfx.windup(caster, target, s.move, s.age);
            }
            case CONTROL -> {
                int controlAge = s.age - s.move.windupTicks();
                if (controlAge == 0) grab(s, caster, target);
                hold(s, caster, target, controlAge);
            }
            case DONE -> {
                return false;
            }
        }
        s.age++;
        return true;
    }

    private static void grab(Session s, ServerPlayer caster, LivingEntity target) {
        s.grabbed = true;
        s.prevNoGravity = target.isNoGravity();
        if (target instanceof Mob mob) {
            s.prevNoAi = mob.isNoAi();
            mob.setNoAi(true);
            mob.getNavigation().stop();
        }
        Vec3 pos = target.position();
        if (s.move == Move.WATER_CARRY) {
            Vec3 away = new Vec3(pos.x - caster.getX(), 0, pos.z - caster.getZ());
            if (away.lengthSqr() < 1.0e-4) away = AvatarBigMoveVfx.forward(caster);
            s.dir = away.normalize();
            s.anchor = pos;
            target.setNoGravity(true);
        } else {
            s.anchor = groundBelow(s.level, target);
        }
        target.setDeltaMovement(Vec3.ZERO);
        target.fallDistance = 0f;
        pose(target, CLIP + (s.move == Move.WATER_CARRY ? "carried" : "pressed"));
        pose(caster, CLIP + s.move.id().substring(0, s.move.id().indexOf('_')) + "_hold");
        AvatarBigMoveVfx.grab(caster, target, s.move, s.anchor);
        cue(s.level, s.anchor, s.move, "grab");
    }

    /** The point straight below {@code target} where it stands on the ground (itself when it already stands, at most six blocks down). */
    private static Vec3 groundBelow(ServerLevel level, LivingEntity target) {
        Vec3 from = target.position().add(0, 0.1, 0);
        var hit = level.clip(new ClipContext(from, from.add(0, -6, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, target));
        if (hit.getType() == HitResult.Type.MISS) return target.position();
        return new Vec3(target.getX(), Math.min(target.getY(), hit.getLocation().y), target.getZ());
    }

    private static void hold(Session s, ServerPlayer caster, LivingEntity target, int controlAge) {
        if (s.move == Move.WATER_CARRY) {
            double dist = AvatarBigMoves.CARRY_DISTANCE * AvatarBigMoves.carryProgress(s.move, controlAge);
            Vec3 want = s.anchor.add(s.dir.scale(dist)).add(0, AvatarBigMoves.carryLift(s.move, controlAge), 0);
            carryTo(target, want);
        } else {
            if (target.position().distanceToSqr(s.anchor) > 0.05 * 0.05) place(target, s.anchor);
            target.setDeltaMovement(Vec3.ZERO);
            if (target instanceof Mob mob) mob.getNavigation().stop();
            if (target instanceof ServerPlayer && controlAge % 4 == 0) {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, HOLD_SLOWNESS, false, false, false));
            }
        }
        target.fallDistance = 0f;
        AvatarBigMoveVfx.hold(caster, target, s.move, controlAge, s.anchor);
    }

    /** Moves {@code target} toward {@code want} this tick, collision-aware, and leaves it with no velocity of its own. */
    private static void carryTo(LivingEntity target, Vec3 want) {
        Vec3 delta = want.subtract(target.position());
        if (target instanceof ServerPlayer sp && sp.connection != null) {
            if (delta.lengthSqr() > 1.0e-6) sp.connection.teleport(want.x, want.y, want.z, sp.getYRot(), sp.getXRot());
        } else if (delta.lengthSqr() > 1.0e-6) {
            target.move(MoverType.SELF, delta);
        }
        target.setDeltaMovement(Vec3.ZERO);
    }

    private static void place(LivingEntity target, Vec3 at) {
        if (target instanceof ServerPlayer sp && sp.connection != null) sp.connection.teleport(at.x, at.y, at.z, sp.getYRot(), sp.getXRot());
        else target.setPos(at.x, at.y, at.z);
    }

    // ------------------------------------------------------------------ ending

    /** Ends {@code s} whatever the reason: the target gets everything back, both clips fade out, the books are cleared. */
    private static void end(Session s) {
        SESSIONS.remove(s.caster.getUUID());
        CONTROLLED.remove(s.target);
        Entity e = s.level.getEntity(s.target);
        Vec3 at = s.anchor;
        if (e instanceof LivingEntity target) {
            if (s.grabbed) {
                at = target.position();
                target.setNoGravity(s.prevNoGravity);
                if (target instanceof Mob mob) mob.setNoAi(s.prevNoAi);
                var slow = target.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
                if (slow != null && slow.getAmplifier() == HOLD_SLOWNESS) target.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                target.setDeltaMovement(Vec3.ZERO);
                target.fallDistance = 0f;
            }
            pose(target, "");
        }
        pose(s.caster, "");
        AvatarStateVfx.bigMove(s.caster, false);
        if (s.grabbed && s.age >= s.move.totalTicks()) {
            AvatarBigMoveVfx.release(s.caster, s.move, at);
            cue(s.level, at, s.move, "release");
        }
    }

    /** Cancels the move {@code caster} runs, if any (the Avatar State ended, death, logout, showcase reset). */
    public static void cancel(ServerPlayer caster) {
        Session s = SESSIONS.get(caster.getUUID());
        if (s != null) end(s);
    }

    /** Cancels and also forgets the cooldown (recorder scenes: nothing leaks in from an earlier take). */
    public static void clearFor(ServerPlayer caster) {
        cancel(caster);
        READY_AT.remove(caster.getUUID());
    }

    /** Cancels every running move (server stop). */
    public static void cancelAll() {
        for (Session s : new ArrayList<>(SESSIONS.values())) end(s);
        READY_AT.clear();
    }

    private static void cancelTarget(UUID target) {
        UUID caster = CONTROLLED.get(target);
        if (caster == null) return;
        Session s = SESSIONS.get(caster);
        if (s != null) end(s);
        else CONTROLLED.remove(target);
    }

    @SubscribeEvent
    public static void died(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide) return;
        if (event.getEntity() instanceof ServerPlayer p) cancel(p);
        cancelTarget(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void loggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            cancel(p);
            cancelTarget(p.getUUID());
            READY_AT.remove(p.getUUID());
        }
    }

    @SubscribeEvent
    public static void leftLevel(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof LivingEntity le)) return;
        if (le instanceof ServerPlayer p) cancel(p);
        cancelTarget(le.getUUID());
    }

    @SubscribeEvent
    public static void stopping(ServerStoppingEvent event) {
        cancelAll();
    }

    // ------------------------------------------------------------------ pose and sound

    private static void pose(LivingEntity who, String clip) {
        if (who.level().isClientSide) return;
        if (who instanceof ServerPlayer sp) {
            if (sp.connection == null) return;
            Net.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> sp), new SAvatarMovePosePacket(sp.getId(), clip));
        } else {
            Net.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> who), new SAvatarMovePosePacket(who.getId(), clip));
        }
    }

    /** Existing cues of the mod where they fit; vanilla stand-ins only when a cue is missing. */
    private static void cue(net.minecraft.world.level.Level level, Vec3 at, Move move, String beat) {
        String name = switch (move) {
            case WATER_CARRY -> switch (beat) {
                case "windup" -> "water.stream_the_water.windup";
                case "grab" -> "water.stream_the_water.release";
                default -> "water.impact";
            };
            case EARTH_PIN -> switch (beat) {
                case "windup" -> "earth.slab_shackles.windup";
                case "grab" -> "earth.slab_shackles.impact";
                default -> "";
            };
            case AIR_DOME -> switch (beat) {
                case "windup" -> "air.air_bomb_windup";
                case "grab" -> "air.air_bomb_impact";
                default -> "";
            };
        };
        if (name.isEmpty()) return;
        SoundEvent ev = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(AvatarBending.MODID, name));
        if (ev == null) ev = beat.equals("windup") ? SoundEvents.BEACON_ACTIVATE : SoundEvents.ANVIL_LAND;
        level.playSound(null, at.x, at.y, at.z, ev, SoundSource.PLAYERS, 1.0f, 1.0f);
    }
}
