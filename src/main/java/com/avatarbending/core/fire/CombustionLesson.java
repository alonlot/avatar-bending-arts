package com.avatarbending.core.fire;

/**
 * The pure decision of the combustion master's lesson: the student must bend fire at MASTER tier and
 * must not know combustion yet. Ruling C-2: no further gate family (the art is rare enough through its
 * single teacher and its scroll). Minecraft-free; {@code NpcTeaching} feeds it the student's state.
 */
public final class CombustionLesson {
    public static final String NOT_MASTER_KEY = "message.avatarbending.fire.combustion_master_not_master";
    public static final String NOTHING_TO_TEACH_KEY = "message.avatarbending.npc.nothing_to_teach";

    public enum Verdict { TEACH, NOT_MASTER, ALREADY_KNOWN }

    private CombustionLesson() {}

    public static Verdict verdict(boolean fireMasterTier, boolean alreadyKnowsCombustion) {
        if (alreadyKnowsCombustion) return Verdict.ALREADY_KNOWN;
        if (!fireMasterTier) return Verdict.NOT_MASTER;
        return Verdict.TEACH;
    }

    public static boolean offered(boolean fireMasterTier, boolean alreadyKnowsCombustion) {
        return verdict(fireMasterTier, alreadyKnowsCombustion) == Verdict.TEACH;
    }

    /** The action-bar message of a refusal; null for {@link Verdict#TEACH}. */
    public static String refusalKey(Verdict v) {
        return switch (v) {
            case TEACH -> null;
            case NOT_MASTER -> NOT_MASTER_KEY;
            case ALREADY_KNOWN -> NOTHING_TO_TEACH_KEY;
        };
    }
}
