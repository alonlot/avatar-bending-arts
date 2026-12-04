package com.avatarbending.client.combat;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.avatarbending.core.air.AirBenders;
import com.avatarbending.core.combat.dodge.DodgeKind;
import com.avatarbending.core.combat.dodge.DoubleTapDetector;
import com.avatarbending.core.combat.dodge.DoubleTapDetector.Key;
import com.avatarbending.network.Net;
import com.avatarbending.network.combat.CDodgePacket;
import com.avatarbending.vfx.CombatClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Double-tap dodges (SPEC 1.6): left and right sidestep, back is a back-step (an air back-flip for an
 * airbender), and an airbender's double-tapped jump is the air leap. The movement keys are polled once per
 * tick; the detector only counts fresh presses, so holding a key, walking and the sprint double-tap on forward
 * are untouched (forward is not watched at all, and the first tap of every pair still does its normal move).
 * The request goes to the server, which decides (bender, cooldown, able to act) and moves the body.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class DodgeInput {
    private static final DoubleTapDetector DETECTOR = new DoubleTapDetector();

    private DodgeInput() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.screen != null || !CombatClientConfig.dodgeEnabled()) {
            DETECTOR.reset();
            return;
        }
        long tick = mc.level == null ? 0 : mc.level.getGameTime();
        int window = CombatClientConfig.dodgeDoubleTapTicks();
        var o = mc.options;
        boolean left = DETECTOR.update(Key.LEFT, o.keyLeft.isDown(), tick, window);
        boolean right = DETECTOR.update(Key.RIGHT, o.keyRight.isDown(), tick, window);
        boolean back = DETECTOR.update(Key.BACK, o.keyDown.isDown(), tick, window);
        boolean jump = DETECTOR.update(Key.JUMP, o.keyJump.isDown(), tick, window);
        if (!canDodge(player)) return;
        boolean air = AirBenders.isAirBender(player);
        if (left) send(DodgeKind.SIDESTEP_LEFT);
        else if (right) send(DodgeKind.SIDESTEP_RIGHT);
        else if (back) send(air ? DodgeKind.AIR_BACKFLIP : DodgeKind.BACKSTEP);
        else if (jump && air) send(DodgeKind.AIR_LEAP);
    }

    private static boolean canDodge(LocalPlayer player) {
        if (player.isSpectator() || player.isPassenger() || player.getAbilities().flying
                || player.isFallFlying() || player.isInWater() || player.isInLava()) return false;
        return BenderData.of(player).resolve().map(d -> d.state().getElement() != Element.NONE).orElse(false);
    }

    private static void send(DodgeKind kind) {
        Net.sendToServer(new CDodgePacket(kind));
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        DETECTOR.reset();
    }
}
