package com.avatarbending.world.air;

import com.avatarbending.block.air.AirDoorLockBlock;
import com.avatarbending.block.air.AirballGoalBlock;
import com.avatarbending.block.air.GatePanelBlock;
import com.avatarbending.block.air.IncenseBurnerBlock;
import com.avatarbending.block.air.MasterSeatBlock;
import com.avatarbending.block.air.SandPaintingBlock;
import com.avatarbending.block.air.StrawBurnerBlock;
import com.avatarbending.block.air.WindChimesBlock;
import com.avatarbending.block.air.entity.AirDoorLockBlockEntity;
import com.avatarbending.entity.air.AirballEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

/**
 * The single entry point Plan 4B's air techniques call after their own validation (chi,
 * cooldown, range, line of sight -- CONTROLLER_RULES "server authority"). Dispatches a hit to the
 * temple mechanism at that position. Returns true when a mechanism consumed it.
 */
public final class AirTempleHooks {
    public enum AirHit { GUST, SUSTAINED, SPIRAL }

    private AirTempleHooks() {}

    public static boolean onAirHitsBlock(ServerLevel level, BlockPos pos, ServerPlayer bender, float power,
                                         AirHit kind, Vec3 direction) {
        Block block = level.getBlockState(pos).getBlock();
        if (block instanceof GatePanelBlock) return GatePanelBlock.spinByAirbending(level, pos, bender, power);
        if (block instanceof AirDoorLockBlock) {
            // spec 5: the pipes are driven by a *sustained* Air Blast, not a passing gust
            return kind == AirHit.SUSTAINED && AirDoorLockBlockEntity.receiveAirbending(level, pos, bender, power);
        }
        if (block instanceof WindChimesBlock) return WindChimesBlock.ringByAir(level, pos, bender);
        if (block instanceof IncenseBurnerBlock) return IncenseBurnerBlock.bendSmoke(level, pos, bender);
        if (block instanceof StrawBurnerBlock) return StrawBurnerBlock.onAirGust(level, pos, bender, direction, kind == AirHit.SPIRAL);
        if (block instanceof SandPaintingBlock) return SandPaintingBlock.blowAway(level, pos);
        if (block instanceof AirballGoalBlock) return AirballGoalBlock.spinByAir(level, pos);
        return false;
    }

    public static boolean onAirHitsEntity(Entity target, Vec3 impulse, ServerPlayer bender) {
        return target instanceof AirballEntity ball && ball.pushByAir(impulse, bender);
    }

    /** Call every ~10 ticks while the air scooter is active (the invention path, spec 4). */
    public static boolean onAirScooterActive(ServerPlayer rider) {
        return MasterSeatBlock.witnessAirScooter(rider.serverLevel(), rider);
    }
}
