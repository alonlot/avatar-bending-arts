package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.network.AnimationSync;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.AbilityGameTestSupport.cast;
import static com.avatarbending.gametest.AbilityGameTestSupport.freshFireState;
import static com.avatarbending.gametest.AbilityGameTestSupport.spawnCaster;
import static com.avatarbending.gametest.ProjectileGameTestSupport.AttackLog;
import static com.avatarbending.gametest.ProjectileGameTestSupport.blockAttacksOn;
import static com.avatarbending.gametest.ProjectileGameTestSupport.logAttacksOn;

/**
 * Plan 1D task 8: headless checks of Flame Knives (Fire spec ability 4) and its two variants, the
 * R blowtorch and the shift heat touch. Every cast goes through the real
 * {@code AbilityCaster.tryCast} via {@link AbilityGameTestSupport#cast}, so family gating, chi,
 * cooldown and the real {@code execute} all run. Same "empty" template and helpers as
 * {@code FireFistsGameTests}; the caster stands on a stone floor (feet y = 1, eye y = 2.62), so a
 * block placed at y = 2 straight ahead is on the look ray.
 *
 * <p><b>Face regression (rulings R-D / R-FWE).</b> The plan's heat touch seeded its position with
 * {@code BlockPos.containing(lookPoint)}; a ray's hit location lies ON the block face, so flooring
 * it lands one block off for rays travelling in the negative directions (and inside the block for
 * the positive ones for anything that needs the cell in FRONT of the face). The heat touch and
 * blowtorch tests therefore run in all four horizontal directions and straight down, not just the
 * one a lazy test would pick; each direction is its own test so a red run names the direction.
 *
 * <p>Event listeners are global to the Forge bus, so every listening test registers its listener,
 * casts synchronously, and unregisters in {@code finally}; each listener filters on the test's own
 * absolute positions so a neighbouring GameTest in the same batch is never seen or vetoed.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class FlameKnivesGameTests {

    private static final String ROOT = "avatarbending:flame_knives";
    private static final String BLOWTORCH = "avatarbending:flame_knives_blowtorch";
    private static final String HEAT_TOUCH = "avatarbending:flame_knives_heat_touch";

    private FlameKnivesGameTests() {}

    private static BenderState state() {
        return freshFireState(MasteryTier.NOVICE, ROOT);
    }

    private static void aimAt(ServerPlayer caster, GameTestHelper helper, double x, double y, double z) {
        // Not ServerPlayer.lookAt: it writes a packet to the (null) connection of a detached caster.
        Vec3 d = helper.absoluteVec(new Vec3(x, y, z)).subtract(caster.getEyePosition());
        double horizontal = Math.sqrt(d.x * d.x + d.z * d.z);
        float yaw = (float) (Math.atan2(-d.x, d.z) * (180.0 / Math.PI));
        float pitch = (float) (-(Math.atan2(d.y, horizontal) * (180.0 / Math.PI)));
        caster.setYRot(yaw);
        caster.setXRot(pitch);
        caster.setYHeadRot(yaw);
    }

    private static void assertNoItems(GameTestHelper helper, String when) {
        BlockPos min = helper.absolutePos(BlockPos.ZERO);
        BlockPos max = helper.absolutePos(new BlockPos(16, 6, 12));
        List<ItemEntity> items = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                new AABB(min, max).inflate(1.0));
        helper.assertTrue(items.isEmpty(), "no item may drop " + when + ", found " + items);
    }

    // ==================================================================
    // L: burning-fist melee
    // ==================================================================

    /** Hurts with the fire-bending damage type, ignites, spends chi, starts the cooldown. Red if
     *  {@code execute} stops hurting (no damage), uses another damage type (the type check), or
     *  forgets setSecondsOnFire (not on fire). */
    @GameTest(template = "empty", batch = "flameknives")
    public static void meleeHurtsAndIgnitesWithFireDamage(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 4));
        float startHealth = target.getHealth();
        BenderState state = state();
        float chiBefore = state.chi().get();

        boolean cast;
        List<net.minecraft.world.damagesource.DamageSource> sources;
        try (AttackLog log = logAttacksOn(target)) {
            cast = cast(caster, state, ROOT, 0f);
            sources = new ArrayList<>(log.sources);
        }

        helper.assertTrue(cast, "a Flame Knives cast with full chi and no cooldown must be accepted");
        helper.assertTrue(target.getHealth() < startHealth,
                "the slash is a melee hit: it must damage a husk 2 blocks ahead in the tick of the cast");
        helper.assertTrue(target.isOnFire(), "the burning fist must ignite what it hits");
        helper.assertTrue(sources.size() == 1, "exactly one hit per cast, got " + sources.size());
        helper.assertTrue(sources.get(0).is(FireDamage.FIRE_BENDING),
                "the hit must be fire-bending damage (is_fire), not a generic attack: " + sources.get(0));
        helper.assertTrue(sources.get(0).getEntity() == caster,
                "the bender must be credited as the causing entity");
        helper.assertTrue(Math.abs((chiBefore - state.chi().get()) - Abilities.REGISTRY.get(ROOT).orElseThrow().chiCost()) < 0.001f,
                "the cast must spend exactly the ability's chi cost");
        helper.assertFalse(state.cooldowns().isReady(ROOT), "the cast must start the cooldown");
        helper.succeed();
    }

    /** A target beyond arm's reach is untouched, but the swing still costs chi. Red if the range
     *  constant is blown out (e.g. the raycast range becomes 10). */
    @GameTest(template = "empty", batch = "flameknives")
    public static void meleeDoesNotReachADistantTarget(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 1, 0f, 0f);
        LivingEntity target = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 9));
        float startHealth = target.getHealth();
        BenderState state = state();
        float chiBefore = state.chi().get();

        helper.assertTrue(cast(caster, state, ROOT, 0f), "the swing is accepted");
        helper.assertTrue(target.getHealth() == startHealth, "a husk 8 blocks away must not be hurt by a melee slash");
        helper.assertFalse(target.isOnFire(), "and must not be ignited");
        helper.assertTrue(state.chi().get() < chiBefore, "a whiffed swing still costs chi");
        helper.succeed();
    }

    /** No hitting through cover (Targeting.raycastEntity stops at the first block). Red if the
     *  ability stops using the cover-aware raycast. */
    @GameTest(template = "empty", batch = "flameknives")
    public static void meleeDoesNotHitThroughAWall(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        helper.setBlock(2, 1, 3, Blocks.STONE);
        helper.setBlock(2, 2, 3, Blocks.STONE);
        LivingEntity target = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 4));
        float startHealth = target.getHealth();

        helper.assertTrue(cast(caster, state(), ROOT, 0f), "the swing is accepted");
        helper.assertTrue(target.getHealth() == startHealth, "a wall between caster and target blocks the slash");
        helper.succeed();
    }

    /** Milestone review M1: a target that refuses the hit (a claim / PvP mod cancelling the
     *  attack) must not be set on fire. Red if ignition is no longer guarded by hurt()'s result. */
    @GameTest(template = "empty", batch = "flameknives")
    public static void aRefusedHitDoesNotIgnite(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 4));
        float startHealth = target.getHealth();

        try (AttackLog log = blockAttacksOn(target)) {
            helper.assertTrue(cast(caster, state(), ROOT, 0f), "the swing is accepted");
            helper.assertTrue(log.sources.size() == 1, "the attack must have been attempted exactly once");
        }
        helper.assertTrue(target.getHealth() == startHealth, "the vetoed attack must do no damage");
        helper.assertFalse(target.isOnFire(), "a vetoed attack must not ignite the target (M1)");
        helper.succeed();
    }

    // ==================================================================
    // R: blowtorch beam that melts metal
    // ==================================================================

    /** One lane: caster at (cx, 1, cz) facing {@code yaw}; iron bars 3 blocks ahead at eye
     *  height, an iron block (NOT meltable) 6 ahead as the backstop. */
    private static void barsMeltInDirection(GameTestHelper helper, int cx, int cz, float yaw, int dx, int dz) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, cx, 1, cz, yaw, 0f);
        BlockPos bars = new BlockPos(cx + 3 * dx, 2, cz + 3 * dz);
        BlockPos backstop = new BlockPos(cx + 6 * dx, 2, cz + 6 * dz);
        helper.setBlock(bars, Blocks.IRON_BARS);
        helper.setBlock(backstop, Blocks.IRON_BLOCK);

        boolean cast = cast(caster, state(), BLOWTORCH, 0f);

        helper.assertTrue(cast, "the blowtorch variant must be castable once the family is learned");
        helper.assertTrue(helper.getBlockState(bars).isAir(),
                "iron bars on the beam must melt, got " + helper.getBlockState(bars));
        helper.assertTrue(helper.getBlockState(backstop).is(Blocks.IRON_BLOCK),
                "the beam stops at an iron BLOCK (metal blocks are not cut), got " + helper.getBlockState(backstop));
        assertNoItems(helper, "from melted iron bars");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "flameknives")
    public static void blowtorchMeltsBarsLookingPlusZ(GameTestHelper helper) {
        barsMeltInDirection(helper, 2, 2, 0f, 0, 1);
    }

    @GameTest(template = "empty", batch = "flameknives")
    public static void blowtorchMeltsBarsLookingPlusX(GameTestHelper helper) {
        barsMeltInDirection(helper, 2, 5, -90f, 1, 0);
    }

    @GameTest(template = "empty", batch = "flameknives")
    public static void blowtorchMeltsBarsLookingMinusX(GameTestHelper helper) {
        barsMeltInDirection(helper, 13, 5, 90f, -1, 0);
    }

    @GameTest(template = "empty", batch = "flameknives")
    public static void blowtorchMeltsBarsLookingMinusZ(GameTestHelper helper) {
        barsMeltInDirection(helper, 2, 9, 180f, 0, -1);
    }

    /** Looking straight down at a lantern on the floor ahead is not needed; instead aim at the
     *  lantern and the chain so the three other meltable shapes are exercised too. */
    @GameTest(template = "empty", batch = "flameknives")
    public static void blowtorchCutsAChainAndALantern(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer chainCaster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        BlockPos chain = new BlockPos(2, 2, 5);
        helper.setBlock(chain, Blocks.CHAIN.defaultBlockState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
        aimAt(chainCaster, helper, 2.5, 2.5, 5.5);

        ServerPlayer lanternCaster = spawnCaster(helper, 9, 1, 2, 0f, 0f);
        BlockPos lantern = new BlockPos(9, 1, 5);
        helper.setBlock(lantern, Blocks.LANTERN);
        aimAt(lanternCaster, helper, 9.5, 1.25, 5.5);

        helper.assertTrue(cast(chainCaster, state(), BLOWTORCH, 0f), "chain cast accepted");
        helper.assertTrue(cast(lanternCaster, state(), BLOWTORCH, 0f), "lantern cast accepted");

        helper.assertTrue(helper.getBlockState(chain).isAir(), "the chain must melt (Korra cutting Tenzin's chains)");
        helper.assertTrue(helper.getBlockState(lantern).isAir(), "the lantern must melt");
        assertNoItems(helper, "from a melted chain or lantern");
        helper.succeed();
    }

    /**
     * An iron door loses BOTH halves, drops no door item, and is ONE edit: exactly one BreakEvent is
     * posted for the pair (the aimed half), not one per half.
     *
     * <p>What this pins, precisely: the end state (both halves air, no item) and the single break
     * event. It does NOT independently prove {@code FireWorldEdit.breakBlock}'s explicit partner
     * removal: vanilla's own {@code DoorBlock.updateShape} also clears the lower half when the upper
     * goes, so with the explicit removal deleted the end state is the same. Red if the door is not
     * cut at all ({@code meltMetal} stops accepting {@code IRON_DOOR}: both halves remain), if an item
     * drops, or if the partner is removed as a second, separate edit (two BreakEvents).
     */
    @GameTest(template = "empty", batch = "flameknives")
    public static void blowtorchCutsAWholeIronDoorAndDropsNothing(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        BlockState lower = Blocks.IRON_DOOR.defaultBlockState()
                .setValue(DoorBlock.FACING, Direction.NORTH).setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER);
        BlockPos lowerPos = new BlockPos(2, 1, 5);
        BlockPos upperPos = new BlockPos(2, 2, 5);
        helper.setBlock(lowerPos, lower);
        helper.setBlock(upperPos, lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        helper.assertTrue(helper.getBlockState(upperPos).is(Blocks.IRON_DOOR), "setup: a two-block door");
        aimAt(caster, helper, 2.5, 2.5, 5.5);

        BlockPos lowerAbs = helper.absolutePos(lowerPos), upperAbs = helper.absolutePos(upperPos);
        List<BlockPos> breaks = new ArrayList<>();
        Consumer<BlockEvent.BreakEvent> listener = e -> {
            if (e.getPos().equals(lowerAbs) || e.getPos().equals(upperAbs)) breaks.add(e.getPos().immutable());
        };
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, BlockEvent.BreakEvent.class, listener);
        try {
            helper.assertTrue(cast(caster, state(), BLOWTORCH, 0f), "cast accepted");
        } finally {
            MinecraftForge.EVENT_BUS.unregister(listener);
        }

        helper.assertTrue(helper.getBlockState(upperPos).isAir(), "upper door half must melt");
        helper.assertTrue(helper.getBlockState(lowerPos).isAir(), "lower door half must melt with it");
        helper.assertTrue(breaks.size() == 1,
                "the door pair must be ONE break edit (one BreakEvent), saw " + breaks);
        assertNoItems(helper, "from a melted iron door");
        helper.succeed();
    }

    /** The beam is stopped by an ordinary wall: the bars behind it survive. Red if the march
     *  ignores {@code stopAt} and keeps clipping past a block it did not cut. */
    @GameTest(template = "empty", batch = "flameknives")
    public static void blowtorchDoesNotMeltThroughAWall(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        BlockPos wall = new BlockPos(2, 2, 4);
        BlockPos hidden = new BlockPos(2, 2, 6);
        helper.setBlock(wall, Blocks.STONE);
        helper.setBlock(hidden, Blocks.IRON_BARS);

        helper.assertTrue(cast(caster, state(), BLOWTORCH, 0f), "cast accepted");

        helper.assertTrue(helper.getBlockState(wall).is(Blocks.STONE), "the wall stays");
        helper.assertTrue(helper.getBlockState(hidden).is(Blocks.IRON_BARS),
                "bars behind a wall must survive: the beam does not pass through stone");
        helper.succeed();
    }

    /** The beam cuts through a fixture and keeps going: two separated bars both melt. Red if the
     *  beam stops after its first cut. */
    @GameTest(template = "empty", batch = "flameknives")
    public static void blowtorchContinuesPastACutFixture(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        BlockPos near = new BlockPos(2, 2, 4);
        BlockPos far = new BlockPos(2, 2, 8);
        helper.setBlock(near, Blocks.IRON_BARS);
        helper.setBlock(far, Blocks.IRON_BARS);

        helper.assertTrue(cast(caster, state(), BLOWTORCH, 0f), "cast accepted");

        helper.assertTrue(helper.getBlockState(near).isAir(), "the near bars melt");
        helper.assertTrue(helper.getBlockState(far).isAir(), "and the beam continues through to the far bars");
        helper.succeed();
    }

    /** Master spec 5.4's per-ability block cap: a row of nine bars, a cap of eight. Red if the
     *  BlockEditBudget is dropped or enlarged (the ninth would melt too). */
    @GameTest(template = "empty", batch = "flameknives")
    public static void blowtorchRespectsTheBlockCap(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        int total = 9; // z = 3..11
        for (int i = 0; i < total; i++) helper.setBlock(new BlockPos(2, 2, 3 + i), Blocks.IRON_BARS);

        helper.assertTrue(cast(caster, state(), BLOWTORCH, 0f), "cast accepted");

        int melted = 0;
        for (int i = 0; i < total; i++) {
            if (helper.getBlockState(new BlockPos(2, 2, 3 + i)).isAir()) melted++;
        }
        helper.assertTrue(melted == 8, "a blowtorch cut must be capped at 8 fixtures per cast, melted " + melted);
        helper.assertTrue(helper.getBlockState(new BlockPos(2, 2, 11)).is(Blocks.IRON_BARS),
                "the ninth bars (the farthest) must be left standing");
        helper.succeed();
    }

    /** A claim mod cancelling the BreakEvent keeps the metal AND stops the beam there: the
     *  second bars are never even offered to the event. Red if meltMetal skips the BreakEvent. */
    @GameTest(template = "empty", batch = "flameknives")
    public static void aVetoedMeltLeavesTheMetalAndStopsTheBeam(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        BlockPos first = new BlockPos(2, 2, 4);
        BlockPos second = new BlockPos(2, 2, 6);
        helper.setBlock(first, Blocks.IRON_BARS);
        helper.setBlock(second, Blocks.IRON_BARS);
        BlockPos firstAbs = helper.absolutePos(first);
        BlockPos secondAbs = helper.absolutePos(second);

        List<BlockPos> seen = new ArrayList<>();
        Consumer<BlockEvent.BreakEvent> listener = e -> {
            if (e.getPos().equals(firstAbs) || e.getPos().equals(secondAbs)) {
                seen.add(e.getPos().immutable());
                e.setCanceled(true);
            }
        };
        boolean cast;
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, BlockEvent.BreakEvent.class, listener);
        try {
            cast = cast(caster, state(), BLOWTORCH, 0f);
        } finally {
            MinecraftForge.EVENT_BUS.unregister(listener);
        }

        helper.assertTrue(cast, "the cast itself is accepted; only the world edit is refused");
        helper.assertTrue(seen.size() == 1 && seen.get(0).equals(firstAbs),
                "the veto must stop the beam at the first fixture, saw " + seen);
        helper.assertTrue(helper.getBlockState(first).is(Blocks.IRON_BARS), "vetoed bars must stay");
        helper.assertTrue(helper.getBlockState(second).is(Blocks.IRON_BARS), "bars beyond a veto must stay");
        helper.succeed();
    }

    // ==================================================================
    // shift: heat an object by touch
    // ==================================================================

    /** Cobblestone 2 blocks ahead (nearest face at 1.5) becomes stone. The caller picks the
     *  direction; see the class javadoc for why every direction has its own test. */
    private static void touchSmeltsInDirection(GameTestHelper helper, int cx, int cz, float yaw, int dx, int dz) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, cx, 1, cz, yaw, 0f);
        BlockPos target = new BlockPos(cx + 2 * dx, 2, cz + 2 * dz);
        helper.setBlock(target, Blocks.COBBLESTONE);
        BenderState state = state();
        float chiBefore = state.chi().get();

        boolean cast = cast(caster, state, HEAT_TOUCH, 0f);

        helper.assertTrue(cast, "the heat-touch variant must be castable once the family is learned");
        helper.assertTrue(helper.getBlockState(target).is(Blocks.STONE),
                "the touched cobblestone must be smelted to stone, got " + helper.getBlockState(target));
        helper.assertTrue(state.chi().get() < chiBefore, "the touch costs chi");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "flameknives")
    public static void heatTouchSmeltsLookingPlusZ(GameTestHelper helper) {
        touchSmeltsInDirection(helper, 2, 2, 0f, 0, 1);
    }

    @GameTest(template = "empty", batch = "flameknives")
    public static void heatTouchSmeltsLookingPlusX(GameTestHelper helper) {
        touchSmeltsInDirection(helper, 2, 5, -90f, 1, 0);
    }

    @GameTest(template = "empty", batch = "flameknives")
    public static void heatTouchSmeltsLookingMinusX(GameTestHelper helper) {
        touchSmeltsInDirection(helper, 13, 5, 90f, -1, 0);
    }

    @GameTest(template = "empty", batch = "flameknives")
    public static void heatTouchSmeltsLookingMinusZ(GameTestHelper helper) {
        touchSmeltsInDirection(helper, 2, 9, 180f, 0, -1);
    }

    /** Straight down at the floor: the hit location is on the TOP face (y = 1.0), so flooring it
     *  lands in the air ABOVE the block - the downward form of the same bug. */
    @GameTest(template = "empty", batch = "flameknives")
    public static void heatTouchSmeltsLookingDown(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 4, 1, 4, 0f, 90f);
        BlockPos floor = new BlockPos(4, 0, 4);
        helper.setBlock(floor, Blocks.COBBLESTONE);

        helper.assertTrue(cast(caster, state(), HEAT_TOUCH, 0f), "cast accepted");

        helper.assertTrue(helper.getBlockState(floor).is(Blocks.STONE),
                "cobblestone under the caster's gaze must be smelted, got " + helper.getBlockState(floor));
        helper.succeed();
    }

    /** Sand (to glass) and clay (to terracotta) too: the other two heatTransform recipes, driven
     *  by the ability. Sand sits on a stone pillar so it does not fall. */
    @GameTest(template = "empty", batch = "flameknives")
    public static void heatTouchTurnsSandToGlassAndClayToTerracotta(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer sandCaster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        helper.setBlock(2, 1, 4, Blocks.STONE);
        helper.setBlock(2, 2, 4, Blocks.SAND);
        ServerPlayer clayCaster = spawnCaster(helper, 9, 1, 2, 0f, 0f);
        helper.setBlock(9, 2, 4, Blocks.CLAY);

        helper.assertTrue(cast(sandCaster, state(), HEAT_TOUCH, 0f), "sand cast accepted");
        helper.assertTrue(cast(clayCaster, state(), HEAT_TOUCH, 0f), "clay cast accepted");

        helper.assertTrue(helper.getBlockState(new BlockPos(2, 2, 4)).is(Blocks.GLASS), "sand must become glass");
        helper.assertTrue(helper.getBlockState(new BlockPos(9, 2, 4)).is(Blocks.TERRACOTTA),
                "clay must become terracotta");
        helper.succeed();
    }

    /** Reach: arm's length only. Red if the touch range is blown out. */
    @GameTest(template = "empty", batch = "flameknives")
    public static void heatTouchDoesNotReachFarBlocks(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 1, 0f, 0f);
        BlockPos far = new BlockPos(2, 2, 7);
        helper.setBlock(far, Blocks.COBBLESTONE);

        helper.assertTrue(cast(caster, state(), HEAT_TOUCH, 0f), "the touch is accepted");
        helper.assertTrue(helper.getBlockState(far).is(Blocks.COBBLESTONE), "a block 6 away must not be heated");
        helper.succeed();
    }

    /** The touch targets the FIRST block hit: a stone block in front shields the cobblestone
     *  behind it (the hit position is the hit block, never a cell beyond). */
    @GameTest(template = "empty", batch = "flameknives")
    public static void heatTouchOnlyTouchesTheFirstBlock(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        helper.setBlock(2, 2, 4, Blocks.STONE);
        BlockPos behind = new BlockPos(2, 2, 5);
        helper.setBlock(behind, Blocks.COBBLESTONE);

        helper.assertTrue(cast(caster, state(), HEAT_TOUCH, 0f), "the touch is accepted");
        helper.assertTrue(helper.getBlockState(behind).is(Blocks.COBBLESTONE),
                "the cobblestone behind the first block must be untouched");
        helper.succeed();
    }

    /** A claim mod cancelling the place event restores the block; the cast itself still counts
     *  (chi, cooldown). Red if the edit bypasses FireWorldEdit's veto handling. */
    @GameTest(template = "empty", batch = "flameknives")
    public static void aVetoedTouchRestoresTheBlock(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        BlockPos target = new BlockPos(2, 2, 4);
        helper.setBlock(target, Blocks.COBBLESTONE);
        BlockPos abs = helper.absolutePos(target);
        BenderState state = state();
        float chiBefore = state.chi().get();

        List<BlockPos> vetoed = new ArrayList<>();
        Consumer<BlockEvent.EntityPlaceEvent> listener = e -> {
            if (e.getPos().equals(abs)) {
                vetoed.add(e.getPos().immutable());
                e.setCanceled(true);
            }
        };
        boolean cast;
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, BlockEvent.EntityPlaceEvent.class, listener);
        try {
            cast = cast(caster, state, HEAT_TOUCH, 0f);
        } finally {
            MinecraftForge.EVENT_BUS.unregister(listener);
        }

        helper.assertTrue(cast, "the cast is accepted; only the world edit is refused");
        helper.assertTrue(vetoed.size() == 1, "exactly one place event for the touched block, got " + vetoed);
        helper.assertTrue(helper.getBlockState(target).is(Blocks.COBBLESTONE),
                "a vetoed smelt must restore the cobblestone, got " + helper.getBlockState(target));
        helper.assertTrue(state.chi().get() < chiBefore, "a vetoed cast still spent its chi");
        helper.succeed();
    }

    // ==================================================================
    // Family, cooldown and animation seam
    // ==================================================================

    /** The family gate on real variants (AbilityFamilyGameTests could only test the root while no
     *  variant existed): refused with the family unlearned, accepted once the ROOT is learned. */
    @GameTest(template = "empty", batch = "flameknives")
    public static void variantsAreRefusedUntilTheFamilyIsLearned(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        Abilities.bootstrap();
        BenderState state = new BenderState();
        state.forceElement(Element.FIRE);
        state.setTier(MasteryTier.NOVICE);
        float chiBefore = state.chi().get();

        helper.assertFalse(cast(caster, state, BLOWTORCH, 0f), "blowtorch refused before the family is learned");
        helper.assertFalse(cast(caster, state, HEAT_TOUCH, 0f), "heat touch refused before the family is learned");
        helper.assertTrue(state.chi().get() == chiBefore, "refused casts spend no chi");

        var learned = Abilities.REGISTRY.learn(state, ROOT);
        helper.assertTrue(learned.isPresent() && learned.get().result() == BenderState.LearnResult.LEARNED,
                "setup: learning the Flame Knives root must succeed");
        state.equip(ROOT);

        helper.assertTrue(cast(caster, state, BLOWTORCH, 0f), "blowtorch accepted once the family is learned");
        helper.assertTrue(cast(caster, state, HEAT_TOUCH, 0f), "heat touch accepted once the family is learned");
        helper.succeed();
    }

    /** Cooldown is per variant id: casting the blowtorch (20 ticks) leaves the primary ready and
     *  refuses a second blowtorch. Red if variants share the root's cooldown slot. */
    @GameTest(template = "empty", batch = "flameknives")
    public static void cooldownIsPerVariant(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        BenderState state = state();

        helper.assertTrue(cast(caster, state, BLOWTORCH, 0f), "first blowtorch accepted");
        helper.assertFalse(state.cooldowns().isReady(BLOWTORCH), "the blowtorch is cooling down");
        helper.assertTrue(state.cooldowns().isReady(ROOT), "the primary is unaffected by the variant's cooldown");
        helper.assertTrue(state.cooldowns().isReady(HEAT_TOUCH), "so is the other variant");
        helper.assertFalse(cast(caster, state, BLOWTORCH, 0f), "an immediate second blowtorch is refused");
        helper.assertTrue(cast(caster, state, ROOT, 0f), "the primary can still be cast");
        helper.succeed();
    }

    /** Every Flame Knives cast, hit or miss, emits exactly one player-emitter VfxSpec: that packet
     *  is what starts the release clip on every viewer (CastAnimationRules), and the clips are
     *  bound to each ability id. Red if an execute path (a heat touch that changes nothing, a
     *  slash that hits nothing) skips its effect and so its animation. */
    @GameTest(template = "empty", batch = "flameknives")
    public static void everyCastEmitsOneCastTimeEffect(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        BenderState state = state();

        int before = AnimationSync.vfxEmissions(caster);
        helper.assertTrue(cast(caster, state, ROOT, 0f), "slash accepted");
        helper.assertTrue(AnimationSync.vfxEmissions(caster) == before + 1, "the slash emits one effect (a miss too)");
        helper.assertTrue(cast(caster, state, BLOWTORCH, 0f), "blowtorch accepted");
        helper.assertTrue(AnimationSync.vfxEmissions(caster) == before + 2, "the blowtorch emits one effect");
        helper.assertTrue(cast(caster, state, HEAT_TOUCH, 0f), "heat touch accepted");
        helper.assertTrue(AnimationSync.vfxEmissions(caster) == before + 3,
                "the heat touch emits one effect even when it touches nothing it can change");
        helper.succeed();
    }
}
