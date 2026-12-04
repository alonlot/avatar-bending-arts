package com.avatarbending.core.combat.clash;

import com.avatarbending.core.Element;

/**
 * One side of a clash: the element, a strength (the mass of the construct, about 1 for a light shot, 2-3 for
 * a charged or heavy one, 4 and more for a wall or shield), its shape class and look-driven flags.
 *
 * @param blueFire the fire is blue (a master's fire); blue meeting orange gives the white flash
 * @param ice      the water is frozen: fire meeting it makes a steam cloud instead of a puff
 * @param master   the body belongs to a master: a master's water defence can catch incoming water
 */
public record ClashBody(Element element, double strength, ClashShape shape, boolean blueFire, boolean ice,
                        boolean master) {
    public ClashBody {
        if (element == null) throw new IllegalArgumentException("element");
        if (shape == null) throw new IllegalArgumentException("shape");
        if (!(strength > 0.0) || Double.isInfinite(strength)) {
            throw new IllegalArgumentException("strength must be finite and > 0: " + strength);
        }
    }

    public ClashBody(Element element, double strength, ClashShape shape, boolean blueFire, boolean ice) {
        this(element, strength, shape, blueFire, ice, false);
    }

    public ClashBody(Element element, double strength, ClashShape shape) {
        this(element, strength, shape, false, false, false);
    }

    public ClashBody withStrength(double v) { return new ClashBody(element, v, shape, blueFire, ice, master); }

    public ClashBody withMaster(boolean v) { return new ClashBody(element, strength, shape, blueFire, ice, v); }
}
