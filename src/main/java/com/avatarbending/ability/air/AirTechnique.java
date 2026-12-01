package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.bending.AirCastGate;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.primitive.AnimationBinding;
import net.minecraft.server.level.ServerPlayer;

import java.util.Objects;
import java.util.function.BooleanSupplier;

/**
 * Every air ability id is one of these (ruling R4B-TECHNIQUE): its definition is its
 * {@link AirTuning} row, its behaviour a {@link Body} in the family class. Runs only on the server,
 * from {@code AbilityCaster.cast}, which has already validated the cast, passed the AIR cast gate,
 * spent chi and (outside creative) set the base cooldown.
 *
 * <p>Order in {@link #execute}: an offensive row ends the "passive" reed state (4A AirCombat); the
 * cooldown is re-set to the base stretched by the attachment band (R-SPIRIT, ruling
 * R4B-SPIRIT-WIRING) unless the caster is in creative (drift E5: creative = no cooldown); a charged
 * cast may misfire - chi and cooldown stay spent, because "weakened and unreliable" is the canon
 * target, not a refund.
 *
 * <p>{@link #usesCharge()} is the row's {@code charged} column (drift E1): the engine zeroes the
 * charge of any ability that does not declare it.
 *
 * <p>Strike (ruling R-AIR-STRIKE): {@link #strikeSeconds()} is the release clip's strike keyframe;
 * {@code AirAbilities.add} registers it with the clips, so the client lands the cast VFX on it.
 */
public final class AirTechnique implements ServerAbility {
    @FunctionalInterface
    public interface Body { void run(AirCast cast); }

    /** GameTest seam: every roll during {@link #withFixedRoll} returns this. Server thread only. */
    private static Float fixedRoll;

    private final AirTuning.Entry entry;
    private final Body body;

    public AirTechnique(AirTuning.Entry entry, Body body) {
        this.entry = Objects.requireNonNull(entry, "entry");
        this.body = Objects.requireNonNull(body, "body");
    }

    public AirTuning.Entry entry() { return entry; }

    @Override public String id() { return entry.id(); }
    @Override public Element element() { return Element.AIR; }
    @Override public MasteryTier requiredTier() { return entry.tier(); }
    @Override public float chiCost() { return entry.chi(); }
    @Override public int cooldownTicks() { return entry.cooldown(); }
    @Override public String family() { return entry.family(); }
    @Override public AbilityVariant variant() { return entry.variant(); }
    @Override public boolean usesCharge() { return entry.charged(); }

    /** True when casting this counts as attacking (4A AirCombat "passive"). */
    public boolean offensive() { return AirTuning.offensive(id()); }

    /** Seconds into the release clip at which the blow lands (R-AIR-STRIKE). */
    public float strikeSeconds() { return AirClips.strikeSeconds(AirClips.of(id()).release()); }

    /** {@link #strikeSeconds()} in whole server ticks, rounded as {@link AnimationBinding#strikeTicks} does. */
    public int strikeTicks() { return Math.round(strikeSeconds() * AnimationBinding.TICKS_PER_SECOND); }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        if (offensive()) AirLinks.markAttacked(player);
        float attachment = AirLinks.attachment(player);
        if (!player.getAbilities().instabuild) {
            ctx.state().cooldowns().set(id(), cooldownFor(ctx.state().avatar().inAvatarState(), cooldownTicks(), attachment, roll(player)));
        }
        AirCast cast = new AirCast(ctx, entry, strikeTicks());
        if (AirCastGate.misfires(attachment, ctx.charge(), roll(player))) {
            cast.misfire();
            return;
        }
        body.run(cast);
    }

    /**
     * The cooldown the cast re-sets (review M5): in the Avatar State the engine already runs
     * cooldowns at a quarter, and the re-set keeps that quarter (stretched by the band) rather than
     * overwriting it with the full base.
     */
    public static int cooldownFor(boolean avatarState, int base, float attachment, float roll) {
        int effective = avatarState ? Math.max(1, base / 4) : base;
        return AirCastGate.cooldownTicks(effective, attachment, roll);
    }

    private static float roll(ServerPlayer player) {
        Float fixed = fixedRoll;
        return fixed != null ? fixed : player.getRandom().nextFloat();
    }

    /** Runs {@code action} with every spiritual-awareness roll fixed (GameTests); restored in finally. */
    public static boolean withFixedRoll(float roll, BooleanSupplier action) {
        Float previous = fixedRoll;
        fixedRoll = roll;
        try {
            return action.getAsBoolean();
        } finally {
            fixedRoll = previous;
        }
    }
}
