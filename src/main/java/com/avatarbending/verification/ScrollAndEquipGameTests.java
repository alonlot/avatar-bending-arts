package com.avatarbending.verification;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.gametest.AbilityGameTestSupport;
import com.avatarbending.item.ScrollItem;
import com.avatarbending.network.CEquipAbilityPacket;
import com.avatarbending.registry.ModItems;
import com.mojang.authlib.GameProfile;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static com.avatarbending.gametest.AbilityGameTestSupport.FIRE_FISTS_ID;
import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.AbilityGameTestSupport.fakeContext;
import static com.avatarbending.gametest.AbilityGameTestSupport.newNetworkedServerPlayer;

/**
 * Headless verification of the two Task 9/10 behaviours that could not be driven through the
 * client GUI (see task-9-10-report.md): a scroll teaching an ability with element/duplicate
 * gating, and {@code CEquipAbilityPacket}'s server-side refusal of an ability the player has
 * not learned.
 *
 * <p>Kept in {@code com.avatarbending.verification} but registered under the same
 * {@code @GameTestHolder(AvatarBending.MODID)} mechanism, so it runs alongside the
 * {@code gametest} package in {@code runGameTestServer}. Its floor, networked-player and
 * fake-context helpers are the shared ones in {@link AbilityGameTestSupport}.
 *
 * <p><b>Coverage, precisely:</b> every test below calls the real production entry point -
 * {@link ScrollItem#use} or {@link CEquipAbilityPacket#handle} - directly; none of them inline a
 * copy of that logic. That needs a player whose {@code ServerPlayer.connection} is non-null
 * ({@code displayClientMessage} in {@code ScrollItem} and {@code BenderCapability.sync} in both
 * write to it), i.e. {@link AbilityGameTestSupport#newNetworkedServerPlayer}: a real but
 * never-network-activated {@code Connection}, which silently queues and drops packets. See that
 * class for why {@code PlayerList#placeNewPlayer} is avoided and how the real
 * {@code NetworkEvent.Context} for {@code CEquipAbilityPacket#handle} is built.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class ScrollAndEquipGameTests {

    private ScrollAndEquipGameTests() {}

    // ------------------------------------------------------------------
    // Scroll: teaches the ability and is consumed.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "scrollandequip")
    public static void scrollTeachesAbilityAndConsumesItself(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        Abilities.bootstrap();

        ServerPlayer player = newNetworkedServerPlayer(helper);
        BenderData data = benderDataOf(player);
        data.state().forceElement(Element.FIRE);

        ItemStack stack = new ItemStack(scrollFireFists());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);

        scrollFireFists().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);

        helper.assertTrue(data.state().hasLearned(FIRE_FISTS_ID),
                "a fire bender using the Fire Fists scroll must actually learn it");
        helper.assertTrue(stack.getCount() == 0,
                "the scroll must be consumed once it successfully teaches the ability");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Scroll: wrong element refuses to teach and is not consumed.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "scrollandequip")
    public static void scrollWithWrongElementIsNotConsumed(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        Abilities.bootstrap();

        ServerPlayer player = newNetworkedServerPlayer(helper);
        BenderData data = benderDataOf(player);
        data.state().forceElement(Element.WATER); // Fire Fists scroll is for firebenders only

        ItemStack stack = new ItemStack(scrollFireFists());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);

        scrollFireFists().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);

        helper.assertFalse(data.state().hasLearned(FIRE_FISTS_ID),
                "the ability must not be learned when the element is wrong");
        helper.assertTrue(stack.getCount() == 1,
                "a scroll that fails to teach anything must not be consumed");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Scroll: an already-known ability is not consumed a second time.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "scrollandequip")
    public static void scrollAlreadyKnownIsNotConsumedAgain(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        Abilities.bootstrap();

        ServerPlayer player = newNetworkedServerPlayer(helper);
        BenderData data = benderDataOf(player);
        data.state().forceElement(Element.FIRE);
        data.state().learn(FIRE_FISTS_ID, Element.FIRE,
                Abilities.REGISTRY.get(FIRE_FISTS_ID).orElseThrow().requiredTier());

        ItemStack secondScroll = new ItemStack(scrollFireFists());
        player.setItemInHand(InteractionHand.MAIN_HAND, secondScroll);

        scrollFireFists().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);

        helper.assertTrue(secondScroll.getCount() == 1,
                "a scroll for an already-known ability must not be consumed");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Scroll: an ability id that is not registered in this build (since the Plan 1D merge every
    // fire scroll's ability IS registered, so this aims a real scroll at a clearly fake id) fails
    // loudly: it tells the player, refuses, and keeps the scroll.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "scrollandequip")
    public static void scrollOfAnUnregisteredAbilityTellsThePlayerAndIsNotConsumed(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        Abilities.bootstrap();
        helper.assertTrue(Abilities.REGISTRY.get("avatarbending:no_such_ability_for_this_test").isEmpty(),
                "setup: the fake ability id must be unregistered");

        var level = helper.getLevel();
        List<Component> actionBar = new ArrayList<>();
        ServerPlayer player = new ServerPlayer(level.getServer(), level,
                new GameProfile(UUID.randomUUID(), "avatarbending-test")) {
            @Override
            public void displayClientMessage(Component message, boolean actionBarMessage) {
                if (actionBarMessage) actionBar.add(message);
            }
        };
        new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), player);
        benderDataOf(player).state().forceElement(Element.FIRE);

        // An Item cannot be constructed once the registries are frozen (intrusive holder), so
        // aim a REAL registered scroll at an unregistered ability id for the duration of the call.
        ScrollItem inert = scrollFireFists();
        String realId = inert.abilityId();
        ItemStack stack = new ItemStack(inert);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        InteractionResultHolder<ItemStack> result;
        try {
            setAbilityId(inert, "avatarbending:no_such_ability_for_this_test");
            result = inert.use(level, player, InteractionHand.MAIN_HAND);
        } finally {
            setAbilityId(inert, realId);
        }

        helper.assertTrue(result.getResult() == InteractionResult.FAIL, "an inert scroll must fail, got " + result.getResult());
        helper.assertTrue(stack.getCount() == 1, "an inert scroll must not be consumed");
        helper.assertTrue(actionBar.size() == 1
                        && actionBar.get(0).getContents() instanceof TranslatableContents tc
                        && tc.getKey().equals("message.avatarbending.scroll_inert"),
                "an inert scroll must say so on the action bar, sent " + actionBar);
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // CEquipAbilityPacket: the server refuses to equip an unlearned ability.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "scrollandequip")
    public static void equipPacketRefusesUnlearnedAbility(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        Abilities.bootstrap();

        ServerPlayer player = newNetworkedServerPlayer(helper);
        BenderData data = benderDataOf(player);
        data.state().forceElement(Element.FIRE);
        // Deliberately never learned.

        CEquipAbilityPacket.handle(new CEquipAbilityPacket(FIRE_FISTS_ID), fakeContext(player));

        helper.assertTrue(data.state().getEquipped().isEmpty(),
                "the server must refuse to equip an ability the player has not learned, "
                        + "through the real packet handler");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // CEquipAbilityPacket: the server equips an ability the player actually learned.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "scrollandequip")
    public static void equipPacketEquipsLearnedAbility(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        Abilities.bootstrap();

        ServerPlayer player = newNetworkedServerPlayer(helper);
        BenderData data = benderDataOf(player);
        data.state().forceElement(Element.FIRE);
        data.state().learn(FIRE_FISTS_ID, Element.FIRE,
                Abilities.REGISTRY.get(FIRE_FISTS_ID).orElseThrow().requiredTier());
        // learn() auto-equips the first ability learned; explicitly clear that so the
        // assertion below can only pass because the packet handler itself equipped it.
        data.state().restoreEquipped(null);

        CEquipAbilityPacket.handle(new CEquipAbilityPacket(FIRE_FISTS_ID), fakeContext(player));

        helper.assertTrue(FIRE_FISTS_ID.equals(data.state().getEquipped()),
                "the server must equip an ability the player has actually learned, "
                        + "through the real packet handler");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // CEquipAbilityPacket: only family ROOTS are equippable (Plan 1D amendment 4). No real
    // variant is registered yet (and fake abilities must not be), so this uses an id that is in
    // the learned set - as a legacy/forged save could leave it - but is not a registered family
    // root. Without the packet's isFamilyRoot check, equip() would accept it, because equip()
    // only asks "is it learned?".
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "scrollandequip")
    public static void equipPacketRefusesANonRootIdEvenIfItIsInTheLearnedSet(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        Abilities.bootstrap();

        ServerPlayer player = newNetworkedServerPlayer(helper);
        BenderData data = benderDataOf(player);
        data.state().forceElement(Element.FIRE);
        String notARoot = "avatarbending:fire_fists_variant";
        data.state().restoreLearned(java.util.Set.of(FIRE_FISTS_ID, notARoot));
        data.state().restoreEquipped(FIRE_FISTS_ID);

        CEquipAbilityPacket.handle(new CEquipAbilityPacket(notARoot), fakeContext(player));

        helper.assertTrue(FIRE_FISTS_ID.equals(data.state().getEquipped()),
                "the server must refuse to equip an id that is not a registered family root, "
                        + "even when it is in the learned set (equipped is now '"
                        + data.state().getEquipped() + "')");
        helper.succeed();
    }

    private static void setAbilityId(ScrollItem scroll, String id) {
        try {
            var field = ScrollItem.class.getDeclaredField("abilityId");
            field.setAccessible(true);
            field.set(scroll, id);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("could not retarget the scroll under test", e);
        }
    }

    // ------------------------------------------------------------------
    // Shared helpers (floor, networked player, fake NetworkEvent.Context) live in
    // AbilityGameTestSupport.
    // ------------------------------------------------------------------

    private static ScrollItem scrollFireFists() {
        return (ScrollItem) ModItems.SCROLL_FIRE_FISTS.get();
    }

    private static BenderData benderDataOf(ServerPlayer player) {
        return BenderData.of(player).resolve()
                .orElseThrow(() -> new IllegalStateException(
                        "BenderData capability was not attached to the mock player"));
    }
}
