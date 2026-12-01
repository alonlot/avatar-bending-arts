package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.VfxEmitter;
import com.avatarbending.ability.VfxHandle;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.network.ServerVfxEmitter;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;


/**
 * Plan 1D task F4: sustained effects (amendment F) and the construct emitter, driven through the
 * REAL server emitters against real level entities - the headless half of the seam (there is no
 * client in a GameTest, so what these prove is that server code can start, update and stop
 * effects for detached players, networked-but-unconnected players and spawned entities without
 * throwing, i.e. that every connection guard holds, and that the server-side validation rejects
 * anchor trails where there is no anchor). The client half is covered by the pure
 * {@code SustainedEffects}/{@code PositionHistory}/{@code EmissionCarry}/{@code HeatHazeGate} tests
 * and the {@code SSustainedVfxPacket} round-trip tests.
 *
 * <p>Players come from {@link AbilityGameTestSupport#newDetachedServerPlayer} (connection == null)
 * or {@link AbilityGameTestSupport#newNetworkedServerPlayer} (a channel-less {@link Connection}): packets sent to the latter are really encoded by the channel
 * and then queued and dropped, never touching a socket.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class SustainedVfxGameTests {

    private static final ResourceLocation FIRE_FISTS = new ResourceLocation(AvatarBending.MODID, "fire_fists");

    private SustainedVfxGameTests() {}

    private static VfxSpec worldSpec(Vec3 at) {
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.cone(at, new Vec3(0, 0, 1), 20f).count(3).speed(0.3f))
                .ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(at, at.add(0, 0, 4), 0.5, 5), 0.3f, 8, VfxRamp.FIRE, 1f))
                .heat(at, 0.4f)
                .build();
    }

    private static VfxSpec anchoredSpec() {
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.point(Vec3.ZERO).radius(0.1f).count(2))
                .ribbon(VfxSpec.Ribbon.anchorTrail(10, 0.35f, 8, VfxRamp.FIRE, 1f))
                .heat(Vec3.ZERO, 0.3f)
                .build();
    }

    /** start / update / stop and startAnchored through {@code AbilityContext.vfx()} for a player
     *  whose connection is null (detached GameTest player / mid-disconnect). */
    @GameTest(template = "empty", batch = "sustainedvfx")
    public static void playerSustainedEffectLifecycleWithoutAConnection(GameTestHelper helper) {
        AbilityGameTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = AbilityGameTestSupport.spawnCaster(helper, 2, 1, 2, 0f, 0f);
        VfxEmitter vfx = new AbilityContext(caster, AbilityGameTestSupport.freshFireState(), 0f, FIRE_FISTS).vfx();

        VfxHandle world = vfx.start(worldSpec(caster.getEyePosition()));
        world.update(worldSpec(caster.getEyePosition().add(0, 0, 1)));
        VfxHandle anchored = vfx.startAnchored(anchoredSpec());
        anchored.update(anchoredSpec());
        world.stop();
        anchored.stop();
        anchored.stop(); // idempotent

        helper.assertTrue(world.isStopped() && anchored.isStopped(), "stop() must mark the handles stopped");
        helper.assertTrue(world.id() != anchored.id(), "every sustained effect gets its own handle id");
        helper.succeed();
    }

    /** The construct emitter on a real spawned entity: TRACKING_ENTITY broadcast + a detached owner. */
    @GameTest(template = "empty", batch = "sustainedvfx")
    public static void constructEmitterOnASpawnedEntityDoesNotThrow(GameTestHelper helper) {
        AbilityGameTestSupport.buildFloor(helper, Blocks.STONE);
        Entity construct = helper.spawn(EntityType.ARMOR_STAND, new BlockPos(4, 1, 4));
        ServerPlayer owner = AbilityGameTestSupport.newDetachedServerPlayer(helper);
        // Far out of tracking range, so the direct owner copy is attempted - and must be skipped by
        // the owner.connection == null guard (a detached player has no connection).
        owner.moveTo(construct.getX() + 4000, construct.getY(), construct.getZ(), 0f, 0f);
        VfxEmitter vfx = ServerVfxEmitter.forEntity(construct, owner, FIRE_FISTS);

        vfx.play(worldSpec(construct.position()));
        VfxHandle trail = vfx.startAnchored(anchoredSpec());
        trail.update(anchoredSpec());
        VfxHandle ring = vfx.start(worldSpec(construct.position()));
        construct.discard(); // the construct dies mid-effect: stopping must still be safe
        trail.stop();
        ring.stop();

        helper.assertTrue(trail.isStopped() && ring.isStopped(), "handles must stop");
        helper.assertTrue(ServerVfxEmitter.forEntity(construct, FIRE_FISTS) != null, "ownerless form exists");
        helper.succeed();
    }

    /** A networked owner far outside the construct's tracking range gets the direct owner copy:
     *  that path really encodes the packets (SimpleChannel serialises on send) - exercising the
     *  sustained codec in-game - then queues them on the channel-less connection. */
    @GameTest(template = "empty", batch = "sustainedvfx")
    public static void constructEmitterSendsToANetworkedOwnerOutOfRange(GameTestHelper helper) {
        AbilityGameTestSupport.buildFloor(helper, Blocks.STONE);
        Entity construct = helper.spawn(EntityType.ARMOR_STAND, new BlockPos(4, 1, 4));
        ServerPlayer farOwner = AbilityGameTestSupport.newNetworkedServerPlayer(helper);
        farOwner.moveTo(construct.getX() + 4000, construct.getY(), construct.getZ(), 0f, 0f);
        ServerPlayer nearOwner = AbilityGameTestSupport.newNetworkedServerPlayer(helper);
        nearOwner.moveTo(construct.getX() + 2, construct.getY(), construct.getZ(), 0f, 0f);

        for (ServerPlayer owner : new ServerPlayer[] {farOwner, nearOwner}) {
            VfxEmitter vfx = ServerVfxEmitter.forEntity(construct, owner, FIRE_FISTS);
            vfx.play(worldSpec(construct.position()));
            VfxHandle h = vfx.startAnchored(anchoredSpec());
            h.update(anchoredSpec());
            h.stop();
            helper.assertTrue(h.isStopped(), "handle must stop");
        }
        helper.succeed();
    }

    /** F-15: anchor == owner (a networked player emitting about itself) takes the self-send path once. */
    @GameTest(template = "empty", batch = "sustainedvfx")
    public static void constructEmitterWithPlayerAnchorSendsToSelf(GameTestHelper helper) {
        AbilityGameTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer self = AbilityGameTestSupport.newNetworkedServerPlayer(helper);
        VfxEmitter vfx = ServerVfxEmitter.forEntity(self, self, FIRE_FISTS);
        vfx.play(worldSpec(self.position()));
        VfxHandle h = vfx.startAnchored(anchoredSpec());
        h.update(anchoredSpec());
        h.stop();
        helper.assertTrue(h.isStopped(), "handle must stop");
        helper.succeed();
    }

    /** Anchor trails need an anchor: the server rejects them in a one-shot play and in a
     *  world-space start, loudly, at cast time. */
    @GameTest(template = "empty", batch = "sustainedvfx")
    public static void anchorTrailWithoutAnAnchorIsRejectedServerSide(GameTestHelper helper) {
        AbilityGameTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = AbilityGameTestSupport.spawnCaster(helper, 2, 1, 2, 0f, 0f);
        VfxEmitter vfx = new AbilityContext(caster, AbilityGameTestSupport.freshFireState(), 0f, FIRE_FISTS).vfx();

        boolean playRejected = false, startRejected = false;
        try {
            vfx.play(anchoredSpec());
        } catch (IllegalArgumentException expected) {
            playRejected = true;
        }
        try {
            vfx.start(anchoredSpec());
        } catch (IllegalArgumentException expected) {
            startRejected = true;
        }
        helper.assertTrue(playRejected, "a one-shot play has no anchor for a trail ribbon");
        helper.assertTrue(startRejected, "a world-space start has no anchor for a trail ribbon");
        vfx.startAnchored(anchoredSpec()).stop();
        helper.succeed();
    }
}
