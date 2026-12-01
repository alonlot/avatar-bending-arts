package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.air.AirPull;
import com.avatarbending.core.MasteryTier;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.cast;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.caster;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.freshAirState;

/**
 * Plan 4B Task 13: Air Pull through the real AbilityCaster - the pull yanks a creature and fetches a
 * dropped item toward the bender, the gather draws every loose item in range (and a small creature,
 * never a person-sized one), and the augment speeds the bender's own arrow, never anyone else's. Every
 * effect lands on the release clip's strike keyframe (R-AIR-STRIKE), so the tests wait with
 * succeedWhen. Casters are detached (yaw 0 faces +Z, feet y = 1, eye y = 2.62) and never pick items
 * up; every test names the production line that turns it red.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirPullGameTests {
    private static final String BATCH = "AirPullGameTests";

    private AirPullGameTests() {}

    private static double flatDistance(Entity e, ServerPlayer p) {
        double dx = e.getX() - p.getX(), dz = e.getZ() - p.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    private static ItemEntity stick(GameTestHelper helper, double x, double y, double z) {
        ItemEntity i = new ItemEntity(helper.getLevel(), x, y, z, new ItemStack(Items.STICK));
        i.setDeltaMovement(Vec3.ZERO);
        helper.getLevel().addFreshEntity(i);
        return i;
    }

    // Red if: AirPull.pull's toward becomes target.position().subtract(bender.position()) (a push away).
    @GameTest(template = "empty", batch = BATCH)
    public static void thePullYanksTheTargetTowardTheBender(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 8));
        double z0 = husk.getZ();
        helper.assertTrue(cast(p, freshAirState(MasteryTier.NOVICE, AirPull.ID), AirPull.ID, 0f), "a tap is accepted");
        helper.succeedWhen(() -> helper.assertTrue(husk.getZ() < z0 - 1.0, "pulled toward the bender (-Z), z " + husk.getZ()));
    }

    // Red if: in AirPull.pullTarget, `if (living == null) return item;` becomes `if (living == null) return null;`.
    @GameTest(template = "empty", batch = BATCH)
    public static void thePullFetchesADroppedItemOnTheLook(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 15f); // looking down at the item on the floor
        ItemEntity item = stick(helper, p.getX(), p.getY() + 0.05, p.getZ() + 6.0);
        double d0 = flatDistance(item, p);
        cast(p, freshAirState(MasteryTier.NOVICE, AirPull.ID), AirPull.ID, 0f);
        helper.succeedWhen(() -> helper.assertTrue(flatDistance(item, p) < d0 - 1.5,
                "the dropped item comes to the bender, " + flatDistance(item, p)));
    }

    // Red if: AirPull.gather's `float r = c.radius(...)` becomes `float r = 1f;`.
    @GameTest(template = "empty", batch = BATCH)
    public static void gatherDrawsEveryLooseItemInRange(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 6, 0f, 0f);
        ItemEntity[] items = {
                stick(helper, p.getX() + 4, p.getY() + 0.05, p.getZ()),
                stick(helper, p.getX() - 5, p.getY() + 0.05, p.getZ()),
                stick(helper, p.getX(), p.getY() + 0.05, p.getZ() + 4)};
        double[] d0 = new double[items.length];
        for (int k = 0; k < items.length; k++) d0[k] = flatDistance(items[k], p);
        helper.assertTrue(cast(p, freshAirState(MasteryTier.NOVICE, AirPull.ID), AirPull.GATHER, 0f), "shift variant");
        helper.succeedWhen(() -> {
            for (int k = 0; k < items.length; k++) {
                ItemEntity i = items[k];
                helper.assertTrue(!i.isAlive() || flatDistance(i, p) < d0[k] - 1.0,
                        "every item moves toward the bender: " + k + " at " + flatDistance(i, p));
            }
        });
    }

    // Red if: AirPull.gatherable's `AirBall.isSmall(e.getBbWidth(), e.getBbHeight())` check is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void gatherDrawsASmallCreatureButNeverAPersonSizedOne(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 6, 0f, 0f);
        LivingEntity chicken = helper.spawnWithNoFreeWill(EntityType.CHICKEN, new BlockPos(11, 1, 6));
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 6));
        double c0 = flatDistance(chicken, p), h0 = flatDistance(husk, p);
        cast(p, freshAirState(MasteryTier.NOVICE, AirPull.ID), AirPull.GATHER, 0f);
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(flatDistance(chicken, p) < c0 - 1.0, "the chicken is drawn in, " + flatDistance(chicken, p));
            helper.assertTrue(Math.abs(flatDistance(husk, p) - h0) < 0.3, "the husk stays where it stood, " + flatDistance(husk, p));
            helper.succeed();
        });
    }

    // Red if: AirPull.thrownBy's `pr.getOwner() == player` check is dropped (every arrow augmented).
    @GameTest(template = "empty", batch = BATCH)
    public static void augmentSpeedsTheBendersOwnArrowOnly(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        Arrow mine = new Arrow(helper.getLevel(), p.getX(), p.getEyeY(), p.getZ() + 2);
        mine.setOwner(p);
        Arrow theirs = new Arrow(helper.getLevel(), p.getX() + 2, p.getEyeY(), p.getZ() + 2);
        for (Arrow a : new Arrow[] {mine, theirs}) {
            a.setNoGravity(true);
            a.setDeltaMovement(0, 0, 0.2); // both in slow flight, side by side
            helper.getLevel().addFreshEntity(a);
        }
        helper.assertTrue(cast(p, freshAirState(MasteryTier.NOVICE, AirPull.ID), AirPull.AUGMENT, 0f), "modifier variant");
        helper.succeedWhen(() -> {
            double vm = mine.getDeltaMovement().z, vt = theirs.getDeltaMovement().z;
            helper.assertTrue(vm > vt * (AirPull.AUGMENT_FACTOR - 0.1), "own arrow augmented: " + vm + " vs " + vt);
            helper.assertTrue(vt <= 0.2 + 1e-9, "someone else's arrow untouched, " + vt);
        });
    }
}
