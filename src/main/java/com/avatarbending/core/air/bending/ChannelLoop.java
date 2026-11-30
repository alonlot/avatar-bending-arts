package com.avatarbending.core.air.bending;

import com.avatarbending.core.sound.LoopClock;

import java.util.Map;

/**
 * Timing of a channel's LOOP cue. Minecraft cannot loop a sound the server sends, so a channel
 * plays its loop cue when it starts and plays it again every {@link #period} ticks (the file's
 * length minus {@link LoopClock#OVERLAP_TICKS}, so plays overlap instead of leaving a gap) until it
 * ends, when the sound is stopped. Lengths are the generated files' measured lengths
 * ({@code build_scripts/air/air_sounds_manifest.json} {@code probe.actual_seconds}, pinned by
 * {@code ChannelLoopTest}). Pure.
 */
public final class ChannelLoop {
    /** Loop cue name -> file length in ticks. */
    public static final Map<String, Integer> CLIP_TICKS = Map.ofEntries(
            Map.entry("air_ball_flight_loop", 45),
            Map.entry("air_channel_loop", 60),
            Map.entry("air_scooter_loop", 52),
            Map.entry("air_spout_loop", 60),
            Map.entry("directed_funnel_loop", 60),
            Map.entry("glider_flight_loop", 60),
            Map.entry("spiritual_projection_loop", 60),
            Map.entry("tornado_loop", 60),
            Map.entry("wind_run_loop", 52),
            // World loops (lane-air-world) share the catalog; timed here too so any re-player can use them.
            Map.entry("world_gate_panels_spin_loop", 60),
            Map.entry("world_wind_hallway_loop", 120),
            Map.entry("world_zephyr_yard_hum", 120));

    /** A cue with no generated file (the vanilla elytra stand-in): re-played every couple of seconds. */
    public static final int FALLBACK_CLIP_TICKS = 40;

    private ChannelLoop() {}

    public static int clipTicks(String cueName) {
        Integer t = cueName == null ? null : CLIP_TICKS.get(cueName);
        return t == null ? FALLBACK_CLIP_TICKS : t;
    }

    public static int period(String cueName) { return LoopClock.periodFor(clipTicks(cueName)); }

    /** True on the ticks after the start ({@code ticksSinceStart} 0) when the cue must be played again. */
    public static boolean reEmitDue(int ticksSinceStart, int period) {
        return period > 0 && ticksSinceStart > 0 && ticksSinceStart % period == 0;
    }
}
