package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.DustCloudRules;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.entity.earth.DustCloudConstruct;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.world.earth.DustCloudVfx;
import com.avatarbending.world.earth.DustGround;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthScheduler;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthTargets;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Earth spec ability 10, <b>Dust Cloud</b> - canon <i>dust cloud</i>. L: the bender shakes the
 * ground with four fast alternating stamps and raises a cloud of its own dust for cover
 * ({@link DustCloudConstruct}): it billows out a step ahead of the bender, hangs for
 * {@link DustCloudRules#CLOUD_LIFE} ticks (longer with a jing release) and blinds everyone in it who
 * cannot see by vibration (seismic sense) or through Si Wong goggles. Needs bendable ground underfoot.
 * R: {@link DustCloudSummonTheStorm}; shift: {@link DustCloudDustStepping}.
 *
 * <p>Animation: {@code dust_cloud_shimmy} - "a fast low shimmy, both feet stamping alternately, hands
 * shaking palm-down at hip height": a low, narrow horse; each foot is snatched up and slammed down on
 * the beats {@link #STAMP_TICKS} (the server raises a burst of dust under each stamp; the cloud
 * rolls up with the last and billows out), then the settle. Windup {@code dust_cloud_windup}.
 */
public class DustCloud extends EarthAbility {
    public static final String WINDUP_CLIP = "avatarbending:dust_cloud_windup";
    public static final String SHIMMY_CLIP = "avatarbending:dust_cloud_shimmy";
    /** The shimmy's stamp beats (ticks after the cast): 0.25 / 0.55 / 0.85 / 1.15 s. */
    public static final int[] STAMP_TICKS = {5, 11, 17, 23};
    public static final float FIRST_STAMP_SECONDS = STAMP_TICKS[0] / 20f;
    /** The cloud stands this far ahead of the bender's feet (the bender is inside it: cover). */
    static final double AHEAD = 0.75;
    /** Stamps 0-2 only kick dust at the foot; the cloud rolls up on the last one (index into {@link #STAMP_TICKS}). */
    static final int CLOUD_RISES_ON_STAMP = 3;

    public DustCloud() {
        super("dust_cloud", "dust_cloud", AbilityVariant.PRIMARY, MasteryTier.ADEPT, 10f, 60);
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        BlockState dust = earthUnderfoot(player);
        if (dust == null) {
            DustCloudVfx.settle(level, player.position(), level.getBlockState(player.blockPosition().below()), 0.5);
            EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.4f, 0.7f);
            return;
        }
        float release = EarthCastContext.release(player);
        double radius = DustCloudRules.cloudRadius(release);
        int life = EarthRules.scaledTicks(DustCloudRules.CLOUD_LIFE, release, DustCloudRules.MAX_CLOUD_LIFE);
        Vec3 fwd = EarthTargets.horizontalLook(player);
        Vec3 left = new Vec3(fwd.z, 0, -fwd.x);
        Vec3 foot = player.position().add(fwd.scale(AHEAD));
        EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.8f, 1.2f);
        for (int i = 0; i < STAMP_TICKS.length; i++) {
            final int n = i;
            Vec3 stampAt = player.position().add(left.scale(n % 2 == 0 ? -0.4 : 0.4)).add(fwd.scale(0.1));
            EarthScheduler.schedule(level, STAMP_TICKS[i], () -> {
                if (player.isRemoved()) return;
                DustCloudVfx.stamp(level, stampAt, dust, n);
                if (n == 0) DustCloudVfx.burst(level, foot, dust, radius, player.position()); // full-size look at once
                EarthSoundCues.play(level, stampAt, familyPath(), "impact", 0.8f, 0.75f + 0.08f * n);
                if (n == CLOUD_RISES_ON_STAMP) {
                    DustCloudConstruct.raise(level, EarthEntities.DUST_CLOUD.get(), player, id(), foot, dust, radius, life);
                    DustCloudVfx.billow(level, foot, dust, radius);
                    EarthSoundCues.play(level, foot, familyPath(), "release", 1.0f, 0.8f);
                }
            });
        }
    }

    /** The earth the dust is shaken from ({@link DustGround#near}), or null. */
    @Nullable
    static BlockState earthUnderfoot(ServerPlayer player) {
        return DustGround.near(player);
    }
}
