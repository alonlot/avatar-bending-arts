package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.CastResult;
import com.avatarbending.ability.CastRules;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthChiConditions;
import com.avatarbending.core.earth.JingMeter;
import com.avatarbending.server.AbilityCaster;
import com.avatarbending.world.earth.EarthCastBus;
import com.avatarbending.world.earth.EarthCastGate;
import com.avatarbending.world.earth.EarthChiSampler;
import com.avatarbending.world.earth.EarthPlayerTracker;
import com.avatarbending.world.earth.EarthWorldEdit;
import com.avatarbending.world.earth.SurveyorsChains;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Plan 3B Task 5: the earth cast gate through the real AbilityCaster, and earth chi regeneration. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthCastHookGameTests {
    private static final String EARTH_FISTS = "avatarbending:earth_fists";
    private static final Map<UUID, String> LAST_CAST = new ConcurrentHashMap<>();
    private static boolean listening;

    private EarthCastHookGameTests() {}

    private static synchronized void listenToBus() {
        if (listening) return;
        listening = true;
        EarthCastBus.addListener((p, id) -> LAST_CAST.put(p.getUUID(), id));
    }

    /** Encloses the 1x2 cell whose feet block is (x,y,z) on all six sides. */
    private static void enclose(GameTestHelper h, int x, int y, int z, Block block) {
        h.setBlock(x, y - 1, z, block);
        h.setBlock(x, y + 2, z, block);
        for (int dy = 0; dy <= 1; dy++) {
            h.setBlock(x - 1, y + dy, z, block);
            h.setBlock(x + 1, y + dy, z, block);
            h.setBlock(x, y + dy, z - 1, block);
            h.setBlock(x, y + dy, z + 1, block);
        }
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_cast_hook")
    public static void earthHookMetalEnclosureRefuses(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        enclose(h, 8, 5, 8, Blocks.IRON_BLOCK);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 0f);
        BenderState s = EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_fists");
        float chi = s.chi().get();
        s.equip(EARTH_FISTS);
        CastResult result = AbilityCaster.cast(caster, s, EARTH_FISTS, 0f);
        h.assertFalse(result.fired(), "a non-metalbender sealed in iron cannot bend");
        h.assertTrue(result.refusal() == CastRules.Refusal.GATE_DENIED
                        && EarthCastGate.NEGATED_KEY.equals(result.gateKey()),
                "the refusal must name the metal enclosure, got " + result.refusal() + " / " + result.gateKey());
        h.assertTrue(s.chi().get() == chi, "a refused cast spends no chi");
        h.assertTrue(s.cooldowns().isReady(EARTH_FISTS), "a refused cast sets no cooldown");
        h.assertTrue(EarthTestSupport.entities(h, com.avatarbending.entity.earth.EarthBlockConstruct.class).isEmpty(),
                "nothing is bent");
        h.succeed();
    }

    /** The gate is a canon condition, not a cost: creative free-bending is sealed in too (R-INT-3). */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_cast_hook")
    public static void earthHookMetalEnclosureRefusesInCreativeToo(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        enclose(h, 8, 5, 8, Blocks.IRON_BLOCK);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_fists");
        caster.getAbilities().instabuild = true;
        h.assertFalse(EarthTestSupport.cast(caster, "earth_fists", 0f), "creative does not bend through iron");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_cast_hook")
    public static void earthHookMetalbenderIsExempt(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        enclose(h, 8, 5, 8, Blocks.IRON_BLOCK);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 0f);
        EarthTestSupport.learnRaw(caster, MasteryTier.MASTER, EARTH_FISTS, EarthWorldEdit.METALBENDING_ID);
        boolean cast = EarthTestSupport.cast(caster, "earth_fists", 0f);
        h.assertTrue(cast, "a metalbender is exempt from iron enclosure");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_cast_hook")
    public static void earthHookPlatinumNegatesEveryone(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        enclose(h, 8, 5, 8, Blocks.NETHERITE_BLOCK);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 0f);
        EarthTestSupport.learnRaw(caster, MasteryTier.MASTER, EARTH_FISTS, EarthWorldEdit.METALBENDING_ID);
        boolean cast = EarthTestSupport.cast(caster, "earth_fists", 0f);
        h.assertFalse(cast, "no one bends inside platinum (netherite), not even a metalbender");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_cast_hook")
    public static void earthHookFleeingDoublesTheCost(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 4.5, 0f, 0f);
        BenderState s = EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_fists");
        JingMeter jing = EarthPlayerTracker.jing(caster);
        jing.tick(false, true);
        h.assertTrue(jing.fleeing(), "setup: the meter must register the flight");
        float chi = s.chi().get();
        boolean cast = EarthTestSupport.cast(caster, "earth_fists", 0f);
        h.assertTrue(cast, "a fleeing bender can still cast");
        float spent = chi - s.chi().get();
        h.assertTrue(Math.abs(spent - 12f) < 0.001f,
                "fleeing must double Earth Fists' 6 chi to 12, spent " + spent);
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_cast_hook", timeoutTicks = 80)
    public static void earthHookFullJingBoostsTheRelease(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        ServerPlayer plain = EarthTestSupport.caster(h, 3.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(plain, MasteryTier.NOVICE, "earth_fists");
        ServerPlayer patient = EarthTestSupport.caster(h, 12.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(patient, MasteryTier.NOVICE, "earth_fists");
        JingMeter jing = EarthPlayerTracker.jing(patient);
        for (int i = 0; i < 200_000 && !jing.full(); i++) jing.tick(true, false);
        h.assertTrue(jing.full(), "setup: standing still must fill the Jing meter");
        LivingEntity a = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 5, 10));
        LivingEntity b = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(12, 5, 10));
        float aStart = a.getHealth();
        float bStart = b.getHealth();

        EarthTestSupport.cast(plain, "earth_fists", 0f);
        EarthTestSupport.cast(patient, "earth_fists", 0f);

        h.assertFalse(jing.full(), "releasing an ability spends the full Jing");
        h.runAtTickTime(40, () -> {
            float plainDamage = aStart - a.getHealth();
            float jingDamage = bStart - b.getHealth();
            h.assertTrue(plainDamage > 0f, "setup: the plain punch must land");
            h.assertTrue(jingDamage > plainDamage,
                    "a release at full Jing must hit harder (plain " + plainDamage + ", jing " + jingDamage + ")");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_cast_hook")
    public static void earthHookFiresTheCastBus(GameTestHelper h) {
        listenToBus();
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 4.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_fists");
        JingMeter jing = EarthPlayerTracker.jing(caster);
        for (int i = 0; i < 50; i++) jing.tick(true, false);
        h.assertTrue(jing.value() > 0f, "setup: some Jing built up");
        EarthTestSupport.cast(caster, "earth_fists", 0f);
        h.assertTrue(EARTH_FISTS.equals(LAST_CAST.get(caster.getUUID())),
                "a successful earth cast must fire EarthCastBus with its id");
        h.assertTrue(jing.value() == 0f, "a cast breaks the wait: the bus interrupts the Jing meter");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_cast_hook")
    public static void earthHookSurveyorsChainsRefuse(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 4.5, 0f, 0f);
        BenderState s = EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_fists");
        SurveyorsChains.bind(caster);
        float chi = s.chi().get();
        s.equip(EARTH_FISTS);
        CastResult result = AbilityCaster.cast(caster, s, EARTH_FISTS, 0f);
        h.assertFalse(result.fired(), "surveyors' chains inhibit earthbending");
        h.assertTrue(EarthCastGate.INHIBITED_KEY.equals(result.gateKey()), "the refusal names the chains");
        h.assertTrue(s.chi().get() == chi, "an inhibited cast spends nothing");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_cast_hook")
    public static void earthHookLeavesOtherElementsAlone(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        enclose(h, 8, 5, 8, Blocks.IRON_BLOCK);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 0f);
        BenderState s = EarthTestSupport.state(caster);
        s.forceElement(Element.FIRE);
        s.setTier(MasteryTier.NOVICE);
        s.learn("avatarbending:fire_fists", Element.FIRE, MasteryTier.NOVICE);
        s.equip("avatarbending:fire_fists");
        // Fire Fists is a travelling fireball since 1D FF-P: keep it out of neighbouring tests (1D M2).
        com.avatarbending.gametest.AbilityGameTestSupport.containProjectilesOf(h, caster);
        boolean cast = AbilityCaster.tryCast(caster, s, "avatarbending:fire_fists", 0f);
        h.assertTrue(cast, "a firebender in an iron box is not affected by earth's metal enclosure");
        h.assertTrue(EarthChiSampler.regenMultiplier(caster, s) == 1.0f,
                "non-earth chi regeneration is untouched by the earth sampler");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_cast_hook")
    public static void earthChiSamplerUsesTheTrackedGround(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 4.5, 0f, 0f);
        BenderState s = EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_fists");
        float expected = EarthChiConditions.regenMultiplier(EarthPlayerTracker.ground(caster));
        h.assertTrue(EarthChiSampler.regenMultiplier(caster, s) == expected,
                "earth regen must be EarthChiConditions.regenMultiplier of the tracked ground");
        h.succeed();
    }

    /** The per-tick regen line itself: barefoot on stone regenerates faster, sealed in iron not at all. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_cast_hook")
    public static void earthRegenFollowsTheGroundEveryTick(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        enclose(h, 12, 5, 12, Blocks.IRON_BLOCK);
        ServerPlayer grounded = EarthTestSupport.caster(h, 4.5, 5, 4.5, 0f, 0f);
        BenderState g = EarthTestSupport.earthbender(grounded, MasteryTier.NOVICE, "earth_fists");
        ServerPlayer sealed = EarthTestSupport.caster(h, 12.5, 5, 12.5, 0f, 0f);
        BenderState s = EarthTestSupport.earthbender(sealed, MasteryTier.NOVICE, "earth_fists");
        g.chi().setAbsolute(10f);
        s.chi().setAbsolute(10f);
        grounded.tickCount = 11;
        sealed.tickCount = 11;
        BenderCapability.tickPlayer(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, grounded));
        BenderCapability.tickPlayer(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, sealed));
        float barefoot = g.chi().get() - 10f;
        float negated = s.chi().get() - 10f;
        h.assertTrue(barefoot > 0.25f + 1e-4f,
                "barefoot on bendable stone regenerates faster than the flat 0.25, got " + barefoot);
        h.assertTrue(negated == 0f, "sealed in metal, the earth gives no chi, got " + negated);
        h.succeed();
    }
}
