package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;

/**
 * The R (MODIFIER) variant of {@link FireballBarrage}. Canon: "cloud of flame darts" / "scattering
 * darts that start fires" (Fire spec, ability 3; the plan's "R modifier: scattering darts that start
 * fires - same volley, more bolts, each one ignites on landing"). Its family is
 * {@code avatarbending:fireball_barrage}, so learning the root teaches it, the equip list and wheel
 * show only the root, and the cooldown and tier check are per variant id; chosen by holding the
 * modifier key on release (ruling R-INPUT).
 *
 * <p>{@link FireballBarrageCurve#SCATTER}: three jabs, 4 ticks apart, each throwing a fan of three
 * darts across 36 degrees (nine darts in all, the plan's 9 bolts); a dart is lighter than the
 * primary's (1.5 damage, shorter range) but burns a struck creature for 2 seconds and, landing on a
 * block, ignites it (one block per dart, through {@code FireWorldEdit}: vetoable, hit-face seeded,
 * no block entities, no drops, so at most nine fires per cast; the plan's per-bolt cap of 3 could
 * never be reached with a 1-block ignite radius). Ignition of a creature happens only when the hit
 * landed. Built on {@link com.avatarbending.entity.fire.FireDartConstruct} like the primary.
 *
 * <p><b>Animation.</b> The cast emits a muzzle flare stamped with THIS id, so it plays
 * {@code fireball_barrage_scatter_release}: three two-handed flinging throws (arms swept forward
 * and out, a spray rather than a jab). No image reference exists (pose doc section 5.2 rows 3, 4);
 * see {@link FireballBarrage}.
 */
public class FireballBarrageScatter implements ServerAbility {

    public static final String ID = "avatarbending:fireball_barrage_scatter";

    @Override public String id() { return ID; }
    @Override public String family() { return FireballBarrage.ID; }
    @Override public AbilityVariant variant() { return AbilityVariant.MODIFIER; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.NOVICE; }
    @Override public float chiCost() { return 11f; }
    @Override public int cooldownTicks() { return FireTimings.cooldown(id()); }

    @Override
    public void execute(AbilityContext ctx) {
        FireballBarrage.cast(ctx, FireballBarrageCurve.SCATTER, 20f);
    }
}
