package com.avatarbending.primitive;

import java.util.ArrayDeque;

/**
 * Decides whether a cast packet's spec should START the caster's release clip or is just another
 * spec of a cast whose clip already started (Plan 1C fix round, final-review C1). One cast can
 * emit several VfxSpecs, all arriving in the same client tick; the punch must play once.
 *
 * <p>The window is deliberately tiny ({@link #WINDOW_TICKS}). It used to be the release clip's
 * whole length (~16 ticks), which is longer than Fire Fists' 8-tick cooldown, so a genuine second
 * cast inside it lost its punch - and, because the charge had already been stopped for that cast,
 * a second press held a few ticks left the caster frozen in the charge loop on every screen.
 * Three guards now bound the suppression to "another spec of THIS cast":
 * <ol>
 *   <li>a window of a couple of client ticks;</li>
 *   <li>{@link #windupBegan} forgets the caster's entries, because a new windup proves a new cast
 *       is coming;</li>
 *   <li>the caller says whether the release clip is still the one playing
 *       ({@code releaseClipStillActive}); if something replaced it, the spec starts it again.</li>
 * </ol>
 * Pure: no Minecraft types; ticks are the client's own counter and may wrap (compared by int
 * subtraction).
 */
public final class ReleaseDedupe {
    /** A second spec of one cast arrives in the same tick; two ticks leaves margin for a split packet. */
    public static final int WINDOW_TICKS = 2;
    /** Bound on remembered starts (one per caster+ability in flight). */
    public static final int MAX_ENTRIES = 32;

    private record Started(int casterId, String abilityId, int tick) {}

    private final ArrayDeque<Started> started = new ArrayDeque<>();

    /**
     * A spec for {@code abilityId} from {@code casterId} arrived this tick.
     *
     * @param releaseClipStillActive whether the caster's current clip is still that ability's
     *                               release clip and is still running
     * @return true if the caller must start the release clip now (and it has been recorded);
     *         false if this spec belongs to a cast whose clip already started
     */
    public boolean shouldStart(int casterId, String abilityId, int tick, boolean releaseClipStillActive) {
        started.removeIf(s -> tick - s.tick() >= WINDOW_TICKS);
        for (var it = started.iterator(); it.hasNext(); ) {
            Started s = it.next();
            if (s.casterId() == casterId && s.abilityId().equals(abilityId)) {
                if (releaseClipStillActive) return false;
                it.remove(); // the clip it started is gone: this spec starts it again
                break;
            }
        }
        if (started.size() >= MAX_ENTRIES) started.removeFirst();
        started.addLast(new Started(casterId, abilityId, tick));
        return true;
    }

    /** This caster's windup began: whatever they cast before is over; their next cast is new. */
    public void windupBegan(int casterId) {
        started.removeIf(s -> s.casterId() == casterId);
    }

    /** Forget everything (level change, disconnect). */
    public void reset() {
        started.clear();
    }
}
