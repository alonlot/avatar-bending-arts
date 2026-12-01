package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.creatures.BadgermoleLessonEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * What the badgermole lesson grants (earth spec 3, phase ruling P-5): the student becomes a Master
 * earthbender, learns seismic sense and earth armor, and is marked as a Blind Bandit (sight through
 * the ground). The lesson also hands out the one coin purse (BadgermoleTrialRewards). Idempotent: a second lesson changes nothing.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class EarthArmorLessonListener {
    public static final String SEISMIC_SENSE = "avatarbending:seismic_sense";
    public static final String EARTH_ARMOR = "avatarbending:earth_armor";

    private EarthArmorLessonListener() {}

    @SubscribeEvent
    public static void onLesson(BadgermoleLessonEvent event) {
        teach(event.getPlayer());
        BadgermoleTrialRewards.grant(event.getPlayer());
    }

    static void teach(ServerPlayer player) {
        EarthBenders.state(player).ifPresent(s -> {
            if (s.getElement() == Element.EARTH && !s.getTier().allows(MasteryTier.MASTER)) s.setTier(MasteryTier.MASTER);
            s.learn(SEISMIC_SENSE, Element.EARTH, MasteryTier.MASTER);
            s.learn(EARTH_ARMOR, Element.EARTH, MasteryTier.MASTER);
        });
        EarthPersistentFlags.setBlindBandit(player, true);
        BenderCapability.sync(player);
    }
}
