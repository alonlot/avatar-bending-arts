package com.avatarbending.primitive;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** Id to clip-set lookup. Pure logic: no Minecraft types, mirrors AbilityRegistry's shape. */
public class AnimationBinding {
    /** Minecraft's fixed tick rate; the client counts the strike delay on ClientTickEvent. */
    public static final int TICKS_PER_SECOND = 20;

    private final Map<String, AnimationClipSet> byAbility = new LinkedHashMap<>();
    private final Map<String, Integer> strikeTicksByAbility = new LinkedHashMap<>();
    private final Map<String, AirborneHold> airborneHoldsByRelease = new LinkedHashMap<>();

    /** Registers an ability whose effect plays the instant the cast packet arrives. */
    public void register(String abilityId, AnimationClipSet clips) {
        register(abilityId, clips, 0f);
    }

    /**
     * Registers an ability together with its <b>strike time</b>: how far into the RELEASE clip the
     * blow actually lands (Fire Fists: the full-extension keyframe). Plan amendment B / ruling P14
     * keys the effect to that beat rather than to packet arrival, and the CLIENT does the waiting
     * ({@code client/anim/CastAnimations}), so damage, GameTests and every server-side rule are
     * untouched. Strike time is data here, not a constant in the client hook, so Plan 1D's
     * abilities register their own beat with their clips.
     *
     * @param strikeSeconds seconds into the release clip, finite and >= 0. 0 means "play the
     *                      effect immediately", which is what the four-argument
     *                      {@link #register(String, AnimationClipSet)} keeps doing.
     */
    public void register(String abilityId, AnimationClipSet clips, float strikeSeconds) {
        Objects.requireNonNull(abilityId, "abilityId");
        Objects.requireNonNull(clips, "clips");
        if (!Float.isFinite(strikeSeconds) || strikeSeconds < 0f) {
            throw new IllegalArgumentException(
                    "strikeSeconds must be finite and >= 0, was: " + strikeSeconds);
        }
        if (byAbility.putIfAbsent(abilityId, clips) != null) {
            throw new IllegalArgumentException("Duplicate animation binding for: " + abilityId);
        }
        strikeTicksByAbility.put(abilityId, Math.round(strikeSeconds * TICKS_PER_SECOND));
    }

    /**
     * Client ticks to wait after the cast packet before playing the ability's effect. 0 for an
     * unregistered ability and for one registered without a strike time, i.e. "play now".
     *
     * <p>Rounds rather than truncates. playerAnimator's own loader truncates a keyframe's time
     * ({@code (int)(seconds * 20f)}), and every 1C clip authors whole-tick times, so the two agree
     * exactly for the clips that exist; rounding only differs for an off-tick strike time, where
     * landing on the nearer tick beats always landing early.
     */
    public int strikeTicks(String abilityId) {
        Integer ticks = strikeTicksByAbility.get(abilityId);
        return ticks == null ? 0 : ticks;
    }

    private record ChargedRelease(String clip, float threshold) {}

    private final Map<String, ChargedRelease> chargedByAbility = new LinkedHashMap<>();

    /**
     * Gives an already-registered ability a separate RELEASE clip for a charged cast (Fire Fists:
     * the double-palm thrust of a full charge). The SERVER picks between the two with
     * {@link #releasePhase} from its own authoritative charge and broadcasts the phase, so the
     * caster and every bystander play the same clip.
     *
     * @param threshold the charge (0..1) at and above which the charged clip plays
     */
    public void registerChargedRelease(String abilityId, String clip, float threshold) {
        Objects.requireNonNull(abilityId, "abilityId");
        if (clip == null || clip.isBlank()) throw new IllegalArgumentException("charged release clip is required");
        if (!(threshold > 0f && threshold <= 1f)) {
            throw new IllegalArgumentException("threshold must be in (0, 1], was: " + threshold);
        }
        if (!byAbility.containsKey(abilityId)) {
            throw new IllegalArgumentException("register the ability's clip set first: " + abilityId);
        }
        if (chargedByAbility.putIfAbsent(abilityId, new ChargedRelease(clip, threshold)) != null) {
            throw new IllegalArgumentException("Duplicate charged release for: " + abilityId);
        }
    }

    /**
     * The release phase the server broadcasts for a fired cast of {@code abilityId} at
     * {@code charge}: CHARGED_RELEASE when the ability has a charged clip and the charge reached its
     * threshold, RELEASE otherwise (including a NaN charge).
     */
    public AnimationPhase releasePhase(String abilityId, float charge) {
        ChargedRelease c = chargedByAbility.get(abilityId);
        return c != null && charge >= c.threshold() ? AnimationPhase.CHARGED_RELEASE : AnimationPhase.RELEASE;
    }

    /** Read-only walk over every charged release clip (ability id, clip), in registration order. */
    public void forEachChargedRelease(BiConsumer<String, String> action) {
        Objects.requireNonNull(action, "action");
        chargedByAbility.forEach((id, c) -> action.accept(id, c.clip()));
    }

    /**
     * The id whose clips a cast's server-sent phase must resolve: the cast id itself when it has its
     * own binding (a MODIFIER/SHIFT variant registered with its own release clip), else the family
     * root the charge was measured against. Before this, the no-VFX release fallback always used the
     * root, so a variant cast played the ROOT's release clip (found by lane-earth on Earth Fists).
     */
    public String animationIdFor(String castId, String familyRootId) {
        return castId != null && byAbility.containsKey(castId) ? castId : familyRootId;
    }

    public Optional<AnimationClipSet> get(String abilityId) {
        return Optional.ofNullable(byAbility.get(abilityId));
    }

    /** Empty for RECOVER always, and for any phase whose slot is null for this ability. */
    public Optional<String> clipFor(String abilityId, AnimationPhase phase) {
        AnimationClipSet clips = byAbility.get(abilityId);
        if (clips == null) return Optional.empty();
        String clip = switch (phase) {
            case WINDUP -> clips.windup();
            case LOOP -> clips.loop();
            case RELEASE -> clips.release();
            case MODIFIER -> clips.modifier();
            // an ability without a charged clip plays its ordinary release
            case CHARGED_RELEASE -> chargedByAbility.containsKey(abilityId)
                    ? chargedByAbility.get(abilityId).clip() : clips.release();
            case RECOVER -> null;
        };
        return Optional.ofNullable(clip);
    }

    /**
     * Read-only walk over every binding, in registration order. Used by the client's
     * clip-resolution check to name every clip the game expects to find.
     */
    public void forEach(BiConsumer<String, AnimationClipSet> action) {
        Objects.requireNonNull(action, "action");
        byAbility.forEach(action);
    }

    /**
     * Registers an airborne hold chained after {@code hold.releaseClip()} (see {@link AirborneHold}).
     * Keyed by the release CLIP, not the ability: whichever binding plays that clip gets the hold.
     */
    public void registerAirborneHold(AirborneHold hold) {
        Objects.requireNonNull(hold, "hold");
        if (airborneHoldsByRelease.putIfAbsent(hold.releaseClip(), hold) != null) {
            throw new IllegalArgumentException("Duplicate airborne hold for: " + hold.releaseClip());
        }
    }

    /** The airborne hold armed by this release clip, if any. */
    public Optional<AirborneHold> airborneHoldFor(String releaseClip) {
        return Optional.ofNullable(airborneHoldsByRelease.get(releaseClip));
    }

    /** Read-only walk over every airborne hold, in registration order (clip-resolution check, tests). */
    public void forEachAirborneHold(Consumer<AirborneHold> action) {
        Objects.requireNonNull(action, "action");
        airborneHoldsByRelease.values().forEach(action);
    }

    public void clear() {
        byAbility.clear();
        strikeTicksByAbility.clear();
        airborneHoldsByRelease.clear();
        chargedByAbility.clear();
    }
}
