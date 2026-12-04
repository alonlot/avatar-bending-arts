package com.avatarbending.client.anim;

import com.avatarbending.AvatarBending;
import com.avatarbending.npc.NpcBenderEntity;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.api.layered.modifier.SpeedModifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Hit-stop (fight-feel SPEC 0): holds a body's playerAnimator pose for a few client ticks after a
 * heavy hit. A {@link SpeedModifier} at speed 0 sits on the body's layer and is switched back to 1
 * when the hold ends. Client only: the server never freezes anything. Bodies with no animation
 * layer (plain mobs) have no animation to hold. Client thread only.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class HitStopHold {
    private static final class Hold {
        final ModifierLayer<IAnimation> layer;
        final SpeedModifier mod = new SpeedModifier(1f);
        int left;

        Hold(ModifierLayer<IAnimation> layer) { this.layer = layer; }
    }

    private static final Map<Integer, Hold> HOLDS = new HashMap<>();

    private HitStopHold() {}

    /** Freezes the pose of {@code entity} for {@code ticks} client ticks (no-op without an animation layer). */
    public static void hold(Entity entity, int ticks) {
        if (ticks <= 0 || entity == null) return;
        ModifierLayer<IAnimation> layer = null;
        if (entity instanceof AbstractClientPlayer player) layer = PlayerAnimDriver.layerFor(player);
        else if (entity instanceof NpcBenderEntity) layer = NpcAnimDriver.layerOf(entity.getId());
        if (layer == null) return;
        Hold hold = HOLDS.get(entity.getId());
        if (hold == null || hold.layer != layer) {
            hold = new Hold(layer);
            layer.addModifierLast(hold.mod);
            HOLDS.put(entity.getId(), hold);
        }
        hold.mod.speed = 0f;
        hold.left = Math.max(hold.left, ticks);
    }

    /** True while the entity's pose is held (tests and the renderer's hit-stop check). */
    public static boolean holding(int entityId) {
        Hold hold = HOLDS.get(entityId);
        return hold != null && hold.left > 0;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || HOLDS.isEmpty()) return;
        var level = Minecraft.getInstance().level;
        for (Iterator<Map.Entry<Integer, Hold>> it = HOLDS.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            Hold hold = e.getValue();
            if (level == null || level.getEntity(e.getKey()) == null) {
                hold.mod.speed = 1f;
                it.remove();
                continue;
            }
            if (hold.left > 0 && --hold.left == 0) hold.mod.speed = 1f;
        }
    }
}
