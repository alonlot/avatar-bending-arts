package com.avatarbending.world.earth;

import com.avatarbending.core.earth.EarthArmorRule;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.primitive.Targeting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Meteor fall (earth spec #15 shift): the bender is driven down at about 2 blocks per tick; on
 * landing ({@link EarthArmorEvents#onLivingFall}) they take no fall damage, everything within
 * {@link #RADIUS} blocks is struck and thrown, and a 3x3 crater one block deep is dug under the
 * landing (permanent, journalled, no drops). The status magnitude carries the cast's neutral-jing
 * release multiplier (the cast context ends before the landing).
 *
 * <p>Ruling (Plan 3B Task 19): the plummet is held at {@link #FALL_SPEED} blocks per tick while the
 * bender is airborne (the cast pushes them down at 2.0), so a take-off from any height lands hard;
 * the status clears on landing, not on a timer, and ends harmlessly (no impact) if the bender never
 * lands (water, a cobweb). Cost if wrong: tuning.
 */
public final class MeteorFallBehaviour implements StatusBehaviour {
    public static final String ABILITY_ID = "avatarbending:earth_armor_meteor_fall";
    public static final double RADIUS = 4.0;
    public static final double LAUNCH_SPEED = 2.0;
    public static final double FALL_SPEED = 1.8;

    private static final Map<UUID, BlockState> GROUND = new HashMap<>();
    /** Where each dive began and whether the bender has left the ground since (the landing fallback below). */
    private static final Map<UUID, Double> START_Y = new HashMap<>();
    private static final java.util.Set<UUID> AIRBORNE = new java.util.HashSet<>();

    @Override
    public void start(ServerPlayer player, float magnitude) {
        EarthGravity.release(player);
        player.setNoGravity(false);
        Vec3 v = player.getDeltaMovement();
        player.setDeltaMovement(v.x * 0.3, -LAUNCH_SPEED, v.z * 0.3);
        player.hurtMarked = true;
        ServerLevel level = player.serverLevel();
        BlockState ground = groundBelow(player);
        GROUND.put(player.getUUID(), ground);
        START_Y.put(player.getUUID(), player.getY());
        AIRBORNE.remove(player.getUUID());
        EarthArmorVfx.meteorLaunch(level, player.position(), ground);
    }

    @Override
    public void tick(ServerPlayer player, float magnitude) {
        if (player.onGround()) {
            // A bender who cannot take fall damage (creative, mayfly) never gets the fall event: the landing
            // is found here instead, once the dive has really left the ground and come back to it.
            if (AIRBORNE.remove(player.getUUID())) {
                double from = START_Y.getOrDefault(player.getUUID(), player.getY());
                EarthStatuses.clear(player, EarthStatus.METEOR_FALL);
                impact(player, (float) Math.max(0, from - player.getY()), magnitude);
            }
            return;
        }
        AIRBORNE.add(player.getUUID());
        Vec3 v = player.getDeltaMovement();
        if (v.y > -FALL_SPEED) {
            player.setDeltaMovement(v.x, -FALL_SPEED, v.z);
            player.hurtMarked = true;
        }
        BlockState ground = GROUND.getOrDefault(player.getUUID(), Blocks.STONE.defaultBlockState());
        EarthArmorVfx.meteorStreak(player.serverLevel(), player.position(), player.getDeltaMovement(), ground);
        if (player.tickCount % 4 == 0) {
            EarthSoundCues.play(player.serverLevel(), player.position(), EarthArmorVfx.FAMILY, "loop", 0.7f, 1.4f);
        }
    }

    @Override
    public void end(ServerPlayer player) {
        GROUND.remove(player.getUUID());
        START_Y.remove(player.getUUID());
        AIRBORNE.remove(player.getUUID());
    }

    /** The first bendable ground under the bender within 64 blocks, else stone (the colour of the dust). */
    static BlockState groundBelow(ServerPlayer player) {
        BlockPos g = EarthTargets.groundBelow(player.level(), BlockPos.containing(player.getX(), player.getY() - 0.1, player.getZ()), 64);
        return g == null ? Blocks.STONE.defaultBlockState() : player.level().getBlockState(g);
    }

    /** The landing: strike, throw, crater, sound. Called once from the fall event. */
    public static void impact(ServerPlayer player, float fallDistance, float release) {
        ServerLevel level = player.serverLevel();
        float damage = EarthArmorRule.meteorDamage(fallDistance, release);
        for (LivingEntity e : Targeting.sphere(level, player.position(), RADIUS, player)) {
            e.hurt(EarthDamage.source(player), damage);
            Vec3 away = e.position().subtract(player.position()).multiply(1, 0, 1);
            Vec3 push = away.lengthSqr() < 1.0E-4 ? Vec3.ZERO : away.normalize().scale(0.6);
            e.setDeltaMovement(e.getDeltaMovement().add(push.x, 0.5, push.z));
            e.hurtMarked = true;
        }
        BlockPos under = BlockPos.containing(player.getX(), player.getY() - 0.2, player.getZ());
        BlockState ground = level.getBlockState(under);
        if (ground.isAir()) ground = GROUND.getOrDefault(player.getUUID(), Blocks.STONE.defaultBlockState());
        try (EarthEditSession s = EarthWorldEdit.begin(level, player, ABILITY_ID, 9)) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos p = under.offset(dx, 0, dz);
                    if (s.canBend(p)) {
                        EarthParticles.crumble(level, Vec3.atCenterOf(p), level.getBlockState(p), 2);
                        s.remove(p, Direction.UP);
                    }
                }
            }
        }
        float power = Math.min(1f, damage / 20f);
        EarthArmorVfx.meteorImpact(level, player.position(), ground, power);
        EarthSoundCues.hero(level, player.position(), "earthquake_thud", 1.4f, 0.9f);
        EarthSoundCues.play(level, player.position(), EarthArmorVfx.FAMILY, "impact", 1.2f, 0.7f);
    }
}
