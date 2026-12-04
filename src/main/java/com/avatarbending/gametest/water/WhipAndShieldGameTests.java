package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.water.ArmBinding;
import com.avatarbending.ability.water.WaterBullet;
import com.avatarbending.ability.water.WaterCast;
import com.avatarbending.ability.water.WaterShield;
import com.avatarbending.ability.water.WaterStrikes;
import com.avatarbending.core.water.WaterAbilityIds;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.IceMeltData;
import com.avatarbending.core.water.IceMeltTicker;
import com.avatarbending.core.water.PhaseChangeRules;
import com.avatarbending.core.water.ShieldMath;
import com.avatarbending.core.water.WaterChiConditions;
import com.avatarbending.core.water.WaterChiSampler;
import com.avatarbending.core.water.WaterPassives;
import com.avatarbending.core.water.WaterWhipRules;
import com.avatarbending.ability.water.WaterWorldEdit;
import com.avatarbending.entity.fire.FireProjectileConstruct;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.entity.water.WaterMassConstruct;
import com.avatarbending.entity.water.WaterWardConstruct;
import com.avatarbending.gametest.AbilityGameTestSupport;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/**
 * #3 Water Whip and #4 Water Shield (Plan D Task 9), plus the push-and-pull passive, every cast
 * through {@code AbilityCaster.tryCast}: L, hold L, R and shift of both families; the phase-change
 * rule (R freezes the standing disc into a wall of real ice on the D2 timer); the canon caveat (a
 * tapped shield only slows an arrow and lets a fireball through, a compressed one turns both);
 * push-and-pull (a block opens the window, the next offensive cast is cheaper and harder and closes
 * it); the strike beat (whip and ward land when the clip's arm does, {@link WaterStrikes}); and the
 * refusals (arms bound, no source). Own batch with its own restore (R-INT-6).
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WhipAndShieldGameTests {
    public static final String BATCH_WHIP_SHIELD = "water_whip_shield";

    private WhipAndShieldGameTests() {}

    @AfterBatch(batch = BATCH_WHIP_SHIELD)
    public static void afterBatch(ServerLevel level) {
        level.setDayTime(ordinaryDayTime());
        level.setWeatherParameters(6000, 0, false, false);
        level.setRainLevel(0f);
        level.setThunderLevel(0f);
        IceMeltData.get(level).clear();
    }

    /** A gravity-free, unowned arrow at a test-relative position. */
    static Arrow arrow(GameTestHelper h, double x, double y, double z, Vec3 velocity) {
        Arrow arrow = EntityType.ARROW.create(h.getLevel());
        h.assertTrue(arrow != null, "setup: arrow");
        Vec3 abs = h.absoluteVec(new Vec3(x, y, z));
        arrow.moveTo(abs.x, abs.y, abs.z, 0f, 0f);
        arrow.setNoGravity(true);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        arrow.setDeltaMovement(velocity);
        h.getLevel().addFreshEntity(arrow);
        return arrow;
    }

    /** Ticks after a cast by which its strike has landed (the clip's strike beat, plus a tick of slack). */
    static int strike(String name) {
        return WaterStrikes.strikeTicks(WaterAbilityIds.id(name)) + 2;
    }

    /** Ticks after a cast by which a lash has struck AND its tip has run the longest whip (the lash travels, spec 1.2). */
    static int whipLands() {
        return WaterStrikes.strikeTicks(WaterAbilityIds.id("water_whip")) + WaterWhipRules.travelTicks(WaterWhipRules.MAX_REACH) + 2;
    }

    private static void clearWards(GameTestHelper h) {
        inTest(h, WaterWardConstruct.class).forEach(WaterWardConstruct::discard);
    }

    // ------------------------------------------------------------------ #3 Water Whip

    @GameTest(template = TEMPLATE, batch = BATCH_WHIP_SHIELD)
    public static void waterWhipLashesATarget(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 7, 1, 8, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_whip");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 6));
        float before = zombie.getHealth();
        h.assertTrue(cast(caster, state, "water_whip", 0f), "the lash must be accepted");
        h.assertTrue(WaterStrikes.strikeTicks(WaterAbilityIds.id("water_whip")) > 0, "setup: Single Whip has a strike beat");
        h.assertTrue(zombie.getHealth() == before, "the lash lands on the clip's strike, not before the arm moves");
        h.runAfterDelay(whipLands(), () -> {
            h.assertTrue(zombie.getHealth() < before, "the whip must hit a zombie 4 blocks away");
            h.assertTrue(zombie.getDeltaMovement().z > 0, "the crack drives it away from the bender");
            h.succeed();
        });
    }

    // Red if hold L stops lengthening the whip (WaterWhipRules.reach ignores the charge).
    @GameTest(template = TEMPLATE, batch = BATCH_WHIP_SHIELD)
    public static void holdLIsALongerWhip(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 6, 1, 9, 1);
        // Two benders in their own lanes (a test player's cooldowns never tick: one cast each).
        ServerPlayer tapper = caster(h, 2, 1, 1, 0f, 0f);
        ServerPlayer holder = caster(h, 12, 1, 1, 0f, 0f);
        BenderState tapState = water(tapper, MasteryTier.NOVICE, "water_whip");
        BenderState holdState = water(holder, MasteryTier.NOVICE, "water_whip");
        // 8 blocks out: past a tap's reach, inside a full hold's.
        Zombie far1 = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 9));
        Zombie far2 = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(12, 1, 9));
        float h1 = far1.getHealth(), h2 = far2.getHealth();
        h.assertTrue(cast(tapper, tapState, "water_whip", 0f), "a tap must be accepted");
        h.assertTrue(cast(holder, holdState, "water_whip", 1f), "a hold must be accepted");
        h.runAfterDelay(whipLands(), () -> {
            h.assertTrue(far1.getHealth() == h1, "a tapped whip (reach " + WaterWhipRules.reach(0f) + ") must fall short");
            h.assertTrue(far2.getHealth() < h2, "hold L: a longer whip (reach " + WaterWhipRules.reach(1f) + ") reaches it");
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_WHIP_SHIELD)
    public static void iceWhipPullsTheTargetIn(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 7, 1, 8, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_whip");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 9));
        float before = zombie.getHealth();
        h.assertTrue(cast(caster, state, "water_whip_ice", 0f), "R must be accepted");
        h.runAfterDelay(strike("water_whip_ice"), () -> {
            h.assertTrue(zombie.getHealth() < before, "the ice end strikes");
            h.assertTrue(zombie.getDeltaMovement().z < -0.2,
                    "the frozen whip end must haul the target toward the bender, v=" + zombie.getDeltaMovement());
            h.assertTrue(zombie.getTicksFrozen() > 0, "the far end freezes around the target");
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_WHIP_SHIELD)
    public static void waterKickStillWorksWithArmsBound(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 7, 1, 8, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_whip");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 5));
        float before = zombie.getHealth();
        ArmBinding.bind(caster, 200);
        h.assertFalse(cast(caster, state, "water_whip", 0f), "arms bound: the arm lash is refused");
        h.assertFalse(cast(caster, state, "water_whip_ice", 0f), "arms bound: the ice whip is refused");
        h.assertTrue(zombie.getHealth() == before, "setup: nothing hit yet");
        h.assertTrue(cast(caster, state, "water_whip_kick", 0f), "arms bound: the kick is lower-body bending (D6)");
        h.runAfterDelay(strike("water_whip_kick"), () -> {
            h.assertTrue(zombie.getHealth() < before, "the low stream must hit");
            h.succeed();
        });
    }

    // The kick's stream runs along the ground and puts out the fire on its path.
    @GameTest(template = TEMPLATE, batch = BATCH_WHIP_SHIELD)
    public static void waterKickDousesFireAlongTheGround(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 7, 1, 8, 2);
        h.setBlock(2, 1, 6, Blocks.FIRE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_whip");
        h.assertTrue(h.getBlockState(new BlockPos(2, 1, 6)).is(Blocks.FIRE), "setup: fire on the path");
        h.assertTrue(cast(caster, state, "water_whip_kick", 0f), "the kick must be accepted");
        h.runAfterDelay(strike("water_whip_kick"), () -> {
            h.assertFalse(h.getBlockState(new BlockPos(2, 1, 6)).is(Blocks.FIRE), "the stream must douse the fire");
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_WHIP_SHIELD)
    public static void noSourceRefusesTheWhipAndTheShield(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        // Well above the real terrain surface (the plot is underground, with aquifers nearby).
        ServerPlayer far = caster(h, 14, AbilityGameTestSupport.relYAboveSurface(h, 14, 10, 12), 10, 0f, 0f);
        BenderState state = water(far, MasteryTier.NOVICE, "water_whip", "water_shield");
        float chi = state.chi().get();
        h.assertFalse(cast(far, state, "water_whip", 0f), "no water in reach: no whip");
        h.assertFalse(cast(far, state, "water_shield", 1f), "no water in reach: no shield");
        h.assertTrue(state.chi().get() == chi, "a refusal spends nothing");
        h.succeed();
    }

    // ------------------------------------------------------------------ #4 Water Shield

    @GameTest(template = TEMPLATE, batch = BATCH_WHIP_SHIELD)
    public static void compressedShieldDeflectsAndOpensPushPull(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 7, 1, 8, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_shield");
        h.assertTrue(cast(caster, state, "water_shield", 1f), "a held (compressed) shield must be accepted");
        Arrow[] arrow = new Arrow[1];
        WaterWardConstruct[] disc = new WaterWardConstruct[1];
        h.startSequence().thenExecuteAfter(strike("water_shield"), () -> {
            List<WaterWardConstruct> wards = inTest(h, WaterWardConstruct.class);
            h.assertTrue(wards.size() == 1, "one shield disc");
            disc[0] = wards.get(0);
            h.assertTrue(disc[0].kind() == WaterWardConstruct.Kind.DISC && disc[0].blocks(), "a compressed disc");
            h.assertTrue(disc[0].lifeTicks() >= ShieldMath.discLifeTicks(1f) - 2, "the hold sustains it, life " + disc[0].lifeTicks());
            h.assertFalse(WaterCast.pushPullOpen(caster), "setup: no window before a block");
            arrow[0] = arrow(h, 2.5, 2.6, 10.5, new Vec3(0, 0, -1.2));
        }).thenWaitUntil(() -> {
            h.assertTrue(disc[0].deflectedCount() == 1, "the compressed disc must deflect the arrow");
            h.assertTrue(arrow[0].getDeltaMovement().z > 0, "the arrow must be turned back");
            h.assertTrue(arrow[0].getOwner() == caster, "turned around: it is the bender's attack now");
            h.assertTrue(WaterCast.pushPullOpen(caster), "a deflection opens the push-and-pull window");
        }).thenExecute(() -> clearWards(h)).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_WHIP_SHIELD)
    public static void uncompressedShieldBlocksLittle(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 7, 1, 8, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_shield");
        h.assertTrue(cast(caster, state, "water_shield", 0f), "a tapped shield must be accepted");
        Arrow[] arrow = new Arrow[1];
        WaterWardConstruct[] disc = new WaterWardConstruct[1];
        h.startSequence().thenExecuteAfter(strike("water_shield"), () -> {
            disc[0] = inTest(h, WaterWardConstruct.class).get(0);
            arrow[0] = arrow(h, 2.5, 2.6, 10.5, new Vec3(0, 0, -1.2));
        }).thenWaitUntil(() -> {
            h.assertTrue(disc[0].slowedCount() == 1, "the arrow must pass through the uncompressed disc");
            h.assertTrue(disc[0].deflectedCount() == 0, "spec #4 caveat: an uncompressed shield does not stop it");
            h.assertTrue(arrow[0].getDeltaMovement().z < 0 && arrow[0].getDeltaMovement().z > -1.2,
                    "the arrow keeps coming, a little slower: " + arrow[0].getDeltaMovement());
            h.assertFalse(WaterCast.pushPullOpen(caster), "nothing was blocked: no push-and-pull");
        }).thenExecute(() -> clearWards(h)).thenSucceed();
    }

    private static FireProjectileConstruct.Params fireball(Vec3 direction) {
        return new FireProjectileConstruct.Params(direction, 2.5, 30.0, 0.5f, 4f, 2, 0, 0, VfxRamp.FIRE, 0.5f);
    }

    // Katara's hasty shield at the Spirit Oasis: a tapped disc does not stop a firebender's fireball,
    // which hits the husk standing between the bender and the disc; a compressed disc swallows it.
    @GameTest(template = TEMPLATE, batch = BATCH_WHIP_SHIELD)
    public static void onlyACompressedShieldStopsTheFire(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 6, 1, 9, 1);
        ServerPlayer hasty = caster(h, 3, 1, 2, 0f, 0f);
        ServerPlayer braced = caster(h, 12, 1, 2, 0f, 0f);
        ServerPlayer attacker1 = caster(h, 3, 1, 11, 180f, 0f);
        ServerPlayer attacker2 = caster(h, 12, 1, 11, 180f, 0f);
        BenderState s1 = water(hasty, MasteryTier.NOVICE, "water_shield");
        BenderState s2 = water(braced, MasteryTier.NOVICE, "water_shield");
        LivingEntity husk1 = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 3));
        LivingEntity husk2 = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(12, 1, 3));
        float start1 = husk1.getHealth(), start2 = husk2.getHealth();
        h.assertTrue(cast(hasty, s1, "water_shield", 0f), "setup: the hasty shield");
        h.assertTrue(cast(braced, s2, "water_shield", 1f), "setup: the compressed shield");
        ResourceLocation fists = new ResourceLocation(AbilityGameTestSupport.FIRE_FISTS_ID);
        FireProjectileConstruct[] balls = new FireProjectileConstruct[2];
        h.runAfterDelay(strike("water_shield"), () -> {
            h.assertTrue(inTest(h, WaterWardConstruct.class).size() == 2, "setup: both discs stand");
            balls[0] = FireProjectileConstruct.launch(attacker1, fists, fireball(new Vec3(0, 0, -1)), 30);
            balls[1] = FireProjectileConstruct.launch(attacker2, fists, fireball(new Vec3(0, 0, -1)), 30);
        });
        h.runAfterDelay(strike("water_shield") + 12L, () -> {
            FireProjectileConstruct ball1 = balls[0], ball2 = balls[1];
            h.assertTrue(husk1.getHealth() < start1, "the hasty shield did not stop the fire (spec #4 caveat)");
            h.assertTrue(ball2.isRemoved() && husk2.getHealth() == start2 && !husk2.isOnFire(),
                    "the compressed shield swallows the fireball (removed " + ball2.isRemoved() + ")");
            h.assertTrue(WaterCast.pushPullOpen(braced), "blocking opens push-and-pull");
            h.assertFalse(WaterCast.pushPullOpen(hasty), "...not for the shield that failed");
            ball1.discard();
            clearWards(h);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_WHIP_SHIELD)
    public static void sphereShieldDeflectsFromBehind(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 7, 1, 8, 2);
        ServerPlayer caster = caster(h, 2, 1, 6, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_shield");
        h.assertTrue(cast(caster, state, "water_shield_sphere", 0f), "shift must be accepted");
        Arrow[] arrow = new Arrow[1];
        WaterWardConstruct[] sphere = new WaterWardConstruct[1];
        h.startSequence().thenExecuteAfter(strike("water_shield_sphere"), () -> {
            sphere[0] = inTest(h, WaterWardConstruct.class).get(0);
            h.assertTrue(sphere[0].kind() == WaterWardConstruct.Kind.SPHERE, "a sphere enclosing the bender");
            arrow[0] = arrow(h, 2.5, 2.2, 0.5, new Vec3(0, 0, 1.2));
        }).thenWaitUntil(() -> {
            h.assertTrue(sphere[0].deflectedCount() == 1, "the sphere encloses the bender: attacks from behind are turned");
            h.assertTrue(arrow[0].getDeltaMovement().z < 0, "the arrow is sent back the way it came");
        }).thenExecute(() -> clearWards(h)).thenSucceed();
    }

    // The phase-change rule: R freezes the standing disc into a standing wall of real ice blocks that
    // melts on the D2 timer (a Novice's ice lasts at most its freeze lifetime).
    @GameTest(template = TEMPLATE, batch = BATCH_WHIP_SHIELD, timeoutTicks = 1200)
    public static void rFreezesTheShieldIntoARealIceWallThatMelts(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 12, 1, 13, 2);
        ServerPlayer caster = caster(h, 6, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_shield");
        h.assertTrue(cast(caster, state, "water_shield", 1f), "setup: a standing disc");
        BlockPos from = new BlockPos(5, 1, 5), to = new BlockPos(7, 3, 5);
        h.startSequence().thenExecuteAfter(strike("water_shield"), () -> {
            h.assertTrue(inTest(h, WaterWardConstruct.class).size() == 1, "setup: one disc");
            h.assertTrue(cast(caster, state, "water_shield_ice_wall", 0f), "R must be accepted");
        }).thenExecuteAfter(strike("water_shield_ice_wall"), () -> wallStandsThenMelts(h, from, to)).thenIdle(1);
    }

    private static void wallStandsThenMelts(GameTestHelper h, BlockPos from, BlockPos to) {
        h.assertTrue(inTest(h, WaterWardConstruct.class).isEmpty(), "the disc became the wall");
        int ice = countBlocks(h, Blocks.ICE, from, to);
        h.assertTrue(ice == 9, "R must raise a 3x3 wall of real ice at z=5, found " + ice);
        IceMeltData melts = IceMeltData.get(h.getLevel());
        for (BlockPos p : BlockPos.betweenClosed(from, to)) {
            h.assertTrue(melts.isScheduled(h.absolutePos(p)), "D2: every wall block is on the melt timer, " + p);
        }
        PhaseChangeRules.Freeze novice = PhaseChangeRules.freezeFor(MasteryTier.NOVICE, false);
        int delay = WaterWorldEdit.meltDelay(WaterWorldEdit.temperatureAt(h.getLevel(), h.absolutePos(new BlockPos(6, 1, 5))),
                false, novice, WaterWorldEdit.NO_CAP);
        h.assertTrue(delay <= novice.lifetimeTicks(), "setup: a Novice wall melts within its freeze lifetime, " + delay);
        h.runAfterDelay(delay + 2L * IceMeltTicker.PERIOD_TICKS + 5, () -> {
            int left = countBlocks(h, Blocks.ICE, from, to);
            h.assertTrue(left == 0, "the ice wall must have melted back to air, " + left + " blocks left");
            h.succeed();
        });
    }

    // Without a disc the wall rises three blocks ahead, and never inside a creature.
    @GameTest(template = TEMPLATE, batch = BATCH_WHIP_SHIELD)
    public static void theIceWallNeverEntombsACreature(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 12, 1, 13, 2);
        ServerPlayer caster = caster(h, 6, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_shield");
        Pig pig = h.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(6, 1, 5));
        h.assertTrue(cast(caster, state, "water_shield_ice_wall", 0f), "R must be accepted");
        h.assertTrue(countBlocks(h, Blocks.ICE, new BlockPos(5, 1, 5), new BlockPos(7, 3, 5)) == 0,
                "the wall sets on the clip's strike, not at the press");
        h.runAfterDelay(strike("water_shield_ice_wall"), () -> {
            int ice = countBlocks(h, Blocks.ICE, new BlockPos(5, 1, 5), new BlockPos(7, 3, 5));
            h.assertTrue(ice >= 6 && ice < 9, "the wall stands round the pig, found " + ice);
            h.assertFalse(h.getBlockState(new BlockPos(6, 1, 5)).is(Blocks.ICE), "no ice inside the pig");
            h.assertTrue(pig.isAlive(), "the pig is not entombed");
            h.succeed();
        });
    }

    // ------------------------------------------------------------------ push and pull

    @GameTest(template = TEMPLATE, batch = BATCH_WHIP_SHIELD)
    public static void pushPullWindowCheapensAndIsConsumedByTheNextAttack(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 7, 1, 8, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_bullet");
        WaterCast.openPushPullWindow(caster);
        float lunar = WaterChiConditions.costMultiplier(WaterChiSampler.inputsFor(caster));
        float before = state.chi().get();
        h.assertTrue(cast(caster, state, "water_bullet", 0f), "the counter-attack must be accepted");
        float spent = before - state.chi().get();
        float expected = WaterBullet.DRIVE.chiCost() * lunar * WaterPassives.pushPullCostMultiplier(true);
        h.assertTrue(Math.abs(spent - expected) < 1e-3f, "cost must be discounted: spent " + spent + ", expected " + expected);
        h.assertFalse(WaterCast.pushPullOpen(caster), "the offensive cast consumes the window");
        h.succeed();
    }

    // The window also makes the counter hit harder: the same lash on the same animal, with and without it.
    @GameTest(template = TEMPLATE, batch = BATCH_WHIP_SHIELD)
    public static void theCounterAttackHitsHarder(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 6, 1, 9, 1);
        ServerPlayer plain = caster(h, 2, 1, 1, 0f, 16f); // looking down at a pig
        ServerPlayer counter = caster(h, 12, 1, 1, 0f, 16f);
        BenderState s1 = water(plain, MasteryTier.NOVICE, "water_whip");
        BenderState s2 = water(counter, MasteryTier.NOVICE, "water_whip");
        Pig pig1 = h.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(2, 1, 5));
        Pig pig2 = h.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(12, 1, 5));
        float a = pig1.getHealth(), b = pig2.getHealth();
        WaterCast.openPushPullWindow(counter);
        h.assertTrue(cast(plain, s1, "water_whip", 0f), "plain lash");
        h.assertTrue(cast(counter, s2, "water_whip", 0f), "counter lash");
        h.assertFalse(WaterCast.pushPullOpen(counter), "the window is spent by the cast");
        h.runAfterDelay(whipLands(), () -> {
            float plainHit = a - pig1.getHealth(), counterHit = b - pig2.getHealth();
            h.assertTrue(plainHit > 0, "setup: the plain lash hits");
            float ratio = counterHit / plainHit;
            h.assertTrue(Math.abs(ratio - WaterPassives.pushPullDamageMultiplier(true)) < 0.02f,
                    "push and pull: the counter hits " + WaterPassives.pushPullDamageMultiplier(true) + "x, got " + ratio);
            h.succeed();
        });
    }

    // A shield is not an attack: casting it does not spend an open window.
    @GameTest(template = TEMPLATE, batch = BATCH_WHIP_SHIELD)
    public static void raisingAShieldKeepsTheWindowOpen(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 7, 1, 8, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_shield");
        WaterCast.openPushPullWindow(caster);
        float before = state.chi().get();
        h.assertTrue(cast(caster, state, "water_shield_sphere", 0f), "the sphere must be accepted");
        float lunar = WaterChiConditions.costMultiplier(WaterChiSampler.inputsFor(caster));
        h.assertTrue(Math.abs((before - state.chi().get()) - WaterShield.SPHERE.chiCost() * lunar) < 1e-3f,
                "a defensive cast pays full price");
        h.assertTrue(WaterCast.pushPullOpen(caster), "the window waits for the next attack");
        h.runAfterDelay(strike("water_shield_sphere"), () -> {
            clearWards(h);
            h.succeed();
        });
    }

    // Dropped strikes (I2): the bender is removed before the beat; nothing lands and the cast is refunded.
    private static void droppedStrikeRefunds(GameTestHelper h, String name) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 2, 5, 3, 6);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 30f);
        BenderState state = water(caster, MasteryTier.NOVICE, name);
        String id = WaterAbilityIds.id(name);
        float chi0 = state.chi().get();
        h.assertTrue(cast(caster, state, name, 0f), "the cast must be accepted");
        h.assertTrue(state.chi().get() < chi0 && state.cooldowns().remaining(id) > 0, "setup: the cast cost chi and cooldown");
        caster.discard();
        h.runAfterDelay(strike(name), () -> {
            h.assertTrue(inTest(h, WaterConstruct.class).isEmpty(), "no construct may exist");
            h.assertTrue(state.chi().get() == chi0, "the chi must be refunded: " + state.chi().get() + " of " + chi0);
            h.assertTrue(state.cooldowns().remaining(id) == 0, "the cooldown must be cleared");
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_WHIP_SHIELD)
    public static void aDroppedWhipLashIsRefunded(GameTestHelper h) {
        droppedStrikeRefunds(h, "water_whip");
    }

    @GameTest(template = TEMPLATE, batch = BATCH_WHIP_SHIELD)
    public static void aDroppedWardIsRefunded(GameTestHelper h) {
        droppedStrikeRefunds(h, "water_shield");
    }

    // ------------------------------------------------------------------ fight feel 2.2: the water flows

    // Red if the lash is hit-scan: the target must be untouched on the strike tick and for the first ticks of the
    // tip's run, and hit only after the tip has travelled the distance (spec 1.2).
    @GameTest(template = TEMPLATE, batch = BATCH_WHIP_SHIELD)
    public static void whipHitsOnlyAfterTheTipHasTravelled(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 7, 1, 8, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_whip");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 7)); // 5 blocks away
        float before = zombie.getHealth();
        int strike = WaterStrikes.strikeTicks(WaterAbilityIds.id("water_whip"));
        int arrival = WaterWhipRules.arrivalTick(5.0);
        h.assertTrue(arrival >= 3, "setup: a 5 block lash needs several ticks, " + arrival);
        h.assertTrue(cast(caster, state, "water_whip", 0f), "the lash must be accepted");
        h.assertTrue(zombie.getHealth() == before, "not on the cast tick");
        h.runAfterDelay(strike, () -> h.assertTrue(zombie.getHealth() == before, "not on the strike tick: the tip is still in the hand"));
        h.runAfterDelay(strike + arrival - 1L, () -> h.assertTrue(zombie.getHealth() == before,
                "not before the tip has run the distance (tick " + (strike + arrival - 1) + ")"));
        h.runAfterDelay(strike + arrival + 2L, () -> {
            h.assertTrue(zombie.getHealth() < before, "hit once the tip arrives");
            h.succeed();
        });
    }

    // Red if a wall does not stop the lash: the zombie behind it must be unharmed.
    @GameTest(template = TEMPLATE, batch = BATCH_WHIP_SHIELD)
    public static void whipIsStoppedByAWall(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 7, 1, 8, 2);
        for (int x = 0; x <= 4; x++) for (int y = 1; y <= 4; y++) h.setBlock(x, y, 4, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_whip");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 6));
        float before = zombie.getHealth();
        h.assertTrue(cast(caster, state, "water_whip", 0f), "the lash must be accepted");
        h.runAfterDelay(whipLands() + 4L, () -> {
            h.assertTrue(zombie.getHealth() == before, "the wall must stop the whip: the zombie behind it is unharmed");
            h.succeed();
        });
    }

    // Red if a wall that appears while the tip is running does not stop it.
    @GameTest(template = TEMPLATE, batch = BATCH_WHIP_SHIELD)
    public static void whipTipStopsAtAWallRaisedMidFlight(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 7, 1, 8, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_whip");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 8));
        float before = zombie.getHealth();
        int strike = WaterStrikes.strikeTicks(WaterAbilityIds.id("water_whip"));
        h.assertTrue(cast(caster, state, "water_whip", 0f), "the lash must be accepted");
        h.runAfterDelay(strike + 1L, () -> {
            for (int x = 0; x <= 4; x++) for (int y = 1; y <= 4; y++) h.setBlock(x, y, 4, Blocks.STONE);
        });
        h.runAfterDelay(whipLands() + 4L, () -> {
            h.assertTrue(zombie.getHealth() == before, "a wall raised in the tip's path stops it");
            h.succeed();
        });
    }

    private static WaterMassConstruct heldMassOf(GameTestHelper h, ServerPlayer caster, int volume) {
        WaterMassConstruct mass = WaterConstruct.spawnFor(h.getLevel(), com.avatarbending.registry.WaterEntities.WATER_MASS.get(),
                caster, new ResourceLocation(WaterAbilityIds.id("stream_the_water")),
                WaterMassConstruct.hoverPosition(caster, caster.position(), caster.getYRot(), 0, 1f),
                WaterMassConstruct.LIFE_TICKS, com.avatarbending.core.water.WaterPhase.LIQUID, 1f);
        mass.setVolume(volume);
        return mass;
    }

    // Red if the bullet discards the held mass for good: the water must come back to the hands 20-40 ticks after.
    @GameTest(template = TEMPLATE, batch = BATCH_WHIP_SHIELD, timeoutTicks = 120)
    public static void bulletWithAHeldMassReturnsItAfterTheStrike(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 7, 1, 8, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_bullet");
        h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 6));
        WaterMassConstruct mass = heldMassOf(h, caster, 2);
        float startSize = mass.size();
        h.assertTrue(com.avatarbending.entity.water.WaterConstructs.heldMass(caster) == mass, "setup: a held mass");
        int strike = WaterStrikes.strikeTicks(WaterAbilityIds.id("water_bullet"));
        h.assertTrue(cast(caster, state, "water_bullet", 0f), "the bullet must be accepted");
        h.runAfterDelay(strike + 2L, () -> h.assertTrue(com.avatarbending.entity.water.WaterConstructs.heldMass(caster) == null,
                "the bullet takes the held mass"));
        h.runAfterDelay(strike + 8L, () -> h.assertTrue(com.avatarbending.entity.water.WaterConstructs.heldMass(caster) == null,
                "and the water is still coiling back, not yet a held mass"));
        h.runAfterDelay(strike + 40L, () -> {
            WaterMassConstruct back = com.avatarbending.entity.water.WaterConstructs.heldMass(caster);
            h.assertTrue(back != null, "the water must be the held mass again by 40 ticks after the strike");
            h.assertTrue(back.size() > 0.4f && back.size() < startSize, "a little smaller than before, " + back.size() + " vs " + startSize);
            back.discard();
            h.succeed();
        });
    }

    // Red if frozen water or a big move still returns a held mass.
    @GameTest(template = TEMPLATE, batch = BATCH_WHIP_SHIELD, timeoutTicks = 120)
    public static void iceSlugAndBlastDoNotReturnTheMass(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 7, 1, 8, 2);
        ServerPlayer slug = caster(h, 2, 1, 2, 0f, 0f);
        ServerPlayer blast = caster(h, 10, 1, 2, 0f, 0f);
        BenderState s1 = water(slug, MasteryTier.NOVICE, "water_bullet");
        BenderState s2 = water(blast, MasteryTier.NOVICE, "water_bullet");
        heldMassOf(h, slug, 2);
        heldMassOf(h, blast, 2);
        int strike = WaterStrikes.strikeTicks(WaterAbilityIds.id("water_bullet"));
        h.assertTrue(cast(slug, s1, "water_bullet_frozen", 0f), "R: the ice slug");
        h.assertTrue(cast(blast, s2, "water_bullet", 1f), "hold L: the blast");
        h.runAfterDelay(strike + 45L, () -> {
            h.assertTrue(com.avatarbending.entity.water.WaterConstructs.heldMass(slug) == null, "set as ice: nothing returns");
            h.assertTrue(com.avatarbending.entity.water.WaterConstructs.heldMass(blast) == null, "spent in the big blast: nothing returns");
            h.succeed();
        });
    }

    // Red if the tap whip is slower than a Light snap (spec 1.1: windup 3-10 ticks).
    @GameTest(template = TEMPLATE, batch = BATCH_WHIP_SHIELD)
    public static void theTapWhipWindupIsASnap(GameTestHelper h) {
        int ticks = WaterStrikes.strikeTicks(WaterAbilityIds.id("water_whip"));
        h.assertTrue(ticks >= WaterWhipRules.MIN_LIGHT_WINDUP_TICKS && ticks <= WaterWhipRules.MAX_LIGHT_WINDUP_TICKS,
                "the tap whip strikes " + ticks + " ticks after the cast");
        h.succeed();
    }

    // ------------------------------------------------------------------ the flip (show W19)

    private static void flipSetup(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 7, 1, 8, 2);
    }

    @GameTest(template = TEMPLATE, batch = BATCH_WHIP_SHIELD, timeoutTicks = 160)
    public static void aFullWhipHooksUnderAGolemAndTossesIt(GameTestHelper h) {
        flipSetup(h);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_whip");
        net.minecraft.world.entity.animal.IronGolem golem = h.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(2, 1, 6));
        double base = golem.getY();
        float yaw = golem.getYRot();
        float before = golem.getHealth();
        h.assertTrue(cast(caster, state, "water_whip", 1f), "the held whip must be accepted");
        h.startSequence().thenWaitUntil(() -> h.assertTrue(golem.getY() - base >= 1.2,
                "the golem must be lifted at least 1.2 blocks, so far " + (golem.getY() - base)))
                .thenExecuteAfter(WaterWhipRules.FLIP_ROLL_TICKS + 2, () -> {
                    h.assertTrue(golem.getHealth() < before, "and hurt by the flip");
                    float turned = Math.abs(net.minecraft.util.Mth.wrapDegrees(golem.getYRot() - yaw));
                    h.assertTrue(turned > 90f, "with a half roll, turned " + turned);
                }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_WHIP_SHIELD, timeoutTicks = 160)
    public static void aFullWhipTossesARavagerToo(GameTestHelper h) {
        flipSetup(h);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_whip");
        net.minecraft.world.entity.monster.Ravager ravager = h.spawnWithNoFreeWill(EntityType.RAVAGER, new BlockPos(2, 1, 6));
        double base = ravager.getY();
        h.assertTrue(cast(caster, state, "water_whip", 1f), "the held whip must be accepted");
        h.startSequence().thenWaitUntil(() -> h.assertTrue(ravager.getY() - base >= 1.2,
                "the ravager must be lifted at least 1.2 blocks, so far " + (ravager.getY() - base))).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_WHIP_SHIELD)
    public static void aFullWhipKeepsTheNormalLashOnASmallMob(GameTestHelper h) {
        flipSetup(h);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_whip");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 6));
        float before = zombie.getHealth();
        float yaw = zombie.getYRot();
        double base = zombie.getY();
        h.assertTrue(cast(caster, state, "water_whip", 1f), "the held whip must be accepted");
        h.runAfterDelay(whipLands() + WaterWhipRules.TWIN_DELAY_TICKS + WaterWhipRules.FLIP_ROLL_TICKS, () -> {
            h.assertTrue(zombie.getHealth() < before, "the lash hits the zombie");
            h.assertTrue(Math.abs(net.minecraft.util.Mth.wrapDegrees(zombie.getYRot() - yaw)) < 20f,
                    "no half roll for a small mob");
            h.assertTrue(zombie.getY() - base < WaterWhipRules.FLIP_LIFT, "and no toss");
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_WHIP_SHIELD, timeoutTicks = 160)
    public static void aFullWhipTossesAMinecart(GameTestHelper h) {
        flipSetup(h);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 20f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_whip");
        net.minecraft.world.entity.vehicle.Minecart cart = h.spawn(EntityType.MINECART, new BlockPos(2, 1, 6));
        double base = cart.getY();
        h.assertTrue(cast(caster, state, "water_whip", 1f), "the held whip must be accepted");
        h.startSequence().thenWaitUntil(() -> h.assertTrue(cart.getY() - base >= 1.0,
                "the minecart must be tossed, so far " + (cart.getY() - base))).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_WHIP_SHIELD, timeoutTicks = 160)
    public static void aFullWhipTossesABoat(GameTestHelper h) {
        flipSetup(h);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 20f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_whip");
        net.minecraft.world.entity.vehicle.Boat boat = h.spawn(EntityType.BOAT, new BlockPos(2, 1, 6));
        double base = boat.getY();
        h.assertTrue(cast(caster, state, "water_whip", 1f), "the held whip must be accepted");
        h.startSequence().thenWaitUntil(() -> h.assertTrue(boat.getY() - base >= 1.0,
                "the boat must be tossed, so far " + (boat.getY() - base))).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_WHIP_SHIELD)
    public static void aTappedWhipStillLashesAGolem(GameTestHelper h) {
        flipSetup(h);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_whip");
        net.minecraft.world.entity.animal.IronGolem golem = h.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(2, 1, 6));
        float before = golem.getHealth();
        float yaw = golem.getYRot();
        h.assertTrue(cast(caster, state, "water_whip", 0f), "the tap must be accepted");
        h.runAfterDelay(whipLands() + WaterWhipRules.FLIP_ROLL_TICKS, () -> {
            h.assertTrue(golem.getHealth() < before, "a tap lashes");
            h.assertTrue(Math.abs(net.minecraft.util.Mth.wrapDegrees(golem.getYRot() - yaw)) < 20f, "but does not flip");
            h.succeed();
        });
    }
}
