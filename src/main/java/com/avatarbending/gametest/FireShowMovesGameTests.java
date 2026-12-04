package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.fire.BlazingRingCampMath;
import com.avatarbending.ability.fire.FirePillarMath;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.fire.CampRingConstruct;
import com.avatarbending.entity.fire.FirePillarConstruct;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.AbilityGameTestSupport.cast;
import static com.avatarbending.gametest.AbilityGameTestSupport.freshFireState;
import static com.avatarbending.gametest.AbilityGameTestSupport.spawnCaster;

/**
 * The fire pillar ({@code fire_stream} SHIFT variant) and the camp ring ({@code blazing_ring} full hold): what each
 * does to a creature inside, at the edge and well outside, and that neither leaves a fire block behind. Casts go
 * through the real {@code AbilityCaster}; targets are no-AI husks so the velocity the move gives them can be read
 * back (vanilla's hurt-knockback is cancelled for them, so only the move's own push shows).
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class FireShowMovesGameTests {

    private static final String STREAM = "avatarbending:fire_stream";
    private static final String PILLAR = "avatarbending:fire_stream_pillar";
    private static final String RING = "avatarbending:blazing_ring";

    private FireShowMovesGameTests() {}

    private static LivingEntity husk(GameTestHelper helper, int x, int z) {
        return helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(x, 1, z));
    }

    private static AutoCloseable noVanillaKnockback(Set<LivingEntity> targets) {
        Consumer<LivingKnockBackEvent> listener = e -> {
            if (targets.contains(e.getEntity())) e.setCanceled(true);
        };
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, LivingKnockBackEvent.class, listener);
        return () -> MinecraftForge.EVENT_BUS.unregister(listener);
    }

    private static long fireBlocksInTestArea(GameTestHelper helper) {
        long n = 0;
        for (int x = 0; x < AbilityGameTestSupport.WIDTH; x++) {
            for (int y = 0; y < 6; y++) {
                for (int z = 0; z < AbilityGameTestSupport.DEPTH; z++) {
                    if (helper.getBlockState(new BlockPos(x, y, z)).is(Blocks.FIRE)) n++;
                }
            }
        }
        return n;
    }

    private static BenderState state(String family) {
        return freshFireState(MasteryTier.NOVICE, family);
    }

    /** The live constructs of {@code type} cast by {@code caster} (tests of one batch share a level, so filter by owner). */
    private static <T extends com.avatarbending.entity.BendingConstruct> List<T> near(GameTestHelper helper, Class<T> type,
                                                                                    ServerPlayer caster) {
        return helper.getLevel().getEntitiesOfClass(type, new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(64.0),
                c -> caster.getUUID().equals(c.ownerId()));
    }

    // ------------------------------------------------------------------
    // Pillar: the caster looks along +Z at a husk 6 blocks ahead. The first column stands on the husk: it is hurt and
    // lifted (the move's own lift; vanilla's knockback is cancelled). A second husk 3 blocks behind the first (outside the
    // 1.3 radius, and out of the side columns' reach) is neither hurt nor lifted. No fire block is placed, and the
    // columns are gone after their life.
    // Red if FirePillarConstruct stops hurting or lifting, aims off the creature on the look line, or the column is
    // wider than its radius (the far husk is hurt), or a fire block is placed.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firepillar", timeoutTicks = 120)
    public static void pillarHurtsAndLiftsACreatureInsideNotOneThreeBlocksOutside(GameTestHelper helper) throws Exception {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 6, 1, 2, 0f, 0f);
        LivingEntity inside = husk(helper, 6, 8);
        LivingEntity outside = husk(helper, 6, 11);
        float insideStart = inside.getHealth();
        float outsideStart = outside.getHealth();
        AutoCloseable guard = noVanillaKnockback(Set.of(inside, outside));
        helper.assertTrue(cast(caster, state(STREAM), PILLAR, 0f), "setup: the pillar must be accepted");

        double[] maxLift = {0, 0};   // the largest upward velocity seen on the creature inside / outside
        helper.onEachTick(() -> {
            maxLift[0] = Math.max(maxLift[0], inside.getDeltaMovement().y);
            maxLift[1] = Math.max(maxLift[1], outside.getDeltaMovement().y);
        });
        helper.runAfterDelay(8, () -> {
            helper.assertTrue(!near(helper, FirePillarConstruct.class, caster).isEmpty(), "a column stands");
            helper.assertTrue(inside.getHealth() < insideStart, "the creature inside the column is burned");
            helper.assertTrue(maxLift[0] > FirePillarMath.LIFT - 0.1,
                    "and thrown up by the column, best upward velocity " + maxLift[0]);
            helper.assertTrue(outside.getHealth() == outsideStart, "a creature 3 blocks outside is not hurt");
            helper.assertTrue(maxLift[1] < 0.1, "nor lifted, best upward velocity " + maxLift[1]);
        });
        helper.runAfterDelay(FirePillarMath.LIFE_TICKS + 30, () -> {
            try {
                guard.close();
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
            helper.assertTrue(near(helper, FirePillarConstruct.class, caster).isEmpty(), "the columns sink and are gone");
            helper.assertTrue(fireBlocksInTestArea(helper) == 0, "no fire block is left");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // Pillar rules: SHIFT is the variant's input, it has its own cooldown, and a cast with nothing in sight still
    // erupts on the ground at the end of the look (area denial), not in the air.
    // Red if the variant is not resolved from fire_stream + SHIFT, or aimPoint returns a point off the floor.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firepillar", timeoutTicks = 60)
    public static void pillarWithNothingInSightStandsOnTheGround(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 3, 1, 1, 0f, 35f); // looking down at the floor ahead
        BenderState st = state(STREAM);
        helper.assertTrue(com.avatarbending.ability.Abilities.REGISTRY.resolve(STREAM,
                com.avatarbending.ability.AbilityVariant.SHIFT).equals(PILLAR), "SHIFT resolves to the pillar");
        helper.assertTrue(cast(caster, st, PILLAR, 0f), "setup: accepted");
        helper.assertFalse(st.cooldowns().isReady(PILLAR), "the pillar has its own cooldown");
        helper.runAfterDelay(3, () -> {
            List<FirePillarConstruct> columns = near(helper, FirePillarConstruct.class, caster);
            helper.assertTrue(!columns.isEmpty(), "a column stands");
            double floorY = helper.absolutePos(new BlockPos(0, 1, 0)).getY();
            for (FirePillarConstruct c : columns) {
                helper.assertTrue(Math.abs(c.getY() - floorY) < 0.01, "a column stands ON the floor, got y " + c.getY() + " floor " + floorY);
            }
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // Camp ring: a hold of 0.8 is a full hold. The caster stands at (8, 6); one husk 3 blocks off (on the ring's band),
    // one 1 block off (well inside) and one 7 blocks off (well outside). Once the ring has grown, the husk on the band
    // is hurt and thrown outward, the other two are untouched, the kick did not happen in the cast tick, and no fire
    // block is left.
    // Red if the full hold still kicks (the inside husk is hurt at once), the band test is wrong (inside or outside
    // hurt), the push does not point away from the caster, or a fire block is placed.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "campring", timeoutTicks = 160)
    public static void campRingHurtsACreatureCrossingItNotOneWellInsideOrOutside(GameTestHelper helper) throws Exception {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 8, 1, 6, 0f, 0f);
        LivingEntity onBand = husk(helper, 8, 9);
        LivingEntity inside = husk(helper, 8, 7);
        LivingEntity outside = husk(helper, 15, 6);
        float[] start = {onBand.getHealth(), inside.getHealth(), outside.getHealth()};
        AutoCloseable guard = noVanillaKnockback(Set.of(onBand, inside, outside));
        helper.assertTrue(cast(caster, state(RING), RING, BlazingRingCampMath.THRESHOLD), "setup: the full hold must be accepted");
        helper.assertTrue(inside.getHealth() == start[1], "the full hold is not the kick: the creature at 1 block is unhurt");
        helper.assertTrue(near(helper, CampRingConstruct.class, caster).size() == 1, "the ring stands");
        helper.assertTrue(near(helper, CampRingConstruct.class, caster).get(0).baseRadius() == BlazingRingCampMath.MIN_RADIUS,
                "a hold at the threshold gives the smallest ring");

        double[] maxPush = {0};   // the largest +Z velocity seen on the creature on the band
        helper.onEachTick(() -> maxPush[0] = Math.max(maxPush[0], onBand.getDeltaMovement().z));
        helper.runAfterDelay(BlazingRingCampMath.GROW_TICKS + 8, () -> {
            helper.assertTrue(onBand.getHealth() < start[0], "the creature on the band is burned");
            helper.assertTrue(maxPush[0] > BlazingRingCampMath.PUSH - 0.1,
                    "and pushed away from the caster (+Z), best velocity " + maxPush[0]);
            helper.assertTrue(inside.getHealth() == start[1], "a creature well inside the ring is safe");
            helper.assertTrue(outside.getHealth() == start[2], "a creature well outside the ring is untouched");
            try {
                guard.close();
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
            helper.assertTrue(fireBlocksInTestArea(helper) == 0, "the ring places no fire block");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // Camp ring size and cost: a full charge (1.0) gives the 8 block ring, and a held cast costs more chi than a tap.
    // Red if radiusFor is not applied to the construct, or usesCharge is dropped from Blazing Ring.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "campring", timeoutTicks = 40)
    public static void aFullChargeRaisesTheBigRingAndCostsMoreThanATap(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 8, 1, 6, 0f, 0f);
        BenderState held = state(RING);
        float chi = held.chi().get();
        helper.assertTrue(cast(caster, held, RING, 1f), "setup: accepted");
        float heldCost = chi - held.chi().get();
        List<CampRingConstruct> rings = near(helper, CampRingConstruct.class, caster);
        helper.assertTrue(rings.size() == 1 && rings.get(0).baseRadius() == BlazingRingCampMath.MAX_RADIUS,
                "a full charge gives the 8 block ring");

        ServerPlayer tapper = spawnCaster(helper, 2, 1, 6, 0f, 0f);
        BenderState tap = state(RING);
        float chi2 = tap.chi().get();
        helper.assertTrue(cast(tapper, tap, RING, 0f), "setup: the tap is accepted");
        helper.assertTrue(heldCost > chi2 - tap.chi().get(), "a held cast costs more chi than a tap");
        helper.succeed();
    }
}
