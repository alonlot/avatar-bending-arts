package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.core.earth.HeartRead;
import com.avatarbending.core.earth.SeismicFidelity;
import com.avatarbending.core.earth.SeismicMarker;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.world.earth.EarthChiSampler;
import com.avatarbending.world.earth.EarthScheduler;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthStatuses;
import com.avatarbending.world.earth.SeismicScanner;
import com.avatarbending.world.earth.SeismicSense;
import com.avatarbending.world.earth.SeismicSenseVfx;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * Seismic Sense's R modifier - canon lie detection ("truth-seeing"): read a nearby player's or
 * NPC's heartbeat and breathing; a stressed heart (fresh hurt, sprinting) is flagged as a possible
 * lie. Impossible on sand (3A's {@code SeismicFidelity}). The read is HELD on the subject: it is
 * taken again every {@link #READ_PERIOD} ticks for {@link #HOLD_TICKS} while the subject stays
 * within reach, so a heart that starts to race mid-question is caught. The subject's silhouette
 * beats at the read heart rate on the bender's overlay.
 *
 * <p>Animation: {@code seismic_sense_truth_seeing} - the bare foot plants forward (landing at
 * 0.4 s), the palm turned toward the ground, the stance held through the read.
 */
public class SeismicSenseTruthSeeing extends EarthAbility {
    public static final String CLIP = "avatarbending:seismic_sense_truth_seeing";
    static final double RANGE = 8.0;
    static final int READ_PERIOD = 10;
    static final int HOLD_TICKS = 60;

    public SeismicSenseTruthSeeing() {
        super("seismic_sense_truth_seeing", "seismic_sense", AbilityVariant.MODIFIER, MasteryTier.MASTER, 4f, 40);
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        LivingEntity target = target(player);
        if (target == null) {
            tell(player, Component.translatable("message.avatarbending.earth.no_heartbeat"));
            return;
        }
        if (!read(player, target)) return;
        SeismicSenseVfx.footPlant(player.serverLevel(), player);
        ServerLevel level = player.serverLevel();
        for (int t = READ_PERIOD; t <= HOLD_TICKS; t += READ_PERIOD) {
            EarthScheduler.schedule(level, t, () -> {
                if (player.isRemoved() || !target.isAlive() || target.isRemoved()
                        || target.level() != player.level() || target.distanceTo(player) > RANGE + 2) return;
                read(player, target);
            });
        }
    }

    /** The subject: on the look ray, else the nearest creature in a narrow cone, within {@link #RANGE}. */
    @Nullable
    static LivingEntity target(ServerPlayer player) {
        LivingEntity hit = Targeting.raycastEntity(player, RANGE);
        if (hit != null) return hit;
        List<LivingEntity> cone = Targeting.cone(player, RANGE, 15.0);
        return cone.isEmpty() ? null : cone.get(0);
    }

    /** One read of {@code target}: remembered, told on the action bar and drawn beating. False on sand. */
    static boolean read(ServerPlayer player, LivingEntity target) {
        SeismicFidelity fidelity = EarthChiSampler.seismic(player);
        Optional<HeartRead.Reading> reading = SeismicSense.readHeart(target, fidelity);
        if (reading.isEmpty()) {
            tell(player, Component.translatable(fidelity == SeismicFidelity.FUZZY
                    ? "message.avatarbending.earth.seismic_fuzzy" : "message.avatarbending.earth.probe_blind"));
            return false;
        }
        HeartRead.Reading r = reading.get();
        SeismicSense.rememberReading(player, r);
        SeismicMarker heart = SeismicScanner.heartMarker(target);
        SeismicSense.send(player, EarthStatuses.has(player, EarthStatus.SEISMIC_SENSE), fidelity, r.bpm(),
                READ_PERIOD + 5, List.of(heart));
        EarthSoundCues.play(player.serverLevel(), player.position(), "seismic_sense", "ping", 0.08f, 0.7f);
        tell(player, Component.translatable("message.avatarbending.earth.heartbeat", target.getDisplayName(), r.bpm(),
                Component.translatable(r.breathingFast() ? "message.avatarbending.earth.breathing_fast"
                        : "message.avatarbending.earth.breathing_calm"),
                Component.translatable(r.lying() ? "message.avatarbending.earth.lying"
                        : "message.avatarbending.earth.truthful")));
        return true;
    }

    private static void tell(ServerPlayer player, Component message) {
        if (player.connection != null) player.displayClientMessage(message, true);
    }
}
