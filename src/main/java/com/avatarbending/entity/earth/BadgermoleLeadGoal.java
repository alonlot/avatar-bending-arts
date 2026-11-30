package com.avatarbending.entity.earth;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/** Neutral-jing beat 3 (earth spec 3): the lead badgermole walks to the pad it will stamp. */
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

    @Override
    public void tick() {
        BlockPos pad = mole.getLeadPad();
        if (pad == null || timer-- > 0) return;
        timer = 20;
        if (mole.distanceToSqr(pad.getX() + 0.5, pad.getY() + 1.0, pad.getZ() + 0.5) > 2.25) {
            mole.getNavigation().moveTo(pad.getX() + 0.5, pad.getY() + 1.0, pad.getZ() + 0.5, 0.8);
        }
    }
}
