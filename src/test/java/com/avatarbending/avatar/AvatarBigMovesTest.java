package com.avatarbending.avatar;

import com.avatarbending.avatar.AvatarBigMoves.Move;
import com.avatarbending.avatar.AvatarBigMoves.Phase;
import com.avatarbending.avatar.AvatarBigMoves.Refusal;
import com.avatarbending.core.Element;
import com.avatarbending.primitive.VfxRamp;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.data.gson.AnimationSerializing;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Fight feel 2.5: the big moves' timings, element mapping, cooldown, carry path and clip lengths. */
class AvatarBigMovesTest {

    @Test
    void timingsAreTheSpecNumbers() {
        assertEquals(25, Move.WATER_CARRY.windupTicks());
        assertEquals(58, Move.WATER_CARRY.controlTicks());
        assertEquals(30, Move.EARTH_PIN.windupTicks());
        assertEquals(50, Move.EARTH_PIN.controlTicks());
        assertEquals(40, Move.AIR_DOME.windupTicks());
        assertEquals(34, Move.AIR_DOME.controlTicks());
        for (Move m : Move.values()) {
            assertTrue(m.windupTicks() >= 25 && m.windupTicks() <= 60, m + " windup in 25-60 t");
            assertTrue(m.controlTicks() >= 34 && m.controlTicks() <= 60, m + " control in 34-60 t");
            assertEquals(m.windupTicks() + m.controlTicks(), m.totalTicks());
        }
    }

    @Test
    void oneMovePerElementAndFireHasNone() {
        assertEquals(Move.WATER_CARRY, AvatarBigMoves.forElement(Element.WATER));
        assertEquals(Move.EARTH_PIN, AvatarBigMoves.forElement(Element.EARTH));
        assertEquals(Move.AIR_DOME, AvatarBigMoves.forElement(Element.AIR));
        assertNull(AvatarBigMoves.forElement(Element.FIRE));
        assertNull(AvatarBigMoves.forElement(Element.NONE));
        assertNull(AvatarBigMoves.forElement(null));
        Set<Element> seen = new HashSet<>();
        for (Move m : Move.values()) assertTrue(seen.add(m.element()), "one move per element");
    }

    @Test
    void phasesFollowTheTimeline() {
        Move m = Move.EARTH_PIN;
        assertEquals(Phase.WINDUP, AvatarBigMoves.phaseAt(m, 0));
        assertEquals(Phase.WINDUP, AvatarBigMoves.phaseAt(m, 29));
        assertEquals(Phase.CONTROL, AvatarBigMoves.phaseAt(m, 30));
        assertEquals(Phase.CONTROL, AvatarBigMoves.phaseAt(m, 79));
        assertEquals(Phase.DONE, AvatarBigMoves.phaseAt(m, 80));
    }

    @Test
    void cooldownIsAboutHundredTicksAfterTheMoveEnds() {
        assertEquals(100, AvatarBigMoves.COOLDOWN_TICKS);
        long start = 1000;
        long ready = AvatarBigMoves.readyAt(start, Move.WATER_CARRY);
        assertEquals(1000 + 25 + 58 + 100, ready);
        assertFalse(AvatarBigMoves.ready(ready - 1, ready));
        assertTrue(AvatarBigMoves.ready(ready, ready));
    }

    @Test
    void refusalsInOrder() {
        assertEquals(Refusal.NOT_IN_STATE, AvatarBigMoves.canStart(false, Element.WATER, false, 0, 0));
        assertEquals(Refusal.NO_FIRE_MOVE, AvatarBigMoves.canStart(true, Element.FIRE, false, 0, 0));
        assertEquals(Refusal.BUSY, AvatarBigMoves.canStart(true, Element.AIR, true, 0, 0));
        assertEquals(Refusal.COOLDOWN, AvatarBigMoves.canStart(true, Element.AIR, false, 10, 50));
        assertEquals(Refusal.OK, AvatarBigMoves.canStart(true, Element.AIR, false, 50, 50));
        for (Refusal r : Refusal.values()) assertTrue(AvatarBigMoves.refusalKey(r).startsWith("message.avatarbending.avatar_move."));
    }

    @Test
    void carryEasesFromNothingToTheFullDistanceAndSetsTheTargetDown() {
        Move m = Move.WATER_CARRY;
        assertEquals(0.0, AvatarBigMoves.carryProgress(m, 0), 1e-9);
        assertEquals(1.0, AvatarBigMoves.carryProgress(m, 58), 1e-9);
        double prev = -1;
        for (int t = 0; t <= 58; t++) {
            double p = AvatarBigMoves.carryProgress(m, t);
            assertTrue(p >= prev, "monotonic");
            prev = p;
        }
        assertTrue(AvatarBigMoves.CARRY_DISTANCE >= 5 && AvatarBigMoves.CARRY_DISTANCE <= 6, "about 5-6 blocks");
        assertEquals(0.0, AvatarBigMoves.carryLift(m, 0), 1e-9, "starts on the ground");
        assertEquals(0.0, AvatarBigMoves.carryLift(m, 58), 1e-9, "set down on the ground");
        for (int t = 0; t <= 58; t++) {
            double l = AvatarBigMoves.carryLift(m, t);
            assertTrue(l >= 0 && l <= 0.5, "walking height, never a launch: " + l);
        }
    }

    @Test
    void rangeCooldownAndDomeSizeAreTheSpecValues() {
        assertEquals(16.0, AvatarBigMoves.RANGE);
        assertEquals(2.5, AvatarBigMoves.DOME_RADIUS);
        assertEquals(0.2, AvatarBigMoves.HOLD_TOLERANCE);
    }

    @Test
    void newRampsUseFreeWireIdsAbove40AndNotTheCombatCoreOnes() {
        for (VfxRamp r : List.of(VfxRamp.WATER_WHITE, VfxRamp.RING_WHITE, VfxRamp.DOME_GLASS)) {
            assertTrue(r.wireId() >= 41 && r.wireId() < 52, r + " id " + r.wireId());
            assertSame(r, VfxRamp.byWireId(r.wireId()));
        }
    }

    @Test
    void everyMoveHasItsLangKeyAndClips() throws Exception {
        for (Move m : Move.values()) {
            assertTrue(m.langKey().endsWith(m.id()));
            String el = m.id().substring(0, m.id().indexOf('_'));
            KeyframeAnimation windup = load("avatar_move_" + el + "_windup");
            KeyframeAnimation hold = load("avatar_move_" + el + "_hold");
            // The windup clip is exactly the windup ticks long; the hold loops.
            assertEquals(m.windupTicks(), windup.endTick + 1, el + " windup clip length in ticks");
            assertFalse(windup.isInfinite(), el + " windup does not loop");
            assertTrue(hold.isInfinite(), el + " hold loops");
        }
        assertTrue(load("avatar_move_carried").isInfinite());
        assertTrue(load("avatar_move_pressed").isInfinite());
    }

    private static KeyframeAnimation load(String name) throws Exception {
        try (InputStream in = AvatarBigMovesTest.class.getResourceAsStream("/assets/avatarbending/player_animation/" + name + ".json")) {
            assertNotNull(in, "missing clip " + name);
            List<KeyframeAnimation> parsed = AnimationSerializing.deserializeAnimation(in);
            assertEquals(1, parsed.size());
            return parsed.get(0);
        }
    }
}
