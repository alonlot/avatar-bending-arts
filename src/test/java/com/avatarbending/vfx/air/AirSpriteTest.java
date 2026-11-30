package com.avatarbending.vfx.air;

import com.avatarbending.primitive.VfxRamp;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class AirSpriteTest {

    /** Runs the client particle's horizontal motion exactly as AirParticle does (move, friction, turn). */
    private static double[][] simulate(AirSprite s, double px, double pz, double vx, double vz, int ticks) {
        double[] vel = {vx, 0, vz};
        s.startInto(vel, 1);
        double[][] path = new double[ticks][];
        double x = px, z = pz;
        for (int t = 0; t < ticks; t++) {
            x += vel[0];
            z += vel[2];
            vel[0] *= s.friction();
            vel[2] *= s.friction();
            s.turnInto(vel, 1);
            path[t] = new double[] {x, z};
        }
        return path;
    }

    @Test
    void aSwirlSpawnedOnARingOrbitsTheRingCentreCounterClockwise() {
        double r = 1.5;
        float speed = AirSprite.orbitSpeed(r);
        // Spawned at +X with the ring emitter's radial (outward) velocity.
        double[][] path = simulate(AirSprite.SWIRL, r, 0, speed, 0, 40);
        for (double[] p : path) assertEquals(r, Math.hypot(p[0], p[1]), 0.02, "stays on its ring");
        assertTrue(path[0][1] < 0, "counter-clockwise from above: from +X it heads to -Z");
    }

    @Test
    void dustSpiralsOutward() {
        double[][] path = simulate(AirSprite.DUST, 0.5, 0, 0.12, 0, 16);
        double first = Math.hypot(path[0][0], path[0][1]);
        double last = Math.hypot(path[15][0], path[15][1]);
        assertTrue(last > first, "drifts outward");
        assertTrue(path[0][1] < 0, "and curls counter-clockwise");
    }

    @Test
    void streaksAndWispsDoNotOrbit() {
        double[][] path = simulate(AirSprite.STREAK, 0, 0, 0.5, 0, 5);
        assertEquals(0.0, path[4][1], 1e-12, "a streak flies straight");
        assertEquals(-1, AirSprite.WISP.hand(0.1));
        assertEquals(1, AirSprite.WISP.hand(0.9));
        assertEquals(1, AirSprite.SWIRL.hand(0.1), "vortices always turn the Air Nomad way");
    }

    @Test
    void everySpriteHasItsParticleJsonAndFrames() throws Exception {
        Set<String> ids = new HashSet<>();
        for (AirSprite s : AirSprite.values()) {
            assertTrue(ids.add(s.path()));
            assertTrue(s.path().startsWith("air_"), "never collide with the shared vfx sheets");
            String json;
            try (InputStream in = getClass().getResourceAsStream("/assets/avatarbending/particles/" + s.path() + ".json")) {
                assertNotNull(in, "particles/" + s.path() + ".json");
                json = new String(in.readAllBytes());
            }
            for (int i = 0; i < s.frames(); i++) {
                String tex = s.path() + "_" + i;
                assertTrue(json.contains("avatarbending:" + tex), tex + " listed");
                assertNotNull(getClass().getResource("/assets/avatarbending/textures/particle/" + tex + ".png"), tex + ".png");
            }
        }
    }

    @Test
    void optionsRoundTripByWireIdAndClampHostileValues() {
        AirParticleOptions o = AirParticleOptions.of(AirSprite.DUST, VfxRamp.AIR_DUST, 1.5f, 30);
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        o.writeToNetwork(buf);
        assertEquals(o, AirParticleOptions.deserializer(AirSprite.DUST).fromNetwork(null, buf));

        FriendlyByteBuf bad = new FriendlyByteBuf(Unpooled.buffer());
        bad.writeVarInt(9999);
        bad.writeFloat(Float.NaN);
        bad.writeVarInt(1_000_000);
        AirParticleOptions b = AirParticleOptions.deserializer(AirSprite.WISP).fromNetwork(null, bad);
        assertSame(VfxRamp.AIR, b.rampEnum());
        assertEquals(AirParticleOptions.MIN_SCALE, b.scale(), 1e-6);
        assertEquals(AirParticleOptions.MAX_LIFETIME, b.lifetime());
        assertSame(AirSprite.WISP, b.sprite());
    }
}
