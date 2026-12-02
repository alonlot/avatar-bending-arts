package com.avatarbending.core.earth;

/**
 * The pure decision of the lavabending master's lesson (earth spec, third gate; ruling L-2): the
 * student must bend earth at MASTER tier and have learned seismic sense and metalbending. Minecraft-free
 * so it is unit-tested; {@code NpcTeaching} feeds it the student's state.
 */
public final class LavabendingLesson {
    public static final String NOT_MASTER_KEY = "message.avatarbending.earth.lava_master_not_master";
    public static final String PATH_UNFINISHED_KEY = "message.avatarbending.earth.lava_master_path_unfinished";
    public static final String NOTHING_TO_TEACH_KEY = "message.avatarbending.npc.nothing_to_teach";

    public enum Verdict { TEACH, NOT_MASTER, PATH_UNFINISHED, ALREADY_KNOWN }

    private LavabendingLesson() {}

    public static Verdict verdict(boolean earthMasterTier, boolean learnedSeismicSense,
                                  boolean learnedMetalbending, boolean alreadyKnowsLavabending) {
        if (alreadyKnowsLavabending) return Verdict.ALREADY_KNOWN;
        if (!earthMasterTier) return Verdict.NOT_MASTER;
        if (!LavabendingRules.gatePasses(learnedSeismicSense, learnedMetalbending)) return Verdict.PATH_UNFINISHED;
        return Verdict.TEACH;
    }

    public static boolean offered(boolean earthMasterTier, boolean learnedSeismicSense,
                                  boolean learnedMetalbending, boolean alreadyKnowsLavabending) {
        return verdict(earthMasterTier, learnedSeismicSense, learnedMetalbending, alreadyKnowsLavabending)
                == Verdict.TEACH;
    }

    /** The action-bar message of a refusal; null for {@link Verdict#TEACH}. */
    public static String refusalKey(Verdict v) {
        return switch (v) {
            case TEACH -> null;
            case NOT_MASTER -> NOT_MASTER_KEY;
            case PATH_UNFINISHED -> PATH_UNFINISHED_KEY;
            case ALREADY_KNOWN -> NOTHING_TO_TEACH_KEY;
        };
    }
}
