package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.ability.water.ArmBinding;
import com.avatarbending.ability.water.WaterAbility;
import com.avatarbending.ability.water.WaterCast;
import com.avatarbending.ability.water.WaterPlanHooks;
import com.avatarbending.config.WaterConfig;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.WaterAbilityIds;
import com.avatarbending.core.water.WaterCastRules;
import com.avatarbending.core.water.WaterChiSampler;
import com.avatarbending.core.water.WaterPassives;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.core.water.WaterProfile;
import com.avatarbending.core.water.WaterProfiles;
import com.avatarbending.gametest.AbilityGameTestSupport;
import com.avatarbending.server.AbilityCaster;
import com.avatarbending.server.CastGates;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.concurrent.atomic.AtomicInteger;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/** The CastGates hook, water's gate, per-cast power and the water chi branch, on real players. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterCastPathGameTests {
    private WaterCastPathGameTests() {}

    /**
     * An UNREGISTERED probe (never added to the shared registry): lets the gate be tested before
     * any family exists. Tasks 8-16 register the real families; a probe never shadows them.
     */
    private static final class Probe extends WaterAbility {
        Probe(String name, AbilityVariant v) { super(new Spec(name, v, 5f, 10, WaterPhase.LIQUID)); }
        @Override protected void run(AbilityContext ctx, WaterCast.Power power) {}
    }

    private static final Probe STREAM = new Probe("stream_the_water", AbilityVariant.PRIMARY);
    private static final Probe KICK = new Probe("water_whip_kick", AbilityVariant.SHIFT);
    private static final Probe BULLET = new Probe("water_bullet", AbilityVariant.PRIMARY);
    private static final Probe BLOOD = new Probe("bloodbending", AbilityVariant.PRIMARY);

    private static AbilityContext ctxOf(ServerPlayer p, BenderState s, String abilityName) {
        return new AbilityContext(p, s, 0f, new ResourceLocation(WaterAbilityIds.id(abilityName)));
    }

    // ------------------------------------------------------------------ water's gate

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void gateAllowsWithASourceAndRefusesWithout(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 2, 5, 3, 6);
        ServerPlayer near = caster(h, 2, 1, 2, 0f, 0f);
        BenderState s1 = water(near, MasteryTier.NOVICE, "stream_the_water");
        CastGates.Verdict ok = CastGates.check(near, s1, STREAM, 0f);
        h.assertTrue(ok.allowed(), "a pool within reach must allow Stream the Water");
        h.assertTrue(ok.costMultiplier() > 0f, "cost multiplier must be positive");

        // Well above the real terrain surface (the plot is underground, with aquifers within 8 of y+30).
        ServerPlayer far = caster(h, 14, com.avatarbending.gametest.AbilityGameTestSupport.relYAboveSurface(h, 14, 10, 12),
                10, 0f, 0f);
        BenderState s2 = water(far, MasteryTier.NOVICE, "stream_the_water");
        CastGates.Verdict none = CastGates.check(far, s2, STREAM, 0f);
        h.assertFalse(none.allowed(), "no water in range must refuse; scan saw "
                + com.avatarbending.core.water.WaterSourceScanner.scan(far, 8).kinds() + " at " + far.blockPosition());
        h.assertTrue(WaterCastRules.DENY_NO_SOURCE.equals(none.denyKey()), "reason must be no_source, got " + none.denyKey());
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void armsBoundRefusesArmsButNotTheWaterKick(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 2, 5, 3, 6);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "stream_the_water", "water_whip");
        ArmBinding.bind(caster, 200);
        h.assertTrue(ArmBinding.isBound(caster), "setup: arms must be bound");
        h.assertFalse(CastGates.check(caster, state, STREAM, 0f).allowed(), "arm bending must be refused while bound");
        h.assertTrue(CastGates.check(caster, state, KICK, 0f).allowed(), "the water kick (D6) is lower-body bending");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_ECLIPSE)
    public static void eclipseRefusesAndCollapsesTheChiBranch(GameTestHelper h) {
        eclipseNight(h);
        floor(h, Blocks.STONE);
        pool(h, 2, 5, 3, 6);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "stream_the_water");
        CastGates.Verdict v = CastGates.check(caster, state, STREAM, 1f);
        h.assertFalse(v.allowed(), "a lunar eclipse must refuse waterbending");
        h.assertTrue(WaterCastRules.DENY_ECLIPSE.equals(v.denyKey()), "reason must be the eclipse");

        state.chi().spend(50f);
        float before = state.chi().get();
        BenderCapability.tickPlayer(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, caster));
        h.assertTrue(state.chi().get() == before,
                "no chi regenerates for a waterbender during an eclipse (" + before + " -> " + state.chi().get() + ")");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void waterChiRegenGoesThroughTheWaterSampler(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE);
        state.chi().spend(50f);
        float before = state.chi().get();
        // caster.tickCount is 0 (the level never ticked this player), so the %10 branch runs once.
        float expected = Math.min(state.chi().getMax(),
                before + WaterChiSampler.BASE_REGEN_PER_TICK * 10 * WaterChiSampler.multiplierFor(caster));

        BenderCapability.tickPlayer(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, caster));

        h.assertTrue(Math.abs(state.chi().get() - expected) < 1e-3f,
                "water regen must be WaterChiSampler's (expected " + expected + ", got " + state.chi().get() + ")");
        h.assertTrue(state.chi().get() > before, "ordinary-day water regen must add chi");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_FULL_MOON)
    public static void fullMoonCutsTheCostAndPushPullCutsItAgainForOffence(GameTestHelper h) {
        fullMoonNight(h);
        floor(h, Blocks.STONE);
        pool(h, 2, 5, 3, 6);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "water_bullet", "stream_the_water");
        float moon = CastGates.check(caster, state, BULLET, 0f).costMultiplier();
        h.assertTrue(moon < 0.6f, "a full-moon night must roughly halve the cost, got " + moon);

        WaterCast.openPushPullWindow(caster);
        float offence = CastGates.check(caster, state, BULLET, 0f).costMultiplier();
        float defence = CastGates.check(caster, state, STREAM, 0f).costMultiplier();
        h.assertTrue(Math.abs(offence - moon * WaterPassives.pushPullCostMultiplier(true)) < 1e-4f,
                "an offensive cast inside the push-pull window is cheaper still (" + moon + " -> " + offence + ")");
        h.assertTrue(Math.abs(defence - moon) < 1e-4f, "a non-offensive cast gets no push-pull discount, got " + defence);
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void bloodbendingNeedsTheFullMoon(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "bloodbending");
        CastGates.Verdict v = CastGates.check(caster, state, BLOOD, 0f);
        h.assertFalse(v.allowed(), "bloodbending is refused off the full moon");
        h.assertTrue(WaterCastRules.DENY_NOT_FULL_MOON.equals(v.denyKey()), "reason must be not_full_moon, got " + v.denyKey());
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_BLOOD_OFF)
    public static void bloodbendingServerFlagRefusesEvenAtFullMoon(GameTestHelper h) {
        fullMoonNight(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "bloodbending");
        // In-memory override only (never the config file, which a reload could race); always restored.
        Boolean previous = WaterConfig.overrideBloodbendingEnabled(false);
        try {
            CastGates.Verdict v = CastGates.check(caster, state, BLOOD, 0f);
            h.assertFalse(v.allowed(), "the server flag must refuse bloodbending at full moon");
            h.assertTrue(WaterCastRules.DENY_BLOODBENDING_DISABLED.equals(v.denyKey()),
                    "reason must be bloodbending_disabled, got " + v.denyKey());
            WaterConfig.overrideBloodbendingEnabled(true);
            CastGates.Verdict on = CastGates.check(caster, state, BLOOD, 0f);
            h.assertTrue(on.allowed(), "with the flag on, full moon allows bloodbending (got " + on.denyKey() + ")");
        } finally {
            WaterConfig.overrideBloodbendingEnabled(previous);
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ per-cast power

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void emotionalSpreadIsInDegreesAndNeverExceedsTwelve(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "stream_the_water");
        WaterCast.Power healthy = WaterCast.power(ctxOf(caster, state, "stream_the_water"), STREAM);
        h.assertTrue(healthy.spreadDegrees() == 0f, "a healthy bender aims true, got " + healthy.spreadDegrees());

        caster.setHealth(1f);
        WaterCast.Power desperate = WaterCast.power(ctxOf(caster, state, "stream_the_water"), STREAM);
        float expected = WaterPassives.emotionalAccuracyPenalty(caster.getHealth() / caster.getMaxHealth());
        h.assertTrue(desperate.spreadDegrees() > 0f, "a desperate bender's aim degrades");
        h.assertTrue(Math.abs(desperate.spreadDegrees() - expected) < 1e-4f,
                "Plan A already returns degrees; no further scaling (expected " + expected + ", got " + desperate.spreadDegrees() + ")");
        h.assertTrue(desperate.spreadDegrees() <= WaterPassives.MAX_ACCURACY_PENALTY_DEGREES,
                "spread is capped at 12 degrees, got " + desperate.spreadDegrees());
        h.assertTrue(desperate.scale() > healthy.scale(), "emotional state grows constructs");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void anOffensiveCastConsumesThePushPullWindowAndHitsHarder(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "stream_the_water", "water_bullet");
        WaterCast.openPushPullWindow(caster);
        h.assertTrue(WaterCast.pushPullOpen(caster), "setup: window open");

        WaterCast.Power calm = WaterCast.power(ctxOf(caster, state, "stream_the_water"), STREAM);
        h.assertTrue(calm.damageMultiplier() == 1f, "a non-offensive cast is not boosted");
        h.assertTrue(WaterCast.pushPullOpen(caster), "a non-offensive cast leaves the window open");

        WaterCast.Power strike = WaterCast.power(ctxOf(caster, state, "water_bullet"), BULLET);
        h.assertTrue(strike.damageMultiplier() == WaterPassives.pushPullDamageMultiplier(true),
                "an offensive cast inside the window hits harder, got " + strike.damageMultiplier());
        h.assertFalse(WaterCast.pushPullOpen(caster), "the offensive cast closes the window");
        WaterProfile profile = WaterProfiles.get(caster);
        h.assertFalse(profile.pushPullWindowOpen(h.getLevel().getGameTime()), "and the closure is persisted");

        WaterCast.Power again = WaterCast.power(ctxOf(caster, state, "water_bullet"), BULLET);
        h.assertTrue(again.damageMultiplier() == 1f, "the boost is spent");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void phaseChangeLearnedMakesTheFreezeInstant(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer plain = caster(h, 2, 1, 2, 0f, 0f);
        BenderState a = water(plain, MasteryTier.NOVICE, "stream_the_water");
        h.assertFalse(WaterCast.power(ctxOf(plain, a, "stream_the_water"), STREAM).phaseChangeLearned(), "not learned");
        h.assertTrue(WaterCast.power(ctxOf(plain, a, "stream_the_water"), STREAM).freeze().setTicks() > 0,
                "a novice without Phase Change freezes slowly (D1)");

        ServerPlayer master = caster(h, 4, 1, 2, 0f, 0f);
        BenderState b = water(master, MasteryTier.MASTER, "stream_the_water", "phase_change");
        WaterCast.Power p = WaterCast.power(ctxOf(master, b, "stream_the_water"), STREAM);
        h.assertTrue(p.phaseChangeLearned() && p.freeze().setTicks() == 0, "Phase Change learned freezes instantly");
        h.assertTrue(WaterCast.freezeOf(master).setTicks() == 0, "freezeOf reads the owner's own state");
        h.succeed();
    }

    // ------------------------------------------------------------------ the CastGates hook in AbilityCaster

    /**
     * Drives the REAL {@code AbilityCaster.tryCast} with a probe gate installed on FIRE (water has no
     * registered ability yet, Tasks 8-16 add them; Fire Fists is the one registered ServerAbility).
     * Proves each part of the hook: a refusal spends nothing and runs nothing, the cost multiplier
     * scales the spend, the commit runs once and only after a successful spend, and the unlearned
     * allowance waives learned/equipped but nothing else. The previous FIRE gate (if any) is put back.
     */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void abilityCasterConsultsTheElementGate(GameTestHelper h) {
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = AbilityGameTestSupport.freshFireState();
        state.chi().setAbsolute(state.chi().getMax());
        final String id = AbilityGameTestSupport.FIRE_FISTS_ID;
        final float base = com.avatarbending.ability.Abilities.FIRE_FISTS.chiCost();
        AtomicInteger commits = new AtomicInteger();
        boolean[] allow = {false};
        float[] mult = {1f};
        boolean[] waive = {false};
        CastGates.Gate previousFireGate = CastGates.register(Element.FIRE, new CastGates.Gate() {
            @Override public CastGates.Verdict check(ServerPlayer p, BenderState s,
                                                     com.avatarbending.ability.ServerAbility a, float charge) {
                return allow[0] ? new CastGates.Verdict(true, mult[0], null, commits::incrementAndGet)
                        : CastGates.Verdict.deny("test.denied");
            }
            @Override public boolean permitsUnlearned(ServerPlayer p, BenderState s,
                                                      com.avatarbending.ability.ServerAbility a) {
                return waive[0];
            }
        });
        try {
            // 1. refusal: no spend, no cooldown, no commit
            float full = state.chi().get();
            h.assertFalse(AbilityCaster.tryCast(caster, state, id, 0f), "a denying gate must refuse the cast");
            h.assertTrue(state.chi().get() == full, "a refused cast spends no chi");
            h.assertTrue(state.cooldowns().isReady(id), "a refused cast sets no cooldown");
            h.assertTrue(commits.get() == 0, "a refused cast commits nothing");

            // 2. allowed with a multiplier: spend is scaled, commit ran once
            allow[0] = true;
            mult[0] = 0.5f;
            h.assertTrue(AbilityCaster.tryCast(caster, state, id, 0f), "an allowing gate lets the cast through");
            h.assertTrue(Math.abs((full - state.chi().get()) - base * 0.5f) < 1e-4f,
                    "the verdict's cost multiplier scales the spend (spent " + (full - state.chi().get()) + ", base " + base + ")");
            h.assertTrue(commits.get() == 1, "the commit runs exactly once, got " + commits.get());

            // 3. not enough chi at the scaled price: refused, commit NOT run
            state.cooldowns().set(id, 0);
            state.chi().setAbsolute(base * 3f - 0.01f);
            mult[0] = 3f;
            h.assertFalse(AbilityCaster.tryCast(caster, state, id, 0f), "a multiplier that prices the cast out refuses it");
            h.assertTrue(commits.get() == 1, "the commit must not run when the spend fails");

            // 4. the unlearned allowance: learned+equipped waived, but cooldown is not
            BenderState stranger = new BenderState();
            stranger.forceElement(Element.FIRE);
            stranger.setTier(MasteryTier.NOVICE);
            mult[0] = 1f;
            waive[0] = false;
            h.assertFalse(AbilityCaster.tryCast(caster, stranger, id, 0f), "an unlearned family is refused by default");
            waive[0] = true;
            h.assertTrue(AbilityCaster.tryCast(caster, stranger, id, 0f), "the gate's allowance admits one unlearned cast");
            h.assertFalse(AbilityCaster.tryCast(caster, stranger, id, 0f), "the waived cast still honours the cooldown");
        } finally {
            CastGates.restore(Element.FIRE, previousFireGate); // whatever was there before, not "none"
        }
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void theRiteAllowanceOnlyAdmitsTheCounterWhileArmed(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "stream_the_water");
        Probe counter = new Probe("phase_change_counter", AbilityVariant.MODIFIER);
        com.avatarbending.server.CastGates.Gate gate = new com.avatarbending.ability.water.WaterCastGate();
        h.assertFalse(gate.permitsUnlearned(caster, state, counter), "inert hook: rite not armed");
        // Restore whatever rite was installed (the real one from the world lane), never null it.
        WaterPlanHooks.Rite previousRite = WaterPlanHooks.rite();
        WaterPlanHooks.setRite(new WaterPlanHooks.Rite() {
            @Override public boolean isRiteArmed(net.minecraft.server.level.ServerLevel l, ServerPlayer p) { return true; }
            @Override public void completeCounter(net.minecraft.server.level.ServerLevel l, ServerPlayer p) {}
        });
        try {
            h.assertTrue(gate.permitsUnlearned(caster, state, counter), "armed rite permits the counter unlearned");
            h.assertFalse(gate.permitsUnlearned(caster, state, STREAM), "but nothing else");
        } finally {
            WaterPlanHooks.setRite(previousRite);
        }
        h.succeed();
    }
}
