package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.fire.FireBreathCurve;
import com.avatarbending.ability.fire.FireBreathMode;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.entity.fire.BlazingRingFlamesConstruct;
import com.avatarbending.entity.fire.FireBreathConstruct;
import com.avatarbending.network.AnimationSync;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.registry.FireEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static com.avatarbending.gametest.AbilityGameTestSupport.whenPlotHeld;
import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.AbilityGameTestSupport.cast;
import static com.avatarbending.gametest.AbilityGameTestSupport.freshFireState;
import static com.avatarbending.gametest.AbilityGameTestSupport.newNetworkedServerPlayer;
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
 * blocks ahead of the eye and 4 across (it drops the caster as a target from mobs and blinds players the
 * caster may harm, once; it never blinds a mob). WRITTEN, NOT RUN (the controller runs GameTests once per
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

    /**
     * The one breath {@code caster} just cast. A bare {@code breathsOf(..).get(0)} once failed with "Index 0 out
     * of bounds for length 0" right after an accepted cast; when the list is empty this fails with everything
     * needed to tell "never spawned / refused" from "spawned and gone" from "the search missed it": every
     * breath within 64 blocks, the chunk and entity-ticking state, the caster's position and the game time.
     */
    private static FireBreathConstruct firstBreath(GameTestHelper helper, ServerPlayer caster) {
        List<FireBreathConstruct> found = breathsOf(helper, caster);
        if (!found.isEmpty()) return found.get(0);
        throw new AssertionError("no FireBreathConstruct owned by " + caster.getUUID() + " right after an accepted cast. "
                + breathDiagnostics(helper, caster));
    }

    private static String breathDiagnostics(GameTestHelper helper, ServerPlayer caster) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos at = caster.blockPosition();
        StringBuilder sb = new StringBuilder();
        sb.append("gameTime=").append(level.getGameTime());
        sb.append(", caster pos=").append(caster.position()).append(" removed=").append(caster.isRemoved());
        sb.append(", plot origin=").append(origin);
        sb.append(", caster chunk loaded=").append(level.hasChunkAt(at))
                .append(" entityTicking=").append(level.isPositionEntityTicking(at));
        sb.append(", plot chunks:");
        for (int dx : new int[] {0, 7}) {
            for (int dz : new int[] {0, 7}) {
                BlockPos c = origin.offset(dx, 0, dz);
                sb.append(" ").append(c.getX() >> 4).append(",").append(c.getZ() >> 4)
                        .append("(loaded=").append(level.hasChunkAt(c))
                        .append(" ticking=").append(level.isPositionEntityTicking(c)).append(")");
            }
        }
        List<FireBreathConstruct> all = level.getEntitiesOfClass(FireBreathConstruct.class,
                new AABB(at).inflate(64.0), b -> true);
        sb.append(", breaths within 64 of the caster: ").append(all.size());
        for (FireBreathConstruct b : all) {
            sb.append(" [owner=").append(b.ownerId()).append(" pos=").append(b.position())
                    .append(" removed=").append(b.isRemoved()).append(" age=").append(b.age()).append("]");
        }
        return sb.toString();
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
        whenPlotHeld(helper, () -> {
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
        whenPlotHeld(helper, () -> {
            ServerPlayer tapCaster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
            ServerPlayer fullCaster = spawnCaster(helper, 8, 1, 2, 0f, 0f);
            LivingEntity tapTarget = husk(helper, 4, 6);
            LivingEntity fullTarget = husk(helper, 10, 6);
            float tapStart = tapTarget.getHealth(), fullStart = fullTarget.getHealth();

            helper.assertTrue(cast(tapCaster, master(), BREATH, 0f), "setup: the tap must be accepted");
            helper.assertTrue(cast(fullCaster, master(), BREATH, 1f), "setup: the full charge must be accepted");
            helper.assertTrue(firstBreath(helper, tapCaster).endRadius() == FireBreathCurve.CONE_BASE_RADIUS,
                    "a tap breath is the base width");
            helper.assertTrue(firstBreath(helper, fullCaster).endRadius() == FireBreathCurve.CONE_CHARGED_RADIUS,
                    "a full charge reaches the charged width: the caster must receive the charge");

            helper.runAfterDelay(OVER_CONE, () -> {
                helper.assertFalse(hurt(tapTarget, tapStart), "a tap cone must not reach a creature 2 blocks off its axis");
                helper.assertTrue(hurt(fullTarget, fullStart), "a fully charged cone must");
                helper.succeed();
            });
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
        whenPlotHeld(helper, () -> {
            ServerPlayer coneCaster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
            ServerPlayer wallCaster = spawnCaster(helper, 10, 1, 2, 0f, 0f);
            LivingEntity coneAhead = husk(helper, 2, 5), coneEast = husk(helper, 5, 2);
            LivingEntity wallAhead = husk(helper, 10, 5), wallEast = husk(helper, 13, 2);
            float[] start = {coneAhead.getHealth(), coneEast.getHealth(), wallAhead.getHealth(), wallEast.getHealth()};

            helper.assertTrue(cast(coneCaster, master(), BREATH, 0f), "setup: the cone must be accepted");
            helper.assertTrue(cast(wallCaster, master(), WALL, 0f), "setup: the wall must be accepted");
            FireBreathConstruct cone = firstBreath(helper, coneCaster);
            FireBreathConstruct wall = firstBreath(helper, wallCaster);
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
    // R: the wall lights a line of fire on the ground along its length (a cone does not). The fire is
    // construct-owned ground flames (no vanilla fire block): on the floor the wall's points fall at 1.5,
    // 3.0 and 4.5 blocks from the mouth: blocks z=4, 5 and 7 of its column. The cone's lane stays dark.
    // Once the breath is over a husk planted in a flame is hurt and set alight by the flame, and no
    // vanilla fire block appears at any point.
    // Red if the line loop is dropped or limited to the wrong mode (no flame in the wall lane / a flame in
    // the cone lane), a vanilla fire block is placed again, or the flames stop burning what stands in them.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firebreathing", timeoutTicks = 200)
    public static void theWallLightsALineOfFireOnTheGroundAndTheConeDoesNot(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        whenPlotHeld(helper, () -> {
            ServerPlayer wallCaster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
            ServerPlayer coneCaster = spawnCaster(helper, 8, 1, 2, 0f, 0f);

            helper.assertTrue(cast(wallCaster, master(), WALL, 0f), "setup: the wall must be accepted");
            helper.assertTrue(cast(coneCaster, master(), BREATH, 0f), "setup: the cone must be accepted");

            // Keyed to the breaths' own age (a construct spawned in a freshly loaded plot can start ticking
            // late): once both are FRONT_TICKS + 3 old the flame assertions run exactly once.
            final int checkAge = FireBreathCurve.FRONT_TICKS + 3;
            final boolean[] flamesChecked = {false};
            final LivingEntity[] victim = {null};
            final float[] victimStart = {0f};
            helper.onEachTick(() -> {
                helper.assertFalse(fireInColumns(helper, 0, 10), "no vanilla fire block, ever (the flames are construct-owned)");
                if (!flamesChecked[0]) {
                    List<FireBreathConstruct> wall = breathsOf(helper, wallCaster), cone = breathsOf(helper, coneCaster);
                    if (wall.size() != 1 || cone.size() != 1
                            || wall.get(0).age() < checkAge || cone.get(0).age() < checkAge) return;
                    flamesChecked[0] = true;
                    List<BlazingRingFlamesConstruct> flames = helper.getLevel().getEntitiesOfClass(
                            BlazingRingFlamesConstruct.class, new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(64.0),
                            f -> wallCaster.getUUID().equals(f.ownerId()));
                    helper.assertTrue(flames.size() == 3, "the wall must stand exactly three ground flames, got " + flames.size());
                    java.util.Set<BlockPos> want = new java.util.HashSet<>();
                    for (int z : new int[] {4, 5, 7}) want.add(helper.absolutePos(new BlockPos(2, 1, z)));
                    java.util.Set<BlockPos> got = new java.util.HashSet<>();
                    for (BlazingRingFlamesConstruct f : flames) {
                        helper.assertTrue(f.abilityId().equals(new ResourceLocation(WALL)), "the flames belong to the wall");
                        got.add(f.blockPosition());
                    }
                    helper.assertTrue(got.equals(want), "the flames stand on the floor at z=4, 5 and 7 of the wall's lane, got " + got);
                    return;
                }
                if (victim[0] == null) {
                    if (!breathsOf(helper, wallCaster).isEmpty()) return; // wait until the breath itself is over
                    victim[0] = husk(helper, 2, 5);
                    victimStart[0] = victim[0].getHealth();
                    return;
                }
                if (victim[0].getHealth() < victimStart[0] && victim[0].isOnFire()) helper.succeed();
            });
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
        whenPlotHeld(helper, () -> {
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
        whenPlotHeld(helper, () -> {
            ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
            LivingEntity target = husk(helper, 2, 4);
            AttackLog log = logAttacksOn(target);
            try {
                helper.assertTrue(cast(caster, master(), WALL, 0f), "setup: the wall must be accepted");
                helper.assertTrue(new ResourceLocation(WALL).equals(firstBreath(helper, caster).abilityId()),
                        "the wall construct must carry the variant's ability id");
            } catch (RuntimeException | Error e) {
                log.close();
                throw e;
            }
            helper.runAfterDelay(OVER_WALL, () -> {
                try {
                    // The breath's own hits (the wall's ground flames pulse on their own clock and are counted apart).
                    long hits = log.sources.stream().filter(s -> s.is(FireDamage.FIRE_BENDING)
                            && s.getDirectEntity() instanceof FireBreathConstruct).count();
                    helper.assertTrue(hits == 1, "the creature must be attacked exactly once per wall, got " + hits);
                    helper.succeed();
                } finally {
                    log.close();
                }
            });
        });
    }

    // ------------------------------------------------------------------
    // Shift: the smokescreen hurts nobody and gives NO mob a Blindness effect (vanilla mobs ignore it);
    // its one real effect on mobs is that those AFTER THE CASTER lose that target. Caster at (2,1,2)
    // facing +Z: the cloud is centred 2 blocks ahead of the eye, 4 across. A husk in it that targets the
    // caster and a cow in it that does too both lose the target; a husk in it that is after somebody
    // else keeps its target; a husk behind a stone wall inside its radius (smoke does not pass walls)
    // and one outside the radius keep theirs. Nobody takes damage, burns, is attacked or is blinded and
    // no block is lit.
    // Red if smokeEffects stops dropping targets (inCloud / angryCow), drops its canSee test (the walled
    // husk loses its target), its boxInSphere test (the far husk), or drops the isAfter filter (the
    // bystander loses its target), if a Blindness is applied to a mob again, or the smoke construct
    // damages (attack log / health).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firebreathing")
    public static void theSmokescreenHurtsNobodyBlindsNoMobAndOnlyDropsTheCastersTargetWithinReach(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        whenPlotHeld(helper, () -> {
            wallOf(helper, Blocks.STONE, 0, 4, 6);
            ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
            Mob inCloud = husk(helper, 2, 5);
            Mob angryCow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(0, 1, 5));
            Mob calmCow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(3, 1, 5));
            Mob bystander = husk(helper, 4, 4);
            Mob walled = husk(helper, 2, 8);
            Mob outside = husk(helper, 7, 4);
            // No AI here: a live husk's own target goals drop an unreachable/unseen target by themselves, which
            // would make "keeps its target" meaningless. The live-AI behaviour is the next test's job.
            for (Mob m : new Mob[] {inCloud, bystander, walled, outside}) m.setNoAi(true);
            inCloud.setTarget(caster);
            angryCow.setTarget(caster);
            bystander.setTarget(calmCow);
            walled.setTarget(caster);
            outside.setTarget(caster);
            float start = inCloud.getHealth();
            AttackLog log = logAttacksOn(inCloud);
            try {
                helper.assertTrue(inCloud.getTarget() == caster && walled.getTarget() == caster, "setup: they target the caster");
                helper.assertTrue(cast(caster, master(), SMOKE, 0f), "setup: the smokescreen must be accepted");
                helper.assertTrue(firstBreath(helper, caster).mode() == FireBreathMode.SMOKE,
                        "the shift variant must breathe SMOKE");
            } catch (RuntimeException | Error e) {
                log.close();
                throw e;
            }
            helper.runAfterDelay(4, () -> {
                try {
                    helper.assertTrue(inCloud.getTarget() != caster, "a monster in the cloud that was after the caster must lose the target");
                    helper.assertTrue(angryCow.getTarget() != caster, "so must any other mob, a cow included");
                    helper.assertTrue(bystander.getTarget() == calmCow, "a mob in the cloud that is after somebody else keeps its target");
                    helper.assertTrue(walled.getTarget() == caster, "smoke does not pass through a wall: the walled husk keeps its target");
                    helper.assertTrue(outside.getTarget() == caster, "a mob outside the cloud keeps its target");
                    for (Mob mob : new Mob[] {inCloud, angryCow, calmCow, bystander, walled, outside}) {
                        helper.assertFalse(mob.hasEffect(MobEffects.BLINDNESS),
                                "vanilla mobs ignore Blindness, so the smoke must not pretend to blind " + mob.getType());
                    }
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
        });
    }

    // ------------------------------------------------------------------
    // Shift: the smoke really makes mobs lose the caster, and keeps doing it. A husk keeps its TARGET
    // goals (only its movement goals are removed so it stays in the cloud), and every few ticks the test
    // re-tells it what a revenge goal would: "you are after the caster, and the caster hurt you".
    // A zombified piglin (a NeutralMob) is told it is angry at the caster. The cloud scans every two
    // ticks, so within three ticks of each re-telling (ticks 4, 8, 12 -> checks at 7, 11, 15; the old
    // once-in-ten-ticks refresh would have left the mob holding the caster at all three) the husk's
    // target and last attacker are no longer the caster and the piglin's target, anger target and anger
    // timer are cleared. (The detached caster is not in the level, so nothing can re-acquire it on its
    // own; the assertion is `!= caster` because a live husk may pick another lingering test player.)
    // Red if the cloud drops targets only on some ticks (smokeScans cadence), drops `setTarget(null)`
    // (hunter/piglin target), `setLastHurtByMob(null)` (the hunter's last attacker, which a revenge
    // goal would re-acquire from) or `stopBeingAngry()` (the piglin's anger), or applies Blindness.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firebreathing", timeoutTicks = 70)
    public static void aSmokescreenKeepsMobsFromHoldingTheCasterEvenWhenTheyTryAgain(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        whenPlotHeld(helper, () -> {
            ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
            // spawnWithNoFreeWill clears the movement goals (it stays in the cloud) but leaves the TARGET goals live
            // (a hurt-by revenge goal and a nearest-player goal): the part of a husk that re-acquires.
            Mob hunter = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 5));
            ZombifiedPiglin piglin = helper.spawnWithNoFreeWill(EntityType.ZOMBIFIED_PIGLIN, new BlockPos(1, 1, 4));
            Runnable retell = () -> {
                hunter.setTarget(caster);
                hunter.setLastHurtByMob(caster);
                piglin.setTarget(caster);
                piglin.setPersistentAngerTarget(caster.getUUID());
                piglin.setRemainingPersistentAngerTime(400);
            };
            retell.run();
            helper.assertTrue(hunter.getTarget() == caster && hunter.getLastHurtByMob() == caster
                    && piglin.getTarget() == caster && caster.getUUID().equals(piglin.getPersistentAngerTarget()),
                    "setup: both are after the caster");

            helper.assertTrue(cast(caster, master(), SMOKE, 0f), "setup: the smokescreen must be accepted");

            for (int t : new int[] {4, 8, 12}) {
                helper.runAfterDelay(t, retell);
                helper.runAfterDelay(t + 3L, () -> {
                    helper.assertTrue(hunter.getTarget() != caster,
                            "the husk must not be holding the caster as its target " + 3 + " ticks after it re-acquired it");
                    helper.assertTrue(hunter.getLastHurtByMob() != caster, "and must have forgotten the caster as its last attacker");
                    helper.assertTrue(piglin.getTarget() != caster, "the piglin must have lost its target");
                    helper.assertTrue(piglin.getPersistentAngerTarget() == null && piglin.getRemainingPersistentAngerTime() == 0,
                            "and must have stopped being angry at the caster");
                    helper.assertFalse(hunter.hasEffect(MobEffects.BLINDNESS) || piglin.hasEffect(MobEffects.BLINDNESS),
                            "no mob is given a Blindness it would ignore");
                });
            }
            helper.runAfterDelay(16, () -> {
                breathsOf(helper, caster).forEach(b -> b.discard());
                helper.succeed();
            });
        });
    }

    // ------------------------------------------------------------------
    // Shift: the veto at the source. A husk standing in the cloud keeps its LIVE nearest-player and hurt-by
    // target goals and is TOLD to hold the caster every tick; on no tick of the cloud's life may it end up
    // holding them (LivingChangeTargetEvent is cancelled for a mob the cloud hides the caster from, so the
    // answer does not depend on where the goals' random interval falls between two scans).
    // Red if FireBreathingEvents stops cancelling the target change.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firebreathing", timeoutTicks = 70)
    public static void aMobInTheSmokescreenCanNeverTakeTheCasterAsItsTarget(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        whenPlotHeld(helper, () -> {
            ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
            Mob hunter = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 4));
            helper.assertTrue(cast(caster, master(), SMOKE, 0f), "setup: the smokescreen must be accepted");
            for (int t = 3; t <= 24; t++) {
                int tick = t;
                helper.runAfterDelay(t, () -> {
                    hunter.setTarget(caster);
                    hunter.setLastHurtByMob(caster);
                    helper.assertTrue(hunter.getTarget() != caster,
                            "tick " + tick + ": the husk in the cloud must not be able to target the caster");
                });
            }
            helper.runAfterDelay(26, () -> {
                breathsOf(helper, caster).forEach(b -> b.discard());
                helper.succeed();
            });
        });
    }

    // ------------------------------------------------------------------
    // Shift: players. The cloud blinds a player only where the caster could hurt them, and only once
    // per cast. One test because it toggles the server's PvP flag (restored in every exit path) and no
    // other test of the batch may see it flip. Targets are real players added to the level (a detached
    // player is not in the level and cannot be found by the cloud), standing in the cloud at z=5:
    //   ordinary survival player   -> blinded (the control), for at most 30 ticks, with the caster's smoke
    //   creative player            -> not blinded
    //   survival, abilities.invulnerable -> not blinded
    //   spectator                  -> not blinded
    //   survival, LivingAttackEvent cancelled for them (a claim / PvP mod) -> not blinded, and the probe
    //                                 the cloud posted names the caster and the breath (FireDamage source)
    // The ordinary player's effect is then removed by hand: ONCE per cast means the still-living cloud
    // does not re-apply it by tick 12. Then PvP is switched OFF and a second caster's cloud does not blind
    // its target (canHarmPlayer false), and once PvP is back ON the same cloud blinds them (so it was the
    // flag, not the geometry, that spared them).
    // Red if mayBlind loses its isCreative / abilities.invulnerable clause (those lanes blinded), its
    // canHarmPlayer clause (the PvP-off lane blinded), its ForgeHooks.onPlayerAttack probe (the vetoed lane
    // blinded, the probe log empty) or uses onLivingAttack (which never posts for a player: log empty), if
    // the `blinded` set is dropped (re-blinded at tick 12), if the duration exceeds SMOKE_BLIND_TICKS, or
    // if the blinding stops (the control lanes).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firebreathing", timeoutTicks = 100)
    public static void theSmokescreenBlindsAPlayerOnlyWhereTheCasterMayHarmThemAndOnlyOncePerCast(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        MinecraftServer server = helper.getLevel().getServer();
        boolean pvpBefore = server.isPvpAllowed();
        List<ServerPlayer> spawned = new ArrayList<>();
        List<AttackLog> logs = new ArrayList<>();
        Runnable cleanup = () -> {
            server.setPvpAllowed(pvpBefore);
            logs.forEach(AttackLog::close);
            spawned.forEach(p -> removePlayer(helper, p));
        };
        ServerPlayer casterA, casterB, ordinary, creative, invulnerable, spectator, vetoed, pvpOff;
        AttackLog probe;
        try {
            server.setPvpAllowed(true);
            casterA = spawnCaster(helper, 2, 1, 2, 0f, 0f);
            casterB = spawnCaster(helper, 11, 1, 2, 0f, 0f);
            ordinary = targetPlayer(helper, spawned, 0, 5);
            creative = targetPlayer(helper, spawned, 1, 5);
            creative.gameMode.changeGameModeForPlayer(GameType.CREATIVE);
            invulnerable = targetPlayer(helper, spawned, 3, 5);
            invulnerable.getAbilities().invulnerable = true;
            spectator = targetPlayer(helper, spawned, 4, 5);
            spectator.gameMode.changeGameModeForPlayer(GameType.SPECTATOR);
            vetoed = targetPlayer(helper, spawned, 5, 5);
            probe = blockAttacksOn(vetoed);
            logs.add(probe);
            pvpOff = targetPlayer(helper, spawned, 11, 5);
            helper.assertTrue(casterA.canHarmPlayer(ordinary), "setup: with PvP on the caster may harm an ordinary player");
            helper.assertTrue(cast(casterA, master(), SMOKE, 0f), "setup: the first smokescreen must be accepted");
        } catch (RuntimeException | Error e) {
            cleanup.run();
            throw e;
        }
        final ServerPlayer fCasterA = casterA, fCasterB = casterB, fOrdinary = ordinary, fCreative = creative,
                fInvulnerable = invulnerable, fSpectator = spectator, fVetoed = vetoed, fPvpOff = pvpOff;
        final AttackLog fProbe = probe;

        helper.runAfterDelay(4, () -> guarded(cleanup, () -> {
            helper.assertTrue(fOrdinary.hasEffect(MobEffects.BLINDNESS), "an ordinary hostile player in the cloud must be blinded");
            var effect = fOrdinary.getEffect(MobEffects.BLINDNESS);
            helper.assertTrue(effect.getDuration() > 0 && effect.getDuration() <= FireBreathCurve.SMOKE_BLIND_TICKS,
                    "the blindness is bounded to " + FireBreathCurve.SMOKE_BLIND_TICKS + " ticks, got " + effect.getDuration());
            helper.assertFalse(fCreative.hasEffect(MobEffects.BLINDNESS), "a creative player must not be blinded");
            helper.assertFalse(fInvulnerable.hasEffect(MobEffects.BLINDNESS), "a player whose abilities say invulnerable must not be blinded");
            helper.assertFalse(fSpectator.hasEffect(MobEffects.BLINDNESS), "a spectator must not be blinded");
            helper.assertFalse(fVetoed.hasEffect(MobEffects.BLINDNESS), "a player a claim / PvP mod protects (attack event cancelled) must not be blinded");
            helper.assertFalse(fCasterA.hasEffect(MobEffects.BLINDNESS), "the caster must not be blinded by their own smoke");
            helper.assertTrue(!fProbe.sources.isEmpty(),
                    "the cloud must have asked the protection layer (a LivingAttackEvent for the target); onLivingAttack never posts for a player");
            DamageSource asked = fProbe.sources.get(0);
            helper.assertTrue(asked.is(FireDamage.FIRE_BENDING) && asked.getEntity() == fCasterA
                            && asked.getDirectEntity() instanceof FireBreathConstruct,
                    "the probe must be a fire-bending attack by the caster through the breath, got " + asked);
            fOrdinary.removeEffect(MobEffects.BLINDNESS); // ONCE per cast: the living cloud must not re-apply it
        }));
        helper.runAfterDelay(12, () -> guarded(cleanup, () -> {
            helper.assertFalse(fOrdinary.hasEffect(MobEffects.BLINDNESS),
                    "a player is blinded once per cast: the cloud must not renew it while they stay");
            server.setPvpAllowed(false);
            helper.assertTrue(cast(fCasterB, master(), SMOKE, 0f), "setup: the second smokescreen must be accepted");
            helper.assertFalse(fCasterB.canHarmPlayer(fPvpOff), "setup: with PvP off the caster may not harm anyone");
        }));
        helper.runAfterDelay(18, () -> guarded(cleanup, () -> {
            helper.assertFalse(fPvpOff.hasEffect(MobEffects.BLINDNESS), "with PvP off nobody may be blinded by the caster's smoke");
            server.setPvpAllowed(true);
        }));
        helper.runAfterDelay(25, () -> {
            guarded(cleanup, () -> helper.assertTrue(fPvpOff.hasEffect(MobEffects.BLINDNESS),
                    "control: once PvP is on again the same cloud blinds them, so it was the PvP flag that spared them"));
            cleanup.run();
            helper.succeed();
        });
    }

    /** Runs {@code body}; if it throws, runs {@code cleanup} first (a failing GameTest stops running its later steps). */
    private static void guarded(Runnable cleanup, Runnable body) {
        try {
            body.run();
        } catch (RuntimeException | Error e) {
            cleanup.run();
            throw e;
        }
    }

    /** A real (networked, channel-less) survival player standing at the relative column, added to the level. */
    private static ServerPlayer targetPlayer(GameTestHelper helper, List<ServerPlayer> spawned, int x, int z) {
        ServerPlayer player = newNetworkedServerPlayer(helper);
        BlockPos abs = helper.absolutePos(new BlockPos(x, 1, z));
        player.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, 0f, 0f);
        helper.getLevel().addNewPlayer(player);
        spawned.add(player);
        return player;
    }

    private static void removePlayer(GameTestHelper helper, ServerPlayer player) {
        if (!player.isRemoved()) helper.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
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
        whenPlotHeld(helper, () -> {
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
        });
    }

    // ------------------------------------------------------------------
    // Dead caster: a breath whose caster is no longer alive does nothing and ends.
    // Red if constructTick loses its `!owner.isAlive()` check.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firebreathing")
    public static void aBreathOfADeadCasterHurtsNobodyAndEnds(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        whenPlotHeld(helper, () -> {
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
        });
    }

    // ------------------------------------------------------------------
    // Owner a spectator: a breath whose caster switched to spectator after casting hurts nobody and
    // ends (a spectator cannot breathe). Control: an ordinary caster beside them hurts their own husk, so
    // it is the game mode that stopped the first breath. The caster is a networked test player (a game
    // mode change sends packets; see CastRefusalGameTests).
    // Red if constructTick loses its `owner.isSpectator()` check (the husk is hurt / the breath lives).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firebreathing")
    public static void aBreathOfASpectatingOwnerHurtsNobodyAndEnds(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        whenPlotHeld(helper, () -> {
            ServerPlayer caster = newNetworkedServerPlayer(helper);
            BlockPos abs = helper.absolutePos(new BlockPos(2, 1, 2));
            caster.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, 0f, 0f);
            ServerPlayer control = spawnCaster(helper, 8, 1, 2, 0f, 0f);
            LivingEntity target = husk(helper, 2, 5);
            LivingEntity controlTarget = husk(helper, 8, 5);
            float start = target.getHealth(), controlStart = controlTarget.getHealth();
            AttackLog log = logAttacksOn(target);
            try {
                helper.assertTrue(cast(caster, master(), BREATH, 0f), "setup: the breath must be accepted");
                helper.assertTrue(cast(control, master(), BREATH, 0f), "setup: the control breath must be accepted");
                helper.assertTrue(breathsOf(helper, caster).size() == 1, "setup: one breath must be alive");
                caster.gameMode.changeGameModeForPlayer(GameType.SPECTATOR); // the owner becomes a spectator before its first tick
                helper.assertTrue(caster.isSpectator(), "setup: the owner must be a spectator");
            } catch (RuntimeException | Error e) {
                log.close();
                throw e;
            }
            helper.runAfterDelay(6, () -> {
                try {
                    helper.assertTrue(log.sources.isEmpty(),
                            "a spectating owner's breath must not attack anyone, saw " + log.sources.size() + " attack(s)");
                    helper.assertTrue(target.getHealth() == start && !target.isOnFire(), "the target must be unhurt and not alight");
                    helper.assertTrue(breathsOf(helper, caster).isEmpty(), "the breath of a spectator must end");
                    helper.assertTrue(hurt(controlTarget, controlStart), "control: an ordinary caster's breath hurts its husk");
                } finally {
                    log.close();
                }
                helper.succeed();
            });
        });
    }

    // ------------------------------------------------------------------
    // Owner in another dimension: a breath whose owner is no longer in its level hurts nobody and ends
    // (the owner's PvP and claim rules live in the owner's world). The owner is moved to another loaded
    // level after casting (ServerPlayer.setServerLevel) and moved back in every exit path. Control as above.
    // Needs a second level in the GameTest server; if there is none the setup assertion says so.
    // Red if constructTick loses its `owner.level() != level` check (the husk is hurt / the breath lives).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firebreathing")
    public static void aBreathWhoseOwnerIsInAnotherDimensionHurtsNobodyAndEnds(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        whenPlotHeld(helper, () -> {
            ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
            ServerPlayer control = spawnCaster(helper, 8, 1, 2, 0f, 0f);
            LivingEntity target = husk(helper, 2, 5);
            LivingEntity controlTarget = husk(helper, 8, 5);
            float start = target.getHealth(), controlStart = controlTarget.getHealth();
            ServerLevel home = helper.getLevel();
            ServerLevel elsewhere = null;
            for (ServerLevel candidate : home.getServer().getAllLevels()) {
                if (candidate != home) {
                    elsewhere = candidate;
                    break;
                }
            }
            helper.assertTrue(elsewhere != null, "setup: the GameTest server must have a second dimension loaded");
            AttackLog log = logAttacksOn(target);
            try {
                helper.assertTrue(cast(caster, master(), BREATH, 0f), "setup: the breath must be accepted");
                helper.assertTrue(cast(control, master(), BREATH, 0f), "setup: the control breath must be accepted");
                helper.assertTrue(breathsOf(helper, caster).size() == 1, "setup: one breath must be alive");
                caster.setServerLevel(elsewhere); // the owner leaves the breath's dimension before its first tick
                helper.assertTrue(caster.level() != home, "setup: the owner must be in another level");
            } catch (RuntimeException | Error e) {
                caster.setServerLevel(home);
                log.close();
                throw e;
            }
            helper.runAfterDelay(6, () -> {
                try {
                    helper.assertTrue(log.sources.isEmpty(),
                            "an owner in another dimension must not have their breath attack anyone, saw " + log.sources.size() + " attack(s)");
                    helper.assertTrue(target.getHealth() == start && !target.isOnFire(), "the target must be unhurt and not alight");
                    helper.assertTrue(breathsOf(helper, caster).isEmpty(), "the breath must end");
                    helper.assertTrue(hurt(controlTarget, controlStart), "control: an owner in the same level hurts their husk");
                } finally {
                    caster.setServerLevel(home);
                    log.close();
                }
                helper.succeed();
            });
        });
    }

    // ------------------------------------------------------------------
    // Immunity frames: a creature still in the first half of its damage immunity frames (invulnerableTime
    // above 10; here 14, which falls to 10 four ticks in) is skipped, so the cone's one hit is not
    // burned on a moment vanilla would swallow: no attack is even aimed at it at tick 2, and the hit then
    // lands exactly once over the breath and sets it alight. (A hit refused for any other reason still
    // consumes the hit: aRefusedHitDoesNotIgniteAndIsNotRetried.)
    // Red if strike() loses its `canLandHit(creature.invulnerableTime)` skip (an attack is recorded at tick 2).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firebreathing")
    public static void aCreatureInItsImmunityFramesIsSkippedUntilTheHitCanLand(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = husk(helper, 2, 5);
        float start = target.getHealth();
        target.invulnerableTime = 14;
        AttackLog log = logAttacksOn(target);
        try {
            helper.assertTrue(cast(caster, master(), BREATH, 0f), "setup: the breath must be accepted");
        } catch (RuntimeException | Error e) {
            log.close();
            throw e;
        }
        helper.runAfterDelay(2, () -> {
            try {
                helper.assertTrue(target.invulnerableTime > FireBreathCurve.HALF_IFRAMES, "setup: still in its immunity frames");
                helper.assertTrue(log.sources.isEmpty(),
                        "no attack may be spent on a creature in its immunity frames, saw " + log.sources.size());
                helper.assertTrue(target.getHealth() == start, "and it is not hurt yet");
            } catch (RuntimeException | Error e) {
                log.close();
                throw e;
            }
        });
        helper.runAfterDelay(OVER_CONE, () -> {
            try {
                long hits = log.sources.stream().filter(s -> s.is(FireDamage.FIRE_BENDING)).count();
                helper.assertTrue(hits == 1, "once its frames are over the hit must land exactly once, got " + hits);
                helper.assertTrue(hurt(target, start), "and hurt it");
                helper.assertTrue(target.isOnFire(), "and set it alight");
                helper.succeed();
            } finally {
                log.close();
            }
        });
    }

    // ------------------------------------------------------------------
    // Balance: the cone's damage grows with the charge (a full charge doubles a tap, as it doubles the
    // chi) and the wall is the same flat damage as a tap; both go through FireDamage.scale exactly once
    // (the construct's damage equals scale(caster, tier, base) for the curve's base).
    // Red if FireBreathing.breathe stops using FireBreathCurve.damage (flat damage), scales twice or not at
    // all (equality with the single scale), or the cone ignores charge (full != double).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firebreathing")
    public static void theConesDamageGrowsWithTheChargeAndEveryHitIsScaledExactlyOnce(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        whenPlotHeld(helper, () -> {
            ServerPlayer tapCaster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
            ServerPlayer fullCaster = spawnCaster(helper, 8, 1, 2, 0f, 0f);
            ServerPlayer wallCaster = spawnCaster(helper, 13, 1, 2, 0f, 0f);
            helper.assertTrue(cast(tapCaster, master(), BREATH, 0f), "setup: the tap must be accepted");
            helper.assertTrue(cast(fullCaster, master(), BREATH, 1f), "setup: the full charge must be accepted");
            helper.assertTrue(cast(wallCaster, master(), WALL, 1f), "setup: the wall must be accepted");
            float tap = firstBreath(helper, tapCaster).damage();
            float full = firstBreath(helper, fullCaster).damage();
            float wall = firstBreath(helper, wallCaster).damage();
            helper.assertTrue(tap == FireDamage.scale(tapCaster, false, FireBreathCurve.CONE_DAMAGE),
                    "a tap must be scale(4.0), got " + tap);
            helper.assertTrue(full == FireDamage.scale(fullCaster, false, 2f * FireBreathCurve.CONE_DAMAGE),
                    "a full charge must be scale(8.0), got " + full);
            helper.assertTrue(wall == FireDamage.scale(wallCaster, false, FireBreathCurve.WALL_DAMAGE),
                    "the wall ignores charge and is scale(4.0), got " + wall);
            helper.assertTrue(full > tap, "holding must hit harder");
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
        // Root cause of the old "Index 0 out of bounds" flake: a breath spawned into a chunk that is not
        // entity-accessible is hidden from getEntitiesOfClass. Hold the plot, let the tickets promote, then cast.
        whenPlotHeld(helper, () -> {
            ServerPlayer coneCaster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
            ServerPlayer wallCaster = spawnCaster(helper, 8, 1, 2, 0f, 0f);
            helper.assertTrue(cast(coneCaster, master(), BREATH, 0f), "setup: the cone must be accepted");
            helper.assertTrue(cast(wallCaster, master(), WALL, 0f), "setup: the wall must be accepted");
            FireBreathConstruct cone = firstBreath(helper, coneCaster);
            FireBreathConstruct wall = firstBreath(helper, wallCaster);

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
        });
    }

    /**
     * Pins the mechanism behind that flake. A breath cast where nobody holds the chunk (here a chunk a million
     * blocks from the plot) is added ({@code addFreshEntity} accepts it) yet no entity query sees it. The plot's
     * own chunks, held by {@link AbilityGameTestSupport#holdPlotChunksLoaded}, tick entities once the tickets have
     * settled and a breath cast there is found at once. Red if the hold helper stops holding the plot.
     */
    @GameTest(template = "empty", batch = "firebreathing", timeoutTicks = 100)
    public static void aBreathInAnUnheldChunkIsInvisibleToQueriesAndAHeldPlotShowsItsBreaths(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        BlockPos plot = helper.absolutePos(BlockPos.ZERO);
        Vec3 far = new Vec3(plot.getX() + 1_000_000.5, plot.getY() + 1, plot.getZ() + 0.5);

        ServerPlayer stray = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        stray.moveTo(far.x, far.y, far.z, 0f, 0f);
        helper.assertTrue(cast(stray, master(), BREATH, 0f), "setup: the cast is accepted");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(FireBreathConstruct.class,
                        new AABB(far, far).inflate(8.0)).isEmpty(),
                "a breath in a chunk nobody holds must be hidden from the entity query");

        whenPlotHeld(helper, () -> {
            for (int x : new int[] {0, AbilityGameTestSupport.WIDTH}) {
                for (int z : new int[] {0, AbilityGameTestSupport.DEPTH}) {
                    BlockPos corner = helper.absolutePos(new BlockPos(x, 1, z));
                    helper.assertTrue(helper.getLevel().isPositionEntityTicking(corner),
                            "a held plot's chunk must tick entities at " + corner);
                }
            }
            ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
            helper.assertTrue(cast(caster, master(), BREATH, 0f), "setup: the breath is accepted");
            helper.assertTrue(breathsOf(helper, caster).size() == 1, "a breath in a held plot must be found by the entity query");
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
        whenPlotHeld(helper, () -> {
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
        });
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
    // The construct survives save and load as a breath: same entity type, mode, width, damage, charge
    // power, colour ramp, aim, remaining life, owner and ability id; and, for a wall that has been ticking,
    // its age and whether its ground line is lit; a save with no mode (or a corrupt one) loads as an
    // unconfigured (self-discarding) breath.
    // Red if FireEntities.FIRE_BREATH is not the type spawned, a key is lost in addAdditionalSaveData /
    // readAdditionalSaveData (Power, Ramp, Age or LineLit read back as their defaults, the copy differs),
    // or the mode guard is removed.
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
        helper.assertTrue(copy.power() == 0.5f, "the charge power must survive NBT, got " + copy.power());
        helper.assertTrue(copy.ramp() == VfxRamp.BLUE_FIRE, "the colour ramp must survive NBT, got " + copy.ramp());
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

        // Age and LineLit only move once a breath has ticked: a wall, saved a few ticks in (its ground
        // line is lit from age FRONT_TICKS on).
        ServerPlayer wallCaster = spawnCaster(helper, 8, 1, 2, 0f, 0f);
        FireBreathConstruct wall = FireBreathConstruct.breathe(wallCaster, new ResourceLocation(WALL), FireBreathMode.WALL,
                0f, 3.5f, VfxRamp.FIRE);
        helper.runAfterDelay(FireBreathCurve.FRONT_TICKS + 3L, () -> {
            helper.assertTrue(wall.age() >= FireBreathCurve.FRONT_TICKS && wall.lineLit(),
                    "setup: the wall must have ticked and lit its ground line, age " + wall.age());
            FireBreathConstruct reloaded = FireEntities.FIRE_BREATH.get().create(helper.getLevel());
            reloaded.load(wall.saveWithoutId(new CompoundTag()));
            helper.assertTrue(reloaded.age() == wall.age(), "the age must survive NBT, got " + reloaded.age() + " for " + wall.age());
            helper.assertTrue(reloaded.lineLit(), "the lit ground line must survive NBT (or a reloaded wall lights it twice)");
            helper.assertTrue(reloaded.ramp() == VfxRamp.FIRE && reloaded.power() == 0f, "and so must the defaults");
            wall.discard();
            helper.succeed();
        });
    }
}
