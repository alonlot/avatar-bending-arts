package com.avatarbending.entity.creatures;

import com.avatarbending.core.creatures.BadgermoleRules.Mood;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;

/** The badgermole's own AI goals (creatures spec 3.3). */
final class BadgermoleGoals {
    private BadgermoleGoals() {}

    /** While warning: stand reared up, facing the trespasser's vibrations. */
    static final class Warn extends Goal {
        private final BadgermoleEntity mole;

        Warn(BadgermoleEntity mole) {
            this.mole = mole;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return mole.mood() == Mood.WARNING && !mole.isVehicle();
        }

        @Override
        public void start() {
            mole.getNavigation().stop();
        }

        @Override
        public void tick() {
            Player t = mole.trespasser();
            if (t != null) mole.getLookControl().setLookAt(t, 30f, 30f);
        }
    }

    /** Approach a player standing still nearby, to sniff them (the lesson, ruling C-4). */
    static final class ApproachStill extends Goal {
        private static final double SEEK = 10.0;
        private static final double CLOSE = 2.8;
        private final BadgermoleEntity mole;
        private Player target;
        private int recheck;

        ApproachStill(BadgermoleEntity mole) {
            this.mole = mole;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private Player find() {
            long now = mole.level().getGameTime();
            Player best = null;
            double bestD = Double.MAX_VALUE;
            for (BadgermoleVibrations.Listener l : BadgermoleVibrations.near(mole.level(), mole.position(), SEEK)) {
                Player p = l.player();
                if (p == null || !l.still(now)) continue;
                double d = p.distanceTo(mole);
                if (d < bestD) {
                    bestD = d;
                    best = p;
                }
            }
            return best;
        }

        @Override
        public boolean canUse() {
            Mood m = mole.mood();
            if ((m != Mood.CALM && m != Mood.TRANQUIL) || mole.isVehicle() || mole.isOrderedToSit()) return false;
            target = find();
            return target != null && target.distanceTo(mole) > CLOSE;
        }

        @Override
        public boolean canContinueToUse() {
            Mood m = mole.mood();
            if (m != Mood.CALM && m != Mood.TRANQUIL) return false;
            return target != null && target.isAlive() && target.distanceTo(mole) > CLOSE && target.distanceTo(mole) < SEEK + 2;
        }

        @Override
        public void tick() {
            mole.getLookControl().setLookAt(target, 20f, 20f);
            if (--recheck <= 0) {
                recheck = 10;
                mole.getNavigation().moveTo(target, 0.75);
            }
        }

        @Override
        public void stop() {
            target = null;
            mole.getNavigation().stop();
        }
    }
}
