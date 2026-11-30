package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.water.WaterSoundCues;
import com.avatarbending.core.water.WaterDamage;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/** R-D4: water bending damage is its own type — not fire, not drowning, not freezing. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterDamageGameTests {
    private WaterDamageGameTests() {}

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void waterBendingDamageIsItsOwnTypeAndIgnoresFireResistance(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        // A husk does not burn in daylight, so the recorded source is not overwritten by sun fire.
        LivingEntity target = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 6));
        target.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 1200));
        float before = target.getHealth();

        boolean hurt = target.hurt(WaterDamage.source(caster), 4f);

        h.assertTrue(hurt && target.getHealth() < before,
                "water must hurt a fire-resistant husk (" + before + " -> " + target.getHealth() + ")");
        DamageSource s = target.getLastDamageSource();
        h.assertTrue(s != null && s.is(WaterDamage.WATER_BENDING),
                "recorded source must be avatarbending:water_bending, got " + (s == null ? "null" : s.type().msgId()));
        h.assertFalse(s.is(DamageTypeTags.IS_FIRE), "water bending must not be in is_fire");
        h.assertFalse(s.is(DamageTypeTags.IS_DROWNING), "water bending must not be in is_drowning");
        h.assertFalse(s.is(DamageTypeTags.IS_FREEZING), "water bending must not be in is_freezing");
        h.assertFalse(s.is(DamageTypeTags.IS_PROJECTILE), "water bending must not be in is_projectile");
        h.assertTrue(s.getEntity() == caster, "the bender must be the causing entity");
        h.succeed();
    }

    /**
     * The vanilla fallback of {@link WaterSoundCues#resolve}. Fix batch I7: this must keep passing
     * once Plan B registers the real water sounds, so the fallback is proven on an id that can
     * never be registered, and every real cue is checked against the registry as it is: a
     * registered cue resolves to its own event, an unregistered one to its vanilla fallback.
     */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void unregisteredCueFallsBackToVanilla(GameTestHelper h) {
        ResourceLocation probe = new ResourceLocation(AvatarBending.MODID, "water.never_registered_fallback_probe");
        h.assertFalse(ForgeRegistries.SOUND_EVENTS.containsKey(probe), "setup: the probe id must be unregistered");
        h.assertTrue(WaterSoundCues.resolve(probe, SoundEvents.PLAYER_SPLASH) == SoundEvents.PLAYER_SPLASH,
                "an unregistered water cue must resolve to its vanilla fallback");

        for (WaterSoundCues.Cue cue : WaterSoundCues.Cue.values()) {
            SoundEvent got = WaterSoundCues.resolve(cue);
            SoundEvent expected = ForgeRegistries.SOUND_EVENTS.containsKey(cue.id())
                    ? ForgeRegistries.SOUND_EVENTS.getValue(cue.id())
                    : WaterSoundCues.fallbackOf(cue);
            h.assertTrue(got == expected, cue.id() + " must resolve to " + expected.getLocation()
                    + " (registered: " + ForgeRegistries.SOUND_EVENTS.containsKey(cue.id()) + "), got " + got.getLocation());
        }
        h.succeed();
    }
}
