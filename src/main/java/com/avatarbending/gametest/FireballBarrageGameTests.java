package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.fire.FireballBarrageCurve;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.entity.fire.BlazingRingFlamesConstruct;
import com.avatarbending.entity.fire.FireDartConstruct;
import com.avatarbending.entity.fire.FireProjectileConstruct;
import com.avatarbending.entity.fire.FireballVolleyConstruct;
import com.avatarbending.network.AnimationSync;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.avatarbending.gametest.AbilityGameTestSupport.DEPTH;
import static com.avatarbending.gametest.AbilityGameTestSupport.WIDTH;
import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.AbilityGameTestSupport.cast;
import static com.avatarbending.gametest.AbilityGameTestSupport.freshFireState;
import static com.avatarbending.gametest.AbilityGameTestSupport.spawnCaster;
import static com.avatarbending.gametest.ProjectileGameTestSupport.Arrival;
import static com.avatarbending.gametest.ProjectileGameTestSupport.blockAttacksOn;
import static com.avatarbending.gametest.ProjectileGameTestSupport.logAttacksOn;
import static com.avatarbending.gametest.ProjectileGameTestSupport.projectilesOf;
import static com.avatarbending.gametest.ProjectileGameTestSupport.watch;

/**
 * GameTests of Fireball Barrage (Plan 1D task 7; canon "fireball barrage / cloud of flame darts"):
 * the primary volley and the scattering variant, driven through the real cast path
 * ({@code AbilityCaster.tryCast}) with a caster that has learned ONLY the family root (so a variant
 * cast also proves the family model). WRITTEN, NOT RUN by the task implementer (the controller runs
 * GameTests once per batch merge); each test's comment names the production line that turns it red.
 *
 * <p><b>Containment.</b> A volley is spread over up to 12 ticks, and every dart flies on the
 * server for up to 14-16 blocks, so each test (a) puts a stone BACKSTOP across the far end of the
 * template (z = depth - 1) or, for the sideways test, the +X end, so every dart ends inside the
 * volume, and (b) relies on the harness cull ({@code AbilityGameTestSupport.containProjectilesOf},
 * every dart is a {@link FireProjectileConstruct}) for any stray. A stone backstop is not
 * flammable, so it never lights fire: only the tests that WANT fire build a planks wall.
 * Casters stand at relative (x, 1, 2) facing +Z (yaw 0), eye 2.62 high; targets are husks (no
 * daylight burn, so "not on fire" holds across ticks). The primary's jitter is +-3 degrees, so a
 * husk 4-5 blocks ahead is hit by every dart.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class FireballBarrageGameTests {

    private static final String BARRAGE = "avatarbending:fireball_barrage";
    private static final String SCATTER = "avatarbending:fireball_barrage_scatter";

    private FireballBarrageGameTests() {}

    /** Learns ONLY the family root (equipped), as a real player does from the scroll. */
    private static BenderState barrageState() {
        return freshFireState(MasteryTier.NOVICE, BARRAGE);
    }

    private static void backstopZ(GameTestHelper helper) {
        for (int x = 0; x < WIDTH; x++) {
            for (int y = 1; y <= 4; y++) helper.setBlock(x, y, DEPTH - 1, Blocks.STONE);
        }
    }

    private static void backstopX(GameTestHelper helper) {
        for (int z = 0; z < DEPTH; z++) {
            for (int y = 1; y <= 4; y++) helper.setBlock(WIDTH - 1, y, z, Blocks.STONE);
        }
    }

    private static LivingEntity husk(GameTestHelper helper, int x, int z) {
        return helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(x, 1, z));
    }

    /** One dart as first seen: the test tick, and its velocity (constant for a straight dart). */
    private record Sighting(long tick, Vec3 velocity) {}

    /** Records every distinct dart the caster launches, with when it was first seen. */
    private static final class DartLog {
        final Map<UUID, Sighting> seen = new LinkedHashMap<>();
        private final GameTestHelper helper;
        private final ServerPlayer caster;

        DartLog(GameTestHelper helper, ServerPlayer caster) {
            this.helper = helper;
            this.caster = caster;
            helper.onEachTick(this::scan);
        }

        void scan() {
            for (FireProjectileConstruct p : projectilesOf(helper, caster)) {
                seen.putIfAbsent(p.getUUID(), new Sighting(helper.getTick(), p.getDeltaMovement()));
            }
        }

        long firstTick() { return seen.values().stream().mapToLong(Sighting::tick).min().orElse(-1); }
        long lastTick() { return seen.values().stream().mapToLong(Sighting::tick).max().orElse(-1); }
    }

    private static int fireInLayer(GameTestHelper helper, int z, int minX, int maxX) {
        int n = 0;
        for (int x = minX; x <= maxX; x++) {
            for (int y = 1; y <= 4; y++) {
                if (helper.getBlockState(new BlockPos(x, y, z)).is(Blocks.FIRE)) n++;
            }
        }
        return n;
    }

    /** The ticks the whole volley and its darts need, with a margin (jabs + a dart's flight). */
    private static int volleyDone(FireballBarrageCurve.Shape shape) {
        return FireballBarrageCurve.strikeTicks(shape) + FireballBarrageCurve.lastJabTick(shape)
                + FireballBarrageCurve.dartLifeTicks(shape) + 4;
    }

    // ------------------------------------------------------------------
    // THE staggering test: only jab 0 exists in the cast tick; the other four darts appear over the
    // following ticks, the last one at about tick 12, and exactly five darts are thrown.
    // Red if FireballVolleyConstruct.begin throws every jab at once (size != 1 at the cast), if the
    // volley construct never throws the later jabs (fewer than 5 distinct darts) or throws them all
    // on one tick (the spread of first-seen ticks collapses).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireballbarrage")
    public static void theVolleyIsThrownOverTicksNotAllAtOnce(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        backstopZ(helper);
        ServerPlayer caster = spawnCaster(helper, 8, 1, 2, 0f, 0f);
        DartLog log = new DartLog(helper, caster);

        helper.assertTrue(cast(caster, barrageState(), BARRAGE, 0f), "the cast must be accepted");
        log.scan();
        helper.assertTrue(projectilesOf(helper, caster).size() == 1,
                "only jab 0 leaves in the cast tick, found " + projectilesOf(helper, caster).size());

        helper.runAfterDelay(volleyDone(FireballBarrageCurve.PRIMARY), () -> {
            helper.assertTrue(log.seen.size() == FireballBarrageCurve.totalDarts(FireballBarrageCurve.PRIMARY),
                    "the volley throws exactly five darts, saw " + log.seen.size());
            long spread = log.lastTick() - log.firstTick();
            helper.assertTrue(spread >= FireballBarrageCurve.lastJabTick(FireballBarrageCurve.PRIMARY) - 2,
                    "the darts must appear over about " + FireballBarrageCurve.lastJabTick(FireballBarrageCurve.PRIMARY)
                            + " ticks, they appeared over " + spread);
            helper.assertTrue(projectilesOf(helper, caster).isEmpty(), "every dart must be spent by now");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // Every dart lands its OWN hit: five darts at a husk 5 blocks ahead cost it about five darts'
    // worth of health, not one (vanilla's 10-tick hurt frames would swallow darts 2-5). The hit is
    // real fire-bending damage credited to the bender, delivered by a dart, and the primary does
    // not set the target alight.
    // Red if FireDartConstruct.ignoresHurtFrames stops returning true (lost == one dart), if
    // FireProjectileConstruct.hitEntity stops zeroing invulnerableTime, if the damage source is not
    // FireDamage (type/causing check), or if PRIMARY.igniteSeconds becomes > 0 (isOnFire).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireballbarrage")
    public static void everyDartLandsItsOwnFireDamageHitAndTheStackingIsNotSwallowed(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        backstopZ(helper);
        ServerPlayer caster = spawnCaster(helper, 8, 1, 2, 0f, 0f);
        LivingEntity target = husk(helper, 8, 7);
        float start = target.getHealth();
        Arrival firstHit = watch(helper, target);
        // Not a try-with-resources: the checks run after a delay, long after a try block would
        // have closed the listener. It is closed in the callback (it only ever watches this husk).
        var attacks = logAttacksOn(target);

        helper.assertTrue(cast(caster, barrageState(), BARRAGE, 0f), "the cast must be accepted");
        helper.assertTrue(target.getHealth() == start, "a travelling dart hurts nothing in the cast tick");

        helper.runAfterDelay(volleyDone(FireballBarrageCurve.PRIMARY), () -> {
            float lost = start - target.getHealth();
            helper.assertTrue(firstHit.damage > 0f, "setup: a first dart must have landed");
            helper.assertTrue(lost > 3.5f * firstHit.damage,
                    "at least four of five darts must each land (hurt frames ignored): first hit "
                            + firstHit.damage + ", total lost " + lost);
            helper.assertTrue(attacks.sources.size() >= 4,
                    "four or more darts must have attacked the husk, saw " + attacks.sources.size());
            for (DamageSource s : attacks.sources) {
                helper.assertTrue(s.is(FireDamage.FIRE_BENDING), "every hit is avatarbending:fire_bending, got " + s.type());
                helper.assertTrue(s.getEntity() == caster, "the bender is credited as the causing entity");
                helper.assertTrue(s.getDirectEntity() instanceof FireDartConstruct,
                        "a dart delivers the hit, got " + s.getDirectEntity());
            }
            helper.assertFalse(target.isOnFire(), "the primary's darts do not set a creature alight");
            attacks.close();
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // The primary's darts burn out on a flammable wall: no fire anywhere. (The scatter below does.)
    // Red if PRIMARY.blockBudget() > 0 or FireDartConstruct.ignitesBlocks() stops checking the budget.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireballbarrage")
    public static void thePrimaryStartsNoFiresOnAFlammableWall(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        for (int x = 0; x < WIDTH; x++) {
            for (int y = 1; y <= 4; y++) helper.setBlock(x, y, 7, Blocks.OAK_PLANKS);
        }
        ServerPlayer caster = spawnCaster(helper, 8, 1, 2, 0f, 0f);

        helper.assertTrue(cast(caster, barrageState(), BARRAGE, 0f), "the cast must be accepted");

        helper.runAfterDelay(volleyDone(FireballBarrageCurve.PRIMARY), () -> {
            helper.assertTrue(fireInLayer(helper, 6, 0, WIDTH - 1) == 0,
                    "darts that hit a wall must not ignite it, fires: " + fireInLayer(helper, 6, 0, WIDTH - 1));
            helper.assertTrue(helper.getBlockState(new BlockPos(8, 2, 7)).is(Blocks.OAK_PLANKS),
                    "and the wall is untouched");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // R: "scattering darts that start fires" - with NO vanilla fire block (lane ruling): darts at an
    // oak wall 5 blocks ahead leave construct-owned ground flames at the wall's foot, in more than
    // one spot (the fan), each a small fraction of a dart's damage and going out after
    // FLAME_LIFE_TICKS; no fire block and the wall untouched.
    // Red if a dart places Blocks.FIRE, leaves no flame construct, or the flame hits as hard as a dart.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireballbarrage")
    public static void theScatterLeavesConstructFlamesAndNoFireBlocks(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        for (int x = 0; x < WIDTH; x++) {
            for (int y = 1; y <= 4; y++) helper.setBlock(x, y, 7, Blocks.OAK_PLANKS);
        }
        ServerPlayer caster = spawnCaster(helper, 8, 1, 2, 0f, 0f);

        helper.assertTrue(cast(caster, barrageState(), SCATTER, 0f), "the scatter must be accepted");

        helper.runAfterDelay(volleyDone(FireballBarrageCurve.SCATTER), () -> {
            helper.assertTrue(fireInLayer(helper, 6, 0, WIDTH - 1) == 0 && fireInLayer(helper, 7, 0, WIDTH - 1) == 0,
                    "no vanilla fire block may be placed");
            helper.assertTrue(helper.getBlockState(new BlockPos(8, 2, 7)).is(Blocks.OAK_PLANKS), "the wall is untouched");
            List<BlazingRingFlamesConstruct> flames = helper.getLevel().getEntitiesOfClass(
                    BlazingRingFlamesConstruct.class, new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(64.0),
                    f -> caster.getUUID().equals(f.ownerId()));
            helper.assertTrue(flames.size() >= 2, "the fan must leave flames in several spots, found " + flames.size());
            float dart = FireDamage.scale(caster, false, FireballBarrageCurve.SCATTER.damage());
            for (BlazingRingFlamesConstruct f : flames) {
                helper.assertTrue(f.damage() > 0f && f.damage() <= dart * 0.3f,
                        "a flame hurts a small fraction of a dart (" + dart + "), it hurts " + f.damage());
                helper.assertTrue(f.lifeTicks() <= FireballBarrageCurve.FLAME_LIFE_TICKS, "and it burns for a short while");
            }
            flames.forEach(BlazingRingFlamesConstruct::discard);
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // The scatter leaves on the strike beat, not at the cast: cast through AbilityCaster itself (the
    // shared cast() helper runs the delayed part at once). Chi and cooldown are spent in the cast tick,
    // no dart exists then, and the first darts appear SCATTER_STRIKE_TICKS later.
    // Red if the scatter spawns its volley in the cast tick or the delay is dropped.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireballbarrage")
    public static void theScatterLeavesOnTheStrikeBeatNotAtTheCast(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        backstopZ(helper);
        ServerPlayer caster = spawnCaster(helper, 8, 1, 2, 0f, 0f);
        BenderState state = barrageState();
        Abilities.bootstrap();
        float chiBefore = state.chi().get();
        helper.assertTrue(com.avatarbending.server.AbilityCaster.tryCast(caster, state, SCATTER, 0f),
                "the scatter must be accepted");
        helper.assertTrue(state.chi().get() < chiBefore, "chi is spent in the cast tick");
        helper.assertTrue(projectilesOf(helper, caster).isEmpty(), "no dart in the cast tick: the cock-back comes first");
        long castTick = caster.server.getTickCount();
        long[] firstSeen = {-1};
        helper.onEachTick(() -> {
            if (firstSeen[0] < 0 && !projectilesOf(helper, caster).isEmpty()) {
                firstSeen[0] = caster.server.getTickCount() - castTick;
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(firstSeen[0] >= 0, "the darts must leave on the strike beat");
            int beat = FireballBarrageCurve.SCATTER_STRIKE_TICKS;
            helper.assertTrue(firstSeen[0] >= beat && firstSeen[0] <= beat + 1,
                    "first darts " + beat + " ticks after the cast, saw " + firstSeen[0]);
        });
    }

    // ------------------------------------------------------------------
    // The scatter really scatters: fifteen distinct darts whose headings fan out to both sides of the
    // look (|dx| up to sin(25 deg) * 1.5 = 0.63 blocks/tick), while the primary's five stay within
    // its 3 degree cone (|dx| <= 0.1).
    // Red if FireballBarrageCurve.fanYawDegrees returns 0 or the fan half-angle is not applied
    // (scatter spread collapses), or the primary gains a fan (its spread exceeds 0.1).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireballbarrage")
    public static void theScatterFansOutAndThePrimaryStaysInATightCone(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        backstopZ(helper);
        ServerPlayer scatterCaster = spawnCaster(helper, 4, 1, 2, 0f, 0f);
        ServerPlayer primaryCaster = spawnCaster(helper, 12, 1, 2, 0f, 0f);
        DartLog scatter = new DartLog(helper, scatterCaster);
        DartLog primary = new DartLog(helper, primaryCaster);

        helper.assertTrue(cast(scatterCaster, barrageState(), SCATTER, 0f), "the scatter must be accepted");
        helper.assertTrue(cast(primaryCaster, barrageState(), BARRAGE, 0f), "the primary must be accepted");
        scatter.scan();
        primary.scan();

        helper.runAfterDelay(volleyDone(FireballBarrageCurve.SCATTER), () -> {
            helper.assertTrue(scatter.seen.size() == FireballBarrageCurve.totalDarts(FireballBarrageCurve.SCATTER),
                    "the scatter throws fifteen darts, saw " + scatter.seen.size());
            double minX = scatter.seen.values().stream().mapToDouble(s -> s.velocity().x).min().orElse(0);
            double maxX = scatter.seen.values().stream().mapToDouble(s -> s.velocity().x).max().orElse(0);
            helper.assertTrue(minX < -0.25 && maxX > 0.25,
                    "the fan must spread to both sides of the look, dx from " + minX + " to " + maxX);
            for (Sighting s : primary.seen.values()) {
                helper.assertTrue(Math.abs(s.velocity().x) <= 0.1 && s.velocity().z > 1.4,
                        "the primary's darts stay in a tight forward cone, velocity " + s.velocity());
            }
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // The scatter burns what it hits: a husk dead ahead (the fan's middle dart line) is set alight
    // by a landed hit, and takes damage.
    // Red if SCATTER.igniteSeconds() is 0 or FireProjectileConstruct.hitEntity stops igniting on a
    // landed hit.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireballbarrage")
    public static void theScatterIgnitesACreatureItHits(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        backstopZ(helper);
        ServerPlayer caster = spawnCaster(helper, 8, 1, 2, 0f, 0f);
        LivingEntity target = husk(helper, 8, 6);
        float start = target.getHealth();

        helper.assertTrue(cast(caster, barrageState(), SCATTER, 0f), "the scatter must be accepted");

        helper.runAfterDelay(volleyDone(FireballBarrageCurve.SCATTER), () -> {
            helper.assertTrue(target.getHealth() < start, "the middle darts must hurt the husk");
            helper.assertTrue(target.isOnFire(), "a landed scatter dart sets the creature alight");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // A refused hit (claim mod / PvP protection cancelling LivingAttackEvent) does nothing: no damage,
    // no ignition, and - the one thing the dart's own hurt-frame bypass could break - the target's
    // immunity frames are restored, not left zeroed. The husk starts with 100 frames, which the
    // 16-tick volley cannot count down to 0.
    // Red if FireProjectileConstruct.hitEntity stops restoring invulnerableTime after a refused hit
    // (frames end at 0), ignites without checking the hit landed (isOnFire), or the dart's attack
    // is not recorded (no sources).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireballbarrage")
    public static void aRefusedDartHitDoesNothingAndRestoresTheTargetsHurtFrames(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        backstopZ(helper);
        ServerPlayer caster = spawnCaster(helper, 8, 1, 2, 0f, 0f);
        LivingEntity target = husk(helper, 8, 6);
        float start = target.getHealth();
        target.invulnerableTime = 100;

        var attacks = blockAttacksOn(target); // closed in the callback (see the stacking test)

        helper.assertTrue(cast(caster, barrageState(), SCATTER, 0f), "the scatter must be accepted");

        helper.runAfterDelay(volleyDone(FireballBarrageCurve.SCATTER), () -> {
            helper.assertTrue(!attacks.sources.isEmpty(), "the darts must have attacked the husk");
            helper.assertTrue(target.getHealth() == start, "a vetoed attack deals no damage");
            helper.assertFalse(target.isOnFire(), "a refused hit must not ignite its target");
            helper.assertTrue(target.invulnerableTime > 50,
                    "a refused hit must leave the hurt frames as they were, left " + target.invulnerableTime);
            attacks.close();
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // The later jabs follow the caster's aim AT THEIR OWN TICK: the caster turns from +Z to +X one
    // tick after the cast, so jab 0 flies +Z and the later darts fly +X.
    // Red if FireballVolleyConstruct captures the look at cast time (every dart flies +Z), or
    // aims from a stale position.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireballbarrage")
    public static void theLaterJabsFollowTheCastersAim(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        backstopZ(helper);
        backstopX(helper);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        DartLog log = new DartLog(helper, caster);

        helper.assertTrue(cast(caster, barrageState(), BARRAGE, 0f), "the cast must be accepted");
        log.scan();
        helper.runAfterDelay(1, () -> caster.setYRot(-90f)); // -90 = facing +X

        helper.runAfterDelay(volleyDone(FireballBarrageCurve.PRIMARY), () -> {
            long south = log.seen.values().stream().filter(s -> s.velocity().z > 1.0).count();
            long east = log.seen.values().stream().filter(s -> s.velocity().x > 1.0).count();
            helper.assertTrue(south == 1, "only jab 0 flew along the old aim (+Z), found " + south);
            helper.assertTrue(east == 4, "the four later jabs follow the new aim (+X), found " + east);
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // The volley stops when its caster dies: setHealth(0) one tick in (a dead player, not removed),
    // and no dart beyond jab 0 ever appears; the volley construct removes itself.
    // Red if FireballVolleyConstruct.constructTick stops checking owner.isAlive().
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireballbarrage")
    public static void aDeadCastersVolleyStops(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        backstopZ(helper);
        ServerPlayer caster = spawnCaster(helper, 8, 1, 2, 0f, 0f);
        DartLog log = new DartLog(helper, caster);

        helper.assertTrue(cast(caster, barrageState(), BARRAGE, 0f), "the cast must be accepted");
        log.scan();
        helper.runAfterDelay(1, () -> caster.setHealth(0f));

        helper.runAfterDelay(volleyDone(FireballBarrageCurve.PRIMARY), () -> {
            caster.setHealth(caster.getMaxHealth());
            helper.assertTrue(log.seen.size() == 1,
                    "a dead caster throws no more jabs, darts seen: " + log.seen.size());
            helper.assertTrue(volleysOf(helper, caster).isEmpty(), "and the volley construct removed itself");
            helper.succeed();
        });
    }

    private static List<FireballVolleyConstruct> volleysOf(GameTestHelper helper, ServerPlayer caster) {
        AABB wide = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(64.0);
        return helper.getLevel().getEntitiesOfClass(FireballVolleyConstruct.class, wide,
                v -> caster.getUUID().equals(v.ownerId()));
    }

    // ------------------------------------------------------------------
    // The volley construct is a transient timer: it is never written to disk (the chunk saver asks
    // shouldBeSaved()), and it is gone once the volley has been thrown.
    // Red if FireballVolleyConstruct.shouldBeSaved() stops returning false or the
    // construct outlives its last jab (still present after the volley).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireballbarrage")
    public static void theVolleyConstructIsNeverSavedAndEndsWithTheVolley(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        backstopZ(helper);
        ServerPlayer caster = spawnCaster(helper, 8, 1, 2, 0f, 0f);

        helper.assertTrue(cast(caster, barrageState(), BARRAGE, 0f), "the cast must be accepted");
        List<FireballVolleyConstruct> volleys = volleysOf(helper, caster);
        helper.assertTrue(volleys.size() == 1, "one volley construct carries the later jabs, found " + volleys.size());
        helper.assertFalse(volleys.get(0).shouldBeSaved(), "a volley construct must never be written to disk");

        helper.runAfterDelay(FireballBarrageCurve.volleyLifeTicks(FireballBarrageCurve.PRIMARY) + 2, () -> {
            helper.assertTrue(volleysOf(helper, caster).isEmpty(), "the volley construct ends with the volley");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // Exactly ONE cast-time effect is emitted from the player emitter (it is what carries the release
    // clip, R29): the later jabs' flares come from the construct emitter, so the count stays at one
    // for the whole volley - for the primary AND the scatter variant (which has its own clip).
    // Red if execute stops calling ctx.vfx().play (count 0), or the later jabs use the player
    // emitter (count > 1).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireballbarrage")
    public static void eachCastEmitsExactlyOneCastTimeEffect(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        backstopZ(helper);
        ServerPlayer primary = spawnCaster(helper, 4, 1, 2, 0f, 0f);
        ServerPlayer scatter = spawnCaster(helper, 12, 1, 2, 0f, 0f);
        int primaryBefore = AnimationSync.vfxEmissions(primary);
        int scatterBefore = AnimationSync.vfxEmissions(scatter);

        helper.assertTrue(cast(primary, barrageState(), BARRAGE, 0f), "the primary must be accepted");
        helper.assertTrue(cast(scatter, barrageState(), SCATTER, 0f), "the scatter must be accepted");

        helper.runAfterDelay(volleyDone(FireballBarrageCurve.SCATTER), () -> {
            helper.assertTrue(AnimationSync.vfxEmissions(primary) == primaryBefore + 1,
                    "the primary emits one cast-time effect, got " + (AnimationSync.vfxEmissions(primary) - primaryBefore));
            helper.assertTrue(AnimationSync.vfxEmissions(scatter) == scatterBefore + 1,
                    "the scatter emits one cast-time effect, got " + (AnimationSync.vfxEmissions(scatter) - scatterBefore));
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // Chi is spent per cast, the cooldown is per variant id, and the scatter is accepted when only
    // the family root is learned. Red if the variant is refused by the family check, the primary's
    // cooldown also blocks the variant, or the chi costs are not charged.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireballbarrage")
    public static void cooldownsAreSeparatePerVariantAndEachSpendsItsOwnChi(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        backstopZ(helper);
        ServerPlayer caster = spawnCaster(helper, 8, 1, 2, 0f, 0f);
        BenderState state = barrageState();
        float chi = state.chi().get();
        float barrageCost = Abilities.REGISTRY.get(BARRAGE).orElseThrow().chiCost();
        float scatterCost = Abilities.REGISTRY.get(SCATTER).orElseThrow().chiCost();

        helper.assertTrue(cast(caster, state, BARRAGE, 0f), "the barrage must be accepted");
        helper.assertFalse(cast(caster, state, BARRAGE, 0f), "a second barrage is on cooldown");
        helper.assertTrue(cast(caster, state, SCATTER, 0f),
                "the scatter has its OWN cooldown and is accepted with only the root learned");
        helper.assertFalse(cast(caster, state, SCATTER, 0f), "a second scatter is on cooldown");

        helper.assertTrue(Math.abs((chi - state.chi().get()) - (barrageCost + scatterCost)) < 1e-3,
                "chi spent must be exactly one barrage plus one scatter, spent " + (chi - state.chi().get()));
        helper.succeed();
    }
}
