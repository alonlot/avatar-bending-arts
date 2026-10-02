package com.avatarbending.primitive;

import com.avatarbending.AvatarBending;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * Controller ruling R-NODROP: while a {@link FireWorldEdit} edit runs, NO item (or experience
 * orb) may spawn in the edited block's neighbourhood.
 *
 * <p>Why this exists: {@code FireWorldEdit} itself never drops anything, but setting a block
 * notifies its neighbours, and {@code Level#markAndNotifyBlock} clears the
 * {@code UPDATE_SUPPRESS_DROPS} bit before calling their {@code updateShape}. A neighbour whose
 * new shape is air then goes through {@code Block#updateOrDestroy} ->
 * {@code destroyBlock(pos, true)} and drops its loot: a torch on a removed snow block, the lower
 * half of tall grass whose upper half burned (seeds), a rail or carpet on melted ice. Those
 * dependents may still break - that is the permanent world change - but they must not produce
 * items (master spec 5.4, "nothing drops items").
 *
 * <p>How: each edit opens a {@link Scope} covering the edited positions +/-1 block (a small
 * margin of 0.25 absorbs {@code popResource}'s jitter) on that level. A highest-priority
 * {@link EntityJoinLevelEvent} listener cancels any {@link ItemEntity} or {@link ExperienceOrb}
 * joining that level inside an open scope's box. Scopes are closed in {@code finally}
 * (try-with-resources). Server-thread only: client-side joins return before touching the scope
 * list, and every scope is opened and closed synchronously within one edit call.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class EditDropSuppression {
    private static final double MARGIN = 0.25;
    private static final List<Scope> ACTIVE = new ArrayList<>();

    private EditDropSuppression() {}

    /** An open suppression window; close it (try-with-resources) when the edit is done. */
    public static final class Scope implements AutoCloseable {
        private final Level level;
        private final AABB box;

        private Scope(Level level, AABB box) {
            this.level = level;
            this.box = box;
        }

        @Override
        public void close() {
            ACTIVE.remove(this);
        }
    }

    /**
     * Opens a scope covering every block within 1 of any of {@code positions} (the bounding box
     * of the positions grown by one block on each side).
     */
    public static Scope open(Level level, BlockPos... positions) {
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (BlockPos p : positions) {
            minX = Math.min(minX, p.getX()); maxX = Math.max(maxX, p.getX());
            minY = Math.min(minY, p.getY()); maxY = Math.max(maxY, p.getY());
            minZ = Math.min(minZ, p.getZ()); maxZ = Math.max(maxZ, p.getZ());
        }
        AABB box = new AABB(minX - 1, minY - 1, minZ - 1, maxX + 2, maxY + 2, maxZ + 2).inflate(MARGIN);
        Scope scope = new Scope(level, box);
        ACTIVE.add(scope);
        return scope;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || event.loadedFromDisk()) return;
        Entity entity = event.getEntity();
        if (!(entity instanceof ItemEntity) && !(entity instanceof ExperienceOrb)) return;
        if (ACTIVE.isEmpty()) return;
        for (Scope scope : ACTIVE) {
            if (scope.level == event.getLevel() && scope.box.contains(entity.position())) {
                event.setCanceled(true);
                return;
            }
        }
    }
}
