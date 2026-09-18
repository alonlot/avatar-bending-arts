package com.avatarbending.client.anim;

import com.avatarbending.AvatarBending;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Registers the ModifierLayer every player gets for bending animations. The factory fires once
 * per constructed AbstractClientPlayer, local or remote, which is the whole mechanism behind
 * "an animation triggered on one client's screen is visible on every client that renders that
 * player": each client's own rendering of a remote player IS an AbstractClientPlayer there too.
 *
 * <p>Client-only (Dist.CLIENT): nothing here may load on a dedicated server.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PlayerAnimSetup {

    /** Id the bending layer is stored under in every player's animation-associated data. */
    public static final ResourceLocation LAYER_ID = new ResourceLocation(AvatarBending.MODID, "bending");

    /**
     * AnimationStack applies active layers in ascending priority, each one fed the output of the
     * layers below it (starting from vanilla's pose), so the highest priority is applied last and
     * wins on every part it keys. Parts a clip does not key (the head) pass the incoming value
     * through untouched, so vanilla head rotation survives.
     */
    private static final int PRIORITY = 1000;

    private PlayerAnimSetup() {}

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        // FactoryHolder.registerFactory appends to a plain static ArrayList, and FMLClientSetupEvent
        // is dispatched to mods in parallel: run it on the main thread via enqueueWork.
        event.enqueueWork(() -> PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(
                LAYER_ID, PRIORITY, PlayerAnimSetup::createLayer));
    }

    /**
     * playerAnimator loads player_animation/*.json in its own client reload listener. Ours is
     * registered after it (mods.toml orders us AFTER playeranimator, and SimpleReloadInstance runs
     * each listener's apply stage only after the previous listener finished); the check itself
     * is additionally deferred to the first client tick after the loading overlay closes, so it
     * can never run against a half-loaded registry.
     */
    @SubscribeEvent
    public static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> ClipResolutionCheck.requestCheck());
    }

    private static IAnimation createLayer(AbstractClientPlayer player) {
        return new ModifierLayer<>();
    }
}
