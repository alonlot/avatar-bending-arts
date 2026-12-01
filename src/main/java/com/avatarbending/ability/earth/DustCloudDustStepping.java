package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.world.earth.DustSteppingBehaviour;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthStatuses;
import com.avatarbending.world.earth.EarthTargets;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * Dust Cloud's shift variant - canon <i>dust-stepping</i> (the Flying Opera Company, later taught to
 * Avatar Kyoshi): thin pillars raised underfoot, so the bender appears to walk on air (the timed
 * status {@link EarthStatus#DUST_STEPPING}, behaviour {@link DustSteppingBehaviour}). The cast climbs
 * four unhurried strides up into the air along the look, a pillar shooting up under each planted
 * foot; then the bender walks on air for {@link #DURATION} ticks (sneak to sink). Needs bendable
 * ground below (within {@link DustSteppingBehaviour#REACH}; a re-cast in the air climbs again).
 * Rock shoes and magnetization end: earth holds the bender one way at a time.
 *
 * <p>Animation (the spec's declared upright exception: "the elegant one: upright, chin level, an
 * unhurried walking cadence with each foot landing on nothing, arms floating at the sides"):
 * {@code dust_cloud_step_windup}, then {@code dust_cloud_dust_stepping} (the four climbing strides,
 * a foot planted on each half second, in step with the pillars); while the status lasts the client
 * loops {@code dust_cloud_step_walk} when walking and {@code dust_cloud_step_float} when standing on
 * air ({@code client.earth.ClientDustStepping}).
 */
public class DustCloudDustStepping extends EarthAbility {
    public static final String WINDUP_CLIP = "avatarbending:dust_cloud_step_windup";
    public static final String CLIP = "avatarbending:dust_cloud_dust_stepping";
    public static final String WALK_CLIP = "avatarbending:dust_cloud_step_walk";
    public static final String FLOAT_CLIP = "avatarbending:dust_cloud_step_float";
    /** Sustained poses the client plays while dust-stepping (not part of a cast binding). */
    public static final List<String> POSE_CLIPS = List.of(WALK_CLIP, FLOAT_CLIP);
    static final int DURATION = 160;
    static final int MAX_DURATION = 480;

    public DustCloudDustStepping() {
        super("dust_cloud_dust_stepping", "dust_cloud", AbilityVariant.SHIFT, MasteryTier.ADEPT, 12f, 200);
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        net.minecraft.core.BlockPos ground = DustSteppingBehaviour.groundBelow(player);
        if (ground == null || !EarthTargets.bendableAt(player.level(), ground)) {
            EarthSoundCues.play(player.serverLevel(), player.position(), familyPath(), "windup", 0.4f, 0.7f);
            return;
        }
        EarthStatuses.clear(player, EarthStatus.ROCK_SHOES);
        EarthStatuses.clear(player, EarthStatus.MAGNETIZATION);
        EarthStatuses.apply(player, EarthStatus.DUST_STEPPING,
                EarthRules.scaledTicks(DURATION, EarthCastContext.release(player), MAX_DURATION), 1f);
        DustSteppingBehaviour.climb(player, EarthTargets.horizontalLook(player));
        EarthSoundCues.play(player.serverLevel(), player.position(), familyPath(), "windup", 0.6f, 1.4f);
    }
}
