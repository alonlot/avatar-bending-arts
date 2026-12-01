package com.avatarbending.ability.air;

import com.avatarbending.core.air.bending.ChannelRules;
import com.avatarbending.core.air.bending.FloatGrants;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** The pure rules behind the 4B review fixes (M3, M5, m6). */
class AirReviewFixTest {
    @Test
    void aCatchNeverRefundsMoreThanTheCatchCost() {
        // Review M3. Red if Aircupressure.refundFor drops its `catchCost - alreadyRefunded` room.
        assertEquals(3f, Aircupressure.refundFor(1, 0f, 3f), 1e-6, "one bullet is worth 4 but the catch cost 3");
        assertEquals(3f, Aircupressure.refundFor(5, 0f, 3f), 1e-6);
        assertEquals(1f, Aircupressure.refundFor(2, 2f, 3f), 1e-6, "the cast's running total counts");
        assertEquals(0f, Aircupressure.refundFor(3, 3f, 3f), 1e-6);
        assertEquals(0f, Aircupressure.refundFor(3, 0f, 0f), 1e-6, "a creative / Avatar State catch paid nothing");
        assertEquals(0f, Aircupressure.refundFor(-2, 0f, 3f), 1e-6);
        assertEquals(4f, Aircupressure.refundFor(1, 0f, 10f), 1e-6, "never more than a bullet's worth either");
    }

    @Test
    void theAvatarStateKeepsItsQuarterCooldownAndSpendsNoChannelChi() {
        // Review M5. Red if AirTechnique.cooldownFor ignores avatarState / drainFor's third argument is ignored.
        assertEquals(100, AirTechnique.cooldownFor(false, 100, 0f, 0.5f));
        assertEquals(25, AirTechnique.cooldownFor(true, 100, 0f, 0.5f));
        assertEquals(1, AirTechnique.cooldownFor(true, 2, 0f, 0.5f), "never below one tick");
        assertTrue(AirTechnique.cooldownFor(true, 100, 1f, 0.5f) >= 25, "the band can only stretch it");
        assertEquals(2f, ChannelRules.drainFor(2f, false, false), 1e-6);
        assertEquals(0f, ChannelRules.drainFor(2f, false, true), 1e-6);
        assertEquals(0f, ChannelRules.drainFor(2f, true, false), 1e-6);
    }

    @Test
    void clearingAllFloatGrantsForgetsEveryone() {
        // Review m6. Red if FloatGrants.clearAll leaves an entry.
        FloatGrants g = new FloatGrants();
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        g.grant(a, FloatGrants.Reason.SPOUT, false);
        g.grant(b, FloatGrants.Reason.FLIGHT, true);
        g.clearAll();
        assertFalse(g.any(a));
        assertFalse(g.any(b));
        assertFalse(g.clear(a), "nothing left to turn off");
    }
}
