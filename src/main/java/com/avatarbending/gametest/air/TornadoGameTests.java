package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.air.Tornado;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.air.AirVortexConstruct;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.cast;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.caster;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.constructsOf;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.freshAirState;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.tickChannels;

/**
 * Plan 4B Task 21: Tornado through the real AbilityCaster. The tornado and the vortex appear on the
 * release clip's strike keyframe; the vortex construct ticks with the level. Detached casters (yaw 0
 * faces +Z). Every test names the line that turns it red.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class TornadoGameTests {
    private static final String BATCH = "TornadoGameTests";

    private TornadoGameTests() {}

    private static int strike(String id) {
        Abilities.bootstrap();
        return Abilities.ANIMATIONS.strikeTicks(id);
    }

    private static List<AirVortexConstruct> vortices(GameTestHelper helper, ServerPlayer p) {
        return constructsOf(helper, p, AirVortexConstruct.class);
    }

    // Red if: in AirVortexConstruct.constructTick, the TRAVELLING lift is set to 0.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 160)
    public static void aTapKicksOffATravellingTornadoThatLiftsWhatItMeets(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 1, 0f, 0f);
        p.setOnGround(true);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(7, 1, 7));
        double y0 = husk.getY();
        cast(p, freshAirState(MasteryTier.ADEPT, Tornado.ID), Tornado.ID, 0f);
        helper.runAfterDelay(strike(Tornado.ID) - Math.min(strike(Tornado.ID), 6) + 1, () ->
                helper.assertTrue(p.getDeltaMovement().y > 0.3, "the kick is thrown from a jump (AA-2), vy " + p.getDeltaMovement().y));
        helper.runAfterDelay(strike(Tornado.ID) + 2, () -> {
            helper.assertTrue(vortices(helper, p).size() == 1, "a tornado peels off the instep");
            helper.assertTrue(vortices(helper, p).get(0).mode() == AirVortexConstruct.Mode.TRAVELLING, "a ranged tornado");
            helper.succeedWhen(() -> helper.assertTrue(husk.getY() > y0 + 0.5, "lifted by the tornado, y " + husk.getY()));
        });
    }

    // Red if: in AirVortexConstruct.constructTick, the CONFUSION line is deleted.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 160)
    public static void aHeldCastIsAStaticVortexThatTrapsAndDisorients(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 1, 0f, 20f);
        cast(p, freshAirState(MasteryTier.ADEPT, Tornado.ID), Tornado.ID, 1f);
        helper.runAfterDelay(strike(Tornado.ID) + 2, () -> {
            AirVortexConstruct v = vortices(helper, p).get(0);
            helper.assertTrue(v.mode() == AirVortexConstruct.Mode.STATIC, "a held air vortex");
            Husk h = helper.spawnWithNoFreeWill(EntityType.HUSK, v.blockPosition().east().subtract(helper.absolutePos(BlockPos.ZERO))); // GameTestHelper.relativePos mirrors the offset about the plot origin (it applies a 180 turn), so the offset is taken by hand
            helper.runAfterDelay(30, () -> {
                helper.assertTrue(h.hasEffect(MobEffects.CONFUSION), "disoriented: ticks=" + v.tickCount + " inBox=" + helper.getLevel().getEntities(v, v.getBoundingBox().inflate(8)).size() + " vortex removed=" + v.isRemoved() + " v=" + v.position() + " husk=" + h.position() + " r=" + v.radius() + " hp=" + h.getHealth() + " effects=" + h.getActiveEffects());
                helper.assertTrue(Math.hypot(h.getX() - v.getX(), h.getZ() - v.getZ()) <= v.radius() + 0.5, "trapped inside");
                helper.succeed();
            });
        });
    }

    // Red if: in Tornado.RideChannel.tick, `p.horizontalCollision ? CLIMB_SPEED :` becomes `false ? CLIMB_SPEED :`.
    @GameTest(template = "empty", batch = BATCH)
    public static void theRideCarriesTheBenderAndClimbsFaces(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, Tornado.ID);
        cast(p, s, Tornado.RIDE, 0f);
        tickChannels(p, s, strike(Tornado.RIDE) + 1);
        helper.assertTrue(Math.abs(p.getDeltaMovement().z - Tornado.RIDE_SPEED) < 1e-6, "riding where the bender looks, v " + p.getDeltaMovement());
        p.horizontalCollision = true;
        tickChannels(p, s, 2);
        helper.assertTrue(p.getDeltaMovement().y == Tornado.CLIMB_SPEED, "ascends a near-vertical face");
        helper.succeed();
    }

    // Red if: in Tornado.RideChannel.tick the `rideVy(...)` lift is replaced by `0.0` (the rider walks on the ground, not above the funnel).
    @GameTest(template = "empty", batch = BATCH)
    public static void theRiderIsLiftedAboveTheGroundNotWalkingOnIt(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, -90f);
        BenderState s = freshAirState(MasteryTier.ADEPT, Tornado.ID);
        cast(p, s, Tornado.RIDE, 0f);
        tickChannels(p, s, strike(Tornado.RIDE) + 2);
        helper.assertTrue(p.getDeltaMovement().y > 0.0 && p.getDeltaMovement().y <= 0.3 + 1e-9,
                "rises smoothly toward the ride height, vy " + p.getDeltaMovement().y);
        helper.succeed();
    }

    // Red if: in Tornado.RideChannel.tick `rideVy` loses its upper cap or the ride height (looking up climbs open air above RIDE_HEIGHT).
    @GameTest(template = "empty", batch = BATCH)
    public static void lookingStraightUpInOpenAirDoesNotClimbAboveTheRideHeight(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, -90f);
        BenderState s = freshAirState(MasteryTier.ADEPT, Tornado.ID);
        cast(p, s, Tornado.RIDE, 0f);
        tickChannels(p, s, strike(Tornado.RIDE) + 60);
        double ground = helper.absolutePos(new net.minecraft.core.BlockPos(3, 1, 3)).getY();
        helper.assertTrue(p.getY() <= ground + Tornado.RIDE_HEIGHT + 0.5,
                "no free flight upward, y " + p.getY() + " over floor top " + ground);
        helper.succeed();
    }

    // Red if: Tornado.otherAirbendersNear drops its `!o.isSpectator()` test.
    @GameTest(template = "empty", batch = BATCH)
    public static void aSpectatingAirbenderDoesNotMergeATornado(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 1, 0f, 0f);
        ServerPlayer ghost = AirTestSupport.placedPlayer(helper, 9, 1, 1, 0f, 0f);
        AirTestSupport.makeAirBender(ghost);
        helper.getLevel().addNewPlayer(ghost); // otherAirbendersNear only sees players in the level
        ghost.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
        BenderState st = freshAirState(MasteryTier.ADEPT, Tornado.ID);
        cast(p, st, Tornado.MERGE, 0f);
        helper.runAfterDelay(strike(Tornado.MERGE) + 2, () -> {
            AirVortexConstruct v = vortices(helper, p).get(0);
            float spectated = v.radius();
            v.discard();
            if (spectated > Tornado.TAP_RADIUS + 1e-4) helper.getLevel().removePlayerImmediately(ghost, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            helper.assertTrue(Math.abs(spectated - Tornado.TAP_RADIUS) < 1e-4, "a spectator is not a partner, radius " + spectated);
            ghost.setGameMode(net.minecraft.world.level.GameType.SURVIVAL); // control: the same airbender awake does merge
            st.cooldowns().clear();
            cast(p, st, Tornado.MERGE, 0f);
            helper.runAfterDelay(strike(Tornado.MERGE) + 2, () -> {
                float awake = vortices(helper, p).get(0).radius();
                helper.getLevel().removePlayerImmediately(ghost, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
                helper.assertTrue(awake > Tornado.TAP_RADIUS + 0.1f, "control: an awake partner merges, radius " + awake);
                helper.succeed();
            });
        });
    }

    // Red if: AirVortexConstruct stops saving/restoring its used block-edit count ("Edits").
    @GameTest(template = "empty", batch = BATCH)
    public static void aReloadedVortexKeepsItsSpentEditBudget(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 1, 0f, 0f);
        AirVortexConstruct v = AirVortexConstruct.spawn(p, new net.minecraft.resources.ResourceLocation(Tornado.ID),
                helper.absoluteVec(new net.minecraft.world.phys.Vec3(7.5, 1, 4.5)), AirVortexConstruct.Mode.STATIC,
                net.minecraft.world.phys.Vec3.ZERO, 0, 3f, 5f, 100, 0f);
        net.minecraft.nbt.CompoundTag tag = v.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        tag.putInt("Edits", 7);
        v.load(tag);
        helper.assertTrue(v.saveWithoutId(new net.minecraft.nbt.CompoundTag()).getInt("Edits") == 7, "the spent count survives a reload");
        v.discard();
        helper.succeed();
    }

    // Red if: AirVortexConstruct stops setting `born` / saving "Born" (the birth burst would replay on every reload).
    @GameTest(template = "empty", batch = BATCH)
    public static void aVortexRemembersItWasBornSoAReloadDoesNotReplayIt(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 1, 0f, 0f);
        AirVortexConstruct v = AirVortexConstruct.spawn(p, new net.minecraft.resources.ResourceLocation(Tornado.ID),
                helper.absoluteVec(new net.minecraft.world.phys.Vec3(7.5, 1, 4.5)), AirVortexConstruct.Mode.STATIC,
                net.minecraft.world.phys.Vec3.ZERO, 0, 3f, 5f, 100, 0f);
        helper.assertTrue(!v.saveWithoutId(new net.minecraft.nbt.CompoundTag()).getBoolean("Born"), "control: not born before its first tick");
        helper.runAfterDelay(3, () -> {
            boolean born = v.saveWithoutId(new net.minecraft.nbt.CompoundTag()).getBoolean("Born");
            v.discard();
            helper.assertTrue(born, "after ticking the birth effect is spent and saved");
            helper.succeed();
        });
    }

    // Red if: Tornado.mergeScale returns 1.5f + ... (a solo hurricane would be enlarged).
    @GameTest(template = "empty", batch = BATCH)
    public static void aSoloHurricaneIsAnOrdinaryTornado(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 1, 0f, 0f);
        cast(p, freshAirState(MasteryTier.ADEPT, Tornado.ID), Tornado.MERGE, 0f);
        helper.runAfterDelay(strike(Tornado.MERGE) + 2, () -> {
            AirVortexConstruct v = vortices(helper, p).get(0);
            helper.assertTrue(Math.abs(v.radius() - Tornado.TAP_RADIUS) < 1e-4, "no other airbender: no merge (R4B-MERGE)");
            helper.succeed();
        });
    }

    // Red if: Tornado.airNpcsNear is dropped from Tornado.merge, or Tornado.absorbAlliedVortices is not scheduled.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 220)
    public static void anAirNomadAndItsFunnelJoinTheMergedTornado(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 1, 0f, 0f);
        p.setOnGround(true);
        com.avatarbending.npc.NpcBenderEntity ally = com.avatarbending.registry.NpcEntities.AIR_NOMAD_BENDER.get().create(helper.getLevel());
        ally.moveTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(10.5, 1, 3.5)));
        ally.configure(com.avatarbending.npc.NpcRank.SOLDIER, com.avatarbending.npc.NpcRole.MONK);
        ally.setNoAi(true);
        helper.getLevel().addFreshEntity(ally);
        AirVortexConstruct funnel = AirVortexConstruct.spawn(ally.proxy(), new net.minecraft.resources.ResourceLocation(Tornado.ID),
                helper.absoluteVec(new net.minecraft.world.phys.Vec3(10.5, 1, 5.5)), AirVortexConstruct.Mode.STATIC,
                net.minecraft.world.phys.Vec3.ZERO, 0, 1.4f, 5f, 400, 0.5f);
        cast(p, freshAirState(MasteryTier.ADEPT, Tornado.MERGE), Tornado.MERGE, 0f);
        helper.runAfterDelay(strike(Tornado.MERGE) + 2, () -> {
            List<AirVortexConstruct> mine = vortices(helper, p);
            helper.assertTrue(mine.size() == 1, "one merged tornado, found " + mine.size());
            helper.assertTrue(mine.get(0).radius() > Tornado.TAP_RADIUS + 0.1f, "an Air Nomad is a partner, radius " + mine.get(0).radius());
            helper.assertTrue(funnel.isDrifting(), "the nomad's own funnel starts drifting into the merged tornado");
        });
        helper.runAfterDelay(strike(Tornado.MERGE) + AirVortexConstruct.DRIFT_TICKS + 4, () -> {
            helper.assertTrue(!funnel.isAlive(), "the nomad's own funnel is taken into the merged tornado");
            vortices(helper, p).forEach(AirVortexConstruct::discard);
            ally.discard();
            helper.succeed();
        });
    }
}
