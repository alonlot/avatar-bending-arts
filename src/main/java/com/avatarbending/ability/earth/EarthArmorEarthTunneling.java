package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthStatuses;
import com.avatarbending.world.earth.EarthTunnelingBehaviour;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Earth Armor's R modifier - canon <i>earth tunneling</i>: swim through the ground, out of sight;
 * the tunnel stays dug (spec 2.1). Behaviour: {@link EarthTunnelingBehaviour} (a cast from open
 * ground dives into the floor; look up to surface; sneak to stop).
 *
 * <p>Animation (earth spec #15): {@code earth_armor_dive_windup}, then {@code earth_armor_tunneling}
 * - a diving breaststroke into the floor; while the status lasts the client loops
 * {@code earth_armor_tunnel_swim} (ClientEarthStatuses).
 */
public class EarthArmorEarthTunneling extends EarthAbility {
    public static final String WINDUP_CLIP = "avatarbending:earth_armor_dive_windup";
    public static final String CLIP = "avatarbending:earth_armor_tunneling";
    public static final String SWIM_CLIP = "avatarbending:earth_armor_tunnel_swim";
    static final int TICKS = 200;

    public EarthArmorEarthTunneling() {
        super("earth_armor_earth_tunneling", "earth_armor", AbilityVariant.MODIFIER, MasteryTier.MASTER, 12f, 200);
    }

    public static final String NO_EARTH_KEY = "message.avatarbending.earth.tunnel_no_earth";

    /** Nothing solid to swim through: refused before chi or cooldown is spent. */
    @Override
    public String precondition(ServerPlayer player) {
        return EarthTunnelingBehaviour.hasEarthToSwim(player) ? null : NO_EARTH_KEY;
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        String refusal = precondition(player);
        if (refusal != null) {
            if (player.connection != null) player.displayClientMessage(Component.translatable(refusal), true);
            return;
        }
        EarthStatuses.clear(player, EarthStatus.ROCK_SHOES);
        EarthStatuses.clear(player, EarthStatus.MAGNETIZATION);
        EarthStatuses.apply(player, EarthStatus.EARTH_TUNNELING, TICKS, EarthCastContext.release(player));
        EarthSoundCues.hero(player.serverLevel(), player.position(), "earth_grind_loop", 0.7f, 1.0f);
    }
}
