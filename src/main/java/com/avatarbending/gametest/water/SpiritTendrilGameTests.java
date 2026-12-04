package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.water.LunarEclipseSchedule;
import com.avatarbending.core.water.SpiritTendrilRules;
import com.avatarbending.core.water.WaterProfiles;
import com.avatarbending.entity.water.SpiritKoi;
import com.avatarbending.entity.water.SpiritTendrilConstruct;
import com.avatarbending.registry.WaterWorldEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/**
 * The Ocean Spirit's tendril (round-2 item 16), through the real koi: harming Tui or La raises a tendril from the
 * nearest water within 16 blocks that wraps the offender for 1.5 s and pulls them 4 to 6 blocks toward the water; no
 * water in range means no tendril; creative players are never dragged; the eclipse still happens.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class SpiritTendrilGameTests {
    /** Every test that raises, or must not find, water has a batch of its own: batches run one after another, so no
     *  neighbouring test's pool is within the 16 blocks the tendril searches. */
    public static final String BATCH_DRAG = "spirit_tendril_drag";
    public static final String BATCH_NEAREST = "spirit_tendril_nearest";
    public static final String BATCH_NO_WATER = "spirit_tendril_no_water";
    public static final String BATCH_RANGE = "spirit_tendril_range";
    public static final String BATCH_NO_DRAG = "spirit_tendril_no_drag";

    private SpiritTendrilGameTests() {}

    private static List<SpiritTendrilConstruct> tendrils(GameTestHelper h) {
        return h.getLevel().getEntitiesOfClass(SpiritTendrilConstruct.class, testBox(h).inflate(4), e -> e.isAlive());
    }

    private static void arena(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        for (int x = 0; x < WIDTH; x++) for (int z = 0; z < DEPTH; z++) h.setBlock(x, 6, z, Blocks.STONE);
    }

    /** A pool sunk into the floor (water at y = 0, stone under it), so nothing blocks a body pulled across it. */
    private static void sunkPool(GameTestHelper h, int x0, int z0, int x1, int z1) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                h.setBlock(x, -1, z, Blocks.STONE);
                h.setBlock(x, 0, z, Blocks.WATER);
            }
        }
    }

    private static void harmAKoi(GameTestHelper h, ServerPlayer offender) {
        SpiritKoi koi = h.spawn(WaterWorldEntities.SPIRIT_KOI.get(), new BlockPos(1, 1, 10));
        koi.hurt(h.getLevel().damageSources().playerAttack(offender), 4.0f);
    }

    @GameTest(template = TEMPLATE, batch = BATCH_DRAG, timeoutTicks = 160)
    public static void harmingAKoiRaisesATendrilThatDragsTheOffenderInto(GameTestHelper h) {
        arena(h);
        sunkPool(h, 9, 2, 13, 5);
        ServerPlayer offender = caster(h, 3, 1, 3, 0f, 0f);
        Vec3 start = offender.position();
        h.assertTrue(tendrils(h).isEmpty(), "setup: no tendril yet");
        harmAKoi(h, offender);
        h.startSequence().thenExecute(() -> {
            List<SpiritTendrilConstruct> all = tendrils(h);
            h.assertTrue(all.size() == 1, "one tendril rises, got " + all.size());
            SpiritTendrilConstruct t = all.get(0);
            Vec3 rel = h.relativeVec(t.position());
            h.assertTrue(rel.x >= 9 && rel.x <= 14 && rel.z >= 2 && rel.z <= 6,
                    "it rises from the pool, not from where the offender stands, got " + rel);
            h.assertTrue(Math.abs(rel.x - 9.5) < 0.01, "from the water nearest the offender (x 9.5), got " + rel.x);
            h.assertTrue(t.isOwnedBy(offender), "it is raised against the offender");
            h.assertTrue(t.pullTotal() >= 4.0 && t.pullTotal() <= 6.0, "a pull of 4 to 6 blocks, got " + t.pullTotal());
            double eclipseDay = LunarEclipseSchedule.nextFullMoonDay(h.getLevel().getDayTime());
            h.assertTrue(WaterProfiles.get(offender).getEclipseStrippedUntilDay() == eclipseDay,
                    "the eclipse still strips bending until the next full moon");
            h.assertTrue(offender.hasEffect(MobEffects.DARKNESS), "Darkness still falls");
        }).thenExecuteAfter(SpiritTendrilRules.RISE_TICKS + SpiritTendrilRules.WRAP_TICKS - 4, () -> {
            // Still in the wrap: held where they stood.
            h.assertTrue(offender.position().distanceTo(start) < 0.5,
                    "wrapped and held for 1.5 s, moved " + offender.position().distanceTo(start));
            h.assertTrue(tendrils(h).size() == 1, "the tendril is still up");
        }).thenWaitUntil(() -> h.assertTrue(tendrils(h).isEmpty(), "the tendril lets go and sinks"))
                .thenExecute(() -> {
                    Vec3 end = offender.position();
                    double moved = Math.hypot(end.x - start.x, end.z - start.z);
                    h.assertTrue(moved >= 3.9 && moved <= 6.1, "pulled 4 to 6 blocks, moved " + moved);
                    h.assertTrue(end.x > start.x + 3.5, "pulled toward the water (+x), dx " + (end.x - start.x));
                    double before = Math.max(0, 9.5 - start.x), after = Math.max(0, 9.5 - end.x);
                    h.assertTrue(after < before - 3.5 || after < 0.6, "4 to 6 blocks closer to / in the water");
                }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_NEAREST, timeoutTicks = 160)
    public static void theTendrilRisesFromTheNearestOfTwoPools(GameTestHelper h) {
        arena(h);
        sunkPool(h, 0, 9, 3, 11); // 6 blocks from the offender
        sunkPool(h, 13, 2, 15, 4); // 10 blocks away
        ServerPlayer offender = caster(h, 8, 1, 3, 0f, 0f);
        harmAKoi(h, offender);
        h.startSequence().thenExecute(() -> {
            List<SpiritTendrilConstruct> all = tendrils(h);
            h.assertTrue(all.size() == 1, "one tendril, got " + all.size());
            Vec3 rel = h.relativeVec(all.get(0).position());
            h.assertTrue(rel.x >= 13 && rel.x <= 16, "the nearer pool is the one at x 13-15 (5 away), got " + rel);
        }).thenExecute(() -> tendrils(h).forEach(SpiritTendrilConstruct::discard)).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_NO_WATER)
    public static void noWaterWithinRangeMeansNoTendrilAndTheRestOfTheRiteStands(GameTestHelper h) {
        arena(h);
        ServerPlayer offender = caster(h, 3, 1, 3, 0f, 0f);
        Vec3 start = offender.position();
        harmAKoi(h, offender);
        h.startSequence().thenExecute(() -> {
            h.assertTrue(tendrils(h).isEmpty(), "no water, no tendril");
            h.assertTrue(WaterProfiles.get(offender).getEclipseStrippedUntilDay()
                    == LunarEclipseSchedule.nextFullMoonDay(h.getLevel().getDayTime()), "the eclipse still strips bending");
            h.assertTrue(offender.hasEffect(MobEffects.DARKNESS), "Darkness still falls");
        }).thenExecuteAfter(60, () -> {
            h.assertTrue(offender.position().distanceTo(start) < 0.5, "nothing drags the offender");
            h.assertTrue(tendrils(h).isEmpty(), "still no tendril");
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_RANGE)
    public static void waterBeyondSixteenBlocksIsOutOfReach(GameTestHelper h) {
        arena(h);
        sunkPool(h, 0, 0, 0, 0);
        Vec3 far = SpiritTendrilConstruct.findWater(h.getLevel(), h.absoluteVec(new Vec3(0.5 + 17, 1, 0.5)));
        h.assertTrue(far == null, "water 17 blocks away is not found, got " + far);
        Vec3 near = SpiritTendrilConstruct.findWater(h.getLevel(), h.absoluteVec(new Vec3(0.5 + 15, 1, 0.5)));
        h.assertTrue(near != null, "water 15 blocks away is found");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_NO_DRAG, timeoutTicks = 120)
    public static void aCreativePlayerIsNotDragged(GameTestHelper h) {
        arena(h);
        sunkPool(h, 9, 2, 13, 5);
        ServerPlayer offender = caster(h, 3, 1, 3, 0f, 0f);
        offender.setGameMode(GameType.CREATIVE);
        Vec3 start = offender.position();
        harmAKoi(h, offender);
        h.startSequence().thenExecute(() -> {
            h.assertTrue(tendrils(h).isEmpty(), "no tendril is raised against a creative player");
            h.assertTrue(WaterProfiles.get(offender).getEclipseStrippedUntilDay()
                    == LunarEclipseSchedule.nextFullMoonDay(h.getLevel().getDayTime()), "the eclipse still happens");
        }).thenExecuteAfter(SpiritTendrilRules.lifeTicks() + 4, () ->
                h.assertTrue(offender.position().distanceTo(start) < 0.5, "not dragged"))
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_NO_DRAG, timeoutTicks = 120)
    public static void aSpectatorIsNotDragged(GameTestHelper h) {
        arena(h);
        sunkPool(h, 9, 2, 13, 5);
        ServerPlayer offender = caster(h, 3, 1, 3, 0f, 0f);
        offender.setGameMode(GameType.SPECTATOR);
        Vec3 start = offender.position();
        harmAKoi(h, offender);
        h.startSequence().thenExecute(() -> h.assertTrue(tendrils(h).isEmpty(), "no tendril against a spectator"))
                .thenExecuteAfter(SpiritTendrilRules.lifeTicks() + 4, () ->
                        h.assertTrue(offender.position().distanceTo(start) < 0.5, "not dragged"))
                .thenSucceed();
    }
}
