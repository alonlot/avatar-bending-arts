package com.avatarbending.core.earth;

import com.avatarbending.core.combat.HitReaction;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EarthReactionRulesTest {
    @Test
    void legacyKnockStrengthMapsToTheThreeClasses() {
        assertNull(EarthReactionRules.forKnock(0.0), "no push leaves the central damage rule alone");
        assertEquals(HitReaction.FLINCH, EarthReactionRules.forKnock(0.2));
        assertEquals(HitReaction.SKID, EarthReactionRules.forKnock(0.5));
        assertEquals(HitReaction.SKID, EarthReactionRules.forKnock(0.9));
        assertEquals(HitReaction.KNOCKDOWN, EarthReactionRules.forKnock(1.0));
        assertEquals(HitReaction.KNOCKDOWN, EarthReactionRules.forKnock(2.4));
    }

    @Test
    void anExplicitReactionWinsOverTheKnockStrength() {
        assertEquals(HitReaction.KNOCKDOWN, EarthReactionRules.choose(HitReaction.KNOCKDOWN, 0.0));
        assertEquals(HitReaction.FLINCH, EarthReactionRules.choose(HitReaction.FLINCH, 2.0));
        assertEquals(HitReaction.SKID, EarthReactionRules.choose(null, 0.8));
    }

    @Test
    void columnsLaunchFloorColumnsAndRamWallColumns() {
        assertEquals(HitReaction.KNOCKDOWN, EarthReactionRules.column(true));
        assertEquals(HitReaction.SKID, EarthReactionRules.column(false));
    }

    @Test
    void oneGauntletSkidsBothKnockDown() {
        assertEquals(HitReaction.SKID, EarthReactionRules.gauntlet(false));
        assertEquals(HitReaction.KNOCKDOWN, EarthReactionRules.gauntlet(true));
    }
}
