package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.gametest.world.WorldgenGameTest;
import com.avatarbending.core.air.AirEncounters;
import com.avatarbending.core.air.HeadStyle;
import com.avatarbending.core.air.HypersensitivityHandler;
import com.avatarbending.core.air.UnusedToAir;
import com.avatarbending.entity.fire.FireProjectileConstruct;
import com.avatarbending.gametest.AbilityGameTestSupport;
import com.avatarbending.network.air.SAirCuePacket;
import com.avatarbending.primitive.VfxRamp;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Optional;

/**
 * Task 9: Hypersensitivity (Air spec line 98) and people unused to fighting air (line 103).
 * Headless players are never added to the level, so detection runs through the public
 * {@code HypersensitivityHandler.detect} seam. GameTest plots sit under natural terrain (ruling
 * R-INT-5), so tests that need the OUTDOOR sense stand everything above the real surface.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirSensesGameTests {

    private static final ResourceLocation FIRE_FISTS = new ResourceLocation(AbilityGameTestSupport.FIRE_FISTS_ID);

    private AirSensesGameTests() {}

    /** A relative Y above the highest surface along the test's centre column line (x = 8). */
    private static int openSkyY(GameTestHelper helper) {
        int y = 0;
        for (int z = 0; z < AirTestSupport.DEPTH; z++) {
            y = Math.max(y, AbilityGameTestSupport.relYAboveSurface(helper, 8, z, 3));
        }
        return y;
    }

    @GameTest(template = "empty")
    public static void aZombieBehindIsSensedAndOneAheadIsNot(GameTestHelper helper) {
        int y = openSkyY(helper);
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 8, y, 6, 0f, 0f); // facing +Z
        AirTestSupport.makeAirBender(bender);
        Zombie behind = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(8, y, 2));
        behind.setTarget(bender);

        Optional<HypersensitivityHandler.Cue> cue = HypersensitivityHandler.detect(bender);
        helper.assertTrue(cue.isPresent(), "a hostile closing from behind is telegraphed");
        helper.assertTrue(Math.abs(cue.get().relativeYaw()) > 150f, "the cue points behind (got " + cue.get().relativeYaw() + ")");
        helper.assertFalse(cue.get().projectile(), "a mob, not a projectile");
        helper.assertTrue(cue.get().intensity() > 0f && cue.get().intensity() <= 1f, "bounded intensity");

        behind.setTarget(null);
        helper.assertTrue(HypersensitivityHandler.detect(bender).isEmpty(), "a mob not hunting the airbender is no threat");
        Zombie ahead = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(8, y, 10));
        ahead.setTarget(bender);
        helper.assertTrue(HypersensitivityHandler.detect(bender).isEmpty(), "what the eyes see needs no cue");
        behind.discard();
        ahead.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aShavedHeadSensesFartherThanHair(GameTestHelper helper) {
        int y = openSkyY(helper);
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 8, y, 11, 0f, 0f); // facing +Z, back to the area
        AirTestSupport.makeAirBender(bender);
        Zombie far = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(8, y, 0)); // 11 blocks behind
        far.setTarget(bender);

        AirTestSupport.airData(bender).state().setHeadStyle(HeadStyle.NONE);
        helper.assertTrue(HypersensitivityHandler.detect(bender).isEmpty(), "hair: range 8.8, too far");
        AirTestSupport.airData(bender).state().setHeadStyle(HeadStyle.SHAVED);
        helper.assertTrue(HypersensitivityHandler.detect(bender).isPresent(), "shaved, outdoors: range 16, sensed");
        far.discard();
        helper.succeed();
    }

    @WorldgenGameTest("needs natural rock above the plot: it reads sky light (dark / indoors / no sky), and a roof the test builds is not lit until a later tick")
    @GameTest(template = "empty")
    public static void aRoofHalvesTheSense(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        for (int x = 0; x < AirTestSupport.WIDTH; x++)
            for (int z = 0; z < AirTestSupport.DEPTH; z++)
                helper.setBlock(x, 4, z, Blocks.STONE); // a ceiling over the whole plot
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 8, 1, 11, 0f, 0f);
        AirTestSupport.makeAirBender(bender);
        AirTestSupport.airData(bender).state().setHeadStyle(HeadStyle.SHAVED);
        Zombie far = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(8, 1, 0)); // 11 behind
        far.setTarget(bender);
        Zombie near = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(8, 1, 3)); // 8 behind

        helper.assertTrue(HypersensitivityHandler.detect(bender).isEmpty(), "indoors a shaved head senses 10, not 16");
        near.setTarget(bender);
        helper.assertTrue(HypersensitivityHandler.detect(bender).isPresent(), "but still senses inside that range");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void anArrowFromBehindIsSensedOnlyWhileItFliesAtUs(GameTestHelper helper) {
        int y = openSkyY(helper);
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 8, y, 9, 0f, 0f); // facing +Z
        AirTestSupport.makeAirBender(bender);
        Arrow away = arrow(helper, 8.5, y + 1, 3.5, new Vec3(0, 0, -1)); // behind, flying away
        helper.assertTrue(HypersensitivityHandler.detect(bender).isEmpty(), "a receding arrow is no threat");
        Arrow incoming = arrow(helper, 8.5, y + 1, 2.5, new Vec3(0, 0, 1)); // behind, flying at us
        Optional<HypersensitivityHandler.Cue> cue = HypersensitivityHandler.detect(bender);
        away.discard();
        incoming.discard();
        helper.assertTrue(cue.isPresent() && cue.get().projectile(), "an arrow from behind is telegraphed as a projectile");
        helper.assertTrue(Math.abs(cue.get().relativeYaw()) > 150f, "from behind (got " + cue.get().relativeYaw() + ")");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cuePacketRejectsHostileFloats(GameTestHelper helper) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeFloat(Float.NaN);
        buf.writeFloat(Float.POSITIVE_INFINITY);
        buf.writeBoolean(true);
        SAirCuePacket r = SAirCuePacket.decode(buf);
        helper.assertTrue(r.relativeYaw() == 0f && r.intensity() == 0f, "non-finite floats become 0");

        FriendlyByteBuf buf2 = new FriendlyByteBuf(Unpooled.buffer());
        SAirCuePacket.encode(new SAirCuePacket(9999f, 7f, false), buf2);
        SAirCuePacket r2 = SAirCuePacket.decode(buf2);
        helper.assertTrue(r2.relativeYaw() == 180f && r2.intensity() == 1f, "out-of-range values are clamped");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aMobMeetingAirForTheFirstTimeMisTracks(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 2, 1, 2, 0f, 0f);
        ServerPlayer other = AirTestSupport.placedPlayer(helper, 10, 1, 2, 0f, 0f);
        AirTestSupport.makeAirBender(bender);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(5, 1, 5));
        zombie.setTarget(bender);

        helper.assertTrue(AirEncounters.onAirAbilityHit(bender, zombie), "first encounter: mis-tracks");
        helper.assertTrue(zombie.getTarget() == null, "it loses its target");
        zombie.setTarget(bender);
        helper.assertTrue(zombie.getTarget() == null, "and cannot re-acquire the airbender while confused");
        zombie.setTarget(other);
        helper.assertTrue(zombie.getTarget() == other, "the confusion is about that airbender only");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void theConfusionWearsOffAfterABriefMoment(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 2, 1, 2, 0f, 0f);
        AirTestSupport.makeAirBender(bender);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(5, 1, 5));
        zombie.setTarget(bender);
        helper.assertTrue(AirEncounters.onAirAbilityHit(bender, zombie), "first encounter: mis-tracks");

        helper.runAfterDelay(UnusedToAir.MIS_TRACK_TICKS + 1, () -> {
            zombie.setTarget(bender);
            helper.assertTrue(zombie.getTarget() == bender, "after 1.5 s it can find the airbender again");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aMobThatHasLearnedAirDoesNotMisTrack(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 2, 1, 2, 0f, 0f);
        AirTestSupport.makeAirBender(bender);
        Zombie veteran = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(5, 1, 5));
        veteran.getPersistentData().putLong(AirEncounters.FIRST_SEEN_KEY,
                helper.getLevel().getGameTime() - UnusedToAir.FIRST_ENCOUNTER_WINDOW_TICKS - 1);
        veteran.setTarget(bender);

        helper.assertFalse(AirEncounters.onAirAbilityHit(bender, veteran), "after the first encounter it has learned");
        helper.assertTrue(veteran.getTarget() == bender, "it keeps its target");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aPeacefulAnimalIsNotAFoeToConfuse(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 2, 1, 2, 0f, 0f);
        AirTestSupport.makeAirBender(bender);
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(5, 1, 5));

        helper.assertFalse(AirEncounters.onAirAbilityHit(bender, cow), "a cow is not fighting anyone");
        helper.assertFalse(cow.getPersistentData().contains(AirEncounters.FIRST_SEEN_KEY), "and no state is stamped on it");
        helper.succeed();
    }

    /**
     * Review fix M5: an arrow stuck in a block keeps its last step's motion; it must not cue.
     * Break-line: detect's {@code !restingArrow(p)} filter.
     */
    @GameTest(template = "empty")
    public static void anArrowStuckInTheGroundIsNoThreat(GameTestHelper helper) {
        int y = openSkyY(helper);
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 8, y, 9, 0f, 0f); // facing +Z
        AirTestSupport.makeAirBender(bender);
        Arrow stuck = arrow(helper, 8.5, y + 1, 4.5, new Vec3(0, 0, 0.6)); // behind, residual motion at us
        ObfuscationReflectionHelper.setPrivateValue(AbstractArrow.class, stuck, true, "f_36703_");
        helper.assertTrue(HypersensitivityHandler.restingArrow(stuck), "precondition: the arrow reads as stuck");
        boolean cuedWhileStuck = HypersensitivityHandler.detect(bender).isPresent();
        ObfuscationReflectionHelper.setPrivateValue(AbstractArrow.class, stuck, false, "f_36703_");
        boolean cuedWhileFlying = HypersensitivityHandler.detect(bender).isPresent();
        stuck.discard();
        helper.assertFalse(cuedWhileStuck, "an arrow in the ground is no threat");
        helper.assertTrue(cuedWhileFlying, "control: the same arrow in flight is sensed");
        helper.succeed();
    }

    /**
     * Review fix m9: someone else's bending construct flying at the airbender from behind is
     * sensed; the airbender's own is not.
     * Break-line: detect's BendingConstruct scan ({@code flying.addAll(...)}).
     */
    @GameTest(template = "empty")
    public static void anotherBendersConstructFromBehindIsSensed(GameTestHelper helper) {
        int y = openSkyY(helper);
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 8, y, 9, 0f, 0f); // facing +Z
        ServerPlayer foe = AirTestSupport.placedPlayer(helper, 8, y, 4, 0f, 0f);    // behind, facing us
        AirTestSupport.makeAirBender(bender);
        FireProjectileConstruct.Params params = new FireProjectileConstruct.Params(
                new Vec3(0, 0, 1), 1.0, 18.0, 0.5f, 1f, 0, 0, 0, VfxRamp.BLUE_FIRE, 1f);

        FireProjectileConstruct own = launchFrom(bender, 8, y, 4, helper, params);
        bender.moveTo(helper.absoluteVec(new Vec3(8.5, y, 9.5)));
        boolean ownSensed = HypersensitivityHandler.detect(bender).isPresent();
        own.discard();

        FireProjectileConstruct theirs = FireProjectileConstruct.launch(foe, FIRE_FISTS, params, 40);
        Optional<HypersensitivityHandler.Cue> cue = HypersensitivityHandler.detect(bender);
        theirs.discard();

        helper.assertFalse(ownSensed, "one's own construct is no threat");
        helper.assertTrue(cue.isPresent() && cue.get().projectile(), "a foe's fireball from behind is telegraphed");
        helper.assertTrue(Math.abs(cue.get().relativeYaw()) > 150f, "from behind (got " + cue.get().relativeYaw() + ")");
        helper.succeed();
    }

    /** Launches a construct owned by {@code owner} as if it stood at the given relative spot. */
    private static FireProjectileConstruct launchFrom(ServerPlayer owner, double relX, double relY, double relZ,
                                                      GameTestHelper helper, FireProjectileConstruct.Params params) {
        owner.moveTo(helper.absoluteVec(new Vec3(relX + 0.5, relY, relZ + 0.5)));
        return FireProjectileConstruct.launch(owner, FIRE_FISTS, params, 40);
    }

    /**
     * Review fix m8: a brain mob (a hoglin) hunts from its ATTACK_TARGET memory; mis-tracking
     * must clear it too.
     * Break-line: misTrack's {@code eraseMemory(MemoryModuleType.ATTACK_TARGET)}.
     */
    @GameTest(template = "empty")
    public static void aBrainMobForgetsItsAttackTargetWhenConfused(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 2, 1, 2, 0f, 0f);
        AirTestSupport.makeAirBender(bender);
        Hoglin hoglin = helper.spawnWithNoFreeWill(EntityType.HOGLIN, new BlockPos(6, 1, 6));
        hoglin.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, bender);
        helper.assertTrue(hoglin.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).isPresent(), "precondition");

        helper.assertTrue(AirEncounters.onAirAbilityHit(bender, hoglin), "first encounter: mis-tracks");
        helper.assertFalse(hoglin.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).isPresent(),
                "the brain's attack target is forgotten");
        hoglin.discard();
        helper.succeed();
    }

    /** A gravity-free, unowned arrow at the given test-relative position and velocity. */
    private static Arrow arrow(GameTestHelper helper, double relX, double relY, double relZ, Vec3 velocity) {
        Arrow arrow = EntityType.ARROW.create(helper.getLevel());
        Vec3 at = helper.absoluteVec(new Vec3(relX, relY, relZ));
        arrow.setPos(at.x, at.y, at.z);
        arrow.setNoGravity(true);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        arrow.setDeltaMovement(velocity);
        helper.getLevel().addFreshEntity(arrow);
        return arrow;
    }
}
