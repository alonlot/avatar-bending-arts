package com.avatarbending.world.air;

import com.avatarbending.block.air.AirAmbienceBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;

/** Every temple sound moment (spec 9). Callers name the moment; this class picks the sound. */
public final class TempleSfx {
    public enum Moment {
        AWAKENING, TIER_CLEARED, TRIAL_BEGUN, TRIAL_FAILED, GATE_SPIN, GATE_STRIKE, DOOR_CHARGE,
        DOOR_OPEN, DOOR_CLOSE, BELLOWS_PUMP, REFUSED, SEAT_TEACH, INVENTION, CHIMES, INCENSE_BEND,
        ANOINTING, AIRBALL_BOUNCE, AIRBALL_GOAL, STRAW_EXTINGUISH, STRAW_IGNITE, SAND_PAINT, SAND_SCATTER
    }

    private TempleSfx() {}

    /** Server side: heard by everyone nearby. No-op on the client. */
    public static void play(Level level, BlockPos pos, Moment moment) {
        if (level.isClientSide()) return;
        SoundEvent event;
        float volume = 1f, pitch = 1f;
        switch (moment) {
            case AWAKENING -> { event = SoundEvents.PLAYER_LEVELUP; pitch = 0.7f; }
            case TIER_CLEARED -> { event = SoundEvents.PLAYER_LEVELUP; volume = 0.7f; pitch = 1.3f; }
            case TRIAL_BEGUN -> { event = SoundEvents.NOTE_BLOCK_CHIME.value(); pitch = 1.2f; }
            case TRIAL_FAILED, REFUSED -> { event = SoundEvents.BAMBOO_HIT; pitch = 0.6f; }
            case GATE_SPIN -> { event = SoundEvents.ELYTRA_FLYING; volume = 0.4f; pitch = 1.6f; }
            case GATE_STRIKE -> { event = SoundEvents.WOOD_HIT; pitch = 0.8f; }
            case DOOR_CHARGE -> { event = SoundEvents.PLAYER_BREATH; pitch = 1.5f; }
            case DOOR_OPEN -> { event = SoundEvents.NOTE_BLOCK_FLUTE.value(); pitch = 0.7f; } // spec 9: a flute
            case DOOR_CLOSE -> { event = SoundEvents.WOODEN_DOOR_OPEN; pitch = 0.5f; }
            case BELLOWS_PUMP -> { event = SoundEvents.HORSE_BREATHE; pitch = 0.6f; }
            case SEAT_TEACH -> { event = SoundEvents.BELL_RESONATE; volume = 0.6f; pitch = 1.4f; }
            case INVENTION -> { event = SoundEvents.BEACON_ACTIVATE; pitch = 1.5f; }
            case CHIMES -> { event = SoundEvents.AMETHYST_BLOCK_CHIME; volume = 1.2f; pitch = 1.2f; }
            case INCENSE_BEND -> { event = SoundEvents.PHANTOM_FLAP; volume = 0.5f; pitch = 1.6f; }
            case ANOINTING -> { event = SoundEvents.BEACON_ACTIVATE; pitch = 0.8f; }
            case AIRBALL_BOUNCE -> { event = SoundEvents.BAMBOO_HIT; volume = 0.6f; pitch = 1.4f; }
            case AIRBALL_GOAL -> { event = SoundEvents.NOTE_BLOCK_CHIME.value(); pitch = 0.8f; }
            case STRAW_EXTINGUISH -> { event = SoundEvents.FIRE_EXTINGUISH; volume = 0.7f; }
            case STRAW_IGNITE -> { event = SoundEvents.FIRECHARGE_USE; volume = 0.7f; pitch = 1.3f; }
            case SAND_PAINT -> { event = SoundEvents.SAND_BREAK; volume = 0.4f; pitch = 1.5f; }
            case SAND_SCATTER -> { event = SoundEvents.SAND_BREAK; pitch = 0.7f; }
            default -> { return; }
        }
        level.playSound(null, pos, event, SoundSource.BLOCKS, volume, pitch);
    }

    /** Client side, from animateTick: the Zephyr Yard's hum and the wind hallways (spec 9). */
    public static void ambient(Level level, BlockPos pos, AirAmbienceBlock.Ambience kind, RandomSource random) {
        double x = pos.getX() + 0.5, y = pos.getY() + 0.5, z = pos.getZ() + 0.5;
        switch (kind) {
            case ZEPHYR_HUM -> {
                if (random.nextInt(40) == 0) {
                    level.playLocalSound(x, y, z, SoundEvents.AMBIENT_BASALT_DELTAS_LOOP.value(),
                            SoundSource.AMBIENT, 0.5f, 0.5f, false);
                }
            }
            case WIND_HALLWAY -> {
                if (random.nextInt(60) == 0) {
                    level.playLocalSound(x, y, z, SoundEvents.ELYTRA_FLYING, SoundSource.AMBIENT,
                            0.25f, 0.6f + random.nextFloat() * 0.2f, false);
                }
            }
        }
    }
}
