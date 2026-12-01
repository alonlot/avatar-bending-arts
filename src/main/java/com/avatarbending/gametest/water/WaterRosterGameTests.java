package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.water.WaterAbilities;
import com.avatarbending.ability.water.WaterAbility;
import com.avatarbending.ability.water.WaterStrikes;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.IceMeltData;
import com.avatarbending.core.water.LunarCalendar;
import com.avatarbending.core.water.WaterAbilityIds;
import com.avatarbending.core.water.WaterProfile;
import com.avatarbending.core.water.WaterProfiles;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/** The eclipse is total (spec 2.1): all 47 ids refused, nothing spent; ordinary days cast. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterRosterGameTests {
    private WaterRosterGameTests() {}

    private static String[] allRoots() {
        return WaterAbilityIds.FAMILIES.stream().map(WaterAbilityIds.Family::root).toArray(String[]::new);
    }

    private static void assertAllRefused(GameTestHelper h, ServerPlayer caster, BenderState state, String why) {
        List<WaterAbility> all = WaterAbilities.all();
        h.assertTrue(all.size() == 47, "setup: 47 water abilities registered, got " + all.size());
        for (WaterAbility a : all) {
            state.chi().setAbsolute(state.chi().getMax());
            float before = state.chi().get();
            boolean cast = cast(caster, state, WaterAbilityIds.name(a.id()), 1f);
            h.assertFalse(cast, why + ": " + a.id() + " must be refused");
            h.assertTrue(state.chi().get() == before, why + ": no chi spent on " + a.id());
            h.assertTrue(state.cooldowns().isReady(a.id()), why + ": no cooldown set on " + a.id());
        }
    }

    @GameTest(template = TEMPLATE, batch = BATCH_ECLIPSE)
    public static void everyFamilyIsRefusedDuringALunarEclipse(GameTestHelper h) {
        eclipseNight(h);
        floor(h, Blocks.GRASS_BLOCK);
        pool(h, 4, 4, 8, 8);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, allRoots());
        assertAllRefused(h, caster, state, "lunar eclipse");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void aKoiStrippedBenderCannotBendAtAll(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.GRASS_BLOCK);
        pool(h, 4, 4, 8, 8);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, allRoots());
        WaterProfile profile = WaterProfiles.get(caster);
        profile.setEclipseStrippedUntilDay(LunarCalendar.dayIndex(h.getLevel().getDayTime()) + 30);
        WaterProfiles.save(caster, profile);
        assertAllRefused(h, caster, state, "koi-stripped (spec section 6)");
        h.succeed();
    }

    /**
     * Positive control: on an ordinary day with water at hand every root except bloodbending
     * (full moon only) casts. The casts queue strikes and make constructs, so the test waits for
     * the strike queue to drain, then removes every entity, melt entry and block it caused.
     */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 120)
    public static void everyRootCastsOnAnOrdinaryDay(GameTestHelper h) {
        ordinaryDay(h);
        WaterWorldTestSupport.seal(h, true);
        floor(h, Blocks.GRASS_BLOCK);
        for (int x = 0; x < WIDTH; x++) for (int z = 0; z < DEPTH; z++) {
            for (int y = 1; y <= 5; y++) h.setBlock(x, y, z, Blocks.AIR);
            h.setBlock(x, 6, z, Blocks.STONE);
        }
        pool(h, 4, 4, 8, 8);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, allRoots());
        for (WaterAbilityIds.Family f : WaterAbilityIds.FAMILIES) {
            if (f.root().equals(WaterAbilityIds.BLOODBENDING)) continue;   // full moon only
            state.chi().setAbsolute(state.chi().getMax());
            h.assertTrue(cast(caster, state, f.root(), 0f), f.root() + " must be castable on an ordinary day");
        }
        // Let every queued strike land (none waits longer than MAX_DELAY_TICKS), then clean up.
        h.runAfterDelay(WaterStrikes.MAX_DELAY_TICKS + 5, () -> {
            ServerLevel level = h.getLevel();
            for (Entity e : level.getEntities((Entity) null, testBox(h), x -> !(x instanceof Player))) e.discard();
            // Only this cell's melt entries: the queue is shared with tests running beside this one.
            IceMeltData melts = IceMeltData.get(level);
            for (int x = 0; x < WIDTH; x++) for (int y = 0; y <= 6; y++) for (int z = 0; z < DEPTH; z++) {
                melts.cancel(h.absolutePos(new BlockPos(x, y, z)));
            }
            for (int x = 0; x < WIDTH; x++) for (int z = 0; z < DEPTH; z++) {
                for (int y = 1; y <= 5; y++) h.setBlock(x, y, z, Blocks.AIR);
            }
            h.succeed();
        });
    }
}
