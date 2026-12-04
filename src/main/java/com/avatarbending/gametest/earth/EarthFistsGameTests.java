package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.earth.EarthChargeTicker;
import com.avatarbending.network.CBeginChargePacket;
import com.avatarbending.network.CUseAbilityPacket;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.world.earth.EarthBindings;
import com.avatarbending.world.earth.EarthConfig;
import com.avatarbending.world.earth.EarthDamage;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Plan 3B Task 4: Earth Fists (#1) through the real AbilityCaster. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthFistsGameTests {

    private EarthFistsGameTests() {}

    /**
     * Items that appeared since {@code before} near the arena's action line (the rock's column, the husk, the wall).
     * Arena-wide counts also saw strays drifting in from neighbouring plots (flaky "nothing may drop").
     */
    private static int newDrops(GameTestHelper h, java.util.Set<java.util.UUID> before) {
        return EarthTestSupport.newItemsNear(h, before, new BlockPos(8, 4, 3), new BlockPos(8, 4, 6),
                new BlockPos(8, 4, 9), new BlockPos(8, 4, 12));
    }

    private static List<EarthBlockConstruct> rocks(GameTestHelper h) {
        return EarthTestSupport.entities(h, EarthBlockConstruct.class).stream()
                .filter(c -> c.mode() != EarthBlockConstruct.Mode.CONVERGE).toList();
    }

    private static List<EarthBlockConstruct> chunks(GameTestHelper h) {
        return EarthTestSupport.entities(h, EarthBlockConstruct.class).stream()
                .filter(c -> c.mode() == EarthBlockConstruct.Mode.CONVERGE).toList();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_fists", timeoutTicks = 80)
    public static void earthFistsTakesTheGroundAndStrikes(GameTestHelper h) {
        java.util.Set<java.util.UUID> itemsBefore = EarthTestSupport.itemIds(h);
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_fists");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 10));
        float start = husk.getHealth();
        int dirtOnFloorBefore = EarthTestSupport.count(h, Blocks.DIRT, 5);

        boolean cast = EarthTestSupport.cast(caster, "earth_fists", 0f);

        h.assertTrue(cast, "the cast must be accepted");
        h.assertTrue(EarthTestSupport.at(h, 8, 4, 3).isAir(),
                "Earth Fists must take the real block in front of the feet out of the ground");
        h.runAtTickTime(40, () -> {
            h.assertTrue(husk.getHealth() < start, "the punched rock must hit the husk");
            h.assertTrue(husk.getLastDamageSource() != null
                    && husk.getLastDamageSource().is(EarthDamage.EARTH_BENDING_PROJECTILE), "earth projectile damage");
            // fight feel 1.7/2.3 (debris pass): a rock that struck a creature breaks into its chunks and leaves nothing
            // (it used to fall on and stay as a dirt block); a rock that misses still lands as a real block
            h.assertTrue(EarthTestSupport.count(h, Blocks.DIRT, 5) == dirtOnFloorBefore,
                    "the rock that struck the husk must have broken up and left no block on the floor");
            h.assertTrue(rocks(h).isEmpty(), "no construct is left after the strike");
            h.assertTrue(newDrops(h, itemsBefore) == 0, "nothing may drop");
            h.succeed();
        });
    }

    /**
     * The tap is knee-lift, stamp, rise, punch: the rock sits in its hole for the 0.3 s of knee-lift, leaves the
     * ground on the stamp (tick 6), rises for 0.3 s and only then, on the release clip's punch beat (tick 12), flies.
     * (Pinned values changed from the old no-stamp timing, show gap 01: the rock used to rise at once.)
     */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_fists", timeoutTicks = 40)
    public static void earthFistsLevitatesUntilThePunchBeat(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_fists");
        EarthTestSupport.cast(caster, "earth_fists", 0f);
        List<EarthBlockConstruct> made = rocks(h);
        h.assertTrue(made.size() == 1, "one rock, got " + made.size());
        EarthBlockConstruct rock = made.get(0);
        double y0 = rock.getY();
        h.runAtTickTime(3, () -> {
            h.assertTrue(rock.mode() == EarthBlockConstruct.Mode.RISE, "waiting for the stamp at tick 3, was " + rock.mode());
            h.assertTrue(rock.getY() < y0 + 0.05, "the rock has not left the ground during the knee-lift");
        });
        h.runAtTickTime(9, () -> {
            h.assertTrue(rock.mode() == EarthBlockConstruct.Mode.RISE, "still being lifted at tick 9, was " + rock.mode());
            h.assertTrue(rock.getY() > y0 + 0.5, "the rock rises out of the ground after the stamp");
        });
        h.runAtTickTime(15, () -> {
            h.assertTrue(rock.isRemoved() || rock.mode() != EarthBlockConstruct.Mode.RISE,
                    "the punch must have launched the rock by tick 15");
            h.succeed();
        });
    }

    /**
     * Gap 13: a tap with the look more than 20 degrees below the horizon is a low kick. The boulder pops out of
     * the ground ahead of the feet, is kicked on tick 5 and then skims the floor at knee height (about half a
     * block above it) straight at the target, never rising to chest height, and hits it.
     */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_fists", timeoutTicks = 60)
    public static void earthFistsKickSkimsTheFloorAtKneeHeight(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 30f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_fists");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 10));
        float hp = husk.getHealth();
        double floor = h.absolutePos(new BlockPos(8, 5, 3)).getY();
        h.assertTrue(EarthTestSupport.cast(caster, "earth_fists", 0f), "the cast must be accepted");
        List<EarthBlockConstruct> made = rocks(h);
        h.assertTrue(made.size() == 1, "one rock, got " + made.size());
        EarthBlockConstruct rock = made.get(0);
        h.assertTrue(rock.skimming(), "a downward look kicks");
        h.assertTrue(rock.look() == com.avatarbending.core.earth.RockShapes.Look.BOULDER, "a kicked rock is a round boulder");
        h.assertTrue(rock.renderScale() < 0.8f, "about 0.6 m across, was " + rock.renderScale());
        double[] top = {0};
        double[] low = {99};
        h.onEachTick(() -> {
            if (rock.isRemoved() || rock.mode() != EarthBlockConstruct.Mode.FLY) return;
            double above = rock.position().y + rock.getBbHeight() / 2.0 - floor;
            top[0] = Math.max(top[0], above);
            low[0] = Math.min(low[0], above);
        });
        h.runAtTickTime(7, () -> h.assertTrue(rock.mode() == EarthBlockConstruct.Mode.RISE, "still waiting for the foot at tick 7"));
        // fight-feel 2.3: the kick lands on tick 8 (knee/leg wind-back 5 t, rock pops out 2 t, hangs 1 t); was tick 5, same claim
        h.runAtTickTime(11, () -> {
            h.assertTrue(rock.mode() == EarthBlockConstruct.Mode.FLY, "kicked and flying at tick 11, was " + rock.mode());
            double above = rock.position().y + rock.getBbHeight() / 2.0 - floor;
            h.assertTrue(Math.abs(above - 0.5) < 0.15, "centre about 0.5 above the floor, was " + above);
            h.assertTrue(rock.getZ() > caster.getZ() + 1.0 && Math.abs(rock.getX() - caster.getX()) < 0.5,
                    "flying along the floor toward the target, at z " + rock.getZ());
        });
        h.runAtTickTime(45, () -> {
            h.assertTrue(husk.getHealth() < hp, "the kicked boulder must hit the target ahead");
            h.assertTrue(top[0] < 0.7 && low[0] > 0.3, "stayed between knee and shin height, " + low[0] + ".." + top[0]);
            h.succeed();
        });
    }

    /** With nothing to aim at, the kick flies along the horizontal look (here yaw 90: toward -X), not into the floor. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_fists", timeoutTicks = 40)
    public static void earthFistsKickWithoutATargetFliesAlongTheHorizontalLook(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 12.5, 5, 6.5, 90f, 45f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_fists");
        h.assertTrue(EarthTestSupport.cast(caster, "earth_fists", 0f), "the cast must be accepted");
        EarthBlockConstruct rock = rocks(h).get(0);
        h.assertTrue(rock.skimming(), "45 degrees down kicks");
        h.runAtTickTime(14, () -> {
            h.assertTrue(rock.isRemoved() || rock.getX() < caster.getX() - 2.0,
                    "flew toward -X along the look, x " + rock.getX() + " from " + caster.getX());
            if (!rock.isRemoved()) h.assertTrue(Math.abs(rock.getZ() - caster.getZ()) < 1.5, "straight, z " + rock.getZ());
            h.succeed();
        });
    }

    /** A level or raised look is never a kick: the rock is lifted to chest height and punched, as before. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_fists", timeoutTicks = 20)
    public static void earthFistsLevelLookIsNotAKick(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 20f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_fists");
        h.assertTrue(EarthTestSupport.cast(caster, "earth_fists", 0f), "the cast must be accepted");
        h.assertTrue(!rocks(h).get(0).skimming(), "exactly 20 degrees down is still the punch");
        h.succeed();
    }

    /**
     * Gap 11: the dust wall geometry is applied to creatures: one inside the 3-wide, 1.2-high band is shoved along
     * the throw line exactly once, one out at the side, the caster and a second call are not.
     */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_fists", timeoutTicks = 20)
    public static void earthFistsDustWallShovesWhatItReachesOnce(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        LivingEntity inside = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 9));
        LivingEntity aside = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(12, 5, 9));
        Vec3 foot = h.absoluteVec(new Vec3(8.5, 5, 9.5));
        java.util.Set<java.util.UUID> done = new java.util.HashSet<>();
        int n = com.avatarbending.ability.earth.EarthFistsDustWall.shoveAll(h.getLevel(), caster, foot, new Vec3(0, 0, 1), done);
        h.assertTrue(n == 1, "exactly the creature in the wall is shoved, got " + n);
        h.assertTrue(inside.getDeltaMovement().z > 0.05, "shoved along the throw line, " + inside.getDeltaMovement());
        h.assertTrue(aside.getDeltaMovement().lengthSqr() < 1.0E-4, "outside the 3-block width: untouched");
        double z = inside.getDeltaMovement().z;
        // fight-feel 2.3: the shove is a skid reaction (about 0.9 blocks/tick start for 2 blocks), not a second rock's knockdown
        h.assertTrue(z < 1.0, "a skid, not a second rock's blow: " + z);
        h.assertTrue(com.avatarbending.ability.earth.EarthFistsDustWall.shoveAll(h.getLevel(), caster, foot,
                new Vec3(0, 0, 1), done) == 0, "never twice");
        h.succeed();
    }

    /** Gap 11 end to end: the charged throw sends the wall with its rock and it reaches the target. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_fists", timeoutTicks = 120)
    public static void earthFistsChargedThrowRollsADustWallOverTheTarget(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.GRAVEL, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 3.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_fists").equip(FISTS);
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 11));
        h.assertTrue(CBeginChargePacket.begin(caster, FISTS), "the hold must begin");
        h.onEachTick(() -> EarthChargeTicker.tick(caster));
        h.runAtTickTime(33, () -> {
            CUseAbilityPacket.Release r = CUseAbilityPacket.release(caster, FISTS, 0f);
            h.assertTrue(r.fired(), "the full release fires");
        });
        h.runAtTickTime(90, () -> {
            h.assertTrue(com.avatarbending.ability.earth.EarthFistsDustWall.wasShoved(husk.getUUID()),
                    "the dust wall rolled over the husk");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_fists", timeoutTicks = 100)
    public static void earthFistsCompressionMakesADenseRock(GameTestHelper h) {
        java.util.Set<java.util.UUID> itemsBefore = EarthTestSupport.itemIds(h);
        EarthTestSupport.ground(h, Blocks.GRAVEL, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 4.5, 0f, 35f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_fists");
        int gravelBefore = EarthTestSupport.count(h, Blocks.GRAVEL, 4);

        EarthTestSupport.cast(caster, "earth_fists", 1f);

        h.assertTrue(EarthTestSupport.count(h, Blocks.GRAVEL, 4) == gravelBefore - 3,
                "a full hold of earth compression must take three gravel blocks out of the ground");
        List<EarthBlockConstruct> made = rocks(h);
        h.assertTrue(made.size() == 1 && made.get(0).carried().is(Blocks.STONE),
                "the three chunks must be compressed into ONE stone rock (gravel -> stone)");
        h.assertTrue(made.get(0).renderScale() > 1.2f, "the rock starts loose and big before it is squeezed");
        List<EarthBlockConstruct> gathering = chunks(h);
        h.assertTrue(gathering.size() == 3 && gathering.stream().allMatch(c -> !c.resolves() && c.renderScale() < 0.6f),
                "three small gravel chunks must glide in to the rock (and never become blocks)");
        h.runAtTickTime(12, () -> {
            h.assertTrue(chunks(h).isEmpty(), "the chunks must have merged into the rock");
            h.assertTrue(made.get(0).isRemoved() || made.get(0).renderScale() < 1.05f, "the rock is squeezed to size");
        });
        h.runAtTickTime(70, () -> {
            h.assertTrue(EarthTestSupport.count(h, Blocks.STONE, 5) + EarthTestSupport.count(h, Blocks.STONE, 4) >= 1,
                    "the dense rock must land and stay as a real stone block");
            h.assertTrue(newDrops(h, itemsBefore) == 0, "nothing may drop");
            h.succeed();
        });
    }

    /** The compressed rock is heavier: more damage than a tapped punch. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_fists", timeoutTicks = 40)
    public static void earthFistsCompressedRockOutweighsATappedOne(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.GRAVEL, 4);
        ServerPlayer tapper = EarthTestSupport.caster(h, 3.5, 5, 3.5, 0f, 0f);
        EarthTestSupport.earthbender(tapper, MasteryTier.NOVICE, "earth_fists");
        ServerPlayer holder = EarthTestSupport.caster(h, 12.5, 5, 3.5, 0f, 35f);
        EarthTestSupport.earthbender(holder, MasteryTier.NOVICE, "earth_fists");
        EarthTestSupport.cast(tapper, "earth_fists", 0f);
        EarthTestSupport.cast(holder, "earth_fists", 1f);
        List<EarthBlockConstruct> made = rocks(h);
        EarthBlockConstruct tapped = made.stream().filter(c -> c.ownedBy(tapper)).findFirst().orElseThrow();
        EarthBlockConstruct dense = made.stream().filter(c -> c.ownedBy(holder)).findFirst().orElseThrow();
        h.assertTrue(dense.damageAmount() > tapped.damageAmount() * 1.5f,
                "compression is slower and heavier: " + dense.damageAmount() + " vs " + tapped.damageAmount());
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_fists")
    public static void earthFistsNeverTakesUnbendableGround(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.BEDROCK, 4);
        h.setBlock(8, 4, 3, Blocks.CHEST);
        h.setBlock(8, 4, 4, Blocks.NETHERITE_BLOCK);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_fists");

        EarthTestSupport.cast(caster, "earth_fists", 0f);

        h.assertTrue(EarthTestSupport.at(h, 8, 4, 3).is(Blocks.CHEST), "a chest is never bent");
        h.assertTrue(EarthTestSupport.at(h, 8, 4, 4).is(Blocks.NETHERITE_BLOCK), "netherite is never bent");
        h.assertTrue(EarthTestSupport.entities(h, EarthBlockConstruct.class).isEmpty(),
                "no rock may be conjured from unbendable ground");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_fists")
    public static void earthFistsHitsTheWallFaceOnPositiveZ(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        for (int x = 6; x <= 10; x++) {
            for (int y = 5; y <= 8; y++) h.setBlock(x, y, 6, Blocks.STONE);
        }
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 3.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_fists");

        EarthTestSupport.cast(caster, "earth_fists", 0f);

        h.assertTrue(EarthTestSupport.at(h, 8, 6, 6).isAir(),
                "aiming at a wall on +Z must lift the wall block that was hit, not the air in front of it");
        List<EarthBlockConstruct> made = rocks(h);
        h.assertTrue(made.size() == 1, "one rock from the wall");
        EarthBlockConstruct rock = made.get(0);
        double z0 = rock.getZ();
        double y0 = rock.getY();
        h.runAtTickTime(9, () -> { // 6 ticks of knee-lift, then the rise (pinned tick moved from 4 with the stamp)
            h.assertTrue(rock.getZ() < z0 - 0.5, "a rock pulled from a wall comes out of its face (toward the bender)");
            h.assertTrue(Math.abs(rock.getY() - y0) < 0.01, "and does not rise up into the wall above it");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_fists")
    public static void earthFistsSmashShattersForeignRocksOnly(GameTestHelper h) {
        java.util.Set<java.util.UUID> itemsBefore = EarthTestSupport.itemIds(h);
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 3.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_fists");
        ServerPlayer rival = EarthTestSupport.caster(h, 8.5, 5, 12.5, 180f, 0f);
        EarthBlockConstruct foreign = EarthBlockConstruct.create(h.getLevel(), EarthEntities.EARTH_BLOCK.get(), rival,
                h.absoluteVec(new Vec3(8.5, 6, 7.5)), Blocks.GRANITE.defaultBlockState(), "avatarbending:earth_fists", 200);
        foreign.platform();
        EarthBlockConstruct mine = EarthBlockConstruct.create(h.getLevel(), EarthEntities.EARTH_BLOCK.get(), caster,
                h.absoluteVec(new Vec3(8.5, 6, 6.5)), Blocks.GRANITE.defaultBlockState(), "avatarbending:earth_fists", 200);
        mine.platform();

        boolean cast = EarthTestSupport.cast(caster, "earth_fists_earth_smash", 0f);

        h.assertTrue(cast, "earth smash is part of the learned earth_fists family");
        h.assertTrue(foreign.isRemoved(), "another earthbender's rock in front must be shattered");
        h.assertFalse(mine.isRemoved(), "your own construct is not smashed");
        h.runAtTickTime(5, () -> {
            h.assertTrue(newDrops(h, itemsBefore) == 0, "a shattered rock drops nothing");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_fists")
    public static void earthFistsSmashBreaksOutOfBindings(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 3.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_fists");
        ServerPlayer rival = EarthTestSupport.caster(h, 2.5, 5, 12.5, 0f, 0f);
        LivingEntity ally = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 7));
        LivingEntity myPrisoner = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(9, 5, 8));
        h.runAtTickTime(2, () -> {
            EarthBindings.bind(caster, EarthBindings.Kind.ROCK_CUFFS, 200, rival);
            EarthBindings.bind(ally, EarthBindings.Kind.ROCK_CUFFS, 200, rival);
            EarthBindings.bind(myPrisoner, EarthBindings.Kind.ROCK_CUFFS, 200, caster);

            EarthTestSupport.cast(caster, "earth_fists_earth_smash", 0f);

            h.assertFalse(EarthBindings.isBound(caster), "earth smash must break the bender out of a binding");
            h.assertFalse(EarthBindings.isBound(ally), "earth is cancelled by earth: a rival's binding in front breaks");
            h.assertTrue(EarthBindings.isBound(myPrisoner), "the bender's own binding on a target is kept");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_fists", timeoutTicks = 80)
    public static void earthFistsConstructsOnlyKeepsTheGround(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_fists");
        int dirtOnFloorBefore = EarthTestSupport.count(h, Blocks.DIRT, 5);

        EarthTestSupport.withWorldEdits(EarthConfig.WorldEditMode.CONSTRUCTS_ONLY,
                () -> EarthTestSupport.cast(caster, "earth_fists", 0f));

        h.assertTrue(EarthTestSupport.at(h, 8, 4, 3).is(Blocks.DIRT), "constructs_only must leave the ground intact");
        List<EarthBlockConstruct> made = rocks(h);
        h.assertTrue(made.size() == 1 && !made.get(0).resolves(),
                "the player still sees a rock, and it will never become a block");
        h.runAtTickTime(60, () -> {
            h.assertTrue(EarthTestSupport.count(h, Blocks.DIRT, 5) == dirtOnFloorBefore,
                    "a phantom rock must not create a block where it lands");
            h.succeed();
        });
    }

    private static final String FISTS = "avatarbending:earth_fists";

    private static List<EarthBlockConstruct> held(GameTestHelper h) {
        return EarthTestSupport.entities(h, EarthBlockConstruct.class).stream()
                .filter(c -> c.mode() == EarthBlockConstruct.Mode.HELD).toList();
    }

    /**
     * The recorder's stage, reproduced: a flat smooth-stone floor, the caster looking (nearly) level
     * at a target 7 blocks ahead, and an unbendable concrete distance strip running straight ahead
     * of the feet. The look ray finds no ground in reach, so the tap must fall back to bendable
     * ground near the feet / in front - it may not fizzle.
     */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_fists", timeoutTicks = 80)
    public static void earthFistsTapOnTheShowcaseFloorStillLiftsARock(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.SMOOTH_STONE, 4);
        h.setBlock(8, 4, 2, Blocks.BLACK_CONCRETE);
        for (int d = 1; d <= 12; d++) h.setBlock(8, 4, 2 + d, d % 5 == 0 ? Blocks.RED_CONCRETE : Blocks.YELLOW_CONCRETE);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 3f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_fists");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 9));
        float start = husk.getHealth();
        int floorBefore = EarthTestSupport.count(h, Blocks.SMOOTH_STONE, 4);

        h.assertTrue(EarthTestSupport.cast(caster, "earth_fists", 0f), "the cast must be accepted");

        h.assertTrue(rocks(h).size() == 1, "a level look on a bendable floor must still lift ONE rock, got " + rocks(h).size());
        h.assertTrue(EarthTestSupport.count(h, Blocks.SMOOTH_STONE, 4) == floorBefore - 1,
                "the rock is a real block taken out of the floor near the feet");
        h.runAtTickTime(40, () -> {
            h.assertTrue(husk.getHealth() < start, "the punched rock must hit the target ahead");
            h.succeed();
        });
    }

    /**
     * Hold = compression, seen DURING the hold (earth spec #1: "holds the rock at chest height ...
     * visibly squeezing it smaller"): the chunks tear out and converge while the key is still down,
     * the rock is held in front of the chest, loose and big, then squeezed small and fused dense
     * before the release; the release punches that same rock away on the strike beat.
     */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_fists", timeoutTicks = 120)
    public static void earthFistsHoldGathersAndSqueezesTheRockWhileTheKeyIsHeld(GameTestHelper h) {
        java.util.Set<java.util.UUID> itemsBefore = EarthTestSupport.itemIds(h);
        EarthTestSupport.ground(h, Blocks.GRAVEL, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 3.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_fists").equip(FISTS);
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 11));
        float hp = husk.getHealth();
        int gravelBefore = EarthTestSupport.count(h, Blocks.GRAVEL, 4);
        h.assertTrue(CBeginChargePacket.begin(caster, FISTS), "the hold must begin");
        h.onEachTick(() -> EarthChargeTicker.tick(caster));
        EarthBlockConstruct[] rock = new EarthBlockConstruct[1];
        h.runAtTickTime(22, () -> {
            h.assertTrue(EarthTestSupport.count(h, Blocks.GRAVEL, 4) <= gravelBefore - 2,
                    "the chunks must tear out of the ground DURING the hold");
            List<EarthBlockConstruct> r = held(h);
            h.assertTrue(r.size() == 1, "one rock held during the hold, got " + r.size());
            rock[0] = r.get(0);
            Vec3 c = rock[0].position().add(0, rock[0].getBbHeight() / 2.0, 0);
            double up = c.y - caster.getY();
            double ahead = c.z - caster.getZ();
            h.assertTrue(up > 0.8 && up < 1.6, "held at chest height, was " + up);
            h.assertTrue(ahead > 0.4 && ahead < 1.4 && Math.abs(c.x - caster.getX()) < 0.3,
                    "held just in front of the chest, was " + ahead);
            h.assertTrue(rock[0].renderScale() > 1.0f, "gathered loose and big first, was " + rock[0].renderScale());
        });
        h.runAtTickTime(33, () -> {
            h.assertTrue(rock[0].heldUnreleased(), "still held until the release");
            h.assertTrue(rock[0].carried().is(Blocks.STONE), "squeezed dense before the release (gravel -> stone)");
            h.assertTrue(rock[0].renderScale() < 0.9f, "visibly squeezed smaller, was " + rock[0].renderScale());
            int gravelNow = EarthTestSupport.count(h, Blocks.GRAVEL, 4);
            CUseAbilityPacket.Release r = CUseAbilityPacket.release(caster, FISTS, 0f);
            h.assertTrue(r.fired() && r.charge() >= 0.99f, "a full hold fires, charge " + r.charge());
            h.assertTrue(rocks(h).stream().filter(c -> c.mode() != EarthBlockConstruct.Mode.HELD).toList().isEmpty()
                    && held(h).size() == 1 && held(h).get(0) == rock[0], "the release throws the held rock, no second one");
            h.assertTrue(EarthTestSupport.count(h, Blocks.GRAVEL, 4) == gravelNow, "the release takes nothing more");
        });
        h.runAtTickTime(36, () -> h.assertTrue(rock[0].mode() == EarthBlockConstruct.Mode.HELD,
                "the rock waits for the punch beat"));
        h.runAtTickTime(45, () -> h.assertTrue(rock[0].isRemoved() || rock[0].mode() != EarthBlockConstruct.Mode.HELD,
                "punched away on the strike beat"));
        h.runAtTickTime(90, () -> {
            h.assertTrue(husk.getHealth() < hp, "the dense rock must hit the target ahead");
            h.assertTrue(newDrops(h, itemsBefore) == 0, "nothing may drop");
            h.succeed();
        });
    }

    /** An abandoned hold leaves nothing hovering: the held rock drops and lands as a real block. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_fists", timeoutTicks = 100)
    public static void earthFistsAbandonedHoldDropsTheRock(GameTestHelper h) {
        com.avatarbending.gametest.AbilityGameTestSupport.holdPlotChunksLoaded(h);
        java.util.Set<java.util.UUID> itemsBefore = EarthTestSupport.itemIds(h);
        EarthTestSupport.ground(h, Blocks.GRAVEL, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 3.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_fists").equip(FISTS);
        CBeginChargePacket.begin(caster, FISTS);
        h.onEachTick(() -> EarthChargeTicker.tick(caster));
        BlockPos[] column = new BlockPos[1];
        boolean[] hole = new boolean[1];
        h.runAtTickTime(25, () -> {
            h.assertTrue(held(h).size() == 1, "a rock is held");
            column[0] = held(h).get(0).blockPosition(); // absolute: the rock's own cell, at floor + 1
            hole[0] = h.getLevel().getBlockState(column[0].below()).isAir();
            EarthTestSupport.state(caster).clearChargeStart();
        });
        h.runAtTickTime(80, () -> {
            h.assertTrue(EarthTestSupport.entities(h, EarthBlockConstruct.class).isEmpty(), "nothing may hover on");
            // The loose (unfused) rock falls straight down and settles as a real gravel block: into
            // the hole a chunk left under it, or on the floor.
            BlockPos landed = hole[0] ? column[0].below() : column[0];
            h.assertTrue(h.getLevel().getBlockState(landed).is(Blocks.GRAVEL),
                    "the dropped rock lands as a real block at " + landed + " (hole under it: " + hole[0] + ")");
            h.assertTrue(newDrops(h, itemsBefore) == 0, "nothing may drop");
            h.succeed();
        });
    }

    /** R with nothing to break still visibly strikes: the ground in front crumbles (visual only). */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_fists", timeoutTicks = 60)
    public static void earthFistsSmashWithNothingToBreakStillStrikesTheGround(GameTestHelper h) {
        java.util.Set<java.util.UUID> itemsBefore = EarthTestSupport.itemIds(h);
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 3.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_fists");
        int stoneBefore = EarthTestSupport.count(h, Blocks.STONE, 4);

        h.assertTrue(EarthTestSupport.cast(caster, "earth_fists_earth_smash", 0f), "the smash must be accepted");

        h.runAtTickTime(10, () -> {
            List<EarthBlockConstruct> pulse = EarthTestSupport.entities(h, EarthBlockConstruct.class);
            h.assertTrue(pulse.size() >= 2, "the strike must kick ground chunks up in front, got " + pulse.size());
            h.assertTrue(pulse.stream().allMatch(c -> !c.resolves() && c.ownedBy(caster) && c.getZ() > caster.getZ() + 0.5),
                    "the pulse chunks are in front, the caster's own, and never become blocks");
        });
        h.runAtTickTime(45, () -> {
            h.assertTrue(EarthTestSupport.count(h, Blocks.STONE, 4) == stoneBefore, "the pulse is visual: the ground stays");
            h.assertTrue(EarthTestSupport.entities(h, EarthBlockConstruct.class).isEmpty(), "the chunks have crumbled");
            h.assertTrue(newDrops(h, itemsBefore) == 0, "nothing may drop");
            h.succeed();
        });
    }
}
