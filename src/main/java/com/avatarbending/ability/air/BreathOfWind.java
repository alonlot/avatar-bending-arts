package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.VfxEmitter;
import com.avatarbending.ability.VfxHandle;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.core.air.bending.ConeSampler;
import com.avatarbending.primitive.AirWorldEdit;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.primitive.TargetingMath;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Air spec ability 8, Breath of Wind (Adept). Canon: <i>breath of wind</i>; <i>twisting wind</i>.
 * <ul>
 *   <li>PRIMARY (a STREAM channel): a held breath. A tap (charge below {@link #GALE_AT}) is a narrow
 *       jet precise enough to strike one candle among many; held longer it is a wide gale-force gust
 *       that blows people back, puts out fires, scatters snow and cools lava and magma into basalt
 *       (ruling R4B-MAGMA).</li>
 *   <li>MODIFIER {@link #AMPLIFY}: amplifies a bison whistle in hand to {@link #WHISTLE_RANGE} (Aang
 *       whistling across Ba Sing Se), else rings every wind chime nearby (R4B-AMPLIFY).</li>
 *   <li>SHIFT {@link #TWISTING}: Yangchen's twisting wind - an airbending-powered shout that vibrates
 *       the air and staggers everyone around.</li>
 * </ul>
 * Animation (ruling R4B-BREATH-ARMS, pose reference AA-7): the inhale raises both arms, chest and
 * shoulders rising, a held beat, then the head drives forward on the exhale; every effect starts on
 * the release clip's strike keyframe (R-AIR-STRIKE).
 */
public final class BreathOfWind {
    public static final String ID = "avatarbending:breath_of_wind";
    public static final String AMPLIFY = "avatarbending:breath_of_wind_amplify";
    public static final String TWISTING = "avatarbending:breath_of_wind_twisting";
    /** CONSTANT: from this charge the breath is the gale. */
    public static final float GALE_AT = 0.6f;
    /** CONSTANT: reach of the jet and of the gale. */
    public static final float JET_RANGE = 12f;
    public static final float GALE_RANGE = 10f;
    /** CONSTANT: half-angles of the jet (a needle) and of the gale. */
    public static final float JET_HALF_ANGLE = 4f;
    public static final float GALE_HALF_ANGLE = 30f;
    /** CONSTANT: how long each blows after the strike. */
    public static final int JET_TICKS = 15;
    public static final int GALE_TICKS = 40;
    /** CONSTANT: block edits per breath (R-WORLD caps); lava cooled per breath. */
    public static final int EDIT_BUDGET = 24;
    public static final int LAVA_BUDGET = 9;
    /** CONSTANT: an amplified bison whistle carries twice its range (R4B-AMPLIFY). */
    public static final double WHISTLE_RANGE = 96.0;
    public static final int CHIME_RADIUS = 12;
    /** CONSTANT: the twisting wind's reach and its stagger. */
    public static final float TWIST_RADIUS = 6f;
    static final int STAGGER_TICKS = 60;
    /** CONSTANT: how hard the shout throws everyone near it off their feet (blocks/tick, outward). */
    static final double STAGGER_PUSH = 0.55;
    /** CONSTANT: the ticks after the strike at which the shout's later rings follow the first. */
    static final int[] WAVE_TICKS = {4, 8};

    private BreathOfWind() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        AirAbilities.add(registry, animations, ID, BreathOfWind::breathe);
        AirAbilities.add(registry, animations, AMPLIFY, BreathOfWind::amplify);
        AirAbilities.add(registry, animations, TWISTING, BreathOfWind::twisting);
    }

    /** True when a breath of {@code charge} is the gale rather than the jet. Pure. */
    public static boolean isGale(float charge) { return charge >= GALE_AT; }

    static void breathe(AirCast c) {
        boolean gale = isGale(c.charge());
        float range = c.range(gale ? GALE_RANGE : JET_RANGE);
        int strike = Math.max(1, c.strikeTicks());
        c.startChannel(new BreathChannel(c, gale, range, strike), strike + (gale ? GALE_TICKS : JET_TICKS));
        c.castLook(AirAreaVfx.inhale(c.mouth(), c.look(), c.charge()));
    }

    static void amplify(AirCast c) {
        ServerPlayer p = c.player();
        c.atStrike(() -> {
            if (AirLinks.holdsWhistle(p)) AirLinks.blowWhistle(p, WHISTLE_RANGE);
            else {
                var chimes = AirLinks.chimesNear(p.serverLevel(), p.blockPosition(), CHIME_RADIUS);
                AirLinks.ringChimesNear(p.serverLevel(), p.blockPosition(), CHIME_RADIUS, p);
                Vec3 mouth = c.mouth();
                for (var pos : chimes.subList(0, Math.min(6, chimes.size()))) { // sound rings run to each chime, notes rise off it
                    Vec3 at = Vec3.atCenterOf(pos);
                    c.ctx().vfx().play(AirAreaVfx.chimeRings(mouth, at));
                    p.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.NOTE, at.x, at.y + 0.6, at.z, 6, 0.3, 0.2, 0.3, 1.0);
                }
            }
            c.cue(AirLinks.Phase.RELEASE);
        });
        c.castLook(AirAreaVfx.amplify(c.mouth(), c.look()));
    }

    static void twisting(AirCast c) {
        ServerPlayer p = c.player();
        float r = c.radius(TWIST_RADIUS);
        c.atStrike(() -> {
            for (LivingEntity e : Targeting.sphere(p.serverLevel(), p.position(), r, p)) {
                AirForce.push(p, e, AirForce.radial(p.position(), e.position(), STAGGER_PUSH, 0.2), AirLinks.Hit.GUST);
                if (!AirForce.mayAffect(p, e)) continue;
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
                e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, STAGGER_TICKS, 0));
            }
            c.cue(AirLinks.Phase.RELEASE);
        });
        c.castLook(AirAreaVfx.twisting(c.eye(), c.look(), r, c.charge()));
        for (int later : WAVE_TICKS) { // the rings go on growing outward: one more pair every few ticks
            AirStrikes.schedule(p, c.strikeTicks() + later, () -> com.avatarbending.network.ServerVfxEmitter.forEntity(p, p, c.abilityId())
                    .play(AirAreaVfx.twistingWave(p.getEyePosition(), r, c.charge()))); // a later ring, not a cast start
        }
    }

    /**
     * The held breath (slot STREAM). Waits for the strike keyframe (the inhale), then blows every
     * tick: the jet acts on exactly the block and creature it meets; the gale on everything in its
     * cone, and every ten ticks it sweeps the cone's blocks (fires out, snow scattered, lava cooled).
     */
    static final class BreathChannel implements AirChannel {
        private final VfxEmitter emitter;
        private final String abilityId;
        private final String familyId;
        private final boolean gale;
        private final float range;
        private final int strikeAge;
        private final BlockEditBudget edits = AirWorldEdit.budget(EDIT_BUDGET);
        private final BlockEditBudget lava = AirWorldEdit.budget(LAVA_BUDGET);
        @Nullable private VfxHandle vfx;

        BreathChannel(AirCast c, boolean gale, float range, int strikeAge) {
            this.emitter = c.ctx().vfx();
            this.abilityId = c.id();
            this.familyId = c.family();
            this.gale = gale;
            this.range = range;
            this.strikeAge = strikeAge;
        }

        @Override public Slot slot() { return Slot.STREAM; }

        private float half() { return gale ? GALE_HALF_ANGLE : JET_HALF_ANGLE; }

        @Override
        public boolean tick(ServerPlayer p, int age) {
            if (age < strikeAge) return true; // still the inhale
            int since = age - strikeAge;
            if (vfx == null) {
                vfx = emitter.startAnchored(AirAreaVfx.breath(p.getLookAngle(), range, half(), gale));
                AirLinks.playCue(p.level(), p.position(), abilityId, familyId, AirLinks.Phase.RELEASE);
            } else if (since % 4 == 0) {
                vfx.update(AirAreaVfx.breath(p.getLookAngle(), range, half(), gale)); // re-aim
            }
            if (gale) gale(p, since);
            else jet(p);
            return true;
        }

        /** Precise enough to strike one candle among many: only the exact block the breath meets. */
        private void jet(ServerPlayer p) {
            ServerLevel level = p.serverLevel();
            Vec3 look = p.getLookAngle();
            BlockHitResult hit = Targeting.raycastBlock(p, range);
            if (hit.getType() == HitResult.Type.BLOCK) {
                AirWorldEdit.extinguish(level, p, hit.getBlockPos(), hit.getDirection(), edits);
                AirWorldEdit.extinguish(level, p, hit.getBlockPos().relative(hit.getDirection()), hit.getDirection(), edits);
                AirLinks.templeBlock(level, hit.getBlockPos(), p, 0.3f, AirLinks.Hit.GUST, look);
            }
            LivingEntity target = Targeting.raycastEntity(p, range);
            if (target != null && target.getDeltaMovement().dot(look) < 0.3) {
                AirForce.push(p, target, AirForce.along(look, 0.12, 0.02), AirLinks.Hit.GUST);
            }
        }

        private void gale(ServerPlayer p, int since) {
            ServerLevel level = p.serverLevel();
            Vec3 look = p.getLookAngle();
            for (LivingEntity e : Targeting.cone(p, range, GALE_HALF_ANGLE)) {
                double along = e.getDeltaMovement().dot(look);
                if (along < 0.6) AirForce.push(p, e, AirForce.along(look, Math.min(0.45, 0.6 - along), 0.06), AirLinks.Hit.GUST);
            }
            for (Entity e : AirForce.looseInCone(p, range, GALE_HALF_ANGLE)) {
                AirForce.push(p, e, AirForce.along(look, 0.3, 0.06), AirLinks.Hit.GUST);
            }
            if (since % 10 != 0 || (edits.exhausted() && lava.exhausted())) return;
            Vec3 eye = p.getEyePosition();
            for (TargetingMath.Vec v : ConeSampler.blockCentres(new TargetingMath.Vec(eye.x, eye.y, eye.z),
                    new TargetingMath.Vec(look.x, look.y, look.z), range, GALE_HALF_ANGLE)) {
                BlockPos q = BlockPos.containing(v.x(), v.y(), v.z()); // cone sample (block centre), not a ray seed
                AirWorldEdit.extinguish(level, p, q, Direction.UP, edits);
                AirWorldEdit.scatterSnow(level, p, q, Direction.UP, edits);
                AirWorldEdit.coolLava(level, p, q, Direction.UP, lava);
                if (edits.exhausted() && lava.exhausted()) break;
            }
        }

        @Nullable @Override public VfxHandle sustained() { return vfx; }
    }
}
