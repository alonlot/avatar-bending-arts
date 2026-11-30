package com.avatarbending.world.earth;

import com.avatarbending.core.earth.EarthGrip;
import com.avatarbending.core.earth.RockGlovesRules;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Magnetization (earth spec #9, canon <i>magnetization</i>): scale stone hands-free, including
 * upside down. Against a bendable wall the bender walks it - look up to climb, down to descend,
 * level to stand on it; walking off its top steps over the lip. Under a bendable ceiling they
 * stand on it upside down and walk along it. A fresh sneak lets go.
 */
public final class MagnetizationBehaviour implements StatusBehaviour {
    /** Feet pressed into the wall, blocks per tick. */
    static final double PRESS = 0.05;
    static final double MANTLE_OUT = 0.3;
    static final double MANTLE_UP = 0.42;

    private static final class State {
        boolean lastSneak;
        boolean released;
        Direction lastWall;
        int ticks;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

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
        RockGlovesVfx.magnetize(player.serverLevel(), player, RockGlovesVfx.surface(player, null));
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
        if (before != EarthGrip.NONE && RockGlovesRules.letGo(sneak, s.lastSneak)) s.released = true;
        s.lastSneak = sneak;

        Direction wall = EarthTargets.adjacentBendableWall(player);
        boolean ceiling = EarthTargets.bendableCeiling(player);
        float pitch = player.getXRot();
        EarthGrip grip = RockGlovesRules.magnetGrip(onGround, wall != null, ceiling, pitch, s.released);

        if (RockGlovesRules.mantle(before, grip, onGround, s.released) && s.lastWall != null) {
            EarthGravity.release(player);
            player.setDeltaMovement(s.lastWall.getStepX() * MANTLE_OUT, MANTLE_UP, s.lastWall.getStepZ() * MANTLE_OUT);
            player.hurtMarked = true;
            s.lastWall = null;
            return;
        }
        s.lastWall = wall;
        switch (grip) {
            case CEILING -> {
                EarthGravity.hold(player, grip);
                player.setDeltaMovement(0.0, 0.02, 0.0);
                player.hurtMarked = true;
                RockGlovesVfx.holding(level, RockGlovesVfx.contact(player, Direction.UP),
                        RockGlovesVfx.surface(player, Direction.UP), s.ticks);
            }
            case WALL -> {
                EarthGravity.hold(player, grip);
                player.setDeltaMovement(wall.getStepX() * PRESS, RockGlovesRules.climbSpeed(pitch), wall.getStepZ() * PRESS);
                player.hurtMarked = true;
                RockGlovesVfx.holding(level, RockGlovesVfx.contact(player, wall), RockGlovesVfx.surface(player, wall), s.ticks);
            }
            default -> EarthGravity.release(player);
        }
        if (before != grip && grip != EarthGrip.NONE) {
            EarthSoundCues.play(level, player.position(), "rock_gloves", "impact", 0.5f, 0.8f);
        }
    }

    @Override
    public void end(ServerPlayer player) {
        STATES.remove(player.getUUID());
        EarthGravity.release(player);
    }
}
