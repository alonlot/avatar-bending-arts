package com.avatarbending.entity.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.water.WaterCast;
import com.avatarbending.ability.water.WaterSoundCues;
import com.avatarbending.ability.water.WaterSpout;
import com.avatarbending.ability.water.WaterSpoutVfx;
import com.avatarbending.core.air.GliderController;
import com.avatarbending.core.water.SpoutMath;
import com.avatarbending.primitive.Targeting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * #11: the water spout (a coiling pillar of water under the bender; it lifts them to its capped
 * height and holds them there with the fall cleared, and it follows them as they move) and the
 * maelstrom (a whirlpool on open water that drags every other body toward its eye and batters
 * those at it).
 *
 * <p>The client reads the synced {@link #kind()} and {@link #columnHeight()} to draw the twisting
 * translucent column ({@code WaterBodyRenderer.column}); the server's spray rides on it
 * ({@link WaterSpoutVfx}).
 */
public class WaterSpoutConstruct extends WaterConstruct {
    public enum Kind { SPOUT, MAELSTROM, DRILL, TORNADO }

    /** The widest a maelstrom's pull reaches ({@link SpoutMath#maelstromReach}). */
    public static final double MAELSTROM_RADIUS = 8.0;
    /** The drill's spinning column shows this long (the bore itself is instant, on the strike). */
    public static final int DRILL_TICKS = 14;
    /** Blocks per tick the bender rises while the pillar is still growing under them. */
    public static final double RISE_SPEED = 0.35;
    private static final int LOOP_PERIOD_TICKS = 30;
    /** The pillar recounts the water around its foot this often and lowers its cap to match. */
    public static final int RECOUNT_PERIOD_TICKS = 10;
    /** Blocks per tick a bender sinks when the pillar's cap drops below their feet. */
    public static final double SINK_SPEED = 0.25;
    /** A maelstrom batters one body for at most this much damage over its whole life. */
    public static final float MAELSTROM_MAX_DAMAGE_PER_BODY = 8f;
    private static final int MAX_TRACKED_BODIES = 64;

    private static final EntityDataAccessor<Integer> DATA_KIND =
            SynchedEntityData.defineId(WaterSpoutConstruct.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_HEIGHT =
            SynchedEntityData.defineId(WaterSpoutConstruct.class, EntityDataSerializers.FLOAT);

    private int maxHeight;
    /** The height the cast asked for (the hold); the water around the foot may hold the pillar lower. */
    private int requested = SpoutMath.MAX_HEIGHT;
    private double baseY;
    /** Raised in the Avatar State: the ceiling is {@link SpoutMath#AVATAR_MAX_HEIGHT} and the water goes twice as far. */
    private boolean avatar;
    private final Map<UUID, Integer> thrown = new HashMap<>();
    private final Map<UUID, Float> battered = new HashMap<>();

    public WaterSpoutConstruct(EntityType<? extends WaterSpoutConstruct> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_KIND, Kind.SPOUT.ordinal());
        this.entityData.define(DATA_HEIGHT, 0.6f);
    }

    public void setupSpout(int maxHeight, double baseY) {
        setupSpout(maxHeight, baseY, SpoutMath.MAX_HEIGHT);
    }

    /** {@code requested} is the hold's ask; the recount never raises the pillar past it. */
    public void setupSpout(int maxHeight, double baseY, int requested) {
        setupSpout(maxHeight, baseY, requested, false);
    }

    /** {@link #setupSpout(int, double, int)} raised in the Avatar State when {@code avatarState}. */
    public void setupSpout(int maxHeight, double baseY, int requested, boolean avatarState) {
        this.avatar = avatarState;
        this.entityData.set(DATA_KIND, Kind.SPOUT.ordinal());
        int ceiling = SpoutMath.maxHeight(avatarState);
        this.maxHeight = Math.max(0, Math.min(ceiling, maxHeight));
        this.requested = Math.max(0, Math.min(ceiling, requested));
        this.baseY = baseY;
        this.entityData.set(DATA_HEIGHT, 0.6f);
    }

    /** A whirlpool whose rim is {@code radius} blocks (the pool's own size); bodies are pulled from further out. */
    public void setupMaelstrom(double radius) {
        this.entityData.set(DATA_KIND, Kind.MAELSTROM.ordinal());
        this.entityData.set(DATA_HEIGHT, (float) Math.max(1.0, Math.min(MAELSTROM_RADIUS, radius)));
    }

    /**
     * The Avatar State's tornado: an upright funnel raised at {@code from} that travels along {@code heading}
     * (a flat unit vector) at {@link SpoutMath#TORNADO_SPEED}, drawing in and throwing what it passes.
     */
    public void setupTornado(Vec3 from, Vec3 heading) {
        this.entityData.set(DATA_KIND, Kind.TORNADO.ordinal());
        Vec3 d = new Vec3(heading.x, 0, heading.z);
        if (d.lengthSqr() < 1e-8) d = new Vec3(0, 0, 1);
        d = d.normalize();
        setPos(from.x, from.y, from.z);
        setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
        this.entityData.set(DATA_HEIGHT, (float) SpoutMath.TORNADO_HEIGHT);
    }

    /** The tornado's flat heading (from its yaw). */
    public Vec3 tornadoHeading() {
        double yaw = Math.toRadians(getYRot());
        return new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
    }

    /** The cosmetic spinning column of #11 R: from {@code from} along the line to {@code to}. */
    public void setupDrill(Vec3 from, Vec3 to) {
        this.entityData.set(DATA_KIND, Kind.DRILL.ordinal());
        Vec3 d = to.subtract(from);
        double len = d.length();
        if (!(len > 1e-3) || !Double.isFinite(len)) d = new Vec3(0, 0, 1);
        else d = d.scale(1.0 / len);
        setPos(from.x, from.y, from.z);
        setYRot((float) (Math.toDegrees(Math.atan2(-d.x, d.z))));
        setXRot((float) (-Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, d.y))))));
        this.entityData.set(DATA_HEIGHT, (float) Math.max(0.5, Math.min(16.0, len)));
    }

    public Kind kind() {
        Kind[] all = Kind.values();
        return all[Math.max(0, Math.min(all.length - 1, this.entityData.get(DATA_KIND)))];
    }

    /** A maelstrom's visible radius (synced). */
    public double maelstromRadius() { return this.entityData.get(DATA_HEIGHT); }

    /** The most blocks this spout can raise its bender: {@link SpoutMath#height} of the water counted. */
    public int maxHeight() { return maxHeight; }

    /** The pillar's current height (spout), whirlpool radius (maelstrom) or bore length (drill), synced for the renderer. */
    public float columnHeight() { return this.entityData.get(DATA_HEIGHT); }

    /** The pillar is a mesh and spray: a frozen one is not a block of ice. */
    @Override public boolean rendersAsBlock() { return false; }

    @Override
    protected void waterTick(@Nullable ServerPlayer owner) {
        ServerLevel level = (ServerLevel) level();
        switch (kind()) {
            case SPOUT -> spoutTick(level, owner);
            case MAELSTROM -> maelstromTick(level, owner);
            case DRILL -> { } // a show: the blocks were bored on the strike
            case TORNADO -> tornadoTick(level, owner);
        }
    }

    // ---- the spout -----------------------------------------------------------------------------

    private void spoutTick(ServerLevel level, @Nullable ServerPlayer owner) {
        if (owner == null || !owner.isAlive() || owner.level() != level) {
            collapse();
            return;
        }
        baseY = groundBelow(level, owner, baseY);
        setPos(owner.getX(), baseY, owner.getZ());
        // A hovering bender must not trip vanilla's "Flying is not enabled" kick (the glider does the same).
        GliderController.resetFloatingKick(owner);
        if (tickCount > 0 && tickCount % RECOUNT_PERIOD_TICKS == 0) {
            // The pillar is only as tall as the water under its foot can hold: walking off the pool lowers it.
            int water = WaterSpout.availableWaterAt(level, BlockPos.containing(owner.getX(), baseY, owner.getZ()));
            maxHeight = Math.min(maxHeight, SpoutMath.cappedHeight(requested, water, avatar));
            if (maxHeight <= 0) {
                collapse();
                return;
            }
        }
        double top = baseY + maxHeight;
        double feet = owner.getY();
        boolean blocked = ceilingAbove(level, owner);
        Vec3 v = owner.getDeltaMovement();
        double vy;
        if (feet < top - 0.2 && !blocked) vy = RISE_SPEED;
        else if (feet > top + 0.3) vy = -SINK_SPEED; // the cap dropped under them: sink with the pillar
        else vy = 0.0;
        owner.setDeltaMovement(v.x, vy, v.z);
        owner.resetFallDistance();
        owner.hurtMarked = true;
        // The pillar always reaches the bender's feet (and never past the cap).
        float column = (float) Math.max(0.6, Math.min(maxHeight + 0.3, feet - baseY + 0.3));
        this.entityData.set(DATA_HEIGHT, column);
        if (tickCount % LOOP_PERIOD_TICKS == 1) {
            WaterSoundCues.playFamily(level, position(), "water_spout", "loop", 0.8f);
        }
    }

    /**
     * The pillar ends (expiry, collapse, a recount that finds no water): a bender still in the air is
     * lowered gently - the fall is cleared and Slow Falling lasts well past the longest drop - never dropped.
     */
    private void lowerOwnerGently() {
        if (kind() != Kind.SPOUT || !(level() instanceof ServerLevel level)) return;
        ServerPlayer owner = waterOwner();
        if (owner == null || !owner.isAlive() || owner.level() != level) return;
        double above = owner.getY() - baseY;
        if (above < 0.5) return;
        int ticks = Math.min(600, 60 + (int) Math.ceil(above * 6));
        owner.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, ticks, 0, false, false));
        owner.resetFallDistance();
    }

    @Override
    public void collapse() {
        lowerOwnerGently();
        super.collapse();
    }

    /** The top of the first solid or liquid block under the bender's feet (within reach), else {@code fallback}. */
    private double groundBelow(ServerLevel level, ServerPlayer owner, double fallback) {
        BlockPos.MutableBlockPos p = owner.blockPosition().mutable();
        for (int i = 0; i <= maxHeight + 3; i++) {
            BlockState s = level.getBlockState(p);
            if (!s.getCollisionShape(level, p).isEmpty() || !s.getFluidState().isEmpty()) return p.getY() + 1.0;
            p.move(0, -1, 0);
        }
        return fallback;
    }

    private static boolean ceilingAbove(ServerLevel level, ServerPlayer owner) {
        BlockPos head = BlockPos.containing(owner.getX(), owner.getY() + owner.getBbHeight() + 0.4, owner.getZ());
        return !level.getBlockState(head).getCollisionShape(level, head).isEmpty();
    }

    // ---- the maelstrom ---------------------------------------------------------------------------

    private void maelstromTick(ServerLevel level, @Nullable ServerPlayer owner) {
        Vec3 centre = position();
        double reach = SpoutMath.maelstromReach(maelstromRadius());
        for (LivingEntity e : Targeting.sphere(level, centre, reach, owner)) {
            if (isOwnedBy(e) || WaterCast.isAlly(owner, e)) continue;
            Vec3 to = centre.subtract(e.getX(), e.getY(), e.getZ());
            Vec3 flat = new Vec3(to.x, 0, to.z);
            double dist = flat.length();
            if (dist < 0.05) continue;
            Vec3 inward = flat.scale(1.0 / dist);
            Vec3 tangent = new Vec3(-inward.z, 0, inward.x);
            double pull = SpoutMath.pull(dist, reach);
            double swirl = SpoutMath.swirl(dist, reach);
            Vec3 push = inward.scale(pull).add(tangent.scale(swirl));
            e.setDeltaMovement(e.getDeltaMovement().add(push));
            e.hurtMarked = true;
            if (tickCount % 10 == 0 && dist < 1.5) batter(e);
        }
        if (tickCount % LOOP_PERIOD_TICKS == 1) {
            WaterSoundCues.playFamily(level, centre, "water_spout", "loop", 1f);
        }
    }

    // ---- the Avatar State tornado ----------------------------------------------------------------

    private void tornadoTick(ServerLevel level, @Nullable ServerPlayer owner) {
        Vec3 dir = tornadoHeading();
        Vec3 here = position();
        double nx = here.x + dir.x * SpoutMath.TORNADO_SPEED;
        double nz = here.z + dir.z * SpoutMath.TORNADO_SPEED;
        double ny = here.y;
        BlockPos ahead = BlockPos.containing(nx + dir.x * 0.6, ny + 0.5, nz + dir.z * 0.6);
        if (!level.getBlockState(ahead).getCollisionShape(level, ahead).isEmpty()) {
            BlockPos up = ahead.above(2);
            if (level.getBlockState(up).getCollisionShape(level, up).isEmpty()) ny += 1.0; // a step: climb it
            else {
                collapse(); // a wall ends the run
                return;
            }
        }
        ny = groundNear(level, nx, ny, nz);
        setPos(nx, ny, nz);
        Vec3 centre = position();
        double reach = SpoutMath.TORNADO_TOP_RADIUS + SpoutMath.TORNADO_PULL_MARGIN;
        AABB box = new AABB(centre.x - reach, centre.y - 0.5, centre.z - reach,
                centre.x + reach, centre.y + SpoutMath.TORNADO_HEIGHT + 0.5, centre.z + reach);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && !e.isSpectator() && !isOwnedBy(e) && !WaterCast.isAlly(owner, e))) {
            double offX = e.getX() - centre.x, offZ = e.getZ() - centre.z;
            double dist = Math.sqrt(offX * offX + offZ * offZ);
            double f = Math.max(0, Math.min(1, (e.getY() - centre.y) / SpoutMath.TORNADO_HEIGHT));
            double wall = SpoutMath.tornadoRadius(f) + e.getBbWidth() * 0.5;
            Integer last = thrown.get(e.getUUID());
            boolean cooling = last != null && tickCount - last < SpoutMath.TORNADO_THROW_GAP;
            if (dist <= wall && !cooling) {
                double[] v = SpoutMath.tornadoThrow(offX, offZ, dir.x, dir.z);
                e.setDeltaMovement(v[0], v[1], v[2]);
                e.hurtMarked = true;
                e.resetFallDistance();
                if (thrown.size() < MAX_TRACKED_BODIES || thrown.containsKey(e.getUUID())) thrown.put(e.getUUID(), tickCount);
                batter(e);
                WaterSoundCues.playFamily(level, e.position(), "water_spout", "impact", 0.8f);
            } else if (!cooling && dist > 0.05) {
                // Drawn in toward the axis and round it.
                Vec3 inward = new Vec3(-offX / dist, 0, -offZ / dist);
                Vec3 tangent = new Vec3(-inward.z, 0, inward.x);
                e.setDeltaMovement(e.getDeltaMovement().add(inward.scale(0.18)).add(tangent.scale(0.08))
                        .add(dir.scale(SpoutMath.TORNADO_SPEED)));
                e.hurtMarked = true;
            }
        }
        if (tickCount % LOOP_PERIOD_TICKS == 1) {
            WaterSoundCues.playFamily(level, centre, "water_spout", "loop", 1f);
        }
    }

    /** The y at (x, z) to stand on: the top of the first solid block within a few blocks below {@code y}, else a gentle fall. */
    private static double groundNear(ServerLevel level, double x, double y, double z) {
        BlockPos.MutableBlockPos p = BlockPos.containing(x, y + 0.6, z).mutable();
        for (int i = 0; i < 5; i++) {
            BlockState s = level.getBlockState(p);
            if (!s.getCollisionShape(level, p).isEmpty()) {
                return p.getY() + s.getCollisionShape(level, p).max(net.minecraft.core.Direction.Axis.Y);
            }
            p.move(0, -1, 0);
        }
        return y - 0.3;
    }

    /** One blow of the whirlpool, within the per-body cap (the map is bounded too). */
    private void batter(LivingEntity e) {
        float dealt = battered.getOrDefault(e.getUUID(), 0f);
        float blow = Math.min(iceDamage(2f), MAELSTROM_MAX_DAMAGE_PER_BODY - dealt);
        if (blow <= 0f || (!battered.containsKey(e.getUUID()) && battered.size() >= MAX_TRACKED_BODIES)) return;
        if (e.hurt(damageSource(), blow)) battered.put(e.getUUID(), dealt + blow);
    }

    // ---- look ----------------------------------------------------------------------------------------

    @Override
    protected VfxSpec vfxSpec() {
        return switch (kind()) {
            case SPOUT -> WaterSpoutVfx.spout(position(), columnHeight(), phase(), tickCount);
            case MAELSTROM -> WaterSpoutVfx.maelstrom(position(), maelstromRadius(), phase(), tickCount);
            case TORNADO -> WaterSpoutVfx.tornado(position(), phase(), tickCount);
            case DRILL -> WaterSpoutVfx.drill(position(), position().add(getViewVector(1f).scale(columnHeight())),
                    phase(), tickCount);
        };
    }

    @Override
    protected void onExpire() {
        lowerOwnerGently();
        if (kind() != Kind.DRILL) {
            vfx().play(WaterSpoutVfx.collapse(position(), kind() == Kind.SPOUT ? columnHeight() : 1f, phase()));
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        Kind[] all = Kind.values();
        this.entityData.set(DATA_KIND, Math.max(0, Math.min(all.length - 1, tag.getInt("Kind"))));
        avatar = tag.getBoolean("Avatar");
        int ceiling = SpoutMath.maxHeight(avatar);
        maxHeight = Math.max(0, Math.min(ceiling, tag.getInt("MaxHeight")));
        requested = tag.contains("Requested") ? Math.max(0, Math.min(ceiling, tag.getInt("Requested")))
                : ceiling;
        double base = tag.getDouble("BaseY");
        baseY = Double.isFinite(base) ? base : getY();
        float extent = tag.getFloat("Extent");
        if (!Float.isFinite(extent)) extent = 0.6f;
        this.entityData.set(DATA_HEIGHT, switch (kind()) {
            case MAELSTROM -> (float) Math.max(1.0, Math.min(MAELSTROM_RADIUS, extent));
            case DRILL -> Math.max(0.5f, Math.min(16f, extent)); // the bore keeps its length across a reload
            case SPOUT -> 0.6f;
            case TORNADO -> (float) SpoutMath.TORNADO_HEIGHT;
        });
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Kind", kind().ordinal());
        tag.putInt("MaxHeight", maxHeight);
        tag.putInt("Requested", requested);
        tag.putBoolean("Avatar", avatar);
        tag.putDouble("BaseY", baseY);
        tag.putFloat("Extent", columnHeight());
    }
}
