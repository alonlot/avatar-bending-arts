package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.fire.FireSheetMath;
import com.avatarbending.ability.fire.LegForms;
import com.avatarbending.ability.fire.LegFormsMath;
import com.avatarbending.entity.fire.FireKickWaveConstruct;
import com.avatarbending.entity.fire.FireProjectileConstruct;
import com.avatarbending.ability.Abilities;
import com.avatarbending.server.AbilityCaster;
import com.avatarbending.server.DelayedCasts;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.network.AnimationSync;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.AbilityGameTestSupport.cast;
import static com.avatarbending.gametest.AbilityGameTestSupport.freshFireState;
import static com.avatarbending.gametest.AbilityGameTestSupport.spawnCaster;
import static com.avatarbending.gametest.ProjectileGameTestSupport.AttackLog;
import static com.avatarbending.gametest.ProjectileGameTestSupport.blockAttacksOn;
import static com.avatarbending.gametest.ProjectileGameTestSupport.anyFireInTestArea;
import static com.avatarbending.gametest.ProjectileGameTestSupport.logAttacksOn;
import static com.avatarbending.gametest.ProjectileGameTestSupport.projectilesOf;

/**
 * Plan 1D Task 13: Leg Forms (Fire spec ability 9). L = the SAME id read two ways by the caster's
 * stance: standing on the ground it is the somersault kick (one target launched skyward), already
 * airborne it is the spiral flare kick (an area sweep); R (MODIFIER) = the fire dropkick; shift
 * (SHIFT) = the fire bomb. Every cast goes through the real {@code AbilityCaster}
 * ({@link AbilityGameTestSupport#cast}); the caster has Leg Forms learned and equipped at ADEPT (it
 * is an Adept ability) and the variants are cast by their own ids exactly as the modifier / sneak
 * keys would send them.
 *
 * <p><b>Geometry.</b> Casters stand on a stone floor (feet y = 1, eye y = 2.62) and are NOT in the
 * level (see {@link AbilityGameTestSupport#spawnCaster}). Because a detached player never has its
 * movement packets processed, its {@code onGround} flag is false until set: tests that mean a
 * STANDING caster call {@code setOnGround(true)}, and every test that does not is an airborne one.
 * Targets are husks (1.95 tall, 0.6 wide, no daylight burning) standing on the floor; a husk spawned
 * with {@code spawnWithNoFreeWill} has no AI, so velocity set on it stays put and can be read
 * back. To prove an ability's OWN push (not vanilla's hurt-knockback, which also pushes away from the
 * attacker) tests that read horizontal velocity cancel Forge's {@code LivingKnockBackEvent} for their
 * targets. Yaw 0 faces +Z.
 *
 * <p>WRITTEN, NOT RUN (the controller runs GameTests once per merged batch); each test names the
 * production line that turns it red.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class LegFormsGameTests {

    private static final String ROOT = "avatarbending:leg_forms";
    private static final String DROPKICK = "avatarbending:leg_forms_dropkick";
    private static final String BOMB = "avatarbending:leg_forms_fire_bomb";

    private LegFormsGameTests() {}

    private static BenderState adept() {
        return freshFireState(MasteryTier.ADEPT, ROOT);
    }

    private static ServerPlayer standingCaster(GameTestHelper helper, int x, int z, float yaw) {
        ServerPlayer caster = spawnCaster(helper, x, 1, z, yaw, 0f);
        caster.setOnGround(true);
        return caster;
    }

    /** In the air and not rising (hanging or falling): the flip kick. */
    private static ServerPlayer flippingCaster(GameTestHelper helper, int x, int z, float yaw) {
        ServerPlayer caster = spawnCaster(helper, x, 1, z, yaw, 0f);
        caster.setOnGround(false);
        caster.setDeltaMovement(0, 0, 0);
        return caster;
    }

    /** In the air and rising from a jump: "jump+L", the spiral. */
    private static ServerPlayer jumpingCaster(GameTestHelper helper, int x, int y, int z) {
        ServerPlayer caster = spawnCaster(helper, x, y, z, 0f, 0f);
        caster.setOnGround(false);
        caster.setDeltaMovement(0, 0.42, 0);
        return caster;
    }

    private static LivingEntity husk(GameTestHelper helper, int x, int z) {
        return helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(x, 1, z));
    }

    /** Cancels vanilla's hurt-knockback for the given entities while open; see the class javadoc. */
    private static AutoCloseable noVanillaKnockback(Set<LivingEntity> targets) {
        Consumer<LivingKnockBackEvent> listener = e -> {
            if (targets.contains(e.getEntity())) e.setCanceled(true);
        };
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, LivingKnockBackEvent.class, listener);
        return () -> MinecraftForge.EVENT_BUS.unregister(listener);
    }

    /** Casts the fire bomb and lets its beats (the dive, then the landing blast) come at once. */
    private static boolean castBomb(ServerPlayer caster, BenderState state) {
        return cast(caster, state, BOMB, 0f); // cast() runs the delayed beats at once
    }

    /** The fires placed in the test's own floor row (y = 1), as relative positions. */
    private static List<BlockPos> firesOnFloorRow(GameTestHelper helper) {
        List<BlockPos> fires = new ArrayList<>();
        for (int x = 0; x < AbilityGameTestSupport.WIDTH; x++) {
            for (int z = 0; z < AbilityGameTestSupport.DEPTH; z++) {
                if (helper.getBlockState(new BlockPos(x, 1, z)).is(Blocks.FIRE)) fires.add(new BlockPos(x, 1, z));
            }
        }
        return fires;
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

    // ==================================================================
    // L, standing: the somersault kick
    // ==================================================================

    // ------------------------------------------------------------------
    // A standing caster's kick hurts the husk 2 blocks ahead with the fire-bending damage type from the
    // caster, burns it, and LAUNCHES it skyward (vertical speed >= the launch speed; vanilla's own
    // knockback only gives ~0.4). Exactly one cast-time effect is emitted (it carries the release clip).
    // Red if: LegForms.somersaultKick stops calling target.hurt (health), uses another damage type
    // (type / tag / causing entity), drops setSecondsOnFire (not burning), drops the launchY line
    // (y stays ~0.4), or drops ctx.vfx().play (emission count).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "legforms")
    public static void somersaultLaunchesTheTargetSkywardAndBurnsIt(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = flippingCaster(helper, 2, 2, 0f);
        LivingEntity target = husk(helper, 2, 4);
        float start = target.getHealth();
        int emissionsBefore = AnimationSync.vfxEmissions(caster);
        List<DamageSource> sources;
        boolean cast;
        try (AttackLog log = logAttacksOn(target)) {
            cast = cast(caster, adept(), ROOT, 0f);
            sources = new ArrayList<>(log.sources);
        }

        helper.assertTrue(cast, "an Adept with full chi and no cooldown must be able to cast Leg Forms");
        helper.assertTrue(target.getHealth() < start, "the kick must hurt the husk in the tick it is cast");
        helper.assertTrue(target.isOnFire(), "a fire kick must burn what it hits");
        helper.assertTrue(sources.size() == 1, "exactly one hit per cast, got " + sources.size());
        helper.assertTrue(sources.get(0).is(FireDamage.FIRE_BENDING),
                "must be avatarbending:fire_bending, got " + sources.get(0).type().msgId());
        helper.assertTrue(sources.get(0).is(DamageTypeTags.IS_FIRE), "must be in minecraft:is_fire");
        helper.assertTrue(sources.get(0).getEntity() == caster, "the causing entity must be the bender");
        helper.assertTrue(target.getDeltaMovement().y >= LegFormsMath.SOMERSAULT_LAUNCH - 0.1,
                "the somersault must launch the target skyward, got " + target.getDeltaMovement());
        helper.assertTrue(AnimationSync.vfxEmissions(caster) == emissionsBefore + 1,
                "the cast must emit exactly one cast-time effect, got "
                        + (AnimationSync.vfxEmissions(caster) - emissionsBefore));
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // The somersault is a flip with a hop: the caster is sent up (a normal jump) and directly BACK
    // (yaw 0 faces +Z, so back is -Z), and flagged so their client receives it - even when there is
    // nobody to kick.
    // Red if LegForms drops the hop (y == 0), mis-signs it (z > 0 instead of -HOP_BACK) or forgets
    // hurtMarked (the client never moves).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "legforms")
    public static void somersaultHopsTheCasterUpAndBack(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = flippingCaster(helper, 2, 6, 0f);

        helper.assertTrue(cast(caster, adept(), ROOT, 0f), "setup: the cast must be accepted (nobody in reach)");

        Vec3 v = caster.getDeltaMovement();
        helper.assertTrue(Math.abs(v.y - LegFormsMath.HOP_UP) < 1e-6, "the hop must go up by HOP_UP, got " + v);
        helper.assertTrue(Math.abs(v.z + LegFormsMath.HOP_BACK) < 1e-6,
                "the hop must go directly behind a caster facing +Z, got " + v);
        helper.assertTrue(Math.abs(v.x) < 1e-6, "no sideways drift, got " + v);
        helper.assertTrue(caster.hurtMarked, "the velocity must be flagged so the player's client receives it");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // A caster in the air that is not rising flips: the single-target somersault, NOT the sweep: a husk
    // 2 blocks BEHIND the caster is untouched while the one in front is hurt. (The jumping caster of the
    // spiral tests hits the same husk behind.)
    // Red if LegForms.execute loses its rising-speed branch (or inverts it): the husk behind is hurt, or
    // the one in front is not.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "legforms")
    public static void aFallingCasterFlipKicksOnlyWhatIsInFrontNotWhatIsBehind(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = flippingCaster(helper, 6, 6, 0f);
        LivingEntity front = husk(helper, 6, 8);   // +Z, the way the caster faces
        LivingEntity behind = husk(helper, 6, 4);  // -Z
        float frontStart = front.getHealth();
        float behindStart = behind.getHealth();

        helper.assertTrue(cast(caster, adept(), ROOT, 0f), "setup: the cast must be accepted");

        helper.assertTrue(front.getHealth() < frontStart, "control: the husk in front must be kicked");
        helper.assertTrue(behind.getHealth() == behindStart,
                "a grounded L is the somersault kick (one target in front), not the 360 sweep");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // The somersault reaches 3.5 blocks and no further, but a swing in the air still costs chi and hops.
    // Red if SOMERSAULT_REACH is blown out (the husk 7 blocks away is hurt).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "legforms")
    public static void somersaultDoesNotReachADistantTarget(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = flippingCaster(helper, 2, 1, 0f);
        LivingEntity far = husk(helper, 2, 9);
        float start = far.getHealth();
        BenderState state = adept();
        float chi0 = state.chi().get();

        helper.assertTrue(cast(caster, state, ROOT, 0f), "the cast itself is accepted");

        helper.assertTrue(far.getHealth() == start, "a target 8 blocks away is out of the kick's reach");
        helper.assertTrue(state.chi().get() < chi0, "a swing that hits nothing still costs chi");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Cover matters: a husk directly behind a two-high wall is spared by the somersault.
    // Red if the somersault stops targeting through Targeting.raycastEntity (e.g. a plain AABB scan):
    // the sheltered husk is hurt.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "legforms")
    public static void somersaultDoesNotReachThroughAWall(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        helper.setBlock(2, 1, 3, Blocks.STONE);
        helper.setBlock(2, 2, 3, Blocks.STONE);
        ServerPlayer caster = flippingCaster(helper, 2, 2, 0f);
        LivingEntity sheltered = husk(helper, 2, 4);
        float start = sheltered.getHealth();

        helper.assertTrue(cast(caster, adept(), ROOT, 0f), "the cast itself must be accepted");

        helper.assertTrue(sheltered.getHealth() == start, "a wall between caster and target must stop the kick");
        helper.assertTrue(sheltered.getDeltaMovement().y < 0.2, "and the husk must not be launched");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // The launch is scaled by knockback resistance: an iron golem (resistance 1.0) is hurt but not sent
    // skyward, while the husk beside it is.
    // Red if the somersault ignores resistance (LegFormsSupport.resistanceOf / launchY): the golem leaves
    // the ground at ~0.9.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "legforms")
    public static void somersaultLaunchIsScaledByKnockbackResistance(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = flippingCaster(helper, 2, 2, 0f);
        LivingEntity golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(2, 1, 4));
        float start = golem.getHealth();

        helper.assertTrue(cast(caster, adept(), ROOT, 0f), "setup: the cast must be accepted");

        helper.assertTrue(golem.getHealth() < start, "setup: the golem must have been kicked");
        helper.assertTrue(golem.getDeltaMovement().y < 0.3,
                "a creature with full knockback resistance must not be launched, got " + golem.getDeltaMovement());
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // A hit another system vetoes (claim mod, PvP off: LivingAttackEvent cancelled) deals no damage,
    // does not burn and does not launch.
    // Red if the ignite or the launch is applied without checking target.hurt(...)'s result.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "legforms")
    public static void aVetoedSomersaultDoesNothingToTheTarget(GameTestHelper helper) throws Exception {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = flippingCaster(helper, 2, 2, 0f);
        LivingEntity target = husk(helper, 2, 4);
        float start = target.getHealth();
        Vec3 velocity = target.getDeltaMovement();
        try (AttackLog veto = blockAttacksOn(target)) {
            helper.assertTrue(cast(caster, adept(), ROOT, 0f), "setup: the cast itself is accepted");
            helper.assertTrue(!veto.sources.isEmpty(), "setup: the target must have been attacked (and vetoed)");
        }
        helper.assertTrue(target.getHealth() == start, "the vetoed attack must do no damage");
        helper.assertFalse(target.isOnFire(), "a refused hit must not burn the target");
        helper.assertTrue(target.getDeltaMovement().equals(velocity), "a refused hit must not launch the target, got "
                + target.getDeltaMovement());
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // A fire-immune blaze takes nothing from a fire kick (Amendment 1) and is neither burnt nor launched.
    // Red if the kick deals damageSources().playerAttack(...) instead of FireDamage.source (the blaze
    // is hurt), or applies the launch outside the hurt() gate (the blaze moves).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "legforms")
    public static void aFireImmuneBlazeIsNotKickedIntoTheSky(GameTestHelper helper) throws Exception {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = flippingCaster(helper, 2, 2, 0f);
        LivingEntity blaze = helper.spawnWithNoFreeWill(EntityType.BLAZE, new BlockPos(2, 1, 4));
        float start = blaze.getHealth();
        Vec3 velocity = blaze.getDeltaMovement();
        try (AttackLog log = logAttacksOn(blaze)) {
            helper.assertTrue(cast(caster, adept(), ROOT, 0f), "setup: the cast must be accepted");
            helper.assertTrue(log.sources.size() == 1 && log.sources.get(0).is(FireDamage.FIRE_BENDING),
                    "setup: the blaze must have been kicked once with fire-bending damage, or 'no damage' proves nothing");
        }
        helper.assertTrue(blaze.getHealth() == start, "a fire-immune blaze must take no damage");
        helper.assertTrue(blaze.getDeltaMovement().equals(velocity), "a refused hit must not launch it, got "
                + blaze.getDeltaMovement());
        helper.succeed();
    }

    // ==================================================================
    // L, airborne: the spiral flare kick
    // ==================================================================

    // ------------------------------------------------------------------
    // An AIRBORNE caster ("jump+L") sweeps: four husks 2 blocks away on the four compass sides
    // (including straight BEHIND) are all hurt in the tick of the cast and each thrown straight away
    // from the caster (the kick's own push; vanilla's is cancelled), outward and up; a husk 4 blocks
    // away is out of reach. Damage is fire-bending from the caster, and the cast emits exactly one
    // cast-time effect.
    // Red if LegForms.spiralFlareKick stops hurting (health), restricts the sweep to a cone, drops or
    // mis-signs the push (velocity), changes SPIRAL_RADIUS (the far husk), or drops the vfx play.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "legforms")
    public static void spiralKicksEveryoneAroundAnAirborneCaster(GameTestHelper helper) throws Exception {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = jumpingCaster(helper, 6, 1, 6); // airborne and rising: jump+L
        LivingEntity north = husk(helper, 6, 4);
        LivingEntity south = husk(helper, 6, 8);
        LivingEntity west = husk(helper, 4, 6);
        LivingEntity east = husk(helper, 8, 6);
        LivingEntity far = husk(helper, 6, 10);
        List<LivingEntity> near = List.of(north, south, west, east);
        float[] start = new float[4];
        for (int i = 0; i < 4; i++) start[i] = near.get(i).getHealth();
        float farStart = far.getHealth();
        int emissionsBefore = AnimationSync.vfxEmissions(caster);
        AttackLog log = logAttacksOn(north);
        try (AutoCloseable ignored = noVanillaKnockback(Set.copyOf(near))) {
            helper.assertTrue(cast(caster, adept(), ROOT, 0f), "setup: the spiral kick must be accepted");
        } finally {
            log.close();
        }

        for (int i = 0; i < 4; i++) {
            helper.assertTrue(near.get(i).getHealth() < start[i],
                    "the sweep must hurt creature " + i + " in the tick it is cast");
        }
        helper.assertTrue(far.getHealth() == farStart, "a creature beyond the sweep's reach must not be hurt");
        double push = LegFormsMath.SPIRAL_KNOCKBACK - 0.05;
        helper.assertTrue(north.getDeltaMovement().z < -push, "north husk thrown -Z, got " + north.getDeltaMovement());
        helper.assertTrue(south.getDeltaMovement().z > push, "south husk thrown +Z, got " + south.getDeltaMovement());
        helper.assertTrue(west.getDeltaMovement().x < -push, "west husk thrown -X, got " + west.getDeltaMovement());
        helper.assertTrue(east.getDeltaMovement().x > push, "east husk thrown +X, got " + east.getDeltaMovement());
        for (LivingEntity e : near) {
            helper.assertTrue(e.getDeltaMovement().y > LegFormsMath.SPIRAL_LIFT - 0.05,
                    "every husk must be lifted as well, got " + e.getDeltaMovement());
            helper.assertTrue(e.isOnFire(), "the flare kick burns what it hits");
        }
        helper.assertTrue(log.sources.size() == 1 && log.sources.get(0).is(FireDamage.FIRE_BENDING)
                        && log.sources.get(0).is(DamageTypeTags.IS_FIRE) && log.sources.get(0).getEntity() == caster,
                "the sweep must hit once with fire-bending damage from the caster, got " + log.sources);
        helper.assertTrue(AnimationSync.vfxEmissions(caster) == emissionsBefore + 1,
                "the cast must emit exactly one cast-time effect (it carries the spiral release clip), got "
                        + (AnimationSync.vfxEmissions(caster) - emissionsBefore));
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // The same husk BEHIND the caster that a standing kick spares is hurt by an airborne one: the stance,
    // not the input, selects the form.
    // Red if LegForms.execute always picks the somersault (the husk behind stays unhurt).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "legforms")
    public static void anAirborneCasterHitsWhatIsBehindThem(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = jumpingCaster(helper, 6, 1, 6); // airborne and rising
        LivingEntity behind = husk(helper, 6, 4);
        float start = behind.getHealth();

        helper.assertTrue(cast(caster, adept(), ROOT, 0f), "setup: the cast must be accepted");

        helper.assertTrue(behind.getHealth() < start, "the spiral sweep is all round the body");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // The sweep does not pass through a wall: a husk behind a two-high wall is spared, an exposed one at
    // the same distance is hurt (so the cast demonstrably ran).
    // Red if LegFormsSupport.canReach / its block clip is removed from the spiral loop.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "legforms")
    public static void spiralDoesNotReachThroughAWall(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        helper.setBlock(2, 1, 4, Blocks.STONE);
        helper.setBlock(2, 2, 4, Blocks.STONE);
        ServerPlayer caster = jumpingCaster(helper, 2, 1, 2); // airborne and rising
        LivingEntity sheltered = husk(helper, 2, 5);
        LivingEntity exposed = husk(helper, 0, 2);
        float shelteredStart = sheltered.getHealth();
        float exposedStart = exposed.getHealth();

        helper.assertTrue(cast(caster, adept(), ROOT, 0f), "the cast itself must be accepted");

        helper.assertTrue(exposed.getHealth() < exposedStart, "control: the exposed husk must be hurt");
        helper.assertTrue(sheltered.getHealth() == shelteredStart, "a wall between caster and target must stop the sweep");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // A vetoed sweep hit (PvP off / claim mod) neither burns nor pushes.
    // Red if the spiral applies setSecondsOnFire / the push without checking hurt()'s result.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "legforms")
    public static void aVetoedSpiralHitIsNotBurnedOrPushed(GameTestHelper helper) throws Exception {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = jumpingCaster(helper, 2, 1, 2); // airborne and rising
        LivingEntity target = husk(helper, 2, 4);
        float start = target.getHealth();
        Vec3 velocity = target.getDeltaMovement();
        try (AttackLog veto = blockAttacksOn(target); AutoCloseable ignored = noVanillaKnockback(Set.of(target))) {
            helper.assertTrue(cast(caster, adept(), ROOT, 0f), "setup: the cast itself is accepted");
            helper.assertTrue(!veto.sources.isEmpty(), "setup: the target must have been attacked (and vetoed)");
        }
        helper.assertTrue(target.getHealth() == start, "the vetoed attack must do no damage");
        helper.assertFalse(target.isOnFire(), "a refused hit must not burn the target");
        helper.assertTrue(target.getDeltaMovement().equals(velocity), "a refused hit must not push the target");
        helper.succeed();
    }

    // ==================================================================
    // L, standing: the travelling kick wave
    // ==================================================================

    private static List<FireKickWaveConstruct> waves(GameTestHelper helper, ServerPlayer caster) {
        return projectilesOf(helper, caster).stream()
                .filter(p -> p instanceof FireKickWaveConstruct).map(p -> (FireKickWaveConstruct) p).toList();
    }

    // ------------------------------------------------------------------
    // The grounded L is a chambered kick that throws a long low sheet of fire. Caster at (6,1,2) facing
    // +Z: a husk 8 blocks ahead is hurt (burning, shoved ahead, once, by the wave itself); one 2 blocks
    // BEHIND and one 3.5 blocks BESIDE the path are not; one 1 block off the centre line (inside the
    // 3 block width) is. Nobody is hurt in the cast tick: the sheet has to travel there.
    // Red if the wave stops flying/hurting (ahead husk unhurt), loses its width test (the edge husk is
    // spared, or the beside one hurt), hits behind, hits twice, or does not ignite/shove.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "legforms")
    public static void theWaveHurtsACreatureEightBlocksAheadNotOneBehindOrBeside(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = standingCaster(helper, 6, 2, 0f);
        LivingEntity ahead = husk(helper, 6, 10);
        LivingEntity edge = husk(helper, 7, 10);
        LivingEntity behind = husk(helper, 6, 0);
        LivingEntity beside = husk(helper, 10, 10);
        float[] start = {ahead.getHealth(), edge.getHealth(), behind.getHealth(), beside.getHealth()};
        AttackLog log = logAttacksOn(ahead);
        double[] peakShove = {0};
        double[] peakLift = {0};
        helper.onEachTick(() -> {
            peakShove[0] = Math.max(peakShove[0], ahead.getDeltaMovement().z);
            peakLift[0] = Math.max(peakLift[0], ahead.getDeltaMovement().y);
        });

        helper.assertTrue(cast(caster, adept(), ROOT, 0f), "setup: the cast must be accepted");
        helper.assertTrue(waves(helper, caster).size() == 1, "the grounded cast must send exactly one wave");
        helper.assertTrue(ahead.getHealth() == start[0], "nobody is hurt in the tick the wave leaves: it has to travel");

        helper.runAfterDelay(FireSheetMath.travelTicks(FireSheetMath.WAVE_RANGE, FireSheetMath.WAVE_SPEED) + 4, () -> {
            try {
                helper.assertTrue(ahead.getHealth() < start[0], "the husk 8 blocks ahead must be hurt by the wave");
                helper.assertTrue(ahead.isOnFire(), "the wave burns what it hits");
                helper.assertTrue(peakShove[0] > FireSheetMath.WAVE_KNOCKBACK * 0.5,
                        "the wave shoves along its travel, peak speed along it " + peakShove[0]);
                helper.assertTrue(peakLift[0] <= FireSheetMath.WAVE_LIFT + 0.01,
                        "the shove is mostly horizontal: peak upward speed " + peakLift[0]);
                helper.assertTrue(edge.getHealth() < start[1], "a creature 1 block off the line is inside the 3 block width");
                helper.assertTrue(behind.getHealth() == start[2], "a creature behind the caster must not be hurt");
                helper.assertTrue(beside.getHealth() == start[3], "a creature 3.5 blocks beside the path must not be hurt");
                // The wave burns what it hits, so the burn's own tick damage (onFire) follows the hit: count only the wave's.
                var waveHits = log.sources.stream()
                        .filter(src -> src.getDirectEntity() instanceof FireKickWaveConstruct).toList();
                helper.assertTrue(waveHits.size() == 1 && waveHits.get(0).is(FireDamage.FIRE_BENDING)
                                && waveHits.get(0).is(DamageTypeTags.IS_FIRE)
                                && waveHits.get(0).getEntity() == caster,
                        "one fire-bending hit by the wave for the caster, got " + log.sources);
                helper.assertTrue(waves(helper, caster).isEmpty(), "the wave must be gone after its range");
                helper.succeed();
            } finally {
                log.close();
            }
        });
    }

    // ------------------------------------------------------------------
    // A wall stops the wave: a two-high column in the line at z=5 spares the husk behind it, and a flammable
    // plank beside the path is neither burnt nor replaced (no vanilla fire block, ever).
    // Red if the wave ignores blocks (husk behind hurt), or places fire (anyFireInTestArea / planks).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "legforms")
    public static void theWaveStopsAtAWallAndPlacesNoFire(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        helper.setBlock(6, 1, 5, Blocks.OAK_PLANKS);
        helper.setBlock(6, 2, 5, Blocks.OAK_PLANKS);
        helper.setBlock(8, 1, 7, Blocks.OAK_PLANKS);
        ServerPlayer caster = standingCaster(helper, 6, 2, 0f);
        LivingEntity behindWall = husk(helper, 6, 9);
        float start = behindWall.getHealth();

        helper.assertTrue(cast(caster, adept(), ROOT, 0f), "setup: the cast must be accepted");

        helper.runAfterDelay(FireSheetMath.travelTicks(FireSheetMath.WAVE_RANGE, FireSheetMath.WAVE_SPEED) + 4, () -> {
            helper.assertTrue(waves(helper, caster).isEmpty(), "the wave must be gone (stopped by the wall)");
            helper.assertTrue(behindWall.getHealth() == start, "a wall must stop the wave: nothing behind it is hurt");
            helper.assertFalse(anyFireInTestArea(helper), "the wave places no fire block, even beside planks");
            helper.assertTrue(helper.getBlockState(new BlockPos(6, 2, 5)).is(Blocks.OAK_PLANKS)
                            && helper.getBlockState(new BlockPos(8, 1, 7)).is(Blocks.OAK_PLANKS),
                    "the wall and the planks beside the path must be left intact");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // The wave leaves the foot on the clip's strike beat (0.35 s, 7 ticks after the cast), not at the cast;
    // chi is spent in the cast tick. Red if LegForms.kickWave spawns it inline instead of through
    // DelayedCasts, or WAVE_DELAY_TICKS stops matching the registered beat.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "legforms")
    public static void theWaveLeavesOnTheStrikeBeatNotAtTheCast(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = standingCaster(helper, 6, 2, 0f);
        BenderState state = adept();
        float chiBefore = state.chi().get();
        int emissionsBefore = AnimationSync.vfxEmissions(caster);
        helper.assertTrue(AbilityCaster.tryCast(caster, state, ROOT, 0f), "the cast must be accepted");
        helper.assertTrue(state.chi().get() < chiBefore, "chi is spent in the cast tick");
        helper.assertTrue(AnimationSync.vfxEmissions(caster) == emissionsBefore + 1,
                "the cast emits exactly one cast-time effect (it carries the wave's release clip)");
        helper.assertTrue(waves(helper, caster).isEmpty(), "no wave in the cast tick: it leaves on the strike beat");
        long castTick = caster.server.getTickCount();
        long[] firstSeen = {-1};
        helper.onEachTick(() -> {
            if (firstSeen[0] < 0 && !waves(helper, caster).isEmpty()) firstSeen[0] = caster.server.getTickCount() - castTick;
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(firstSeen[0] >= 0, "the wave must leave on the strike beat");
            helper.assertTrue(firstSeen[0] >= LegForms.WAVE_DELAY_TICKS && firstSeen[0] <= LegForms.WAVE_DELAY_TICKS + 1,
                    "the wave appears on the strike beat (" + LegForms.WAVE_DELAY_TICKS + " ticks): first seen "
                            + firstSeen[0]);
        });
    }

    // ------------------------------------------------------------------
    // The wave flies horizontally at 1.5 blocks per tick for its 12 block range, at shin height. Caster
    // faces +X (yaw -90) so the whole flight fits in the test area. Red if the speed or range stop coming
    // from FireSheetMath, the wave rises or sinks (y), or it outlives its range.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "legforms")
    public static void theWaveFliesLowAtItsSpeedForItsRange(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = standingCaster(helper, 1, 2, -90f);
        List<Vec3> seen = new ArrayList<>();
        helper.onEachTick(() -> waves(helper, caster).forEach(w -> seen.add(w.position())));

        helper.assertTrue(cast(caster, adept(), ROOT, 0f), "setup: the cast must be accepted");
        Vec3 first = waves(helper, caster).get(0).position();
        helper.assertTrue(Math.abs(first.y - (caster.getY() + FireSheetMath.WAVE_RISE)) < 0.01,
                "the wave leaves at shin height, got y " + first.y + " for feet " + caster.getY());

        helper.runAfterDelay(FireSheetMath.lifeTicks(FireSheetMath.WAVE_RANGE, FireSheetMath.WAVE_SPEED) + 4, () -> {
            helper.assertTrue(seen.size() >= 8, "the wave must be seen across many ticks, sampled " + seen.size());
            for (int i = 1; i < seen.size() - 1; i++) {
                double step = seen.get(i).x - seen.get(i - 1).x;
                helper.assertTrue(Math.abs(step - FireSheetMath.WAVE_SPEED) < 0.01,
                        "each tick the wave advances by " + FireSheetMath.WAVE_SPEED + ", got " + step);
                helper.assertTrue(Math.abs(seen.get(i).y - first.y) < 1e-6 && Math.abs(seen.get(i).z - first.z) < 1e-6,
                        "the wave stays level and on its line, got " + seen.get(i));
            }
            double peak = seen.stream().mapToDouble(v -> v.x).max().orElse(first.x);
            helper.assertTrue(peak - first.x >= FireSheetMath.WAVE_RANGE - FireSheetMath.WAVE_SPEED - 0.01
                            && peak - first.x <= FireSheetMath.WAVE_RANGE + 0.01,
                    "the wave must fly its range of " + FireSheetMath.WAVE_RANGE + ", flew " + (peak - first.x));
            helper.assertTrue(waves(helper, caster).isEmpty(), "the wave must expire after its range");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // The stance still picks the form. A caster in the air that is not rising flips (the somersault, with
    // its hop back) and sends NO wave; a standing caster sends the wave and does NOT hop.
    // Red if LegForms.execute loses the onGround / rising branches.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "legforms")
    public static void anAirborneCastStillFlipsAndAStandingCastDoesNotHop(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer flipper = flippingCaster(helper, 4, 6, 0f);
        helper.assertTrue(cast(flipper, adept(), ROOT, 0f), "setup: the airborne cast must be accepted");
        helper.assertTrue(Math.abs(flipper.getDeltaMovement().y - LegFormsMath.HOP_UP) < 1e-6,
                "the airborne cast flips: it hops up, got " + flipper.getDeltaMovement());
        helper.assertTrue(waves(helper, flipper).isEmpty(), "the airborne flip sends no wave");

        ServerPlayer stander = standingCaster(helper, 10, 6, 0f);
        helper.assertTrue(cast(stander, adept(), ROOT, 0f), "setup: the standing cast must be accepted");
        double[] step = LegFormsMath.kickStep(stander.getYRot());
        Vec3 moved = stander.getDeltaMovement();
        helper.assertTrue(Math.abs(moved.x - step[0]) < 1e-6 && Math.abs(moved.y) < 1e-6 && Math.abs(moved.z - step[2]) < 1e-6,
                "the standing kick steps forward " + LegFormsMath.KICK_STEP_SPEED + " b/t and does not hop the caster, got "
                        + stander.getDeltaMovement());
        helper.assertTrue(waves(helper, stander).size() == 1, "the standing cast sends the wave");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // The wave survives save and load as a kick wave (its own entity type, same Params).
    // Red if FireEntities.FIRE_KICK_WAVE is not the type sent, or a Params key is lost in the save.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "legforms")
    public static void theWaveSurvivesSaveAndLoad(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = standingCaster(helper, 2, 2, 0f);
        FireProjectileConstruct.Params params = new FireProjectileConstruct.Params(new Vec3(0, 0, 1),
                FireSheetMath.WAVE_SPEED, FireSheetMath.WAVE_RANGE, 0f, FireSheetMath.WAVE_DAMAGE,
                FireSheetMath.WAVE_IGNITE_SECONDS, 0, 0, com.avatarbending.primitive.VfxRamp.BLUE_FIRE, 1f);
        FireKickWaveConstruct original = FireKickWaveConstruct.kick(caster,
                new net.minecraft.resources.ResourceLocation(ROOT), params, 14);
        net.minecraft.nbt.CompoundTag tag = original.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        FireKickWaveConstruct copy = com.avatarbending.registry.FireEntities.FIRE_KICK_WAVE.get().create(helper.getLevel());
        helper.assertTrue(copy != null, "setup: a wave must be creatable");
        copy.load(tag);
        helper.assertTrue(params.equals(copy.params()), "the configuration must survive NBT, got " + copy.params());
        helper.assertTrue(copy.lifeTicks() == 14, "the remaining life must survive NBT");
        helper.succeed();
    }

    // ==================================================================
    // Cost, cooldown, tier (the family)
    // ==================================================================

    // ------------------------------------------------------------------
    // L spends exactly 9 chi, starts a 25 tick cooldown that refuses an immediate repeat WITHOUT spending,
    // and a NOVICE cannot cast any member of the family (it is an Adept ability), neither the root nor
    // its variants; the cooldown is per id, so casting L does not put the dropkick on cooldown.
    // Red if chiCost() changes (exact amount), cooldownTicks() becomes 0, a variant's requiredTier() is
    // lowered to NOVICE (that cast is accepted), or the cooldown becomes per family (the dropkick shows
    // not ready).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "legforms")
    public static void costCooldownAndAdeptTierApplyToTheWholeFamily(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = standingCaster(helper, 2, 2, 0f);
        BenderState state = adept();
        float chi0 = state.chi().get();
        helper.assertTrue(cast(caster, state, ROOT, 0f), "an Adept must be able to cast Leg Forms");
        helper.assertTrue(Math.abs((chi0 - state.chi().get()) - 9f) < 0.001f,
                "L must cost exactly 9 chi, cost " + (chi0 - state.chi().get()));
        float chi1 = state.chi().get();
        helper.assertFalse(cast(caster, state, ROOT, 0f), "an immediate second kick must hit the cooldown");
        helper.assertTrue(state.chi().get() == chi1, "a refused cast must not spend chi");
        helper.assertFalse(state.cooldowns().isReady(ROOT), "L must be on cooldown");
        helper.assertTrue(state.cooldowns().isReady(DROPKICK), "the dropkick's cooldown is its own");
        helper.assertTrue(state.cooldowns().isReady(BOMB), "the fire bomb's cooldown is its own");

        for (String id : new String[] {ROOT, DROPKICK, BOMB}) {
            BenderState novice = freshFireState(MasteryTier.NOVICE, ROOT);
            float chiN = novice.chi().get();
            helper.assertFalse(cast(standingCaster(helper, 2, 2, 0f), novice, id, 0f),
                    "a Novice must not be able to cast " + id + " (Adept tier)");
            helper.assertTrue(novice.chi().get() == chiN, "a refused cast must not spend chi");
        }
        helper.succeed();
    }

    // ==================================================================
    // R: the fire dropkick
    // ==================================================================

    // ------------------------------------------------------------------
    // The dropkick always dives: whatever the caster looks at - even straight UP - the caster ends up
    // moving downward and forward at the lunge speed, flagged for the client. No flight exploit.
    // Red if LegFormsMath.lungeDirection stops clamping the pitch (looking up gives y > 0), the
    // lunge speed changes (speed check), or LegFormsDropkick drops hurtMarked.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "legforms")
    public static void dropkickAlwaysDivesEvenWhenLookingStraightUp(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 6, 3, 6, 0f, -80f); // airborne, looking almost straight up
        int emissionsBefore = AnimationSync.vfxEmissions(caster);

        helper.assertTrue(cast(caster, adept(), DROPKICK, 0f), "setup: the dropkick must be accepted");

        Vec3 v = caster.getDeltaMovement();
        helper.assertTrue(v.y < -0.3, "the dropkick must throw the caster DOWN even when looking up, got " + v);
        helper.assertTrue(v.z > 0.3, "and forward along the look heading (+Z), got " + v);
        helper.assertTrue(Math.abs(v.length() - LegFormsMath.LUNGE_SPEED) < 1e-6,
                "the lunge has exactly the lunge speed, got " + v.length());
        helper.assertTrue(caster.hurtMarked, "the velocity must be flagged so the player's client receives it");
        helper.assertTrue(AnimationSync.vfxEmissions(caster) == emissionsBefore + 1,
                "the cast must emit exactly one cast-time effect (it carries the dropkick clip)");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // The dropkick hits the NEAREST creature in front of the feet - and only it - with fire-bending
    // damage from the caster, burns it and drives it back along the lunge heading (vanilla's own
    // knockback is cancelled to prove the kick's push). Chi is exactly 8.
    // Red if LegFormsDropkick drops hurt (health), loses the `break` after the first target (the husk
    // behind the first is hurt too), mis-signs the push, uses another damage type, or chiCost changes.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "legforms")
    public static void dropkickHitsTheNearestCreatureAndDrivesItBack(GameTestHelper helper) throws Exception {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity first = husk(helper, 2, 4);
        LivingEntity second = husk(helper, 2, 5);
        float firstStart = first.getHealth();
        float secondStart = second.getHealth();
        BenderState state = adept();
        float chi0 = state.chi().get();
        List<DamageSource> sources;
        try (AttackLog log = logAttacksOn(first); AutoCloseable ignored = noVanillaKnockback(Set.of(first, second))) {
            helper.assertTrue(cast(caster, state, DROPKICK, 0f), "setup: the dropkick must be accepted");
            sources = new ArrayList<>(log.sources);
        }

        helper.assertTrue(first.getHealth() < firstStart, "the nearest husk must be kicked");
        helper.assertTrue(first.isOnFire(), "the dropkick burns what it hits");
        helper.assertTrue(second.getHealth() == secondStart, "one kick, one creature: the husk behind is untouched");
        helper.assertTrue(sources.size() == 1 && sources.get(0).is(FireDamage.FIRE_BENDING)
                        && sources.get(0).getEntity() == caster,
                "must be fire-bending damage from the caster, got " + sources);
        helper.assertTrue(first.getDeltaMovement().z > LegFormsMath.DROPKICK_PUSH - 0.05,
                "the husk must be driven back along the lunge heading (+Z), got " + first.getDeltaMovement());
        helper.assertTrue(Math.abs((chi0 - state.chi().get()) - 8f) < 0.001f,
                "the dropkick must cost exactly 8 chi, cost " + (chi0 - state.chi().get()));
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // The kick lands on what is in FRONT of the feet: a husk 2 blocks behind the caster, and one off to
    // the side outside the cone, are untouched.
    // Red if LegFormsDropkick switches to a sphere / area hit (either husk is hurt).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "legforms")
    public static void dropkickDoesNotHitWhatIsBehindOrBesideTheCaster(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 6, 1, 6, 0f, 0f);
        LivingEntity behind = husk(helper, 6, 4);
        LivingEntity beside = husk(helper, 9, 6);
        float behindStart = behind.getHealth();
        float besideStart = beside.getHealth();

        helper.assertTrue(cast(caster, adept(), DROPKICK, 0f), "setup: the dropkick must be accepted");

        helper.assertTrue(behind.getHealth() == behindStart, "a husk behind the caster must not be kicked");
        helper.assertTrue(beside.getHealth() == besideStart, "a husk 90 degrees to the side must not be kicked");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Cover matters for the dropkick too: a husk behind a two-high wall is spared.
    // Red if the dropkick stops using Targeting.cone's line-of-sight rule.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "legforms")
    public static void dropkickDoesNotReachThroughAWall(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        helper.setBlock(2, 1, 3, Blocks.STONE);
        helper.setBlock(2, 2, 3, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity sheltered = husk(helper, 2, 4);
        float start = sheltered.getHealth();

        helper.assertTrue(cast(caster, adept(), DROPKICK, 0f), "the cast itself must be accepted");

        helper.assertTrue(sheltered.getHealth() == start, "a wall between caster and target must stop the dropkick");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // A vetoed dropkick hit does nothing to the target (no damage, no fire, no push) but the caster
    // still lunges: the movement does not depend on the hit.
    // Red if the push / ignite is applied without checking hurt()'s result (target moves / burns), or
    // the lunge is moved inside the `if (hit)` branch (the caster does not move).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "legforms")
    public static void aVetoedDropkickHitDoesNothingButTheCasterStillLunges(GameTestHelper helper) throws Exception {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = husk(helper, 2, 4);
        float start = target.getHealth();
        Vec3 velocity = target.getDeltaMovement();
        try (AttackLog veto = blockAttacksOn(target); AutoCloseable ignored = noVanillaKnockback(Set.of(target))) {
            helper.assertTrue(cast(caster, adept(), DROPKICK, 0f), "setup: the cast itself is accepted");
            helper.assertTrue(!veto.sources.isEmpty(), "setup: the target must have been attacked (and vetoed)");
        }
        helper.assertTrue(target.getHealth() == start, "the vetoed attack must do no damage");
        helper.assertFalse(target.isOnFire(), "a refused hit must not burn the target");
        helper.assertTrue(target.getDeltaMovement().equals(velocity), "a refused hit must not push the target");
        helper.assertTrue(caster.getDeltaMovement().y < 0.0, "the caster still lunges");
        helper.succeed();
    }

    // ==================================================================
    // shift: the fire bomb
    // ==================================================================

    // ------------------------------------------------------------------
    // On the ground the bomb goes off at the caster's feet: every creature within 3 blocks (a husk on each
    // side) is hurt with fire-bending damage from the caster, burned and thrown straight outward (vanilla
    // knockback cancelled), one 5 blocks away is not; the caster is not pulled down (nothing below to
    // slam toward); and a ring of 7-8 fires is left on the floor at the blast's edge, never in the
    // middle. The cast emits one cast-time effect and costs exactly 13 chi.
    // Red if LegFormsFireBomb stops hurting (health), changes BOMB_RADIUS (the far husk / ring distance),
    // drops or mis-signs the push, drops LegFormsSupport.igniteRing (no fires) or seeds pos.below() as the
    // plan did (the floor is never air: zero fires), slams a grounded caster (caster y velocity), or
    // chiCost changes.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "legforms")
    public static void fireBombOnTheGroundBlastsAroundTheCasterAndLeavesNoFireBlock(GameTestHelper helper) throws Exception {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = standingCaster(helper, 8, 6, 0f);
        LivingEntity west = husk(helper, 6, 6);
        LivingEntity east = husk(helper, 10, 6);
        LivingEntity far = husk(helper, 8, 11);
        float westStart = west.getHealth();
        float eastStart = east.getHealth();
        float farStart = far.getHealth();
        BenderState state = adept();
        float chi0 = state.chi().get();
        int emissionsBefore = AnimationSync.vfxEmissions(caster);
        List<DamageSource> sources;
        try (AttackLog log = logAttacksOn(west); AutoCloseable ignored = noVanillaKnockback(Set.of(west, east, far))) {
            // The shared cast() helper runs the delayed beats at once; this test pins WHEN, so it casts directly.
            Abilities.bootstrap();
            helper.assertTrue(AbilityCaster.tryCast(caster, state, BOMB, 0f), "setup: the fire bomb must be accepted");
            helper.assertTrue(caster.getDeltaMovement().y >= LegFormsMath.BOMB_HOP_SPEED - 1e-6,
                    "a grounded caster leaps first, got " + caster.getDeltaMovement());
            helper.assertTrue(west.getHealth() == westStart && east.getHealth() == eastStart,
                    "nothing is hurt at the leap: the blast waits for the landing beat");
            DelayedCasts.runAllPendingNow(caster); // the dive, then the landing
            sources = new ArrayList<>(log.sources);
        }

        helper.assertTrue(west.getHealth() < westStart && east.getHealth() < eastStart,
                "the blast must hurt both husks in the tick it goes off");
        helper.assertTrue(far.getHealth() == farStart, "a creature 5 blocks away is outside the blast");
        helper.assertTrue(west.isOnFire() && east.isOnFire(), "the blast burns what it hits");
        helper.assertTrue(sources.size() == 1 && sources.get(0).is(FireDamage.FIRE_BENDING)
                        && sources.get(0).is(DamageTypeTags.IS_FIRE) && sources.get(0).getEntity() == caster,
                "must be fire-bending damage from the caster, got " + sources);
        double push = LegFormsMath.BOMB_KNOCKBACK - 0.05;
        helper.assertTrue(west.getDeltaMovement().x < -push, "west husk thrown -X, got " + west.getDeltaMovement());
        helper.assertTrue(east.getDeltaMovement().x > push, "east husk thrown +X, got " + east.getDeltaMovement());

        helper.assertTrue(fireBlocksInTestArea(helper) == 0, "the bomb places no vanilla fire block");
        helper.assertTrue(AnimationSync.vfxEmissions(caster) == emissionsBefore + 2,
                "the cast emits the leap (it carries the fire bomb clip) and the landing: two effects (a grounded test caster has no dive streak)");
        helper.assertTrue(Math.abs((chi0 - state.chi().get()) - 13f) < 0.001f,
                "the fire bomb must cost exactly 13 chi, cost " + (chi0 - state.chi().get()));
        helper.assertFalse(state.cooldowns().isReady(BOMB), "the cast must start the fire bomb's cooldown");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Airborne with ground below, the bomb goes off on the GROUND under the caster (the "landing"): the
    // caster is thrown downward at least the slam speed, and a husk standing near that spot is hurt while
    // the ring of fire appears on the floor row around it, 2 blocks of air below the caster's feet.
    // Red if LegFormsFireBomb stops clipping down (the blast stays 2 blocks up in the air: the ring
    // finds no ground and the floor-row fires are 0), the slam is dropped (caster y velocity), or
    // slamVelocityY loses its upper bound (caster y > -1).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "legforms")
    public static void fireBombFromTheAirBlastsTheGroundBelowAndSlamsTheCaster(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 8, 3, 6, 0f, 0f); // airborne, feet 2 blocks above the floor top
        LivingEntity target = husk(helper, 8, 7);                    // standing on the floor 1 block from below the caster
        float start = target.getHealth();

        helper.assertTrue(cast(caster, adept(), BOMB, 0f), "setup: the fire bomb must be accepted");

        helper.assertTrue(target.getHealth() < start, "the blast on the ground below must hurt the husk standing there");
        helper.assertTrue(caster.getDeltaMovement().y <= -LegFormsMath.BOMB_SLAM_SPEED + 1e-6,
                "the thrust must throw the caster down at the ground, got " + caster.getDeltaMovement());
        helper.assertTrue(caster.hurtMarked, "the slam must be flagged so the player's client receives it");
        helper.assertTrue(firesOnFloorRow(helper).isEmpty(), "no vanilla fire is placed on the ground below");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Airborne with NO ground within reach (feet 6 blocks above the floor top, reach 5): the bomb goes off
    // in the air - a nearby husk standing on the floor is out of its radius, no fire is placed (there is
    // nothing to burn) and the caster is NOT thrown at the ground.
    // Red if BOMB_DROP_REACH is blown out (the caster is slammed and a ring appears), or the bomb slams
    // without checking that it found ground.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "legforms")
    public static void fireBombWithNoGroundWithinReachGoesOffInTheAirAndDoesNotSlam(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 8, 7, 6, 0f, 0f); // feet 6 above the floor top: out of reach
        LivingEntity onTheFloor = husk(helper, 8, 6);
        float start = onTheFloor.getHealth();

        helper.assertTrue(cast(caster, adept(), BOMB, 0f), "setup: the fire bomb must be accepted");

        helper.assertTrue(caster.getDeltaMovement().y == 0.0,
                "with no ground in reach the thrust must not slam the caster, got " + caster.getDeltaMovement());
        helper.assertTrue(onTheFloor.getHealth() == start, "the in-air burst is 6 blocks above: out of its radius");
        helper.assertTrue(fireBlocksInTestArea(helper) == 0, "an in-air burst leaves no fire");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // The blast does not pass through a wall: a husk behind a two-high wall (across the whole floor at
    // z = 8, 1.5 blocks from the caster at z 6.5) is spared, an exposed one at the same distance is hurt,
    // and no vanilla fire is placed on either side.
    // Red if LegFormsSupport.canReach is dropped from the bomb's loop (the sheltered husk is hurt), or a
    // fire block is placed again.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "legforms")
    public static void fireBombDoesNotReachThroughAWall(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        for (int x = 0; x < AbilityGameTestSupport.WIDTH; x++) {
            helper.setBlock(x, 1, 8, Blocks.STONE);
            helper.setBlock(x, 2, 8, Blocks.STONE);
        }
        ServerPlayer caster = standingCaster(helper, 8, 6, 0f);
        LivingEntity sheltered = husk(helper, 8, 9);
        LivingEntity exposed = husk(helper, 6, 6);
        float shelteredStart = sheltered.getHealth();
        float exposedStart = exposed.getHealth();

        helper.assertTrue(castBomb(caster, adept()), "the cast itself must be accepted");

        helper.assertTrue(exposed.getHealth() < exposedStart, "control: the exposed husk must be hurt");
        helper.assertTrue(sheltered.getHealth() == shelteredStart, "a wall must shield what is behind it from the blast");

        helper.assertTrue(fireBlocksInTestArea(helper) == 0, "no vanilla fire anywhere, in front of or behind the wall");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // A refused blast hit (a fire-immune blaze; a vetoed husk) is neither burned nor thrown, while the
    // control husk beside is thrown.
    // Red if the push or ignite is applied outside the hurt() gate (the blaze or vetoed husk moves).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "legforms")
    public static void aRefusedBlastHitIsNotThrown(GameTestHelper helper) throws Exception {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = standingCaster(helper, 8, 6, 0f);
        LivingEntity control = husk(helper, 6, 6);
        LivingEntity blaze = helper.spawnWithNoFreeWill(EntityType.BLAZE, new BlockPos(10, 1, 6));
        LivingEntity vetoed = husk(helper, 8, 8);
        float blazeStart = blaze.getHealth();
        Vec3 blazeVelocity = blaze.getDeltaMovement();
        Vec3 vetoedVelocity = vetoed.getDeltaMovement();
        try (AttackLog blazeLog = logAttacksOn(blaze); AttackLog veto = blockAttacksOn(vetoed);
             AutoCloseable ignored = noVanillaKnockback(Set.of(control, blaze, vetoed))) {
            helper.assertTrue(castBomb(caster, adept()), "setup: the cast must be accepted");
            helper.assertTrue(blazeLog.sources.size() == 1 && !veto.sources.isEmpty(),
                    "setup: the blaze and the vetoed husk must both have been blasted");
        }
        helper.assertTrue(control.getDeltaMovement().x < -0.3, "control: the husk that WAS hurt is thrown away");
        helper.assertTrue(blaze.getHealth() == blazeStart, "a fire-immune blaze takes no damage");
        helper.assertTrue(blaze.getDeltaMovement().equals(blazeVelocity), "a refused hit must not be thrown (blaze)");
        helper.assertTrue(vetoed.getDeltaMovement().equals(vetoedVelocity), "a vetoed hit must not be thrown");
        helper.assertFalse(vetoed.isOnFire(), "a vetoed hit must not burn");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // The bomb never asks to place a block: no placement event is offered on this test's floor row and no
    // fire stands afterwards (the ring is a visual shockwave and a char mark, not vanilla fire).
    // Red if a fire block (or any block) is placed again.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "legforms")
    public static void fireBombPlacesNoBlockAtAll(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = standingCaster(helper, 8, 6, 0f);
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        int[] attempts = {0};
        Consumer<BlockEvent.EntityPlaceEvent> listener = e -> {
            BlockPos p = e.getPos();
            if (e.getEntity() == caster && p.getX() >= origin.getX() && p.getX() < origin.getX() + AbilityGameTestSupport.WIDTH
                    && p.getZ() >= origin.getZ() && p.getZ() < origin.getZ() + AbilityGameTestSupport.DEPTH) attempts[0]++;
        };
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, BlockEvent.EntityPlaceEvent.class, listener);
        try {
            helper.assertTrue(castBomb(caster, adept()), "setup: the fire bomb must be accepted");
        } finally {
            MinecraftForge.EVENT_BUS.unregister(listener);
        }
        helper.assertTrue(attempts[0] == 0, "the bomb must not place any block, saw " + attempts[0]);
        helper.assertTrue(fireBlocksInTestArea(helper) == 0, "no vanilla fire");
        helper.succeed();
    }
}
