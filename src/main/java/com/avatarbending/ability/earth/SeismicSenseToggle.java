package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.world.earth.EarthStatuses;
import com.avatarbending.world.earth.SeismicSenseBehaviour;
import net.minecraft.server.level.ServerPlayer;

/**
 * Earth spec ability 12, <b>Seismic Sense</b> - canon <i>seismic sense</i> (the badgermoles' art;
 * Toph at the Earth Rumble). L toggles a 360-degree vibration sense: an overlay marking creatures
 * (their silhouettes, through walls and dust), metal and cavities, with rings of vibration
 * sweeping out from the feet ({@link SeismicSenseBehaviour}; drawn by the client's
 * {@code SeismicOverlayRenderer}). Fidelity follows 3A's {@code SeismicFidelity}: bare feet read
 * the full radius; boots shorten it; on sand creatures are fuzzy blobs and no heart can be read.
 *
 * <p>Animation (the spec's declared exception to Hung Gar: absolute stillness): windup
 * {@code seismic_sense_windup} settles into the stance - feet flat and parallel, knees soft, arms
 * hanging, head level; release {@code seismic_sense_release} is the stomp that begins it
 * (knee lift, a rooted stomp at {@link #TAP_SECONDS}, follow-through), then stillness. While the sense is on and the bender stands still, the client
 * holds {@code seismic_sense_still}, in which only the breathing moves.
 */
public class SeismicSenseToggle extends EarthAbility {
    public static final String WINDUP_CLIP = "avatarbending:seismic_sense_windup";
    public static final String RELEASE_CLIP = "avatarbending:seismic_sense_release";
    /** The breathing stillness the client holds while the sense is on (not part of a cast binding). */
    public static final String STILL_CLIP = "avatarbending:seismic_sense_still";
    /** The stomp lands this far into the release clip ({@code SeismicOverlayStyle.REVEAL_TOGGLE_TICKS}). */
    public static final float TAP_SECONDS = 0.5f;

    public SeismicSenseToggle() {
        super("seismic_sense", "seismic_sense", AbilityVariant.PRIMARY, MasteryTier.MASTER, 4f, 10);
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        if (EarthStatuses.has(player, EarthStatus.SEISMIC_SENSE)) {
            EarthStatuses.clear(player, EarthStatus.SEISMIC_SENSE);
            return;
        }
        EarthStatuses.apply(player, EarthStatus.SEISMIC_SENSE, EarthStatuses.INDEFINITE, 1f);
    }
}
