package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.EarthChiConditions;
import com.avatarbending.core.earth.EarthGround;
import com.avatarbending.core.earth.GroundKind;
import com.avatarbending.core.earth.SeismicFidelity;
import com.avatarbending.world.earth.EarthChiSampler;
import com.avatarbending.world.earth.EarthGroundSampler;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Earth spec 1 chi conditions and passives against the real world. Absolute multipliers depend
 * on the test world's biome, time (spring) and sea level, so each test compares two samples
 * taken at the same spot and asserts the difference the spec's table requires.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthGroundGameTests {
    private static final float EPS = 1e-4f;

    private EarthGroundGameTests() {}

    @GameTest(template = "empty", batch = "earth_ground")
    public static void bareFeetOnStoneBeatBoots(GameTestHelper helper) {
        EarthTestPlayers.floor(helper, Blocks.STONE);
        ServerPlayer p = EarthTestPlayers.earthbender(helper, 3, 1, 3, false);

        EarthGround bare = EarthGroundSampler.sample(p);
        helper.assertTrue(bare.kind() == GroundKind.NATURAL, "stone must be NATURAL, was " + bare.kind());
        helper.assertTrue(bare.barefoot(), "empty boots slot must read as barefoot");
        helper.assertTrue(SeismicFidelity.of(bare) == SeismicFidelity.FULL, "barefoot on stone must be FULL seismic");
        float bareRegen = EarthChiSampler.regenMultiplier(p);

        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
        EarthGround shod = EarthGroundSampler.sample(p);
        helper.assertTrue(!shod.barefoot() && !shod.palmContact(), "boots, standing: no skin contact");
        helper.assertTrue(EarthChiSampler.seismic(p) == SeismicFidelity.DEGRADED, "boots must degrade seismic sense");
        float shodRegen = EarthChiSampler.regenMultiplier(p);
        helper.assertTrue(Math.abs((bareRegen - shodRegen) - EarthChiConditions.BAREFOOT_BONUS) < EPS,
                "bare feet must add exactly the barefoot bonus: bare=" + bareRegen + " shod=" + shodRegen);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_ground")
    public static void crouchAndPalmRestoresChiButNotSeismicSense(GameTestHelper helper) {
        EarthTestPlayers.floor(helper, Blocks.DIRT);
        ServerPlayer p = EarthTestPlayers.earthbender(helper, 3, 1, 3, false);
        float bareRegen = EarthChiSampler.regenMultiplier(p);

        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
        p.setShiftKeyDown(true);
        EarthGround palm = EarthGroundSampler.sample(p);
        helper.assertTrue(palm.palmContact(), "boots + crouch on dirt must be palm contact");
        helper.assertTrue(Math.abs(EarthChiSampler.regenMultiplier(p) - bareRegen) < EPS,
                "palm contact must give the same chi as bare feet");
        helper.assertTrue(SeismicFidelity.of(palm) == SeismicFidelity.DEGRADED,
                "palm contact must not restore seismic sense");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_ground")
    public static void sandMakesSeismicSenseFuzzy(GameTestHelper helper) {
        EarthTestPlayers.floor(helper, Blocks.SAND);
        ServerPlayer p = EarthTestPlayers.earthbender(helper, 3, 1, 3, false);
        EarthGround g = EarthGroundSampler.sample(p);
        helper.assertTrue(g.kind() == GroundKind.SAND, "sand floor must be SAND, was " + g.kind());
        SeismicFidelity f = SeismicFidelity.of(g);
        helper.assertTrue(f == SeismicFidelity.FUZZY && !f.entityDetail() && !f.heartbeat(),
                "sand must be fuzzy: no entity detail, no heartbeat");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_ground")
    public static void woodWeakensChiAndSilencesSeismicSense(GameTestHelper helper) {
        EarthTestPlayers.floor(helper, Blocks.STONE);
        ServerPlayer p = EarthTestPlayers.earthbender(helper, 3, 1, 3, false);
        float stone = EarthChiSampler.regenMultiplier(p);
        helper.setBlock(3, 0, 3, Blocks.OAK_PLANKS);
        EarthGround g = EarthGroundSampler.sample(p);
        helper.assertTrue(g.kind() == GroundKind.WOOD, "planks must be WOOD, was " + g.kind());
        helper.assertTrue(SeismicFidelity.of(g) == SeismicFidelity.NONE, "seismic sense fails on wood");
        float wood = EarthChiSampler.regenMultiplier(p);
        float expectedGap = EarthChiConditions.BENDABLE_GROUND + EarthChiConditions.BAREFOOT_BONUS
                - EarthChiConditions.REDUCED_GROUND;
        helper.assertTrue(Math.abs((stone - wood) - expectedGap) < EPS,
                "wood must cost the reduced-ground gap: stone=" + stone + " wood=" + wood);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_ground")
    public static void glassFloorIsWeakNotNatural(GameTestHelper helper) {
        EarthTestPlayers.floor(helper, Blocks.STONE);
        ServerPlayer p = EarthTestPlayers.earthbender(helper, 3, 1, 3, false);
        float stone = EarthChiSampler.regenMultiplier(p);
        helper.setBlock(3, 0, 3, Blocks.GLASS);
        EarthGround g = EarthGroundSampler.sample(p);
        helper.assertTrue(g.kind() == GroundKind.GLASS, "a glass floor must be GLASS, was " + g.kind());
        helper.assertTrue(!g.groundIsBendable(), "standing on glass is not bendable ground");
        float glass = EarthChiSampler.regenMultiplier(p);
        float expectedGap = EarthChiConditions.BENDABLE_GROUND + EarthChiConditions.BAREFOOT_BONUS
                - EarthChiConditions.REDUCED_GROUND;
        helper.assertTrue(Math.abs((stone - glass) - expectedGap) < EPS,
                "glass must cost the reduced-ground gap: stone=" + stone + " glass=" + glass);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_ground")
    public static void floatingOverAirIsAirborneEvenIfClientSaysOnGround(GameTestHelper helper) {
        EarthTestPlayers.floor(helper, Blocks.STONE);
        ServerPlayer p = EarthTestPlayers.earthbender(helper, 3, 3, 3, false); // 3 blocks above the floor
        helper.assertTrue(p.onGround(), "precondition: the (spoofed) client flag says on ground");
        helper.assertTrue(EarthGroundSampler.sample(p).kind() == GroundKind.AIR,
                "air under the feet must read AIR regardless of onGround");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_ground")
    public static void airborneIsHeavilyReduced(GameTestHelper helper) {
        EarthTestPlayers.floor(helper, Blocks.STONE);
        ServerPlayer p = EarthTestPlayers.earthbender(helper, 3, 1, 3, false);
        float grounded = EarthChiSampler.regenMultiplier(p);
        p.setOnGround(false);
        EarthGround g = EarthGroundSampler.sample(p);
        helper.assertTrue(g.kind() == GroundKind.AIR, "not on ground must be AIR, was " + g.kind());
        helper.assertTrue(EarthChiSampler.regenMultiplier(p) < grounded, "airborne must regenerate less");
        helper.assertTrue(EarthChiSampler.seismic(p) == SeismicFidelity.NONE, "no seismic sense in the air");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_ground")
    public static void ironCageNegatesANonMetalbender(GameTestHelper helper) {
        EarthTestPlayers.floor(helper, Blocks.STONE);
        EarthTestPlayers.cage(helper, 3, 1, 3, Blocks.IRON_BLOCK);
        ServerPlayer p = EarthTestPlayers.earthbender(helper, 3, 1, 3, false);
        EarthGround g = EarthGroundSampler.sample(p);
        helper.assertTrue(g.enclosedInMetal() && !g.enclosedInPlatinum(), "iron cage must be metal, not platinum");
        helper.assertTrue(EarthChiSampler.negated(p), "a non-metalbender in an iron cage cannot bend");
        helper.assertTrue(EarthChiSampler.regenMultiplier(p) == 0f, "negated chi regen must be 0");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_ground")
    public static void metalbenderEscapesIronButNotPlatinum(GameTestHelper helper) {
        EarthTestPlayers.floor(helper, Blocks.STONE);
        EarthTestPlayers.cage(helper, 3, 1, 3, Blocks.IRON_BLOCK);
        ServerPlayer p = EarthTestPlayers.earthbender(helper, 3, 1, 3, true);
        helper.assertTrue(!EarthChiSampler.negated(p), "metalbenders are exempt from an iron cage");
        helper.assertTrue(EarthChiSampler.regenMultiplier(p) > 0f, "metalbender in iron must still regenerate");

        EarthTestPlayers.cage(helper, 3, 1, 3, Blocks.NETHERITE_BLOCK);
        EarthGround g = EarthGroundSampler.sample(p);
        helper.assertTrue(g.enclosedInPlatinum(), "netherite cage must read as platinum");
        helper.assertTrue(EarthChiSampler.negated(p), "no one bends inside platinum");

        // A netherite FLOOR is not bendable ground, not even for a metalbender.
        EarthTestPlayers.floor(helper, Blocks.NETHERITE_BLOCK);
        EarthTestPlayers.cage(helper, 3, 1, 3, Blocks.AIR);
        helper.setBlock(3, 0, 3, Blocks.NETHERITE_BLOCK);
        EarthGround onNetherite = EarthGroundSampler.sample(p);
        helper.assertTrue(!onNetherite.groundIsBendable(),
                "a metalbender must not get bendable ground from netherite, kind=" + onNetherite.kind());
        helper.succeed();
    }
}
