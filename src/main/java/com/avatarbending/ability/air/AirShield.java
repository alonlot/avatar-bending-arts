package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.VfxEmitter;
import com.avatarbending.ability.VfxHandle;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.core.air.bending.ChannelRules;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.Targeting;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Air spec ability 3, Air Shield (Novice). Canon: <i>air shield</i>; <i>cushion the forceful
 * fist</i>; <i>stunning stance</i>; <i>air cocoon</i>. Not a block: gusts close to the body push
 * attacks aside (Tenzin turning Ming-Hua's ice spikes and swallowing P'Li's combustion blast).
 * <ul>
 *   <li>PRIMARY - the shield, a GUARD channel (R4B-CHANNEL; hold for a longer one, press again to
 *       drop it): a swirling dome of wind round the bender with the circular parry spinning in front
 *       ({@link AirVfx#shieldDome}). Projectiles approaching within its radius are turned aside, another
 *       bender's air current is sent away and a fireball is swallowed ({@link AirForce#deflect},
 *       R4B-DEFLECT, drift E21: walls and other elements' constructs are left alone); whoever presses in
 *       close is pushed off; melee blows are cushioned by half ({@link AirGuard}).</li>
 *   <li>MODIFIER {@link #STANCE} - stunning stance (R4B-STANCE): for 3 s the next blow from a living
 *       attacker is halved, its knockback refused (the bender keeps stance and momentum) and a packet
 *       of air goes straight back at the attacker.</li>
 *   <li>SHIFT {@link #COCOON} (Master) - the air cocoon (R4B-COCOON): a vertical jumping spin wrapped
 *       in a full sphere of wind ({@link AirVfx#cocoonWrap}), 1.5 s of full negation of everything but
 *       the void and /kill, then the arms fling open and the wrapped wind blasts outward
 *       ({@link AirVfx#cocoonFling}), throwing back whatever stands close.</li>
 * </ul>
 * Every guard comes up on its release clip's strike keyframe (ruling R-AIR-STRIKE): the channel starts
 * at the release, so a re-press or chi-out can end it at once, but deflects, cushions and negates only
 * from the strike age on (the forearm has swept across by then). Sound per beat: {@code air_shield_raise}
 * as the dome rises, {@code air_channel_loop} while it is held, {@code air_shield_deflect} for every
 * attack turned aside (shield and cocoon) and for the stance's returned blast,
 * {@code air_shield_stance_release} as the stance is taken, {@code air_shield_cocoon_release} (the
 * tightening roar that snaps outward) as the cocoon wraps.
 *
 * <p>Animation: AA-3 / AA-13 - the forearm sweeps across the centreline while the rear foot steps
 * around the incoming line; the cocoon is a jumping spin, arms wrapping across the chest then
 * flinging open. Spiral technique (R4B-SPIRAL).
 */
public final class AirShield {
    public static final String ID = "avatarbending:air_shield";
    public static final String STANCE = "avatarbending:air_shield_stance";
    public static final String COCOON = "avatarbending:air_shield_cocoon";
    /** CONSTANT: the shield's reach round the body (blocks, before the staff focus). */
    public static final float RADIUS = 2.5f;
    /** CONSTANT: a tapped shield is held 1 s, a fully charged one 4 s (re-press drops it sooner). */
    public static final int SHIELD_BASE_TICKS = 20;
    public static final int SHIELD_HELD_TICKS = 60;
    /** CONSTANT: whoever stands this close to a shielding bender is pushed off. */
    static final double CLOSE_RADIUS = 1.4;
    /** CONSTANT: the stunning stance waits 3 s for its blow (R4B-STANCE). */
    public static final int STANCE_TICKS = 60;
    /** CONSTANT: the cocoon negates for 1.5 s (R4B-COCOON). */
    public static final int COCOON_TICKS = 30;
    /** CONSTANT: the cocoon's sphere: what it deflects, and how far its opening fling reaches. */
    public static final float COCOON_RADIUS = 1.4f;
    static final float COCOON_REACH = 3.0f;
    /** CONSTANT: the jump of the cocoon's spin (blocks/tick upward). */
    static final double COCOON_JUMP = 0.42;
    /** CONSTANT: at most one deflect cue per this many ticks (a volley does not machine-gun the sound). */
    static final int DEFLECT_CUE_GAP = 4;

    private AirShield() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        AirAbilities.add(registry, animations, ID, AirShield::shield);
        AirAbilities.add(registry, animations, STANCE, AirShield::stance);
        AirAbilities.add(registry, animations, COCOON, AirShield::cocoon);
    }

    // ------------------------------------------------------------------ numbers (pure)

    /** How long the shield is held after its strike: a tap 1 s, a full charge 4 s. */
    static int shieldTicks(float charge) {
        float p = Float.isNaN(charge) ? 0f : Math.max(0f, Math.min(1f, charge));
        return SHIELD_BASE_TICKS + Math.round(SHIELD_HELD_TICKS * p);
    }

    /** The stunning stance's returned packet, aimed along {@code dir}. {@code damageMul} is the staff focus. */
    static AirProjectileConstruct.Params returnBlast(Vec3 dir, float damageMul) {
        return AirProjectileConstruct.Params.builder(dir)
                .speed(1.6).range(12).hitRadius(0.3f).size(0.3f, 0.3f)
                .damage(2f * damageMul).knockback(1.2f, 0.25f)
                .gusts(true).hit(AirLinks.Hit.GUST)
                .shape(AirProjectileConstruct.Shape.PACKET).power(0.6f)
                .build();
    }

    // ------------------------------------------------------------------ bodies

    static void shield(AirCast c) {
        float p = c.charge();
        c.startChannel(new ShieldChannel(c, c.radius(RADIUS), p), c.strikeTicks() + shieldTicks(p));
        c.castLook(AirVfx.shieldRaise(c.hand(), c.horizontalLook(), c.feet(), p));
    }

    static void stance(AirCast c) {
        c.startChannel(new StanceChannel(c), c.strikeTicks() + STANCE_TICKS);
        c.castLook(AirVfx.stanceRelease(c.hand(), c.horizontalLook(), c.feet(), 0.5f));
    }

    static void cocoon(AirCast c) {
        c.startChannel(new CocoonChannel(c), c.strikeTicks() + COCOON_TICKS - 1);
        c.castLook(AirVfx.cocoonGather(c.player().getBoundingBox().getCenter(), c.feet()));
    }

    // ------------------------------------------------------------------ channels

    /** What the three guards share: the emitter, the ids, the strike age and the raised flag. */
    abstract static class Guard implements AirChannel {
        final VfxEmitter emitter;
        final String abilityId;
        final String familyId;
        final int strikeAge;
        @Nullable VfxHandle vfx;
        private boolean raised;
        private int lastDeflectCue = -DEFLECT_CUE_GAP;

        Guard(AirCast c) {
            this.emitter = c.ctx().vfx();
            this.abilityId = c.id();
            this.familyId = c.family();
            this.strikeAge = Math.max(1, c.strikeTicks());
        }

        @Override public final Slot slot() { return Slot.GUARD; }

        /** True from the strike keyframe on: the guard is up. */
        public final boolean raised() { return raised; }

        @Override
        public final boolean tick(ServerPlayer p, int age) {
            if (age < strikeAge) return true; // the forearm is still sweeping across
            if (!raised) {
                raised = true;
                raise(p);
            }
            hold(p, age - strikeAge);
            return true;
        }

        /** Once, on the strike keyframe. */
        abstract void raise(ServerPlayer p);

        /** Every tick from the strike on ({@code held} = 0 on the strike tick). */
        abstract void hold(ServerPlayer p, int held);

        /** Turns every incoming projectile and current within {@code radius} of the body; a flash and a cue per deflection. */
        final void deflectIncoming(ServerPlayer p, double radius, int held) {
            Vec3 centre = p.getBoundingBox().getCenter();
            for (Entity e : AirForce.incomingNear(p.serverLevel(), centre, radius, p)) {
                if (!AirForce.deflect(p, e, centre)) continue;
                Vec3 at = e.position();
                emitter.play(AirVfx.shieldDeflect(at, at.subtract(centre), 0.7f));
                if (held - lastDeflectCue >= DEFLECT_CUE_GAP) {
                    lastDeflectCue = held;
                    AirLinks.playCue(p.level(), at, abilityId, familyId, AirLinks.Phase.IMPACT);
                }
            }
        }

        @Nullable @Override public final VfxHandle sustained() { return vfx; }
    }

    /** The held shield (PRIMARY). */
    static final class ShieldChannel extends Guard {
        private final float radius;
        private final float power;

        ShieldChannel(AirCast c, float radius, float power) {
            super(c);
            this.radius = radius;
            this.power = power;
        }

        @Override
        void raise(ServerPlayer p) {
            vfx = emitter.startAnchored(AirVfx.shieldDome(radius, p.getLookAngle(), power));
            AirLinks.playCue(p.level(), p.position(), abilityId, familyId, AirLinks.Phase.RELEASE);
        }

        @Override
        void hold(ServerPlayer p, int held) {
            deflectIncoming(p, radius, held);
            if (held % 5 == 0) {
                // The front parry follows the bender's turn; the update also renews the effect's lease.
                if (held > 0 && vfx != null) vfx.update(AirVfx.shieldDome(radius, p.getLookAngle(), power));
                for (LivingEntity e : Targeting.sphere(p.serverLevel(), p.position(), CLOSE_RADIUS, p)) {
                    AirForce.push(p, e, AirForce.radial(p.position(), e.position(), 0.35, 0.1), AirLinks.Hit.SPIRAL);
                }
            }
        }
    }

    /** Stunning stance (MODIFIER): waits for one blow. */
    static final class StanceChannel extends Guard {
        StanceChannel(AirCast c) { super(c); }

        @Override
        void raise(ServerPlayer p) {
            vfx = emitter.startAnchored(AirVfx.stanceGuard());
            AirLinks.playCue(p.level(), p.position(), abilityId, familyId, AirLinks.Phase.RELEASE);
        }

        @Override void hold(ServerPlayer p, int held) {}

        /** The blow landed: an air packet goes straight back at {@code attacker}, owned by the bender. */
        void counter(ServerPlayer bender, LivingEntity attacker) {
            Vec3 eye = bender.getEyePosition();
            Vec3 dir = attacker.getBoundingBox().getCenter().subtract(eye);
            if (dir.lengthSqr() < 1e-6) dir = bender.getLookAngle();
            dir = dir.normalize();
            Vec3 palm = eye.add(dir.scale(0.5)).add(0, -0.35, 0);
            AirProjectileConstruct.launch(bender, new ResourceLocation(abilityId), palm,
                    returnBlast(dir, AirLinks.focus(bender, AirLinks.FocusStat.DAMAGE)));
            emitter.play(AirVfx.stanceRelease(palm, dir, bender.position().add(0, 0.1, 0), 1f));
            AirLinks.playCue(bender.level(), bender.position(), abilityId, familyId, AirLinks.Phase.IMPACT);
        }
    }

    /** The air cocoon (SHIFT, Master). */
    static final class CocoonChannel extends Guard {
        private boolean drilling;

        CocoonChannel(AirCast c) { super(c); }

        @Override
        void raise(ServerPlayer p) {
            AirMotion.velocity(p, p.getDeltaMovement().add(0, COCOON_JUMP, 0)); // the jumping spin
            vfx = emitter.startAnchored(AirVfx.cocoonWrap(COCOON_RADIUS));
            AirLinks.playCue(p.level(), p.position(), abilityId, familyId, AirLinks.Phase.RELEASE);
        }

        @Override
        void hold(ServerPlayer p, int held) {
            deflectIncoming(p, COCOON_REACH, held);
            // fast sideways travel turns the bands along the motion (the drilling corkscrew)
            Vec3 move = p.getDeltaMovement();
            boolean fast = Math.hypot(move.x, move.z) > AirVfx.COCOON_DRILL_SPEED;
            if (vfx != null && (fast || drilling)) {
                vfx.update(AirVfx.cocoonWrap(COCOON_RADIUS, fast ? move : Vec3.ZERO));
                drilling = fast;
            }
        }

        /** Negates one attack (AirGuard): a flash where it met the sphere, at most one cue per gap. */
        void negated(ServerPlayer p, @Nullable Entity attacker) {
            if (attacker == null || attacker == p) return;
            Vec3 centre = p.getBoundingBox().getCenter();
            Vec3 out = attacker.getBoundingBox().getCenter().subtract(centre);
            if (out.lengthSqr() < 1e-6) return;
            emitter.play(AirVfx.shieldDeflect(centre.add(out.normalize().scale(COCOON_RADIUS)), out, 0.5f));
        }

        /** The arms fling open when the cocoon has run its course: the wrapped wind blasts outward. */
        @Override
        public void end(ServerPlayer p, ChannelRules.EndReason why) {
            if (!raised() || why != ChannelRules.EndReason.EXPIRED) return;
            Vec3 centre = p.getBoundingBox().getCenter();
            ServerLevel level = p.serverLevel();
            for (LivingEntity e : Targeting.sphere(level, centre, COCOON_REACH, p)) {
                AirForce.push(p, e, AirForce.radial(centre, e.position(), 0.9, 0.3), AirLinks.Hit.SPIRAL);
            }
            for (Entity e : AirForce.looseNear(level, centre, COCOON_REACH, p)) {
                AirForce.push(p, e, AirForce.radial(centre, e.position(), 0.5, 0.2), AirLinks.Hit.SPIRAL);
            }
            emitter.play(AirVfx.cocoonFling(centre, COCOON_REACH));
        }
    }
}
