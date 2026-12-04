package com.avatarbending.core.combat.dodge;

/**
 * Who may dodge when (SPEC 1.6). Pure.
 *
 * <p>Decisions: a dodge is refused while down or trapped (the body cannot act), while another dodge
 * still runs, and on cooldown. It is allowed while charging: the dodge cancels the charge (the same
 * way a flinch interrupts a windup), otherwise a body holding a charge could never get out of the
 * way. The ground dodges need the ground (two ticks of grace after a step off a ledge); the air leap
 * also works for {@link #LEAP_GRACE_TICKS} ticks after the feet left the ground, because the second tap
 * of a double-tapped jump lands after the first jump has started. The air moves belong to air benders
 * (the Avatar with air opened included, through {@code bends(AIR)}).
 */
public final class DodgeRules {
    public static final int SIDESTEP_COOLDOWN = 12;
    public static final int BACKSTEP_COOLDOWN = 12;
    public static final int BACKFLIP_COOLDOWN = 20;
    public static final int LEAP_COOLDOWN = 30;
    /** Cooldown of the air passive's automatic sidestep. */
    public static final int AUTO_COOLDOWN = 100;
    public static final int GROUND_GRACE_TICKS = 2;
    public static final int LEAP_GRACE_TICKS = 8;

    public enum Refusal { NONE, NOT_A_BENDER, NOT_AN_AIRBENDER, COOLDOWN, INCAPACITATED, BUSY, NOT_ON_GROUND }

    private DodgeRules() {}

    public static int cooldown(DodgeKind kind) {
        return switch (kind) {
            case SIDESTEP_LEFT, SIDESTEP_RIGHT -> SIDESTEP_COOLDOWN;
            case BACKSTEP -> BACKSTEP_COOLDOWN;
            case AIR_BACKFLIP -> BACKFLIP_COOLDOWN;
            case AIR_LEAP -> LEAP_COOLDOWN;
        };
    }

    /**
     * @param ticksSinceGround 0 while on the ground, else the ticks since the feet left it
     * @param readyAt          game time from which the next dodge is allowed
     */
    public static Refusal check(DodgeKind kind, boolean bender, boolean bendsAir, long now, long readyAt,
                                boolean incapacitated, boolean dodging, int ticksSinceGround) {
        if (!bender) return Refusal.NOT_A_BENDER;
        if (kind.isAir() && !bendsAir) return Refusal.NOT_AN_AIRBENDER;
        if (incapacitated) return Refusal.INCAPACITATED;
        if (dodging) return Refusal.BUSY;
        if (now < readyAt) return Refusal.COOLDOWN;
        int grace = kind == DodgeKind.AIR_LEAP ? LEAP_GRACE_TICKS : GROUND_GRACE_TICKS;
        if (ticksSinceGround > grace) return Refusal.NOT_ON_GROUND;
        return Refusal.NONE;
    }

    /** The automatic sidestep of the air passive: a ground sidestep with its own, longer cooldown. */
    public static Refusal checkAuto(long now, long autoReadyAt, boolean incapacitated, boolean dodging,
                                    int ticksSinceGround) {
        if (incapacitated) return Refusal.INCAPACITATED;
        if (dodging) return Refusal.BUSY;
        if (now < autoReadyAt) return Refusal.COOLDOWN;
        if (ticksSinceGround > GROUND_GRACE_TICKS) return Refusal.NOT_ON_GROUND;
        return Refusal.NONE;
    }
}
