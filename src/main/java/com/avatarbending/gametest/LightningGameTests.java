package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.fire.LightningCurve;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.core.fire.LightningRedirectHandler;
import com.avatarbending.entity.fire.LightningBoltConstruct;
import com.avatarbending.network.AnimationSync;
import com.avatarbending.registry.FireEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.AbilityGameTestSupport.cast;
import static com.avatarbending.gametest.AbilityGameTestSupport.freshFireState;
import static com.avatarbending.gametest.AbilityGameTestSupport.newNetworkedServerPlayer;
import static com.avatarbending.gametest.AbilityGameTestSupport.spawnCaster;
import static com.avatarbending.gametest.ProjectileGameTestSupport.AttackLog;
import static com.avatarbending.gametest.ProjectileGameTestSupport.anyFireInTestArea;
import static com.avatarbending.gametest.ProjectileGameTestSupport.logAttacksOn;
import static com.avatarbending.gametest.ProjectileGameTestSupport.projectilesOf;

/**
 * Plan 1D Task 16: Lightning (Fire spec ability 13, Master tier). L = the travelling bolt
 * ({@code Lightning}, a {@code LightningBoltConstruct}), R = the redirection stance
 * ({@code LightningRedirect} + {@code LightningRedirectHandler}). Every cast goes through the real
 * {@code AbilityCaster} ({@link AbilityGameTestSupport#cast}); casters are Master tier with the
 * Lightning family learned and equipped, and the stance is cast by its own id exactly as the
 * modifier key would send it.
 *
 * <p>Geometry: caster at relative (2,1,2) looking +Z (yaw 0), eye at (2.5, 2.62, 2.5). Targets are
 * husks (1.95 tall, 0.6 wide, no daylight burning) standing on the stone floor, so a level look from
 * the eye height passes through their boxes. A strike by a vanilla bolt is simulated through
 * Forge's own {@code ForgeEventFactory.onEntityStruckByLightning} (what {@code LightningBolt.tick} calls
 * for each entity in reach BEFORE it calls {@code Entity.thunderHit}), with a real {@code LightningBolt}
 * that is deliberately never added to the level (a detached test player cannot take damage during the
 * spawn-protection ticks, and the event is the production decision point anyway). The one path that
 * needs a real in-level body, "a cast bolt flies into a bender in the stance", has its own tests
 * ({@link #aBoltFlyingIntoABenderInTheStanceIsTurnedAwayWhileTheSameBoltHurtsAnUnprotectedPlayer}). WRITTEN, NOT RUN (the controller runs GameTests once per merged
 * batch); each test names the production line that turns it red.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class LightningGameTests {

    private static final String BOLT = "avatarbending:lightning";
    private static final String REDIRECT = "avatarbending:lightning_redirect";
    private static final ResourceLocation BOLT_ID = new ResourceLocation(BOLT);

    private LightningGameTests() {}

    private static BenderState master() {
        return freshFireState(MasteryTier.MASTER, BOLT);
    }

    private static LivingEntity husk(GameTestHelper helper, int x, int z) {
        return helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(x, 1, z));
    }

    private static List<LightningBoltConstruct> boltsOf(GameTestHelper helper, ServerPlayer owner) {
        // Level-wide by owner UUID: the shared projectilesOf box is too short for a bolt flying 32+ blocks up.
        List<LightningBoltConstruct> out = new ArrayList<>();
        helper.getLevel().getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(LightningBoltConstruct.class),
                b -> owner.getUUID().equals(b.ownerId())).forEach(out::add);
        return out;
    }

    private static LightningBolt vanillaBolt(GameTestHelper helper) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(helper.getLevel());
        bolt.moveTo(helper.absolutePos(new BlockPos(2, 1, 2)).getX() + 0.5, helper.absolutePos(new BlockPos(2, 1, 2)).getY(),
                helper.absolutePos(new BlockPos(2, 1, 2)).getZ() + 0.5);
        return bolt;
    }

    /** What LightningBolt.tick asks (through Forge) before it calls Entity.thunderHit: whether the strike is cancelled. */
    private static boolean struck(ServerPlayer player, LightningBolt bolt) {
        return ForgeEventFactory.onEntityStruckByLightning(player, bolt);
    }

    private static boolean noVanillaBoltInTestArea(GameTestHelper helper) {
        AABB area = new AABB(helper.absolutePos(BlockPos.ZERO), helper.absolutePos(new BlockPos(16, 8, 12))).inflate(2.0);
        return helper.getLevel().getEntitiesOfClass(LightningBolt.class, area).isEmpty();
    }

    // ------------------------------------------------------------------
    // L: the bolt really travels, then hurts what it meets with fire-bending damage naming the
    // caster (direct entity = the bolt), sets the target alight (the hit landed), spawns NO vanilla
    // LightningBolt (it would scrape copper / power rods past FireWorldEdit), and the cast emits
    // exactly one cast-time effect (it carries the release clip).
    // Red if: Lightning.execute stops launching (timeout), the bolt hurts in the tick of the cast
    // (the "not instant" check), FireDamage.source is replaced by another damage type or a null
    // causing entity (the source assertions), the ignition is dropped (isOnFire), a vanilla
    // LightningBolt is spawned (the entity scan), or ctx.vfx().play is dropped (emission count).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "lightning")
    public static void theBoltTravelsThenHurtsAndIgnitesWithFireBendingDamageNamingTheCaster(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = husk(helper, 2, 7);
        float start = target.getHealth();
        AttackLog log = logAttacksOn(target);
        int emissionsBefore = AnimationSync.vfxEmissions(caster);
        try {
            helper.assertTrue(cast(caster, master(), BOLT, 0f), "setup: the cast must be accepted");
            helper.assertTrue(boltsOf(helper, caster).size() == 1, "the cast must spawn exactly one bolt");
            helper.assertTrue(target.getHealth() == start, "the bolt must not hurt anyone in the tick it is cast: it travels");
            helper.assertTrue(AnimationSync.vfxEmissions(caster) == emissionsBefore + 1,
                    "the cast must emit exactly one cast-time effect (it carries the release clip)");
        } catch (RuntimeException | Error e) {
            log.close();
            throw e;
        }
        helper.runAfterDelay(8, () -> {
            try {
                helper.assertTrue(target.getHealth() < start, "the bolt must have hurt the husk by tick 8");
                helper.assertTrue(target.isOnFire(), "a landed hit must set the target alight");
                helper.assertTrue(!log.sources.isEmpty(), "the husk must have been attacked");
                DamageSource source = log.sources.get(0);
                helper.assertTrue(source.is(FireDamage.FIRE_BENDING), "must be avatarbending:fire_bending, got " + source.type().msgId());
                helper.assertTrue(source.is(DamageTypeTags.IS_FIRE), "must be in minecraft:is_fire");
                helper.assertTrue(source.getEntity() == caster, "the causing entity must be the bender");
                helper.assertTrue(source.getDirectEntity() instanceof LightningBoltConstruct, "the direct entity must be the bolt");
                helper.assertTrue(boltsOf(helper, caster).isEmpty(), "the bolt must be gone after its hit");
                helper.assertTrue(noVanillaBoltInTestArea(helper), "no vanilla LightningBolt may ever be spawned");
            } finally {
                log.close();
            }
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // L: charge scales the damage: a full charge hits a 100 HP golem much harder than a tap, side by
    // side in the same test (same sun and form scaling).
    // Red if Lightning.execute stops reading ctx.charge (both cast as taps), LightningCurve.damage
    // goes flat, or usesCharge() is false (AbilityCaster then passes charge 0).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "lightning")
    public static void aFullChargeHitsMuchHarderThanATap(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer tapCaster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        ServerPlayer fullCaster = spawnCaster(helper, 10, 1, 2, 0f, 0f);
        LivingEntity tapTarget = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(2, 1, 6));
        LivingEntity fullTarget = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(10, 1, 6));
        float tapStart = tapTarget.getHealth(), fullStart = fullTarget.getHealth();

        helper.assertTrue(cast(tapCaster, master(), BOLT, 0f), "setup: the tap must be accepted");
        helper.assertTrue(cast(fullCaster, master(), BOLT, 1f), "setup: the full charge must be accepted");

        helper.runAfterDelay(8, () -> {
            float tapLost = tapStart - tapTarget.getHealth();
            float fullLost = fullStart - fullTarget.getHealth();
            helper.assertTrue(tapLost > 0f, "the tap must hurt the golem");
            helper.assertTrue(fullLost > tapLost * 1.5f,
                    "a full charge must hit much harder than a tap: tap " + tapLost + ", full " + fullLost);
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // L: chi, cooldown, tier. A tap costs 30; a full charge is billed 2x (usesCharge); an immediate
    // repeat hits the cooldown without spending; an Adept cannot cast a Master ability at all.
    // Red if chiCost() changes (exact amounts), usesCharge() is false (full charge costs 30),
    // cooldownTicks() becomes 0, or requiredTier() drops (the Adept cast is accepted).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "lightning")
    public static void theBoltSpendsChiBilledForChargeHasACooldownAndNeedsMaster(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        BenderState tap = master();
        float chi0 = tap.chi().get();
        helper.assertTrue(cast(caster, tap, BOLT, 0f), "setup: the tap must be accepted");
        helper.assertTrue(Math.abs((chi0 - tap.chi().get()) - LightningCurve.CHI_COST) < 0.001f,
                "a tap must cost exactly " + LightningCurve.CHI_COST + " chi, cost " + (chi0 - tap.chi().get()));
        float chi1 = tap.chi().get();
        helper.assertFalse(cast(caster, tap, BOLT, 0f), "an immediate second cast must hit the cooldown");
        helper.assertTrue(tap.chi().get() == chi1, "a refused cast must not spend chi");
        helper.assertFalse(tap.cooldowns().isReady(BOLT), "the bolt must be on cooldown");

        ServerPlayer other = spawnCaster(helper, 8, 1, 2, 0f, 0f);
        BenderState full = master();
        float chiF = full.chi().get();
        helper.assertTrue(cast(other, full, BOLT, 1f), "setup: the full charge must be accepted");
        helper.assertTrue(Math.abs((chiF - full.chi().get()) - 2f * LightningCurve.CHI_COST) < 0.001f,
                "a full charge must be billed double (" + 2f * LightningCurve.CHI_COST + "), cost " + (chiF - full.chi().get()));

        ServerPlayer adeptCaster = spawnCaster(helper, 12, 1, 2, 0f, 0f);
        BenderState adept = freshFireState(MasteryTier.ADEPT, BOLT);
        float chiA = adept.chi().get();
        helper.assertFalse(cast(adeptCaster, adept, BOLT, 0f), "Lightning is a Master ability: an Adept cast is refused");
        helper.assertTrue(adept.chi().get() == chiA, "a refused cast must not spend chi");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // L: a wall stops the bolt, spares what is behind it, and lights the block in FRONT of the hit
    // face (the REAL hit face: the bolt flies +Z, a positive axis, the case BlockPos.containing got
    // wrong). The wall is flammable planks so the ignition is visible.
    // Red if: the bolt stops checking blocks (the husk behind the wall is hurt), igniteAt seeds with
    // BlockPos.containing (no fire at (2,2,4): it lands inside the planks), Params.blockBudget is 0,
    // or the hit-face support rule is dropped.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "lightning")
    public static void aWallStopsTheBoltAndItLightsTheBlockInFrontOfTheHitFace(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        for (int y = 1; y <= 3; y++) helper.setBlock(2, y, 5, Blocks.OAK_PLANKS);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity behindWall = husk(helper, 2, 8);
        float start = behindWall.getHealth();

        helper.assertTrue(cast(caster, master(), BOLT, 0f), "setup: the cast must be accepted");

        helper.runAfterDelay(8, () -> {
            helper.assertTrue(boltsOf(helper, caster).isEmpty(), "the bolt must be gone (stopped by the wall)");
            helper.assertTrue(behindWall.getHealth() == start, "a wall must stop the bolt: nothing behind it is hurt");
            helper.assertTrue(helper.getBlockState(new BlockPos(2, 2, 4)).is(Blocks.FIRE),
                    "the block in front of the hit face (2,2,4) must be on fire");
            helper.assertTrue(helper.getBlockState(new BlockPos(2, 2, 5)).is(Blocks.OAK_PLANKS),
                    "the wall itself is not replaced");
            helper.assertTrue(noVanillaBoltInTestArea(helper), "no vanilla LightningBolt may ever be spawned");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // L: no attacker, no damage: a bolt whose caster left (the live reference is flagged removed and
    // the UUID is in no player list) hurts nobody, ignites nothing and still ends.
    // Red if FireProjectileConstruct.hitEntity loses its `owner == null` guard, or
    // LightningBoltConstruct.damageOnce reaches the damage with a null causing entity (the log is
    // non-empty, the husk loses health or burns).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "lightning")
    public static void aBoltOfAnOfflineOwnerHurtsNobodyAndEnds(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = husk(helper, 2, 6);
        float start = target.getHealth();
        AttackLog log = logAttacksOn(target);
        try {
            helper.assertTrue(cast(caster, master(), BOLT, 0f), "setup: the cast must be accepted");
            helper.assertTrue(boltsOf(helper, caster).size() == 1, "setup: one bolt must be in flight");
            caster.setRemoved(Entity.RemovalReason.DISCARDED); // the owner leaves
        } catch (RuntimeException | Error e) {
            log.close();
            throw e;
        }
        helper.runAfterDelay(8, () -> {
            try {
                helper.assertTrue(log.sources.isEmpty(),
                        "an offline owner's bolt must not attack anyone, saw " + log.sources.size() + " attack(s)");
                helper.assertTrue(target.getHealth() == start, "the target must be unhurt");
                helper.assertFalse(target.isOnFire(), "and not set alight");
                helper.assertTrue(boltsOf(helper, caster).isEmpty(), "the ownerless bolt must end");
            } finally {
                log.close();
            }
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // L: the bolt flies at its speed for exactly its range, then fizzles. Straight up so nothing can
    // stop it; the height is sampled each tick: no step is longer than the speed, the total climb is
    // the tap range (to within one step of sampling slack), and nothing remains afterwards.
    // Red if Params.speed / range are not taken from LightningCurve in Lightning.execute, the base
    // class jumps instead of stepping, or the bolt outlives its life.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "lightning")
    public static void theBoltFliesAtItsSpeedForItsRangeThenFizzles(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, -90f); // straight up
        List<Double> heights = new ArrayList<>();
        helper.onEachTick(() -> boltsOf(helper, caster).forEach(b -> heights.add(b.getY())));

        helper.assertTrue(cast(caster, master(), BOLT, 0f), "setup: the cast must be accepted");
        double startY = caster.getEyeY() + com.avatarbending.entity.fire.FireProjectileConstruct.MUZZLE_OFFSET;

        helper.runAfterDelay(LightningCurve.lifeTicks(0f) + 4, () -> {
            helper.assertTrue(heights.size() >= 6, "the bolt must be seen across several ticks, sampled " + heights.size());
            double previous = startY, highest = startY;
            for (double y : heights) {
                helper.assertTrue(y - previous <= LightningCurve.SPEED + 1e-6, "no step may exceed the speed: " + (y - previous));
                previous = y;
                highest = Math.max(highest, y);
            }
            // The GameTest world has real terrain overhead (deepslate about 28 blocks above the test floor): a
            // bolt aimed straight up is stopped by it like by any wall, so the expected climb is whichever of
            // the tap range and the distance to the first solid block overhead is smaller.
            var up = helper.getLevel().clip(new net.minecraft.world.level.ClipContext(
                    new net.minecraft.world.phys.Vec3(caster.getX(), startY, caster.getZ()),
                    new net.minecraft.world.phys.Vec3(caster.getX(), startY + LightningCurve.TAP_RANGE, caster.getZ()),
                    net.minecraft.world.level.ClipContext.Block.COLLIDER,
                    net.minecraft.world.level.ClipContext.Fluid.NONE, caster));
            double headroom = up.getType() == net.minecraft.world.phys.HitResult.Type.MISS
                    ? LightningCurve.TAP_RANGE : up.getLocation().y - startY;
            double expectedClimb = Math.min(LightningCurve.TAP_RANGE, headroom);
            helper.assertTrue(highest - startY >= expectedClimb - LightningCurve.SPEED - 1e-6,
                    "the bolt must fly its range (or to the build height), climbed " + (highest - startY));
            helper.assertTrue(highest - startY <= expectedClimb + 1e-6,
                    "and no further than its range, climbed " + (highest - startY));
            helper.assertTrue(boltsOf(helper, caster).isEmpty(), "the spent bolt must be gone");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // The bolt survives save and load as a bolt: same type, owner, ability id, params and its
    // GENERATION (a reloaded redirected bolt must still be unredirectable, or a chunk reload would
    // reopen the ping-pong). A corrupt negative or huge saved generation is clamped.
    // Red if FireEntities.LIGHTNING_BOLT_CONSTRUCT is not the type spawned, "Generation" is lost in
    // addAdditionalSaveData / readAdditionalSaveData (the copy reads 0), or the clamp is removed or
    // changed (the huge value must come back as exactly MAX_SAVED_GENERATION, the negative as 0).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "lightning")
    public static void theBoltSurvivesSaveAndLoadIncludingItsGeneration(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 90f, 0f);
        LightningBoltConstruct original = LightningBoltConstruct.reflect(caster, new ResourceLocation(REDIRECT), 7f, 0);
        helper.assertTrue(original.generation() == 1, "setup: a reflected bolt is generation 1");

        CompoundTag tag = original.saveWithoutId(new CompoundTag());
        LightningBoltConstruct copy = FireEntities.LIGHTNING_BOLT_CONSTRUCT.get().create(helper.getLevel());
        helper.assertTrue(copy != null, "setup: a bolt must be creatable");
        copy.load(tag);
        helper.assertTrue(copy.generation() == 1, "the generation must survive NBT, got " + copy.generation());
        helper.assertTrue(copy.params() != null && copy.params().damage() == 7f, "the params must survive NBT");
        helper.assertTrue(caster.getUUID().equals(copy.ownerId()), "the owner must survive NBT");

        CompoundTag corrupt = tag.copy();
        corrupt.putInt("Generation", -5);
        LightningBoltConstruct negative = FireEntities.LIGHTNING_BOLT_CONSTRUCT.get().create(helper.getLevel());
        negative.load(corrupt);
        helper.assertTrue(negative.generation() == 0, "a negative saved generation must clamp to 0");
        corrupt.putInt("Generation", 1_000_000);
        LightningBoltConstruct huge = FireEntities.LIGHTNING_BOLT_CONSTRUCT.get().create(helper.getLevel());
        huge.load(corrupt);
        helper.assertTrue(huge.generation() == LightningBoltConstruct.MAX_SAVED_GENERATION,
                "a huge saved generation must clamp to exactly " + LightningBoltConstruct.MAX_SAVED_GENERATION + ", got " + huge.generation());
        original.discard();
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // R: a vanilla bolt that would strike a bender in the stance is CANCELLED (LightningBolt.tick then never
    // calls Entity.thunderHit, so no damage and no fire), and ONE new bolt leaves the bender along their look
    // and hurts what is there, with fire-bending damage naming the bender. The same bolt striking on
    // the next ticks is cancelled too but reflected only once (vanilla strikes the same entity on
    // consecutive ticks). The stance's cast emits exactly one effect (it carries the clip), and its
    // sustained effect is running.
    // Red if: LightningRedirectHandler.onStruck stops cancelling (the first assertion), redirect()
    // does not call LightningBoltConstruct.reflect (no bolt), reflect aims anywhere but the look
    // (the husk is unhurt), the ledger loses its repeat memory (two bolts), the stance's effect is not
    // started (effectRunning), or ctx.vfx().play is dropped in LightningRedirect (emission count).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "lightning")
    public static void aStanceCancelsAVanillaBoltAndSendsOneBackWhereTheBenderLooks(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = husk(helper, 2, 7);
        float start = target.getHealth();
        AttackLog log = logAttacksOn(target);
        int emissionsBefore = AnimationSync.vfxEmissions(bender);
        try {
            helper.assertTrue(cast(bender, master(), REDIRECT, 0f), "setup: the stance must be accepted");
            helper.assertTrue(AnimationSync.vfxEmissions(bender) == emissionsBefore + 1,
                    "the stance must emit exactly one cast-time effect (it carries the release clip)");
            helper.assertTrue(LightningRedirectHandler.isActive(bender), "the stance must be active");
            helper.assertTrue(LightningRedirectHandler.effectRunning(bender), "the stance's sustained effect must be running");

            LightningBolt vanilla = vanillaBolt(helper);
            helper.assertTrue(struck(bender, vanilla), "a vanilla strike on a bender in the stance must be cancelled");
            helper.assertTrue(boltsOf(helper, bender).isEmpty(), "the charge is held in the body: nothing leaves at the catch");
            helper.assertTrue(struck(bender, vanilla), "the same bolt's next strike is cancelled too");
            helper.assertTrue(boltsOf(helper, bender).isEmpty(), "and still nothing has left");
        } catch (RuntimeException | Error e) {
            log.close();
            throw e;
        }
        // The bolt flies 4 blocks a tick into the husk and is gone the tick after it leaves, so the timing is read
        // off the husk: unhurt just before the delay ends, hurt just after it.
        helper.runAfterDelay(LightningCurve.REDIRECT_DELAY_TICKS - 3, () -> helper.assertTrue(
                target.getHealth() == start && log.sources.isEmpty(), "before the delay ends the out-bolt has not hit anything"));
        helper.runAfterDelay(LightningCurve.REDIRECT_DELAY_TICKS + 3, () -> helper.assertTrue(
                !log.sources.isEmpty(), "the out-bolt has left and hit within a few ticks of the delay's end"));
        helper.runAfterDelay(LightningCurve.REDIRECT_DELAY_TICKS + 8, () -> {
            try {
                helper.assertTrue(target.getHealth() < start, "the return bolt must hurt what the bender is looking at");
                helper.assertTrue(!log.sources.isEmpty(), "the husk must have been attacked");
                DamageSource source = log.sources.get(0);
                helper.assertTrue(source.is(FireDamage.FIRE_BENDING), "fire-bending damage, got " + source.type().msgId());
                helper.assertTrue(source.getEntity() == bender, "the causing entity must be the redirecting bender");
                helper.assertTrue(noVanillaBoltInTestArea(helper), "no vanilla LightningBolt is spawned by the redirect");
            } finally {
                log.close();
            }
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // R: control and expiry. With no stance a vanilla strike is NOT cancelled and sends nothing;
    // with the stance up it is; once the stance has run out (STANCE_TICKS + 2) it is not again.
    // Red if the handler cancels unconditionally (the control assertion), or the ledger's expiry test
    // is lost / the stance never ends (the last assertion).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "lightning")
    public static void withoutAStanceOrAfterItRanOutAVanillaStrikeIsNotCancelled(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        helper.assertFalse(struck(bender, vanillaBolt(helper)), "control: with no stance the strike must not be cancelled");
        helper.assertTrue(boltsOf(helper, bender).isEmpty(), "control: and nothing is sent back");

        helper.assertTrue(cast(bender, master(), REDIRECT, 0f), "setup: the stance must be accepted");
        helper.assertTrue(struck(bender, vanillaBolt(helper)), "with the stance up the strike is cancelled");

        helper.runAfterDelay(LightningCurve.STANCE_TICKS + 2, () -> {
            helper.assertFalse(LightningRedirectHandler.isActive(bender), "the stance must have run out");
            helper.assertFalse(struck(bender, vanillaBolt(helper)), "after the stance a strike is not cancelled");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // R: bounded absorbs. A stance turns away STANCE_ABSORBS distinct bolts and sends that many
    // back; the next one lands, and the stance is spent (its effect stops).
    // Red if the ledger stops counting absorbs (the third strike is cancelled, three bolts exist) or
    // the spent stance's effect is left running.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "lightning")
    public static void aStanceAbsorbsOnlyItsNumberOfBoltsThenTheNextOneLands(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        helper.assertTrue(cast(bender, master(), REDIRECT, 0f), "setup: the stance must be accepted");
        for (int i = 0; i < LightningCurve.STANCE_ABSORBS; i++) {
            helper.assertTrue(struck(bender, vanillaBolt(helper)), "strike " + (i + 1) + " must be cancelled");
        }
        helper.assertTrue(boltsOf(helper, bender).isEmpty(), "the out-bolts are still held in the body");
        helper.assertFalse(LightningRedirectHandler.effectRunning(bender), "a spent stance's glow must end at once");
        helper.assertFalse(struck(bender, vanillaBolt(helper)), "the strike after the last absorb must land");
        helper.runAfterDelay(LightningCurve.REDIRECT_DELAY_TICKS + 2, () -> {
            helper.assertTrue(boltsOf(helper, bender).size() == LightningCurve.STANCE_ABSORBS,
                    "one bolt back per absorbed strike, found " + boltsOf(helper, bender).size());
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // R: the ping-pong BOUND, driven through LightningBoltConstruct.interceptedBy (the decision, called
    // directly): this mod's own bolt is redirectable once. Attacker A's bolt on a bender in the stance is
    // turned away and one generation-1 bolt leaves the defender; that bolt, meeting ANOTHER redirecting
    // bender, is NOT redirected (no ping-pong): no third bolt appears. A non-player target is never
    // intercepted.
    // Red if: interceptedBy stops asking the handler (the first assertion), reflect does not raise the
    // generation (the second bender then gets a bolt) or the ledger's redirectable() test is removed.
    // It does NOT cover damageOnce: nothing here flies a bolt into a body. The test that turns red when
    // LightningBoltConstruct.damageOnce stops refusing an intercepted hit is
    // aBoltFlyingIntoABenderInTheStanceIsTurnedAwayWhileTheSameBoltHurtsAnUnprotectedPlayer below.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "lightning")
    public static void aRedirectedBoltIsNotRedirectedAgainSoTwoBendersCannotPingPong(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer attacker = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        ServerPlayer first = spawnCaster(helper, 8, 1, 2, 0f, 0f);
        ServerPlayer second = spawnCaster(helper, 12, 1, 2, 0f, 0f);
        LivingEntity bystander = husk(helper, 5, 8);

        helper.assertTrue(cast(attacker, master(), BOLT, 0f), "setup: the attack bolt must be accepted");
        helper.assertTrue(cast(first, master(), REDIRECT, 0f), "setup: the first stance must be accepted");
        helper.assertTrue(cast(second, master(), REDIRECT, 0f), "setup: the second stance must be accepted");
        LightningBoltConstruct attackBolt = boltsOf(helper, attacker).get(0);

        helper.assertFalse(attackBolt.interceptedBy(bystander), "a mob is never redirected");
        helper.assertTrue(attackBolt.interceptedBy(first), "the first bender's stance must turn the attack bolt away");
        helper.assertTrue(attackBolt.interceptedBy(first), "the same bolt striking again is still turned away...");
        helper.runAfterDelay(LightningCurve.REDIRECT_DELAY_TICKS + 2, () -> {
            List<LightningBoltConstruct> back = boltsOf(helper, first);
            helper.assertTrue(back.size() == 1 && back.get(0).generation() == 1,
                    "one generation-1 bolt must leave the first bender after the delay, found " + back.size());
            helper.assertFalse(back.get(0).interceptedBy(second),
                    "a redirected bolt must NOT be redirected again by a second bender");
            helper.assertTrue(boltsOf(helper, second).isEmpty(), "so the second bender sends nothing back: no ping-pong");
            helper.assertTrue(LightningRedirectHandler.isActive(second), "and the second stance is untouched");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // R: the stance ends on death, logout and dimension change, and stops its sustained effect each
    // time; afterwards a strike is not cancelled. Each real Forge event is POSTED on the Forge bus (the
    // way the server raises it), so the test also covers the handler being registered for it at all.
    // The bender is a networked test player: BenderCapability's own dimension-change listener syncs
    // over the connection.
    // Red if any of LightningRedirectHandler.onDeath / onLogout / onDimensionChange stops ending the
    // stance (isActive stays true), stops stopping the effect (effectRunning stays true), or the class
    // loses its @Mod.EventBusSubscriber (the posted event reaches nobody).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "lightning")
    public static void theStanceEndsOnDeathLogoutAndDimensionChange(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = newNetworkedServerPlayer(helper);
        BlockPos abs = helper.absolutePos(new BlockPos(2, 1, 2));
        bender.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, 0f, 0f);

        helper.assertTrue(cast(bender, master(), REDIRECT, 0f), "setup: the stance must be accepted");
        helper.assertTrue(LightningRedirectHandler.isActive(bender) && LightningRedirectHandler.effectRunning(bender), "setup: running");
        MinecraftForge.EVENT_BUS.post(new LivingDeathEvent(bender, bender.damageSources().generic()));
        helper.assertFalse(LightningRedirectHandler.isActive(bender), "death must end the stance");
        helper.assertFalse(LightningRedirectHandler.effectRunning(bender), "death must stop the effect");
        helper.assertFalse(struck(bender, vanillaBolt(helper)), "and a strike is no longer cancelled");

        helper.assertTrue(cast(bender, master(), REDIRECT, 0f), "setup: a second stance must be accepted");
        helper.assertTrue(LightningRedirectHandler.isActive(bender), "setup: running again");
        MinecraftForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedOutEvent(bender));
        helper.assertFalse(LightningRedirectHandler.isActive(bender), "logout must end the stance");
        helper.assertFalse(LightningRedirectHandler.effectRunning(bender), "logout must stop the effect");

        helper.assertTrue(cast(bender, master(), REDIRECT, 0f), "setup: a third stance must be accepted");
        helper.assertTrue(LightningRedirectHandler.isActive(bender), "setup: running a third time");
        MinecraftForge.EVENT_BUS.post(new PlayerEvent.PlayerChangedDimensionEvent(bender, Level.OVERWORLD, Level.NETHER));
        helper.assertFalse(LightningRedirectHandler.isActive(bender), "a dimension change must end the stance");
        helper.assertFalse(LightningRedirectHandler.effectRunning(bender), "a dimension change must stop the effect");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // R: the stance's own clock. The sustained effect is stopped by the PlayerTickEvent END handler once the
    // stance's time is up (no other path ends it: it is not spent, not dead, not logged out). A tick inside
    // the stance leaves it, and a START-phase tick after expiry does nothing (control: the handler acts on
    // END only). Then the m3 rule through the real handler: a bolt the stance absorbed keeps being swallowed
    // for its later flashes after the stance is retired (cancelled, nothing reflected again), while a bolt
    // it never saw lands.
    // Red if LightningRedirectHandler.onPlayerTick stops retiring an expired stance (effectRunning stays
    // true), retires it too early or in the wrong phase (the control assertions), drops the retired stance's
    // absorbed-bolt memory (the later flash lands: struck() is false), or reflects the repeat again (two bolts).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "lightning")
    public static void thePlayerTickEventRetiresAnExpiredStanceAndItsAbsorbedBoltStillFlashesHarmlessly(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        helper.assertTrue(cast(bender, master(), REDIRECT, 0f), "setup: the stance must be accepted");
        LightningBolt flashing = vanillaBolt(helper);
        helper.assertTrue(struck(bender, flashing), "setup: the first flash is absorbed");
        helper.assertTrue(boltsOf(helper, bender).isEmpty(), "setup: the bolt leaves after the delay");
        Set<UUID> sentBackIds = new HashSet<>();
        helper.onEachTick(() -> boltsOf(helper, bender).forEach(bolt -> sentBackIds.add(bolt.getUUID())));

        MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, bender));
        helper.assertTrue(LightningRedirectHandler.effectRunning(bender), "a tick inside the stance must not stop its effect");

        helper.runAfterDelay(LightningCurve.STANCE_TICKS + 1, () -> {
            MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.START, bender));
            helper.assertTrue(LightningRedirectHandler.effectRunning(bender), "control: a START-phase tick does not retire the stance");
            MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, bender));
            helper.assertFalse(LightningRedirectHandler.effectRunning(bender),
                    "the END tick after STANCE_TICKS must stop the stance's effect");
            helper.assertFalse(LightningRedirectHandler.isActive(bender), "and the stance is over");

            int sentBack = boltsOf(helper, bender).size();
            helper.assertTrue(sentBackIds.size() == 1, "the one absorbed bolt sent exactly one back, found " + sentBackIds.size());
            helper.assertTrue(struck(bender, flashing), "the absorbed bolt's late flash is still cancelled");
            helper.assertTrue(boltsOf(helper, bender).size() == sentBack, "and it is not reflected a second time");
            helper.assertFalse(struck(bender, vanillaBolt(helper)), "a bolt the stance never absorbed lands");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // R: the PRODUCTION path "a cast bolt flies into a bender in the redirection stance", with real in-level
    // bodies (spawned with ServerLevel.addNewPlayer, the pattern of FireBreathingGameTests; their 60-tick
    // spawn invulnerability is zeroed through the private field so that a hit WOULD land). Two lanes side by side:
    //   * bender B stands in the stance 5 blocks from caster A1 (looking straight up so the bolt B sends back
    //     stays in the air and can be counted): A1's bolt must be turned away: B's health unchanged, not alight,
    //     no attack even reaches B, and exactly ONE generation-1 bolt owned by B ever exists;
    //   * CONTROL: player C, the same distance from caster A2, has NO stance: the same bolt must attack C
    //     (the attack log records it), hurt and ignite C, and C sends nothing back - proving the sweep does reach
    //     a player body and that lane 1's silence is the stance, not a miss.
    // Red if: LightningBoltConstruct.damageOnce stops refusing an intercepted hit (B is attacked, hurt and set
    // alight: the first three assertions), interceptedBy stops asking the handler (same), reflect sends no bolt
    // or the repeat memory is lost (not exactly one bolt), or the sweep stops reaching players (the control lane).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "lightning")
    public static void aBoltFlyingIntoABenderInTheStanceIsTurnedAwayWhileTheSameBoltHurtsAnUnprotectedPlayer(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        var server = helper.getLevel().getServer();
        boolean pvpBefore = server.isPvpAllowed();
        List<ServerPlayer> spawned = new ArrayList<>();
        Runnable cleanup = () -> {
            server.setPvpAllowed(pvpBefore);
            spawned.forEach(p -> {
                if (!p.isRemoved()) helper.getLevel().removePlayerImmediately(p, Entity.RemovalReason.DISCARDED);
            });
        };
        ServerPlayer a1 = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        ServerPlayer a2 = spawnCaster(helper, 10, 1, 2, 0f, 0f);
        Map<UUID, Integer> benderBolts = new LinkedHashMap<>(); // every bolt B ever owned -> its generation
        Map<UUID, Integer> controlBolts = new LinkedHashMap<>();
        ServerPlayer bender;
        ServerPlayer control;
        AttackLog benderLog;
        AttackLog controlLog;
        float benderStart;
        float controlStart;
        try {
            server.setPvpAllowed(true);
            bender = inLevelPlayer(helper, spawned, 2, 7, 0f, -90f);
            control = inLevelPlayer(helper, spawned, 10, 7, 0f, 0f);
            helper.assertTrue(a1.canHarmPlayer(bender) && a2.canHarmPlayer(control), "setup: with PvP on the casters may harm players");
            benderStart = bender.getHealth();
            controlStart = control.getHealth();
            benderLog = logAttacksOn(bender);
            controlLog = logAttacksOn(control);
        } catch (RuntimeException | Error e) {
            cleanup.run();
            throw e;
        }
        final ServerPlayer fBender = bender;
        final ServerPlayer fControl = control;
        final AttackLog fBenderLog = benderLog;
        final AttackLog fControlLog = controlLog;
        final float fBenderStart = benderStart;
        final float fControlStart = controlStart;
        try {
            helper.onEachTick(() -> {
                boltsOf(helper, fBender).forEach(b -> benderBolts.put(b.getUUID(), b.generation()));
                boltsOf(helper, fControl).forEach(b -> controlBolts.put(b.getUUID(), b.generation()));
            });
            helper.assertTrue(cast(fBender, master(), REDIRECT, 0f), "setup: the stance must be accepted");
            helper.assertTrue(LightningRedirectHandler.isActive(fBender), "setup: the stance must be active");
            helper.assertTrue(cast(a1, master(), BOLT, 0f), "setup: the bolt at the bender must be accepted");
            helper.assertTrue(cast(a2, master(), BOLT, 0f), "setup: the bolt at the control must be accepted");
        } catch (RuntimeException | Error e) {
            fBenderLog.close();
            fControlLog.close();
            cleanup.run();
            throw e;
        }
        helper.runAfterDelay(LightningCurve.REDIRECT_DELAY_TICKS + 8, () -> {
            try {
                helper.assertTrue(fBenderLog.sources.isEmpty(),
                        "no attack may even reach a bender in the stance, saw " + fBenderLog.sources.size());
                helper.assertTrue(fBender.getHealth() == fBenderStart, "the bender in the stance must be unhurt, health " + fBender.getHealth());
                helper.assertFalse(fBender.isOnFire(), "and not set alight");
                helper.assertTrue(benderBolts.size() == 1 && benderBolts.values().iterator().next() == 1,
                        "exactly one generation-1 bolt owned by the bender must have existed, saw " + benderBolts.values());
                helper.assertTrue(boltsOf(helper, a1).isEmpty(), "the attack bolt must be gone");
                helper.assertTrue(LightningRedirectHandler.isActive(fBender), "one absorb used, the stance still stands");

                helper.assertFalse(fControlLog.sources.isEmpty(), "control: the same bolt must attack a player with no stance");
                helper.assertTrue(fControl.getHealth() < fControlStart, "control: and hurt them, health " + fControl.getHealth());
                helper.assertTrue(fControl.isOnFire(), "control: and set them alight (the hit landed)");
                helper.assertTrue(controlBolts.isEmpty(), "control: with no stance nothing is sent back");
                helper.assertTrue(fControlLog.sources.get(0).getEntity() == a2, "control: the causing entity is the caster");
            } finally {
                fBenderLog.close();
                fControlLog.close();
                cleanup.run();
            }
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // R: the wrist grab (Iroh vs Azula). A caster 2 blocks from a bender in the stance fires a bolt straight at
    // them: the bender seizes the wrist and the bolt leaves 60 degrees upward, so it never attacks the bender and
    // no bolt is sent back (it is a melee counter, not an absorb); the grab is used up (once per stance). The control
    // lane: the same bolt at a player with NO stance, standing just as close, flies level and hurts them.
    // Red if LightningBoltConstruct.strike stops asking LightningRedirectHandler.wristGrab (the bolt is level, the
    // bender is attacked), the reach/aim test rejects a point-blank bolt, the direction is not raised, or the
    // grab also consumes an absorb (a bolt is sent back).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "lightning")
    public static void aStanceUserSeizesANearbyCastersWristSoTheBoltGoesUpAndMissesThem(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        var server = helper.getLevel().getServer();
        boolean pvpBefore = server.isPvpAllowed();
        List<ServerPlayer> spawned = new ArrayList<>();
        Runnable cleanup = () -> {
            server.setPvpAllowed(pvpBefore);
            spawned.forEach(p -> {
                if (!p.isRemoved()) helper.getLevel().removePlayerImmediately(p, Entity.RemovalReason.DISCARDED);
            });
        };
        ServerPlayer casterA = spawnCaster(helper, 2, 1, 4, 0f, 0f);   // 2 blocks from the bender, aimed at them
        ServerPlayer casterB = spawnCaster(helper, 10, 1, 4, 0f, 0f);  // the control pair
        ServerPlayer bender;
        ServerPlayer control;
        AttackLog benderLog;
        AttackLog controlLog;
        try {
            server.setPvpAllowed(true);
            bender = inLevelPlayer(helper, spawned, 2, 6, 180f, 0f);
            control = inLevelPlayer(helper, spawned, 10, 6, 180f, 0f);
            benderLog = logAttacksOn(bender);
            controlLog = logAttacksOn(control);
        } catch (RuntimeException | Error e) {
            cleanup.run();
            throw e;
        }
        final ServerPlayer fBender = bender, fControl = control;
        final AttackLog fBenderLog = benderLog, fControlLog = controlLog;
        final double[] boltY = {Double.NaN, Double.NaN};
        try {
            helper.onEachTick(() -> {
                boltsOf(helper, casterA).forEach(b -> { if (Double.isNaN(boltY[0]) && b.params() != null) boltY[0] = b.params().direction().y; });
                boltsOf(helper, casterB).forEach(b -> { if (Double.isNaN(boltY[1]) && b.params() != null) boltY[1] = b.params().direction().y; });
            });
            helper.assertTrue(cast(fBender, master(), REDIRECT, 0f), "setup: the stance must be accepted");
            helper.assertTrue(cast(casterA, master(), BOLT, 0f), "setup: the bolt at the bender must be accepted");
            helper.assertTrue(cast(casterB, master(), BOLT, 0f), "setup: the bolt at the control must be accepted");
        } catch (RuntimeException | Error e) {
            fBenderLog.close();
            fControlLog.close();
            cleanup.run();
            throw e;
        }
        helper.runAfterDelay(LightningCurve.REDIRECT_DELAY_TICKS + 8, () -> {
            try {
                helper.assertTrue(LightningRedirectHandler.grabUsed(fBender), "the stance user must have grabbed the wrist");
                helper.assertTrue(boltY[0] > 0.8, "the grabbed caster's bolt must leave steeply upward, y was " + boltY[0]);
                helper.assertTrue(fBenderLog.sources.isEmpty(), "the bolt must never attack the stance user, saw " + fBenderLog.sources.size());
                helper.assertTrue(fBender.getHealth() == fBender.getMaxHealth(), "the stance user must be unhurt");
                helper.assertFalse(fBender.isOnFire(), "and not set alight");
                helper.assertTrue(boltsOf(helper, fBender).isEmpty(), "a grab sends no bolt back: it is not an absorb");
                helper.assertTrue(LightningRedirectHandler.isActive(fBender), "the stance still stands");

                helper.assertTrue(Math.abs(boltY[1]) < 0.2, "control: the bolt at an unprotected player flies level, y was " + boltY[1]);
                helper.assertFalse(fControlLog.sources.isEmpty(), "control: the same bolt attacks a player with no stance");
                helper.assertTrue(fControl.getHealth() < fControl.getMaxHealth(), "control: and hurts them");
            } finally {
                fBenderLog.close();
                fControlLog.close();
                cleanup.run();
            }
            helper.succeed();
        });
    }

    // A grabbed bolt passes the stance user by: the caster stood within 3 blocks, so the bolt's first steps pass the
    // bender's hit box. Without the exemption the normal redirect path catches it (ABSORBED_NEW), queues a release and
    // 14 ticks later returns a bolt that blasts the hurler (seen in the tap_grab take). Red if the grabbed bolt can
    // still be caught: a release is queued, or the caster/hurler is damaged within 30 ticks.
    @GameTest(template = "empty", batch = "lightning")
    public static void aGrabbedBoltIsNeverCaughtAndReturnedToTheCaster(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        var server = helper.getLevel().getServer();
        boolean pvpBefore = server.isPvpAllowed();
        List<ServerPlayer> spawned = new ArrayList<>();
        Runnable cleanup = () -> {
            server.setPvpAllowed(pvpBefore);
            spawned.forEach(p -> {
                if (!p.isRemoved()) helper.getLevel().removePlayerImmediately(p, Entity.RemovalReason.DISCARDED);
            });
        };
        ServerPlayer caster = spawnCaster(helper, 2, 1, 4, 0f, 0f);
        ServerPlayer bender;
        AttackLog casterLog;
        try {
            server.setPvpAllowed(true);
            bender = inLevelPlayer(helper, spawned, 2, 6, 180f, 0f);
            casterLog = logAttacksOn(caster);
        } catch (RuntimeException | Error e) {
            cleanup.run();
            throw e;
        }
        final ServerPlayer fBender = bender;
        final AttackLog fLog = casterLog;
        final int[] queued = {0};
        try {
            helper.onEachTick(() -> queued[0] = Math.max(queued[0], LightningRedirectHandler.pendingReleases(fBender)));
            helper.assertTrue(cast(fBender, master(), REDIRECT, 0f), "setup: the stance must be accepted");
            helper.assertTrue(cast(caster, master(), BOLT, 0f), "setup: the bolt must be accepted");
        } catch (RuntimeException | Error e) {
            fLog.close();
            cleanup.run();
            throw e;
        }
        helper.runAfterDelay(30, () -> {
            try {
                helper.assertTrue(LightningRedirectHandler.grabUsed(fBender), "the stance user must have grabbed the wrist");
                helper.assertTrue(queued[0] == 0, "no release may be queued for the stance user, saw " + queued[0]);
                helper.assertTrue(fLog.sources.isEmpty(), "nothing may attack the caster, saw " + fLog.sources.size());
                helper.assertTrue(caster.getHealth() == caster.getMaxHealth(), "the caster must be unhurt");
            } finally {
                fLog.close();
                cleanup.run();
            }
            helper.succeed();
        });
    }

    /** A real (networked, channel-less) survival player added to the level, whose spawn invulnerability is already spent. */
    private static ServerPlayer inLevelPlayer(GameTestHelper helper, List<ServerPlayer> spawned, int x, int z, float yaw, float pitch) {
        ServerPlayer player = newNetworkedServerPlayer(helper);
        BlockPos abs = helper.absolutePos(new BlockPos(x, 1, z));
        player.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, yaw, pitch);
        helper.getLevel().addNewPlayer(player);
        spawned.add(player);
        // ServerPlayer.spawnInvulnerableTime (SRG f_8921_) starts at 60 and counts down as the player ticks: a bolt
        // that lands inside it would be refused for the wrong reason.
        ObfuscationReflectionHelper.setPrivateValue(ServerPlayer.class, player, 0, "f_8921_");
        return player;
    }

    // ------------------------------------------------------------------
    // R: chi, cooldown and tier of the stance. 12 chi, ignores charge (a full charge is NOT billed
    // double), an immediate repeat hits the cooldown (which is longer than the stance), and an Adept
    // cannot take it. (That the cooldown outlasts the stance is pinned by LightningCurveTest: a
    // detached test player is never ticked, so its cooldowns would not run here.)
    // Red if chiCost() changes, usesCharge() is true on the variant, cooldownTicks() drops below
    // twice the stance, or requiredTier() drops.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "lightning")
    public static void theStanceSpendsItsChiIgnoresChargeAndHasALongCooldown(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        BenderState state = master();
        float chi0 = state.chi().get();
        helper.assertTrue(cast(bender, state, REDIRECT, 1f), "setup: the stance must be accepted (even with a held charge)");
        helper.assertTrue(Math.abs((chi0 - state.chi().get()) - LightningCurve.REDIRECT_CHI_COST) < 0.001f,
                "the stance must cost exactly " + LightningCurve.REDIRECT_CHI_COST + " whatever the charge, cost " + (chi0 - state.chi().get()));
        helper.assertFalse(cast(bender, state, REDIRECT, 0f), "an immediate second stance must hit the cooldown");
        helper.assertTrue(!state.cooldowns().isReady(REDIRECT), "the stance must be on cooldown");

        ServerPlayer adeptCaster = spawnCaster(helper, 8, 1, 2, 0f, 0f);
        BenderState adept = freshFireState(MasteryTier.ADEPT, BOLT);
        helper.assertFalse(cast(adeptCaster, adept, REDIRECT, 0f), "the stance is a Master ability: an Adept cast is refused");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Fire world rules: a bolt that lands on open stone starts no fires and the whole area is clean
    // of fire when it only hits a mob on bare stone (the mob burns, the world does not).
    // Red if the entity-hit path starts igniting blocks (fire appears on the stone floor).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "lightning")
    public static void aBoltThatHitsAMobStartsNoFireInTheWorld(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = husk(helper, 2, 6);
        float start = target.getHealth();
        helper.assertTrue(cast(caster, master(), BOLT, 0f), "setup: the cast must be accepted");
        helper.runAfterDelay(8, () -> {
            helper.assertTrue(target.getHealth() < start, "setup: the mob must have been hit");
            helper.assertFalse(anyFireInTestArea(helper), "a bolt that hits a mob on bare stone must not place fire");
            helper.succeed();
        });
    }
}
