package com.avatarbending.world.earth;

import com.avatarbending.core.earth.SeismicFidelity;
import com.avatarbending.core.earth.SeismicMarker;
import com.avatarbending.core.earth.SeismicOverlayStyle;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * While seismic sense is on (the {@code SEISMIC_SENSE} status; earth spec #12 L): the bender's feet
 * are rescanned every {@link #SCAN_PERIOD} ticks and the overlay is sent to their own client; each
 * creature felt for the first time (including on the first scan) gives a barely-there
 * {@code earth.seismic_sense.ping} (earth spec 8), at most {@link #MAX_PINGS} per scan. Switching on scans at once (the overlay never waits
 * for the first period) and sends the activation pulse; switching off clears the overlay.
 */
public final class SeismicSenseBehaviour implements StatusBehaviour {
    public static final int SCAN_PERIOD = 10;
    /** A scan's markers outlive the next scan a little, so nothing blinks between scans. */
    public static final int MARKER_LIFE = SCAN_PERIOD + 5;
    static final int MAX_PINGS = 3;
    /** The 3 s listening loop clip is replayed this often while the sense is held. */
    static final int LOOP_SOUND_EVERY = 56;
    static final float PING_VOLUME = 0.12f;

    private static final class State {
        int ticks;
        Set<Integer> felt = new HashSet<>();
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    @Override
    public void start(ServerPlayer player, float magnitude) {
        State s = new State();
        STATES.put(player.getUUID(), s);
        SeismicSenseVfx.toeTap(player.serverLevel(), player);
        EarthSoundCues.play(player.serverLevel(), player.position(), "seismic_sense", "windup", 0.35f, 1.0f);
        EarthSoundCues.hero(player.serverLevel(), player.position(), "seismic_pulse", 0.25f, 1.0f);
        EarthSoundCues.play(player.serverLevel(), player.position(), "seismic_sense", "impact", 0.2f, 0.7f);
        EarthScheduler.schedule(player.serverLevel(), SeismicOverlayStyle.REVEAL_TOGGLE_TICKS, player.getUUID(),
                () -> EarthSoundCues.play(player.serverLevel(), player.position(), "seismic_sense", "release", 0.35f, 0.85f));
        scan(player, s);
    }

    @Override
    public void tick(ServerPlayer player, float magnitude) {
        State s = STATES.computeIfAbsent(player.getUUID(), k -> new State());
        s.ticks++;
        if (s.ticks % LOOP_SOUND_EVERY == 0) {
            EarthSoundCues.play(player.serverLevel(), player.position(), "seismic_sense", "loop", 0.15f, 1.0f);
        }
        if (s.ticks % SCAN_PERIOD != 0) return;
        scan(player, s);
    }

    @Override
    public void end(ServerPlayer player) {
        STATES.remove(player.getUUID());
        SeismicSense.send(player, false, SeismicFidelity.NONE, 0, 1, List.of());
    }

    private static void scan(ServerPlayer player, State s) {
        SeismicFidelity fidelity = EarthChiSampler.seismic(player);
        List<SeismicMarker> markers = SeismicScanner.scan(player, fidelity);
        SeismicSense.send(player, true, fidelity, 0, MARKER_LIFE, markers);
        Set<Integer> now = new HashSet<>();
        int pings = 0;
        for (SeismicMarker m : markers) {
            if (!SeismicMarker.isCreature(m.kind())) continue;
            int key = m.entityId() != SeismicMarker.NO_ENTITY ? m.entityId()
                    : Float.floatToIntBits(m.x()) * 31 + Float.floatToIntBits(m.z());
            now.add(key);
            if (!s.felt.contains(key) && pings < MAX_PINGS) {
                EarthSoundCues.play(player.serverLevel(), player.position(), "seismic_sense", "ping",
                        PING_VOLUME, pingPitch(m.kind(), pings));
                pings++;
            }
        }
        s.felt = now;
    }

    /** Hostiles ping low, everything else high; successive pings in one scan step up a little. */
    static float pingPitch(byte kind, int index) {
        float base = kind == SeismicMarker.HOSTILE ? 0.8f : kind == SeismicMarker.FUZZY ? 0.9f : 1.2f;
        return base + 0.08f * index;
    }

    /** True while the behaviour tracks {@code player} (GameTests). */
    static boolean tracking(ServerPlayer player) {
        return STATES.containsKey(player.getUUID());
    }
}
