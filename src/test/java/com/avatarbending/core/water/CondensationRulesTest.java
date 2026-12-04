package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CondensationRulesTest {
    @Test
    void theDartsFanSymmetricallyAroundTheAim() {
        assertEquals(3, CondensationRules.DART_COUNT);
        assertEquals(-CondensationRules.DART_SPREAD_DEGREES, CondensationRules.dartYawOffset(0), 1e-6);
        assertEquals(0f, CondensationRules.dartYawOffset(1), 1e-6);
        assertEquals(CondensationRules.DART_SPREAD_DEGREES, CondensationRules.dartYawOffset(2), 1e-6);
        assertEquals(CondensationRules.dartYawOffset(2), CondensationRules.dartYawOffset(99), 1e-6, "clamped");
    }

    @Test
    void theSwarmIsManySmallDaggersThatHangThenFlyAtTwelveBlocksASecond() {
        assertTrue(CondensationRules.SHARD_COUNT >= 15 && CondensationRules.SHARD_COUNT <= 30);
        assertTrue(CondensationRules.SHARD_LENGTH >= 0.35f && CondensationRules.SHARD_LENGTH <= 0.45f);
        assertEquals(0.6, CondensationRules.shardBlocksPerTick(), 1e-9, "12 blocks a second");
        assertEquals(0.6, com.avatarbending.entity.water.WaterProjectileConstruct.Kind.ICE_DART.speed(), 1e-9);
        assertEquals(0.6, com.avatarbending.entity.water.WaterProjectileConstruct.Kind.ICE_SHARD.speed(), 1e-9);
        assertEquals(0f, com.avatarbending.entity.water.WaterProjectileConstruct.Kind.ICE_SHARD.baseDamage(), 0f);
        // the hang is one to one and a half seconds before the first piece leaves
        assertTrue(CondensationRules.SHARD_HANG_TICKS >= 20 && CondensationRules.SHARD_HANG_TICKS <= 30);
        int min = Integer.MAX_VALUE, max = 0;
        double maxR = 0;
        java.util.Set<Integer> staggers = new java.util.HashSet<>();
        for (int i = 0; i < CondensationRules.SHARD_COUNT; i++) {
            int r = CondensationRules.shardRelease(i);
            min = Math.min(min, r);
            max = Math.max(max, r);
            staggers.add(CondensationRules.shardStagger(i));
            double[] o = CondensationRules.shardSlot(i);
            maxR = Math.max(maxR, Math.hypot(o[1], o[2]));
            assertTrue(o[0] > 0.5, "the cloud is in front of the hands");
            double sc = CondensationRules.shardSpeedScale(i);
            assertTrue(sc >= 0.9 - 1e-9 && sc <= 1.1 + 1e-9);
        }
        assertTrue(max > min && staggers.size() >= 3, "the pieces leave out of step");
        assertTrue(maxR <= CondensationRules.CLOUD_RADIUS + 1e-9 && maxR > 0.8 * CondensationRules.CLOUD_RADIUS,
                "the cloud fills a 1.5-3 block volume");
        assertTrue(2 * CondensationRules.CLOUD_RADIUS >= 1.5 && 2 * CondensationRules.CLOUD_RADIUS <= 3.0);
    }

    @Test
    void aParryKeepsAFractionAndTheSheathCracksAfterThreeBlows() {
        assertEquals(4f, CondensationRules.parried(10f), 1e-6);
        assertEquals(0f, CondensationRules.parried(Float.NaN), 0f);
        assertEquals(0f, CondensationRules.parried(-3f), 0f);
        int left = CondensationRules.GAUNTLET_PARRIES;
        for (int i = 0; i < CondensationRules.GAUNTLET_PARRIES; i++) left = CondensationRules.parriesAfterBlock(left);
        assertEquals(0, left);
        assertEquals(0, CondensationRules.parriesAfterBlock(0), "never negative");
    }

    @Test
    void chillIsCappedJustPastTheFullFreeze() {
        assertEquals(100, CondensationRules.chill(0, 140, 100));
        assertEquals(180, CondensationRules.chill(150, 140, 100), "cap = required + 40");
        assertEquals(6, CondensationRules.chill(-5, 140, 6), "negative current treated as 0");
        assertEquals(10, CondensationRules.chill(10, 140, -50), "a negative add never thaws");
        assertEquals(180, CondensationRules.chill(Integer.MAX_VALUE, 140, Integer.MAX_VALUE), "no overflow");
    }

    @Test
    void theMistNetsAboveVanillaThawSoItFreezesSolid() {
        assertTrue(CondensationRules.MIST_CHILL_PER_TICK > 2, "vanilla thaws 2 freeze ticks a tick outside powder snow");
        int ticks = 0, frozen = 0;
        while (frozen < 140 && ticks < 200) {
            frozen = Math.max(0, CondensationRules.chill(frozen, 140, CondensationRules.MIST_CHILL_PER_TICK) - 2);
            ticks++;
        }
        assertTrue(ticks < CondensationRules.MIST_TICKS, "a creature standing in the mist freezes before it ends, took " + ticks);
    }

    @Test
    void mistAndSteamRadiiGrowWithWaterAndMoonButStayBounded() {
        assertEquals(3.0, CondensationRules.mistRadius(1f), 1e-9);
        assertEquals(3.0, CondensationRules.mistRadius(0.5f), 1e-9, "a weak night never shrinks the mist below its base");
        assertEquals(6.0, CondensationRules.mistRadius(2.5f), 1e-9);
        assertEquals(3.0, CondensationRules.mistRadius(Float.NaN), 1e-9);
        assertEquals(1.5, CondensationRules.steamRadius(0, 1f), 1e-9, "condensation only makes a wisp");
        assertEquals(2.5, CondensationRules.steamRadius(1, 1f), 1e-9);
        assertEquals(4.0, CondensationRules.steamRadius(3, 1f), 1e-9);
        assertEquals(4.0, CondensationRules.steamRadius(9, 1f), 1e-9, "at most three sources boil");
        assertTrue(CondensationRules.steamRadius(3, 2f) <= 6.0);
        assertEquals(CondensationRules.STEAM_TICKS / 2, CondensationRules.steamTicks(0));
        assertEquals(CondensationRules.STEAM_TICKS, CondensationRules.steamTicks(2));
    }

    @Test
    void aBigWaterBodyMakesAFogBankUpToSixteenBlocks() {
        assertFalse(CondensationRules.isFogBody(4));
        assertTrue(CondensationRules.isFogBody(5));
        assertEquals(CondensationRules.steamRadius(3, 1f), CondensationRules.fogRadius(4, 3, 1f), 1e-9, "small pools keep the small steam");
        assertEquals(7.0, CondensationRules.fogRadius(5, 3, 1f), 1e-9);
        assertTrue(CondensationRules.isFogRadius(CondensationRules.fogRadius(5, 0, 1f)));
        assertTrue(CondensationRules.fogRadius(20, 3, 1f) > CondensationRules.fogRadius(8, 3, 1f));
        assertEquals(16.0, CondensationRules.fogRadius(400, 3, 1f), 1e-9, "capped at 16");
        assertEquals(16.0, CondensationRules.fogRadius(30, 3, 2f), 1e-9, "power scale cannot pass the cap");
        assertFalse(CondensationRules.isFogRadius(CondensationRules.steamRadius(9, 2f)), "small steam never counts as fog");
    }

    @Test
    void theFogLastsLongAndRollsOutInUnderTwoSeconds() {
        assertEquals(CondensationRules.FOG_TICKS, CondensationRules.steamTicks(3, 40));
        assertEquals(CondensationRules.steamTicks(3), CondensationRules.steamTicks(3, 2));
        assertTrue(CondensationRules.FOG_TICKS >= 400);
        assertTrue(CondensationRules.FOG_ROLL_TICKS >= 20 && CondensationRules.FOG_ROLL_TICKS <= 40);
        assertEquals(0.0, CondensationRules.fogRoll(0), 1e-9);
        assertEquals(1.0, CondensationRules.fogRoll(CondensationRules.FOG_ROLL_TICKS), 1e-9);
        assertTrue(CondensationRules.fogRoll(10) > 0.3 && CondensationRules.fogRoll(10) < 1.0);
        assertTrue(CondensationRules.FOG_HIDE_DELAY_TICKS >= CondensationRules.FOG_ROLL_TICKS, "the caster is hidden only after the roll-out");
        assertTrue(CondensationRules.FOG_ALPHA >= 0.75f);
    }
}
