package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.earth.EarthGlyphBlock;
import com.avatarbending.ability.earth.EarthGauntletEarthEtching;
import com.avatarbending.ability.earth.EarthGauntletEarthWriting;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.PebbleFont;
import com.avatarbending.entity.earth.RockBindingConstruct;
import com.avatarbending.registry.EarthBlocks;
import com.avatarbending.world.earth.EarthBindings;
import com.avatarbending.world.earth.EarthDamage;
import com.avatarbending.world.earth.EarthGlyphs;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Plan 3B Task 8: Earth Gauntlet (#4) through the real AbilityCaster. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthGauntletGameTests {

    private EarthGauntletGameTests() {}

    /**
     * Position independence (LANE_RULES "Process"): the test builds and seals its own volume - a
     * solid stone floor (y 0 - 4), stone walls round the plot's edge (y 5 - 12) and a stone roof
     * (y 13) - so no pit, hole or pebble this test makes is open to whatever terrain (sand, gravel,
     * water) the plot happens to sit beside or under. Everything the test uses is inside x/z 1 - 14.
     */
    private static void arena(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        int maxX = EarthTestSupport.SIZE_X - 1;
        int maxZ = EarthTestSupport.SIZE_Z - 1;
        int roof = EarthTestSupport.SIZE_Y - 1;
        for (int x = 0; x <= maxX; x++) {
            for (int z = 0; z <= maxZ; z++) {
                h.setBlock(x, roof, z, Blocks.STONE);
                if (x == 0 || z == 0 || x == maxX || z == maxZ) {
                    for (int y = 5; y < roof; y++) h.setBlock(x, y, z, Blocks.STONE);
                }
            }
        }
    }


    private static long gauntlets(GameTestHelper h, RockBindingConstruct.Shape shape) {
        return EarthTestSupport.entities(h, RockBindingConstruct.class).stream().filter(c -> c.shape() == shape).count();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_gauntlet", timeoutTicks = 30)
    public static void earthGauntletPunchesHardInMeleeOnTheStrikeBeat(GameTestHelper h) {
        arena(h);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_gauntlet");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 4));
        h.runAtTickTime(3, () -> {
            float start = husk.getHealth();
            h.assertTrue(EarthTestSupport.cast(caster, "earth_gauntlet", 0f), "the cast must be accepted");
            h.assertTrue(caster.hasEffect(MobEffects.DAMAGE_RESISTANCE), "the gauntlet gives some of earth armour's protection");
            h.assertTrue(gauntlets(h, RockBindingConstruct.Shape.GAUNTLET) == 1, "rock sheathes the fist");
            h.assertTrue(husk.getHealth() == start, "the fist has not landed yet (it lands on the strike beat)");
            h.runAtTickTime(10, () -> {
                h.assertTrue(husk.getHealth() < start, "the gauntlet must hit a target in melee");
                h.assertTrue(husk.getLastDamageSource().is(EarthDamage.EARTH_BENDING), "a blunt earth blow");
                h.assertTrue(husk.getZ() > h.absoluteVec(new net.minecraft.world.phys.Vec3(8.5, 5, 4.5)).z + 0.3
                                || husk.getDeltaMovement().z > 0.3,
                        "heavy knockback along the punch (+Z), at " + husk.position() + " v " + husk.getDeltaMovement());
                h.assertTrue(EarthTestSupport.at(h, 8, 4, 2).is(Blocks.STONE), "no net world edit");
                h.succeed();
            });
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_gauntlet", timeoutTicks = 30)
    public static void earthGauntletCannotReachPastMelee(GameTestHelper h) {
        arena(h);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_gauntlet");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 8));
        float start = husk.getHealth();
        EarthTestSupport.cast(caster, "earth_gauntlet", 0f);
        h.runAtTickTime(12, () -> {
            h.assertTrue(husk.getHealth() == start, "a gauntlet is a melee weapon: 6 blocks away is out of reach");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_gauntlet", timeoutTicks = 30)
    public static void earthGauntletBothFistsHitHarder(GameTestHelper h) {
        arena(h);
        ServerPlayer one = EarthTestSupport.caster(h, 3.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(one, MasteryTier.NOVICE, "earth_gauntlet");
        ServerPlayer both = EarthTestSupport.caster(h, 12.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(both, MasteryTier.NOVICE, "earth_gauntlet");
        LivingEntity a = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 5, 4));
        LivingEntity b = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(12, 5, 4));
        float as = a.getHealth();
        float bs = b.getHealth();
        EarthTestSupport.cast(one, "earth_gauntlet", 0f);
        EarthTestSupport.cast(both, "earth_gauntlet", 1f);
        h.assertTrue(gauntlets(h, RockBindingConstruct.Shape.GAUNTLETS) == 1, "a hold sheathes both fists");
        h.assertTrue(both.getEffect(MobEffects.DAMAGE_RESISTANCE).getAmplifier() == 1, "both gauntlets: Resistance II");
        h.runAtTickTime(10, () -> {
            h.assertTrue(as - a.getHealth() > 0, "control: one gauntlet hits");
            h.assertTrue(bs - b.getHealth() > as - a.getHealth(), "both gauntlets must hit harder than one");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_gauntlet", timeoutTicks = 60)
    public static void earthEtchingCarvesASigilThenArmsAGlyph(GameTestHelper h) {
        arena(h);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 4.5, 0f, 22f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_gauntlet");
        BlockPos rel = new BlockPos(8, 4, 8);

        EarthTestSupport.cast(caster, "earth_gauntlet_earth_etching", 0f);
        h.assertFalse(EarthTestSupport.at(h, 8, 4, 8).is(Blocks.CHISELED_STONE_BRICKS),
                "the stone is carved only when the groove has finished");

        h.runAtTickTime(EarthGauntletEarthEtching.CARVE_TICKS + 2, () -> h.assertTrue(
                EarthTestSupport.at(h, 8, 4, 8).is(Blocks.CHISELED_STONE_BRICKS),
                "etching must carve the aimed stone without touching it, got " + EarthTestSupport.at(h, 8, 4, 8)));
        h.runAtTickTime(22, () -> {
            EarthTestSupport.state(caster).cooldowns().clear(); // a detached test player never ticks its cooldowns down
            h.assertTrue(EarthTestSupport.cast(caster, "earth_gauntlet_earth_etching", 0f), "the second etch is cast");
        });
        h.runAtTickTime(22 + EarthGauntletEarthEtching.CARVE_TICKS + 2, () -> {
            h.assertTrue(EarthTestSupport.at(h, 8, 4, 8).is(EarthBlocks.EARTH_GLYPH.get()),
                    "etching a carved stone arms a trap glyph");
            h.assertTrue(caster.getUUID().equals(EarthGlyphs.get(h.getLevel()).owner(h.absolutePos(rel))),
                    "the glyph belongs to the etcher");
            h.succeed();
        });
    }

    /** Looking level across flat ground (the ray meets the floor far out of reach) still etches. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_gauntlet")
    public static void earthEtchingALevelLookEtchesTheStoneAhead(GameTestHelper h) {
        arena(h);
        h.setBlock(8, 4, 3, Blocks.OAK_PLANKS);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_gauntlet");
        EarthTestSupport.cast(caster, "earth_gauntlet_earth_etching", 0f);
        h.runAtTickTime(EarthGauntletEarthEtching.CARVE_TICKS + 2, () -> {
            h.assertTrue(EarthTestSupport.at(h, 8, 4, 3).is(Blocks.OAK_PLANKS), "planks are not stone");
            h.assertTrue(EarthTestSupport.at(h, 8, 4, 4).is(Blocks.CHISELED_STONE_BRICKS),
                    "the first etchable stone in front of the feet is carved, got " + EarthTestSupport.at(h, 8, 4, 4));
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_gauntlet", timeoutTicks = 30)
    public static void earthGlyphCuffsAnyoneButItsMaker(GameTestHelper h) {
        arena(h);
        ServerPlayer caster = EarthTestSupport.caster(h, 2.5, 5, 2.5, 0f, 0f);
        BlockPos glyph = h.absolutePos(new BlockPos(8, 4, 8));
        h.setBlock(8, 4, 8, EarthBlocks.EARTH_GLYPH.get());
        EarthGlyphs.get(h.getLevel()).arm(glyph, caster.getUUID());
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 8));

        boolean ownerCaught = EarthGlyphBlock.trigger(h.getLevel(), glyph, caster);
        boolean huskCaught = EarthGlyphBlock.trigger(h.getLevel(), glyph, husk);

        h.assertFalse(ownerCaught, "the maker never triggers their own glyph");
        h.assertTrue(huskCaught && EarthBindings.isBound(husk)
                        && EarthBindings.kind(husk) == EarthBindings.Kind.ROCK_CUFFS,
                "anyone else stepping on it is caught in rock cuffs");
        // (The drawn cuff rock needs its maker online; this detached test player is not in the player
        // list, so only the binding is asserted here: the cuff construct is covered by SlabShacklesGameTests.)
        h.assertTrue(EarthTestSupport.at(h, 8, 4, 8).is(EarthBlocks.EARTH_GLYPH.get()), "the glyph stays armed");
        h.succeed();
    }

    /** The glyph fires on its own when walked onto (vanilla stepOn), not only through trigger(). */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_gauntlet", timeoutTicks = 60)
    public static void earthGlyphSpringsWhenStoodOn(GameTestHelper h) {
        arena(h);
        ServerPlayer caster = EarthTestSupport.caster(h, 2.5, 5, 2.5, 0f, 0f);
        h.setBlock(8, 4, 8, EarthBlocks.EARTH_GLYPH.get());
        EarthGlyphs.get(h.getLevel()).arm(h.absolutePos(new BlockPos(8, 4, 8)), caster.getUUID());
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 6, 8));
        h.succeedWhen(() -> h.assertTrue(EarthBindings.isBound(husk), "a creature landing on the glyph is cuffed"));
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_gauntlet", timeoutTicks = 520)
    public static void earthWritingLaysPebblePiecesAndLeavesNothing(GameTestHelper h) {
        arena(h);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 22f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_gauntlet");
        ItemStack note = new ItemStack(Items.PAPER);
        note.setHoverName(Component.literal("hi"));
        caster.setItemInHand(InteractionHand.OFF_HAND, note);

        var before = EarthTestSupport.itemIds(h);
        EarthTestSupport.cast(caster, "earth_gauntlet_earth_writing", 0f);
        h.assertTrue(pieces(h).isEmpty(), "the letters appear as they are written, not all at once");

        h.runAtTickTime(4 + 3 + 3, () -> {
            int expected = PebbleFont.layout("HI").size();
            var pieces = pieces(h);
            h.assertTrue(pieces.size() == expected,
                    "one small piece per lit cell of 'HI': expected " + expected + ", got " + pieces.size());
            // The writer faces south (+z): its right hand is west, so the first letter has the larger x.
            double[] xs = pieces.stream().mapToDouble(Display.BlockDisplay::getX).sorted().toArray();
            int cut = 0; // the largest gap between neighbouring pieces separates the two letters
            for (int i = 1; i < xs.length; i++) if (xs[i] - xs[i - 1] > xs[cut + 1] - xs[cut]) cut = i - 1;
            // 'I' (9 pieces) has the smaller x, 'H' (11) the larger: reading left to right runs toward -x.
            h.assertTrue(xs.length - (cut + 1) == PebbleFont.layout("H").size() && cut + 1 == PebbleFont.layout("I").size(),
                    "the H lies to the writer's left of the I (west is the writer's right)");
            h.assertTrue(noBlocksAbove(h), "no world block is changed");
            long now = h.getLevel().getGameTime();
            h.assertTrue(pieces.stream().allMatch(p -> {
                long expiry = com.avatarbending.ability.earth.PebbleExpiry.expiryOf(p);
                return expiry > now && expiry <= now + EarthGauntletEarthWriting.PIECE_TICKS;
            }), "every piece is tagged with an expiry game time so a stopped server cannot leave it behind");
            h.assertTrue(EarthTestSupport.newItemsNear(h, before, new BlockPos(5, 4, 6), new BlockPos(8, 4, 8),
                    new BlockPos(11, 4, 10)) == 0, "nothing drops");
        });
        h.runAtTickTime(EarthGauntletEarthWriting.PIECE_TICKS + 20, () -> {
            h.assertTrue(pieces(h).isEmpty(), "every piece crumbles away after its time");
            h.assertTrue(noBlocksAbove(h), "nothing is left behind");
            h.succeed();
        });
    }

    private static java.util.List<Display.BlockDisplay> pieces(GameTestHelper h) {
        return h.getLevel().getEntitiesOfClass(Display.BlockDisplay.class,
                new net.minecraft.world.phys.AABB(h.absolutePos(new BlockPos(0, 0, 0)),
                        h.absolutePos(new BlockPos(EarthTestSupport.SIZE_X, 12, EarthTestSupport.SIZE_Z))));
    }

    private static boolean noBlocksAbove(GameTestHelper h) {
        for (int x = 1; x < EarthTestSupport.SIZE_X - 1; x++) {
            for (int z = 1; z < EarthTestSupport.SIZE_Z - 1; z++) {
                if (!EarthTestSupport.at(h, x, 5, z).isAir()) return false;
            }
        }
        return true;
    }
}
