package com.avatarbending.entity.earth;

import com.avatarbending.core.earth.VibrationSense;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;
import java.util.List;

/**
 * Samples nearby players every {@link VibrationSense#SAMPLE_TICKS} and hands them to
 * {@link BadgermoleEntity#updateVibrationTarget}. The sample clock is the goal's own: goal
 * selection only runs on ticks where {@code tickCount + id} is even, so a plain
 * {@code tickCount % SAMPLE_TICKS == 0} would never fire for a mole with an odd entity id.
 */
public class BadgermoleVibrationTargetGoal extends Goal {
    private final BadgermoleEntity mole;
    private int nextSample;

    public BadgermoleVibrationTargetGoal(BadgermoleEntity mole) {
        this.mole = mole;
        setFlags(EnumSet.of(Goal.Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        return mole.tickCount >= nextSample;
    }

    @Override
    public void start() {
        nextSample = mole.tickCount + VibrationSense.SAMPLE_TICKS;
        List<Player> near = mole.level().getEntitiesOfClass(Player.class,
                mole.getBoundingBox().inflate(VibrationSense.HOSTILE_RANGE + 2.0));
        mole.updateVibrationTarget(near, mole.level().getGameTime());
    }

    @Override
    public boolean canContinueToUse() {
        return false;
    }
}
