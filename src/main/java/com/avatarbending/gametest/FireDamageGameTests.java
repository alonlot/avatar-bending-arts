package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.entity.fire.FireProjectileConstruct;
import com.avatarbending.primitive.Targeting;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.AbilityGameTestSupport.FIRE_FISTS_ID;
import static com.avatarbending.gametest.AbilityGameTestSupport.cast;
import static com.avatarbending.gametest.AbilityGameTestSupport.freshFireState;
import static com.avatarbending.gametest.AbilityGameTestSupport.spawnCaster;
import static com.avatarbending.gametest.ProjectileGameTestSupport.AttackLog;
import static com.avatarbending.gametest.ProjectileGameTestSupport.blockAttacksOn;
import static com.avatarbending.gametest.ProjectileGameTestSupport.logAttacksOn;

/**
 * Plan 1D Amendment 1 / task F1: fire bending deals real fire damage
 * ({@link FireDamage#FIRE_BENDING}, in {@code minecraft:is_fire}), so vanilla's fire rules apply
 * to it. Each test casts Fire Fists through the shared cast harness
 * ({@link AbilityGameTestSupport}: the real {@code AbilityCaster}, same "empty" template and lane geometry: caster at
 * (2,1,2) looking +Z, mob at (2,1,6)).
 *
 * <p>The damage-type tests (all but {@code aRefusedHitDoesNotIgnite}) go red if the fireball deals {@code damageSources().playerAttack(...)}
 * instead of {@link FireDamage#source}: the recorded source is then not in {@code is_fire}, and
 * both the Fire-Resistant husk and the blaze take the hit.
 *
 * <p>Fire Fists is a travelling projectile (Plan 1D T1+FFP), so each test waits for the fireball
 * to arrive. Targets are husks (no daylight burning, so the damage source recorded at the hit is
 * not overwritten by sun fire a few ticks later).
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class FireDamageGameTests {

    private FireDamageGameTests() {}

    @GameTest(template = "empty", batch = "firedamage")
    public static void fireFistsDamageIsFireTyped(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 6));
        float startingHealth = target.getHealth();

        boolean cast = cast(caster, freshFireState(), FIRE_FISTS_ID, 0f);

        helper.assertTrue(cast, "setup: the cast must be accepted");
        helper.succeedWhen(() -> {
            helper.assertTrue(target.getHealth() < startingHealth,
                    "the fireball must reach and damage a husk on the look vector");
            DamageSource source = target.getLastDamageSource();
            helper.assertTrue(source != null, "the husk must have recorded a damage source");
            helper.assertTrue(source.is(DamageTypeTags.IS_FIRE),
                    "Fire Fists damage must be in minecraft:is_fire, got " + source.type().msgId());
            helper.assertTrue(source.is(FireDamage.FIRE_BENDING),
                    "Fire Fists damage must be avatarbending:fire_bending, got "
                            + source.type().msgId());
            helper.assertTrue(source.getEntity() == caster,
                    "the causing entity must be the bending player (kill credit, aggro, death message)");
            helper.assertTrue(source.getDirectEntity() instanceof FireProjectileConstruct,
                    "the direct entity must be the fireball that delivered the hit, got "
                            + source.getDirectEntity());
        });
    }

    @GameTest(template = "empty", batch = "firedamage")
    public static void fireResistanceNegatesFireFists(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 6));
        target.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 60));
        float startingHealth = target.getHealth();
        helper.assertTrue(Targeting.raycastEntity(caster, 18.0) == target,
                "setup: the husk must be on the caster's look vector, or 'no damage' proves nothing");

        // Fire Resistance refuses the hit, and a refused hit no longer ignites (vanilla
        // SmallFireball parity), so neither health nor fire can show that the fireball arrived:
        // the attack log can (hurt posts LivingAttackEvent before the Fire Resistance check).
        AttackLog log = logAttacksOn(target);
        boolean cast;
        try {
            cast = cast(caster, freshFireState(), FIRE_FISTS_ID, 1f); // fully charged: 9 damage
        } catch (RuntimeException | Error e) {
            log.close();
            throw e;
        }
        helper.assertTrue(cast, "setup: the cast must be accepted");

        helper.runAfterDelay(15, () -> {
            try {
                long fireHits = log.sources.stream().filter(s -> s.is(FireDamage.FIRE_BENDING)).count();
                helper.assertTrue(fireHits == 1,
                        "setup: the fireball must have reached the husk exactly once, got " + fireHits
                                + " fire-bending attacks (otherwise 'no damage' proves nothing)");
                helper.assertTrue(target.getHealth() == startingHealth,
                        "a husk with Fire Resistance must take no damage from Fire Fists (health "
                                + startingHealth + " -> " + target.getHealth() + ")");
                helper.assertFalse(target.isOnFire(),
                        "Fire Resistance refuses the hit, and a refused hit must not set the target alight");
                helper.succeed();
            } finally {
                log.close();
            }
        });
    }

    /**
     * M1 (milestone review): a refused hit must not ignite. A listener cancels every attack on the
     * husk the way a claim / PvP-protection mod cancels {@code LivingAttackEvent}; the fireball
     * still arrives (the listener counts it), {@code hurt} returns false, and the husk must end
     * up neither damaged nor burning. Goes red if {@code hitEntity} ignites unconditionally
     * ({@code target.setSecondsOnFire} not gated on {@code damageOnce}'s result): the husk is then
     * on fire although the hit was vetoed.
     */
    @GameTest(template = "empty", batch = "firedamage")
    public static void aRefusedHitDoesNotIgnite(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 6));
        float startingHealth = target.getHealth();

        AttackLog veto = blockAttacksOn(target);
        boolean cast;
        try {
            cast = cast(caster, freshFireState(), FIRE_FISTS_ID, 1f);
        } catch (RuntimeException | Error e) {
            veto.close();
            throw e;
        }
        helper.assertTrue(cast, "setup: the cast must be accepted");

        helper.runAfterDelay(15, () -> {
            try {
                long attempts = veto.sources.stream().filter(s -> s.is(FireDamage.FIRE_BENDING)).count();
                helper.assertTrue(attempts == 1,
                        "setup: the fireball must have reached the husk exactly once, got " + attempts
                                + " fire-bending attacks (otherwise 'not ignited' proves nothing)");
                helper.assertTrue(target.getHealth() == startingHealth,
                        "the vetoed hit must deal no damage (health " + startingHealth + " -> " + target.getHealth() + ")");
                helper.assertFalse(target.isOnFire(),
                        "a hit refused by LivingAttackEvent (PvP off, claim, shield, spawn protection) must not ignite the target");
                helper.succeed();
            } finally {
                veto.close();
            }
        });
    }

    @GameTest(template = "empty", batch = "firedamage")
    public static void blazeIsImmuneToFireFists(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity blaze = helper.spawnWithNoFreeWill(EntityType.BLAZE, new BlockPos(2, 1, 6));
        float startingHealth = blaze.getHealth();
        helper.assertTrue(Targeting.raycastEntity(caster, 18.0) == blaze,
                "setup: the blaze must be on the caster's look vector, or 'no damage' proves nothing");

        // A blaze is fire immune, so there is no ignition or damage to prove the fireball
        // arrived: the attack log does (hurt posts LivingAttackEvent before its immunity checks).
        AttackLog log = logAttacksOn(blaze);
        boolean cast;
        try {
            cast = cast(caster, freshFireState(), FIRE_FISTS_ID, 1f);
        } catch (RuntimeException | Error e) {
            log.close();
            throw e;
        }
        helper.assertTrue(cast, "setup: the cast must be accepted");

        helper.runAfterDelay(15, () -> {
            try {
                long fireHits = log.sources.stream().filter(s -> s.is(FireDamage.FIRE_BENDING)).count();
                helper.assertTrue(fireHits == 1,
                        "setup: the fireball must have reached the blaze exactly once, got " + fireHits
                                + " fire-bending attacks (otherwise 'no damage' proves nothing)");
                helper.assertTrue(blaze.getHealth() == startingHealth,
                        "a fire-immune blaze must take no damage from Fire Fists (health "
                                + startingHealth + " -> " + blaze.getHealth() + ")");
                helper.succeed();
            } finally {
                log.close();
            }
        });
    }
}
