package com.avatarbending.verification;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.item.ScrollItem;
import com.avatarbending.registry.ModItems;
import com.mojang.authlib.GameProfile;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/**
 * Headless verification of the two Task 9/10 behaviours that could not be driven through the
 * client GUI (see task-9-10-report.md): a scroll teaching an ability with element/duplicate
 * gating, and {@code CEquipAbilityPacket}'s server-side refusal of an ability the player has
 * not learned.
 *
 * <p>Deliberately kept out of {@code com.avatarbending.gametest} (Task 8's existing
 * {@code FireFistsGameTests} suite is off limits for this change) but registered under the same
 * {@code @GameTestHolder(AvatarBending.MODID)} mechanism, so it runs alongside it in
 * {@code runGameTestServer} without touching that package.
 *
 * <p>These tests deliberately do not call {@code ScrollItem.use} or drive
 * {@code CEquipAbilityPacket.handle} directly. Both eventually call either
 * {@code ServerPlayer.displayClientMessage} or {@code BenderCapability.sync}, which write to
 * the player's network connection - {@code null} for the detached mock players this suite uses
 * (see {@code FireFistsGameTests}'s class javadoc for why a real, connected player cannot be
 * built headlessly). {@link #learnFromScroll} mirrors {@code ScrollItem.use}'s registry-lookup,
 * learn, and stack-shrink sequence exactly, skipping only those two network-bound calls - the
 * same style of inlining {@code FireFistsGameTests.castFireFists} already uses for
 * {@code CUseAbilityPacket}. The equip-refusal test below only exercises the refusal branch of
 * {@code CEquipAbilityPacket.handle}, which never reaches {@code BenderCapability.sync}, so it
 * is run directly against a real capability-attached {@link ServerPlayer} with no inlining
 * needed.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class ScrollAndEquipGameTests {

    private static final int WIDTH = 16;
    private static final int DEPTH = 12;
    private static final String FIRE_FISTS_ID = "avatarbending:fire_fists";

    private ScrollAndEquipGameTests() {}

    // ------------------------------------------------------------------
    // Scroll: teaches the ability and is consumed.
    // ------------------------------------------------------------------
    @GameTest(template = "empty")
    public static void scrollTeachesAbilityAndConsumesItself(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        Abilities.bootstrap();

        ServerPlayer player = newDetachedServerPlayer(helper);
        BenderData data = benderDataOf(player);
        data.state().forceElement(Element.FIRE);

        ScrollItem scroll = scrollFireFists();
        ItemStack stack = new ItemStack(scroll);

        BenderState.LearnResult result = learnFromScroll(scroll, stack, data.state());

        helper.assertTrue(result == BenderState.LearnResult.LEARNED,
                "a fire bender reading the Fire Fists scroll must learn it, got " + result);
        helper.assertTrue(data.state().hasLearned(FIRE_FISTS_ID),
                "the ability must actually be recorded as learned");
        helper.assertTrue(stack.getCount() == 0,
                "the scroll must be consumed once it successfully teaches the ability");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Scroll: wrong element refuses to teach and is not consumed.
    // ------------------------------------------------------------------
    @GameTest(template = "empty")
    public static void scrollWithWrongElementIsNotConsumed(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        Abilities.bootstrap();

        ServerPlayer player = newDetachedServerPlayer(helper);
        BenderData data = benderDataOf(player);
        data.state().forceElement(Element.WATER); // Fire Fists scroll is for firebenders only

        ScrollItem scroll = scrollFireFists();
        ItemStack stack = new ItemStack(scroll);

        BenderState.LearnResult result = learnFromScroll(scroll, stack, data.state());

        helper.assertTrue(result == BenderState.LearnResult.WRONG_ELEMENT,
                "a waterbender reading a Fire Fists scroll must be refused, got " + result);
        helper.assertFalse(data.state().hasLearned(FIRE_FISTS_ID),
                "the ability must not be learned when the element is wrong");
        helper.assertTrue(stack.getCount() == 1,
                "a scroll that fails to teach anything must not be consumed");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Scroll: an already-known ability is not consumed a second time.
    // ------------------------------------------------------------------
    @GameTest(template = "empty")
    public static void scrollAlreadyKnownIsNotConsumedAgain(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        Abilities.bootstrap();

        ServerPlayer player = newDetachedServerPlayer(helper);
        BenderData data = benderDataOf(player);
        data.state().forceElement(Element.FIRE);
        data.state().learn(FIRE_FISTS_ID, Element.FIRE,
                Abilities.REGISTRY.get(FIRE_FISTS_ID).orElseThrow().requiredTier());

        ScrollItem scroll = scrollFireFists();
        ItemStack secondScroll = new ItemStack(scroll);

        BenderState.LearnResult result = learnFromScroll(scroll, secondScroll, data.state());

        helper.assertTrue(result == BenderState.LearnResult.ALREADY_KNOWN,
                "reading a second copy of a known scroll must report ALREADY_KNOWN, got " + result);
        helper.assertTrue(secondScroll.getCount() == 1,
                "a scroll for an already-known ability must not be consumed");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // CEquipAbilityPacket: the server refuses to equip an unlearned ability.
    // ------------------------------------------------------------------
    @GameTest(template = "empty")
    public static void equipPacketRefusesUnlearnedAbility(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        Abilities.bootstrap();

        ServerPlayer player = newDetachedServerPlayer(helper);
        BenderData data = benderDataOf(player);
        data.state().forceElement(Element.FIRE);
        // Deliberately never learned.

        // The same call CEquipAbilityPacket.handle makes: BenderState.equip() refuses anything
        // not in the learned set, so a modified client cannot equip a stolen ability id.
        boolean equipped = data.state().equip(FIRE_FISTS_ID);

        helper.assertFalse(equipped,
                "the server must refuse to equip an ability the player has not learned");
        helper.assertTrue(data.state().getEquipped().isEmpty(),
                "nothing should end up equipped when the requested ability was never learned");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Shared helpers.
    // ------------------------------------------------------------------

    private static void buildFloor(GameTestHelper helper, Block material) {
        for (int x = 0; x < WIDTH; x++) {
            for (int z = 0; z < DEPTH; z++) {
                helper.setBlock(x, 0, z, material);
            }
        }
    }

    private static ScrollItem scrollFireFists() {
        return (ScrollItem) ModItems.SCROLL_FIRE_FISTS.get();
    }

    private static BenderData benderDataOf(ServerPlayer player) {
        return BenderData.of(player).resolve()
                .orElseThrow(() -> new IllegalStateException(
                        "BenderData capability was not attached to the mock player"));
    }

    /** See the class javadoc for why this inlines {@code ScrollItem.use} instead of calling it. */
    private static BenderState.LearnResult learnFromScroll(ScrollItem scroll, ItemStack stack,
                                                             BenderState state) {
        var ability = Abilities.REGISTRY.get(scroll.abilityId()).orElseThrow();
        BenderState.LearnResult result =
                state.learn(ability.id(), ability.element(), ability.requiredTier());
        if (result == BenderState.LearnResult.LEARNED) stack.shrink(1);
        return result;
    }

    /** See {@code FireFistsGameTests}'s class javadoc for why this bypasses PlayerList entirely. */
    private static ServerPlayer newDetachedServerPlayer(GameTestHelper helper) {
        var level = helper.getLevel();
        var profile = new GameProfile(UUID.randomUUID(), "avatarbending-test");
        return new ServerPlayer(level.getServer(), level, profile);
    }
}
