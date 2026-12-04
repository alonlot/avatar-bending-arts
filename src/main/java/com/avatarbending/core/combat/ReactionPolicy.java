package com.avatarbending.core.combat;

/** Which reaction may start while another one runs, and when a knockdown is softened. Pure. */
public final class ReactionPolicy {
    /** Ticks after a get-up during which a new knockdown only skids (no stun-lock). */
    public static final int RECOVERY_GRACE_TICKS = 30;

    private ReactionPolicy() {}

    /**
     * @param current the running phase ({@code NONE} when idle)
     * @param currentKind the kind that started the running phase (null when idle)
     */
    public static boolean canStart(ReactionPhase current, HitReaction currentKind, HitReaction incoming) {
        switch (current) {
            case NONE:
            case BREAKOUT:
                return true;
            case FLINCH:
            case SKID:
                return currentKind == null || incoming.heavierThan(currentKind);
            default:
                return false;
        }
    }

    /**
     * Softens a knockdown: to a skid for a player when the server turned player knockdowns off, and
     * for a body that only just got up.
     *
     * @param ticksSinceRecovered ticks since the last get-up ended, negative when there was none
     */
    public static HitReaction soften(HitReaction incoming, boolean isPlayer, boolean playerKnockdowns,
                                     int ticksSinceRecovered) {
        if (incoming != HitReaction.KNOCKDOWN) return incoming;
        if (isPlayer && !playerKnockdowns) return HitReaction.SKID;
        if (ticksSinceRecovered >= 0 && ticksSinceRecovered < RECOVERY_GRACE_TICKS) return HitReaction.SKID;
        return incoming;
    }
}
