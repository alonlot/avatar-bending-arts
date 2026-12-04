package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.fire.FireBladeCurve;
import com.avatarbending.ability.fire.FireSheetMath;
import com.avatarbending.entity.fire.FireCrescentConstruct;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.entity.fire.FireBladeDiscConstruct;
import com.avatarbending.entity.fire.FireProjectileConstruct;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.AbilityGameTestSupport.cast;
import static com.avatarbending.gametest.AbilityGameTestSupport.freshFireState;
import static com.avatarbending.gametest.AbilityGameTestSupport.spawnCaster;
import static com.avatarbending.gametest.ProjectileGameTestSupport.AttackLog;
import static com.avatarbending.gametest.ProjectileGameTestSupport.anyFireInTestArea;
import static com.avatarbending.gametest.ProjectileGameTestSupport.logAttacksOn;
import static com.avatarbending.gametest.ProjectileGameTestSupport.projectilesOf;

/**
 * Plan 1D Task 11: Fire Blade (Fire spec ability 7). L = the instant crescent slash
 * ({@code FireBlade}), R = the whirling disc ({@code FireBladeDisc}, a piercing
 * {@code FireProjectileConstruct}). Every cast goes through the real {@code AbilityCaster}
 * ({@link AbilityGameTestSupport#cast}); the caster has Fire Blade learned and equipped at Adept
 * (it is an Adept ability), and the disc is cast by its own id exactly as the modifier key would
 * send it.
 *
 * <p>Geometry: caster at relative (2,1,2) looking +Z (yaw 0), eye at (2.5, 2.62, 2.5). Targets are
 * husks (1.95 tall, 0.6 wide, no daylight burning) standing on the stone floor, so a level look
 * from the eye height always passes through their boxes. WRITTEN, NOT RUN (the controller runs
 * GameTests once per merged batch); each test names the production line that turns it red.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class FireBladeGameTests {

    private static final String BLADE = "avatarbending:fire_blade";
    private static final String DISC = "avatarbending:fire_blade_disc";
    private static final ResourceLocation DISC_ID = new ResourceLocation(DISC);

    private FireBladeGameTests() {}

    private static BenderState adept() {
        return freshFireState(MasteryTier.ADEPT, BLADE);
    }

    private static LivingEntity husk(GameTestHelper helper, int x, int z) {
        return helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(x, 1, z));
    }

    // ------------------------------------------------------------------
    // L: damage, instantly, to a target in the arc - and NOTHING catches fire (canon: it slices
    // without destroying). Flammable planks stand beside the target.
    // Red if: FireBlade.execute stops calling target.hurt (health), calls setSecondsOnFire
    // (isOnFire), edits blocks / ignites through FireWorldEdit (planks replaced or fire appears),
    // or drops its ctx.vfx().play (the emission count - that play is what carries the release clip).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireblade")
    public static void slashDamagesTheTargetInstantlyAndBurnsNothing(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        helper.setBlock(1, 1, 4, Blocks.OAK_PLANKS);
        helper.setBlock(3, 1, 4, Blocks.OAK_PLANKS);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = husk(helper, 2, 5);
        float start = target.getHealth();
        int emissionsBefore = AnimationSync.vfxEmissions(caster);

        helper.assertTrue(cast(caster, adept(), BLADE, 0f), "setup: the slash must be accepted");

        // The close arc is instant at the strike beat (the test runs the beat at once): no flight needed.
        helper.assertTrue(target.getHealth() < start, "the slash must hurt a target in its arc in the tick it is cast");
        helper.assertFalse(target.isOnFire(), "the slash must not ignite its target (it slices without destroying)");
        helper.assertTrue(projectilesOf(helper, caster).size() == 1
                        && projectilesOf(helper, caster).get(0) instanceof FireCrescentConstruct,
                "the close slash comes with exactly one thrown crescent (it flies on, it is not the hit near the caster)");
        helper.assertTrue(AnimationSync.vfxEmissions(caster) == emissionsBefore + 1,
                "the cast must emit exactly one cast-time effect (it carries the release clip), got "
                        + (AnimationSync.vfxEmissions(caster) - emissionsBefore));

        helper.runAfterDelay(10, () -> {
            helper.assertFalse(target.isOnFire(), "no delayed ignition either");
            helper.assertFalse(anyFireInTestArea(helper), "the slash must not place fire anywhere");
            helper.assertTrue(helper.getBlockState(new BlockPos(1, 1, 4)).is(Blocks.OAK_PLANKS)
                            && helper.getBlockState(new BlockPos(3, 1, 4)).is(Blocks.OAK_PLANKS),
                    "the slash must not destroy or replace blocks");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // L: only the arc is hit. Caster at (8,1,6) facing +Z: a control target 2 blocks ahead is hurt;
    // one 4.7 away (out of reach), one square to the side (90 degrees) and one behind are not.
    // Red if: FireBladeArc.inArc returns true unconditionally or loses its range / yaw tests
    // (any of the three bystanders is hurt). Control target red if the arc stops hitting at all.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireblade")
    public static void slashHurtsOnlyWhatIsInsideTheArc(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 8, 1, 6, 0f, 0f);
        LivingEntity inArc = husk(helper, 8, 8);
        LivingEntity tooFar = husk(helper, 8, 11);   // nearest face 4.7 blocks from the eye
        LivingEntity beside = husk(helper, 11, 6);   // 90 degrees off, 2.7 away
        LivingEntity behind = husk(helper, 8, 3);    // directly behind
        float[] start = {inArc.getHealth(), tooFar.getHealth(), beside.getHealth(), behind.getHealth()};

        helper.assertTrue(cast(caster, adept(), BLADE, 0f), "setup: the slash must be accepted");

        helper.assertTrue(inArc.getHealth() < start[0], "the control target inside the arc must be hurt");
        helper.assertTrue(tooFar.getHealth() == start[1], "a target beyond the slash's reach must not be hurt");
        helper.assertTrue(beside.getHealth() == start[2], "a target square to the side is outside the sweep");
        helper.assertTrue(behind.getHealth() == start[3], "a target behind the caster must not be hurt");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // L: cover matters. A stone wall between caster and target stops the slash.
    // Red if FireBlade.canSee / the clip is removed (the husk behind the wall is hurt).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireblade")
    public static void slashDoesNotCutThroughAWall(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        helper.setBlock(2, 1, 4, Blocks.STONE);
        helper.setBlock(2, 2, 4, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity behindWall = husk(helper, 2, 6); // nearest face 3.2 away: in reach, only the wall stops it
        float start = behindWall.getHealth();

        helper.assertTrue(cast(caster, adept(), BLADE, 0f), "the cast itself must still be accepted");
        helper.assertTrue(behindWall.getHealth() == start, "a wall between caster and target must stop the slash");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // L: the damage is real fire-bending damage from the caster (Amendment 1): in minecraft:is_fire,
    // naming the caster, so a fire-immune blaze ignores it while a husk takes it.
    // Red if FireBlade deals damageSources().playerAttack(...) instead of FireDamage.source: the
    // recorded source is no longer avatarbending:fire_bending / is_fire, and the blaze takes damage.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireblade")
    public static void slashIsFireBendingDamageNamingTheCasterAndABlazeIgnoresIt(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 5));
        LivingEntity blaze = helper.spawnWithNoFreeWill(EntityType.BLAZE, new BlockPos(3, 1, 5));
        float blazeStart = blaze.getHealth();
        AttackLog huskLog = logAttacksOn(husk);
        AttackLog blazeLog = logAttacksOn(blaze);
        try {
            helper.assertTrue(cast(caster, adept(), BLADE, 0f), "setup: the slash must be accepted");
            DamageSource source = huskLog.sources.isEmpty() ? null : huskLog.sources.get(0);
            helper.assertTrue(source != null, "the husk must have been attacked");
            helper.assertTrue(source.is(FireDamage.FIRE_BENDING), "must be avatarbending:fire_bending, got "
                    + source.type().msgId());
            helper.assertTrue(source.is(DamageTypeTags.IS_FIRE), "must be in minecraft:is_fire");
            helper.assertTrue(source.getEntity() == caster, "the causing entity must be the bender");
            helper.assertTrue(blazeLog.sources.size() == 1 && blazeLog.sources.get(0).is(FireDamage.FIRE_BENDING),
                    "setup: the blaze must have been slashed once with fire-bending damage, or 'no damage' proves nothing");
            helper.assertTrue(blaze.getHealth() == blazeStart, "a fire-immune blaze must take no damage from the slash");
        } finally {
            huskLog.close();
            blazeLog.close();
        }
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // L: chi, cooldown and tier. 8 chi per cast, a 15 tick cooldown refuses an immediate repeat
    // without spending, and a Novice cannot cast an Adept ability at all.
    // Red if chiCost() changes (exact amount), cooldownTicks() becomes 0, or requiredTier()
    // drops to NOVICE (the Novice cast is accepted).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireblade")
    public static void slashSpendsChiHasACooldownAndNeedsAdept(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        BenderState state = adept();
        float chi0 = state.chi().get();
        helper.assertTrue(cast(caster, state, BLADE, 0f), "setup: the first slash must be accepted");
        helper.assertTrue(Math.abs((chi0 - state.chi().get()) - 8f) < 0.001f,
                "a slash must cost exactly 8 chi, cost " + (chi0 - state.chi().get()));
        float chi1 = state.chi().get();
        helper.assertFalse(cast(caster, state, BLADE, 0f), "an immediate second slash must hit the cooldown");
        helper.assertTrue(state.chi().get() == chi1, "a refused cast must not spend chi");
        helper.assertFalse(state.cooldowns().isReady(BLADE), "the slash must be on cooldown");

        BenderState novice = freshFireState(MasteryTier.NOVICE, BLADE);
        ServerPlayer other = spawnCaster(helper, 8, 1, 2, 0f, 0f);
        float chiN = novice.chi().get();
        helper.assertFalse(cast(other, novice, BLADE, 0f), "Fire Blade is an Adept ability: a Novice cast is refused");
        helper.assertTrue(novice.chi().get() == chiN, "a refused cast must not spend chi");
        helper.succeed();
    }

    private static List<FireCrescentConstruct> crescents(GameTestHelper helper, ServerPlayer caster) {
        return projectilesOf(helper, caster).stream()
                .filter(p -> p instanceof FireCrescentConstruct).map(p -> (FireCrescentConstruct) p).toList();
    }

    // ------------------------------------------------------------------
    // The swing takes 0.35 s: the close slash and the crescent come on the strike beat (7 ticks after the
    // cast), not at the cast. Chi is spent in the cast tick; the cast emits exactly one cast-time effect.
    // Red if FireBlade.execute resolves inline instead of through DelayedCasts, or STRIKE_DELAY_TICKS
    // stops matching STRIKE_SECONDS.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireblade")
    public static void theSlashAndTheCrescentComeOnTheStrikeBeatNotAtTheCast(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity near = husk(helper, 2, 4);
        float nearStart = near.getHealth();
        var state = adept();
        float chiBefore = state.chi().get();
        int emissionsBefore = AnimationSync.vfxEmissions(caster);
        helper.assertTrue(com.avatarbending.server.AbilityCaster.tryCast(caster, state, BLADE, 0f), "the cast must be accepted");
        helper.assertTrue(state.chi().get() < chiBefore, "chi is spent in the cast tick");
        helper.assertTrue(AnimationSync.vfxEmissions(caster) == emissionsBefore + 1,
                "the cast emits exactly one cast-time effect (it carries the release clip)");
        helper.assertTrue(near.getHealth() == nearStart, "nobody is cut in the cast tick: the arms are still swinging");
        helper.assertTrue(crescents(helper, caster).isEmpty(), "no crescent in the cast tick");
        long castTick = caster.server.getTickCount();
        long[] firstSeen = {-1};
        helper.onEachTick(() -> {
            if (firstSeen[0] < 0 && !crescents(helper, caster).isEmpty()) {
                firstSeen[0] = caster.server.getTickCount() - castTick;
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(firstSeen[0] >= com.avatarbending.ability.fire.FireBlade.STRIKE_DELAY_TICKS
                            && firstSeen[0] <= com.avatarbending.ability.fire.FireBlade.STRIKE_DELAY_TICKS + 1,
                    "the crescent appears on the strike beat: first seen " + firstSeen[0] + " ticks after the cast");
            helper.assertTrue(near.getHealth() < nearStart, "the close slash cut the husk on the beat");
        });
    }

    // ------------------------------------------------------------------
    // The thrown crescent travels about 8 blocks and cuts what is on its path, once each. Caster at
    // (1,1,5) facing +X (yaw -90): a husk 7 blocks ahead is hurt (beyond the close arc); one 1.7 blocks off
    // the line (inside the 3.5 wide sheet) is too; one 4 blocks off the line, one behind the caster and
    // one 12 blocks ahead (past the range) are not; a husk 2 blocks ahead (in the close arc as well) is
    // attacked exactly once over the whole cast. Nothing ignites and no fire block appears.
    // Red if the crescent stops flying/hurting, loses its width or range, or hits twice.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireblade")
    public static void theCrescentFliesEightBlocksAndCutsEachCreatureOnItsPathOnce(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        helper.setBlock(5, 1, 3, Blocks.OAK_PLANKS);
        ServerPlayer caster = spawnCaster(helper, 1, 1, 5, -90f, 0f);
        LivingEntity far = husk(helper, 8, 5);      // 7 blocks ahead
        LivingEntity edge = husk(helper, 8, 6);     // 1 block off the line: inside the 2.4 block width
        LivingEntity wide = husk(helper, 8, 9);     // 4 off the line
        LivingEntity behind = husk(helper, 0, 5);
        LivingEntity beyond = husk(helper, 14, 5);  // past the range (ends about 10.4)
        LivingEntity close = husk(helper, 3, 5);    // 2 ahead: the close slash AND the crescent's path
        float[] start = {far.getHealth(), edge.getHealth(), wide.getHealth(), behind.getHealth(), beyond.getHealth(),
                close.getHealth()};
        AttackLog closeLog = logAttacksOn(close);
        AttackLog farLog = logAttacksOn(far);

        helper.assertTrue(cast(caster, adept(), BLADE, 0f), "setup: the cast must be accepted");
        helper.assertTrue(far.getHealth() == start[0], "the far husk is not hurt until the crescent reaches it");

        helper.runAfterDelay(FireSheetMath.lifeTicks(FireSheetMath.CRESCENT_RANGE, FireSheetMath.CRESCENT_SPEED)
                + FireSheetMath.CRESCENT_ARC_STAGGER_TICKS * (FireSheetMath.CRESCENT_ARCS - 1) + 4, () -> {
            try {
                helper.assertTrue(far.getHealth() < start[0], "the husk 7 blocks ahead must be cut by the crescent");
                helper.assertFalse(far.isOnFire(), "the crescent slices without igniting");
                helper.assertTrue(edge.getHealth() < start[1], "a husk inside the 2.4 block width must be cut");
                helper.assertTrue(wide.getHealth() == start[2], "a husk 4 blocks off the line must not be cut");
                helper.assertTrue(behind.getHealth() == start[3], "a husk behind the caster must not be cut");
                helper.assertTrue(beyond.getHealth() == start[4], "a husk past the 8 block range must not be cut");
                helper.assertTrue(close.getHealth() < start[5], "the husk near the caster is cut");
                helper.assertTrue(closeLog.sources.size() == 1,
                        "the close husk is attacked once (arc OR crescent), got " + closeLog.sources.size());
                helper.assertTrue(farLog.sources.size() == 1 && farLog.sources.get(0).is(FireDamage.FIRE_BENDING)
                                && farLog.sources.get(0).getEntity() == caster
                                && farLog.sources.get(0).getDirectEntity() instanceof FireCrescentConstruct,
                        "one fire-bending hit by the crescent for the caster, got " + farLog.sources);
                helper.assertFalse(anyFireInTestArea(helper), "the crescent places no fire block");
                helper.assertTrue(helper.getBlockState(new BlockPos(5, 1, 3)).is(Blocks.OAK_PLANKS),
                        "a flammable block beside the path is left alone");
                helper.assertTrue(crescents(helper, caster).isEmpty(), "the crescent is gone after its range");
                helper.succeed();
            } finally {
                closeLog.close();
                farLog.close();
            }
        });
    }

    // ------------------------------------------------------------------
    // A wall stops the crescent: it spares what is behind, ignites nothing.
    // Red if the crescent ignores blocks (the husk behind is cut) or places fire.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireblade")
    public static void theCrescentIsStoppedByAWallAndLeavesItUnburned(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        helper.setBlock(6, 1, 5, Blocks.OAK_PLANKS);
        helper.setBlock(6, 2, 5, Blocks.OAK_PLANKS);
        ServerPlayer caster = spawnCaster(helper, 1, 1, 5, -90f, 0f);
        LivingEntity behindWall = husk(helper, 9, 5);
        float start = behindWall.getHealth();

        helper.assertTrue(cast(caster, adept(), BLADE, 0f), "setup: the cast must be accepted");

        helper.runAfterDelay(FireSheetMath.lifeTicks(FireSheetMath.CRESCENT_RANGE, FireSheetMath.CRESCENT_SPEED)
                + FireSheetMath.CRESCENT_ARC_STAGGER_TICKS * (FireSheetMath.CRESCENT_ARCS - 1) + 4, () -> {
            helper.assertTrue(crescents(helper, caster).isEmpty(), "the crescent must be gone (stopped by the wall)");
            helper.assertTrue(behindWall.getHealth() == start, "a wall must stop the crescent");
            helper.assertFalse(anyFireInTestArea(helper), "no fire, even on planks");
            helper.assertTrue(helper.getBlockState(new BlockPos(6, 2, 5)).is(Blocks.OAK_PLANKS), "the wall is left intact");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // The crescent flies level at waist height at 1.5 blocks per tick for 8 blocks, then expires.
    // Red if speed/range stop coming from FireSheetMath, it rises or sinks, or it outlives its range.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireblade")
    public static void theCrescentFliesLevelAtItsSpeedForItsRange(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 1, 1, 5, -90f, -40f); // looking down: the throw is still flat
        List<Vec3> seen = new ArrayList<>();
        java.util.UUID[] lead = {null}; // the first arc of the volley
        helper.onEachTick(() -> crescents(helper, caster).forEach(c -> {
            if (lead[0] == null) lead[0] = c.getUUID();
            if (c.getUUID().equals(lead[0])) seen.add(c.position());
        }));

        helper.assertTrue(cast(caster, adept(), BLADE, 0f), "setup: the cast must be accepted");
        helper.assertTrue(crescents(helper, caster).size() == 1, "the volley opens with one arc on the strike beat");
        Vec3 first = crescents(helper, caster).get(0).position();
        helper.assertTrue(Math.abs(first.y - (caster.getY() + FireSheetMath.CRESCENT_RISE)) < 0.01,
                "the crescent leaves at waist height, got y " + first.y);

        helper.runAfterDelay(FireSheetMath.lifeTicks(FireSheetMath.CRESCENT_RANGE, FireSheetMath.CRESCENT_SPEED)
                + FireSheetMath.CRESCENT_ARC_STAGGER_TICKS * (FireSheetMath.CRESCENT_ARCS - 1) + 4, () -> {
            helper.assertTrue(seen.size() >= 5, "the crescent must be seen across many ticks, sampled " + seen.size());
            for (int i = 1; i < seen.size() - 1; i++) {
                helper.assertTrue(Math.abs(seen.get(i).x - seen.get(i - 1).x - FireSheetMath.CRESCENT_SPEED) < 0.01,
                        "each tick it advances by " + FireSheetMath.CRESCENT_SPEED);
                helper.assertTrue(Math.abs(seen.get(i).y - first.y) < 1e-6, "it stays level");
            }
            double peak = seen.stream().mapToDouble(v -> v.x).max().orElse(first.x);
            helper.assertTrue(peak - first.x >= FireSheetMath.CRESCENT_RANGE - FireSheetMath.CRESCENT_SPEED - 0.01
                            && peak - first.x <= FireSheetMath.CRESCENT_RANGE + 0.01,
                    "it flies its range of " + FireSheetMath.CRESCENT_RANGE + ", flew " + (peak - first.x));
            helper.assertTrue(crescents(helper, caster).isEmpty(), "it expires after its range");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // The throw is a volley of three claw arcs on ticks 0, 2 and 4 after the strike beat.
    // Red if the volley shrinks to one arc, the stagger changes, or the arcs share no hit set (a creature hit twice).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireblade")
    public static void theCrescentIsAVolleyOfThreeArcsOnStaggeredTicks(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 1, 1, 5, -90f, 0f);
        LivingEntity far = husk(helper, 8, 5);
        AttackLog farLog = logAttacksOn(far);
        java.util.Map<java.util.UUID, Long> firstSeen = new java.util.LinkedHashMap<>();
        long[] t0 = {caster.server.getTickCount()};
        helper.onEachTick(() -> crescents(helper, caster).forEach(c ->
                firstSeen.putIfAbsent(c.getUUID(), caster.server.getTickCount() - t0[0] - c.tickCount)));
        helper.assertTrue(cast(caster, adept(), BLADE, 0f), "setup: the cast must be accepted");
        helper.runAfterDelay(FireSheetMath.lifeTicks(FireSheetMath.CRESCENT_RANGE, FireSheetMath.CRESCENT_SPEED)
                + FireSheetMath.CRESCENT_ARC_STAGGER_TICKS * (FireSheetMath.CRESCENT_ARCS - 1) + 4, () -> {
            try {
                helper.assertTrue(firstSeen.size() == FireSheetMath.CRESCENT_ARCS,
                        "three arcs in the volley, saw " + firstSeen.size());
                List<Long> ticks = new ArrayList<>(firstSeen.values());
                for (int i = 1; i < ticks.size(); i++) {
                    helper.assertTrue(ticks.get(i) - ticks.get(i - 1) == FireSheetMath.CRESCENT_ARC_STAGGER_TICKS,
                            "the arcs leave " + FireSheetMath.CRESCENT_ARC_STAGGER_TICKS + " ticks apart, got " + ticks);
                }
                helper.assertTrue(farLog.sources.size() == 1,
                        "the whole volley hurts a creature once, got " + farLog.sources.size());
                helper.succeed();
            } finally {
                farLog.close();
            }
        });
    }

    // ------------------------------------------------------------------
    // The crescent survives save and load as a crescent (own entity type, same Params).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireblade")
    public static void theCrescentSurvivesSaveAndLoad(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        FireProjectileConstruct.Params params = new FireProjectileConstruct.Params(new Vec3(0, 0, 1),
                FireSheetMath.CRESCENT_SPEED, FireSheetMath.CRESCENT_RANGE, 0f, FireSheetMath.CRESCENT_DAMAGE,
                0, 0, 0, VfxRamp.BLUE_FIRE, 1f);
        FireCrescentConstruct original = FireCrescentConstruct.throwCrescent(caster, DISC_ID, params, 9);
        CompoundTag tag = original.saveWithoutId(new CompoundTag());
        FireCrescentConstruct copy = FireEntities.FIRE_CRESCENT.get().create(helper.getLevel());
        helper.assertTrue(copy != null, "setup: a crescent must be creatable");
        copy.load(tag);
        helper.assertTrue(params.equals(copy.params()), "the configuration must survive NBT, got " + copy.params());
        helper.assertTrue(copy.lifeTicks() == 9, "the remaining life must survive NBT");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // R: the disc really travels and cuts through EVERY creature in its path, each once, without
    // igniting any (canon: it slices). Three husks in a line 2 blocks apart. Not instant.
    // Red if: pierces() is false / the piercing branch in FireProjectileConstruct.constructTick is
    // removed (only the first husk is hurt: timeout), FireBladeDisc passes an ignite time > 0
    // (isOnFire), or ctx.vfx().play is dropped (the emission count).
    // ------------------------------------------------------------------
    // The disc leaves the hand on the release clip's strike beat (0.35 s after the cast), not at
    // the cast. Chi and cooldown are settled in the cast tick. Red if FireBladeDisc.execute spawns
    // the disc inline instead of through DelayedCasts, or the delay stops matching the beat.
    @GameTest(template = "empty", batch = "fireblade")
    public static void theDiscLeavesOnTheStrikeBeatNotAtTheCast(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        var state = adept();
        float chiBefore = state.chi().get();
        helper.assertTrue(com.avatarbending.server.AbilityCaster.tryCast(caster, state, DISC, 0f),
                "the cast must be accepted");
        helper.assertTrue(state.chi().get() < chiBefore, "chi is spent in the cast tick");
        helper.assertTrue(projectilesOf(helper, caster).isEmpty(),
                "no disc in the cast tick: it leaves the hand on the strike beat");
        int beat = com.avatarbending.ability.fire.FireBladeDisc.THROW_DELAY_TICKS;
        long castTick = caster.server.getTickCount();
        long[] firstSeen = {-1};
        helper.onEachTick(() -> {
            if (firstSeen[0] < 0 && !projectilesOf(helper, caster).isEmpty()) {
                firstSeen[0] = caster.server.getTickCount() - castTick;
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(firstSeen[0] >= 0, "the disc must leave on the strike beat");
            helper.assertTrue(firstSeen[0] >= beat && firstSeen[0] <= beat + 1,
                    "the disc appears on the strike beat (" + beat + " ticks): first seen " + firstSeen[0]
                            + " ticks after the cast");
            helper.assertTrue(projectilesOf(helper, caster).size() == 1, "exactly one disc");
        });
    }

    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireblade")
    public static void discCutsThroughEveryCreatureInItsPathWithoutIgniting(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        List<LivingEntity> targets = new ArrayList<>();
        for (int z : new int[] {5, 7, 9}) targets.add(husk(helper, 2, z));
        float[] start = new float[3];
        for (int i = 0; i < 3; i++) start[i] = targets.get(i).getHealth();
        int emissionsBefore = AnimationSync.vfxEmissions(caster);

        helper.assertTrue(cast(caster, adept(), DISC, 0f), "setup: the disc must be accepted");
        helper.assertTrue(projectilesOf(helper, caster).size() == 1, "the cast must spawn exactly one disc");
        helper.assertTrue(projectilesOf(helper, caster).get(0) instanceof FireBladeDiscConstruct,
                "the projectile must be a Fire Blade disc");
        for (int i = 0; i < 3; i++) {
            helper.assertTrue(targets.get(i).getHealth() == start[i],
                    "the disc must not hurt anyone in the tick it is thrown - it has to fly there");
        }
        helper.assertTrue(AnimationSync.vfxEmissions(caster) == emissionsBefore + 1,
                "the throw must emit exactly one cast-time effect (it carries the disc's release clip)");

        helper.succeedWhen(() -> {
            for (int i = 0; i < 3; i++) {
                helper.assertTrue(targets.get(i).getHealth() < start[i],
                        "the disc must cut through creature " + (i + 1) + " of 3 in its path");
                helper.assertFalse(targets.get(i).isOnFire(), "the disc slices without igniting");
            }
        });
    }

    // ------------------------------------------------------------------
    // R: each creature is hurt ONCE even though the disc's big hit radius overlaps it on
    // consecutive ticks. Counted from LivingAttackEvent (posted for every hurt() attempt, even ones
    // the invulnerability frames would swallow).
    // Red if the HitTracker dedup is lost in FireProjectileConstruct.hitThrough (a second attack on
    // the same husk is recorded).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireblade")
    public static void discHurtsEachCreatureExactlyOnce(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = husk(helper, 2, 6);
        AttackLog log = logAttacksOn(target);
        try {
            helper.assertTrue(cast(caster, adept(), DISC, 0f), "setup: the disc must be accepted");
        } catch (RuntimeException | Error e) {
            log.close();
            throw e;
        }
        helper.runAfterDelay(FireBladeCurve.discLifeTicks() + 2, () -> {
            try {
                long hits = log.sources.stream().filter(s -> s.is(FireDamage.FIRE_BENDING)).count();
                helper.assertTrue(hits == 1, "the disc must attack the husk exactly once over its whole flight, got " + hits);
                helper.assertTrue(log.sources.get(0).getEntity() == caster
                                && log.sources.get(0).getDirectEntity() instanceof FireBladeDiscConstruct,
                        "the causing entity must be the caster and the direct entity the disc");
                helper.succeed();
            } finally {
                log.close();
            }
        });
    }

    // ------------------------------------------------------------------
    // R: a wall stops the disc, spares what is behind it, and - because a blade slices without
    // destroying - ignites NOTHING even though the wall is flammable planks.
    // Red if: the disc stops checking blocks (the husk behind the wall is hurt), or
    // FireBladeDiscConstruct.ignitesBlocks() returns true (fire appears in front of the planks).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireblade")
    public static void discIsStoppedByAWallAndLeavesItUnburned(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        helper.setBlock(2, 1, 4, Blocks.OAK_PLANKS);
        helper.setBlock(2, 2, 4, Blocks.OAK_PLANKS);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity behindWall = husk(helper, 2, 8);
        float start = behindWall.getHealth();

        helper.assertTrue(cast(caster, adept(), DISC, 0f), "setup: the disc must be accepted");

        helper.runAfterDelay(FireBladeCurve.discLifeTicks() + 2, () -> {
            helper.assertTrue(projectilesOf(helper, caster).isEmpty(), "the disc must be gone (stopped by the wall)");
            helper.assertTrue(behindWall.getHealth() == start, "a wall must stop the disc: nothing behind it is hurt");
            helper.assertFalse(anyFireInTestArea(helper), "the disc slices without destroying: no fire, even on planks");
            helper.assertTrue(helper.getBlockState(new BlockPos(2, 2, 4)).is(Blocks.OAK_PLANKS),
                    "the wall must be left intact");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // R: the disc flies at its speed for exactly its range, then expires. Straight up so nothing
    // can stop it. Sampled each tick; whole steps are DISC_SPEED apart (a teleport or a different
    // speed shows), the highest sample is the range (one step of slack for sampling order), and no
    // disc remains afterwards.
    // Red if: Params.speed / range are not taken from FireBladeCurve in FireBladeDisc.execute, the
    // base class jumps instead of stepping, or the disc outlives its life.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireblade")
    public static void discFliesAtItsSpeedForItsRangeThenExpires(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, -90f); // straight up
        List<Double> heights = new ArrayList<>();
        helper.onEachTick(() -> projectilesOf(helper, caster).forEach(p -> heights.add(p.getY())));

        helper.assertTrue(cast(caster, adept(), DISC, 0f), "setup: the disc must be accepted");
        double startY = caster.getEyeY() + FireProjectileConstruct.MUZZLE_OFFSET;

        helper.runAfterDelay(FireBladeCurve.discLifeTicks() + 4, () -> {
            helper.assertTrue(heights.size() >= 10, "the disc must be seen across many ticks, sampled " + heights.size());
            int wholeSteps = (int) Math.floor(FireBladeCurve.DISC_RANGE / FireBladeCurve.DISC_SPEED);
            for (int i = 1; i < heights.size() && i <= wholeSteps - 1; i++) {
                double step = heights.get(i) - heights.get(i - 1);
                helper.assertTrue(Math.abs(step - FireBladeCurve.DISC_SPEED) < 0.01,
                        "each tick the disc must advance by " + FireBladeCurve.DISC_SPEED + ", got " + step);
            }
            double peak = heights.stream().mapToDouble(Double::doubleValue).max().orElse(startY);
            helper.assertTrue(peak - startY >= FireBladeCurve.DISC_RANGE - FireBladeCurve.DISC_SPEED - 0.01
                            && peak - startY <= FireBladeCurve.DISC_RANGE + 0.01,
                    "the disc must fly its full range of " + FireBladeCurve.DISC_RANGE + ", flew " + (peak - startY));
            helper.assertTrue(projectilesOf(helper, caster).isEmpty(), "the disc must expire after its range");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // R: chi, cooldown, family. 12 chi; an immediate repeat of the DISC is refused; the slash
    // (its own variant id, its own cooldown) is still available.
    // Red if chiCost() / cooldownTicks() change, or the cooldown were shared across the family.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireblade")
    public static void discSpendsChiAndKeepsItsOwnCooldown(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        BenderState state = adept();
        float chi0 = state.chi().get();
        helper.assertTrue(cast(caster, state, DISC, 0f), "setup: the disc must be accepted");
        helper.assertTrue(Math.abs((chi0 - state.chi().get()) - 12f) < 0.001f,
                "a disc must cost exactly 12 chi, cost " + (chi0 - state.chi().get()));
        float chi1 = state.chi().get();
        helper.assertFalse(cast(caster, state, DISC, 0f), "an immediate second disc must hit the cooldown");
        helper.assertTrue(state.chi().get() == chi1, "a refused cast must not spend chi");
        helper.assertTrue(projectilesOf(helper, caster).size() == 1, "a refused cast must not throw a second disc");
        helper.assertTrue(cast(caster, state, BLADE, 0f),
                "the slash has its own cooldown and must still be castable right after the disc");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // R: the disc survives save and load as a disc (own entity type, same Params).
    // Red if FireEntities.FIRE_BLADE_DISC is not the type thrown, or a Params key is lost in
    // FireProjectileConstruct's save/load.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireblade")
    public static void discSurvivesSaveAndLoad(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, -90f);
        FireProjectileConstruct.Params params = new FireProjectileConstruct.Params(
                new Vec3(0.0, 1.0, 0.0), FireBladeCurve.DISC_SPEED, FireBladeCurve.DISC_RANGE,
                FireBladeCurve.DISC_HIT_RADIUS, FireBladeCurve.DISC_DAMAGE, 0, 0, 0, VfxRamp.BLUE_FIRE, 1f);
        FireBladeDiscConstruct original = FireBladeDiscConstruct.throwDisc(caster, DISC_ID, params, 14);

        CompoundTag tag = original.saveWithoutId(new CompoundTag());
        FireBladeDiscConstruct copy = FireEntities.FIRE_BLADE_DISC.get().create(helper.getLevel());
        helper.assertTrue(copy != null, "setup: a disc must be creatable");
        copy.load(tag);

        helper.assertTrue(params.equals(copy.params()), "the configuration must survive NBT, got " + copy.params());
        helper.assertTrue(copy.lifeTicks() == 14, "the remaining life must survive NBT");
        helper.assertTrue(caster.getUUID().equals(copy.ownerId()), "the owner must survive NBT");
        helper.assertTrue(DISC_ID.equals(copy.abilityId()), "the ability id must survive NBT");
        original.discard();
        helper.succeed();
    }
}
