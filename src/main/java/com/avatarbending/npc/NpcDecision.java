package com.avatarbending.npc;

import com.avatarbending.core.MasteryTier;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Random;

/**
 * The pure half of {@code NpcBendGoal} (spec 1.3): scores every castable option against the
 * situation and returns the best one. No Minecraft types, so the choice rules are unit-testable.
 */
public final class NpcDecision {
    private NpcDecision() {}

    /** What the NPC sees this decision tick. */
    public record Situation(double distance, boolean lineOfSight, float healthFraction,
                            boolean threatIncoming, int enemiesNear) {}

    /** One ability id the NPC could cast now: tier allowed, cooldown ready, chi enough. */
    public record Option(NpcTactics.Row row, MasteryTier tier) {}

    @Nullable
    public static Option choose(List<Option> options, Situation s, float sloppiness, Random random) {
        Option best = null;
        double bestScore = 0.0;
        for (Option o : options) {
            double score = score(o, s) + sloppiness * random.nextDouble();
            if (score > bestScore) {
                bestScore = score;
                best = o;
            }
        }
        return best;
    }

    /** The deterministic part of an option's score; > 0 means worth casting (or moving for). */
    public static double score(Option o, Situation s) {
        NpcTactics.Row row = o.row();
        if (!row.role().selectable()) return -10;
        double score = 1.0;
        if (!row.inBand(s.distance())) {
            double off = s.distance() < row.minRange() ? row.minRange() - s.distance()
                    : s.distance() - row.maxRange();
            score -= 0.15 * off;
        }
        switch (row.role()) {
            case DEFENSE -> {
                if (s.threatIncoming()) score += 1.2;
                else if (s.healthFraction() < 0.4f) score += 0.6;
                else score -= 0.8;
            }
            case AREA -> {
                score += 0.3 * Math.max(0, s.enemiesNear() - 1);
                if (s.distance() > row.maxRange()) score -= 0.5;
            }
            case RANGED, CONTROL -> {
                if (!s.lineOfSight()) score -= 1.0;
            }
            case STRIKE -> {
                if (s.distance() <= row.maxRange()) score += 0.2;
            }
            case HEAL -> score += s.healthFraction() < 0.5f ? 1.0 : -1.0;
            // Movement: only worth it to close a long gap or to break away when badly hurt.
            case MOVEMENT -> score += s.distance() > 12 ? 0.3 : s.healthFraction() < 0.3f ? 0.1 : -1.2;
            default -> { }
        }
        score += 0.15 * o.tier().ordinal();
        return score;
    }
}
