package com.avatarbending.world.earth;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Every particle Rock Gloves (earth spec #9) emits from the bender's side - the stone hands, rock
 * shoes and magnetization - in ONE class so the VFX toolkit can re-skin it later. The hands' own
 * flight, grip and landing are {@code EarthConstructVfx}. P-14: the actual block's vanilla crumbs
 * and dust only.
 *
 * <p>Intent: the Dai Li are quiet and exact, so the earth is too - two clean tear-outs beside the
 * feet, a crack of chips when the palms push the hands away; rock shoes leave a grinding dust
 * wake on the ground and bite into a wall with a spray of grit; magnetization sheds a little grit
 * from each step on the wall or ceiling.
 */
public final class RockGlovesVfx {
    private RockGlovesVfx() {}

    /** A hand tearing out of the floor beside the bender: grit burst and a tight dust ring. */
    public static void handTearOut(ServerLevel level, BlockPos source, BlockState state) {
        Vec3 mouth = Vec3.atCenterOf(source).add(0, 0.5, 0);
        EarthParticles.crumble(level, mouth, state, 12);
        EarthParticles.dust(level, mouth, state, 6, 0.35);
        EarthParticles.ring(level, mouth.add(0, 0.05, 0), state, 0.7, 8);
        EarthLook.tearOut(level, mouth, state, true, 0.35f);
    }

    /** The palms push the hands away: a crack of chips off each hand. */
    public static void handLaunch(ServerLevel level, Vec3 hand, BlockState state) {
        EarthParticles.chips(level, hand, state, 8, 0.22);
        EarthParticles.dust(level, hand, state, 3, 0.15);
    }

    /** No ground to make hands from: a little dust at the feet. */
    public static void fizzle(ServerLevel level, Vec3 feet, BlockState ground) {
        EarthParticles.dust(level, feet.add(0, 0.1, 0), ground, 4, 0.3);
    }

    /** Rock shoes form: the floor climbs over the feet - grit spirals up and a ring settles. */
    public static void shoesForm(ServerLevel level, Vec3 feet, BlockState ground) {
        EarthParticles.crumble(level, feet.add(0, 0.25, 0), ground, 14);
        EarthParticles.ring(level, feet.add(0, 0.05, 0), ground, 0.6, 10);
        EarthLook.tearOut(level, feet.add(0, 0.05, 0), ground, true, 0.3f);
    }

    /** Sliding on rock shoes: a grinding wake behind the heels every tick. */
    public static void slideWake(ServerLevel level, Vec3 feet, Vec3 dir, BlockState ground, int tick) {
        Vec3 heel = feet.subtract(dir.scale(0.35)).add(0, 0.05, 0);
        EarthParticles.dust(level, heel, ground, 4, 0.18);
        EarthParticles.chips(level, heel, ground, 3, 0.12);
        if (tick % 3 == 0) EarthParticles.ring(level, heel, ground, 0.4, 6);
        if (tick % 2 == 0) EarthLook.trail(level, heel.add(0, 0.2, 0), dir, ground, 0.2f);
    }

    /** Running up into a wall: the shoes bite in with a spray of the wall's grit. */
    public static void bite(ServerLevel level, Vec3 at, BlockState wall) {
        EarthParticles.chips(level, at, wall, 12, 0.2);
        EarthParticles.dust(level, at, wall, 6, 0.25);
    }

    /** Springing up to a ceiling: dust thrown down from the take-off. */
    public static void spring(ServerLevel level, Vec3 feet, BlockState ground) {
        EarthParticles.ring(level, feet.add(0, 0.05, 0), ground, 1.0, 12);
        EarthParticles.dust(level, feet, ground, 8, 0.4);
        EarthLook.stomp(level, feet, ground, 0.4f);
    }

    /** Held on a wall or ceiling: grit trickles from the contact every few ticks. */
    public static void holding(ServerLevel level, Vec3 contact, BlockState surface, int tick) {
        if (tick % 4 == 0) EarthParticles.crumble(level, contact, surface, 2);
        if (tick % 6 == 0) EarthParticles.dust(level, contact, surface, 2, 0.15);
    }

    /** Magnetization takes hold: a pulse of grit around the feet and palms. */
    public static void magnetize(ServerLevel level, ServerPlayer player, BlockState ground) {
        Vec3 feet = player.position();
        EarthParticles.ring(level, feet.add(0, 0.05, 0), ground, 0.9, 12);
        EarthParticles.crumble(level, feet.add(0, 0.9, 0), ground, 10);
    }

    /** The block a bender stands on, hangs from or clings to ({@code dir} null: the floor). */
    public static BlockState surface(ServerPlayer player, Direction dir) {
        BlockPos p;
        if (dir == null) {
            p = BlockPos.containing(player.getX(), player.getY() - 0.2, player.getZ());
        } else if (dir == Direction.UP) {
            p = BlockPos.containing(player.getX(), player.getY() + player.getBbHeight() + 0.2, player.getZ());
        } else {
            p = BlockPos.containing(player.getX() + dir.getStepX() * 0.5, player.getY() + 0.5,
                    player.getZ() + dir.getStepZ() * 0.5);
        }
        BlockState s = player.level().getBlockState(p);
        return s.isAir() ? Blocks.STONE.defaultBlockState() : s;
    }

    /** Where a held bender touches their surface. */
    public static Vec3 contact(ServerPlayer player, Direction dir) {
        if (dir == Direction.UP) return player.position().add(0, player.getBbHeight(), 0);
        if (dir == null) return player.position();
        return player.position().add(dir.getStepX() * 0.3, 1.0, dir.getStepZ() * 0.3);
    }
}
