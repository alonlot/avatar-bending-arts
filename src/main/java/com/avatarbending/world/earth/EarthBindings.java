package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.combat.ReactionTimeline;
import com.avatarbending.server.combat.HitReactions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Earth's trapping techniques (earth spec #6 rock cuffs / earth sinking / slab shackles, #9 rock
 * gloves' grab, #4's trap glyph): the target is anchored in place - slowness at an immobilising
 * amplifier plus a horizontal snap back to the anchor every tick - until the binding expires.
 * Slab shackles also pin the arms: weakness, mining fatigue, and every attack the shackled entity
 * makes is cancelled. "Earth is cancelled by earth" (passive): {@link #release} is how another
 * earthbender's earth smash breaks a binding outright. Server thread only; cleared on stop.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class EarthBindings {

    public enum Kind { ROCK_CUFFS, EARTH_SINKING, SLAB_SHACKLES, GLOVE_GRAB }

    private record Binding(Kind kind, @Nullable UUID owner, long until, double anchorX, double anchorZ) {}

    static final int MAX_TICKS = 600;
    static final int IMMOBILE_AMPLIFIER = 6;
    private static final Map<UUID, Binding> BOUND = new HashMap<>();

    private EarthBindings() {}

    public static void bind(LivingEntity target, Kind kind, int ticks, @Nullable ServerPlayer owner) {
        int t = Math.max(1, Math.min(ticks, MAX_TICKS));
        BOUND.put(target.getUUID(), new Binding(kind, owner == null ? null : owner.getUUID(),
                target.level().getGameTime() + t, target.getX(), target.getZ()));
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, t, IMMOBILE_AMPLIFIER, false, false, true));
        if (kind == Kind.SLAB_SHACKLES) {
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, t, 4, false, false, true));
            target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, t, 4, false, false, true));
        }
        Vec3 v = target.getDeltaMovement();
        target.setDeltaMovement(0, Math.min(0, v.y), 0);
        target.hurtMarked = true;
        // The held pose and white break-out burst of the shared trap reaction (fight-feel SPEC 1.3).
        HitReactions.trap(target, ReactionTimeline.TRAP_MAX);
    }

    public static boolean isBound(LivingEntity e) {
        Binding b = BOUND.get(e.getUUID());
        return b != null && b.until() > e.level().getGameTime();
    }

    @Nullable
    public static Kind kind(LivingEntity e) {
        Binding b = BOUND.get(e.getUUID());
        return b == null ? null : b.kind();
    }

    @Nullable
    public static UUID owner(LivingEntity e) {
        Binding b = BOUND.get(e.getUUID());
        return b == null ? null : b.owner();
    }

    /** Ends a binding and the effects it applied. True if there was one. */
    public static boolean release(LivingEntity e) {
        Binding b = BOUND.remove(e.getUUID());
        if (b == null) return false;
        e.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        HitReactions.untrap(e);
        if (b.kind() == Kind.SLAB_SHACKLES) {
            e.removeEffect(MobEffects.WEAKNESS);
            e.removeEffect(MobEffects.DIG_SLOWDOWN);
        }
        return true;
    }

    /** Slab shackles' canon precondition: "only lands on a target already rooted, downed or slowed". */
    public static boolean rootedDownedOrSlowed(LivingEntity e) {
        if (isBound(e)) return true;
        if (e.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) return true;
        return e.getPose() == Pose.SLEEPING || (e.getPose() == Pose.SWIMMING && !e.isInWater());
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide) return;
        Binding b = BOUND.get(e.getUUID());
        if (b == null) return;
        if (!e.isAlive() || b.until() <= e.level().getGameTime()) {
            release(e);
            return;
        }
        double dx = e.getX() - b.anchorX();
        double dz = e.getZ() - b.anchorZ();
        if (dx * dx + dz * dz > 0.09) e.teleportTo(b.anchorX(), e.getY(), b.anchorZ());
        Vec3 v = e.getDeltaMovement();
        e.setDeltaMovement(0, Math.min(0, v.y), 0);
        if (e instanceof ServerPlayer) e.hurtMarked = true;
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (event.getSource().getEntity() instanceof LivingEntity attacker
                && isBound(attacker) && kind(attacker) == Kind.SLAB_SHACKLES) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        BOUND.clear();
    }
}
