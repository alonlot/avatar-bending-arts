package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.VfxHandle;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.core.air.bending.WakePower;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.avatarbending.network.ServerVfxEmitter;
import com.avatarbending.primitive.AnimationBinding;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Air spec ability 15, Concussive Wake (master bracket; ADEPT per R-BRACKET-TIER). Canon:
 * <i>concussive wake</i> (Aang against Zuko in the Crystal Catacombs). The charge IS the martial
 * art: hold BEND and walk a circle - every lap walked during the hold ({@link AirChannels}' lap
 * counter, one pulse cue per lap) strengthens the wake, {@link WakePower#FULL_LAPS} laps is full
 * (ruling R4B-LAPS). Release: a full stop and a double-palm thrust; on the clip's strike keyframe a
 * highly compressed blast shaped like the body ({@link #BODY_HALF_WIDTH} each side, {@link #BODY_HALF_HEIGHT}
 * up and down) flies straight down the tangent, piercing: it strikes everyone in its path.
 * MODIFIER {@link #WIDE}: shorter and wider. The row is not charged: the laps are the charge.
 */
public final class ConcussiveWake {
    public static final String ID = "avatarbending:concussive_wake";
    public static final String WIDE = "avatarbending:concussive_wake_wide";
    /** CONSTANT: the body-shaped wake (1 wide, 2 tall) and the wide wake (4 wide, 1.6 tall). */
    public static final float BODY_HALF_WIDTH = 0.5f;
    public static final float BODY_HALF_HEIGHT = 1.0f;
    public static final float WIDE_HALF_WIDTH = 2.0f;
    public static final float WIDE_HALF_HEIGHT = 0.8f;
    /** CONSTANT: flight speed (blocks/tick) and block edits per wake. */
    static final double SPEED = 1.4;
    static final int EDIT_BUDGET = 16;

    private ConcussiveWake() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        AirAbilities.add(registry, animations, ID, c -> fire(c, false));
        AirAbilities.add(registry, animations, WIDE, c -> fire(c, true));
    }

    /**
     * The wake of {@code power} ({@link WakePower#of} the laps) along {@code dir}. Pure apart from Vec3.
     * {@code rangeMul}/{@code damageMul} are the staff focus.
     */
    static AirProjectileConstruct.Params wake(Vec3 dir, float power, boolean wide, float rangeMul, float damageMul) {
        float p = Float.isNaN(power) ? 0f : Math.max(0f, Math.min(1f, power));
        AirProjectileConstruct.Params.Builder b = AirProjectileConstruct.Params.builder(dir)
                .speed(SPEED).hitRadius(0.3f).pierce(true).gusts(true).editBudget(EDIT_BUDGET)
                .hit(AirLinks.Hit.GUST).shape(AirProjectileConstruct.Shape.WAKE).power(p);
        if (wide) {
            b.size(WIDE_HALF_WIDTH, WIDE_HALF_HEIGHT).range((6f + 4f * p) * rangeMul).damage((2f + 4f * p) * damageMul)
                    .knockback(1.2f + 1.2f * p, 0.25f);
        } else {
            b.size(BODY_HALF_WIDTH, BODY_HALF_HEIGHT).range((10f + 10f * p) * rangeMul).damage((3f + 6f * p) * damageMul)
                    .knockback(1.0f + 1.5f * p, 0.25f);
        }
        return b.build();
    }

    static void fire(AirCast c, boolean wide) {
        float power = WakePower.of(AirChannels.consumeLaps(c.player()));
        ServerPlayer p = c.player();
        float rangeMul = c.range(1f), damageMul = c.damage(1f);
        c.atStrike(() -> {
            Vec3 dir = c.horizontalLook();
            Vec3 origin = p.position().add(0, 1.0, 0).add(dir.scale(0.8));
            AirProjectileConstruct.Params params = wake(dir, power, wide, rangeMul, damageMul);
            AirProjectileConstruct wake = AirProjectileConstruct.launch(p, c.abilityId(), origin, params);
            if (wake != null) {
                VfxHandle body = ServerVfxEmitter.forEntity(wake, p, c.abilityId()).startAnchored(AirAreaVfx.wakeBody(
                        dir, params.halfWidth(), 2f * params.halfHeight(), power));
                int flight = (int) Math.ceil(params.range() / params.speed()) + 4;
                AirStrikes.schedule(p, Math.min(AirStrikes.MAX_DELAY_TICKS, flight), body::stop);
            }
            c.cue(AirLinks.Phase.RELEASE);
        });
        Vec3 dir = c.horizontalLook();
        c.castLook(AirAreaVfx.wakeRelease(c.hand(), dir, c.feet(), power));
    }
}
