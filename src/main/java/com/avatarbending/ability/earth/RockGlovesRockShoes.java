package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthStatuses;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.world.earth.RockShoesBehaviour;
import net.minecraft.server.level.ServerPlayer;

/**
 * Rock Gloves' R modifier - canon <i>rock shoes</i> / <i>rock hanging</i>: "slide fast along the
 * ground, cling to sheer walls, hang from ceilings" (the timed status: {@link RockShoesBehaviour}).
 * The cast puts the shoes on and kicks off a fast slide along the look; a wall met on the slide is
 * run up and clung to. Under a ceiling the cast springs up to hang from it instead.
 *
 * <p>Animation (Dai Li, not Hung Gar): {@code rock_gloves_rock_shoes} - upright, a small settle as
 * the stone closes over the feet, then the glide: feet together, weight forward, arms at the sides,
 * head level. Wall and ceiling work is performed hanging with the spine straight and the head level
 * ({@code rock_gloves_wall_hang}, {@code rock_gloves_ceiling_hang}, played while held) - the
 * stillness is the intimidation.
 */
public class RockGlovesRockShoes extends EarthAbility {
    public static final String CLIP = "avatarbending:rock_gloves_rock_shoes";
    static final int DURATION = 400;
    static final int MAX_DURATION = 1200;

    public RockGlovesRockShoes() {
        super("rock_gloves_rock_shoes", "rock_gloves", AbilityVariant.MODIFIER, MasteryTier.ADEPT, 10f, 180);
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        EarthStatuses.clear(player, EarthStatus.MAGNETIZATION);
        EarthStatuses.clear(player, EarthStatus.DUST_STEPPING);
        EarthStatuses.apply(player, EarthStatus.ROCK_SHOES,
                EarthRules.scaledTicks(DURATION, EarthCastContext.release(player), MAX_DURATION), 1f);
        if (RockShoesBehaviour.ceilingAbove(player)) {
            RockShoesBehaviour.spring(player);
        } else {
            RockShoesBehaviour.slide(player, EarthTargets.horizontalLook(player));
        }
        EarthSoundCues.play(player.serverLevel(), player.position(), familyPath(), "loop", 0.8f, 1.3f);
    }
}
