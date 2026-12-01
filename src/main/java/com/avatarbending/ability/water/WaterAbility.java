package com.avatarbending.ability.water;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.Element;
import net.minecraft.server.level.ServerPlayer;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.WaterAbilityIds;
import com.avatarbending.core.water.WaterPhase;

/**
 * Base of every waterbending ability. One public class per family; its L / R / shift variants
 * are separate registered INSTANCES with their own ids (ruling R-D10 - it satisfies 1D's R-A,
 * whose point was that every registered type be a referenceable public class), each declaring
 * {@link #family()} = the root id and {@link #variant()} (1D R-INPUT). Tier comes from the family
 * row of the contract table ({@link WaterAbilityIds}); variants share it.
 *
 * <p>{@link #execute} runs on the server only (AbilityCaster). It computes {@link WaterCast.Power}
 * once, notifies a WaterBendingTarget the caster is aiming at (Plan C's canal lock, R-D12), then
 * delegates to {@link #run}.
 */
public abstract class WaterAbility implements ServerAbility {
    /**
     * @param castPhase the state of water this variant bends - what a WaterBendingTarget is told
     */
    public record Spec(String name, AbilityVariant variant, float chiCost, int cooldownTicks, WaterPhase castPhase) {}

    private final Spec spec;
    private final WaterAbilityIds.Family family;

    protected WaterAbility(Spec spec) {
        this.spec = spec;
        this.family = WaterAbilityIds.familyOf(spec.name());
        String expected = switch (spec.variant()) {
            case PRIMARY -> family.root();
            case MODIFIER -> family.modifier();
            case SHIFT -> family.shift();
        };
        if (!spec.name().equals(expected)) {
            throw new IllegalArgumentException(spec.name() + " is not the " + spec.variant()
                    + " variant of " + family.root() + " (expected " + expected + ")");
        }
    }

    public Spec spec() { return spec; }
    public String name() { return spec.name(); }
    public String familyName() { return family.root(); }
    public boolean offensive() { return WaterAbilityIds.isOffensive(spec.name()); }

    @Override public String id() { return WaterAbilityIds.id(spec.name()); }
    @Override public String family() { return WaterAbilityIds.id(family.root()); }
    @Override public AbilityVariant variant() { return spec.variant(); }
    @Override public Element element() { return Element.WATER; }
    @Override public MasteryTier requiredTier() { return family.tier(); }
    @Override public float chiCost() { return spec.chiCost(); }
    @Override public int cooldownTicks() { return spec.cooldownTicks(); }

    /**
     * Water reads the held charge ({@link #held}, {@link WaterCast#power}): without this the caster
     * zeroes every water cast's charge (master's R-CHARGE rule) and "hold L" could never fire. A
     * family whose every variant ignores the charge may override this back to false.
     */
    @Override public boolean usesCharge() { return true; }

    @Override
    public final void execute(AbilityContext ctx) {
        WaterCast.Power power = WaterCast.power(ctx, this);
        WaterWorldEdit.notifyTargetInSight(ctx.player(), spec.castPhase());
        run(ctx, power);
    }

    /**
     * What to run when this cast's queued strike is dropped ({@link WaterStrikes}): gives back the
     * chi this cast just cost (as the caster took it, gate multiplier included; nothing in creative or the Avatar
     * State, which paid none) and clears this ability's cooldown. Call it from {@link #run}, on the
     * tick the caster charged the cast.
     */
    protected final Runnable refundOnDrop(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        boolean free = player.getAbilities().instabuild || ctx.state().avatar().inAvatarState();
        float cost = free ? 0f : ctx.state().chi().lastSpent(); // exactly what the caster just took
        return () -> {
            ctx.state().chi().refund(cost);
            ctx.state().cooldowns().set(id(), 0);
            if (player.connection != null && !player.isRemoved()) BenderCapability.sync(player);
        };
    }

    protected abstract void run(AbilityContext ctx, WaterCast.Power power);

    /** Spec "hold L": a charge at or above {@link WaterCast#HOLD_THRESHOLD}. */
    protected static boolean held(AbilityContext ctx) { return ctx.charge() >= WaterCast.HOLD_THRESHOLD; }

    /**
     * The cast's effective charge, 0 (tap) to 1 (full hold), for water families that scale with it
     * (Stream's draw count). The one place water reads {@code AbilityContext.charge()} besides
     * {@link #held}, so 1D's ChargeReaderGuardTest keeps pinning this base class only.
     */
    protected static float charge(AbilityContext ctx) { return ctx.charge(); }
}
