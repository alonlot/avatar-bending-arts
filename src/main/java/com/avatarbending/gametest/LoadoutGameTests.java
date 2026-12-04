package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.LoadoutRules;
import com.avatarbending.network.CAssignSlotPacket;
import com.avatarbending.network.CSelectSlotPacket;
import com.avatarbending.network.CSetBarElementPacket;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.LinkedHashSet;
import java.util.List;

import static com.avatarbending.gametest.AbilityGameTestSupport.newNetworkedServerPlayer;

/**
 * The ability bar through the real server entry points (CSelectSlotPacket.select,
 * CAssignSlotPacket.assign) with a networked test player. No test depends on terrain: nothing
 * here touches blocks.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class LoadoutGameTests {

    private LoadoutGameTests() {}

    private static List<String> fireRoots() {
        return Abilities.REGISTRY.familyRoots(Element.FIRE).stream().map(a -> a.id()).toList();
    }

    /** A fire bender who knows the first two fire roots, bar defaulted and settled (as a sync would). */
    private static ServerPlayer bender(GameTestHelper helper) {
        ServerPlayer player = newNetworkedServerPlayer(helper);
        BenderState state = state(player);
        state.forceElement(Element.FIRE);
        List<String> roots = fireRoots();
        state.restoreLearned(new LinkedHashSet<>(roots.subList(0, 2)));
        state.restoreEquipped(roots.get(0));
        BenderCapability.sync(player); // settles the bar
        return player;
    }

    private static BenderState state(ServerPlayer p) {
        return BenderData.of(p).resolve().orElseThrow().state();
    }

    @GameTest(template = "empty", batch = "loadout")
    public static void selectEquipsTheSlotsAbility(GameTestHelper helper) {
        ServerPlayer player = bender(helper);
        BenderState state = state(player);
        List<String> roots = fireRoots();
        helper.assertTrue(roots.get(0).equals(state.loadout().get(Element.FIRE, 0)), "slot 0 holds the first learned root");
        helper.assertTrue(roots.get(1).equals(state.loadout().get(Element.FIRE, 1)), "slot 1 holds the second learned root");
        var result = CSelectSlotPacket.select(player, 1, 5);
        helper.assertTrue(result == LoadoutRules.SelectResult.OK, "select must be accepted, was " + result);
        helper.assertTrue(roots.get(1).equals(state.getEquipped()), "equipped follows the selected slot");
        helper.assertTrue(state.loadout().activeSlot() == 1, "active slot is 1");
        helper.assertTrue(state.loadout().ackSeq() == 5, "ack carries the sequence");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "loadout")
    public static void selectIsRefusedWhileAChargeIsStamped(GameTestHelper helper) {
        ServerPlayer player = bender(helper);
        BenderState state = state(player);
        String before = state.getEquipped();
        state.stampChargeStart(before, 0);
        var result = CSelectSlotPacket.select(player, 1, 3);
        helper.assertTrue(result == LoadoutRules.SelectResult.CHARGING, "select must be refused while charging, was " + result);
        helper.assertTrue(before.equals(state.getEquipped()), "equipped must not change");
        helper.assertTrue(state.loadout().activeSlot() == 0, "active slot must not change");
        helper.assertTrue(state.loadout().ackSeq() == 3, "a refusal still acknowledges the sequence");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "loadout")
    public static void assigningAnUnlearnedFamilyIsRefused(GameTestHelper helper) {
        ServerPlayer player = bender(helper);
        BenderState state = state(player);
        String unlearned = fireRoots().get(2);
        var result = CAssignSlotPacket.assign(player, "fire", 4, unlearned);
        helper.assertTrue(result == LoadoutRules.AssignResult.NOT_LEARNED, "expected NOT_LEARNED, was " + result);
        helper.assertTrue(state.loadout().get(Element.FIRE, 4).isEmpty(), "slot 4 stays empty");
        var ok = CAssignSlotPacket.assign(player, "fire", 4, fireRoots().get(0));
        helper.assertTrue(ok == LoadoutRules.AssignResult.OK, "a learned root is accepted, was " + ok);
        helper.assertTrue(state.loadout().get(Element.FIRE, 0).isEmpty(), "the root moved out of slot 0");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "loadout")
    public static void assigningASlottedFamilyOntoAnotherSlotSwaps(GameTestHelper helper) {
        ServerPlayer player = bender(helper);
        BenderState state = state(player);
        List<String> roots = fireRoots();
        var r = CAssignSlotPacket.assign(player, "fire", 0, roots.get(1));
        helper.assertTrue(r == LoadoutRules.AssignResult.OK, "swap accepted, was " + r);
        helper.assertTrue(roots.get(1).equals(state.loadout().get(Element.FIRE, 0)), "slot 0 holds the dropped family");
        helper.assertTrue(roots.get(0).equals(state.loadout().get(Element.FIRE, 1)), "slot 1 holds the old slot 0 content");
        helper.assertTrue(roots.get(1).equals(state.getEquipped()), "equipped follows the active slot, was " + state.getEquipped());
        var e = CAssignSlotPacket.assign(player, "fire", 3, roots.get(0));
        helper.assertTrue(e == LoadoutRules.AssignResult.OK, "move into empty slot accepted");
        helper.assertTrue(state.loadout().get(Element.FIRE, 1).isEmpty(), "the old slot is now empty");
        helper.assertTrue(roots.get(0).equals(state.loadout().get(Element.FIRE, 3)), "slot 3 holds it");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "loadout")
    public static void selectLeavesCooldownsUntouched(GameTestHelper helper) {
        ServerPlayer player = bender(helper);
        BenderState state = state(player);
        List<String> roots = fireRoots();
        state.cooldowns().set(roots.get(0), 77);
        state.cooldowns().set(roots.get(1), 33);
        CSelectSlotPacket.select(player, 1, 1);
        CSelectSlotPacket.select(player, 0, 2);
        helper.assertTrue(state.cooldowns().remaining(roots.get(0)) == 77, "cooldown of the first family unchanged");
        helper.assertTrue(state.cooldowns().remaining(roots.get(1)) == 33, "cooldown of the second family unchanged");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "loadout")
    public static void theLoadoutSurvivesNbt(GameTestHelper helper) {
        ServerPlayer player = bender(helper);
        BenderState state = state(player);
        CSelectSlotPacket.select(player, 1, 4);
        BenderData data = BenderData.of(player).resolve().orElseThrow();
        CompoundTag tag = data.serializeNBT();
        state.loadout().reset();
        state.restoreEquipped("");
        data.deserializeNBT(tag);
        List<String> roots = fireRoots();
        helper.assertTrue(roots.get(0).equals(state.loadout().get(Element.FIRE, 0)), "slot 0 restored");
        helper.assertTrue(roots.get(1).equals(state.loadout().get(Element.FIRE, 1)), "slot 1 restored");
        helper.assertTrue(state.loadout().activeSlot() == 1, "active slot restored");
        helper.assertTrue(state.loadout().ackSeq() == 4, "ack restored");
        helper.assertTrue(roots.get(1).equals(state.getEquipped()), "equipped restored");
        helper.succeed();
    }

    /** An Avatar who bends fire and water, each with a learned root, bar on fire. */
    private static ServerPlayer avatar(GameTestHelper helper) {
        ServerPlayer player = newNetworkedServerPlayer(helper);
        BenderState state = state(player);
        state.forceElement(Element.FIRE);
        state.avatar().setAvatar(true);
        state.avatar().openElement(Element.WATER);
        List<String> fire = fireRoots();
        List<String> water = Abilities.REGISTRY.familyRoots(Element.WATER).stream().map(a -> a.id()).toList();
        state.restoreLearned(new LinkedHashSet<>(List.of(fire.get(0), water.get(0))));
        state.restoreEquipped(fire.get(0));
        BenderCapability.sync(player);
        return player;
    }

    @GameTest(template = "empty", batch = "loadout")
    public static void switchingTheBarElementEquipsItsActiveSlotAndAcks(GameTestHelper helper) {
        ServerPlayer player = avatar(helper);
        BenderState state = state(player);
        String water = Abilities.REGISTRY.familyRoots(Element.WATER).get(0).id();
        helper.assertTrue(state.loadout().activeId(Element.WATER).equals(water), "water bar holds the learned root in the active slot");
        boolean ok = CSetBarElementPacket.setBar(player, "water", 9);
        helper.assertTrue(ok, "the switch must be accepted");
        helper.assertTrue(state.loadout().barElement() == Element.WATER, "bar element is water");
        helper.assertTrue(water.equals(state.getEquipped()), "equipped is the water slot's family");
        helper.assertTrue(state.loadout().ackSeq() == 9, "ack carries the sequence");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "loadout")
    public static void switchingTheBarElementIsRefusedWhileCharging(GameTestHelper helper) {
        ServerPlayer player = avatar(helper);
        BenderState state = state(player);
        String before = state.getEquipped();
        state.stampChargeStart(before, 0);
        boolean ok = CSetBarElementPacket.setBar(player, "water", 4);
        helper.assertTrue(!ok, "refused while charging");
        helper.assertTrue(before.equals(state.getEquipped()), "equipped unchanged");
        helper.assertTrue(state.loadout().barElement() != Element.WATER, "bar element unchanged");
        helper.assertTrue(state.loadout().ackSeq() == 4, "a refusal still acknowledges");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "loadout")
    public static void clearingTheActiveSlotSticksThroughSync(GameTestHelper helper) {
        ServerPlayer player = bender(helper);
        BenderState state = state(player);
        var result = CAssignSlotPacket.assign(player, "fire", 0, "");
        helper.assertTrue(result == LoadoutRules.AssignResult.OK, "clear accepted, was " + result);
        BenderCapability.sync(player);
        BenderCapability.sync(player);
        helper.assertTrue(state.loadout().get(Element.FIRE, 0).isEmpty(), "slot 0 stays empty");
        helper.assertTrue(state.getEquipped().isEmpty(), "equipped stays empty, was " + state.getEquipped());
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "loadout")
    public static void equipIsRefusedWhileCharging(GameTestHelper helper) {
        ServerPlayer player = bender(helper);
        BenderState state = state(player);
        String before = state.getEquipped();
        state.stampChargeStart(before, 0);
        boolean ok = com.avatarbending.network.CEquipAbilityPacket.equip(player, fireRoots().get(1));
        helper.assertTrue(!ok, "equip refused while charging");
        helper.assertTrue(before.equals(state.getEquipped()), "equipped unchanged");
        var r = CAssignSlotPacket.assign(player, "fire", 0, "");
        helper.assertTrue(r == LoadoutRules.AssignResult.CHARGING, "assign of the active slot refused, was " + r);
        helper.assertTrue(!state.loadout().get(Element.FIRE, 0).isEmpty(), "slot 0 untouched");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "loadout")
    public static void switchingToABarWhoseActiveSlotIsEmptyUsesItsFirstFilledSlot(GameTestHelper helper) {
        ServerPlayer player = avatar(helper);
        BenderState state = state(player);
        String water = Abilities.REGISTRY.familyRoots(Element.WATER).get(0).id();
        state.loadout().clear(Element.WATER, 0);
        state.loadout().set(Element.WATER, 2, water);
        boolean ok = CSetBarElementPacket.setBar(player, "water", 2);
        helper.assertTrue(ok, "switch accepted");
        helper.assertTrue(state.loadout().barElement() == Element.WATER, "bar is water after sync");
        helper.assertTrue(state.loadout().activeSlot() == 2, "active slot is the first filled one");
        helper.assertTrue(water.equals(state.getEquipped()), "equipped is the water family");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "loadout")
    public static void switchingToAnEmptyBarClearsEquippedAndSticks(GameTestHelper helper) {
        ServerPlayer player = avatar(helper);
        BenderState state = state(player);
        for (int i = 0; i < 5; i++) state.loadout().clear(Element.WATER, i);
        state.loadout().markCustom(Element.WATER);
        boolean ok = CSetBarElementPacket.setBar(player, "water", 3);
        helper.assertTrue(ok, "switch accepted");
        BenderCapability.sync(player);
        helper.assertTrue(state.loadout().barElement() == Element.WATER, "bar stays water");
        helper.assertTrue(state.getEquipped().isEmpty(), "equipped is empty");
        helper.succeed();
    }
}
