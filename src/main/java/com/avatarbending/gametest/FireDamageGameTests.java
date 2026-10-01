package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.fire.FireDamage;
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

/**
 * Plan 1D Amendment 1 / task F1: fire bending deals real fire damage
 * ({@link FireDamage#FIRE_BENDING}, in {@code minecraft:is_fire}), so vanilla's fire rules apply
 * to it. Each test casts Fire Fists through the shared cast harness
 * ({@link AbilityGameTestSupport}: the real {@code AbilityCaster}, same "empty" template and lane geometry: caster at
 * (2,1,2) looking +Z, mob at (2,1,6)).
 *
 * <p>All three go red if {@code FireFists} deals {@code damageSources().playerAttack(...)}
 * instead of {@link FireDamage#source}: the recorded source is then not in {@code is_fire}, and
 * both the Fire-Resistant zombie and the blaze take the hit.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class FireDamageGameTests {

    private FireDamageGameTests() {}

    @GameTest(template = "empty")
    public static void fireFistsDamageIsFireTyped(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 6));
        float startingHealth = target.getHealth();

        boolean cast = cast(caster, freshFireState(), FIRE_FISTS_ID, 0f);

        helper.assertTrue(cast, "setup: the cast must be accepted");
        helper.assertTrue(target.getHealth() < startingHealth,
                "Fire Fists must damage a zombie on the look vector");
        DamageSource source = target.getLastDamageSource();
        helper.assertTrue(source != null, "the zombie must have recorded a damage source");
        helper.assertTrue(source.is(DamageTypeTags.IS_FIRE),
                "Fire Fists damage must be in minecraft:is_fire, got " + source.type().msgId());
        helper.assertTrue(source.is(FireDamage.FIRE_BENDING),
                "Fire Fists damage must be avatarbending:fire_bending, got "
                        + source.type().msgId());
        helper.assertTrue(source.getEntity() == caster,
                "the causing entity must be the bending player (kill credit, aggro, death message)");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fireResistanceNegatesFireFists(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 6));
        target.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 60));
        float startingHealth = target.getHealth();
        helper.assertTrue(Targeting.raycastEntity(caster, 18.0) == target,
                "setup: the zombie must be on the caster's look vector, or 'no damage' proves nothing");

        boolean cast = cast(caster, freshFireState(), FIRE_FISTS_ID, 1f); // fully charged: 9 damage

        helper.assertTrue(cast, "setup: the cast must be accepted");
        helper.assertTrue(target.getHealth() == startingHealth,
                "a zombie with Fire Resistance must take no damage from Fire Fists (health "
                        + startingHealth + " -> " + target.getHealth() + ")");
        helper.assertTrue(target.isOnFire(),
                "the zombie must still have been hit and set alight (Fire Resistance stops the "
                        + "damage, not the hit)");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blazeIsImmuneToFireFists(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity blaze = helper.spawnWithNoFreeWill(EntityType.BLAZE, new BlockPos(2, 1, 6));
        float startingHealth = blaze.getHealth();
        helper.assertTrue(Targeting.raycastEntity(caster, 18.0) == blaze,
                "setup: the blaze must be on the caster's look vector, or 'no damage' proves nothing");

        boolean cast = cast(caster, freshFireState(), FIRE_FISTS_ID, 1f);

        helper.assertTrue(cast, "setup: the cast must be accepted");
        helper.assertTrue(blaze.getHealth() == startingHealth,
                "a fire-immune blaze must take no damage from Fire Fists (health "
                        + startingHealth + " -> " + blaze.getHealth() + ")");
        helper.succeed();
    }
}
