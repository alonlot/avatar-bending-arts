package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthScheduler;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthStatuses;
import com.avatarbending.world.earth.Metal;
import com.avatarbending.world.earth.MetalArmorBehaviour;
import com.avatarbending.world.earth.MetalbendingVfx;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Metalbending's shift variant - canon <i>metal armor</i> from carried ingots or plates; with a
 * cable spool held, <i>line skating</i> along wires and roof edges instead (the bender rides the
 * line while the {@code LINE_SKATING} status lasts; the client holds the skating pose).
 *
 * <p>Animation (P-3): {@code metalbending_metal_armor} - the squeeze, then both hands swept down the
 * body at {@link #STRIKE_SECONDS} as the plates close. Line skating is upright, knees bent, one arm
 * extended along the cable ({@code metalbending_line_skating}).
 */
public class MetalbendingMetalArmor extends EarthAbility {
    public static final String CLIP = "avatarbending:metalbending_metal_armor";
    /** The squeeze before the plates close / the cable takes the weight. */
    public static final int SQUEEZE_TICKS = 12;
    public static final float STRIKE_SECONDS = SQUEEZE_TICKS / 20f;

    public MetalbendingMetalArmor() {
        super("metalbending_metal_armor", "metalbending", AbilityVariant.SHIFT, MasteryTier.MASTER, 16f, 200);
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float release = EarthCastContext.release(player);
        boolean skate = Metal.holdsSpool(player);
        if (!skate && MetalArmorBehaviour.carriedPoints(player) <= 0) {
            if (player.connection != null) {
                player.displayClientMessage(Component.translatable("message.avatarbending.earth.no_metal"), true);
            }
            return;
        }
        MetalbendingVfx.squeeze(player, 0, 0f);
        EarthSoundCues.hero(level, player.position(), "metal_groan_ping", 0.8f, 1.1f);
        for (int t = 1; t < SQUEEZE_TICKS; t++) {
            final int tick = t;
            EarthScheduler.schedule(level, t, () -> {
                if (player.isAlive()) MetalbendingVfx.squeeze(player, tick, tick / (float) SQUEEZE_TICKS);
            });
        }
        EarthScheduler.schedule(level, SQUEEZE_TICKS, () -> {
            if (!player.isAlive()) return;
            if (skate && Metal.holdsSpool(player)) {
                EarthStatuses.apply(player, EarthStatus.LINE_SKATING, EarthRules.scaledTicks(600, release, 1600), 1f);
                EarthSoundCues.play(level, player.position(), familyPath(), "cable_zip", 0.8f, 1.2f);
                return;
            }
            int points = MetalArmorBehaviour.carriedPoints(player);
            if (points <= 0) return;
            EarthStatuses.apply(player, EarthStatus.METAL_ARMOR, EarthRules.scaledTicks(1200, release, 2400), points);
            EarthSoundCues.play(level, player.position(), familyPath(), "release", 0.8f, 0.9f);
        });
    }
}
