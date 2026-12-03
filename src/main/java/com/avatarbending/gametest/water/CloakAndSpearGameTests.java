package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.HeldWaterTracker;
import com.avatarbending.core.water.IceMeltData;
import com.avatarbending.core.water.IceSpearRules;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.WaterCloakConstruct;
import com.avatarbending.entity.water.WaterProjectileConstruct;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import com.avatarbending.ability.water.WaterStrikes;
import com.avatarbending.registry.WaterWorldBlocks;
import com.avatarbending.core.water.WaterAbilityIds;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/**
 * #6 Water Cloak and #7 Ice Spear (Plan D Task 11), every cast through {@code AbilityCaster.tryCast}:
 * the cloak draws real water, grabs a hostile (water rope) and bats an arrow back; octopus form
 * strikes three creatures with independent tendrils; shift freezes the live cloak's tips (it stops
 * conducting); no source refuses. Ice Spear: the spear leaves packed ice on the struck face, the
 * five-disc fan, the iceberg spike from the water beneath the target (and nothing over dry ground),
 * the anchor foothold. Own batch with its own restore (R-INT-6).
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class CloakAndSpearGameTests {
    public static final String BATCH_CLOAK_SPEAR = "water_cloak_spear";

    private CloakAndSpearGameTests() {}

    @AfterBatch(batch = BATCH_CLOAK_SPEAR)
    public static void afterBatch(ServerLevel level) {
        level.setDayTime(ordinaryDayTime());
        level.setWeatherParameters(6000, 0, false, false);
        level.setRainLevel(0f);
        level.setThunderLevel(0f);
        IceMeltData.get(level).clear();
    }

    // ------------------------------------------------------------------ #6 Water Cloak

    @GameTest(template = TEMPLATE, batch = BATCH_CLOAK_SPEAR)
    public static void cloakDrawsRealWaterAndGrabsANearbyHostile(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 10, 1, 11, 2);
        ServerPlayer caster = caster(h, 7, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_cloak");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(7, 1, 5));
        float before = zombie.getHealth();
        h.assertTrue(cast(caster, state, "water_cloak", 0f), "the cloak must be accepted");
        int left = countBlocks(h, Blocks.WATER, new BlockPos(10, 1, 1), new BlockPos(11, 2, 2));
        h.assertTrue(left == 2, "the cloak draws two real source blocks, " + left + " of 4 left");
        List<WaterCloakConstruct> cloaks = inTest(h, WaterCloakConstruct.class);
        h.assertTrue(cloaks.size() == 1 && !cloaks.get(0).isOctopus() && cloaks.get(0).tendrilCount() == 2,
                "one cloak with two tentacle arms");
        h.assertTrue(HeldWaterTracker.holdsLiquid(caster.getUUID()), "a liquid cloak is held water");
        h.succeedWhen(() -> {
            h.assertTrue(cloaks.get(0).strikeCount() >= 1, "a tentacle must reach the zombie");
            h.assertTrue(zombie.getHealth() < before, "and hurt it");
            h.assertTrue(zombie.getUUID().equals(cloaks.get(0).grabbedId()), "and grab it (water rope)");
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_CLOAK_SPEAR)
    public static void cloakBatsAnIncomingArrowBack(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 10, 1, 11, 2);
        ServerPlayer caster = caster(h, 7, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_cloak");
        h.assertTrue(cast(caster, state, "water_cloak", 0f), "the cloak must be accepted");
        Arrow arrow = EntityType.ARROW.create(h.getLevel());
        h.assertTrue(arrow != null, "setup: arrow");
        Vec3 start = h.absoluteVec(new Vec3(7.5, 2.0, 5.2));
        arrow.moveTo(start.x, start.y, start.z, 0f, 0f);
        arrow.setNoGravity(true);
        arrow.setDeltaMovement(0, 0, -0.5);
        h.getLevel().addFreshEntity(arrow);
        h.succeedWhen(() -> h.assertTrue(arrow.getDeltaMovement().z > 0,
                "a tentacle must bat the arrow back, its z velocity is " + arrow.getDeltaMovement().z));
    }

    @GameTest(template = TEMPLATE, batch = BATCH_CLOAK_SPEAR)
    public static void octopusFormStrikesSeveralTargetsIndependently(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 11, 1, 12, 2);
        ServerPlayer caster = caster(h, 6, 1, 3, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_cloak");
        Zombie left = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(9, 1, 5));
        Zombie right = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 1, 5));
        Zombie front = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(6, 1, 6));
        float l0 = left.getHealth(), r0 = right.getHealth(), f0 = front.getHealth();
        h.assertTrue(cast(caster, state, "water_cloak_octopus", 0f), "R must be accepted");
        WaterCloakConstruct cloak = inTest(h, WaterCloakConstruct.class).get(0);
        h.assertTrue(cloak.isOctopus() && cloak.tendrilCount() == 6, "octopus form: six tendrils");
        // Independent tendrils: the second strike lands on tick 5 and must already be on ANOTHER creature.
        h.runAtTickTime(7, () -> {
            int struck = (left.getHealth() < l0 ? 1 : 0) + (right.getHealth() < r0 ? 1 : 0) + (front.getHealth() < f0 ? 1 : 0);
            h.assertTrue(struck >= 2, "by tick 7 two tendrils must have struck two different creatures, struck " + struck);
        });
        h.succeedWhen(() -> {
            h.assertTrue(h.getTick() > 7, "wait for the tick-7 check");
            h.assertTrue(left.getHealth() < l0, "the left zombie must be struck");
            h.assertTrue(right.getHealth() < r0, "the right zombie must be struck by another tendril");
            h.assertTrue(front.getHealth() < f0, "the front zombie must be struck by a third");
            h.assertTrue(cloak.grabbedId() == null, "octopus tendrils strike and let go");
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_CLOAK_SPEAR)
    public static void iceSpearTipsFreezeTheLiveCloak(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 10, 1, 11, 2);
        ServerPlayer caster = caster(h, 7, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_cloak");
        h.assertTrue(cast(caster, state, "water_cloak", 0f), "cloak first");
        WaterCloakConstruct cloak = inTest(h, WaterCloakConstruct.class).get(0);
        h.assertTrue(cast(caster, state, "water_cloak_ice_spears", 0f), "shift must be accepted");
        h.assertTrue(inTest(h, WaterCloakConstruct.class).size() == 1, "the same cloak, not a new one");
        h.assertTrue(cloak.phase() == WaterPhase.ICE, "the tendril tips must freeze into ice spears");
        h.assertFalse(HeldWaterTracker.holdsLiquid(caster.getUUID()), "frozen, it no longer conducts");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = ClawsAndBreathGameTests.BATCH_DRY)
    public static void noWaterNoCloak(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 7, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_cloak");
        h.assertFalse(cast(caster, state, "water_cloak", 0f), "the cloak is refused with no source");
        h.assertTrue(inTest(h, WaterCloakConstruct.class).isEmpty(), "and nothing forms");
        h.succeed();
    }

    // ------------------------------------------------------------------ #7 Ice Spear

    @GameTest(template = TEMPLATE, batch = BATCH_CLOAK_SPEAR)
    public static void iceSpearHitsAndDiscsFan(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 4, 4, 5, 5);
        ServerPlayer spearman = caster(h, 2, 1, 1, 0f, 0f);
        ServerPlayer discer = caster(h, 8, 1, 1, 0f, 0f);
        BenderState s1 = water(spearman, MasteryTier.ADEPT, "ice_spear");
        BenderState s2 = water(discer, MasteryTier.ADEPT, "ice_spear");
        Zombie a = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 9));
        Zombie b = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(8, 1, 8));
        float a0 = a.getHealth(), b0 = b.getHealth();
        h.assertTrue(cast(spearman, s1, "ice_spear", 0f), "L must be accepted");
        h.assertTrue(cast(discer, s2, "ice_spear_discs", 0f), "R must be accepted");
        // Spear and discs leave on the clip's strike beat, not on the press.
        h.assertTrue(inTest(h, WaterProjectileConstruct.class).isEmpty(), "nothing flies on the press itself");
        int wait = Math.max(WaterStrikes.strikeTicks(WaterAbilityIds.id("ice_spear")),
                WaterStrikes.strikeTicks(WaterAbilityIds.id("ice_spear_discs"))) + 2;
        h.runAfterDelay(wait, () -> {
            List<WaterProjectileConstruct> spears = inTest(h, WaterProjectileConstruct.class);
            h.assertTrue(spears.stream().filter(q -> q.kind() == WaterProjectileConstruct.Kind.ICE_SPEAR).count() == 1,
                    "one ice spear flies");
            long discs = spears.stream().filter(q -> q.kind() == WaterProjectileConstruct.Kind.ICE_DISC).count();
            h.assertTrue(discs == IceSpearRules.DISC_COUNT, "a fan of five discs, got " + discs);
        });
        h.succeedWhen(() -> {
            h.assertTrue(a.getHealth() < a0, "the ice spear must hit");
            h.assertTrue(b.getHealth() < b0, "the centre ice disc must hit");
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_CLOAK_SPEAR)
    public static void theSpearLeavesPackedIceOnTheStruckFace(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 6, 1, 7, 2);
        for (int x = 0; x <= 4; x++) for (int y = 1; y <= 4; y++) h.setBlock(x, y, 9, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_spear");
        h.assertTrue(cast(caster, state, "ice_spear", 0f), "L must be accepted");
        h.succeedWhen(() -> h.assertTrue(countBlocks(h, Blocks.PACKED_ICE, new BlockPos(1, 1, 8), new BlockPos(3, 3, 8)) >= 1,
                "the spear must leave packed ice in front of the wall"));
    }

    @GameTest(template = TEMPLATE, batch = BATCH_CLOAK_SPEAR)
    public static void icebergSpikeEruptsFromTheWaterBeneathTheTarget(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 1, 7, 3, 9);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_spear");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 8));
        float before = zombie.getHealth();
        double startY = zombie.getY();
        // The throw is a one-tick impulse on the strike beat and gravity bleeds it every tick after, so the
        // test samples the zombie across the beat and keeps the strongest throw and the highest point.
        double[] peak = new double[2]; // [0] best upward velocity, [1] best height gained
        int strike = WaterStrikes.strikeTicks(WaterAbilityIds.id("ice_spear"));
        for (int t = Math.max(1, strike - 1); t <= strike + 4; t++) {
            h.runAfterDelay(t, () -> {
                peak[0] = Math.max(peak[0], zombie.getDeltaMovement().y);
                peak[1] = Math.max(peak[1], zombie.getY() - startY);
            });
        }
        h.assertTrue(cast(caster, state, "ice_spear", 1f), "hold L must be accepted");
        h.runAfterDelay(strike + 5, () -> {
        for (BlockPos p : new BlockPos[] {new BlockPos(1, 1, 8), new BlockPos(3, 1, 8), new BlockPos(2, 1, 7), new BlockPos(2, 1, 9)}) {
            h.assertTrue(h.getBlockState(p).is(Blocks.PACKED_ICE), "an iceberg spike must rise from the water at " + p);
            h.assertTrue(h.getBlockState(p.above(2)).is(Blocks.PACKED_ICE), "a full hold raises a five-block spire at " + p);
        }
        for (BlockPos p : new BlockPos[] {new BlockPos(1, 1, 7), new BlockPos(3, 1, 9)}) {
            h.assertTrue(h.getBlockState(p).is(Blocks.PACKED_ICE) && h.getBlockState(p.above()).is(Blocks.PACKED_ICE)
                    && !h.getBlockState(p.above(2)).is(Blocks.PACKED_ICE), "the foot of the spire is 3x3, two high, at " + p);
        }
        h.assertTrue(h.getBlockState(new BlockPos(2, 1, 8)).is(Blocks.WATER), "never inside the target itself");
        java.util.List<com.avatarbending.entity.water.IceShardsConstruct> cones = inTest(h,
                com.avatarbending.entity.water.IceShardsConstruct.class);
        h.assertTrue(cones.size() == 1 && cones.get(0).kind() == com.avatarbending.core.water.IceShardRules.Kind.SPIRE
                && cones.get(0).param() == 5f, "a cone of ice shards stands over the spire, 5 blocks");
        h.assertTrue(zombie.getHealth() < before && peak[0] > 0.3 && peak[1] > 1.0,
                "the target is struck and thrown up, peak vy " + peak[0] + ", rose " + peak[1]);
        h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_CLOAK_SPEAR)
    public static void noIcebergRisesFromDryGround(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 6, 1, 7, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_spear");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 8));
        float before = zombie.getHealth();
        h.assertTrue(cast(caster, state, "ice_spear", 1f), "hold L is accepted (a source is in range)");
        h.runAfterDelay(WaterStrikes.strikeTicks(WaterAbilityIds.id("ice_spear")) + 2, () -> {
        h.assertTrue(countBlocks(h, Blocks.PACKED_ICE, new BlockPos(0, 1, 6), new BlockPos(4, 4, 10)) == 0,
                "the spike comes from water beneath: nothing rises from stone");
        h.assertTrue(zombie.getHealth() == before, "and nothing strikes");
        h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_CLOAK_SPEAR)
    public static void anchorPlantsAFootholdInTheWall(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 6, 1, 7, 2);
        for (int x = 1; x <= 3; x++) for (int y = 1; y <= 4; y++) h.setBlock(x, y, 5, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_spear");
        h.assertTrue(cast(caster, state, "ice_spear_anchor", 0f), "shift must be accepted");
        h.assertTrue(!h.getBlockState(new BlockPos(2, 2, 4)).is(WaterWorldBlocks.ICE_SPEAR_ANCHOR.get()),
                "the spear is not planted on the press itself");
        // The spear is driven in on the throw's strike beat, as a pointed shaft (not a cube) facing the caster.
        h.runAfterDelay(WaterStrikes.strikeTicks(WaterAbilityIds.id("ice_spear_anchor")) + 2, () -> {
            net.minecraft.world.level.block.state.BlockState planted = h.getBlockState(new BlockPos(2, 2, 4));
            h.assertTrue(planted.is(WaterWorldBlocks.ICE_SPEAR_ANCHOR.get()),
                    "the anchor must be planted on the near face of the wall at eye height");
            h.assertTrue(planted.getValue(com.avatarbending.block.water.IceSpearAnchorBlock.FACING)
                            == net.minecraft.core.Direction.NORTH,
                    "the spear points out of the wall toward the caster");
            h.succeed();
        });
    }
}
