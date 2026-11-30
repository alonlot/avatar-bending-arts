package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.AwakeningVigil;
import com.avatarbending.registry.EarthBlocks;
import com.avatarbending.world.earth.EarthAwakening;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * The earth awakening trial (P-20) through the real {@link EarthAwakening#tickPlayer} -- the exact
 * method the PlayerTickEvent handler calls -- against a real ServerPlayer on a real stone. A
 * detached test player is not ticked by the server, so each call below is one server tick. The
 * first call only records the player's position (there is nothing to compare "still" against),
 * so awakening lands on call REQUIRED_TICKS + 1.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthAwakeningGameTests {

    private EarthAwakeningGameTests() {}

    @GameTest(template = "empty", batch = "earth_world_awakening")
    public static void barefootStillNonBenderAwakensAfterTenSeconds(GameTestHelper helper) {
        ServerPlayer player = standOnStone(helper, Element.NONE);
        BenderState state = EarthWorldTestSupport.data(player).state();
        for (int i = 0; i < AwakeningVigil.REQUIRED_TICKS; i++) EarthAwakening.tickPlayer(player);
        helper.assertTrue(state.getElement() == Element.NONE,
                "must not awaken one tick early (the first tick only records the position)");
        AwakeningVigil.Outcome last = EarthAwakening.tickPlayer(player);
        helper.assertTrue(last == AwakeningVigil.Outcome.AWAKENED, "expected AWAKENED, got " + last);
        helper.assertTrue(state.getElement() == Element.EARTH, "the stone must awaken an earthbender");
        helper.assertTrue(state.getTier() == MasteryTier.NOVICE, "a new earthbender starts at Novice");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_world_awakening")
    public static void bootsPreventAwakening(GameTestHelper helper) {
        ServerPlayer player = standOnStone(helper, Element.NONE);
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
        for (int i = 0; i < 3 * AwakeningVigil.REQUIRED_TICKS; i++) EarthAwakening.tickPlayer(player);
        helper.assertTrue(EarthWorldTestSupport.data(player).state().getElement() == Element.NONE,
                "the earth must be felt barefoot: boots never awaken");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_world_awakening")
    public static void movingRestartsTheVigil(GameTestHelper helper) {
        ServerPlayer player = standOnStone(helper, Element.NONE);
        BenderState state = EarthWorldTestSupport.data(player).state();
        for (int i = 0; i < 150; i++) EarthAwakening.tickPlayer(player);
        player.moveTo(player.getX() + 0.3D, player.getY(), player.getZ());      // still on the stone
        EarthAwakening.tickPlayer(player);                                       // this tick moved
        for (int i = 0; i < AwakeningVigil.REQUIRED_TICKS - 1; i++) EarthAwakening.tickPlayer(player);
        helper.assertTrue(state.getElement() == Element.NONE,
                "moving must restart the ten seconds (without the reset this would have awakened at 201)");
        EarthAwakening.tickPlayer(player);
        helper.assertTrue(state.getElement() == Element.EARTH, "a full still vigil after moving awakens");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_world_awakening")
    public static void plainStoneDoesNothing(GameTestHelper helper) {
        EarthWorldTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer player = EarthWorldTestSupport.playerAt(helper, Element.NONE, 2, 1, 2);
        for (int i = 0; i < 3 * AwakeningVigil.REQUIRED_TICKS; i++) EarthAwakening.tickPlayer(player);
        helper.assertTrue(EarthWorldTestSupport.data(player).state().getElement() == Element.NONE,
                "only the awakening stone awakens");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_world_awakening")
    public static void alreadyBentPlayersAreUntouched(GameTestHelper helper) {
        ServerPlayer player = standOnStone(helper, Element.FIRE);
        BenderState state = EarthWorldTestSupport.data(player).state();
        state.setTier(MasteryTier.ADEPT);
        for (int i = 0; i < 3 * AwakeningVigil.REQUIRED_TICKS; i++) {
            helper.assertTrue(EarthAwakening.tickPlayer(player) == AwakeningVigil.Outcome.IDLE,
                    "a bender never starts a vigil");
        }
        helper.assertTrue(state.getElement() == Element.FIRE && state.getTier() == MasteryTier.ADEPT,
                "an existing bender keeps element and tier");
        helper.succeed();
    }

    private static ServerPlayer standOnStone(GameTestHelper helper, Element element) {
        EarthWorldTestSupport.floor(helper, Blocks.STONE);
        helper.setBlock(new BlockPos(2, 0, 2), EarthBlocks.EARTH_AWAKENING_STONE.get());
        return EarthWorldTestSupport.playerAt(helper, element, 2, 1, 2);
    }
}
