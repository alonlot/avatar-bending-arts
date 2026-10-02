package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.entity.fire.FireProjectileConstruct;
import com.avatarbending.entity.fire.LightningBoltConstruct;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.AnimationClipSet;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * Canon: "lightning generation" - Azula's and Iroh's lightning: slow circular arm motions with
 * tension, two fingers extended, sweeping wide before the point. Fire spec
 * (docs/superpowers/specs/2026-09-17-fire-nation-design.md), ability 13, <b>Master tier</b>, the
 * ultimate: the most expensive ability in the roster ({@link LightningCurve#CHI_COST}, billed up to
 * double at full charge) and the one with the longest cooldown. This is the family root, the
 * spec's <b>L</b> ("hold L: slow circular charge, then bolt"); the spec's <b>R</b> is
 * {@link LightningRedirect} (MODIFIER). There is no shift variant. Learning the root teaches both
 * (ruling R-F).
 *
 * <p>Hold = charge; release sends a travelling {@link LightningBoltConstruct} (a
 * {@link FireProjectileConstruct}, ruling R-PROJ) from the caster's eye along their look, at
 * {@link LightningCurve#SPEED} blocks per tick: it hits the first creature in its path or the first
 * block, with fire damage from {@code FireDamage.source(level, bolt, caster)} scaled once here,
 * ignition only when the hit landed, block ignition only through {@code FireWorldEdit}, and no damage
 * at all if the caster has left. A full charge reaches further, hits wider and harder and burns
 * longer ({@link LightningCurve}). Chi, cooldown and tier are enforced by {@code AbilityCaster}
 * before this runs. The look is {@link LightningVfx} (blue-white {@code LIGHTNING} ramp); sound is
 * layered vanilla.
 *
 * <p><b>Deviations from the plan's draft (labelled):</b> (1) the plan spawned a vanilla
 * {@code LightningBolt} at the target (and read a ray at cast time); the bolt now really travels,
 * and no vanilla bolt is spawned at all, because even a visual-only one scrapes copper and powers
 * lightning rods around the strike without the {@code FireWorldEdit} checks (see
 * {@link LightningVfx}); (2) the damage is {@code avatarbending:fire_bending} damage (ruling R-B)
 * rather than vanilla lightning damage, so Fire Resistance and fire-immune mobs resist it like every
 * other fire-bending hit.
 *
 * <p><b>Animation.</b> Clips {@code lightning_windup} / {@code lightning_charge_loop} /
 * {@code lightning_release} / {@code lightning_redirect_release}. Pose reference section 5.2 row 13:
 * <b>FA-8</b> (Iroh generating lightning: wide stance, torso upright, lead arm raised in front at
 * shoulder height with the glow at the hand, the other hand low at the hip) for the charge - the
 * windup sweeps the lead arm in the canon "slow circular" path (out, up, then to the front) and the
 * loop holds the pose; <b>FA-7</b> (Azula: deep side lunge, one arm raised straight up with two
 * fingers extended, the other arm swept low across the body) for the release; <b>FA-9</b> (comic
 * panel, forearms crossed in front of the face; labelled S~) for the redirection. The rig is rigid
 * (no elbow, no knee, no finger keys), so the lunge is the legs' outward roll with the body lowered
 * and the torso turned; the two fingers cannot be shown.
 */
public class Lightning implements ServerAbility {

    public static final String ID = "avatarbending:lightning";

    /** Animation clip ids (assets/avatarbending/player_animation/). */
    public static final String WINDUP_CLIP = "avatarbending:lightning_windup";
    public static final String LOOP_CLIP = "avatarbending:lightning_charge_loop";
    public static final String RELEASE_CLIP = "avatarbending:lightning_release";
    public static final String REDIRECT_RELEASE_CLIP = "avatarbending:lightning_redirect_release";

    @Override public String id() { return ID; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.MASTER; }
    @Override public float chiCost() { return LightningCurve.CHI_COST; }
    @Override public int cooldownTicks() { return LightningCurve.COOLDOWN_TICKS; }
    /** Reach, width, damage and burn grow with the held charge, so chi is billed for it too. */
    @Override public boolean usesCharge() { return true; }

    /**
     * Registers the family (root + redirection stance) and the animation clips: the ONE call
     * {@code FireAbilities.bootstrap} makes (ruling R-MS).
     *
     * <p>Clip layout (as Fire Breathing): the held ability is the family root, so the windup and the
     * charge-hold loop are stamped under the root. The release clip depends on which id the cast
     * packet carries: each member emits a cast-time burst from the player emitter stamped with ITS OWN
     * id, so each has its own binding (the root's {@code modifier} slot also names the redirect clip so
     * the family documents its R pose; the stance never charges, so its set reuses the windup only to
     * satisfy the required slot - it is never played for a variant cast). {@code strikeSeconds} is 0
     * for both: the bolt is a server-side entity visible at once and the server never waits for an
     * animation beat.
     */
    public static void register(AbilityRegistry registry, AnimationBinding animations) {
        Lightning root = new Lightning();
        LightningRedirect redirect = new LightningRedirect();
        registry.register(root);
        registry.register(redirect);
        animations.register(root.id(),
                new AnimationClipSet(WINDUP_CLIP, LOOP_CLIP, RELEASE_CLIP, REDIRECT_RELEASE_CLIP), 0f);
        animations.register(redirect.id(),
                new AnimationClipSet(WINDUP_CLIP, null, REDIRECT_RELEASE_CLIP, null), 0f);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float charge = LightningCurve.clamp(ctx.charge());
        Vec3 look = player.getLookAngle();

        var params = new FireProjectileConstruct.Params(
                look,
                LightningCurve.SPEED,
                LightningCurve.range(charge),
                LightningCurve.hitRadius(charge),
                FireDamage.scale(player, ctx.state().getTier(), LightningCurve.damage(charge)),
                LightningCurve.igniteSeconds(charge),
                LightningCurve.blockIgniteRadius(charge),
                LightningCurve.BLOCK_BUDGET,
                VfxRamp.LIGHTNING,
                charge);
        LightningBoltConstruct.strike(player, ctx.abilityId(), params, LightningCurve.lifeTicks(charge));

        // The spark burst at the raised hand. A player-emitter play at cast time is the cast start
        // (R29): it is what carries the release clip to every viewer. The flight itself is drawn by
        // the bolt's own anchored effect.
        Vec3 hand = player.getEyePosition().add(look.scale(FireProjectileConstruct.MUZZLE_OFFSET));
        ctx.vfx().play(LightningVfx.cast(hand, look, charge));

        // Layered vanilla (CONTROLLER_RULES sound policy): the channeling crack and a high bolt snap.
        level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THUNDER, SoundSource.PLAYERS,
                1.0f, 1.5f - charge * 0.3f);
        level.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS,
                0.6f, 1.7f);
    }
}
