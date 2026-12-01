package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.core.earth.SeismicFidelity;
import com.avatarbending.core.earth.SeismicMarker;
import com.avatarbending.core.earth.SeismicOverlayStyle;
import com.avatarbending.world.earth.EarthChiSampler;
import com.avatarbending.world.earth.EarthScheduler;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthStatuses;
import com.avatarbending.world.earth.SeismicSense;
import com.avatarbending.world.earth.SeismicSenseVfx;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/**
 * Seismic Sense's shift variant - probe downward for <b>subterranean cavities</b> (Lin finding the
 * Equalist factory under the Sato estate): one heavy stomp (landing at 0.6 s, the overlay is revealed then) sends a pulse down;
 * reports the depth and size of the nearest hollow under the feet and marks its cells on the
 * overlay for {@link #MARK_TICKS} ticks. The feet must feel the ground: on wood, metal, ice or in
 * the air the probe reads nothing.
 *
 * <p>Animation: {@code seismic_sense_cavity_probe} - a horse-stance stomp: the knee lifts high,
 * the foot lands hard, the head tips down to listen, then still.
 */
public class SeismicSenseCavityProbe extends EarthAbility {
    public static final String CLIP = "avatarbending:seismic_sense_cavity_probe";
    static final int MAX_DEPTH = 32;
    static final int MARK_TICKS = SeismicMarker.MAX_LIFE_TICKS;

    public SeismicSenseCavityProbe() {
        super("seismic_sense_cavity_probe", "seismic_sense", AbilityVariant.SHIFT, MasteryTier.MASTER, 6f, 60);
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        SeismicSenseVfx.heelTap(player.serverLevel(), player);
        EarthScheduler.schedule(player.serverLevel(), SeismicOverlayStyle.REVEAL_PROBE_TICKS, player.getUUID(),
                () -> EarthSoundCues.play(player.serverLevel(), player.position(), "seismic_sense", "release", 0.4f, 0.6f));
        SeismicFidelity fidelity = EarthChiSampler.seismic(player);
        if (fidelity == SeismicFidelity.NONE) {
            SeismicSense.rememberProbe(player, -1);
            tell(player, Component.translatable("message.avatarbending.earth.probe_blind"));
            return;
        }
        BlockPos feet = BlockPos.containing(player.getX(), player.getY() + 0.1, player.getZ());
        Optional<SeismicSense.Cavity> cavity = SeismicSense.probe(player.serverLevel(), feet, MAX_DEPTH);
        if (cavity.isEmpty()) {
            SeismicSense.rememberProbe(player, -1);
            tell(player, Component.translatable("message.avatarbending.earth.no_cavity"));
            return;
        }
        SeismicSense.Cavity c = cavity.get();
        SeismicSense.rememberProbe(player, c.depth());
        SeismicSense.send(player, EarthStatuses.has(player, EarthStatus.SEISMIC_SENSE), fidelity, 0, MARK_TICKS, c.markers());
        SeismicMarker top = c.markers().get(0);
        Vec3 over = new Vec3(top.x(), player.getY() + 0.1, top.z());
        EarthScheduler.schedule(player.serverLevel(), SeismicOverlayStyle.REVEAL_PROBE_TICKS, player.getUUID(),
                () -> SeismicSenseVfx.hollowFound(player.serverLevel(), player, over));
        tell(player, Component.translatable("message.avatarbending.earth.cavity", c.depth(), c.cells()));
    }

    private static void tell(ServerPlayer player, Component message) {
        if (player.connection != null) player.displayClientMessage(message, true);
    }
}
