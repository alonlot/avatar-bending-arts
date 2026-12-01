package com.avatarbending.world.air;

import com.avatarbending.block.air.AirAmbienceBlock;
import com.avatarbending.core.sound.AirCueTable;
import com.avatarbending.sound.FireCues;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;

/**
 * Every temple sound moment (spec 9). Callers name the moment; this class picks the sound. The
 * six hero moments and the two ambience markers play the generated Air Nomad world cues, which
 * lane-air registers ({@link AirCueTable} rows {@code world_*}, events {@code air.world_*}); every
 * other moment is a retuned vanilla sound. A world cue that does not resolve falls back to its
 * vanilla stand-in, so a missing event never silences the temple.
 */
public final class TempleSfx {
    public enum Moment {
        AWAKENING, TIER_CLEARED, TRIAL_BEGUN, TRIAL_FAILED, GATE_SPIN, GATE_STRIKE, DOOR_CHARGE,
        DOOR_OPEN, DOOR_CLOSE, BELLOWS_PUMP, REFUSED, SEAT_TEACH, INVENTION, CHIMES, INCENSE_BEND,
        ANOINTING, AIRBALL_BOUNCE, AIRBALL_GOAL, STRAW_EXTINGUISH, STRAW_IGNITE, SAND_PAINT, SAND_SCATTER
    }

    /** What one moment plays. */
    public record Cue(SoundEvent event, float volume, float pitch) {}

    public static final String DOOR_OPEN_CUE = "world_air_door_open";
    /** The door cue is mastered loud (mean -7 dB): played at half volume. */
    public static final float DOOR_OPEN_VOLUME = 0.5f;

    private TempleSfx() {}

    /** The world cue {@code name} from lane-air's table at {@code volume}, else the vanilla stand-in. */
    private static Cue world(String name, float volume, Cue fallback) {
        return AirCueTable.row(name)
                .flatMap(r -> FireCues.resolve(r.eventId()))
                .map(e -> new Cue(e, volume, 1f))
                .orElse(fallback);
    }

    /** The sound a moment plays (public so a GameTest can hold the routing to the world cues). */
    public static Cue cue(Moment moment) {
        return switch (moment) {
            case AWAKENING -> world("world_gates_awakening", 1f, new Cue(SoundEvents.PLAYER_LEVELUP, 1f, 0.7f));
            case TIER_CLEARED -> new Cue(SoundEvents.PLAYER_LEVELUP, 0.7f, 1.3f);
            case TRIAL_BEGUN -> new Cue(SoundEvents.NOTE_BLOCK_CHIME.value(), 1f, 1.2f);
            case TRIAL_FAILED, REFUSED -> new Cue(SoundEvents.BAMBOO_HIT, 1f, 0.6f);
            case GATE_SPIN -> world("world_gate_panels_spin_loop", 1f, new Cue(SoundEvents.ELYTRA_FLYING, 0.4f, 1.6f));
            case GATE_STRIKE -> new Cue(SoundEvents.WOOD_HIT, 1f, 0.8f);
            case DOOR_CHARGE -> new Cue(SoundEvents.PLAYER_BREATH, 1f, 1.5f);
            case DOOR_OPEN -> world(DOOR_OPEN_CUE, DOOR_OPEN_VOLUME, new Cue(SoundEvents.NOTE_BLOCK_FLUTE.value(), 1f, 0.7f));
            case DOOR_CLOSE -> new Cue(SoundEvents.WOODEN_DOOR_OPEN, 1f, 0.5f);
            case BELLOWS_PUMP -> new Cue(SoundEvents.HORSE_BREATHE, 1f, 0.6f);
            case SEAT_TEACH -> new Cue(SoundEvents.BELL_RESONATE, 0.6f, 1.4f);
            case INVENTION -> new Cue(SoundEvents.BEACON_ACTIVATE, 1f, 1.5f);
            case CHIMES -> world("world_chimes_ring", 1f, new Cue(SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 1.2f));
            case INCENSE_BEND -> new Cue(SoundEvents.PHANTOM_FLAP, 0.5f, 1.6f);
            case ANOINTING -> world("world_anointing_chimes", 1f, new Cue(SoundEvents.BEACON_ACTIVATE, 1f, 0.8f));
            case AIRBALL_BOUNCE -> new Cue(SoundEvents.BAMBOO_HIT, 0.6f, 1.4f);
            case AIRBALL_GOAL -> world("world_airball_goal", 1f, new Cue(SoundEvents.NOTE_BLOCK_CHIME.value(), 1f, 0.8f));
            case STRAW_EXTINGUISH -> new Cue(SoundEvents.FIRE_EXTINGUISH, 0.7f, 1f);
            case STRAW_IGNITE -> new Cue(SoundEvents.FIRECHARGE_USE, 0.7f, 1.3f);
            case SAND_PAINT -> new Cue(SoundEvents.SAND_BREAK, 0.4f, 1.5f);
            case SAND_SCATTER -> new Cue(SoundEvents.SAND_BREAK, 1f, 0.7f);
        };
    }

    /** Server side: heard by everyone nearby. No-op on the client. */
    public static void play(Level level, BlockPos pos, Moment moment) {
        if (level.isClientSide()) return;
        Cue c = cue(moment);
        level.playSound(null, pos, c.event(), SoundSource.BLOCKS, c.volume(), c.pitch());
    }

    /** The loop an ambience marker plays (spec 9: the Zephyr Yard's hum, the wind hallways). */
    public static SoundEvent ambientEvent(AirAmbienceBlock.Ambience kind) {
        return switch (kind) {
            case ZEPHYR_HUM -> world("world_zephyr_yard_hum", 1f,
                    new Cue(SoundEvents.AMBIENT_BASALT_DELTAS_LOOP.value(), 1f, 1f)).event();
            case WIND_HALLWAY -> world("world_wind_hallway_loop", 1f, new Cue(SoundEvents.ELYTRA_FLYING, 1f, 1f)).event();
        };
    }

    /**
     * Client side, from animateTick (which reaches any one block only every few seconds, at
     * random): replays the marker's 6-second loop now and then, so a yard with a few markers hums
     * almost continuously while one hallway marker breathes in gusts.
     */
    public static void ambient(Level level, BlockPos pos, AirAmbienceBlock.Ambience kind, RandomSource random) {
        double x = pos.getX() + 0.5, y = pos.getY() + 0.5, z = pos.getZ() + 0.5;
        switch (kind) {
            case ZEPHYR_HUM -> {
                if (random.nextInt(3) == 0) {
                    level.playLocalSound(x, y, z, ambientEvent(kind), SoundSource.AMBIENT, 0.6f, 1f, false);
                }
            }
            case WIND_HALLWAY -> {
                if (random.nextInt(4) == 0) {
                    level.playLocalSound(x, y, z, ambientEvent(kind), SoundSource.AMBIENT,
                            0.5f, 0.9f + random.nextFloat() * 0.2f, false);
                }
            }
        }
    }
}
