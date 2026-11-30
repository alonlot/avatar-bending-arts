package com.avatarbending.world.earth;

import com.avatarbending.core.earth.EarthGrip;
import com.avatarbending.core.earth.RockGlovesRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Rock shoes (earth spec #9, canon <i>rock shoes</i> / <i>rock hanging</i>, the Dai Li): fast
 * sliding on bendable ground; airborne against a bendable wall the bender clings, under a bendable
 * ceiling they hang, perfectly still; a fresh sneak lets go (and the grip does not return until
 * they touch the ground). The cast itself kicks off a slide ({@link #slide}) - which runs up into a
 * wall it meets and clings there - or, under a ceiling, springs up to hang from it ({@link #spring}).
 */
public final class RockShoesBehaviour implements StatusBehaviour {
    static final UUID SLIDE_ID = UUID.fromString("5b0c6f2e-7d1a-4d0e-9d3a-3f1e8a6c2b01");
    static final double SLIDE_BONUS = 0.4;
    /** The cast's kick-off: blocks per tick for {@link #SLIDE_TICKS} ticks. */
    public static final double SLIDE_SPEED = 0.55;
    public static final int SLIDE_TICKS = 10;
    static final double HOP_SPEED = 0.62;
    static final int HOP_TICKS = 5;
    static final double SPRING_SPEED = 0.6;
    static final int SPRING_TICKS = 12;
    /** How far above the head a ceiling may be for the cast to spring up to it. */
    public static final int SPRING_REACH = 4;

    private static final class State {
        int slideTicks;
        Vec3 slideDir = Vec3.ZERO;
        int hopTicks;
        int springTicks;
        boolean lastSneak;
        boolean released;
        int ticks;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    /** The cast's kick-off slide along {@code dir} (horizontal unit vector). */
    public static void slide(ServerPlayer player, Vec3 dir) {
        State s = state(player);
        s.slideDir = new Vec3(dir.x, 0, dir.z).normalize();
        s.slideTicks = SLIDE_TICKS;
        s.released = false;
    }

    /** The cast under a ceiling: spring straight up to hang from it. */
    public static void spring(ServerPlayer player) {
        State s = state(player);
        s.springTicks = SPRING_TICKS;
        s.released = false;
        player.setDeltaMovement(0, SPRING_SPEED, 0);
        player.hurtMarked = true;
        RockGlovesVfx.spring(player.serverLevel(), player.position(), RockGlovesVfx.surface(player, null));
    }

    /** True if a bendable ceiling is within {@link #SPRING_REACH} blocks above the head. */
    public static boolean ceilingAbove(ServerPlayer player) {
        for (int i = 0; i < SPRING_REACH; i++) {
            BlockPos p = BlockPos.containing(player.getX(), player.getY() + player.getBbHeight() + 0.2 + i, player.getZ());
            if (EarthTargets.bendableAt(player.level(), p)) return true;
            if (!player.level().getBlockState(p).isAir()) return false;
        }
        return false;
    }

    private static State state(ServerPlayer player) {
        return STATES.computeIfAbsent(player.getUUID(), k -> {
            State s = new State();
            s.lastSneak = player.isShiftKeyDown();
            return s;
        });
    }

    @Override
    public void start(ServerPlayer player, float magnitude) {
        STATES.remove(player.getUUID());
        state(player);
        RockGlovesVfx.shoesForm(player.serverLevel(), player.position(), RockGlovesVfx.surface(player, null));
    }

    @Override
    public void tick(ServerPlayer player, float magnitude) {
        State s = state(player);
        s.ticks++;
        ServerLevel level = player.serverLevel();
        boolean onGround = player.onGround();
        boolean sneak = player.isShiftKeyDown();
        EarthGrip before = EarthGravity.grip(player);
        if (onGround) s.released = false;
        if (before != EarthGrip.NONE && RockGlovesRules.letGo(sneak, s.lastSneak)) {
            s.released = true;
            s.slideTicks = 0;
            s.springTicks = 0;
        }
        s.lastSneak = sneak;

        boolean onEarth = onGround && EarthTargets.onBendableGround(player);
        slideBonus(player, onEarth);

        if (s.slideTicks > 0) {
            s.slideTicks--;
            if (wallAhead(player, s.slideDir)) {
                // Running into a sheer wall: the shoes run up it and bite in.
                player.setDeltaMovement(s.slideDir.x * 0.1, HOP_SPEED, s.slideDir.z * 0.1);
                player.hurtMarked = true;
                s.slideTicks = 0;
                s.hopTicks = HOP_TICKS;
                Direction d = Direction.getNearest(s.slideDir.x, 0, s.slideDir.z);
                RockGlovesVfx.bite(level, RockGlovesVfx.contact(player, d), RockGlovesVfx.surface(player, d));
                EarthSoundCues.play(level, player.position(), "rock_gloves", "impact", 0.7f, 1.4f);
            } else if (onGround) {
                player.setDeltaMovement(s.slideDir.x * SLIDE_SPEED, player.getDeltaMovement().y, s.slideDir.z * SLIDE_SPEED);
                player.hurtMarked = true;
                RockGlovesVfx.slideWake(level, player.position(), s.slideDir, RockGlovesVfx.surface(player, null), s.ticks);
            }
        }

        Direction wall = EarthTargets.adjacentBendableWall(player);
        boolean ceiling = EarthTargets.bendableCeiling(player);
        if (s.springTicks > 0) {
            s.springTicks--;
            if (!ceiling) {
                player.setDeltaMovement(0, SPRING_SPEED, 0);
                player.hurtMarked = true;
                return;
            }
            s.springTicks = 0;
        }
        if (s.hopTicks > 0) {
            s.hopTicks--;
            if (!ceiling) return;
        }

        EarthGrip grip = RockGlovesRules.shoesGrip(onGround, wall != null, ceiling, s.released);
        if (grip == EarthGrip.NONE) {
            EarthGravity.release(player);
            return;
        }
        EarthGravity.hold(player, grip);
        player.setDeltaMovement(0.0, grip == EarthGrip.CEILING ? 0.02 : 0.0, 0.0);
        player.hurtMarked = true;
        Direction at = grip == EarthGrip.CEILING ? Direction.UP : wall;
        if (before != grip) {
            RockGlovesVfx.bite(level, RockGlovesVfx.contact(player, at), RockGlovesVfx.surface(player, at));
            EarthSoundCues.play(level, player.position(), "rock_gloves", "impact", 0.6f, 1.2f);
        }
        RockGlovesVfx.holding(level, RockGlovesVfx.contact(player, at), RockGlovesVfx.surface(player, at), s.ticks);
    }

    @Override
    public void end(ServerPlayer player) {
        slideBonus(player, false);
        STATES.remove(player.getUUID());
        EarthGravity.release(player);
    }

    private static void slideBonus(ServerPlayer player, boolean on) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        boolean has = speed.getModifier(SLIDE_ID) != null;
        if (on && !has) {
            speed.addTransientModifier(new AttributeModifier(SLIDE_ID, "avatarbending rock shoes slide",
                    SLIDE_BONUS, AttributeModifier.Operation.MULTIPLY_TOTAL));
        } else if (!on && has) {
            speed.removeModifier(SLIDE_ID);
        }
    }

    /** A bendable wall right in front of the sliding bender (feet or head height). */
    private static boolean wallAhead(ServerPlayer player, Vec3 dir) {
        double reach = player.getBbWidth() / 2.0 + 0.35;
        for (double dy : new double[]{0.5, 1.5}) {
            BlockPos p = BlockPos.containing(player.getX() + dir.x * reach, player.getY() + dy, player.getZ() + dir.z * reach);
            if (EarthTargets.bendableAt(player.level(), p)) return true;
        }
        return false;
    }
}
