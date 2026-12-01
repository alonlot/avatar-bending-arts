package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthStatuses;
import com.avatarbending.world.earth.MagnetizationBehaviour;
import net.minecraft.server.level.ServerPlayer;

/**
 * Rock Gloves' shift variant - canon <i>magnetization</i>: "scale stone hands-free, including
 * upside down" (the timed status: {@link MagnetizationBehaviour}). The Dai Li's verticality: walk
 * up a sheer wall by looking up, stand on a ceiling upside down and walk along it.
 *
 * <p>Animation (Dai Li): {@code rock_gloves_magnetization} - stillness: the palms press flat
 * toward the ground at the sides, the head lifts to the wall. While held the client plays
 * {@code rock_gloves_wall_walk} (the body level out from the wall, walking up it) and
 * {@code rock_gloves_ceiling_walk} (upside down, spine straight).
 */
public class RockGlovesMagnetization extends EarthAbility {
    public static final String CLIP = "avatarbending:rock_gloves_magnetization";
    static final int DURATION = 600;
    static final int MAX_DURATION = 1600;

    public RockGlovesMagnetization() {
        super("rock_gloves_magnetization", "rock_gloves", AbilityVariant.SHIFT, MasteryTier.ADEPT, 14f, 190);
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        EarthStatuses.clear(player, EarthStatus.ROCK_SHOES);
        EarthStatuses.clear(player, EarthStatus.DUST_STEPPING);
        EarthStatuses.apply(player, EarthStatus.MAGNETIZATION,
                EarthRules.scaledTicks(DURATION, EarthCastContext.release(player), MAX_DURATION), 1f);
        EarthSoundCues.play(player.serverLevel(), player.position(), familyPath(), "windup", 0.8f, 0.9f);
    }
}
