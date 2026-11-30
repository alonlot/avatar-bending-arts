package com.avatarbending.entity.creatures;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/** The winged lemur's own AI goals (creatures spec 3.2). */
final class LemurGoals {
    private LemurGoals() {}

    /**
     * Fetches fruit for the owner: every {@value #SCAN_INTERVAL} ticks a tame, standing lemur looks
     * for fruit items and ripe sweet berry bushes within {@value #RANGE} blocks, goes to them
     * (hopping, climbing, gliding and flapping), takes the fruit or picks the bush, and drops it at
     * the owner's feet. Fruit already lying at the owner's feet is left alone.
     */
    static final class Fetch extends Goal {
        static final double RANGE = 12.0;
        static final int SCAN_INTERVAL = 40;
        /** Fruit this close to the owner counts as delivered. */
        static final double DELIVERED = 3.0;
        static final double REACH = 1.4;
        private final WingedLemurEntity lemur;
        private ItemEntity item;
        private BlockPos bush;
        private int nextScan;
        private int timeout;
        private int repath;

        Fetch(WingedLemurEntity lemur) {
            this.lemur = lemur;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        private boolean able() {
            return lemur.isTame() && !lemur.isOrderedToSit() && !lemur.isPassenger() && lemur.getOwner() != null;
        }

        @Override
        public boolean canUse() {
            if (!able()) return false;
            if (lemur.hasCarried()) return true;
            if (--nextScan > 0) return false;
            nextScan = SCAN_INTERVAL;
            return findTarget(lemur.getOwner());
        }

        @Override
        public boolean canContinueToUse() {
            if (!able() || timeout <= 0) return false;
            if (lemur.hasCarried()) return true;
            if (item != null) return item.isAlive();
            return bush != null && ripe(lemur.level().getBlockState(bush));
        }

        @Override
        public void start() {
            timeout = 600;
            repath = 0;
            lemur.resetFetchIdle();
        }

        @Override
        public void stop() {
            item = null;
            bush = null;
            lemur.getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        static boolean ripe(BlockState state) {
            return state.is(Blocks.SWEET_BERRY_BUSH) && state.getValue(SweetBerryBushBlock.AGE) >= 2;
        }

        private boolean findTarget(LivingEntity owner) {
            List<ItemEntity> fruit = lemur.level().getEntitiesOfClass(ItemEntity.class,
                    lemur.getBoundingBox().inflate(RANGE, 4.0, RANGE),
                    e -> e.isAlive() && e.getItem().is(WingedLemurEntity.FOOD) && e.distanceTo(owner) > DELIVERED
                            && e.distanceTo(lemur) <= RANGE);
            item = fruit.stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(lemur))).orElse(null);
            if (item != null) return true;
            BlockPos at = lemur.blockPosition();
            BlockPos best = null;
            double bestD = Double.MAX_VALUE;
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-12, -3, -12), at.offset(12, 3, 12))) {
                if (!ripe(lemur.level().getBlockState(p))) continue;
                double d = p.distToCenterSqr(lemur.position());
                if (d <= RANGE * RANGE && d < bestD && Math.sqrt(p.distToCenterSqr(owner.position())) > DELIVERED) {
                    bestD = d;
                    best = p.immutable();
                }
            }
            bush = best;
            return bush != null;
        }

        @Override
        public void tick() {
            timeout--;
            LivingEntity owner = lemur.getOwner();
            if (owner == null) return;
            if (lemur.hasCarried()) {
                lemur.getLookControl().setLookAt(owner, 30f, 30f);
                if (lemur.distanceTo(owner) < 1.8) {
                    lemur.deliver(owner);
                    timeout = 0;
                    return;
                }
                goTo(owner.position(), 1.35);
                return;
            }
            // vanilla ticks every-tick goals on odd ticks without asking canContinueToUse first:
            // after a delivery (or a lost target) there is nothing to do until the goal is stopped
            if (item != null && !item.isAlive()) item = null;
            if (item == null && bush == null) {
                timeout = 0;
                return;
            }
            Vec3 target = item != null ? item.position() : Vec3.atBottomCenterOf(bush);
            lemur.getLookControl().setLookAt(target.x, target.y + 0.2, target.z, 30f, 30f);
            Vec3 me = lemur.position();
            double dx = target.x - me.x, dz = target.z - me.z, dy = target.y - me.y;
            if (dx * dx + dz * dz < REACH * REACH && Math.abs(dy) < 1.6) {
                if (item != null) {
                    lemur.takeItem(item);
                    item = null;
                } else {
                    lemur.harvest(bush);
                    bush = null;
                }
                repath = 0;
                return;
            }
            goTo(target, 1.3);
        }

        private void goTo(Vec3 target, double speed) {
            if (target.y - lemur.getY() > 1.2 && !lemur.onGround()) lemur.flap();
            if (--repath <= 0) {
                repath = 10;
                lemur.getNavigation().moveTo(target.x, target.y, target.z, speed);
            }
        }
    }

    /**
     * Rides the owner's shoulder like a parrot (vanilla {@code LandOnOwnersShoulderGoal}, made safe
     * for owners that are not server players): goes to the owner and hops on.
     */
    static final class Shoulder extends Goal {
        private final WingedLemurEntity lemur;
        private ServerPlayer owner;
        private boolean seated;

        Shoulder(WingedLemurEntity lemur) {
            this.lemur = lemur;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (!lemur.isTame() || lemur.isOrderedToSit() || lemur.isBaby() || !lemur.canSitOnShoulder()) return false;
            if (!(lemur.getOwner() instanceof ServerPlayer p)) return false;
            boolean free = p.getShoulderEntityLeft().isEmpty() || p.getShoulderEntityRight().isEmpty();
            boolean able = !p.isSpectator() && !p.getAbilities().flying && !p.isInWater() && p.onGround()
                    && !p.isPassenger();
            if (!free || !able || lemur.distanceToSqr(p) > 16 * 16) return false;
            owner = p;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return !seated && !lemur.isOrderedToSit() && owner != null && owner.isAlive() && !owner.isSpectator()
                    && lemur.distanceToSqr(owner) < 20 * 20;
        }

        @Override
        public void start() {
            seated = false;
            lemur.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (seated) return;
            lemur.getLookControl().setLookAt(owner, 30f, 30f);
            if (lemur.distanceToSqr(owner) < 2.5 * 2.5) {
                seated = lemur.setEntityOnShoulder(owner);
            } else {
                lemur.getNavigation().moveTo(owner, 1.3);
            }
        }
    }

    /**
     * Wild lemurs leap: now and then one springs off in a random direction and glides (spec 3.2:
     * "climbs and leaps between trees"). From a ledge, a branch or a roof this becomes a long glide.
     */
    static final class Leap extends Goal {
        private final WingedLemurEntity lemur;
        private int ticks;

        Leap(WingedLemurEntity lemur) {
            this.lemur = lemur;
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return !lemur.isTame() && lemur.onGround() && !lemur.isInWater()
                    && lemur.getRandom().nextInt(reducedTickDelay(200)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return ticks > 0 && (ticks > 34 || !lemur.onGround());
        }

        @Override
        public void start() {
            ticks = 40;
            double a = lemur.getRandom().nextDouble() * Math.PI * 2;
            lemur.leap(new Vec3(Math.cos(a), 0, Math.sin(a)), 0.32);
        }

        @Override
        public void tick() {
            ticks--;
        }
    }
}
