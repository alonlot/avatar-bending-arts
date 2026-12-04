package com.avatarbending.core.combat;

import com.avatarbending.core.Element;

/**
 * Picks the reaction of one damaging bending hit (SPEC 1.3). Pure.
 *
 * <p>Thresholds come from the damage the abilities really deal: the common light hits are 2-4
 * (streams, bolts, sparks), medium ones 5-7 (fireball, rock throw), heavy ones 8 and up (boulder,
 * lightning, combustion, earth slam). So under 5 flinches, 5 to 7.99 skids, 8 and up knocks down.
 * Air deals little damage for the push it gives (an air blast's weight is its throw, not its
 * damage), so the air bands sit one step lower: under 3 flinches, 3 to 5.99 skids, 6 and up throws.
 * An ability that knows better marks its hit heavy (the {@code heavy} flag): that always wins
 * over the damage bands. A guarding target turns a knockdown into a skid and nothing else.
 */
public final class ReactionClassifier {
    /** Damage under this is a light hit. */
    public static final float LIGHT_BELOW = 5f;
    /** Damage from this is a heavy hit. */
    public static final float HEAVY_FROM = 8f;
    public static final float AIR_LIGHT_BELOW = 3f;
    public static final float AIR_HEAVY_FROM = 6f;

    private ReactionClassifier() {}

    public static HitReaction classify(float damage, boolean heavy, boolean guarding, Element element) {
        boolean air = element == Element.AIR;
        float lightBelow = air ? AIR_LIGHT_BELOW : LIGHT_BELOW;
        float heavyFrom = air ? AIR_HEAVY_FROM : HEAVY_FROM;
        HitReaction base;
        if (heavy || damage >= heavyFrom) base = HitReaction.KNOCKDOWN;
        else if (damage >= lightBelow) base = HitReaction.SKID;
        else base = HitReaction.FLINCH;
        if (base == HitReaction.KNOCKDOWN && guarding) return HitReaction.SKID;
        return base;
    }

    /** Whether the hit is heavy enough for the screen flash. */
    public static boolean isHeavy(float damage, boolean heavy, Element element) {
        return heavy || damage >= (element == Element.AIR ? AIR_HEAVY_FROM : HEAVY_FROM);
    }
}
