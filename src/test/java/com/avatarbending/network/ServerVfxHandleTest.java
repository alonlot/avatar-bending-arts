package com.avatarbending.network;

import com.avatarbending.ability.VfxHandle;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.SustainedEffects;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The server half of amendment F: start/update/stop through a packet sink. */
class ServerVfxHandleTest {

    private static final ResourceLocation ID = new ResourceLocation("avatarbending", "fire_stream");
    private static final VfxSpec A = VfxSpec.builder().heat(Vec3.ZERO, 0.5f).build();
    private static final VfxSpec B = VfxSpec.builder().heat(new Vec3(1, 0, 0), 0.7f).build();
    private static final VfxSpec TRAIL = VfxSpec.builder()
            .ribbon(VfxSpec.Ribbon.anchorTrail(8, 0.3f, 10, VfxRamp.FIRE, 1f)).build();

    @Test
    void startSendsStartUpdateSendsUpdateStopSendsStopAllWithOneId() {
        List<SSustainedVfxPacket> sent = new ArrayList<>();
        VfxHandle h = ServerVfxHandle.start(11, 22, ID, A, sent::add);
        h.update(B);
        h.stop();
        assertEquals(3, sent.size());
        assertEquals(SSustainedVfxPacket.Op.START, sent.get(0).op());
        assertEquals(A, sent.get(0).spec());
        assertEquals(11, sent.get(0).casterId());
        assertEquals(22, sent.get(0).anchorId());
        assertEquals(ID, sent.get(0).abilityId());
        assertEquals(SSustainedVfxPacket.Op.UPDATE, sent.get(1).op());
        assertEquals(B, sent.get(1).spec());
        assertEquals(SSustainedVfxPacket.Op.STOP, sent.get(2).op());
        for (SSustainedVfxPacket p : sent) assertEquals(h.id(), p.handleId());
        assertTrue(h.isStopped());
    }

    @Test
    void afterStopTheHandleIsInertSoAStaleReferenceCannotRestartAnything() {
        List<SSustainedVfxPacket> sent = new ArrayList<>();
        VfxHandle h = ServerVfxHandle.start(1, SustainedEffects.NO_ANCHOR, ID, A, sent::add);
        h.stop();
        h.stop();
        h.update(B);
        assertEquals(2, sent.size(), "START + one STOP, nothing after");
    }

    @Test
    void handleIdsAreUniquePerServerRun() {
        List<SSustainedVfxPacket> sent = new ArrayList<>();
        java.util.Set<Integer> ids = new java.util.HashSet<>();
        for (int i = 0; i < 1000; i++) assertTrue(ids.add(ServerVfxHandle.start(1, -1, ID, A, sent::add).id()));
    }

    @Test
    void anAnchorTrailNeedsAnAnchorAndIsRejectedLoudlyServerSide() {
        List<SSustainedVfxPacket> sent = new ArrayList<>();
        assertThrows(IllegalArgumentException.class,
                () -> ServerVfxHandle.start(1, SustainedEffects.NO_ANCHOR, ID, TRAIL, sent::add));
        VfxHandle ok = ServerVfxHandle.start(1, 5, ID, TRAIL, sent::add);
        VfxHandle world = ServerVfxHandle.start(1, SustainedEffects.NO_ANCHOR, ID, A, sent::add);
        assertThrows(IllegalArgumentException.class, () -> world.update(TRAIL));
        assertDoesNotThrow(() -> ok.update(TRAIL));
        assertThrows(IllegalArgumentException.class, () -> ServerVfxHandle.requirePlayable(TRAIL),
                "a one-shot play has no anchor either");
        assertDoesNotThrow(() -> ServerVfxHandle.requirePlayable(A));
    }
}
