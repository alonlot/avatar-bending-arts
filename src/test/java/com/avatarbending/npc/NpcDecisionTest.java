package com.avatarbending.npc;

import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class NpcDecisionTest {
    private static NpcDecision.Option opt(String id) {
        return new NpcDecision.Option(NpcTactics.get("avatarbending:" + id).orElseThrow(), MasteryTier.NOVICE);
    }

    @Test
    void picksAStrikeUpCloseAndARangedAttackFarAway() {
        var options = List.of(opt("flame_knives"), opt("fire_fists"));
        var close = new NpcDecision.Situation(1.5, true, 1f, false, 1);
        var far = new NpcDecision.Situation(12, true, 1f, false, 1);
        assertEquals("avatarbending:flame_knives", NpcDecision.choose(options, close, 0, new Random(1)).row().abilityId());
        assertEquals("avatarbending:fire_fists", NpcDecision.choose(options, far, 0, new Random(1)).row().abilityId());
    }

    @Test
    void defendsWhenSomethingIsIncomingAndNotOtherwise() {
        var options = List.of(opt("flame_shield"), opt("fire_fists"));
        var calm = new NpcDecision.Situation(8, true, 1f, false, 1);
        var threat = new NpcDecision.Situation(8, true, 1f, true, 1);
        assertEquals("avatarbending:fire_fists", NpcDecision.choose(options, calm, 0, new Random(1)).row().abilityId());
        assertEquals("avatarbending:flame_shield", NpcDecision.choose(options, threat, 0, new Random(1)).row().abilityId());
    }

    @Test
    void neverPicksReactionRowsAndMovesOnlyToCloseALongGap() {
        assertNull(NpcDecision.choose(List.of(opt("lightning_redirect")),
                new NpcDecision.Situation(5, true, 1f, false, 1), 0.5f, new Random(3)));
        var options = List.of(opt("flame_charge"), opt("flame_knives"));
        assertEquals("avatarbending:flame_knives", NpcDecision.choose(options,
                new NpcDecision.Situation(2, true, 1f, false, 1), 0, new Random(1)).row().abilityId());
        assertEquals("avatarbending:flame_charge", NpcDecision.choose(options,
                new NpcDecision.Situation(14, true, 1f, false, 1), 0, new Random(1)).row().abilityId(),
                "a far target with only melee options: charge in");
    }

    @Test
    void rangedNeedsLineOfSight() {
        var o = opt("fire_fists");
        assertTrue(NpcDecision.score(o, new NpcDecision.Situation(8, true, 1f, false, 1))
                > NpcDecision.score(o, new NpcDecision.Situation(8, false, 1f, false, 1)));
    }

    @Test
    void rosterIsDeterministicAndRespectsTier() {
        var pool = List.of(
                new NpcRoster.PoolEntry("a", MasteryTier.NOVICE, true),
                new NpcRoster.PoolEntry("b", MasteryTier.NOVICE, true),
                new NpcRoster.PoolEntry("c", MasteryTier.NOVICE, true),
                new NpcRoster.PoolEntry("d", MasteryTier.NOVICE, true),
                new NpcRoster.PoolEntry("move", MasteryTier.NOVICE, false),
                new NpcRoster.PoolEntry("e", MasteryTier.ADEPT, true),
                new NpcRoster.PoolEntry("m", MasteryTier.MASTER, true));
        Set<String> a = NpcRoster.pick(pool, NpcRank.SOLDIER, 42);
        assertEquals(a, NpcRoster.pick(pool, NpcRank.SOLDIER, 42));
        assertEquals(3, a.size());
        assertFalse(a.contains("move"));
        assertFalse(a.contains("e"));
        assertFalse(a.contains("m"));
        Set<String> named = NpcRoster.pick(pool, NpcRank.NAMED_MASTER, 1);
        assertEquals(Set.of("a", "b", "c", "d", "e", "m"), named);
        assertEquals(1, NpcRoster.pick(pool, NpcRank.RECRUIT, 5).size());
    }

    @Test
    void skinsResolveForEveryCombination() {
        for (NpcNation n : NpcNation.values())
            for (NpcRole r : NpcRole.values())
                for (NpcRank k : NpcRank.values())
                    for (int s = 0; s < 4; s++)
                        assertTrue(new java.io.File("src/main/resources/assets/avatarbending/textures/entity/npc/"
                                + NpcSkins.textureName(n, r, k, s) + ".png").isFile(),
                                NpcSkins.textureName(n, r, k, s));
    }

    @Test
    void everyNationHasItsGuardHitBarkAndTeachClips() {
        for (NpcNation n : NpcNation.values()) {
            for (String clip : new String[]{NpcAnimations.guardClip(n), NpcAnimations.hitClip(n),
                    NpcAnimations.barkClip(n), NpcAnimations.teachClip(n)}) {
                String file = "src/main/resources/assets/avatarbending/player_animation/" + clip.substring(clip.indexOf(':') + 1) + ".json";
                assertTrue(new java.io.File(file).isFile(), "missing clip " + file);
            }
        }
    }

    @Test
    void everyCivilianSkinTheSelectorReturnsExists() {
        for (NpcNation n : NpcNation.values())
            for (NpcRank k : NpcRank.values())
                for (int s = -2; s < 8; s++) {
                    String name = NpcSkins.textureName(n, NpcRole.CIVILIAN, k, s);
                    assertTrue(name.contains("_civilian_"), name);
                    assertTrue(new java.io.File("src/main/resources/assets/avatarbending/textures/entity/npc/" + name + ".png").isFile(), name);
                }
        assertTrue(new java.io.File("src/main/resources/assets/avatarbending/textures/entity/npc/dai_li_hat.png").isFile());
    }

    @Test
    void fireAndEarthHaveTwoChildCivilianSkinsTheSelectorPicks() {
        for (NpcNation n : new NpcNation[]{NpcNation.FIRE_NATION, NpcNation.EARTH_KINGDOM}) {
            java.util.Set<String> children = new java.util.HashSet<>();
            for (int s = 0; s < 8; s++) {
                if (NpcSkins.isChildSkin(n, s)) children.add(NpcSkins.textureName(n, NpcRole.CIVILIAN, NpcRank.RECRUIT, s));
            }
            assertEquals(2, children.size(), children.toString());
            for (String c : children)
                assertTrue(new java.io.File("src/main/resources/assets/avatarbending/textures/entity/npc/" + c + ".png").isFile(), c);
        }
    }
}
