package com.avatarbending.client.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.air.AirMotion;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.air.bending.LeapRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The leap's take-off on the jumping client. A player's own motion is owned by their client, and a
 * velocity pushed from the server arrives some ticks after the jump (the client has already risen a
 * block by then, so the height would overshoot). So the client applies the leap at the very tick of
 * the jump, under the same rule the server checks ({@code AirLeap.tryLeap}: a Wind Run is running,
 * chi, cooldown); the server charges the chi, plays the look and cancels the fall.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class AirLeapClient {
    private static long lastLeap = Long.MIN_VALUE / 2;

    private AirLeapClient() {}

    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (!(event.getEntity() instanceof LocalPlayer p) || p != mc.player) return;
        BenderState state = BenderData.of(p).resolve().map(BenderData::state).orElse(null);
        if (state == null || !state.bends(Element.AIR)) return;
        // The run's own speed modifier is synced (attributes): the primary Wind Run is the one with this bonus.
        double bonus = AirMotion.modifierAmount(p, Attributes.MOVEMENT_SPEED, AirMotion.SPEED_ID);
        if (Math.abs(bonus - com.avatarbending.ability.air.WindRun.RUN_SPEED_BONUS) > 1e-6) return;
        if (p.isPassenger() || p.isInWater() || p.getAbilities().flying || p.isSpectator()) return;
        long now = p.level().getGameTime();
        boolean free = p.getAbilities().instabuild || state.avatar().inAvatarState();
        if (!LeapRules.mayLeap(state.chi().get(), free, now, lastLeap, false)) return;
        lastLeap = now;
        Vec3 l = p.getLookAngle();
        Vec3 h = new Vec3(l.x, 0, l.z);
        h = h.lengthSqr() < 1e-6 ? Vec3.directionFromRotation(0f, p.getYRot()) : h.normalize();
        p.setDeltaMovement(h.x * LeapRules.LEAP_FORWARD, LeapRules.LEAP_VY, h.z * LeapRules.LEAP_FORWARD);
    }
}
