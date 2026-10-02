package com.avatarbending.verification;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.item.ScrollItem;
import com.avatarbending.network.CEquipAbilityPacket;
import com.avatarbending.registry.ModItems;
import com.mojang.authlib.GameProfile;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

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
 * <p><b>Coverage, precisely:</b> every test below calls the real production entry point -
 * {@link ScrollItem#use} or {@link CEquipAbilityPacket#handle} - directly; none of them inline a
 * copy of that logic. That is only possible because {@link #newNetworkedServerPlayer} gives the
 * mock player a real (but never network-activated) {@link Connection}: both production paths
 * write to {@code ServerPlayer.connection} ({@code displayClientMessage} in {@code ScrollItem},
 * {@code BenderCapability.sync} in both), which is {@code null} on a bare detached player (see
 * {@code FireFistsGameTests}'s class javadoc) and would NPE. A {@code Connection} with no Netty
 * channel attached is never "connected" ({@code Connection#isConnected} checks
 * {@code channel != null}), so every packet sent through it is silently queued and dropped
 * instead of touching a real socket - safe for a test, and exactly the mechanism vanilla itself
 * uses to queue packets sent before a connection finishes handshaking. This is different from -
 * and does not hit - the crash {@code FireFistsGameTests} describes for
 * {@code GameTestHelper#makeMockServerPlayerInLevel()}: that helper additionally routes through
 * {@code PlayerList#placeNewPlayer}, whose vanilla join sequence sends registry-sync and
 * player-list packets that call into Forge's channel-negotiation code and dereference the (here
 * absent) Netty channel directly. This class never calls {@code placeNewPlayer}; it wires the
 * player's {@code ServerGamePacketListenerImpl} directly, so that extra machinery never runs.
 *
 * <p>{@link CEquipAbilityPacket#handle} takes a {@code Supplier<NetworkEvent.Context>}.
 * {@code NetworkEvent.Context} has no public constructor, so {@link #fakeContext} builds a real
 * one via its package-private {@code (Connection, NetworkDirection, int)} constructor through
 * reflection, backed by the same {@code Connection} described above. Its {@code getSender()}
 * reads the connection's registered packet listener, and its {@code enqueueWork} runs the
 * runnable inline when already on the correct thread (true here, since GameTest bodies execute
 * on the server thread) - so this is a real {@code NetworkEvent.Context}, not a stub, and
 * {@code handle} runs unmodified.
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
    @GameTest(template = "empty")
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
    @GameTest(template = "empty")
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
    // Scroll: an ability that is not registered in this build (its element's abilities are not
    // merged) fails loudly: it tells the player, refuses, and keeps the scroll.
    // ------------------------------------------------------------------
    @GameTest(template = "empty")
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
    @GameTest(template = "empty")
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
    @GameTest(template = "empty")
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
    // Shared helpers.
    // ------------------------------------------------------------------

    private static void buildFloor(GameTestHelper helper, Block material) {
        for (int x = 0; x < WIDTH; x++) {
            for (int z = 0; z < DEPTH; z++) {
                helper.setBlock(x, 0, z, material);
            }
        }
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

    private static ScrollItem scrollFireFists() {
        return (ScrollItem) ModItems.SCROLL_FIRE_FISTS.get();
    }

    private static BenderData benderDataOf(ServerPlayer player) {
        return BenderData.of(player).resolve()
                .orElseThrow(() -> new IllegalStateException(
                        "BenderData capability was not attached to the mock player"));
    }

    /**
     * Builds a real {@link ServerPlayer} in the test level, the same way
     * {@code FireFistsGameTests#newDetachedServerPlayer} does (see that class's javadoc for why
     * {@code PlayerList#placeNewPlayer} is avoided), but additionally wires a real
     * {@link ServerGamePacketListenerImpl} backed by a channel-less {@link Connection} onto it.
     * That's enough for {@code ServerPlayer#connection} to be non-null and for packets sent
     * through it to be silently queued instead of NPEing, without running any of the vanilla
     * join sequence that crashes headlessly (see this class's javadoc).
     */
    private static ServerPlayer newNetworkedServerPlayer(GameTestHelper helper) {
        var level = helper.getLevel();
        var profile = new GameProfile(UUID.randomUUID(), "avatarbending-test");
        ServerPlayer player = new ServerPlayer(level.getServer(), level, profile);
        // The constructor wires itself onto both sides: it sets player.connection to itself
        // and calls connection.setListener(this), which is what lets a later
        // NetworkEvent.Context.getSender() (see fakeContext) find this player again.
        new ServerGamePacketListenerImpl(level.getServer(),
                new Connection(PacketFlow.SERVERBOUND), player);
        return player;
    }

    /**
     * A real {@code NetworkEvent.Context} for {@code player}, built via reflection since the
     * type has no public constructor (see this class's javadoc). {@code getSender()} resolves
     * through the connection's packet listener - set up by {@link #newNetworkedServerPlayer} -
     * so it returns {@code player} exactly as it would for a real client packet.
     */
    private static Supplier<NetworkEvent.Context> fakeContext(ServerPlayer player) {
        try {
            Constructor<NetworkEvent.Context> ctor = NetworkEvent.Context.class
                    .getDeclaredConstructor(Connection.class, NetworkDirection.class, int.class);
            ctor.setAccessible(true);
            NetworkEvent.Context context = ctor.newInstance(
                    player.connection.connection, NetworkDirection.PLAY_TO_SERVER, 0);
            return () -> context;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(
                    "could not build a NetworkEvent.Context for the test player", e);
        }
    }
}
