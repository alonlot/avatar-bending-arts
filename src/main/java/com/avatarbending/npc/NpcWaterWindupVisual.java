package com.avatarbending.npc;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.water.WaterLook;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.network.ServerVfxEmitter;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import com.avatarbending.item.water.WaterSkinItem;

/**
 * The water the Tai Chi master draws round its hands during the 1.5 s windup circle: a ribbon of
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

    /** Positions kept per hand per tick (about 0.1 block apart on the sweep). */
    private static final int TRAIL_POINTS = 8;
    private static final float TRAIL_STEP = 0.0145f; // fraction of the clip between two samples
    private static final int RIBBON_LIFETIME = 12;

    /**
     * One dense water band per hand along its last few positions, replayed every tick so the arc the hands have drawn
     * stays visible for about 0.6 s: the same textured liquid ribbon and spray as the player's water abilities.
     * Nothing is spawned away from the hands.
     */
    static void tick(NpcBenderEntity npc, int elapsed, int total) {
        if (!(npc.level() instanceof ServerLevel) || total <= 0 || !waterAvailable(npc)) return;
        double yaw = Math.toRadians(npc.yBodyRot);
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        double rx = -fz, rz = fx;
        VfxSpec.Builder b = VfxSpec.builder();
        for (boolean right : new boolean[]{true, false}) {
            java.util.List<Vec3> pts = new java.util.ArrayList<>();
            for (int k = TRAIL_POINTS - 1; k >= 0; k--) {
                float fraction = (float) elapsed / total - k * TRAIL_STEP;
                if (fraction < 0f) continue;
                Vec3 h = hand(pitch(right ? RIGHT_ARM : LEFT_ARM, fraction), right);
                pts.add(new Vec3(npc.getX() + rx * h.x + fx * h.z, npc.getY() + h.y, npc.getZ() + rz * h.x + fz * h.z));
            }
            if (pts.size() < 2) continue;
            b.ribbon(WaterLook.ribbon(pts, 0.3f, RIBBON_LIFETIME, WaterPhase.LIQUID, 1.15f));
            for (int i = 0; i + 1 < pts.size(); i += 2) {
                b.emitter(WaterLook.spray(VfxSpec.Emitter.line(pts.get(i), pts.get(i + 1)).radius(0.05f), VfxRamp.WATER, 1.6f)
                        .count(2).speed(0.01f).lifetime(10));
            }
        }
        ServerVfxEmitter.forEntity(npc, WHIP_ID).play(b.build());
    }

    private static final net.minecraft.resources.ResourceLocation WHIP_ID =
            new net.minecraft.resources.ResourceLocation("avatarbending", "water_whip");
}
