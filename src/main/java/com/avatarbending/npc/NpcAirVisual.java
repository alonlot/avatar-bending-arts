package com.avatarbending.npc;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.air.AirLook;
import com.avatarbending.ability.air.AirVfx;
import com.avatarbending.network.ServerVfxEmitter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * NPC-only air looks, so an Air Nomad's fight reads from a raised camera: a fat bundle of spiralling wind
 * ribbons and a translucent cone for a thrown blast, an impact burst on the target, and the thin faint
 * swirl of the circle walk. Built from the same air toolkit the abilities use; player casts are untouched.
 */
final class NpcAirVisual {
    private static final ResourceLocation ID = new ResourceLocation("avatarbending", "air_blast");
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private NpcAirVisual() {}

    /** True for the ranged air casts that throw a current at the target. */
    static boolean isThrown(String abilityId) {
        return abilityId.equals("air_blast") || abilityId.equals("air_ball");
    }

    /** The thrown blast: a translucent cone and four spiralling ribbons from the releasing hand to the target's chest. */
    static void blast(NpcBenderEntity npc, LivingEntity target) {
        if (!(npc.level() instanceof ServerLevel)) return;
        Vec3 from = npc.position().add(0, npc.getBbHeight() * 0.65, 0).add(npc.getLookAngle().scale(0.6));
        Vec3 to = target.position().add(0, target.getBbHeight() * 0.6, 0);
        Vec3 dir = to.subtract(from);
        if (dir.lengthSqr() < 0.25) return;
        double len = Math.min(dir.length(), 16.0);
        Vec3 d = dir.normalize();
        Vec3 end = from.add(d.scale(len));
        VfxSpec.Builder b = VfxSpec.builder();
        AirLook.gustCone(b, from, d, (float) len, 2.6f, 1.2f, 18, 1f);
        for (int i = 0; i < 6; i++) {
            AirLook.twist(b, from, end, 0.3f, 1.4f, 2.5f, (float) (i * Math.PI / 3), 0.45f, 18, 2.0f);
        }
        AirLook.windRibbon(b, List.of(from, from.add(d.scale(len * 0.5)), end), 0.6f, 12, 1.6f);
        ServerVfxEmitter.forEntity(npc, ID).play(b.build());
    }

    /** The blast spending itself on the target: the air toolkit's impact burst at full power. */
    static void impact(NpcBenderEntity npc, LivingEntity target) {
        if (!(npc.level() instanceof ServerLevel)) return;
        Vec3 at = target.position().add(0, target.getBbHeight() * 0.55, 0);
        VfxSpec.Builder b = VfxSpec.builder();
        Vec3 face = at.subtract(npc.position()).multiply(1, 0, 1);
        face = face.lengthSqr() < 1.0e-4 ? new Vec3(0, 0, 1) : face.normalize();
        AirLook.shockRing(b, at, face, 3.6f, 18, 1f);
        AirLook.shockRing(b, at, UP, 3.0f, 16, 1f);
        AirLook.puff(b, at, 1.6f, 16);
        ServerVfxEmitter.forEntity(npc, ID).play(b.build());
        ServerVfxEmitter.forEntity(npc, ID).play(AirVfx.impact(at, 1f));
    }

    /** The circle walk: a few thin pale arcs round the feet, rising a little, gone within a second. */
    static void trail(NpcBenderEntity npc, int phase) {
        if (!(npc.level() instanceof ServerLevel)) return;
        VfxSpec.Builder b = VfxSpec.builder();
        Vec3 c = npc.position().add(0, 0.12, 0);
        for (int k = 0; k < 3; k++) {
            double start = phase * 0.9 + k * (Math.PI * 2 / 3);
            double r = 0.55 + 0.15 * k;
            List<Vec3> pts = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                double a = start + i * 0.22;
                pts.add(c.add(Math.cos(a) * r, i * 0.025, Math.sin(a) * r));
            }
            AirLook.windRibbon(b, pts, 0.04f, 16, 0.45f);
        }
        ServerVfxEmitter.forEntity(npc, ID).play(b.build());
    }
}
