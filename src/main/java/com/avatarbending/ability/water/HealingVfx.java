package com.avatarbending.ability.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Every Healing (#14) visual in one place, built from the water sprite ({@link WaterVfx#SPRITE})
 * and the {@link VfxRamp#HEALING} ramp, so the VFX engine lane can re-skin the family here alone.
 * Spec: "the silvery-blue glow"; "both hands are submerged, then lifted with the water clinging to
 * the palms; slow circular passes travel along the limb, following a chi path rather than hovering
 * over the wound". The glow is the additive ember sprite on the healing ramp (it glows at night);
 * the water itself is the lit, translucent droplet.
 */
public final class HealingVfx {
    /** Vanilla squid ink: the poison drawn out of a body by the cleanse reads as dark ink. */
    static final ResourceLocation INK = new ResourceLocation("minecraft", "squid_ink");

    private HealingVfx() {}

    /** Cast start: water rises out of the source and coats both palms. */
    public static VfxSpec draw(Vec3 source, Vec3[] hands) {
        VfxSpec.Builder b = VfxSpec.builder();
        for (Vec3 hand : hands) {
            b.ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(source, hand, 0.9, 10), 0.16f, 14, VfxRamp.WATER, 1.1f));
            b.emitter(VfxSpec.Emitter.line(source, hand).sprite(WaterVfx.SPRITE).ramp(VfxRamp.WATER)
                    .count(24).lifetime(12).scale(0.9f).speed(0.02f).emissive(0f).build());
        }
        b.emitter(VfxSpec.Emitter.sphere(source.add(0, 0.4, 0), 0.4f).sprite(WaterVfx.SPRITE).ramp(VfxRamp.WATER)
                .count(20).lifetime(14).scale(1f).speed(0.08f).emissive(0f).build());
        return b.build();
    }

    /**
     * Sustained glow on a body being healed, per tick. {@code hands} are the healer's palms when the
     * healer is the body itself (the glove), else null. The chi-path ring slides head to foot and
     * back while a water ribbon spirals around the limbs.
     */
    public static VfxSpec glow(LivingEntity body, Vec3[] hands, int age, boolean spirit) {
        VfxSpec.Builder b = VfxSpec.builder();
        double h = body.getBbHeight();
        double r = Math.max(0.35, body.getBbWidth() * 0.75);
        double slide = 0.5 + 0.42 * Math.sin(age * 0.22);
        Vec3 ringAt = body.position().add(0, h * slide, 0);
        b.emitter(VfxSpec.Emitter.ring(ringAt, new Vec3(0, 1, 0), (float) r).ramp(VfxRamp.HEALING)
                .count(spirit ? 3 : 2).lifetime(14).scale(0.45f).speed(0.01f).turbulence(0.01f).emissive(1f).build());
        b.emitter(VfxSpec.Emitter.sphere(body.position().add(0, h * 0.55, 0), (float) (r * 0.9))
                .sprite(WaterVfx.SPRITE).ramp(VfxRamp.HEALING).count(1).lifetime(18).scale(0.5f).speed(0.02f)
                .emissive(0f).build());
        if (hands != null) {
            for (Vec3 hand : hands) {
                // The watery glove: a translucent ball of water on each palm, lit from inside.
                b.emitter(VfxSpec.Emitter.sphere(hand, 0.14f).sprite(WaterVfx.SPRITE).ramp(VfxRamp.WATER)
                        .count(2).lifetime(8).scale(0.7f).speed(0.008f).turbulence(0.01f).emissive(0f).build());
                b.emitter(VfxSpec.Emitter.sphere(hand, 0.12f).ramp(VfxRamp.HEALING)
                        .count(1).lifetime(10).scale(0.4f).speed(0.01f).emissive(1f).build());
            }
        }
        if (spirit) {
            b.emitter(VfxSpec.Emitter.sphere(body.position().add(0, h * 0.6, 0), (float) (r * 1.4)).ramp(VfxRamp.ICE)
                    .count(1).lifetime(24).scale(0.5f).speed(0.03f).emissive(1f).build());
        }
        // Slow circular passes along the limbs: a deep-blue water band and its silvery glow.
        b.ribbon(new VfxSpec.Ribbon(helix(body.position(), r * 0.95, h * 0.1, h * 0.95, age * 0.35, 1.6, 20),
                0.16f, 6, VfxRamp.WATER, 0.9f));
        b.ribbon(new VfxSpec.Ribbon(helix(body.position(), r * 1.0, h * 0.12, h * 0.93, age * 0.35 + 0.25, 1.6, 20),
                0.06f, 6, VfxRamp.HEALING, 1.2f));
        return b.build();
    }

    /** R: the stream of healing water from the healer's palms to the ally's body. */
    public static VfxSpec allyStream(Vec3[] hands, LivingEntity ally, int age) {
        VfxSpec.Builder b = VfxSpec.builder();
        Vec3 to = ally.position().add(0, ally.getBbHeight() * 0.6, 0);
        Vec3 from = MasterBody.between(hands);
        double wobble = 0.25 * Math.sin(age * 0.3);
        b.ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(from, to, 0.5 + wobble, 12), 0.18f, 6, VfxRamp.WATER, 0.9f));
        b.ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(from, to, 0.52 + wobble, 12), 0.07f, 6, VfxRamp.HEALING, 1.1f));
        b.emitter(VfxSpec.Emitter.line(from, to).sprite(WaterVfx.SPRITE).ramp(VfxRamp.HEALING)
                .count(2).lifetime(8).scale(0.55f).speed(0.01f).emissive(0f).build());
        return b.build();
    }

    /** Shift: the poison, wither and confusion are drawn out of the body as ink and spat away. */
    public static VfxSpec cleanse(LivingEntity body) {
        Vec3 c = body.position().add(0, body.getBbHeight() * 0.55, 0);
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(c, (float) (body.getBbWidth() * 0.7)).sprite(INK).ramp(VfxRamp.SMOKE)
                        .count(10).lifetime(20).scale(1f).speed(0.12f).emissive(0f).build())
                .emitter(VfxSpec.Emitter.sphere(c, (float) body.getBbWidth()).sprite(WaterVfx.SPRITE)
                        .ramp(VfxRamp.HEALING).count(30).lifetime(20).scale(1f).speed(0.1f).emissive(0f).build())
                .build();
    }

    /** End of a channel: the water lets go of the body and falls as a short splash. */
    public static VfxSpec release(LivingEntity body) {
        Vec3 c = body.position().add(0, body.getBbHeight() * 0.4, 0);
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(c, (float) (body.getBbWidth() * 0.6)).sprite(WaterVfx.SPRITE)
                        .ramp(VfxRamp.WATER).count(24).lifetime(16).scale(1f).speed(0.1f).emissive(0f).build())
                .emitter(VfxSpec.Emitter.sphere(c, (float) (body.getBbWidth() * 0.8)).ramp(VfxRamp.HEALING)
                        .count(12).lifetime(16).scale(0.5f).speed(0.06f).emissive(1f).build())
                .build();
    }

    /** No ally in reach: the gathered water slips off the palms. */
    public static VfxSpec fizzle(Vec3[] hands) {
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(MasterBody.between(hands), 0.3f).sprite(WaterVfx.SPRITE)
                        .ramp(VfxRamp.WATER).count(16).lifetime(14).scale(0.9f).speed(0.06f).emissive(0f).build())
                .build();
    }

    /** {@code turns} turns of a vertical helix of radius {@code r} around {@code base} from y0 to y1. */
    static List<Vec3> helix(Vec3 base, double r, double y0, double y1, double phase, double turns, int points) {
        List<Vec3> out = new ArrayList<>(points);
        for (int i = 0; i < points; i++) {
            double f = i / (double) (points - 1);
            double a = phase + f * turns * Math.PI * 2;
            out.add(base.add(Math.cos(a) * r, y0 + (y1 - y0) * f, Math.sin(a) * r));
        }
        return out;
    }
}
