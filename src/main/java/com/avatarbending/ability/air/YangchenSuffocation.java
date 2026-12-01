package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.VfxEmitter;
import com.avatarbending.ability.VfxHandle;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.core.air.bending.ChannelRules;
import com.avatarbending.network.ServerVfxEmitter;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.Targeting;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Yangchen's suffocation (air spec section 10 open item; ruling R-SUFFOCATE). Canon: Avatar Yangchen
 * knew the suffocation technique and used it only to daze, true to her people's way. MASTER only.
 * <ul>
 *   <li>PRIMARY (the only slot) - a STREAM channel. On the release clip's strike keyframe (ruling
 *       R-AIR-STRIKE; the cupped Bagua palm closing) the creature or player the bender looks at
 *       within {@link #RANGE} (focus-scaled) is seized: the air round its head is drawn away toward
 *       the bender's hand. While held it staggers ({@link #daze}): nausea, deep slowness, weakness;
 *       a player's vision dims and cannot sprint; a mob loses its path and its target. The hold lasts
 *       {@link #BASE_TICKS} + {@link #HELD_TICKS} x charge and ends early on a re-press (the
 *       release), chi out, the target leaving {@link #HOLD_RANGE} or the bender losing sight of it.</li>
 * </ul>
 * <b>Never lethal.</b> It deals no damage at all, never touches health or the breath bar (an emptied
 * breath bar drowns under water) and adds no harmful effect; a one-heart target survives a full
 * hold. The lethal version and the vacuum are not implemented (R-SUFFOCATE). Every cast costs heavy
 * attachment (+{@link #ATTACHMENT_COST}, R-SPIRIT): the most culturally forbidden thing an airbender
 * can do, even done gently.
 *
 * <p>Looks ({@link AirVfx}): the closing palm at the cast ({@link AirVfx#suffocationRelease}); on the
 * target, anchored to it, a hollow sphere of air at the head with wisps peeling off it and streaming
 * out to the bender's hand and a faint thinned-air shimmer ({@link AirVfx#suffocationHold}); at the
 * bender's palm the drawn air arriving ({@link AirVfx#suffocationPalm}). Sound: the eerie
 * {@code yangchen_suffocation_release} on the seize, the channel loop while held.
 */
public final class YangchenSuffocation {
    public static final String ID = "avatarbending:yangchen_suffocation";
    /** CONSTANT: attachment added by every cast (R-SUFFOCATE "heavy"). */
    public static final float ATTACHMENT_COST = 15f;
    /** CONSTANT: how far the gaze seizes a target (focus-scaled). */
    public static final float RANGE = 12f;
    /** CONSTANT: the hold breaks when the target is this much further than the seize range. */
    public static final float HOLD_SLACK = 2f;
    /** CONSTANT: a tapped hold lasts 2 s after the strike, a full hold 5 s. */
    public static final int BASE_TICKS = 40;
    public static final int HELD_TICKS = 60;
    /** CONSTANT: ticks between daze pulses (each renews the effects). */
    public static final int PULSE_TICKS = 10;
    /** CONSTANT: radius of the drawn-away sphere round the head. */
    static final float SPHERE_RADIUS = 0.55f;

    private YangchenSuffocation() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        AirAbilities.add(registry, animations, ID, YangchenSuffocation::hold);
    }

    /** The hold length in ticks after the strike for a {@code charge}: {@link #BASE_TICKS} .. + {@link #HELD_TICKS}. */
    public static int holdTicks(float charge) {
        float p = Float.isNaN(charge) ? 0f : Math.max(0f, Math.min(1f, charge));
        return BASE_TICKS + Math.round(HELD_TICKS * p);
    }

    static void hold(AirCast c) {
        AirLinks.addAttachment(c.player(), ATTACHMENT_COST);
        float range = c.range(RANGE);
        c.startChannel(new HoldChannel(c, range), c.strikeTicks() + holdTicks(c.charge()));
        c.castLook(AirVfx.suffocationRelease(c.hand(), c.look(), 0.5f + 0.5f * c.charge()));
    }

    /**
     * Dizziness and stupor - never harm (R-SUFFOCATE): nausea, deep slowness and weakness; a player
     * also has its vision dimmed (blindness, which is what stops a sprint from starting) and its
     * sprint broken; a mob stops walking and forgets its target. No damage, no health or breath
     * change, no harmful effect.
     */
    public static void daze(LivingEntity t) {
        t.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0));
        t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, t instanceof Player ? 3 : 6));
        t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 30, 1));
        if (t instanceof Player) t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0));
        stagger(t);
    }

    /** Whether the bender may seize {@code target}: PvP, teams, creative and the bender's own mount all refuse it (review M1). */
    public static boolean mayDaze(ServerPlayer bender, LivingEntity target) { return AirForce.mayAffect(bender, target); }

    /** Every held tick: no sprint, no path, no target. */
    public static void stagger(LivingEntity t) {
        if (t.isSprinting()) t.setSprinting(false);
        if (t instanceof Mob m) {
            m.getNavigation().stop();
            m.setTarget(null);
            m.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
        }
    }

    /**
     * The hold. Before the strike keyframe nothing is seized (the palm is still cupping); on it the
     * target is picked where the bender looks NOW. With nothing in sight the channel ends with a dying
     * puff. From then on every tick staggers it, every {@value #PULSE_TICKS} ticks dazes it again and
     * re-aims the looks as both move.
     */
    static final class HoldChannel implements AirChannel {
        private final VfxEmitter emitter;
        private final ResourceLocation abilityRl;
        private final String abilityId;
        private final String familyId;
        private final int strikeAge;
        private final float range;
        @Nullable private LivingEntity target;
        @Nullable private VfxHandle head;
        @Nullable private VfxHandle palm;

        HoldChannel(AirCast c, float range) {
            this.emitter = c.ctx().vfx();
            this.abilityRl = c.abilityId();
            this.abilityId = c.id();
            this.familyId = c.family();
            this.strikeAge = Math.max(1, c.strikeTicks());
            this.range = range;
        }

        @Override public Slot slot() { return Slot.STREAM; }

        /** The held creature, once seized. */
        @Nullable LivingEntity target() { return target; }

        @Override
        public boolean tick(ServerPlayer p, int age) {
            if (age < strikeAge) return true; // the palm is still cupping
            if (target == null) {
                LivingEntity seized = Targeting.raycastEntity(p, range);
                if (seized == null || !mayDaze(p, seized)) {
                    emitter.play(AirVfx.fizzle(palmOf(p)));
                    return false;
                }
                target = seized;
                AirLinks.onHitLiving(p, seized);
                AirLinks.playCue(p.level(), seized.getEyePosition(), abilityId, familyId, AirLinks.Phase.RELEASE);
                head = ServerVfxEmitter.forEntity(seized, p, abilityRl).startAnchored(holdLook(p, seized));
                palm = emitter.startAnchored(palmLook(p, seized));
            }
            LivingEntity t = target;
            if (!t.isAlive() || t.level() != p.level() || t.distanceTo(p) > range + HOLD_SLACK || !p.hasLineOfSight(t)) {
                return false;
            }
            int held = age - strikeAge;
            stagger(t);
            if (held % PULSE_TICKS == 0) daze(t);
            if (held > 0 && held % 4 == 0) {
                // Both move: re-aim the stream (the update also renews each effect's lease).
                if (head != null) head.update(holdLook(p, t));
                if (palm != null) palm.update(palmLook(p, t));
            }
            return true;
        }

        @Override
        public void end(ServerPlayer player, ChannelRules.EndReason why) {
            if (palm != null) palm.stop();
        }

        @Nullable @Override public VfxHandle sustained() { return head; }

        private static Vec3 palmOf(ServerPlayer p) {
            return p.getEyePosition().add(p.getLookAngle().scale(0.6)).add(0, -0.35, 0);
        }

        /** Offsets from the target's feet: its eyes, and the way to the bender's palm. */
        private static VfxSpec holdLook(ServerPlayer p, LivingEntity t) {
            Vec3 head = new Vec3(0, t.getEyeHeight(), 0);
            Vec3 toPalm = palmOf(p).subtract(t.getEyePosition());
            return AirVfx.suffocationHold(head, toPalm, SPHERE_RADIUS * Math.min(1.4f, Math.max(0.6f, t.getBbWidth() / 0.6f)));
        }

        /** Offsets from the bender's feet: its palm, and the way to the target's head. */
        private static VfxSpec palmLook(ServerPlayer p, LivingEntity t) {
            Vec3 palm = palmOf(p).subtract(p.position());
            return AirVfx.suffocationPalm(palm, t.getEyePosition().subtract(palmOf(p)));
        }
    }
}
