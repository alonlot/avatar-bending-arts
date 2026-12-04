package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.config.CombatConfig;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.combat.HitReaction;
import com.avatarbending.core.combat.ReactionPhase;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.server.combat.HitReactions;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Fight-feel SPEC 2.3 (earth reactions): a heavy earth hit knocks the target down, a light one flinches, a
 * thrown tap rock skids. The reaction replaces the raw knockback the rocks used to apply.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthReactionGameTests {
    private static final String BATCH = "earth_reactions";

    private EarthReactionGameTests() {}

    @AfterBatch(batch = BATCH)
    public static void restore(ServerLevel level) {
        CombatConfig.overrideDownTicks(null);
        HitReactions.clearAll();
    }

    private static EarthBlockConstruct rock(GameTestHelper h, ServerPlayer owner, double z) {
        return EarthBlockConstruct.create(h.getLevel(), EarthEntities.EARTH_BLOCK.get(), owner,
                h.absoluteVec(new Vec3(8.5, 5.4, z)), Blocks.GRANITE.defaultBlockState(), "avatarbending:earth_fists", 60);
    }

    // Red if a heavy earth rock stops knocking the target down (it must be thrown, then lie down).
    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 80)
    public static void aHeavyEarthRockKnocksTheTargetDown(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        CombatConfig.overrideDownTicks(24);
        ServerPlayer owner = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 10));
        double z0 = husk.getZ();
        rock(h, owner, 4.5).damage(10f, 0).reaction(HitReaction.KNOCKDOWN).fly(new Vec3(0, 0, 1.0));
        boolean[] down = {false};
        h.onEachTick(() -> {
            ReactionPhase p = HitReactions.phase(husk);
            if (p == ReactionPhase.DOWN || p == ReactionPhase.SLIDE || p == ReactionPhase.AIRBORNE) down[0] = true;
            if (down[0] && husk.getZ() - z0 > 2.0) h.succeed();
            if (h.getTick() > 60) h.fail("heavy hit: down=" + down[0] + " moved " + (husk.getZ() - z0));
        });
    }

    // Red if a light earth hit knocks down or incapacitates instead of flinching.
    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 80)
    public static void aLightEarthRockOnlyFlinchesTheTarget(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer owner = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 10));
        rock(h, owner, 4.5).damage(3f, 0).reaction(HitReaction.FLINCH).fly(new Vec3(0, 0, 1.0));
        boolean[] flinched = {false};
        h.onEachTick(() -> {
            ReactionPhase p = HitReactions.phase(husk);
            if (p == ReactionPhase.FLINCH) flinched[0] = true;
            h.assertFalse(HitReactions.isDown(husk), "a light earth hit never knocks down");
            if (h.getTick() > 40) {
                if (flinched[0]) h.succeed(); else h.fail("a light hit must flinch");
            }
        });
    }

    // Red if the tapped Earth Fists rock goes back to raw knockback instead of a skid.
    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 100)
    public static void aTappedEarthFistsRockSkidsTheTarget(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_fists");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 10));
        h.assertTrue(EarthTestSupport.cast(caster, "earth_fists", 0f), "the cast must be accepted");
        boolean[] skid = {false};
        h.onEachTick(() -> {
            if (HitReactions.phase(husk) == ReactionPhase.SKID) skid[0] = true;
            h.assertFalse(HitReactions.isDown(husk), "a tapped rock is a skid, not a knockdown");
            if (h.getTick() > 70) {
                if (skid[0]) h.succeed(); else h.fail("the tapped rock must skid the target");
            }
        });
    }

    // Red if a rock column launch stops being a knockdown (the column lifts, the reaction throws them down).
    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 120)
    public static void aRockColumnLaunchKnocksTheTargetDown(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        CombatConfig.overrideDownTicks(24);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "rock_column");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 10));
        h.assertTrue(EarthTestSupport.cast(caster, "rock_column", 0f), "the cast must be accepted");
        boolean[] down = {false};
        h.onEachTick(() -> {
            if (HitReactions.isDown(husk)) down[0] = true;
            if (h.getTick() > 60) {
                if (down[0]) h.succeed(); else h.fail("the column launch must knock the target down");
            }
        });
    }
}
