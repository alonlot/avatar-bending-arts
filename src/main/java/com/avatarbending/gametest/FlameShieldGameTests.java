package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.fire.FireRedirectMath;
import com.avatarbending.ability.fire.FlameShield;
import com.avatarbending.ability.fire.FlameShieldMath;
import com.avatarbending.ability.fire.FlameShieldSphere;
import com.avatarbending.ability.fire.FlameShieldWall;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.entity.fire.FireProjectileConstruct;
import com.avatarbending.entity.fire.FireRedirectBlast;
import com.avatarbending.entity.fire.FlameShieldConstruct;
import com.avatarbending.entity.fire.LightningBoltConstruct;
import com.avatarbending.network.AnimationSync;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.server.DelayedCasts;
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
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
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
import static com.avatarbending.gametest.ProjectileGameTestSupport.AttackLog;
import static com.avatarbending.gametest.ProjectileGameTestSupport.blockAttacksOn;
import static com.avatarbending.gametest.ProjectileGameTestSupport.logAttacksOn;
import static com.avatarbending.gametest.ProjectileGameTestSupport.projectilesOf;

/**
 * Plan 1D Task 12: Flame Shield (Fire spec ability 8). The family root is the held disc
 * ({@code FlameShield}, Adept), the MODIFIER variant the placed wall ({@code FlameShieldWall},
 * Adept) and the SHIFT variant the sphere ({@code FlameShieldSphere}, Master). Every cast goes
 * through the real {@code AbilityCaster} ({@link AbilityGameTestSupport#cast}); a variant is cast by
 * its own id exactly as the modifier / shift key would send it.
 *
 * <p>Geometry: casters stand on a stone floor (feet y = 1, eye y = 2.62) and are NOT in the level
 * (see {@link AbilityGameTestSupport#spawnCaster}), so they are never an entity a projectile could
 * hit; the thing a shield "protects" in these tests is a husk standing BEHIND the shield on the
 * line of fire (husks are 1.95 tall, 0.6 wide, no daylight burning; one spawned with
 * {@code spawnWithNoFreeWill} has no AI and never moves). Attackers are a second detached caster
 * whose fireball is launched by {@link FireProjectileConstruct#launch} (the same call every fire
 * ability uses), or vanilla projectiles built by hand. Yaw 0 faces +Z, yaw 180 faces -Z.
 *
 * <p>WRITTEN, NOT RUN (the controller runs GameTests once per merged batch); each test names the
 * production line that turns it red.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class FlameShieldGameTests {

    private static final String ROOT = FlameShield.ID;
    private static final String WALL = FlameShieldWall.ID;
    private static final String SPHERE = FlameShieldSphere.ID;
    private static final ResourceLocation ROOT_ID = new ResourceLocation(ROOT);
    private static final ResourceLocation FIRE_FISTS = new ResourceLocation("avatarbending:fire_fists");

    private FlameShieldGameTests() {}

    private static BenderState adept() {
        return freshFireState(MasteryTier.ADEPT, ROOT);
    }

    private static BenderState master() {
        return freshFireState(MasteryTier.MASTER, ROOT);
    }

    private static LivingEntity husk(GameTestHelper helper, int x, int z) {
        return helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(x, 1, z));
    }

    /** The live shields cast by {@code caster}; filtered by owner because tests of one batch share a level. */
    private static List<FlameShieldConstruct> shieldsOf(GameTestHelper helper, ServerPlayer caster) {
        AABB wide = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(64.0);
        return helper.getLevel().getEntitiesOfClass(FlameShieldConstruct.class, wide,
                s -> caster.getUUID().equals(s.ownerId()));
    }

    /** A plain straight enemy fireball: 2.5 blocks per tick (Fire Fists' tap speed), 4 damage. */
    private static FireProjectileConstruct.Params fireball(Vec3 direction) {
        return new FireProjectileConstruct.Params(direction, 2.5, 30.0, 0.5f, 4f, 2, 0, 0, VfxRamp.FIRE, 0.5f);
    }

    /** A gravity-free, unowned arrow at the given test-relative position and velocity. */
    private static Arrow arrow(GameTestHelper helper, double relX, double relY, double relZ, Vec3 velocity) {
        Arrow arrow = EntityType.ARROW.create(helper.getLevel());
        Vec3 at = helper.absoluteVec(new Vec3(relX, relY, relZ));
        arrow.setPos(at.x, at.y, at.z);
        arrow.setNoGravity(true);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        arrow.setDeltaMovement(velocity);
        helper.getLevel().addFreshEntity(arrow);
        return arrow;
    }

    /** Cancels vanilla's hurt-knockback for the given entities while open, so a test can read the shield's own push. */
    private static AutoCloseable noVanillaKnockback(Set<LivingEntity> targets) {
        Consumer<LivingKnockBackEvent> listener = e -> {
            if (targets.contains(e.getEntity())) e.setCanceled(true);
        };
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, LivingKnockBackEvent.class, listener);
        return () -> MinecraftForge.EVENT_BUS.unregister(listener);
    }

    private static void closeQuietly(AutoCloseable closeable) {
        try {
            closeable.close();
        } catch (Exception e) {
            throw new IllegalStateException(e); // unregistering a listener cannot fail
        }
    }

    // ==================================================================
    // L - the held disc
    // ==================================================================

    // ------------------------------------------------------------------
    // The disc appears FlameShieldMath.DEFLECT_DISTANCE ahead of the eye along the look vector, with the
    // tap life; it emits NO cast-time effect (the root's release clip rides the server's fallback
    // broadcast); it FOLLOWS the caster's position and aim; it stands for its life and is then gone.
    // Red if: FlameShield.execute stops spawning (no shield), the centre maths changes (position), the life
    // is not deflectLifeTicks(0) (lifeTicks / gone-check), FlameShieldConstruct.follow is dropped (the shield
    // stays where it was cast), or the root starts emitting a cast-time play (emission count).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flameshield")
    public static void discIsHeldAheadFollowsTheCasterAndEndsWhenItsLifeRunsOut(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 4, 1, 2, 0f, 0f);
        int emissionsBefore = AnimationSync.vfxEmissions(caster);

        helper.assertTrue(cast(caster, adept(), ROOT, 0f), "setup: an Adept must be able to cast the shield");
        List<FlameShieldConstruct> shields = shieldsOf(helper, caster);
        helper.assertTrue(shields.size() == 1, "the cast must spawn exactly one shield, got " + shields.size());
        FlameShieldConstruct shield = shields.get(0);
        helper.assertTrue(shield.mode() == FlameShieldConstruct.Mode.DEFLECT, "the root is the deflection disc");
        helper.assertTrue(ROOT_ID.equals(shield.abilityId()), "the shield carries the root's id");
        Vec3 expected = FlameShieldConstruct.deflectCentre(caster);
        helper.assertTrue(shield.position().distanceTo(expected) < 0.01,
                "the disc must hang " + FlameShieldMath.DEFLECT_DISTANCE + " ahead of the eye at " + expected
                        + ", but is at " + shield.position());
        helper.assertTrue(shield.lifeTicks() == FlameShieldMath.deflectLifeTicks(0f),
                "a tapped shield lives " + FlameShieldMath.deflectLifeTicks(0f) + " ticks, got " + shield.lifeTicks());
        helper.assertTrue(AnimationSync.vfxEmissions(caster) == emissionsBefore,
                "the root emits no cast-time effect: its release clip comes from the server's fallback broadcast");

        // The caster walks two blocks east and turns to face -X: the disc follows both.
        caster.moveTo(caster.getX() + 2.0, caster.getY(), caster.getZ(), 90f, 0f);
        helper.runAfterDelay(2, () -> {
            Vec3 now = FlameShieldConstruct.deflectCentre(caster);
            helper.assertTrue(shield.position().distanceTo(now) < 0.01,
                    "the disc must follow the caster's position and aim to " + now + ", but is at " + shield.position());
            helper.assertTrue(shield.position().x < caster.getX(), "facing -X the disc is on the -X side of the caster");
            helper.runAfterDelay(28, () -> {
                helper.assertTrue(!shield.isRemoved(), "the disc must still stand halfway through its life");
                helper.runAfterDelay(36, () -> {
                    helper.assertTrue(shield.isRemoved(), "the disc must be gone once its life has run out");
                    helper.succeed();
                });
            });
        });
    }

    // ------------------------------------------------------------------
    // "Hold L": a full charge stands twice as long as a tap and costs twice the chi.
    // Red if FlameShield.execute ignores ctx.charge() (life stays 60), or FlameShieldMath.deflectLifeTicks
    // loses the charge term.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flameshield")
    public static void aHeldShieldLastsLongerThanATappedOne(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer tapper = spawnCaster(helper, 3, 1, 2, 0f, 0f);
        ServerPlayer holder = spawnCaster(helper, 10, 1, 2, 0f, 0f);
        BenderState holderState = adept();
        float chi0 = holderState.chi().get();

        helper.assertTrue(cast(tapper, adept(), ROOT, 0f), "setup: the tap must be accepted");
        helper.assertTrue(cast(holder, holderState, ROOT, 1f), "setup: the full hold must be accepted");
        FlameShieldConstruct tap = shieldsOf(helper, tapper).get(0);
        FlameShieldConstruct held = shieldsOf(helper, holder).get(0);
        helper.assertTrue(tap.lifeTicks() == FlameShieldMath.DEFLECT_MIN_LIFE_TICKS, "a tap is the short shield");
        helper.assertTrue(held.lifeTicks() == FlameShieldMath.DEFLECT_MAX_LIFE_TICKS,
                "a full hold is the long shield, got " + held.lifeTicks());
        helper.assertTrue(Math.abs((chi0 - holderState.chi().get()) - 20f) < 0.001f,
                "a full hold must cost twice the base 10 chi, cost " + (chi0 - holderState.chi().get()));
        tap.discard();
        held.discard();
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // A held shield means nothing without its caster: when the caster dies the disc ends (the same branch ends
    // it when the caster logs out: owner() is then null).
    // Red if FlameShieldConstruct.constructTick no longer ends a DEFLECT / SPHERE shield whose owner is dead or
    // gone (it would stand at the last place until its life ran out).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flameshield")
    public static void discEndsWhenItsCasterDies(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 4, 1, 2, 0f, 0f);
        helper.assertTrue(cast(caster, adept(), ROOT, 0f), "setup: the shield must be accepted");
        FlameShieldConstruct shield = shieldsOf(helper, caster).get(0);
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(!shield.isRemoved(), "setup: the shield must stand while its caster is here");
            caster.setHealth(0f); // the caster dies: isAlive() is false (no death processing runs for a detached player)
            helper.runAfterDelay(3, () -> {
                helper.assertTrue(shield.isRemoved(), "the disc must end once its caster is gone");
                helper.succeed();
            });
        });
    }

    // ------------------------------------------------------------------
    // The headline interaction. ANOTHER bender's fireball (FireProjectileConstruct) flying at a husk
    // that stands behind the disc is swallowed: the fireball is gone, the husk untouched, the shield
    // still stands. Setup: defender at z 3.5 facing +Z, disc at z 4.9; attacker at z 10.5 launches a
    // 2.5 b/t fireball -Z at eye height; husk at z 2.5, 2.1 blocks behind the disc's centre (outside
    // its melee contact range) and exactly on the fireball's line.
    // Red if: FlameShieldConstruct.intercept loses its FireProjectileConstruct branch, faceNormal /
    // FlameShieldMath.segmentHitsDisc stops catching a fast step (the fireball tunnels through at 2.5 per
    // tick over a 1.0 slab), approachesOutward is inverted, or FireProjectileConstruct.absorb stops
    // discarding.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flameshield")
    public static void discAbsorbsAnotherBendersFireball(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer defender = spawnCaster(helper, 8, 1, 3, 0f, 0f);
        ServerPlayer attacker = spawnCaster(helper, 8, 1, 10, 180f, 0f);
        LivingEntity target = husk(helper, 8, 2);
        float start = target.getHealth();
        helper.assertTrue(cast(defender, adept(), ROOT, 0f), "setup: the shield must be accepted");

        // Loosed once the parry window is over (a shield that is just up catches and returns the fireball instead:
        // see aFreshShieldParriesAFireballAndSendsItBackBigger); this shield is old enough to swallow it.
        helper.runAfterDelay(FireRedirectMath.PARRY_WINDOW_TICKS + 2, () -> {
            FireProjectileConstruct ball = FireProjectileConstruct.launch(attacker, FIRE_FISTS, fireball(new Vec3(0, 0, -1)), 30);
            helper.assertTrue(projectilesOf(helper, attacker).size() == 1, "setup: the fireball must be in flight");
            helper.runAfterDelay(12, () -> {
                helper.assertTrue(ball.isRemoved(), "the shield must have swallowed the fireball by now");
                helper.assertTrue(target.getHealth() == start, "the husk behind the shield must not be hurt");
                helper.assertTrue(!target.isOnFire(), "...nor set alight");
                helper.assertTrue(shieldsOf(helper, defender).size() == 1, "the shield itself is not used up by a fireball");
                helper.assertTrue(redirectBlastsOf(helper, defender).isEmpty(), "past the window nothing is returned");
                shieldsOf(helper, defender).forEach(s -> s.discard());
                helper.succeed();
            });
        });
    }

    private static List<FireRedirectBlast> redirectBlastsOf(GameTestHelper helper, ServerPlayer owner) {
        AABB wide = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(64.0);
        return helper.getLevel().getEntitiesOfClass(FireRedirectBlast.class, wide, b -> owner.getUUID().equals(b.ownerId()));
    }

    // ------------------------------------------------------------------
    // The parry (Iroh's flame redirection): a deflection shield that has only just been raised CATCHES another
    // bender's fireball, swings it round the body for SWING_TICKS and punches it back along the caster's look as
    // a bigger blast owned by the redirector. The defender at z=2 looks +Z (yaw 0); the attacker's fireball
    // comes from z=8 heading -Z; husk A stands behind the defender on the old line (z=0), husk B ahead of the
    // attacker's position on the NEW line (z=11). Assertions: the swing is running before the blast leaves, the
    // blast is a FireRedirectBlast owned by the defender with 1.3x damage and radius, husk B is hurt by the
    // defender's fire-bending (direct entity the blast), husk A is not, and the original fireball is gone.
    // Red if: FlameShieldConstruct stops parrying (the fireball is swallowed: no swing, no blast), FireRedirect
    // stops launching (no blast), the blast is owned by someone else, the size/damage multiplier drops, or the
    // blast leaves along the OLD direction (husk A hurt).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flameshield", timeoutTicks = 120)
    public static void aFreshShieldParriesAFireballAndSendsItBackBigger(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer defender = spawnCaster(helper, 8, 1, 2, 0f, 0f);
        ServerPlayer attacker = spawnCaster(helper, 8, 1, 8, 180f, 0f);
        LivingEntity behind = husk(helper, 8, 0);
        LivingEntity ahead = husk(helper, 8, 11);
        float behindStart = behind.getHealth(), aheadStart = ahead.getHealth();
        AttackLog log = logAttacksOn(ahead);
        helper.assertTrue(cast(defender, adept(), ROOT, 0f), "setup: the shield must be accepted");
        FireProjectileConstruct.Params in = fireball(new Vec3(0, 0, -1));
        FireProjectileConstruct ball = FireProjectileConstruct.launch(attacker, FIRE_FISTS, in, 30);

        helper.runAfterDelay(6, () -> {
            helper.assertTrue(ball.isRemoved(), "the fireball must be caught by now");
            helper.assertTrue(com.avatarbending.core.fire.FireRedirect.swingCount() >= 1 || !redirectBlastsOf(helper, defender).isEmpty(),
                    "the catch must start a swing");
            helper.assertTrue(behind.getHealth() == behindStart, "the old line is safe: the fireball did not go on");
        });
        helper.runAfterDelay(FireRedirectMath.PARRY_WINDOW_TICKS + FireRedirectMath.SWING_TICKS + 4, () -> {
            try {
                helper.assertTrue(ahead.getHealth() < aheadStart, "the returned blast must hurt the creature in the new direction");
                helper.assertTrue(behind.getHealth() == behindStart, "and not the one on the old line");
                helper.assertTrue(!log.sources.isEmpty(), "the far husk must have been attacked");
                DamageSource source = log.sources.get(0);
                helper.assertTrue(source.is(FireDamage.FIRE_BENDING), "fire-bending damage, got " + source.type().msgId());
                helper.assertTrue(source.getEntity() == defender, "the causing entity must be the redirector, not the attacker");
                helper.assertTrue(source.getDirectEntity() instanceof FireRedirectBlast, "the direct entity must be the returned blast");
                float lost = aheadStart - ahead.getHealth();
                helper.assertTrue(lost > in.damage() * 1.15f && lost <= in.damage() * FireRedirectMath.SIZE_MULT + 0.5f, // armour shaves a little
                        "the blast must hit at about 1.3x the caught damage (" + in.damage() * FireRedirectMath.SIZE_MULT + "), lost " + lost);
            } finally {
                log.close();
            }
            shieldsOf(helper, defender).forEach(s -> s.discard());
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // The parry is bounded: ONE catch per shield, and a returned blast is never caught again. Two fireballs hit
    // a fresh shield one tick apart: the first is returned, the second is swallowed (no second blast). A
    // FireRedirectBlast flying into a second fresh shield is swallowed too (FireRedirect.parryable false).
    // Red if the one-catch flag or the FireRedirectBlast exclusion is lost (two blasts / a blast caught).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flameshield", timeoutTicks = 100)
    public static void aShieldParriesOnlyOnceAndNeverCatchesAReturnedBlast(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer defender = spawnCaster(helper, 4, 1, 3, 0f, 0f);
        ServerPlayer attacker = spawnCaster(helper, 4, 1, 10, 180f, 0f);
        helper.assertTrue(cast(defender, adept(), ROOT, 0f), "setup: the shield must be accepted");
        FireProjectileConstruct.launch(attacker, FIRE_FISTS, fireball(new Vec3(0, 0, -1)), 30);
        helper.runAfterDelay(1, () -> FireProjectileConstruct.launch(attacker, FIRE_FISTS, fireball(new Vec3(0, 0, -1)), 30));
        helper.runAfterDelay(FireRedirectMath.SWING_TICKS + 8, () -> {
            helper.assertTrue(redirectBlastsOf(helper, defender).size() <= 1, "one catch per shield: at most one blast");
            helper.assertTrue(projectilesOf(helper, attacker).isEmpty(), "the second fireball was swallowed");
            redirectBlastsOf(helper, defender).forEach(b -> helper.assertFalse(
                    com.avatarbending.core.fire.FireRedirect.parryable(b), "a returned blast is not parryable"));
            shieldsOf(helper, defender).forEach(s -> s.discard());
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // The Master ultimate is NOT swallowed: the same geometry as discAbsorbsAnotherBendersFireball, but the
    // attacker's projectile is a LightningBoltConstruct. The disc is up, the bolt flies -Z through it and
    // hurts the husk standing behind the disc; the shield is not used up either.
    // Red if FlameShieldConstruct.absorbsConstruct stops excluding LightningBoltConstruct (the disc eats
    // the bolt: the husk is unhurt and the bolt is removed without reaching it).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flameshield")
    public static void discDoesNotAbsorbALightningBolt(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer defender = spawnCaster(helper, 8, 1, 3, 0f, 0f);
        ServerPlayer attacker = spawnCaster(helper, 8, 1, 10, 180f, 0f);
        LivingEntity target = husk(helper, 8, 2);
        float start = target.getHealth();
        helper.assertTrue(cast(defender, adept(), ROOT, 0f), "setup: the shield must be accepted");

        FireProjectileConstruct.Params params = new FireProjectileConstruct.Params(new Vec3(0, 0, -1), 2.5, 30.0,
                0.5f, 4f, 2, 0, 0, VfxRamp.LIGHTNING, 0.5f);
        LightningBoltConstruct bolt = LightningBoltConstruct.strike(attacker, new ResourceLocation("avatarbending:lightning"),
                params, 30);
        helper.assertTrue(projectilesOf(helper, attacker).size() == 1, "setup: the bolt must be in flight");

        helper.succeedWhen(() -> {
            helper.assertTrue(target.getHealth() < start,
                    "the bolt must pass the Adept's shield and hurt the husk behind it (bolt removed: " + bolt.isRemoved() + ")");
            shieldsOf(helper, defender).forEach(s -> s.discard());
        });
    }

    // ------------------------------------------------------------------
    // Control for the test above: the same attacker, the same fireball and the same husk, but NO shield:
    // the husk is hurt. Without it the previous test would pass even if the fireball never reached the line.
    // Red only if the setup geometry is wrong (this guards the test above, not production code).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flameshield")
    public static void withoutAShieldTheSameFireballHitsTheTarget(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer attacker = spawnCaster(helper, 8, 1, 10, 180f, 0f);
        LivingEntity target = husk(helper, 8, 2);
        float start = target.getHealth();
        FireProjectileConstruct.launch(attacker, FIRE_FISTS, fireball(new Vec3(0, 0, -1)), 30);
        helper.succeedWhen(() -> helper.assertTrue(target.getHealth() < start,
                "with no shield the fireball must reach the husk"));
    }

    // ------------------------------------------------------------------
    // The owner fires OUT through their own shield. The defender casts the disc and then launches their
    // own fireball straight through it at a husk 5.5 blocks beyond: the husk is hurt, the fireball was
    // not absorbed.
    // Red if FlameShieldConstruct.sameOwner stops exempting the owner's own fireballs (the fireball is
    // swallowed, the husk is unhurt).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flameshield")
    public static void discLetsItsOwnersFireballThrough(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 8, 1, 3, 0f, 0f);
        LivingEntity target = husk(helper, 8, 9);
        float start = target.getHealth();
        helper.assertTrue(cast(caster, adept(), ROOT, 0f), "setup: the shield must be accepted");
        FireProjectileConstruct.launch(caster, FIRE_FISTS, fireball(new Vec3(0, 0, 1)), 30);
        helper.succeedWhen(() -> {
            helper.assertTrue(target.getHealth() < start, "the owner's own fireball must pass through the owner's shield");
            shieldsOf(helper, caster).forEach(s -> s.discard());
        });
    }

    // ------------------------------------------------------------------
    // A SOLID vanilla projectile is knocked away, not swallowed: an arrow flying -Z at the disc is still
    // alive and now flies +Z (slower), and the husk behind the shield is unhurt.
    // Red if: reflect() mis-signs the normal (the arrow keeps flying -Z), absorbs() wrongly classes arrows
    // as swallowed (the arrow is removed), or FlameShieldConstruct stops intercepting vanilla Projectile
    // entities (the arrow flies through and hurts the husk).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flameshield")
    public static void discKnocksAnArrowAwayInsteadOfAbsorbingIt(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer defender = spawnCaster(helper, 8, 1, 3, 0f, 0f);
        LivingEntity target = husk(helper, 8, 2);
        float start = target.getHealth();
        helper.assertTrue(cast(defender, adept(), ROOT, 0f), "setup: the shield must be accepted");
        Arrow arrow = arrow(helper, 8.5, 2.62, 10.0, new Vec3(0, 0, -1.5));

        helper.runAfterDelay(10, () -> {
            helper.assertTrue(arrow.isAlive(), "an arrow is knocked away, not swallowed");
            double vz = arrow.getDeltaMovement().z;
            helper.assertTrue(vz > 0.3 && vz < 1.5, "the arrow must now fly back +Z and slower, got vz " + vz);
            helper.assertTrue(target.getHealth() == start, "the husk behind the shield must not be hurt");
            arrow.discard();
            shieldsOf(helper, defender).forEach(s -> s.discard());
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // Vanilla FIRE is swallowed like bending fire: a ghast-style LargeFireball (an AbstractHurtingProjectile)
    // flying at the disc is removed without exploding, and the husk behind is unhurt.
    // Red if FlameShieldConstruct.absorbs stops returning true for AbstractHurtingProjectile (the fireball
    // is reflected instead: still alive).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flameshield")
    public static void discAbsorbsAVanillaFireball(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer defender = spawnCaster(helper, 8, 1, 3, 0f, 0f);
        LivingEntity target = husk(helper, 8, 2);
        LivingEntity shooter = husk(helper, 8, 10);
        float start = target.getHealth();
        helper.assertTrue(cast(defender, adept(), ROOT, 0f), "setup: the shield must be accepted");
        LargeFireball ball = new LargeFireball(helper.getLevel(), shooter, 0, 0, -1, 1);
        Vec3 at = helper.absoluteVec(new Vec3(8.5, 2.62, 9.5));
        ball.setPos(at.x, at.y, at.z);
        ball.setDeltaMovement(0, 0, -1.2);
        helper.getLevel().addFreshEntity(ball);

        helper.runAfterDelay(14, () -> {
            helper.assertTrue(ball.isRemoved(), "the shield must swallow a vanilla fireball");
            helper.assertTrue(target.getHealth() == start, "no explosion: the husk behind the shield is unhurt");
            shieldsOf(helper, defender).forEach(s -> s.discard());
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // Contact: a creature that closes to melee range of the disc is burned ONCE (however long it stays),
    // by real fire-bending damage from the shield naming the caster, and parried outward (away from the
    // caster); it is not set alight. Husk 2 blocks ahead of the caster, inside the disc's contact range.
    // Red if: FlameShieldConstruct.burn stops hurting (health), the damage source is not
    // FireDamage.source(level, shield, owner) (type / tag / entities), the once-only dedup is lost (attack
    // count), parry() loses its outward sign (velocity z), or DEFLECT starts igniting.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flameshield")
    public static void discBurnsAndParriesWhatClosesToMeleeOnce(GameTestHelper helper) throws Exception {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 8, 1, 2, 0f, 0f);
        LivingEntity target = husk(helper, 8, 4);
        float start = target.getHealth();
        AttackLog log = logAttacksOn(target);
        AutoCloseable noKnockback = noVanillaKnockback(Set.of(target));
        double[] mostOutward = {0.0};
        helper.onEachTick(() -> mostOutward[0] = Math.max(mostOutward[0], target.getDeltaMovement().z));
        try {
            helper.assertTrue(cast(caster, adept(), ROOT, 0f), "setup: the shield must be accepted");
        } catch (RuntimeException | Error e) {
            log.close();
            closeQuietly(noKnockback);
            throw e;
        }
        helper.runAfterDelay(25, () -> {
            try {
                helper.assertTrue(target.getHealth() < start, "a creature in melee range of the disc must be hurt");
                long attacks = log.sources.stream().filter(s -> s.is(FireDamage.FIRE_BENDING)).count();
                helper.assertTrue(attacks == 1,
                        "the disc must hit a creature exactly once over its whole life, got " + attacks);
                DamageSource source = log.sources.get(0);
                helper.assertTrue(source.is(DamageTypeTags.IS_FIRE), "must be in minecraft:is_fire");
                helper.assertTrue(source.getEntity() == caster, "the causing entity must be the bender");
                helper.assertTrue(source.getDirectEntity() instanceof FlameShieldConstruct,
                        "the direct entity must be the shield");
                helper.assertTrue(mostOutward[0] > 0.3,
                        "the parry must throw it away from the caster (+Z); the most outward z velocity seen was "
                                + mostOutward[0]);
                helper.assertTrue(!target.isOnFire(), "the held disc parries but does not ignite");
                shieldsOf(helper, caster).forEach(s -> s.discard());
                helper.succeed();
            } finally {
                log.close();
                closeQuietly(noKnockback);
            }
        });
    }

    // ==================================================================
    // R - the placed wall
    // ==================================================================

    /** Casts the wall and runs its strike-beat spawn at once (tests about WHAT it does skip the beat). */
    private static boolean castWall(ServerPlayer caster, BenderState state) {
        boolean ok = cast(caster, state, WALL, 0f);
        DelayedCasts.runAllPendingNow(caster);
        return ok;
    }

    // ------------------------------------------------------------------
    // The wall stands WALL_RANGE ahead of the caster on the floor, faces them, lives WALL_LIFE_TICKS, emits
    // one cast-time effect (it carries the wall's release clip), and STAYS where it was cast when the caster
    // walks away.
    // Red if: FlameShieldWall.execute mis-places it (position / normal), groundY does not find the floor
    // (y is not 1.0), the life changes, ctx.vfx().play is dropped (emission count), or the wall starts
    // following its caster (the last check).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flameshield")
    public static void wallRisesOnTheStrikeBeatNotAtTheCast(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 8, 1, 2, 0f, 0f);
        // The raw caster path: the shared cast() helper runs the delayed beats at once, which is what this test must not do.
        com.avatarbending.ability.Abilities.bootstrap();
        helper.assertTrue(com.avatarbending.server.AbilityCaster.tryCast(caster, adept(), WALL, 0f),
                "setup: an Adept must be able to cast the wall");
        helper.assertTrue(shieldsOf(helper, caster).isEmpty(),
                "the wall must not exist during the placing gesture (it rises on the strike beat)");
        helper.runAfterDelay(FlameShieldWall.STRIKE_TICKS + 2, () -> {
            helper.assertTrue(shieldsOf(helper, caster).size() == 1,
                    "the wall must have risen once the strike beat has passed");
            shieldsOf(helper, caster).forEach(FlameShieldConstruct::discard);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = "flameshield")
    public static void wallStandsOnTheGroundAheadAndStaysWhenTheCasterMoves(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 8, 1, 2, 0f, 0f); // looking +Z
        int emissionsBefore = AnimationSync.vfxEmissions(caster);
        helper.assertTrue(castWall(caster, adept()), "setup: an Adept must be able to cast the wall");

        List<FlameShieldConstruct> walls = shieldsOf(helper, caster);
        helper.assertTrue(walls.size() == 1, "the cast must spawn exactly one wall, got " + walls.size());
        FlameShieldConstruct wall = walls.get(0);
        helper.assertTrue(wall.mode() == FlameShieldConstruct.Mode.WALL, "the modifier variant is the wall");
        helper.assertTrue(new ResourceLocation(WALL).equals(wall.abilityId()), "the wall carries the variant's id");
        Vec3 expected = helper.absoluteVec(new Vec3(8.5, 1.0, 2.5 + FlameShieldMath.WALL_RANGE));
        helper.assertTrue(wall.position().distanceTo(expected) < 0.01,
                "the wall must stand " + FlameShieldMath.WALL_RANGE + " blocks ahead, on the floor, at " + expected
                        + ", but is at " + wall.position());
        helper.assertTrue(Math.abs(wall.normalX()) < 1e-6 && Math.abs(wall.normalZ() - 1.0) < 1e-6,
                "the wall faces the caster (normal +Z), got (" + wall.normalX() + ", " + wall.normalZ() + ")");
        helper.assertTrue(wall.lifeTicks() == FlameShieldMath.WALL_LIFE_TICKS, "the wall's life, got " + wall.lifeTicks());
        helper.assertTrue(AnimationSync.vfxEmissions(caster) == emissionsBefore + 1,
                "the cast must emit exactly one cast-time effect (it carries the wall's release clip)");

        Vec3 placed = wall.position();
        caster.moveTo(caster.getX() - 4.0, caster.getY(), caster.getZ(), 0f, 0f);
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(wall.position().equals(placed), "a placed wall does not follow its caster");
            wall.discard();
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // A wall cast with a block in front of it stands short of it (never inside it), and a
    // wall cast looking straight down still points along the caster's yaw.
    // Red if FlameShieldWall.execute drops the obstacle clip (the wall is placed inside the stone: z 6.5),
    // or horizontalDirection ignores the yaw fallback (the straight-down wall faces +Z instead of -X).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flameshield")
    public static void wallStopsShortOfAnObstacleAndFacesTheYawWhenLookingDown(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        for (int y = 1; y <= 3; y++) helper.setBlock(8, y, 4, Blocks.STONE); // a pillar 2 blocks ahead of the caster
        ServerPlayer blocked = spawnCaster(helper, 8, 1, 2, 0f, 0f);
        helper.assertTrue(castWall(blocked, adept()), "setup: the wall must be accepted");
        FlameShieldConstruct wall = shieldsOf(helper, blocked).get(0);
        // The pillar's face is at z 4.0 (cell 4), 1.5 blocks from the caster: the wall's centre stands
        // WALL_STANDOFF short of it, pulled out to WALL_MIN_DISTANCE (z 3.5), so its 0.4 half thickness stays clear.
        helper.assertTrue(wall.getZ() < helper.absoluteVec(new Vec3(0, 0, 4.0)).z,
                "the wall must stand on the near side of the pillar, but is at z " + wall.getZ());
        wall.discard();

        ServerPlayer looksDown = spawnCaster(helper, 12, 1, 8, 90f, 90f); // yaw 90 = facing -X, pitch 90 = straight down
        helper.assertTrue(castWall(looksDown, adept()), "setup: the second wall must be accepted");
        FlameShieldConstruct second = shieldsOf(helper, looksDown).get(0);
        helper.assertTrue(Math.abs(second.normalX() + 1.0) < 1e-6 && Math.abs(second.normalZ()) < 1e-6,
                "looking straight down the wall must face the caster's yaw (-X), got ("
                        + second.normalX() + ", " + second.normalZ() + ")");
        second.discard();
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // The wall stops projectiles from BOTH sides. Wall at z 6.5 (cast from z 2.5). One arrow comes from
    // beyond the wall (+Z side, flying -Z), one from the caster's side (-Z side, flying +Z), in different
    // lanes of the wall's width: both are knocked back where they came from.
    // Red if FlameShieldMath.approachesPlane stops being two-sided (one of the two arrows flies through), or
    // segmentHitsWall / the wall's normal orientation is wrong (neither is caught).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flameshield")
    public static void wallStopsArrowsFromBothSides(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 8, 1, 2, 0f, 0f);
        helper.assertTrue(castWall(caster, adept()), "setup: the wall must be accepted");
        Arrow fromBeyond = arrow(helper, 7.5, 2.0, 10.0, new Vec3(0, 0, -1.2));
        Arrow fromHere = arrow(helper, 9.5, 2.0, 3.2, new Vec3(0, 0, 1.2));

        helper.runAfterDelay(9, () -> {
            helper.assertTrue(fromBeyond.isAlive() && fromBeyond.getDeltaMovement().z > 0.2,
                    "the arrow from beyond the wall must be knocked back +Z, got " + fromBeyond.getDeltaMovement());
            helper.assertTrue(fromHere.isAlive() && fromHere.getDeltaMovement().z < -0.2,
                    "the arrow from the caster's side must be knocked back -Z, got " + fromHere.getDeltaMovement());
            fromBeyond.discard();
            fromHere.discard();
            shieldsOf(helper, caster).forEach(s -> s.discard());
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // The wall burns what touches it and nothing else. Husks: one IN the wall, one far to its side, one in
    // front of it and one behind it (both clear of its thickness). The one in the wall is hurt and set alight;
    // the others are untouched.
    // Red if: FlameShieldConstruct.burn stops hurting / igniting the wall's touchers, the footprint test
    // (FlameShieldMath.boxTouchesWall) is wrong (an outside husk is hurt / the inside one is not), or the
    // ignite is dropped.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flameshield")
    public static void wallBurnsWhatTouchesItAndNothingElse(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 8, 1, 2, 0f, 0f); // wall centre (8.5, 1, 6.5)
        LivingEntity inWall = husk(helper, 8, 6);
        LivingEntity aside = husk(helper, 13, 6);   // 5 blocks along the width: past its 2.5 half width
        LivingEntity inFront = husk(helper, 8, 4);  // 2 blocks short of the wall
        LivingEntity behind = husk(helper, 8, 9);   // 3 blocks beyond it
        float[] start = {inWall.getHealth(), aside.getHealth(), inFront.getHealth(), behind.getHealth()};
        helper.assertTrue(castWall(caster, adept()), "setup: the wall must be accepted");

        helper.runAfterDelay(5, () -> {
            helper.assertTrue(inWall.getHealth() < start[0], "a creature standing in the wall must be hurt");
            helper.assertTrue(inWall.isOnFire(), "...and set alight (the wall's landed hit)");
            helper.assertTrue(aside.getHealth() == start[1], "a creature beside the wall is untouched");
            helper.assertTrue(inFront.getHealth() == start[2], "a creature in front of the wall is untouched");
            helper.assertTrue(behind.getHealth() == start[3], "a creature behind the wall is untouched");
            shieldsOf(helper, caster).forEach(s -> s.discard());
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // A REFUSED hit (an attack another system cancels: claim mod, PvP off) still counts as that creature's
    // one hit over the wall's life, does no damage and sets nothing alight (milestone review M1).
    // Red if: the HitTracker dedup is lost (more than one attack recorded over 30 ticks of contact), or the
    // ignite is not gated on damageOnce's result (the husk burns).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flameshield", timeoutTicks = 100)
    public static void aRefusedWallHitIsOneAttackAndIgnitesNothing(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 8, 1, 2, 0f, 0f);
        LivingEntity inWall = husk(helper, 8, 6);
        float start = inWall.getHealth();
        AttackLog log = blockAttacksOn(inWall);
        try {
            helper.assertTrue(castWall(caster, adept()), "setup: the wall must be accepted");
        } catch (RuntimeException | Error e) {
            log.close();
            throw e;
        }
        helper.runAfterDelay(30, () -> {
            try {
                long attacks = log.sources.stream().filter(s -> s.is(FireDamage.FIRE_BENDING)).count();
                helper.assertTrue(attacks == 1, "the wall must attack a creature exactly once, got " + attacks);
                helper.assertTrue(log.sources.get(0).getDirectEntity() instanceof FlameShieldConstruct,
                        "the direct entity must be the wall");
                helper.assertTrue(inWall.getHealth() == start, "a vetoed attack does no damage");
                helper.assertTrue(!inWall.isOnFire(), "a refused hit must not ignite (M1)");
                shieldsOf(helper, caster).forEach(s -> s.discard());
                helper.succeed();
            } finally {
                log.close();
            }
        });
    }

    // ==================================================================
    // shift - the Master sphere
    // ==================================================================

    // ------------------------------------------------------------------
    // The sphere is Master only: an Adept who knows the family is refused (no chi, no entity); a Master
    // gets a sphere on their middle, which follows them, emits one cast-time effect and lives its life.
    // Red if FlameShieldSphere.requiredTier() drops below MASTER (the Adept cast succeeds), the sphere stops
    // following (position), or the cast-time play is dropped (emission count).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flameshield")
    public static void sphereNeedsMasterAndFollowsItsCaster(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer adeptCaster = spawnCaster(helper, 3, 1, 2, 0f, 0f);
        BenderState adeptState = adept();
        float chi0 = adeptState.chi().get();
        helper.assertFalse(cast(adeptCaster, adeptState, SPHERE, 0f), "an Adept must be refused the Master sphere");
        helper.assertTrue(adeptState.chi().get() == chi0, "a refused cast must not spend chi");
        helper.assertTrue(shieldsOf(helper, adeptCaster).isEmpty(), "a refused cast must not spawn anything");

        ServerPlayer caster = spawnCaster(helper, 10, 1, 6, 0f, 0f);
        int emissionsBefore = AnimationSync.vfxEmissions(caster);
        helper.assertTrue(cast(caster, master(), SPHERE, 0f), "setup: a Master must be able to cast the sphere");
        List<FlameShieldConstruct> spheres = shieldsOf(helper, caster);
        helper.assertTrue(spheres.size() == 1, "the cast must spawn exactly one sphere, got " + spheres.size());
        FlameShieldConstruct sphere = spheres.get(0);
        helper.assertTrue(sphere.mode() == FlameShieldConstruct.Mode.SPHERE, "the shift variant is the sphere");
        helper.assertTrue(sphere.lifeTicks() == FlameShieldMath.SPHERE_LIFE_TICKS, "the sphere's life");
        helper.assertTrue(AnimationSync.vfxEmissions(caster) == emissionsBefore + 1,
                "the cast must emit exactly one cast-time effect (it carries the sphere's release clip)");

        caster.moveTo(caster.getX() - 3.0, caster.getY(), caster.getZ() + 2.0, 0f, 0f);
        helper.runAfterDelay(2, () -> {
            Vec3 middle = new Vec3(caster.getX(), caster.getY() + caster.getBbHeight() * 0.5, caster.getZ());
            helper.assertTrue(sphere.position().distanceTo(middle) < 0.01,
                    "the sphere must follow its caster to " + middle + ", but is at " + sphere.position());
            sphere.discard();
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // The sphere stops projectiles from EVERY direction. Caster in the middle of the floor; arrows come
    // from +X, -X and +Z, all aimed at the middle: each ends up flying back out.
    // Red if FlameShieldConstruct.faceNormal's SPHERE branch is wrong (radial normal sign, or
    // approachesOutward inverted: an arrow flies through), or segmentHitsSphere misses a swept step.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flameshield")
    public static void sphereKnocksBackProjectilesFromEveryDirection(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 8, 1, 6, 0f, 0f); // middle (8.5, 1.9, 6.5)
        helper.assertTrue(cast(caster, master(), SPHERE, 0f), "setup: the sphere must be accepted");
        Arrow fromEast = arrow(helper, 14.5, 1.9, 6.5, new Vec3(-1.2, 0, 0));
        Arrow fromWest = arrow(helper, 2.5, 1.9, 6.5, new Vec3(1.2, 0, 0));
        Arrow fromSouth = arrow(helper, 8.5, 1.9, 11.5, new Vec3(0, 0, -1.2));

        helper.runAfterDelay(10, () -> {
            helper.assertTrue(fromEast.isAlive() && fromEast.getDeltaMovement().x > 0.2,
                    "the arrow from +X must be knocked back out, got " + fromEast.getDeltaMovement());
            helper.assertTrue(fromWest.isAlive() && fromWest.getDeltaMovement().x < -0.2,
                    "the arrow from -X must be knocked back out, got " + fromWest.getDeltaMovement());
            helper.assertTrue(fromSouth.isAlive() && fromSouth.getDeltaMovement().z > 0.2,
                    "the arrow from +Z must be knocked back out, got " + fromSouth.getDeltaMovement());
            fromEast.discard();
            fromWest.discard();
            fromSouth.discard();
            shieldsOf(helper, caster).forEach(s -> s.discard());
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // The sphere burns, ignites and throws back what touches it (husk 1 block from the caster), and spares
    // a husk well outside it.
    // Red if FlameShieldConstruct.burn / touches(SPHERE) stop hurting (health), the SPHERE ignite is dropped
    // (isOnFire), parry() loses its outward sign (velocity z), or the radius test is wrong (the far husk is hurt).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flameshield")
    public static void sphereBurnsAndThrowsBackWhatTouchesIt(GameTestHelper helper) throws Exception {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 8, 1, 4, 0f, 0f);
        LivingEntity near = husk(helper, 8, 6);   // 2 blocks from the caster: inside the radius-2 sphere's reach
        LivingEntity far = husk(helper, 8, 10);   // 6 blocks away
        float[] start = {near.getHealth(), far.getHealth()};
        double[] mostOutward = {0.0};
        helper.onEachTick(() -> mostOutward[0] = Math.max(mostOutward[0], near.getDeltaMovement().z));
        AutoCloseable noKnockback = noVanillaKnockback(Set.of(near, far));
        try {
            helper.assertTrue(cast(caster, master(), SPHERE, 0f), "setup: the sphere must be accepted");
        } catch (RuntimeException | Error e) {
            closeQuietly(noKnockback);
            throw e;
        }
        helper.runAfterDelay(5, () -> {
            try {
                helper.assertTrue(near.getHealth() < start[0], "a creature touching the sphere must be hurt");
                helper.assertTrue(near.isOnFire(), "...and set alight");
                helper.assertTrue(mostOutward[0] > 0.3, "...and thrown away from the caster (+Z), most outward z "
                        + mostOutward[0]);
                helper.assertTrue(far.getHealth() == start[1], "a creature far outside the sphere is untouched");
                shieldsOf(helper, caster).forEach(s -> s.discard());
                helper.succeed();
            } finally {
                closeQuietly(noKnockback);
            }
        });
    }

    // ==================================================================
    // family rules
    // ==================================================================

    // ------------------------------------------------------------------
    // Chi, cooldown and tier per variant: the root costs 10 and a repeat is refused without spending; the
    // wall has its OWN cooldown and costs 12; a Novice (who learned the family) cannot cast any of it.
    // Red if a chiCost() / cooldownTicks() changes (exact amounts), the cooldown is shared across the family
    // (the wall is refused right after the root), or requiredTier() of the root drops below ADEPT (the Novice
    // cast is accepted).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flameshield")
    public static void costsCooldownsAndTiersArePerVariant(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 4, 1, 2, 0f, 0f);
        BenderState state = adept();
        float chi0 = state.chi().get();
        helper.assertTrue(cast(caster, state, ROOT, 0f), "an Adept must be able to cast the shield");
        helper.assertTrue(Math.abs((chi0 - state.chi().get()) - 10f) < 0.001f,
                "a tapped shield must cost exactly 10 chi, cost " + (chi0 - state.chi().get()));
        float chi1 = state.chi().get();
        helper.assertFalse(cast(caster, state, ROOT, 0f), "an immediate second shield must hit the cooldown");
        helper.assertTrue(state.chi().get() == chi1, "a refused cast must not spend chi");
        helper.assertTrue(castWall(caster, state), "the wall has its own cooldown and must still be castable");
        helper.assertTrue(Math.abs((chi1 - state.chi().get()) - 12f) < 0.001f,
                "the wall must cost exactly 12 chi, cost " + (chi1 - state.chi().get()));
        shieldsOf(helper, caster).forEach(s -> s.discard());

        ServerPlayer novice = spawnCaster(helper, 12, 1, 2, 0f, 0f);
        BenderState noviceState = freshFireState(MasteryTier.NOVICE, ROOT);
        float noviceChi = noviceState.chi().get();
        for (String id : new String[] {ROOT, WALL, SPHERE}) {
            helper.assertFalse(cast(novice, noviceState, id, 0f), "a Novice must be refused " + id);
        }
        helper.assertTrue(noviceState.chi().get() == noviceChi, "refused casts must not spend chi");
        helper.assertTrue(shieldsOf(helper, novice).isEmpty(), "refused casts must not spawn anything");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // A shield survives save and load as the same shield (own entity type, same shape / damage / ramp /
    // facing / life / owner / ability); a save with no damage or an unknown shape reads back unconfigured
    // (it then ends itself on its first tick).
    // Red if FireEntities.FLAME_SHIELD_CONSTRUCT is not the type spawned, or a key is lost in
    // FlameShieldConstruct's save/load.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "flameshield")
    public static void shieldSurvivesSaveAndLoad(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        Vec3 at = helper.absoluteVec(new Vec3(8.5, 1.0, 6.5));
        ResourceLocation wallId = new ResourceLocation(WALL);
        FlameShieldConstruct original = FlameShieldConstruct.spawnShield(caster, wallId,
                FlameShieldConstruct.Mode.WALL, at, 77, 4.25f, VfxRamp.BLUE_FIRE, 0.6, 0.8);

        CompoundTag tag = original.saveWithoutId(new CompoundTag());
        FlameShieldConstruct copy = FireEntities.FLAME_SHIELD_CONSTRUCT.get().create(helper.getLevel());
        helper.assertTrue(copy != null, "setup: a shield must be creatable");
        copy.load(tag);
        helper.assertTrue(copy.mode() == FlameShieldConstruct.Mode.WALL, "the shape must survive NBT, got " + copy.mode());
        helper.assertTrue(copy.damage() == 4.25f, "the damage must survive NBT, got " + copy.damage());
        helper.assertTrue(copy.ramp() == VfxRamp.BLUE_FIRE, "the ramp must survive NBT, got " + copy.ramp());
        helper.assertTrue(Math.abs(copy.normalX() - 0.6) < 1e-9 && Math.abs(copy.normalZ() - 0.8) < 1e-9,
                "the wall's facing must survive NBT, got (" + copy.normalX() + ", " + copy.normalZ() + ")");
        helper.assertTrue(copy.lifeTicks() == 77, "the remaining life must survive NBT");
        helper.assertTrue(caster.getUUID().equals(copy.ownerId()), "the owner must survive NBT");
        helper.assertTrue(wallId.equals(copy.abilityId()), "the ability id must survive NBT");

        CompoundTag noDamage = original.saveWithoutId(new CompoundTag());
        noDamage.remove("Damage");
        FlameShieldConstruct broken = FireEntities.FLAME_SHIELD_CONSTRUCT.get().create(helper.getLevel());
        broken.load(noDamage);
        helper.assertTrue(broken.damage() < 0f, "a save without its damage must read back unconfigured");

        CompoundTag badShape = original.saveWithoutId(new CompoundTag());
        badShape.putString("Mode", "TORUS");
        FlameShieldConstruct odd = FireEntities.FLAME_SHIELD_CONSTRUCT.get().create(helper.getLevel());
        odd.load(badShape);
        helper.assertTrue(odd.damage() < 0f, "an unknown shape must read back unconfigured, never as a default shape");
        original.discard();
        helper.succeed();
    }
}
