package com.avatarbending.primitive.vfx;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.vfx.ShakePolicy.Kind;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The survey rows of {@code core-shake-survey.md}: representative strength and radius per call site. */
class ShakePolicyTest {

    private record Row(String site, float strength, float radius, Kind kind) {}

    private static final Row[] ROWS = {
            // events
            new Row("EarthquakeStompVfx:108 quake", 0.46f, 40f, Kind.EARTHQUAKE),
            new Row("EarthquakeStompVfx:171 fissure end", 0.20f, 14f, Kind.EARTHQUAKE),
            new Row("EarthquakeStompVfx:245 earth bomb", 0.8f, 24f, Kind.EXPLOSION),
            new Row("EarthLook:236 meteor landing", 0.85f, 14f, Kind.LANDING),
            new Row("EarthLook:216 stomp", 0.4f, 14f, Kind.LANDING),
            new Row("EarthWaveVfx:280 slam", 0.45f, 18f, Kind.LANDING),
            new Row("LightningVfx:138 strike", 0.75f, 28f, Kind.EXPLOSION),
            new Row("AirAreaVfx:105 air bomb", 0.65f, 20f, Kind.EXPLOSION),
            new Row("AvatarStateVfx:58 awaken", 0.45f, 24f, Kind.EXPLOSION),
            new Row("LegFormsVfx:150 fire bomb", 0.3f, 12f, Kind.EXPLOSION),
            // hits and the rest stay HIT (same strength range as the events above)
            new Row("FireLook:64 heavy fire impact", 0.48f, 20f, Kind.HIT),
            new Row("WaterLook:132 heavy ice shatter", 0.4f, 22f, Kind.HIT),
            new Row("EarthGauntletVfx:156 punch", 0.4f, 10f, Kind.HIT),
            new Row("FlameChargeVfx:130 recoil", 0.22f, 10f, Kind.HIT),
            new Row("WaterWardVfx:233 ice wall", 0.28f, 16f, Kind.HIT),
            new Row("FireWhipVfx:249 crack", 0.18f, 8f, Kind.HIT),
    };

    @Test
    void everyHitRowIsFilteredAtAnyDistance() {
        for (Row r : ROWS) {
            if (r.kind() != Kind.HIT) continue;
            for (double d : new double[] {0, 1, 5, 12}) {
                assertEquals(0f, ShakePolicy.trauma(r.kind(), r.strength(), r.radius(), d), r.site() + " at " + d);
            }
        }
    }

    @Test
    void everyEventRowShakesWhenTheCameraIsClose() {
        for (Row r : ROWS) {
            if (r.kind() == Kind.HIT) continue;
            assertTrue(ShakePolicy.admits(r.kind(), r.strength(), r.radius(), 3.0), r.site());
            assertTrue(ShakePolicy.trauma(r.kind(), r.strength(), r.radius(), 3.0) > 0f, r.site());
        }
    }

    @Test
    void anEventShakesLessWithDistanceAndNeverBeyondItsReach() {
        for (Row r : ROWS) {
            if (r.kind() == Kind.HIT) continue;
            float near = ShakePolicy.trauma(r.kind(), r.strength(), r.radius(), 2.0);
            float mid = ShakePolicy.trauma(r.kind(), r.strength(), r.radius(), 8.0);
            assertTrue(near > mid, r.site());
            double reach = Math.min(r.radius(), ShakePolicy.closeReach(r.kind()));
            assertEquals(0f, ShakePolicy.trauma(r.kind(), r.strength(), r.radius(), reach), r.site());
            assertEquals(0f, ShakePolicy.trauma(r.kind(), r.strength(), r.radius(), reach + 10), r.site());
        }
    }

    @Test
    void landingsAndExplosionsAreCloseOnlyEarthquakesCarryFurther() {
        assertFalse(ShakePolicy.admits(Kind.LANDING, 0.85f, 30f, 17.0));
        assertTrue(ShakePolicy.admits(Kind.EARTHQUAKE, 0.46f, 40f, 30.0));
        assertFalse(ShakePolicy.admits(Kind.EXPLOSION, 0.75f, 40f, 25.0));
    }

    @Test
    void tooWeakAnEventDoesNotShake() {
        assertFalse(ShakePolicy.admits(Kind.EXPLOSION, 0.1f, 12f, 1.0));
        assertFalse(ShakePolicy.admits(Kind.LANDING, 0.1f, 12f, 1.0));
        assertFalse(ShakePolicy.admits(Kind.EARTHQUAKE, 0.1f, 12f, 1.0));
        assertFalse(ShakePolicy.admits(null, 1f, 12f, 1.0));
    }

    @Test
    void theSpecDefaultsToAFilteredHit() {
        VfxSpec.Shake s = new VfxSpec.Shake(net.minecraft.world.phys.Vec3.ZERO, 0.9f, 20f);
        assertEquals(VfxSpec.ShakeKind.HIT, s.kind());
        assertEquals(0f, ShakePolicy.trauma(Kind.valueOf(s.kind().name()), s.strength(), s.radius(), 1.0));
    }

    @Test
    void policyKindsMirrorTheSpecKinds() {
        VfxSpec.ShakeKind[] spec = VfxSpec.ShakeKind.values();
        Kind[] policy = Kind.values();
        assertEquals(spec.length, policy.length);
        for (int i = 0; i < spec.length; i++) assertEquals(spec[i].name(), policy[i].name());
    }
}
