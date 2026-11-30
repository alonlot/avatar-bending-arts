package com.avatarbending.entity.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.water.WaterPlanHooks;
import com.avatarbending.registry.WaterWorldEntities;
import com.avatarbending.worldgen.water.SpiritOasisRite;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

/**
 * Plan C's mod-bus wiring for the Spirit Oasis: the spirit koi's attributes, and the rite
 * installed into Plan D's seam {@link WaterPlanHooks#setRite} at common setup (AM-15), so Plan D's
 * {@code phase_change_counter} reaches {@link SpiritOasisRite} without either plan importing the
 * other's classes and without a line in {@code AvatarBending}.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class WaterWorldEntityEvents {

    /** The rite as Plan D sees it: every method of {@link WaterPlanHooks.Rite} maps to SpiritOasisRite. */
    public static final WaterPlanHooks.Rite RITE = new WaterPlanHooks.Rite() {
        @Override
        public boolean isRiteArmed(ServerLevel level, ServerPlayer player) {
            return SpiritOasisRite.isRiteArmed(level, player);
        }

        @Override
        public void completeCounter(ServerLevel level, ServerPlayer player) {
            SpiritOasisRite.completeCounter(level, player);
        }
    };

    private static volatile boolean riteInstalled;

    private WaterWorldEntityEvents() {}

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(WaterWorldEntities.SPIRIT_KOI.get(), SpiritKoi.createAttributes().build());
    }

    @SubscribeEvent
    public static void installRite(FMLCommonSetupEvent event) {
        WaterPlanHooks.setRite(RITE);
        riteInstalled = WaterPlanHooks.rite() == RITE;
        AvatarBending.LOGGER.info("Spirit Oasis rite installed into WaterPlanHooks: {}", riteInstalled);
    }

    /**
     * Whether common setup put {@link #RITE} into Plan D's seam. Recorded at setup because a test
     * that swaps the hook for a fake and resets it to the inert default afterwards would hide the
     * installation from a later live check.
     */
    public static boolean riteInstalledAtSetup() {
        return riteInstalled;
    }
}
