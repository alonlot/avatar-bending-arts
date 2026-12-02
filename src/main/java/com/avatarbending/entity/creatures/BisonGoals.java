package com.avatarbending.entity.creatures;

import com.avatarbending.registry.CreatureSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.List;

/** The flying bison's own AI goals (creatures spec 3.1). */
final class BisonGoals {
    private BisonGoals() {}

    /** Answers the whistle: fly to the caller, then land beside them. */
    static final class Called extends Goal {
        private final FlyingBisonEntity bison;
        private Player caller;

        Called(FlyingBisonEntity bison) {
            this.bison = bison;
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (bison.callTarget() == null || bison.isVehicle()) return false;
            caller = bison.caller();
            return caller != null && caller.level() == bison.level();
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void tick() {
            Vec3 me = bison.position();
            Vec3 to = caller.position().subtract(me);
            double horizontal = Math.sqrt(to.x * to.x + to.z * to.z);
            if (horizontal <= 7.0) {
                if (bison.isFlying()) {
                    // settle down beside the caller
                    bison.flyToward(new Vec3(me.x, bison.groundY() - 0.5, me.z), 0.25);
                    if (bison.onGround()) bison.setFlying(false);
                } else {
                    bison.getLookControl().setLookAt(caller, 30f, 30f);
                    bison.clearCall();
                }
                return;
            }
            if (!bison.isFlying()) bison.setFlying(true);
            // cruise above the terrain, then come down over the last stretch
            Vec3 side = horizontal > 1e-3 ? new Vec3(to.x / horizontal, 0, to.z / horizontal) : Vec3.ZERO;
            Vec3 goal = caller.position().subtract(side.scale(5.0));
            double cruiseY = Math.max(caller.getY() + 10, bison.groundY() + 8);
            double y = horizontal > 24 ? cruiseY : Mth.lerp((24 - horizontal) / 17.0, cruiseY, caller.getY() + 0.5);
            bison.flyToward(new Vec3(goal.x, y, goal.z), horizontal > 40 ? 1.0 : 0.6);
        }
    }

    /**
     * The tail shockwave (air spec: "the tail can throw a shockwave"): a bonded bison whose owner
     * was hurt by a mob nearby slams its tail; a ring of wind knocks back every hostile within
     * reach and hurts the attacker.
     */
    static final class DefendOwner extends Goal {
        static final double RANGE = 7.0;
        private final FlyingBisonEntity bison;
        private LivingEntity attacker;
        private int windup;

        DefendOwner(FlyingBisonEntity bison) {
            this.bison = bison;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!bison.isTame() || bison.isBaby() || bison.tailSlamCooldown() > 0 || bison.isFlying()) return false;
            LivingEntity owner = bison.getOwner();
            if (owner == null || owner.distanceToSqr(bison) > 16 * 16) return false;
            LivingEntity hurtBy = owner.getLastHurtByMob();
            if (hurtBy == null || !hurtBy.isAlive() || hurtBy == bison) return false;
            if (owner.tickCount - owner.getLastHurtByMobTimestamp() > 100) return false;
            if (hurtBy.distanceToSqr(bison) > (RANGE + 3) * (RANGE + 3)) return false;
            attacker = hurtBy;
            return true;
        }

        @Override
        public void start() {
            windup = 12;
            bison.getNavigation().stop();
            bison.level().broadcastEntityEvent(bison, FlyingBisonEntity.EVENT_TAIL_SLAM);
        }

        @Override
        public boolean canContinueToUse() {
            return windup > 0;
        }

        @Override
        public void tick() {
            bison.getLookControl().setLookAt(attacker, 30f, 30f);
            if (--windup == 0) slam(bison, attacker);
        }

        /** The shockwave itself. Public through FlyingBisonEntity for GameTests. */
        static int slam(FlyingBisonEntity bison, LivingEntity attacker) {
            bison.setTailSlamCooldown(FlyingBisonEntity.TAIL_SLAM_COOLDOWN);
            bison.playSound(CreatureSounds.get("creature.flying_bison.tail_slam"), 2.5f, 1.0f);
            int hit = 0;
            LivingEntity owner = bison.getOwner();
            List<LivingEntity> near = bison.level().getEntitiesOfClass(LivingEntity.class,
                    bison.getBoundingBox().inflate(RANGE), e -> e != bison && e.isAlive());
            for (LivingEntity e : near) {
                if (e == owner || e instanceof FlyingBisonEntity) continue;
                if (e instanceof TamableAnimal t && owner != null && t.isOwnedBy(owner)) continue;
                boolean hostile = e == attacker || e instanceof net.minecraft.world.entity.monster.Enemy;
                if (!hostile) continue;
                Vec3 push = e.position().subtract(bison.position());
                push = new Vec3(push.x, 0, push.z);
                push = push.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : push.normalize();
                e.knockback(2.2, -push.x, -push.z);
                e.setDeltaMovement(e.getDeltaMovement().add(0, 0.45, 0));
                e.hurtMarked = true;
                if (e == attacker) e.hurt(bison.damageSources().mobAttack(bison), 4.0f);
                hit++;
            }
            if (bison.level() instanceof ServerLevel server) shockwave(server, bison);
            return hit;
        }

        /** The ground shockwave: three expanding dust rings and a dust burst at the tail tip. */
        private static void shockwave(ServerLevel server, FlyingBisonEntity bison) {
            double yawRad = Math.toRadians(bison.yBodyRot);
            // the tail trails the body: behind is opposite the facing (-sin yaw, cos yaw)
            double tx = bison.getX() + Math.sin(yawRad) * 4.0, tz = bison.getZ() - Math.cos(yawRad) * 4.0;
            double gy = bison.getY() + 0.15;
            net.minecraft.core.particles.BlockParticleOption dirt = new net.minecraft.core.particles.BlockParticleOption(
                    ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState());
            for (int ring = 0; ring < 3; ring++) {
                double r = 1.5 + ring * 1.2, speed = 0.5 + ring * 0.25;
                for (int i = 0; i < 48; i++) {
                    double a = i * Math.PI * 2 / 48;
                    server.sendParticles(ring == 1 ? dirt : ParticleTypes.CLOUD, tx + Math.cos(a) * r, gy,
                            tz + Math.sin(a) * r, 0, Math.cos(a), 0.08, Math.sin(a), speed);
                }
            }
            server.sendParticles(dirt, tx, gy + 0.3, tz, 70, 0.8, 0.3, 0.8, 0.25);
            server.sendParticles(ParticleTypes.POOF, tx, gy + 0.2, tz, 40, 0.9, 0.3, 0.9, 0.12);
            server.sendParticles(ParticleTypes.EXPLOSION, tx, gy + 0.3, tz, 2, 0.4, 0.1, 0.4, 0.0);
        }
    }

    /** An unridden bison in the air with nothing to do glides down and lands. */
    static final class Land extends Goal {
        private final FlyingBisonEntity bison;

        Land(FlyingBisonEntity bison) {
            this.bison = bison;
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return bison.isFlying() && !bison.isVehicle() && bison.callTarget() == null && !SkyFlight.active(bison);
        }

        @Override
        public void tick() {
            Vec3 v = bison.getDeltaMovement();
            Vec3 ahead = bison.position().add(v.x * 10, 0, v.z * 10);
            bison.flyToward(new Vec3(ahead.x, bison.groundY() - 1, ahead.z), 0.35);
            if (bison.onGround() || bison.isInWater()) bison.setFlying(false);
        }
    }

    /** Wild adults take off in the day and circle their peak for a while (spec 3.1). */
    static final class SkyFlight extends Goal {
        private final FlyingBisonEntity bison;
        private int ticks;
        private double angle;
        private double radius;
        private Vec3 centre;

        SkyFlight(FlyingBisonEntity bison) {
            this.bison = bison;
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
        }

        static boolean active(FlyingBisonEntity bison) {
            return bison.goalSelector.getRunningGoals().anyMatch(g -> g.getGoal() instanceof SkyFlight);
        }

        @Override
        public boolean canUse() {
            if (bison.isTame() || bison.isBaby() || bison.isVehicle() || bison.isResting()) return false;
            if (!bison.level().isDay() || bison.callTarget() != null) return false;
            return bison.getRandom().nextInt(1600) == 0;
        }

        @Override
        public void start() {
            ticks = 600 + bison.getRandom().nextInt(600);
            BlockPos h = bison.home() == null ? bison.blockPosition() : bison.home();
            centre = new Vec3(h.getX() + 0.5, h.getY() + 14 + bison.getRandom().nextInt(10), h.getZ() + 0.5);
            radius = 14 + bison.getRandom().nextInt(10);
            angle = Math.atan2(bison.getZ() - centre.z, bison.getX() - centre.x);
            bison.setFlying(true);
        }

        @Override
        public boolean canContinueToUse() {
            return ticks > 0 && !bison.isVehicle() && bison.callTarget() == null && bison.getLastHurtByMob() == null;
        }

        @Override
        public void tick() {
            ticks--;
            angle += 0.012;
            double y = Math.max(centre.y, bison.groundY() + 8);
            bison.flyToward(new Vec3(centre.x + Math.cos(angle) * radius, y, centre.z + Math.sin(angle) * radius), 0.45);
        }
    }

    /** Lies down at night (and now and then by day) until disturbed. */
    static final class Rest extends Goal {
        private final FlyingBisonEntity bison;
        private int ticks;

        Rest(FlyingBisonEntity bison) {
            this.bison = bison;
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (bison.isFlying() || bison.isVehicle() || !bison.onGround() || bison.callTarget() != null) return false;
            if (bison.getLastHurtByMob() != null) return false;
            int chance = bison.level().isNight() ? 120 : 2400;
            return bison.getRandom().nextInt(chance) == 0;
        }

        @Override
        public void start() {
            ticks = 400 + bison.getRandom().nextInt(800);
            bison.getNavigation().stop();
            bison.setResting(true);
        }

        @Override
        public boolean canContinueToUse() {
            return ticks > 0 && !bison.isVehicle() && !bison.isFlying() && bison.callTarget() == null
                    && bison.getLastHurtByMob() == null;
        }

        @Override
        public void tick() {
            ticks--;
            bison.getNavigation().stop();
        }

        @Override
        public void stop() {
            bison.setResting(false);
        }
    }

    /** Wild bison keep together: each follows the herd's oldest adult if it strays. */
    static final class Herd extends Goal {
        private final FlyingBisonEntity bison;
        private FlyingBisonEntity leader;
        private int recalc;

        Herd(FlyingBisonEntity bison) {
            this.bison = bison;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (bison.isTame() || bison.isFlying() || bison.isResting()) return false;
            leader = null;
            for (FlyingBisonEntity other : bison.level().getEntitiesOfClass(FlyingBisonEntity.class,
                    bison.getBoundingBox().inflate(32), o -> o != bison && !o.isBaby() && !o.isTame())) {
                if (leader == null || other.tickCount > leader.tickCount) leader = other;
            }
            if (leader == null || leader.tickCount < bison.tickCount) return false;
            return bison.distanceToSqr(leader) > 12 * 12;
        }

        @Override
        public boolean canContinueToUse() {
            return leader != null && leader.isAlive() && bison.distanceToSqr(leader) > 6 * 6 && !bison.isFlying();
        }

        @Override
        public void tick() {
            if (--recalc <= 0) {
                recalc = 20;
                bison.getNavigation().moveTo(leader, 0.9);
            }
        }
    }

    /** Stops and grazes on grass or snow, chewing (the graze animation). */
    static final class Graze extends Goal {
        private final FlyingBisonEntity bison;
        private int ticks;

        Graze(FlyingBisonEntity bison) {
            this.bison = bison;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (bison.isFlying() || bison.isVehicle() || bison.isResting() || !bison.onGround()) return false;
            if (bison.getRandom().nextInt(bison.isBaby() ? 300 : 600) != 0) return false;
            var below = bison.level().getBlockState(bison.blockPosition().below());
            return below.is(Blocks.GRASS_BLOCK) || below.is(Blocks.SNOW_BLOCK) || below.is(Blocks.MOSS_BLOCK)
                    || bison.level().getBlockState(bison.blockPosition()).is(Blocks.GRASS);
        }

        @Override
        public void start() {
            ticks = 40;
            bison.getNavigation().stop();
            bison.level().broadcastEntityEvent(bison, FlyingBisonEntity.EVENT_GRAZE);
        }

        @Override
        public boolean canContinueToUse() {
            return ticks > 0;
        }

        @Override
        public void tick() {
            ticks--;
            if (ticks == 10) bison.ate();
        }
    }

    /** Package seam for tests: the shockwave without the windup. */
    static int slamNow(FlyingBisonEntity bison, LivingEntity attacker) {
        return DefendOwner.slam(bison, attacker);
    }
}
