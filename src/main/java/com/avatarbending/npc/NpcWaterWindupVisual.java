package com.avatarbending.npc;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import com.avatarbending.item.water.WaterSkinItem;

/**
 * The water the Tai Chi master draws round its hands during the 1.5 s windup circle: a small ribbon of
 * droplets follows each hand along the arc the {@code npc_water_windup} clip sweeps. Only where water is
 * to be had (a filled skin, or a water block within reach); NPC-only, the player's abilities are untouched.
 */
final class NpcWaterWindupVisual {
    /** Shoulder-pitch keys of the clip (degrees at 0, 0.3, ... 1.5 s); mirrors build_scripts/npc/generate_npc_clips.py. */
    static final float[] RIGHT_ARM = {-10, -95, -175, -255, -330, -450};
    static final float[] LEFT_ARM = {-190, -270, -350, -420, -450, -450};
    private static final float ARM_LENGTH = 0.75f;

    private NpcWaterWindupVisual() {}

    /** Arm pitch at {@code fraction} (0..1) of the clip, linearly between the keys. */
    static float pitch(float[] keys, float fraction) {
        float f = Mth.clamp(fraction, 0f, 1f) * (keys.length - 1);
        int i = Math.min((int) f, keys.length - 2);
        return Mth.lerp(f - i, keys[i], keys[i + 1]);
    }

    /** Hand offset from the body's feet in (right, up, forward) for a shoulder pitch in degrees. */
    static Vec3 hand(float pitchDeg, boolean right) {
        double r = Math.toRadians(pitchDeg);
        return new Vec3((right ? 1 : -1) * 0.31, 1.4 - ARM_LENGTH * Math.cos(r), -ARM_LENGTH * Math.sin(r));
    }

    static boolean waterAvailable(NpcBenderEntity npc) {
        for (ItemStack s : new ItemStack[]{npc.getOffhandItem(), npc.getMainHandItem()}) {
            if (s.getItem() instanceof WaterSkinItem && WaterSkinItem.charges(s) > 0) return true;
        }
        var p = npc.blockPosition();
        for (var q : net.minecraft.core.BlockPos.betweenClosed(p.offset(-4, -2, -4), p.offset(4, 1, 4))) {
            if (npc.level().getFluidState(q).is(net.minecraft.tags.FluidTags.WATER)) return true;
        }
        return false;
    }

    static void tick(NpcBenderEntity npc, int elapsed, int total) {
        if (!(npc.level() instanceof ServerLevel level) || total <= 0 || !waterAvailable(npc)) return;
        double yaw = Math.toRadians(npc.yBodyRot);
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        double rx = -fz, rz = fx;
        // Droplets trail 0.06 of the clip behind each hand.
        for (int k = 0; k < 4; k++) {
            float fraction = (float) elapsed / total - k * 0.06f;
            if (fraction < 0f) break;
            for (boolean right : new boolean[]{true, false}) {
                Vec3 h = hand(pitch(right ? RIGHT_ARM : LEFT_ARM, fraction), right);
                double x = npc.getX() + rx * h.x + fx * h.z;
                double z = npc.getZ() + rz * h.x + fz * h.z;
                level.sendParticles(k == 0 ? ParticleTypes.SPLASH : ParticleTypes.FALLING_WATER,
                        x, npc.getY() + h.y, z, k == 0 ? 3 : 1, 0.04, 0.04, 0.04, 0.0);
            }
        }
    }
}
