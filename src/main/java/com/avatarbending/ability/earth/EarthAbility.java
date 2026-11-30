package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.world.earth.EarthCastBus;
import com.avatarbending.world.earth.EarthCastContext;
import net.minecraft.server.level.ServerPlayer;

/**
 * Common definition for every earth ability and variant (ruling R-INPUT families): a variant
 * names its family root; learning a scroll teaches the root; the server checks the variant's own
 * tier. Each concrete class is a public top-level class (ruling R-A).
 *
 * <p>{@link #execute} is final: it runs the technique ({@link #perform}) and then, even if the
 * technique threw, closes the per-cast {@link EarthCastContext} the earth cast gate opened and
 * fires {@link EarthCastBus} ("a successful earth cast happened": 3A's neutral-jing interrupt).
 */
public abstract class EarthAbility implements ServerAbility {
    public static final String NS = "avatarbending:";

    private final String path;
    private final String familyPath;
    private final AbilityVariant variant;
    private final MasteryTier tier;
    private final float chi;
    private final int cooldown;

    protected EarthAbility(String path, String familyPath, AbilityVariant variant, MasteryTier tier,
                           float chi, int cooldown) {
        this.path = path;
        this.familyPath = familyPath;
        this.variant = variant;
        this.tier = tier;
        this.chi = chi;
        this.cooldown = cooldown;
    }

    @Override public final String id() { return NS + path; }
    @Override public final String family() { return NS + familyPath; }
    @Override public final AbilityVariant variant() { return variant; }
    @Override public final Element element() { return Element.EARTH; }
    @Override public final MasteryTier requiredTier() { return tier; }
    @Override public final float chiCost() { return chi; }
    @Override public final int cooldownTicks() { return cooldown; }

    /** The family path used for sound names ({@code earth.<family>.<cue>}). */
    public final String familyPath() { return familyPath; }

    @Override
    public final void execute(AbilityContext ctx) {
        try {
            perform(ctx);
        } finally {
            EarthCastContext.end(ctx.player());
            EarthCastBus.fire(ctx.player(), id());
        }
    }

    /** The technique itself. */
    protected abstract void perform(AbilityContext ctx);

    /**
     * The shared earth charge-feedback hook: called once per server tick while {@code player}
     * holds this ability's key ({@link EarthChargeTicker} reads the charge start the server
     * stamped), with the ticks held so far (1 on the first tick after the begin). Server-side
     * feedback only: nothing may be spent here (chi, cooldown and jing belong to the cast at the
     * release). Default: nothing.
     */
    protected void chargingTick(ServerPlayer player, int ticksHeld) {}
}
