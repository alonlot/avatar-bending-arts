package com.avatarbending.client;

import com.avatarbending.AvatarBending;
import com.avatarbending.registry.FireEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Every {@code BendingConstruct} needs a client renderer registered, or the client throws the
 * first time it tries to draw one near a player. Each one is a {@link ConstructVfxRenderer}: it
 * draws the volume geometry (orbs, discs, shells, walls, cones, bolts) that the construct's
 * anchored VfxSpec declares. Each ability task that adds a construct type adds one line here.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ConstructRenderers {
    private ConstructRenderers() {}

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(FireEntities.FIRE_PROJECTILE.get(), ConstructVfxRenderer::new);
        event.registerEntityRenderer(FireEntities.FIRE_BLADE_DISC.get(), ConstructVfxRenderer::new);
        event.registerEntityRenderer(FireEntities.FIRE_KICK_WAVE.get(), ConstructVfxRenderer::new);
        event.registerEntityRenderer(FireEntities.FIRE_CRESCENT.get(), ConstructVfxRenderer::new);
        event.registerEntityRenderer(FireEntities.BLAZING_RING_CONSTRUCT.get(), ConstructVfxRenderer::new);
        event.registerEntityRenderer(FireEntities.BLAZING_RING_FLAMES.get(), ConstructVfxRenderer::new);
        event.registerEntityRenderer(FireEntities.FIRE_PILLAR_CONSTRUCT.get(), ConstructVfxRenderer::new);
        event.registerEntityRenderer(FireEntities.CAMP_RING_CONSTRUCT.get(), ConstructVfxRenderer::new);
        event.registerEntityRenderer(FireEntities.FIRE_DART.get(), ConstructVfxRenderer::new);
        event.registerEntityRenderer(FireEntities.FIRE_REDIRECT_BLAST.get(), ConstructVfxRenderer::new);
        event.registerEntityRenderer(FireEntities.FIRE_VOLLEY.get(), ConstructVfxRenderer::new);
        event.registerEntityRenderer(FireEntities.FIRE_WHIP.get(), ConstructVfxRenderer::new);
        event.registerEntityRenderer(FireEntities.FLAME_SHIELD_CONSTRUCT.get(), ConstructVfxRenderer::new);
        event.registerEntityRenderer(FireEntities.FLAME_CHARGE_CONSTRUCT.get(), ConstructVfxRenderer::new);
        event.registerEntityRenderer(FireEntities.JET_PROPULSION_CONSTRUCT.get(), ConstructVfxRenderer::new);
        event.registerEntityRenderer(FireEntities.FIRE_BREATH.get(), ConstructVfxRenderer::new);
        event.registerEntityRenderer(FireEntities.LIGHTNING_BOLT_CONSTRUCT.get(), ConstructVfxRenderer::new);
    }
}
