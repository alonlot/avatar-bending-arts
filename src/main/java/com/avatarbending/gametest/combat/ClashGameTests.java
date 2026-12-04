package com.avatarbending.gametest.combat;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.fire.FlameShield;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.combat.clash.ClashBody;
import com.avatarbending.core.combat.clash.ClashShape;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.entity.fire.FireProjectileConstruct;
import com.avatarbending.entity.fire.FlameShieldConstruct;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.entity.water.WaterProjectileConstruct;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.registry.WaterEntities;
import com.avatarbending.server.combat.clash.ClashRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.AbilityGameTestSupport.cast;
import static com.avatarbending.gametest.AbilityGameTestSupport.freshFireState;
import static com.avatarbending.gametest.AbilityGameTestSupport.spawnCaster;

/**
 * Clashes (fight-feel SPEC 1.5) between real constructs: two casters stand on a stone floor, detached from the
 * level (see {@link com.avatarbending.gametest.AbilityGameTestSupport#spawnCaster}), and their constructs are
 * spawned exactly as the abilities spawn them. The auto-registration, the contact test and the outcome handlers
 * all run through the real server tick. Bodies that are not entities (an air shield, two held streams) go
 * through the public {@link ClashRegistry#register} hook with plain callbacks. Yaw 0 faces +Z, yaw 180 faces -Z.
 * Every test clears its volume first and spawns relative to its own plot.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class ClashGameTests {
    private static final String BATCH = "clash";
    private static final ResourceLocation FIRE_FISTS = new ResourceLocation("avatarbending:fire_fists");
    private static final ResourceLocation WATER_BULLET = new ResourceLocation("avatarbending:water_bullet");

    private ClashGameTests() {}

    /** A straight fireball, no damage; {@code power} 1 is strength 1.5, 0 is 0.75 (ratio exactly 2). */
    private static FireProjectileConstruct.Params ball(Vec3 direction, double speed, float power) {
        return new FireProjectileConstruct.Params(direction, speed, 30.0, 0.5f, 0f, 0, 0, 0, VfxRamp.FIRE, power);
    }

    private static FireProjectileConstruct throwBall(ServerPlayer owner, Vec3 direction, double speed, float power) {
        return FireProjectileConstruct.launch(owner, FIRE_FISTS, ball(direction, speed, power), 40);
    }

    private static final Vec3 PLUS_Z = new Vec3(0, 0, 1), MINUS_Z = new Vec3(0, 0, -1);

    // Red if auto-registration of FireProjectileConstruct stops (no profile / no join hook), if the swept contact
    // test misses a head-on pair, or if BOTH_DESTROYED stops removing both shots.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void twoEqualFireShotsHeadOnAreBothDestroyed(GameTestHelper h) {
        buildFloor(h, Blocks.STONE);
        ServerPlayer a = spawnCaster(h, 8, 1, 1, 0f, 0f);
        ServerPlayer b = spawnCaster(h, 8, 1, 10, 180f, 0f);
        FireProjectileConstruct p1 = throwBall(a, PLUS_Z, 0.8, 0.5f);
        FireProjectileConstruct p2 = throwBall(b, MINUS_Z, 0.8, 0.5f);
        double[] lastGap = {99};
        h.onEachTick(() -> {
            if (!p1.isRemoved() && !p2.isRemoved()) lastGap[0] = p1.position().distanceTo(p2.position());
        });
        h.runAfterDelay(14, () -> {
            h.assertTrue(p1.isRemoved() && p2.isRemoved(), "equal shots meeting head-on destroy each other");
            h.assertTrue(lastGap[0] < 3.5, "they met in the middle, last gap " + lastGap[0]);
            h.succeed();
        });
    }

    // Red if SWALLOW stops removing only the lighter body, or the heavy shot stops flying on.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void aHeavyShotSwallowsALightOneAndContinues(GameTestHelper h) {
        buildFloor(h, Blocks.STONE);
        ServerPlayer heavyOwner = spawnCaster(h, 8, 1, 1, 0f, 0f);
        ServerPlayer lightOwner = spawnCaster(h, 8, 1, 10, 180f, 0f);
        FireProjectileConstruct heavy = throwBall(heavyOwner, PLUS_Z, 0.8, 1.0f);
        FireProjectileConstruct light = throwBall(lightOwner, MINUS_Z, 0.8, 0.0f);
        h.runAfterDelay(8, () -> {
            h.assertTrue(light.isRemoved(), "the light shot is swallowed");
            h.assertFalse(heavy.isRemoved(), "the heavy shot flies on");
            heavy.discard();
            h.succeed();
        });
    }

    // Red if fire against equal water stops making a steam puff that removes both (or if a water projectile is
    // no longer registered through its ability id and phase).
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void aFireShotIntoEqualWaterVanishesBothInSteam(GameTestHelper h) {
        buildFloor(h, Blocks.STONE);
        ServerPlayer fire = spawnCaster(h, 8, 1, 1, 0f, 0f);
        ServerPlayer water = spawnCaster(h, 8, 1, 10, 180f, 0f);
        FireProjectileConstruct ball = throwBall(fire, PLUS_Z, 0.8, 1.0f); // strength 1.5
        WaterProjectileConstruct bullet = WaterConstruct.spawnFor(h.getLevel(), WaterEntities.WATER_PROJECTILE.get(),
                water, WATER_BULLET, WaterProjectileConstruct.muzzle(water, MINUS_Z),
                WaterProjectileConstruct.LIFE_TICKS, WaterPhase.LIQUID, 1.0f); // strength 1.5
        bullet.launch(WaterProjectileConstruct.Kind.BULLET, MINUS_Z, 0f);
        h.runAfterDelay(14, () -> {
            h.assertTrue(ball.isRemoved(), "the fireball is gone");
            h.assertTrue(bullet.isRemoved(), "the water is gone too: equal strength, steam, nobody continues");
            h.succeed();
        });
    }

    // Red if a flame shield stops swallowing another bender's shot, or the clash registry starts fighting its
    // own handling of it (the shield must survive).
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void aFlameShieldStopsAShot(GameTestHelper h) {
        buildFloor(h, Blocks.STONE);
        ServerPlayer defender = spawnCaster(h, 8, 1, 3, 0f, 0f);
        ServerPlayer attacker = spawnCaster(h, 8, 1, 10, 180f, 0f);
        h.assertTrue(cast(defender, freshFireState(MasteryTier.ADEPT, FlameShield.ID), FlameShield.ID, 0f),
                "setup: the shield is accepted");
        FireProjectileConstruct ball = throwBall(attacker, MINUS_Z, 1.0, 0.5f);
        h.runAfterDelay(14, () -> {
            h.assertTrue(ball.isRemoved(), "the shot is stopped");
            List<FlameShieldConstruct> shields = h.getLevel().getEntitiesOfClass(FlameShieldConstruct.class,
                    new AABB(h.absolutePos(BlockPos.ZERO)).inflate(40.0), s -> defender.getUUID().equals(s.ownerId()));
            h.assertTrue(shields.size() == 1, "the shield stands");
            shields.forEach(BendingConstruct::discard);
            h.succeed();
        });
    }

    // Red if a WALL body (the earth rock shield) stops blocking: the shot must be removed, the slab must stay.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void anEarthWallBlocksAShot(GameTestHelper h) {
        buildFloor(h, Blocks.STONE);
        ServerPlayer defender = spawnCaster(h, 8, 1, 3, 0f, 0f);
        ServerPlayer attacker = spawnCaster(h, 8, 1, 10, 180f, 0f);
        EarthBlockConstruct slab = EarthBlockConstruct.create(h.getLevel(), EarthEntities.EARTH_BLOCK.get(), defender,
                defender.position().add(0, 2, 2), Blocks.STONE.defaultBlockState(),
                "avatarbending:earth_wall_rock_shield", 200);
        slab.phantom().shield();
        FireProjectileConstruct ball = throwBall(attacker, MINUS_Z, 1.0, 0.5f);
        h.runAfterDelay(14, () -> {
            h.assertTrue(ball.isRemoved(), "the wall blocks the shot");
            h.assertFalse(slab.isRemoved(), "the wall is not used up by a lighter shot");
            slab.discard();
            h.succeed();
        });
    }

    // Red if the public register hook stops resolving a shield (the air shield is a stance, not an entity): the
    // shot splits and goes, the shield stays, and the shield's caster would slide back.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void anAirShieldRegisteredThroughTheHookSplitsAShot(GameTestHelper h) {
        buildFloor(h, Blocks.STONE);
        ServerPlayer attacker = spawnCaster(h, 8, 1, 10, 180f, 0f);
        Vec3 at = h.absoluteVec(new Vec3(8.5, 2.6, 5.0));
        AtomicInteger destroyed = new AtomicInteger();
        ClashRegistry.Handle shield = ClashRegistry.register(h.getLevel(), UUID.randomUUID(),
                new ClashBody(Element.AIR, 3.0, ClashShape.SHIELD), () -> at, 1.6, destroyed::incrementAndGet);
        FireProjectileConstruct ball = throwBall(attacker, MINUS_Z, 1.0, 0.5f);
        h.runAfterDelay(14, () -> {
            h.assertTrue(ball.isRemoved(), "the shot is split and gone");
            h.assertTrue(destroyed.get() == 0 && shield.isLive(), "the shield is untouched");
            shield.unregister();
            h.succeed();
        });
    }

    // Red if the same-owner filter breaks: two shots of ONE caster that cross must both fly on.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void sameOwnerConstructsNeverClash(GameTestHelper h) {
        buildFloor(h, Blocks.STONE);
        ServerPlayer a = spawnCaster(h, 8, 1, 1, 0f, 0f);
        FireProjectileConstruct p1 = throwBall(a, PLUS_Z, 0.8, 0.5f);
        FireProjectileConstruct p2 = throwBall(a, MINUS_Z, 0.8, 0.5f);
        Vec3 far = h.absoluteVec(new Vec3(8.5, 2.6, 10.0));
        p2.setPos(far.x, p1.getY(), far.z);
        h.runAfterDelay(9, () -> {
            h.assertTrue(p1.getZ() > p2.getZ(), "they crossed: " + p1.getZ() + " vs " + p2.getZ());
            h.assertFalse(p1.isRemoved(), "the first shot flies on");
            h.assertFalse(p2.isRemoved(), "the second shot flies on");
            p1.discard();
            p2.discard();
            h.succeed();
        });
    }

    // Red if a struggle stops lasting 40-55 ticks, stops holding both streams, or removes the wrong stream.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 120)
    public static void twoStreamsStruggleThenTheWeakerIsGone(GameTestHelper h) {
        buildFloor(h, Blocks.STONE);
        Vec3 meet = h.absoluteVec(new Vec3(8.5, 2.0, 6.0));
        long[] destroyedAt = {-1, -1};
        AtomicInteger holds = new AtomicInteger();
        long start = h.getLevel().getGameTime();
        ClashRegistry.Handle strong = ClashRegistry.register(h.getLevel(), UUID.randomUUID(),
                new ClashBody(Element.FIRE, 1.5, ClashShape.STREAM), () -> meet, 0.6, new ClashRegistry.Callbacks() {
                    @Override public void destroy() { destroyedAt[0] = h.getLevel().getGameTime(); }
                    @Override public void hold(int ticks) { holds.incrementAndGet(); }
                });
        ClashRegistry.Handle weak = ClashRegistry.register(h.getLevel(), UUID.randomUUID(),
                new ClashBody(Element.WATER, 1.0, ClashShape.STREAM), () -> meet.add(0.3, 0, 0), 0.6,
                new ClashRegistry.Callbacks() {
                    @Override public void destroy() { destroyedAt[1] = h.getLevel().getGameTime(); }
                    @Override public void hold(int ticks) { holds.incrementAndGet(); }
                });
        h.runAfterDelay(38, () -> h.assertTrue(destroyedAt[0] < 0 && destroyedAt[1] < 0,
                "both streams are still held at 38 ticks"));
        h.runAfterDelay(70, () -> {
            h.assertTrue(destroyedAt[1] >= 0, "the weaker stream is gone");
            long lasted = destroyedAt[1] - start;
            h.assertTrue(lasted >= 40 && lasted <= 56, "the struggle lasted 40-55 ticks, was " + lasted);
            h.assertTrue(destroyedAt[0] < 0 && strong.isLive(), "the stronger stream continues");
            h.assertTrue(holds.get() >= 2, "both were held");
            strong.unregister();
            weak.unregister();
            h.succeed();
        });
    }

    // Red if an air stream held on fire stops breaking it into embers in 12-17 ticks, or removes the stream.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 80)
    public static void anAirStreamHeldOnFireBreaksItIntoEmbers(GameTestHelper h) {
        buildFloor(h, Blocks.STONE);
        Vec3 meet = h.absoluteVec(new Vec3(8.5, 2.0, 6.0));
        long[] fireGoneAt = {-1};
        AtomicInteger streamDestroyed = new AtomicInteger();
        long start = h.getLevel().getGameTime();
        ClashRegistry.Handle stream = ClashRegistry.register(h.getLevel(), UUID.randomUUID(),
                new ClashBody(Element.AIR, 2.0, ClashShape.STREAM), () -> meet, 0.6,
                streamDestroyed::incrementAndGet);
        // The fire is a shot that keeps drifting through the stream.
        ClashRegistry.Handle fire = ClashRegistry.register(h.getLevel(), UUID.randomUUID(),
                () -> new ClashBody(Element.FIRE, 1.5, ClashShape.SHOT),
                () -> meet.add(0.0, 0.0, -0.3 + 0.2 * (h.getLevel().getGameTime() - start)), null, 0.6,
                new ClashRegistry.Callbacks() {
                    @Override public void destroy() { fireGoneAt[0] = h.getLevel().getGameTime(); }
                });
        h.runAfterDelay(40, () -> {
            h.assertTrue(fireGoneAt[0] >= 0, "the fire broke up");
            long lasted = fireGoneAt[0] - start;
            h.assertTrue(lasted >= 12 && lasted <= 19, "embers in 12-17 ticks, was " + lasted);
            h.assertTrue(streamDestroyed.get() == 0 && stream.isLive(), "the stream stays");
            stream.unregister();
            fire.unregister();
            h.succeed();
        });
    }

    // Red if a body twice as strong stops swallowing the smaller and being weakened by 25%.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void theSwallowingBodyIsWeakenedAndTheSmallerOneGoes(GameTestHelper h) {
        buildFloor(h, Blocks.STONE);
        Vec3 meet = h.absoluteVec(new Vec3(8.5, 2.0, 6.0));
        long start = h.getLevel().getGameTime();
        AtomicInteger bigDestroyed = new AtomicInteger(), smallDestroyed = new AtomicInteger();
        double[] weakened = {0};
        ClashRegistry.Handle big = ClashRegistry.register(h.getLevel(), UUID.randomUUID(),
                () -> new ClashBody(Element.EARTH, 3.0, ClashShape.SHOT),
                () -> meet.add(0, 0, 0.3 * (h.getLevel().getGameTime() - start)), null, 0.5,
                new ClashRegistry.Callbacks() {
                    @Override public void destroy() { bigDestroyed.incrementAndGet(); }
                    @Override public void weaken(double fraction) { weakened[0] = fraction; }
                });
        ClashRegistry.Handle small = ClashRegistry.register(h.getLevel(), UUID.randomUUID(),
                () -> new ClashBody(Element.AIR, 1.5, ClashShape.SHOT),
                () -> meet.add(0, 0.2, 2.0 - 0.3 * (h.getLevel().getGameTime() - start)), null, 0.5,
                new ClashRegistry.Callbacks() {
                    @Override public void destroy() { smallDestroyed.incrementAndGet(); }
                });
        h.runAfterDelay(20, () -> {
            h.assertTrue(smallDestroyed.get() == 1, "the smaller body is destroyed once");
            h.assertTrue(bigDestroyed.get() == 0 && big.isLive(), "the bigger one continues");
            h.assertTrue(Math.abs(weakened[0] - 0.25) < 1e-9, "it is weakened by 25%, was " + weakened[0]);
            big.unregister();
            small.unregister();
            h.succeed();
        });
    }
}
