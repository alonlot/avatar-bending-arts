package com.avatarbending.core.air;

import com.avatarbending.AvatarBending;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * People unused to fighting air (Air spec line 103): a hostile mob struck by airbending within
 * {@link UnusedToAir#FIRST_ENCOUNTER_WINDOW_TICKS} of its first ever air encounter drops its target,
 * stops pathing, looks the wrong way, and cannot re-target that airbender for
 * {@link UnusedToAir#MIS_TRACK_TICKS}. After the window it has learned. The state lives on the mob
 * (it is the mob who has never seen airbending), in its persistent data, so it survives reloads.
 *
 * <p>{@link #onAirAbilityHit} is the hook Plan 4B's abilities call on hit; nothing in 4A calls it
 * outside tests. Deviation: nation NPCs are Phase 5, so only mobs for now.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class AirEncounters {
    public static final String FIRST_SEEN_KEY = "avatarbending:first_saw_air";
    public static final String MIS_TRACK_UNTIL_KEY = "avatarbending:mistrack_until";
    public static final String MIS_TRACK_FROM_KEY = "avatarbending:mistrack_from";
    private static final double LOOK_AWAY_DISTANCE = 4.0;

    private AirEncounters() {}

    /**
     * Plan 4B: call from every air ability that strikes a living target (server side).
     * @return true if the target mis-tracked.
     */
    public static boolean onAirAbilityHit(ServerPlayer bender, LivingEntity target) {
        if (!(target instanceof Mob mob) || !mob.isAlive()) return false;
        if (!(mob instanceof Enemy) && mob.getTarget() != bender) return false;
        CompoundTag data = mob.getPersistentData();
        long now = mob.level().getGameTime();
        if (!data.contains(FIRST_SEEN_KEY)) data.putLong(FIRST_SEEN_KEY, now);
        if (!UnusedToAir.inFirstEncounter(data.getLong(FIRST_SEEN_KEY), now)) return false;
        misTrack(mob, bender, now);
        return true;
    }

    public static void misTrack(Mob mob, ServerPlayer bender, long now) {
        CompoundTag data = mob.getPersistentData();
        data.putLong(MIS_TRACK_UNTIL_KEY, now + UnusedToAir.MIS_TRACK_TICKS);
        data.putUUID(MIS_TRACK_FROM_KEY, bender.getUUID());
        mob.setTarget(null);
        // Brain mobs (piglins, hoglins, wardens...) hunt from their ATTACK_TARGET memory, which
        // setTarget does not touch.
        mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
        mob.getNavigation().stop();
        Vec3 away = mob.position().subtract(bender.position());
        Vec3 dir = away.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : away.normalize();
        Vec3 look = mob.getEyePosition().add(dir.scale(LOOK_AWAY_DISTANCE));
        mob.getLookControl().setLookAt(look.x, look.y, look.z);
    }

    /** While mis-tracking, the mob cannot re-acquire the airbender who confused it. */
    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || event.getNewTarget() == null) return;
        CompoundTag data = mob.getPersistentData();
        if (!data.hasUUID(MIS_TRACK_FROM_KEY)) return;
        if (!UnusedToAir.stillMisTracking(data.getLong(MIS_TRACK_UNTIL_KEY), mob.level().getGameTime())) return;
        if (event.getNewTarget().getUUID().equals(data.getUUID(MIS_TRACK_FROM_KEY))) event.setCanceled(true);
    }
}
