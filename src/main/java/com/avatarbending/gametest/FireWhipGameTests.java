package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.fire.FireWhip;
import com.avatarbending.ability.fire.FireWhipBarrage;
import com.avatarbending.ability.fire.FireWhipCurve;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.entity.fire.FireWhipConstruct;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.AbilityGameTestSupport.cast;
import static com.avatarbending.gametest.AbilityGameTestSupport.freshFireState;
import static com.avatarbending.gametest.AbilityGameTestSupport.spawnCaster;
import static com.avatarbending.gametest.ProjectileGameTestSupport.AttackLog;
import static com.avatarbending.gametest.ProjectileGameTestSupport.anyFireInTestArea;
import static com.avatarbending.gametest.ProjectileGameTestSupport.blockAttacksOn;
import static com.avatarbending.gametest.ProjectileGameTestSupport.logAttacksOn;

/**
 * Plan 1D Task 10: Fire Whip (Fire spec ability 6). L = the grabbing lash ({@code FireWhip}),
 * R = the non-pulling fan of five ({@code FireWhipBarrage}, the family's MODIFIER variant). Both
 * spawn one {@code FireWhipConstruct} that unfurls over {@value FireWhipCurve#EXTEND_TICKS} ticks, so
 * nothing is hurt in the tick of the cast; tests wait for the construct. Every cast goes through the
 * real {@code AbilityCaster} ({@link AbilityGameTestSupport#cast}); the caster has Fire Whip learned
 * and equipped at Adept, and the barrage is cast by its own id exactly as the modifier key would
 * send it.
 *
 * <p>Geometry: caster at relative (2,1,2) looking +Z (yaw 0), eye at (2.5, 2.62, 2.5), shoulder at
 * (2.15, 2.32, 2.5). Targets are husks (1.95 tall, 0.6 wide, no daylight burning) on the stone
 * floor, so a level look from eye height passes through their boxes. A creature "in line" at block
 * z has its centre {@code z + 0.5 - 2.5} blocks ahead of the eye. WRITTEN, NOT RUN (the controller
 * runs GameTests once per merged batch); each test names the production line that turns it red.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class FireWhipGameTests {

    private static final String WHIP = "avatarbending:fire_whip";
    private static final String BARRAGE = "avatarbending:fire_whip_barrage";
    private static final ResourceLocation WHIP_ID = new ResourceLocation(WHIP);

    /** Test ticks until every lash of a cast is certainly over (pulling lash included) plus slack. */
    private static final int OVER = FireWhipCurve.lifeTicks(true) + 4
            + Math.max(FireWhip.STRIKE_TICKS, FireWhipBarrage.STRIKE_TICKS)
            + FireWhipCurve.BARRAGE_LASHES * FireWhipCurve.BARRAGE_STAGGER_TICKS;

    private FireWhipGameTests() {}

    private static BenderState adept() {
        return freshFireState(MasteryTier.ADEPT, WHIP);
    }

    private static LivingEntity husk(GameTestHelper helper, int x, int z) {
        return helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(x, 1, z));
    }

    /** A husk that takes no knockback, so only the whip's own pull can move it. */
    private static LivingEntity immovableHusk(GameTestHelper helper, int x, int z) {
        LivingEntity husk = husk(helper, x, z);
        husk.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0);
        return husk;
    }

    private static List<FireWhipConstruct> whipsOf(GameTestHelper helper, ServerPlayer caster) {
        AABB wide = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(64.0);
        return helper.getLevel().getEntitiesOfClass(FireWhipConstruct.class, wide,
                w -> caster.getUUID().equals(w.ownerId()));
    }

    // ------------------------------------------------------------------
    // L: a lash is not instant - nothing is hurt in the cast tick - then it damages a creature in
    // line, ignites NOTHING (neither the target nor flammable planks beside it) and edits no
    // blocks. One construct of the right kind; one cast-time effect (it carries the release clip).
    // Red if: FireWhipConstruct.sweep stops calling damageOnce (health), the construct ignites
    // anything (isOnFire / fire in the area), the cast drops its ctx.vfx().play (emission count),
    // or FireWhip.execute stops spawning the construct (the lash count).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firewhip")
    public static void lashHurtsACreatureInLineAfterUnfurlingAndBurnsNothing(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        helper.setBlock(1, 1, 5, Blocks.OAK_PLANKS);
        helper.setBlock(3, 1, 5, Blocks.OAK_PLANKS);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = husk(helper, 2, 5);
        float start = target.getHealth();
        int emissionsBefore = AnimationSync.vfxEmissions(caster);

        helper.assertTrue(cast(caster, adept(), WHIP, 0f), "setup: the lash must be accepted");

        List<FireWhipConstruct> whips = whipsOf(helper, caster);
        helper.assertTrue(whips.size() == 1 && whips.get(0).lashCount() == 1 && whips.get(0).pulls(),
                "one cast must spawn one construct carrying one pulling lash, got " + whips.size());
        helper.assertTrue(target.getHealth() == start, "a lash unfurls: nothing is hurt in the tick it is cast");
        helper.assertTrue(AnimationSync.vfxEmissions(caster) == emissionsBefore + 1,
                "the cast must emit exactly one cast-time effect (it carries the release clip), got "
                        + (AnimationSync.vfxEmissions(caster) - emissionsBefore));

        helper.runAfterDelay(OVER, () -> {
            helper.assertTrue(target.getHealth() < start, "the lash must hurt a creature in line");
            helper.assertFalse(target.isOnFire(), "the lash does not ignite its target");
            helper.assertFalse(anyFireInTestArea(helper), "the lash must not place fire anywhere");
            helper.assertTrue(helper.getBlockState(new BlockPos(1, 1, 5)).is(Blocks.OAK_PLANKS)
                            && helper.getBlockState(new BlockPos(3, 1, 5)).is(Blocks.OAK_PLANKS),
                    "the lash must not destroy or replace blocks");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // L: only what the lash crosses is hurt. Caster at (8,1,6) facing +Z: the creature 3 blocks ahead
    // is hurt; one 2 blocks to the side, one 4 to the side and one behind are not. (The plan's
    // AABB(base, tip).inflate(0.6) would also have hit none of these, but the curve test is what
    // FireWhipGeometryTest pins for diagonals.)
    // Red if: arcTouchesBox returns true unconditionally or loses its radius (a bystander is hurt),
    // or the lash stops hitting at all (the control target).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firewhip")
    public static void lashHurtsOnlyWhatItCrosses(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 8, 1, 6, 0f, 0f);
        LivingEntity inLine = husk(helper, 8, 9);
        LivingEntity nearSide = husk(helper, 10, 8);  // 2 blocks off the line
        LivingEntity farSide = husk(helper, 12, 8);   // 4 blocks off the line
        LivingEntity behind = husk(helper, 8, 3);
        float[] start = {inLine.getHealth(), nearSide.getHealth(), farSide.getHealth(), behind.getHealth()};

        helper.assertTrue(cast(caster, adept(), WHIP, 0f), "setup: the lash must be accepted");

        helper.runAfterDelay(OVER, () -> {
            helper.assertTrue(inLine.getHealth() < start[0], "the control target on the lash must be hurt");
            helper.assertTrue(nearSide.getHealth() == start[1], "a creature 2 blocks off the lash must not be hurt");
            helper.assertTrue(farSide.getHealth() == start[2], "a creature 4 blocks off the lash must not be hurt");
            helper.assertTrue(behind.getHealth() == start[3], "a creature behind the caster must not be hurt");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // L: reach grows with the charge. Two lanes in one test (same tick, same geometry): a TAP lash
    // (6 blocks) cannot reach a creature 8 blocks ahead; a FULL charge (12 blocks) can.
    // Red if FireWhipCurve.reach ignores the charge, or FireWhip.execute passes a constant reach /
    // never reads ctx.charge() (the charged creature stays unhurt), or the tap reach grows (the
    // tap creature is hurt).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firewhip")
    public static void holdingLongerMakesTheLashReachFurther(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer tapCaster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        ServerPlayer fullCaster = spawnCaster(helper, 8, 1, 2, 0f, 0f);
        LivingEntity tapTarget = husk(helper, 2, 10);   // 8 blocks ahead of the eye
        LivingEntity fullTarget = husk(helper, 8, 10);
        float tapStart = tapTarget.getHealth(), fullStart = fullTarget.getHealth();

        helper.assertTrue(cast(tapCaster, adept(), WHIP, 0f), "setup: the tap must be accepted");
        helper.assertTrue(cast(fullCaster, adept(), WHIP, 1f), "setup: the full charge must be accepted");

        helper.runAfterDelay(OVER, () -> {
            helper.assertTrue(tapTarget.getHealth() == tapStart,
                    "a tap lash (" + FireWhipCurve.BASE_REACH + " blocks) must not reach a creature 8 blocks away");
            helper.assertTrue(fullTarget.getHealth() < fullStart,
                    "a full-charge lash (" + FireWhipCurve.CHARGED_REACH + " blocks) must reach it");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // L: grabs and pulls. A creature 5 blocks ahead (knockback-immune, so only the pull can move it)
    // is hurt, grabbed - the construct names it - and dragged at least a block toward the caster.
    // Red if: FireWhipConstruct.sweep stops setting `grabbed`, pull() stops applying the tether
    // velocity (the creature does not move), or FireWhip passes pulls=false (no grab).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firewhip")
    public static void lashGrabsTheFirstCreatureItHurtsAndPullsItToTheCaster(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = immovableHusk(helper, 2, 7);
        double startZ = target.getZ();
        float startHealth = target.getHealth();

        helper.assertTrue(cast(caster, adept(), WHIP, 0f), "setup: the lash must be accepted");

        helper.runAfterDelay(5, () -> {
            List<FireWhipConstruct> whips = whipsOf(helper, caster);
            helper.assertTrue(whips.size() == 1, "the lash must still be pulling at tick 5");
            helper.assertTrue(target.getUUID().equals(whips.get(0).grabbedId()),
                    "the lash must have grabbed the creature it hurt, grabbed " + whips.get(0).grabbedId());
        });
        helper.runAfterDelay(OVER, () -> {
            helper.assertTrue(target.getHealth() < startHealth, "a grabbed creature is also hurt");
            helper.assertTrue(target.getZ() <= startZ - 1.0,
                    "the creature must be dragged at least a block toward the caster: z " + startZ + " -> " + target.getZ());
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // L: only the FIRST creature a lash hurts is grabbed; one behind it on the same line is hurt but
    // not pulled. Both knockback-immune. Nearer creature at z=5, further at z=7 (both within 6).
    // Red if sweep grabs the last/every creature instead of the nearest (the far one moves, or the
    // near one does not).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firewhip")
    public static void onlyTheNearestCreatureOnTheLashIsGrabbed(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity near = immovableHusk(helper, 2, 5);
        LivingEntity far = immovableHusk(helper, 2, 7);
        double nearZ = near.getZ(), farZ = far.getZ();
        float farHealth = far.getHealth();

        helper.assertTrue(cast(caster, adept(), WHIP, 0f), "setup: the lash must be accepted");

        helper.runAfterDelay(OVER, () -> {
            helper.assertTrue(far.getHealth() < farHealth, "setup: the far creature on the lash is hurt too");
            helper.assertTrue(near.getZ() < nearZ - 0.5, "the nearest creature is the one that is pulled in");
            helper.assertTrue(Math.abs(far.getZ() - farZ) < 0.2, "the creature behind it is hurt but not pulled");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // L: a REFUSED hit does not grab (a claim mod / PvP-off cancels the attack): the creature is
    // attacked exactly once, takes nothing and is not dragged.
    // Red if sweep grabs on any struck creature rather than only when damageOnce LANDED.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firewhip")
    public static void aRefusedHitDoesNotGrab(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = immovableHusk(helper, 2, 7);
        double startZ = target.getZ();
        float startHealth = target.getHealth();
        AttackLog log = blockAttacksOn(target);
        try {
            helper.assertTrue(cast(caster, adept(), WHIP, 0f), "setup: the lash must be accepted");
        } catch (RuntimeException | Error e) {
            log.close();
            throw e;
        }
        helper.runAfterDelay(OVER, () -> {
            try {
                helper.assertTrue(log.sources.size() == 1, "the creature must have been attacked exactly once, got " + log.sources.size());
                helper.assertTrue(target.getHealth() == startHealth, "setup: the cancelled attack deals nothing");
                helper.assertTrue(Math.abs(target.getZ() - startZ) < 0.2,
                        "a creature that refused the hit must not be dragged: z " + startZ + " -> " + target.getZ());
                helper.succeed();
            } finally {
                log.close();
            }
        });
    }

    // ------------------------------------------------------------------
    // L: the damage is real fire-bending damage from the caster (Amendment 1): in minecraft:is_fire,
    // naming the caster as the cause and the whip as the direct entity, so a fire-immune blaze
    // behind the husk takes nothing while a husk takes it. (Husk z=5, blaze z=7: both on the lash.)
    // Red if sweep deals playerAttack/another source instead of FireDamage.source(level, this,
    // owner): the recorded source is no longer avatarbending:fire_bending / is_fire, and the blaze
    // takes damage.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firewhip")
    public static void lashIsFireBendingDamageNamingTheCasterAndABlazeIgnoresIt(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 5));
        LivingEntity blaze = helper.spawnWithNoFreeWill(EntityType.BLAZE, new BlockPos(2, 1, 7));
        float blazeStart = blaze.getHealth();
        AttackLog huskLog = logAttacksOn(husk);
        AttackLog blazeLog = logAttacksOn(blaze);
        try {
            helper.assertTrue(cast(caster, adept(), WHIP, 0f), "setup: the lash must be accepted");
        } catch (RuntimeException | Error e) {
            huskLog.close();
            blazeLog.close();
            throw e;
        }
        helper.runAfterDelay(OVER, () -> {
            try {
                DamageSource source = huskLog.sources.isEmpty() ? null : huskLog.sources.get(0);
                helper.assertTrue(source != null, "the husk must have been attacked");
                helper.assertTrue(source.is(FireDamage.FIRE_BENDING), "must be avatarbending:fire_bending, got "
                        + source.type().msgId());
                helper.assertTrue(source.is(DamageTypeTags.IS_FIRE), "must be in minecraft:is_fire");
                helper.assertTrue(source.getEntity() == caster, "the causing entity must be the bender");
                helper.assertTrue(source.getDirectEntity() instanceof FireWhipConstruct, "the direct entity must be the whip");
                helper.assertTrue(blazeLog.sources.size() == 1 && blazeLog.sources.get(0).is(FireDamage.FIRE_BENDING),
                        "setup: the blaze must have been lashed once with fire-bending damage, or 'no damage' proves nothing");
                helper.assertTrue(blaze.getHealth() == blazeStart, "a fire-immune blaze must take no damage from the lash");
                helper.succeed();
            } finally {
                huskLog.close();
                blazeLog.close();
            }
        });
    }

    // ------------------------------------------------------------------
    // Tip and cover. reachPoint stops at the first wall (a stone wall 2 blocks ahead of the eye),
    // and is exactly reach blocks away in the open.
    // Red if reachPoint stops clipping blocks (the walled tip passes the wall).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firewhip")
    public static void theLashTipStopsAtTheFirstWall(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        for (int x = 1; x <= 3; x++) {
            for (int y = 1; y <= 3; y++) helper.setBlock(x, y, 4, Blocks.STONE);
        }
        ServerPlayer walled = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        ServerPlayer open = spawnCaster(helper, 8, 1, 2, 0f, 0f);

        Vec3 stopped = FireWhipConstruct.reachPoint(walled, new Vec3(0, 0, 1), 6.0);
        double faceZ = helper.absolutePos(new BlockPos(2, 2, 4)).getZ();
        helper.assertTrue(Math.abs(stopped.z - faceZ) < 0.01, "the tip must stop on the wall face z=" + faceZ + ", was " + stopped.z);

        Vec3 free = FireWhipConstruct.reachPoint(open, new Vec3(0, 0, 1), 6.0);
        helper.assertTrue(Math.abs(free.z - (open.getEyePosition().z + 6.0)) < 1e-6,
                "in the open the tip is exactly the reach away, was " + (free.z - open.getEyePosition().z));
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Cover, second guard: a lash whose tip DOES lie beyond a wall (spawned directly, bypassing the
    // tip clip) still cannot hurt a creature the caster cannot see. Two lanes: with a wall (spared)
    // and without (the control, hurt - proving a directly-spawned lash works).
    // Red if FireWhipConstruct.canSee is removed from sweep (the walled creature is hurt), or the
    // direct spawn stops hurting at all (the control).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firewhip")
    public static void aLashCannotHurtACreatureBehindACover(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        for (int x = 1; x <= 3; x++) {
            for (int y = 1; y <= 3; y++) helper.setBlock(x, y, 4, Blocks.STONE);
        }
        ServerPlayer walled = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        ServerPlayer open = spawnCaster(helper, 8, 1, 2, 0f, 0f);
        LivingEntity behindWall = husk(helper, 2, 6);
        LivingEntity inTheOpen = husk(helper, 8, 6);
        float wallStart = behindWall.getHealth(), openStart = inTheOpen.getHealth();

        for (ServerPlayer caster : List.of(walled, open)) {
            double x = caster.getX();
            Vec3 base = new Vec3(x - 0.35, caster.getEyeY() - 0.3, caster.getZ());
            Vec3 tip = new Vec3(x, caster.getEyeY(), caster.getZ() + 6.0); // beyond the wall in lane one
            FireWhipConstruct.lash(caster, WHIP_ID, base, List.of(tip), false, 4f, 6.0, VfxRamp.FIRE, 0f);
        }

        helper.runAfterDelay(OVER, () -> {
            helper.assertTrue(inTheOpen.getHealth() < openStart, "control: the unobstructed lash must hurt its creature");
            helper.assertTrue(behindWall.getHealth() == wallStart, "a creature behind a wall must not be hurt");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // R: five lashes blanket an area. Five creatures across the fan at 5 blocks (lateral -4,-2,0,
    // +2,+4) are ALL hurt; one at +6 (outside the 36 degree spread) is not. One cast-time effect.
    // Red if: BARRAGE_LASHES shrinks or the fan step changes (an outer creature is spared), the
    // construct sweeps only lash 0, or FireWhipBarrage drops its ctx.vfx().play (emission count).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firewhip")
    public static void theBarrageBlanketsAnArea(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 8, 1, 2, 0f, 0f);
        int[] xs = {4, 6, 8, 10, 12};
        LivingEntity[] row = new LivingEntity[xs.length];
        float[] start = new float[xs.length];
        for (int i = 0; i < xs.length; i++) {
            row[i] = husk(helper, xs[i], 7);
            start[i] = row[i].getHealth();
        }
        LivingEntity outside = husk(helper, 14, 7);
        float outsideStart = outside.getHealth();
        int emissionsBefore = AnimationSync.vfxEmissions(caster);

        helper.assertTrue(cast(caster, adept(), BARRAGE, 0f), "setup: the barrage must be accepted");
        // (cast() runs the strike-beat part at once; the beat itself is pinned by theBarrageThrowsItsLashesTwoTicksApart.)
        List<FireWhipConstruct> whips = whipsOf(helper, caster);
        helper.assertTrue(whips.size() == 1 && whips.get(0).lashCount() == FireWhipCurve.BARRAGE_LASHES,
                "one cast must spawn one construct carrying " + FireWhipCurve.BARRAGE_LASHES + " lashes");
        helper.assertFalse(whips.get(0).pulls(), "the barrage must not pull");
        helper.assertTrue(AnimationSync.vfxEmissions(caster) == emissionsBefore + 1,
                "the barrage must emit exactly one cast-time effect (it carries the barrage's release clip)");

        helper.runAfterDelay(OVER, () -> {
            for (int i = 0; i < xs.length; i++) {
                helper.assertTrue(row[i].getHealth() < start[i],
                        "the barrage must hurt the creature at lateral offset " + (xs[i] - 8));
            }
            helper.assertTrue(outside.getHealth() == outsideStart,
                    "a creature 6 blocks to the side is outside the fan and must not be hurt");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // R: the lashes are STAGGERED, each a distinct lash from alternating hands: the first (outer right)
    // creature is hurt well before the centre one, whose lash is the last of five thrown two ticks apart,
    // and nothing is hurt before the cock-back is over.
    // Red if: BARRAGE_STAGGER_TICKS becomes 0 (all hurt together), the strike delay is dropped (hurt at
    // once), or BARRAGE_ORDER no longer throws the outer lash first and the centre last.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firewhip")
    public static void theBarrageThrowsItsLashesTwoTicksApart(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 8, 1, 2, 0f, 0f);
        LivingEntity outer = husk(helper, 4, 7);
        LivingEntity centre = husk(helper, 8, 7);
        float outerStart = outer.getHealth(), centreStart = centre.getHealth();
        // Cast through the real path WITHOUT cast()'s run-pending-now, so the strike delay is real.
        com.avatarbending.ability.Abilities.bootstrap();
        helper.assertTrue(com.avatarbending.server.AbilityCaster.tryCast(caster, adept(), BARRAGE, 0f),
                "setup: the barrage must be accepted");

        helper.runAfterDelay(FireWhipBarrage.STRIKE_TICKS - 1, () ->
                helper.assertTrue(outer.getHealth() == outerStart && centre.getHealth() == centreStart,
                        "nothing is hurt during the 0.3 s cock-back"));
        helper.runAfterDelay(FireWhipBarrage.STRIKE_TICKS + 1, () -> {
            List<FireWhipConstruct> whips = whipsOf(helper, caster);
            helper.assertTrue(whips.size() == 1 && whips.get(0).stagger() == FireWhipCurve.BARRAGE_STAGGER_TICKS,
                    "the barrage's construct staggers its lashes");
            helper.assertTrue(whips.get(0).startOffset(1) - whips.get(0).startOffset(0) == 2, "two ticks apart");
        });
        helper.runAfterDelay(FireWhipBarrage.STRIKE_TICKS + FireWhipCurve.LASH_TICKS + 1, () -> {
            helper.assertTrue(outer.getHealth() < outerStart, "the first lash has already hurt the outer creature");
            helper.assertTrue(centre.getHealth() == centreStart, "the last lash has not left yet: the centre is unhurt");
        });
        helper.runAfterDelay(OVER, () -> {
            helper.assertTrue(centre.getHealth() < centreStart, "the last lash hurts the centre creature in the end");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // R: no pull. A knockback-immune creature straight ahead is hurt by the barrage but not moved.
    // Red if FireWhipBarrage passes pulls=true (the creature is dragged toward the caster).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firewhip")
    public static void theBarrageHurtsButDoesNotPull(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = immovableHusk(helper, 2, 7);
        double startZ = target.getZ();
        float startHealth = target.getHealth();

        helper.assertTrue(cast(caster, adept(), BARRAGE, 0f), "setup: the barrage must be accepted");

        helper.runAfterDelay(OVER, () -> {
            helper.assertTrue(target.getHealth() < startHealth, "setup: the barrage must hurt the creature");
            helper.assertTrue(Math.abs(target.getZ() - startZ) < 0.2,
                    "the barrage must not pull: z " + startZ + " -> " + target.getZ());
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // R: each creature is hurt ONCE even though several of the five lashes (and the hold ticks) all
    // cross it. A creature 2 blocks ahead is crossed by about three lashes. Counted from
    // LivingAttackEvent (posted for every hurt() attempt, even ones invulnerability frames swallow).
    // Red if the dedup is lost: FireWhipConstruct.sweep calling hurt() per lash/tick instead of
    // damageOnce, or one construct per lash (a second attack is recorded).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firewhip")
    public static void theBarrageHurtsEachCreatureExactlyOnce(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = husk(helper, 2, 4);
        AttackLog log = logAttacksOn(target);
        try {
            helper.assertTrue(cast(caster, adept(), BARRAGE, 0f), "setup: the barrage must be accepted");
        } catch (RuntimeException | Error e) {
            log.close();
            throw e;
        }
        helper.runAfterDelay(OVER, () -> {
            try {
                long hits = log.sources.stream().filter(s -> s.is(FireDamage.FIRE_BENDING)).count();
                helper.assertTrue(hits == 1, "the creature must be attacked exactly once per barrage, got " + hits);
                helper.succeed();
            } finally {
                log.close();
            }
        });
    }

    // ------------------------------------------------------------------
    // The construct lives a few ticks and is then gone: an L lash that hit nothing ends right after
    // its strike window (not after the pull window), and a barrage ends after its strike window.
    // Red if FireWhipConstruct.finish() / the `!striking && grabbed == null` end is removed (the
    // L lash lingers for the whole pull window), or life is not LASH_TICKS for the barrage.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firewhip")
    public static void theLashLivesAFewTicksThenIsGone(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer lash = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        ServerPlayer barrage = spawnCaster(helper, 8, 1, 2, 0f, 0f);
        helper.assertTrue(cast(lash, adept(), WHIP, 0f), "setup: the lash must be accepted");
        helper.assertTrue(cast(barrage, adept(), BARRAGE, 0f), "setup: the barrage must be accepted");

        helper.runAfterDelay(2, () -> {
            helper.assertTrue(whipsOf(helper, lash).size() == 1, "the lash must still be alive after 2 ticks");
            helper.assertTrue(whipsOf(helper, barrage).size() == 1, "the barrage must still be alive after 2 ticks");
        });
        helper.runAfterDelay(FireWhipCurve.LASH_TICKS + 3, () ->
            helper.assertTrue(whipsOf(helper, lash).isEmpty(),
                    "an L lash that grabbed nothing must end with its strike window, not linger for the pull window"));
        // The barrage's five staggered lashes outlast one lash by four staggers.
        helper.runAfterDelay(FireWhipCurve.LASH_TICKS + 3 + (FireWhipCurve.BARRAGE_LASHES - 1) * FireWhipCurve.BARRAGE_STAGGER_TICKS, () -> {
            helper.assertTrue(whipsOf(helper, barrage).isEmpty(), "the barrage must be gone after its strike window");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // L: chi, cooldown and tier. 9 chi per cast, a 20 tick cooldown refuses an immediate repeat
    // without spending, and a Novice cannot cast an Adept ability at all.
    // Red if chiCost() changes (exact amount), cooldownTicks() becomes 0, or requiredTier() drops to
    // NOVICE (the Novice cast is accepted).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firewhip")
    public static void lashSpendsChiHasACooldownAndNeedsAdept(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        BenderState state = adept();
        float chi0 = state.chi().get();
        helper.assertTrue(cast(caster, state, WHIP, 0f), "setup: the first lash must be accepted");
        helper.assertTrue(Math.abs((chi0 - state.chi().get()) - 9f) < 0.001f,
                "a lash must cost exactly 9 chi, cost " + (chi0 - state.chi().get()));
        float chi1 = state.chi().get();
        helper.assertFalse(cast(caster, state, WHIP, 0f), "an immediate second lash must hit the cooldown");
        helper.assertTrue(state.chi().get() == chi1, "a refused cast must not spend chi");
        helper.assertFalse(state.cooldowns().isReady(WHIP), "the lash must be on cooldown");
        helper.assertTrue(whipsOf(helper, caster).size() == 1, "a refused cast must not spawn a second lash");

        BenderState novice = freshFireState(MasteryTier.NOVICE, WHIP);
        ServerPlayer other = spawnCaster(helper, 8, 1, 2, 0f, 0f);
        float chiN = novice.chi().get();
        helper.assertFalse(cast(other, novice, WHIP, 0f), "Fire Whip is an Adept ability: a Novice cast is refused");
        helper.assertTrue(novice.chi().get() == chiN, "a refused cast must not spend chi");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // R: chi, cooldown, family. 15 chi; an immediate repeat of the BARRAGE is refused; the lash (its
    // own variant id, its own cooldown) is still available right after.
    // Red if chiCost() / cooldownTicks() change, or the cooldown were shared across the family.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firewhip")
    public static void barrageSpendsChiAndKeepsItsOwnCooldown(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        BenderState state = adept();
        float chi0 = state.chi().get();
        helper.assertTrue(cast(caster, state, BARRAGE, 0f), "setup: the barrage must be accepted");
        helper.assertTrue(Math.abs((chi0 - state.chi().get()) - 15f) < 0.001f,
                "a barrage must cost exactly 15 chi, cost " + (chi0 - state.chi().get()));
        float chi1 = state.chi().get();
        helper.assertFalse(cast(caster, state, BARRAGE, 0f), "an immediate second barrage must hit the cooldown");
        helper.assertTrue(state.chi().get() == chi1, "a refused cast must not spend chi");
        helper.assertTrue(whipsOf(helper, caster).size() == 1, "a refused cast must not fan a second set of lashes");
        helper.assertTrue(cast(caster, state, WHIP, 0f),
                "the lash has its own cooldown and must still be castable right after the barrage");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // The construct survives save and load as a whip: same entity type, lashes, damage, pull flag,
    // remaining life, owner and ability id; a lash with no readable tips discards itself.
    // Red if FireEntities.FIRE_WHIP is not the type spawned, or a key is lost in addAdditionalSaveData /
    // readAdditionalSaveData (the copy differs), or the empty-tips guard is removed.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "firewhip")
    public static void theWhipSurvivesSaveAndLoad(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        Vec3 base = helper.absoluteVec(new Vec3(2.15, 2.32, 2.5));
        Vec3 tipA = helper.absoluteVec(new Vec3(2.5, 2.62, 8.5));
        Vec3 tipB = helper.absoluteVec(new Vec3(4.5, 2.62, 8.0));
        FireWhipConstruct original = FireWhipConstruct.lash(caster, WHIP_ID, base, List.of(tipA, tipB), true,
                4.5f, 6.0, VfxRamp.BLUE_FIRE, 0.5f);

        CompoundTag tag = original.saveWithoutId(new CompoundTag());
        FireWhipConstruct copy = FireEntities.FIRE_WHIP.get().create(helper.getLevel());
        helper.assertTrue(copy != null, "setup: a whip must be creatable");
        copy.load(tag);

        helper.assertTrue(copy.lashCount() == 2 && copy.tip(0).equals(tipA) && copy.tip(1).equals(tipB),
                "the lash tips must survive NBT");
        helper.assertTrue(copy.pulls(), "the pull flag must survive NBT");
        helper.assertTrue(copy.damage() == 4.5f, "the damage must survive NBT, got " + copy.damage());
        helper.assertTrue(copy.lifeTicks() == original.lifeTicks(), "the remaining life must survive NBT");
        helper.assertTrue(caster.getUUID().equals(copy.ownerId()), "the owner must survive NBT");
        helper.assertTrue(WHIP_ID.equals(copy.abilityId()), "the ability id must survive NBT");

        FireWhipConstruct empty = FireEntities.FIRE_WHIP.get().create(helper.getLevel());
        empty.load(new CompoundTag());
        helper.assertTrue(empty.lashCount() == 0, "a save with no tips must load as an empty (self-discarding) whip");
        original.discard();
        helper.succeed();
    }
}
