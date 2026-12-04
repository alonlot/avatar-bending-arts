package com.avatarbending.core;

import java.util.List;

/** The rules for the ability bar, over {@link BenderState} only (pure, no Minecraft types). */
public final class LoadoutRules {
    public enum SelectResult { OK, BAD_SLOT, EMPTY_SLOT, NOT_LEARNED, CHARGING }
    public enum AssignResult { OK, BAD_SLOT, NOT_BENT, NOT_ROOT, NOT_LEARNED, WRONG_ELEMENT, CHARGING }

    private LoadoutRules() {}

    /**
     * Fills the empty slots of {@code e} with learned roots not yet slotted, in the order given
     * (registration order). Does nothing for an element the player has arranged by hand.
     */
    public static void fillDefaults(BenderState state, List<String> learnedRoots, Element e) {
        if (e == null || !e.isBender() || !state.bends(e)) return;
        AbilityLoadout lo = state.loadout();
        if (lo.isCustom(e)) return;
        int next = 0;
        for (String id : learnedRoots) {
            if (lo.indexOf(e, id) >= 0) continue;
            while (next < AbilityLoadout.SLOTS && !lo.get(e, next).isEmpty()) next++;
            if (next >= AbilityLoadout.SLOTS) break;
            lo.set(e, next, id);
        }
    }

    /**
     * Restores the invariant equipped == active slot of the bar element (when that slot is
     * non-empty). Call after {@link #fillDefaults}; an equipped ability that no slot holds (set
     * before the bar existed) is put into the active slot of its element first.
     */
    public static void reconcile(BenderState state) {
        AbilityLoadout lo = state.loadout();
        String eq = state.getEquipped();
        if (!eq.isEmpty()) {
            Element e = BenderState.elementOf(eq);
            if (!e.isBender() || !state.bends(e)) {
                // Stale equipped (unknown id, or an element no longer bent): drop it, follow the bar.
                equipFromActive(state);
                return;
            }
            int idx = lo.indexOf(e, eq);
            if (idx >= 0) {
                lo.setBarElement(e);
                lo.setActiveSlot(idx);
            } else if (!lo.isCustom(e) && state.hasLearned(eq)) {
                state.equip(eq);
            } else {
                // Unslotted on a hand-arranged bar (or not learned): equipped follows the active slot.
                equipFromActive(state);
            }
            return;
        }
        followActive(state);
    }

    /** Equipped becomes the active slot of the bar element, or "" when that slot is empty or unlearned. */
    private static void equipFromActive(BenderState state) {
        String id = state.loadout().activeId(state.effectiveBarElement());
        state.restoreEquipped(!id.isEmpty() && state.hasLearned(id) ? id : "");
    }

    /** Equipped follows the active slot of the bar element when that slot is non-empty and learned. */
    private static void followActive(BenderState state) {
        AbilityLoadout lo = state.loadout();
        String id = lo.activeId(state.effectiveBarElement());
        if (!id.isEmpty() && state.hasLearned(id)) state.restoreEquipped(id);
    }

    public static SelectResult select(BenderState state, int slot, boolean charging) {
        if (!AbilityLoadout.validSlot(slot)) return SelectResult.BAD_SLOT;
        if (charging) return SelectResult.CHARGING;
        String id = state.loadout().get(state.effectiveBarElement(), slot);
        if (id.isEmpty()) return SelectResult.EMPTY_SLOT;
        if (!state.hasLearned(id)) return SelectResult.NOT_LEARNED;
        state.loadout().setActiveSlot(slot);
        state.restoreEquipped(id);
        return SelectResult.OK;
    }

    /** An empty {@code familyId} clears the slot. */
    public static AssignResult assign(BenderState state, Element element, int slot, String familyId,
                                      boolean isRoot, Element elementOfId) {
        return assign(state, element, slot, familyId, isRoot, elementOfId, false);
    }

    /** As above; {@code charging} refuses an assignment that would change the equipped ability (R-UI-1). */
    public static AssignResult assign(BenderState state, Element element, int slot, String familyId,
                                      boolean isRoot, Element elementOfId, boolean charging) {
        if (!AbilityLoadout.validSlot(slot)) return AssignResult.BAD_SLOT;
        if (element == null || !state.bends(element)) return AssignResult.NOT_BENT;
        AbilityLoadout lo = state.loadout();
        boolean set = familyId != null && !familyId.isEmpty();
        if (set) {
            if (!isRoot) return AssignResult.NOT_ROOT;
            if (!state.hasLearned(familyId)) return AssignResult.NOT_LEARNED;
            if (elementOfId != element) return AssignResult.WRONG_ELEMENT;
        }
        boolean onBar = element == state.effectiveBarElement();
        String eq = state.getEquipped();
        if (charging && onBar && (slot == lo.activeSlot() || (!eq.isEmpty() && lo.get(element, slot).equals(eq))
                || (set && lo.indexOf(element, familyId) == lo.activeSlot()))) {
            return AssignResult.CHARGING;
        }
        boolean wasSlotted = !eq.isEmpty() && lo.indexOf(element, eq) >= 0;
        int from = set ? lo.indexOf(element, familyId) : -1;
        boolean swapped = from >= 0 && from != slot;
        if (swapped) lo.swap(element, from, slot); // the occupant of the target slot takes the old place
        else if (set) lo.set(element, slot, familyId);
        else lo.clear(element, slot);
        lo.markCustom(element);
        if (onBar) {
            if (swapped) {
                if (slot == lo.activeSlot() || from == lo.activeSlot()) equipFromActive(state);
                else followActive(state);
            } else if (wasSlotted && lo.indexOf(element, eq) < 0) {
                // The equipped ability left the bar: equipped now follows the active slot, possibly empty.
                equipFromActive(state);
            } else {
                followActive(state);
            }
        }
        return AssignResult.OK;
    }

    /**
     * The slot a bar switch to {@code target} lands on: its active slot if non-empty, else its first
     * non-empty slot, else -1 (the bar is entirely empty). Shared by server and client.
     */
    public static int barSwitchSlot(AbilityLoadout lo, Element target) {
        if (!lo.activeId(target).isEmpty()) return lo.activeSlot();
        for (int i = 0; i < AbilityLoadout.SLOTS; i++) if (!lo.get(target, i).isEmpty()) return i;
        return -1;
    }

    /**
     * Switches the shown bar (the Avatar); only to an element the player bends. Lands on the
     * target's active slot, else its first non-empty slot; an entirely empty bar still switches and
     * equipped becomes "".
     */
    public static boolean setBarElement(BenderState state, Element e) {
        if (e == null || !state.bends(e)) return false;
        AbilityLoadout lo = state.loadout();
        lo.setBarElement(e);
        int slot = barSwitchSlot(lo, e);
        if (slot < 0) {
            state.restoreEquipped("");
            return true;
        }
        lo.setActiveSlot(slot);
        String id = lo.get(e, slot);
        state.restoreEquipped(state.hasLearned(id) ? id : "");
        return true;
    }
}
