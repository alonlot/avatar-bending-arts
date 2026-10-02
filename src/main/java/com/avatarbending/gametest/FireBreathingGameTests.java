package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.fire.FireBreathCurve;
import com.avatarbending.ability.fire.FireBreathMode;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.entity.fire.FireBreathConstruct;
import com.avatarbending.network.AnimationSync;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.registry.FireEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.AbilityGameTestSupport.cast;
import static com.avatarbending.gametest.AbilityGameTestSupport.freshFireState;
import static com.avatarbending.gametest.AbilityGameTestSupport.spawnCaster;
import static com.avatarbending.gametest.ProjectileGameTestSupport.AttackLog;
import static com.avatarbending.gametest.ProjectileGameTestSupport.blockAttacksOn;
import static com.avatarbending.gametest.ProjectileGameTestSupport.logAttacksOn;

/**
 * Plan 1D Task 15: Fire Breathing (Fire spec ability 11). L = the cone ({@code FireBreathing}), R =
 * the wall of fiery breath ({@code FireBreathingWall}, MODIFIER), shift = the smokescreen
 * ({@code FireBreathingSmoke}, SHIFT). All three spawn one {@code FireBreathConstruct} whose first
 * tick runs a tick after the cast, so nothing is hurt in the tick of the cast; tests wait for the
 * construct. Every cast goes through the real {@code AbilityCaster}
 * ({@link AbilityGameTestSupport#cast}); the caster has Fire Breathing learned and equipped at
 * Master (the only tier it can be cast at) and each variant is cast by its own id exactly as the
 * modifier / sneak key would send it.
 *
 * <p>Geometry: caster at relative (2,1,2) looking +Z (yaw 0), eye at (2.5, 2.62, 2.5), mouth at
 * (2.5, 2.47, 2.8). Targets are husks (1.95 tall, 0.6 wide, no daylight burning) on the stone floor,
 * so a level look from eye height passes through their boxes. A cone is 5 blocks long and 1.0 wide
 * at its far end (2.5 at full charge); the wall 6 long and 2.5 wide; the smoke cloud is centred 2
 * blocks ahead of the eye and 4 across. WRITTEN, NOT RUN (the controller runs GameTests once per
 * merged batch); each test names the production line that turns it red.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class FireBreathingGameTests {

    private static final String BREATH = "avatarbending:fire_breathing";
    private static final String WALL = "avatarbending:fire_breathing_wall";
    private static final String SMOKE = "avatarbending:fire_breathing_smoke";
    private static final ResourceLocation BREATH_ID = new ResourceLocation(BREATH);

    /** Test ticks until a cone is certainly over, a wall is certainly over, and a cloud is. */
    private static final int OVER_CONE = FireBreathCurve.CONE_LIFE_TICKS + 4;
    private static final int OVER_WALL = FireBreathCurve.WALL_LIFE_TICKS + 4;

    private FireBreathingGameTests() {}

    private static BenderState master() {
        return freshFireState(MasteryTier.MASTER, BREATH);
    }

    private static Mob husk(GameTestHelper helper, int x, int z) {
        return helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(x, 1, z));
    }

    private static List<FireBreathConstruct> breathsOf(GameTestHelper helper, ServerPlayer caster) {
        AABB wide = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(64.0);
        return helper.getLevel().getEntitiesOfClass(FireBreathConstruct.class, wide,
                b -> caster.getUUID().equals(b.ownerId()));
    }

    /** Turns a (detached) caster to face {@code yaw} on the level: not ServerPlayer.lookAt, which NPEs without a connection. */
    private static void face(ServerPlayer caster, float yaw) {
        caster.setYRot(yaw);
        caster.setXRot(0f);
        caster.setYHeadRot(yaw);
    }

    private static boolean hurt(LivingEntity e, float start) {
        return e.getHealth() < start;
    }

    /** True if any fire block exists in the columns x in [minX, maxX] of the test volume (all heights and depths). */
    private static boolean fireInColumns(GameTestHelper helper, int minX, int maxX) {
        for (int x = minX; x <= maxX; x++) {
            for (int y = 0; y < 6; y++) {
                for (int z = 0; z < AbilityGameTestSupport.DEPTH; z++) {
                    if (helper.getBlockState(new BlockPos(x, y, z)).is(Blocks.FIRE)) return true;
                }
            }
        }
        return false;
    }

    private static void wallOf(GameTestHelper helper, Block block, int minX, int maxX, int z) {
        for (int x = minX; x <= maxX; x++) {
            for (int y = 1; y <= 4; y++) helper.setBlock(x, y, z, block);
        }
    }

    // ------------------------------------------------------------------
    // L: a breath is not instant - nothing is hurt in the cast tick - then it hurts a creature in
    // front and sets it alight. One construct in CONE mode; one cast-time effect (it carries the
    // release clip).
    // Red if: FireBreathConstruct.strike stops calling damageOnce (health), the
    // `creature.setSecondsOnFire` after a landed hit goes (isOnFire), FireBreathing.execute stops
    // spawning the construct (the count) or drops its ctx.vfx().play (emission count).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firebreathing")
    public static void coneHurtsACreatureInFrontAndSetsItAlightAfterTheCast(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = husk(helper, 2, 5);
        float start = target.getHealth();
        int emissionsBefore = AnimationSync.vfxEmissions(caster);

        helper.assertTrue(cast(caster, master(), BREATH, 0f), "setup: the breath must be accepted");

        List<FireBreathConstruct> breaths = breathsOf(helper, caster);
        helper.assertTrue(breaths.size() == 1 && breaths.get(0).mode() == FireBreathMode.CONE,
                "one cast must spawn one CONE construct, got " + breaths.size());
        helper.assertTrue(target.getHealth() == start, "a breath is not instant: nothing is hurt in the tick it is cast");
        helper.assertTrue(AnimationSync.vfxEmissions(caster) == emissionsBefore + 1,
                "the cast must emit exactly one cast-time effect (it carries the release clip), got "
                        + (AnimationSync.vfxEmissions(caster) - emissionsBefore));

        helper.runAfterDelay(OVER_CONE, () -> {
            helper.assertTrue(hurt(target, start), "the breath must hurt a creature in front of the caster");
            helper.assertTrue(target.isOnFire(), "a creature the breath hurt must be set alight");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // L: only what the cone touches is hurt. Caster at (8,1,2) facing +Z: a creature 3 blocks ahead is
    // hurt; one 2 blocks to the side right by the mouth (the cone is 0.3 wide there), one 5 to the
    // side and one behind the caster are not.
    // Red if FireBreathGeometry.touchesCone loses its radius (a bystander is hurt) or its slab test
    // (the one behind is hurt), or the breath stops hurting at all (the control target).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firebreathing")
    public static void coneHurtsOnlyWhatItTouches(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 8, 1, 2, 0f, 0f);
        LivingEntity inLine = husk(helper, 8, 5);
        LivingEntity nearSide = husk(helper, 10, 3);
        LivingEntity farSide = husk(helper, 13, 5);
        LivingEntity behind = husk(helper, 8, 0);
        float[] start = {inLine.getHealth(), nearSide.getHealth(), farSide.getHealth(), behind.getHealth()};

        helper.assertTrue(cast(caster, master(), BREATH, 0f), "setup: the breath must be accepted");

        helper.runAfterDelay(OVER_CONE, () -> {
            helper.assertTrue(hurt(inLine, start[0]), "the control target in the cone must be hurt");
            helper.assertFalse(hurt(nearSide, start[1]), "a creature 2 blocks to the side by the mouth must not be hurt");
            helper.assertFalse(hurt(farSide, start[2]), "a creature 5 blocks to the side must not be hurt");
            helper.assertFalse(hurt(behind, start[3]), "a creature behind the caster must not be hurt");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // L: holding longer widens the cone. Two lanes in one test (same geometry): a creature 2 blocks off
    // the axis at 3.7 blocks is outside a TAP cone (0.8 wide there) and inside a FULL charge (1.9). The
    // constructs also report the radius they were built with.
    // Red if FireBreathCurve.coneRadius ignores the charge, FireBreathing passes a constant charge
    // (the plan's draft read it, but a lost `usesCharge()` override makes AbilityCaster pass 0), or
    // the tap cone grows (the tap creature is hurt).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firebreathing")
    public static void holdingLongerMakesTheConeWider(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer tapCaster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        ServerPlayer fullCaster = spawnCaster(helper, 8, 1, 2, 0f, 0f);
        LivingEntity tapTarget = husk(helper, 4, 6);
        LivingEntity fullTarget = husk(helper, 10, 6);
        float tapStart = tapTarget.getHealth(), fullStart = fullTarget.getHealth();

        helper.assertTrue(cast(tapCaster, master(), BREATH, 0f), "setup: the tap must be accepted");
        helper.assertTrue(cast(fullCaster, master(), BREATH, 1f), "setup: the full charge must be accepted");
        helper.assertTrue(breathsOf(helper, tapCaster).get(0).endRadius() == FireBreathCurve.CONE_BASE_RADIUS,
                "a tap breath is the base width");
        helper.assertTrue(breathsOf(helper, fullCaster).get(0).endRadius() == FireBreathCurve.CONE_CHARGED_RADIUS,
                "a full charge reaches the charged width: the caster must receive the charge");

        helper.runAfterDelay(OVER_CONE, () -> {
            helper.assertFalse(hurt(tapTarget, tapStart), "a tap cone must not reach a creature 2 blocks off its axis");
            helper.assertTrue(hurt(fullTarget, fullStart), "a fully charged cone must");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // R vs L: the cone follows the head, the wall stays where it was breathed. Both casters breathe
    // along +Z with a husk ahead and one to the east (3 blocks beside the caster); after the front has
    // arrived both casters turn east. The cone then sweeps the east creature; the wall does not move.
    // Red if FireBreathMode.WALL.followsHead() is true (the wall's east creature is hurt), or the
    // cone stops following (setPos/axis update in constructTick: its east creature is not).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firebreathing")
    public static void theConeFollowsTheHeadButTheWallStaysWhereItWasBreathed(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer coneCaster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        ServerPlayer wallCaster = spawnCaster(helper, 10, 1, 2, 0f, 0f);
        LivingEntity coneAhead = husk(helper, 2, 5), coneEast = husk(helper, 5, 2);
        LivingEntity wallAhead = husk(helper, 10, 5), wallEast = husk(helper, 13, 2);
        float[] start = {coneAhead.getHealth(), coneEast.getHealth(), wallAhead.getHealth(), wallEast.getHealth()};

        helper.assertTrue(cast(coneCaster, master(), BREATH, 0f), "setup: the cone must be accepted");
        helper.assertTrue(cast(wallCaster, master(), WALL, 0f), "setup: the wall must be accepted");
        FireBreathConstruct cone = breathsOf(helper, coneCaster).get(0);
        FireBreathConstruct wall = breathsOf(helper, wallCaster).get(0);
        helper.assertTrue(wall.mode() == FireBreathMode.WALL, "the modifier variant must breathe a WALL");

        helper.runAfterDelay(4, () -> {
            face(coneCaster, -90f); // east: yaw -90 looks along +X
            face(wallCaster, -90f);
        });
        helper.runAfterDelay(6, () -> {
            helper.assertTrue(cone.axis().x > 0.9, "the cone must have turned with the head, axis " + cone.axis());
            helper.assertTrue(wall.axis().z > 0.9 && Math.abs(wall.axis().x) < 1e-6,
                    "the wall must stay where it was breathed, axis " + wall.axis());
        });
        helper.runAfterDelay(OVER_WALL, () -> {
            helper.assertTrue(hurt(coneAhead, start[0]), "setup: the cone hurts the creature it was first aimed at");
            helper.assertTrue(hurt(coneEast, start[1]), "the cone follows the head and must hurt the creature to the east");
            helper.assertTrue(hurt(wallAhead, start[2]), "the wall hurts the creature in front of it");
            helper.assertFalse(hurt(wallEast, start[3]), "the wall does not turn: the creature to the east must be spared");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // A REFUSED hit does nothing more: the creature is attacked exactly once over the whole breath (the
    // dedup holds even for a refused hit), takes nothing and is not set alight.
    // Red if strike() ignites regardless of damageOnce's result (isOnFire), or the dedup is lost (a
    // second attack is recorded in the 10 ticks the cone lives).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firebreathing")
    public static void aRefusedHitDoesNotIgniteAndIsNotRetried(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = husk(helper, 2, 5);
        float start = target.getHealth();
        AttackLog log = blockAttacksOn(target);
        try {
            helper.assertTrue(cast(caster, master(), BREATH, 0f), "setup: the breath must be accepted");
        } catch (RuntimeException | Error e) {
            log.close();
            throw e;
        }
        helper.runAfterDelay(OVER_CONE, () -> {
            try {
                helper.assertTrue(log.sources.size() == 1,
                        "the creature must have been attacked exactly once, got " + log.sources.size());
                helper.assertTrue(target.getHealth() == start, "setup: the cancelled attack deals nothing");
                helper.assertFalse(target.isOnFire(), "a creature that refused the hit must not be set alight");
                helper.succeed();
            } finally {
                log.close();
            }
        });
    }

    // ------------------------------------------------------------------
    // The damage is real fire-bending damage from the caster (Amendment 1), once per creature per
    // breath: in minecraft:is_fire, the caster as the cause and the breath as the direct entity; a
    // fire-immune blaze further along the cone takes nothing; the husk is attacked exactly once although
    // the cone covers it on every one of its ten ticks.
    // Red if strike() deals playerAttack/another source instead of FireDamage.source(level, this,
    // owner) (the source assertions, the blaze takes damage), or calls hurt() every tick (attack count).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firebreathing")
    public static void breathIsFireBendingDamageOncePerCreatureAndABlazeIgnoresIt(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity husk = husk(helper, 2, 5);
        LivingEntity blaze = helper.spawnWithNoFreeWill(EntityType.BLAZE, new BlockPos(2, 1, 7));
        float blazeStart = blaze.getHealth();
        AttackLog huskLog = logAttacksOn(husk);
        AttackLog blazeLog = logAttacksOn(blaze);
        try {
            helper.assertTrue(cast(caster, master(), BREATH, 0f), "setup: the breath must be accepted");
        } catch (RuntimeException | Error e) {
            huskLog.close();
            blazeLog.close();
            throw e;
        }
        helper.runAfterDelay(OVER_CONE, () -> {
            try {
                // The burning husk also takes vanilla ON_FIRE ticks, which are not the breath's: count its own hits.
                long breathHits = huskLog.sources.stream().filter(s -> s.is(FireDamage.FIRE_BENDING)).count();
                helper.assertTrue(breathHits == 1, "the husk must be hit by the breath exactly once per breath, got " + breathHits);
                DamageSource source = huskLog.sources.stream().filter(s -> s.is(FireDamage.FIRE_BENDING)).findFirst().get();
                helper.assertTrue(source.is(FireDamage.FIRE_BENDING), "must be avatarbending:fire_bending, got "
                        + source.type().msgId());
                helper.assertTrue(source.is(DamageTypeTags.IS_FIRE), "must be in minecraft:is_fire");
                helper.assertTrue(source.getEntity() == caster, "the causing entity must be the bender");
                helper.assertTrue(source.getDirectEntity() instanceof FireBreathConstruct, "the direct entity must be the breath");
                helper.assertTrue(blazeLog.sources.size() == 1 && blazeLog.sources.get(0).is(FireDamage.FIRE_BENDING),
                        "setup: the blaze must have been breathed on once with fire-bending damage, or 'no damage' proves nothing");
                helper.assertTrue(blaze.getHealth() == blazeStart, "a fire-immune blaze must take no damage from the breath");
                helper.succeed();
            } finally {
                huskLog.close();
                blazeLog.close();
            }
        });
    }

    // ------------------------------------------------------------------
    // Cover: a flame stops at the first block ON ITS AXIS. A one-block stone pillar stands in the cone's
    // way 3.5 blocks ahead of the eye (x=2, z=6); a FULL charge is 2 blocks wide out there. The creature
    // in front of the pillar is hurt. A creature 2 blocks to the side and BEHIND the pillar's plane is
    // wholly in the cone's width and in plain sight of the caster (the line to it passes beside the
    // pillar), so only the flame's reach - ended by the pillar - spares it.
    // Red if the wall clip in constructTick is removed or mis-measured (the side creature is hurt), or
    // the front creature is not hurt (the reach is measured wrongly short).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firebreathing")
    public static void aPillarOnTheAxisEndsTheFlameSoNothingBeyondItsPlaneIsHurt(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        for (int y = 1; y <= 4; y++) helper.setBlock(2, y, 6, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity inFront = husk(helper, 2, 4);
        LivingEntity besideAndBehind = husk(helper, 4, 7);
        float frontStart = inFront.getHealth(), behindStart = besideAndBehind.getHealth();

        helper.assertTrue(cast(caster, master(), BREATH, 1f), "setup: the breath must be accepted");

        helper.runAfterDelay(OVER_CONE, () -> {
            helper.assertTrue(hurt(inFront, frontStart), "the creature in front of the pillar must be hurt");
            helper.assertFalse(hurt(besideAndBehind, behindStart),
                    "the flame ends at the pillar: a creature beyond its plane must be spared even in plain sight");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // Cover, second guard: the cone's own axis is clear but a stone pillar stands between the caster's
    // eye and a creature inside the (fully charged) cone's width, 2 blocks off the axis. Two lanes:
    // with the pillar (spared) and without (the control, hurt - proving the geometry reaches it).
    // Red if FireBreathConstruct.canSee is removed from strike() (the covered creature is hurt), or the
    // control creature is not hurt (the geometry no longer reaches it).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firebreathing")
    public static void aCreatureHiddenBehindAPillarInsideTheConeIsNotHurt(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        for (int y = 1; y <= 3; y++) helper.setBlock(9, y, 4, Blocks.STONE); // between the eye (8.5, 2.5) and the husk (10.5, 6.5)
        ServerPlayer covered = spawnCaster(helper, 8, 1, 2, 0f, 0f);
        ServerPlayer open = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity behindPillar = husk(helper, 10, 6);
        LivingEntity inTheOpen = husk(helper, 4, 6);
        float coveredStart = behindPillar.getHealth(), openStart = inTheOpen.getHealth();

        helper.assertTrue(cast(covered, master(), BREATH, 1f), "setup: the covered caster's breath must be accepted");
        helper.assertTrue(cast(open, master(), BREATH, 1f), "setup: the open caster's breath must be accepted");

        helper.runAfterDelay(OVER_CONE, () -> {
            helper.assertTrue(hurt(inTheOpen, openStart), "control: the unobstructed creature in the wide cone must be hurt");
            helper.assertFalse(hurt(behindPillar, coveredStart), "a creature the caster cannot see must not be hurt");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // Blocks: the spot the flame ends on is lit, through the REAL hit face. The wall is flammable planks
    // at z=6 (fire can be placed in the pocket in front of them) in one lane and stone in the other (no
    // fire can be placed there: nothing flammable and no ground under the pocket). Exactly one fire in
    // the planks lane (the cone's block cap is 2 and only the impact is tried), none in the stone lane.
    // Red if igniteBlocks seeds with BlockPos.containing(hit.getLocation()) (inside the planks: no fire),
    // drops the impact ignite, or lights unconditionally (the stone lane burns).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firebreathing")
    public static void theFlameLightsTheSpotItEndsOnWhenItCanBurnThere(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        wallOf(helper, Blocks.OAK_PLANKS, 0, 4, 6);
        wallOf(helper, Blocks.STONE, 6, 10, 6);
        ServerPlayer planksCaster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        ServerPlayer stoneCaster = spawnCaster(helper, 8, 1, 2, 0f, 0f);

        helper.assertTrue(cast(planksCaster, master(), BREATH, 0f), "setup: the planks lane breath must be accepted");
        helper.assertTrue(cast(stoneCaster, master(), BREATH, 0f), "setup: the stone lane breath must be accepted");

        helper.runAfterDelay(OVER_CONE, () -> {
            helper.assertTrue(helper.getBlockState(new BlockPos(2, 2, 5)).is(Blocks.FIRE),
                    "the pocket in front of the planks the flame ended on must be alight");
            int fires = 0;
            for (int x = 0; x < 5; x++) {
                for (int y = 0; y < 6; y++) {
                    for (int z = 0; z < AbilityGameTestSupport.DEPTH; z++) {
                        if (helper.getBlockState(new BlockPos(x, y, z)).is(Blocks.FIRE)) fires++;
                    }
                }
            }
            helper.assertTrue(fires >= 1 && fires <= FireBreathCurve.CONE_BLOCK_CAP,
                    "the cone lights at most its block cap (" + FireBreathCurve.CONE_BLOCK_CAP + "), got " + fires);
            helper.assertFalse(fireInColumns(helper, 6, 10), "stone cannot burn and offers no fire a place: nothing is lit");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // Blocks: a claim mod's veto is honoured and the event reports the real face. A listener cancels the
    // fire placement at the pocket in front of the planks (and records what it saw): no fire results,
    // and the event named the PLANKS as the block it was placed against - the real hit face (NORTH), not
    // a hard-coded UP (which would name the air below).
    // Red if igniteBlocks bypasses FireWorldEdit (no event, fire appears), or passes a fixed face.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firebreathing")
    public static void aVetoedIgnitionLightsNothingAndTheEventNamesTheRealFace(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        wallOf(helper, Blocks.OAK_PLANKS, 0, 4, 6);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        BlockPos pocket = helper.absolutePos(new BlockPos(2, 2, 5));
        List<BlockState> placed = new ArrayList<>();
        List<BlockState> against = new ArrayList<>();
        Consumer<BlockEvent.EntityPlaceEvent> listener = e -> {
            if (!e.getPos().equals(pocket)) return; // only this test's pocket: a leaked listener stays harmless
            placed.add(e.getPlacedBlock());
            against.add(e.getPlacedAgainst());
            e.setCanceled(true);
        };
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, BlockEvent.EntityPlaceEvent.class, listener);
        try {
            helper.assertTrue(cast(caster, master(), BREATH, 0f), "setup: the breath must be accepted");
        } catch (RuntimeException | Error e) {
            MinecraftForge.EVENT_BUS.unregister(listener);
            throw e;
        }
        helper.runAfterDelay(OVER_CONE, () -> {
            try {
                helper.assertFalse(helper.getBlockState(new BlockPos(2, 2, 5)).is(Blocks.FIRE),
                        "a vetoed placement must leave no fire behind");
                helper.assertTrue(!placed.isEmpty(), "the ignition must go through the place event (FireWorldEdit)");
                helper.assertTrue(placed.get(0).is(Blocks.FIRE), "the event must report fire being placed");
                helper.assertTrue(against.get(0).is(Blocks.OAK_PLANKS),
                        "the event must name the planks the flame hit as placedAgainst (the real face), got " + against.get(0));
                helper.succeed();
            } finally {
                MinecraftForge.EVENT_BUS.unregister(listener);
            }
        });
    }

    // ------------------------------------------------------------------
    // R: the wall lights a line of fire on the ground along its length (a cone does not). On the stone
    // floor the wall's points fall at 1.5, 3.0 and 4.5 blocks from the mouth: blocks z=4, 5 and 7 of its
    // column. The cone's lane stays dark.
    // Red if the line loop is dropped or limited to the wrong mode (the wall lane is dark / the cone
    // lane burns), or groundSpot stops finding the ground under an eye-height point.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firebreathing")
    public static void theWallLightsALineOfFireOnTheGroundAndTheConeDoesNot(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer wallCaster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        ServerPlayer coneCaster = spawnCaster(helper, 8, 1, 2, 0f, 0f);

        helper.assertTrue(cast(wallCaster, master(), WALL, 0f), "setup: the wall must be accepted");
        helper.assertTrue(cast(coneCaster, master(), BREATH, 0f), "setup: the cone must be accepted");

        helper.runAfterDelay(FireBreathCurve.FRONT_TICKS + 4, () -> {
            for (int z : new int[] {4, 5, 7}) {
                helper.assertTrue(helper.getBlockState(new BlockPos(2, 1, z)).is(Blocks.FIRE),
                        "the wall must light the ground at z=" + z);
            }
            helper.assertFalse(fireInColumns(helper, 7, 9), "a cone over open ground lights nothing");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // Life: a cone ends after its ten ticks, a wall after twenty (and the wall is still there at the
    // cone's end).
    // Red if FireBreathMode's lifetimes change, or spawn() is given the wrong life (the checks of the
    // alive / gone ticks).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firebreathing")
    public static void aConeEndsAfterTenTicksAndAWallAfterTwenty(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer cone = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        ServerPlayer wall = spawnCaster(helper, 8, 1, 2, 0f, 0f);
        helper.assertTrue(cast(cone, master(), BREATH, 0f), "setup: the cone must be accepted");
        helper.assertTrue(cast(wall, master(), WALL, 0f), "setup: the wall must be accepted");

        helper.runAfterDelay(6, () -> {
            helper.assertTrue(breathsOf(helper, cone).size() == 1, "the cone must still be breathing at tick 6");
        });
        helper.runAfterDelay(FireBreathCurve.CONE_LIFE_TICKS + 3, () -> {
            helper.assertTrue(breathsOf(helper, cone).isEmpty(), "the cone must be gone after its ten ticks");
            helper.assertTrue(breathsOf(helper, wall).size() == 1, "the wall must outlast the cone");
        });
        helper.runAfterDelay(FireBreathCurve.WALL_LIFE_TICKS + 3, () -> {
            helper.assertTrue(breathsOf(helper, wall).isEmpty(), "the wall must be gone after its twenty ticks");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // R: a creature is hurt ONCE however many of the wall's twenty ticks it stands in it, and the wall
    // is a different construct from the cone's (own id: the variant's).
    // Red if the dedup is lost (damageOnce replaced by hurt per tick: a second attack is recorded), or
    // the variant stamps the root's ability id.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firebreathing")
    public static void theWallHurtsEachCreatureExactlyOnceAndCarriesTheVariantId(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = husk(helper, 2, 4);
        AttackLog log = logAttacksOn(target);
        try {
            helper.assertTrue(cast(caster, master(), WALL, 0f), "setup: the wall must be accepted");
            helper.assertTrue(new ResourceLocation(WALL).equals(breathsOf(helper, caster).get(0).abilityId()),
                    "the wall construct must carry the variant's ability id");
        } catch (RuntimeException | Error e) {
            log.close();
            throw e;
        }
        helper.runAfterDelay(OVER_WALL, () -> {
            try {
                long hits = log.sources.stream().filter(s -> s.is(FireDamage.FIRE_BENDING)).count();
                helper.assertTrue(hits == 1, "the creature must be attacked exactly once per wall, got " + hits);
                helper.succeed();
            } finally {
                log.close();
            }
        });
    }

    // ------------------------------------------------------------------
    // Shift: the smokescreen hurts nobody and blinds only the HOSTILE creatures it can reach. Caster at
    // (2,1,2) facing +Z: the cloud is centred 2 blocks ahead of the eye, 4 across. A husk in it is
    // blinded; a cow in it is not (not hostile); a husk behind a stone wall inside its radius is not
    // (smoke does not pass walls); a husk outside the radius is not. The blinded husk takes no damage,
    // is not set alight and is never even attacked; the caster is not blinded.
    // Red if blind() drops its isHostile filter (the cow), its boxInSphere test (the far husk), its
    // canSee test (the walled husk), or the smoke construct damages (attack log / health).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firebreathing")
    public static void theSmokescreenBlindsOnlyHostileCreaturesItCanReachAndHurtsNobody(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        wallOf(helper, Blocks.STONE, 0, 4, 6);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        Mob inCloud = husk(helper, 2, 5);
        Mob cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(3, 1, 5));
        Mob walled = husk(helper, 2, 8);
        Mob outside = husk(helper, 7, 4);
        float start = inCloud.getHealth();
        AttackLog log = logAttacksOn(inCloud);
        try {
            helper.assertTrue(cast(caster, master(), SMOKE, 0f), "setup: the smokescreen must be accepted");
            helper.assertTrue(breathsOf(helper, caster).get(0).mode() == FireBreathMode.SMOKE,
                    "the shift variant must breathe SMOKE");
        } catch (RuntimeException | Error e) {
            log.close();
            throw e;
        }
        helper.runAfterDelay(4, () -> {
            try {
                helper.assertTrue(inCloud.hasEffect(MobEffects.BLINDNESS), "a hostile creature in the cloud must be blinded");
                helper.assertFalse(cow.hasEffect(MobEffects.BLINDNESS), "a cow is not hostile and must not be blinded");
                helper.assertFalse(walled.hasEffect(MobEffects.BLINDNESS), "smoke does not pass through a wall");
                helper.assertFalse(outside.hasEffect(MobEffects.BLINDNESS), "a creature outside the cloud must not be blinded");
                helper.assertFalse(caster.hasEffect(MobEffects.BLINDNESS), "the caster must not be blinded by their own smoke");
                helper.assertTrue(inCloud.getHealth() == start, "the smokescreen deals no damage");
                helper.assertFalse(inCloud.isOnFire(), "and sets nothing alight");
                helper.assertTrue(log.sources.isEmpty(), "and attacks nobody at all, saw " + log.sources.size());
                helper.assertFalse(fireInColumns(helper, 0, 15), "and lights no block");
                helper.succeed();
            } finally {
                log.close();
            }
        });
    }

    // ------------------------------------------------------------------
    // Shift: a mob that was after the caster counts as hostile even if it is no monster (a cow), is
    // blinded, and LOSES its target - the smoke masks a retreat. An untargeting cow beside it is neither.
    // Red if isHostile drops its `mob.getTarget() == owner` branch (the targeting cow is not blinded), or
    // blind() drops `mob.setTarget(null)` (the targets survive).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firebreathing")
    public static void aSmokescreenMakesMobsThatWereAfterTheCasterLoseThem(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        Mob hunter = husk(helper, 2, 5);
        Mob angryCow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(0, 1, 5));
        Mob calmCow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(4, 1, 5));
        hunter.setTarget(caster);
        angryCow.setTarget(caster);
        helper.assertTrue(hunter.getTarget() == caster && angryCow.getTarget() == caster, "setup: both mobs target the caster");

        helper.assertTrue(cast(caster, master(), SMOKE, 0f), "setup: the smokescreen must be accepted");

        helper.runAfterDelay(4, () -> {
            helper.assertTrue(hunter.hasEffect(MobEffects.BLINDNESS) && hunter.getTarget() != caster,
                    "the husk must be blinded and no longer target the caster (a husk with live AI may pick another player)");
            helper.assertTrue(angryCow.hasEffect(MobEffects.BLINDNESS) && angryCow.getTarget() != caster,
                    "a non-monster mob that was after the caster is hostile too: blinded, target lost");
            helper.assertFalse(calmCow.hasEffect(MobEffects.BLINDNESS), "a calm cow is left alone");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // Shift: the blindness is renewed while a creature stays in the cloud and wears off after it. A
    // blinded husk still has it at tick 56 (the cloud's third refresh at tick 21 lasts to tick 61; the
    // first two would have ended at 41 and 51) and has lost it by tick 90.
    // Red if smokeRefreshes stops firing after the first tick (blind at 56 fails), or the effect has no
    // duration (blind at 4 fails), or the cloud never expires its effects (blind at 90).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firebreathing", timeoutTicks = 120)
    public static void smokeBlindnessIsRenewedWhileTheyStayAndWearsOffAfter(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        Mob inCloud = husk(helper, 2, 5);
        helper.assertTrue(cast(caster, master(), SMOKE, 0f), "setup: the smokescreen must be accepted");

        helper.runAfterDelay(4, () -> helper.assertTrue(inCloud.hasEffect(MobEffects.BLINDNESS), "blinded at tick 4"));
        helper.runAfterDelay(56, () -> helper.assertTrue(inCloud.hasEffect(MobEffects.BLINDNESS),
                "still blinded at tick 56: the cloud must have renewed it at ticks 11 and 21"));
        helper.runAfterDelay(90, () -> {
            helper.assertFalse(inCloud.hasEffect(MobEffects.BLINDNESS), "the blindness must wear off after the cloud is gone");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // Owner gone: a breath of a caster who has left (here: removed before the construct's next tick)
    // hurts nobody and ends. Damage with no causing entity would sail past PvP-off and claim mods.
    // Red if FireBreathConstruct.constructTick loses its `owner == null` guard (it NPEs on the null
    // owner or attacks with no causing entity: the log is non-empty / the breath outlives the owner).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firebreathing")
    public static void aBreathOfAnOfflineOwnerHurtsNobodyAndEnds(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = husk(helper, 2, 5);
        float start = target.getHealth();
        AttackLog log = logAttacksOn(target);
        try {
            helper.assertTrue(cast(caster, master(), BREATH, 0f), "setup: the breath must be accepted");
            helper.assertTrue(breathsOf(helper, caster).size() == 1, "setup: one breath must be alive");
            caster.setRemoved(Entity.RemovalReason.DISCARDED); // the owner leaves
        } catch (RuntimeException | Error e) {
            log.close();
            throw e;
        }
        helper.runAfterDelay(4, () -> {
            try {
                helper.assertTrue(log.sources.isEmpty(),
                        "an offline owner's breath must not attack anyone, saw " + log.sources.size() + " attack(s)");
                helper.assertTrue(target.getHealth() == start, "the target must be unhurt");
                helper.assertFalse(target.isOnFire(), "and not set alight");
                helper.assertTrue(breathsOf(helper, caster).isEmpty(), "the ownerless breath must end");
            } finally {
                log.close();
            }
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // Dead caster: a breath whose caster is no longer alive does nothing and ends.
    // Red if constructTick loses its `!owner.isAlive()` check.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firebreathing")
    public static void aBreathOfADeadCasterHurtsNobodyAndEnds(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = husk(helper, 2, 5);
        float start = target.getHealth();
        helper.assertTrue(cast(caster, master(), BREATH, 0f), "setup: the breath must be accepted");
        caster.setHealth(0f);
        helper.runAfterDelay(4, () -> {
            helper.assertTrue(target.getHealth() == start, "a dead caster's breath must not hurt anyone");
            helper.assertTrue(breathsOf(helper, caster).isEmpty(), "and must end");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // The sustained effect is stopped on EVERY way out. A cone's effect is running at tick 3 and
    // stopped once it has expired; a wall's is running at tick 4 and stopped as soon as its owner is
    // gone (the discard path). Held by reference from the cast: a removed construct still reports it.
    // Red if FireBreathConstruct.remove() / onExpire() stop calling stopEffect (running stays true), or
    // the effect is never started (effectStarted false).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firebreathing")
    public static void theSustainedEffectStopsWhenTheBreathExpiresOrItsOwnerLeaves(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer coneCaster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        ServerPlayer wallCaster = spawnCaster(helper, 8, 1, 2, 0f, 0f);
        helper.assertTrue(cast(coneCaster, master(), BREATH, 0f), "setup: the cone must be accepted");
        helper.assertTrue(cast(wallCaster, master(), WALL, 0f), "setup: the wall must be accepted");
        FireBreathConstruct cone = breathsOf(helper, coneCaster).get(0);
        FireBreathConstruct wall = breathsOf(helper, wallCaster).get(0);

        helper.runAfterDelay(4, () -> {
            helper.assertTrue(cone.effectRunning(), "the cone's sustained effect must be running while it breathes");
            helper.assertTrue(wall.effectRunning(), "the wall's sustained effect must be running while it stands");
            wallCaster.setRemoved(Entity.RemovalReason.DISCARDED); // the wall's owner leaves
        });
        helper.runAfterDelay(7, () -> {
            helper.assertTrue(wall.isRemoved() && wall.effectStarted() && !wall.effectRunning(),
                    "a wall whose owner left must be gone with its effect stopped");
        });
        helper.runAfterDelay(OVER_CONE, () -> {
            helper.assertTrue(cone.isRemoved() && cone.effectStarted() && !cone.effectRunning(),
                    "an expired cone must be gone with its effect stopped");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // Chi, cooldown, tier. The breath costs 12 chi (24 at full charge: it uses the charge), a 30 tick
    // cooldown refuses an immediate repeat without spending, and an Adept cannot cast a Master ability.
    // Red if chiCost()/cooldownTicks() change, usesCharge() is dropped (a full charge costs 12), or
    // requiredTier() drops to ADEPT (the Adept cast is accepted).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firebreathing")
    public static void breathSpendsChiBillsTheChargeHasACooldownAndNeedsMaster(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        BenderState state = master();
        float chi0 = state.chi().get();
        helper.assertTrue(cast(caster, state, BREATH, 0f), "setup: the first breath must be accepted");
        helper.assertTrue(Math.abs((chi0 - state.chi().get()) - 12f) < 0.001f,
                "an uncharged breath must cost exactly 12 chi, cost " + (chi0 - state.chi().get()));
        float chi1 = state.chi().get();
        helper.assertFalse(cast(caster, state, BREATH, 0f), "an immediate second breath must hit the cooldown");
        helper.assertTrue(state.chi().get() == chi1, "a refused cast must not spend chi");
        helper.assertFalse(state.cooldowns().isReady(BREATH), "the breath must be on cooldown");
        helper.assertTrue(breathsOf(helper, caster).size() == 1, "a refused cast must not spawn a second breath");

        ServerPlayer charger = spawnCaster(helper, 8, 1, 2, 0f, 0f);
        BenderState charged = master();
        float chiC = charged.chi().get();
        helper.assertTrue(cast(charger, charged, BREATH, 1f), "setup: a full charge must be accepted");
        helper.assertTrue(Math.abs((chiC - charged.chi().get()) - 24f) < 0.001f,
                "a full charge must be billed 12 * (1 + 1) = 24 chi, cost " + (chiC - charged.chi().get()));

        BenderState adept = freshFireState(MasteryTier.ADEPT, BREATH);
        ServerPlayer other = spawnCaster(helper, 13, 1, 2, 0f, 0f);
        float chiA = adept.chi().get();
        helper.assertFalse(cast(other, adept, BREATH, 0f), "Fire Breathing is a Master ability: an Adept cast is refused");
        helper.assertTrue(adept.chi().get() == chiA, "a refused cast must not spend chi");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // The variants cost their own chi and keep their own cooldown: the wall 16, the smoke 10; an
    // immediate repeat of the wall is refused but the smoke (its own id) is still available, and neither
    // takes the charge into the bill (a full charge on a variant costs the same).
    // Red if a variant's chiCost() / cooldownTicks() change, the cooldown were shared across the family,
    // or a variant overrides usesCharge() to true.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firebreathing")
    public static void variantsSpendTheirOwnChiAndKeepTheirOwnCooldowns(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        BenderState state = master();
        float chi0 = state.chi().get();
        helper.assertTrue(cast(caster, state, WALL, 1f), "setup: the wall must be accepted");
        helper.assertTrue(Math.abs((chi0 - state.chi().get()) - 16f) < 0.001f,
                "a wall must cost exactly 16 chi even when held, cost " + (chi0 - state.chi().get()));
        helper.assertFalse(cast(caster, state, WALL, 0f), "an immediate second wall must hit its cooldown");
        float chi1 = state.chi().get();
        helper.assertTrue(cast(caster, state, SMOKE, 1f), "the smokescreen has its own cooldown and must be castable");
        helper.assertTrue(Math.abs((chi1 - state.chi().get()) - 10f) < 0.001f,
                "a smokescreen must cost exactly 10 chi, cost " + (chi1 - state.chi().get()));
        helper.assertTrue(cast(caster, state, BREATH, 0f), "and the cone has its own cooldown too");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // The construct survives save and load as a breath: same entity type, mode, width, damage, aim,
    // remaining life, owner and ability id; a save with no mode (or a corrupt one) loads as an
    // unconfigured (self-discarding) breath.
    // Red if FireEntities.FIRE_BREATH is not the type spawned, a key is lost in addAdditionalSaveData /
    // readAdditionalSaveData (the copy differs), or the mode guard is removed.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firebreathing")
    public static void theBreathSurvivesSaveAndLoad(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 90f, 0f); // west
        FireBreathConstruct original = FireBreathConstruct.breathe(caster, BREATH_ID, FireBreathMode.CONE, 0.5f,
                3.5f, VfxRamp.BLUE_FIRE);

        CompoundTag tag = original.saveWithoutId(new CompoundTag());
        FireBreathConstruct copy = FireEntities.FIRE_BREATH.get().create(helper.getLevel());
        helper.assertTrue(copy != null, "setup: a breath must be creatable");
        copy.load(tag);

        helper.assertTrue(copy.mode() == FireBreathMode.CONE, "the mode must survive NBT");
        helper.assertTrue(copy.damage() == 3.5f, "the damage must survive NBT, got " + copy.damage());
        helper.assertTrue(Math.abs(copy.endRadius() - FireBreathCurve.coneRadius(0.5f)) < 1e-9, "the width must survive NBT");
        helper.assertTrue(copy.axis().distanceTo(original.axis()) < 1e-9, "the aim must survive NBT");
        helper.assertTrue(copy.lifeTicks() == original.lifeTicks(), "the remaining life must survive NBT");
        helper.assertTrue(caster.getUUID().equals(copy.ownerId()), "the owner must survive NBT");
        helper.assertTrue(BREATH_ID.equals(copy.abilityId()), "the ability id must survive NBT");

        FireBreathConstruct empty = FireEntities.FIRE_BREATH.get().create(helper.getLevel());
        empty.load(new CompoundTag());
        helper.assertTrue(empty.mode() == null, "a save with no mode must load as an unconfigured (self-discarding) breath");
        CompoundTag corrupt = tag.copy();
        corrupt.putString("Mode", "LASER");
        FireBreathConstruct bad = FireEntities.FIRE_BREATH.get().create(helper.getLevel());
        bad.load(corrupt);
        helper.assertTrue(bad.mode() == null, "an unknown mode must load as an unconfigured breath");
        original.discard();
        helper.succeed();
    }
}
