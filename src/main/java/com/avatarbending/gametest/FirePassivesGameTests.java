package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.BreathOfFireHandler;
import com.avatarbending.core.fire.FanTheFlameHandler;
import com.avatarbending.core.fire.FireChiSampler;
import com.avatarbending.core.fire.FireDamage;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.AbilityGameTestSupport.FIRE_FISTS_ID;
import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.AbilityGameTestSupport.cast;
import static com.avatarbending.gametest.AbilityGameTestSupport.freshFireState;
import static com.avatarbending.gametest.AbilityGameTestSupport.newDetachedServerPlayer;
import static com.avatarbending.gametest.AbilityGameTestSupport.spawnCaster;

/**
 * Plan 1D Tasks 3-5: headless checks of the fire passives that need a level - Breath of Fire,
 * the chi regeneration wiring, FireDamage.scale and Fan the Flame. Players are the harness's
 * detached ServerPlayers; each handler is driven through its REAL production entry point (the
 * same method the Forge bus calls), with a hand-built {@link TickEvent.PlayerTickEvent}.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class FirePassivesGameTests {

    private FirePassivesGameTests() {}

    private static ServerPlayer playerWithElement(GameTestHelper helper, Element element) {
        ServerPlayer player = newDetachedServerPlayer(helper);
        BenderData.of(player).resolve().orElseThrow().state().forceElement(element);
        return player;
    }

    private static TickEvent.PlayerTickEvent endTick(ServerPlayer player) {
        return new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player);
    }

    // ------------------------------------------------------------------
    // Task 3: Breath of Fire
    // ------------------------------------------------------------------

    /** Goes red if resistFreezing does not clear the freeze counter for a firebender. */
    @GameTest(template = "empty", batch = "firepassives")
    public static void breathOfFireClearsFreezingForAFirebender(GameTestHelper helper) {
        ServerPlayer firebender = playerWithElement(helper, Element.FIRE);
        firebender.setTicksFrozen(120);

        helper.assertTrue(BreathOfFireHandler.isActive(firebender),
                "an awakened firebender has Breath of Fire");
        BreathOfFireHandler.resistFreezing(endTick(firebender));

        helper.assertTrue(firebender.getTicksFrozen() == 0,
                "a firebender's freeze ticks must be cleared (was 120, now "
                        + firebender.getTicksFrozen() + ")");
        helper.succeed();
    }

    /** Goes red if the passive is applied to everyone, not only firebenders. */
    @GameTest(template = "empty", batch = "firepassives")
    public static void breathOfFireDoesNotProtectOtherElementsOrNonBenders(GameTestHelper helper) {
        ServerPlayer water = playerWithElement(helper, Element.WATER);
        ServerPlayer plain = playerWithElement(helper, Element.NONE);
        water.setTicksFrozen(120);
        plain.setTicksFrozen(120);

        helper.assertFalse(BreathOfFireHandler.isActive(water), "a waterbender is not warmed");
        helper.assertFalse(BreathOfFireHandler.isActive(plain), "a non-bender is not warmed");
        BreathOfFireHandler.resistFreezing(endTick(water));
        BreathOfFireHandler.resistFreezing(endTick(plain));

        helper.assertTrue(water.getTicksFrozen() == 120, "a waterbender still freezes");
        helper.assertTrue(plain.getTicksFrozen() == 120, "a non-bender still freezes");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Task 4: fire chi conditions wired into BenderCapability.tickPlayer
    // ------------------------------------------------------------------

    /**
     * A firebender regenerates ten ticks' worth of chi, scaled by FireChiSampler's multiplier, on a
     * sample tick - and nothing on the ticks in between. Goes red if tickPlayer still applies the
     * flat {@code tick(0.25, 1.0)} to fire, or if the 10-tick throttle is lost. (tickCount stays off
     * multiples of 20 so BenderCapability's periodic client sync, which needs a connection, is
     * not triggered.)
     */
    @GameTest(template = "empty", batch = "firepassives")
    public static void firebenderChiRegeneratesThroughTheFireConditionsOnSampleTicks(GameTestHelper helper) {
        ServerPlayer player = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        var state = BenderData.of(player).resolve().orElseThrow().state();
        state.forceElement(Element.FIRE);

        state.chi().setAbsolute(10f);
        player.tickCount = 11; // not a sample tick
        BenderCapability.tickPlayer(endTick(player));
        helper.assertTrue(state.chi().get() == 10f,
                "no chi may regenerate between samples (got " + state.chi().get() + ")");

        float multiplier = FireChiSampler.multiplierFor(player);
        helper.assertTrue(multiplier > 0f,
                "setup: the test world must not be in a solar eclipse (multiplier " + multiplier + ")");
        player.tickCount = 10; // a sample tick
        BenderCapability.tickPlayer(endTick(player));
        float expected = 10f + FireChiSampler.BASE_REGEN_PER_TICK * 10 * multiplier;
        helper.assertTrue(Math.abs(state.chi().get() - expected) < 0.01f,
                "a sample tick must regenerate 10 ticks of base regen x the fire multiplier (expected "
                        + expected + ", got " + state.chi().get() + ")");
        helper.succeed();
    }

    /**
     * The flat default chi regeneration (the chi tick's final branch) still pays 0.25 chi on every
     * tick. Every element now has, or is getting, its own chi conditions (fire 1D, water Phase 2,
     * earth Phase 3, air Plan 4B Task 7), so no element is left to serve as a control through
     * {@link BenderCapability#tickPlayer}: the fallback is pinned directly, and each element's own
     * wiring is tested by its lane (air: AirChiGameTests4B, AirChiWiringTest).
     */
    @GameTest(template = "empty", batch = "firepassives")
    public static void otherElementsKeepTheFlatPerTickChiRegeneration(GameTestHelper helper) {
        ServerPlayer player = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        var state = BenderData.of(player).resolve().orElseThrow().state();
        state.chi().setAbsolute(10f);
        BenderCapability.flatChiRegen(state.chi());
        helper.assertTrue(Math.abs(state.chi().get() - 10.25f) < 0.001f,
                "the flat default regenerates 0.25 chi on a tick (got " + state.chi().get() + ")");
        BenderCapability.flatChiRegen(state.chi());
        helper.assertTrue(Math.abs(state.chi().get() - 10.5f) < 0.001f,
                "and again on the next tick: every tick, not sampled (got " + state.chi().get() + ")");
        state.chi().setAbsolute(state.chi().getMax());
        BenderCapability.flatChiRegen(state.chi());
        helper.assertTrue(state.chi().get() == state.chi().getMax(), "never past the pool's maximum");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Task 5: FireDamage.scale and Fan the Flame
    // ------------------------------------------------------------------

    /**
     * Proper form and blue fire through the real {@link FireDamage#scale}. All calls happen in
     * the same tick, so the sun term cancels in the ratios. Goes red if scale ignores the
     * player's stance or the tier.
     */
    @GameTest(template = "empty", batch = "firepassives")
    public static void scaleAppliesProperFormAndBlueFire(GameTestHelper helper) {
        ServerPlayer player = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        player.setOnGround(true);
        player.setSprinting(false);
        float planted = FireDamage.scale(player, false, 10f);
        player.setSprinting(true);
        float sprinting = FireDamage.scale(player, false, 10f);
        player.setSprinting(false);
        float plantedMaster = FireDamage.scale(player, true, 10f);
        player.setOnGround(false);
        float airborne = FireDamage.scale(player, false, 10f);

        helper.assertTrue(planted > 0f, "setup: the test world must not be in a solar eclipse");
        helper.assertTrue(Math.abs(planted / sprinting - 1.25f / 0.8f) < 0.001f,
                "planted must hit 1.25/0.8 x harder than sprinting (planted " + planted
                        + ", sprinting " + sprinting + ")");
        helper.assertTrue(Math.abs(airborne - sprinting) < 0.001f,
                "an airborne (not on the ground) player is not planted");
        helper.assertTrue(Math.abs(plantedMaster / planted - 1.3f) < 0.001f,
                "a Master's blue fire adds 30% (novice " + planted + ", master " + plantedMaster + ")");
        helper.succeed();
    }

    /**
     * Fire Fists really uses FireDamage.scale: the fireball a Master who opted in to blue fire
     * launches carries 1.3x the damage of a Novice's identical cast, and a Master who did NOT opt
     * in gets no bonus at all (orange fire). Goes red if FireFists passes the unscaled curve
     * damage, or if the blue-fire bonus ignores the opt-in flag.
     */
    @GameTest(template = "empty", batch = "firepassives")
    public static void fireFistsDamageIsScaledByMastery(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer novice = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        ServerPlayer master = spawnCaster(helper, 10, 1, 2, 0f, 0f);
        ServerPlayer orangeMaster = spawnCaster(helper, 14, 1, 2, 0f, 0f);
        BenderState blueState = freshFireState(MasteryTier.MASTER, FIRE_FISTS_ID);
        blueState.setBlueFireEnabled(true);
        helper.assertTrue(cast(novice, freshFireState(MasteryTier.NOVICE, FIRE_FISTS_ID), FIRE_FISTS_ID, 0f),
                "setup: the novice cast must be accepted");
        helper.assertTrue(cast(master, blueState, FIRE_FISTS_ID, 0f),
                "setup: the master cast must be accepted");
        helper.assertTrue(cast(orangeMaster, freshFireState(MasteryTier.MASTER, FIRE_FISTS_ID), FIRE_FISTS_ID, 0f),
                "setup: the orange master cast must be accepted");

        var novices = ProjectileGameTestSupport.projectilesOf(helper, novice);
        var masters = ProjectileGameTestSupport.projectilesOf(helper, master);
        var orange = ProjectileGameTestSupport.projectilesOf(helper, orangeMaster);
        helper.assertTrue(novices.size() == 1 && masters.size() == 1 && orange.size() == 1,
                "each cast launches one fireball");
        float novDamage = novices.get(0).params().damage();
        float masDamage = masters.get(0).params().damage();
        float orangeDamage = orange.get(0).params().damage();
        helper.assertTrue(novDamage > 0f, "setup: the test world must not be in a solar eclipse");
        helper.assertTrue(Math.abs(masDamage / novDamage - 1.3f) < 0.001f,
                "a blue-fire Master's Fire Fists must deal 1.3x a Novice's (novice " + novDamage
                        + ", master " + masDamage + ")");
        helper.assertTrue(Math.abs(orangeDamage - novDamage) < 0.001f,
                "a Master who did not opt in to blue fire gets no bonus (novice " + novDamage
                        + ", orange master " + orangeDamage + ")");
        helper.succeed();
    }

    private static int fireBlocksInTestArea(GameTestHelper helper) {
        int count = 0;
        for (int x = 0; x < AbilityGameTestSupport.WIDTH; x++) {
            for (int y = 0; y < 6; y++) {
                for (int z = 0; z < AbilityGameTestSupport.DEPTH; z++) {
                    if (helper.getBlockState(new BlockPos(x, y, z)).is(BlockTags.FIRE)) count++;
                }
            }
        }
        return count;
    }

    /** A planks wall with one flame in front of it; the firebender stands nearby. */
    private static void buildBurningWall(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        for (int x = 3; x <= 7; x++) {
            for (int y = 1; y <= 3; y++) helper.setBlock(x, y, 6, Blocks.OAK_PLANKS);
        }
        helper.setBlock(5, 2, 5, Blocks.FIRE);
    }

    /**
     * A firebender near a flame spreads it: on a pulse tick between 1 and 2 NEW fire blocks
     * appear (the cap), on any other tick none. Goes red if the passive never ignites anything,
     * if the cap is lost, or if the 40-tick throttle is lost.
     */
    @GameTest(template = "empty", batch = "firepassives")
    public static void fanTheFlameSpreadsNearbyFireBoundedByTheBudget(GameTestHelper helper) {
        buildBurningWall(helper);
        ServerPlayer player = spawnCaster(helper, 5, 1, 3, 0f, 0f);
        BenderData.of(player).resolve().orElseThrow().state().forceElement(Element.FIRE);
        int before = fireBlocksInTestArea(helper);
        helper.assertTrue(before == 1, "setup: exactly one flame (got " + before + ")");

        player.tickCount = 41; // not a pulse tick
        FanTheFlameHandler.pulse(endTick(player));
        helper.assertTrue(fireBlocksInTestArea(helper) == before, "no spreading between pulses");

        player.tickCount = 40; // a pulse tick
        FanTheFlameHandler.pulse(endTick(player));
        int added = fireBlocksInTestArea(helper) - before;
        helper.assertTrue(added >= 1, "a pulse next to a flame and flammable planks must spread it");
        helper.assertTrue(added <= 2, "a pulse must place at most 2 new fires (placed " + added + ")");
        helper.succeed();
    }

    /** The passive belongs to firebenders only. Goes red if the element check is dropped. */
    @GameTest(template = "empty", batch = "firepassives")
    public static void fanTheFlameDoesNothingForOtherBenders(GameTestHelper helper) {
        buildBurningWall(helper);
        ServerPlayer water = spawnCaster(helper, 5, 1, 3, 0f, 0f);
        BenderData.of(water).resolve().orElseThrow().state().forceElement(Element.WATER);
        ServerPlayer plain = spawnCaster(helper, 6, 1, 3, 0f, 0f);
        int before = fireBlocksInTestArea(helper);

        water.tickCount = 40;
        plain.tickCount = 40;
        FanTheFlameHandler.pulse(endTick(water));
        FanTheFlameHandler.pulse(endTick(plain));

        helper.assertTrue(fireBlocksInTestArea(helper) == before,
                "only a firebender fans the flame (fires " + before + " -> "
                        + fireBlocksInTestArea(helper) + ")");
        helper.succeed();
    }

    /**
     * Fan the Flame obeys the {@code doFireTick} game rule: with it off a pulse next to a flame
     * places nothing; back on, the same pulse spreads (the control that proves the setup could
     * spread). The rule is restored in a finally. Goes red if
     * {@code FanTheFlameHandler.spread} drops its {@code mayScan(RULE_DOFIRETICK)} check.
     */
    @GameTest(template = "empty", batch = "firepassives")
    public static void fanTheFlameRespectsTheDoFireTickRule(GameTestHelper helper) {
        buildBurningWall(helper);
        ServerPlayer player = spawnCaster(helper, 5, 1, 3, 0f, 0f);
        BenderData.of(player).resolve().orElseThrow().state().forceElement(Element.FIRE);
        GameRules.BooleanValue rule = helper.getLevel().getGameRules().getRule(GameRules.RULE_DOFIRETICK);
        boolean previous = rule.get();
        int before = fireBlocksInTestArea(helper);
        try {
            rule.set(false, helper.getLevel().getServer());
            player.tickCount = 40;
            FanTheFlameHandler.pulse(endTick(player));
            helper.assertTrue(fireBlocksInTestArea(helper) == before,
                    "doFireTick=false: a pulse must not place fire (fires " + before + " -> "
                            + fireBlocksInTestArea(helper) + ")");

            rule.set(true, helper.getLevel().getServer());
            FanTheFlameHandler.pulse(endTick(player));
            helper.assertTrue(fireBlocksInTestArea(helper) > before,
                    "control: with doFireTick back on the same pulse must spread");
        } finally {
            rule.set(previous, helper.getLevel().getServer());
        }
        helper.succeed();
    }

    /**
     * Fan the Flame never lights a cell above an infiniburn block. Control first: a lone flame on a
     * stone floor spreads onto the floor cells beside it. Then the same flame on a NETHERRACK floor
     * (infiniburn_overworld): every neighbouring cell has netherrack below it and none is lit; the
     * cells above the flame cannot hold fire (nothing flammable, no sturdy floor), so the pulse
     * places exactly nothing. Goes red if {@code FanTheFlameHandler.spread} stops asking
     * {@code mayLight(infiniburnFloor, ...)} (permanent fire appears on the netherrack).
     */
    @GameTest(template = "empty", batch = "firepassives")
    public static void fanTheFlameSkipsCellsAboveInfiniburnBlocks(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        helper.setBlock(5, 1, 5, Blocks.FIRE);
        ServerPlayer player = spawnCaster(helper, 5, 1, 1, 0f, 0f);
        BenderData.of(player).resolve().orElseThrow().state().forceElement(Element.FIRE);
        player.tickCount = 40;
        FanTheFlameHandler.pulse(endTick(player));
        helper.assertTrue(fireBlocksInTestArea(helper) > 1,
                "control: on a stone floor the flame must spread to the floor beside it");

        buildFloor(helper, Blocks.NETHERRACK);
        helper.setBlock(5, 1, 5, Blocks.FIRE);
        helper.assertTrue(fireBlocksInTestArea(helper) == 1, "setup: exactly one flame on the netherrack");
        FanTheFlameHandler.pulse(endTick(player));
        helper.assertTrue(fireBlocksInTestArea(helper) == 1,
                "no fire may be spread onto netherrack (fires now " + fireBlocksInTestArea(helper) + ")");
        helper.succeed();
    }

    /**
     * Fan the Flame never lights a cell a living creature stands in (it would be set alight with
     * the bender's own cell as the worst case; the harness caster is not in the level, so a husk
     * stands in for the bender). The husk stands on the NORTH neighbour of the flame, the first cell
     * the scan tries; spreading still works elsewhere (control). Goes red if the occupancy check
     * ({@code mayLight(.., occupied)}) is dropped from {@code FanTheFlameHandler.spread}.
     */
    @GameTest(template = "empty", batch = "firepassives")
    public static void fanTheFlameNeverLightsACellACreatureStandsIn(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        helper.setBlock(5, 1, 5, Blocks.FIRE);
        helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(5, 1, 4));
        ServerPlayer player = spawnCaster(helper, 5, 1, 1, 0f, 0f);
        BenderData.of(player).resolve().orElseThrow().state().forceElement(Element.FIRE);
        player.tickCount = 40;
        FanTheFlameHandler.pulse(endTick(player));
        helper.assertTrue(!helper.getBlockState(new BlockPos(5, 1, 4)).is(BlockTags.FIRE),
                "the cell the husk stands in must not be lit");
        helper.assertTrue(fireBlocksInTestArea(helper) > 1,
                "control: the pulse still spreads to free cells");
        helper.succeed();
    }
}
