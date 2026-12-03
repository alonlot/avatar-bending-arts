package com.avatarbending.avatar;

import com.avatarbending.core.AvatarData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;

import java.util.Collection;
import java.util.Set;

/**
 * The pure rules of the Avatar path (NPC/Avatar spec 3): recognition, opening the next element in
 * cycle order, promotion in an opened element, the Avatar State's gates and the energybending
 * limits. No Minecraft types.
 */
public final class AvatarRules {
    private AvatarRules() {}

    public static final int AVATAR_STATE_TICKS = 400;
    public static final long DAY = 24000L;
    public static final long ENERGY_COOLDOWN = 3 * DAY;
    public static final float INVOLUNTARY_HEALTH_FRACTION = 0.2f;
    public static final float DAMAGE_MULTIPLIER = 1.5f;

    /** Avatar State levitation (air Avatar, idle): hover height above the ground, gentle bob and the ceiling of the hold. */
    public static final double HOVER_HEIGHT = 1.0;
    public static final double HOVER_BOB = 0.06;
    public static final double HOVER_MAX = 1.2;
    /** Horizontal blocks per tick under which the Avatar counts as "not pressing movement keys". */
    public static final double HOVER_IDLE_SPEED = 0.03;

    /** Hover target height at {@code tick}: one block with a slow gentle bob (never above {@link #HOVER_MAX}). */
    public static double hoverTarget(long tick) {
        return HOVER_HEIGHT + HOVER_BOB * Math.sin(tick * 0.12);
    }

    /** May the hover hold act? Only an idle air Avatar in the state, at most {@link #HOVER_MAX} above the ground. */
    public static boolean shouldHover(boolean inAvatarState, boolean bendsAir, double horizontalSpeed, double heightAboveGround) {
        return inAvatarState && bendsAir && horizontalSpeed < HOVER_IDLE_SPEED
                && heightAboveGround >= 0 && heightAboveGround <= HOVER_MAX;
    }

    /** Vertical velocity (blocks/tick) that eases {@code height} to {@code target}: gravity cancelled, a small climb when below. */
    public static double hoverVelocityY(double height, double target) {
        return Math.max(-0.08, Math.min(0.12, (target - height) * 0.3));
    }


    /** Avatar State flight (air Avatar): vanilla flying speed while in the state (the default is 0.05), the speed above which the trailing ribbon is long, and the history it shows. */
    public static final float FLY_SPEED = 0.06f;
    public static final double FAST_FLIGHT_SPEED = 0.3;
    public static final double TRAIL_HISTORY_BLOCKS = 10.0;
    public static final int TRAIL_SHORT_TICKS = 14;
    public static final int TRAIL_MAX_TICKS = 40;
    /** Wall or ground impact of the flying Avatar: the speed (blocks/tick) it must have had, the fraction of it left, and the ticks between two domes. */
    public static final double IMPACT_MIN_SPEED = 0.45;
    public static final double IMPACT_KEEP = 0.3;
    public static final int IMPACT_COOLDOWN = 20;

    /** The state grants flight to an Avatar who bends air (spec: Aang flies inside the bubble). */
    public static boolean shouldFly(boolean inAvatarState, boolean bendsAir) { return inAvatarState && bendsAir; }

    /** Ticks of position history the trailing air ribbon shows: short when slow, about {@link #TRAIL_HISTORY_BLOCKS} blocks of path when faster than {@link #FAST_FLIGHT_SPEED}. */
    public static int trailTicks(double speed) {
        if (!(speed > FAST_FLIGHT_SPEED)) return TRAIL_SHORT_TICKS;
        int ticks = (int) Math.ceil(TRAIL_HISTORY_BLOCKS / speed);
        return Math.max(TRAIL_SHORT_TICKS, Math.min(TRAIL_MAX_TICKS, ticks));
    }

    /** True when a flier that moved {@code prevSpeed} blocks last tick has just been stopped hard ({@code speed} now). */
    public static boolean isImpact(double prevSpeed, double speed) {
        return Double.isFinite(prevSpeed) && Double.isFinite(speed)
                && prevSpeed >= IMPACT_MIN_SPEED && speed <= prevSpeed * IMPACT_KEEP;
    }

    public enum Recognition { OK, NOT_A_BENDER, NOT_MASTER, ALREADY_AVATAR, ANOTHER_AVATAR_LIVES }

    public static Recognition recognise(BenderState s, boolean anotherAvatarLives) {
        if (!s.getElement().isBender()) return Recognition.NOT_A_BENDER;
        if (s.avatar().isAvatar()) return Recognition.ALREADY_AVATAR;
        if (s.getTier() != MasteryTier.MASTER) return Recognition.NOT_MASTER;
        if (anotherAvatarLives) return Recognition.ANOTHER_AVATAR_LIVES;
        return Recognition.OK;
    }

    public enum Opening { OK, NOT_AVATAR, NOT_NEXT_IN_CYCLE, PREVIOUS_NOT_MASTERED, ALL_OPEN }

    /** May a named master of {@code element} open it for this Avatar now? */
    public static Opening canOpen(BenderState s, Element element) {
        AvatarData a = s.avatar();
        if (!a.isAvatar()) return Opening.NOT_AVATAR;
        Element next = a.nextToOpen(s.getElement());
        if (next == Element.NONE) return Opening.ALL_OPEN;
        if (next != element) return Opening.NOT_NEXT_IN_CYCLE;
        if (s.tierFor(AvatarData.previousInCycle(element)) != MasteryTier.MASTER) return Opening.PREVIOUS_NOT_MASTERED;
        return Opening.OK;
    }

    /**
     * The tier an Avatar is promoted to in an opened {@code element}: the next tier once every
     * family root of the current tier ({@code rootsAtCurrentTier}) is learned; null for no promotion.
     */
    public static MasteryTier promotion(BenderState s, Element element, Collection<String> rootsAtCurrentTier) {
        if (!s.avatar().isAvatar() || element == s.getElement()) return null;
        MasteryTier t = s.avatar().extraElements().get(element);
        if (t == null || t == MasteryTier.MASTER) return null;
        if (rootsAtCurrentTier.isEmpty()) return null; // the element's abilities are not in this build
        for (String id : rootsAtCurrentTier) if (!s.hasLearned(id)) return null;
        return MasteryTier.values()[t.ordinal() + 1];
    }

    public static boolean allFourMastered(BenderState s) {
        if (!s.avatar().isAvatar() || s.getTier() != MasteryTier.MASTER) return false;
        for (Element e : Set.of(Element.FIRE, Element.AIR, Element.WATER, Element.EARTH)) {
            if (s.tierFor(e) != MasteryTier.MASTER || !s.bends(e)) return false;
        }
        return true;
    }

    /** The Avatar State needs two or more elements (spec 3.2). */
    public static boolean avatarStateUnlocked(BenderState s) {
        return s.avatar().isAvatar() && !s.avatar().extraElements().isEmpty();
    }

    public enum StateTrigger { OK, NOT_UNLOCKED, ALREADY_ACTIVE, ON_COOLDOWN, NOT_CONTROLLED }

    /** {@code voluntary}: the key/command, which needs all four mastered; involuntary is the near-death trigger. */
    public static StateTrigger canEnterState(BenderState s, long now, boolean voluntary) {
        if (!avatarStateUnlocked(s)) return StateTrigger.NOT_UNLOCKED;
        if (s.avatar().inAvatarState()) return StateTrigger.ALREADY_ACTIVE;
        if (s.avatar().stateReadyAt() > now) return StateTrigger.ON_COOLDOWN;
        if (voluntary && !allFourMastered(s)) return StateTrigger.NOT_CONTROLLED;
        return StateTrigger.OK;
    }

    public enum Energy { OK, NOT_AVATAR, NOT_BLESSED, NOT_ALL_MASTERED, IN_AVATAR_STATE, ON_COOLDOWN,
        TARGET_IS_AVATAR, TARGET_NOT_SUBDUED, NOTHING_TO_TAKE, NOTHING_TO_RESTORE }

    /**
     * Energybending limits (spec 3.3). {@code remove}: take the target's bending; else restore it.
     * {@code targetElement}/{@code targetTaken}: what the target bends now / what was taken from it.
     */
    public static Energy canEnergybend(BenderState caster, long now, boolean targetIsAvatar, boolean subdued,
                                       boolean remove, Element targetElement, Element targetTaken) {
        AvatarData a = caster.avatar();
        if (!a.isAvatar()) return Energy.NOT_AVATAR;
        if (!a.lionTurtleBlessed()) return Energy.NOT_BLESSED;
        if (!allFourMastered(caster)) return Energy.NOT_ALL_MASTERED;
        if (a.inAvatarState()) return Energy.IN_AVATAR_STATE;
        if (a.energyReadyAt() > now) return Energy.ON_COOLDOWN;
        if (targetIsAvatar) return Energy.TARGET_IS_AVATAR;
        if (remove) {
            if (!subdued) return Energy.TARGET_NOT_SUBDUED;
            if (!targetElement.isBender()) return Energy.NOTHING_TO_TAKE;
        } else if (!targetTaken.isBender() || targetElement.isBender()) {
            return Energy.NOTHING_TO_RESTORE;
        }
        return Energy.OK;
    }
}
