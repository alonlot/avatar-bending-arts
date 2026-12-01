package com.avatarbending.world.earth;

import com.avatarbending.core.earth.EarthMatter;
import com.avatarbending.core.earth.SeismicFidelity;
import com.avatarbending.core.earth.SeismicMarker;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Seismic sense's vibration scan (earth spec #12): creatures touching the ground within the
 * fidelity's radius - through walls, because this is vibration, not sight - plus, with entity
 * detail, nearby metal blocks and underground cavities. On sand (no entity detail) creatures are
 * fuzzy, jittered blobs with no identity. Flying and floating things make no vibration.
 */
public final class SeismicScanner {
    public static final int MAX_ENTITIES = 64;
    public static final int MAX_METAL = 32;
    public static final int MAX_CAVITIES = 64;
    /** Metal is felt this close (blocks); cavities this far around, 2..CAVITY_DEPTH below the feet. */
    public static final int METAL_RADIUS = 6;
    public static final int CAVITY_RADIUS = 8;
    public static final int CAVITY_DEPTH = 12;

    private SeismicScanner() {}

    public static List<SeismicMarker> scan(ServerPlayer player, SeismicFidelity fidelity) {
        List<SeismicMarker> out = new ArrayList<>();
        if (fidelity == SeismicFidelity.NONE) return out;
        ServerLevel level = player.serverLevel();
        int r = Math.max(1, fidelity.radius());
        Vec3 centre = player.position();
        int entities = 0;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(r),
                e -> e != player && e.isAlive())) {
            if (entities >= MAX_ENTITIES) break;
            if (e.position().distanceTo(centre) > r) continue;
            if (!feelsTheGround(e)) continue;
            out.add(creature(e, fidelity));
            entities++;
        }
        if (!fidelity.entityDetail()) return out;

        BlockPos feet = player.blockPosition();
        int metalR = Math.min(r, METAL_RADIUS);
        int metal = 0;
        for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-metalR, -metalR, -metalR), feet.offset(metalR, metalR, metalR))) {
            if (metal >= MAX_METAL) break;
            if (!level.isLoaded(pos)) continue;
            BlockState s = level.getBlockState(pos);
            if (!s.isAir() && EarthBlockTags.of(level, pos, s) == EarthMatter.Bendability.METAL) {
                out.add(new SeismicMarker(SeismicMarker.METAL, pos.getX() + 0.5f, pos.getY(), pos.getZ() + 0.5f, 1f, 1f));
                metal++;
            }
        }

        int cavR = Math.min(r, CAVITY_RADIUS);
        int cavities = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dy = -2; dy >= -CAVITY_DEPTH && cavities < MAX_CAVITIES; dy--) {
            for (int dx = -cavR; dx <= cavR && cavities < MAX_CAVITIES; dx++) {
                for (int dz = -cavR; dz <= cavR && cavities < MAX_CAVITIES; dz++) {
                    if (dx * dx + dz * dz > cavR * cavR) continue;
                    pos.set(feet.getX() + dx, feet.getY() + dy, feet.getZ() + dz);
                    if (isHollow(level, pos)) {
                        out.add(new SeismicMarker(SeismicMarker.CAVITY, pos.getX() + 0.5f, pos.getY(), pos.getZ() + 0.5f, 1f, 1f));
                        cavities++;
                    }
                }
            }
        }
        return out;
    }

    /** On the ground, in water or on a ladder: a body whose weight reaches the earth. */
    public static boolean feelsTheGround(LivingEntity e) {
        return e.onGround() || e.isInWater() || e.onClimbable();
    }

    /** The marker for a felt creature: its true box with entity detail, a jittered blob without. */
    public static SeismicMarker creature(LivingEntity e, SeismicFidelity fidelity) {
        if (!fidelity.entityDetail()) {
            return new SeismicMarker(SeismicMarker.FUZZY,
                    (float) e.getX() + SeismicMarker.jitter(e.getId(), 0), (float) e.getY(),
                    (float) e.getZ() + SeismicMarker.jitter(e.getId(), 2), 1.5f, 1.5f);
        }
        return withKind(e, e instanceof Player ? SeismicMarker.PLAYER
                : e instanceof Enemy ? SeismicMarker.HOSTILE : SeismicMarker.PASSIVE);
    }

    /** The subject of a heartbeat read (its silhouette beats on the overlay). */
    public static SeismicMarker heartMarker(LivingEntity e) {
        return withKind(e, SeismicMarker.HEART);
    }

    static SeismicMarker withKind(LivingEntity e, byte kind) {
        float w = Math.max(0.1f, Math.min(e.getBbWidth(), SeismicMarker.MAX_SIZE));
        float h = Math.max(0.1f, Math.min(e.getBbHeight(), SeismicMarker.MAX_SIZE));
        return new SeismicMarker(kind, (float) e.getX(), (float) e.getY(), (float) e.getZ(), w, h, e.getId());
    }

    /** An air cell inside the world with earth over it (not open sky a few blocks down a pit). */
    static boolean isHollow(ServerLevel level, BlockPos pos) {
        if (!level.isInWorldBounds(pos) || !level.isLoaded(pos) || !level.getBlockState(pos).isAir()) return false;
        for (int i = 1; i <= 4; i++) {
            if (!level.getBlockState(pos.above(i)).isAir()) return true;
        }
        return false;
    }
}
