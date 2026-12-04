package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.core.earth.SandSailRules;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthStatuses;
import com.avatarbending.world.earth.SandSailingBehaviour;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Sand Spout's shift variant - <b>sand sailing</b> (Si Wong sandbenders driving their sand-sailers
 * across the dunes with a plume of sand thrown out behind). Standing on sand or red sand, the bender
 * is carried along the horizontal look at 8 blocks a second (ramping up over half a second),
 * steering with the look, a thick plume streaming out behind. It ends on a sneak, a new cast, when
 * the bender leaves sand (after a short coast), runs out of chi or after {@link SandSailRules#BASE_DURATION}
 * ticks. Sand only: anywhere else it fizzles.
 *
 * <p>Animation ({@code sand_spout_sail}): a low wide stance leaning into the run, both arms
 * thrust back and down behind the body, pushing the plume; while the status lasts the client holds
 * {@code sand_spout_sail_loop}.
 */
public class SandSpoutSail extends EarthAbility {
    public static final String CLIP = "avatarbending:sand_spout_sail";
    public static final String LOOP_CLIP = "avatarbending:sand_spout_sail_loop";
    /** Seconds into the cast clip where both arms thrust back and the plume leaves. */
    public static final float STRIKE_SECONDS = 0.3f;

    public SandSpoutSail() {
        super("sand_spout_sail", "sand_spout", AbilityVariant.SHIFT, MasteryTier.ADEPT, 12f, 40);
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        if (EarthStatuses.has(player, EarthStatus.SAND_SAILING)) {
            // a second cast furls the sail and gives the chi back
            EarthStatuses.clear(player, EarthStatus.SAND_SAILING);
            ctx.state().chi().refund(chiCost());
            return;
        }
        BlockState sand = SandSailingBehaviour.sandUnder(player);
        if (sand == null || player.isPassenger()) {
            SandSpoutVfx.fizzle(level, player.position(), EarthFists.groundState(player));
            EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.4f, 0.6f);
            return;
        }
        EarthStatuses.apply(player, EarthStatus.SAND_SAILING, SandSailRules.duration(EarthCastContext.release(player)), 1f);
        SandSpoutVfx.erupt(level, player.position(), sand);
        EarthSoundCues.play(level, player.position(), familyPath(), "release", 0.9f, 1.1f);
        EarthSoundCues.hero(level, player.position(), "sand_hiss", 0.9f, 1.0f);
    }
}
