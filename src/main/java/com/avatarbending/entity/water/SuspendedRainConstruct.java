package com.avatarbending.entity.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.water.WaterCast;
import com.avatarbending.ability.water.WaterSpoutVfx;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * #12 shift, suspending rain: during rain every droplet near the bender freezes in place for a few
 * seconds (the suspended rain in front of Yon Rha). The client draws the hanging drops
 * ({@code WaterBodyRenderer.droplets}) over a field of {@link #RADIUS} blocks that settles from
 * falling rain into stillness in the first ticks (a client-side look only).
 *
 * <p><b>D7</b>: it also halts projectiles through the field - canon shows only an atmospheric
 * effect; the defensive function is what makes it worth a slot. Halted projectiles hang weightless
 * until the field ends (or its bender is gone), then fall as they were. The bender's own
 * projectiles and their allies' ({@link WaterCast#isAlly}) are never halted. The held ids are saved
 * with the field (at most {@value #MAX_HELD}) and the projectiles are let go when the field leaves
 * the world for any reason, so none stays frozen for good.
 */
public class SuspendedRainConstruct extends WaterConstruct {
    public static final double RADIUS = 8.0;
    public static final int LIFE_TICKS = 100;
    /** The drops finish stopping this many ticks after the cast (the client render's settle time). */
    public static final int SETTLE_TICKS = 10;
    /** At most this many projectiles hang in one field (and are saved with it). */
    public static final int MAX_HELD = 64;

    private final Map<UUID, Boolean> held = new LinkedHashMap<>();
    private int halted;

    public SuspendedRainConstruct(EntityType<? extends SuspendedRainConstruct> type, Level level) {
        super(type, level);
    }

    public int haltedCount() { return halted; }

    /** Projectiles hanging in the field right now. */
    public int heldCount() { return held.size(); }

    /** Frozen rain is a haze of ice glints, not a block. */
    @Override public boolean rendersAsBlock() { return false; }

    @Override
    protected void waterTick(@Nullable ServerPlayer owner) {
        ServerLevel level = (ServerLevel) level();
        if (owner == null) { // no bender, no field: the drops fall
            discard();
            return;
        }
        Vec3 centre = owner.position().add(0, 1, 0);
        setPos(centre.x, centre.y, centre.z);
        for (Projectile p : level.getEntitiesOfClass(Projectile.class, new AABB(centre, centre).inflate(RADIUS),
                p -> p.isAlive() && p.position().distanceToSqr(centre) <= RADIUS * RADIUS
                        && !WaterCast.isAlly(owner, p) && !WaterCast.isAlly(owner, p.getOwner()))) {
            if (!held.containsKey(p.getUUID())) {
                if (held.size() >= MAX_HELD) continue;
                held.put(p.getUUID(), p.isNoGravity());
                halted++;
            }
            p.setDeltaMovement(Vec3.ZERO);
            p.setNoGravity(true);
            p.hasImpulse = true;
            p.hurtMarked = true;
        }
    }

    private void release() {
        if (!(level() instanceof ServerLevel level)) return;
        for (Map.Entry<UUID, Boolean> e : held.entrySet()) {
            Entity entity = level.getEntity(e.getKey());
            if (entity instanceof Projectile p && p.isAlive()) p.setNoGravity(e.getValue());
        }
        held.clear();
    }

    @Override
    public void remove(RemovalReason reason) {
        release();
        super.remove(reason);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        ListTag list = new ListTag();
        for (Map.Entry<UUID, Boolean> e : held.entrySet()) {
            if (list.size() >= MAX_HELD) break;
            CompoundTag one = new CompoundTag();
            one.put("Id", NbtUtils.createUUID(e.getKey()));
            one.putBoolean("Gravity", e.getValue());
            list.add(one);
        }
        tag.put("Held", list);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        held.clear();
        ListTag list = tag.getList("Held", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size() && held.size() < MAX_HELD; i++) {
            CompoundTag one = list.getCompound(i);
            if (!one.contains("Id")) continue;
            try {
                held.put(NbtUtils.loadUUID(one.get("Id")), one.getBoolean("Gravity"));
            } catch (IllegalArgumentException badId) {
                // a corrupt id is skipped
            }
        }
    }

    /** A faint glitter on top of the mesh drops: the field's cold. */
    @Override
    protected VfxSpec vfxSpec() {
        return WaterSpoutVfx.frozenRain(position(), RADIUS * 0.8, tickCount, SETTLE_TICKS);
    }
}
