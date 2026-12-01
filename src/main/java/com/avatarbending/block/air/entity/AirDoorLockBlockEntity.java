package com.avatarbending.block.air.entity;

import com.avatarbending.block.air.AirDoorBlock;
import com.avatarbending.block.air.AirDoorLockBlock;
import com.avatarbending.core.air.temple.DoorRules;
import com.avatarbending.registry.AirBlockEntities;
import com.avatarbending.world.air.AirAccess;
import com.avatarbending.world.air.TempleSfx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The ring of horn-like pipes (spec 5). Holds the charge a sustained Air Blast builds, the
 * bellows pump times, and how long the door stays open. Opens every AirDoorBlock connected to
 * the lock (flood fill, capped), closes them after OPEN_TICKS unless someone stands in the way.
 */
public class AirDoorLockBlockEntity extends BlockEntity {
    private static final int MAX_CELLS = 48;
    private static final int MAX_REACH = 6;

    private float charge;
    private int openTicks;
    private final Map<Long, Long> pumps = new HashMap<>();

    public AirDoorLockBlockEntity(BlockPos pos, BlockState state) {
        super(AirBlockEntities.AIR_DOOR_LOCK.get(), pos, state);
    }

    public float charge() { return charge; }

    public boolean isOpen() { return openTicks > 0; }

    private boolean masterOnly() { return getBlockState().getValue(AirDoorLockBlock.MASTER_ONLY); }

    /** Plan 4B hook (sustained Air Blast into the pipes). Chi is 4B's to charge. */
    public static boolean receiveAirbending(ServerLevel level, BlockPos lock, ServerPlayer bender, float power) {
        if (!(level.getBlockEntity(lock) instanceof AirDoorLockBlockEntity be)) return false;
        DoorRules.Refusal r = DoorRules.bend(be.masterOnly(), AirAccess.isAirbender(bender),
                AirAccess.tier(bender), AirAccess.isBarred(bender));
        if (r != DoorRules.Refusal.NONE) {
            bender.displayClientMessage(Component.translatable("message.avatarbending.air_door." + r.name().toLowerCase(java.util.Locale.ROOT)), true);
            TempleSfx.play(level, lock, TempleSfx.Moment.REFUSED);
            return false;
        }
        if (be.isOpen()) return true;
        be.charge = DoorRules.charge(be.charge, power);
        be.setChanged();
        TempleSfx.play(level, lock, TempleSfx.Moment.DOOR_CHARGE);
        level.sendParticles(ParticleTypes.CLOUD, lock.getX() + 0.5, lock.getY() + 0.5, lock.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.02);
        if (be.charge >= DoorRules.OPEN_AT) be.open(level);
        return true;
    }

    /** The mechanist's route (R-DOORS): four bellows pumped within the window force the pipes. */
    public static boolean receiveMechanical(ServerLevel level, BlockPos lock, BlockPos bellows, ServerPlayer who) {
        if (!(level.getBlockEntity(lock) instanceof AirDoorLockBlockEntity be)) return false;
        if (DoorRules.mechanism(be.masterOnly(), AirAccess.isBarred(who)) != DoorRules.Refusal.NONE) {
            who.displayClientMessage(Component.translatable("message.avatarbending.air_door.barred"), true);
            TempleSfx.play(level, lock, TempleSfx.Moment.REFUSED);
            return false;
        }
        long now = level.getGameTime();
        be.pumps.put(bellows.asLong(), now);
        TempleSfx.play(level, bellows, TempleSfx.Moment.BELLOWS_PUMP);
        if (!be.isOpen() && DoorRules.bellowsComplete(be.pumps, now)) {
            be.pumps.clear();
            be.open(level);
        }
        return true;
    }

    private void open(ServerLevel level) {
        for (BlockPos p : doorCells(level)) {
            BlockState s = level.getBlockState(p);
            level.setBlock(p, s.setValue(AirDoorBlock.OPEN, true), 3);
        }
        charge = 0f;
        openTicks = DoorRules.OPEN_TICKS;
        setChanged();
        TempleSfx.play(level, worldPosition, TempleSfx.Moment.DOOR_OPEN); // spec 9: the flute
    }

    private void close(ServerLevel level) {
        List<BlockPos> cells = doorCells(level);
        for (BlockPos p : cells) {
            if (!level.getEntitiesOfClass(Entity.class, new AABB(p)).isEmpty()) {
                openTicks = 20; // someone is standing in the doorway: wait, never crush
                return;
            }
        }
        for (BlockPos p : cells) level.setBlock(p, level.getBlockState(p).setValue(AirDoorBlock.OPEN, false), 3);
        openTicks = 0;
        setChanged();
        TempleSfx.play(level, worldPosition, TempleSfx.Moment.DOOR_CLOSE);
    }

    private List<BlockPos> doorCells(Level level) {
        List<BlockPos> out = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        for (Direction d : Direction.values()) queue.add(worldPosition.relative(d));
        while (!queue.isEmpty() && out.size() < MAX_CELLS) {
            BlockPos p = queue.poll();
            if (!seen.add(p) || p.distManhattan(worldPosition) > MAX_REACH) continue;
            if (!(level.getBlockState(p).getBlock() instanceof AirDoorBlock)) continue;
            out.add(p);
            for (Direction d : Direction.values()) queue.add(p.relative(d));
        }
        return out;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, AirDoorLockBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        if (be.charge > 0f && !be.isOpen()) be.charge = DoorRules.decay(be.charge);
        if (be.openTicks > 0 && --be.openTicks == 0) be.close(sl);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putFloat("Charge", charge);
        tag.putInt("OpenTicks", openTicks);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        float c = tag.getFloat("Charge");
        charge = Float.isFinite(c) ? Math.max(0f, Math.min(1.5f, c)) : 0f;
        openTicks = Math.max(0, Math.min(DoorRules.OPEN_TICKS, tag.getInt("OpenTicks")));
    }
}
