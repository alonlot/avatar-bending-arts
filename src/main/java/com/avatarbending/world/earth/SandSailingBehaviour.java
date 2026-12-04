package com.avatarbending.world.earth;

import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.core.earth.SandSailRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Sand sailing (Sand Spout's shift variant; Si Wong sandbenders on their sand-sailers): while the
 * status lasts and sand lies under the feet the bender is carried along the horizontal look at
 * {@link SandSailRules#CRUISE} (ramping up over half a second), steering by turning the heading
 * toward the look. Ground-hugging: gravity stays on (only the horizontal velocity is set), a
 * one-block rise is hopped, and the carry is cut when a wall stops it (no clipping: this only sets
 * velocity). Leaving sand coasts for a moment, then ends. Sneaking (after the grace that covers the
 * input that cast it), running out of chi and a new cast end it. A thick ochre plume is thrown out
 * behind, fanned out and rising, with a spray at the feet.
 */
public final class SandSailingBehaviour implements StatusBehaviour {
    public static final String ABILITY = "avatarbending:sand_spout_sail";

    private static final class State {
        int ticksOn;
        int offSand;
        double hx;
        double hz;
        double speed;
        BlockState sand = net.minecraft.world.level.block.Blocks.SAND.defaultBlockState();
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    /** The sand under {@code player}'s feet, or null when the feet are not on sand. */
    public static BlockState sandUnder(ServerPlayer player) {
        BlockPos under = BlockPos.containing(player.getX(), player.getY() - 0.2, player.getZ());
        BlockState st = player.level().getBlockState(under);
        return st.is(BlockTags.SAND) ? st : null;
    }

    /** Ticks this player has sailed (0 when not). */
    public static int ticksOn(ServerPlayer player) {
        State s = STATES.get(player.getUUID());
        return s == null ? 0 : s.ticksOn;
    }

    /** The speed (blocks per tick) set on the last tick. */
    public static double speed(ServerPlayer player) {
        State s = STATES.get(player.getUUID());
        return s == null ? 0.0 : s.speed;
    }

    @Override
    public void start(ServerPlayer player, float magnitude) {
        State s = new State();
        Vec3 look = EarthTargets.horizontalLook(player);
        s.hx = look.x;
        s.hz = look.z;
        BlockState sand = sandUnder(player);
        if (sand != null) s.sand = sand;
        STATES.put(player.getUUID(), s);
    }

    @Override
    public void tick(ServerPlayer player, float magnitude) {
        State s = STATES.get(player.getUUID());
        if (s == null) return;
        s.ticksOn++;
        BlockState sand = sandUnder(player);
        boolean onSand = sand != null;
        if (onSand) {
            s.sand = sand;
            s.offSand = 0;
        } else {
            s.offSand++;
        }
        boolean sneak = player.isShiftKeyDown() && s.ticksOn > SandSailRules.SNEAK_GRACE;
        boolean spent = !drain(player);
        if (sneak || spent || player.isPassenger() || player.isInWater()
                || !SandSailRules.sailing(onSand, s.offSand)) {
            EarthStatuses.clear(player, EarthStatus.SAND_SAILING);
            return;
        }
        Vec3 look = EarthTargets.horizontalLook(player);
        double[] h = SandSailRules.steer(s.hx, s.hz, look.x, look.z);
        s.hx = h[0];
        s.hz = h[1];
        s.speed = SandSailRules.speed(s.ticksOn, onSand, Math.max(1, s.offSand));
        Vec3 dm = player.getDeltaMovement();
        double vy = player.onGround() ? -0.0784 : Math.max(-3.0, Math.min(dm.y, 0.0) - 0.08);
        if (player.horizontalCollision && player.onGround() && canHop(player, s)) vy = 0.42;
        player.setDeltaMovement(s.hx * s.speed, vy, s.hz * s.speed);
        player.hurtMarked = true;
        if (onSand) player.resetFallDistance();
        ServerLevel level = player.serverLevel();
        plume(level, player, s);
        if (s.ticksOn % 20 == 1) {
            EarthSoundCues.play(level, player.position(), "sand_spout", "loop", 0.8f, 1.0f);
        }
    }

    @Override
    public void end(ServerPlayer player) {
        STATES.remove(player.getUUID());
        player.setDeltaMovement(player.getDeltaMovement().multiply(0.3, 1.0, 0.3));
        player.hurtMarked = true;
    }

    /** A rise of one block ahead with room above it: hopped (no clipping into a wall taller than that). */
    private static boolean canHop(ServerPlayer player, State s) {
        BlockPos ahead = BlockPos.containing(player.getX() + s.hx * 0.8, player.getY() + 0.5, player.getZ() + s.hz * 0.8);
        ServerLevel level = player.serverLevel();
        return !level.getBlockState(ahead).getCollisionShape(level, ahead).isEmpty()
                && level.getBlockState(ahead.above()).getCollisionShape(level, ahead.above()).isEmpty()
                && level.getBlockState(ahead.above(2)).getCollisionShape(level, ahead.above(2)).isEmpty();
    }

    /** Chi for the sail: a little each tick; creative pays nothing. False when there is none left. */
    private static boolean drain(ServerPlayer player) {
        if (player.getAbilities().instabuild) return true;
        return com.avatarbending.core.BenderData.of(player).resolve()
                .map(d -> d.state().chi().spend(SandSailRules.CHI_PER_TICK)).orElse(true);
    }

    /** The plume behind the bender and the spray at the feet. */
    private static void plume(ServerLevel level, ServerPlayer player, State s) {
        Vec3 back = new Vec3(-s.hx, 0, -s.hz);
        Vec3 side = new Vec3(-back.z, 0, back.x);
        Vec3 feet = player.position();
        BlockParticleOption grain = new BlockParticleOption(ParticleTypes.BLOCK, s.sand);
        double push = 0.15 + s.speed * 0.9;
        java.util.Random rnd = new java.util.Random(player.tickCount * 31L);
        for (int i = 0; i < 14; i++) {
            double fan = (rnd.nextDouble() - 0.5) * 2.0; // -1..1 across the plume
            double along = 0.5 + rnd.nextDouble() * 0.7;
            Vec3 origin = feet.add(back.scale(along)).add(side.scale(fan * 0.35)).add(0, 0.25 + rnd.nextDouble() * 0.5, 0);
            Vec3 v = back.scale(push).add(side.scale(fan * 0.22)).add(0, 0.12 + rnd.nextDouble() * 0.16, 0);
            level.sendParticles(grain, origin.x, origin.y, origin.z, 0, v.x, v.y, v.z, 1.0);
        }
        EarthParticles.dust(level, feet.add(back.scale(0.9)).add(0, 0.5, 0), s.sand, 6, 0.7);
        // the wake spray at the feet
        Vec3 left = feet.add(side.scale(0.3)).add(back.scale(0.2));
        Vec3 right = feet.add(side.scale(-0.3)).add(back.scale(0.2));
        level.sendParticles(grain, left.x, left.y + 0.1, left.z, 0, back.x * 0.3 + side.x * 0.2, 0.2, back.z * 0.3 + side.z * 0.2, 1.0);
        level.sendParticles(grain, right.x, right.y + 0.1, right.z, 0, back.x * 0.3 - side.x * 0.2, 0.2, back.z * 0.3 - side.z * 0.2, 1.0);
        if ((player.tickCount & 1) == 0) {
            new com.avatarbending.network.ServerVfxEmitter(player, new net.minecraft.resources.ResourceLocation(ABILITY))
                    .play(com.avatarbending.ability.earth.SandSpoutVfx.sailSpec(feet, back, (float) s.speed));
        }
    }
}
