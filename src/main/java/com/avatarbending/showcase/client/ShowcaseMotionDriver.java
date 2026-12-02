package com.avatarbending.showcase.client;

import com.avatarbending.AvatarBending;
import com.avatarbending.client.KeyBinds;
import com.avatarbending.showcase.ShowcaseMotion;
import com.avatarbending.showcase.ShowcaseRoster;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Applies {@link ShowcaseMotion}'s scripted input to the local player while a mobility take is in
 * its follow phase (dev tooling, appended to the recorder). Runs after the director each client
 * tick; holds the walk/sprint keys, turns the caster, aims at a dummy and presses the bend key for a
 * recast. Lets go of every key it pressed the moment its script is over or the take changes.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class ShowcaseMotionDriver {
    private static boolean holding;

    private ShowcaseMotionDriver() {}

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        ShowcaseRoster.Take take = ShowcaseDirector.isRunning() ? ShowcaseDirector.currentTake() : null;
        long since = ShowcaseDirector.ticksSinceRelease();
        ShowcaseMotion.Input in = take == null || p == null ? ShowcaseMotion.Input.NONE
                : ShowcaseMotion.at(take.abilityId(), take.holdKind(), since);
        if (!in.any()) {
            if (holding) letGo(mc);
            return;
        }
        holding = true;
        mc.options.keyUp.setDown(in.forward());
        mc.options.keySprint.setDown(in.sprint());
        mc.options.keyJump.setDown(in.jump());
        mc.options.keyShift.setDown(in.sneak());
        if (in.sprint() && in.forward()) p.setSprinting(true);
        KeyBinds.BEND.setDown(in.bend());
        float yaw = p.getYRot();
        if (!Float.isNaN(in.setYaw())) yaw = in.setYaw();
        if (in.aim()) {
            Entity dummy = nearestDummy(mc, p);
            if (dummy != null) {
                double dx = dummy.getX() - p.getX(), dz = dummy.getZ() - p.getZ();
                yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
            }
        }
        yaw += in.yawDelta();
        p.setYRot(yaw);
        p.setYHeadRot(yaw);
        if (!Float.isNaN(in.setPitch())) p.setXRot(in.setPitch());
    }

    private static Entity nearestDummy(Minecraft mc, LocalPlayer p) {
        Entity best = null;
        double bestD = Double.MAX_VALUE;
        for (Entity e : mc.level.getEntities(p, new AABB(p.position(), p.position()).inflate(24), e -> e instanceof Mob && e.isAlive())) {
            double d = e.distanceToSqr(p);
            if (d < bestD) {
                bestD = d;
                best = e;
            }
        }
        return best;
    }

    private static void letGo(Minecraft mc) {
        holding = false;
        mc.options.keyUp.setDown(false);
        mc.options.keySprint.setDown(false);
        mc.options.keyJump.setDown(false);
        mc.options.keyShift.setDown(false);
        KeyBinds.BEND.setDown(false);
    }
}
