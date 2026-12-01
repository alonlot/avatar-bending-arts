package com.avatarbending.block.air.entity;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.air.temple.GateSweep;
import com.avatarbending.core.air.temple.TrialKind;
import com.avatarbending.registry.AirBlockEntities;
import com.avatarbending.world.air.AirTrialTracker;
import com.avatarbending.world.air.TempleSfx;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * One gate panel: a 2.5-wide, 3-tall wooden board turning about the hub block (spec 4 stage 1;
 * ruling R-GATEGEOM). The angle advances identically on both sides once the spin parameters
 * are synced, so the client renders the same board the server sweeps. Contact is analytic
 * (GateSweep), checked server-side every tick against nearby living entities.
 */
public class GatePanelBlockEntity extends BlockEntity implements SpinningBoard {
    private static final ResourceLocation BOARD = new ResourceLocation(AvatarBending.MODID, "textures/block/gate_panel_board.png");
    private static final int STRIKE_COOLDOWN = 10;

    private float angle;
    private float prevAngle;
    private float speed;
    private int direction;
    private int spinTicks;
    private final Map<Integer, Long> lastStrike = new HashMap<>();

    public GatePanelBlockEntity(BlockPos pos, BlockState state) {
        super(AirBlockEntities.GATE_PANEL.get(), pos, state);
        this.angle = (float) GateSweep.phaseFor(pos.getX(), pos.getZ());
        this.prevAngle = angle;
        this.direction = GateSweep.directionFor(pos.getX(), pos.getZ());
    }

    public void spin(float newSpeed, int ticks) {
        speed = Float.isFinite(newSpeed) ? Math.max(0f, Math.min(0.5f, newSpeed)) : 0f;
        spinTicks = Math.max(0, Math.min(20 * 60 * 5, ticks));
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    public boolean isSpinning() { return spinTicks > 0 && speed > 0f; }

    public float angle() { return angle; }

    public void advance() {
        prevAngle = angle;
        if (spinTicks > 0) {
            angle += direction * speed;
            spinTicks--;
            if (angle > Math.PI * 2) { angle -= (float) (Math.PI * 2); prevAngle -= (float) (Math.PI * 2); }
            if (angle < 0) { angle += (float) (Math.PI * 2); prevAngle += (float) (Math.PI * 2); }
        }
    }

    public AABB sweepBox() {
        return new AABB(worldPosition).inflate(GateSweep.HALF_WIDTH + 0.5, 0, GateSweep.HALF_WIDTH + 0.5)
                .expandTowards(0, GateSweep.BOARD_HEIGHT - 1, 0);
    }

    /** "Forcing a way through means the panels hit you" -- idle boards push too (R-GATEGEOM). */
    public void strikeAll(List<? extends LivingEntity> candidates) {
        if (level == null || level.isClientSide()) return;
        double hx = worldPosition.getX() + 0.5, hz = worldPosition.getZ() + 0.5;
        double base = worldPosition.getY();
        long now = level.getGameTime();
        for (LivingEntity e : candidates) {
            if (e.getY() >= base + GateSweep.BOARD_HEIGHT || e.getY() + e.getBbHeight() <= base) continue;
            if (!GateSweep.hits(hx, hz, angle, e.getX(), e.getZ(), e.getBbWidth() / 2.0)) continue;
            Long last = lastStrike.get(e.getId());
            if (last != null && now - last < STRIKE_COOLDOWN) continue;
            lastStrike.put(e.getId(), now);
            e.knockback(0.6, hx - e.getX(), hz - e.getZ());
            e.hurtMarked = true;
            TempleSfx.play(level, worldPosition, TempleSfx.Moment.GATE_STRIKE);
            if (e instanceof ServerPlayer sp) AirTrialTracker.onContact(sp, TrialKind.GATES);
        }
        if (lastStrike.size() > 64) lastStrike.clear();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, GatePanelBlockEntity be) {
        be.advance();
        be.strikeAll(level.getEntitiesOfClass(LivingEntity.class, be.sweepBox()));
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, GatePanelBlockEntity be) {
        be.advance();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putFloat("Angle", angle);
        tag.putFloat("Speed", speed);
        tag.putInt("SpinTicks", spinTicks);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        float a = tag.getFloat("Angle");
        angle = Float.isFinite(a) ? a : 0f;
        prevAngle = angle;
        float s = tag.getFloat("Speed");
        speed = Float.isFinite(s) ? Math.max(0f, Math.min(0.5f, s)) : 0f;
        spinTicks = Math.max(0, Math.min(20 * 60 * 5, tag.getInt("SpinTicks")));
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).inflate(GateSweep.HALF_WIDTH, 0, GateSweep.HALF_WIDTH)
                .expandTowards(0, GateSweep.BOARD_HEIGHT, 0);
    }

    // ---- SpinningBoard ----
    @Override public float renderAngle(float partial) { return prevAngle + (angle - prevAngle) * partial; }
    @Override public float boardHalfWidth() { return (float) GateSweep.HALF_WIDTH; }
    @Override public float boardHeight() { return (float) GateSweep.BOARD_HEIGHT; }
    @Override public float boardBaseY() { return 0.05f; }
    @Override public ResourceLocation boardTexture() { return BOARD; }
}
