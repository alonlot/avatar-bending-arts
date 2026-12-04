package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.CombustionRules;

/** The quick weak shot of Combustion (MODIFIER): a short windup, radius 1.5, less damage, a short cooldown. */
public class CombustionSpark implements ServerAbility {
    public static final String ID = CombustionRules.SPARK;

    @Override public String id() { return ID; }
    @Override public String family() { return CombustionRules.FAMILY; }
    @Override public AbilityVariant variant() { return AbilityVariant.MODIFIER; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.MASTER; }
    @Override public float chiCost() { return CombustionRules.SPARK_CHI_COST; }
    @Override public int cooldownTicks() { return CombustionRules.SPARK_COOLDOWN_TICKS; }
    /** The spark needs its short windup, measured on the family's hold. */
    @Override public boolean usesCharge() { return true; }

    @Override
    public void execute(AbilityContext ctx) {
        Combustion.fire(ctx, true);
    }
}
