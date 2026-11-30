package com.avatarbending.core.earth;

import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;

/**
 * Ruling P-6: every MASTER earthbender who has not learned metalbending is "latent" — the
 * meteorite bracelet trembles for them and the coin lesson accepts them. No 1-in-100 roll.
 */
public final class MetalbendingEligibility {
    public static final String METALBENDING_ID = "avatarbending:metalbending";

    private MetalbendingEligibility() {}

    public static boolean latent(Element element, MasteryTier tier, boolean knowsMetalbending) {
        return element == Element.EARTH && tier == MasteryTier.MASTER && !knowsMetalbending;
    }
}
