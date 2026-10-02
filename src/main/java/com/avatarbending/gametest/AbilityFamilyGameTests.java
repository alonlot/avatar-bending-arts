package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.AbilityGameTestSupport.FIRE_FISTS_ID;
import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.AbilityGameTestSupport.cast;
import static com.avatarbending.gametest.AbilityGameTestSupport.spawnCaster;

/**
 * Plan 1D foundation task F5 (amendment 4, rulings R-INPUT / R-CAST): the server cast path's
 * family rules, driven through the real {@code AbilityCaster} via the shared harness.
 *
 * <p><b>No variant ability is registered in the shared registry yet</b> (and fake test-only
 * abilities must not be), so what is verifiable in game today is the learned-FAMILY gate on the
 * one real family (Fire Fists), unknown ids, and non-benders. The two rules that need an actual
 * variant - "a variant is refused until its family root is learned, then accepted" and "a variant
 * whose tier exceeds the player's is refused although the family is learned" - are covered by the
 * pure {@code CastRulesTest} / {@code AbilityFamilyTest} (which the caster delegates to) and gain
 * in-game coverage as soon as the first real variant lands. The equip-side refusal of a non-root
 * id is in {@code ScrollAndEquipGameTests}.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AbilityFamilyGameTests {

    private AbilityFamilyGameTests() {}

    private static BenderState unlearnedFireBender() {
        Abilities.bootstrap();
        BenderState state = new BenderState();
        state.forceElement(Element.FIRE);
        state.setTier(MasteryTier.NOVICE);
        return state;
    }

    /** The family gate: refused while the family is not learned, nothing spent; accepted after
     *  learning through the family path ({@code AbilityRegistry.learn}), which is what
     *  {@code /bending learn} and scrolls use. */
    @GameTest(template = "empty", batch = "abilityfamily")
    public static void castIsRefusedUntilTheFamilyIsLearnedThenAccepted(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        BenderState state = unlearnedFireBender();
        float chiBefore = state.chi().get();

        boolean refused = cast(caster, state, FIRE_FISTS_ID, 0f);
        helper.assertFalse(refused, "an ability whose family is not learned must be refused");
        helper.assertTrue(state.chi().get() == chiBefore, "a refused cast must spend no chi");
        helper.assertTrue(state.cooldowns().isReady(FIRE_FISTS_ID),
                "a refused cast must not start a cooldown");

        var learned = Abilities.REGISTRY.learn(state, FIRE_FISTS_ID);
        helper.assertTrue(learned.isPresent()
                        && learned.get().result() == BenderState.LearnResult.LEARNED,
                "setup: learning the Fire Fists family must succeed");

        boolean accepted = cast(caster, state, FIRE_FISTS_ID, 0f);
        helper.assertTrue(accepted, "once the family is learned the cast must be accepted");
        helper.assertTrue(state.chi().get() < chiBefore, "an accepted cast must spend chi");
        helper.assertFalse(state.cooldowns().isReady(FIRE_FISTS_ID),
                "an accepted cast must start the cooldown");
        helper.succeed();
    }

    /** m7: learned is not enough, the family must be the equipped one (the wheel's choice). Goes
     *  red if {@code CastRules.check} drops the NOT_EQUIPPED rule: the cast is then accepted. */
    @GameTest(template = "empty", batch = "abilityfamily")
    public static void castIsRefusedForALearnedButUnequippedFamily(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        BenderState state = AbilityGameTestSupport.freshFireState();
        state.restoreEquipped(""); // learned, nothing equipped
        float chiBefore = state.chi().get();

        helper.assertFalse(cast(caster, state, FIRE_FISTS_ID, 0f),
                "a learned family that is not equipped must be refused");
        helper.assertTrue(state.chi().get() == chiBefore, "a refused cast must spend no chi");
        helper.assertTrue(state.cooldowns().isReady(FIRE_FISTS_ID), "a refused cast must not start a cooldown");

        helper.assertTrue(state.equip(FIRE_FISTS_ID), "setup: equipping a learned family must work");
        helper.assertTrue(cast(caster, state, FIRE_FISTS_ID, 0f), "once equipped the cast must be accepted");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "abilityfamily")
    public static void unknownAbilityIdIsRefusedAndSpendsNothing(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        BenderState state = AbilityGameTestSupport.freshFireState();
        float chiBefore = state.chi().get();

        helper.assertFalse(cast(caster, state, "avatarbending:no_such_ability", 0f),
                "an id that is not registered must be refused");
        helper.assertFalse(cast(caster, state, "", 1f), "an empty id must be refused");
        helper.assertTrue(state.chi().get() == chiBefore, "refused casts must spend no chi");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "abilityfamily")
    public static void nonBenderCastIsRefused(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        Abilities.bootstrap();
        BenderState state = new BenderState(); // Element.NONE
        state.restoreLearned(java.util.Set.of(FIRE_FISTS_ID)); // even with a (forged) learned set
        float chiBefore = state.chi().get();

        helper.assertFalse(cast(caster, state, FIRE_FISTS_ID, 0f),
                "a non-bender must never cast");
        helper.assertTrue(state.chi().get() == chiBefore, "a refused cast must spend no chi");
        helper.succeed();
    }

    /** A non-finite charge from a hostile client is treated as 0 (the cast still goes through,
     *  at an uncharged cost), not propagated into chi maths. */
    @GameTest(template = "empty", batch = "abilityfamily")
    public static void nonFiniteChargeIsTreatedAsUncharged(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        BenderState state = AbilityGameTestSupport.freshFireState();
        float chiBefore = state.chi().get();
        float baseCost = Abilities.FIRE_FISTS.chiCost();

        boolean ok = cast(caster, state, FIRE_FISTS_ID, Float.NaN);

        helper.assertTrue(ok, "a NaN charge must be clamped, not refused");
        helper.assertTrue(Math.abs((chiBefore - state.chi().get()) - baseCost) < 0.001f,
                "a NaN charge must cost the uncharged amount (spent "
                        + (chiBefore - state.chi().get()) + ", expected " + baseCost + ")");
        helper.succeed();
    }

    /**
     * Chi is billed for charge only to abilities that use it ({@code Ability.usesCharge()}): Fire
     * Fists at charge 1 costs double, Fire Blade (which ignores charge) costs its base price however
     * long the key was held. Red if {@code AbilityCaster.tryCast} stops going through
     * {@code CastRules.effectiveCharge} (Fire Blade is then billed double), or if FireFists loses its
     * {@code usesCharge} override (Fire Fists is then billed base).
     */
    @GameTest(template = "empty", batch = "abilityfamily")
    public static void chiIsBilledForChargeOnlyToAbilitiesThatUseIt(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer fists = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        ServerPlayer blade = spawnCaster(helper, 8, 1, 2, 0f, 0f);
        BenderState fistsState = AbilityGameTestSupport.freshFireState();
        BenderState bladeState = AbilityGameTestSupport.freshFireState(
                com.avatarbending.core.MasteryTier.ADEPT, "avatarbending:fire_blade");
        float fistsChi = fistsState.chi().get(), bladeChi = bladeState.chi().get();
        float fistsBase = Abilities.FIRE_FISTS.chiCost();
        float bladeBase = Abilities.REGISTRY.get("avatarbending:fire_blade").orElseThrow().chiCost();

        helper.assertTrue(cast(fists, fistsState, FIRE_FISTS_ID, 1f), "setup: the fully charged fists must be accepted");
        helper.assertTrue(cast(blade, bladeState, "avatarbending:fire_blade", 1f), "setup: the blade must be accepted");

        helper.assertTrue(Math.abs((fistsChi - fistsState.chi().get()) - 2f * fistsBase) < 0.001f,
                "a fully charged Fire Fists must cost double (spent " + (fistsChi - fistsState.chi().get()) + ")");
        helper.assertTrue(Math.abs((bladeChi - bladeState.chi().get()) - bladeBase) < 0.001f,
                "Fire Blade ignores charge so a full hold must cost its base price (spent "
                        + (bladeChi - bladeState.chi().get()) + ", base " + bladeBase + ")");
        helper.succeed();
    }
}
