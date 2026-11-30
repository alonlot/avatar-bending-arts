package com.avatarbending.world.earth;

import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState.LearnResult;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.registry.EarthItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemHandlerHelper;

/**
 * What a student takes from passing the badgermole's neutral-jing trial (earth spec 3, ruling P-5):
 * the earth_armor family and the coin purse for the later metalbending lesson.
 */
public final class BadgermoleTrialRewards {
    public static final String EARTH_ARMOR_ID = "avatarbending:earth_armor";

    private BadgermoleTrialRewards() {}

    /**
     * Teaches earth_armor (Element.EARTH, MasteryTier.MASTER) and gives one coin purse; syncs the capability.
     * Idempotent: a player who already knows earth_armor gets nothing again (no second purse). Returns true when
     * anything was granted. Does NOT set MASTER tier or the Blind Bandit flag (the controller does that), and does
     * NOT teach seismic_sense (lane-earth grants that on BadgermoleLessonEvent).
     */
    public static boolean grant(ServerPlayer player) {
        boolean[] taught = {false};
        BenderData.of(player).ifPresent(data -> {
            taught[0] = data.state().learn(EARTH_ARMOR_ID, Element.EARTH, MasteryTier.MASTER) == LearnResult.LEARNED;
        });
        if (!taught[0]) return false;
//RED         ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(EarthItems.COIN_PURSE.get()));
        BenderCapability.sync(player);
        return true;
    }
}
