package com.avatarbending.block.air.entity;

import com.avatarbending.ability.Abilities;
import com.avatarbending.block.air.IncenseBurnerBlock;
import com.avatarbending.block.air.MasterSeatBlock;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.registry.AirBlockEntities;
import com.avatarbending.world.air.AirAccess;
import com.avatarbending.world.air.AnointingSite;
import com.avatarbending.world.air.TempleSfx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.util.UUID;

/**
 * The presiding master's dais: holds the one candidate whose robe has been removed until the
 * chimes ring. R-PRESIDING: if nobody else bends the smoke within AUTO_RING_TICKS, the presiding
 * master does. A ceremony nobody completes lapses after EXPIRE_TICKS (the robe is already spent,
 * as canon's ceremony is one-time; the player may bring a new robe).
 */
public class PresidingMasterBlockEntity extends BlockEntity {
    public static final int AUTO_RING_TICKS = 80;
    public static final int EXPIRE_TICKS = 400;
    public static final double CANDIDATE_RANGE_SQR = 16.0 * 16.0;

    @Nullable private UUID candidate;
    private WeakReference<ServerPlayer> candidateRef = new WeakReference<>(null);
    private long startedAt;
    private boolean selfRung;

    public PresidingMasterBlockEntity(BlockPos pos, BlockState state) {
        super(AirBlockEntities.PRESIDING_MASTER.get(), pos, state);
    }

    public boolean hasCandidate() { return candidate != null; }

    public void begin(ServerPlayer p, long now) {
        candidate = p.getUUID();
        candidateRef = new WeakReference<>(p);
        startedAt = now;
        selfRung = false;
        setChanged();
    }

    /** Called by every chime ring within range: the sound that ends the ceremony. */
    public void onChimesRung(ServerLevel level) {
        if (candidate == null) return;
        ServerPlayer p = candidateRef.get();
        if (p == null || p.isRemoved()) p = level.getServer().getPlayerList().getPlayer(candidate);
        candidate = null;
        setChanged();
        if (p == null || p.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY(), worldPosition.getZ() + 0.5) > CANDIDATE_RANGE_SQR) {
            return; // the candidate left the hall
        }
        anoint(level, p);
    }

    private void anoint(ServerLevel level, ServerPlayer p) {
        AirAccess.setTattooed(p, true);                                   // R-TATTOO: 4A renders the arrows
        AirAccess.bender(p).ifPresent(s -> s.setTier(MasteryTier.MASTER));
        MasterSeatBlock.teach(p, Abilities.REGISTRY::get);                // every bracket + Yangchen's
        BenderCapability.sync(p);
        AirAccess.sync(p);
        TempleSfx.play(level, worldPosition, TempleSfx.Moment.ANOINTING);
        level.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1.0, p.getZ(), 30, 0.4, 0.8, 0.4, 0.02);
        p.displayClientMessage(Component.translatable("message.avatarbending.anointing.complete"), false);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PresidingMasterBlockEntity be) {
        if (be.candidate == null || !(level instanceof ServerLevel sl)) return;
        long elapsed = level.getGameTime() - be.startedAt;
        if (!be.selfRung && elapsed >= AUTO_RING_TICKS) {
            be.selfRung = true;
            int r = AnointingSite.RADIUS;
            for (BlockPos p : BlockPos.betweenClosed(pos.offset(-r, -3, -r), pos.offset(r, 6, r))) {
                if (sl.getBlockState(p).getBlock() instanceof IncenseBurnerBlock
                        && IncenseBurnerBlock.bendSmoke(sl, p.immutable(), null)) break; // the presiding master bends
                if (be.candidate == null) break;
            }
        }
        if (be.candidate != null && elapsed >= EXPIRE_TICKS) {
            be.candidate = null;
            be.setChanged();
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (candidate != null) tag.putUUID("Candidate", candidate);
        tag.putLong("StartedAt", startedAt);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        candidate = tag.hasUUID("Candidate") ? tag.getUUID("Candidate") : null;
        startedAt = tag.getLong("StartedAt");
    }
}
