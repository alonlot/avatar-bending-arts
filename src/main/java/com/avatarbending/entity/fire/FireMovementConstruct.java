package com.avatarbending.entity.fire;

import com.avatarbending.ability.fire.MovementRules;
import com.avatarbending.entity.BendingConstruct;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Base of the two multi-tick fire movement timers (Plan 1D task 14: {@link FlameChargeConstruct}
 * and {@link JetPropulsionConstruct}): an invisible, unsaved construct that follows its caster and
 * writes their velocity for a bounded number of ticks.
 *
 * <p>It owns the rules both share:
 * <ul>
 *   <li>{@link #movableOwner()}: the caster, or {@code null} when the effect must END - they went
 *       offline, died, changed dimension (a construct never follows a player through a portal), are
 *       now a spectator, riding, gliding on an elytra or asleep ({@link MovementRules#canBeMoved});</li>
 *   <li>{@link #cancelMovementOf}: a player has at most ONE movement effect at a time, so two
 *       controllers never fight over their velocity (casting a jet cancels a running dash and vice
 *       versa).</li>
 * </ul>
 * Nothing here is saved ({@link #shouldBeSaved()} is false): a dash or a flight interrupted by an
 * unload simply ends.
 */
public abstract class FireMovementConstruct extends BendingConstruct {

    protected FireMovementConstruct(EntityType<? extends FireMovementConstruct> type, Level level) {
        super(type, level);
    }

    /**
     * The owner while the movement may go on, else {@code null}. Also stays with the owner:
     * callers place the construct at the owner every tick so its construct-emitter effects reach
     * the owner's viewers.
     */
    @Nullable
    protected ServerPlayer movableOwner() {
        ServerPlayer owner = owner();
        if (owner == null || owner.level() != level()) return null;
        boolean movable = MovementRules.canBeMoved(owner.isAlive(), owner.isSpectator(), owner.isPassenger(),
                owner.isFallFlying(), owner.isSleeping());
        return movable ? owner : null;
    }

    /** Ends every movement construct {@code owner} has running (called before starting a new one). */
    public static void cancelMovementOf(ServerPlayer owner) {
        for (FireMovementConstruct running : owner.serverLevel().getEntitiesOfClass(FireMovementConstruct.class,
                owner.getBoundingBox().inflate(32.0), c -> c.isOwner(owner))) {
            running.discard();
        }
    }

    /** True while {@code owner} has a movement construct running (tests and callers that must not stack). */
    public static boolean hasMovementRunning(ServerPlayer owner) {
        return !owner.serverLevel().getEntitiesOfClass(FireMovementConstruct.class,
                owner.getBoundingBox().inflate(32.0), c -> c.isOwner(owner) && !c.isRemoved()).isEmpty();
    }

    /** A movement effect is a few ticks long and has no state worth restoring: never written to disk. */
    @Override
    public boolean shouldBeSaved() { return false; }
}
