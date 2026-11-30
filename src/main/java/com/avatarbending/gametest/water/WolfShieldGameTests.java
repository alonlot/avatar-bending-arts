package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.item.water.BoneSpearItem;
import com.avatarbending.item.water.WolfShieldEvents;
import com.avatarbending.registry.WaterItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/**
 * Water spec 4 (ruling B-1): the wolf shield's notch lets the bone-headed spear strike while the
 * shield is raised. Drives the real Forge path: ForgeHooks.onShieldBlock posts ShieldBlockEvent on
 * the Forge bus, exactly as LivingEntity#hurt does when a shield stops a hit.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WolfShieldGameTests {
    private WolfShieldGameTests() {}

    private static ServerPlayer blocker(GameTestHelper h, ItemStack mainHand, ItemStack offHand, InteractionHand raised) {
        floor(h, Blocks.STONE);
        ServerPlayer player = caster(h, 2, 1, 2, 0f, 0f);
        player.setItemInHand(InteractionHand.MAIN_HAND, mainHand);
        player.setItemInHand(InteractionHand.OFF_HAND, offHand);
        player.startUsingItem(raised);
        return player;
    }

    /** Health the attacker lost when the player blocked one of its hits. */
    private static float blockFrom(GameTestHelper h, ServerPlayer player, int zombieZ) {
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, zombieZ));
        float before = zombie.getHealth();
        ForgeHooks.onShieldBlock(player, zombie.damageSources().mobAttack(zombie), 4.0f);
        return before - zombie.getHealth();
    }

    private static ItemStack spear() { return new ItemStack(WaterItems.BONE_SPEAR.get()); }
    private static ItemStack shield() { return new ItemStack(WaterItems.WOLF_SHIELD.get()); }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR)
    public static void spearThrustsThroughTheNotchWhileBlocking(GameTestHelper h) {
        ServerPlayer p = blocker(h, spear(), shield(), InteractionHand.OFF_HAND);
        ItemStack spear = p.getMainHandItem();
        float dealt = blockFrom(h, p, 4);
        h.assertTrue(dealt > 0f, "a blocked hit must be answered by a spear thrust through the notch");
        h.assertTrue(spear.getDamageValue() == 1, "the thrust wears the spear by one, got " + spear.getDamageValue());
        h.assertTrue(p.getCooldowns().isOnCooldown(spear.getItem()), "the thrust puts the spear on cooldown");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR)
    public static void shieldInTheMainHandThrustsWithTheOffHandSpear(GameTestHelper h) {
        ServerPlayer p = blocker(h, shield(), spear(), InteractionHand.MAIN_HAND);
        float dealt = blockFrom(h, p, 4);
        h.assertTrue(dealt > 0f, "the spear in the other hand thrusts, whichever hand holds the shield");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR)
    public static void wolfShieldWithoutSpearDoesNotThrust(GameTestHelper h) {
        ServerPlayer p = blocker(h, ItemStack.EMPTY, shield(), InteractionHand.OFF_HAND);
        float dealt = blockFrom(h, p, 4);
        h.assertTrue(dealt == 0f, "no spear, no thrust (dealt " + dealt + ")");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR)
    public static void vanillaShieldHasNoNotch(GameTestHelper h) {
        ServerPlayer p = blocker(h, spear(), new ItemStack(Items.SHIELD), InteractionHand.OFF_HAND);
        float dealt = blockFrom(h, p, 4);
        h.assertTrue(dealt == 0f, "a vanilla shield blocks the thrust (dealt " + dealt + ")");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR)
    public static void anAttackerOutOfSpearReachIsNotStruck(GameTestHelper h) {
        ServerPlayer p = blocker(h, spear(), shield(), InteractionHand.OFF_HAND);
        float dealt = blockFrom(h, p, 7); // 5 blocks away, beyond REACH
        h.assertTrue(dealt == 0f, "beyond " + WolfShieldEvents.REACH + " blocks the spear cannot reach (dealt " + dealt + ")");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR)
    public static void theSpearCoolsDownBetweenThrusts(GameTestHelper h) {
        ServerPlayer p = blocker(h, spear(), shield(), InteractionHand.OFF_HAND);
        float first = blockFrom(h, p, 4);
        Zombie second = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 1, 4));
        float before = second.getHealth();
        ForgeHooks.onShieldBlock(p, second.damageSources().mobAttack(second), 4.0f);
        h.assertTrue(first > 0f, "setup: the first block thrusts");
        h.assertTrue(second.getHealth() == before,
                "a second block within " + WolfShieldEvents.COOLDOWN_TICKS + " ticks must not thrust again");
        h.assertTrue(BoneSpearItem.THRUST_DAMAGE >= first, "the thrust deals at most THRUST_DAMAGE");
        h.succeed();
    }
}
