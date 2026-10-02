package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.ability.fire.FlameShieldWall;
import com.avatarbending.entity.fire.BlazingRingConstruct;
import com.avatarbending.entity.fire.FlameShieldConstruct;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.avatarbending.gametest.AbilityGameTestSupport.FIRE_FISTS_ID;
import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.AbilityGameTestSupport.cast;
import static com.avatarbending.gametest.AbilityGameTestSupport.freshFireState;
import static com.avatarbending.gametest.AbilityGameTestSupport.spawnCaster;
import static com.avatarbending.gametest.ProjectileGameTestSupport.AttackLog;
import static com.avatarbending.gametest.ProjectileGameTestSupport.logAttacksOn;
import static com.avatarbending.gametest.ProjectileGameTestSupport.projectilesOf;

/**
 * Review fix 1D-1: an offline owner is NO attacker. A construct whose owner has left (a real
 * disconnect, here simulated by removing the detached caster, which is in no player list) used to
 * keep hurting through {@code FireDamage.source(level, this, null)}: damage with a null causing
 * entity is not attributed to any player, so it sails past PvP-off, teams and claim mods keyed on
 * the attacker. Every construct damage path must refuse instead.
 *
 * <p>The detached casters of the other Fire GameTests are NOT affected: their owner resolves
 * through the live {@code ServerPlayer} reference stored by {@code BendingConstruct.configure}
 * as long as the player object is not removed. These tests remove it with
 * {@code setRemoved(DISCARDED)}, so {@code owner()} falls through to the (empty) player list.
 * A cast goes through exactly the production path; only the removal is synthetic.
 *
 * <p>The Fireball Barrage dart ({@code FireDartConstruct}) and the Fire Blade disc
 * ({@code FireBladeDiscConstruct}) add no damage code of their own: they run
 * {@code FireProjectileConstruct.hitEntity}/{@code hitThrough}, so the fireball and disc tests
 * cover them.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class OwnerGoneGameTests {

    private static final String DISC = "avatarbending:fire_blade_disc";
    private static final String CIRCLE = "avatarbending:blazing_ring_sun_warrior";
    private static final String WALL = FlameShieldWall.ID;

    private OwnerGoneGameTests() {}

    /** The owner leaves: the live reference is flagged removed and the UUID is in no player list. */
    private static void ownerLogsOut(ServerPlayer caster) {
        caster.setRemoved(Entity.RemovalReason.DISCARDED);
    }

    // ------------------------------------------------------------------
    // A fireball whose owner left before it arrives hurts nobody (no attack event of any kind, with
    // or without a causing entity) and is still removed, not left flying.
    // Red if FireProjectileConstruct.hitEntity loses its `owner == null` guard: the husk then takes
    // an attack whose causing entity is null (the log is non-empty, its health drops).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "ownergone")
    public static void aFireballOfAnOfflineOwnerHurtsNobody(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 5));
        float start = target.getHealth();
        AttackLog log = logAttacksOn(target);
        try {
            helper.assertTrue(cast(caster, freshFireState(), FIRE_FISTS_ID, 0f), "setup: the cast must be accepted");
            helper.assertTrue(projectilesOf(helper, caster).size() == 1, "setup: one fireball must be in flight");
            ownerLogsOut(caster);
        } catch (RuntimeException | Error e) {
            log.close();
            throw e;
        }
        helper.runAfterDelay(20, () -> {
            try {
                helper.assertTrue(log.sources.isEmpty(),
                        "an offline owner's fireball must not attack anyone, saw " + log.sources.size()
                                + " attack(s), causing entity "
                                + (log.sources.isEmpty() ? null : log.sources.get(0).getEntity()));
                helper.assertTrue(target.getHealth() == start, "the target must be unhurt");
                helper.assertFalse(target.isOnFire(), "the target must not be set alight");
                helper.assertTrue(projectilesOf(helper, caster).isEmpty(),
                        "the fireball must still end at the target (burst and discard), not keep flying");
            } finally {
                log.close();
            }
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // Same for the piercing disc (hitThrough): it flies on but cuts nobody.
    // Red if FireProjectileConstruct.hitThrough loses its `owner == null` return.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "ownergone")
    public static void aDiscOfAnOfflineOwnerCutsNobody(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 5));
        float start = target.getHealth();
        AttackLog log = logAttacksOn(target);
        try {
            helper.assertTrue(cast(caster, freshFireState(MasteryTier.ADEPT, "avatarbending:fire_blade"), DISC, 0f),
                    "setup: the disc must be accepted");
            helper.assertTrue(projectilesOf(helper, caster).size() == 1, "setup: one disc must be in flight");
            ownerLogsOut(caster);
        } catch (RuntimeException | Error e) {
            log.close();
            throw e;
        }
        helper.runAfterDelay(25, () -> {
            try {
                helper.assertTrue(log.sources.isEmpty(),
                        "an offline owner's disc must not attack anyone, saw " + log.sources.size());
                helper.assertTrue(target.getHealth() == start, "the target must be unhurt");
            } finally {
                log.close();
            }
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // The Sun Warrior circle of an owner who left hurts nobody and removes itself on its next tick.
    // A husk stands on the flame band (same geometry as BlazingRingGameTests: cast from (8,1,2)
    // looking +Z gives a ring centred (8.5, 2.62, 8.5); (8,6) is on the band).
    // Red if BlazingRingConstruct.constructTick loses its `owner == null` branch: the husk is then
    // attacked with a null causing entity (log non-empty) and the ring is still alive.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "ownergone")
    public static void aCircleOfAnOfflineOwnerHurtsNobodyAndDiscardsItself(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 8, 1, 2, 0f, 0f);
        LivingEntity onBand = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 1, 6));
        float start = onBand.getHealth();
        AttackLog log = logAttacksOn(onBand);
        try {
            helper.assertTrue(cast(caster, freshFireState(MasteryTier.NOVICE, "avatarbending:blazing_ring"), CIRCLE, 0f),
                    "setup: the circle must be accepted");
            helper.assertTrue(circlesOf(helper, caster).size() == 1, "setup: one circle must hang");
            ownerLogsOut(caster);
        } catch (RuntimeException | Error e) {
            log.close();
            throw e;
        }
        helper.runAfterDelay(6, () -> {
            try {
                helper.assertTrue(log.sources.isEmpty(),
                        "an offline owner's circle must not attack anyone, saw " + log.sources.size());
                helper.assertTrue(onBand.getHealth() == start, "the creature on the band must be unhurt");
                helper.assertFalse(onBand.isOnFire(), "and not set alight");
                helper.assertTrue(circlesOf(helper, caster).isEmpty(), "the ownerless circle must discard itself");
            } finally {
                log.close();
            }
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // The Flame Shield WALL of an owner who left hurts nobody and removes itself (a held disc / sphere
    // already ended with its owner; the wall never moves so it used to keep burning, with a null attacker).
    // A husk stands in the wall (same geometry as FlameShieldGameTests.wallBurnsWhatTouchesItAndNothingElse:
    // cast from (8,1,2) looking +Z gives a wall at (8.5, 1, 6.5)).
    // Red if FlameShieldConstruct.constructTick loses its `owner == null` end (the wall stays alive; with
    // burn()'s own defensive `owner == null` return also gone, the husk is attacked with a null causing
    // entity too).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "ownergone")
    public static void aWallOfAnOfflineOwnerHurtsNobodyAndDiscardsItself(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 8, 1, 2, 0f, 0f);
        LivingEntity inWall = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 1, 6));
        float start = inWall.getHealth();
        AttackLog log = logAttacksOn(inWall);
        try {
            helper.assertTrue(cast(caster, freshFireState(MasteryTier.ADEPT, "avatarbending:flame_shield"), WALL, 0f),
                    "setup: the wall must be accepted");
            helper.assertTrue(wallsOf(helper, caster).size() == 1, "setup: one wall must stand");
            ownerLogsOut(caster);
        } catch (RuntimeException | Error e) {
            log.close();
            throw e;
        }
        helper.runAfterDelay(6, () -> {
            try {
                helper.assertTrue(log.sources.isEmpty(),
                        "an offline owner's wall must not attack anyone, saw " + log.sources.size());
                helper.assertTrue(inWall.getHealth() == start, "the creature in the wall must be unhurt");
                helper.assertFalse(inWall.isOnFire(), "and not set alight");
                helper.assertTrue(wallsOf(helper, caster).isEmpty(), "the ownerless wall must discard itself");
            } finally {
                log.close();
            }
            helper.succeed();
        });
    }

    private static List<FlameShieldConstruct> wallsOf(GameTestHelper helper, ServerPlayer caster) {
        AABB wide = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(64.0);
        return helper.getLevel().getEntitiesOfClass(FlameShieldConstruct.class, wide,
                c -> caster.getUUID().equals(c.ownerId()));
    }

    private static List<BlazingRingConstruct> circlesOf(GameTestHelper helper, ServerPlayer caster) {
        AABB wide = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(64.0);
        return helper.getLevel().getEntitiesOfClass(BlazingRingConstruct.class, wide,
                c -> caster.getUUID().equals(c.ownerId()));
    }
}
