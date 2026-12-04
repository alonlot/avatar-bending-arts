package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.CastResult;
import com.avatarbending.ability.fire.CombustionCharge;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.ChargeClock;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.CombustionRules;
import com.avatarbending.gametest.earth.EarthTestSupport;
import com.avatarbending.server.AbilityCaster;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Combustion: a held charge, a streak and a very large explosion at the look target; a hit on the caster (or the
 * head in water) during the charge misfires it at the head. Every test builds its own sealed cell (obsidian
 * floor so blasts never carve it, barrier walls and roof) inside the 16 x 14 x 16 arena, so it does not depend
 * on where its plot lands. The target stands about 15 blocks from the caster, diagonally across the cell.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class CombustionGameTests {
    private static final String BATCH = "combustion";
    private static final String BATCH_GRIEF_OFF = "combustion_mobgriefing_off";
    private static final String BATCH_GRIEF_ON = "combustion_mobgriefing_on";
    private static final String FAMILY = CombustionRules.FAMILY;
    private static final String SPARK = CombustionRules.SPARK;
    private static final Vec3 CASTER_AT = new Vec3(1.5, 5, 1.5);
    private static final Vec3 TARGET_AT = new Vec3(12.5, 5, 11.5);

    private CombustionGameTests() {}

    // ---------------------------------------------------------------- harness

    private static void cell(GameTestHelper h) {
        h.getLevel().getEntitiesOfClass(Entity.class, EarthTestSupport.arena(h), e -> !(e instanceof Player))
                .forEach(Entity::discard);
        EarthTestSupport.ground(h, Blocks.OBSIDIAN, 4);
        int top = EarthTestSupport.SIZE_Y - 1;
        for (int x = 0; x < EarthTestSupport.SIZE_X; x++) {
            for (int z = 0; z < EarthTestSupport.SIZE_Z; z++) {
                boolean side = x == 0 || z == 0 || x == EarthTestSupport.SIZE_X - 1 || z == EarthTestSupport.SIZE_Z - 1;
                for (int y = 5; y <= top; y++) h.setBlock(x, y, z, side || y == top ? Blocks.BARRIER : Blocks.AIR);
            }
        }
    }

    /** A Master fire bender with combustion learned and equipped, full chi, spawn protection off. */
    private static ServerPlayer bender(GameTestHelper h, float yaw, float pitch) {
        ServerPlayer p = EarthTestSupport.caster(h, CASTER_AT.x, CASTER_AT.y, CASTER_AT.z, yaw, pitch);
        ObfuscationReflectionHelper.setPrivateValue(ServerPlayer.class, p, 0, "f_8921_"); // spawnInvulnerableTime
        BenderState s = EarthTestSupport.state(p);
        s.forceElement(Element.FIRE);
        s.setTier(MasteryTier.MASTER);
        s.learn(FAMILY, Element.FIRE, MasteryTier.MASTER);
        s.equip(FAMILY);
        s.chi().setAbsolute(s.chi().getMax());
        return p;
    }

    /** Turns {@code p} to look at the centre of {@code target} from its eye. */
    private static void aimAt(ServerPlayer p, Vec3 target) {
        Vec3 d = target.subtract(p.getEyePosition());
        p.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
        p.setXRot((float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z))));
        p.setYHeadRot(p.getYRot());
    }

    private static Mob golem(GameTestHelper h, Vec3 at) {
        Mob m = (Mob) EntityType.IRON_GOLEM.create(h.getLevel());
        m.moveTo(h.absoluteVec(at));
        m.setNoAi(true);
        m.setPersistenceRequired();
        h.getLevel().addFreshEntity(m);
        return m;
    }

    private static ServerPlayer aimedBender(GameTestHelper h, Mob target) {
        ServerPlayer p = bender(h, 0f, 0f);
        aimAt(p, target.getBoundingBox().getCenter());
        return p;
    }

    private static void stampCharge(ServerPlayer p, int ticksHeld) {
        EarthTestSupport.state(p).stampChargeStart(FAMILY, p.server.getTickCount() - ticksHeld);
    }

    /** Release after {@code held} ticks of the given id through the real cast path. */
    private static CastResult release(ServerPlayer p, String id, int held) {
        return AbilityCaster.cast(p, EarthTestSupport.state(p), id, held / (float) ChargeClock.MAX_CHARGE_TICKS);
    }

    private static float lost(Mob m, float before) {
        return before - m.getHealth();
    }

    private static final int WAIT = CombustionRules.STRIKE_TICKS + 4;

    // ---------------------------------------------------------------- the blast

    // Red if: a fully charged release does not hurt a target 15 blocks away, or hurts it with the wrong falloff, or ignores the cooldown.
    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 100)
    public static void aChargedReleaseHurtsATargetFifteenBlocksAway(GameTestHelper h) {
        cell(h);
        Mob target = golem(h, TARGET_AT);
        float before = target.getHealth();
        ServerPlayer p = aimedBender(h, target);
        h.assertTrue(p.getEyePosition().distanceTo(target.getBoundingBox().getCenter()) > 14.0, "setup: the target is about 15 blocks away");
        h.assertTrue(release(p, FAMILY, CombustionRules.FULL_CHARGE_TICKS).fired(), "the cast is accepted");
        h.assertTrue(target.getHealth() == before, "nothing lands in the cast tick: the streak leaves on the strike beat");
        h.runAfterDelay(WAIT, () -> {
            h.assertTrue(lost(target, before) > CombustionRules.DAMAGE * 0.5f, "the blast hurt the target: lost " + lost(target, before));
            h.assertTrue(target.isOnFire(), "and set it alight");
            h.assertTrue(p.getHealth() == p.getMaxHealth(), "the caster is not hurt by the main blast");
            h.assertTrue(!EarthTestSupport.state(p).cooldowns().isReady(FAMILY), "the long cooldown runs");
            h.succeed();
        });
    }

    // Red if: a release before the minimum charge fires a blast (free spam), or the fizzle hurts anyone.
    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 100)
    public static void aReleaseBeforeTheMinimumChargeOnlyFizzles(GameTestHelper h) {
        cell(h);
        Mob target = golem(h, TARGET_AT);
        float before = target.getHealth();
        ServerPlayer p = aimedBender(h, target);
        release(p, FAMILY, CombustionRules.MIN_CHARGE_TICKS - 1);
        h.runAfterDelay(WAIT, () -> {
            h.assertTrue(target.getHealth() == before, "a short hold does nothing to the target");
            h.assertTrue(p.getHealth() == p.getMaxHealth(), "nor to the caster");
            h.succeed();
        });
    }

    // Red if: the spark does not work, is as strong as the main blast, or has the main blast's cooldown.
    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 100)
    public static void theSparkHurtsLessWithAShortCooldown(GameTestHelper h) {
        cell(h);
        Vec3 near = new Vec3(6.5, 5, 8.5);
        Mob target = golem(h, near);
        float before = target.getHealth();
        ServerPlayer p = aimedBender(h, target);
        h.assertTrue(release(p, SPARK, CombustionRules.SPARK_MIN_CHARGE_TICKS).fired(), "the spark fires after its short windup");
        h.runAfterDelay(WAIT, () -> {
            float l = lost(target, before);
            h.assertTrue(l > 1f, "the spark hurt the target: " + l);
            h.assertTrue(l < CombustionRules.DAMAGE * 0.6f, "and far less than the main blast (damage scaling allowed): " + l);
            h.assertTrue(EarthTestSupport.state(p).cooldowns().remaining(SPARK) <= CombustionRules.SPARK_COOLDOWN_TICKS,
                    "the spark has the short cooldown");
            h.assertTrue(EarthTestSupport.state(p).cooldowns().isReady(FAMILY), "and does not start the main blast's cooldown");
            h.succeed();
        });
    }

    // ---------------------------------------------------------------- the misfire

    // Red if: a caster hurt mid-charge still shoots (the target 15 blocks away is hurt), is not hurt by the misfire itself,
    // the charge does not end, or the full cooldown is not used.
    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 100)
    public static void aCasterHurtWhileChargingMisfiresAtTheHead(GameTestHelper h) {
        cell(h);
        Mob target = golem(h, TARGET_AT);
        float before = target.getHealth();
        ServerPlayer p = aimedBender(h, target);
        BenderState s = EarthTestSupport.state(p);
        stampCharge(p, 8);
        h.assertTrue(CombustionCharge.heldTicks(p) >= 0, "setup: the caster is charging");
        float hp = p.getHealth();
        p.hurt(EarthTestSupport.attackBy(h.getLevel(), target), 1f);
        h.assertTrue(CombustionCharge.heldTicks(p) < 0, "the charge ended");
        h.assertTrue(s.chargeStart() == null, "the charge start is gone");
        // The test player has no live connection, so it is invulnerable to everything that does not bypass invulnerability:
        // only the blow (a bypassing source) is measurable here; the misfire's own damage to the caster is the rule
        // pinned in CombustionRulesTest and the hurtCaster flag of CombustionBlast.
        h.assertTrue(hp - p.getHealth() >= 1f, "the caster lost the blow: " + (hp - p.getHealth()));
        h.assertTrue(s.cooldowns().remaining(FAMILY) >= CombustionRules.MISFIRE_COOLDOWN_TICKS - 2, "the full cooldown is used");
        h.assertTrue(!release(p, FAMILY, CombustionRules.FULL_CHARGE_TICKS).fired(), "a late release is refused on the cooldown");
        h.runAfterDelay(WAIT, () -> {
            h.assertTrue(target.getHealth() == before, "the target 15 blocks away is untouched");
            h.succeed();
        });
    }

    // Red if: the misfire explosion does not hurt its own caster through the real hurt path (CombustionCharge.misfire ->
    // CombustionBlast.detonate -> LivingEntity.hurt), or hurts it by the wrong scale. The caster is added to the level
    // (the blast finds its victims with a level entity scan, which a detached player is not part of) and has no blow
    // beforehand, so the whole loss is the misfire's.
    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 100)
    public static void theMisfireExplosionHurtsItsOwnCaster(GameTestHelper h) {
        cell(h);
        ServerPlayer p = bender(h, 0f, 0f);
        h.getLevel().addFreshEntity(p);
        // The player must leave the level again in every path: a test player left in the level's player list
        // changes what other tests' NPCs target (water NPC fight/heal tests stopped casting).
        try {
            stampCharge(p, 8);
            h.assertTrue(CombustionCharge.heldTicks(p) >= 0, "setup: the caster is charging");
            float hp = p.getHealth();
            h.assertTrue(CombustionCharge.misfire(p), "the misfire ran");
            float lost = hp - p.getHealth();
            h.assertTrue(lost >= CombustionRules.MISFIRE_DAMAGE * 0.5f && lost <= CombustionRules.MISFIRE_DAMAGE + 0.01f,
                    "the caster lost about the misfire damage (" + CombustionRules.MISFIRE_DAMAGE + "): " + lost);
        } finally {
            h.getLevel().removePlayerImmediately(p, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
        }
        h.succeed();
    }

    // Red if: the head in water does not misfire the charge, or water on the feet does.
    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 100)
    public static void aHeadInWaterMisfiresButWetFeetDoNot(GameTestHelper h) {
        cell(h);
        ServerPlayer p = bender(h, 0f, 0f);
        stampCharge(p, 5);
        h.setBlock(1, 5, 1, Blocks.WATER); // the feet; the head stays dry
        CombustionCharge.tick(p);
        h.assertTrue(CombustionCharge.heldTicks(p) >= 0, "wet feet do not misfire the charge");
        BlockPos head = BlockPos.containing(p.getEyePosition());
        h.getLevel().setBlock(head, Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
        h.assertTrue(CombustionCharge.headInWater(p), "setup: the eye is under water");
        CombustionCharge.tick(p);
        h.assertTrue(CombustionCharge.heldTicks(p) < 0, "the head in water ends the charge");
        h.assertTrue(!EarthTestSupport.state(p).cooldowns().isReady(FAMILY), "with the full cooldown");
        h.succeed();
    }

    // Red if: a hurt caster who is NOT charging misfires or loses a cooldown.
    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 100)
    public static void aBlowWithoutAChargeDoesNothingSpecial(GameTestHelper h) {
        cell(h);
        ServerPlayer p = bender(h, 0f, 0f);
        BenderState s = EarthTestSupport.state(p);
        float hp = p.getHealth();
        p.hurt(EarthTestSupport.attackBy(h.getLevel(), p), 2f);
        h.assertTrue(hp - p.getHealth() <= 2.01f, "only the blow itself");
        h.assertTrue(s.cooldowns().isReady(FAMILY), "no cooldown");
        h.succeed();
    }

    // ---------------------------------------------------------------- blocks

    private static void plankWall(GameTestHelper h) {
        for (int y = 5; y <= 8; y++) for (int z = 9; z <= 13; z++) h.setBlock(14, y, z, Blocks.OAK_PLANKS);
    }

    private static long planks(GameTestHelper h) {
        long n = 0;
        for (int y = 5; y <= 8; y++) for (int z = 9; z <= 13; z++) if (EarthTestSupport.at(h, 14, y, z).is(Blocks.OAK_PLANKS)) n++;
        return n;
    }

    private static void blastBesideThePlanks(GameTestHelper h, boolean grief) {
        cell(h);
        plankWall(h);
        Mob target = golem(h, new Vec3(12.5, 5, 11.5));
        ServerPlayer p = aimedBender(h, target);
        ServerLevel level = h.getLevel();
        GameRules.BooleanValue rule = level.getGameRules().getRule(GameRules.RULE_MOBGRIEFING);
        boolean before = rule.get();
        rule.set(grief, level.getServer());
        com.avatarbending.server.DelayedCasts.schedule(level.getServer(), WAIT + 6, h, () -> rule.set(before, level.getServer()));
        h.assertTrue(release(p, FAMILY, CombustionRules.FULL_CHARGE_TICKS).fired(), "cast");
        h.runAfterDelay(WAIT, () -> {
            if (grief) h.assertTrue(planks(h) < 20, "with mobGriefing on the blast removes planks: " + planks(h) + " of 20 left");
            else h.assertTrue(planks(h) == 20, "with mobGriefing off no block is damaged: " + planks(h) + " of 20 left");
            h.assertTrue(target.getHealth() < target.getMaxHealth(), "the target is hurt either way");
            rule.set(before, level.getServer());
            h.succeed();
        });
    }

    // Red if: the blast breaks a block while mobGriefing is off.
    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH_GRIEF_OFF, timeoutTicks = 100)
    public static void noBlockIsDamagedWithMobGriefingOff(GameTestHelper h) {
        blastBesideThePlanks(h, false);
    }

    // Red if: the blast never breaks a soft block when mobGriefing is on (or breaks the unbreakable barrier).
    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH_GRIEF_ON, timeoutTicks = 100)
    public static void softBlocksBreakWithMobGriefingOn(GameTestHelper h) {
        blastBesideThePlanks(h, true);
    }
}
