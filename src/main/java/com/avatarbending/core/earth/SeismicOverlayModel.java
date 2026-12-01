package com.avatarbending.core.earth;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Pure client-side bookkeeping of the seismic overlay: whether the sense is switched on (the
 * pulsing rings and the sound ducking follow it), the fidelity it reads with, the last heart rate
 * read, and markers with a remaining life in client ticks (aged on the 20 Hz client tick, never per
 * frame), under a hard cap.
 *
 * <p>An update with the sense off and no markers clears everything (the sense was switched off).
 * An update with the sense off but WITH markers (a cavity probe or a heartbeat read cast without
 * the sense on) only adds those markers; they fade by their own life.
 */
public final class SeismicOverlayModel {
    public static final int MAX_STORED = 384;

    private static final class Entry {
        final SeismicMarker marker;
        int ticksLeft;
        int delay;

        Entry(SeismicMarker marker, int ticksLeft, int delay) {
            this.marker = marker;
            this.ticksLeft = ticksLeft;
            this.delay = delay;
        }
    }

    private final List<Entry> entries = new ArrayList<>();
    private boolean active;
    private SeismicFidelity fidelity = SeismicFidelity.NONE;
    private int heartBpm;

    public void apply(boolean overlayActive, int lifeTicks, List<SeismicMarker> markers) {
        apply(overlayActive, SeismicFidelity.FULL, 0, lifeTicks, markers);
    }

    public void apply(boolean overlayActive, SeismicFidelity readWith, int bpm, int lifeTicks, List<SeismicMarker> markers) {
        apply(overlayActive, readWith, bpm, lifeTicks, markers, 0);
    }

    /**
     * As above; the new markers stay hidden for {@code delayTicks} client ticks (the caster's foot
     * has not landed yet) and only then start their life.
     */
    public void apply(boolean overlayActive, SeismicFidelity readWith, int bpm, int lifeTicks, List<SeismicMarker> markers,
                      int delayTicks) {
        active = overlayActive;
        if (overlayActive) fidelity = readWith == null ? SeismicFidelity.NONE : readWith;
        if (bpm > 0) heartBpm = Math.min(bpm, HeartRead.MAX_BPM);
        if (!overlayActive && markers.isEmpty()) {
            entries.clear();
            heartBpm = 0;
            return;
        }
        int life = Math.max(1, Math.min(lifeTicks, SeismicMarker.MAX_LIFE_TICKS));
        for (SeismicMarker m : markers) {
            if (entries.size() >= MAX_STORED) entries.remove(0);
            entries.add(new Entry(m, life, Math.max(0, delayTicks)));
        }
    }

    public void tick() {
        for (Iterator<Entry> it = entries.iterator(); it.hasNext(); ) {
            Entry e = it.next();
            if (e.delay > 0) {
                e.delay--;
                continue;
            }
            if (--e.ticksLeft <= 0) it.remove();
        }
        boolean heart = false;
        for (Entry e : entries) heart |= e.marker.kind() == SeismicMarker.HEART;
        if (!heart) heartBpm = 0;
    }

    public boolean active() {
        return active;
    }

    public SeismicFidelity fidelity() {
        return active ? fidelity : SeismicFidelity.NONE;
    }

    /** The heart rate of the subject of the last truth-seeing read while its marker lives, else 0. */
    public int heartBpm() {
        return heartBpm;
    }

    /**
     * The live markers, newest last. A creature or cell felt by several scans keeps only its newest
     * marker (an older scan's position is stale), so nothing is drawn twice.
     */
    public List<SeismicMarker> markers() {
        List<SeismicMarker> out = new ArrayList<>(entries.size());
        java.util.Set<Long> seen = new java.util.HashSet<>();
        for (int i = entries.size() - 1; i >= 0; i--) {
            if (entries.get(i).delay > 0) continue;
            SeismicMarker m = entries.get(i).marker;
            if (!seen.add(key(m))) continue;
            out.add(m);
        }
        java.util.Collections.reverse(out);
        return out;
    }

    private static long key(SeismicMarker m) {
        long k = m.kind();
        if (m.entityId() != SeismicMarker.NO_ENTITY) return (k << 56) | (1L << 55) | (m.entityId() & 0xffffffffL);
        long x = (long) Math.floor(m.x()) & 0xfffffL;
        long y = (long) Math.floor(m.y()) & 0x7fffL;
        long z = (long) Math.floor(m.z()) & 0xfffffL;
        return (k << 56) | (y << 40) | (x << 20) | z;
    }
}
