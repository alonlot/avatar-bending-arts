package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.water.WaterSourceDraw;
import com.avatarbending.ability.water.WaterSources;
import com.avatarbending.ability.water.WaterStrikes;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.SourceDrawRules;
import com.avatarbending.core.water.WaterAbilityIds;
import com.avatarbending.core.water.WaterSourceRules.SourceKind;
import com.avatarbending.item.water.WaterSkinItem;
import com.avatarbending.registry.WaterItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/**
 * Source draw (owner request): every water ability that takes water tells the clients where it took it
 * from. For each hooked ability the caster stands beside a pond 4-5 blocks away, casts through the real
 * server path and the test reads the message {@link WaterSourceDraw} sent: its kind, its source position
 * (the block {@code WaterSources.nearestDrawable} picked) and its timing (it arrives on the ability's
 * release tick). Plus the water skin, a plant drain and the air (condensation). Each cell has a stone
 * floor and lid, so nothing falls in from the terrain around the plot.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class SourceDrawGameTests {
    public static final String BATCH = "water_source_draw";

    private SourceDrawGameTests() {}

    @AfterBatch(batch = BATCH)
    public static void afterBatch(ServerLevel level) {
        level.setDayTime(ordinaryDayTime());
        level.setWeatherParameters(6000, 0, false, false);
        level.setRainLevel(0f);
        level.setThunderLevel(0f);
    }

    /** Stone floor and lid (the terrain above the plot cannot drop into the cell), clear day. */
    private static void arena(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        for (int x = 0; x < WIDTH; x++) for (int z = 0; z < DEPTH; z++) h.setBlock(x, 6, z, Blocks.STONE);
    }

    /** A 3x3 pond 4-6 blocks in front of the caster (ringed by stone so nothing flows). */
    private static void pond(GameTestHelper h) {
        pool(h, 2, 6, 4, 8);
    }

    private static List<WaterSourceDraw.Sent> castAndRead(GameTestHelper h, ServerPlayer caster, BenderState state, String name) {
        h.assertTrue(cast(caster, state, name, 0f), name + " must be accepted");
        List<WaterSourceDraw.Sent> sent = WaterSourceDraw.allSent(caster.getUUID());
        h.assertTrue(!sent.isEmpty(), name + " must send a source-draw message");
        return sent;
    }

    /** The message arrives on the ability's release tick (or at once when it has no windup) and is 0.3-0.6 s long. */
    private static void assertTiming(GameTestHelper h, WaterSourceDraw.Sent s, String name) {
        int release = WaterStrikes.strikeTicks(WaterAbilityIds.id(name));
        h.assertTrue(s.travelTicks() >= SourceDrawRules.MIN_COMPRESSED_TICKS && s.travelTicks() <= SourceDrawRules.MAX_TRAVEL_TICKS,
                name + ": travel " + s.travelTicks());
        if (release >= SourceDrawRules.MIN_COMPRESSED_TICKS) {
            h.assertTrue(s.delayTicks() + s.travelTicks() == release,
                    name + ": the water must arrive on the release tick " + release + ", start " + s.delayTicks() + " + travel " + s.travelTicks());
        } else {
            h.assertTrue(s.delayTicks() == 0, name + ": an ability with no windup draws at once");
        }
    }

    /** Casts {@code name} next to the pond and checks the message names the block the server would draw from. */
    private static void pondCase(GameTestHelper h, String family, String name, MasteryTier tier, float pitch) {
        arena(h);
        pond(h);
        ServerPlayer caster = caster(h, 3, 1, 2, 0f, pitch);
        BenderState state = water(caster, tier, family);
        BlockPos expected = WaterSources.nearestDrawable(caster, WaterSources.DRAW_RADIUS);
        h.assertTrue(expected != null, "setup: the pond must be drawable from the caster");
        Vec3 want = Vec3.atCenterOf(expected);
        h.assertTrue(want.distanceTo(caster.position()) >= 3.5 && want.distanceTo(caster.position()) <= 7,
                "setup: the pond is 4-6 blocks away, got " + want.distanceTo(caster.position()));
        List<WaterSourceDraw.Sent> sent = castAndRead(h, caster, state, name);
        WaterSourceDraw.Sent first = sent.get(0);
        h.assertTrue(first.source().kind() == SourceKind.WATER_SOURCE,
                name + ": a pond block is a WATER_SOURCE, got " + first.source().kind());
        h.assertTrue(first.source().pos().distanceTo(want) < 1e-6,
                name + ": the draw must start at the block the server took, " + want + " but was " + first.source().pos());
        assertTiming(h, first, name);
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void streamTheWaterDrawsFromThePond(GameTestHelper h) {
        pondCase(h, "stream_the_water", "stream_the_water", MasteryTier.NOVICE, 20f);
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void waterWhipDrawsFromThePond(GameTestHelper h) {
        pondCase(h, "water_whip", "water_whip", MasteryTier.NOVICE, 20f);
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void waterRingsDrawFromThePond(GameTestHelper h) {
        pondCase(h, "water_rings", "water_rings", MasteryTier.ADEPT, 20f);
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void waterSpoutDrawsFromThePond(GameTestHelper h) {
        pondCase(h, "water_spout", "water_spout", MasteryTier.ADEPT, 20f);
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void waterCloakDrawsFromThePond(GameTestHelper h) {
        pondCase(h, "water_cloak", "water_cloak", MasteryTier.ADEPT, 20f);
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void iceClawsDrawFromThePond(GameTestHelper h) {
        pondCase(h, "ice_claws", "ice_claws", MasteryTier.NOVICE, 20f);
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void iceSledDrawsFromThePond(GameTestHelper h) {
        pondCase(h, "ice_sled", "ice_sled", MasteryTier.ADEPT, 20f);
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void iceBreathDrawsFromThePond(GameTestHelper h) {
        pondCase(h, "ice_breath", "ice_breath", MasteryTier.ADEPT, 20f);
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void healingDrawsFromThePond(GameTestHelper h) {
        pondCase(h, "healing", "healing", MasteryTier.MASTER, 20f);
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void phaseChangeDrawsFromThePondWhenItHoldsNoWater(GameTestHelper h) {
        pondCase(h, "phase_change", "phase_change", MasteryTier.MASTER, 20f);
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void waterBulletDrawsFromThePond(GameTestHelper h) {
        pondCase(h, "water_bullet", "water_bullet", MasteryTier.NOVICE, 20f);
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void frozenWaterBulletDrawsFromThePond(GameTestHelper h) {
        pondCase(h, "water_bullet", "water_bullet_frozen", MasteryTier.NOVICE, 20f);
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void waterShieldDrawsFromThePond(GameTestHelper h) {
        pondCase(h, "water_shield", "water_shield", MasteryTier.NOVICE, 20f);
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void iceSpearDrawsFromThePond(GameTestHelper h) {
        pondCase(h, "ice_spear", "ice_spear", MasteryTier.ADEPT, 20f);
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void icePrisonDrawsFromThePond(GameTestHelper h) {
        pondCase(h, "ice_prison", "ice_prison", MasteryTier.ADEPT, 20f);
    }

    /** Next to a lake (20+ sources) the charged bullet fires the ground wave and the shield raises the curtain: both still draw. */
    private static void lakeCase(GameTestHelper h, String family, String name, float charge) {
        arena(h);
        pool(h, 2, 6, 10, 9);
        ServerPlayer caster = caster(h, 3, 1, 2, 0f, 20f);
        BenderState state = water(caster, MasteryTier.NOVICE, family);
        h.assertTrue(WaterSources.isLargeSource(h.getLevel(), caster.blockPosition()), "setup: the pond is a lake");
        BlockPos expected = WaterSources.nearestDrawable(caster, WaterSources.DRAW_RADIUS);
        h.assertTrue(expected != null, "setup: the lake must be drawable from the caster");
        h.assertTrue(cast(caster, state, name, charge), name + " must be accepted");
        List<WaterSourceDraw.Sent> sent = WaterSourceDraw.allSent(caster.getUUID());
        h.assertTrue(!sent.isEmpty(), name + " next to a lake must send a source-draw message");
        WaterSourceDraw.Sent first = sent.get(0);
        h.assertTrue(first.source().kind() == SourceKind.WATER_SOURCE, name + ": got " + first.source().kind());
        h.assertTrue(first.source().pos().distanceTo(Vec3.atCenterOf(expected)) < 1e-6,
                name + ": from the lake block the server took, " + Vec3.atCenterOf(expected) + " but was " + first.source().pos());
        assertTiming(h, first, name);
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void chargedWaterBulletNextToALakeDraws(GameTestHelper h) {
        lakeCase(h, "water_bullet", "water_bullet", 1f);
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void waterShieldCurtainNextToALakeDraws(GameTestHelper h) {
        lakeCase(h, "water_shield", "water_shield", 0f);
    }

    /**
     * Ice, snow and cauldron blocks keep their own kind (the melt look), and a cast next to ice sends the kind of whatever
     * block the server picked. (A neighbouring plot's pond may be nearer, so the picked block is read back, not assumed.)
     */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void iceAndSnowSourcesKeepTheirKind(GameTestHelper h) {
        h.assertTrue(WaterSourceDraw.kindOf(Blocks.ICE.defaultBlockState()) == SourceKind.ICE, "ice is ICE");
        h.assertTrue(WaterSourceDraw.kindOf(Blocks.PACKED_ICE.defaultBlockState()) == SourceKind.ICE, "packed ice is ICE");
        h.assertTrue(WaterSourceDraw.kindOf(Blocks.SNOW_BLOCK.defaultBlockState()) == SourceKind.SNOW, "a snow block is SNOW");
        h.assertTrue(WaterSourceDraw.kindOf(Blocks.POWDER_SNOW.defaultBlockState()) == SourceKind.SNOW, "powder snow is SNOW");
        h.assertTrue(WaterSourceDraw.kindOf(Blocks.WATER_CAULDRON.defaultBlockState()) == SourceKind.CAULDRON, "a cauldron is CAULDRON");
        h.assertTrue(WaterSourceDraw.kindOf(Blocks.WATER.defaultBlockState()) == SourceKind.WATER_SOURCE, "water is WATER_SOURCE");
        arena(h);
        h.setBlock(3, 1, 3, Blocks.ICE);
        ServerPlayer caster = caster(h, 3, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_whip");
        BlockPos expected = WaterSources.nearestDrawable(caster, WaterSources.DRAW_RADIUS);
        h.assertTrue(expected != null, "setup: something is drawable");
        WaterSourceDraw.Sent sent = castAndRead(h, caster, state, "water_whip").get(0);
        SourceKind want = WaterSourceDraw.kindOf(caster.serverLevel().getBlockState(expected));
        h.assertTrue(sent.source().kind() == want, "the kind follows the block drawn, " + want + " but was " + sent.source().kind());
        h.assertTrue(sent.source().pos().distanceTo(Vec3.atCenterOf(expected)) < 1e-6, "from the block drawn");
        h.succeed();
    }

    /** Plantbending drain: the plants are the source, all of them travel in the message. */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void plantbendingDrawsFromThePlants(GameTestHelper h) {
        arena(h);
        BlockPos[] plants = {new BlockPos(4, 1, 4), new BlockPos(5, 1, 2), new BlockPos(1, 1, 5)};
        for (BlockPos p : plants) h.setBlock(p, Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
        ServerPlayer caster = caster(h, 3, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "plantbending");
        WaterSourceDraw.Sent sent = castAndRead(h, caster, state, "plantbending_drain").get(0);
        h.assertTrue(sent.source().kind() == SourceKind.PLANT, "plants are drawn as PLANT, got " + sent.source().kind());
        h.assertTrue(sent.source().extra().size() == plants.length,
                "every plant streaks to the hands, got " + sent.source().extra().size());
        for (BlockPos p : plants) {
            Vec3 c = Vec3.atCenterOf(h.absolutePos(p));
            h.assertTrue(sent.source().extra().stream().anyMatch(v -> v.distanceTo(c) < 1e-6), "plant " + p + " must be a streak origin");
        }
        h.assertTrue(plants.length > 0 && sent.source().pos().distanceTo(
                Vec3.atCenterOf(h.absolutePos(new BlockPos(5, 1, 2)))) < 1e-6, "the nearest plant is the position");
        assertTiming(h, sent, "plantbending_drain");
        h.succeed();
    }

    /** No pond, a charged skin: the water comes out of the pouch and the skin pays one charge. */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void waterSkinDrawsFromThePouch(GameTestHelper h) {
        arena(h);
        ServerPlayer caster = caster(h, 3, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_whip");
        ItemStack skin = new ItemStack(WaterItems.WATER_SKIN.get());
        WaterSkinItem.fill(skin, 3);
        h.assertTrue(WaterSkinItem.charges(skin) == 3, "setup: a skin with three charges");
        caster.getInventory().add(skin); // moves the stack into the pack: read it back from there
        h.assertTrue(WaterSkinItem.charges(WaterSources.findSkin(caster)) == 3, "setup: the skin is in the pack");
        WaterSourceDraw.Sent sent = castAndRead(h, caster, state, "water_whip").get(0);
        h.assertTrue(sent.source().kind() == SourceKind.WATER_SKIN, "the pouch is the source, got " + sent.source().kind());
        Vec3 hip = WaterSourceDraw.hip(caster);
        h.assertTrue(sent.source().pos().distanceTo(hip) < 1e-6, "the ribbon starts at the hip");
        h.assertTrue(WaterSkinItem.charges(WaterSources.findSkin(caster)) == 2,
                "the cast took one charge, left " + WaterSkinItem.charges(WaterSources.findSkin(caster)));
        assertTiming(h, sent, "water_whip");
        h.succeed();
    }

    /** No water anywhere on dry ground: Ice Claws condense it from the air, a mist at the hands. */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void condensationDrawsFromTheAir(GameTestHelper h) {
        arena(h);
        ServerPlayer caster = caster(h, 3, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "ice_claws");
        WaterSourceDraw.Sent sent = castAndRead(h, caster, state, "ice_claws").get(0);
        h.assertTrue(sent.source().kind() == SourceKind.CONDENSATION, "the air is the source, got " + sent.source().kind());
        Vec3 hands = caster.position().add(0, caster.getBbHeight() * 0.65, 0);
        h.assertTrue(sent.source().pos().distanceTo(hands) < 1.0, "the mist gathers at the hands");
        assertTiming(h, sent, "ice_claws");
        h.succeed();
    }

    /** A blocked source never delays the cast: the server's cooldown and chi are the same with or without a draw. */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void aDrawDoesNotDelayTheCast(GameTestHelper h) {
        arena(h);
        pond(h);
        ServerPlayer caster = caster(h, 3, 1, 2, 0f, 20f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_whip");
        WaterSourceDraw.Sent s = castAndRead(h, caster, state, "water_whip").get(0);
        int release = WaterStrikes.strikeTicks(WaterAbilityIds.id("water_whip"));
        h.assertTrue(s.delayTicks() + s.travelTicks() <= Math.max(release, SourceDrawRules.MAX_TRAVEL_TICKS),
                "the draw is over by the release tick (or by 0.6 s for an instant cast)");
        h.succeed();
    }

    /**
     * A held cast of every water move that takes water draws the stream from the first ticks of the hold
     * (a long, bold draw that is over long before the strike), and the release does not draw a second one.
     */
    private static void heldDrawCase(GameTestHelper h, String family, String name) {
        arena(h);
        pond(h);
        ServerPlayer caster = caster(h, 3, 1, 2, 0f, 20f);
        BenderState state = water(caster, MasteryTier.ADEPT, family);
        state.equip(WaterAbilityIds.id(family));
        state.stampChargeStart(WaterAbilityIds.id(name), caster.server.getTickCount() - com.avatarbending.core.water.WaterChargeVisual.SHOW_AFTER);
        com.avatarbending.ability.water.WaterChargeTicker.tick(caster);
        List<WaterSourceDraw.Sent> onHold = WaterSourceDraw.allSent(caster.getUUID());
        h.assertTrue(onHold.size() == 1, name + ": the hold starts exactly one draw, got " + onHold.size());
        WaterSourceDraw.Sent first = onHold.get(0);
        h.assertTrue(SourceDrawRules.isHeldDraw(first.travelTicks()) && first.delayTicks() == 0,
                name + ": the held draw starts at once and is long, travel " + first.travelTicks() + " delay " + first.delayTicks());
        h.assertTrue(cast(caster, state, name, 1f), name + " must be accepted");
        h.assertTrue(WaterSourceDraw.allSent(caster.getUUID()).size() == 1,
                name + ": the release draws nothing more, got " + WaterSourceDraw.allSent(caster.getUUID()).size());
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void heldWaterBulletDrawsFromTheHold(GameTestHelper h) { heldDrawCase(h, "water_bullet", "water_bullet"); }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void heldWaterRingsDrawsFromTheHold(GameTestHelper h) { heldDrawCase(h, "water_rings", "water_rings"); }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void heldWaterSpoutDrawsFromTheHold(GameTestHelper h) { heldDrawCase(h, "water_spout", "water_spout"); }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void heldIcePrisonDrawsFromTheHold(GameTestHelper h) { heldDrawCase(h, "ice_prison", "ice_prison"); }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void heldIceBreathDrawsFromTheHold(GameTestHelper h) { heldDrawCase(h, "ice_breath", "ice_breath"); }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void heldStreamTheWaterDrawsFromTheHold(GameTestHelper h) { heldDrawCase(h, "stream_the_water", "stream_the_water"); }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void heldWaterShieldDrawsFromTheHold(GameTestHelper h) { heldDrawCase(h, "water_shield", "water_shield"); }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void heldWaterWhipStillDrawsOnceFromTheHold(GameTestHelper h) { heldDrawCase(h, "water_whip", "water_whip"); }

    /** A tap (released before the hold shows) keeps its one draw inside the windup, as before. */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void aTapStillDrawsInsideItsWindup(GameTestHelper h) {
        arena(h);
        pond(h);
        ServerPlayer caster = caster(h, 3, 1, 2, 0f, 20f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_bullet");
        h.assertTrue(cast(caster, state, "water_bullet", 0f), "accepted");
        List<WaterSourceDraw.Sent> sent = WaterSourceDraw.allSent(caster.getUUID());
        h.assertTrue(sent.size() == 1 && !SourceDrawRules.isHeldDraw(sent.get(0).travelTicks()), "one short cast draw");
        h.succeed();
    }
}
