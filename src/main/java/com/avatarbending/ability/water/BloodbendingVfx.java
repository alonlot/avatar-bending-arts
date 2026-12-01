package com.avatarbending.ability.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Every Bloodbending (#16) visual in one place. "Everything else in this spec is round; this is
 * not": no flowing water at all - taut dark-red strings run straight from the bender's clawed
 * fingers to the victim's head, shoulders and hips (the marionette), the victim's own blood beads
 * on its skin ({@link VfxRamp#BLOOD} droplets), and a heartbeat ring pulses through the chest.
 */
public final class BloodbendingVfx {
    private BloodbendingVfx() {}

    /** The grip, per tick. {@code hands} are the bender's palms; the strings tremble on a twitch. */
    public static VfxSpec grip(Vec3[] hands, LivingEntity victim, int age, boolean twitch) {
        VfxSpec.Builder b = VfxSpec.builder();
        Vec3[] limbs = MasterBody.limbs(victim);
        for (int i = 0; i < limbs.length; i++) {
            Vec3 from = hands[i % 2].add(0, 0.05 * (i / 2), 0);
            Vec3 to = limbs[i];
            Vec3 mid = from.add(to).scale(0.5).add(0, twitch ? 0.18 * ((i % 2) * 2 - 1) : 0.0, 0);
            b.ribbon(new VfxSpec.Ribbon(java.util.List.of(from, mid, to), 0.035f, 4, VfxRamp.BLOOD, 3.2f));
        }
        Vec3 chest = MasterBody.chest(victim);
        b.emitter(VfxSpec.Emitter.sphere(chest, (float) (victim.getBbWidth() * 0.7)).sprite(WaterVfx.SPRITE)
                .ramp(VfxRamp.BLOOD).count(3).lifetime(16).scale(0.7f).speed(0.01f).emissive(0f).build());
        for (Vec3 hand : hands) {
            b.emitter(VfxSpec.Emitter.sphere(hand, 0.12f).ramp(VfxRamp.BLOOD).count(1).lifetime(8).scale(0.4f)
                    .speed(0.005f).emissive(1f).build());
        }
        if (age % 20 < 2) {
            b.emitter(VfxSpec.Emitter.ring(chest, new Vec3(0, 1, 0), (float) (victim.getBbWidth() * 0.9))
                    .ramp(VfxRamp.BLOOD).count(10).lifetime(10).scale(0.6f).speed(0.06f).emissive(1f).build());
        }
        return b.build();
    }

    /** The seizure: the victim's body locks with a burst of blood-red beads. */
    public static VfxSpec seize(LivingEntity victim) {
        Vec3 chest = MasterBody.chest(victim);
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(chest, (float) victim.getBbWidth()).sprite(WaterVfx.SPRITE)
                        .ramp(VfxRamp.BLOOD).count(36).lifetime(18).scale(0.9f).speed(0.08f).emissive(0f).build())
                .emitter(VfxSpec.Emitter.ring(chest, new Vec3(0, 1, 0), (float) (victim.getBbWidth() * 1.2))
                        .ramp(VfxRamp.BLOOD).count(20).lifetime(12).scale(0.7f).speed(0.1f).emissive(1f).build())
                .build();
    }

    /** A marionette strike: the puppet's arm is jerked into its neighbour. */
    public static VfxSpec strike(Vec3 at) {
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(at, 0.3f).sprite(WaterVfx.SPRITE).ramp(VfxRamp.BLOOD)
                        .count(14).lifetime(12).scale(0.8f).speed(0.12f).emissive(0f).build())
                .build();
    }
}
