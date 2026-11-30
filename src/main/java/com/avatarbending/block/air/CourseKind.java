package com.avatarbending.block.air;

import com.avatarbending.core.air.temple.TrialKind;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/** The trial kinds that are run as a course between mats (block-state property values). */
public enum CourseKind implements StringRepresentable {
    GATES(TrialKind.GATES),
    OBSTACLE(TrialKind.OBSTACLE_COURSE),
    RACETRACK(TrialKind.RACETRACK),
    POLE_FIELD(TrialKind.POLE_FIELD),
    GLIDE(TrialKind.WIND_HALLWAY_GLIDE);

    private final TrialKind trial;

    CourseKind(TrialKind trial) { this.trial = trial; }

    public TrialKind trial() { return trial; }

    @Override
    public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
}
