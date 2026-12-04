package com.avatarbending.core.combat.clash;

/**
 * What kind of mass a bending construct is when it meets another (fight-feel SPEC 1.5): a travelling
 * SHOT, a held STREAM, a standing WALL, a SHIELD (a disc, dome or sphere the bender holds up) or a SPIN
 * (a rotating defence such as a whirlwind).
 */
public enum ClashShape {
    SHOT, STREAM, WALL, SHIELD, SPIN;

    /** WALL, SHIELD and SPIN stand in the way instead of travelling: they stop a shot. */
    public boolean isDefence() { return this == WALL || this == SHIELD || this == SPIN; }
}
