package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.air.DirectedFunnel;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.air.AirFunnelConstruct;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.phys.AABB;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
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

import java.util.List;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.cast;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.caster;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.constructsOf;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.freshAirState;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.tickChannels;

/**
 * Plan 4B Task 17: Directed Funnel through the real AbilityCaster. The funnel appears on the release
 * clip's strike keyframe; the funnel construct ticks with the level. Every test names the line that
 * turns it red.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class DirectedFunnelGameTests {
    private static final String BATCH = "DirectedFunnelGameTests";

    private DirectedFunnelGameTests() {}

    private static int strike(String id) {
        Abilities.bootstrap();
        return Abilities.ANIMATIONS.strikeTicks(id);
    }

    private static List<AirFunnelConstruct> funnels(GameTestHelper helper, ServerPlayer p) {
        return constructsOf(helper, p, AirFunnelConstruct.class);
    }

    // Red if: in AirFunnelConstruct.fire, the AirMotion.velocity(...) line for non-air entities is deleted.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 120)
    public static void anItemFedIntoTheFunnelIsFiredOutOfTheMuzzle(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        cast(p, freshAirState(MasteryTier.ADEPT, DirectedFunnel.ID), DirectedFunnel.ID, 0f);
        helper.assertTrue(funnels(helper, p).isEmpty(), "the hands shape it first");
        helper.runAfterDelay(strike(DirectedFunnel.ID) + 2, () -> {
            helper.assertTrue(funnels(helper, p).size() == 1, "one funnel after the strike");
            AirFunnelConstruct funnel = funnels(helper, p).get(0);
            Vec3 in = funnel.intake();
            ItemEntity coal = new ItemEntity(helper.getLevel(), in.x, in.y, in.z, new ItemStack(Items.COAL));
            coal.setDeltaMovement(Vec3.ZERO);
            helper.getLevel().addFreshEntity(coal);
            helper.succeedWhen(() -> helper.assertTrue(funnel.isLiveShot(coal)
                            && coal.getDeltaMovement().dot(funnel.axis()) > 1.0,
                    "the coal cannon fires it out of the muzzle along the barrel, v " + coal.getDeltaMovement()));
        });
    }

    // Red if: DirectedFunnel.place stops discarding the bender's old funnel (discardOld is deleted).
    @GameTest(template = "empty", batch = BATCH)
    public static void oneFunnelAtATime(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, DirectedFunnel.ID);
        cast(p, s, DirectedFunnel.ID, 0f);
        helper.runAfterDelay(strike(DirectedFunnel.ID) + 2, () -> {
            java.util.UUID first = funnels(helper, p).get(0).getUUID();
            s.cooldowns().clear();
            helper.assertTrue(cast(p, s, DirectedFunnel.ID, 0f), "the second cast is accepted");
            helper.runAfterDelay(strike(DirectedFunnel.ID) + 2, () -> {
                helper.assertTrue(funnels(helper, p).size() == 1, "a new funnel replaces the old (R4B-FUNNEL-ONE)");
                helper.assertTrue(!funnels(helper, p).get(0).getUUID().equals(first), "and the survivor is the new one");
                helper.succeed();
            });
        });
    }

    // Red if: DirectedFunnel.discardOld's remembered-funnel lookup is deleted (the 64-block sweep alone misses it).
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void aNewFunnelReplacesTheOldOneEvenFarAway(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, DirectedFunnel.ID);
        cast(p, s, DirectedFunnel.ID, 0f);
        helper.runAfterDelay(strike(DirectedFunnel.ID) + 2, () -> {
            AirFunnelConstruct first = funnels(helper, p).get(0);
            p.setPos(p.getX() + 120, p.getY(), p.getZ()); // the bender wandered far off
            s.cooldowns().clear();
            helper.assertTrue(cast(p, s, DirectedFunnel.ID, 0f), "accepted");
            helper.runAfterDelay(strike(DirectedFunnel.ID) + 2, () -> {
                helper.assertTrue(first.isRemoved(), "the old funnel is gone wherever it hung (R4B-FUNNEL-ONE)");
                for (AirFunnelConstruct f : helper.getLevel().getEntitiesOfClass(AirFunnelConstruct.class,
                        new AABB(p.position(), p.position()).inflate(10), f -> p.getUUID().equals(f.ownerId()))) f.discard();
                helper.succeed();
            });
        });
    }

    private static AirFunnelConstruct funnelAt(GameTestHelper helper, ServerPlayer p, double x, double y, double z) {
        Vec3 c = helper.absoluteVec(new Vec3(x, y, z));
        return AirFunnelConstruct.place(p, new ResourceLocation(DirectedFunnel.ID), c, new Vec3(0, 0, 1), 200);
    }

    private static ItemEntity coalAt(GameTestHelper helper, Vec3 at) {
        ItemEntity coal = new ItemEntity(helper.getLevel(), at.x, at.y, at.z, new ItemStack(Items.COAL));
        coal.setDeltaMovement(Vec3.ZERO);
        helper.getLevel().addFreshEntity(coal);
        return coal;
    }

    // Red if: in AirFunnelConstruct.fire, the AbstractHurtingProjectile xPower/yPower/zPower re-aim block is deleted.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void aFedFireballIsReAimedSoItDoesNotCurveBack(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        Cow shooter = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(8, 1, 12));
        AirFunnelConstruct funnel = funnelAt(helper, p, 3.5, 2.5, 4.5);
        Vec3 in = funnel.intake();
        SmallFireball fb = new SmallFireball(helper.getLevel(), shooter, 0, 0, -1); // aimed back at the bender
        fb.setPos(in.x, in.y, in.z);
        helper.getLevel().addFreshEntity(fb);
        helper.succeedWhen(() -> {
            helper.assertTrue(funnel.isLiveShot(fb), "fed");
            helper.assertTrue(fb.zPower > 0.01, "its own acceleration now follows the barrel, zPower " + fb.zPower);
        });
    }

    // Red if: AirFunnelConstruct.shot damage goes back to damageOnce (a construct-lifetime hit tracker).
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 120)
    public static void aSecondShotAtTheSameTargetHurtsAndPushesAgain(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        AirFunnelConstruct funnel = funnelAt(helper, p, 3.5, 2.0, 4.5);
        Cow target = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(3, 1, 8));
        coalAt(helper, funnel.intake());
        Vec3 spawn = target.position();
        double z0 = spawn.z;
        helper.runAfterDelay(15, () -> {
            float h1 = target.getHealth();
            helper.assertTrue(h1 < target.getMaxHealth() - 2f, "the first shot hurts, health " + h1);
            // The first shot throws the cow clear of the plot (into whatever terrain lies behind it), so put it back
            // where it stood, height included: restoring only z left it embedded in the floor wherever the ground behind was lower.
            target.setPos(spawn);
            target.setDeltaMovement(Vec3.ZERO);
            target.fallDistance = 0;
            target.invulnerableTime = 0; // vanilla's invulnerability frames are not what is under test
            ItemEntity coal2 = coalAt(helper, funnel.intake());
            double[] minD = {1e9};
            double[] maxZ = {-1e9};
            boolean[] sawLive = {false};
            helper.succeedWhen(() -> {
                maxZ[0] = Math.max(maxZ[0], target.getZ());
                minD[0] = Math.min(minD[0], coal2.position().distanceTo(target.position()));
                sawLive[0] |= funnel.isLiveShot(coal2);
                helper.assertTrue(target.getHealth() < h1 - 2f, "the second shot hurts too, health " + target.getHealth()
                        + " minDist=" + minD[0] + " sawLive=" + sawLive[0] + " funnel=" + funnel.position() + " v=" + coal2.getDeltaMovement()
                        + " live=" + funnel.isLiveShot(coal2) + " coal2=" + coal2.position() + " alive=" + coal2.isAlive()
                        + " cow=" + target.position() + " inv=" + target.invulnerableTime);
                helper.assertTrue(maxZ[0] > z0 + 0.3, "and knocks back, max z " + maxZ[0] + " now " + target.getZ() + " dm=" + target.getDeltaMovement());
            });
        });
    }

    // Red if: AirFunnelConstruct.fire's wall clip (intake to muzzle) is deleted.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void theFunnelRefusesToFireThroughAWall(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        AirFunnelConstruct funnel = funnelAt(helper, p, 3.5, 2.5, 3.5); // barrel from z 2 to z 5
        for (int x = 1; x <= 5; x++) for (int y = 1; y <= 5; y++) helper.setBlock(new BlockPos(x, y, 4), Blocks.STONE);
        ItemEntity coal = coalAt(helper, funnel.intake());
        helper.runAfterDelay(6, () -> {
            helper.assertTrue(!funnel.isLiveShot(coal), "nothing is fired into a wall");
            helper.assertTrue(coal.getZ() < helper.absoluteVec(new Vec3(0, 0, 4)).z, "it stays on the near side");
            helper.succeed();
        });
    }

    // Red if: DirectedFunnel.place uses placeAt instead of placeClipped (the funnel hangs inside the wall).
    @GameTest(template = "empty", batch = BATCH)
    public static void aFunnelCastAtAWallIsPulledBackInFrontOfIt(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f); // eye z 1.5, looking +Z
        for (int x = 1; x <= 5; x++) for (int y = 1; y <= 5; y++) helper.setBlock(new BlockPos(x, y, 4), Blocks.STONE);
        BenderState s = freshAirState(MasteryTier.ADEPT, DirectedFunnel.ID);
        cast(p, s, DirectedFunnel.ID, 0f);
        helper.runAfterDelay(strike(DirectedFunnel.ID) + 2, () -> {
            AirFunnelConstruct f = funnels(helper, p).get(0);
            helper.assertTrue(f.muzzle().z < helper.absoluteVec(new Vec3(0, 0, 4)).z,
                    "the muzzle stays in front of the wall, z " + f.muzzle().z);
            helper.succeed();
        });
    }

    // Red if: AirFunnelConstruct.feedable stops excluding ThrownEnderpearl.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void theFunnelDoesNotFeedOrReOwnAnEnderPearl(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        Cow thrower = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(8, 1, 12));
        AirFunnelConstruct funnel = funnelAt(helper, p, 3.5, 2.5, 4.5);
        Vec3 in = funnel.intake();
        ThrownEnderpearl pearl = new ThrownEnderpearl(helper.getLevel(), thrower);
        pearl.setPos(in.x, in.y, in.z);
        pearl.setDeltaMovement(Vec3.ZERO);
        helper.getLevel().addFreshEntity(pearl);
        helper.runAfterDelay(2, () -> {
            boolean fired = funnel.isLiveShot(pearl);
            boolean kept = pearl.getOwner() == thrower;
            pearl.discard(); // before asserting: a pearl owned by the detached bender would crash the server on landing
            helper.assertTrue(!fired, "a pearl is not ammunition");
            helper.assertTrue(kept, "and it keeps its thrower");
            helper.succeed();
        });
    }

    // Red if: AirFunnelConstruct.feedable stops excluding FishingHook.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void theFunnelDoesNotFeedAFishingHook(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.FISHING_ROD)); // else the hook retires itself
        AirFunnelConstruct funnel = funnelAt(helper, p, 3.5, 2.5, 4.5);
        Vec3 in = funnel.intake();
        net.minecraft.world.entity.projectile.FishingHook hook = new net.minecraft.world.entity.projectile.FishingHook(p, helper.getLevel(), 0, 0);
        hook.setPos(in.x, in.y, in.z);
        hook.setDeltaMovement(Vec3.ZERO);
        helper.getLevel().addFreshEntity(hook);
        helper.runAfterDelay(2, () -> {
            boolean fired = funnel.isLiveShot(hook);
            boolean alive = !hook.isRemoved();
            hook.discard();
            helper.assertTrue(alive, "control: the hook survived to be tested");
            helper.assertTrue(!fired, "a fishing hook is not ammunition");
            helper.succeed();
        });
    }

    // Red if: AirFunnelConstruct.fire's re-own condition loses its `!(e instanceof ThrownTrident)` test.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void aFedTridentKeepsItsThrower(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        Cow thrower = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(8, 1, 12));
        AirFunnelConstruct funnel = funnelAt(helper, p, 3.5, 2.5, 4.5);
        Vec3 in = funnel.intake();
        net.minecraft.world.entity.projectile.ThrownTrident trident = new net.minecraft.world.entity.projectile.ThrownTrident(
                helper.getLevel(), thrower, new ItemStack(Items.TRIDENT));
        trident.setPos(in.x, in.y, in.z);
        trident.setDeltaMovement(Vec3.ZERO);
        helper.getLevel().addFreshEntity(trident);
        helper.runAfterDelay(2, () -> {
            boolean fired = funnel.isLiveShot(trident);
            boolean kept = trident.getOwner() == thrower;
            trident.discard(); // before asserting: a trident owned by the detached bender must not fly home
            helper.assertTrue(fired, "control: the trident is ammunition");
            helper.assertTrue(kept, "but it keeps its thrower (no free return-to-owner)");
            helper.succeed();
        });
    }

    // Red if: DirectedFunnel.aim's atStrike body (nearest(p).ifPresent(f -> f.aim(...))) is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void aimTurnsTheFunnelToWhereTheBenderLooks(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, DirectedFunnel.ID);
        cast(p, s, DirectedFunnel.ID, 0f);
        helper.runAfterDelay(strike(DirectedFunnel.ID) + 2, () -> {
            p.setYRot(-90f); // now looking +X
            cast(p, s, DirectedFunnel.AIM, 0f);
            helper.runAfterDelay(strike(DirectedFunnel.AIM) + 2, () -> {
                AirFunnelConstruct funnel = funnels(helper, p).get(0);
                helper.assertTrue(funnel.axis().x > 0.99, "the mouth follows the look, axis " + funnel.axis());
                helper.succeed();
            });
        });
    }

    // Red if: in DirectedFunnel.ReturningWindChannel.tick, the returnToSender loop is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void returningWindSendsArrowsBack(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        LivingEntity shooter = helper.spawnWithNoFreeWill(EntityType.SKELETON, new BlockPos(3, 1, 10));
        BenderState s = freshAirState(MasteryTier.ADEPT, DirectedFunnel.ID);
        cast(p, s, DirectedFunnel.RETURNING, 0f);
        tickChannels(p, s, strike(DirectedFunnel.RETURNING));
        Arrow arrow = new Arrow(helper.getLevel(), shooter);
        arrow.setPos(p.getX(), p.getY() + 1, p.getZ() + 2);
        arrow.setDeltaMovement(0, 0, -1.0);
        helper.getLevel().addFreshEntity(arrow);
        tickChannels(p, s, 1);
        helper.assertTrue(arrow.getDeltaMovement().z > 0.5 && arrow.getOwner() == p, "caught and sent back, now the bender's");
        helper.succeed();
    }
}
