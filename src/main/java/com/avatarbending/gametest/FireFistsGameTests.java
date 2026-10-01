package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.AbilityGameTestSupport.FIRE_FISTS_ID;
import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.AbilityGameTestSupport.cast;
import static com.avatarbending.gametest.AbilityGameTestSupport.freshFireState;
import static com.avatarbending.gametest.AbilityGameTestSupport.newDetachedServerPlayer;
import static com.avatarbending.gametest.AbilityGameTestSupport.spawnCaster;

/**
 * Headless verification of the six Fire Fists acceptance checks from Task 8 that could not be
 * driven through the client GUI (see task-8-report.md). Every test shares the single "empty"
 * structure template (see {@link AbilityGameTestSupport}): a block-free 16x6x12 volume that the
 * GameTest framework clears and reserves per test instance. Each test builds its own floor,
 * player and mob into that volume with {@link GameTestHelper}.
 *
 * <p>None of these tests drive {@code CUseAbilityPacket} over an actual network connection -
 * GameTests run headless with no client, so there is nothing to send a packet from. Instead
 * {@link AbilityGameTestSupport#cast} calls {@code AbilityCaster.tryCast}, the very method
 * {@code CUseAbilityPacket.handle} delegates to, so the whole server-authority validation chain
 * (bender, family learned, cooldown, element, tier, charge clamp, chi spend, cooldown set,
 * execute) runs for real against a real {@link ServerPlayer}; only the packet
 * encode/decode/dispatch plumbing is untested here. (Before foundation task F5 this suite
 * carried an inlined copy of that chain, which could silently drift from the handler.)
 *
 * <p>Players, floors and the cast harness live in {@link AbilityGameTestSupport}, which also
 * explains why players are built with {@code new ServerPlayer} rather than
 * {@link GameTestHelper#makeMockServerPlayerInLevel()}.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class FireFistsGameTests {

    private FireFistsGameTests() {}

    // ------------------------------------------------------------------
    // Check 1: fires and damages.
    // ------------------------------------------------------------------
    @GameTest(template = "empty")
    public static void firesAndDamagesTarget(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        // A zombie, not a pig: its hitbox (~1.95 tall) actually reaches the caster's eye
        // height (~1.62) on a level look vector, where a pig's (~0.9 tall) would not.
        LivingEntity target = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 6));
        float startingHealth = target.getHealth();

        BenderState state = freshFireState();
        boolean cast = cast(caster, state, FIRE_FISTS_ID, 0f);

        helper.assertTrue(cast, "an uncharged cast with full chi and no cooldown must be accepted");
        helper.assertTrue(target.getHealth() < startingHealth,
                "Fire Fists must damage a living entity on the caster's look vector");
        helper.assertTrue(target.isOnFire(), "Fire Fists must ignite the entity it hits");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Check 2: charge scales damage.
    // ------------------------------------------------------------------
    @GameTest(template = "empty")
    public static void chargeScalesDamage(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);

        ServerPlayer casterUncharged = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity targetUncharged =
                helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 6));
        float healthBeforeUncharged = targetUncharged.getHealth();
        cast(casterUncharged, freshFireState(), FIRE_FISTS_ID, 0f);
        float uncharedDamage = healthBeforeUncharged - targetUncharged.getHealth();

        // A separate lane far enough away in X that neither caster's raycast box can ever
        // reach the other lane's player or mob.
        ServerPlayer casterCharged = spawnCaster(helper, 10, 1, 2, 0f, 0f);
        LivingEntity targetCharged =
                helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(10, 1, 6));
        float healthBeforeCharged = targetCharged.getHealth();
        cast(casterCharged, freshFireState(), FIRE_FISTS_ID, 1f);
        float chargedDamage = healthBeforeCharged - targetCharged.getHealth();

        helper.assertTrue(uncharedDamage > 0f, "the uncharged shot must have dealt damage at all");
        helper.assertTrue(chargedDamage > uncharedDamage,
                "a fully charged cast must deal strictly more damage than an uncharged one "
                        + "(uncharged=" + uncharedDamage + ", charged=" + chargedDamage + ")");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Check 3: cooldown blocks a second, immediate cast.
    // ------------------------------------------------------------------
    @GameTest(template = "empty")
    public static void cooldownBlocksImmediateSecondCast(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        BenderState state = freshFireState();

        boolean first = cast(caster, state, FIRE_FISTS_ID, 0f);
        float chiAfterFirstCast = state.chi().get();
        boolean second = cast(caster, state, FIRE_FISTS_ID, 0f);
        float chiAfterSecondAttempt = state.chi().get();

        helper.assertTrue(first, "the first cast must succeed");
        helper.assertFalse(state.cooldowns().isReady(FIRE_FISTS_ID),
                "the ability must be on cooldown immediately after casting");
        helper.assertFalse(second, "a second, immediate cast must be refused by the cooldown");
        helper.assertTrue(chiAfterSecondAttempt == chiAfterFirstCast,
                "a refused cast must not spend chi a second time");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Check 4: chi is spent and regenerates.
    // ------------------------------------------------------------------
    @GameTest(template = "empty")
    public static void chiIsSpentAndRegenerates(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        BenderState state = freshFireState();
        float chiBeforeCast = state.chi().get();

        boolean cast = cast(caster, state, FIRE_FISTS_ID, 0f);
        float chiAfterCast = state.chi().get();
        helper.assertTrue(cast, "the cast must succeed so there is chi to observe being spent");
        helper.assertTrue(chiAfterCast < chiBeforeCast, "casting must reduce chi");

        // Mirrors BenderCapability#tickPlayer's own regen call (0.25 chi/tick, multiplier 1.0),
        // driven by the GameTest scheduler instead of a real player tick event so this runs
        // headless.
        helper.runAtTickTime(10, () -> {
            for (int i = 0; i < 10; i++) {
                state.chi().tick(0.25f, 1.0f);
            }
            float chiAfterRegen = state.chi().get();
            helper.assertTrue(chiAfterRegen > chiAfterCast,
                    "chi must have regenerated after ticking (after cast=" + chiAfterCast
                            + ", after regen=" + chiAfterRegen + ")");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // Check 5: BenderData round-trips through real NBT via a real player capability.
    // ------------------------------------------------------------------
    @GameTest(template = "empty")
    public static void benderDataSurvivesNbtRoundTrip(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer source = newDetachedServerPlayer(helper);
        ServerPlayer sink = newDetachedServerPlayer(helper);

        BenderData sourceData = BenderData.of(source).resolve()
                .orElseThrow(() -> new IllegalStateException(
                        "BenderData capability was not attached to the mock player"));
        BenderState state = sourceData.state();
        state.forceElement(Element.FIRE);
        state.setTier(MasteryTier.MASTER);
        BenderState.LearnResult learned =
                state.learn(FIRE_FISTS_ID, Element.FIRE, MasteryTier.NOVICE);
        helper.assertTrue(learned == BenderState.LearnResult.LEARNED,
                "setup: learning fire_fists as a fire master must succeed, got " + learned);
        state.equip(FIRE_FISTS_ID);
        state.chi().spend(37f);
        float chiBeforeRoundTrip = state.chi().get();

        CompoundTag tag = sourceData.serializeNBT();

        BenderData sinkData = BenderData.of(sink).resolve()
                .orElseThrow(() -> new IllegalStateException(
                        "BenderData capability was not attached to the mock player"));
        sinkData.deserializeNBT(tag);
        BenderState restored = sinkData.state();

        helper.assertTrue(restored.getElement() == Element.FIRE,
                "element must survive the round trip");
        helper.assertTrue(restored.getTier() == MasteryTier.MASTER,
                "tier must survive the round trip");
        helper.assertTrue(restored.getLearned().contains(FIRE_FISTS_ID),
                "the learned set must survive the round trip");
        helper.assertTrue(FIRE_FISTS_ID.equals(restored.getEquipped()),
                "the equipped ability must survive the round trip");
        helper.assertTrue(Math.abs(restored.chi().get() - chiBeforeRoundTrip) < 0.001f,
                "chi must survive the round trip");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Check 6a: fire burns the world.
    // ------------------------------------------------------------------
    @GameTest(template = "empty")
    public static void igniteAtBurnsFlammableGround(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        // A flammable patch right under the caster's feet; aiming straight down lands the
        // clipped ray on this block's top face, so igniteAt's support check has something to
        // catch fire on (see Targeting#lookPoint / FireFists#igniteAt).
        helper.setBlock(3, 0, 3, Blocks.OAK_PLANKS);

        ServerPlayer caster = spawnCaster(helper, 3, 1, 3, 0f, 90f); // looking straight down

        cast(caster, freshFireState(), FIRE_FISTS_ID, 0f);

        boolean fireAppeared = false;
        for (int dx = -1; dx <= 1 && !fireAppeared; dx++) {
            for (int dz = -1; dz <= 1 && !fireAppeared; dz++) {
                if (helper.getBlockState(new BlockPos(3 + dx, 1, 3 + dz)).is(Blocks.FIRE)) {
                    fireAppeared = true;
                }
            }
        }
        helper.assertTrue(fireAppeared,
                "casting at a flammable surface must set fire to the world (master spec 5.4)");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Check 6b: line of sight is respected (the A1 regression test).
    // ------------------------------------------------------------------
    @GameTest(template = "empty")
    public static void wallBlocksDamageAndIgnitionThroughCover(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        // A solid wall spanning from the floor to above the caster's eye height, directly on
        // the look vector between the caster and the target.
        helper.setBlock(2, 1, 5, Blocks.STONE);
        helper.setBlock(2, 2, 5, Blocks.STONE);

        ServerPlayer caster = spawnCaster(helper, 2, 1, 2, 0f, 0f);
        LivingEntity target = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 8));
        float startingHealth = target.getHealth();

        boolean cast = cast(caster, freshFireState(), FIRE_FISTS_ID, 0f);

        helper.assertTrue(cast, "the cast itself must still be accepted (only the hit is blocked)");
        helper.assertTrue(target.getHealth() == startingHealth,
                "a solid wall between caster and target must prevent damage through cover (A1)");
        helper.assertFalse(target.isOnFire(),
                "a solid wall between caster and target must prevent ignition through cover (A1)");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Check 6c: C-1 regression - ignition on a +Z (wall) look direction.
    //
    // Targeting#lookBlock/FireFists#igniteAt used to seed the ignite volume with
    // BlockPos.containing(hit.getLocation()), which floors the surface-exact hit point onto
    // the wrong side of the face whenever the ray travels in a positive axis direction: here,
    // z = 5.0 (the wall's near face) floors to z = 5, i.e. the wall block itself, which is
    // never air, so igniteAt's `!isAir()` guard skipped every position and nothing ignited.
    // Check 6a above only ever exercised the -Y (straight down) direction, where flooring
    // happens to land on the correct side, which is exactly how this bug hid from that test.
    // ------------------------------------------------------------------
    @GameTest(template = "empty")
    public static void igniteAtBurnsWallOnPositiveZLookDirection(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        // Flammable so the seed position (adjacent to its near face) has support to catch
        // fire on regardless of whether anything solid sits directly beneath it.
        helper.setBlock(3, 1, 5, Blocks.OAK_PLANKS);
        helper.setBlock(3, 2, 5, Blocks.OAK_PLANKS);

        // Eye height at relY=1 lands the look-vector clip on the upper wall block (see the
        // identical geometry in wallBlocksDamageAndIgnitionThroughCover above).
        ServerPlayer caster = spawnCaster(helper, 3, 1, 2, 0f, 0f); // looking straight along +Z

        cast(caster, freshFireState(), FIRE_FISTS_ID, 0f);

        helper.assertTrue(helper.getBlockState(new BlockPos(3, 2, 4)).is(Blocks.FIRE),
                "casting into a wall on the +Z axis must ignite the air in front of the wall's "
                        + "near face, not the wall block itself (C-1)");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Check 6d: C-1 regression - ignition on a +Y (ceiling) look direction.
    //
    // Same bug as 6c, mirrored onto the vertical axis: looking straight up, the hit point's
    // y = 3.0 (the ceiling's underside) used to floor to y = 3, the ceiling block itself.
    // ------------------------------------------------------------------
    @GameTest(template = "empty")
    public static void igniteAtBurnsCeilingOnPositiveYLookDirection(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        // Flammable so the seed position (directly below it) has support to catch fire on.
        helper.setBlock(3, 3, 3, Blocks.OAK_PLANKS);

        ServerPlayer caster = spawnCaster(helper, 3, 1, 3, 0f, -90f); // looking straight up

        cast(caster, freshFireState(), FIRE_FISTS_ID, 0f);

        helper.assertTrue(helper.getBlockState(new BlockPos(3, 2, 3)).is(Blocks.FIRE),
                "casting into a ceiling on the +Y axis must ignite the air below the ceiling's "
                        + "underside, not the ceiling block itself (C-1)");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Check 6e: a fully charged cast actually ignites more than a single block across the
    // 3x3x3 volume. Every prior test only ever asserted "fire appeared somewhere" across a
    // 3x3 scan; none confirmed the radius-1 expansion actually lights up more than one spot.
    // ------------------------------------------------------------------
    @GameTest(template = "empty")
    public static void chargedCastIgnitesMoreThanOneBlock(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        // A flammable 3x3 patch under the whole footprint the radius-1 volume can reach, so
        // support is never the limiting factor - only the seed/radius logic is under test.
        for (int x = 2; x <= 4; x++) {
            for (int z = 2; z <= 4; z++) {
                helper.setBlock(x, 0, z, Blocks.OAK_PLANKS);
            }
        }

        ServerPlayer caster = spawnCaster(helper, 3, 1, 3, 0f, 90f); // looking straight down

        cast(caster, freshFireState(), FIRE_FISTS_ID, 1f); // fully charged -> radius 1 -> full 3x3x3

        int fireCount = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (helper.getBlockState(new BlockPos(3 + dx, 1, 3 + dz)).is(Blocks.FIRE)) {
                    fireCount++;
                }
            }
        }
        helper.assertTrue(fireCount > 1,
                "a fully charged cast must ignite more than a single block across the 3x3x3 "
                        + "volume (got " + fireCount + ")");
        helper.succeed();
    }
}
