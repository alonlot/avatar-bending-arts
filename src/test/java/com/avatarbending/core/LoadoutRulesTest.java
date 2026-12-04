package com.avatarbending.core;

import com.avatarbending.core.LoadoutRules.AssignResult;
import com.avatarbending.core.LoadoutRules.SelectResult;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class LoadoutRulesTest {
    private static final Map<String, Element> ELEMENTS = Map.of(
            "f1", Element.FIRE, "f2", Element.FIRE, "f3", Element.FIRE, "f4", Element.FIRE,
            "f5", Element.FIRE, "f6", Element.FIRE, "w1", Element.WATER, "a1", Element.AIR);

    @BeforeEach void setUp() { BenderState.setElementResolver(ELEMENTS::get); }
    @AfterEach void tearDown() { BenderState.setElementResolver(null); }

    private static BenderState fireBender(String... ids) {
        BenderState s = new BenderState();
        s.awaken(Element.FIRE);
        for (String id : ids) s.learn(id, Element.FIRE, MasteryTier.NOVICE);
        return s;
    }

    private static BenderState avatar() {
        BenderState s = fireBender("f1", "f2");
        s.avatar().setAvatar(true);
        s.avatar().openElement(Element.WATER);
        s.learn("w1", Element.WATER, MasteryTier.NOVICE);
        return s;
    }

    @Test
    void defaultsFillInOrderWithoutDuplicates() {
        BenderState s = fireBender("f1", "f2", "f3", "f4", "f5", "f6");
        LoadoutRules.fillDefaults(s, List.of("f1", "f2", "f3", "f4", "f5", "f6"), Element.FIRE);
        for (int i = 0; i < 5; i++) assertEquals("f" + (i + 1), s.loadout().get(Element.FIRE, i));
        assertEquals(-1, s.loadout().indexOf(Element.FIRE, "f6"));
        LoadoutRules.fillDefaults(s, List.of("f1", "f2", "f3", "f4", "f5", "f6"), Element.FIRE);
        assertEquals("f1", s.loadout().get(Element.FIRE, 0));
    }

    @Test
    void defaultsSkipSlottedAndFillGaps() {
        BenderState s = fireBender("f1", "f2", "f3");
        s.loadout().set(Element.FIRE, 0, "f2");
        LoadoutRules.fillDefaults(s, List.of("f1", "f2", "f3"), Element.FIRE);
        assertEquals("f2", s.loadout().get(Element.FIRE, 0));
        assertEquals("f1", s.loadout().get(Element.FIRE, 1));
        assertEquals("f3", s.loadout().get(Element.FIRE, 2));
    }

    @Test
    void defaultsIgnoreAnElementNotBent() {
        BenderState s = fireBender("f1");
        LoadoutRules.fillDefaults(s, List.of("w1"), Element.WATER);
        assertTrue(s.loadout().isEmpty(Element.WATER));
    }

    @Test
    void selectOkSetsActiveAndEquipped() {
        BenderState s = fireBender("f1", "f2");
        LoadoutRules.fillDefaults(s, List.of("f1", "f2"), Element.FIRE);
        assertEquals(SelectResult.OK, LoadoutRules.select(s, 1, false));
        assertEquals(1, s.loadout().activeSlot());
        assertEquals("f2", s.getEquipped());
    }

    @Test
    void selectRefusals() {
        BenderState s = fireBender("f1", "f2");
        LoadoutRules.fillDefaults(s, List.of("f1", "f2"), Element.FIRE);
        assertEquals(SelectResult.BAD_SLOT, LoadoutRules.select(s, 5, false));
        assertEquals(SelectResult.BAD_SLOT, LoadoutRules.select(s, -1, false));
        assertEquals(SelectResult.EMPTY_SLOT, LoadoutRules.select(s, 3, false));
        assertEquals(SelectResult.CHARGING, LoadoutRules.select(s, 1, true));
        s.loadout().set(Element.FIRE, 4, "f5"); // slotted but never learned
        assertEquals(SelectResult.NOT_LEARNED, LoadoutRules.select(s, 4, false));
        assertEquals(0, s.loadout().activeSlot());
        assertEquals("f1", s.getEquipped());
    }

    @Test
    void selectNeverTouchesCooldowns() {
        BenderState s = fireBender("f1", "f2");
        LoadoutRules.fillDefaults(s, List.of("f1", "f2"), Element.FIRE);
        s.cooldowns().set("f1", 80);
        s.cooldowns().set("f2", 15);
        LoadoutRules.select(s, 1, false);
        LoadoutRules.select(s, 0, false);
        assertEquals(80, s.cooldowns().remaining("f1"));
        assertEquals(15, s.cooldowns().remaining("f2"));
    }

    @Test
    void assignValidation() {
        BenderState s = avatar();
        assertEquals(AssignResult.BAD_SLOT, LoadoutRules.assign(s, Element.FIRE, 5, "f1", true, Element.FIRE));
        assertEquals(AssignResult.NOT_BENT, LoadoutRules.assign(s, Element.EARTH, 0, "f1", true, Element.EARTH));
        assertEquals(AssignResult.NOT_ROOT, LoadoutRules.assign(s, Element.FIRE, 0, "f1", false, Element.FIRE));
        assertEquals(AssignResult.NOT_LEARNED, LoadoutRules.assign(s, Element.FIRE, 0, "f3", true, Element.FIRE));
        assertEquals(AssignResult.WRONG_ELEMENT, LoadoutRules.assign(s, Element.FIRE, 0, "w1", true, Element.WATER));
        assertEquals(AssignResult.OK, LoadoutRules.assign(s, Element.FIRE, 2, "f2", true, Element.FIRE));
        assertEquals("f2", s.loadout().get(Element.FIRE, 2));
        assertEquals(AssignResult.OK, LoadoutRules.assign(s, Element.FIRE, 2, "", true, Element.FIRE));
        assertEquals("", s.loadout().get(Element.FIRE, 2));
    }

    @Test
    void assignToTheActiveSlotMakesEquippedFollow() {
        BenderState s = fireBender("f1", "f2");
        LoadoutRules.fillDefaults(s, List.of("f1", "f2"), Element.FIRE);
        LoadoutRules.reconcile(s);
        assertEquals("f1", s.getEquipped());
        LoadoutRules.assign(s, Element.FIRE, s.loadout().activeSlot(), "f2", true, Element.FIRE);
        assertEquals("f2", s.getEquipped());
        assertEquals("f2", s.loadout().activeId(Element.FIRE));
    }

    @Test
    void customisedBarIsNotRefilled() {
        BenderState s = fireBender("f1", "f2");
        LoadoutRules.fillDefaults(s, List.of("f1", "f2"), Element.FIRE);
        LoadoutRules.assign(s, Element.FIRE, 1, "", true, Element.FIRE);
        LoadoutRules.fillDefaults(s, List.of("f1", "f2"), Element.FIRE);
        assertEquals("", s.loadout().get(Element.FIRE, 1));
    }

    @Test
    void equipThroughTheResolverPlacesTheFamily() {
        BenderState s = fireBender("f1", "f2", "f3");
        LoadoutRules.fillDefaults(s, List.of("f1", "f2", "f3"), Element.FIRE);
        assertTrue(s.equip("f3"));
        assertEquals(2, s.loadout().activeSlot()); // already slotted: that slot becomes active
        assertTrue(s.equip("f2"));
        assertEquals(1, s.loadout().activeSlot());
        s.loadout().clear(Element.FIRE, 1);
        s.loadout().setActiveSlot(1);
        assertTrue(s.equip("f2")); // not slotted: written into the active slot
        assertEquals("f2", s.loadout().get(Element.FIRE, 1));
        assertEquals("f2", s.getEquipped());
    }

    @Test
    void equipWithoutAResolverKeepsTheOldBehaviour() {
        BenderState.setElementResolver(null);
        BenderState s = fireBender("f1");
        assertTrue(s.equip("f1"));
        assertTrue(s.loadout().isDefault());
    }

    @Test
    void reconcilePlacesALegacyEquippedAbility() {
        BenderState s = fireBender("f1", "f2");
        s.restoreEquipped("f2"); // a save from before the bar
        LoadoutRules.reconcile(s);
        LoadoutRules.fillDefaults(s, List.of("f1", "f2"), Element.FIRE);
        assertEquals("f2", s.loadout().activeId(Element.FIRE));
        assertEquals("f2", s.getEquipped());
        assertEquals("f1", s.loadout().get(Element.FIRE, 1));
    }

    @Test
    void setBarElementForTheAvatar() {
        BenderState s = avatar();
        LoadoutRules.fillDefaults(s, List.of("f1", "f2"), Element.FIRE);
        LoadoutRules.fillDefaults(s, List.of("w1"), Element.WATER);
        LoadoutRules.reconcile(s);
        assertTrue(LoadoutRules.setBarElement(s, Element.WATER));
        assertEquals(Element.WATER, s.effectiveBarElement());
        assertEquals("w1", s.getEquipped());
        assertFalse(LoadoutRules.setBarElement(s, Element.EARTH));
        assertEquals(Element.WATER, s.loadout().barElement());
        assertEquals(SelectResult.OK, LoadoutRules.select(s, 0, false));
    }

    @Test
    void forgettingTheElementClearsTheLoadout() {
        BenderState s = fireBender("f1");
        LoadoutRules.fillDefaults(s, List.of("f1"), Element.FIRE);
        s.forceElement(Element.NONE);
        assertTrue(s.loadout().isDefault());
    }

    private static BenderState arranged() {
        BenderState s = fireBender("f1", "f2", "f3");
        LoadoutRules.fillDefaults(s, List.of("f1", "f2", "f3"), Element.FIRE);
        LoadoutRules.reconcile(s);
        return s;
    }

    /** The same steps as BenderCapability.prepareLoadout. */
    private static void prepare(BenderState s) {
        LoadoutRules.reconcile(s);
        LoadoutRules.fillDefaults(s, List.of("f1", "f2", "f3"), Element.FIRE);
        LoadoutRules.reconcile(s);
    }

    @Test
    void clearingTheActiveSlotSticksThroughASync() {
        BenderState s = arranged();
        assertEquals("f1", s.getEquipped());
        assertEquals(AssignResult.OK, LoadoutRules.assign(s, Element.FIRE, 0, "", true, Element.FIRE));
        assertEquals("", s.getEquipped());
        prepare(s);
        assertEquals("", s.loadout().get(Element.FIRE, 0));
        assertEquals("", s.getEquipped());
    }

    @Test
    void overwritingTheActiveSlotEquipsTheNewFamily() {
        BenderState s = arranged();
        LoadoutRules.assign(s, Element.FIRE, 0, "f3", true, Element.FIRE);
        assertEquals("f3", s.getEquipped());
        prepare(s);
        assertEquals("f3", s.getEquipped());
    }

    @Test
    void reconcileDoesNotReplaceAnUnslottedEquippedOnACustomBar() {
        BenderState s = fireBender("f1", "f2", "f3", "f4", "f5", "f6");
        LoadoutRules.fillDefaults(s, List.of("f1", "f2", "f3", "f4", "f5", "f6"), Element.FIRE);
        LoadoutRules.reconcile(s);
        LoadoutRules.assign(s, Element.FIRE, 0, "", true, Element.FIRE); // custom now
        s.restoreEquipped("f6"); // learned, not slotted
        LoadoutRules.reconcile(s);
        assertEquals("", s.getEquipped());
        assertEquals(-1, s.loadout().indexOf(Element.FIRE, "f6"));
    }

    @Test
    void reconcileClearsAStaleEquippedAndFollowsTheActiveSlot() {
        BenderState s = arranged();
        s.restoreEquipped("ghost"); // unknown id
        LoadoutRules.reconcile(s);
        assertEquals("f1", s.getEquipped());
        s.restoreEquipped("w1"); // element not bent
        LoadoutRules.reconcile(s);
        assertEquals("f1", s.getEquipped());
    }

    @Test
    void barSwitchPicksFirstNonEmptySlotWhenTheActiveOneIsEmpty() {
        BenderState s = avatar();
        s.loadout().set(Element.WATER, 3, "w1");
        s.loadout().setActiveSlot(0);
        assertEquals(3, LoadoutRules.barSwitchSlot(s.loadout(), Element.WATER));
        assertTrue(LoadoutRules.setBarElement(s, Element.WATER));
        assertEquals(3, s.loadout().activeSlot());
        assertEquals("w1", s.getEquipped());
        prepare(s);
        assertEquals(Element.WATER, s.loadout().barElement());
        assertEquals("w1", s.getEquipped());
    }

    @Test
    void barSwitchToAnEntirelyEmptyBarStillSwitchesAndClearsEquipped() {
        BenderState s = avatar();
        LoadoutRules.fillDefaults(s, List.of("f1", "f2"), Element.FIRE);
        LoadoutRules.reconcile(s);
        assertEquals(-1, LoadoutRules.barSwitchSlot(s.loadout(), Element.WATER));
        assertTrue(LoadoutRules.setBarElement(s, Element.WATER));
        assertEquals("", s.getEquipped());
        LoadoutRules.reconcile(s);
        assertEquals(Element.WATER, s.loadout().barElement());
        assertEquals("", s.getEquipped());
    }

    @Test
    void assignThatChangesEquippedIsRefusedWhileCharging() {
        BenderState s = arranged();
        assertEquals(AssignResult.CHARGING,
                LoadoutRules.assign(s, Element.FIRE, 0, "", true, Element.FIRE, true));
        assertEquals("f1", s.loadout().get(Element.FIRE, 0));
        assertEquals(AssignResult.OK,
                LoadoutRules.assign(s, Element.FIRE, 2, "f3", true, Element.FIRE, true));
    }

    @Test
    void assigningASlottedFamilySwapsAndEquippedFollowsTheActiveSlot() {
        BenderState s = arranged(); // f1 f2 f3, active 0, equipped f1
        assertEquals(AssignResult.OK, LoadoutRules.assign(s, Element.FIRE, 0, "f2", true, Element.FIRE));
        assertEquals("f2", s.loadout().get(Element.FIRE, 0));
        assertEquals("f1", s.loadout().get(Element.FIRE, 1));
        assertEquals("f3", s.loadout().get(Element.FIRE, 2));
        assertEquals("f2", s.getEquipped());
        // Move into an empty slot: the old slot becomes empty; the active slot (f2) is untouched.
        assertEquals(AssignResult.OK, LoadoutRules.assign(s, Element.FIRE, 4, "f1", true, Element.FIRE));
        assertEquals("", s.loadout().get(Element.FIRE, 1));
        assertEquals("f1", s.loadout().get(Element.FIRE, 4));
        assertEquals("f2", s.getEquipped());
    }

    @Test
    void swapWithTheActiveSlotAsSourceMovesEquippedToTheNewContent() {
        BenderState s = arranged(); // active 0 = f1
        assertEquals(AssignResult.OK, LoadoutRules.assign(s, Element.FIRE, 3, "f1", true, Element.FIRE));
        assertEquals("", s.loadout().get(Element.FIRE, 0));
        assertEquals("", s.getEquipped());
        assertEquals("f1", s.loadout().get(Element.FIRE, 3));
    }

    @Test
    void swapInvolvingTheActiveSlotIsRefusedWhileCharging() {
        BenderState s = arranged();
        assertEquals(AssignResult.CHARGING, LoadoutRules.assign(s, Element.FIRE, 1, "f1", true, Element.FIRE, true));
        assertEquals(AssignResult.CHARGING, LoadoutRules.assign(s, Element.FIRE, 0, "f2", true, Element.FIRE, true));
        assertEquals("f1", s.loadout().get(Element.FIRE, 0));
        assertEquals(AssignResult.OK, LoadoutRules.assign(s, Element.FIRE, 2, "f2", true, Element.FIRE, true));
        assertEquals("f3", s.loadout().get(Element.FIRE, 1));
        assertEquals("f1", s.getEquipped());
    }
}
