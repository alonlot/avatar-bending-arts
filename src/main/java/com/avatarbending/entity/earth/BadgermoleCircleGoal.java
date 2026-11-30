package com.avatarbending.entity.earth;

import com.avatarbending.registry.EarthSounds;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;

/**
 * Neutral-jing beat 2 (earth spec 3): "the badgermoles circle ... an approaching, sniffing,
 * enormous blind animal doing nothing in particular". Every 60 ticks the mole walks to the next
 * point of a 3.5-block ring round the student; every fourth leg it closes to 1.8 blocks and sniffs.
 */
public class BadgermoleCircleGoal extends Goal {
    public static final double RADIUS = 3.5;
    public static final double SNIFF_RADIUS = 1.8;
    public static final int LEG_TICKS = 60;

    private final BadgermoleEntity mole;
    private int timer;
    private int leg;

    public BadgermoleCircleGoal(BadgermoleEntity mole) {
        this.mole = mole;
        setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return mole.getCircleTarget() != null;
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
    public void start() {
        timer = 0;
    }

    @Override
    public void tick() {
        if (mole.getCircleTarget() == null) return;
        Player student = mole.level().getPlayerByUUID(mole.getCircleTarget());
        if (student == null) return;
        mole.getLookControl().setLookAt(student, 30f, 30f);
        if (timer-- > 0) return;
        timer = LEG_TICKS;
        leg++;
        boolean sniff = leg % 4 == 0;
        double angle = leg * (Math.PI / 3.5) + mole.getId();
        double r = sniff ? SNIFF_RADIUS : RADIUS;
        mole.getNavigation().moveTo(student.getX() + Math.cos(angle) * r, student.getY(),
                student.getZ() + Math.sin(angle) * r, 0.6);
        if (sniff) mole.playSound(EarthSounds.BADGERMOLE_SNIFF.get(), 1.0f, 1.0f);
    }
}
