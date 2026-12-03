package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.VfxEmitter;
import com.avatarbending.ability.VfxHandle;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.avatarbending.primitive.AirWorldEdit;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.Targeting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Air spec ability 1, Air Blast (Novice). Canon: <i>air blast</i> (from the hands, feet or mouth);
 * <i>air punch / air kick</i>; <i>thundering gust</i>. Korra's first airbending move.
 * <ul>
 *   <li>PRIMARY - tap: a rapid compressed packet off the punching fist; hold (charge >=
 *       {@link #HEAVY_AT}): one heavy pulse, the thundering gust - a wide ball of air, slower,
 *       harder, with a cone of wind off the whole body (ruling R4B-HOLD).</li>
 *   <li>MODIFIER {@link #KICK} - air kick: a front snap kick from a circling step; the packet leaves
 *       the foot at knee height.</li>
 *   <li>SHIFT {@link #PUSH} - a sustained push that holds a target back, palms out, walking sideways
 *       round it. The one SUSTAINED air hit, the only thing the temple's horn-pipe doors answer
 *       (spec 5). A channel (R4B-CHANNEL).</li>
 * </ul>
 * Every effect lands on the release clip's strike keyframe ({@link AirCast#atStrike}, ruling
 * R-AIR-STRIKE): the coil and anticipation of the Baguazhang clip are seen first, then the packet,
 * the release whoosh and the dust kicked up at the feet ({@link AirVfx#blastRelease}). The flying
 * packet is a visible swirl of compressed air with streak trails ({@link AirVfx#flight}); where it
 * strikes it bursts ({@link AirVfx#impact}) with the gust impact cue and throws the target back.
 * World (R-WORLD): gusts put out fire and blow out candles and campfires where they strike.
 *
 * <p>The current's numbers are pure ({@link #packet}, {@link #kick}, {@link #holdImpulse}) so the
 * definition test pins them; the bodies only add the bender, the focus and the timing.
 */
public final class AirBlast {
    public static final String ID = "avatarbending:air_blast";
    public static final String KICK = "avatarbending:air_blast_kick";
    public static final String PUSH = "avatarbending:air_blast_push";
    /** CONSTANT: from this charge the packet is the heavy pulse (the thundering gust). */
    public static final float HEAVY_AT = 0.5f;
    /** CONSTANT: block edits per cast (R-WORLD caps). */
    static final int EDIT_BUDGET = 6;
    /** CONSTANT: the sustained push's reach and cone. */
    static final float PUSH_RANGE = 10f; // reach measured from the eye to a body's centre: 10 holds a target 9 blocks out
    static final float PUSH_HALF_ANGLE = 20f;
    /** CONSTANT: the push holds a target back at this speed (blocks/tick) along the look, never faster. */
    static final double HOLD_SPEED = 0.35;
    /** CONSTANT: the most one push tick adds to a target's speed. */
    static final double MAX_HOLD_STEP = 0.45;
    /** CONSTANT: a tapped push lasts 2 s, a full hold 5 s (the channel also ends on re-press or chi out). */
    static final int PUSH_BASE_TICKS = 40;
    static final int PUSH_HELD_TICKS = 60;
    /** CONSTANT: ticks between the push's SUSTAINED block hits. */
    static final int PUSH_BLOCK_PERIOD = 10;

    private AirBlast() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        AirAbilities.add(registry, animations, ID, AirBlast::blast);
        AirAbilities.add(registry, animations, KICK, AirBlast::kick);
        AirAbilities.add(registry, animations, PUSH, AirBlast::push);
    }

    // ------------------------------------------------------------------ the currents (pure)

    /**
     * The punch's current along {@code dir}: a tap is the small fast packet, a hold from
     * {@link #HEAVY_AT} the thundering gust. {@code rangeMul}/{@code damageMul} are the staff focus.
     */
    static AirProjectileConstruct.Params packet(Vec3 dir, float charge, float rangeMul, float damageMul) {
        float p = clamp(charge);
        boolean heavy = p >= HEAVY_AT;
        return AirProjectileConstruct.Params.builder(dir)
                .speed(heavy ? 1.1 : 2.0)
                .range((heavy ? 14f : 18f) * rangeMul)
                .hitRadius(heavy ? 0.5f : 0.25f)
                .size(heavy ? 0.6f : 0.2f, heavy ? 0.6f : 0.2f)
                .damage((heavy ? 3f + 2f * p : 1.5f) * damageMul)
                .knockback(heavy ? 1.4f + p : 0.7f, heavy ? 0.35f : 0.15f)
                .gusts(true).editBudget(EDIT_BUDGET).hit(AirLinks.Hit.GUST)
                .shape(heavy ? AirProjectileConstruct.Shape.BALL : AirProjectileConstruct.Shape.PACKET)
                .power(p)
                .build();
    }

    /** CONSTANT: the kick packet's hit-box half height (blocks): it covers 0.3 to 0.9 above the ground while flying at ankle height. */
    static final float KICK_HALF_HEIGHT = 0.6f;

    /** {@code dir} flattened onto the ground (a ground sweep ignores the look's pitch); level along the body yaw when it points straight up or down. Pure. */
    static Vec3 level(Vec3 dir) {
        Vec3 h = new Vec3(dir.x, 0, dir.z);
        return h.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : h.normalize();
    }

    /** The kick's current: a little heavier than a tap, the hold driving it harder. */
    static AirProjectileConstruct.Params kick(Vec3 dir, float charge, float rangeMul, float damageMul) {
        float p = clamp(charge);
        // The packet itself skims the ground (ankle height, level heading); its hit box is tall (0.6 half height, so the
        // 0.3 to 0.9 blocks above the floor) and wide enough that it still strikes a standing target's legs and hips.
        return AirProjectileConstruct.Params.builder(level(dir))
                .speed(1.8).range(14f * rangeMul).hitRadius(0.3f).size(0.3f, KICK_HALF_HEIGHT)
                .damage((2f + p) * damageMul)
                .knockback(1.0f + 0.5f * p, 0.3f)
                .gusts(true).editBudget(EDIT_BUDGET).hit(AirLinks.Hit.GUST)
                .shape(AirProjectileConstruct.Shape.SWEEP)
                .power(Math.max(0.3f, p))
                .build();
    }

    /**
     * The speed one push tick adds along the look to a target already moving {@code along} that way:
     * enough to bring it up to the hold speed (scaled by {@code power}), at most {@link #MAX_HOLD_STEP},
     * nothing once it is moving away at least that fast - the push holds back, it never launches.
     */
    static double holdImpulse(double along, float power) {
        double target = HOLD_SPEED * clamp(power);
        if (!(along < target)) return 0.0;
        return Math.min(MAX_HOLD_STEP, target - along);
    }

    // ------------------------------------------------------------------ bodies

    static void blast(AirCast c) {
        float p = c.charge();
        c.atStrike(() -> {
            AirProjectileConstruct.launch(c.player(), c.abilityId(), c.fist(),
                    packet(c.look(), p, c.range(1f), c.damage(1f)));
            c.cue(AirLinks.Phase.RELEASE);
        });
        c.castLook(AirVfx.blastRelease(c.fist(), c.look(), c.feet(), p, p >= HEAVY_AT));
    }

    static void kick(AirCast c) {
        float p = c.charge();
        c.atStrike(() -> {
            AirProjectileConstruct.launch(c.player(), c.abilityId(), c.ankle(),
                    kick(c.horizontalLook(), p, c.range(1f), c.damage(1f)));
            c.cue(AirLinks.Phase.RELEASE);
        });
        c.castLook(AirVfx.blastRelease(c.ankle(), c.horizontalLook(), c.feet(), Math.max(0.4f, p), false));
    }

    /**
     * The sustained push: the channel starts at the release (so a re-press, sneak or chi-out can end
     * it at once) but holds its wind until the strike keyframe; from then on it is the push.
     */
    static void push(AirCast c) {
        float power = 0.5f + 0.5f * c.charge();
        c.startChannel(new PushChannel(c, power, c.range(PUSH_RANGE)), PUSH_BASE_TICKS + Math.round(PUSH_HELD_TICKS * c.charge()));
        c.castLook(AirVfx.blastRelease(c.hand(), c.look(), c.feet(), power, false));
    }

    /**
     * The held push (shift). From the strike on, every tick: each living thing in the cone is held
     * back ({@link #holdImpulse}), loose things are blown along; every {@value #PUSH_BLOCK_PERIOD}
     * ticks the block ahead gets a SUSTAINED hit (the temple's horn-pipe doors, spec 5) and its
     * flames are put out. The stream look is re-aimed every few ticks as the bender turns.
     */
    static final class PushChannel implements AirChannel {
        private final VfxEmitter emitter;
        private final String abilityId;
        private final String familyId;
        private final int strikeAge;
        private final float power;
        private final float range;
        private final BlockEditBudget edits = AirWorldEdit.budget(EDIT_BUDGET);
        @Nullable private VfxHandle vfx;

        PushChannel(AirCast c, float power, float range) {
            this.emitter = c.ctx().vfx();
            this.abilityId = c.id();
            this.familyId = c.family();
            this.strikeAge = Math.max(1, c.strikeTicks());
            this.power = power;
            this.range = range;
        }

        @Override public Slot slot() { return Slot.STREAM; }

        @Override
        public boolean tick(ServerPlayer p, int age) {
            if (age < strikeAge) return true; // the palms are still coming out
            Vec3 look = p.getLookAngle();
            if (vfx == null) {
                vfx = emitter.startAnchored(AirVfx.push(look, range, PUSH_HALF_ANGLE));
                emitter.play(AirVfx.pushWave(p.position(), look, range)); // the one rolling billow wave
                AirLinks.playCue(p.level(), p.position(), abilityId, familyId, AirLinks.Phase.RELEASE);
            } else if ((age - strikeAge) % 5 == 0) {
                vfx.update(AirVfx.push(look, range, PUSH_HALF_ANGLE)); // re-aim; also renews the lease
            }
            for (LivingEntity e : Targeting.cone(p, range, PUSH_HALF_ANGLE)) {
                double step = holdImpulse(e.getDeltaMovement().dot(look), power);
                if (step > 0) AirForce.push(p, e, AirForce.along(look, step, 0.02), AirLinks.Hit.SUSTAINED);
            }
            for (Entity e : AirForce.looseInCone(p, range, PUSH_HALF_ANGLE)) {
                AirForce.push(p, e, AirForce.along(look, 0.15 * power, 0.02), AirLinks.Hit.SUSTAINED);
            }
            if ((age - strikeAge) % PUSH_BLOCK_PERIOD == 0) {
                BlockHitResult hit = Targeting.raycastBlock(p, range + 1);
                if (hit.getType() == HitResult.Type.BLOCK) {
                    ServerLevel level = p.serverLevel();
                    AirLinks.templeBlock(level, hit.getBlockPos(), p, power, AirLinks.Hit.SUSTAINED, look);
                    AirWorldEdit.extinguish(level, p, hit.getBlockPos(), hit.getDirection(), edits);
                    AirWorldEdit.extinguish(level, p, hit.getBlockPos().relative(hit.getDirection()), hit.getDirection(), edits);
                }
            }
            return true;
        }

        @Nullable @Override public VfxHandle sustained() { return vfx; }
    }

    private static float clamp(float v) { return Float.isNaN(v) ? 0f : Math.max(0f, Math.min(1f, v)); }
}
