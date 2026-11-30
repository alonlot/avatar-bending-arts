package com.avatarbending.entity.earth;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/** Neutral-jing beat 3 (earth spec 3): the lead badgermole walks to each pad of its route and stamps it. */
public class BadgermoleLeadGoal extends Goal {
    private final BadgermoleEntity mole;
    private int timer;

    public BadgermoleLeadGoal(BadgermoleEntity mole) {
        this.mole = mole;
        setFlags(EnumSet.of(Goal.Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return mole.getLeadPad() != null;
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    /** Ticks the mole stands on a pad before it stamps, and rests after a stamp. */
    public static final int SETTLE_TICKS = 10;
    public static final int REST_TICKS = 20;
    private int settled;

    @Override
    public void tick() {
        BlockPos pad = mole.getLeadPad();
        if (pad == null) return;
        if (timer > 0) {
            timer--;
            return;
        }
        double dx = mole.getX() - (pad.getX() + 0.5);
        double dz = mole.getZ() - (pad.getZ() + 0.5);
        double reach = mole.getBbWidth() / 2.0 + 0.75;   // the pad is under the mole's body
        if (dx * dx + dz * dz > reach * reach) {
            settled = 0;
            if (mole.getNavigation().isDone() || mole.tickCount % 20 == 0) {
                boolean pathed = mole.getNavigation().moveTo(pad.getX() + 0.5, pad.getY() + 1.0, pad.getZ() + 0.5, 0.8);
                // A 3.2-wide body needs a 4x4 walkable footprint at every path node, which the
                // pathfinder often refuses next to walls and floor edges. The trial chamber is open
                // ground, so without a path the mole steers straight at the pad.
                if (!pathed || mole.getNavigation().isDone()) {
                    mole.getMoveControl().setWantedPosition(pad.getX() + 0.5, pad.getY() + 1.0, pad.getZ() + 0.5, 0.8);
                }
            }
            return;
        }
        mole.getNavigation().stop();
        if (++settled >= SETTLE_TICKS) {
            settled = 0;
            mole.stampLeadPad();
            timer = REST_TICKS;
        }
    }
}
