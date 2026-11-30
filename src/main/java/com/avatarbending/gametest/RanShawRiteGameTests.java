package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.DragonOfferingAltarBlock;
import com.avatarbending.entity.fire.SunDragonEntity;
import com.avatarbending.registry.FireBlocks;
import com.avatarbending.registry.FireItems;
import com.avatarbending.worldgen.fire.RanShawChoreography;
import com.avatarbending.worldgen.fire.RanShawRite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.AbilityGameTestSupport.newNetworkedServerPlayer;

/**
 * The Ran and Shaw rite end to end, through the REAL altar block's {@code use} (lane-fire). The offerer is a
 * networked test player standing on the altar's top; a test player is never ticked, so the Eternal Flame
 * does not decay under it (the decay rule has its own tests).
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class RanShawRiteGameTests {

    private static final BlockPos ALTAR = new BlockPos(8, 1, 6);
    private static final int AFTER = RanShawChoreography.TOTAL + 3;

    private static ServerPlayer offerer(GameTestHelper helper, boolean withFlame) {
        buildFloor(helper, Blocks.STONE);
        helper.setBlock(ALTAR, FireBlocks.DRAGON_OFFERING_ALTAR.get().defaultBlockState()
                .setValue(DragonOfferingAltarBlock.FACING, Direction.EAST));
        ServerPlayer player = newNetworkedServerPlayer(helper);
        BlockPos abs = helper.absolutePos(ALTAR);
        player.moveTo(abs.getX() + 0.5, abs.getY() + 1, abs.getZ() + 0.5, 0f, 0f);
        if (withFlame) {
            // A carried flame always has its Temperature tag once it has ticked; a test player never
            // ticks, so set it here, or a tag-sensitive inventory check would pass only in tests.
            ItemStack flame = new ItemStack(FireItems.ETERNAL_FLAME.get());
            com.avatarbending.item.EternalFlameItem.setTemperature(flame, 0.5f);
            player.getInventory().add(flame);
        }
        return player;
    }

    private static void use(GameTestHelper helper, ServerPlayer player) {
        BlockPos abs = helper.absolutePos(ALTAR);
        helper.getBlockState(ALTAR).use(helper.getLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0.5, 0), Direction.UP, abs, false));
    }

    /** This plot's rite (tests in the batch run side by side, so never look the dragons up by area). */
    private static RanShawRite.Rite rite(GameTestHelper helper) {
        return RanShawRite.active(helper.getLevel()).stream()
                .filter(r -> r.altar().equals(helper.absolutePos(ALTAR))).findFirst().orElse(null);
    }

    private static List<SunDragonEntity> dragons(GameTestHelper helper) {
        RanShawRite.Rite r = rite(helper);
        return r == null ? List.of() : List.of(r.ran(), r.shaw());
    }

    private static int flames(ServerPlayer p) {
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            if (p.getInventory().getItem(i).is(FireItems.ETERNAL_FLAME.get())) n += p.getInventory().getItem(i).getCount();
        }
        return n;
    }

    // Offering a burning flame raises BOTH masters from the caves, one Ran and one Shaw, at the cave
    // points the choreography names (below and to either side along the altar's FACING).
    @GameTest(template = "empty", batch = "ranshaw", timeoutTicks = 400)
    public static void offeringABurningFlameRaisesRanAndShawFromTheirCaves(GameTestHelper helper) {
        ServerPlayer player = offerer(helper, true);
        use(helper, player);
        List<SunDragonEntity> ds = dragons(helper);
        helper.assertTrue(ds.size() == 2, "two dragons must rise, found " + ds.size());
        helper.assertTrue(ds.stream().anyMatch(d -> d.variant() == SunDragonEntity.RAN)
                && ds.stream().anyMatch(d -> d.variant() == SunDragonEntity.SHAW), "one is Ran and one is Shaw");
        Vec3 top = Vec3.atBottomCenterOf(helper.absolutePos(ALTAR)).add(0, 1, 0);
        for (SunDragonEntity d : ds) {
            int side = d.variant() == SunDragonEntity.RAN ? 1 : -1;
            Vec3 want = top.add(RanShawChoreography.cave(new Vec3(1, 0, 0), side));
            helper.assertTrue(d.position().distanceTo(want) < 0.01, d.variant() + " starts in its cave, at " + d.position());
        }
        for (SunDragonEntity d : ds) helper.assertTrue(d.isAlive() && d.level() == helper.getLevel(), "spawned into the level");
        helper.runAfterDelay(AFTER, helper::succeed);
    }

    // Without a flame the altar does nothing: no dragon, no rite.
    @GameTest(template = "empty", batch = "ranshaw")
    public static void theAltarIgnoresAnOffererWithNoFlame(GameTestHelper helper) {
        ServerPlayer player = offerer(helper, false);
        use(helper, player);
        helper.assertTrue(rite(helper) == null, "no rite (and so no dragon) may start without the Eternal Flame");
        helper.succeed();
    }

    // The whole rite: the offerer stays with the flame, is judged worthy, the flame is accepted (consumed),
    // the blessing lands (fire resistance, regeneration, the persistent mark) and both dragons go home.
    @GameTest(template = "empty", batch = "ranshaw", timeoutTicks = 400)
    public static void anOffererWhoStaysWithTheFlameIsBlessedAndTheFlameIsAccepted(GameTestHelper helper) {
        ServerPlayer player = offerer(helper, true);
        use(helper, player);
        List<SunDragonEntity> risen = dragons(helper);
        helper.assertTrue(risen.size() == 2, "setup: the rite must start");
        helper.runAfterDelay(RanShawChoreography.JUDGE_TICK + 2, () -> {
            helper.assertTrue(flames(player) == 1, "the flame is still carried while the fire is breathed");
            helper.assertTrue(rite(helper) != null && Boolean.TRUE.equals(rite(helper).blessed()),
                    "judged worthy when the breath begins");
        });
        helper.runAfterDelay(AFTER, () -> {
            helper.assertTrue(RanShawRite.isBlessed(player), "the blessing mark is set");
            helper.assertTrue(flames(player) == 0, "the offering is accepted: the flame is consumed");
            helper.assertTrue(player.hasEffect(MobEffects.FIRE_RESISTANCE), "fire resistance granted");
            helper.assertTrue(player.hasEffect(MobEffects.REGENERATION), "regeneration granted");
            helper.assertTrue(risen.stream().allMatch(SunDragonEntity::isRemoved) && rite(helper) == null,
                    "both dragons have gone home and the rite is over");
            helper.succeed();
        });
    }

    // An offerer who lets the flame go before the judgement is rejected: burned, not blessed, and the
    // masters still leave.
    @GameTest(template = "empty", batch = "ranshaw", timeoutTicks = 400)
    public static void anOffererWhoseFlameIsGoneAtTheJudgementIsRejectedAndBurned(GameTestHelper helper) {
        ServerPlayer player = offerer(helper, true);
        use(helper, player);
        List<SunDragonEntity> risen = dragons(helper);
        helper.assertTrue(risen.size() == 2, "setup: the rite must start");
        helper.runAfterDelay(RanShawChoreography.JUDGE_TICK - 20, () -> player.getInventory().clearContent());
        helper.runAfterDelay(RanShawChoreography.OUTCOME_TICK + 2, () -> {
            helper.assertTrue(player.getRemainingFireTicks() > 0, "the masters' fire burns the unworthy");
            helper.assertFalse(RanShawRite.isBlessed(player), "no blessing");
        });
        helper.runAfterDelay(AFTER, () -> {
            helper.assertTrue(risen.stream().allMatch(SunDragonEntity::isRemoved) && rite(helper) == null,
                    "both dragons have gone home and the rite is over");
            helper.succeed();
        });
    }
}
