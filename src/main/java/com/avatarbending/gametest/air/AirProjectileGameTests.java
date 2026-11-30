package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.avatarbending.entity.fire.FireProjectileConstruct;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.AbilityGameTestSupport.relYAboveSurface;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.caster;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.constructsOf;

/**
 * Plan 4B Task 5: the travelling air current, launched directly (no ability yet). Casters are
 * detached (never in the level, so never hit); yaw 0 faces +Z, yaw 180 faces -Z; feet y = 1, eye
 * y = 2.62 on the stone floor. Each test names the production line that turns it red.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirProjectileGameTests {
    private static final String BATCH = "AirProjectileGameTests";
    private static final ResourceLocation TEST_ID = new ResourceLocation(AvatarBending.MODID, "air_blast");
    private static final ResourceLocation FIRE_ID = new ResourceLocation(AvatarBending.MODID, "fire_fists");

    private AirProjectileGameTests() {}

    private static AirProjectileConstruct.Params.Builder forward() {
        return AirProjectileConstruct.Params.builder(new Vec3(0, 0, 1));
    }

    // Red if: strike() stops calling AirForce.push (the husk is not blown back).
    @GameTest(template = "empty", batch = BATCH)
    public static void aPacketFliesThenKnocksBackOnALaterTick(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer owner = caster(helper, 2, 1, 1, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 7));
        double startZ = husk.getZ();
        AirProjectileConstruct.launch(owner, TEST_ID, owner.getEyePosition().add(0, -0.2, 0.5),
                forward().speed(1.0).range(12).knockback(1.2f, 0.2f).damage(1f).build());
        helper.assertTrue(constructsOf(helper, owner, AirProjectileConstruct.class).size() == 1, "one current in flight");
        helper.assertTrue(husk.getZ() == startZ, "not a laser: nothing moves in the tick of the cast");
        helper.succeedWhen(() -> {
            helper.assertTrue(husk.getZ() > startZ + 0.3, "the husk is blown back along +Z, z " + husk.getZ());
            helper.assertTrue(constructsOf(helper, owner, AirProjectileConstruct.class).isEmpty(), "a non-piercing packet is spent by the hit");
        });
    }

    // Red if: sweepEntities inflates by hitRadius only (drop "+ params.halfWidth()"): the side husks are missed.
    @GameTest(template = "empty", batch = BATCH)
    public static void aPiercingCrescentHitsEveryoneInItsPathOnce(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer owner = caster(helper, 7, 1, 1, 0f, 0f);
        LivingEntity a = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(6, 1, 5));
        LivingEntity b = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 1, 8));
        float ha = a.getHealth(), hb = b.getHealth();
        AirProjectileConstruct.launch(owner, TEST_ID, owner.getEyePosition().add(0, -0.6, 0.5),
                forward().speed(1.2).range(11).size(1.5f, 0.6f).pierce(true).damage(2f).knockback(0.6f, 0.1f)
                        .shape(AirProjectileConstruct.Shape.CRESCENT).build());
        helper.succeedWhen(() -> {
            helper.assertTrue(a.getHealth() < ha && b.getHealth() < hb, "both husks across the crescent's width are struck");
            helper.assertTrue(a.getHealth() >= ha - 2.01f, "each target is struck once, not every tick");
        });
    }

    // Red if: passThrough's AirWorldEdit.cut(...) becomes false (the blade stops at the first log).
    @GameTest(template = "empty", batch = BATCH)
    public static void aBladeCutsTimberWithinItsBudgetAndStopsAtMetal(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer owner = caster(helper, 3, 1, 1, 0f, 0f);
        helper.setBlock(new BlockPos(3, 2, 4), Blocks.OAK_LOG);
        helper.setBlock(new BlockPos(3, 2, 6), Blocks.OAK_LOG);
        helper.setBlock(new BlockPos(3, 2, 8), Blocks.IRON_BLOCK);
        AirProjectileConstruct.launch(owner, TEST_ID, owner.getEyePosition().add(0, -0.3, 0.4),
                forward().speed(1.5).range(11).size(0.3f, 0.1f).cuts(true).editBudget(2).damage(1f)
                        .shape(AirProjectileConstruct.Shape.BLADE).build());
        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getBlockState(new BlockPos(3, 2, 4)).isAir(), "first log cut");
            helper.assertTrue(helper.getBlockState(new BlockPos(3, 2, 6)).isAir(), "second log cut (budget 2)");
            helper.assertTrue(helper.getBlockState(new BlockPos(3, 2, 8)).is(Blocks.IRON_BLOCK), "metal stops it");
            helper.assertTrue(constructsOf(helper, owner, AirProjectileConstruct.class).isEmpty(), "spent at the iron");
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                    new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(16)).isEmpty(), "no drops");
        });
    }

    // Red if: AirWorldEdit.extinguish's "return FireWorldEdit.place(... LIT, false ...)" line returns false
    // (both the hit-block and the swept-path dowse go through it).
    @GameTest(template = "empty", batch = BATCH)
    public static void aGustPutsOutTheCampfireItStrikes(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer owner = caster(helper, 3, 1, 1, 0f, 40f);
        helper.setBlock(new BlockPos(3, 1, 3), Blocks.CAMPFIRE);
        AirProjectileConstruct.launch(owner, TEST_ID, owner.getEyePosition(),
                AirProjectileConstruct.Params.builder(owner.getLookAngle()).speed(0.8).range(8)
                        .gusts(true).editBudget(4).build());
        helper.succeedWhen(() -> helper.assertFalse(helper.getBlockState(new BlockPos(3, 1, 3))
                .getValue(BlockStateProperties.LIT), "the campfire is blown out"));
    }

    // Red if: advance() stops calling moveCarried() (the pie stays where it was).
    @GameTest(template = "empty", batch = BATCH)
    public static void aCarriedItemRidesTheBall(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer owner = caster(helper, 3, 1, 1, 0f, 0f);
        ItemEntity pie = new ItemEntity(helper.getLevel(), owner.getX(), owner.getEyeY(), owner.getZ() + 1,
                new ItemStack(Items.PUMPKIN_PIE));
        pie.setPickUpDelay(200);
        helper.getLevel().addFreshEntity(pie);
        AirProjectileConstruct ball = AirProjectileConstruct.launch(owner, TEST_ID, owner.getEyePosition().add(0, 0, 0.6),
                forward().speed(0.5).range(8).shape(AirProjectileConstruct.Shape.BALL).build());
        ball.carry(pie);
        double startZ = pie.getZ();
        helper.runAtTickTime(helper.getTick() + 6, () -> {
            helper.assertTrue(pie.getZ() > startZ + 1.5, "the item travels inside the ball, z " + startZ + " -> " + pie.getZ());
            pie.discard();
            helper.succeed();
        });
    }

    // Red if: redirect() stops calling configure(...) (the first owner keeps it).
    @GameTest(template = "empty", batch = BATCH)
    public static void aRedirectedCurrentChangesOwnerAndHeading(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer a = caster(helper, 3, 1, 1, 0f, 0f);
        ServerPlayer b = caster(helper, 3, 1, 10, 180f, 0f);
        AirProjectileConstruct c = AirProjectileConstruct.launch(a, TEST_ID, a.getEyePosition().add(0, 0, 0.5),
                forward().speed(0.4).range(12).build());
        c.redirect(new Vec3(0, 0, -1), b);
        helper.assertTrue(b.getUUID().equals(c.ownerId()), "the redirector owns it now");
        helper.assertTrue(c.params().direction().z < -0.99, "it heads back");
        helper.assertTrue(c.lifeTicks() >= 30, "its life restarts with its range, life " + c.lifeTicks());
        c.discard();
        helper.succeed();
    }

    // Red if: constructTick drops "if (scale < 1.0) step = step.scale(scale);" (it overshoots to 5.6).
    // Needs open sky (R-INT-5): the caster stands above the real terrain surface, aimed straight up.
    @GameTest(template = "empty", batch = BATCH)
    public static void anUnhitCurrentFliesExactlyItsRange(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE); // clears leftovers in the plot; the flight itself is above the surface
        int y = relYAboveSurface(helper, 3, 1, 1);
        ServerPlayer owner = caster(helper, 3, y, 1, 0f, -60f);
        Vec3 origin = owner.getEyePosition();
        AirProjectileConstruct c = AirProjectileConstruct.launch(owner, TEST_ID, origin,
                AirProjectileConstruct.Params.builder(new Vec3(0, 1, 0)).speed(0.7).range(5).build());
        double[] last = {origin.y};
        helper.onEachTick(() -> { if (c.isAlive()) last[0] = c.getY(); });
        helper.succeedWhen(() -> {
            helper.assertFalse(c.isAlive(), "it fizzles");
            helper.assertTrue(Math.abs(last[0] - (origin.y + 5)) < 0.05, "it flew exactly 5 blocks, ended at " + (last[0] - origin.y));
        });
    }

    // Drift E21. Red if: canTouch stops letting a deflecting current touch a FireProjectileConstruct, or
    // AirForce.redirectAlong's "fire.absorb()" is removed (the slow fireball outlives the test window).
    @GameTest(template = "empty", batch = BATCH)
    public static void aDeflectingCrescentSwallowsAFireball(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer air = caster(helper, 3, 1, 1, 0f, 0f);
        ServerPlayer fire = caster(helper, 3, 1, 6, 0f, 0f);
        // A slow fireball drifting +Z: 40 ticks of flight left, so only the crescent can end it in time.
        FireProjectileConstruct ball = FireProjectileConstruct.launch(fire, FIRE_ID,
                new FireProjectileConstruct.Params(new Vec3(0, 0, 1), 0.05, 2.0, 0.3f, 0f, 0, 0, 0, VfxRamp.FIRE, 0.5f), 60);
        AirProjectileConstruct.launch(air, TEST_ID, air.getEyePosition().add(0, -0.6, 0.5),
                forward().speed(1.2).range(10).size(1.5f, 0.6f).pierce(true).deflects(true)
                        .shape(AirProjectileConstruct.Shape.CRESCENT).build());
        helper.runAtTickTime(helper.getTick() + 12, () -> {
            helper.assertFalse(ball.isAlive(), "the crescent swallows the fireball (absorb, not a deletion of its flight effect)");
            helper.succeed();
        });
    }

    // Drift E21. Red if: AirForce.redirectAlong stops calling air.redirect(direction, bender).
    @GameTest(template = "empty", batch = BATCH)
    public static void aDeflectingCrescentTurnsAnotherBendersCurrent(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer a = caster(helper, 3, 1, 1, 0f, 0f);
        ServerPlayer b = caster(helper, 3, 1, 10, 180f, 0f);
        AirProjectileConstruct incoming = AirProjectileConstruct.launch(b, TEST_ID, b.getEyePosition(),
                AirProjectileConstruct.Params.builder(new Vec3(0, 0, -1)).speed(0.1).range(8).build());
        AirProjectileConstruct.launch(a, TEST_ID, a.getEyePosition().add(0, -0.6, 0.5),
                forward().speed(1.2).range(11).size(1.5f, 0.6f).pierce(true).deflects(true)
                        .shape(AirProjectileConstruct.Shape.CRESCENT).build());
        helper.succeedWhen(() -> {
            helper.assertTrue(a.getUUID().equals(incoming.ownerId()), "the crescent's bender owns the turned current");
            helper.assertTrue(incoming.params().direction().z > 0.99, "it now flies the crescent's way");
        });
    }
}
