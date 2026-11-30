package com.avatarbending.client.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.air.HeadStyle;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Head styles (Air spec lines 228-230, ruling R-HEAD). A fully shaved head hides the skin's hat
 * (outer hair) layer; nothing is painted over the hair. FOREHEAD keeps the hat layer: the vanilla
 * hat is one part and cannot be half hidden ("leave the back of the hair uncut"). Opt-in only: the
 * style is set by an explicit choice, never automatically.
 * <p>
 * RenderPlayerEvent.Pre fires after PlayerRenderer#setModelProperties, which re-applies the skin's
 * own part toggles every frame, so nothing needs restoring afterwards.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class AirHeadStyleHooks {
    private AirHeadStyleHooks() {}

    static boolean hidesHatLayer(HeadStyle style) {
        return style == HeadStyle.SHAVED;
    }

    @SubscribeEvent
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        if (hidesHatLayer(AirAppearanceCache.get(event.getEntity().getId()).headStyle())) {
            event.getRenderer().getModel().hat.visible = false;
        }
    }
}
