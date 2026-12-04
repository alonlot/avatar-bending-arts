package com.avatarbending.core.combat.clash;

import com.avatarbending.core.Element;
import com.avatarbending.core.combat.clash.ClashOutcome.Kind;
import com.avatarbending.core.combat.clash.ClashOutcome.Side;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClashResolverTest {

    private static ClashBody shot(Element e, double s) { return new ClashBody(e, s, ClashShape.SHOT); }

    private static ClashBody stream(Element e, double s) { return new ClashBody(e, s, ClashShape.STREAM); }

    private static ClashBody of(Element e, double s, ClashShape shape) { return new ClashBody(e, s, shape); }

    private static ClashBody ice(double s) { return new ClashBody(Element.WATER, s, ClashShape.SHOT, false, true); }

    // ------------------------------------------------------------------ SPEC 1.5 table

    @Test
    void twoEqualShotsAreBothDestroyedWithAStarburstAFlashAndPushedCasters() {
        ClashOutcome o = ClashResolver.resolve(shot(Element.FIRE, 1), shot(Element.FIRE, 1));
        assertEquals(Kind.BOTH_DESTROYED, o.kind());
        assertEquals(Side.NONE, o.winner());
        assertTrue(o.destroysA() && o.destroysB());
        assertTrue(o.effectTicks() >= 10 && o.effectTicks() <= 20, "starburst 10-20 t: " + o.effectTicks());
        assertEquals(4, o.flashTicks());
        assertFalse(o.whiteFlash());
        assertTrue(o.pushA() >= 1.0 && o.pushA() <= 2.0 && o.pushB() >= 1.0 && o.pushB() <= 2.0);
    }

    @Test
    void starburstLengthAndPushStayInRangeForEveryStrength() {
        for (double s = 0.1; s <= 40; s *= 1.3) {
            ClashOutcome o = ClashResolver.resolve(shot(Element.EARTH, s), shot(Element.AIR, s));
            assertEquals(Kind.BOTH_DESTROYED, o.kind());
            assertTrue(o.effectTicks() >= 10 && o.effectTicks() <= 20);
            assertTrue(o.pushA() >= 1.0 && o.pushA() <= 2.0);
        }
    }

    @Test
    void twoStreamsStruggleFortyToFiftyFiveTicksAndTheStrongerWins() {
        ClashOutcome o = ClashResolver.resolve(stream(Element.FIRE, 1.5), stream(Element.FIRE, 1.0));
        assertEquals(Kind.STRUGGLE, o.kind());
        assertEquals(Side.A, o.winner());
        assertTrue(o.effectTicks() >= 40 && o.effectTicks() <= 55, "struggle ticks " + o.effectTicks());
        assertFalse(o.destroysA());
        assertTrue(o.destroysB());
        assertTrue(o.pushB() > 0 && o.pushA() == 0, "the loser's caster is pushed when it ends");
    }

    @Test
    void theStrongerStreamWinsFromEitherSide() {
        ClashOutcome o = ClashResolver.resolve(stream(Element.WATER, 1.0), stream(Element.FIRE, 1.6));
        assertEquals(Kind.STRUGGLE, o.kind());
        assertEquals(Side.B, o.winner());
        assertTrue(o.destroysA() && !o.destroysB());
    }

    @Test
    void equalStreamsDrawAndBothEnd() {
        ClashOutcome o = ClashResolver.resolve(stream(Element.FIRE, 2), stream(Element.AIR, 2));
        assertEquals(Kind.STRUGGLE, o.kind());
        assertEquals(Side.NONE, o.winner());
        assertEquals(55, o.effectTicks());
        assertTrue(o.destroysA() && o.destroysB());
    }

    @Test
    void struggleLengthStaysInRangeAndShortensWithTheGap() {
        int near = ClashResolver.resolve(stream(Element.FIRE, 1.0), stream(Element.AIR, 1.1)).effectTicks();
        int far = ClashResolver.resolve(stream(Element.FIRE, 1.0), stream(Element.AIR, 1.9)).effectTicks();
        assertTrue(near >= 40 && near <= 55 && far >= 40 && far <= 55);
        assertTrue(far < near, "a bigger gap ends the struggle sooner");
    }

    @Test
    void aBodyTwiceAsStrongSwallowsTheSmallerAndContinuesAFewTicksWeaker() {
        ClashOutcome o = ClashResolver.resolve(shot(Element.EARTH, 3), shot(Element.AIR, 1.5));
        assertEquals(Kind.SWALLOW, o.kind());
        assertEquals(Side.A, o.winner());
        assertFalse(o.destroysA());
        assertTrue(o.destroysB());
        assertEquals(0.25, o.winnerWeaken(), 1e-9);
    }

    @Test
    void twoToOneIsTheBoundary() {
        assertEquals(Kind.SWALLOW, ClashResolver.resolve(shot(Element.FIRE, 2.0), shot(Element.FIRE, 1.0)).kind());
        assertEquals(Kind.BOTH_DESTROYED, ClashResolver.resolve(shot(Element.FIRE, 1.99), shot(Element.FIRE, 1.0)).kind());
        assertEquals(Kind.SWALLOW, ClashResolver.resolve(shot(Element.FIRE, 1.0), shot(Element.FIRE, 2.0)).kind());
        assertEquals(Kind.SWALLOW, ClashResolver.resolve(shot(Element.FIRE, 0.3), shot(Element.FIRE, 0.6)).kind());
    }

    @Test
    void theBoundaryHoldsForStreamsAndForFireAgainstWaterToo() {
        assertEquals(Kind.SWALLOW, ClashResolver.resolve(stream(Element.FIRE, 2.0), stream(Element.FIRE, 1.0)).kind());
        assertEquals(Kind.STRUGGLE, ClashResolver.resolve(stream(Element.FIRE, 1.99), stream(Element.FIRE, 1.0)).kind());
        assertEquals(Kind.SWALLOW, ClashResolver.resolve(shot(Element.WATER, 2.0), shot(Element.FIRE, 1.0)).kind());
        assertEquals(Kind.STEAM_PUFF, ClashResolver.resolve(shot(Element.WATER, 1.99), shot(Element.FIRE, 1.0)).kind());
    }

    @Test
    void blueMeetsOrangeAddsAFourToSevenTickWhiteFlash() {
        ClashBody blue = new ClashBody(Element.FIRE, 1, ClashShape.SHOT, true, false);
        ClashBody orange = shot(Element.FIRE, 1);
        ClashOutcome o = ClashResolver.resolve(blue, orange);
        assertEquals(Kind.BOTH_DESTROYED, o.kind());
        assertTrue(o.whiteFlash());
        assertTrue(o.flashTicks() >= 4 && o.flashTicks() <= 7);
        ClashOutcome heavy = ClashResolver.resolve(blue.withStrength(9), orange.withStrength(8));
        assertTrue(heavy.whiteFlash() && heavy.flashTicks() >= 4 && heavy.flashTicks() <= 7);
        assertFalse(ClashResolver.resolve(orange, orange).whiteFlash());
        assertFalse(ClashResolver.resolve(blue, blue).whiteFlash());
        assertFalse(ClashResolver.resolve(blue, shot(Element.WATER, 1)).whiteFlash(), "only fire against fire");
    }

    @Test
    void blueAgainstOrangeFlashesInEveryKindThatInteracts() {
        ClashBody blue = new ClashBody(Element.FIRE, 3, ClashShape.SHOT, true, false);
        ClashOutcome swallow = ClashResolver.resolve(blue, shot(Element.FIRE, 1));
        assertEquals(Kind.SWALLOW, swallow.kind());
        assertTrue(swallow.whiteFlash());
        ClashBody blueStream = new ClashBody(Element.FIRE, 1, ClashShape.STREAM, true, false);
        assertTrue(ClashResolver.resolve(blueStream, stream(Element.FIRE, 1.2)).whiteFlash());
    }

    @Test
    void fireMeetsEqualWaterMakesASevenTickSteamPuffAndBothVanish() {
        ClashOutcome o = ClashResolver.resolve(shot(Element.FIRE, 1.5), shot(Element.WATER, 1.5));
        assertEquals(Kind.STEAM_PUFF, o.kind());
        assertEquals(7, o.effectTicks());
        assertTrue(o.destroysA() && o.destroysB());
        assertEquals(Side.NONE, o.winner());
    }

    @Test
    void fireMeetsIceMakesAThirtyTickSteamCloud() {
        ClashOutcome o = ClashResolver.resolve(shot(Element.FIRE, 1.5), ice(1.5));
        assertEquals(Kind.STEAM_CLOUD, o.kind());
        assertEquals(30, o.effectTicks());
        assertTrue(o.destroysA() && o.destroysB());
    }

    @Test
    void biggerWaterSwallowsFireWithNoSteam() {
        ClashOutcome o = ClashResolver.resolve(shot(Element.FIRE, 1.0), shot(Element.WATER, 3.0));
        assertEquals(Kind.SWALLOW, o.kind());
        assertEquals(Side.B, o.winner());
        assertTrue(o.destroysA() && !o.destroysB());
    }

    @Test
    void biggerFireSwallowsWaterWithNoSteam() {
        ClashOutcome o = ClashResolver.resolve(shot(Element.FIRE, 3.0), ice(1.0));
        assertEquals(Kind.SWALLOW, o.kind());
        assertEquals(Side.A, o.winner());
    }

    @Test
    void aWaterStreamHeldOnFireBreaksItIntoEmbersInTwelveToSeventeenTicks() {
        ClashOutcome o = ClashResolver.resolve(shot(Element.FIRE, 1.5), stream(Element.WATER, 1.5));
        assertEquals(Kind.EMBERS, o.kind());
        assertEquals(Side.B, o.winner());
        assertTrue(o.destroysA() && !o.destroysB(), "the fire goes, the stream stays");
        assertTrue(o.effectTicks() >= 12 && o.effectTicks() <= 17, "" + o.effectTicks());
    }

    @Test
    void anAirStreamHeldOnFireBreaksItIntoEmbers() {
        ClashOutcome o = ClashResolver.resolve(stream(Element.AIR, 2.0), shot(Element.FIRE, 1.5));
        assertEquals(Kind.EMBERS, o.kind());
        assertEquals(Side.A, o.winner());
        assertTrue(!o.destroysA() && o.destroysB());
        assertTrue(o.effectTicks() >= 12 && o.effectTicks() <= 17);
    }

    @Test
    void embersLastLongerAgainstStrongerFire() {
        int weakFire = ClashResolver.resolve(stream(Element.AIR, 2.0), shot(Element.FIRE, 1.0)).effectTicks();
        int strongFire = ClashResolver.resolve(stream(Element.AIR, 2.0), shot(Element.FIRE, 3.0)).effectTicks();
        assertTrue(strongFire >= weakFire);
        assertTrue(weakFire >= 12 && strongFire <= 17);
    }

    @Test
    void aFireTwiceAsStrongAsTheAirStreamSwallowsIt() {
        ClashOutcome o = ClashResolver.resolve(stream(Element.AIR, 1.0), shot(Element.FIRE, 2.0));
        assertEquals(Kind.SWALLOW, o.kind());
        assertEquals(Side.B, o.winner());
    }

    @Test
    void aShieldSplitsAShotAndTheDefenderSlidesBack() {
        ClashOutcome o = ClashResolver.resolve(shot(Element.EARTH, 1.5), of(Element.AIR, 3.0, ClashShape.SHIELD));
        assertEquals(Kind.SPLIT, o.kind());
        assertEquals(Side.B, o.winner());
        assertTrue(o.destroysA() && !o.destroysB());
        assertTrue(o.pushB() >= 0.3 && o.pushB() <= 0.6, "defender slide " + o.pushB());
        assertEquals(0.0, o.pushA());
        assertTrue(o.effectTicks() >= 7 && o.effectTicks() <= 20);
        assertTrue(o.counterWindow() >= 0 && o.counterWindow() <= 10);
    }

    @Test
    void aSpinSplitsAShotLikeAShield() {
        ClashOutcome o = ClashResolver.resolve(of(Element.AIR, 4.0, ClashShape.SPIN), shot(Element.FIRE, 1.5));
        assertEquals(Kind.SPLIT, o.kind());
        assertEquals(Side.A, o.winner());
        assertTrue(o.pushA() >= 0.3 && o.pushA() <= 0.6);
    }

    @Test
    void splitNumbersStayInRangeForEveryShotStrength() {
        for (double s = 0.2; s < 7.9; s += 0.35) {
            ClashOutcome o = ClashResolver.resolve(shot(Element.FIRE, s), of(Element.AIR, 8.0, ClashShape.SHIELD));
            assertEquals(Kind.SPLIT, o.kind(), "strength " + s);
            assertTrue(o.pushB() >= 0.3 - 1e-9 && o.pushB() <= 0.6 + 1e-9, "push " + o.pushB());
            assertTrue(o.effectTicks() >= 7 && o.effectTicks() <= 20);
            assertTrue(o.counterWindow() >= 0 && o.counterWindow() <= 10);
        }
    }

    @Test
    void anEarthWallBlocksAShot() {
        ClashOutcome o = ClashResolver.resolve(of(Element.EARTH, 5.0, ClashShape.WALL), shot(Element.FIRE, 2.0));
        assertEquals(Kind.BLOCK, o.kind());
        assertEquals(Side.A, o.winner());
        assertTrue(!o.destroysA() && o.destroysB());
        assertEquals(0.0, o.pushA(), "a wall does not slide");
    }

    @Test
    void aShotTwiceAsStrongAsTheDefenceBreaksThroughIt() {
        ClashOutcome o = ClashResolver.resolve(of(Element.EARTH, 2.0, ClashShape.WALL), shot(Element.EARTH, 4.0));
        assertEquals(Kind.SWALLOW, o.kind());
        assertEquals(Side.B, o.winner());
        assertTrue(o.destroysA() && !o.destroysB());
    }

    @Test
    void aMasterWaterShieldCatchesIncomingWater() {
        ClashBody shield = new ClashBody(Element.WATER, 3, ClashShape.SHIELD, false, false, true);
        ClashOutcome o = ClashResolver.resolve(shot(Element.WATER, 2), shield);
        assertEquals(Kind.CATCH, o.kind());
        assertEquals(Side.B, o.winner());
        assertTrue(!o.destroysA() && !o.destroysB());
    }

    @Test
    void aNonMasterWaterShieldOnlySplitsIncomingWater() {
        ClashOutcome o = ClashResolver.resolve(shot(Element.WATER, 2), of(Element.WATER, 3, ClashShape.SHIELD));
        assertEquals(Kind.SPLIT, o.kind());
    }

    @Test
    void aMasterWaterShieldDoesNotCatchFire() {
        ClashBody shield = new ClashBody(Element.WATER, 3, ClashShape.SHIELD, false, false, true);
        assertEquals(Kind.SWALLOW, ClashResolver.resolve(shot(Element.FIRE, 1), shield).kind());
        assertEquals(Kind.STEAM_PUFF, ClashResolver.resolve(shot(Element.FIRE, 2), shield).kind());
    }

    @Test
    void twoDefencesDoNotInteract() {
        ClashOutcome o = ClashResolver.resolve(of(Element.EARTH, 5, ClashShape.WALL), of(Element.FIRE, 3, ClashShape.SHIELD));
        assertEquals(Kind.NONE, o.kind());
        assertFalse(o.interacts());
    }

    @Test
    void aStreamAbsorbsALighterShotAndCarriesOn() {
        ClashOutcome o = ClashResolver.resolve(stream(Element.EARTH, 2.0), shot(Element.AIR, 1.5));
        assertEquals(Kind.SWALLOW, o.kind());
        assertEquals(Side.A, o.winner());
        assertTrue(!o.destroysA() && o.destroysB());
        assertEquals(Kind.BOTH_DESTROYED, ClashResolver.resolve(stream(Element.EARTH, 1.0), shot(Element.AIR, 1.5)).kind());
    }

    // ------------------------------------------------------------------ symmetry and validation

    @Test
    void resolveOfSwappedArgumentsMirrorsTheResult() {
        Element[] elements = Element.values();
        ClashShape[] shapes = ClashShape.values();
        double[] strengths = {0.7, 1.0, 1.99, 2.0, 3.0, 4.5};
        int checked = 0;
        for (Element ea : elements) for (Element eb : elements)
            for (ClashShape sa : shapes) for (ClashShape sb : shapes)
                for (double ta : strengths) for (double tb : strengths)
                    for (int flags = 0; flags < 16; flags++) {
                        ClashBody a = new ClashBody(ea, ta, sa, (flags & 1) != 0, (flags & 2) != 0, (flags & 4) != 0);
                        ClashBody b = new ClashBody(eb, tb, sb, (flags & 8) != 0, false, false);
                        ClashOutcome ab = ClashResolver.resolve(a, b);
                        ClashOutcome ba = ClashResolver.resolve(b, a);
                        assertEquals(ab, ba.mirrored(), a + " vs " + b);
                        checked++;
                    }
        assertTrue(checked > 10000);
    }

    @Test
    void mirroredTwiceIsTheIdentity() {
        ClashOutcome o = ClashResolver.resolve(shot(Element.EARTH, 3), shot(Element.AIR, 1));
        assertEquals(o, o.mirrored().mirrored());
        assertNotEquals(o, o.mirrored());
    }

    @Test
    void everyOutcomeKeepsItsNumbersInRange() {
        Element[] elements = Element.values();
        ClashShape[] shapes = ClashShape.values();
        double[] strengths = {0.3, 1.0, 1.5, 2.0, 3.0, 6.0};
        for (Element ea : elements) for (Element eb : elements)
            for (ClashShape sa : shapes) for (ClashShape sb : shapes)
                for (double ta : strengths) for (double tb : strengths) {
                    ClashOutcome o = ClashResolver.resolve(new ClashBody(ea, ta, sa), new ClashBody(eb, tb, sb));
                    assertTrue(o.pushA() >= 0 && o.pushA() <= 2.0 && o.pushB() >= 0 && o.pushB() <= 2.0);
                    assertTrue(o.flashTicks() >= 0 && o.flashTicks() <= 7);
                    assertTrue(o.counterWindow() >= 0 && o.counterWindow() <= 10);
                    assertTrue(o.effectTicks() >= 0 && o.effectTicks() <= 55);
                    if (o.kind() == Kind.SWALLOW) {
                        assertTrue(o.winner() != Side.NONE);
                        assertTrue(o.destroys(o.winner().other()) && !o.destroys(o.winner()));
                    }
                }
    }

    @Test
    void invalidBodiesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> shot(Element.FIRE, 0));
        assertThrows(IllegalArgumentException.class, () -> shot(Element.FIRE, -1));
        assertThrows(IllegalArgumentException.class, () -> shot(Element.FIRE, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> shot(Element.FIRE, Double.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class, () -> ClashResolver.resolve(null, shot(Element.FIRE, 1)));
    }
}
