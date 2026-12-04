package com.avatarbending;

import com.avatarbending.core.BenderCapability;
import com.avatarbending.network.Net;
import com.mojang.logging.LogUtils;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(AvatarBending.MODID)
public class AvatarBending {
    public static final String MODID = "avatarbending";
    public static final Logger LOGGER = LogUtils.getLogger();

    public AvatarBending() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener(BenderCapability::registerCapabilities);
        modBus.addListener(this::commonSetup);
        com.avatarbending.registry.ModItems.ITEMS.register(modBus);
        com.avatarbending.registry.ModParticles.PARTICLES.register(modBus);
        com.avatarbending.registry.FireBlocks.BLOCKS.register(modBus);
        com.avatarbending.registry.FireItems.ITEMS.register(modBus);
        com.avatarbending.registry.FireEntities.register(modBus);
        com.avatarbending.registry.FireSounds.register(modBus);
        com.avatarbending.vfx.VfxConfig.register();
        com.avatarbending.config.BendingUiConfig.register();
        com.avatarbending.world.earth.EarthConfig.register();
        com.avatarbending.registry.EarthBlocks.BLOCKS.register(modBus);
        com.avatarbending.registry.EarthItems.ITEMS.register(modBus);
        com.avatarbending.registry.EarthEntities.ENTITIES.register(modBus);
        com.avatarbending.registry.EarthSounds.SOUNDS.register(modBus);
        com.avatarbending.registry.EarthBlockEntities.BLOCK_ENTITIES.register(modBus);
        // Plan 4A (air) hooks - keep contiguous for merges.
        modBus.addListener(com.avatarbending.core.air.AirCapability::registerCapabilities);
        com.avatarbending.registry.AirPaintings.PAINTINGS.register(modBus); // Plan 4C: temple paintings
        com.avatarbending.registry.AirBlocks.BLOCKS.register(modBus);
        com.avatarbending.registry.AirItems.ITEMS.register(modBus);
        com.avatarbending.registry.AirBlockEntities.BLOCK_ENTITIES.register(modBus); // Plan 4C temple block entities
        com.avatarbending.registry.AirEntities.ENTITIES.register(modBus);         // Plan 4C airball
        com.avatarbending.registry.AirSounds.SOUNDS.register(modBus); // Plan 4B air cues (R-SOUND-4B)
        com.avatarbending.registry.AirParticles.PARTICLES.register(modBus); // Plan 4B air sprites
        com.avatarbending.registry.AirAbilityEntities.register(modBus); // Plan 4B air constructs (R4B-ENTITIES)
        com.avatarbending.registry.WaterRegistries.register(modBus); // Phase 2 water registries
        com.avatarbending.config.WaterConfig.register();             // Phase 2 water server config
        com.avatarbending.config.CombatConfig.register();            // fight feel: reactions (server)
        com.avatarbending.vfx.CombatClientConfig.register();         // fight feel: flash strength, hit-stop (client)
        // NPC / Avatar lane - keep contiguous for merges.
        com.avatarbending.registry.NpcEntities.register(modBus);
        com.avatarbending.npc.NpcBarks.register(modBus);
        com.avatarbending.registry.AvatarItems.register(modBus);
        com.avatarbending.registry.ElementScrolls.register(modBus);
        com.avatarbending.registry.CreatureRegistries.register(modBus); // creatures lane (wildlife, mounts)
        com.avatarbending.registry.ModCreativeTabs.register(modBus);    // every creative tab, registered once
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            Net.register();
            com.avatarbending.ability.Abilities.bootstrap();
        });
        LOGGER.info("Avatar Bending Arts ready");
    }
}
