package com.avatarbending.ability.water;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.BloodbendingRules;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.BloodHoldConstruct;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.entity.water.WaterConstructs;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.WaterEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.List;

/**
 * #16 Bloodbending (Master; D3 - learnable only from Hama's scroll, spec 2.3, P-7). Canon:
 * <i>bloodbending</i>; <i>body fluid manipulation</i>. "Deemed to be a dark art", invented by
 * Hama in a Fire Nation prison, outlawed after the war. <b>Full moon only</b> and switched off
 * entirely by the server flag {@code bloodbending.enabled} - both enforced in
 * {@code WaterCastRules} before any of this runs.
 * <ul>
 *   <li>L: seize one target - it is lifted, held and dragged where the bender looks (3 to 6 s by
 *       the hold), arms bound.</li>
 *   <li>R: the marionette pull - the victim is walked along the bender's gaze in stiff steps and, if
 *       it is a mob, forced to strike whoever stands next to it.</li>
 *   <li>No shift variant (the sneak chord falls back to L).</li>
 * </ul>
 * A MASTER-tier waterbending player resists: the grip breaks after
 * {@link BloodbendingRules#RESIST_WINDOW_TICKS}. One grip per bender: a new seize lets go of the
 * last body. Not included: bending severing, psychic bloodbending (Yakone-line abilities).
 * Animation reference: rigid and abrupt, a puppeteer's claws - fingers tensed and twitching,
 * elbows jerking upward in short arcs, the body leaning back against the weight (clips
 * {@code water_bloodbending_*}). Hama in the woods; Tarrlok in City Hall.
 */
public final class Bloodbending extends WaterAbility {
    public static final Spec SEIZE = new Spec("bloodbending", AbilityVariant.PRIMARY, 24f, 180, WaterPhase.LIQUID);
    public static final Spec MARIONETTE = new Spec("bloodbending_marionette", AbilityVariant.MODIFIER, 26f, 190, WaterPhase.LIQUID);
    public static final double REACH = 12;

    public Bloodbending(Spec spec) { super(spec); }

    public static List<WaterAbility> variants() {
        return List.of(new Bloodbending(SEIZE), new Bloodbending(MARIONETTE));
    }

    /** How long this bender can hold {@code target} at this charge (spec 2.3 resistance). */
    public static int holdTicksFor(LivingEntity target, float charge) {
        boolean resists = false;
        if (target instanceof Player player) {
            resists = BenderData.of(player).resolve().map(d -> BloodbendingRules.resists(true,
                    d.state().getElement() == Element.WATER, d.state().getTier() == MasteryTier.MASTER)).orElse(false);
        }
        return BloodbendingRules.holdTicks(charge, resists);
    }

    @Override
    protected void run(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        WaterSoundCues.playFamily(level, player.position(), "bloodbending", "windup", 0.9f);
        LivingEntity target = Targeting.raycastEntity(player, REACH);
        if (target == null) return;
        for (BloodHoldConstruct old : WaterConstructs.ownedBy(player, BloodHoldConstruct.class)) old.discard();
        int ticks = holdTicksFor(target, ctx.charge());
        BloodHoldConstruct hold = WaterConstruct.spawnFor(level, WaterEntities.BLOOD_HOLD.get(), player,
                ctx.abilityId(), target.position(), ticks, WaterPhase.LIQUID, 0.5f);
        hold.setup(variant() == AbilityVariant.MODIFIER ? BloodHoldConstruct.Kind.MARIONETTE
                : BloodHoldConstruct.Kind.HOLD, target);
        ArmBinding.bind(target, 5); // the grip re-binds every tick while it lasts
        WaterSoundCues.playFamily(level, target.position(), "bloodbending", "release", 1f);
        WaterSoundCues.play(level, target.position(), WaterSoundCues.Cue.BLOODBENDING, 1f);
        ctx.vfx().play(BloodbendingVfx.seize(target));
    }
}
