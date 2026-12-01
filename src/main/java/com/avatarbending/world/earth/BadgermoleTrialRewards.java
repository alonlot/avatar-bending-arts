package com.avatarbending.world.earth;

import com.avatarbending.core.BenderCapability;
import com.avatarbending.registry.EarthItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemHandlerHelper;

/**
 * What a student takes from passing the badgermole's neutral-jing trial (earth spec 3, ruling P-5) beyond
 * the abilities and the Blind Bandit flag: the one coin purse for the later metalbending lesson.
 */
public final class BadgermoleTrialRewards {
    /** Persistent earth flag recording that the purse was handed out. */
    public static final String TRIAL_PURSE = "trial_purse";

    private BadgermoleTrialRewards() {}

    /**
     * Gives the coin purse exactly once per player (guarded by the persistent {@link #TRIAL_PURSE} flag, which
     * survives death and relog). A full inventory drops the purse at the player's feet. Teaches nothing and
     * sets no tier or Blind Bandit flag: {@link EarthArmorLessonListener} does that. Returns true when the
     * purse was given now, false when it had been given before.
     */
    public static boolean grant(ServerPlayer player) {
        if (EarthPersistentFlags.flag(player, TRIAL_PURSE)) return false;
        EarthPersistentFlags.setFlag(player, TRIAL_PURSE, true);
        ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(EarthItems.COIN_PURSE.get()));
        BenderCapability.sync(player);
        return true;
    }
}
