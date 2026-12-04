package com.avatarbending.core;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Function;

/**
 * Everything the mod knows about one player's bending, with no Minecraft types.
 * The capability layer wraps this and handles persistence and sync.
 */
public class BenderState {
    public enum LearnResult { LEARNED, ALREADY_KNOWN, WRONG_ELEMENT, TIER_TOO_LOW, NOT_A_BENDER }

    public static final float DEFAULT_MAX_CHI = 100f;

    private Element element = Element.NONE;
    private MasteryTier tier = MasteryTier.NOVICE;
    private final Set<String> learned = new LinkedHashSet<>();
    private String equipped = "";
    private boolean blueFireEnabled;

    private final AbilityLoadout loadout = new AbilityLoadout();
    private static volatile Function<String, Element> elementResolver;

    /** Set by {@code Abilities.bootstrap()}: id to the registry element (null/NONE if unknown). */
    public static void setElementResolver(Function<String, Element> resolver) { elementResolver = resolver; }

    /** The element of an ability id through the resolver; NONE when there is none or the id is unknown. */
    public static Element elementOf(String id) {
        Function<String, Element> r = elementResolver;
        if (r == null || id == null) return Element.NONE;
        Element e = r.apply(id);
        return e == null ? Element.NONE : e;
    }

    /** The ability bar (see {@link AbilityLoadout}). */
    public AbilityLoadout loadout() { return loadout; }

    /** The element whose bar shows: the chosen one if still bent, else the birth element. */
    public Element effectiveBarElement() {
        Element b = loadout.barElement();
        return b.isBender() && bends(b) ? b : element;
    }

    private final ChiPool chi = new ChiPool(DEFAULT_MAX_CHI);
    private final AvatarData avatar = new AvatarData();

    /** The Avatar's part of the state (NPC/Avatar spec 3); "not the Avatar" by default. */
    public AvatarData avatar() { return avatar; }

    /**
     * Whether this bender may bend {@code e}: the birth element, or an element the Avatar has
     * opened. The single rule {@code CastRules} and {@link #learn} use (NPC/Avatar ruling N-4).
     */
    public boolean bends(Element e) {
        if (e == null || !e.isBender()) return false;
        return e == element || (avatar.isAvatar() && avatar.extraElements().containsKey(e));
    }

    /** The mastery tier in {@code e}: the tier for the birth element, the Avatar's tier for an opened one. */
    public MasteryTier tierFor(Element e) {
        if (e == element) return tier;
        MasteryTier t = avatar.isAvatar() ? avatar.extraElements().get(e) : null;
        return t == null ? MasteryTier.NOVICE : t;
    }
    private final CooldownTracker cooldowns = new CooldownTracker();

    public Element getElement() { return element; }

    /** Awakens a non-bender. Returns false if already awakened, which makes the choice permanent. */
    public boolean awaken(Element newElement) {
        if (newElement == null || newElement == Element.NONE) return false;
        if (element != Element.NONE) return false;
        element = newElement;
        return true;
    }

    /** Only for the rare item that resets a bender; not reachable through normal play. */
    public void forceElement(Element newElement) {
        element = newElement == null ? Element.NONE : newElement;
        if (element != Element.FIRE) blueFireEnabled = false; // the opt-in only means something to a firebender
        if (element == Element.NONE) {
            avatar.setAvatar(false);
            learned.clear();
            equipped = "";
            loadout.reset();
            tier = MasteryTier.NOVICE;
        }
    }

    public MasteryTier getTier() { return tier; }
    public void setTier(MasteryTier newTier) { if (newTier != null) tier = newTier; }

    /**
     * The player's opt-in to blue fire (Azula's trait, {@code /bending bluefire}). Persisted and
     * synced like the other fields; default false. It only has an effect for a MASTER firebender -
     * see {@code FirePassives#usesBlueFire}, the single rule that combines it with the tier.
     */
    public boolean isBlueFireEnabled() { return blueFireEnabled; }
    public void setBlueFireEnabled(boolean enabled) { blueFireEnabled = enabled; }

    public LearnResult learn(String abilityId, Element required, MasteryTier requiredTier) {
        if (element == Element.NONE) return LearnResult.NOT_A_BENDER;
        if (!bends(required)) return LearnResult.WRONG_ELEMENT;
        if (learned.contains(abilityId)) return LearnResult.ALREADY_KNOWN;
        if (!tierFor(required).allows(requiredTier)) return LearnResult.TIER_TOO_LOW;
        learned.add(abilityId);
        if (equipped.isEmpty()) equipped = abilityId;
        return LearnResult.LEARNED;
    }

    public boolean hasLearned(String abilityId) { return learned.contains(abilityId); }

    public Set<String> getLearned() { return Collections.unmodifiableSet(learned); }

    /** Used by NBT load and network sync, which bypass the learn() rules deliberately. */
    public void restoreLearned(Set<String> ids) {
        learned.clear();
        learned.addAll(ids);
    }

    public String getEquipped() { return equipped; }

    public boolean equip(String abilityId) {
        if (!learned.contains(abilityId)) return false;
        equipped = abilityId;
        Element e = elementOf(abilityId);
        if (e.isBender()) {
            loadout.setBarElement(e);
            int idx = loadout.indexOf(e, abilityId);
            if (idx >= 0) loadout.setActiveSlot(idx);
            else loadout.set(e, loadout.activeSlot(), abilityId);
        }
        return true;
    }

    public void restoreEquipped(String abilityId) {
        equipped = abilityId == null ? "" : abilityId;
    }

    // Transient server-side bookkeeping (never in BenderCodec: not persisted, not synced).
    private final RefusalThrottle refusalThrottle = new RefusalThrottle();
    private float lastSyncedChi = Float.NaN;
    /** Rate limit for the cast-refused action-bar message. */
    public RefusalThrottle refusalThrottle() { return refusalThrottle; }
    /** The chi value the last sync to the client carried (NaN before the first); see {@link ChiSyncGate}. */
    public float lastSyncedChi() { return lastSyncedChi; }
    public void markChiSynced() { lastSyncedChi = chi.get(); }

    public ChiPool chi() { return chi; }
    public CooldownTracker cooldowns() { return cooldowns; }

    // Plan 1C Task 5 (ruling P12): transient server-side charge start. Deliberately NOT in
    // BenderCodec, so it is never persisted, never synced and dropped by every NBT round trip.
    private ChargeClock.Start chargeStart;
    public ChargeClock.Start chargeStart() { return chargeStart; }
    public void stampChargeStart(String abilityId, int serverTick) { chargeStart = new ChargeClock.Start(abilityId, serverTick); }
    public void clearChargeStart() { chargeStart = null; }

    /**
     * Plan 1C Task 6 (ruling P19): a hold abandoned without a release. Clears the charge start if
     * (and only if) one exists for {@code abilityId}.
     *
     * @return the start that was cleared, or null if there was nothing to cancel (so a stray or
     *         hostile cancel neither touches another ability's start nor triggers a broadcast)
     */
    public ChargeClock.Start cancelCharge(String abilityId) {
        ChargeClock.Start start = chargeStart;
        if (start == null || abilityId == null || !abilityId.equals(start.abilityId())) return null;
        chargeStart = null;
        return start;
    }
}
