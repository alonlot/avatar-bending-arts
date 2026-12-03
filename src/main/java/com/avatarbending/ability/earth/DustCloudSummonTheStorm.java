package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.world.earth.DustCloudVfx;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthStatuses;
import com.avatarbending.world.earth.SummonTheStormBehaviour;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Dust Cloud's R modifier - canon <i>summon the storm</i>: grit torn from the ground swirls round
 * the bender and abrades anyone who closes in (the timed status {@link EarthStatus#SUMMON_THE_STORM},
 * behaviour {@link SummonTheStormBehaviour}). Lasts {@link #DURATION} ticks (longer with a jing
 * release, which also abrades harder). Needs bendable ground underfoot.
 *
 * <p>Animation {@code dust_cloud_storm}: rooted horse stance, both arms circling low in front, half a
 * turn apart, winding the grit up, then flung wide as the storm takes hold.
 */
public class DustCloudSummonTheStorm extends EarthAbility {
    public static final String CLIP = "avatarbending:dust_cloud_storm";
    static final int DURATION = 200;
    static final int MAX_DURATION = 600;

    public DustCloudSummonTheStorm() {
        super("dust_cloud_summon_the_storm", "dust_cloud", AbilityVariant.MODIFIER, MasteryTier.ADEPT, 14f, 200);
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        BlockState grit = DustCloud.earthUnderfoot(player);
        if (grit == null) {
            EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.4f, 0.7f);
            return;
        }
        float release = EarthCastContext.release(player);
        EarthStatuses.apply(player, EarthStatus.SUMMON_THE_STORM, EarthRules.scaledTicks(DURATION, release, MAX_DURATION),
                EarthRules.clampRelease(release));
        DustCloudVfx.stormRise(level, player.position(), grit, com.avatarbending.world.earth.SummonTheStormBehaviour.radius(grit));
        EarthSoundCues.hero(level, player.position(), "sand_hiss", 1.0f, 0.85f);
        EarthSoundCues.play(level, player.position(), familyPath(), "release", 0.8f, 1.1f);
    }
}
